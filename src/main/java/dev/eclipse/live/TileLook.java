package dev.eclipse.live;

import dev.eclipse.Eclipse;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.stream.Stream;
import net.minecraft.client.gui.GuiGraphicsExtractor;

/** Where the border of a tile is, and what is behind it. Each tile does as all tiles until you choose something for it. */
record TileLook(String border, String behind) {
    static final String BORDER = "hud.tiles.border";
    static final String BEHIND = "hud.tiles.colour";
    static final String NONE = "None";
    static final String DARK = "Dark";
    static final List<String> BORDERS = List.of("Left", "Right", "Top", "Bottom", "Left and right", "Top and bottom", "All around", NONE);
    static final List<String> COLOURS = Stream.of(List.of(DARK), Shade.NAMES, List.of(NONE)).flatMap(List::stream).toList();
    private static final String SAME = "Like all tiles";

    static TileLook of(String key) {
        return new TileLook(own(key + ".border", BORDER, BORDERS), own(key + ".background", BEHIND, COLOURS));
    }

    private static String own(String key, String all, List<String> choices) {
        String own = Eclipse.CONFIG.get(key, SAME);
        return choices.contains(own) ? own : Eclipse.CONFIG.get(all, choices.getFirst());
    }

    static List<MenuScreen.Option> options(String key) {
        return List.of(new MenuScreen.Option("Border", key + ".border", "", SAME, Stream.concat(Stream.of(SAME), BORDERS.stream()).toList()),
            new MenuScreen.Option("Background colour", key + ".background", "", SAME, Stream.concat(Stream.of(SAME), COLOURS.stream()).toList()));
    }

    /** All tiles had one of three styles before. */
    static boolean move(Map<? super String, ? super String> settings) {
        Object old = settings.remove("hud.tiles.style");
        if ("Outline".equals(old)) settings.put(BORDER, "All around");
        if ("Plain".equals(old)) {
            settings.put(BORDER, NONE);
            settings.put(BEHIND, NONE);
        }
        return old != null;
    }

    boolean has(String side) {
        return border.equals("All around") || border.toLowerCase(Locale.ROOT).contains(side);
    }

    /** Dark enough for white letters, in any colour. */
    int colour(int opacity) {
        return behind.equals(NONE) ? 0 : opacity << 24 | (behind.equals(DARK) ? 0x101018 : Stage.blend(0xFF101018, 0xFF000000 | Shade.named(behind).to, 0.4f) & 0xFFFFFF);
    }

    void drawBorder(GuiGraphicsExtractor g, int width, int height, int from, int to) {
        int thick = border.equals("All around") ? 1 : 2;
        if (has("left")) g.fillGradient(0, 0, thick, height, from, to);
        if (has("right")) g.fillGradient(width - thick, 0, width, height, from, to);
        if (has("top")) g.fill(0, 0, width, thick, from);
        if (has("bottom")) g.fill(0, height - thick, width, height, to);
    }
}
