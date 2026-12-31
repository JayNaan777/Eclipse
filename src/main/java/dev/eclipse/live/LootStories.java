package dev.eclipse.live;

import static dev.eclipse.live.Stage.alpha;
import static dev.eclipse.live.Stage.blend;
import static dev.eclipse.live.Stage.bright;
import static dev.eclipse.live.Stage.clamp;
import static dev.eclipse.live.Stage.hash;
import static dev.eclipse.live.Stage.mix;
import static dev.eclipse.live.Stage.noise;
import static dev.eclipse.live.Stage.smooth;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import net.minecraft.sounds.SoundEvents;

/** Drops that are locked up, buried, still to be made, or just luck. */
final class LootStories {
    private static final Voxels.Paint IRON = (x, y, z) -> bright(0xFF4A4C58, 0.75f + 0.4f * hash(x, y, z));

    private LootStories() {}

    /** A chest falls out of the sky and cannot keep it in. */
    static final class Chest extends Story {
        private static final float LAND = 0.8f;
        private static final float[] HOPS = {1.35f, 1.8f, 2.15f, 2.45f};
        private final Voxels box = new Voxels();
        private final Voxels lid = new Voxels();

        Chest(Look look) {
            super(look, 2.8, Leave.FALL);
            Voxels.Paint wood = (x, y, z) -> bright(blend(0xFF3C2616, 0xFF7A4E2A, noise(x * 0.12f + 5, y * 0.8f + 5, z * 0.12f + 5)), 0.8f + 0.3f * hash(x, y, z));
            Voxels.Paint chest = (x, y, z) -> Math.abs(x) > 12 || Math.abs(Math.abs(x) - 6) < 1 || y < 2 ? bright(look.bottom(), 0.6f + 0.4f * hash(x, y, z)) : wood.at(x, y, z);
            box.box(-14, 0, -9, 14, 1, 9, chest).box(-14, 0, -9, 14, 11, -8, chest).box(-14, 0, 8, 14, 11, 9, chest).box(-14, 0, -9, -13, 11, 9, chest).box(13, 0, -9, 14, 11, 9, chest).done();
            for (int z = 0; z <= 18; z++) {
                int high = 2 + Math.round(5 * sin(Math.PI * (z + 0.5) / 19));
                for (int x = -14; x <= 14; x++) for (int y = Math.abs(x) > 12 || z == 0 || z == 18 ? 0 : high - 1; y <= high; y++) lid.put(x, y, z, chest.at(x, y + 3, z));
            }
            lid.box(-2, -4, 19, 2, 2, 20, (x, y, z) -> look.light()).done();
        }

        @Override
        void act(Stage stage, float t) {
            float full = smooth(t, HOPS[0], got);
            look(stage, t, 0.3f * sin(t * 0.5 + 0.6), 0.14f, mix(108, 98, full), 26, 0.03f * kick(t, LAND, 6) + 0.01f * kicks(t, 10, HOPS) + 0.03f * kick(t, got, 5));
            stage.glow(stage.lightBehind, 0, 24, -40, 60, alpha(look.light(), (0.15f + 0.25f * full) * shown));
            floor(stage, look.ground());
            motes(stage, stage.lightBehind, t, 40, 0.12f, 0.5f, alpha(look.light(), 0.7f * shown));
            float fall = clamp((t - 0.2f) / (LAND - 0.2f));
            float high = 100 * (1 - fall * fall);
            float lean = 0;
            for (int i = 0; i < HOPS.length; i++) {
                float hop = clamp((t - HOPS[i]) / 0.3f);
                high += (4 + 2.5f * i) * 4 * hop * (1 - hop);
                lean += (i % 2 == 0 ? 0.1f : -0.1f) * sin(hop * Math.PI);
            }
            float open = pop(t, got - 0.12f, got + 0.4f);
            float gone = 1 - slow(t, out, out + 0.5f);
            stage.place(0, high, -6, 0.12f * sin(t * 40) * full * (1 - open), 0, lean, 1.15f * gone);
            Move here = i -> colour = alpha(colour, shown);
            show(stage, box, 0.15f, here);
            stage.join(0, 12, -9, 0, -1.9f * open - 0.07f * full * Math.abs(sin(t * 17)), 0, 1);
            show(stage, lid, 0.15f, i -> {
                if (colour == look.light()) glow = 1;
                here.at(i);
            });
            stage.still();
            // Light finds the gap under the lid first.
            float leak = full * (1 - smooth(t, got, got + 0.3f));
            stage.line(stage.light, -16, high + 14, 6, 16, high + 14, 6, 1.6f * leak + 0.01f, 1.6f * leak + 0.01f, alpha(look.light(), 0.9f * leak), alpha(look.light(), 0.9f * leak));
            stage.glow(stage.light, 0, high + 14, 6, 30 * leak + 0.01f, alpha(look.light(), 0.5f * leak));
            shock(stage, t, LAND, 0.7f, 80, 10, 0xFFB0A898);
            rubble(stage, 0, 0.5f, -4, t - LAND, 1.2f, 60, 44, 20, 1, i -> bright(look.ground(), 0.35f + 0.4f * hash(i, 1, 300)), 0.1f, 301);
            rubble(stage, 0, 14, -4, t - got, 3.2f, 110, 34, 62, 0.8f, i -> i % 3 == 0 ? GOLD : look.paint(i), 0.7f, 302);
            prize(stage, t);
        }

