package dev.chernet.edra.infrastructure;

import java.io.IOException;
import java.io.Reader;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Properties;

/**
 * Device logins kept in a properties file outside the project folder, such as
 * ~/.edra/credentials.properties, so they can never be committed to Git. Each credential
 * reference has two lines, for example "lab.username=auditor" and "lab.password=...".
 */
public class CredentialStore {

    private final Properties logins = new Properties();

    /** Reads the credentials file; throws if it is missing so a scan can tell the owner to create it. */
    public CredentialStore(Path file) throws IOException {
        try (Reader reader = Files.newBufferedReader(file)) {
            logins.load(reader);
        }
    }

    /** Returns the username stored under the reference, such as "lab". */
    public String usernameFor(String credentialRef) throws AuthException {
        return lookup(credentialRef, "username");
    }

    /**
     * Returns the password as a char array, so the caller can wipe it from memory once it is used,
     * which a String would not allow.
     */
    public char[] passwordFor(String credentialRef) throws AuthException {
        return lookup(credentialRef, "password").toCharArray();
    }

    private String lookup(String credentialRef, String field) throws AuthException {
        String value = logins.getProperty(credentialRef + "." + field);
        if (value == null || value.isBlank()) {
            throw new AuthException("no " + field + " saved for credentials '" + credentialRef + "'");
        }
        return value;
    }
}