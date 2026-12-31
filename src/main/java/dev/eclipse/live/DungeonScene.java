package dev.eclipse.live;

import com.mojang.blaze3d.vertex.PoseStack;
import dev.eclipse.live.Fighter.Place;
import dev.eclipse.live.Fighter.Skill;
import dev.eclipse.live.Figure.Body;
import dev.eclipse.live.Figure.Look;
import java.util.List;
import java.util.Set;
import net.minecraft.client.model.geom.ModelLayers;
import org.joml.Quaternionf;

/** The pictures of the Dungeon Run: the camp, a floor as you walk through it, and a fight. */
final class DungeonScene {
    /** One place on the map is so many blocks wide. */
    private static final float CELL = 2;
    private static final int FAR = 9;

    private static final Figure FIGURE = new Figure();

    private DungeonScene() {}

    private static Figure at(float x, float y, float z, float yaw) {
        FIGURE.x = x;
        FIGURE.y = y;
        FIGURE.z = z;
        FIGURE.yaw = yaw;
        FIGURE.steps = FIGURE.walks = FIGURE.attack = FIGURE.hurt = FIGURE.dead = FIGURE.guards = 0;
        FIGURE.glow = 0.1f;
        FIGURE.lost = Set.of();
        FIGURE.marked = null;
        return FIGURE;
    }

    /** The dragons of the game hang around the middle of their body, and the wormhole's crystal floats. */
    private static float over(Look look) {
        return look.body() == Body.DRAGON ? 0.4f * look.size() : 0;
    }

    private static void wall(Diorama d, float x0, float z0, float x1, float z1, float high, float nx, float nz) {
        d.quad(nx, 0, nz, x0, high, z0, 0, 0, x0, 0, z0, 0, high, x1, 0, z1, CELL, high, x1, high, z1, CELL, 0);
    }

    private static void flat(Diorama d, float x, float y, float z, float half, float up) {
        d.quad(0, up, 0, x - half, y, z - half, 0, 0, x - half, y, z + half, 0, 2 * half, x + half, y, z + half, 2 * half, 2 * half, x + half, y, z - half, 2 * half, 0);
    }

    // A floor.

