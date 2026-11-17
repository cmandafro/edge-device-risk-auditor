package dev.chernet.edra.domain;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ScanStateTest {

    @Test
    void finalStatesReportFinal() {
        assertTrue(ScanState.COMPLETE.isFinal());
        assertTrue(ScanState.PARTIAL.isFinal());
        assertTrue(ScanState.UNREACHABLE.isFinal());
        assertTrue(ScanState.FAILED.isFinal());
    }

    @Test
    void activeStatesReportNotFinal() {
        assertFalse(ScanState.QUEUED.isFinal());
        assertFalse(ScanState.CONNECTING.isFinal());
        assertFalse(ScanState.RETRYING.isFinal());
        assertFalse(ScanState.COLLECTING.isFinal());
        assertFalse(ScanState.ANALYZING.isFinal());
    }
}
