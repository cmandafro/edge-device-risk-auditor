package dev.chernet.edra.infrastructure;

import dev.chernet.edra.domain.Device;
import dev.chernet.edra.domain.Finding;
import dev.chernet.edra.domain.Grade;
import dev.chernet.edra.domain.ScanResult;
import dev.chernet.edra.domain.ScanState;
import dev.chernet.edra.domain.Severity;
import dev.chernet.edra.domain.SupportStatus;
import org.junit.jupiter.api.Test;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class CsvExporterTest {

    @Test
    void rowsAreRankedHighestRiskFirstWithOnlyFailedChecks() throws Exception {
        Device safe = new Device("SW1", "10.0.0.2", "lab", 0);
        Device risky = new Device("R1", "10.0.0.1", "lab", 0);
        safe.setState(ScanState.COMPLETE);
        risky.setState(ScanState.COMPLETE);
        List<ScanResult> results = List.of(
                new ScanResult(safe, SupportStatus.SUPPORTED, List.of(), 0, Grade.A),
                new ScanResult(risky, SupportStatus.END_OF_SUPPORT, List.of(
                        new Finding("VTY lines accept SSH only", Severity.CRITICAL, false, "transport input ssh"),
                        new Finding("SSH version 2 enforced", Severity.HIGH, true, "")), 40, Grade.C));

        Path file = Files.createTempFile("fix-plan", ".csv");
        file.toFile().deleteOnExit();
        new CsvExporter().export(results, file);
        List<String> lines = Files.readAllLines(file);

        assertEquals("Hostname,Address,Scan state,Grade,Score,Support status,Failed checks,Fixes", lines.get(0));
        assertTrue(lines.get(1).startsWith("R1,10.0.0.1,COMPLETE,C,40,END_OF_SUPPORT,VTY lines accept SSH only"));
        assertTrue(lines.get(2).startsWith("SW1,"));
        assertTrue(lines.stream().noneMatch(line -> line.contains("SSH version 2 enforced")));
    }

    @Test
    void cellsAreQuotedAndFormulasNeutralized() {
        assertEquals("plain", CsvExporter.cell("plain"));
        assertEquals("\"a, b\"", CsvExporter.cell("a, b"));
        assertEquals("\"say \"\"hi\"\"\"", CsvExporter.cell("say \"hi\""));
        assertEquals("'=HYPERLINK(1)", CsvExporter.cell("=HYPERLINK(1)"));
    }
}