    static void walk(Diorama d, DungeonRun game, long clock) {
        Maze maze = game.maze;
        Place place = Fighter.place(game.floor);
        float time = clock / 1000f;
        boolean first = game.firstPerson;
        float share = game.moveShare(clock);
        float px = Stage.mix(game.fromX, game.x, share) * CELL;
        float pz = Stage.mix(game.fromY, game.y, share) * CELL;
        float yaw = game.yaw(clock);
        float flicker = 0.92f + 0.08f * Stage.noise(time * 6, 0, 0);
        int fog = place.fog();
        d.begin(0xFF000000 | fog, 0xFF000000 | fog, first ? 0.2f : 0.34f, first ? 0.19f : 0.33f, first ? 0.25f : 0.4f);
        Fighter you = game.party.getFirst();
        float bob = share < 1 ? (float) Math.sin(share * Math.PI) : 0;
        // Without legs you crawl.
        float eyes = you.legs == 0 ? 0.55f : you.legs == 1 ? 1.3f : 1.6f;
        if (first) {
            d.camera(px - (float) Math.sin(yaw) * 0.6f, eyes + 0.05f * bob, pz + (float) Math.cos(yaw) * 0.6f, yaw, 0.08f, 0.85f);
            d.fog(4, 15, fog);
        } else {
            d.orbit(px, 0.6f, pz - 0.6f, 0, 0.98f, 13, 1.35f);
            d.fog(16, 27, fog);
        }
        d.light(px, first ? 1.8f : 2.4f, pz, first ? 11 : 12, place.light(), (first ? 1.15f : 1.35f) * flicker);

        if (Fighter.isBoss(game.floor)) d.light(maze.size / 2 * CELL, 3, 9 * CELL, 13, place.light(), 1);
        // The nearest lights of the floor. There is only room for a few.
        maze.things.stream().filter(thing -> !thing.gone && (thing.kind == Maze.Kind.TORCH || thing.kind == Maze.Kind.PORTAL || thing.kind == Maze.Kind.SHRINE))
            .sorted(java.util.Comparator.comparingDouble(thing -> Math.hypot(thing.x - game.x, thing.y - game.y))).limit(5).forEach(thing -> {
                boolean torch = thing.kind == Maze.Kind.TORCH;
                d.light(thing.x * CELL, 1.7f, thing.y * CELL - (torch ? 0.7f : 0), torch ? 6 : 7, torch ? 0xFFB050 : thing.kind == Maze.Kind.SHRINE ? 0x60FFC0 : 0xC050FF, 0.8f + 0.15f * (float) Math.sin(time * 7 + thing.x));
            });

        var wall = Diorama.skin(place.wall());
        var other = Diorama.skin(place.other());
        var ground = Diorama.skin(place.floor());
        var ceiling = Diorama.skin(place.ceiling());
        float high = first ? 2.7f : 1.3f;
        for (int y = Math.max(0, game.y - FAR); y <= Math.min(maze.size - 1, game.y + FAR); y++) for (int x = Math.max(0, game.x - FAR - 2); x <= Math.min(maze.size - 1, game.x + FAR + 2); x++) {
            float cx = x * CELL;
            float cz = y * CELL;
            if (!maze.isOpen(x, y)) {
                if (first || !beside(maze, x, y)) continue;
                d.look(ceiling, 0xFF8A8A90, 0, false);
                flat(d, cx, high, cz, 1, 1);
                continue;
            }
            if (!first && !maze.seen[y * maze.size + x]) continue;
            // What is behind you needs no work.
            if (first && (cx - px) * Math.sin(yaw) - (cz - pz) * Math.cos(yaw) < -3) continue;
            d.look(ground, -1, 0, false);
            flat(d, cx, 0, cz, 1, 1);
            if (first) {
                d.look(ceiling, 0xFFB0B0B8, 0, false);
                flat(d, cx, high, cz, 1, -1);
            }
            for (int way = 0; way < 4; way++) {
                if (maze.isOpen(x + Maze.X[way], y + Maze.Y[way])) continue;
                boolean odd = Stage.hash(x * 4 + way, y, game.floor) < 0.28f;
                d.look(odd ? other : wall, -1, odd && place.other().contains("amethyst") ? 0.2f : 0, false);
                float nx = -Maze.X[way];
                float nz = -Maze.Y[way];
                // The wall is at the edge, from its left to its right as you look at it.
                float mx = cx - nx;
                float mz = cz - nz;
                wall(d, mx - nz, mz + nx, mx + nz, mz - nx, high, nx, nz);
            }
        }
        for (Maze.Thing thing : maze.things) {
            if (thing.gone || Math.abs(thing.x - game.x) > FAR + 2 || Math.abs(thing.y - game.y) > FAR || !first && !maze.seen[thing.y * maze.size + thing.x]) continue;
            thing(d, game, thing, clock, time, first);
        }

        float steps = clock * 0.013f;
        if (first) {
            String weapon = you.look.weapon();
            if (you.rightArm || you.leftArm) d.hand(weapon, 0, bob, !you.rightArm);
        } else {
            for (int i = game.party.size() - 1; i >= 0; i--) {
                Fighter one = game.party.get(i);
                if (!one.lives()) continue;
                float[] spot = i == 0 ? new float[] {px, pz, yaw} : game.trail(i, clock);
                float x = i == 0 ? px : spot[0] * CELL;
                float z = i == 0 ? pz : spot[1] * CELL;
                d.shade(x, 0.02f, z, 0.55f, 0.6f);
                Figure figure = at(x, over(one.look), z, spot[2]);
                figure.walks = share < 1 ? 0.8f : 0;
                figure.steps = steps;
                figure.lost = one.lost();
                figure.draw(d, one.look, time + i);
            }
        }
    }

