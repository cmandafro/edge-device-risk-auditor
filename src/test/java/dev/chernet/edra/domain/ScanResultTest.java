package dev.chernet.edra.domain;

import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

class ScanResultTest {

    private final Device device = new Device("R1", "10.0.0.1", "lab", 0);

    @Test
    void unscannedResultHasUnknownStatusAndNoGrade() {
        ScanResult result = ScanResult.unscanned(device);
        assertEquals(SupportStatus.UNKNOWN, result.status());
        assertEquals(0, result.findings().size());
        assertNull(result.grade());
    }

    @Test
    void laterChangesToTheFindingsListDoNotAffectTheResult() {
        List<Finding> findings = new ArrayList<>();
        ScanResult result = new ScanResult(device, SupportStatus.SUPPORTED, findings, 0, Grade.A);
        findings.add(new Finding("Telnet", Severity.CRITICAL, false, "transport input ssh"));
        assertEquals(0, result.findings().size());
    }
}