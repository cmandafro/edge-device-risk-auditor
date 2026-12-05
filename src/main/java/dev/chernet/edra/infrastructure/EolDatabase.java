package dev.chernet.edra.infrastructure;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import dev.chernet.edra.domain.SupportStatus;

import java.io.IOException;
import java.io.InputStream;
import java.time.LocalDate;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Cisco end-of-life milestones for each model family, turned into a support status for a given date.
 * The data comes from eol.json, where each entry cites the Cisco bulletin its dates were taken from.
 */
public class EolDatabase {

    private static final String RESOURCE = "/eol.json";

    private final HashMap<String, SupportStatus> entries;

    /** Creates a database from statuses already worked out, keyed by model prefix. */
    public EolDatabase(Map<String, SupportStatus> entries) {
        this.entries = new HashMap<>(entries);
    }

    /** Loads the eol.json file packaged with the application and evaluates it for the given date. */
    public static EolDatabase loadBundled(LocalDate today) throws IOException {
        try (InputStream in = EolDatabase.class.getResourceAsStream(RESOURCE)) {
            if (in == null) {
                throw new IOException("end-of-life data not found: " + RESOURCE);
            }
            return load(in, today);
        }
    }

    /** Reads end-of-life entries from JSON and works out each model family's status on the given date. */
    public static EolDatabase load(InputStream json, LocalDate today) throws IOException {
        List<EolEntry> list = new ObjectMapper().readValue(json, new TypeReference<List<EolEntry>>() { });
        Map<String, SupportStatus> statuses = new HashMap<>();
        for (EolEntry entry : list) {
            statuses.put(entry.modelPrefix(), statusOn(entry, today));
        }
        return new EolDatabase(statuses);
    }

    /** Returns a database with no entries, used when eol.json cannot be read so every model is UNKNOWN. */
    public static EolDatabase empty() {
        return new EolDatabase(Map.of());
    }

    /**
     * Returns the status of the model family whose prefix best matches the product ID, such as
     * "WS-C3850-" for "WS-C3850-24T-S", or UNKNOWN when no entry matches.
     */
    public SupportStatus statusFor(String model) {
        if (model == null) {
            return SupportStatus.UNKNOWN;
        }
        String best = null;
        for (String prefix : entries.keySet()) {
            if (model.startsWith(prefix) && (best == null || prefix.length() > best.length())) {
                best = prefix;
            }
        }
        return best == null ? SupportStatus.UNKNOWN : entries.get(best);
    }

    // Each milestone date is the last day it still applies, so a status starts the day after.
    // Milestones are checked from the most serious down, since Cisco dates can overlap.
    static SupportStatus statusOn(EolEntry entry, LocalDate today) {
        if (isPast(entry.endOfSupport(), today)) {
            return SupportStatus.END_OF_SUPPORT;
        }
        if (isPast(entry.endOfVulnSupport(), today)) {
            return SupportStatus.END_OF_VULN_SUPPORT;
        }
        if (isPast(entry.endOfSwMaintenance(), today)) {
            return SupportStatus.END_OF_SW_MAINTENANCE;
        }
        if (isPast(entry.endOfSale(), today)) {
            return SupportStatus.END_OF_SALE;
        }
        return SupportStatus.SUPPORTED;
    }

    // A missing date means Cisco has not announced that milestone yet.
    private static boolean isPast(String date, LocalDate today) {
        return date != null && today.isAfter(LocalDate.parse(date));
    }

    /** One entry in eol.json; dates are ISO strings such as "2022-12-31". */
    record EolEntry(String modelPrefix, String endOfSale, String endOfSwMaintenance,
                    String endOfVulnSupport, String endOfSupport, String source) {
    }
}