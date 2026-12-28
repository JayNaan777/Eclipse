package dev.eclipse.live;

import java.util.List;

/** The colours to choose from. Each one fades into a darker one. */
enum Shade {
    AMBER(0xFFC46B, 0xE0572F), RED(0xFF7A7A, 0xC01818), PINK(0xFFA6E0, 0xD0308C), BLUE(0x8CD8FF, 0x2F6FE0), GREEN(0xB4F58C, 0x2FA84F);

    /** As the menu shows and saves them. */
    static final List<String> NAMES = List.of("Amber", "Red", "Pink", "Blue", "Green");

    static final List<String> AND_WHITE = List.of("White", "Amber", "Red", "Pink", "Blue", "Green");

    final int from;
    final int to;

    Shade(int from, int to) {
        this.from = from;
        this.to = to;
    }

    static Shade named(String name) {
        for (Shade shade : values()) if (shade.name().equalsIgnoreCase(name)) return shade;
        return AMBER;
    }
}
