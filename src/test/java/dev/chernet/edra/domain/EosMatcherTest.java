package dev.chernet.edra.domain;

import dev.chernet.edra.infrastructure.EolDatabase;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class EosMatcherTest {

    private final EosMatcher matcher = new EosMatcher(new EolDatabase(Map.of(
            "CISCO2911", SupportStatus.END_OF_SUPPORT,
            "C9300-", SupportStatus.SUPPORTED)));

    @Test
    void unsupportedModelGivesAFailedCriticalFinding() {
        List<Finding> findings = matcher.match(snapshotOf("CISCO2911/K9"));
        assertEquals(1, findings.size());
        assertFalse(findings.get(0).passed());
        assertEquals(Severity.CRITICAL, findings.get(0).severity());
        assertTrue(findings.get(0).ruleName().contains("CISCO2911/K9"));
    }

    @Test
    void supportedModelGivesAPassedFinding() {
        assertTrue(matcher.match(snapshotOf("C9300-24T")).get(0).passed());
    }

    @Test
    void unknownModelGivesNoFindingAndUnknownStatus() {
        DeviceSnapshot snapshot = snapshotOf("ISR1111-8P");
        assertTrue(matcher.match(snapshot).isEmpty());
        assertEquals(SupportStatus.UNKNOWN, matcher.statusOf(snapshot));
    }

    private static DeviceSnapshot snapshotOf(String pid) {
        return new DeviceSnapshot("", "PID: " + pid + " , VID: V01 , SN: X1", "", "");
    }
}