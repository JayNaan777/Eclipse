package dev.eclipse.live;

import dev.eclipse.Eclipse;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.network.chat.Component;

/** Red screen edges when health is low, and banners when mana runs low or the inventory fills up. */
final class Warnings {
    /** After joining, the server first has to send health and items. */
    private static final int SETTLED = 60;
    private static final int EDGE = 24;

    private final ChatAlerts alerts;
    private final Vitals mana = new Vitals(Vitals.MANA);
    private boolean low;
    private boolean dry;
    private boolean full;

    Warnings(ChatAlerts alerts) {
        this.alerts = alerts;
    }

    void tick(Minecraft mc) {
        if (mc.player == null) {
            low = false;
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
    }

    void draw(GuiGraphicsExtractor g) {
        if (!low) return;
        int width = g.guiWidth();
        int height = g.guiHeight();
        g.fillGradient(0, 0, width, EDGE, 0x90FF2020, 0x00FF2020);
        g.fillGradient(0, height - EDGE, width, height, 0x00FF2020, 0x90FF2020);
    }
}