        @Override
        public List<Cue> cues() {
            return cues(cue(0.2, SoundEvents.PLAYER_ATTACK_SWEEP, 0.8, 0.5), cue(LAND, SoundEvents.WOOD_PLACE, 1, 0.5), cue(LAND, SoundEvents.GENERIC_EXPLODE, 0.35, 1.3), cue(HOPS[0], SoundEvents.CHEST_LOCKED, 1, 0.8), cue(HOPS[1], SoundEvents.CHEST_LOCKED, 1, 1), cue(HOPS[2], SoundEvents.CHEST_LOCKED, 1, 1.2), cue(HOPS[3], SoundEvents.CHEST_LOCKED, 1, 1.4),
                cue(got - 0.15, SoundEvents.CHEST_OPEN, 1, 0.9), cue(got, SoundEvents.TOTEM_USE, 0.5, 1.3));
        }
    }

    /** All the rare drops roll past, slower and slower, and it stops on yours. */
    static final class Reel extends Story {
        private static final float STOP = 3.7f;
        private static final int LAST = 26;
        private static final float GAP = 38;
        private final Look[] others = new Look[6];
        private final Voxels[] models = new Voxels[others.length];

        Reel(Look look) {
            super(look, 4.2, Leave.FALL);
            List<Look> all = new ArrayList<>(DropScenes.FILMS.stream().map(DropScenes.Film::look).filter(one -> one != look).toList());
            Collections.shuffle(all);
            for (int i = 0; i < others.length; i++) {
                others[i] = all.get(i);
                models[i] = others[i].model().get();
            }
        }

        @Override
        void act(Stage stage, float t) {
            float roll = LAST * quick(t, 0.25f, STOP);
            // The pointer clicks from card to card.
            float click = (roll + 0.5f) % 1;
            float moving = 1 - smooth(t, STOP - 0.2f, STOP);
            float left = 1 - smooth(t, STOP + 0.1f, got);
            look(stage, t, 0, 0.02f, mix(104, 92, smooth(t, STOP - 1.2f, STOP)) + 12 * smooth(t, got, got + 0.4f), 28, 0.03f * kick(t, got, 5));
            stage.glow(stage.lightBehind, 0, 30, -30, 80, alpha(look.light(), 0.35f * smooth(t, STOP - 1, STOP) * shown));
            motes(stage, stage.lightBehind, t, 50, 0.3f, 0.5f, alpha(look.light(), 0.6f * shown));
            floor(stage, look.ground());
            for (int k = (int) roll - 3; k <= roll + 3 && t < got; k++) {
                float px = (k - roll) * GAP;
                boolean yours = k == LAST;
                Look one = yours ? look : others[Math.floorMod(k * 5, others.length)];
                float there = shown * clamp(2.2f - Math.abs(px) / 42) * (yours ? 1 : left);
                if (there <= 0) continue;
                float near = clamp(1 - Math.abs(px) / GAP);
                card(stage, px, 30, -10, 17, 22, alpha(one.light(), (0.3f + 0.35f * near) * there), alpha(one.bottom(), 0.12f * there));
                stage.place(px, 30 - 40 * (yours ? 0 : 1 - left), 0, 0.25f * sin(t * 2 + k), 0, 0, (0.55f + 0.2f * near) * (float) one.size());
                show(stage, yours ? item : models[Math.floorMod(k * 5, others.length)], 0.3f, i -> {
                    finish(one, t);
                    colour = alpha(colour, there);
                });
                stage.still();
            }
            float rail = shown * left;
            for (int side = -1; side <= 1; side += 2) {
                float edge = 30 + side * 25;
                stage.line(stage.light, -110, edge, -8, 110, edge, -8, 0.7f, 0.7f, alpha(GOLD, 0.8f * rail), alpha(GOLD, 0.8f * rail));
                for (int i = 0; i < 24; i++) stage.spark(stage.light, -86 + i * 7.5f, edge + side * 3, -8, 0.9f, 0.8f, alpha((i + (int) (t * 9)) % 3 == 0 ? 0xFFFFFFFF : GOLD, 0.8f * rail));
                float tip = side * (5 - 1.5f * moving * (1 - click));
                stage.triangle(stage.text, 0, 30 + side * 17 + tip, 14, -4, 30 + side * 25 + tip, 14, 4, 30 + side * 25 + tip, 14, alpha(0xFFFFFFFF, rail), alpha(GOLD, rail), alpha(GOLD, rail));
            }
            if (t >= STOP && t < got) stage.glow(stage.light, 0, 30, 12, 34, alpha(look.light(), 0.5f * Math.abs(sin((t - STOP) * 19))));
            rubble(stage, 0, 52, 0, t - got, 3.4f, 120, 60, 22, 0.8f, i -> i % 4 == 0 ? GOLD : look.paint(i), 0.7f, 306);
            prize(stage, t);
        }

