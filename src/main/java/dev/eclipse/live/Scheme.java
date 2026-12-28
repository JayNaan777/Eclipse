package dev.eclipse.live;

import dev.eclipse.Eclipse;
import java.util.List;

/** The colours of the whole menu. One switch goes from the normal ones to the scheme you picked. */
enum Scheme {
    /** Its accent is the colour set in the menu. */
    NORMAL(0xE0101018, 0x60000000, 0xFF1C1C28, 0xFF303040, 0xFF15151E, 0xFF3A3A4A, 0xFFFFFFFF, 0xFF9A9AAE, 0, 0),
    LIGHT(0xF4ECEDF4, 0x16000030, 0xFFFFFFFF, 0xFFDCE2F4, 0xFFF6F6FB, 0xFFB9BAC8, 0xFF1C1C28, 0xFF5E5F70, 0xFFB8480C, 0xFFE0572F),
    BLACK(0xF8000000, 0x00000000, 0xFF0D0D0D, 0xFF262626, 0xFF070707, 0xFF333333, 0xFFFFFFFF, 0xFF8C8C8C, 0xFFFFFFFF, 0xFF7A7A7A),
    OCEAN(0xEC06182A, 0x60000A16, 0xFF0D2942, 0xFF1A4366, 0xFF0A2136, 0xFF2B5070, 0xFFF2FAFF, 0xFF8DB2CC, 0xFF5FE0FF, 0xFF2F6FE0),
    PURPLE(0xEC170C28, 0x600A0016, 0xFF2A1845, 0xFF44296C, 0xFF201136, 0xFF533A78, 0xFFFBF5FF, 0xFFB09CCB, 0xFFD0A2FF, 0xFF7A35E0),
    FOREST(0xEC0B1A10, 0x60000A02, 0xFF16301E, 0xFF264D32, 0xFF102518, 0xFF365A41, 0xFFF4FFF6, 0xFF96B79F, 0xFF9CF08A, 0xFF2FA84F),
    ROSE(0xEC260D18, 0x60140008, 0xFF42182A, 0xFF662843, 0xFF331220, 0xFF743A53, 0xFFFFF5F9, 0xFFCB9CB0, 0xFFFF9CC6, 0xFFD0308C);

    /** As the menu shows and saves them. */
    static final List<String> NAMES = List.of("Light", "Black", "Ocean", "Purple", "Forest", "Rose");
    static final String KEY = "menu.scheme";

    final int panel;
    /** On top of the panel, where the categories are. */
    final int side;
    final int card;
    final int over;
    /** The settings under a card. */
    final int inner;
    /** Switches that are off and the empty part of sliders. */
    final int track;
    final int text;
    final int faint;
    private final int from;
    private final int to;

    Scheme(int panel, int side, int card, int over, int inner, int track, int text, int faint, int from, int to) {
        this.panel = panel;
        this.side = side;
        this.card = card;
        this.over = over;
        this.inner = inner;
        this.track = track;
        this.text = text;
        this.faint = faint;
        this.from = from;
        this.to = to;
    }

    static Scheme now() {
        return Eclipse.CONFIG.on(KEY, false) ? named(Eclipse.CONFIG.get("menu.scheme.name", "")) : NORMAL;
    }

    static Scheme named(String name) {
        for (Scheme scheme : values()) if (scheme != NORMAL && scheme.name().equalsIgnoreCase(name)) return scheme;
        return LIGHT;
    }

    int accent() {
        return this == NORMAL ? 0xFF000000 | Shade.named(Eclipse.CONFIG.get("menu.colour", "")).from : from;
    }

    /** What the accent fades into. */
    int end() {
        return this == NORMAL ? 0xFF000000 | Shade.named(Eclipse.CONFIG.get("menu.colour", "")).to : to;
    }

    /** A shadow makes dark letters hard to read. */
    boolean shadow() {
        return this != LIGHT;
    }

    /** For titles of the pages behind the menu, which are dark in every scheme. */
    static int title() {
        Scheme now = now();
        return now == LIGHT ? 0xFFFFC46B : now.accent();
    }
}
