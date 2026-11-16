package dev.chernet.edra.domain;

/** The stages a device moves through during a scan (see Figure A4). */
public enum ScanState {
    QUEUED,
    CONNECTING,
    RETRYING,
    COLLECTING,
    ANALYZING,
    COMPLETE,
    PARTIAL,
    UNREACHABLE,
    FAILED;

    /** Returns true if the scan has stopped and this state won't change again. */
    public boolean isFinal() {
        return this == COMPLETE || this == PARTIAL || this == FAILED || this == UNREACHABLE;
    }
}
