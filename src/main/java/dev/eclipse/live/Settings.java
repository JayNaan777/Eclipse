package dev.eclipse.live;

import dev.eclipse.Eclipse;

final class Settings {
    private Settings() {}

    /** Asks first, because the host throws and catches an error for a setting nobody changed, which is slow. */
    static float number(String key, float fallback) {
        return Eclipse.CONFIG.get(key, "").isEmpty() ? fallback : Eclipse.CONFIG.number(key, fallback);
    }
}
