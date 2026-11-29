package edu.chronicle;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;
import static org.junit.jupiter.api.Assertions.*;

class RotationTest {
    @TempDir Path directory;
    private final Clock clock = Clock.fixed(Instant.parse("2026-01-02T03:04:05Z"), ZoneOffset.UTC);

    @Test void rotatesBeforeAppendAndPreservesThePreviousFile() throws Exception {
        Path file = directory.resolve("journal.txt");
        Files.writeString(file, "previous\n", StandardCharsets.UTF_8);
        Journal journal = new Journal(file, clock, 10);
        journal.add("new");
        assertEquals("previous\n", Files.readString(directory.resolve("journal.txt.1"), StandardCharsets.UTF_8));
        assertEquals(List.of("[2026-01-02T03:04:05Z] new"), journal.list());
    }

    @Test void oneArchiveRetentionReplacesOldArchiveOnNextRotation() throws Exception {
        Path file = directory.resolve("journal.txt");
        Journal journal = new Journal(file, clock, 1);
        journal.add("first");
        journal.add("second");
        journal.add("third");
        assertTrue(Files.readString(directory.resolve("journal.txt.1")).contains("second"));
        assertEquals(List.of("[2026-01-02T03:04:05Z] third"), journal.list());
    }

    @Test void doesNotRotateAtExactByteThreshold() throws Exception {
        Path file = directory.resolve("journal.txt");
        String entry = "[2026-01-02T03:04:05Z] Привет" + System.lineSeparator();
        long size = entry.getBytes(StandardCharsets.UTF_8).length;
        Journal journal = new Journal(file, clock, size * 2);
        journal.add("Привет");
        journal.add("Привет");
        assertEquals(size * 2, Files.size(file));
        assertFalse(Files.exists(directory.resolve("journal.txt.1")));
    }

    @Test void invalidInputDoesNotRotateOrModifyJournal() throws Exception {
        Path file = directory.resolve("journal.txt");
        Files.writeString(file, "original", StandardCharsets.UTF_8);
        Journal journal = new Journal(file, clock, 1);
        assertThrows(IllegalArgumentException.class, () -> journal.add(" "));
        assertEquals("original", Files.readString(file));
        assertFalse(Files.exists(directory.resolve("journal.txt.1")));
    }
}
