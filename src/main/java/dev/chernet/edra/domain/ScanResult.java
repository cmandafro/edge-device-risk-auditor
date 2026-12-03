package dev.chernet.edra.domain;

import java.util.List;

/** The outcome of scanning one device. The grade is null when the device could not be scanned. */
public record ScanResult(Device device, SupportStatus status, List<Finding> findings, int score, Grade grade) {

    /** Copies the findings so the result cannot change after it is created. */
    public ScanResult {
        findings = List.copyOf(findings);
    }

    /** Creates a result for a device that was never reached, so nothing could be checked. */
    public static ScanResult unscanned(Device device) {
        return new ScanResult(device, SupportStatus.UNKNOWN, List.of(), 0, null);
    }
}