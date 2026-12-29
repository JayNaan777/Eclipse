package dev.eclipse.live;

import dev.eclipse.Eclipse;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.animal.golem.IronGolem;
import net.minecraft.world.level.Level;

/** Marks the corpses you have seen until they are searched, the Endstone Protector while it is up, the Wormhole Core and your next star of Orion. */
final class Sightings {
    private static final int EVERY = 10;
    private static final String PROTECTOR = "Endstone Protector";
    private static final String CORE = "Wormhole Core";
    /** "✦ Fallen Star 3/7", and how to mine it on the next line. */
    private static final Pattern STAR = Pattern.compile("✦ Fallen Star (\\d+/\\d+)");

    private final Waypoints waypoints;
    private final ChatAlerts alerts;
    /** Where the Wormhole Core was, or null. */
    private BlockPos core;
    /** The mark of the next star and where it is, or null. */
    private String star;
    private BlockPos starAt;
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
        if (mc.level != level) {
            core = null;
            star = null;
        }
        level = mc.level;
        wormhole(mc);
        star(mc);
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

    /** The nearest one that has its text. It stays marked until you are there and it is gone, or the next one shows up. */
    private void star(Minecraft mc) {
        if (!Eclipse.CONFIG.on("orion_stars", true)) return;
        List<Entity> stars = new ArrayList<>();
        for (Entity entity : mc.level.entitiesForRendering()) if (!star(NameTags.text(entity)).isEmpty()) stars.add(entity);
        Entity next = stars.stream().min(Comparator.comparingDouble(mc.player::distanceToSqr)).orElse(null);
        if (next == null && (star == null || !starAt.closerThan(mc.player.blockPosition(), 16))) return;
        if (star != null) waypoints.unmark(star);
        star = next == null ? null : star(NameTags.text(next));
        if (star == null) return;
        // Its text floats above it.
        starAt = next.blockPosition().below(2);
        waypoints.markMoving(mc, star, starAt);
    }

    /** "Star 3/7", or an empty text for anything else. */
    static String star(String text) {
        Matcher found = STAR.matcher(text.strip());
        return found.lookingAt() ? "Star " + found.group(1) : "";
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
