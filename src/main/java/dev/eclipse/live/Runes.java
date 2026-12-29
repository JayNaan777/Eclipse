package dev.eclipse.live;

import java.util.ArrayList;
import java.util.EnumSet;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ThreadLocalRandom;
import net.minecraft.client.Minecraft;
import net.minecraft.client.particle.Particle;
import net.minecraft.client.particle.SingleQuadParticle;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.gizmos.Gizmos;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.animal.feline.CatSoundVariants;
import net.minecraft.world.entity.projectile.arrow.AbstractArrow;
import net.minecraft.world.phys.Vec3;

/** Every rune of DragSim and some of our own, on any item you hold or wear. Only you see them. */
final class Runes {
    enum Rune {
        SEARING("Grand Searing", "blaze_powder", "Spiraling flames surround you."),
        MEOW("Meow Music", "note_block", "Slaying an enemy releases colorful notes and a cat meow."),
        ICE("Ice Skating", "ice", "Leave sparkling ice trails beneath your feet."),
        RAINBOW("Rainbow Carpet", "magenta_carpet", "Leave a rainbow carpet bordered by white sparkles."),
        CROWNED("Crowned", "golden_helmet", "Stand still for 5 seconds to reveal a golden crown."),
        RAINY("Rainy Day", "water_bucket", "A storm cloud rains above your head."),
        HEARTS("Heartsplosion", "poppy", "Slain enemies burst into glowing hearts."),
        END("End", "ender_eye", "Arrows and strikes leave dark smoke and witch sparks."),
        EMBER("Embertrail", "magma_cream", "Apply to a sword to give its strike an ember trail."),
        GHOST("Ghostlight", "soul_lantern", "Apply to a bow to give its arrows a pale violet trail."),
        SNOW("Snowfall", "snowball", "Apply to boots to leave snowflake footprints.");

        /** What strikes and arrows leave behind. */
        private static final Set<Rune> TRAILS = EnumSet.of(END, EMBER, GHOST);

        final String label;
        /** The item that stands for it in the menu. */
        final String icon;
        final String about;

        Rune(String label, String icon, String about) {
            this.label = label;
            this.icon = icon;
            this.about = about;
        }

        static Rune named(String name) {
            for (Rune rune : values()) if (rune.label.equalsIgnoreCase(name)) return rune;
            return null;
        }
    }

    private static final class Flight {
        private final boolean mine;
        private Vec3 at;
        private boolean flew;
        private boolean landed;

        Flight(boolean mine, Vec3 at) {
            this.mine = mine;
            this.at = at;
        }
    }

    private record Print(Vec3 at, double way, long tick) {}

    private static final int[] RAINBOW = {0xFF4040, 0xFF9A30, 0xFFF040, 0x50E050, 0x40D0FF, 0x5070FF, 0xB050FF};
    private static final int[] EMBERS = {0xFF3A10, 0xFF6A18, 0xFFA030, 0xC01810};
    private static final int CROWN_AFTER = 100;
    /** Ticks one strike takes, and its points in each. */
    private static final int STRIKE = 3;
    private static final int POINTS = 12;
    /** A slash is wide in the middle and thin at its ends. */
    private static final double WIDE = 0.45;
    private static final int LAYERS = 4;
    private static final double ARC = Math.toRadians(140);
    private static final double REACH = 2.2;
    /** Further than this in one tick, you were teleported. */
    private static final double JUMP = 4;
    /** Closer to your eyes, a trail would only be in the way. */
    private static final double CLEAR = 1.5;
    private static final double NEAR = 16;
    private static final int MOST = 40;
    private static final double STEP = 0.8;
    private static final int PRINT_LASTS = 120;

    private final Swaps runes;
    private final Map<AbstractArrow, Flight> arrows = new HashMap<>();
    private final Set<Mob> alive = new HashSet<>();
    private final List<Print> prints = new ArrayList<>();
    private Object level;
    private long ticks;
    private Vec3 last;
    private int still;
    private boolean left;
    private boolean swinging;
    private int swung;
    private int strike = STRIKE;
    private Vec3 eye = Vec3.ZERO;
    private Vec3 way = Vec3.ZERO;
    private Vec3 right = Vec3.ZERO;

    Runes(Swaps runes) {
        this.runes = runes;
    }

