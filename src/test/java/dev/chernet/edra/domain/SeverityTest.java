package dev.chernet.edra.domain;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertTrue;

class SeverityTest {

    @Test
    void higherSeverityIsWorthMorePoints() {
        assertTrue(Severity.CRITICAL.points() > Severity.HIGH.points());
        assertTrue(Severity.HIGH.points() > Severity.MEDIUM.points());
        assertTrue(Severity.MEDIUM.points() > Severity.LOW.points());
        assertTrue(Severity.LOW.points() > 0);
    }
}