package dev.eclipse;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.util.zip.ZipEntry;
import java.util.zip.ZipOutputStream;
import org.junit.jupiter.api.Test;

final class LiveLoaderTest {
    @Test
    void swapsLiveCodeAndDetectsHostChanges() throws Exception {
        ClassLoader game = LiveLoaderTest.class.getClassLoader();
        byte[] live = read("dev/eclipse/live/LiveMod.class");
        byte[] host = read("dev/eclipse/Live.class");

        LiveLoader same = new LiveLoader(jar(live, host), game);
        Class<?> swapped = same.loadClass("dev.eclipse.live.LiveMod");
        assertSame(same, swapped.getClassLoader(), "live classes must come from the new jar");
        assertTrue(Live.class.isAssignableFrom(swapped), "the host interface must be shared");
        assertFalse(same.needsRestart(), "an unchanged host can be swapped live");

        host[host.length - 1] ^= 1;
        assertTrue(new LiveLoader(jar(live, host), game).needsRestart(), "a changed host needs a restart");
    }

    private static byte[] read(String name) throws IOException {
        try (var in = LiveLoaderTest.class.getClassLoader().getResourceAsStream(name)) {
            return in.readAllBytes();
        }
    }

    private static byte[] jar(byte[] live, byte[] host) throws IOException {
        var out = new ByteArrayOutputStream();
        try (var zip = new ZipOutputStream(out)) {
            zip.putNextEntry(new ZipEntry("dev/eclipse/live/LiveMod.class"));
            zip.write(live);
            zip.putNextEntry(new ZipEntry("dev/eclipse/Live.class"));
            zip.write(host);
        }
        return out.toByteArray();
    }
}