    /** What is on everything you hold and wear. */
    private Set<Rune> active(LocalPlayer player) {
        Set<Rune> on = EnumSet.noneOf(Rune.class);
        if (runes.pairs().isEmpty()) return on;
        for (EquipmentSlot slot : EquipmentSlot.values()) {
            var stack = player.getItemBySlot(slot);
            Rune rune = stack.isEmpty() ? null : on(stack.getHoverName().getString(), runes.pairs());
            if (rune != null) on.add(rune);
        }
        return on;
    }

    /** The rune on an item, or null. */
    static Rune on(String item, Map<String, String> pairs) {
        String fits = pairs.isEmpty() ? null : Looks.fits(item, pairs.keySet());
        return fits == null ? null : Rune.named(pairs.get(fits));
    }

    void tick(Minecraft mc) {
        if (level != mc.level) {
            level = mc.level;
            arrows.clear();
            alive.clear();
            prints.clear();
            last = null;
        }
        if (mc.level == null || mc.player == null || mc.isPaused()) return;
        ticks++;
        prints.removeIf(print -> ticks - print.tick > PRINT_LASTS);
        Set<Rune> on = active(mc.player);
        Set<Rune> trails = EnumSet.copyOf(Rune.TRAILS);
        trails.retainAll(on);
        walk(mc, on);
        if (!mc.player.isInvisible()) wear(mc, on);
        strike(mc, trails);
        fly(mc, trails);
        slay(mc, on);
    }

    private void walk(Minecraft mc, Set<Rune> on) {
        Vec3 now = mc.player.position();
        Vec3 from = last;
        last = now;
        still = now.equals(from) ? still + 1 : 0;
        if (from == null || !mc.player.onGround()) return;
        Vec3 moved = now.subtract(from).multiply(1, 0, 1);
        if (moved.length() < 0.03 || moved.length() > JUMP) return;
        Vec3 side = side(moved);
        for (Vec3 at : along(from, now, 0.2)) {
            if (on.contains(Rune.ICE)) {
                for (double foot : new double[] {-0.15, 0.15}) dust(mc, at.add(side.scale(foot)).add(0, 0.05, 0), 0xA8E4FF, 0.7f);
                if (chance(5)) put(mc, ParticleTypes.END_ROD, at.add(side.scale(spread(0.3))).add(0, 0.1, 0));
            }
            if (on.contains(Rune.RAINBOW)) {
                for (int i = 0; i < RAINBOW.length; i++) dust(mc, at.add(side.scale((i - 3) * 0.14)).add(0, 0.05, 0), RAINBOW[i], 0.9f);
                for (double edge : new double[] {-0.58, 0.58}) dust(mc, at.add(side.scale(edge)).add(0, 0.08, 0), 0xFFFFFF, 0.6f);
            }
        }
        if (!on.contains(Rune.SNOW) || !prints.isEmpty() && prints.getLast().at.distanceTo(now) < STEP) return;
        left = !left;
        prints.add(new Print(now.add(side.scale(left ? -0.16 : 0.16)).add(0, 0.02, 0), Math.atan2(moved.z, moved.x), ticks));
        if (prints.size() > MOST) prints.removeFirst();
    }

    private void wear(Minecraft mc, Set<Rune> on) {
        Vec3 feet = mc.player.position();
        double height = mc.player.getBbHeight() * Aura.size();
        if (on.contains(Rune.SEARING)) {
            for (int i = 0; i < 4; i++) {
                double time = ticks + i / 4.0;
                put(mc, i % 2 == 0 ? ParticleTypes.FLAME : ParticleTypes.SMALL_FLAME, feet.add(Aura.ring(time / 20 + i % 2 / 2.0, 0.7 * Aura.size())).add(0, height * (0.1 + 0.7 * (time / 30 % 1)), 0));
            }
        }
        if (on.contains(Rune.RAINY)) {
            for (int i = 0; i < 3; i++) dust(mc, feet.add(spread(0.45), height + 0.9 + spread(0.08), spread(0.45)), i == 0 ? 0x8A8F9C : 0x5C616E, 2);
            put(mc, ParticleTypes.FALLING_WATER, feet.add(spread(0.4), height + 0.75, spread(0.4)));
        }
        if (on.contains(Rune.CROWNED) && still >= CROWN_AFTER && ticks % 3 == 0) {
            for (int i = 0; i < 16; i++) {
                Vec3 at = feet.add(Aura.ring(i / 16.0, 0.3 * Aura.size())).add(0, height + 0.15, 0);
                dust(mc, at, 0xFFC928, 0.45f);
                // Its points.
                if (i % 4 == 0) dust(mc, at.add(0, 0.14, 0), 0xFFF0A0, 0.5f);
            }
        }
    }