    private static boolean beside(Maze maze, int x, int y) {
        for (int dx = -1; dx <= 1; dx++) for (int dy = -1; dy <= 1; dy++) if (maze.isOpen(x + dx, y + dy) && maze.seen[(y + dy) * maze.size + x + dx]) return true;
        return false;
    }

    private static void thing(Diorama d, DungeonRun game, Maze.Thing thing, long clock, float time, boolean first) {
        float x = thing.x * CELL;
        float z = thing.y * CELL;
        PoseStack pose = new PoseStack();
        pose.translate(x, 0, z);
        switch (thing.kind) {
            case TORCH -> {
                // Leaning out of the wall.
                float up = first ? 1.35f : 0.7f;
                pose.translate(0, up, -0.9f);
                pose.mulPose(new Quaternionf().rotateX(0.35f));
                d.look(null, 0xFFB08050, 0.3f, false).box(pose.last(), -0.06f, 0, -0.06f, 0.06f, 0.5f, 0.06f, Diorama.plain(0xFF8A6238), Diorama.plain(0xFFFFE080));
                flame(d, x, up + 0.55f, z - 0.72f, time + thing.x, 0.5f, 0xFFFFA030);
            }
            case PORTAL -> {
                boolean shut = game.isShut();
                var stone = Diorama.skin("block/obsidian");
                d.look(null, -1, 0.1f, false).box(pose.last(), -0.95f, 0, -0.95f, 0.95f, 0.16f, 0.95f, stone, stone);
                for (int i = 0; i < 4; i++) {
                    float sx = i % 2 * 1.5f - 0.75f;
                    float sz = i / 2 * 1.5f - 0.75f;
                    d.box(pose.last(), sx - 0.13f, 0, sz - 0.13f, sx + 0.13f, 0.9f, sz + 0.13f, Diorama.skin("block/end_portal_frame_side"), Diorama.skin("block/end_portal_frame_eye"));
                }
                if (shut) return;
                d.look(Diorama.skin("block/nether_portal"), 0xE0FF90FF, 1, true);
                flat(d, x, 0.3f, z, 0.75f, 1);
                for (int i = 0; i < 16; i++) {
                    float way = (time * 0.5f + Stage.hash(i, 1, 1)) % 1;
                    float turn = i * 2.4f + time * 2;
                    d.dot(x + (float) Math.cos(turn) * 0.7f * (1 - way), 0.3f + 1.6f * way, z + (float) Math.sin(turn) * 0.7f * (1 - way), 0.14f, Stage.alpha(i % 2 == 0 ? 0xFFE080FF : 0xFF80C0FF, 1 - way), true);
                }
            }
            case CHEST -> {
                pose.mulPose(new Quaternionf().rotateY(-(float) Math.PI / 2 * thing.way));
                pose.translate(-0.5f, 0, -0.5f);
                d.shade(x, 0.02f, z, 0.75f, 0.6f);
                d.look(Diorama.skin("entity/chest/ender"), -1, 0.2f, false).model(pose, Figure.model(ModelLayers.CHEST));
            }
            case BARREL -> {
                d.shade(x, 0.02f, z, 0.7f, 0.6f);
                d.look(null, -1, 0.05f, false).box(pose.last(), -0.4f, 0, -0.4f, 0.4f, 0.8f, 0.4f, Diorama.skin("block/barrel_side"), Diorama.skin("block/barrel_top"));
            }
            case SHRINE -> {
                var stone = Diorama.skin("block/crying_obsidian");
                d.look(null, -1, 0.3f, false).box(pose.last(), -0.45f, 0, -0.45f, 0.45f, 0.6f, 0.45f, stone, stone);
                at(x, 0.75f, z, time).draw(d, Look.mob(Body.CRYSTAL, "entity/end_crystal/end_crystal", 0xFFA0FFD8, 0.6f), time);
                d.dot(x, 1.3f, z, 0.8f, 0x8060FFC0, true);
            }
            case MOBS -> mobs(d, game, thing, clock, time);
        }
    }

