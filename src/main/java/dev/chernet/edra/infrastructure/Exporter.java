package dev.chernet.edra.infrastructure;

import dev.chernet.edra.domain.ScanResult;

import java.io.IOException;
import java.nio.file.Path;
import java.util.List;

/** Writes scan results to a file the owner can open in another program. */
public interface Exporter {

    /** Writes the results to the file, replacing it if it already exists. */
    void export(List<ScanResult> results, Path file) throws IOException;
}