package dev.eclipse.live;

import dev.eclipse.Eclipse;
import java.io.File;
import java.io.IOException;
import java.lang.ProcessBuilder.Redirect;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.TimeUnit;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Util;

/** Puts every new screenshot on the clipboard, as a picture. */
final class ScreenshotCopy {
    private static final int SECONDS = 15;

    private ScreenshotCopy() {}

    static void chat(Minecraft mc, Component message) {
        File file = ScreenshotPreview.file(message);
        if (file == null || Eclipse.CONFIG.get("screenshots.copy", "On").equals("Off")) return;
        Util.ioPool().execute(() -> {
            if (!copy(file.getAbsolutePath())) mc.execute(() -> PriceCheck.say(mc, "Could not copy the screenshot. The log says why."));
        });
    }

    /** Minecraft can only copy text and switches off the clipboard of Java, so a program of the computer does it. */
    static List<String> command(String system, boolean wayland, String path) {
        String os = system.toLowerCase(Locale.ROOT);
        if (os.startsWith("windows")) return List.of("powershell", "-NoProfile", "-NonInteractive", "-STA", "-Command",
            "$ErrorActionPreference = 'Stop'; Add-Type -AssemblyName System.Windows.Forms, System.Drawing; [Windows.Forms.Clipboard]::SetImage([Drawing.Image]::FromFile($env:ECLIPSE_SCREENSHOT))");
        if (os.startsWith("mac")) return List.of("osascript", "-e", "on run argv", "-e", "set the clipboard to (read (POSIX file (item 1 of argv)) as «class PNGf»)", "-e", "end run", path);
        // These two read the picture itself.
        return wayland ? List.of("wl-copy", "--type", "image/png") : List.of("xclip", "-selection", "clipboard", "-t", "image/png");
    }

    private static boolean copy(String path) {
        ProcessBuilder program = new ProcessBuilder(command(System.getProperty("os.name", ""), System.getenv("WAYLAND_DISPLAY") != null, path)).redirectOutput(Redirect.DISCARD).redirectError(Redirect.DISCARD);
        // PowerShell would run a path inside of its command.
        program.environment().put("ECLIPSE_SCREENSHOT", path);
        if (program.command().getLast().equals("image/png")) program.redirectInput(new File(path));
        try {
            Process running = program.start();
            // PowerShell waits for the end of what it is given.
            running.getOutputStream().close();
            if (!running.waitFor(SECONDS, TimeUnit.SECONDS)) running.destroy();
            else if (running.exitValue() == 0) return true;
            Eclipse.LOG.warn("{} could not copy {}", program.command().getFirst(), path);
        } catch (IOException e) {
            Eclipse.LOG.warn("Could not copy {}", path, e);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
        return false;
    }
}
