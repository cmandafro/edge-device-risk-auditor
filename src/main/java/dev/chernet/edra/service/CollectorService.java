package dev.chernet.edra.service;

import dev.chernet.edra.domain.Device;
import dev.chernet.edra.domain.DeviceSnapshot;
import dev.chernet.edra.domain.ScanState;
import dev.chernet.edra.infrastructure.AuthException;
import dev.chernet.edra.infrastructure.ConnectionException;
import dev.chernet.edra.infrastructure.CredentialStore;
import dev.chernet.edra.infrastructure.ScanException;
import net.schmizz.sshj.SSHClient;
import net.schmizz.sshj.connection.channel.direct.Session;
import net.schmizz.sshj.userauth.UserAuthException;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.Arrays;
import java.util.concurrent.TimeUnit;
import java.util.function.Consumer;

/**
 * Logs in to a device over SSH and collects the output of four read-only show commands. Connection
 * failures are retried with a growing delay; rejected logins are never retried (Figure A4).
 */
public class CollectorService {

    private final CredentialStore credentials;
    private final int timeoutSeconds;
    private final int maxAttempts;
    private final Duration retryDelay;

    /**
     * @param retryDelay the wait before the second attempt; each later attempt waits twice as long
     */
    public CollectorService(CredentialStore credentials, int timeoutSeconds, int maxAttempts,
                            Duration retryDelay) {
        this.credentials = credentials;
        this.timeoutSeconds = timeoutSeconds;
        this.maxAttempts = maxAttempts;
        this.retryDelay = retryDelay;
    }

    /**
     * Collects the device's show output, reporting CONNECTING, RETRYING, and COLLECTING as it goes.
     *
     * @throws ConnectionException if every attempt fails to reach the device
     * @throws AuthException if the device rejects the login or no credentials are saved for it
     */
    public DeviceSnapshot collect(Device device, Consumer<ScanState> stateChanged) throws ScanException {
        String username = credentials.usernameFor(device.credentialRef());
        char[] password = credentials.passwordFor(device.credentialRef());
        try {
            for (int attempt = 1; ; attempt++) {
                stateChanged.accept(attempt == 1 ? ScanState.CONNECTING : ScanState.RETRYING);
                try {
                    return runCommands(device, username, password, stateChanged);
                } catch (ConnectionException e) {
                    if (attempt >= maxAttempts) {
                        throw e;
                    }
                    pause(retryDelay.multipliedBy(1L << (attempt - 1)));
                }
            }
        } finally {
            Arrays.fill(password, '\0');
        }
    }
    /** Logs in once and runs "show version", throwing with the reason if the device cannot be used. */
    public void testLogin(Device device) throws ScanException {
        String username = credentials.usernameFor(device.credentialRef());
        char[] password = credentials.passwordFor(device.credentialRef());
        try {
            exec(device, username, password, "show version");
        } finally {
            Arrays.fill(password, '\0');
        }
    }
    // Overridden in tests so the retry logic can be checked without a real device.
    DeviceSnapshot runCommands(Device device, String username, char[] password,
                               Consumer<ScanState> stateChanged) throws ScanException {
        String version = exec(device, username, password, "show version");
        stateChanged.accept(ScanState.COLLECTING);
        String inventory = exec(device, username, password, "show inventory");
        String runningConfig = exec(device, username, password, "show running-config");
        String interfaceBrief = exec(device, username, password, "show ip interface brief");
        return new DeviceSnapshot(version, inventory, runningConfig, interfaceBrief);
    }

    // Each command opens its own connection, since IOS may close the connection after one exec request.
    // Hosts must already be in ~/.ssh/known_hosts, so the auditor never trusts a device it has not seen.
    private String exec(Device device, String username, char[] password, String command)
            throws ScanException {
        int timeoutMillis = timeoutSeconds * 1000;
        try (SSHClient ssh = new SSHClient()) {
            ssh.loadKnownHosts();
            ssh.setConnectTimeout(timeoutMillis);
            ssh.setTimeout(timeoutMillis);
            ssh.connect(device.address());
            // SSHJ wipes the array it receives, so it gets a copy and the original stays usable.
            ssh.authPassword(username, password.clone());
            try (Session session = ssh.startSession()) {
                Session.Command result = session.exec(command);
                String output = new String(result.getInputStream().readAllBytes(), StandardCharsets.UTF_8);
                result.join(timeoutSeconds, TimeUnit.SECONDS);
                // IOS answers an unsupported or unauthorized command with a line starting with "%".
                return output.strip().startsWith("%") ? "" : output;
            }
        } catch (UserAuthException e) {
            throw new AuthException(device.hostname() + " rejected the login", e);
        } catch (IOException e) {
            throw new ConnectionException(device.hostname() + ": " + e.getMessage(), e);
        }
    }

    private static void pause(Duration delay) throws ConnectionException {
        try {
            Thread.sleep(delay);
        } catch (InterruptedException e) {
            // Keep the interrupt so a stopped scan's thread pool can finish shutting down.
            Thread.currentThread().interrupt();
            throw new ConnectionException("scan stopped while waiting to retry");
        }
    }
}