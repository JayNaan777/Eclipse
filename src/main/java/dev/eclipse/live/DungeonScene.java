package dev.eclipse.live;

import com.mojang.blaze3d.vertex.PoseStack;
import dev.eclipse.live.Fighter.Move;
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
        FIGURE.move = Move.SLAM;
        FIGURE.crawls = false;
        FIGURE.marked = null;
        return FIGURE;
    }

    /** The dragons of the game hang around the middle of their body, and the wormhole's crystal floats. */
    private static float over(Look look) {
        return switch (look.body()) {
            case DRAGON -> 0.4f * look.size();
            case PHANTOM -> 0.9f;
            case GUARDIAN -> 0.35f * look.size();
            case GHAST -> 1.3f * look.size();
            default -> 0;
        };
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
        Place place = game.place();
        float time = clock / 1000f;
        boolean first = game.firstPerson;
        Fighter you = game.party.getFirst();
        float share = game.moveShare(clock);
        // A pull, and then a rest.
        if (you.legs == 0) share = Stage.smooth(share, 0.1f, 0.85f);
        float px = Stage.mix(game.fromX, game.x, share) * CELL;
        float pz = Stage.mix(game.fromY, game.y, share) * CELL;
        float yaw = game.yaw(clock);
        float sink = game.sinks < 0 ? 0 : Stage.clamp((clock - game.sinks) / (float) DungeonRun.SINK);
        float land = Stage.clamp((clock - game.entered) / (float) DungeonRun.LAND);
        // Fast at the end, like everything that falls.
        float falls = land < 0.5f ? 1 - 4 * land * land : 0;
        float flicker = 0.92f + 0.08f * Stage.noise(time * 6, 0, 0);
        int fog = place.fog();
        d.begin(0xFF000000 | fog, 0xFF000000 | fog, first ? 0.2f : 0.34f, first ? 0.19f : 0.33f, first ? 0.25f : 0.4f);
        float bob = share < 1 ? (float) Math.sin(share * Math.PI) : 0;
        // Without legs you crawl, and with one you hop.
        float eyes = you.legs == 0 ? 0.5f : you.legs == 1 ? 1.45f - 0.14f * bob : 1.6f;
        float side = (game.x + game.y) % 2 == 0 ? 1 : -1;
        float reach = Stage.clamp((clock - game.reached) / 900f);
        float bow = reach < 1 ? (float) Math.sin(Math.PI * reach) : 0;
        if (first) {
            float sways = you.legs == 0 ? 0.09f * bob * side : 0;
            float knees = land > 0.5f ? 0.35f * (float) Math.sin(Math.PI * Stage.clamp((land - 0.5f) * 3)) : 0;
            d.camera(px - (float) Math.sin(yaw) * 0.6f * (1 - sink), Math.max(0.2f, eyes * (1 - 0.8f * sink) * (1 - 0.75f * game.fallen(clock)) + 0.9f * falls - knees * eyes / 1.6f + (you.legs == 0 ? 0.12f : 0.05f) * bob - 0.12f * bow * eyes), pz + (float) Math.cos(yaw) * 0.6f * (1 - sink),
                yaw + sways + 5 * sink * sink, (you.legs == 0 ? -0.04f : 0.08f) + 0.2f * bow + 0.5f * game.fallen(clock) + 0.7f * sink + 0.4f * falls, 0.85f);
            d.fog(4, 15, fog);
        } else {
            d.orbit(px, 0.6f, pz - 0.6f, 0, 0.98f, 13, 1.35f);
            d.fog(16, 27, fog);
        }
        d.light(px, first ? 1.8f : 2.4f, pz, first ? 11 : 12, place.light(), (first ? 1.15f : 1.35f) * flicker);

        if (Fighter.isBoss(game.floor) && game.hidden == null) d.light(maze.size / 2 * CELL, 3, 9 * CELL, 13, place.light(), 1);
        // The nearest lights of the floor. There is only room for a few.
        maze.things.stream().filter(thing -> !thing.gone && (thing.kind == Maze.Kind.TORCH || thing.kind == Maze.Kind.PORTAL || thing.kind == Maze.Kind.SHRINE || thing.kind == Maze.Kind.GATE))
            .sorted(java.util.Comparator.comparingDouble(thing -> Math.hypot(thing.x - game.x, thing.y - game.y))).limit(5).forEach(thing -> {
                boolean torch = thing.kind == Maze.Kind.TORCH;
                d.light(thing.x * CELL, 1.7f, thing.y * CELL - (torch ? 0.7f : 0), torch ? 6 : 7, torch ? 0xFFB050 : thing.kind == Maze.Kind.SHRINE ? 0x60FFC0 : thing.kind == Maze.Kind.GATE ? 0xFFC850 : 0xC050FF, 0.8f + 0.15f * (float) Math.sin(time * 7 + thing.x));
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
        for (Maze.Thing thing : maze.things) if (thing.gone && clock - thing.opened < DungeonRun.LOOT) opened(d, game, thing, (clock - thing.opened) / (float) DungeonRun.LOOT, px, pz, first);
        if (sink > 0) for (int i = 0; i < 40; i++) {
            float way = (time * 1.3f + i / 40f) % 1;
            float turn = i * 2.4f + time * 7;
            d.dot(px + (float) Math.cos(turn) * 0.9f * (1 - 0.6f * way), 2.4f * way, pz + (float) Math.sin(turn) * 0.9f * (1 - 0.6f * way), 0.14f, Stage.alpha(i % 2 == 0 ? 0xFFE080FF : 0xFF80C0FF, sink), true);
        }
        if (land > 0.5f && land < 1) dust(d, px, pz, (land - 0.5f) * 2, 1.3f);

        float steps = clock * (you.legs == 0 ? 0.008f : 0.013f);
        if (first) {
            String weapon = you.look.weapon();
            float uses = (clock - game.usedAt) / 420f;
            if (you.legs == 0) {
                // One arm after the other.
                if (uses >= 2.1f) for (int arm = -1; arm <= 1; arm += 2) {
                    if (arm > 0 ? !you.rightArm : !you.leftArm) continue;
                    float pulls = share < 1 ? arm == side ? 1 - share : share : 0.35f;
                    d.arm(Figure.yours(), Figure.model(ModelLayers.PLAYER).getChild(arm > 0 ? "right_arm" : "left_arm"), arm, pulls);
                }
                if (uses < 2.1f && (you.rightArm || you.leftArm)) d.hand(game.used, Move.DRINK, uses, 0, 0, !you.rightArm);
            } else if (you.rightArm || you.leftArm) {
                if (uses < 2.1f) d.hand(game.used, Move.DRINK, uses, 0, bob, !you.rightArm);
                else if (reach >= 1) d.hand(weapon, 0, bob, !you.rightArm);
            }
        } else {
            for (int i = game.party.size() - 1; i >= 0; i--) {
                Fighter one = game.party.get(i);
                if (!one.lives()) continue;
                float[] spot = i == 0 ? new float[] {px, pz, yaw} : game.trail(i, clock);
                float x = i == 0 ? px : spot[0] * CELL;
                float z = i == 0 ? pz : spot[1] * CELL;
                d.shade(x, 0.02f, z, 0.55f, 0.6f);
                // One after the other into the hole, and out of it.
                float down = Stage.smooth(sink, i * 0.12f, 0.64f + i * 0.12f);
                float up = land < 1 ? Math.max(0, 1 - land * 1.9f + i * 0.15f) : 0;
                float hops = one.legs == 1 && share < 1 ? 0.18f * Math.abs((float) Math.sin(steps)) : 0;
                float pile = game.fallen(clock);
                Figure figure = at(Stage.mix(x, px, pile), over(one.look) - 2.2f * down + 7 * up * up + hops + 0.22f * i * pile, Stage.mix(z, pz, pile), spot[2] + 9 * down + 1.3f * i * pile);
                lie(figure, one.look, pile);
                figure.crawls = crawls(one);
                if (i == 0 && bow > 0) {
                    figure.attack = 0.55f * Math.min(1, reach * 2);
                    figure.move = Move.STAB;
                }
                if (clock - game.usedAt < 800) {
                    figure.attack = (clock - game.usedAt) / 800f;
                    figure.move = Move.DRINK;
                }
                figure.walks = share < 1 ? 0.8f : 0;
                figure.steps = steps;
                figure.lost = one.lost();
                figure.draw(d, one.look, time + i);
            }
        }
    }

    /** Only those with legs of their own can lose them. */
    private static boolean crawls(Fighter one) {
        return one.look.body().isHumanoid() && (one.hero != null ? one.legs == 0 : !one.has("legs"));
    }

    /** On their back, with their middle where they stood, so that all of them lie on each other. */
    private static void lie(Figure figure, Look look, float lies) {
        figure.dead = 0.6f * lies;
        figure.x += (float) Math.sin(figure.yaw) * look.tall() / 2 * lies;
        figure.z -= (float) Math.cos(figure.yaw) * look.tall() / 2 * lies;
    }

    /** Over the head of somebody who does not know what they do. */
    private static void swirl(Diorama d, float x, float y, float z, float time) {
        for (int i = 0; i < 9; i++) d.dot(x + 0.05f * i * (float) Math.cos(time * 4 + i * 0.7f), y, z + 0.05f * i * (float) Math.sin(time * 4 + i * 0.7f), 0.07f, 0xFFD070FF, true);
    }

    private static void dust(Diorama d, float x, float z, float share, float wide) {
        for (int i = 0; i < 22; i++) {
            float turn = i * 0.286f;
            float out = wide * (0.3f + share) * (0.7f + 0.5f * Stage.hash(i, 1, 8));
            d.dot(x + (float) Math.cos(turn) * out, 0.08f + 0.35f * share * Stage.hash(i, 2, 8), z + (float) Math.sin(turn) * out, 0.14f * (1.2f - share), Stage.alpha(0xFFC8BCA8, 0.8f * (1 - share)), true);
        }
    }

    /** What you just opened: its lid goes up, and what was in it flies to you. */
    private static void opened(Diorama d, DungeonRun game, Maze.Thing thing, float share, float px, float pz, boolean first) {
        float x = thing.x * CELL;
        float z = thing.y * CELL;
        float open = Stage.smooth(share, 0, 0.3f);
        // In the end it sinks away.
        float gone = Stage.smooth(share, 0.75f, 1);
        PoseStack pose = new PoseStack();
        pose.translate(x, -1.1f * gone, z);
        switch (thing.kind) {
            case CHEST -> {
                pose.mulPose(new Quaternionf().rotateY(-(float) Math.PI / 2 * thing.way));
                pose.translate(-0.5f, 0, -0.5f);
                var chest = Figure.model(ModelLayers.CHEST);
                chest.getAllParts().forEach(part -> part.resetPose());
                chest.getChild("lid").xRot = -1.5f * open;
                chest.getChild("lock").xRot = -1.5f * open;
                d.look(Diorama.skin("entity/chest/ender"), -1, 0.3f, false).model(pose, chest);
                chest.getAllParts().forEach(part -> part.resetPose());
                d.dot(x, 0.7f, z, 1.3f * open * (1 - gone), 0xA0A060FF, true);
            }
            case BARREL -> {
                // It shakes until the top is off.
                pose.mulPose(new Quaternionf().rotateZ(0.12f * (float) Math.sin(share * 70) * (1 - open)));
                d.look(null, -1, 0.1f, false).box(pose.last(), -0.4f, 0, -0.4f, 0.4f, 0.8f, 0.4f, Diorama.skin("block/barrel_side"), Diorama.skin(open > 0.5f ? "block/barrel_top_open" : "block/barrel_top"));
                if (open > 0.5f) for (int i = 0; i < 14; i++) {
                    float fly = (share - 0.15f) * 1.6f;
                    float turn = i * 0.45f;
                    d.dot(x + (float) Math.cos(turn) * fly, 0.8f + 2.6f * fly - 3.2f * fly * fly, z + (float) Math.sin(turn) * fly, 0.05f, Stage.alpha(0xFFB08A58, 1 - share), false);
                }
            }
            case BOOK -> lectern(d, pose);
            case ALTAR -> table(d, pose);
            case SHRINE -> {
                var stone = Diorama.skin("block/crying_obsidian");
                d.look(null, -1, 0.5f, false).box(pose.last(), -0.45f, 0, -0.45f, 0.45f, 0.6f, 0.45f, stone, stone);
                for (int ring = 0; ring < 3; ring++) {
                    float way = share * 1.5f - ring * 0.2f;
                    if (way > 0 && way < 1) for (int i = 0; i < 24; i++) d.dot(x + (float) Math.cos(i * 0.262f) * 2.6f * way, 0.7f + 0.5f * ring * way, z + (float) Math.sin(i * 0.262f) * 2.6f * way, 0.16f, Stage.alpha(0xFF70FFC8, 1 - way), true);
                }
            }
            default -> {}
        }
        for (int i = 0; i < thing.loot.size(); i++) {
            float way = Stage.clamp((share - 0.15f - 0.1f * i) * 1.7f);
            if (way <= 0 || way >= 1) continue;
            // Up first, and then to whoever opened it.
            float to = Stage.smooth(way, 0.45f, 1);
            PoseStack at = new PoseStack();
            at.translate(Stage.mix(x + (i - (thing.loot.size() - 1) / 2f) * 0.45f, px, to), Stage.mix(0.7f + 0.7f * Stage.smooth(way, 0, 0.45f), first ? 1 : 1.1f, to), Stage.mix(z, pz, to));
            at.mulPose(new Quaternionf().rotateY(way * 7 + i));
            at.scale(0.5f, 0.5f, 0.5f);
            at.translate(-0.5f, -0.5f, 0);
            d.look(null, -1, 0.6f, false).item(at.last(), Diorama.skin(thing.loot.get(i)));
        }
    }

    private static void lectern(Diorama d, PoseStack pose) {
        var side = Diorama.skin("block/bookshelf");
        d.look(null, -1, 0.15f, false).box(pose.last(), -0.45f, 0, -0.45f, 0.45f, 0.12f, 0.45f, Diorama.skin("block/oak_planks"), Diorama.skin("block/oak_planks"));
        d.box(pose.last(), -0.25f, 0.12f, -0.25f, 0.25f, 0.8f, 0.25f, side, Diorama.skin("block/lectern_top"));
    }

    private static void table(Diorama d, PoseStack pose) {
        d.look(null, -1, 0.3f, false).box(pose.last(), -0.5f, 0, -0.5f, 0.5f, 0.75f, 0.5f, Diorama.skin("block/enchanting_table_side"), Diorama.skin("block/enchanting_table_top"));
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
            case BOOK -> {
                d.shade(x, 0.02f, z, 0.7f, 0.6f);
                lectern(d, pose);
                pose.translate(0, 1.15f + 0.06f * (float) Math.sin(time * 2), 0);
                pose.mulPose(new Quaternionf().rotateY(time));
                pose.scale(0.6f, 0.6f, 0.6f);
                pose.translate(-0.5f, -0.5f, 0);
                d.look(null, -1, 0.7f, false).item(pose.last(), Diorama.skin("item/written_book"));
                d.dot(x, 1.15f, z, 0.7f, 0x7070B0FF, true);
            }
            case ALTAR -> {
                d.shade(x, 0.02f, z, 0.8f, 0.6f);
                table(d, pose);
                for (int i = 0; i < 3; i++) {
                    float turn = time + i * 2.09f;
                    d.dot(x + 0.45f * (float) Math.cos(turn), 1.2f + 0.1f * (float) Math.sin(time * 2 + i), z + 0.45f * (float) Math.sin(turn), 0.3f, i == 0 ? 0xFFFF6060 : i == 1 ? 0xFF60FF60 : 0xFF6080FF, true);
                }
                d.dot(x, 1.2f, z, 0.9f, 0x80FFF0A0, true);
            }
            case NPC -> {
                Look look = game.npc(thing).hero.look();
                d.shade(x, 0.02f, z, 0.6f, 0.6f);
                // They look at you.
                at(x, over(look), z, (float) Math.atan2(game.x - thing.x, thing.y - game.y)).draw(d, look, time);
                float up = look.tall() + 0.45f + 0.08f * (float) Math.sin(time * 3);
                d.dot(x, up, z, 0.4f, 0x8060FF60, true);
                for (int i = 0; i < 5; i++) d.dot(x, up + (i == 0 ? -0.14f : 0.02f + 0.05f * i), z, 0.06f, 0xFF80FF80, false);
            }
            case GATE -> {
                boolean open = game.shut() == null;
                var gold = Diorama.skin("block/gold_block");
                var stone = Diorama.skin("block/chiseled_deepslate");
                d.look(null, -1, 0.15f, false).box(pose.last(), -0.95f, 0, -0.95f, 0.95f, 0.14f, 0.95f, gold, gold);
                for (int i = 0; i < 4; i++) {
                    float sx = i % 2 * 1.6f - 0.8f;
                    float sz = i / 2 * 1.6f - 0.8f;
                    d.box(pose.last(), sx - 0.12f, 0, sz - 0.12f, sx + 0.12f, 0.6f, sz + 0.12f, stone, gold);
                }
                if (open) {
                    d.look(Diorama.skin("block/nether_portal"), 0xE0FFE070, 1, true);
                    flat(d, x, 0.28f, z, 0.75f, 1);
                    for (int i = 0; i < 16; i++) {
                        float way = (time * 0.5f + Stage.hash(i, 1, 1)) % 1;
                        d.dot(x + (float) Math.cos(i * 2.4f + time * 2) * 0.7f, 0.3f + 1.7f * way, z + (float) Math.sin(i * 2.4f + time * 2) * 0.7f, 0.13f, Stage.alpha(i % 2 == 0 ? 0xFFFFE080 : 0xFFFFFFFF, 1 - way), true);
                    }
                } else {
                    d.box(pose.last(), -0.72f, 0.14f, -0.72f, 0.72f, 0.3f, 0.72f, stone, stone);
                }
                // While it is shut, only the shape of what it wants.
                pose.translate(0, 1.2f + 0.06f * (float) Math.sin(time * 2), 0);
                pose.mulPose(new Quaternionf().rotateY(time));
                pose.scale(0.7f, 0.7f, 0.7f);
                pose.translate(-0.5f, -0.5f, 0);
                d.look(null, open ? -1 : 0xFF181420, open ? 0.7f : 0.1f, false).item(pose.last(), Diorama.skin(Hidden.at(game.floor).sign()));
                d.dot(x, 1.2f, z, 0.8f, 0x80FFD060, true);
            }
            case MOBS -> mobs(d, game, thing, clock, time);
        }
    }

    private static void mobs(Diorama d, DungeonRun game, Maze.Thing thing, long clock, float time) {
        Place place = game.place();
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
            Fighter.Trait trait = i == 0 ? game.trait(thing) : null;
            if (trait != null) aura(d, sx, sz, look.tall(), trait.colour, time);
        }
    }

    /** So that you see from afar who is a champion. */
    private static void aura(Diorama d, float x, float z, float tall, int colour, float time) {
        for (int i = 0; i < 14; i++) {
            float way = (time * 0.6f + i / 14f) % 1;
            float turn = i * 2.4f + time * 1.5f;
            d.dot(x + 0.6f * (float) Math.cos(turn), way * (tall + 0.3f), z + 0.6f * (float) Math.sin(turn), 0.13f, Stage.alpha(colour, 0.9f * (1 - way)), true);
        }
        d.dot(x, tall * 0.5f, z, 1.1f, Stage.alpha(colour, 0.35f), true);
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
        return new float[] {beside, over(foe.look), foe.look.body() == Body.DRAGON && foe.boss ? -4.8f : i % 2 == 1 && foes.size() == 3 ? -3.8f : -3, 0};
    }

    private static final float[][] TEAM = {{0, 1.9f}, {-2.15f, -0.5f}, {2.15f, -0.5f}, {-3.5f, -1.3f}, {3.5f, -1.3f}, {-2.2f, 1.3f}};

    static float[] teamSpot(int i) {
        return new float[] {TEAM[i][0], 0, TEAM[i][1]};
    }

    /** The marked part is the one that the mouse is on, or null. */
    static void fight(Diorama d, DungeonRun game, long clock, String marked) {
        Fight fight = game.fight;
        Place place = game.place();
        boolean first = game.firstPerson;
        float time = clock / 1000f;
        int fog = place.fog();
        d.begin(0xFF000000 | fog, 0xFF000000 | Stage.bright(fog, 2), 0.36f, 0.34f, 0.42f);
        Fighter you = fight.team.getFirst();
        float shake = clock - you.wounded < 250 ? 0.06f * (float) Math.sin(clock * 0.09) * (1 - (clock - you.wounded) / 250f) : 0;
        float sway = (float) Math.sin(time * 0.5f);
        float flees = fight.fled < 0 ? 0 : (clock - fight.fled) / 700f;
        // Whoever does not get away has to turn around again.
        float turned = Stage.smooth(flees, 0, 0.45f) * (fight.away ? 1 : 1 - Stage.smooth(flees, 0.55f, 1));
        float push = struck(you, clock);
        if (first) d.camera(shake + 0.05f * sway, Stage.mix(you.legs == 0 ? 0.6f : you.lives() ? 1.65f : 0.3f, 0.4f, fight.lies(clock)) + 0.06f * (float) Math.sin(flees * 20) * turned, 2.7f + shake - 0.45f * (you.move == Move.DRINK || you.move == Move.CAST ? 0 : reach(push)) + 1.2f * turned, (float) Math.PI * turned, you.legs == 0 ? -0.15f : 0.07f, 0.95f);
        else d.orbit(shake, 0.7f, -1.1f, 0.42f + 0.1f * sway, 0.72f, 10.5f, 1.3f);
        d.fog(9, 22, fog);
        d.light(0, 3, 0.5f, 10, place.light(), 1.15f);
        d.light(-4.5f, 2, -5, 6, place.light(), 0.8f + 0.1f * (float) Math.sin(time * 9));
        d.light(4.5f, 2, -5, 6, place.light(), 0.8f + 0.1f * (float) Math.sin(time * 8 + 2));

        var wall = Diorama.skin(place.wall());
        var other = Diorama.skin(place.other());
        for (int x = -4; x <= 4; x++) {
            for (int z = -4; z <= (turned > 0 ? 5 : 2); z++) {
                d.look(Diorama.skin(place.floor()), -1, 0, false);
                flat(d, x * CELL, 0, z * CELL, 1, 1);
            }
            d.look(Stage.hash(x, 0, game.floor) < 0.3f ? other : wall, -1, 0, false);
            wall(d, x * CELL - 1, -9, x * CELL + 1, -9, 4.2f, 0, 1);
            // The way back, with a hole in it to run through.
            if (turned > 0 && x != 0) wall(d, x * CELL + 1, 11, x * CELL - 1, 11, 4.2f, 0, -1);
        }
        if (turned > 0) flame(d, 1.5f, 1.8f, 10.7f, time, 0.8f, 0xFF000000 | place.light());
        for (int z = -4; z <= (turned > 0 ? 5 : 0); z++) {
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
            float comes = (clock - fight.began) / (foe.boss ? 900f : 600f);
            if (comes < 1) {
                // A boss falls from the ceiling, and the others run up.
                if (foe.boss) spot[1] += 6 * (1 - comes * comes);
                else spot[2] -= 4 * (1 - Stage.smooth(comes, 0, 1));
            } else if (foe.boss && comes < 1.6f) {
                dust(d, spot[0], spot[2], (comes - 1) / 0.6f, 2.2f);
            }
            float trick = fight.trick < 0 ? 1 : Stage.clamp((clock - fight.trick) / (float) Fight.TRICK);
            if (trick < 1 && foe.boss) trick(d, fight, (game.floor - 1) / Fighter.FLOORS_EACH % Fighter.PLACES.size(), spot, trick, time);
            fighter(d, fight, foe, spot, (float) Math.PI - 0.25f * spot[0] + (trick < 1 ? spot[3] : 0), clock, time + i, aimed ? marked : null, 1, first);
            if (foe.lives() && foe.covers >= 0) cover(d, foe, spot, time);
            if (foe.charges) for (int k = 0; k < 10; k++) {
                float turn = k * 0.63f + time * 4;
                float way = (time * 1.2f + k * 0.1f) % 1;
                d.dot(spot[0] + (float) Math.cos(turn) * 0.8f * foe.look.size(), way * foe.look.tall(), spot[2] + (float) Math.sin(turn) * 0.8f * foe.look.size(), 0.1f, Stage.alpha(0xFFFF3020, 1 - way), true);
            }
            if (foe.trait != null && foe.lives()) aura(d, spot[0], spot[2], foe.look.tall(), foe.trait.colour, time);
            if (foe.poison > 0 && foe.lives()) for (int k = 0; k < 8; k++) d.dot(spot[0] + 0.5f * (float) Math.cos(k * 2.4f), foe.look.tall() * ((time * 0.5f + k / 8f) % 1), spot[2] + 0.5f * (float) Math.sin(k * 2.4f), 0.09f, 0xC060E040, true);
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
            float lies = one.lives() ? fight.lies(clock) : 0;
            fighter(d, fight, one, new float[] {Stage.mix(spot[0], 0, lies), spot[1] + 0.25f * i * lies, Stage.mix(spot[2] + 2.5f * turned, 0.2f, lies)}, -0.12f * spot[0] + (float) Math.PI * turned + 1.3f * i * lies, clock, time + i * 2, null, -1, first);
            if (one.guards) shield(d, spot[0], one.look.tall() * 0.5f, spot[2] - 0.75f, clock - one.guarded, time);
        }
        if (fight.caster != null && clock - fight.cast < 900) cast(d, fight, clock, first);
        if (first && you.lives() && (you.rightArm || you.leftArm)) {
            float guard = you.guards ? Stage.smooth(clock - you.guarded, 0, 250) : 0;
            d.hand(you.move == Move.DRINK && push < 2.1f && !game.used.isEmpty() ? game.used : you.look.weapon(), you.move, push < 2.1f ? push : 0, guard, 0.5f * sway, !you.rightArm);
            if (you.guards) shield(d, 0, 1.45f, 1.5f, clock - you.guarded, time);
        }
    }

    /** 1 when the blow is there, and above 2 it is long over. */
    private static float struck(Fighter one, long clock) {
        long since = clock - one.struck;
        return since < 0 ? 3 : since < one.takes ? since / (float) one.takes : 1 + (since - one.takes) / 420f;
    }

    /** How far somebody is on the way to the one they strike: back a little, there, and home again. */
    private static float reach(float t) {
        return t > 2 ? 0 : Stage.smooth(t, 0.55f, 0.95f) * (1 - Stage.smooth(t, 1.15f, 1.9f)) - 0.12f * (float) Math.sin(Math.PI * Stage.clamp(t / 0.6f));
    }

    private static float[] spot(Fight fight, Fighter one) {
        int foe = fight.foes.indexOf(one);
        return foe >= 0 ? foeSpot(fight.foes, foe) : teamSpot(Math.max(0, fight.team.indexOf(one)));
    }

    private static void fighter(Diorama d, Fight fight, Fighter one, float[] spot, float yaw, long clock, float time, String marked, float ahead, boolean first) {
        long dead = clock - one.died;
        if (!one.lives() && dead > 1600) return;
        float t = struck(one, clock);
        Figure figure = at(spot[0], spot[1], spot[2], yaw);
        boolean hidden = false;
        if (t < 2 && one.goal != null) {
            figure.attack = t < 1 ? 0.55f * t : 0.55f + 0.45f * (t - 1);
            figure.move = one.move;
            float[] to = spot(fight, one.goal);
            float dx = to[0] - spot[0];
            float dz = to[2] - spot[2];
            float far = (float) Math.hypot(dx, dz);
            if (one.move != Move.SHOT && one.move != Move.BREATH && one.move != Move.CAST && one.move != Move.DRINK && far > 0.1f) {
                // Not into them.
                float way = reach(t) * (far - 1.1f - 0.3f * (one.look.size() + one.goal.look.size())) / far;
                if (one.move == Move.BLINK) {
                    hidden = t > 0.3f && t < 0.65f || t > 1.35f && t < 1.6f;
                    way = t < 0.5f || t > 1.5f ? 0 : 0.8f;
                }
                figure.x += dx * way;
                figure.z += dz * way;
                figure.yaw = (float) Math.atan2(dx, -dz);
                if (one.move == Move.SLAM || one.move == Move.LEAP) figure.y += (one.move == Move.SLAM ? 1.5f : 1) * (float) Math.sin(Math.PI * Stage.clamp((t - 0.45f) / 0.55f));
                figure.walks = 0.8f;
                figure.steps = time * 14;
            }
            effects(d, fight, one, new float[] {figure.x, figure.y, figure.z}, to, t, first);
        }
        float wounded = (clock - one.wounded) / 350f;
        if (wounded > 0 && wounded < 1) {
            figure.hurt = 1 - wounded;
            figure.z -= ahead * 0.25f * (1 - wounded);
        }
        if (clock - fight.began < 600 && one.hero == null) figure.walks = 0.8f;
        if (one.reels) figure.x += 0.08f * (float) Math.sin(time * 11);
        if (!one.lives()) figure.dead = Stage.clamp(dead / 900f);
        else if (one.hero != null && fight.lies(clock) > 0) lie(figure, one.look, fight.lies(clock));
        if (one.bond == Fate.PUPPETEER && one.lives()) swirl(d, spot[0], one.look.tall() + 0.25f, spot[2], time);
        figure.guards = one.guards ? Stage.smooth(clock - one.guarded, 0, 250) : one.covers == 1 || one.covers == 0 ? 0.8f : 0;
        figure.lost = one.lost();
        figure.crawls = crawls(one);
        figure.marked = marked;
        // The big ones sink down on what is left.
        if (one.hero == null && "legs".equals(one.plan.stands) && !one.look.body().isHumanoid() && !one.has("legs")) figure.y -= Math.min(0.75f, 0.45f * one.look.body().tall) * one.look.size();
        if (one.lives()) d.shade(figure.x, 0.02f, figure.z, 0.35f + 0.3f * one.look.size(), 0.6f);
        if (!hidden) figure.draw(d, one.look, time);
        if (!one.lives()) for (int k = 0; k < 10; k++) d.dot(spot[0] + (Stage.hash(k, 4, 1) - 0.5f) * 1.6f, dead / 700f * Stage.hash(k, 5, 1), spot[2] + (Stage.hash(k, 6, 1) - 0.5f), 0.16f, Stage.alpha(0xFFB0A8C0, 1 - dead / 1600f), true);
    }

    /** What flies, burns and shines while somebody strikes. */
    private static void effects(Diorama d, Fight fight, Fighter one, float[] from, float[] to, float t, boolean first) {
        float up = one.look.tall() * 0.7f;
        float goal = one.goal.look.tall() * 0.6f;
        // Before your eyes and not behind them.
        float front = one.hero == null ? to[2] - 0.5f : to[2] + 0.6f;
        switch (one.move) {
            case SHOT -> {
                float way = Stage.clamp((t - 0.55f) / 0.45f);
                if (way <= 0 || t > 1.05f) break;
                for (int i = 0; i < 14; i++) {
                    float at = way - i * 0.022f;
                    if (at > 0) d.dot(Stage.mix(from[0], to[0], at), Stage.mix(up, goal, at) + 0.3f * (float) Math.sin(Math.PI * at), Stage.mix(from[2], front, at), i == 0 ? 0.09f : 0.045f, i == 0 ? 0xFFFFFFFF : Stage.alpha(0xFFC8A070, 1 - i / 14f), false);
                }
            }
            case BREATH -> {
                if (t < 0.35f || t > 1.5f) break;
                int colour = switch (one.look.body()) {
                    case WARDEN -> 0xFF40E8E0;
                    case DRAGON, ENDERMAN -> 0xFFD060FF;
                    default -> 0xFFFF8020;
                };
                for (Fighter friend : one.hero == null ? fight.team : fight.foes) {
                    if (!friend.lives()) continue;
                    float[] spot = spot(fight, friend);
                    for (int i = 0; i < 22; i++) {
                        float way = (t * 2.2f + i / 22f) % 1;
                        if (way > (t - 0.35f) * 1.6f) continue;
                        float wide = 0.5f * way;
                        d.dot(Stage.mix(from[0], spot[0], way) + wide * (Stage.hash(i, 1, 3) - 0.5f), Stage.mix(from[1] + up, 1, way) + wide * (Stage.hash(i, 2, 3) - 0.5f), Stage.mix(from[2], spot[2] - 0.4f, way), 0.12f + 0.25f * way, Stage.alpha(Stage.blend(0xFFFFFFFF, colour, way * 1.5f), 0.85f * (1 - Stage.smooth(t, 1.1f, 1.5f))), true);
                    }
                }
            }
            case BLINK -> {
                if (t > 0.2f && t < 0.75f || t > 1.25f && t < 1.7f) for (int i = 0; i < 20; i++) {
                    float turn = i * 2.4f;
                    d.dot(from[0] + 0.5f * (float) Math.cos(turn), one.look.tall() * ((t * 2 + i / 20f) % 1), from[2] + 0.5f * (float) Math.sin(turn), 0.09f, 0xD0C050FF, true);
                }
            }
            case SLASH, STAB, SLAM, LEAP -> {
                float after = (t - 0.9f) / 0.6f;
                if (after <= 0 || after >= 1) break;
                int colour = one.hero == null ? 0xFFFF7060 : 0xFFFFF4E0;
                if (one.move == Move.SLASH) for (int i = 0; i < 20; i++) {
                    float way = i / 19f - 0.5f;
                    if (way + 0.5f > after * 3) continue;
                    d.dot(to[0] + way * 1.7f, goal + 0.5f - 1.4f * way - 1.2f * way * way, front, 0.13f * (1.1f - 2 * Math.abs(way)), Stage.alpha(colour, 1 - after), true);
                }
                else if (one.move == Move.STAB) for (int i = 0; i < 10; i++) d.dot(to[0], goal, front + (one.hero == null ? -1 : 1) * 0.12f * i, 0.13f * (1 - i / 11f), Stage.alpha(colour, 1 - after), true);
                else dust(d, to[0], front, after, 1.5f);
            }
            default -> {}
        }
        if (one.hero == null && one.reels && t > 0.95f && t < 1.5f) for (int i = 0; i < 16; i++) {
            float out = (t - 0.95f) * 2.4f;
            d.dot(to[0] + (float) Math.cos(i * 0.4f) * out, goal + (float) Math.sin(i * 0.4f) * out, front, 0.07f, Stage.alpha(0xFFFFE070, 1.5f - t), false);
        }
    }

    /** A wall of light, which flares up when it is new. */
    private static void shield(Diorama d, float x, float y, float z, long since, float time) {
        float flare = 1 - Stage.smooth(since, 0, 500);
        for (int i = 0; i < 28; i++) {
            float turn = i * 2.4f;
            float out = 0.17f * (float) Math.sqrt(i) * (1 - 0.6f * flare);
            d.dot(x + (float) Math.cos(turn + time * 0.4f) * out, y + (float) Math.sin(turn + time * 0.4f) * out * 1.2f, z, 0.07f + 0.08f * flare, Stage.alpha(0xFFFFD870, 0.35f + 0.5f * flare), true);
        }
    }

    /** Blue sparks before the part that it covers. */
    private static void cover(Diorama d, Fighter foe, float[] spot, float time) {
        String part = foe.plan.parts.get(foe.covers).id();
        float size = foe.look.tall();
        float up = part.equals("head") ? 0.88f : part.equals("legs") ? 0.22f : 0.58f;
        float beside = part.equals("right_arm") ? -0.28f : part.equals("left_arm") ? 0.28f : 0;
        for (int i = 0; i < 12; i++) {
            float turn = i * 0.524f + time * 2;
            d.dot(spot[0] + beside * size + 0.17f * size * (float) Math.cos(turn), spot[1] + up * size + 0.14f * size * (float) Math.sin(turn), spot[2] + 0.35f * foe.look.size() + 0.3f, 0.055f, 0xE070B8FF, true);
        }
    }

    /** What the books told you about. It may move the boss: the spot gets its turn as a fourth number. */
    private static void trick(Diorama d, Fight fight, int place, float[] spot, float share, float time) {
        float[] home = spot.clone();
        float tall = fight.foes.getFirst().look.tall();
        switch (place) {
            case 0 -> {
                Look hen = Look.mob(Body.CHICKEN, "entity/chicken/chicken_temperate", -1, 1);
                for (int i = 0; i < 16; i++) {
                    float turn = i * 0.393f + time * 1.5f;
                    float near = Stage.smooth(share, 0.03f * (i % 5), 0.35f + 0.03f * (i % 5));
                    float far = Stage.mix(9, 1.1f + 0.35f * (i % 3), near);
                    float peck = near > 0.95f ? Math.abs((float) Math.sin(time * 13 + i)) : 0.4f * Math.abs((float) Math.sin(time * 10 + i));
                    at(home[0] + (float) Math.cos(turn) * far, 0.7f * peck + (i % 3) * 0.5f * near, home[2] + (float) Math.sin(turn) * far * 0.8f, (float) Math.atan2(-Math.cos(turn), Math.sin(turn))).draw(d, hen, time + i);
                }
                if (share > 0.35f) {
                    for (int i = 0; i < 30; i++) d.dot(home[0] + 3 * (Stage.hash(i, 1, 2) - 0.5f), (Stage.hash(i, 2, 2) * 3 - time * 0.7f + 30) % 3, home[2] + 2 * (Stage.hash(i, 3, 2) - 0.3f), 0.06f, 0xFFF8F8F8, false);
                    spot[0] += 0.3f * (float) Math.sin(time * 17);
                    turn(spot, 0.9f * (float) Math.sin(time * 9));
                }
            }
            case 1 -> {
                float comes = Stage.smooth(share, 0, 0.25f);
                var wool = Diorama.skin("block/white_wool");
                for (int i = 0; i < 5; i++) {
                    PoseStack pose = new PoseStack();
                    pose.translate(home[0] + Stage.mix(-8, 0, comes) + (i - 2) * 0.6f, tall + 1 + 0.15f * (i % 2), home[2] + 0.3f * (i % 3 - 1));
                    d.look(null, 0xFFB0B8C8, 0.5f, false).box(pose.last(), -0.6f, -0.2f, -0.5f, 0.6f, 0.25f, 0.5f, wool, wool);
                }
                if (share > 0.25f) {
                    for (int i = 0; i < 90; i++) {
                        float fall = (time * 1.9f + Stage.hash(i, 1, 4)) % 1;
                        d.dot(home[0] + 2.6f * (Stage.hash(i, 2, 4) - 0.5f), (tall + 0.9f) * (1 - fall), home[2] + 1.6f * (Stage.hash(i, 3, 4) - 0.4f), 0.035f, 0xFF60A0FF, false);
                    }
                    for (int i = 0; i < 12; i++) d.dot(spot[0] + (Stage.hash(i, 5, 4) - 0.5f), tall * 0.6f + 1.6f * ((time + i / 12f) % 1), home[2] + 0.5f, 0.3f, Stage.alpha(0xFFE8E8F0, 0.4f * (1 - (time + i / 12f) % 1)), true);
                    // She runs from it, and it follows her everywhere.
                    spot[0] += 0.9f * (float) Math.sin(time * 8);
                    turn(spot, 1.4f * (float) Math.cos(time * 8));
                }
            }
            case 2 -> {
                float slides = Stage.smooth(share, 0, 0.35f);
                float boom = (share - 0.62f) / 0.38f;
                if (boom < 0) {
                    PoseStack pose = new PoseStack();
                    pose.translate(home[0] + Stage.mix(7, 0, slides), 0, home[2] + 1.3f);
                    var red = Diorama.skin("block/red_wool");
                    var white = Diorama.skin("block/white_wool");
                    // It gets ready to burst.
                    float swells = share > 0.5f ? 1 + 0.12f * (float) Math.sin(time * 30) : 1;
                    pose.scale(swells, swells, swells);
                    d.look(null, -1, share > 0.5f ? 0.6f : 0.15f, false).box(pose.last(), -1, 0.2f, -0.5f, 0.45f, 0.6f, 0.5f, red, red);
                    d.box(pose.last(), 0.45f, 0.2f, -0.5f, 1, 0.66f, 0.5f, white, white);
                    d.box(pose.last(), -1, 0, -0.5f, 1, 0.2f, 0.5f, Diorama.skin("block/oak_planks"), Diorama.skin("block/oak_planks"));
                } else {
                    blast(d, home[0], 1, home[2] + 1, boom);
                    spot[1] += 2.6f * (float) Math.sin(Math.PI * Stage.clamp(boom));
                    turn(spot, 9 * boom);
                }
            }
            case 3 -> {
                float comes = Stage.smooth(share, 0, 0.4f);
                float hop = share < 0.4f ? 1.4f * Math.abs((float) Math.sin(comes * 9.4f)) : 0;
                float fx = home[0] + Stage.mix(9, 3.1f, comes);
                at(fx, hop, home[2] + 0.8f, -(float) Math.PI / 2 - 0.2f).draw(d, Look.mob(Body.FROG, "entity/frog/frog_temperate", -1, 4), time);
                float licks = share < 0.45f ? 0 : Math.abs((float) Math.sin((share - 0.45f) * 17));
                if (share > 0.45f && share < 0.95f) {
                    for (int i = 0; i < 30; i++) d.dot(Stage.mix(fx - 1, home[0] + 0.5f, licks * i / 30f), 1 + 0.2f * licks * i / 30f, home[2] + 1.2f, 0.16f, 0xFFF070A0, false);
                    spot[0] += 1.1f * licks;
                }
            }
            case 4 -> {
                float down = Stage.smooth(share, 0, 0.18f);
                PoseStack pose = new PoseStack();
                pose.translate(home[0] - 2.4f, 5 * (1 - down * down), home[2] + 1);
                float beat = Math.abs((float) Math.sin(time * 6.5f));
                pose.scale(1, 1 + 0.1f * beat * down, 1);
                d.look(null, -1, 0.3f, false).box(pose.last(), -0.5f, 0, -0.5f, 0.5f, 1, 0.5f, Diorama.skin("block/jukebox_side"), Diorama.skin("block/jukebox_top"));
                if (share > 0.18f) {
                    int[] colours = {0xFFFF5050, 0xFFFFD040, 0xFF50FF70, 0xFF50B0FF, 0xFFD060FF};
                    for (int i = 0; i < 24; i++) {
                        float way = (time * 0.6f + i / 24f) % 1;
                        d.dot(home[0] - 2.4f + 2.5f * way * (float) Math.cos(i * 1.9f), 1 + 2.4f * way, home[2] + 1 + way * (float) Math.sin(i * 1.9f), 0.1f, Stage.alpha(colours[i % 5], 1 - way), false);
                    }
                    for (int i = 0; i < 5; i++) d.light(home[0] + 2 * (float) Math.cos(time * 3 + i * 1.26f), 2.5f, home[2] + 1, 4, colours[i] & 0xFFFFFF, 0.5f);
                    spot[1] += 0.5f * beat;
                    spot[0] += 0.5f * (float) Math.sin(time * 3.2f);
                    turn(spot, time * 5 % 6.283f);
                }
            }
            case 6 -> {
                // A bucket comes, tips over, and what was red hot turns into stone.
                float comes = Stage.smooth(share, 0, 0.25f);
                float tips = Stage.smooth(share, 0.28f, 0.42f);
                PoseStack pose = new PoseStack();
                pose.translate(home[0] + Stage.mix(7, 1.2f, comes), tall + 1.4f, home[2] + 0.6f);
                pose.mulPose(new Quaternionf().rotateZ(1.9f * tips));
                pose.scale(2, 2, 2);
                pose.translate(-0.5f, -0.5f, 0);
                d.look(null, -1, 0.5f, false).item(pose.last(), Diorama.skin(share < 0.85f ? "item/water_bucket" : "item/bucket"));
                if (share > 0.36f) {
                    for (int i = 0; i < 110; i++) {
                        float fall = (time * 1.6f + Stage.hash(i, 1, 4)) % 1;
                        float out = 0.5f + 1.8f * fall * fall;
                        d.dot(home[0] + out * (Stage.hash(i, 2, 4) - 0.5f) * 1.6f, (tall + 1) * (1 - fall), home[2] + 0.5f + out * (Stage.hash(i, 3, 4) - 0.4f), 0.07f, i % 4 == 0 ? 0xFFE0F4FF : 0xFF4080F0, false);
                    }
                    for (int i = 0; i < 26; i++) {
                        float way = (time * 0.7f + i / 26f) % 1;
                        d.dot(home[0] + 2.6f * (Stage.hash(i, 5, 4) - 0.5f), 0.6f + 3 * way, home[2] + 1 + 0.6f * Stage.hash(i, 6, 4), 0.3f + 0.5f * way, Stage.alpha(0xFFE8E8F0, 0.55f * (1 - way)), true);
                    }
                    spot[0] += 0.12f * (float) Math.sin(time * 40);
                    spot[1] -= 0.25f * tall * Stage.smooth(share, 0.4f, 0.9f);
                }
            }
            case 7 -> {
                float falls = Stage.smooth(share, 0.15f, 0.6f);
                float boom = (share - 0.6f) / 0.4f;
                for (int i = 0; i < 26; i++) {
                    // All the other stars, far behind.
                    float way = (time * 0.5f + Stage.hash(i, 1, 9)) % 1;
                    d.dot(home[0] - 7 + 14 * Stage.hash(i, 2, 9) - 2 * way, 7 - 6 * way, home[2] - 2.5f, 0.09f, Stage.alpha(0xFFFFFFFF, 1 - way), true);
                }
                if (boom < 0) {
                    float sx = Stage.mix(home[0] + 6, home[0], falls);
                    float sy = Stage.mix(10, tall * 0.6f, falls);
                    for (int i = 0; i < 24; i++) d.dot(sx + 0.16f * i, sy + 0.24f * i, home[2] + 0.8f, 0.5f * (1 - i / 26f), Stage.alpha(i % 2 == 0 ? 0xFF90D8FF : 0xFFFFF0B0, 1 - i / 24f), true);
                    PoseStack pose = new PoseStack();
                    pose.translate(sx, sy, home[2] + 0.9f);
                    pose.mulPose(new Quaternionf().rotateZ(time * 6));
                    pose.scale(1.7f, 1.7f, 1.7f);
                    pose.translate(-0.5f, -0.5f, 0);
                    d.look(null, -1, 1, false).item(pose.last(), Diorama.skin("item/nether_star"));
                } else {
                    for (int ring = 0; ring < 3; ring++) for (int i = 0; i < 26; i++) {
                        float out = (4.6f - ring) * (float) Math.sqrt(boom);
                        d.dot(home[0] + out * (float) Math.cos(i * 0.242f + ring), tall * 0.5f + 0.5f * ring + out * 0.5f * (float) Math.sin(i * 0.242f + ring), home[2] + 1, 0.28f * (1.1f - boom), Stage.alpha(ring == 1 ? 0xFFFFE080 : 0xFF90D8FF, 1 - boom), true);
                    }
                    if (boom < 0.35f) d.dot(home[0], tall * 0.5f, home[2] + 1.5f, 7 * (1 - boom / 0.35f), 0xFFFFFFFF, true);
                    spot[1] -= 0.5f * (float) Math.sin(Math.PI * Stage.clamp(boom * 1.4f));
                    turn(spot, 0.5f * (float) Math.sin(time * 20) * (1 - boom));
                }
            }
            case 8 -> {
                // The bone flies by, and back he comes with it.
                float flies = Stage.smooth(share, 0, 0.3f);
                float runs = Stage.smooth(share, 0.25f, 0.5f) - Stage.smooth(share, 0.62f, 0.9f);
                spot[0] += 6 * runs;
                spot[1] += 0.5f * Math.abs((float) Math.sin(time * 9)) * (runs > 0.02f && runs < 0.98f ? 1 : 0);
                turn(spot, share > 0.55f ? 1.4f * (1 - Stage.smooth(share, 0.85f, 1)) : -1.4f * Stage.smooth(share, 0.15f, 0.3f));
                boolean has = share > 0.5f;
                thing(d, "item/bone", has ? spot[0] - 0.9f : Stage.mix(home[0] - 7, home[0] + 6, flies), has ? spot[1] + tall * 0.55f : 1 + 3 * (float) Math.sin(Math.PI * flies), home[2] + 1.6f, 1.5f, has ? 0.3f : time * 12);
                if (share > 0.88f) for (int i = 0; i < 7; i++) d.dot(spot[0] + 0.5f * (i - 3), tall + 1.1f * ((time + i * 0.3f) % 1), home[2] + 0.8f, 0.22f, 0xFFFF70A0, true);
            }
            case 9 -> {
                // Up, and down. Twice, to be sure.
                float beat = share < 0.55f ? (share - 0.2f) / 0.25f : (share - 0.62f) / 0.2f;
                float down = Stage.clamp(beat);
                float lifts = share < 0.2f ? Stage.mix(9, 5, share / 0.2f) : Stage.mix(5, tall * 0.35f, down * down * down);
                if (beat > 1) lifts += Stage.smooth(beat, 1.3f, 2) * 5;
                d.shade(home[0], 0.04f, home[2] + 0.3f, 2.4f * Stage.clamp(share * 4), 0.8f);
                thing(d, "item/leather_boots", home[0], lifts + 1.6f, home[2] + 1, 5, 0);
                if (beat > 1) {
                    dust(d, home[0], home[2] + 0.6f, Stage.clamp(beat - 1), 3);
                    spot[1] -= tall * 0.3f * (1 - Stage.smooth(beat, 1.4f, 2.2f));
                }
                spot[0] += 0.15f * (float) Math.sin(time * 30) * (1 - down);
            }
            case 10 -> {
                // All the water turns around the hole, and then it is gone.
                float sinks = Stage.smooth(share, 0.1f, 0.75f);
                float wet = share < 0.75f ? 1 : 1 - (share - 0.75f) / 0.25f;
                for (int i = 0; i < 260; i++) {
                    float way = (time * 0.5f + Stage.hash(i, 1, 6)) % 1;
                    float turn = i * 0.7f + way * 9;
                    float out = 4.2f * (1 - way) + 0.2f;
                    d.dot(home[0] + out * (float) Math.cos(turn), 0.08f + 2.4f * (1 - sinks) * (1 - way * 0.8f), home[2] + 0.9f + 0.6f * out * (float) Math.sin(turn), 0.12f, Stage.alpha(i % 5 == 0 ? 0xFFF0FFFF : 0xFF3090E0, wet * (i % 260 < 260 * (1.15f - sinks) ? 0.9f : 0.15f)), false);
                }
                float dry = Stage.smooth(share, 0.7f, 0.8f);
                turn(spot, 5 * sinks * (1 - dry));
                spot[1] = Stage.mix(spot[1] + 0.8f * (1 - sinks), Math.abs(0.6f * (float) Math.sin(time * 11)), dry);
            }
            case 11 -> {
                float cuts = Math.abs((float) Math.sin(time * 9));
                float along = home[0] - 1.4f + 2.8f * ((share * 3) % 1);
                thing(d, "item/shears", along, tall * 0.85f + 0.3f * cuts, home[2] + 1.5f, 2, 0.6f * cuts);
                for (int i = 0; i < 16; i++) {
                    // What grew on her falls off, piece by piece.
                    float falls = (share - 0.1f - i * 0.045f) / 0.16f;
                    if (falls < 0 || falls > 3) continue;
                    thing(d, "block/red_mushroom", home[0] - 1.7f + 3.4f * Stage.hash(i, 1, 3), Math.max(0.3f, tall * (1 - falls * falls)), home[2] + 1 + 0.6f * Stage.hash(i, 2, 3), 0.8f, falls > 1 ? 1.5f : falls * 3);
                }
                spot[0] += 0.08f * (float) Math.sin(time * 26);
            }
            case 12 -> {
                // It comes at you, and you send it back.
                float comes = Stage.clamp(share / 0.35f);
                float back = Stage.clamp((share - 0.38f) / 0.22f);
                float boom = (share - 0.6f) / 0.4f;
                if (boom < 0) {
                    float near = comes < 1 ? comes : 1 - back;
                    float bx = Stage.mix(home[0], 0.2f, near);
                    float by = Stage.mix(tall * 0.6f, 1.4f, near) + 0.7f * (float) Math.sin(Math.PI * near);
                    float bz = Stage.mix(home[2] + 1.4f, 1.3f, near);
                    for (int i = 0; i < 14; i++) d.dot(bx + 0.3f * (Stage.hash(i, 1, 2) - 0.5f), by + 0.12f * i * (0.4f + 0.6f * Stage.hash(i, 2, 2)), bz, 0.3f * (1 - i / 15f), Stage.alpha(i % 2 == 0 ? 0xFFFFC040 : 0xFFFF5010, 0.8f), true);
                    thing(d, "item/fire_charge", bx, by, bz, 1.1f, time * 9);
                    if (comes >= 1 && back < 0.25f) d.dot(bx, by, bz + 0.1f, 2.4f * (1 - back * 4), 0xFFFFFFFF, true);
                } else {
                    blast(d, home[0], tall * 0.5f, home[2] + 1, boom);
                    turn(spot, 6.283f * Stage.smooth(boom, 0, 0.9f));
                    spot[1] += 1.2f * (float) Math.sin(Math.PI * Stage.clamp(boom));
                }
            }
            case 13 -> {
                for (int i = 0; i < 7; i++) cloud(d, home[0] + (i - 3) * 0.8f, tall + 2.2f + 0.2f * (i % 2), home[2] + 0.2f * (i % 3), Stage.smooth(share, 0, 0.2f));
                for (int bolt = 0; bolt < 3; bolt++) {
                    float shows = (share - 0.3f - bolt * 0.2f) / 0.12f;
                    if (shows < 0 || shows > 1) continue;
                    float bx = home[0];
                    for (int i = 0; i < 40; i++) {
                        float high = 1 - i / 40f;
                        float zig = (Stage.hash(i / 4, bolt, 7) - 0.5f) * 1.3f * high;
                        d.dot(bx + zig, tall * 0.8f + 2.4f * high, home[2] + 0.9f, 0.3f, Stage.alpha(0xFFE0F0FF, 1 - shows), true);
                    }
                    d.dot(bx, tall * 0.7f, home[2] + 1.1f, 5 * (1 - shows), 0xFFFFFFFF, true);
                    d.light(bx, tall, home[2] + 1, 9, 0xC0E0FF, 1 - shows);
                    spot[0] += 0.25f * (float) Math.sin(time * 50);
                }
                if (share > 0.35f) for (int i = 0; i < 24; i++) {
                    float way = (time * 1.3f + i / 24f) % 1;
                    d.dot(home[0] + tall * 0.5f * (Stage.hash(i, 1, 8) - 0.5f) * (1 + way), tall * Stage.hash(i, 2, 8), home[2] + 1, 0.09f, Stage.alpha(i % 2 == 0 ? 0xFF80E0FF : 0xFFFFFFC0, 1 - way), true);
                }
            }
            case 14 -> {
                // So many eyes, and all of them on it.
                for (int i = 0; i < 18; i++) {
                    float opens = Stage.smooth(share, 0.02f * i, 0.02f * i + 0.15f) * (1 - Stage.smooth(share, 0.92f, 1));
                    float turn = i * 0.349f;
                    thing(d, "item/ender_eye", home[0] + 3.1f * (float) Math.cos(turn), tall * 0.55f + 1.7f * (float) Math.sin(turn), home[2] + 1 + 0.5f * (i % 2), 0.95f * opens, 0);
                }
                float nervous = Stage.smooth(share, 0.35f, 0.9f);
                spot[0] += 0.14f * nervous * (float) Math.sin(time * 45);
                for (int i = 0; i < 18 * nervous; i++) d.dot(home[0] + 1.2f * (Stage.hash(i, 1, 5) - 0.5f), tall * (1 - (time * 0.6f + Stage.hash(i, 2, 5)) % 1), home[2] + 0.9f, 0.08f, 0xFFFF9030, false);
            }
            case 15 -> {
                for (int i = 0; i < 46; i++) {
                    float falls = (share - 0.12f - 0.012f * i) / 0.2f;
                    if (falls < 0) continue;
                    float side = home[0] + 2.6f * (Stage.hash(i, 1, 6) - 0.5f);
                    // They lie in a heap in the end.
                    float lies = 0.25f + 0.045f * i * (1 - Math.abs(side - home[0]) / 2);
                    thing(d, i % 3 == 0 ? "item/book" : i % 3 == 1 ? "item/written_book" : "item/enchanted_book", side, Math.max(lies, 7 * (1 - falls * falls)), home[2] + 0.7f + 0.8f * Stage.hash(i, 2, 6), 0.9f, falls < 1 ? falls * 5 + i : i);
                }
                spot[1] -= tall * 0.3f * Stage.smooth(share, 0.2f, 0.7f) * (1 - Stage.smooth(share, 0.9f, 1));
                spot[0] += 0.1f * (float) Math.sin(time * 24);
            }
            case 16 -> {
                float unwinds = Stage.smooth(share, 0.1f, 0.85f);
                turn(spot, 25 * unwinds);
                // One long strip, from him to you.
                for (int i = 0; i < 90; i++) {
                    float way = i / 90f;
                    if (way > unwinds * 1.3f) break;
                    d.dot(Stage.mix(home[0], -1.5f, way) + 0.5f * (float) Math.sin(way * 9 + time * 6) * way, tall * (0.3f + 0.5f * (0.5f + 0.5f * (float) Math.sin(time * 2))) * (1 - way) + 0.7f * way, Stage.mix(home[2] + 0.5f, 1.4f, way), 0.13f, 0xFFF0E8D0, false);
                }
                for (int i = 0; i < 20; i++) d.dot(home[0] + 0.9f * (float) Math.cos(time * 12 + i * 0.9f), tall * ((i / 20f + time * 0.2f) % 1), home[2] + 0.9f * (float) Math.sin(time * 12 + i * 0.9f), 0.11f, Stage.alpha(0xFFF0E8D0, 1 - unwinds * 0.6f), false);
                spot[0] += 0.5f * Stage.smooth(share, 0.85f, 0.95f) * (float) Math.sin(time * 7);
            }
            case 17 -> {
                String[] coats = {"cat/cat_red", "cat/cat_white", "cat/cat_black"};
                float walk = Stage.smooth(share, 0, 0.35f);
                for (int i = 0; i < 3; i++) {
                    Figure cat = at(home[0] + Stage.mix(i == 1 ? 8 : -8, (i - 1) * 1.7f, walk), walk < 1 ? 0 : 0.5f * Math.abs((float) Math.sin(time * 6 + i)), home[2] + 2.1f, walk < 1 ? i == 1 ? -1.4f : 1.4f : 0);
                    cat.steps = time * 12;
                    cat.walks = walk < 1 ? 1 : 0;
                    cat.draw(d, Look.mob(Body.CAT, "entity/" + coats[i], -1, 1.5f), time + i);
                }
                // Up under the ceiling in fear, and then down on its nose.
                float flees = Stage.smooth(share, 0.35f, 0.5f);
                float drops = Stage.clamp((share - 0.75f) / 0.1f);
                spot[1] += 2.6f * flees * (1 - drops * drops);
                spot[0] += 0.4f * flees * (1 - drops) * (float) Math.sin(time * 22);
                if (drops >= 1) dust(d, home[0], home[2] + 0.6f, (share - 0.85f) / 0.15f, 2.8f);
            }
            case 18 -> {
                float flies = Stage.clamp(share / 0.3f);
                float boom = (share - 0.3f) / 0.7f;
                if (boom < 0) {
                    thing(d, "block/cobblestone", Stage.mix(0.3f, home[0], flies), 1.3f + (tall * 0.6f - 1.3f) * flies + 1.2f * (float) Math.sin(Math.PI * flies), Stage.mix(1.5f, home[2] + 0.6f, flies), 0.5f, time * 11);
                    return;
                }
                for (int i = 0; i < 90; i++) {
                    float turn = i * 2.4f;
                    float out = 3.4f * Stage.smooth(boom, 0, 0.5f) * Stage.hash(i, 1, 9);
                    float high = tall * Stage.hash(i, 2, 9) + 1.4f * boom - 5 * boom * boom;
                    PoseStack pose = new PoseStack();
                    pose.translate(home[0] + out * (float) Math.cos(turn), Math.max(0.05f, high), home[2] + 0.8f + 0.5f * out * (float) Math.sin(turn));
                    pose.mulPose(new Quaternionf().rotateXYZ(time * 5 + i, i, time * 3));
                    float big = 0.1f + 0.2f * Stage.hash(i, 3, 9);
                    d.look(null, 0xFFD0E8FF, 0.5f, false).box(pose.last(), -big, -big, -0.01f, big, big, 0.01f, Diorama.skin("block/iron_block"), Diorama.skin("block/iron_block"));
                }
                if (boom < 0.15f) d.dot(home[0], tall * 0.5f, home[2] + 1.2f, 5 * (1 - boom / 0.15f), 0xFFFFFFFF, true);
                spot[0] += 0.2f * (float) Math.sin(time * 33) * (1 - boom);
            }
            case 19 -> {
                // It rises behind it, and it gets brighter than everything.
                float rises = Stage.smooth(share, 0, 0.6f);
                float sy = Stage.mix(-2, tall * 0.75f, rises);
                float hot = Stage.smooth(share, 0.5f, 0.75f) * (1 - Stage.smooth(share, 0.92f, 1));
                for (int i = 0; i < 5; i++) d.dot(home[0], sy, home[2] - 2, (2.2f + 1.1f * i) * (1 + 0.5f * hot), Stage.alpha(i < 2 ? 0xFFFFFFE0 : 0xFFFFA030, i < 2 ? 1 : 0.35f), true);
                for (int ray = 0; ray < 14; ray++) for (int i = 0; i < 14; i++) {
                    float turn = ray * 0.449f + time * 0.3f;
                    float out = 1.6f + 0.35f * i * (0.6f + hot);
                    d.dot(home[0] + out * (float) Math.cos(turn), sy + out * (float) Math.sin(turn), home[2] - 1.9f, 0.3f, Stage.alpha(0xFFFFD060, rises * (1 - i / 14f)), true);
                }
                d.light(home[0], 3, home[2] + 2, 12, 0xFFE0A0, rises);
                for (int i = 0; i < 40 * hot; i++) {
                    float way = (time * 0.8f + i / 40f) % 1;
                    d.dot(spot[0] + 2 * (Stage.hash(i, 1, 4) - 0.5f) + way, tall * Stage.hash(i, 2, 4) + 1.5f * way, home[2] + 0.8f, 0.2f * (1 - way), Stage.alpha(0xFF181018, 1 - way), false);
                }
                spot[0] += 0.18f * hot * (float) Math.sin(time * 38);
                spot[1] -= 0.5f * hot;
            }
            default -> {
                float falls = Stage.clamp((share - 0.45f) / 0.27f);
                d.shade(home[0], 0.04f, home[2] + 0.3f, 0.4f + 1.6f * Stage.clamp(share / 0.7f), 0.9f);
                float lies = share > 0.72f ? (share - 0.72f) / 0.28f : 0;
                if (share > 0.45f) {
                    PoseStack pose = new PoseStack();
                    pose.translate(home[0] + 1.4f * Stage.smooth(lies, 0.2f, 0.7f), Stage.mix(9, tall * 0.55f, falls * falls) * (1 - Stage.smooth(lies, 0.2f, 0.7f)), home[2] + 0.4f);
                    pose.mulPose(new Quaternionf().rotateZ(-0.5f * Stage.smooth(lies, 0.2f, 0.7f)));
                    pose.scale(1.9f, 1.9f, 1.9f);
                    var iron = Diorama.skin("block/anvil");
                    d.look(null, -1, 0.25f, false).box(pose.last(), -0.38f, 0, -0.38f, 0.38f, 0.25f, 0.38f, iron, iron);
                    d.box(pose.last(), -0.16f, 0.25f, -0.25f, 0.16f, 0.62f, 0.25f, iron, iron);
                    d.box(pose.last(), -0.31f, 0.62f, -0.5f, 0.31f, 1, 0.5f, iron, Diorama.skin("block/anvil_top"));
                }
                // Like a nail into the floor.
                if (lies > 0) {
                    dust(d, home[0], home[2] + 0.6f, lies, 2.6f);
                    spot[1] -= tall * 0.45f * (1 - Stage.smooth(lies, 0.6f, 1));
                }
            }
        }
    }

    /** An item or a block with its picture on both sides, around its middle. */
    private static void thing(Diorama d, String picture, float x, float y, float z, float size, float roll) {
        PoseStack pose = new PoseStack();
        pose.translate(x, y, z);
        pose.mulPose(new Quaternionf().rotateZ(roll));
        pose.scale(size, size, size);
        pose.translate(-0.5f, -0.5f, 0);
        d.look(null, -1, 0.5f, false).item(pose.last(), Diorama.skin(picture));
    }

    private static void cloud(Diorama d, float x, float y, float z, float there) {
        PoseStack pose = new PoseStack();
        pose.translate(x, y + 3 * (1 - there), z);
        var wool = Diorama.skin("block/white_wool");
        d.look(null, 0xFF787E90, 0.3f, false).box(pose.last(), -0.6f, -0.2f, -0.5f, 0.6f, 0.25f, 0.5f, wool, wool);
    }

    /** Fire in all directions, and a flash at first. */
    private static void blast(Diorama d, float x, float y, float z, float share) {
        for (int i = 0; i < 60; i++) {
            float turn = i * 2.4f;
            float out = 3.6f * (float) Math.sqrt(share) * (0.4f + 0.6f * Stage.hash(i, 1, 5));
            d.dot(x + (float) Math.cos(turn) * out, y + 2.6f * share * (Stage.hash(i, 2, 5) - 0.3f), z + (float) Math.sin(turn) * out * 0.6f, 0.5f * (1.1f - share), Stage.alpha(Stage.blend(0xFFFFF0A0, i % 3 == 0 ? 0xFF404040 : 0xFFFF6010, share * 2), 1 - share), true);
        }
        if (share < 0.3f) d.dot(x, y + 0.6f, z + 0.5f, 6 * (1 - share / 0.3f), 0xFFFFFFFF, true);
    }

    private static void turn(float[] spot, float by) {
        spot[3] = by;
    }

    private static void cast(Diorama d, Fight fight, long clock, boolean first) {
        float share = (clock - fight.cast) / 900f;
        Skill skill = fight.caster.hero.skill();
        float[] from = teamSpot(fight.team.indexOf(fight.caster));
        float[] to = foeSpot(fight.foes, fight.aim);
        float up = fight.caster.look.tall() * 0.7f;
        float goal = fight.foes.get(fight.aim).look.tall() * 0.6f;
        switch (skill) {
            case STUN, SNIPE, POISON -> {
                int colour = skill == Skill.STUN ? 0xFF60E0FF : skill == Skill.POISON ? 0xFF60E040 : 0xFFFFE0A0;
                float way = Stage.clamp(share * 2.2f);
                for (int i = 0; i < 26; i++) {
                    float at = skill != Skill.SNIPE ? i / 26f * way : way - i * 0.012f;
                    if (at < 0 || share > 0.75f) continue;
                    d.dot(Stage.mix(from[0], to[0], at), Stage.mix(up, goal, at), Stage.mix(from[2], to[2], at), skill != Skill.SNIPE ? 0.2f : 0.08f, Stage.alpha(colour, 0.9f), true);
                }
            }
            case FIRE, BOOM, ECLIPSE, STARFALL, NOVA -> {
                int one = skill == Skill.ECLIPSE ? 0xE0A040FF : skill == Skill.NOVA || skill == Skill.STARFALL ? 0xE080F0FF : 0xE0FF9020;
                int two = skill == Skill.ECLIPSE ? 0xE0301060 : skill == Skill.NOVA || skill == Skill.STARFALL ? 0xE0FFFFFF : 0xE0FFE060;
                if (skill == Skill.NOVA) d.dot(0, 1.5f, -3, 7 * Stage.smooth(share, 0.2f, 0.6f) * (1 - share), 0xC0E0FFFF, true);
                for (int f = 0; f < fight.foes.size(); f++) {
                    float[] spot = foeSpot(fight.foes, f);
                    for (int i = 0; i < 14; i++) d.dot(spot[0] + (Stage.hash(i, f, 1) - 0.5f) * 1.6f, (skill == Skill.STARFALL ? 3.5f * (1 - (share * 2 + Stage.hash(i, f, 2)) % 1) : 2.4f * ((share * 2 + Stage.hash(i, f, 2)) % 1)), spot[2] + 0.4f, 0.28f * (1 - share), i % 2 == 0 ? one : two, true);
                }
            }
            case HEAL, WARD, DRAIN, TELEPORT, CHEER, BULWARK, RESURRECT -> {
                boolean all = List.of(Skill.HEAL, Skill.CHEER, Skill.BULWARK, Skill.RESURRECT).contains(skill);
                int colour = skill == Skill.BULWARK ? 0xFFFFD060 : skill == Skill.RESURRECT ? 0xFFFFFFD0 : skill == Skill.CHEER ? 0xFFFFE040 : skill == Skill.HEAL ? 0xFF60FF80 : skill == Skill.WARD ? 0xFFFFD060 : skill == Skill.DRAIN ? 0xFFFF4060 : 0xFFC060FF;
                for (int t = 0; t < fight.team.size(); t++) {
                    if (!all && fight.team.get(t) != fight.caster) continue;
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
