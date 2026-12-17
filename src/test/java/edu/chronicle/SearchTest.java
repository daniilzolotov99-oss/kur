package edu.chronicle;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Clock;
import java.time.LocalDate;
import java.util.List;
import static org.junit.jupiter.api.Assertions.*;

class SearchTest {
    @TempDir Path directory;

    @Test void filtersByUtcDateIncludingBothBoundaries() throws Exception {
        Path file = directory.resolve("journal.txt");
        List<String> lines = List.of("[2026-01-01T23:59:59Z] before",
                "[2026-01-02T00:00:00Z] first", "[2026-01-02T23:59:59Z] last",
                "[2026-01-03T00:00:00Z] after");
        Files.write(file, lines, StandardCharsets.UTF_8);
        byte[] before = Files.readAllBytes(file);
        Journal journal = new Journal(file, Clock.systemUTC());
        assertEquals(lines.subList(1, 3), journal.search(LocalDate.of(2026, 1, 2)));
        assertArrayEquals(before, Files.readAllBytes(file));
        assertEquals(lines, journal.list());
    }

    @Test void missingJournalAndNoMatchesAreEmpty() throws Exception {
        Path file = directory.resolve("journal.txt");
        Journal journal = new Journal(file, Clock.systemUTC());
        assertTrue(journal.search(LocalDate.of(2026, 1, 2)).isEmpty());
        Files.writeString(file, "[2026-01-01T00:00:00Z] first\n", StandardCharsets.UTF_8);
        assertTrue(journal.search(LocalDate.of(2026, 1, 2)).isEmpty());
    }

    @Test void malformedEntryIsReportedWithoutChangingTheJournal() throws Exception {
        Path file = directory.resolve("journal.txt");
        Journal journal = new Journal(file, Clock.systemUTC());
        for (String invalid : List.of("not an entry", "[not-a-date] text")) {
            Files.writeString(file, invalid, StandardCharsets.UTF_8);
            assertThrows(java.io.IOException.class, () -> journal.search(LocalDate.of(2026, 1, 2)));
            assertEquals(invalid, Files.readString(file));
        }
    }
}
