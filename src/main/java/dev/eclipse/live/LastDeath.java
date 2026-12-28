package dev.eclipse.live;

import dev.eclipse.Eclipse;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;

/** Marks where you died, also on servers that bring you back without the death screen. */
final class LastDeath {
    private static final Pattern DIED = Pattern.compile("(?i)\\W*you (?:died|were killed|were slain|fell into the void|burned to death|drowned|suffocated)\\b.*");
    /** DragSim tells everyone, "[MVP+] Alex was killed by the void." */
    private static final Pattern KILLED = Pattern.compile("(?:\\[[A-Z+]+] )?(\\w{1,16}) was killed by .*");
    /** The teleport can come before the message. */
    private static final int RECENT = 40;
    private static final double JUMP = 8;

    private final Waypoints waypoints;
    private BlockPos at;
    private BlockPos left;
    private int sinceJump = RECENT;
    private boolean dead;

    LastDeath(Waypoints waypoints) {
        this.waypoints = waypoints;
    }

    void tick(Minecraft mc) {
        if (mc.player == null) {
            at = null;
            return;
        }
        BlockPos now = mc.player.blockPosition();
        sinceJump++;
        if (at != null && !at.closerThan(now, JUMP)) {
            left = at;
            sinceJump = 0;
        }
        at = now;
        if (mc.player.isDeadOrDying() && !dead) mark(mc, now);
        dead = mc.player.isDeadOrDying();
    }

    static boolean died(String line, String name) {
        Matcher killed = KILLED.matcher(line);
        return killed.matches() ? killed.group(1).equalsIgnoreCase(name) : DIED.matcher(line).matches();
    }

    void chat(Minecraft mc, String line) {
        // With a death screen it is marked already.
        if (dead || at == null || !died(line, mc.getUser().getName())) return;
        mark(mc, sinceJump < RECENT ? left : at);
    }

    private void mark(Minecraft mc, BlockPos spot) {
        if (Eclipse.CONFIG.on("last_death", true)) waypoints.markMoving(mc, "Last death", spot);
    }
}
