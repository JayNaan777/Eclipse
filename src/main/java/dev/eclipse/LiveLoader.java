package dev.eclipse;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.util.Arrays;
import java.util.HashMap;
import java.util.Map;
import java.util.zip.ZipInputStream;

/** Loads dev.eclipse.live.* from a downloaded jar; everything else comes from the running game. */
final class LiveLoader extends ClassLoader {
    private static final String LIVE = "dev/eclipse/live/";
    private final Map<String, byte[]> files = new HashMap<>();

    LiveLoader(byte[] jar, ClassLoader parent) throws IOException {
        super(parent);
        try (var zip = new ZipInputStream(new ByteArrayInputStream(jar))) {
            for (var entry = zip.getNextEntry(); entry != null; entry = zip.getNextEntry()) {
                if (!entry.isDirectory()) files.put(entry.getName(), zip.readAllBytes());
            }
        }
    }

    /** True when code outside the live package differs, which only a restart with the new jar can apply. */
    boolean needsRestart() throws IOException {
        for (var file : files.entrySet()) {
            String name = file.getKey();
            if (!name.endsWith(".class") || name.startsWith(LIVE)) continue;
            try (var in = getParent().getResourceAsStream(name)) {
                if (in == null || !Arrays.equals(in.readAllBytes(), file.getValue())) return true;
            }
        }
        return false;
    }

    @Override
    protected Class<?> loadClass(String name, boolean resolve) throws ClassNotFoundException {
        String path = name.replace('.', '/') + ".class";
        if (!path.startsWith(LIVE)) return super.loadClass(name, resolve);
        synchronized (getClassLoadingLock(name)) {
            Class<?> loaded = findLoadedClass(name);
            if (loaded != null) return loaded;
            byte[] code = files.get(path);
            if (code == null) throw new ClassNotFoundException(name);
            return defineClass(name, code, 0, code.length);
        }
    }
}
