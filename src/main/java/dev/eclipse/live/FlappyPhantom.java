package dev.eclipse.live;

import java.util.ArrayList;
import java.util.List;
import java.util.Properties;
import java.util.Random;
import net.minecraft.resources.Identifier;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import org.lwjgl.glfw.GLFW;

/** Space or a click flaps, E uses what you collected. Towers of the End are in the way, and after enough of them a dragon. */
final class FlappyPhantom extends MiniGame {
    /** What a box can hold, and how many seconds it lasts. */
    enum Thing {
        LASER("Laser beam", Items.END_ROD, 1.3), FIREBALL("Fireball", Items.FIRE_CHARGE, 0), TOTEM("Totem", Items.TOTEM_OF_UNDYING, 0), STAR("Star", Items.NETHER_STAR, 4), CLOCK("Slow time", Items.CLOCK, 5), ROCKET("Rocket", Items.FIREWORK_ROCKET, 1.6);

        final String label;
        final Item item;
        final double lasts;

        Thing(String label, Item item, double lasts) {
            this.label = label;
            this.item = item;
            this.lasts = lasts;
        }
    }

    /** Blocks in two columns, 0 where there is none. */
    static final class Tower {
        double x;
        final int[][] blocks = new int[2][ROWS];
        /** The row of its end crystal, or -1. */
        int crystal = -1;
        /** Where the crystal goes off on its own, or nowhere. */
        double early = Double.NEGATIVE_INFINITY;
        boolean passed;
        /** The first row of the way through, and how many there are. */
        int gap;
        int open;
    }

    private static final class Shot {
        double x;
        double y;
        double right;
        double down;
        boolean mine;
    }

    static final class Dragon {
        double x = WIDE + 70;
        double y = 84;
        double health;
        double most;
        double age;
        double next = 2.5;
        /** Counts down while it aims, and then it comes. */
        double aims;
        boolean charges;
        double hurt;
    }

    static final int WIDE = 320;
    static final int HIGH = 180;
    static final int BLOCK = 12;
    static final int ROWS = 14;
    static final int GROUND = ROWS * BLOCK;
    static final int PHANTOM = 60;
    /** Towers from one dragon to the next. */
    static final int DRAGON = 35;
    private static final int THICK = 2 * BLOCK;
    private static final int BETWEEN = 112;
    private static final double GRAVITY = 430;
    private static final double FLAP = 145;
    private static final double BLAST = 31;
    private static final int STAGE = 10;
    private static final int CRYSTALS = 22;
    /** Away from the window for this long, and it waits for you. */
    private static final long AWAY = 400;
    private static final List<Identifier> TEXTURES = List.of(block("end_stone"), block("obsidian"), block("crying_obsidian"));
    private static final int[] DUST = {0xFFDDDFA5, 0xFF2A1F3D, 0xFF8A2BE2};

    private final Random random = new Random();
    final List<Tower> towers = new ArrayList<>();
    private final List<double[]> boxes = new ArrayList<>();
    private final List<Shot> shots = new ArrayList<>();
    /** Place, speed, seconds left and colour of each. */
    private final List<double[]> bits = new ArrayList<>();
    private final List<SoundEvent> sounds = new ArrayList<>();
    final double[] left = new double[Thing.values().length];
    Dragon dragon;
    Thing held;
    /** Until you know what was in the box. */
    private double rolls;
    boolean totem;
    /** After a totem nothing hurts for a moment. */
    private double safe;
    double y;
    double speed;
    int score;
    int built;
    private int beaten;
    private double nextBox;
    private double way;
    private int best;
    private boolean flying;
    private boolean dead;
    private long last;
    private long died;

    FlappyPhantom() {
        super("Flappy Phantom", Items.PHANTOM_MEMBRANE, 0x3A4AB0);
        width = WIDE;
        height = HIGH;
        start();
    }

    private static Identifier block(String name) {
        return Identifier.withDefaultNamespace("textures/block/" + name + ".png");
    }

    @Override
    void load(Properties saved) {
        best = (int) number(saved, "phantom.best", 0);
    }

    @Override
    void save(Properties saved) {
        saved.setProperty("phantom.best", Integer.toString(best));
    }

