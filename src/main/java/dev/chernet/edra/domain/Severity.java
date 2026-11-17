package dev.chernet.edra.domain;

/** How serious a finding is; each level carries the points it adds to a device's risk score. */
public enum Severity {
    CRITICAL(40),
    HIGH(20),
    MEDIUM(10),
    LOW(5);

    private final int points;

    Severity(int points) {
        this.points = points;
    }

    /** Returns the points this severity adds to a device's risk score. */
    public int points() {
        return points;
    }
}
