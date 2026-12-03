package dev.chernet.edra.domain;

/** Letter grade for a device, from A (lowest risk) to F, based on its 0-100 risk score. */
public enum Grade {
    A(10),
    B(25),
    C(45),
    D(70),
    F(100);

    private final int maxScore;

    Grade(int maxScore) {
        this.maxScore = maxScore;
    }

    /** Returns the grade whose band contains the score; throws if the score is outside 0-100. */
    public static Grade fromScore(int score) {
        if (score < 0 || score > 100) {
            throw new IllegalArgumentException("score must be 0-100: " + score);
        }
        for (Grade grade : values()) {
            if (score <= grade.maxScore) {
                return grade;
            }
        }
        // Unreachable: F covers everything up to 100.
        throw new IllegalStateException("no grade for score " + score);
    }
}