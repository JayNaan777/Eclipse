package dev.eclipse.live;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Random;

/** One floor of the Dungeon Run. The same floor with the same seed is always the same. */
final class Maze {
    enum Kind { PORTAL, CHEST, BARREL, SHRINE, TORCH, MOBS, BOOK, ALTAR, NPC, GATE }

    /** Something on the floor. Those who walk move away from where they were put. */
    static final class Thing {
        final Kind kind;
        int x;
        int y;
        /** Where it was before, and when it left. */
        int fromX;
        int fromY;
        long moved = -10_000;
        /** Where it looks: 0 up on the map, then right, down and left. */
        int way;
        boolean gone;
        /** When somebody opened it, and what flew out of it, for the picture. */
        long opened = -10_000;
        List<String> loot = List.of();
        /** Has seen you. */
        boolean hunts;
        long next;
        /** Of the place's mobs. Empty stands for the boss. */
        int[] mobs = {};

        Thing(Kind kind, int x, int y) {
            this.kind = kind;
            this.x = fromX = x;
            this.y = fromY = y;
        }
    }

    static final int[] X = {0, 1, 0, -1};
    static final int[] Y = {-1, 0, 1, 0};

    final int size;
    private final boolean[] open;
    /** What you have seen, for the map. */
    final boolean[] seen;
    final List<Thing> things = new ArrayList<>();
    int startX;
    int startY;

    Maze(int floor, long seed) {
        this(floor, seed, null);
    }

    /** The secret floor under that one, when it is not null. */
    Maze(int floor, long seed, Hidden hidden) {
        Random random = new Random(seed * 31 + floor + (hidden == null ? 0 : 7919));
        boolean boss = Fighter.isBoss(floor) && hidden == null;
        size = boss ? 19 : hidden != null ? 21 : Math.min(31, 21 + floor / 4 * 2);
        open = new boolean[size * size];
        seen = new boolean[size * size];
        if (boss) arena();
        else rooms(floor, random, hidden == null ? Fighter.place(floor) : hidden.place);
        // On walls that you can see, so many that every room has some.
        for (int y = 1; y < size - 1; y++) for (int x = 1; x < size - 1; x++) {
            if (!isOpen(x, y) || isOpen(x, y - 1) || Stage.hash(x, y, (int) seed) > 0.16f) continue;
            things.add(new Thing(Kind.TORCH, x, y));
        }
        if (hidden != null) {
            Thing portal = things.getFirst();
            // Right before the way down.
            for (int way = 0; way < 4; way++) {
                if (!isOpen(portal.x + X[way], portal.y + Y[way]) || at(portal.x + X[way], portal.y + Y[way]) != null) continue;
                things.add(new Thing(Kind.MOBS, portal.x + X[way], portal.y + Y[way]));
                break;
            }
            for (int i = 0; i < hidden.chests; i++) anywhere(Kind.CHEST, random);
            anywhere(Kind.ALTAR, random);
            return;
        }
        // With numbers of its own and after everything else, so that the floors of a saved run stay as they were.
        if (!boss) anywhere(Kind.BOOK, new Random(seed * 17 + floor));
        if (floor % Fighter.FLOORS_EACH == 1 || floor % Fighter.FLOORS_EACH == 3) anywhere(Kind.ALTAR, new Random(seed * 19 + floor));
        if (!boss) anywhere(Kind.NPC, new Random(seed * 29 + floor));
        if (Hidden.at(floor) == null) return;
        if (boss) things.add(new Thing(Kind.GATE, 4, size - 6));
        else anywhere(Kind.GATE, new Random(seed * 37 + floor));
    }

    private void anywhere(Kind kind, Random random) {
        int[] far = distances(startX, startY);
        for (int i = 0; i < 5000; i++) {
            int x = random.nextInt(size);
            int y = random.nextInt(size);
            if (!isOpen(x, y) || far[y * size + x] < 4 || at(x, y) != null || kind == Kind.GATE && !isCorner(x, y) || splits(x, y)) continue;
            things.add(new Thing(kind, x, y));
            return;
        }
    }

    /** Of a room, where nobody has to get past a hatch that stays shut. */
    private boolean isCorner(int x, int y) {
        int across = isOpen(x - 1, y) ? -1 : 1;
        int along = isOpen(x, y - 1) ? -1 : 1;
        return isOpen(x + across, y) && isOpen(x, y + along) && isOpen(x + across, y + along) && !isOpen(x - across, y) && !isOpen(x, y - along);
    }

    private void arena() {
        startX = size / 2;
        startY = size - 2;
        carve(startX, size - 5, startX, size - 2);
        carve(4, 4, size - 5, size - 6);
        carve(startX, 1, startX, 4);
        things.add(new Thing(Kind.MOBS, startX, 6));
        things.add(new Thing(Kind.PORTAL, startX, 1));
        things.add(new Thing(Kind.CHEST, startX - 4, 5));
        things.add(new Thing(Kind.CHEST, startX + 4, 5));
    }

