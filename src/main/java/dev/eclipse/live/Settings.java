package dev.eclipse.live;

import dev.eclipse.Config;
import dev.eclipse.Eclipse;
import java.nio.file.Path;

final class Settings {
    private Settings() {}

    /** Not the host's own way, which empties the file first, so that a crash or a full disk right then would lose all settings. */
    static void save() {
        Disk.write((Path) ServerText.read(Config.class, "file", Eclipse.CONFIG), Profiles.values(), "Eclipse. github_token is a secret: do not share this file while it is set.");
    }

    /** Asks first, because the host throws and catches an error for a setting nobody changed, which is slow. */
    static float number(String key, float fallback) {
        return Eclipse.CONFIG.get(key, "").isEmpty() ? fallback : Eclipse.CONFIG.number(key, fallback);
    }
}
