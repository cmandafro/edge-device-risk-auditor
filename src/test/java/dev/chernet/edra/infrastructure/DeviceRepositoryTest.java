package dev.chernet.edra.infrastructure;

import dev.chernet.edra.domain.Device;
import dev.chernet.edra.domain.ScanResult;
import org.junit.jupiter.api.Test;

import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.SQLException;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class DeviceRepositoryTest {

    @Test
    void savedDevicesAreReturnedInHostnameOrder() throws Exception {
        try (DeviceRepository repository = openTemporary()) {
            repository.save(new Device("SW1", "10.0.0.2", "lab", 0));
            repository.save(new Device("R1", "10.0.0.1", "lab", 2));
            List<Device> devices = repository.findAll();
            assertEquals(List.of("R1", "SW1"), devices.stream().map(Device::hostname).toList());
            assertEquals(2, devices.get(0).exposure());
        }
    }

    @Test
    void duplicateHostnameIsRejected() throws Exception {
        try (DeviceRepository repository = openTemporary()) {
            repository.save(new Device("R1", "10.0.0.1", "lab", 0));
            assertThrows(SQLException.class, () -> repository.save(new Device("R1", "10.0.0.9", "lab", 0)));
        }
    }

    @Test
    void resultOfAnUnreachableDeviceCanBeSaved() throws Exception {
        try (DeviceRepository repository = openTemporary()) {
            repository.saveResult(ScanResult.unscanned(new Device("R1", "10.0.0.1", "lab", 0)));
        }
    }

    private static DeviceRepository openTemporary() throws Exception {
        Path file = Files.createTempFile("edra-test", ".db");
        file.toFile().deleteOnExit();
        return new DeviceRepository("jdbc:sqlite:" + file);
    }
}