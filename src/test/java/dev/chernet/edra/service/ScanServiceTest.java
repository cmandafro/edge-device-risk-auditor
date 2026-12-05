package dev.chernet.edra.service;

import dev.chernet.edra.domain.CiscoConfigParser;
import dev.chernet.edra.domain.Device;
import dev.chernet.edra.domain.DeviceSnapshot;
import dev.chernet.edra.domain.EosMatcher;
import dev.chernet.edra.domain.Grade;
import dev.chernet.edra.domain.ScanResult;
import dev.chernet.edra.domain.ScanState;
import dev.chernet.edra.domain.SshVersionRule;
import dev.chernet.edra.domain.SupportStatus;
import dev.chernet.edra.domain.TelnetRule;
import dev.chernet.edra.infrastructure.AuthException;
import dev.chernet.edra.infrastructure.ConnectionException;
import dev.chernet.edra.infrastructure.CredentialStore;
import dev.chernet.edra.infrastructure.CsvExporter;
import dev.chernet.edra.infrastructure.DeviceRepository;
import dev.chernet.edra.infrastructure.EolDatabase;
import dev.chernet.edra.infrastructure.ScanException;
import org.junit.jupiter.api.Test;

import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CountDownLatch;
import java.util.function.Consumer;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ScanServiceTest {

    private static final String HARDENED = """
            ip ssh version 2
            line vty 0 4
             transport input ssh
            """;

    private final Device r1 = new Device("R1", "10.0.0.1", "lab", 0);
    private final Device r2 = new Device("R2", "10.0.0.2", "lab", 0);

    @Test
    void reachableDevicesAreAnalyzedAndGraded() throws Exception {
        ScanService service = service(Map.of());
        ScanSession session = service.startScan(List.of(r1, r2));
        waitUntilFinished(session);

        assertEquals(ScanState.COMPLETE, r1.state());
        assertEquals(2, session.results().size());
        assertEquals(Grade.A, resultFor(session, r1).grade());
        assertFalse(service.isScanning());
    }

    @Test
    void unreachableDeviceDoesNotStopTheOthers() throws Exception {
        ScanService service = service(Map.of("R2", new ConnectionException("timed out")));
        ScanSession session = service.startScan(List.of(r1, r2));
        waitUntilFinished(session);

        assertEquals(ScanState.COMPLETE, r1.state());
        assertEquals(ScanState.UNREACHABLE, r2.state());
        assertNull(resultFor(session, r2).grade());
    }

    @Test
    void rejectedLoginEndsInFailed() throws Exception {
        ScanSession session = service(Map.of("R1", new AuthException("rejected"))).startScan(List.of(r1));
        waitUntilFinished(session);
        assertEquals(ScanState.FAILED, r1.state());
    }

    @Test
    void unreadableConfigIsPartialButKeepsTheHardwareFinding() throws Exception {
        ScanService service = service(Map.of());
        DeviceSnapshot snapshot = new DeviceSnapshot("", "PID: CISCO2911/K9 , VID: V07", "", "");
        ScanResult result = service.analyze(r1, snapshot);

        assertEquals(ScanState.PARTIAL, r1.state());
        assertEquals(SupportStatus.END_OF_SUPPORT, result.status());
        assertEquals(1, result.findings().size());
    }

    @Test
    void secondScanIsRejectedWhileOneIsRunning() throws Exception {
        CountDownLatch release = new CountDownLatch(1);
        ScanService service = service(Map.of(), release);
        ScanSession session = service.startScan(List.of(r1));

        assertTrue(service.isScanning());
        assertThrows(IllegalStateException.class, () -> service.startScan(List.of(r2)));
        release.countDown();
        waitUntilFinished(session);
    }

    @Test
    void duplicateHostnameIsRejected() throws Exception {
        ScanService service = service(Map.of());
        service.addDevice(r1);
        Device sameName = new Device("R1", "10.0.0.9", "lab", 0);
        assertThrows(IllegalArgumentException.class, () -> service.addDevice(sameName));
    }

    private static ScanService service(Map<String, ScanException> failures) throws Exception {
        CountDownLatch alreadyOpen = new CountDownLatch(0);
        return service(failures, alreadyOpen);
    }

    private static ScanService service(Map<String, ScanException> failures, CountDownLatch release)
            throws Exception {
        Path db = Files.createTempFile("edra-test", ".db");
        db.toFile().deleteOnExit();
        EolDatabase eol = new EolDatabase(Map.of("CISCO2911", SupportStatus.END_OF_SUPPORT,
                "C9300-", SupportStatus.SUPPORTED));
        return new ScanService(new DeviceRepository("jdbc:sqlite:" + db),
                new FakeCollector(failures, release), new CiscoConfigParser(),
                List.of(new TelnetRule(), new SshVersionRule()), new EosMatcher(eol),
                new RiskScorer(), new CsvExporter(), 2);
    }

    private static ScanResult resultFor(ScanSession session, Device device) {
        return session.results().stream().filter(r -> r.device().equals(device)).findFirst().orElseThrow();
    }

    private static void waitUntilFinished(ScanSession session) throws InterruptedException {
        long deadline = System.currentTimeMillis() + 5_000;
        while (!session.isFinished() && System.currentTimeMillis() < deadline) {
            Thread.sleep(10);
        }
        assertTrue(session.isFinished(), "scan did not finish within 5 seconds");
    }

    /** Returns a hardened, supported device, or throws the failure configured for its hostname. */
    private static final class FakeCollector extends CollectorService {

        private final Map<String, ScanException> failures;
        private final CountDownLatch release;

        FakeCollector(Map<String, ScanException> failures, CountDownLatch release) throws Exception {
            super(credentials(), 1, 1, Duration.ZERO);
            this.failures = failures;
            this.release = release;
        }

        @Override
        DeviceSnapshot runCommands(Device device, String username, char[] password,
                                   Consumer<ScanState> stateChanged) throws ScanException {
            try {
                release.await();
            } catch (InterruptedException e) {
                throw new ConnectionException("stopped");
            }
            if (failures.containsKey(device.hostname())) {
                throw failures.get(device.hostname());
            }
            return new DeviceSnapshot("", "PID: C9300-24T , VID: V01", HARDENED, "");
        }

        private static CredentialStore credentials() throws Exception {
            Path file = Files.createTempFile("credentials", ".properties");
            file.toFile().deleteOnExit();
            return new CredentialStore(Files.writeString(file, "lab.username=a\nlab.password=b\n"));
        }
    }
}