    void start() {
        y = 80;
        speed = 0;
        score = built = beaten = 0;
        dead = flying = totem = false;
        dragon = null;
        held = null;
        rolls = safe = way = 0;
        java.util.Arrays.fill(left, 0);
        towers.clear();
        boxes.clear();
        shots.clear();
        bits.clear();
        build(WIDE + 20);
    }

    /** End stone turns into obsidian, that into crying obsidian, and then come the crystals. */
    private void build(double x) {
        Tower tower = new Tower();
        tower.x = x;
        tower.open = built < 25 ? 5 : 4;
        tower.gap = 1 + random.nextInt(ROWS - tower.open - 1);
        int stage = Math.min(2, built / STAGE);
        double turned = built % STAGE / (double) STAGE;
        for (int[] column : tower.blocks) for (int row = 0; row < ROWS; row++) {
            if (row < tower.gap || row >= tower.gap + tower.open) column[row] = 1 + Math.min(2, stage + (random.nextDouble() < turned ? 1 : 0));
        }
        if (built >= CRYSTALS && random.nextInt(3) > 0) {
            // On the longer side, so the hole it makes is another way.
            int above = tower.gap;
            int below = ROWS - tower.gap - tower.open;
            tower.crystal = above > below ? above / 2 : ROWS - 1 - below / 2;
            tower.blocks[0][tower.crystal] = tower.blocks[1][tower.crystal] = 0;
            if (random.nextInt(5) > 1) tower.early = PHANTOM + 75 + random.nextInt(110);
        }
        towers.add(tower);
        if (built % 4 == 3) boxes.add(new double[] {x + THICK / 2.0 + BETWEEN / 2.0, Math.clamp((tower.gap + tower.open / 2.0) * BLOCK + random.nextInt(41) - 20, 24, GROUND - 24)});
        built++;
    }

    void flap() {
        // The key you still press when you hit something must not start the next round.
        if (dead && System.nanoTime() / 1_000_000 - died < 500) return;
        if (dead) start();
        flying = true;
        speed = -FLAP;
        sounds.add(SoundEvents.PHANTOM_FLAP);
    }

    void use() {
        if (held == null || dead || !flying) return;
        switch (held) {
            case FIREBALL -> shoot(PHANTOM + 12, y, 240, 0, true);
            case TOTEM -> totem = true;
            default -> left[held.ordinal()] = held.lasts;
        }
        sounds.add(held == Thing.LASER ? SoundEvents.BEACON_POWER_SELECT : held == Thing.FIREBALL ? SoundEvents.GHAST_SHOOT : held == Thing.ROCKET ? SoundEvents.FIREWORK_ROCKET_LAUNCH : SoundEvents.PLAYER_LEVELUP);
        held = null;
    }

    private boolean has(Thing thing) {
        return left[thing.ordinal()] > 0;
    }

    private void shoot(double x, double y, double right, double down, boolean mine) {
        Shot shot = new Shot();
        shot.x = x;
        shot.y = y;
        shot.right = right;
        shot.down = down;
        shot.mine = mine;
        shots.add(shot);
    }

    /** Moves on, and says whether that was the end. */
    boolean move(double seconds) {
        for (int i = 0; i < left.length; i++) left[i] = Math.max(0, left[i] - seconds);
        safe = Math.max(0, safe - seconds);
        if (has(Thing.CLOCK)) seconds *= 0.5;
        boolean flies = has(Thing.ROCKET);
        double pace = (72 + Math.min(45, built * 0.6)) * (flies ? 3 : 1) * seconds;
        way += pace;
        if (flies) {
            double to = towers.stream().filter(tower -> tower.x + THICK > PHANTOM).findFirst().map(tower -> (tower.gap + tower.open / 2.0) * BLOCK).orElse(dragon == null ? y : dragon.y);
            y += Math.clamp(to - y, -260 * seconds, 260 * seconds);
            speed = 0;
        } else {
            speed += GRAVITY * seconds;
            y = Math.max(5, y + speed * seconds);
        }
        bits.removeIf(bit -> (bit[4] -= 1 / 60.0) < 0);
        for (double[] bit : bits) {
            bit[0] += bit[2] * seconds;
            bit[1] += bit[3] * seconds;
            bit[3] += 160 * seconds;
        }
        boolean hit = towers(pace);
        boxes(pace, seconds);
        if (has(Thing.LASER)) laser(seconds);
        hit |= shots(seconds);
        if (dragon != null) hit |= dragon(seconds);
        else if (built % DRAGON == 0 && built > 0 && towers.isEmpty()) appear();
        if (y > GROUND - 5) {
            hit = true;
            y = GROUND - 5;
            if (survives()) speed = -FLAP;
        }
        if (!hit || survives()) return false;
        if (!totem) return true;
        totem = false;
        safe = 1.5;
        speed = -FLAP;
        sounds.add(SoundEvents.TOTEM_USE);
        return false;
    }