    private static void mobs(Diorama d, DungeonRun game, Maze.Thing thing, long clock, float time) {
        Place place = Fighter.place(game.floor);
        float share = Stage.clamp((clock - thing.moved) / (float) DungeonRun.MOB_STEP);
        float x = Stage.mix(thing.fromX, thing.x, share) * CELL;
        float z = Stage.mix(thing.fromY, thing.y, share) * CELL;
        float yaw = thing.way * (float) Math.PI / 2;
        int count = Math.max(1, thing.mobs.length);
        for (int i = 0; i < count; i++) {
            Look look = thing.mobs.length == 0 ? place.boss().look() : place.mobs().get(thing.mobs[i]).look();
            // The others walk a little beside and behind the first one.
            float beside = count == 1 ? 0 : (i - (count - 1) / 2f) * 0.75f;
            float behind = i % 2 * 0.45f;
            float sx = x + (float) Math.cos(yaw) * beside - (float) Math.sin(yaw) * behind;
            float sz = z + (float) Math.sin(yaw) * beside + (float) Math.cos(yaw) * behind;
            d.shade(sx, 0.02f, sz, 0.3f + 0.3f * look.size(), 0.6f);
            Figure figure = at(sx, over(look), sz, yaw);
            figure.walks = share < 1 ? 0.8f : 0;
            figure.steps = clock * 0.011f + i;
            figure.draw(d, look, time + i * 1.7f);
        }
    }

    static void flame(Diorama d, float x, float y, float z, float time, float size, int colour) {
        for (int i = 0; i < 7; i++) {
            float way = (time * 1.4f + i / 7f) % 1;
            float side = (Stage.hash(i, 3, (int) (time * 1.4f + i / 7f)) - 0.5f) * 0.25f * size;
            d.dot(x + side, y + way * 0.5f * size, z, 0.14f * size * (1.3f - way), Stage.alpha(Stage.blend(0xFFFFF0B0, colour, way * 1.4f), 1 - way * 0.8f), false);
        }
        d.dot(x, y + 0.1f, z, 0.9f * size, Stage.alpha(colour, 0.45f), true);
    }

    // A fight.

    /** Where the others stand. */
    static float[] foeSpot(List<Fighter> foes, int i) {
        Fighter foe = foes.get(i);
        float beside = (i - (foes.size() - 1) / 2f) * 2.1f;
        return new float[] {beside, over(foe.look), foe.look.body() == Body.DRAGON && foe.boss ? -4.8f : i % 2 == 1 && foes.size() == 3 ? -3.8f : -3};
    }

    private static final float[][] TEAM = {{0, 1.9f}, {-2.15f, -0.5f}, {2.15f, -0.5f}, {-3.5f, -1.3f}};

    static float[] teamSpot(int i) {
        return new float[] {TEAM[i][0], 0, TEAM[i][1]};
    }

