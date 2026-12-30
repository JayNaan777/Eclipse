package dev.eclipse.live;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ThreadLocalRandom;
import java.util.function.IntFunction;
import net.minecraft.client.Minecraft;
import net.minecraft.client.particle.Particle;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ItemParticleOption;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.util.ARGB;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;

/** The longer animations of our own kill runes, where something you killed stood. */
final class KillEffects {
    enum Effect {
        BLACK_HOLE(26), TORNADO(28), FIREWORK(12), DISSOLVE(22), THUNDER(12), FROZEN(12), COINS(14), SOULS(24);

        /** In ticks. */
        final int lasts;

        Effect(int lasts) {
            this.lasts = lasts;
        }
    }

    private static final class Show {
        final Effect effect;
        final Vec3 feet;
        final double height;
        /** From the middle to a side. */
        final double wide;
        /** The colour of a firework, from 0 to 1. */
        final double hue = ThreadLocalRandom.current().nextDouble();
        int age;

        Show(Effect effect, Vec3 feet, double height, double wide) {
            this.effect = effect;
            this.feet = feet;
            // A dragon would need thousands of particles.
            this.height = Math.clamp(height, 0.6, 5);
            this.wide = Math.clamp(wide, 0.3, 2.5);
        }
    }

    /** At once. You can kill a whole crowd with one hit. */
    static final int MOST = 8;

    private final List<Show> shows = new ArrayList<>();

    void start(Effect effect, Vec3 feet, double height, double wide) {
        if (shows.size() < MOST) shows.add(new Show(effect, feet, height, wide));
    }

    int running() {
        return shows.size();
    }

    void clear() {
        shows.clear();
    }

    void tick(Minecraft mc) {
        shows.removeIf(show -> {
            frame(mc, show, show.age);
            return ++show.age > show.effect.lasts;
        });
    }

    private static void frame(Minecraft mc, Show show, int age) {
        Vec3 middle = show.feet.add(0, show.height / 2, 0);
        double size = Math.max(show.wide, show.height / 2);
        switch (show.effect) {
            case BLACK_HOLE -> {
                if (age < 20) {
                    double far = 0.25 + size * 1.7 * (1 - age / 20.0);
                    for (int i = 0; i < 18; i++) dust(mc, middle.add(Aura.ring(age / 14.0 + i / 18.0 + (i % 3) * 0.03, far)).add(0, Runes.spread(0.08) + far * 0.25 * Math.sin(i + age / 3.0), 0), i % 3 == 0 ? 0xFF9A40 : i % 3 == 1 ? 0xB04DFF : 0x5A1FC0, 1, 5);
                    for (int i = 0; i < 4; i++) dust(mc, middle.add(Runes.spread(0.1), Runes.spread(0.1), Runes.spread(0.1)), 0x07020F, 2.5f, 4);
                    return;
                }
                if (age > 20) return;
                sphere(mc, middle, 40, 0.28, i -> i % 3 == 0 ? ParticleTypes.END_ROD : new DustParticleOptions(i % 3 == 1 ? 0xB04DFF : 0xFFC080, 1), 12);
            }
            case TORNADO -> {
                double top = show.height * 1.5 * Math.min(1, age / 8.0);
                for (int i = 0; i < 22; i++) {
                    double up = top * i / 22;
                    Vec3 at = show.feet.add(Aura.ring(age / 9.0 + up * 0.7 + i % 2 / 2.0, 0.15 + up * 0.45)).add(0, up, 0);
                    dust(mc, at, i % 4 == 0 ? 0xFFFFFF : i % 4 == 1 ? 0x9FB4C8 : 0xD3DEE8, 1.1f, 6);
                }
                if (age % 3 == 0) move(mc, new BlockParticleOption(ParticleTypes.BLOCK, Blocks.DIRT.defaultBlockState()), show.feet.add(Aura.ring(age / 9.0, 0.7)), new Vec3(0, 0.3, 0), 14);
            }
            case FIREWORK -> {
                Vec3 up = show.feet.add(0, show.height * 0.6 + age * 0.2, 0);
                if (age < 8) for (int i = 0; i < 4; i++) move(mc, ParticleTypes.FIREWORK, up.add(0, -i * 0.05, 0), new Vec3(Runes.spread(0.03), -0.08, Runes.spread(0.03)), 8);
                if (age != 8) return;
                sphere(mc, up, 90, 0.3, i -> i % 5 == 0 ? ParticleTypes.FIREWORK : new DustParticleOptions(Runes.hue(show.hue + (i % 2 == 0 ? 0 : 0.12)), 1.3f), 18);
            }
            case DISSOLVE -> {
                // A line that goes up around it, and what is below falls apart into the air.
                double line = show.height * age / show.effect.lasts;
                for (int i = 0; i < 20; i++) dust(mc, show.feet.add(edge(i / 20.0, show.wide + 0.1)).add(0, line, 0), 0x6FF5FF, 0.7f, 3);
                for (int i = 0; i < 9; i++) move(mc, new DustParticleOptions(i % 3 == 0 ? 0xFFFFFF : i % 3 == 1 ? 0x37C8E8 : 0x2A6BFF, 0.9f), show.feet.add(Runes.spread(show.wide), line * ThreadLocalRandom.current().nextDouble(), Runes.spread(show.wide)), new Vec3(Runes.spread(0.02), 0.08 + age * 0.004, Runes.spread(0.02)), 14);
            }
            case THUNDER -> {
                if (age % 4 == 0 && age < 9) Runes.bolt(mc, show.feet, 7, age == 4 ? 0xFFFFFF : 0x9FD0FF);
                if (age == 0) sphere(mc, show.feet.add(0, 0.2, 0), 24, 0.35, i -> ParticleTypes.ELECTRIC_SPARK, 10);
                double far = 0.4 + age * 0.3;
                for (int i = 0; i < 26; i++) dust(mc, show.feet.add(Aura.ring(i / 26.0, far)).add(0, 0.12, 0), i % 2 == 0 ? 0xE8F6FF : 0x58A8FF, 1.1f, 4);
            }
            case FROZEN -> {
                if (age < 10) {
                    for (int i = 0; i < 22; i++) dust(mc, show.feet.add(edge(ThreadLocalRandom.current().nextDouble(), show.wide + 0.15)).add(0, show.height * ThreadLocalRandom.current().nextDouble() * Math.min(1, age / 6.0), 0), i % 3 == 0 ? 0xFFFFFF : 0x9CDCFF, 1.4f, 12 - age);
                    return;
                }
                if (age > 10) return;
                sphere(mc, middle, 60, 0.22, i -> i % 3 == 0 ? ParticleTypes.SNOWFLAKE : new BlockParticleOption(ParticleTypes.BLOCK, Blocks.PACKED_ICE.defaultBlockState()), 20);
            }
            case COINS -> {
                for (int i = 0; i < 3; i++) {
                    move(mc, new ItemParticleOption(ParticleTypes.ITEM, i == 0 ? Items.GOLD_BLOCK : Items.GOLD_NUGGET), middle, new Vec3(Runes.spread(0.14), 0.34 + Runes.spread(0.08), Runes.spread(0.14)), 26);
                    dust(mc, middle.add(Runes.spread(0.3), Runes.spread(0.4) + 0.3, Runes.spread(0.3)), 0xFFD640, 0.8f, 8);
                }
            }
            case SOULS -> {
                double up = show.height * 1.4 * age / show.effect.lasts;
                for (int i = 0; i < 6; i++) {
                    Vec3 at = show.feet.add(Aura.ring(age / 12.0 + i % 2 / 2.0 + i * 0.012, (show.wide + 0.25) * (1 - 0.6 * age / show.effect.lasts))).add(0, up + i * 0.03, 0);
                    move(mc, ParticleTypes.SOUL_FIRE_FLAME, at, new Vec3(0, 0.01, 0), 12);
                }
                if (age % 3 == 0) move(mc, ParticleTypes.SOUL, middle.add(Runes.spread(show.wide), 0, Runes.spread(show.wide)), new Vec3(0, 0.09, 0), 18);
            }
        }
    }