    private boolean survives() {
        return has(Thing.STAR) || has(Thing.ROCKET) || safe > 0;
    }

    private boolean towers(double pace) {
        boolean hit = false;
        for (Tower tower : towers) {
            tower.x -= pace;
            if (!tower.passed && tower.x + THICK < PHANTOM) {
                tower.passed = true;
                score++;
            }
            if (tower.crystal >= 0 && tower.x < tower.early) explode(tower.x + BLOCK, (tower.crystal + 0.5) * BLOCK, BLAST);
            for (int column = 0; column < 2; column++) for (int row = 0; row < ROWS; row++) {
                double x = tower.x + column * BLOCK;
                if (x > PHANTOM + 8 || x + BLOCK < PHANTOM - 8 || (row + 1) * BLOCK <= y - 4 || row * BLOCK >= y + 4) continue;
                if (tower.crystal == row) {
                    hit = true;
                    explode(tower.x + BLOCK, (row + 0.5) * BLOCK, BLAST);
                } else if (tower.blocks[column][row] != 0) {
                    hit = true;
                    if (survives() || totem) crumble(tower, column, row);
                }
            }
        }
        towers.removeIf(tower -> tower.x < -THICK);
        boolean waits = dragon != null || built % DRAGON == 0 && built > 0;
        if (!waits && (towers.isEmpty() || towers.getLast().x < WIDE + 20 - BETWEEN)) build(towers.isEmpty() ? WIDE + 20 : towers.getLast().x + BETWEEN);
        return hit;
    }

    private void crumble(Tower tower, int column, int row) {
        int was = tower.blocks[column][row];
        if (was == 0) return;
        tower.blocks[column][row] = 0;
        burst(tower.x + (column + 0.5) * BLOCK, (row + 0.5) * BLOCK, 4, DUST[was - 1]);
    }

    private void burst(double x, double y, int many, int colour) {
        for (int i = 0; i < many && bits.size() < 250; i++) bits.add(new double[] {x, y, random.nextGaussian() * 60, random.nextGaussian() * 60 - 30, 0.3 + random.nextDouble() * 0.6, colour});
    }

    /** Takes every block near it along, and the next crystal. */
    void explode(double x, double y, double wide) {
        sounds.add(SoundEvents.GENERIC_EXPLODE.value());
        burst(x, y, 26, 0xFFE07BFF);
        burst(x, y, 12, 0xFFFFE9A8);
        for (Tower tower : towers) {
            for (int column = 0; column < 2; column++) for (int row = 0; row < ROWS; row++) {
                if (Math.hypot(tower.x + (column + 0.5) * BLOCK - x, (row + 0.5) * BLOCK - y) < wide) crumble(tower, column, row);
            }
            if (tower.crystal >= 0 && Math.hypot(tower.x + BLOCK - x, (tower.crystal + 0.5) * BLOCK - y) < wide) {
                int row = tower.crystal;
                tower.crystal = -1;
                explode(tower.x + BLOCK, (row + 0.5) * BLOCK, BLAST);
            }
        }
    }

