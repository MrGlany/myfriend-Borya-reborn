package net.donila.friend.debug;

import java.io.BufferedWriter;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.util.Comparator;
import java.util.List;
import java.util.concurrent.ArrayBlockingQueue;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicLong;
import java.util.function.Consumer;
import java.util.stream.Stream;

/** Only immutable strings cross from the game thread to this diagnostic writer. */
final class AsyncActionWriter implements AutoCloseable {
    private static final int CAPACITY = 1024;
    private static final int MAX_LINE = 4096;
    private static final long MAX_BYTES = 4L * 1024 * 1024;
    private static final int RETAIN = 10;
    private final Path directory;
    private final Consumer<String> warning;
    private final ArrayBlockingQueue<String> queue = new ArrayBlockingQueue<>(CAPACITY);
    private final AtomicLong dropped = new AtomicLong();
    private final Thread worker;
    private volatile boolean closing;
    private volatile boolean failed;
    private BufferedWriter writer;
    private long bytes;

    AsyncActionWriter(Path directory, Consumer<String> warning) {
        this.directory = directory;
        this.warning = warning;
        worker = new Thread(this::run, "mcfriend-action-log");
        worker.setDaemon(true);
        worker.start();
    }

    boolean offer(String line) {
        if (closing || failed) return false;
        String bounded = line.length() > MAX_LINE ? line.substring(0, MAX_LINE) + "\n" : line;
        if (queue.offer(bounded)) return true;
        dropped.incrementAndGet();
        return false;
    }

    boolean failed() { return failed; }

    private void run() {
        try {
            while (!closing || !queue.isEmpty()) {
                String line = queue.poll(250, TimeUnit.MILLISECONDS);
                if (line != null) {
                    write(line);
                    for (int i = 0; i < 63 && (line = queue.poll()) != null; i++) write(line);
                }
                long lost = dropped.getAndSet(0);
                if (lost != 0) write("[mcfriend] dropped " + lost + " diagnostic entries\n");
                if (writer != null) writer.flush();
            }
        } catch (IOException | RuntimeException error) {
            failed = true;
            warning.accept("Action log disabled: " + error.getClass().getSimpleName());
        } catch (InterruptedException error) {
            Thread.currentThread().interrupt();
        } finally {
            if (writer != null) {
                try { writer.close(); } catch (IOException error) {
                    warning.accept("Action log close failed: " + error.getClass().getSimpleName());
                }
            }
            queue.clear();
        }
    }

    private void write(String line) throws IOException {
        int length = line.getBytes(StandardCharsets.UTF_8).length;
        if (writer == null || bytes + length > MAX_BYTES) rotate();
        writer.write(line);
        bytes += length;
    }

    private void rotate() throws IOException {
        if (writer != null) { writer.close(); writer = null; }
        Files.createDirectories(directory);
        try (Stream<Path> stream = Files.list(directory)) {
            List<Path> old = stream.filter(p -> p.getFileName().toString().startsWith("action-"))
                .filter(p -> p.getFileName().toString().endsWith(".txt"))
                .filter(Files::isRegularFile)
                .sorted(Comparator.comparing(p -> p.getFileName().toString())).toList();
            for (int i = 0; i <= old.size() - RETAIN; i++) Files.deleteIfExists(old.get(i));
        }
        Path path = directory.resolve("action-" + System.currentTimeMillis() + "-" + java.util.UUID.randomUUID() + ".txt");
        writer = Files.newBufferedWriter(path, StandardCharsets.UTF_8, StandardOpenOption.CREATE_NEW, StandardOpenOption.WRITE);
        bytes = 0;
    }

    @Override public void close() {
        closing = true;
        try {
            worker.join(2000);
            if (worker.isAlive()) warning.accept("Action log shutdown timed out");
        } catch (InterruptedException error) {
            Thread.currentThread().interrupt();
        }
    }
}
