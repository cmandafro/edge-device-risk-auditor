package dev.chernet.edra.infrastructure;

/** The device rejected the credentials; never retried, to avoid locking the account. */
public class AuthException extends ScanException {

    public AuthException(String message) {
        super(message);
    }

    public AuthException(String message, Throwable cause) {
        super(message, cause);
    }
}