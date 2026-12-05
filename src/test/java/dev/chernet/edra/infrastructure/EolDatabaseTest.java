package dev.chernet.edra.infrastructure;

import dev.chernet.edra.domain.SupportStatus;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.time.LocalDate;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;

class EolDatabaseTest {

    // Dates from Cisco's 2900 Series bulletin (EOL11158).
    private static final EolDatabase.EolEntry ISR2900 = new EolDatabase.EolEntry(
            "CISCO2911", "2017-12-09", "2020-12-09", "2020-12-08", "2022-12-31", "test");

    @Test
    void statusFollowsEachMilestoneTheDayAfterItsDate() {
        assertEquals(SupportStatus.SUPPORTED, EolDatabase.statusOn(ISR2900, LocalDate.of(2017, 12, 9)));
        assertEquals(SupportStatus.END_OF_SALE, EolDatabase.statusOn(ISR2900, LocalDate.of(2017, 12, 10)));
        assertEquals(SupportStatus.END_OF_VULN_SUPPORT, EolDatabase.statusOn(ISR2900, LocalDate.of(2021, 6, 1)));
        assertEquals(SupportStatus.END_OF_VULN_SUPPORT, EolDatabase.statusOn(ISR2900, LocalDate.of(2022, 12, 31)));
        assertEquals(SupportStatus.END_OF_SUPPORT, EolDatabase.statusOn(ISR2900, LocalDate.of(2023, 1, 1)));
    }

    @Test
    void missingDatesMeanTheMilestoneHasNotBeenAnnounced() {
        EolDatabase.EolEntry current = new EolDatabase.EolEntry("C9300-", null, null, null, null, "test");
        assertEquals(SupportStatus.SUPPORTED, EolDatabase.statusOn(current, LocalDate.of(2026, 12, 5)));
    }

    @Test
    void longestMatchingPrefixWins() {
        EolDatabase database = new EolDatabase(Map.of(
                "WS-C3850-", SupportStatus.END_OF_SUPPORT,
                "WS-C3850-24S", SupportStatus.END_OF_SW_MAINTENANCE));
        assertEquals(SupportStatus.END_OF_SUPPORT, database.statusFor("WS-C3850-24T-S"));
        assertEquals(SupportStatus.END_OF_SW_MAINTENANCE, database.statusFor("WS-C3850-24S-E"));
    }

    @Test
    void unknownOrMissingModelsAreUnknown() {
        EolDatabase database = new EolDatabase(Map.of("CISCO2911", SupportStatus.END_OF_SUPPORT));
        assertEquals(SupportStatus.UNKNOWN, database.statusFor("C8200-1N-4T"));
        assertEquals(SupportStatus.UNKNOWN, database.statusFor(null));
        assertEquals(SupportStatus.UNKNOWN, EolDatabase.empty().statusFor("CISCO2911/K9"));
    }

    @Test
    void bundledDataCoversTheLabModels() throws IOException {
        EolDatabase database = EolDatabase.loadBundled(LocalDate.of(2026, 12, 5));
        assertEquals(SupportStatus.END_OF_SUPPORT, database.statusFor("CISCO2911/K9"));
        assertEquals(SupportStatus.END_OF_SW_MAINTENANCE, database.statusFor("ISR4331/K9"));
        assertEquals(SupportStatus.END_OF_SUPPORT, database.statusFor("WS-C3850-24T-S"));
        assertEquals(SupportStatus.END_OF_SUPPORT, database.statusFor("WS-C3560X-24T-L"));
    }
}