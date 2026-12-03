package dev.chernet.edra.domain;

import java.util.regex.Pattern;

/**
 * A router or switch in the owner's inventory. Devices are identified by hostname, and only the
 * scan state changes after a device is created.
 */
public final class Device {

    private static final Pattern IPV4 =
            Pattern.compile("((25[0-5]|2[0-4]\\d|1\\d\\d|[1-9]?\\d)\\.){3}(25[0-5]|2[0-4]\\d|1\\d\\d|[1-9]?\\d)");
    private static final int MAX_HOSTNAME = 63;
    private static final int MAX_EXPOSURE = 2;

    private final String hostname;
    private final String address;
    private final String credentialRef;
    private final int exposure;
    // Set by a scan worker thread and read by the UI thread.
    private volatile ScanState state = ScanState.QUEUED;

    /**
     * Creates a device after validating every field.
     *
     * @param credentialRef the name of the stored credentials used to log in to this device
     * @param exposure 0 = internal only, 1 = reachable from guest or partner networks, 2 = internet-facing
     */
    public Device(String hostname, String address, String credentialRef, int exposure) {
        if (hostname == null || hostname.isBlank()) {
            throw new IllegalArgumentException("hostname is required");
        }
        if (hostname.strip().length() > MAX_HOSTNAME) {
            throw new IllegalArgumentException("hostname must be at most " + MAX_HOSTNAME + " characters");
        }
        if (address == null || !IPV4.matcher(address.strip()).matches()) {
            throw new IllegalArgumentException("invalid IPv4 address: " + address);
        }
        if (credentialRef == null || credentialRef.isBlank()) {
            throw new IllegalArgumentException("credential reference is required");
        }
        if (exposure < 0 || exposure > MAX_EXPOSURE) {
            throw new IllegalArgumentException("exposure must be 0-" + MAX_EXPOSURE + ": " + exposure);
        }
        this.hostname = hostname.strip();
        this.address = address.strip();
        this.credentialRef = credentialRef.strip();
        this.exposure = exposure;
    }

    public String hostname() {
        return hostname;
    }

    public String address() {
        return address;
    }

    public String credentialRef() {
        return credentialRef;
    }

    public int exposure() {
        return exposure;
    }

    /** Returns where this device currently is in the scan lifecycle (Figure A4). */
    public ScanState state() {
        return state;
    }

    /** Moves this device to a new scan state. */
    public void setState(ScanState state) {
        this.state = state;
    }

    // Equality uses the hostname only, so a device keeps working as a map key while its state changes.
    @Override
    public boolean equals(Object other) {
        return other instanceof Device device && hostname.equals(device.hostname);
    }

    @Override
    public int hashCode() {
        return hostname.hashCode();
    }

    @Override
    public String toString() {
        return hostname + " (" + address + ")";
    }
}