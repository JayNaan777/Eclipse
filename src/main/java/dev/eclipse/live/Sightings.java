package dev.eclipse.live;

import dev.eclipse.Eclipse;
import java.util.Comparator;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.function.Predicate;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.gizmos.GizmoStyle;
import net.minecraft.gizmos.Gizmos;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.monster.warden.Warden;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.animal.golem.IronGolem;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

/** Marks what you have seen: corpses until they are searched, the Wormhole Core, the portal out, your next star of Orion and the way to it, and the Warden and the Protector while they are up. */
final class Sightings {
    private static final int EVERY = 10;
    private static final int OPEN = 20_000;
    private static final int LEAVING = 5000;
    private static final double AROUND = 4;
    /** From this far a boss is still sent to you. */
    private static final int GONE = 32;
    private static final int COLOUR = 0xFF55FF;
    private static final String PROTECTOR = "Endstone Protector";
    private static final String WARDEN = "Warden";
    private static final String CORE = "Wormhole Core";
    private static final String PORTAL = "Return Portal";
    /** "✦ Fallen Star 3/7", and how to mine it on the next line. */
    private static final Pattern STAR = Pattern.compile("✦ Fallen Star (\\d+/\\d+)");

    private final Waypoints waypoints;
    private final ChatAlerts alerts;
    /** Where they are and what they are called. */
    private final Map<BlockPos, String> corpses = new HashMap<>();
    /** Where they were seen, or null. */
    private BlockPos core;
    private BlockPos portal;
    /** The texts of the tendrils you have seen. */
    private List<Entity> tendrils = List.of();
    /** The mark of the next star and where it is, or null. */
    private String star;
    private BlockPos starAt;
    private List<BlockPos> way = List.of();
    private BlockPos wayFrom;
    private BlockPos wayTo;
    private long wormhole = System.nanoTime() / 1_000_000 - OPEN;
    private boolean inside;
    /** How many times in a row it was another area. */
    private int outside;
    private long leftUntil = System.nanoTime() / 1_000_000;
    /** Where the Warden was last, or null. */
    private BlockPos warden;
    private Level level;
    private int ticks;

    Sightings(Waypoints waypoints, ChatAlerts alerts) {
        this.waypoints = waypoints;
        this.alerts = alerts;
    }

    void tick(Minecraft mc) {
        if (ticks++ % EVERY != 0 || mc.level == null || mc.player == null) return;
        if (mc.level != level) {
            leave();
            if (star != null) waypoints.unmark(star);
            star = null;
        }
        level = mc.level;
        warden(mc);
        Map<Entity, String> tags = new LinkedHashMap<>();
        for (Entity entity : mc.level.entitiesForRendering()) {
            String text = NameTags.text(entity);
            if (!text.isEmpty()) tags.put(entity, text);
        }
        opened(mc, tags);
        star(mc, tags);
        protector(mc, tags);
        long now = System.nanoTime() / 1_000_000;
        if (left(Widget.INFO.area())) leftUntil = now + LEAVING;
        // The texts of the cave can stay for a moment after you left.
        if (now < leftUntil) {
            leave();
            return;
        }
        core = follow(mc, tags, "wormhole_core", CORE, Sightings::isCore, 2, core, "On", "Pling");
        portal = follow(mc, tags, "return_portal", PORTAL, text -> text.toLowerCase(Locale.ROOT).contains("return portal"), 3, portal, "Off", "Off");
        boolean marked = Eclipse.CONFIG.on("return_portal", true) && !Eclipse.CONFIG.get("return_portal.tendrils", "On").equals("Off");
        tendrils = marked ? tags.keySet().stream().filter(tag -> isTendril(tags.get(tag)) && (tendrils.contains(tag) || sees(mc, tag))).toList() : List.of();
        corpses(mc, tags);
    }

    /** True once, when the sidebar names another area than the Wormhole Cave you were in. */
    boolean left(String area) {
        boolean cave = area.toLowerCase(Locale.ROOT).contains("wormhole");
        outside = cave ? 0 : outside + 1;
        if (cave) inside = true;
        // The sidebar can be without its area for a moment while it is written anew.
        if (!inside || outside < (area.isEmpty() ? 6 : 2)) return false;
        inside = false;
        return true;
    }

    private void leave() {
        // By name, because you can be in another world by now.
        corpses.values().forEach(waypoints::unmark);
        corpses.clear();
        waypoints.unmark(CORE);
        waypoints.unmark(PORTAL);
        core = null;
        portal = null;
        tendrils = List.of();
    }

    /** Until you are near where it was and it is gone. */
    private void warden(Minecraft mc) {
        if (marks("warden")) for (Entity entity : mc.level.entitiesForRendering()) {
            if (!(entity instanceof Warden) && !isWarden(NameTags.text(entity)) || !entity.isAlive()) continue;
            Entity mob = NameTags.mob(entity, other -> !(other instanceof Player));
            warden = (mob == null ? entity : mob).blockPosition();
            waypoints.markMoving(mc, WARDEN, warden);
            return;
        }
        if (warden == null || marks("warden") && !warden.closerThan(mc.player.blockPosition(), GONE)) return;
        waypoints.unmark(WARDEN);
        warden = null;
    }