    /** The marked part is the one that the mouse is on, or null. */
    static void fight(Diorama d, DungeonRun game, long clock, String marked) {
        Fight fight = game.fight;
        Place place = Fighter.place(game.floor);
        boolean first = game.firstPerson;
        float time = clock / 1000f;
        int fog = place.fog();
        d.begin(0xFF000000 | fog, 0xFF000000 | Stage.bright(fog, 2), 0.36f, 0.34f, 0.42f);
        Fighter you = fight.team.getFirst();
        float shake = clock - you.wounded < 250 ? 0.06f * (float) Math.sin(clock * 0.09) * (1 - (clock - you.wounded) / 250f) : 0;
        float sway = (float) Math.sin(time * 0.5f);
        if (first) d.camera(shake + 0.05f * sway, you.legs == 0 ? 0.6f : you.lives() ? 1.65f : 0.3f, 2.7f + shake, 0, you.legs == 0 ? -0.15f : 0.07f, 0.95f);
        else d.orbit(shake, 0.7f, -1.1f, 0.42f + 0.1f * sway, 0.72f, 10.5f, 1.3f);
        d.fog(9, 22, fog);
        d.light(0, 3, 0.5f, 10, place.light(), 1.15f);
        d.light(-4.5f, 2, -5, 6, place.light(), 0.8f + 0.1f * (float) Math.sin(time * 9));
        d.light(4.5f, 2, -5, 6, place.light(), 0.8f + 0.1f * (float) Math.sin(time * 8 + 2));

        var wall = Diorama.skin(place.wall());
        var other = Diorama.skin(place.other());
        for (int x = -4; x <= 4; x++) {
            for (int z = -4; z <= 2; z++) {
                d.look(Diorama.skin(place.floor()), -1, 0, false);
                flat(d, x * CELL, 0, z * CELL, 1, 1);
            }
            d.look(Stage.hash(x, 0, game.floor) < 0.3f ? other : wall, -1, 0, false);
            wall(d, x * CELL - 1, -9, x * CELL + 1, -9, 4.2f, 0, 1);
        }
        for (int z = -4; z <= 0; z++) {
            d.look(Stage.hash(9, z, game.floor) < 0.3f ? other : wall, -1, 0, false);
            wall(d, -9, z * CELL + 1, -9, z * CELL - 1, 4.2f, 1, 0);
            wall(d, 9, z * CELL - 1, 9, z * CELL + 1, 4.2f, -1, 0);
        }
        for (int side = -1; side <= 1; side += 2) {
            var pillar = Diorama.skin(place.other());
            PoseStack pose = new PoseStack();
            pose.translate(side * 5.4f, 0, -6.5f);
            d.look(null, -1, 0.05f, false).box(pose.last(), -0.5f, 0, -0.5f, 0.5f, 4.2f, 0.5f, pillar, pillar);
            flame(d, side * 5.4f, 2, -5.7f, time + side, 0.9f, 0xFF000000 | place.light());
        }

        for (int i = 0; i < fight.foes.size(); i++) {
            Fighter foe = fight.foes.get(i);
            float[] spot = foeSpot(fight.foes, i);
            boolean aimed = i == fight.aim && fight.asks() != null;
            if (aimed && foe.lives()) {
                d.round(spot[0], 0.03f, spot[2], 0.9f + 0.4f * foe.look.size() + 0.08f * (float) Math.sin(time * 5), 0xFFFF4030);
            }
            fighter(d, foe, spot, (float) Math.PI - 0.25f * spot[0], clock, time + i, aimed ? marked : null, 1);
            if (foe.charges) for (int k = 0; k < 10; k++) {
                float turn = k * 0.63f + time * 4;
                float way = (time * 1.2f + k * 0.1f) % 1;
                d.dot(spot[0] + (float) Math.cos(turn) * 0.8f * foe.look.size(), way * foe.look.tall(), spot[2] + (float) Math.sin(turn) * 0.8f * foe.look.size(), 0.1f, Stage.alpha(0xFFFF3020, 1 - way), true);
            }
            if (foe.stunned) for (int k = 0; k < 5; k++) d.dot(spot[0] + 0.45f * (float) Math.cos(time * 3 + k * 1.26f), foe.look.tall() + 0.2f, spot[2] + 0.45f * (float) Math.sin(time * 3 + k * 1.26f), 0.07f, 0xFFFFF060, false);
        }
        for (int i = first ? 1 : 0; i < fight.team.size(); i++) {
            Fighter one = fight.team.get(i);
            float[] spot = teamSpot(i);
            if (fight.asks() == one) d.round(spot[0], 0.03f, spot[2], 1.1f, 0xFF50FF70);
            if (one.away) {
                for (int k = 0; k < 12; k++) d.dot(spot[0] + (Stage.hash(k, 1, 1) - 0.5f), (Stage.hash(k, 2, 2) * 2 + time * 0.5f) % 2, spot[2] + (Stage.hash(k, 3, 3) - 0.5f), 0.08f, 0xB0C050FF, true);
                continue;
            }
            fighter(d, one, spot, -0.12f * spot[0], clock, time + i * 2, null, -1);
        }
        if (fight.caster != null && clock - fight.cast < 900) cast(d, fight, clock, first);
        if (first && you.lives() && (you.rightArm || you.leftArm)) {
            float share = (clock - you.struck) / 700f;
            d.hand(you.look.weapon(), share > 0 && share < 1 ? (float) Math.sin(Math.PI * share) : you.guards ? 0.35f : 0, 0.5f * sway, !you.rightArm);
        }
    }

