package edu.chronicle;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.ByteArrayOutputStream;
import java.io.PrintStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class LimitTest {
    @TempDir Path directory;
    private final Clock clock = Clock.fixed(Instant.parse("2026-01-02T03:04:05Z"), ZoneOffset.UTC);

    @Test void limitReturnsLastEntriesInFileOrder() throws Exception {
        Path file = directory.resolve("journal.txt");
        List<String> lines = List.of("Первая", "Вторая", "Третья");
        Files.write(file, lines, StandardCharsets.UTF_8);
        byte[] before = Files.readAllBytes(file);
        Journal journal = new Journal(file, clock);
        assertEquals(List.of("Вторая", "Третья"), journal.list(2));
        assertEquals(lines, journal.list());
        assertArrayEquals(before, Files.readAllBytes(file));
    }

    @Test void limitGreaterThanEntryCountReturnsAllEntries() throws Exception {
        Path file = directory.resolve("journal.txt");
        List<String> lines = List.of("Первая", "Вторая", "Третья");
        Files.write(file, lines, StandardCharsets.UTF_8);
        Journal journal = new Journal(file, clock);
        assertEquals(lines, journal.list(5));
    }

    @Test void emptyOrMissingJournalGivesEmptyResultWithoutCreatingFile() throws Exception {
        Path empty = directory.resolve("empty.txt");
        Files.write(empty, new byte[0]);
        assertTrue(new Journal(empty, clock).list(3).isEmpty());

        Path missing = directory.resolve("missing.txt");
        assertTrue(new Journal(missing, clock).list(3).isEmpty());
        assertFalse(Files.exists(missing));
    }

    @Test void limitIgnoresRotationArchive() throws Exception {
        Path file = directory.resolve("journal.txt");
        Files.write(file, List.of("Активная 1", "Активная 2"), StandardCharsets.UTF_8);
        Files.writeString(directory.resolve("journal.txt.1"), "Архивная\n", StandardCharsets.UTF_8);
        Journal journal = new Journal(file, clock);
        assertEquals(List.of("Активная 1", "Активная 2"), journal.list(2));
    }

    @Test void nonPositiveLimitIsRejected() throws Exception {
        Path file = directory.resolve("journal.txt");
        Files.write(file, List.of("Первая"), StandardCharsets.UTF_8);
        Journal journal = new Journal(file, clock);
        assertThrows(IllegalArgumentException.class, () -> journal.list(0));
        assertThrows(IllegalArgumentException.class, () -> journal.list(-1));
    }

    @Test void cliPrintsOnlyRequestedLastEntries() throws Exception {
        Path file = directory.resolve("journal.txt");
        Files.write(file, List.of("Первая", "Вторая", "Третья"), StandardCharsets.UTF_8);
        String limited = runCli(file, "list", "--limit", "2");
        assertEquals(String.join(System.lineSeparator(), "Вторая", "Третья") + System.lineSeparator(), limited);

        String all = runCli(file, "list");
        assertEquals(String.join(System.lineSeparator(), "Первая", "Вторая", "Третья") + System.lineSeparator(), all);
    }

    @Test void cliRejectsInvalidLimitValues() throws Exception {
        Path file = directory.resolve("journal.txt");
        Files.write(file, List.of("Первая"), StandardCharsets.UTF_8);
        List<String[]> invalid = List.of(
                new String[]{"list", "--limit"},
                new String[]{"list", "--limit", "0"},
                new String[]{"list", "--limit", "-3"},
                new String[]{"list", "--limit", "abc"},
                new String[]{"list", "--limit", "5", "extra"},
                new String[]{"list", "5"}
        );
        String previous = System.getProperty("chronicle.file");
        try {
            System.setProperty("chronicle.file", file.toString());
            for (String[] args : invalid) {
                assertThrows(IllegalArgumentException.class, () -> ChronicleCli.run(args), String.join(" ", args));
            }
        } finally {
            restoreFileProperty(previous);
        }
        assertEquals(List.of("Первая"), Files.readAllLines(file, StandardCharsets.UTF_8));
    }

    private static String runCli(Path file, String... args) throws Exception {
        String previous = System.getProperty("chronicle.file");
        PrintStream original = System.out;
        ByteArrayOutputStream buffer = new ByteArrayOutputStream();
        try {
            System.setProperty("chronicle.file", file.toString());
            System.setOut(new PrintStream(buffer, true, "UTF-8"));
            ChronicleCli.run(args);
        } finally {
            System.setOut(original);
            restoreFileProperty(previous);
        }
        return buffer.toString("UTF-8");
    }

    private static void restoreFileProperty(String previous) {
        if (previous == null) {
            System.clearProperty("chronicle.file");
        } else {
            System.setProperty("chronicle.file", previous);
        }
    }
}