        private static void card(Stage stage, float px, float py, float pz, float wide, float high, int middle, int edge) {
            stage.triangle(stage.lightBehind, px - wide, py - high, pz, px + wide, py - high, pz, px, py, pz, edge, edge, middle);
            stage.triangle(stage.lightBehind, px - wide, py + high, pz, px + wide, py + high, pz, px, py, pz, edge, edge, middle);
            stage.triangle(stage.lightBehind, px - wide, py - high, pz, px - wide, py + high, pz, px, py, pz, edge, edge, middle);
            stage.triangle(stage.lightBehind, px + wide, py - high, pz, px + wide, py + high, pz, px, py, pz, edge, edge, middle);
        }

        @Override
        public List<Cue> cues() {
            Cue[] own = new Cue[LAST + 2];
            // The moment a card's edge passes the pointer, the other way round from quick().
            for (int i = 0; i < LAST; i++) own[i] = cue(0.25 + (STOP - 0.25) * (1 - Math.cbrt(1 - (i + 0.5) / LAST)), SoundEvents.NOTE_BLOCK_HAT, 0.8, 1 + 0.6 * i / LAST);
            own[LAST] = cue(STOP, SoundEvents.NOTE_BLOCK_BELL, 1, 1.2);
            own[LAST + 1] = cue(got, SoundEvents.TOTEM_USE, 0.6, 1.2);
            return cues(own);
        }
    }

    /** Six chains and a lock hold it. They do not hold for long. */
    static final class Chains extends Story {
        private static final float[] BREAKS = {1, 1.4f, 1.75f, 2.05f, 2.3f, 2.5f};
        private static final float LOCK = 2.95f;
        private static final int[][] ENDS = {{-84, 66, -24}, {80, 4, 0}, {86, 62, -24}, {-82, 2, 0}, {-94, 34, -12}, {94, 36, -12}};
        private final Voxels flat = new Voxels();
        private final Voxels upright = new Voxels();
        private final Voxels lock = new Voxels();

        Chains(Look look) {
            super(look, 3.3, Leave.FLICKER);
            for (int z = -3; z <= 3; z++) for (int a = -1; a <= 1; a++) if (Math.abs(z) == 3 || a != 0) {
                flat.put(a, 0, z, IRON.at(a, 1, z));
                upright.put(0, a, z, IRON.at(2, a, z));
            }
            flat.done();
            upright.done();
            Voxels.Paint metal = (x, y, z) -> bright(look.bottom(), 0.7f + 0.4f * hash(x, y, z));
            lock.box(-6, -7, -2, 6, 3, 2, metal).box(-5, 4, 0, -4, 8, 1, IRON).box(4, 4, 0, 5, 8, 1, IRON).box(-4, 8, 0, 4, 9, 1, IRON).box(-1, -4, 2, 1, 0, 2, (x, y, z) -> look.light()).done();
        }

