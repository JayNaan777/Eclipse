package dev.eclipse.live;

import dev.eclipse.Eclipse;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.EntityHitResult;

/** Four short lines around the crosshair when you hurt a mob, red ones when it dies. */
final class HitMarker {
    static final String KEY = "hit_marker";
    /** So long after your swing a mob can still be hurt by it, as the server has to answer first. */
    private static final long ANSWER = 600;
    private static final long SHOWN = 300;
    private static final int RED = 0xFF5555;

    private LivingEntity target;
    private long swung = -ANSWER;
    private int hurt;
    private long hit = -SHOWN;
    private boolean killed;

    // shortcut: what someone else does to the mob right after your swing counts too, and arrows do not, as the server tells neither
    void tick(Minecraft mc, long now) {
        if (mc.player == null || !Eclipse.CONFIG.on(KEY, false)) {
            target = null;
            return;
        }
        if (mc.player.swinging && mc.hitResult instanceof EntityHitResult aimed && aimed.getEntity() instanceof LivingEntity mob && !mob.isDeadOrDying()) {
            if (mob != target) hurt = mob.hurtTime;
            target = mob;
            swung = now;
        }
        if (target == null) return;
        boolean died = target.isDeadOrDying();
        if (now - swung <= ANSWER && (died || isHit(hurt, target.hurtTime))) {
            hit = now;
            killed = died;
            ChatAlerts.play(mc, KEY + ".sound", "Off");
        }
        hurt = target.hurtTime;
        // It dies only once.
        if (died || target.isRemoved() || now - swung > ANSWER) target = null;
    }

    /** It counts down after every hit, so it only goes up with a new one. */
    static boolean isHit(int before, int now) {
        return now > before;
    }

    void draw(GuiGraphicsExtractor g, Minecraft mc, long now) {
        float way = (now - hit) / (float) SHOWN;
        if (way < 0 || way >= 1 || !mc.options.getCameraType().isFirstPerson()) return;
        String wanted = Eclipse.CONFIG.get(KEY + ".colour", "White");
        int colour = killed ? RED : wanted.equals("White") ? 0xFFFFFF : Shade.named(wanted).from & 0xFFFFFF;
        int length = Math.round(Settings.number(KEY + ".size", 10));
        g.pose().pushMatrix();
        g.pose().scale(1f / mc.getWindow().getGuiScale());
        g.pose().translate(mc.getWindow().getWidth() / 2, mc.getWindow().getHeight() / 2);
        g.pose().rotate((float) Math.PI / 4);
        for (int[] part : Crosshair.parts(length, 6 + Math.round(6 * way), killed ? 4 : 3, 0)) g.fill(part[0], part[1], part[2], part[3], Math.round(255 * (1 - way * way)) << 24 | colour);
        g.pose().popMatrix();
    }
}
