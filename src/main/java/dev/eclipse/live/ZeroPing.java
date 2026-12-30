package dev.eclipse.live;

import dev.eclipse.Eclipse;
import java.lang.reflect.Field;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.multiplayer.prediction.BlockStatePredictionHandler;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.BlockPos;
import net.minecraft.world.phys.Vec3;

/**
 * Takes you to the block of an etherwarp in the same tick, not when the server answers.
 * Until then the game keeps your place to itself, so the server never hears of one that it did not send you to.
 */
final class ZeroPing {
    private static final String KEY = "zero_ping_etherwarp";
    /** An etherwarp that has no answer by then did not work, in ms. */
    private static final long LOST = 1000;
    /** The server can put you a bit higher on the block than this does. */
    private static final double NEAR = 1;
    /** What the game waits for after a right click, so with this one it was in this tick. */
    private static final int JUST_CLICKED = 4;
    // Reflection, because a mixin accessor could not be updated live.
    private static final Field CLICKED = field(Minecraft.class, "rightClickDelay");
    private static final Field PREDICTIONS = field(ClientLevel.class, "blockStatePredictionHandler");
    private static final Field TELEPORT = field(BlockStatePredictionHandler.class, "lastTeleportSequence");
    /** Where the server knows you are. The game sends your place when you are not there any more. */
    private static final Field[] SENT = {field(LocalPlayer.class, "xLast"), field(LocalPlayer.class, "yLast"), field(LocalPlayer.class, "zLast")};
    private static final Field REMINDER = field(LocalPlayer.class, "positionReminder");

    private record Warp(Vec3 to, long at) {}

    private final Etherwarp etherwarp;
    /** Those without an answer, the oldest first. */
    private final List<Warp> waiting = new ArrayList<>();
    private LocalPlayer player;
    /** Where the server has you, for when it does not work. */
    private Vec3 home;
    /** How far above the block the server puts you. */
    private double above = 1;
    /** After one that did not work, the next one waits for the server to show that they do. */
    private boolean works = true;
    private Vec3 tested;
    private int actions;
    private Vec3 aimed;
    /** How you were before an answer moved you. */
    private Vec3 place;
    private Vec3 placeBefore;
    private Vec3 motion;
    private float yaw;
    private float pitch;
    private boolean turnedBack;

    ZeroPing(Etherwarp etherwarp) {
        this.etherwarp = etherwarp;
    }

    private static Field field(Class<?> owner, String name) {
        try {
            Field field = owner.getDeclaredField(name);
            field.setAccessible(true);
            return field;
        } catch (NoSuchFieldException e) {
            throw new ExceptionInInitializerError(e);
        }
    }

    /** What the server gets to see: your place before this tick, and the way you look now. */
    void beforeKeys(Minecraft mc) {
        check(mc);
        aimed = null;
        if (mc.player == null || !mc.player.isShiftKeyDown() || mc.player.isPassenger() || !Eclipse.CONFIG.on(KEY, false)) return;
        actions = predictions(mc).currentSequence();
        Vec3 from = waiting.isEmpty() ? mc.player.position() : waiting.getLast().to;
        BlockPos block = etherwarp.aimed(mc, from.add(0, mc.player.getEyeHeight(), 0));
        if (block != null && Etherwarp.hasRoom(mc, block)) aimed = Vec3.atBottomCenterOf(block).add(0, above, 0);
    }

    /** After the game has sent the click and your last place. */
    void tick(Minecraft mc) {
        check(mc);
        if (mc.player == null) return;
        try {
            // Left behind by a version before a live update.
            if (waiting.isEmpty() && Double.isNaN(SENT[0].getDouble(mc.player))) speak(mc.player.position());
            long now = System.nanoTime() / 1_000_000;
            if (!waiting.isEmpty() && now - waiting.getFirst().at > LOST) {
                works = false;
                waiting.clear();
                put(home, home);
                speak(home);
            }
            if (aimed != null && predictions(mc).currentSequence() != actions && CLICKED.getInt(mc) == JUST_CLICKED) {
                if (works) warp(aimed, now);
                else tested = aimed;
            }
            aimed = null;
        } catch (IllegalAccessException e) {
            throw new IllegalStateException(e);
        }
        remember();
    }