        @Override
        void act(Stage stage, float t) {
            float broken = 0;
            for (float at : BREAKS) broken += smooth(t, at, at + 0.1f) / BREAKS.length;
            float free = broken;
            look(stage, t, 0.2f * sin(t * 0.6), 0.05f, mix(112, 98, smooth(t, 0, LOCK)), 28, 0.02f * kicks(t, 9, BREAKS) + 0.03f * kick(t, LOCK, 6) + 0.006f * free);
            stage.glow(stage.lightBehind, 0, 30, -40, 70, alpha(look.light(), (0.12f + 0.4f * free) * shown));
            floor(stage, look.ground());
            motes(stage, stage.lightBehind, t, 50, -0.12f, 0.4f, alpha(look.light(), 0.6f * shown));
            float shake = (0.4f + 2.2f * free) * sin(t * 50);
            float dark = 0.85f * (1 - free);
            if (t < got) item(stage, t, shake, 30 + 0.5f * shake, 0, 0.1f * sin(t * 2), 0.03f * shake, 0.9f, i -> {
                colour = blend(colour, 0xFF12101A, dark);
                glow *= free;
            });
            for (int i = 0; i < ENDS.length; i++) chain(stage, t, i, shake);
            float since = t - LOCK;
            if (since < 1) {
                float down = since < 0 ? 0 : 60 * since * since - 12 * since;
                stage.place(shake * 0.6f, 24 - down, 16, 0, since < 0 ? 0 : since * 2, since < 0 ? 0.08f * sin(t * 9) * free : since * 3, 0.9f);
                show(stage, lock, 0.2f, i -> {
                    if (colour == look.light()) glow = 1;
                    colour = alpha(colour, shown);
                });
                stage.still();
            }
            burst(stage, 0, 24, 18, since, 0.7f, 70, 80, 20, 0.7f, 0xFFFFFFFF, look.light(), 311);
            if (t > LOCK && t < got) {
                stage.rays(0, 30, -4, 80 * smooth(t, LOCK, got), t, alpha(look.light(), 0.5f));
                stage.glow(stage.light, 0, 30, 10, 36 * smooth(t, LOCK, got), alpha(look.light(), 0.8f));
            }
            prize(stage, t);
        }

        private void chain(Stage stage, float t, int i, float shake) {
            float since = t - BREAKS[i];
            if (since > 1.1f) return;
            int links = 17;
            float in = quick(t, 0.05f * i, 0.5f + 0.05f * i);
            float dx = ENDS[i][0];
            float dy = ENDS[i][1] - 30;
            float dz = ENDS[i][2];
            for (int k = 0; k < links; k++) {
                float share = 0.1f + 0.9f * (k + 0.5f) / links;
                float loose = Math.max(0, since) * (1.4f - share);
                float wild = since > 0 ? 34 * since * (hash(i, k, 312) - 0.5f) : 0;
                // It comes from outside, hangs a little, and jumps back when it breaks.
                float way = share + (1 - in) + 0.9f * loose;
                aim(stage, dx * way + shake * (1 - share), 30 + dy * way + wild - 5 * sin(share * Math.PI) * (1 - in * 0.8f) - 46 * Math.max(0, since) * Math.max(0, since), dz * way + 8, dx + wild * 3, dy + wild * 4, dz, 1.05f * (1 - smooth(since, 0.6f, 1.1f)));
                show(stage, k % 2 == 0 ? flat : upright, 0.15f, c -> colour = alpha(blend(colour, look.light(), 0.7f * kick(t, BREAKS[i], 5)), shown));
            }
            stage.still();
            burst(stage, dx * 0.2f, 30 + dy * 0.2f, dz * 0.2f + 10, since, 0.6f, 36, 60, 30, 0.6f, 0xFFFFFFFF, look.light(), 313 + i);
        }

        @Override
        public List<Cue> cues() {
            return cues(cue(0.1, SoundEvents.CHAIN_PLACE, 1, 0.6), cue(0.4, SoundEvents.CHAIN_HIT, 1, 0.6), cue(BREAKS[0], SoundEvents.CHAIN_BREAK, 1, 0.7), cue(BREAKS[1], SoundEvents.CHAIN_BREAK, 1, 0.8), cue(BREAKS[2], SoundEvents.CHAIN_BREAK, 1, 0.9), cue(BREAKS[3], SoundEvents.CHAIN_BREAK, 1, 1), cue(BREAKS[4], SoundEvents.CHAIN_BREAK, 1, 1.1), cue(BREAKS[5], SoundEvents.CHAIN_BREAK, 1, 1.2),
                cue(LOCK, SoundEvents.ANVIL_LAND, 0.6, 1.4), cue(LOCK, SoundEvents.BEACON_ACTIVATE, 0.8, 1.6), cue(got, SoundEvents.GENERIC_EXPLODE, 0.5, 1.3));
        }
    }

    /** Somebody under the ground looks for it, and hands it to you. */
    static final class Grave extends Story {
        private static final float OUT_OF = 1.1f;
        private static final float AGAIN = 2.3f;
        private final Voxels stone = new Voxels();
        private final Voxels mound = new Voxels();
        private final Voxels hand = new Voxels();