    private void strike(Minecraft mc, Set<Rune> trails) {
        boolean fresh = isFresh(swinging, swung, mc.player.swinging, mc.player.swingTime);
        swinging = mc.player.swinging;
        swung = mc.player.swingTime;
        // Mining swings your hand all the time.
        if (fresh && !trails.isEmpty() && (mc.gameMode == null || !mc.gameMode.isDestroying())) {
            strike = 0;
            eye = mc.player.getEyePosition().add(0, -0.3, 0);
            way = mc.player.getLookAngle();
            right = side(Vec3.directionFromRotation(0, mc.player.getYRot())).scale(right.dot(side(way)) > 0 ? -1 : 1);
        }
        if (strike >= STRIKE) return;
        for (int i = 0; i < POINTS; i++) {
            double part = (strike + (double) i / POINTS) / STRIKE;
            Vec3 out = arc(way, right, part);
            for (int layer = 0; layer < LAYERS; layer++) {
                Vec3 at = eye.add(out.scale(REACH)).add(0, WIDE * Math.sin(Math.PI * part) * (layer / (LAYERS - 1.0) - 0.5), 0);
                for (Rune rune : trails) trail(mc, rune, at);
            }
        }
        strike++;
    }

    /** Whether a new swing began since the last tick. The game counts up while one lasts. */
    static boolean isFresh(boolean before, int ticksBefore, boolean now, int ticksNow) {
        return now && (!before || ticksNow <= ticksBefore);
    }

    /** The way to a point of a slash, which goes from 0 to 1, from one side down to the other. */
    static Vec3 arc(Vec3 way, Vec3 right, double part) {
        double turn = (0.5 - part) * ARC;
        Vec3 up = way.cross(right);
        if (up.y < 0) up = up.scale(-1);
        return way.scale(Math.cos(turn)).add(right.scale(Math.sin(turn))).add(up.scale(0.5 * (0.5 - part)));
    }

    private void fly(Minecraft mc, Set<Rune> trails) {
        if (trails.isEmpty()) {
            arrows.clear();
            return;
        }
        arrows.entrySet().removeIf(entry -> {
            if (!entry.getKey().isRemoved()) return false;
            land(mc, trails, entry.getValue());
            return true;
        });
        Vec3 eyes = mc.player.getEyePosition();
        for (Entity entity : mc.level.entitiesForRendering()) {
            if (!(entity instanceof AbstractArrow arrow)) continue;
            Vec3 now = arrow.position();
            Flight flight = arrows.get(arrow);
            if (flight == null) {
                boolean fresh = arrow.tickCount <= 2;
                Entity owner = arrow.getOwner();
                // Without an owner, a new one that close is most likely yours.
                flight = new Flight(owner == mc.player || owner == null && fresh && now.closerThan(eyes, 6), fresh ? eyes : now);
                arrows.put(arrow, flight);
            }
            if (!flight.mine || flight.landed) continue;
            if (now.closerThan(flight.at, 0.1)) {
                land(mc, trails, flight);
                continue;
            }
            for (Vec3 at : along(flight.at, now, 0.3)) if (!at.closerThan(eyes, CLEAR)) for (Rune rune : trails) trail(mc, rune, at);
            flight.at = now;
            flight.flew = true;
        }
    }

    private static void land(Minecraft mc, Set<Rune> trails, Flight flight) {
        if (!flight.mine || !flight.flew || flight.landed) return;
        flight.landed = true;
        for (Rune rune : trails) for (int i = 0; i < 12; i++) trail(mc, rune, flight.at.add(spread(0.4), spread(0.4), spread(0.4)));
    }

    private static void trail(Minecraft mc, Rune rune, Vec3 at) {
        switch (rune) {
            case EMBER -> {
                dust(mc, at, EMBERS[ThreadLocalRandom.current().nextInt(EMBERS.length)], 1);
                if (chance(5)) put(mc, ParticleTypes.SMALL_FLAME, at);
                if (chance(40)) put(mc, ParticleTypes.LAVA, at);
            }
            case GHOST -> {
                // The sparks of a witch, in another colour.
                if (put(mc, ParticleTypes.WITCH, at) instanceof SingleQuadParticle spark) spark.setColor(0.8f, 0.7f, 1);
                if (chance(8)) put(mc, ParticleTypes.SOUL, at);
            }
            default -> put(mc, chance(4) ? ParticleTypes.WITCH : ParticleTypes.SMOKE, at);
        }
    }