    /** A place on the sides of a square, from 0 to 1 around it. */
    static Vec3 edge(double part, double half) {
        double along = part * 4 % 1 * 2 * half - half;
        return switch ((int) (part * 4) % 4) {
            case 0 -> new Vec3(along, 0, -half);
            case 1 -> new Vec3(half, 0, along);
            case 2 -> new Vec3(-along, 0, half);
            default -> new Vec3(-half, 0, -along);
        };
    }

    /** The way to a point on a ball, evenly spread. */
    static Vec3 ball(int point, int of) {
        double up = 1 - 2 * (point + 0.5) / of;
        return Aura.ring(point * 0.381966, Math.sqrt(1 - up * up)).add(0, up, 0);
    }

    private static void sphere(Minecraft mc, Vec3 middle, int count, double speed, IntFunction<ParticleOptions> particle, int lasts) {
        for (int i = 0; i < count; i++) {
            Vec3 way = ball(i, count);
            move(mc, particle.apply(i), middle.add(way.scale(0.2)), way.scale(speed), lasts);
        }
    }

    private static void dust(Minecraft mc, Vec3 at, int colour, float size, int lasts) {
        move(mc, new DustParticleOptions(colour, size), at, Vec3.ZERO, lasts);
    }

    private static void move(Minecraft mc, ParticleOptions particle, Vec3 at, Vec3 speed, int lasts) {
        Particle made = Runes.put(mc, particle, at);
        // None with few particles in the video settings, or when you hide that one.
        if (made == null) return;
        if (particle instanceof DustParticleOptions dust) Runes.pure(made, ARGB.colorFromFloat(1, dust.getColor().x(), dust.getColor().y(), dust.getColor().z()));
        made.setParticleSpeed(speed.x, speed.y, speed.z);
        made.setLifetime(lasts + ThreadLocalRandom.current().nextInt(4));
    }
}
