package dev.chernet.edra.service;

import dev.chernet.edra.domain.Finding;
import dev.chernet.edra.domain.Grade;
import dev.chernet.edra.domain.Severity;
import dev.chernet.edra.domain.SupportStatus;

import java.util.List;

/** Turns a device's findings, support status, and network exposure into a 0-100 risk score and grade. */
public class RiskScorer {

    private static final int MAX_SCORE = 100;
    private static final int POINTS_PER_EXPOSURE_LEVEL = 10;

    /**
     * Adds the points of every failed finding, plus MEDIUM points when the model's support status is
     * unknown (its patch level cannot be confirmed), plus 10 points per exposure level, capped at 100.
     */
    public int score(SupportStatus status, List<Finding> findings, int exposure) {
        int score = 0;
        for (Finding finding : findings) {
            if (!finding.passed()) {
                score += finding.severity().points();
            }
        }
        if (status == SupportStatus.UNKNOWN) {
            score += Severity.MEDIUM.points();
        }
        score += exposure * POINTS_PER_EXPOSURE_LEVEL;
        return Math.min(score, MAX_SCORE);
    }

    /** Returns the letter grade for a score. */
    public Grade grade(int score) {
        return Grade.fromScore(score);
    }
}