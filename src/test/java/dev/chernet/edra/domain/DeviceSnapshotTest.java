package dev.chernet.edra.domain;

import org.junit.jupiter.api.Test;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;

class DeviceSnapshotTest {

    @Test
    void modelComesFromTheFirstPidLine() {
        String inventory = """
                NAME: "CISCO2911/K9 chassis", DESCR: "CISCO2911/K9 chassis, Hw Serial#: FTX1234, Hw Revision: 1.0"
                PID: CISCO2911/K9      , VID: V07 , SN: FTX1234ABCD

                NAME: "PVDM3-32 on Slot 0", DESCR: "PVDMIII DSP SIMM with two DSPs"
                PID: PVDM3-32          , VID: V01 , SN: FOC5678
                """;
        assertEquals(Optional.of("CISCO2911/K9"), snapshot(inventory).model());
    }

    @Test
    void missingPidGivesNoModel() {
        assertEquals(Optional.empty(), snapshot("% Invalid input detected").model());
    }

    private static DeviceSnapshot snapshot(String inventory) {
        return new DeviceSnapshot("", inventory, "", "");
    }
}