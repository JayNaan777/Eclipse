package dev.eclipse.live;

import dev.eclipse.Eclipse;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.projectile.FishingHook;

/** A banner and a sound when something bites. */
final class FishingAlert {
    /** Servers with their own fishing float this above the hook. */
    private static final String SIGN = "!!!";
    private static final double NEAR = 3;

    private final ChatAlerts alerts;
    private boolean biting;

    FishingAlert(ChatAlerts alerts) {
        this.alerts = alerts;
    }

    void tick(Minecraft mc) {
        FishingHook hook = mc.player == null || !Eclipse.CONFIG.on("fishing_alert", true) ? null : mc.player.fishing;
        boolean before = biting;
        biting = hook != null && ((boolean) ServerText.read(FishingHook.class, "biting", hook) || !mc.level.getEntities(hook, hook.getBoundingBox().inflate(NEAR), FishingAlert::isSign).isEmpty());
        if (!biting || before) return;
        alerts.show(Component.literal("Reel in!").withColor(0xFFC46B));
        ChatAlerts.play(mc, "fishing_alert.sound", "Pling");
    }

    private static boolean isSign(Entity entity) {
        Component name = NameTags.get(entity);
        return name != null && Text.plain(name.getString()).equals(SIGN);
    }
}
