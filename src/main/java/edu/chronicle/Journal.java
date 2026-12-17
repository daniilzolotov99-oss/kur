package edu.chronicle;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.nio.file.StandardCopyOption;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Objects;

/** Single-process UTF-8 journal. Timestamps and date queries use UTC. */
public final class Journal {
    private final Path file;
    private final Clock clock;
    private final long maximumBytes;

    public Journal(Path file, Clock clock, long maximumBytes) {
        this.file = Objects.requireNonNull(file);
        this.clock = Objects.requireNonNull(clock);
        if (maximumBytes < 1) {
            throw new IllegalArgumentException("Rotation threshold must be positive.");
        }
        this.maximumBytes = maximumBytes;
    }

    public Journal(Path file, Clock clock) {
        this(file, clock, 1024 * 1024);
    }

    public void add(String text) throws IOException {
        Objects.requireNonNull(text);
        if (text.isBlank() || text.contains("\n") || text.contains("\r")) {
            throw new IllegalArgumentException("Entry must be nonblank and fit on one line.");
        }
        String entry = "[" + clock.instant() + "] " + text + System.lineSeparator();
        byte[] bytes = entry.getBytes(StandardCharsets.UTF_8);
        rotateBeforeAppend(bytes.length);
        Files.write(file, bytes, StandardOpenOption.CREATE, StandardOpenOption.APPEND);
    }

    private void rotateBeforeAppend(int incomingBytes) throws IOException {
        if (Files.exists(file) && Files.size(file) > 0
                && Files.size(file) + incomingBytes > maximumBytes) {
            Path archive = file.resolveSibling(file.getFileName() + ".1");
            Files.move(file, archive, StandardCopyOption.REPLACE_EXISTING);
        }
    }

    public List<String> list() throws IOException {
        if (!Files.exists(file)) {
            return Collections.emptyList();
        }
        List<String> lines = Files.readAllLines(file, StandardCharsets.UTF_8);
        return Collections.unmodifiableList(lines);
    }

    public List<String> list(int limit) throws IOException {
        if (limit <= 0) {
            throw new IllegalArgumentException("Limit must be a positive integer.");
        }
        List<String> lines = list();
        if (lines.size() <= limit) {
            return lines;
        }
        return Collections.unmodifiableList(new ArrayList<>(lines.subList(lines.size() - limit, lines.size())));
    }

    public List<String> search(LocalDate date) throws IOException {
        Objects.requireNonNull(date);
        List<String> matches = new ArrayList<>();
        for (String line : list()) {
            int end = line.indexOf("] ");
            if (!line.startsWith("[") || end < 2) {
                throw new IOException("Malformed journal entry.");
            }
            try {
                LocalDate entryDate = Instant.parse(line.substring(1, end))
                        .atZone(ZoneOffset.UTC).toLocalDate();
                if (entryDate.equals(date)) {
                    matches.add(line);
                }
            } catch (DateTimeParseException e) {
                throw new IOException("Invalid timestamp in journal entry.", e);
            }
        }
        return Collections.unmodifiableList(matches);
    }
}
