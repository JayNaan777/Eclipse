package dev.eclipse.live;

import com.google.gson.Gson;
import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.google.gson.JsonParseException;
import com.google.gson.JsonParser;
import com.google.gson.reflect.TypeToken;
import dev.eclipse.Eclipse;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.core.BlockPos;
import net.minecraft.gizmos.GizmoStyle;
import net.minecraft.gizmos.Gizmos;
import net.minecraft.network.chat.Component;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

/** Spots to visit in order, round and round, such as the veins of a mining route. */
final class Routes implements TextList {
    record Route(String place, List<int[]> spots) {}

    private static final String KEY = "routes";
    private static final String CURRENT = "routes.current";
    private static final int MOST = 1000;
    /** So a spot you leave out does not stop the route. */
    private static final int SKIP = 3;
    private static final Gson GSON = new Gson();

    private final Map<String, Route> routes = load();
    private String current = Eclipse.CONFIG.get(CURRENT, "");
    /** The spot to go to, or -1 to start at the nearest. */
    private int next = -1;
    private boolean held;
    private boolean here;

    void tick(Minecraft mc) {
        here = false;
        if (mc.player == null || mc.level == null || !Eclipse.CONFIG.on("route", false)) return;
        boolean down = mc.screen == null && Keys.down(mc, "route.key", "N");
        if (down && !held) addSpot(mc);
        held = down;
        Route route = routes.get(current);
        here = route != null && !route.spots.isEmpty() && route.place.equals(Waypoints.place(mc));
        if (!here) return;
        double[] away = route.spots.stream().mapToDouble(spot -> Math.sqrt(block(spot).distToCenterSqr(mc.player.position()))).toArray();
        if (next < 0 || next >= away.length) next = nearest(away);
        next = advance(away, next, Eclipse.CONFIG.number("route.within", 4));
    }

    static int nearest(double[] away) {
        int best = 0;
        for (int i = 1; i < away.length; i++) if (away[i] < away[best]) best = i;
        return best;
    }

    /** The spot after the one you reached, or the same one while you are on the way. */
    static int advance(double[] away, int next, double within) {
        for (int i = 0; i < Math.min(SKIP, away.length); i++) if (away[(next + i) % away.length] <= within) return (next + i + 1) % away.length;
        return next;
    }

    /** The block you look at, or the one you stand on. */
    private void addSpot(Minecraft mc) {
        BlockPos at = mc.hitResult instanceof BlockHitResult hit && hit.getType() == HitResult.Type.BLOCK ? hit.getBlockPos() : mc.player.blockPosition().below();
        String place = Waypoints.place(mc);
        Route route = routes.get(current);
        if (route == null || !route.place.equals(place) && !route.spots.isEmpty()) {
            create("Route " + (routes.size() + 1), new ArrayList<>(), place);
            route = routes.get(current);
        }
        if (route.spots.size() >= MOST) return;
        route.spots.add(new int[] {at.getX(), at.getY(), at.getZ()});
        save();
        mc.gui.setOverlayMessage(Component.literal(current + ": spot " + route.spots.size()).withColor(0xFFC46B), false);
    }

    private void create(String name, List<int[]> spots, String place) {
        String free = name;
        for (int i = 2; routes.containsKey(free); i++) free = name + " " + i;
        routes.put(free, new Route(place, spots));
        choose(free);
    }

    private void choose(String name) {
        current = name;
        next = -1;
        save();
    }

    void draw(Minecraft mc) {
        if (!here || mc.options.hideGui) return;
        List<int[]> spots = routes.get(current).spots;
        try (var drawing = mc.levelRenderer.collectPerFrameGizmos()) {
            BlockPos to = block(spots.get(next));
            BlockPos after = block(spots.get((next + 1) % spots.size()));
            box(to, 0xFFC46B);
            if (after.equals(to)) return;
            box(after, 0x55FFFF);
            Gizmos.line(Vec3.atCenterOf(to), Vec3.atCenterOf(after), 0xFF55FFFF, 2).setAlwaysOnTop();
        }
    }

    /** Which spot it is and how far away. */
    void drawLabel(GuiGraphicsExtractor g, Minecraft mc) {
        if (!here) return;
        List<int[]> spots = routes.get(current).spots;
        Vec3 to = Vec3.atCenterOf(block(spots.get(next)));
        String text = (next + 1) + "/" + spots.size() + " " + Math.round(to.distanceTo(mc.player.position())) + "m";
        Waypoints.label(g, mc, to.add(0, 1, 0), text, mc.font.width(text), 0xFFFFC46B);
    }

