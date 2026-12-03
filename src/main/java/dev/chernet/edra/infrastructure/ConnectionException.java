package dev.chernet.edra.infrastructure;

/** The device could not be reached or the session dropped; worth retrying. */
public class ConnectionException extends ScanException {

    public ConnectionException(String message) {
        super(message);
    }

    public ConnectionException(String message, Throwable cause) {
        super(message, cause);
    }
}