        Grave(Look look) {
            super(look, 3.3, Leave.FALL);
            Voxels.Paint rock = (x, y, z) -> bright(noise(x * 0.2f + 9, y * 0.2f + 9, z + 9) > 0.66f ? 0xFF5E7A4A : 0xFF7C7E88, 0.75f + 0.3f * hash(x, y, z));
            stone.box(-12, 0, -2, 12, 20, 2, rock).ball(0, 20, 0, 12.4f, 10, 2.5f, rock).box(-1, 8, 3, 1, 25, 3, (x, y, z) -> 0xFF4A4C56).box(-6, 18, 3, 6, 20, 3, (x, y, z) -> 0xFF4A4C56).done();
            mound.ball(0, -3, 0, 21, 7, 12, (x, y, z) -> bright(noise(x * 0.3f + 9, 3, z * 0.3f + 9) > 0.5f ? 0xFF4A3A26 : 0xFF5E7A3A, 0.7f + 0.4f * hash(x, y, z))).done();
            Voxels.Paint skin = (x, y, z) -> bright(noise(x * 0.3f + 20, y * 0.3f + 20, z * 0.3f + 20) > 0.68f ? 0xFF3E6A3A : 0xFF6CA052, 0.8f + 0.3f * hash(x, y, z));
            hand.bar(0, -30, 0, 0, -8, 0, 4.4f, 4, (x, y, z) -> bright(0xFF2C8A8E, 0.7f + 0.4f * hash(x, y, z))).bar(0, -8, 0, 0, 0, 0, 3, 3, skin).box(-6, 0, -2, 5, 8, 1, skin);
            // Fingers around what it holds.
            for (int i = 0; i < 4; i++) hand.bar(-5.5f + i * 3.3f, 8, 0, -7 + i * 4.2f, 14, 1, 1.4f, 1.3f, skin).bar(-7 + i * 4.2f, 14, 1, -6 + i * 3.8f, 18, 5, 1.3f, 1, skin);
            hand.bar(5, 3, 0, 11, 8, 2, 1.7f, 1.4f, skin).bar(11, 8, 2, 11, 13, 5, 1.4f, 1, skin).done();
        }

        @Override
        void act(Stage stage, float t) {
            look(stage, t, 0.25f * sin(t * 0.5 - 0.5), 0.1f, mix(98, 106, smooth(t, OUT_OF, got)), 25, 0.03f * kick(t, OUT_OF, 6) + 0.035f * kick(t, AGAIN, 6) + 0.004f * smooth(t, 0.5f, OUT_OF) * (1 - smooth(t, OUT_OF, got)));
            sky(stage, t, 0xFFB8D0FF);
            stage.glow(stage.lightBehind, 44, 60, -70, 26, alpha(0xFFE8F0FF, 0.9f * shown));
            stage.glow(stage.lightBehind, 0, 10, -36, 60, alpha(look.light(), 0.3f * smooth(t, OUT_OF, got) * shown));
            floor(stage, 0xFF7E9A5A);
            float gone = 1 - slow(t, out, out + 0.5f);
            Move here = i -> colour = alpha(colour, shown);
            for (int i = -1; i <= 1; i++) {
                stage.place(i * 46, -1, -30 - 14 * Math.abs(i), -0.15f * i, 0.02f * i, 0.09f * i, i == 0 ? 1.15f : 0.8f);
                show(stage, stone, 0.1f, here);
            }
            stage.place(0, 0, 2, 0, 0, 0, gone);
            show(stage, mound, 0.1f, here);
            stage.still();
            bats(stage, t);
            // First it only finds air.
            float reach = quick(t, OUT_OF, OUT_OF + 0.25f) * (1 - smooth(t, 1.75f, 2.1f)) + quick(t, AGAIN, AGAIN + 0.35f) * (1 - slow(t, got + 1.2f, got + 2));
            float wave = t < AGAIN ? 0.25f * sin((t - OUT_OF) * 9) : t > got ? 0.3f * sin((t - got) * 10) : 0;
            float high = mix(-26, 7, reach);
            if (reach > 0) {
                stage.place(0, high, 2, 0.4f * wave, 0, wave, 1.1f);
                show(stage, hand, 0.12f, i -> {
                    if (high + y < -2) half = 0;
                    here.at(i);
                });
                stage.still();
            }
            if (t >= AGAIN && t < got) {
                float py = mix(-14, 33, reach);
                item(stage, t, 0, py, 8, 0.3f * sin(t * 5), 0, 0.7f, i -> {
                    if (py + 0.7f * (float) look.size() * y < 0) half = 0;
                    glow = 0.7f;
                });
                stage.glow(stage.light, 0, py, 14, 26, alpha(look.light(), 0.5f * smooth(t, AGAIN, got)));
            }
            for (float at : new float[] {OUT_OF, AGAIN}) rubble(stage, 0, 3, 4, t - at, 1.3f, 70, 30, 36, 1.2f, i -> bright(i % 3 == 0 ? 0xFF5E7A3A : 0xFF4A3A26, 0.7f + 0.5f * hash(i, 1, 320)), 0.1f, 321);
            shock(stage, t, AGAIN, 0.7f, 80, 10, look.light());
            // Mist over the ground.
            for (int i = 0; i < 9; i++) stage.glow(stage.lightBehind, (hash(i, 1, 322) - 0.5f) * 150 + 8 * sin(t * 0.7 + i), 2, -30 + 40 * hash(i, 2, 322), 26, alpha(0xFF8AA0A8, 0.16f * shown));
            prize(stage, t);
        }

