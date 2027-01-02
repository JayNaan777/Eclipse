package dev.eclipse.live;

import dev.eclipse.Eclipse;
import java.util.Collection;
import java.util.Comparator;
import java.util.List;
import java.util.stream.Collectors;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Gui;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.network.chat.Component;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffectUtil;
import net.minecraft.world.effect.MobEffects;

/** Your potion effects, each with its icon, what ends first on top. */
final class EffectTile {
    static final String ICONS = "hud.effects.icons";
    static final String NAMES = "hud.effects.names";
    static final String ENDLESS = "hud.effects.endless";
    static final String SOON = "hud.effects.soon";
    static final List<String> CHOICES = List.of("Shown", "Hidden");
    private static final int MOST = 10;

    private static List<MobEffectInstance> shown = List.of();

    private EffectTile() {}

    private static boolean wants(String key) {
        return !Eclipse.CONFIG.get(key, "Shown").equals("Hidden");
    }

    static String text(Minecraft mc) {
        return text(mc.player == null ? List.of() : mc.player.getActiveEffects());
    }

    static String example() {
        return text(List.of(new MobEffectInstance(MobEffects.STRENGTH, 440), new MobEffectInstance(MobEffects.SPEED, 3800, 1), new MobEffectInstance(MobEffects.NIGHT_VISION, MobEffectInstance.INFINITE_DURATION)));
    }

    private static String text(Collection<MobEffectInstance> effects) {
        boolean endless = wants(ENDLESS);
        shown = effects.stream().filter(effect -> endless || !effect.isInfiniteDuration())
            .sorted(Comparator.comparingInt(effect -> effect.isInfiniteDuration() ? Integer.MAX_VALUE : effect.getDuration())).limit(MOST).toList();
        boolean names = wants(NAMES);
        int soon = (int) Settings.number(SOON, 30) * 20;
        return shown.stream().map(effect -> (names ? Component.translatable(effect.getDescriptionId()).getString() + (effect.getAmplifier() > 0 ? " " + (effect.getAmplifier() + 1) : "") + " " : "")
            + (effect.endsWithin(soon) ? "§c" : names ? "§7" : "") + MobEffectUtil.formatDuration(effect, 1, 20).getString()).collect(Collectors.joining("\n"));
    }

    static boolean hasIcons() {
        return !shown.isEmpty() && wants(ICONS);
    }

    static void icon(GuiGraphicsExtractor g, int line, int x, int y) {
        if (line < shown.size()) g.blitSprite(RenderPipelines.GUI_TEXTURED, Gui.getMobEffectSprite(shown.get(line).getEffect()), x, y, 9, 9);
    }
}
