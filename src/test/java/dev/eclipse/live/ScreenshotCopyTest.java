package dev.eclipse.live;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;

import org.junit.jupiter.api.Test;

final class ScreenshotCopyTest {
    @Test
    void picksTheProgramOfTheComputer() {
        String path = "/home/a '$(b)/1.png";
        var windows = ScreenshotCopy.command("Windows 11", false, path);
        assertEquals("powershell", windows.getFirst());
        // It would run what is in the name of a folder.
        assertFalse(String.join(" ", windows).contains(path));
        assertEquals(path, ScreenshotCopy.command("Mac OS X", false, path).getLast());
        assertEquals("wl-copy", ScreenshotCopy.command("Linux", true, path).getFirst());
        assertEquals("xclip", ScreenshotCopy.command("Linux", false, path).getFirst());
    }
}
