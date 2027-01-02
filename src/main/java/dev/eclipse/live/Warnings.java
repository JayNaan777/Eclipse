package dev.eclipse.live;

import dev.eclipse.Eclipse;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.network.chat.Component;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;

/** Red screen edges when health is low, and banners when mana runs low, the inventory fills up or an effect is about to end. */
final class Warnings {
    /** After joining, the server first has to send health and items. */
    private static final int SETTLED = 60;
    private static final int EDGE = 24;

    private final ChatAlerts alerts;
    private final Vitals mana = new Vitals(Vitals.MANA);
    private boolean low;
    private boolean dry;
    private boolean full;
    /** How long each effect lasted a tick ago. */
    private Map<MobEffect, Integer> effects = Map.of();

    Warnings(ChatAlerts alerts) {
        this.alerts = alerts;
    }

    void tick(Minecraft mc) {
        if (mc.player == null) {
            low = false;
            effects = Map.of();
            return;
        }
        boolean settled = mc.player.tickCount > SETTLED;
        float health = mc.player.getHealth() / mc.player.getMaxHealth();
        boolean nowLow = settled && health > 0 && health * 100 <= Settings.number("low_health.below", 25) && Eclipse.CONFIG.on("low_health", true);
        if (nowLow && !low) ChatAlerts.play(mc, "low_health.sound", "Pling");
        low = nowLow;

        boolean nowDry = !mana.update(SkillXp.actionBar(mc), System.nanoTime() / 1_000_000).isEmpty() && mana.share() * 100 <= Settings.number("low_mana.below", 20);
        if (nowDry && !dry && settled && Eclipse.CONFIG.on("low_mana", false)) {
            alerts.show(Component.literal("Low mana").withStyle(ChatFormatting.BLUE));
            ChatAlerts.play(mc, "low_mana.sound", "Bell");
        }
        dry = nowDry;

        boolean nowFull = mc.player.getInventory().getFreeSlot() == -1;
        if (nowFull && !full && settled && Eclipse.CONFIG.on("inventory_full", true)) {
            alerts.show(Component.literal("Inventory full").withStyle(ChatFormatting.RED));
            ChatAlerts.play(mc, "inventory_full.sound", "Bell");
        }
        full = nowFull;

        Map<MobEffect, Integer> left = mc.player.getActiveEffects().stream().filter(effect -> !effect.isInfiniteDuration()).collect(Collectors.toMap(effect -> effect.getEffect().value(), MobEffectInstance::getDuration));
        int seconds = (int) Settings.number("effect_ending.at", 30);
        String ending = ending(effects, left, seconds * 20).stream().map(effect -> effect.getDisplayName().getString()).collect(Collectors.joining(", "));
        if (!ending.isEmpty() && settled && Eclipse.CONFIG.on("effect_ending", false)) {
            alerts.show(Component.literal(ending + " ends in " + seconds + "s").withStyle(ChatFormatting.LIGHT_PURPLE));
            ChatAlerts.play(mc, "effect_ending.sound", "Bell");
        }
        effects = left;
    }

    /** Those that just got down to that many ticks. One that never lasts longer, such as from a beacon, is not news. */
    static <T> List<T> ending(Map<T, Integer> before, Map<T, Integer> now, int ticks) {
        return now.entrySet().stream().filter(effect -> effect.getValue() <= ticks && before.getOrDefault(effect.getKey(), 0) > ticks).map(Map.Entry::getKey).toList();
    }

    void draw(GuiGraphicsExtractor g) {
        if (!low) return;
        int width = g.guiWidth();
        int height = g.guiHeight();
        g.fillGradient(0, 0, width, EDGE, 0x90FF2020, 0x00FF2020);
        g.fillGradient(0, height - EDGE, width, height, 0x00FF2020, 0x90FF2020);
    }
}
