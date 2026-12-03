package dev.chernet.edra.infrastructure;

/** Command output did not match what the parser expected. */
public class ParseException extends ScanException {

    public ParseException(String message) {
        super(message);
    }

    public ParseException(String message, Throwable cause) {
        super(message, cause);
    }
}