    private void slay(Minecraft mc, Set<Rune> on) {
        if (!on.contains(Rune.MEOW) && !on.contains(Rune.HEARTS)) {
            alive.clear();
            return;
        }
        alive.removeIf(mob -> {
            if (mob.isDeadOrDying() && isMine(mc, mob)) burst(mc, on, mob);
            return mob.isDeadOrDying() || mob.isRemoved();
        });
        for (Entity entity : mc.level.entitiesForRendering()) if (entity instanceof Mob mob && mob.isAlive()) alive.add(mob);
    }

    // shortcut: when the server does not say who hit it, what dies near you counts as yours, as for the kill counter
    private static boolean isMine(Minecraft mc, Mob mob) {
        var hit = mob.getLastDamageSource();
        Entity by = hit == null ? null : hit.getEntity();
        return by == null ? mob.closerThan(mc.player, NEAR) : by == mc.player;
    }

    private static void burst(Minecraft mc, Set<Rune> on, Mob mob) {
        Vec3 middle = mob.position().add(0, mob.getBbHeight() * 0.6, 0);
        double wide = 0.3 + mob.getBbWidth() / 2;
        if (on.contains(Rune.HEARTS)) for (int i = 0; i < 14; i++) put(mc, ParticleTypes.HEART, middle.add(spread(wide), spread(0.6), spread(wide)));
        if (!on.contains(Rune.MEOW)) return;
        for (int i = 0; i < 12; i++) {
            Vec3 at = middle.add(spread(wide), spread(0.6), spread(wide));
            // A note takes its colour from its speed.
            mc.particleEngine.createParticle(ParticleTypes.NOTE, at.x, at.y, at.z, i / 12.0, 0, 0);
        }
        mc.level.playLocalSound(middle.x, middle.y, middle.z, SoundEvents.CAT_SOUNDS.get(CatSoundVariants.SoundSet.CLASSIC).adultSounds().ambientSound().value(), SoundSource.PLAYERS, 0.8f, (float) (1 + spread(0.15)), false);
    }

    /** The snowflakes on the ground. Lines, because no particle lies flat. */
    void draw(Minecraft mc) {
        if (prints.isEmpty() || mc.level != level) return;
        try (var drawing = mc.levelRenderer.collectPerFrameGizmos()) {
            for (Print print : prints) {
                int colour = Math.round(230 * Math.min(1, 2 * (1 - (ticks - print.tick) / (float) PRINT_LASTS))) << 24 | 0xE8F6FF;
                for (int arm = 0; arm < 6; arm++) {
                    double turn = print.way + arm * Math.PI / 3;
                    Vec3 fork = print.at.add(flat(turn, 0.09));
                    Gizmos.line(print.at, print.at.add(flat(turn, 0.16)), colour, 2);
                    for (int branch = -1; branch <= 1; branch += 2) Gizmos.line(fork, fork.add(flat(turn + branch * Math.PI / 4, 0.055)), colour, 2);
                }
            }
        }
    }

    private static Vec3 flat(double turn, double length) {
        return new Vec3(length * Math.cos(turn), 0, length * Math.sin(turn));
    }

    /** To the right of a way, level with the ground. */
    private static Vec3 side(Vec3 way) {
        return new Vec3(-way.z, 0, way.x).normalize();
    }

    /** Places on a line, without the first. Never more than MOST, however far it is. */
    static List<Vec3> along(Vec3 from, Vec3 to, double step) {
        int count = Mth.clamp(Mth.ceil(from.distanceTo(to) / step), 1, MOST);
        List<Vec3> places = new ArrayList<>();
        for (int i = 1; i <= count; i++) places.add(from.lerp(to, (double) i / count));
        return places;
    }

    private static void dust(Minecraft mc, Vec3 at, int colour, float size) {
        put(mc, new DustParticleOptions(colour, size), at);
    }

    private static Particle put(Minecraft mc, ParticleOptions particle, Vec3 at) {
        return mc.particleEngine.createParticle(particle, at.x, at.y, at.z, 0, 0, 0);
    }

    private static boolean chance(int in) {
        return ThreadLocalRandom.current().nextInt(in) == 0;
    }

    private static double spread(double most) {
        return ThreadLocalRandom.current().nextDouble(-most, most);
    }
}