    private void boxes(double pace, double seconds) {
        for (double[] box : boxes) box[0] -= pace;
        boxes.removeIf(box -> box[0] < -12);
        if (held == null && rolls == 0 && boxes.removeIf(box -> Math.abs(box[0] - PHANTOM) < 17 && Math.abs(box[1] - y) < 15)) {
            rolls = 0.7;
            sounds.add(SoundEvents.EXPERIENCE_ORB_PICKUP);
        }
        if (rolls == 0) return;
        rolls = Math.max(0, rolls - seconds);
        if (rolls > 0) return;
        // Against a dragon you need something to fight with.
        held = dragon != null && random.nextInt(4) > 0 ? Thing.values()[random.nextInt(2)] : Thing.values()[random.nextInt(left.length)];
        sounds.add(SoundEvents.NOTE_BLOCK_BELL.value());
    }

    private void laser(double seconds) {
        for (Tower tower : towers) {
            if (tower.x + THICK < PHANTOM) continue;
            for (int column = 0; column < 2; column++) for (int row = 0; row < ROWS; row++) if (Math.abs((row + 0.5) * BLOCK - y) < 13) crumble(tower, column, row);
            if (tower.crystal >= 0 && Math.abs((tower.crystal + 0.5) * BLOCK - y) < 13) explode(tower.x + BLOCK, (tower.crystal + 0.5) * BLOCK, BLAST);
        }
        shots.removeIf(shot -> !shot.mine && shot.x > PHANTOM && Math.abs(shot.y - y) < 10);
        if (dragon != null && dragon.x > PHANTOM && Math.abs(dragon.y - y) < 26) hurt(9 * seconds);
    }

    private boolean shots(double seconds) {
        boolean hit = false;
        for (Shot shot : List.copyOf(shots)) {
            shot.x += shot.right * seconds;
            shot.y += shot.down * seconds;
            boolean gone = shot.x < -10 || shot.x > WIDE + 10 || shot.y < -10 || shot.y > GROUND;
            if (shot.mine) {
                boolean struck = dragon != null && Math.abs(shot.x - dragon.x) < 30 && Math.abs(shot.y - dragon.y) < 24;
                if (struck) hurt(7);
                for (Tower tower : towers) struck |= shot.x > tower.x && shot.x < tower.x + THICK && shot.y > 0 && shot.y < GROUND && (tower.crystal == (int) shot.y / BLOCK || tower.blocks[(int) ((shot.x - tower.x) / BLOCK)][(int) shot.y / BLOCK] != 0);
                if (struck) explode(shot.x, shot.y, BLAST);
                gone |= struck;
            } else if (Math.hypot(shot.x - PHANTOM, shot.y - y) < 10) {
                hit = gone = true;
                burst(shot.x, shot.y, 14, 0xFFC04BFF);
            }
            if (gone) shots.remove(shot);
        }
        return hit;
    }

    private void appear() {
        dragon = new Dragon();
        dragon.health = dragon.most = 24 + 10 * beaten;
        nextBox = 0.5;
        sounds.add(SoundEvents.ENDER_DRAGON_GROWL);
    }

    private void hurt(double damage) {
        dragon.health -= damage;
        dragon.hurt = 0.15;
    }

