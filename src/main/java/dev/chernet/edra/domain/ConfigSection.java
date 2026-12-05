package dev.chernet.edra.domain;

import java.util.List;

/**
 * One top-level command from a running configuration together with the indented lines under it,
 * such as "line vty 0 4" and its "transport input ssh" line.
 */
public record ConfigSection(String header, List<String> lines) {

    /** Copies the lines so the section cannot change after parsing. */
    public ConfigSection {
        lines = List.copyOf(lines);
    }

    /** Returns true if any line in this section starts with the given text. */
    public boolean hasLine(String prefix) {
        return lines.stream().anyMatch(line -> line.startsWith(prefix));
    }
}