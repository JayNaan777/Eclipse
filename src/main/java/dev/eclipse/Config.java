package dev.eclipse;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Properties;

/** config/eclipse.properties. Survives live swaps because it lives in the host. */
public final class Config {
    private final Path file;
    private final Properties values = new Properties();

    Config(Path file) {
        this.file = file;
        if (!Files.exists(file)) return;
        try (var in = Files.newBufferedReader(file)) {
            values.load(in);
        } catch (IOException | IllegalArgumentException e) {
            Eclipse.LOG.error("Could not read {}", file, e);
        }
    }

    public String get(String key, String fallback) {
        return values.getProperty(key, fallback);
    }

    public boolean on(String key, boolean fallback) {
        String value = values.getProperty(key);
        return value == null ? fallback : value.equals("true");
    }

    public float number(String key, float fallback) {
        try {
            return Float.parseFloat(get(key, ""));
        } catch (NumberFormatException e) {
            return fallback;
        }
    }

    /** Call save() to keep the change. */
    public void set(String key, Object value) {
        values.setProperty(key, value.toString());
    }

    public void save() {
        try (var out = Files.newBufferedWriter(file)) {
            values.store(out, "Eclipse. github_token is a secret: do not share this file while it is set.");
        } catch (IOException e) {
            Eclipse.LOG.error("Could not save {}", file, e);
        }
    }
}