    private static void box(BlockPos at, int colour) {
        Gizmos.cuboid(at, 0.01f, GizmoStyle.strokeAndFill(0xFF000000 | colour, 3, 0x40000000 | colour)).setAlwaysOnTop();
    }

    private static BlockPos block(int[] spot) {
        return new BlockPos(spot[0], spot[1], spot[2]);
    }

    /** From the clipboard, in the form other mods share routes in. Tells how it went. */
    String paste(Minecraft mc) {
        if (mc.level == null) return "Join a world first.";
        List<int[]> spots = read(mc.keyboardHandler.getClipboard());
        if (spots.isEmpty()) return "There is no route on your clipboard. Copy one that looks like [{\"x\":1,\"y\":2,\"z\":3}, ...] first.";
        create("Route " + (routes.size() + 1), spots, Waypoints.place(mc));
        return current + " has " + spots.size() + " spots.";
    }

    String copy(Minecraft mc) {
        Route route = routes.get(current);
        if (route == null || route.spots.isEmpty()) return "Pick a route with spots first.";
        mc.keyboardHandler.setClipboard(write(route.spots));
        return current + " is on your clipboard.";
    }

    /** Empty when the text is something else. */
    static List<int[]> read(String text) {
        List<int[]> spots = new ArrayList<>();
        try {
            for (var each : JsonParser.parseString(text).getAsJsonArray()) {
                JsonObject spot = each.getAsJsonObject();
                spots.add(new int[] {(int) Math.floor(spot.get("x").getAsDouble()), (int) Math.floor(spot.get("y").getAsDouble()), (int) Math.floor(spot.get("z").getAsDouble())});
            }
        } catch (JsonParseException | IllegalStateException | NumberFormatException | UnsupportedOperationException | NullPointerException e) {
            return List.of();
        }
        return spots.size() > MOST ? List.of() : spots;
    }

    static String write(List<int[]> spots) {
        JsonArray all = new JsonArray();
        for (int[] at : spots) {
            JsonObject options = new JsonObject();
            options.addProperty("name", String.valueOf(all.size() + 1));
            JsonObject spot = new JsonObject();
            spot.addProperty("x", at[0]);
            spot.addProperty("y", at[1]);
            spot.addProperty("z", at[2]);
            spot.add("options", options);
            all.add(spot);
        }
        return all.toString();
    }

    @Override
    public List<String> phrases() {
        return routes.keySet().stream().map(this::line).toList();
    }

    private String line(String name) {
        int spots = routes.get(name).spots.size();
        return name + ", " + spots + (spots == 1 ? " spot" : " spots") + (name.equals(current) ? " (in use)" : "");
    }

    /** An empty one, to fill with the key. */
    @Override
    public boolean add(String text) {
        Minecraft mc = Minecraft.getInstance();
        if (text.isBlank() || mc.level == null) return false;
        create(text.strip(), new ArrayList<>(), Waypoints.place(mc));
        return true;
    }

    @Override
    public String action() {
        return "Use";
    }

    @Override
    public boolean use(String line) {
        routes.keySet().stream().filter(name -> line(name).equals(line)).findFirst().ifPresent(this::choose);
        return true;
    }

    @Override
    public void remove(String line) {
        routes.keySet().removeIf(name -> line(name).equals(line));
        here = false;
        save();
    }

    private void save() {
        Eclipse.CONFIG.set(KEY, GSON.toJson(routes));
        Eclipse.CONFIG.set(CURRENT, current);
        Eclipse.CONFIG.save();
    }

    private static Map<String, Route> load() {
        String json = Eclipse.CONFIG.get(KEY, "{}");
        try {
            return parse(json);
        } catch (JsonParseException e) {
            Eclipse.LOG.error("Could not read the saved routes, kept them as routes_broken", e);
            Eclipse.CONFIG.set("routes_broken", json);
            Eclipse.CONFIG.save();
            return new TreeMap<>();
        }
    }

    static Map<String, Route> parse(String json) {
        TreeMap<String, Route> read = GSON.fromJson(json, new TypeToken<TreeMap<String, Route>>() {});
        if (read == null || read.values().stream().anyMatch(route -> route == null || route.place == null || route.spots == null || route.spots.stream().anyMatch(spot -> spot == null || spot.length != 3))) throw new JsonParseException("incomplete route");
        return read;
    }
}
