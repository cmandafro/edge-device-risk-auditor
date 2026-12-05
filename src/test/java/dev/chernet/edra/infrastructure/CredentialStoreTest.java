package dev.chernet.edra.infrastructure;

import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class CredentialStoreTest {

    @Test
    void savedLoginIsReturnedByReference() throws Exception {
        CredentialStore store = new CredentialStore(file("lab.username=auditor\nlab.password=S3cret!\n"));
        assertEquals("auditor", store.usernameFor("lab"));
        assertEquals("S3cret!", new String(store.passwordFor("lab")));
    }

    @Test
    void unknownReferenceIsAnAuthProblem() throws Exception {
        CredentialStore store = new CredentialStore(file("lab.username=auditor\n"));
        assertThrows(AuthException.class, () -> store.usernameFor("branch"));
        assertThrows(AuthException.class, () -> store.passwordFor("lab"));
    }

    @Test
    void missingFileIsReported() {
        assertThrows(IOException.class, () -> new CredentialStore(Path.of("no-such-dir", "credentials.properties")));
    }

    private static Path file(String content) throws IOException {
        Path file = Files.createTempFile("credentials", ".properties");
        file.toFile().deleteOnExit();
        return Files.writeString(file, content);
    }
}