        private void bats(Stage stage, float t) {
            for (int i = 0; i < 6; i++) {
                float way = (hash(i, 1, 323) + t * 0.22f) % 1;
                float px = (way - 0.5f) * 200 * (i % 2 == 0 ? 1 : -1);
                float py = 52 + 16 * hash(i, 2, 323) + 5 * sin(t * 3 + i);
                float flap = 4 * sin(t * 16 + i);
                for (int side = -1; side <= 1; side += 2) stage.triangle(stage.solid, px, py + 1, -50, px, py - 2, -50, px + side * 6, py + flap, -50, alpha(0xFF1A141E, shown), alpha(0xFF1A141E, shown), alpha(0xFF34283C, shown));
            }
        }

        @Override
        public List<Cue> cues() {
            return cues(cue(0.2, SoundEvents.ZOMBIE_AMBIENT, 0.8, 0.5), cue(0.7, SoundEvents.GRAVEL_BREAK, 0.8, 0.6), cue(OUT_OF, SoundEvents.GRAVEL_BREAK, 1, 0.8), cue(OUT_OF, SoundEvents.GENERIC_EXPLODE, 0.35, 1.2), cue(OUT_OF + 0.2, SoundEvents.ZOMBIE_HURT, 0.8, 0.7), cue(1.8, SoundEvents.GRAVEL_PLACE, 1, 0.6),
                cue(AGAIN, SoundEvents.GRAVEL_BREAK, 1, 0.6), cue(AGAIN, SoundEvents.GENERIC_EXPLODE, 0.5, 1), cue(AGAIN + 0.3, SoundEvents.ZOMBIE_AMBIENT, 1, 0.9), cue(got + 1.4, SoundEvents.GRAVEL_PLACE, 1, 0.8));
        }
    }

    /** Four blows make it out of a lump of glowing metal. */
    static final class Forge extends Story {
        private static final float[] HITS = {0.95f, 1.5f, 2.05f, 2.6f};
        private static final float COLD = 3;
        private final Voxels anvil = new Voxels();
        private final Voxels hammer = new Voxels();

        Forge(Look look) {
            super(look, 3.7, Leave.CUT);
            anvil.box(-12, 0, -8, 12, 3, 8, IRON).box(-6, 4, -5, 6, 8, 5, IRON).box(-14, 9, -7, 14, 14, 7, IRON).bar(14, 12, 0, 24, 13, 0, 3, 0.8f, IRON).done();
            hammer.bar(0, 0, 0, -34, 0, 0, 1.4f, 1.4f, (x, y, z) -> bright(0xFF7A5230, 0.8f + 0.3f * hash(x, y, z))).box(-40, -10, -5, -31, 9, 5, (x, y, z) -> Math.abs(y) > 7 ? bright(look.bottom(), 0.8f + 0.4f * hash(x, y, z)) : IRON.at(x, y, z)).done();
        }

