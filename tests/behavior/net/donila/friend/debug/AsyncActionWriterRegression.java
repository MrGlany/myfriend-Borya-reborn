package net.donila.friend.debug;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

public final class AsyncActionWriterRegression {
    public static void main(String[] args) throws Exception {
        Path directory = Files.createTempDirectory("action-log-test");
        try {
            List<String> warnings = new ArrayList<>();
            for (int i = 0; i < 12; i++) Files.writeString(directory.resolve("action-000-" + i + ".txt"), "old");
            Path unrelated = directory.resolve("manual.txt");
            Files.writeString(unrelated, "preserve");
            AsyncActionWriter log = new AsyncActionWriter(directory, warnings::add);
            if (!log.offer("first\n") || !log.offer("second\n")) throw new AssertionError("Unexpected refusal");
            log.close();
            if (log.failed() || !warnings.isEmpty()) throw new AssertionError(warnings.toString());
            if (log.offer("after close")) throw new AssertionError("Accepted after close");
            try (var files = Files.list(directory)) {
                var entries = files.toList();
                if (entries.stream().filter(p -> p.getFileName().toString().startsWith("action-")).count() != 10)
                    throw new AssertionError("Retention limit not respected");
                boolean found = false;
                for (Path file : entries) if (Files.readString(file).equals("first\nsecond\n")) found = true;
                if (!found || !Files.readString(unrelated).equals("preserve")) throw new AssertionError("Drain/order or unrelated file");
            }
            System.out.println("AsyncActionWriter regression passed");
        } finally {
            try (var files = Files.walk(directory)) {
                for (Path file : files.sorted(Comparator.reverseOrder()).toList()) Files.deleteIfExists(file);
            }
        }
    }
}