    private static boolean marks(String which) {
        return Eclipse.CONFIG.on("protector_waypoint", true) && !Eclipse.CONFIG.get("protector_waypoint." + which, "On").equals("Off");
    }

    private void protector(Minecraft mc, Map<Entity, String> tags) {
        if (!marks("protector")) {
            waypoints.unmark(PROTECTOR);
            return;
        }
        tags.forEach((entity, text) -> {
            if (!isProtector(text)) return;
            Entity golem = NameTags.mob(entity, other -> other instanceof IronGolem);
            waypoints.markMoving(mc, PROTECTOR, (golem == null ? entity : golem).blockPosition());
        });
        if (Widget.INFO.protector().matches("(?i)(?:resting|rising).*")) waypoints.unmark(PROTECTOR);
    }

    private void corpses(Minecraft mc, Map<Entity, String> tags) {
        if (!Eclipse.CONFIG.on("corpses", true)) {
            corpses.keySet().forEach(at -> waypoints.unmark(mc, at));
            corpses.clear();
            return;
        }
        List<BlockPos> searched = tags.entrySet().stream().filter(tag -> isSearched(tag.getValue())).map(tag -> tag.getKey().blockPosition().below()).toList();
        corpses.keySet().removeIf(at -> {
            if (searched.stream().noneMatch(done -> Waypoints.near(done, at))) return false;
            waypoints.unmark(mc, at);
            return true;
        });
        tags.forEach((entity, text) -> {
            BlockPos at = entity.blockPosition().below();
            if (!isWaiting(text) || searched.stream().anyMatch(done -> Waypoints.near(done, at))) return;
            BlockPos known = corpses.keySet().stream().filter(other -> Waypoints.near(other, at)).findFirst().orElse(null);
            // Only what you could see yourself.
            if (known == null && !sees(mc, entity)) return;
            // The name can be on a line of its own, right above.
            String name = tags.entrySet().stream().filter(other -> other.getValue().contains("☠") && Waypoints.near(other.getKey().blockPosition(), entity.blockPosition()))
                .map(other -> corpse(other.getValue())).findFirst().orElse("Corpse");
            corpses.put(known == null ? at : known, name);
            if (known != null || Eclipse.CONFIG.get("corpses.banner", "On").equals("Off")) return;
            alerts.show(Component.literal(name + " found").withColor(0x55FF55));
            ChatAlerts.play(mc, "corpses.sound", "Off");
        });
        corpses.forEach((at, name) -> waypoints.mark(mc, name, at));
    }

    /** "Step in, closes in 20s" floats over a wormhole that opened. */
    private void opened(Minecraft mc, Map<Entity, String> tags) {
        if (tags.values().stream().noneMatch(Sightings::isOpen)) return;
        long now = System.nanoTime() / 1_000_000;
        boolean fresh = now - wormhole > OPEN;
        wormhole = now;
        if (!fresh || !Eclipse.CONFIG.on("wormhole_alert", true)) return;
        alerts.show(Component.literal("Wormhole opened").withColor(COLOUR));
        ChatAlerts.play(mc, "wormhole_alert.sound", "Pling");
    }

    /** Whether nothing but what it belongs to is in the way. The text itself can hang in the blocks of a portal. */
    private static boolean sees(Minecraft mc, Entity tag) {
        Vec3 to = tag.position();
        var hit = mc.level.clip(new ClipContext(mc.player.getEyePosition(), to, ClipContext.Block.VISUAL, ClipContext.Fluid.NONE, mc.player));
        return hit.getType() == HitResult.Type.MISS || hit.getLocation().closerThan(to, AROUND);
    }

    /** Marked once you have seen its text, which floats above it, until you are back there and it is gone. */
    private BlockPos follow(Minecraft mc, Map<Entity, String> tags, String key, String name, Predicate<String> is, int above, BlockPos known, String banner, String sound) {
        if (!Eclipse.CONFIG.on(key, true)) {
            if (known != null) waypoints.unmark(name);
            return null;
        }
        for (var tag : tags.entrySet()) {
            if (!is.test(tag.getValue())) continue;
            BlockPos at = tag.getKey().blockPosition().below(above);
            boolean fresh = known == null || !known.closerThan(at, 6);
            if (fresh && !sees(mc, tag.getKey())) continue;
            if (fresh && Eclipse.CONFIG.get(key + ".banner", banner).equals("On")) alerts.show(Component.literal(name + " found").withColor(COLOUR));
            if (fresh) ChatAlerts.play(mc, key + ".sound", sound);
            waypoints.markMoving(mc, name, at);
            return at;
        }
        if (known == null) return null;
        if (known.closerThan(mc.player.blockPosition(), 16)) {
            waypoints.unmark(name);
            return null;
        }
        waypoints.markMoving(mc, name, known);
        return known;
    }

