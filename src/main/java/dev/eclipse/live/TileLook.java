package dev.eclipse.live;

import dev.eclipse.Eclipse;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.stream.Stream;
import net.minecraft.client.gui.GuiGraphicsExtractor;

/** Where the border of a tile is, what is behind it and its colours. Each tile does as all tiles until you choose something for it. */
record TileLook(String border, String behind, Tint accent, Tint name, Tint text) {
    static final String ACCENT = "hud.tiles.accent";
    static final String NAME = "hud.tiles.name_colour";
    static final String TEXT = "hud.tiles.letters";
    static final String STRENGTH = "hud.tiles.background";
    static final String BORDER = "hud.tiles.border";
    static final String BEHIND = "hud.tiles.colour";
    static final String NONE = "None";
    static final String DARK = "Dark";
    static final List<String> BORDERS = List.of("Left", "Right", "Top", "Bottom", "Left and right", "Top and bottom", "All around", NONE);
    static final List<String> COLOURS = Stream.of(List.of(DARK), Shade.NAMES, List.of(NONE)).flatMap(List::stream).toList();
    static final String NORMAL = "Normal";
    static final String SAME = "Like all tiles";

    /** The name and the text are null until somebody chose a colour for them. */
    static TileLook of(String key, Tint normal) {
        Tint accent = tint(key + ".colour", ACCENT);
        return new TileLook(own(key + ".border", BORDER, BORDERS), own(key + ".background", BEHIND, COLOURS), accent == null ? normal : accent, tint(key + ".name_colour", NAME), tint(key + ".letters", TEXT));
    }

    private static Tint tint(String key, String all) {
        Tint own = Tint.read(Eclipse.CONFIG.get(key, ""));
        return own == null ? Tint.read(Eclipse.CONFIG.get(all, "")) : own;
    }

    private static String own(String key, String all, List<String> choices) {
        for (String wanted : List.of(Eclipse.CONFIG.get(key, SAME), Eclipse.CONFIG.get(all, ""))) if (choices.contains(wanted) || choices == COLOURS && Tint.read(wanted) != null) return wanted;
        return choices.getFirst();
    }

    /** How strong the background is, from 0 to 255. */
    static int opacity(String key) {
        return Math.round(Math.clamp(Settings.number(key + ".strength", Settings.number(STRENGTH, 70)), 0, 100) * 2.55f);
    }

    static MenuScreen.Option colour(String key) {
        return new MenuScreen.Option("Colour", key + ".colour", "", SAME, Stream.concat(Stream.of(SAME), Shade.NAMES.stream()).toList());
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
        // It was no tile once.
        Object sacks = settings.remove("sack_preview");
        if (sacks != null) settings.put("hud.sack_preview", sacks.toString());
        return old != null || sacks != null;
    }

    boolean has(String side) {
        return border.equals("All around") || border.toLowerCase(Locale.ROOT).contains(side);
    }

    /** What is behind it. Those with a name are made dark enough for white letters. */
    Tint background() {
        return Shade.NAMES.contains(behind) ? Tint.flat(Stage.blend(0xFF101018, 0xFF000000 | Shade.named(behind).to, 0.4f)) : Tint.read(behind) instanceof Tint own ? own : Tint.flat(0x101018);
    }

    void drawBorder(GuiGraphicsExtractor g, int width, int height) {
        int thick = border.equals("All around") ? 1 : 2;
        Tint from = Tint.flat(accent.from());
        Tint to = Tint.flat(accent.to());
        if (has("left")) (accent.across() ? from : accent).fill(g, 0, 0, thick, height, 255);
        if (has("right")) (accent.across() ? to : accent).fill(g, width - thick, 0, width, height, 255);
        if (has("top")) (accent.across() ? accent : from).fill(g, 0, 0, width, thick, 255);
        if (has("bottom")) (accent.across() ? accent : to).fill(g, 0, height - thick, width, height, 255);
    }
}
