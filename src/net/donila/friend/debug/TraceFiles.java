package net.donila.friend.debug;

import java.io.BufferedWriter;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;

/** Each explicit recording gets a distinct file, including simultaneous players. */
final class TraceFiles {
    record Opened(Path path, BufferedWriter writer) {}

    private TraceFiles() {}

    static Opened open(Path directory, String prefix, String header) throws IOException {
        Files.createDirectories(directory);
        Path path = Files.createTempFile(directory, prefix + "-", ".txt");
        try {
            BufferedWriter writer = Files.newBufferedWriter(path, StandardCharsets.UTF_8);
            try {
                writer.write(header);
                writer.flush();
                return new Opened(path, writer);
            } catch (IOException | RuntimeException failure) {
                try { writer.close(); } catch (IOException close) { failure.addSuppressed(close); }
                throw failure;
            }
        } catch (IOException | RuntimeException failure) {
            try { Files.deleteIfExists(path); } catch (IOException cleanup) { failure.addSuppressed(cleanup); }
            throw failure;
        }
    }
}
