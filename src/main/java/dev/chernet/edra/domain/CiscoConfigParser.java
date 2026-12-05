package dev.chernet.edra.domain;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Turns the text of "show running-config" into a {@link ParsedConfig}. A line with no leading
 * space starts a new section, and each indented line below it belongs to that section.
 */
public class CiscoConfigParser {

    /** Parses the configuration text; output with no configuration lines gives an empty result. */
    public ParsedConfig parse(String runningConfig) {
        Map<String, List<String>> sections = new LinkedHashMap<>();
        List<String> current = null;
        String bannerEnd = null;

        for (String raw : runningConfig.lines().toList()) {
            String line = raw.stripTrailing();

            // Banner text is free-form, so skip it until the closing delimiter instead of parsing it.
            if (bannerEnd != null) {
                if (line.contains(bannerEnd)) {
                    bannerEnd = null;
                }
                continue;
            }
            if (isNoise(line)) {
                continue;
            }
            if (Character.isWhitespace(line.charAt(0))) {
                if (current != null) {
                    current.add(line.strip());
                }
                continue;
            }
            current = sections.computeIfAbsent(line, header -> new ArrayList<>());
            if (line.startsWith("banner ")) {
                bannerEnd = openBannerDelimiter(line);
            }
        }

        Map<String, ConfigSection> result = new LinkedHashMap<>();
        sections.forEach((header, lines) -> result.put(header, new ConfigSection(header, lines)));
        return new ParsedConfig(result);
    }

    // Blank lines, "!" separators, and the lines IOS prints around the configuration itself.
    private static boolean isNoise(String line) {
        return line.isBlank()
                || line.startsWith("!")
                || line.equals("end")
                || line.startsWith("Building configuration")
                || line.startsWith("Current configuration");
    }

    // IOS shows banners as "banner motd ^C" followed by text and a closing "^C". Returns the
    // delimiter if the banner continues on later lines, or null if it opens and closes on this line.
    private static String openBannerDelimiter(String header) {
        String[] parts = header.split("\\s+", 3);
        if (parts.length < 3) {
            return null;
        }
        String text = parts[2];
        String delimiter = text.startsWith("^C") ? "^C" : text.substring(0, 1);
        boolean closedOnSameLine = text.indexOf(delimiter, delimiter.length()) >= 0;
        return closedOnSameLine ? null : delimiter;
    }
}