package dev.eclipse.live;

import dev.eclipse.Eclipse;
import java.io.IOException;
import java.io.StringWriter;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.Properties;
import java.util.concurrent.LinkedBlockingQueue;
import java.util.concurrent.ThreadPoolExecutor;
import java.util.concurrent.TimeUnit;
import java.util.function.Supplier;

/** Saves files one after the other beside the game, which would otherwise stand still for the disk and the virus scanner. */
final class Disk {
    // The thread ends when it is idle, so that a live update can leave these classes behind.
    static final ThreadPoolExecutor WRITER = new ThreadPoolExecutor(0, 1, 5, TimeUnit.SECONDS, new LinkedBlockingQueue<>(), Thread.ofPlatform().daemon().name("Eclipse saves").factory());

    private Disk() {}

    static void write(Path file, String text) {
        write(file, () -> text);
    }

    /** For long texts, which take a moment to make too. They must come from a copy, because the game goes on meanwhile. */
    static void write(Path file, Supplier<String> text) {
        WRITER.execute(() -> {
            try {
                now(file, text.get());
            } catch (IOException e) {
                Eclipse.LOG.error("Could not save {}", file, e);
            }
        });
    }

    static void write(Path file, Properties values, String comment) {
        StringWriter text = new StringWriter();
        try {
            values.store(text, comment);
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
        write(file, text.toString());
    }

    /** For what cannot be found out again: the next save must not write over a file that could not be read. */
    static void putAside(Path file) {
        try {
            Files.move(file, file.resolveSibling(file.getFileName() + ".broken"), StandardCopyOption.REPLACE_EXISTING);
        } catch (IOException e) {
            Eclipse.LOG.error("Could not put {} aside", file, e);
        }
    }

    /** In one go, so a crash cannot leave half a file. */
    static void now(Path file, String text) throws IOException {
        Path half = file.resolveSibling(file.getFileName() + ".new");
        Files.writeString(half, text);
        try {
            Files.move(half, file, StandardCopyOption.REPLACE_EXISTING);
        } catch (IOException e) {
            // Windows does not let it be replaced while a virus scanner or an editor reads it.
            Files.writeString(file, text);
            Files.deleteIfExists(half);
        }
    }
}