        @Override
        void act(Stage stage, float t) {
            look(stage, t, 0.18f * sin(t * 0.5 + 0.4), 0.08f, mix(106, 98, smooth(t, 0, 2.6f)), 27, 0.028f * kicks(t, 9, HITS) + 0.02f * kick(t, got, 5));
            float heat = 1 - smooth(t, COLD, got - 0.1f);
            stage.glow(stage.lightBehind, 0, 20, -40, 80, alpha(0xFFFF5A1A, 0.4f * shown));
            floor(stage, look.ground());
            for (int side = -1; side <= 1; side += 2) fire(stage, side * 48, -2, -26, t, (int) (60 * shown), 11, 30, 0xFFFFD25A, 0xFFE0401A, 330 + side);
            float gone = 1 - slow(t, out, out + 0.5f);
            stage.place(0, -2, -2, 0.35f, 0, 0, gone);
            show(stage, anvil, 0.1f, i -> colour = alpha(colour, shown));
            stage.still();
            float dent = kicks(t, 12, HITS);
            if (t < got) item(stage, t, 0, mix(16 - item.y[0] * (float) look.size(), 30, smooth(t, COLD, got)), 2, 0.15f * sin(t * 2), 0, 1, i -> {
                // Every blow brings a part of it into its shape.
                float at = HITS[(int) (hash(i, 1, 331) * HITS.length)];
                float shape = pop(t, at, at + 0.2f);
                x = mix(x * 0.75f, x, shape);
                y = mix(y * 0.14f + item.y[0] + 2, y, shape) - dent;
                z = mix(z * 1.6f, z, shape);
                if (shape < 1) faces = Stage.ALL;
                colour = blend(colour, blend(0xFFFFE27A, 0xFFFF6A1A, clamp(hash(i, 2, 331) * 0.7f + 0.5f - dent)), heat);
                glow = Math.max(glow, heat);
            });
            float swing = -1.15f;
            for (float at : HITS) swing = Math.max(swing, -1.15f + 1.15f * slow(t, at - 0.22f, at) * (1 - smooth(t, at + 0.06f, at + 0.3f)));
            float away = 60 * smooth(t, HITS[3] + 0.3f, COLD + 0.1f) + 60 * (1 - smooth(t, 0.1f, 0.7f));
            if (away < 60) {
                stage.place(38 + away, 34 + 0.4f * away, 4, 0, 0, swing + 0.12f, 1);
                show(stage, hammer, 0.15f, i -> colour = alpha(colour, shown));
                stage.still();
            }
            for (int i = 0; i < HITS.length; i++) {
                burst(stage, 0, 20 + 4 * i, 6, t - HITS[i], 0.8f, 70 + 20 * i, 90, 50, 0.7f, 0xFFFFFFFF, i == 3 ? look.light() : 0xFFFF8A2A, 332 + i);
                shock(stage, t, HITS[i], 0.5f, 60, 7, 0xFFFF9A4A);
                stage.flash(alpha(0xFFFFC080, 0.18f * kick(t, HITS[i], 9)));
            }
            // Steam when it cools down.
            for (int i = 0; i < 40; i++) {
                float way = (t - COLD) * (0.8f + 0.7f * hash(i, 1, 337)) - 0.3f * hash(i, 2, 337);
                if (way > 0 && way < 1) stage.glow(stage.light, (hash(i, 3, 337) - 0.5f) * 40, 16 + 50 * way, 8, 5 + 9 * way, alpha(0xFFD8E4F0, 0.22f * (1 - way)));
            }
            prize(stage, t);
        }

        @Override
        public List<Cue> cues() {
            return cues(cue(0.1, SoundEvents.FIRE_AMBIENT, 1, 0.8), cue(0.5, SoundEvents.PLAYER_ATTACK_SWEEP, 0.6, 0.5), cue(HITS[0], SoundEvents.ANVIL_USE, 0.8, 0.8), cue(HITS[1], SoundEvents.ANVIL_USE, 0.8, 0.9), cue(HITS[2], SoundEvents.ANVIL_USE, 0.8, 1), cue(HITS[3], SoundEvents.ANVIL_LAND, 0.9, 1),
                cue(COLD, SoundEvents.LAVA_EXTINGUISH, 1, 0.8), cue(COLD + 0.3, SoundEvents.FIRE_EXTINGUISH, 0.6, 0.7), cue(got, SoundEvents.SMITHING_TABLE_USE, 1, 1.1));
        }
    }

    /** Three blows of a pickaxe, and the stone falls in two halves. */
    static final class Geode extends Story {
        private static final float[] HITS = {0.85f, 1.35f, 1.85f};
        private static final float SPLIT = 2.3f;
        private final Voxels[] halves = {new Voxels(), new Voxels()};
        private final Voxels pickaxe = VoidCoreScene.pickaxe();

        Geode(Look look) {
            super(look, 2.95, Leave.FALL);
            for (int x = -16; x <= 16; x++) for (int y = -15; y <= 15; y++) for (int z = -14; z <= 14; z++) {
                float far = (float) Math.sqrt(x * x + y * y * 1.1f + z * z * 1.25f) + 3 * noise(x * 0.25f + 40, y * 0.25f + 40, z * 0.25f + 40);
                // Every few steps a crystal grows into the hollow.
                float hollow = hash(Math.floorDiv(x, 3), Math.floorDiv(y, 3), Math.floorDiv(z, 3)) < 0.3f ? 9.5f : 13;
                if (far > 17 || far < hollow) continue;
                int inside = blend(look.paint(Math.floorDiv(x + y, 3)), 0xFFFFFFFF, 0.5f * hash(x, y, z));
                halves[x < 0 ? 0 : 1].put(x, y, z, far < 14.2f ? inside : bright(blend(look.ground(), 0xFF50505C, 0.6f), 0.5f + 0.35f * hash(x, y, z)));
            }
            for (Voxels half : halves) half.done();
        }

