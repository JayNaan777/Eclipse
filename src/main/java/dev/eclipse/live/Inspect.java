package dev.eclipse.live;

import com.mojang.blaze3d.vertex.PoseStack;
import dev.eclipse.Eclipse;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;
import net.minecraft.client.Minecraft;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.item.ItemStack;

/** What your hand does apart from blows and shots: a move to take a weapon out, a key to look at what you hold from all sides, small moves while nothing happens, and one for a right click. */
final class Inspect {
    static final String KEY = "inspect";
    static final String IDLE = "idle";
    static final String DRAWS = Weapons.KEY + ".draws";
    static final String USES = Weapons.KEY + ".uses";
    static final Range SPEEDS = new Range(25, 300, 5);
    static final Range PAUSES = new Range(3, 120, 1);
    /** How long one move goes over into the next. */
    private static final int FADE = 140;

    private static Motion now;
    private static long since;
    /** Whether you asked to look at it, so that the other hand lets go. */
    private static boolean looks;
    private static boolean draws;
    /** Where the hand was when the last move was cut off. */
    private static float[] cut;
    private static long cutAt;
    private static boolean breathes;
    private static Weapon held;
    private final Random random = new Random();
    private Motion last;
    private boolean down;
    private boolean used;
    private int slot;
    /** The last weapon you held, because a server may take it out of your hand for a moment. */
    private Weapon taken;
    private long idleAt;

    /** Tells whether you just took out a weapon, which has its own way up. */
    boolean tick(Minecraft mc, Weapons.Arm arm) {
        long time = clock();
        boolean pressed = mc.screen == null && mc.player != null && Eclipse.CONFIG.on(KEY, true) && Keys.down(mc, KEY + ".key", "V");
        boolean starts = pressed && !down;
        down = pressed;
        if (mc.player == null) {
            now = null;
            cut = null;
            return false;
        }
        ItemStack stack = mc.player.getMainHandItem();
        held = arm == null ? null : arm.weapon();
        boolean idles = Eclipse.CONFIG.on(IDLE, true) && !stack.isEmpty() && (arm != null || Eclipse.CONFIG.get(IDLE + ".for", "Weapons").equals("Everything"));
        breathes = idles && Eclipse.CONFIG.get(IDLE + ".breath", "On").equals("On");
        int selected = mc.player.getInventory().getSelectedSlot();
        boolean other = stack.isEmpty() || selected != slot;
        boolean takes = held != null && (other || held != taken) && Eclipse.CONFIG.get(DRAWS, "On").equals("On") && !Eclipse.CONFIG.on("no_reequip", false);
        slot = selected;
        if (held != null) taken = held;
        boolean uses = mc.screen == null && mc.options.keyUse.isDown();
        boolean clicked = uses && !used;
        used = uses;
        boolean strikes = mc.player.swinging || mc.player.isUsingItem() || mc.screen == null && mc.options.keyAttack.isDown();
        List<Motion> forUse = arm == null || !Eclipse.CONFIG.get(USES, "On").equals("On") ? List.of() : Moves.of(held).uses();
        if (other || takes) {
            now = null;
            cut = null;
        } else if (strikes || uses && (looks || forUse.isEmpty())) stop();
        if (other || takes || strikes || uses || starts || mc.player.isSprinting() || mc.screen != null || now != null || !idles) idleAt = time + (long) (1000 * Math.max(1, Settings.number(IDLE + ".pause", 12)) * (0.7 + 0.6 * random.nextDouble()));
        if (takes) {
            start(Moves.of(held).draws(), false);
            draws = true;
            return true;
        }
        if (other || strikes) return false;
        // Whoever clicks fast sees a new one only once the last is nearly done.
        if (clicked && !forUse.isEmpty()) {
            if (time() < 0 || time() > 0.6 || draws) start(forUse, false);
        } else if (starts) start(Moves.of(held).inspects(), true);
        else if (time >= idleAt) start(Moves.of(held).idles(), false);
        return false;
    }

    private static long clock() {
        return System.nanoTime() / 1_000_000;
    }

    /** Any but the one before. */
    void start(List<Motion> from, boolean looks) {
        List<Motion> some = new ArrayList<>(from);
        if (some.size() > 1) some.remove(last);
        play(some.get(random.nextInt(some.size())), looks);
        last = now;
    }

    static void play(Motion motion, boolean looks) {
        stop();
        now = motion;
        Inspect.looks = looks;
        draws = false;
        since = clock();
    }

    /** The hand goes back from where it is, and does not jump. */
    private static void stop() {
        float time = time();
        if (time < 0) return;
        float[] at = now.at(time);
        add(at, rest());
        // Not back through all the turns.
        for (int i = 3; i < 6; i++) at[i] = (float) Math.IEEEremainder(at[i], 360);
        cut = at;
        cutAt = clock();
        now = null;
    }

    /** What is left of the move that was cut off. */
    private static float[] rest() {
        float left = cut == null ? 0 : 1 - (float) Mth.smoothstep(Math.clamp((clock() - cutAt) / (float) FADE, 0, 1));
        float[] rest = new float[7];
        if (left == 0) cut = null;
        else for (int i = 0; i < rest.length; i++) rest[i] = cut[i] * left;
        return rest;
    }

    private static void add(float[] to, float[] more) {
        for (int i = 0; i < to.length; i++) to[i] += more[i];
    }

    /** How far it is, from 0 to 1, or -1 when there is none. */
    static float time() {
        if (now == null) return -1;
        float time = (clock() - since) * Weapons.speed(held) * (looks ? Math.max(1, Settings.number(KEY + ".speed", 100)) / 100 : 1) / now.millis;
        if (time < 1) return time;
        now = null;
        return -1;
    }

    static boolean looking() {
        return time() >= 0 && looks;
    }

    /** Heavy things go slowly and far, and an engine shakes. */
    private static void breathe(float[] at) {
        boolean heavy = held != null && (held.support() != null || held.shot == Weapon.Shot.BONK);
        double time = clock() % 1_000_000 / 1000d;
        float breath = (float) Math.sin(time * (heavy ? 1.5 : 2));
        at[1] += (heavy ? 0.007f : 0.005f) * breath;
        at[3] += (heavy ? 1 : 0.7f) * (float) Math.sin(time * (heavy ? 1.5 : 2) - 0.8);
        at[5] += 0.6f * (float) Math.sin(time * 0.9);
        if (held != Weapon.CHAINSAW) return;
        at[1] += 0.002f * (float) Math.sin(time * 90);
        at[3] += 0.3f * (float) Math.sin(time * 77);
    }

    /** Only the hand with your weapon does it. Tells whether it is busy with that. */
    static boolean move(Minecraft mc, PoseStack pose, boolean left) {
        if (left != (mc.player.getMainArm() == HumanoidArm.LEFT)) return false;
        float time = time();
        if (time < 0 && cut == null && !breathes) return false;
        float[] at = time < 0 ? new float[7] : now.at(time);
        add(at, rest());
        // Punchy brings up its own hand, so the weapon only turns in it.
        if (time >= 0 && draws && Weapons.punchy()) at[0] = at[1] = at[2] = 0;
        if (breathes) breathe(at);
        Motion.place(pose, left, at);
        return time >= 0;
    }
}
