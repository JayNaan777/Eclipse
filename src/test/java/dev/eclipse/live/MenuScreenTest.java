package dev.eclipse.live;

import static org.junit.jupiter.api.Assertions.assertEquals;

import dev.eclipse.live.MenuScreen.Category;
import dev.eclipse.live.MenuScreen.Group;
import dev.eclipse.live.MenuScreen.Module;
import dev.eclipse.live.MenuScreen.Option;
import java.util.List;
import net.minecraft.SharedConstants;
import net.minecraft.server.Bootstrap;
import org.junit.jupiter.api.Test;

final class MenuScreenTest {
    static {
        // Before the modules below, because the categories have items as icons.
        SharedConstants.tryDetectVersion();
        Bootstrap.bootStrap();
    }

    private static final Option KEY = new Option("Key", "zoom.key", "C");
    private static final Module ZOOM = new Module(Group.CAMERA, "Zoom", "", "zoom", false, KEY);
    private static final Module FREELOOK = new Module(Group.CAMERA, "Freelook", "", "freelook", false);
    private static final Module FOG = new Module(Group.SKY, "No fog", "", "no_fog", false);
    private static final Module TOKEN = new Module(Group.DEVELOPER, "Paste GitHub token", "", "a", false);
    private static final Module SERVER_TEXT = new Module(Group.DEVELOPER, "Copy server text", "", "b", false);
    private static final List<Module> ALL = List.of(FOG, ZOOM, TOKEN, FREELOOK, SERVER_TEXT);

    @Test
    void groupsOpenToTheirModules() {
        assertEquals(List.of(Group.CAMERA, FOG), MenuScreen.lines(ALL, Category.LOOKS, null, null));
        assertEquals(List.of(Group.CAMERA, ZOOM, FREELOOK, FOG), MenuScreen.lines(ALL, Category.LOOKS, Group.CAMERA, null));
        assertEquals(List.of(Group.CAMERA, ZOOM, KEY, FREELOOK, FOG), MenuScreen.lines(ALL, Category.LOOKS, Group.CAMERA, ZOOM));
    }

    @Test
    void theOnlyGroupNeedsNoCard() {
        assertEquals(List.of(TOKEN, SERVER_TEXT), MenuScreen.lines(ALL, Category.DEVELOPER, null, null));
    }
}