    private boolean dragon(double seconds) {
        Dragon beast = dragon;
        beast.age += seconds;
        beast.hurt = Math.max(0, beast.hurt - seconds);
        if (beast.health <= 0) {
            for (int i = 0; i < 5; i++) explode(beast.x + random.nextInt(60) - 30, beast.y + random.nextInt(40) - 20, BLAST);
            sounds.add(SoundEvents.ENDER_DRAGON_DEATH);
            dragon = null;
            shots.clear();
            score += 10;
            beaten++;
            build(WIDE + 60);
            return false;
        }
        nextBox -= seconds;
        if (nextBox < 0) {
            boxes.add(new double[] {WIDE + 12, 28 + random.nextInt(GROUND - 56)});
            nextBox = 2.2;
        }
        if (has(Thing.ROCKET) && Math.abs(beast.x - PHANTOM) < WIDE && !beast.charges) {
            // You ram it.
            left[Thing.ROCKET.ordinal()] = 0;
            safe = 1;
            hurt(8);
            explode(beast.x - 30, beast.y, BLAST);
        }
        if (beast.charges) {
            beast.x -= (beast.aims > 0 ? -12 : 340) * seconds;
            if (beast.aims > 0) beast.y += Math.clamp(y - beast.y, -90 * seconds, 90 * seconds);
            beast.aims = Math.max(0, beast.aims - seconds);
            if (beast.x < -80) {
                beast.x = WIDE + 80;
                beast.charges = false;
                beast.next = 1.6;
            }
        } else {
            beast.x += (WIDE - 62 - beast.x) * Math.min(1, 2 * seconds);
            double to = 84 + 50 * Math.sin(beast.age * 1.1);
            beast.y += Math.clamp(to - beast.y, -80 * seconds, 80 * seconds);
            beast.next -= seconds;
            if (beast.next < 0) {
                if (random.nextInt(3) == 0) {
                    beast.charges = true;
                    beast.aims = 1;
                    sounds.add(SoundEvents.ENDER_DRAGON_GROWL);
                } else {
                    double away = Math.hypot(beast.x - 34 - PHANTOM, y - beast.y);
                    double fast = 135 + 12 * beaten;
                    shoot(beast.x - 34, beast.y, (PHANTOM - beast.x + 34) / away * fast, (y - beast.y) / away * fast, false);
                    sounds.add(SoundEvents.ENDER_DRAGON_SHOOT);
                }
                beast.next = Math.max(0.8, 1.5 - 0.1 * beaten);
            }
        }
        return Math.abs(beast.x - PHANTOM) < 36 && Math.abs(beast.y - y) < 15;
    }

    @Override
    void key(int key) {
        if (key == GLFW.GLFW_KEY_SPACE || key == GLFW.GLFW_KEY_UP || key == GLFW.GLFW_KEY_W) flap();
        if (key == GLFW.GLFW_KEY_E) use();
    }

    @Override
    List<Score> scores() {
        return List.of(new Score("phantom.best", "Towers", "Farthest flight", Kind.COUNT, best));
    }

    @Override
    List<String> info() {
        return List.of("Best " + best, (dead || score == 0 ? "Last " : "Waits at ") + score);
    }

    @Override
    void draw(Pad pad, long now) {
        if (now - last > AWAY) flying = false;
        if (flying && !dead) {
            // In small steps, so nothing fast flies through something.
            double passed = Math.min(now - last, 50) / 1000.0;
            for (int steps = (int) Math.ceil(passed / 0.017), i = steps; i > 0 && !dead; i--) dead = move(passed / steps);
            if (dead) {
                died = now;
                best = Math.max(best, score);
                sounds.add(SoundEvents.PHANTOM_DEATH);
            }
        }
        last = now;
        for (SoundEvent sound : new java.util.LinkedHashSet<>(sounds)) pad.play(sound, sound == SoundEvents.ENDER_DRAGON_DEATH ? 0.2f : 0.35f, sound == SoundEvents.PHANTOM_FLAP ? 1.3f : 1);
        sounds.clear();
        pad.clip(0, 0, WIDE, HIGH);
        sky(pad);
        for (Tower tower : towers) tower(pad, tower, now);
        for (int i = -(int) (way % BLOCK); i < WIDE; i += BLOCK) pad.picture(TEXTURES.getFirst(), i, GROUND, BLOCK, BLOCK);
        pad.fill(0, GROUND, WIDE, HIGH - GROUND, 0x30100020);
        for (double[] box : boxes) box(pad, box, now);
        if (dragon != null) beast(pad, now);
        pad.above();
        for (Shot shot : shots) {
            pad.fill((int) shot.x - 5, (int) shot.y - 5, 10, 10, shot.mine ? 0x80FF8A20 : 0x80A020F0);
            pad.fill((int) shot.x - 3, (int) shot.y - 3, 6, 6, shot.mine ? 0xFFFFD060 : 0xFFE6A0FF);
        }
        if (has(Thing.LASER) && !dead) {
            int beam = (int) y;
            pad.fill(PHANTOM + 9, beam - 6, WIDE, 12, 0x50FF40C0);
            pad.fill(PHANTOM + 9, beam - 3 - (int) (now / 40 % 2), WIDE, 6 + 2 * (int) (now / 40 % 2), 0xC0FF7AE0);
            pad.fill(PHANTOM + 9, beam - 1, WIDE, 2, 0xFFFFFFFF);
        }
        if (has(Thing.STAR) || has(Thing.ROCKET)) for (int i = 1; i < 7; i++) pad.fill(PHANTOM - 14 - i * 6, (int) y - 3, 7, 6, (200 - i * 28) << 24 | java.awt.Color.HSBtoRGB((now / 400f + i * 0.13f) % 1, 0.7f, 1) & 0xFFFFFF);
        if (totem) pad.outline(PHANTOM - 16, (int) y - 11, 30, 22, 0xB0FFE27A);
        if (safe == 0 || now / 80 % 2 == 0) phantom(pad, (int) y, dead ? 0 : (int) Math.round(3 * Math.sin(now / 70.0)));
        for (double[] bit : bits) pad.fill((int) bit[0], (int) bit[1], 2, 2, (int) (255 * Math.clamp(bit[4] * 2, 0, 1)) << 24 | (int) (long) bit[5] & 0xFFFFFF);
        pad.unclip();
        pad.above();
        pad.big(String.valueOf(score), WIDE / 2, 6, 2, 0xFFFFFFFF);
        pad.spot(0, 0, WIDE, HIGH, this::flap);
        slot(pad, now);
        if (dragon != null) {
            pad.bar(WIDE / 2 - 60, 26, 120, dragon.health / dragon.most, 0xFFD060FF);
            pad.middle("Ender Dragon", WIDE / 2, 34, 0xFFE9C6FF);
        } else if (!dead && flying && built % DRAGON == 0) {
            pad.middle("Something is coming...", WIDE / 2, 34, 0xFFE9C6FF);
        }
        if (flying && !dead) return;
        pad.middle(dead ? "Best: " + best : "Space or click to flap, E uses what you collect", WIDE / 2, 60, 0xFFFFFFFF);
        if (dead) pad.middle("Space or click to fly again", WIDE / 2, 74, 0xFFB8BEDC);
    }

