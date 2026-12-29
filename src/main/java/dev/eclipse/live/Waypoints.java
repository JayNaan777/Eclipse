package dev.eclipse.live;

import com.google.gson.Gson;
import com.google.gson.JsonParseException;
import com.google.gson.reflect.TypeToken;
import dev.eclipse.Eclipse;
import java.util.ArrayList;
import java.util.List;
import java.util.regex.Pattern;
import java.util.stream.Stream;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.core.BlockPos;
import net.minecraft.gizmos.Gizmos;
import net.minecraft.world.phys.Vec3;

/** Saved spots, drawn as name and distance where they are in the world. */
final class Waypoints {
    // shortcut: a place is server plus dimension, add the area name if DragSim islands share a dimension
    record Waypoint(String place, String name, int x, int y, int z, Shade colour) {
        Waypoint {
            // Saved before there were colours.
            if (colour == null) colour = Shade.AMBER;
        }

        Waypoint withColour(Shade other) {
            return new Waypoint(place, name, x, y, z, other);
        }
    }

    /** A spot from chat, the storage search or one that Eclipse found. It goes away by itself. */
    private record Shared(Waypoint waypoint, long ends, boolean found) {}

    private record Marker(Vec3 spot, String text, int width, int colour) {}

    private static final String KEY = "waypoints";
    private static final int BEAM = 200;
    private static final long SHARED_FOR = 120_000;
    private static final Pattern COORDINATES = Pattern.compile("(?i)\\bx:? ?(-?\\d{1,8})[, ]+y:? ?(-?\\d{1,4})[, ]+z:? ?(-?\\d{1,8})\\b");
    private static final Pattern CHEST = Pattern.compile("(.+) at (-?\\d{1,8}), (-?\\d{1,8}), (-?\\d{1,8}) \\((.+)\\)");
    private static final Gson GSON = new Gson();

    private final List<Waypoint> all = load();
    private final List<Shared> shared = new ArrayList<>();
    private List<Marker> markers = List.of();

    void tick(Minecraft mc) {
        long now = System.nanoTime() / 1_000_000;
        shared.removeIf(spot -> spot.ends <= now);
        if (mc.level == null || mc.player == null) {
            markers = List.of();
            return;
        }
        String place = place(mc);
        // What a module of its own marks has a switch there.
        boolean hidden = Eclipse.CONFIG.get("waypoints.show", "").equals("Hidden");
        markers = Stream.concat(hidden ? Stream.empty() : all.stream(), shared.stream().filter(spot -> spot.found || !hidden).map(Shared::waypoint)).filter(waypoint -> waypoint.place.equals(place)).map(waypoint -> {
            Vec3 spot = new Vec3(waypoint.x + 0.5, waypoint.y + 1, waypoint.z + 0.5);
            String text = waypoint.name + " " + Math.round(spot.distanceTo(mc.player.position())) + "m";
            return new Marker(spot, text, mc.font.width(text), 0xFF000000 | waypoint.colour.from);
        }).toList();
    }

    /** A beam at every marker, and a line to it if you like, seen through walls like the marker itself. */
    void drawBeams(Minecraft mc) {
        boolean beams = !Eclipse.CONFIG.get("waypoints.beams", "").equals("Off");
        boolean lines = Eclipse.CONFIG.get("waypoints.lines", "").equals("On");
        if (markers.isEmpty() || !beams && !lines) return;
        var camera = mc.gameRenderer.getMainCamera();
        // From where you look, a little in front of the camera.
        Vec3 from = camera.position().add(new Vec3(camera.forwardVector()));
        try (var drawing = mc.levelRenderer.collectPerFrameGizmos()) {
            for (Marker marker : markers) {
                if (beams) Gizmos.line(marker.spot, marker.spot.add(0, BEAM, 0), marker.colour, 4).setAlwaysOnTop();
                if (lines) Gizmos.line(from, marker.spot, marker.colour, 2).setAlwaysOnTop();
            }
        }
    }

    void draw(GuiGraphicsExtractor g, Minecraft mc) {
        for (Marker marker : markers) label(g, mc, marker.spot, marker.text, marker.width, marker.colour);
    }

    /** A text where a spot is on the screen, however far away. */
    static void label(GuiGraphicsExtractor g, Minecraft mc, Vec3 spot, String text, int width, int colour) {
        var camera = mc.gameRenderer.getMainCamera();
        // Points behind the camera would be projected mirrored in front of it.
        if (spot.subtract(camera.position()).toVector3f().dot(camera.forwardVector()) <= 0) return;
        Vec3 at = mc.gameRenderer.projectPointToScreen(spot);
        if (Math.abs(at.x) > 1 || Math.abs(at.y) > 1) return;
        int x = (int) ((at.x + 1) / 2 * g.guiWidth());
        int y = (int) ((1 - at.y) / 2 * g.guiHeight());
        int left = x - width / 2 - 4;
        g.fill(left, y - 7, left + width + 8, y + 5, 0xB0101018);
        g.fill(left, y + 5, left + width + 8, y + 6, colour);
        g.text(mc.font, text, left + 4, y - 5, 0xFFFFFFFF);
    }

    /** Marks a chest from the storage search, or does nothing when the storage has no spot in the world. */
    boolean markChest(Minecraft mc, String where) {
        Waypoint chest = mc.level == null ? null : chest(Waypoints.world(mc), where);
        if (chest == null) return false;
        mark(chest, false);
        return true;
    }

    // shortcut: takes the world for a minecraft: one, save the full name in Storage if a server uses its own prefix
    /** Reads "Chest at 1, 2, 3 (overworld)", the way Storage names a chest. */
    static Waypoint chest(String world, String where) {
        var found = CHEST.matcher(where);
        return found.matches() ? new Waypoint(world + "|minecraft:" + found.group(5), found.group(1), Integer.parseInt(found.group(2)), Integer.parseInt(found.group(3)), Integer.parseInt(found.group(4)), Shade.GREEN) : null;
    }

