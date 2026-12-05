package dev.chernet.edra.service;

import dev.chernet.edra.domain.Finding;
import dev.chernet.edra.domain.Grade;
import dev.chernet.edra.domain.Severity;
import dev.chernet.edra.domain.SupportStatus;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;

class RiskScorerTest {

    private final RiskScorer scorer = new RiskScorer();

    @Test
    void onlyFailedFindingsAddPoints() {
        List<Finding> findings = List.of(
                new Finding("Telnet", Severity.CRITICAL, false, "fix"),
                new Finding("SSH v2", Severity.HIGH, true, ""),
                new Finding("Logging", Severity.LOW, false, "fix"));
        assertEquals(45, scorer.score(SupportStatus.SUPPORTED, findings, 0));
    }

    @Test
    void unknownSupportAndExposureAddPoints() {
        assertEquals(10, scorer.score(SupportStatus.UNKNOWN, List.of(), 0));
        assertEquals(20, scorer.score(SupportStatus.SUPPORTED, List.of(), 2));
    }

    @Test
    void scoreIsCappedAt100() {
        Finding critical = new Finding("Critical", Severity.CRITICAL, false, "fix");
        assertEquals(100, scorer.score(SupportStatus.UNKNOWN, List.of(critical, critical, critical), 2));
    }

    @Test
    void hardenedSupportedInternalDeviceGetsAnA() {
        Finding passed = new Finding("SSH v2", Severity.HIGH, true, "");
        int score = scorer.score(SupportStatus.SUPPORTED, List.of(passed), 0);
        assertEquals(Grade.A, scorer.grade(score));
    }
}