    private static void fighter(Diorama d, Fighter one, float[] spot, float yaw, long clock, float time, String marked, float ahead) {
        long dead = clock - one.died;
        if (!one.lives() && dead > 1600) return;
        float struck = (clock - one.struck) / 800f;
        Figure figure = at(spot[0], spot[1], spot[2], yaw);
        if (struck > 0 && struck < 1) {
            figure.attack = struck;
            // Up to the others and back.
            float leap = 0.9f * (float) Math.sin(Math.PI * Math.min(1, struck * 1.2f));
            figure.x += (float) Math.sin(yaw) * leap;
            figure.z -= (float) Math.cos(yaw) * leap;
            figure.walks = 0.5f;
            figure.steps = time * 12;
        }
        float wounded = (clock - one.wounded) / 350f;
        if (wounded > 0 && wounded < 1) {
            figure.hurt = 1 - wounded;
            figure.z -= ahead * 0.15f * (1 - wounded);
        }
        if (!one.lives()) figure.dead = Stage.clamp(dead / 900f);
        figure.guards = one.guards ? 1 : 0;
        figure.lost = one.lost();
        figure.marked = marked;
        if (one.lives()) d.shade(spot[0], 0.02f, spot[2], 0.35f + 0.3f * one.look.size(), 0.6f);
        figure.draw(d, one.look, time);
        if (!one.lives()) for (int k = 0; k < 10; k++) d.dot(spot[0] + (Stage.hash(k, 4, 1) - 0.5f) * 1.6f, dead / 700f * Stage.hash(k, 5, 1), spot[2] + (Stage.hash(k, 6, 1) - 0.5f), 0.16f, Stage.alpha(0xFFB0A8C0, 1 - dead / 1600f), true);
    }

    private static void cast(Diorama d, Fight fight, long clock, boolean first) {
        float share = (clock - fight.cast) / 900f;
        Skill skill = fight.caster.hero.skill();
        float[] from = teamSpot(fight.team.indexOf(fight.caster));
        float[] to = foeSpot(fight.foes, fight.aim);
        float up = fight.caster.look.tall() * 0.7f;
        float goal = fight.foes.get(fight.aim).look.tall() * 0.6f;
        switch (skill) {
            case STUN, SNIPE -> {
                int colour = skill == Skill.STUN ? 0xFF60E0FF : 0xFFFFE0A0;
                float way = Stage.clamp(share * 2.2f);
                for (int i = 0; i < 26; i++) {
                    float at = skill == Skill.STUN ? i / 26f * way : way - i * 0.012f;
                    if (at < 0 || share > 0.75f) continue;
                    d.dot(Stage.mix(from[0], to[0], at), Stage.mix(up, goal, at), Stage.mix(from[2], to[2], at), skill == Skill.STUN ? 0.2f : 0.08f, Stage.alpha(colour, 0.9f), true);
                }
            }
            case FIRE -> {
                for (int f = 0; f < fight.foes.size(); f++) {
                    float[] spot = foeSpot(fight.foes, f);
                    for (int i = 0; i < 14; i++) d.dot(spot[0] + (Stage.hash(i, f, 1) - 0.5f) * 1.6f, 2.4f * ((share * 2 + Stage.hash(i, f, 2)) % 1), spot[2] + 0.4f, 0.28f * (1 - share), i % 2 == 0 ? 0xE0FF9020 : 0xE0FFE060, true);
                }
            }
            case HEAL, WARD, DRAIN, TELEPORT -> {
                int colour = skill == Skill.HEAL ? 0xFF60FF80 : skill == Skill.WARD ? 0xFFFFD060 : skill == Skill.DRAIN ? 0xFFFF4060 : 0xFFC060FF;
                for (int t = 0; t < fight.team.size(); t++) {
                    if (skill != Skill.HEAL && fight.team.get(t) != fight.caster) continue;
                    float[] spot = teamSpot(t);
                    float ahead = first && t == 0 ? -1.4f : 0;
                    for (int i = 0; i < 12; i++) d.dot(spot[0] + 0.7f * (float) Math.cos(i * 0.52f + share * 6), 2 * ((share + i / 12f) % 1), spot[2] + ahead + 0.7f * (float) Math.sin(i * 0.52f + share * 6), 0.12f, Stage.alpha(colour, 1 - share), true);
                }
            }
            case TWIN, REND -> {
                for (int i = 0; i < 18; i++) {
                    float way = i / 18f - 0.5f;
                    if (share < 0.35f || share > 0.8f) continue;
                    d.dot(to[0] + way * 1.8f, goal + way * (skill == Skill.REND ? 1.6f : -1.6f), to[2] + 0.7f, 0.1f * (1.1f - Math.abs(way) * 2), 0xFFFFF0F0, true);
                    if (skill == Skill.TWIN) d.dot(to[0] + way * 1.8f, goal + way * 1.2f, to[2] + 0.7f, 0.1f * (1.1f - Math.abs(way) * 2), 0xFFFFC0FF, true);
                }
            }
        }
    }