    /** The nearest one that has its text. It stays marked until you are there and it is gone, or the next one shows up. */
    private void star(Minecraft mc, Map<Entity, String> tags) {
        if (star != null) waypoints.unmark(star);
        Entity next = tags.keySet().stream().filter(entity -> !star(tags.get(entity)).isEmpty()).min(Comparator.comparingDouble(mc.player::distanceToSqr)).orElse(null);
        if (next != null) {
            star = star(tags.get(next));
            // Its text floats above it.
            starAt = next.blockPosition().below(2);
        } else if (star != null && starAt.closerThan(mc.player.blockPosition(), 16)) star = null;
        if (!Eclipse.CONFIG.on("orion_stars", true)) star = null;
        if (star == null) return;
        if (!Eclipse.CONFIG.get("orion_stars.mark", "On").equals("Off")) waypoints.markMoving(mc, star, starAt, shade());
        BlockPos from = mc.player.blockPosition();
        if (!path() || from.equals(wayFrom) && starAt.equals(wayTo)) return;
        wayFrom = from;
        wayTo = starAt;
        way = Footpath.find(at -> !mc.level.getBlockState(at).getCollisionShape(mc.level, at).isEmpty(), from, starAt);
    }

    private static Shade shade() {
        return Shade.named(Eclipse.CONFIG.get("orion_stars.colour", "Pink"));
    }

    private static boolean path() {
        return !Eclipse.CONFIG.get("orion_stars.path", "On").equals("Off");
    }

    /** Boxes, seen through walls, around what you found in a wormhole. */
    void drawBoxes(Minecraft mc) {
        if (mc.player == null || mc.level != level || mc.options.hideGui || core == null && portal == null && tendrils.isEmpty()) return;
        try (var drawing = mc.levelRenderer.collectPerFrameGizmos()) {
            if (core != null) box(new AABB(core).inflate(0.3), COLOUR);
            if (portal != null) box(new AABB(portal).inflate(1), COLOUR);
            for (Entity tag : tendrils) if (!tag.isRemoved()) box(tendril(tag), 0xFF5555);
        }
    }

    private static void box(AABB around, int colour) {
        Gizmos.cuboid(around, GizmoStyle.strokeAndFill(0xFF000000 | colour, 3, 0x30000000 | colour)).setAlwaysOnTop();
    }

    // shortcut: without a mob under the text its box is a guess, measure one when its size is known
    private static AABB tendril(Entity tag) {
        Entity mob = NameTags.mob(tag, any -> !(any instanceof Player));
        return mob != null ? mob.getBoundingBox().inflate(0.1) : new AABB(tag.position().add(-1, -2.5, -1), tag.position().add(1, -0.3, 1));
    }

    /** The way along the ground to the star, and a straight line to it. */
    void draw(Minecraft mc) {
        boolean line = Eclipse.CONFIG.get("orion_stars.line", "Off").equals("On");
        if (star == null || mc.player == null || mc.level != level || mc.options.hideGui || !line && !path()) return;
        int colour = 0xFF000000 | shade().from;
        Vec3 end = Vec3.atCenterOf(starAt);
        try (var drawing = mc.levelRenderer.collectPerFrameGizmos()) {
            var camera = mc.gameRenderer.getMainCamera();
            if (line) Gizmos.line(camera.position().add(new Vec3(camera.forwardVector())), end, colour, 2).setAlwaysOnTop();
            if (!path()) return;
            Vec3 last = mc.player.getPosition(mc.getDeltaTracker().getGameTimeDeltaPartialTick(true)).add(0, 0.2, 0);
            // The first one is where you stand.
            for (BlockPos at : way.subList(Math.min(1, way.size()), way.size())) {
                Vec3 next = Vec3.atBottomCenterOf(at).add(0, 0.2, 0);
                Gizmos.line(last, next, colour, 4).setAlwaysOnTop();
                last = next;
            }
            Gizmos.line(last, end, colour, 4).setAlwaysOnTop();
        }
    }

    /** Also when Rift names is off, and it is written backwards. */
    static boolean isTendril(String text) {
        String lower = text.toLowerCase(Locale.ROOT);
        return lower.contains("gate tendril") || lower.contains("lirdnet etag");
    }

    static boolean isOpen(String text) {
        String lower = text.toLowerCase(Locale.ROOT);
        return lower.contains("step in") && lower.contains("closes in");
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

    /** The boss with its health, and not its core, heart or a pet. */
    static boolean isWarden(String text) {
        String lower = text.toLowerCase(Locale.ROOT).strip();
        return lower.matches("\\W*(?:the )?warden\\W*") || lower.contains("warden") && lower.contains("❤") && !lower.contains("[lvl") && !lower.contains("'s warden");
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