    /** For something that stays where it is. There can be several with one name. */
    void mark(Minecraft mc, String name, BlockPos at) {
        unmark(mc, at);
        shared.add(new Shared(spot(mc, name, at, Shade.PINK), System.nanoTime() / 1_000_000 + SHARED_FOR, true));
    }

    /** For something that moves. Its old mark goes away. */
    void markMoving(Minecraft mc, String name, BlockPos at) {
        markMoving(mc, name, at, Shade.PINK);
    }

    void markMoving(Minecraft mc, String name, BlockPos at, Shade colour) {
        mark(spot(mc, name, at, colour), true);
    }

    void unmark(Minecraft mc, BlockPos at) {
        String place = place(mc);
        shared.removeIf(old -> old.found && old.waypoint.place.equals(place) && near(new BlockPos(old.waypoint.x, old.waypoint.y, old.waypoint.z), at));
    }

    void unmark(String name) {
        shared.removeIf(old -> old.found && old.waypoint.name.equals(name));
    }

    /** Close enough to belong to the same thing. */
    static boolean near(BlockPos a, BlockPos b) {
        return Math.abs(a.getX() - b.getX()) <= 1 && Math.abs(a.getZ() - b.getZ()) <= 1 && Math.abs(a.getY() - b.getY()) <= 3;
    }

    private static Waypoint spot(Minecraft mc, String name, BlockPos at, Shade colour) {
        return new Waypoint(place(mc), name, at.getX(), at.getY(), at.getZ(), colour);
    }

    private void mark(Waypoint spot, boolean found) {
        shared.removeIf(old -> old.waypoint.name.equals(spot.name));
        shared.add(new Shared(spot, System.nanoTime() / 1_000_000 + SHARED_FOR, found));
    }

    /** Marks coordinates another player posts, the newest per player. */
    void chat(Minecraft mc, String line) {
        if (mc.level == null || Eclipse.CONFIG.get("waypoints.chat", "").equals("Off")) return;
        Waypoint spot = posted(place(mc), line);
        if (spot == null || spot.name.equals(mc.getUser().getName())) return;
        mark(spot, false);
    }

    /** The spot in a chat line, named after who wrote it, or null. */
    static Waypoint posted(String place, String line) {
        var found = COORDINATES.matcher(line);
        int said = line.indexOf(": ");
        // Without a sender it is the server talking, often about your own position.
        if (said < 0 || !found.find(said)) return null;
        // Without the icons after a name there can be a space left.
        String before = line.substring(0, said).stripTrailing();
        String sender = before.substring(before.lastIndexOf(' ') + 1);
        return new Waypoint(place, sender, Integer.parseInt(found.group(1)), Integer.parseInt(found.group(2)), Integer.parseInt(found.group(3)), Shade.BLUE);
    }

    List<Waypoint> here(Minecraft mc) {
        if (mc.level == null || mc.player == null) return List.of();
        String place = place(mc);
        return all.stream().filter(waypoint -> waypoint.place.equals(place)).toList();
    }

    void addHere(Minecraft mc, String name) {
        var at = mc.player.blockPosition();
        all.add(new Waypoint(place(mc), name.isBlank() ? "Waypoint" : name.strip(), at.getX(), at.getY(), at.getZ(), Shade.AMBER));
        save();
    }

    /** Those of another mod, without the ones you have. How many were new. A spot without a world is in the one you are in. */
    int add(Minecraft mc, List<Import.Spot> spots) {
        int before = all.size();
        for (Import.Spot spot : spots) {
            if (spot.place().isEmpty() && mc.level == null) continue;
            String place = spot.place().isEmpty() ? place(mc) : spot.place();
            if (all.stream().noneMatch(old -> old.place.equalsIgnoreCase(place) && old.x == spot.x() && old.y == spot.y() && old.z == spot.z())) all.add(new Waypoint(place, spot.name(), spot.x(), spot.y(), spot.z(), Shade.AMBER));
        }
        if (all.size() > before) save();
        return all.size() - before;
    }

    void nextColour(Waypoint waypoint) {
        Shade[] shades = Shade.values();
        all.set(all.indexOf(waypoint), waypoint.withColour(shades[(waypoint.colour.ordinal() + 1) % shades.length]));
        save();
    }

    void remove(Waypoint waypoint) {
        all.remove(waypoint);
        save();
    }

    private void save() {
        Eclipse.CONFIG.set(KEY, GSON.toJson(all));
        Settings.save();
    }

    private static List<Waypoint> load() {
        String json = Eclipse.CONFIG.get(KEY, "[]");
        try {
            return parse(json);
        } catch (JsonParseException e) {
            Eclipse.LOG.error("Could not read the saved waypoints, kept them as waypoints_broken", e);
            Eclipse.CONFIG.set("waypoints_broken", json);
            Settings.save();
            return new ArrayList<>();
        }
    }

    static List<Waypoint> parse(String json) {
        List<Waypoint> list = GSON.fromJson(json, new TypeToken<List<Waypoint>>() {});
        if (list == null || list.stream().anyMatch(w -> w == null || w.place == null || w.name == null)) throw new JsonParseException("incomplete waypoint");
        return new ArrayList<>(list);
    }

    static String place(Minecraft mc) {
        return world(mc) + "|" + mc.level.dimension().identifier();
    }

    /** The server address, or the name of a singleplayer world. */
    static String world(Minecraft mc) {
        var server = mc.getCurrentServer();
        var local = mc.getSingleplayerServer();
        return server != null ? server.ip : local != null ? local.getWorldData().getLevelName() : "";
    }
}
