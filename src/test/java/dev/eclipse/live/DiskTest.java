package dev.eclipse.live;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Properties;
import java.util.stream.Stream;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

final class DiskTest {
    @Test
    void savesSettingsWhole(@TempDir Path folder) throws Exception {
        Path file = folder.resolve("eclipse.properties");
        Properties values = new Properties();
        values.setProperty("notes", "§6one\ntwo = three # é");
        Disk.write(file, values, "comment");
        Disk.WRITER.submit(() -> {}).get();
        Properties read = new Properties();
        try (var in = Files.newBufferedReader(file)) {
            read.load(in);
        }
        assertEquals(values, read);
    }

    @Test
    void theNewestTextStaysAndNoHalfFile(@TempDir Path folder) throws IOException {
        Path file = folder.resolve("prices.json");
        Disk.now(file, "old, and longer");
        Disk.now(file, "new");
        assertEquals("new", Files.readString(file));
        try (Stream<Path> files = Files.list(folder)) {
            assertEquals(1, files.count());
        }
    }
}