    /** What you have, in the corner. A click on it uses it too. */
    private void slot(Pad pad, long now) {
        pad.fill(6, 6, 24, 24, 0x90000000);
        pad.outline(6, 6, 24, 24, held == null ? 0x60FFFFFF : 0xFFFFD060);
        Thing shown = rolls > 0 ? Thing.values()[(int) (now / 70 % left.length)] : held;
        if (shown != null) pad.item(shown.item, 10, 10, 16);
        if (held != null) {
            pad.text("E: " + held.label, 34, 14, 0xFFFFFFFF);
            pad.spot(6, 6, 24, 24, this::use);
        }
        int at = 34;
        for (Thing thing : Thing.values()) if (has(thing)) {
            pad.bar(6, at, 24, left[thing.ordinal()] / thing.lasts, 0xFFFFD060);
            at += 7;
        }
    }

    private void sky(Pad pad) {
        int dark = dragon == null ? 0xFF0C0814 : 0xFF1A0620;
        pad.fade(0, 0, WIDE, GROUND, dark, dragon == null ? 0xFF2A1C3E : 0xFF4A1550);
        for (int i = 0; i < 60; i++) pad.fill((int) Mth.positiveModulo(Stage.hash(i, 1, 1) * WIDE - way * 0.05, WIDE), (int) (Stage.hash(i, 2, 1) * GROUND), 1, 1, i % 4 == 0 ? 0xFFE0D0FF : 0xFF6A5A88);
        // Islands far away.
        for (int i = 0; i < 4; i++) {
            int x = (int) Mth.positiveModulo(i * 110 - way * 0.2, 440) - 70;
            int y = 96 + i % 3 * 18;
            for (int step = 0; step < 5; step++) pad.fill(x + step * 6, y + step * 4, 70 - step * 12, 4, Stage.blend(0xFF6E6B52, 0xFF2A1C3E, 0.45f + step * 0.08f));
        }
    }

