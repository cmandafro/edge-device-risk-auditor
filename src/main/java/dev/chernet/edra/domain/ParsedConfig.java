package dev.chernet.edra.domain;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/** A running configuration split into sections, kept in the order they appear on the device. */
public final class ParsedConfig {

    private final LinkedHashMap<String, ConfigSection> sections;

    /** Wraps the sections built by {@link CiscoConfigParser}. */
    public ParsedConfig(Map<String, ConfigSection> sections) {
        this.sections = new LinkedHashMap<>(sections);
    }

    /** Returns the section whose header matches exactly, such as "ip ssh version 2". */
    public Optional<ConfigSection> section(String header) {
        return Optional.ofNullable(sections.get(header));
    }

    /** Returns every section whose header starts with the prefix, such as all "line vty" blocks. */
    public List<ConfigSection> sectionsStartingWith(String prefix) {
        return sections.values().stream()
                .filter(section -> section.header().startsWith(prefix))
                .toList();
    }

    /** Returns true if no configuration was found, which usually means the collection failed. */
    public boolean isEmpty() {
        return sections.isEmpty();
    }
}