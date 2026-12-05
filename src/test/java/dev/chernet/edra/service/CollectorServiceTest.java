package dev.chernet.edra.service;

import dev.chernet.edra.domain.Device;
import dev.chernet.edra.domain.DeviceSnapshot;
import dev.chernet.edra.domain.ScanState;
import dev.chernet.edra.infrastructure.AuthException;
import dev.chernet.edra.infrastructure.ConnectionException;
import dev.chernet.edra.infrastructure.CredentialStore;
import dev.chernet.edra.infrastructure.ScanException;
import org.junit.jupiter.api.Test;

import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class CollectorServiceTest {

    private final Device device = new Device("R1", "10.0.0.1", "lab", 0);
    private final List<ScanState> states = new ArrayList<>();

    @Test
    void connectionFailuresAreRetriedUntilOneSucceeds() throws Exception {
        FakeCollector collector = new FakeCollector(2, null);
        collector.collect(device, states::add);
        assertEquals(3, collector.calls);
        assertEquals(List.of(ScanState.CONNECTING, ScanState.RETRYING, ScanState.RETRYING), states);
    }

    @Test
    void unreachableDeviceFailsAfterMaxAttempts() throws Exception {
        FakeCollector collector = new FakeCollector(99, null);
        assertThrows(ConnectionException.class, () -> collector.collect(device, states::add));
        assertEquals(3, collector.calls);
    }

    @Test
    void rejectedLoginIsNeverRetried() throws Exception {
        FakeCollector collector = new FakeCollector(0, new AuthException("rejected"));
        assertThrows(AuthException.class, () -> collector.collect(device, states::add));
        assertEquals(1, collector.calls);
    }

    /** Fails with a connection error a set number of times, or always with the given exception. */
    private static final class FakeCollector extends CollectorService {

        private final int failures;
        private final ScanException alwaysThrow;
        private int calls;

        FakeCollector(int failures, ScanException alwaysThrow) throws Exception {
            super(credentials(), 1, 3, Duration.ZERO);
            this.failures = failures;
            this.alwaysThrow = alwaysThrow;
        }

        @Override
        DeviceSnapshot runCommands(Device device, String username, char[] password,
                                   Consumer<ScanState> stateChanged) throws ScanException {
            calls++;
            if (alwaysThrow != null) {
                throw alwaysThrow;
            }
            if (calls <= failures) {
                throw new ConnectionException("timed out");
            }
            return new DeviceSnapshot("", "", "", "");
        }

        private static CredentialStore credentials() throws Exception {
            Path file = Files.createTempFile("credentials", ".properties");
            file.toFile().deleteOnExit();
            return new CredentialStore(Files.writeString(file, "lab.username=a\nlab.password=b\n"));
        }
    }
}