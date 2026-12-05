package dev.chernet.edra.infrastructure;

import dev.chernet.edra.domain.Finding;
import dev.chernet.edra.domain.ScanResult;

import java.io.IOException;
import java.io.Writer;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Comparator;
import java.util.List;
import java.util.stream.Collectors;

/** Exports results as a CSV fix plan, one row per device, ordered from highest risk to lowest. */
public class CsvExporter implements Exporter {

    private static final String HEADER =
            "Hostname,Address,Scan state,Grade,Score,Support status,Failed checks,Fixes";

    @Override
    public void export(List<ScanResult> results, Path file) throws IOException {
        List<ScanResult> ranked = results.stream()
                .sorted(Comparator.comparingInt(ScanResult::score).reversed())
                .toList();
        try (Writer writer = Files.newBufferedWriter(file)) {
            writer.write(HEADER + "\n");
            for (ScanResult result : ranked) {
                writer.write(row(result) + "\n");
            }
        }
    }

    private static String row(ScanResult result) {
        List<Finding> failed = result.findings().stream().filter(finding -> !finding.passed()).toList();
        return String.join(",",
                cell(result.device().hostname()),
                cell(result.device().address()),
                cell(result.device().state().name()),
                cell(result.grade() == null ? "-" : result.grade().name()),
                cell(String.valueOf(result.score())),
                cell(result.status().name()),
                cell(failed.stream().map(Finding::ruleName).collect(Collectors.joining("; "))),
                cell(failed.stream().map(Finding::remediation).collect(Collectors.joining("\n"))));
    }

    // Quotes a value when it contains commas, quotes, or line breaks. A leading =, +, -, or @ is
    // prefixed with an apostrophe so a spreadsheet never runs a cell as a formula (CSV injection).
    static String cell(String value) {
        String safe = !value.isEmpty() && "=+-@".indexOf(value.charAt(0)) >= 0 ? "'" + value : value;
        if (safe.contains(",") || safe.contains("\"") || safe.contains("\n")) {
            return "\"" + safe.replace("\"", "\"\"") + "\"";
        }
        return safe;
    }
}