    // The camp.

    /** The heroes stand in a row. The one with the light on is the chosen one. */
    static void camp(Diorama d, List<Look> team, int chosen, float time) {
        d.orbit(0, 1.05f, 0, 0.12f * (float) Math.sin(time * 0.3f), 0.2f, 5.6f + 0.75f * team.size(), 1.35f);
        ground(d, time);
        for (int i = 0; i < team.size(); i++) {
            Look look = team.get(i);
            float x = (i - (team.size() - 1) / 2f) * 1.45f;
            float z = Math.abs(x) * 0.25f;
            if (i == chosen) d.round(x, 0.03f, z, 1.1f, 0xFFFFD060);
            d.shade(x, 0.02f, z, 0.6f, 0.6f);
            at(x, over(look), z, (float) Math.PI + 0.18f * x).draw(d, look, time + i);
        }
    }

    private static void ground(Diorama d, float time) {
        d.begin(0xFF0E0818, 0xFF3A2048, 0.42f, 0.38f, 0.5f);
        d.fog(10, 20, 0x1C1028);
        d.light(0, 2.6f, 3.4f, 8, 0xFFC080, 1.05f);
        d.light(-3.4f, 1, -1.8f, 6, 0xFF9040, 0.9f + 0.15f * Stage.noise(time * 7, 1, 1));
        d.light(3.4f, 1.6f, -2.4f, 6, 0xB060FF, 0.9f);
        for (int x = -5; x <= 5; x++) for (int z = -5; z <= 2; z++) {
            d.look(Diorama.skin(Stage.hash(x, z, 4) < 0.25f ? "block/end_stone_bricks" : "block/end_stone"), -1, 0, false);
            flat(d, x * CELL, 0, z * CELL, 1, 1);
        }
        for (int i = 0; i < 70; i++) d.dot((Stage.hash(i, 1, 6) - 0.5f) * 34, 2 + 9 * Stage.hash(i, 2, 6), -13, 0.04f + 0.04f * Stage.hash(i, 3, 6), Stage.bright(0xFFC8B0F0, 0.5f + 0.5f * Stage.hash(i, 4, (int) (time * 2 + i))), false);
        // A fire to one side, and the way down to the other.
        PoseStack pose = new PoseStack();
        pose.translate(-3.4f, 0, -1.8f);
        var log = Diorama.skin("block/campfire_log");
        for (int i = 0; i < 3; i++) {
            pose.mulPose(new Quaternionf().rotateY(1.05f));
            d.look(null, -1, 0.1f, false).box(pose.last(), -0.6f, 0, -0.12f, 0.6f, 0.24f, 0.12f, log, log);
        }
        flame(d, -3.4f, 0.3f, -1.8f, time, 1.7f, 0xFFFF8020);
        PoseStack gate = new PoseStack();
        gate.translate(3.5f, 0, -3);
        gate.mulPose(new Quaternionf().rotateY(-0.35f));
        var stone = Diorama.skin("block/crying_obsidian");
        d.look(null, -1, 0.35f, false).box(gate.last(), -1.3f, 0, -0.3f, -0.8f, 2.8f, 0.3f, stone, stone);
        d.box(gate.last(), 0.8f, 0, -0.3f, 1.3f, 2.8f, 0.3f, stone, stone);
        d.box(gate.last(), -1.3f, 2.8f, -0.3f, 1.3f, 3.3f, 0.3f, stone, stone);
        d.look(Diorama.skin("block/nether_portal"), 0xC0D080FF, 1, true).quad(gate.last(), 0, 0, 1, -0.8f, 2.8f, 0, 0, 0, -0.8f, 0, 0, 0, 2.8f, 0.8f, 0, 0, 1.6f, 2.8f, 0.8f, 2.8f, 0, 1.6f, 0);
    }

