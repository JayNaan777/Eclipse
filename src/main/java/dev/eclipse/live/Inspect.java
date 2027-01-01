package dev.eclipse.live;

import com.mojang.blaze3d.vertex.PoseStack;
import dev.eclipse.Eclipse;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.item.ItemStack;

/** A key to look at what you hold from all sides, until you attack or take something else. */
final class Inspect {
    static final String KEY = "inspect";
    static final Range SPEEDS = new Range(25, 300, 5);

    private static Motion now;
    private static long since;
    private final Random random = new Random();
    private Motion last;
    private boolean down;
    private int slot;

    void tick(Minecraft mc, Weapons.Arm arm) {
        boolean pressed = mc.screen == null && mc.player != null && Eclipse.CONFIG.on(KEY, true) && Keys.down(mc, KEY + ".key", "V");
        boolean starts = pressed && !down;
        down = pressed;
        if (mc.player == null) {
            now = null;
            return;
        }
        ItemStack held = mc.player.getMainHandItem();
        int selected = mc.player.getInventory().getSelectedSlot();
        if (held.isEmpty() || selected != slot || mc.player.swinging || mc.player.isUsingItem() || mc.screen == null && (mc.options.keyAttack.isDown() || mc.options.keyUse.isDown())) now = null;
        else if (starts) start(arm == null ? null : arm.weapon());
        slot = selected;
    }

    /** Any but the one before. */
    void start(Weapon weapon) {
        List<Motion> some = new ArrayList<>(Motion.inspects(weapon));
        if (some.size() > 1) some.remove(last);
        now = last = some.get(random.nextInt(some.size()));
        since = System.nanoTime() / 1_000_000;
    }

    /** How far it is, from 0 to 1, or -1 when there is none. */
    static float time() {
        if (now == null) return -1;
        float time = (System.nanoTime() / 1_000_000 - since) * Math.max(1, Settings.number(KEY + ".speed", 100)) / 100 / now.millis;
        if (time < 1) return time;
        now = null;
        return -1;
    }

    /** Only the hand with your weapon does it. */
    static boolean move(Minecraft mc, PoseStack pose, boolean left) {
        float time = left == (mc.player.getMainArm() == HumanoidArm.LEFT) ? time() : -1;
        if (time >= 0) now.move(pose, left, time);
        return time >= 0;
    }
}
