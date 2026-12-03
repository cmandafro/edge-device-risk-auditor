package dev.chernet.edra.domain;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class GradeTest {

    @Test
    void scoresAtBandEdgesGetTheRightGrade() {
        assertEquals(Grade.A, Grade.fromScore(0));
        assertEquals(Grade.A, Grade.fromScore(10));
        assertEquals(Grade.B, Grade.fromScore(11));
        assertEquals(Grade.C, Grade.fromScore(45));
        assertEquals(Grade.D, Grade.fromScore(46));
        assertEquals(Grade.F, Grade.fromScore(100));
    }

    @Test
    void scoresOutsideRangeAreRejected() {
        assertThrows(IllegalArgumentException.class, () -> Grade.fromScore(-1));
        assertThrows(IllegalArgumentException.class, () -> Grade.fromScore(101));
    }
}