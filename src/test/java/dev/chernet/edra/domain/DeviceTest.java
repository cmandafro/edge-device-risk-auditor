package dev.chernet.edra.domain;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class DeviceTest {

    @Test
    void validDeviceIsCreatedWithTrimmedFieldsAndQueuedState() {
        Device device = new Device(" R1 ", "192.168.10.1 ", "lab", 0);
        assertEquals("R1", device.hostname());
        assertEquals("192.168.10.1", device.address());
        assertEquals(ScanState.QUEUED, device.state());
    }

    @Test
    void invalidAddressesAreRejected() {
        assertThrows(IllegalArgumentException.class, () -> new Device("R1", "192.168.10.300", "lab", 0));
        assertThrows(IllegalArgumentException.class, () -> new Device("R1", "192.168.10", "lab", 0));
        assertThrows(IllegalArgumentException.class, () -> new Device("R1", "router.local", "lab", 0));
        assertThrows(IllegalArgumentException.class, () -> new Device("R1", null, "lab", 0));
    }

    @Test
    void blankOrLongHostnamesAreRejected() {
        assertThrows(IllegalArgumentException.class, () -> new Device(" ", "10.0.0.1", "lab", 0));
        assertThrows(IllegalArgumentException.class, () -> new Device("R".repeat(64), "10.0.0.1", "lab", 0));
    }

    @Test
    void exposureOutsideRangeIsRejected() {
        assertThrows(IllegalArgumentException.class, () -> new Device("R1", "10.0.0.1", "lab", -1));
        assertThrows(IllegalArgumentException.class, () -> new Device("R1", "10.0.0.1", "lab", 3));
    }

    @Test
    void devicesWithTheSameHostnameAreEqualWhateverTheirState() {
        Device first = new Device("R1", "10.0.0.1", "lab", 0);
        Device second = new Device("R1", "10.0.0.2", "lab", 1);
        second.setState(ScanState.COMPLETE);
        assertEquals(first, second);
        assertEquals(first.hashCode(), second.hashCode());
    }
}