    private void warp(Vec3 to, long now) throws IllegalAccessException {
        if (waiting.isEmpty()) home = player.position();
        waiting.add(new Warp(to, now));
        // The game compares your place with these, and nothing is ever farther from this than anything.
        for (Field sent : SENT) sent.setDouble(player, Double.NaN);
        REMINDER.setInt(player, -1_000_000);
        put(to, to);
        player.setDeltaMovement(Vec3.ZERO);
        player.fallDistance = 0;
    }

    /** Whether the server has moved you since the last time, which the game has already done by now. */
    void check(Minecraft mc) {
        if (mc.player != player) {
            player = mc.player;
            waiting.clear();
            tested = null;
            works = true;
        }
        if (player == null || waiting.isEmpty() && tested == null) return;
        try {
            var predictions = predictions(mc);
            if (TELEPORT.getInt(predictions) != predictions.currentSequence()) return;
            TELEPORT.setInt(predictions, predictions.currentSequence() - 1);
            Vec3 there = player.position();
            if (tested != null) {
                works = there.closerThan(tested, NEAR);
                tested = null;
                return;
            }
            int done = done(waiting.stream().map(Warp::to).toList(), there);
            if (done == 0) {
                // The server wants you somewhere else.
                works = false;
                waiting.clear();
                speak(there);
                return;
            }
            Vec3 off = there.subtract(waiting.get(done - 1).to);
            waiting.subList(0, done).clear();
            home = there;
            above += off.y;
            // Only the last one tells how much higher you are now.
            if (!waiting.isEmpty()) off = Vec3.ZERO;
            else speak(there);
            put(place.add(off), placeBefore.add(off));
            player.setDeltaMovement(motion);
            player.setYRot(yaw);
            player.setXRot(pitch);
            turnedBack = true;
        } catch (IllegalAccessException e) {
            throw new IllegalStateException(e);
        }
    }

    /** How many of these have their answer when the server moved you there. */
    static int done(List<Vec3> waiting, Vec3 there) {
        for (int i = 0; i < waiting.size(); i++) if (waiting.get(i).closerThan(there, NEAR)) return i + 1;
        return 0;
    }

    /** From now on the server hears again when you are not there any more. */
    private void speak(Vec3 known) throws IllegalAccessException {
        SENT[0].setDouble(player, known.x);
        SENT[1].setDouble(player, known.y);
        SENT[2].setDouble(player, known.z);
        REMINDER.setInt(player, 0);
    }

    private void put(Vec3 to, Vec3 before) {
        player.setPos(to);
        player.xo = player.xOld = before.x;
        player.yo = player.yOld = before.y;
        player.zo = player.zOld = before.z;
    }

    private void remember() {
        place = player.position();
        placeBefore = new Vec3(player.xo, player.yo, player.zo);
        motion = player.getDeltaMovement();
        yaw = player.getYRot();
        pitch = player.getXRot();
    }

    /** Called for each frame, right before the camera goes where you are. */
    float yaw(Minecraft mc, float now) {
        check(mc);
        if (player == null) return now;
        yaw = player.getYRot();
        pitch = player.getXRot();
        return turnedBack ? yaw : now;
    }

    float pitch(Minecraft mc, float now) {
        boolean was = turnedBack;
        turnedBack = false;
        return was && player != null ? player.getXRot() : now;
    }

    private static BlockStatePredictionHandler predictions(Minecraft mc) {
        try {
            return (BlockStatePredictionHandler) PREDICTIONS.get(mc.level);
        } catch (IllegalAccessException e) {
            throw new IllegalStateException(e);
        }
    }
}
