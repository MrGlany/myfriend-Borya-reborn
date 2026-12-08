package net.donila.friend.debug;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.Reader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.zip.GZIPInputStream;

/** Resource limits for optional local debug recordings, including compressed snapshots. */
final class ReplayInput implements AutoCloseable {
    private static final long MAX_CHARS = 64L * 1024 * 1024;
    private static final int MAX_LINE = 262144;
    private static final int MAX_LINES = 1000000;
    private static final int MAX_FRAMES = 120000;
    private static final int MAX_GAP = 1200;
    private final BufferedReader reader;
    private final long maxChars;
    private final int maxLine;
    private final int maxLines;
    private long chars;
    private int lines;

    ReplayInput(Reader reader, long maxChars, int maxLine, int maxLines) {
        this.reader = new BufferedReader(reader);
        this.maxChars = maxChars;
        this.maxLine = maxLine;
        this.maxLines = maxLines;
    }

    static ReplayInput open(Path path, boolean gzip) throws IOException {
        if (Files.size(path) > MAX_CHARS) throw new IOException("Replay file exceeds size limit");
        InputStream raw = Files.newInputStream(path);
        try {
            InputStream input = gzip ? new GZIPInputStream(raw) : raw;
            return new ReplayInput(new InputStreamReader(input, StandardCharsets.UTF_8), MAX_CHARS, MAX_LINE, MAX_LINES);
        } catch (IOException | RuntimeException failure) {
            try { raw.close(); } catch (IOException close) { failure.addSuppressed(close); }
            throw failure;
        }
    }

    String readLine() throws IOException {
        StringBuilder line = new StringBuilder();
        int ch;
        while ((ch = reader.read()) != -1) {
            if (++chars > maxChars) throw new IOException("Replay exceeds decoded size limit");
            if (ch == '\n') break;
            if (line.length() >= maxLine) throw new IOException("Replay line too long");
            line.append((char)ch);
        }
        if (ch == -1 && line.isEmpty()) return null;
        if (++lines > maxLines) throw new IOException("Replay has too many lines");
        if (!line.isEmpty() && line.charAt(line.length() - 1) == '\r') line.setLength(line.length() - 1);
        return line.toString();
    }

    /** Index before appending, with bounded gaps and no duplicate/backward frames or overflow. */
    static int frameIndex(int first, int size, int tick) {
        if (tick < 0 || tick > Integer.MAX_VALUE - MAX_FRAMES) throw new IllegalArgumentException("Invalid replay tick");
        long index = first < 0 ? 0 : (long)tick - first;
        if (index < size || index >= MAX_FRAMES || index - size > MAX_GAP)
            throw new IllegalArgumentException("Invalid replay frame gap/index");
        return (int)index;
    }

    static double coordinate(String text) {
        double n = Double.parseDouble(text);
        if (!Double.isFinite(n) || Math.abs(n) > 30_000_000) throw new IllegalArgumentException("Invalid replay coordinate");
        return n;
    }

    static float finiteFloat(String text) {
        float n = Float.parseFloat(text);
        if (!Float.isFinite(n)) throw new IllegalArgumentException("Invalid replay number");
        return n;
    }

    @Override public void close() throws IOException { reader.close(); }
}