    private void rooms(int floor, Random random, Fighter.Place place) {
        List<int[]> rooms = new ArrayList<>();
        for (int i = 0; i < 60 && rooms.size() < 6 + size / 8; i++) {
            int wide = 3 + random.nextInt(3);
            int high = 3 + random.nextInt(3);
            int x = 1 + random.nextInt(size - wide - 1);
            int y = 1 + random.nextInt(size - high - 1);
            if (rooms.stream().anyMatch(room -> x <= room[2] + 1 && x + wide >= room[0] && y <= room[3] + 1 && y + high >= room[1])) continue;
            rooms.add(new int[] {x, y, x + wide - 1, y + high - 1});
            carve(x, y, x + wide - 1, y + high - 1);
        }
        for (int i = 1; i < rooms.size(); i++) corridor(middle(rooms.get(i - 1)), middle(rooms.get(i)), random.nextBoolean());
        // One more way around.
        corridor(middle(rooms.getFirst()), middle(rooms.get(rooms.size() / 2)), true);
        int[] start = middle(rooms.getFirst());
        startX = start[0];
        startY = start[1];
        int[] far = distances(startX, startY);
        int[] last = rooms.stream().map(Maze::middle).max(java.util.Comparator.comparingInt(spot -> far[spot[1] * size + spot[0]])).orElseThrow();
        things.add(new Thing(Kind.PORTAL, last[0], last[1]));
        for (int i = 1; i < rooms.size(); i++) {
            if (random.nextInt(10) < 8) {
                Thing mobs = put(Kind.MOBS, rooms.get(i), random);
                if (mobs != null) mobs.mobs = random.ints(1 + random.nextInt(Math.min(3, 1 + (floor + 1) / 2)), 0, place.mobs().size()).toArray();
            }
            if (random.nextInt(10) < 4) put(Kind.CHEST, rooms.get(i), random);
            if (random.nextInt(10) < 6) put(Kind.BARREL, rooms.get(i), random);
        }
        if (random.nextInt(10) < 6) put(Kind.SHRINE, rooms.get(1 + random.nextInt(rooms.size() - 1)), random);
    }

    /** At the edge of a room, where it is in nobody's way. Mobs stand anywhere. Null when the place is taken. */
    private Thing put(Kind kind, int[] room, Random random) {
        int x = room[0] + random.nextInt(room[2] - room[0] + 1);
        int y = kind == Kind.MOBS ? room[1] + random.nextInt(room[3] - room[1] + 1) : random.nextBoolean() ? room[1] : room[3];
        if (kind != Kind.MOBS) x = random.nextBoolean() ? room[0] : room[2];
        if (at(x, y) != null || x == startX && y == startY) return null;
        // A chest in a corner blocks nothing, unless a corridor ends there.
        if (kind != Kind.MOBS && splits(x, y)) return null;
        Thing thing = new Thing(kind, x, y);
        thing.way = random.nextInt(4);
        things.add(thing);
        return thing;
    }

    /** Whether somebody could not get past it any more. */
    private boolean splits(int x, int y) {
        int before = (int) Arrays.stream(distances(startX, startY)).filter(far -> far >= 0).count();
        open[y * size + x] = false;
        int after = (int) Arrays.stream(distances(startX, startY)).filter(far -> far >= 0).count();
        open[y * size + x] = true;
        return after != before - 1;
    }

    private static int[] middle(int[] room) {
        return new int[] {(room[0] + room[2]) / 2, (room[1] + room[3]) / 2};
    }

    private void corridor(int[] from, int[] to, boolean acrossFirst) {
        int cornerX = acrossFirst ? to[0] : from[0];
        int cornerY = acrossFirst ? from[1] : to[1];
        carve(from[0], from[1], cornerX, cornerY);
        carve(cornerX, cornerY, to[0], to[1]);
    }

    private void carve(int x0, int y0, int x1, int y1) {
        for (int x = Math.min(x0, x1); x <= Math.max(x0, x1); x++) for (int y = Math.min(y0, y1); y <= Math.max(y0, y1); y++) open[y * size + x] = true;
    }

    boolean isOpen(int x, int y) {
        return x >= 0 && y >= 0 && x < size && y < size && open[y * size + x];
    }

    /** Not the torches, which are on the wall. */
    Thing at(int x, int y) {
        for (Thing thing : things) if (!thing.gone && thing.kind != Kind.TORCH && thing.x == x && thing.y == y) return thing;
        return null;
    }

    /** How many steps it is to every place, or -1. */
    int[] distances(int x, int y) {
        return distances(x, y, false);
    }

    /** The same for somebody who can not walk over a portal or a hatch. */
    int[] around(int x, int y) {
        return distances(x, y, true);
    }

    private int[] distances(int x, int y, boolean around) {
        int[] far = new int[size * size];
        Arrays.fill(far, -1);
        ArrayDeque<Integer> next = new ArrayDeque<>();
        far[y * size + x] = 0;
        next.add(y * size + x);
        while (!next.isEmpty()) {
            int spot = next.poll();
            if (around && far[spot] > 0 && at(spot % size, spot / size) instanceof Thing thing && (thing.kind == Kind.PORTAL || thing.kind == Kind.GATE)) continue;
            for (int way = 0; way < 4; way++) {
                int nx = spot % size + X[way];
                int ny = spot / size + Y[way];
                if (!isOpen(nx, ny) || far[ny * size + nx] >= 0) continue;
                far[ny * size + nx] = far[spot] + 1;
                next.add(ny * size + nx);
            }
        }
        return far;
    }

    /** Whether nothing is between two places. */
    boolean sees(int x0, int y0, int x1, int y1) {
        int steps = 2 * Math.max(Math.abs(x1 - x0), Math.abs(y1 - y0));
        for (int i = 1; i < steps; i++) if (!isOpen(Math.round(x0 + (x1 - x0) * i / (float) steps), Math.round(y0 + (y1 - y0) * i / (float) steps))) return false;
        return true;
    }

    /** What is around you gets onto the map. */
    void look(int x, int y) {
        for (int ny = Math.max(0, y - 5); ny <= Math.min(size - 1, y + 5); ny++) for (int nx = Math.max(0, x - 5); nx <= Math.min(size - 1, x + 5); nx++) {
            if (isOpen(nx, ny) && sees(x, y, nx, ny)) seen[ny * size + nx] = true;
        }
    }
}
