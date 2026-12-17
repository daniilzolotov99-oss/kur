package edu.chronicle;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.time.Clock;
import java.util.Collections;
import java.util.List;
import java.util.Objects;

/** Single-process UTF-8 journal. Timestamps and date queries use UTC. */
public final class Journal {
    private final Path file;
    private final Clock clock;

    public Journal(Path file, Clock clock) {
        this.file = Objects.requireNonNull(file);
        this.clock = Objects.requireNonNull(clock);
    }

    public void add(String text) throws IOException {
        Objects.requireNonNull(text);
        if (text.isBlank() || text.contains("\n") || text.contains("\r")) {
            throw new IllegalArgumentException("Entry must be nonblank and fit on one line.");
        }
        String entry = "[" + clock.instant() + "] " + text + System.lineSeparator();
        byte[] bytes = entry.getBytes(StandardCharsets.UTF_8);
        Files.write(file, bytes, StandardOpenOption.CREATE, StandardOpenOption.APPEND);
    }

    public List<String> list() throws IOException {
        if (!Files.exists(file)) {
            return Collections.emptyList();
        }
        List<String> lines = Files.readAllLines(file, StandardCharsets.UTF_8);
        return Collections.unmodifiableList(lines.subList(Math.min(1, lines.size()), lines.size()));
    }
}