        @Override
        void act(Stage stage, float t) {
            float open = quick(t, SPLIT, SPLIT + 0.7f);
            look(stage, t, 0.2f * sin(t * 0.6 + 0.3), 0.1f, mix(94, 104, open), mix(20, 27, open), 0.02f * kicks(t, 9, HITS) + 0.04f * kick(t, SPLIT, 5));
            stage.glow(stage.lightBehind, 0, 20, -34, 60, alpha(look.light(), (0.15f + 0.35f * open) * shown));
            floor(stage, look.ground());
            motes(stage, stage.lightBehind, t, 40, 0.1f, 0.45f, alpha(look.light(), 0.6f * shown));
            float cracks = 0;
            for (float at : HITS) cracks += smooth(t, at, at + 0.08f) / 3;
            float deep = cracks;
            float gone = 1 - slow(t, out, out + 0.5f);
            for (int side = 0; side < 2; side++) {
                float to = side == 0 ? -1 : 1;
                stage.place(to * 25 * open, 15 * (1 - 0.12f * open), -4 - 6 * open, to * 1.05f * open, 0, -to * 0.12f * open, gone);
                show(stage, halves[side], 0.12f, i -> {
                    boolean crystal = (x * x + y * y * 1.1f + z * z * 1.25f) < 160 || faces != 0 && Math.abs(x) < 1 && open > 0;
                    if (crystal) glow = 0.5f + 0.35f * sin(t * 3 + x * 3 + y * 5 + z);
                    else if (deep > 0 && Math.abs(noise(x * 0.16f + 70, y * 0.16f + 70, z * 0.16f + 70) - 0.5f) < 0.045f * deep) {
                        colour = look.light();
                        glow = 1;
                    }
                    colour = alpha(colour, shown);
                });
            }
            stage.still();
            if (t > SPLIT && t < got) item(stage, t, 0, mix(15, 24, smooth(t, SPLIT, got)), 2, t * 2, 0, 0.45f + 0.35f * smooth(t, SPLIT, got), i -> glow = 0.9f);
            pickaxe(stage, t);
            for (int i = 0; i < HITS.length; i++) {
                rubble(stage, 11, 22, 8, t - HITS[i], 1, 26, 34, 26, 0.9f, k -> k % 3 == 0 ? look.light() : bright(look.ground(), 0.4f + 0.3f * hash(k, 1, 340)), 0.3f, 341 + i);
                burst(stage, 11, 22, 12, t - HITS[i], 0.5f, 24, 60, 30, 0.6f, 0xFFFFFFFF, look.light(), 344 + i);
            }
            rubble(stage, 0, 14, 0, t - SPLIT, 2.6f, 90, 50, 44, 1, i -> i % 2 == 0 ? look.paint(i) : bright(look.ground(), 0.4f + 0.3f * hash(i, 1, 347)), 0.5f, 348);
            stage.flash(alpha(look.light(), 0.4f * kick(t, SPLIT, 7)));
            shock(stage, t, SPLIT, 0.8f, 90, 12, look.light());
            prize(stage, t);
        }

        private void pickaxe(Stage stage, float t) {
            float swing = 0.75f;
            for (float at : HITS) swing = Math.min(swing, 0.75f - 1.2f * slow(t, at - 0.2f, at) * (1 - smooth(t, at + 0.05f, at + 0.27f)));
            float away = 70 * smooth(t, HITS[2] + 0.2f, SPLIT + 0.2f) + 70 * (1 - smooth(t, 0.1f, 0.6f));
            if (away >= 70) return;
            // It turns around the end of its handle.
            stage.place(39 + away, 10, 12, (float) Math.PI, 0, swing, 2.1f);
            show(stage, pickaxe, 0.3f, i -> {
                x += 6;
                y += 6;
                colour = alpha(colour, shown);
            });
            stage.still();
        }

        @Override
        public List<Cue> cues() {
            return cues(cue(HITS[0], SoundEvents.STONE_HIT, 1, 0.8), cue(HITS[1], SoundEvents.STONE_HIT, 1, 0.9), cue(HITS[1], SoundEvents.AMETHYST_BLOCK_HIT, 0.8, 0.8), cue(HITS[2], SoundEvents.STONE_BREAK, 1, 0.8), cue(HITS[2], SoundEvents.AMETHYST_BLOCK_HIT, 1, 1), cue(SPLIT, SoundEvents.AMETHYST_CLUSTER_BREAK, 1, 0.6), cue(SPLIT, SoundEvents.GENERIC_EXPLODE, 0.5, 1.2),
                cue(SPLIT + 0.2, SoundEvents.AMETHYST_BLOCK_CHIME, 1, 0.9), cue(SPLIT + 0.4, SoundEvents.AMETHYST_BLOCK_CHIME, 1, 1.3));
        }
    }
}
