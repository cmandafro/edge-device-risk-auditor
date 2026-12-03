package dev.chernet.edra.infrastructure;

/** Base class for problems that stop a device scan; each subclass maps to one recovery decision. */
public class ScanException extends Exception {

    public ScanException(String message) {
        super(message);
    }

    public ScanException(String message, Throwable cause) {
        super(message, cause);
    }
}