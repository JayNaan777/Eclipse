package dev.eclipse.live;

import dev.eclipse.Eclipse;
import java.util.List;
import java.util.Locale;
import net.fabricmc.fabric.api.client.rendering.v1.hud.VanillaHudElements;
import net.minecraft.resources.Identifier;

/** The game's own bars, each of which can be hidden. */
enum GameBars {
    HEARTS("Hearts", "Hidden", VanillaHudElements.HEALTH_BAR),
    HUNGER("Hunger", "Hidden", VanillaHudElements.FOOD_BAR),
    ARMOUR("Armor", "Hidden", VanillaHudElements.ARMOR_BAR),
    XP("XP bar and level", "Shown", VanillaHudElements.INFO_BAR, VanillaHudElements.EXPERIENCE_LEVEL),
    AIR("Air bubbles", "Shown", VanillaHudElements.AIR_BAR),
    EFFECTS("Effect icons", "Shown", VanillaHudElements.MOB_EFFECTS),
    BOSS("Boss bars", "Shown", VanillaHudElements.BOSS_BAR);

    static final String KEY = "hide_bars";
    private static final List<String> CHOICES = List.of("Hidden", "Shown");
    private static boolean installed;

    private final String label;
    private final String fallback;
    private final Identifier[] parts;

    GameBars(String label, String fallback, Identifier... parts) {
        this.label = label;
        this.fallback = fallback;
        this.parts = parts;
    }

    static void tick() {
        if (installed || !Eclipse.CONFIG.on(KEY, false)) return;
        installed = true;
        for (GameBars bar : values()) for (Identifier part : bar.parts) HudCover.over(part, bar::hidden);
    }

    private String key() {
        return KEY + "." + name().toLowerCase(Locale.ROOT);
    }

    private boolean hidden() {
        return Eclipse.CONFIG.on(KEY, false) && Eclipse.CONFIG.get(key(), fallback).equals("Hidden");
    }

    MenuScreen.Option option() {
        return new MenuScreen.Option(label, key(), "", fallback, CHOICES);
    }
}