    static final long SUMMON = 2600;

    /** An eye goes into the frame, and somebody steps out of the light. Before, and with nobody to show, only the frame. */
    static void summon(Diorama d, Look look, int colour, long since, float time) {
        float share = look == null ? 0 : Stage.clamp(since / (float) SUMMON);
        d.orbit(0, 1.5f, 0, 0.3f * (float) Math.sin(time * 0.3f), 0.25f, 6 - share, 1.35f);
        ground(d, time);
        if (share > 0.4f) d.light(0, 1.5f, 1.4f, 6, colour, 1.3f * (1 - Math.abs(share - 0.7f)));
        PoseStack pose = new PoseStack();
        d.look(null, -1, 0.2f, false).box(pose.last(), -0.9f, 0, -0.9f, 0.9f, 0.4f, 0.9f, Diorama.skin("block/end_portal_frame_side"), Diorama.skin("block/end_portal_frame_top"));
        if (share < 0.55f) {
            pose.translate(0, 1.1f + 0.1f * (float) Math.sin(time * 2) + (share > 0 ? 0.6f * Stage.smooth(share, 0, 0.3f) : 0), 0);
            pose.mulPose(new Quaternionf().rotateY(time * (1.5f + 14 * share)));
            pose.translate(-0.4f, -0.4f, 0);
            pose.scale(0.8f, 0.8f, 0.8f);
            d.look(null, -1, 0.7f, false).item(pose.last(), Diorama.skin("item/ender_eye"));
        }
        if (look == null) return;
        if (share > 0.2f) for (int i = 0; i < 40; i++) {
            float way = (time * 1.1f + Stage.hash(i, 1, 1)) % 1;
            float turn = i * 0.7f + time * 5;
            float wide = 1.2f * (1 - 0.5f * way);
            d.dot((float) Math.cos(turn) * wide, 0.4f + 3.4f * way, (float) Math.sin(turn) * wide, 0.13f, Stage.alpha(0xFF000000 | colour, (1 - way) * Stage.smooth(share, 0.2f, 0.4f)), true);
        }
        if (share > 0.5f) {
            Figure figure = at(0, 0.4f + over(look), 0, (float) Math.PI + 6 * (1 - Stage.smooth(share, 0.5f, 1)));
            figure.glow = 1 - Stage.smooth(share, 0.55f, 0.9f);
            figure.draw(d, look, time);
        }
        float flash = 1 - Math.abs(share - 0.55f) / 0.18f;
        if (flash > 0) d.dot(0, 1.4f, 0.6f, 5 * flash, Stage.alpha(0xFFFFFFFF, 0.95f * flash), true);
    }
}
