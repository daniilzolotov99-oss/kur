package edu.chronicle;

import java.io.IOException;
import java.nio.file.Path;
import java.time.Clock;
import java.time.LocalDate;

public final class ChronicleCli {
    private ChronicleCli() {}

    public static void main(String[] args) {
        try {
            run(args);
        } catch (IOException | IllegalArgumentException | java.time.DateTimeException e) {
            System.err.println("Error: " + e.getMessage());
            System.exit(1);
        }
    }

    static void run(String[] args) throws IOException {
        if (args.length == 0) {
            throw new IllegalArgumentException("Usage: add <text> | list [--limit N] | search <YYYY-MM-DD> (UTC journal)");
        }
        Path path = Path.of(System.getProperty("chronicle.file", "journal.txt"));
        Journal journal = new Journal(path, Clock.systemUTC());
        switch (args[0]) {
            case "add":
                if (args.length < 2) {
                    throw new IllegalArgumentException("add requires text.");
                }
                journal.add(String.join(" ", java.util.Arrays.copyOfRange(args, 1, args.length)));
                System.out.println("Entry added.");
                break;
            case "list":
                if (args.length == 1) {
                    journal.list().forEach(System.out::println);
                } else if (args.length == 3 && "--limit".equals(args[1])) {
                    journal.list(parseLimit(args[2])).forEach(System.out::println);
                } else {
                    throw new IllegalArgumentException("Usage: list [--limit N]");
                }
                break;
            case "search":
                if (args.length != 2) {
                    throw new IllegalArgumentException("search requires one ISO date.");
                }
                journal.search(LocalDate.parse(args[1])).forEach(System.out::println);
                break;
            default:
                throw new IllegalArgumentException("Unknown command: " + args[0]);
        }
    }

    private static int parseLimit(String raw) {
        if (raw == null || !raw.matches("[0-9]+")) {
            throw new IllegalArgumentException("Limit must be a positive integer: " + raw);
        }
        try {
            int value = Integer.parseInt(raw);
            if (value <= 0) {
                throw new IllegalArgumentException("Limit must be a positive integer: " + raw);
            }
            return value;
        } catch (NumberFormatException e) {
            throw new IllegalArgumentException("Limit is out of range: " + raw);
        }
    }
}