    private static void tower(Pad pad, Tower tower, long now) {
        int x = (int) tower.x;
        for (int column = 0; column < 2; column++) for (int row = 0; row < ROWS; row++) {
            int block = tower.blocks[column][row];
            if (block != 0) pad.picture(TEXTURES.get(block - 1), x + column * BLOCK, row * BLOCK, BLOCK, BLOCK);
        }
        if (tower.crystal < 0) return;
        int y = tower.crystal * BLOCK + BLOCK / 2;
        // It flickers before it goes off.
        boolean soon = tower.x < tower.early + 45;
        int glow = (int) (70 + 50 * Math.sin(now / (soon ? 30.0 : 200.0)));
        pad.fill(x - 2, y - 11, THICK + 4, 22, glow << 24 | (soon ? 0xFFFFFF : 0xE070FF));
        pad.item(Items.END_CRYSTAL, x + 2, y - 10, 20);
    }

    private static void box(Pad pad, double[] box, long now) {
        int x = (int) box[0];
        int y = (int) (box[1] + 2 * Math.sin(now / 250.0));
        int colour = java.awt.Color.HSBtoRGB(now / 1500f % 1, 0.65f, 1);
        pad.fill(x - 8, y - 8, 16, 16, 0xB0000000 | colour & 0xFFFFFF);
        pad.outline(x - 8, y - 8, 16, 16, 0xFFFFFFFF);
        pad.middle("?", x + 1, y - 4, 0xFFFFFFFF);
    }

    /** From the side, looking at you. Its neck and tail sway behind each other. */
    private void beast(Pad pad, long now) {
        int x = (int) dragon.x;
        int y = (int) dragon.y;
        int skin = dragon.hurt > 0 ? 0xFF9A3050 : 0xFF1E1926;
        int edge = dragon.hurt > 0 ? 0xFFD05070 : 0xFF4C445C;
        if (dragon.charges && dragon.aims > 0 && now / 90 % 2 == 0) pad.fill(0, y - 1, x - 30, 2, 0x90FF4060);
        double flap = Math.sin(now / 190.0);
        for (int i = 9; i >= 0; i--) {
            int bend = (int) (Math.sin(now / 260.0 - i * 0.5) * (2 + i * 0.7));
            int size = Math.max(4, 11 - i);
            pad.fill(x + 18 + i * 7, y - size / 2 + bend, 7, size, skin);
            pad.fill(x + 20 + i * 7, y - size / 2 + bend - 2, 3, 2, edge);
        }
        // Wings out of strips, longest in the middle.
        for (int i = 0; i < 22; i++) {
            int far = (int) ((i < 8 ? 10 + i * 4 : 42 - (i - 8) * 1.8) * flap);
            pad.fill(x - 14 + i * 2, far > 0 ? y - 8 - far : y - 8, 2, Math.abs(far), i % 7 == 0 ? edge : 0xFF352A48);
        }
        pad.fill(x - 18, y - 10, 38, 19, skin);
        pad.fill(x - 18, y - 10, 38, 2, edge);
        for (int i = 0; i < 4; i++) pad.fill(x - 14 + i * 9, y - 13, 4, 3, edge);
        pad.fill(x - 10, y + 9, 5, 7, skin);
        pad.fill(x + 9, y + 9, 5, 7, skin);
        int nod = (int) (2 * Math.sin(now / 260.0));
        pad.fill(x - 28, y - 7 + nod / 2, 12, 10, skin);
        pad.fill(x - 42, y - 10 + nod, 16, 13, skin);
        pad.fill(x - 50, y - 4 + nod, 9, 7, skin);
        pad.fill(x - 42, y - 10 + nod, 16, 2, edge);
        pad.fill(x - 32, y - 14 + nod, 3, 4, edge);
        pad.fill(x - 39, y - 6 + nod, 4, 3, 0xFFE079FF);
    }

    private static void phantom(Pad pad, int y, int wing) {
        pad.fill(PHANTOM - 14, y - 1 - wing, 9, 3, 0xFF43548E);
        pad.fill(PHANTOM - 7, y - 2, 13, 5, 0xFF5268B0);
        pad.fill(PHANTOM - 4, y - 4 + wing, 8, 3, 0xFF7288D0);
        pad.fill(PHANTOM - 2, y - 6 + 2 * wing, 5, 3, 0xFF8CA0E4);
        pad.fill(PHANTOM + 5, y - 2, 5, 4, 0xFF6078C4);
        pad.fill(PHANTOM + 7, y - 1, 2, 1, 0xFF7CFF6A);
    }
}
