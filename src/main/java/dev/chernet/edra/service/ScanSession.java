package dev.chernet.edra.service;

import dev.chernet.edra.domain.Device;
import dev.chernet.edra.domain.ScanResult;

import java.time.Instant;
import java.util.List;
import java.util.concurrent.ConcurrentHashMap;

/** One run of a scan across a set of devices, collecting each device's result as it finishes. */
public class ScanSession {

    private final Instant startedAt = Instant.now();
    // Worker threads record results at the same time, so the map must be thread-safe.
    private final ConcurrentHashMap<Device, ScanResult> results = new ConcurrentHashMap<>();
    private final int deviceCount;

    public ScanSession(int deviceCount) {
        this.deviceCount = deviceCount;
    }

    public Instant startedAt() {
        return startedAt;
    }

    /** Stores a device's result, replacing any earlier one for the same device. */
    public void record(ScanResult result) {
        results.put(result.device(), result);
    }

    /** Returns a snapshot of the results recorded so far. */
    public List<ScanResult> results() {
        return List.copyOf(results.values());
    }

    /** Returns true once every device in the scan has a result. */
    public boolean isFinished() {
        return results.size() == deviceCount;
    }

    /** Returns the mean score of the devices that were graded, or 0 if none were. */
    public double averageScore() {
        return results.values().stream()
                .filter(result -> result.grade() != null)
                .mapToInt(ScanResult::score)
                .average()
                .orElse(0);
    }
}