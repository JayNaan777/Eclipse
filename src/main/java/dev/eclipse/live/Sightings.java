package dev.eclipse.live;

import dev.eclipse.Eclipse;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.animal.golem.IronGolem;
import net.minecraft.world.level.Level;

/** Marks the corpses you have seen until they are searched, the Endstone Protector while it is up, and the Wormhole Core. */
final class Sightings {
    private static final int EVERY = 10;
    private static final String PROTECTOR = "Endstone Protector";
    private static final String CORE = "Wormhole Core";

    private final Waypoints waypoints;
    private final ChatAlerts alerts;
    /** Where the Wormhole Core was, or null. */
    private BlockPos core;
    private Level level;
    private int ticks;

    Sightings(Waypoints waypoints, ChatAlerts alerts) {
        this.waypoints = waypoints;
        this.alerts = alerts;
    }

    void tick(Minecraft mc) {
        if (ticks++ % EVERY != 0 || mc.level == null || mc.player == null) return;
        boolean corpses = Eclipse.CONFIG.on("corpses", true);
        boolean protector = Eclipse.CONFIG.on("protector_waypoint", true);
        wormhole(mc);
        if (!corpses && !protector) return;
        List<Entity> named = new ArrayList<>();
        List<BlockPos> searched = new ArrayList<>();
        for (Entity entity : mc.level.entitiesForRendering()) {
            String text = NameTags.text(entity);
            if (text.isEmpty()) continue;
            if (text.contains("☠")) named.add(entity);
            if (isSearched(text)) searched.add(entity.blockPosition().below());
            if (protector && isProtector(text)) {
                Entity golem = NameTags.mob(entity, other -> other instanceof IronGolem);
                waypoints.markMoving(mc, PROTECTOR, (golem == null ? entity : golem).blockPosition());
            }
        }
        if (Widget.INFO.protector().matches("(?i)(?:resting|rising).*")) waypoints.unmark(PROTECTOR);
        if (!corpses) return;
        for (Entity entity : mc.level.entitiesForRendering()) {
            // Only what you could see yourself.
            if (!isWaiting(NameTags.text(entity)) || !mc.player.hasLineOfSight(entity)) continue;
            // The name can be on a line of its own, right above.
            String name = named.stream().filter(other -> Waypoints.near(other.blockPosition(), entity.blockPosition())).map(other -> corpse(NameTags.text(other))).findFirst().orElse("Corpse");
            waypoints.mark(mc, name, entity.blockPosition().below());
        }
        searched.forEach(at -> waypoints.unmark(mc, at));
    }

    /** Marked once you have seen it, until you are back there and it is gone. */
    private void wormhole(Minecraft mc) {
        if (mc.level != level) core = null;
        level = mc.level;
        if (!Eclipse.CONFIG.on("wormhole_core", true)) return;
        for (Entity entity : mc.level.entitiesForRendering()) {
            if (!isCore(NameTags.text(entity))) continue;
            // Its text floats above it.
            BlockPos at = entity.blockPosition().below(2);
            boolean known = core != null && core.closerThan(at, 6);
            if (!known && !mc.player.hasLineOfSight(entity)) continue;
            if (!known) {
                alerts.show(Component.literal("Wormhole Core found").withColor(0xFF55FF));
                ChatAlerts.play(mc, "wormhole_core.sound", "Pling");
            }
            core = at;
            waypoints.markMoving(mc, CORE, at);
            return;
        }
        if (core == null || !core.closerThan(mc.player.blockPosition(), 16)) return;
        core = null;
        waypoints.unmark(CORE);
    }

    static boolean isCore(String text) {
        String lower = text.toLowerCase(Locale.ROOT);
        return lower.contains("wormhole core") || lower.contains("one hit shatters it");
    }

    /** Not a pet, which has a level or its owner's name. */
    static boolean isProtector(String text) {
        String lower = text.toLowerCase(Locale.ROOT);
        return lower.contains("endstone protector") && !lower.contains("[lvl") && !lower.contains("'s endstone");
    }

    static boolean isWaiting(String text) {
        String lower = text.toLowerCase(Locale.ROOT);
        return lower.contains("right-click") && lower.contains("search") && !isSearched(text);
    }

    static boolean isSearched(String text) {
        return text.toLowerCase(Locale.ROOT).contains("(searched)");
    }

    /** The name in the line with the skull. */
    static String corpse(String text) {
        String name = text.lines().filter(line -> line.contains("☠")).findFirst().orElse("").replace("☠", "").strip();
        return name.isEmpty() ? "Corpse" : name;
    }
}
