package dev.chernet.edra.service;

import dev.chernet.edra.domain.CiscoConfigParser;
import dev.chernet.edra.domain.Device;
import dev.chernet.edra.domain.DeviceSnapshot;
import dev.chernet.edra.domain.EosMatcher;
import dev.chernet.edra.domain.Finding;
import dev.chernet.edra.domain.ParsedConfig;
import dev.chernet.edra.domain.Rule;
import dev.chernet.edra.domain.ScanResult;
import dev.chernet.edra.domain.ScanState;
import dev.chernet.edra.domain.SupportStatus;
import dev.chernet.edra.infrastructure.ConnectionException;
import dev.chernet.edra.infrastructure.DeviceRepository;
import dev.chernet.edra.infrastructure.Exporter;
import dev.chernet.edra.infrastructure.ParseException;
import dev.chernet.edra.infrastructure.ScanException;

import java.io.IOException;
import java.nio.file.Path;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/**
 * The single entry point the screens use (the facade in Figure A1). It manages the inventory and
 * runs scans, giving each device its own worker thread so a fault on one device never stops the others.
 */
public class ScanService {

    private static final System.Logger LOG = System.getLogger(ScanService.class.getName());

    private final DeviceRepository repository;
    private final CollectorService collector;
    private final CiscoConfigParser parser;
    private final List<Rule> rules;
    private final EosMatcher matcher;
    private final RiskScorer scorer;
    private final Exporter exporter;
    private final int threads;

    private final List<ScanListener> listeners = new CopyOnWriteArrayList<>();
    private final List<ScanSession> sessions = new CopyOnWriteArrayList<>();
    private ExecutorService pool;
    private volatile ScanSession activeSession;

    public ScanService(DeviceRepository repository, CollectorService collector,
                       CiscoConfigParser parser, List<Rule> rules, EosMatcher matcher,
                       RiskScorer scorer, Exporter exporter, int threads) {
        this.repository = repository;
        this.collector = collector;
        this.parser = parser;
        this.rules = List.copyOf(rules);
        this.matcher = matcher;
        this.scorer = scorer;
        this.exporter = exporter;
        this.threads = threads;
    }

    /** Registers a listener, such as the dashboard, for scan progress. */
    public void addListener(ScanListener listener) {
        listeners.add(listener);
    }

    /** Returns every device in the inventory. */
    public List<Device> devices() throws SQLException {
        return repository.findAll();
    }

    /** Saves a new device; throws IllegalArgumentException if the hostname is already in use. */
    public void addDevice(Device device) throws SQLException {
        if (repository.findAll().contains(device)) {
            throw new IllegalArgumentException("a device named " + device.hostname() + " already exists");
        }
        repository.save(device);
    }

    /**
     * Checks that the device can be reached and accepts its login. Returns normally on success and
     * throws with the reason otherwise, so the Devices screen can tell the owner what went wrong.
     */
    public void testConnection(Device device) throws ScanException {
        collector.testLogin(device);
    }

    /** Starts scanning the devices in the background and returns the new session (IDLE to SCANNING). */
    public synchronized ScanSession startScan(List<Device> devices) {
        if (isScanning()) {
            throw new IllegalStateException("a scan is already running");
        }
        ScanSession session = new ScanSession(devices.size());
        activeSession = session;
        sessions.add(session);
        pool = Executors.newFixedThreadPool(threads);
        for (Device device : devices) {
            changeState(device, ScanState.QUEUED);
            pool.submit(() -> scan(device, session));
        }
        pool.shutdown();
        return session;
    }

    /** Stops the scan: devices still queued are cancelled and finished results are kept (STOPPING). */
    public synchronized void stopScan() {
        if (pool != null) {
            pool.shutdownNow();
        }
        activeSession = null;
    }

    /** Returns true while a scan is running. */
    public boolean isScanning() {
        return activeSession != null && !activeSession.isFinished();
    }

    /** Returns the scans run since the application started, oldest first. */
    public List<ScanSession> sessions() {
        return List.copyOf(sessions);
    }

    /** Writes a session's results to a file through the configured exporter. */
    public void export(ScanSession session, Path file) throws IOException {
        exporter.export(session.results(), file);
    }

    // Runs on a worker thread and records exactly one result per device, whatever happens.
    private void scan(Device device, ScanSession session) {
        ScanResult result = collectAndAnalyze(device);
        session.record(result);
        persist(result);
        listeners.forEach(listener -> listener.onDeviceComplete(result));
    }

    private ScanResult collectAndAnalyze(Device device) {
        try {
            DeviceSnapshot snapshot = collector.collect(device, state -> changeState(device, state));
            changeState(device, ScanState.ANALYZING);
            return analyze(device, snapshot);
        } catch (ConnectionException e) {
            return fail(device, ScanState.UNREACHABLE, e);
        } catch (ScanException | RuntimeException e) {
            // A rejected login (AuthException) ends here, and so does any unexpected bug.
            return fail(device, ScanState.FAILED, e);
        }
    }

    // Hardware support is checked first, so it is kept even when the configuration cannot be read.
    ScanResult analyze(Device device, DeviceSnapshot snapshot) {
        List<Finding> findings = new ArrayList<>(matcher.match(snapshot));
        ScanState finalState = ScanState.COMPLETE;
        try {
            findings.addAll(evaluateRules(snapshot));
        } catch (ParseException e) {
            LOG.log(System.Logger.Level.WARNING, device.hostname() + ": " + e.getMessage());
            finalState = ScanState.PARTIAL;
        }
        SupportStatus status = matcher.statusOf(snapshot);
        int score = scorer.score(status, findings, device.exposure());
        changeState(device, finalState);
        return new ScanResult(device, status, findings, score, scorer.grade(score));
    }

    private List<Finding> evaluateRules(DeviceSnapshot snapshot) throws ParseException {
        ParsedConfig config = parser.parse(snapshot.runningConfig());
        if (config.isEmpty()) {
            throw new ParseException("running configuration was empty or could not be read");
        }
        return rules.stream().map(rule -> rule.evaluate(config)).toList();
    }

    private ScanResult fail(Device device, ScanState state, Exception cause) {
        LOG.log(System.Logger.Level.WARNING, device.hostname() + " " + state + ": " + cause.getMessage());
        changeState(device, state);
        return ScanResult.unscanned(device);
    }

    // A failed save must not lose the scan, so the result stays on screen and can still be exported.
    private void persist(ScanResult result) {
        try {
            repository.saveResult(result);
        } catch (SQLException e) {
            LOG.log(System.Logger.Level.ERROR, "could not save result for " + result.device().hostname(), e);
        }
    }

    private void changeState(Device device, ScanState state) {
        device.setState(state);
        listeners.forEach(listener -> listener.onStateChanged(device, state));
    }
}