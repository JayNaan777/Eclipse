package dev.eclipse.live;

import net.minecraft.client.Minecraft;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;

/** What the runes of chestplates and helmets draw around you while you stand. The measures are those of SkyBlock, in blocks from your feet. */
final class RuneShapes {
    /** To the right and up. The left side is the same. */
    private static final double[][] ANTLER = {{0.3, 1.89}, {0.45, 1.99}, {0.6, 2.16}, {0.75, 2.36}, {0.75, 2.64}, {1.05, 2.34}, {0.45, 2.21}, {0.38, 2.34}};
    private static final int[] PEAFOWL = {0x074957, 0x1A6571, 0x009489, 0x00A1B8};
    private static final int[] TURKEY = {0x762B18, 0xC9592E, 0xCF933E, 0xFBCD98};
    private static final int[] ORNAMENTS = {0x0000FF, 0xFFFFFF, 0xFF0000, 0x00FFFF, 0xFFFF00, 0x00FF00, 0xFF00FF};
    private static final int WHITE = 0xFFFFFF;

    private RuneShapes() {}

    /** One tick of a rune. Nothing for those that belong on something else. */
    static void show(Minecraft mc, Runes.Rune rune, Vec3 feet, float body, float head, long ticks, double size) {
        Vec3 ahead = Vec3.directionFromRotation(0, body);
        Vec3 right = Runes.side(ahead);
        switch (rune) {
            case ANTLERS -> {
                if (ticks % 2 != 0) return;
                Vec3 side = Runes.side(Vec3.directionFromRotation(0, head));
                for (double[] at : ANTLER) for (int way = -1; way <= 1; way += 2) Runes.dust(mc, feet.add(side.scale(way * at[0] * size)).add(0, at[1] * size, 0), 0x744D3E, 0.7f);
            }
            case SUN -> {
                Vec3 out = Aura.ring(ticks * 0.381, 1);
                Vec3 from = feet.add(out.scale(0.5)).add(0, 2.3 * size, 0);
                double up = Runes.spread(0.17);
                put(mc, ParticleTypes.FLAME, from);
                for (int i = 0; i < 7; i++) Runes.dust(mc, from.add(out.scale(i * 0.22)).add(Runes.spread(0.1), i * up, Runes.spread(0.1)), i < 4 ? 0xFFFF00 : 0xFF7A00, 0.9f);
            }
            case SMITTEN -> {
                Vec3 middle = feet.add(0, 2 * size + 1.4, 0);
                double[] at = heart(ticks % 20 / 19.0);
                for (int way = -1; way <= 1; way += 2) Runes.dust(mc, middle.add(right.scale(way * at[0])).add(0, at[1], 0), 0xFF0000, 1);
                if (ticks % 20 == 0) put(mc, ParticleTypes.HEART, middle);
            }
            case SPELLBOUND -> {
                for (int i = 0; i < 3; i++) put(mc, ParticleTypes.ENCHANT, feet.add(Aura.ring(i / 3.0 + ticks / 45.0, 0.45)).add(0, 2.12 * size, 0));
            }
            case BLOOMING -> put(mc, ParticleTypes.HAPPY_VILLAGER, feet.add(Aura.ring(ticks * 0.381, Math.abs(Runes.spread(1.5)))).add(0, 0.05, 0));
            case ENCHANT -> {
                for (int i = 0; i < 6; i++) put(mc, ParticleTypes.ENCHANT, feet.add(Runes.spread(0.5), 1.6 + Runes.spread(1.6), Runes.spread(0.5)));
            }
            case FREEZING -> {
                for (Vec3 out : opposite(ticks / 30.0, 0.6)) {
                    put(mc, new BlockParticleOption(ParticleTypes.BLOCK, Blocks.ICE.defaultBlockState()), feet.add(out).add(0, 0.5, 0));
                    push(mc, ParticleTypes.FIREWORK, feet.add(out).add(0, 0.5, 0), out.scale(0.07).add(0, 0.04, 0));
                }
                if (ticks % 2 == 0) put(mc, ParticleTypes.ITEM_SNOWBALL, feet.add(Runes.spread(0.4), 0.1, Runes.spread(0.4)));
            }
            case GARDENING -> {
                for (Vec3 out : opposite(ticks / 40.0, 0.8)) push(mc, ParticleTypes.TOTEM_OF_UNDYING, feet.add(out).add(0, 0.2, 0), new Vec3(0, 0.9, 0));
            }
            case LEAFING -> {
                for (Vec3 out : opposite(ticks / 40.0, 0.8)) for (int i = 0; i < 4; i++) put(mc, new BlockParticleOption(ParticleTypes.BLOCK, Blocks.PEONY.defaultBlockState()), feet.add(out).add(0, 0.2, 0));
                for (Vec3 out : opposite(-ticks / 40.0, 0.96)) push(mc, ParticleTypes.ENCHANTED_HIT, feet.add(out).add(0, 0.1, 0), new Vec3(0, 1, 0));
            }
            case HARMONY -> {
                if (ticks % 5 == 0) Runes.note(mc, feet.add(Aura.ring(ticks / 5 * 0.381, 0.65)).add(0, 1 + Runes.spread(0.6), 0), 0.6 + 0.3 * Math.sin(ticks / 20.0));
            }
            case ORNAMENTAL -> {
                push(mc, ParticleTypes.FIREWORK, feet.add(0, 2.6 * size, 0), Aura.ring(ticks * 0.381, 0.08).add(0, -0.12, 0));
                if (ticks % 8 == 0) put(mc, ParticleTypes.HEART, feet.add(0, 2.4 * size, 0));
                if (ticks % 4 != 0) return;
                long ball = ticks / 4;
                double high = ball % 5 / 4.0;
                Vec3 at = feet.add(Aura.ring(ball * 0.381, 0.75 - 0.4 * high)).add(0, (0.45 + 1.2 * high) * size, 0);
                int colour = ORNAMENTS[(int) (ball % ORNAMENTS.length)];
                Runes.dust(mc, at, colour, 0.9f);
                for (int way = -1; way <= 1; way += 2) for (Vec3 to : new Vec3[] {new Vec3(way, 0, 0), new Vec3(0, way, 0), new Vec3(0, 0, way)}) Runes.dust(mc, at.add(to.scale(0.09)), colour, 0.6f);
            }
            case PEAFOWL -> feathers(mc, feet.subtract(ahead.scale(0.34)), right, PEAFOWL, ticks, size);
            case TURKEY -> feathers(mc, feet.subtract(ahead.scale(0.34)), right, TURKEY, ticks, size);
            case FEAR -> {
                for (int i = 0; i < 4; i++) {
                    Vec3 at = feet.add(Aura.ring(Runes.spread(0.5), 1.5)).add(0, 0.2 + Runes.spread(0.25), 0);
                    put(mc, ParticleTypes.WITCH, at);
                    Runes.dust(mc, at.add(0, Runes.spread(0.2), 0), 0x101014, 1);
                }
            }
            case PUMPKINS -> {
                if (ticks % 2 != 0) return;
                for (int i = 0; i < 5; i++) {
                    double way = ticks / 20.0 + i * 0.37;
                    // It turns while it is in the air, and rests in between.
                    double air = Math.min(1, way % 1 * 1.6);
                    Vec3 at = feet.add(Aura.ring((Math.floor(way) + air) / 6 + i / 5.0, 1.75)).add(0, 0.2 + 0.45 * Math.sin(Math.PI * air), 0);
                    for (int side = 0; side < 4; side++) Runes.dust(mc, at.add(Aura.ring(side / 4.0, 0.1)), 0xFF7518, 0.9f);
                    Runes.dust(mc, at.add(0, 0.17, 0), 0x5E9A22, 0.5f);
                }
            }
            case SNOWRIDER -> {
                if (ticks % 3 != 0) return;
                for (int arm = 0; arm < 6; arm++) {
                    double part = arm / 6.0 + ticks / 240.0;
                    for (int i = 1; i <= 4; i++) Runes.dust(mc, feet.add(Aura.ring(part, i * 0.22)).add(0, 0.06, 0), WHITE, 0.6f);
                    for (int way = -1; way <= 1; way += 2) Runes.dust(mc, feet.add(Aura.ring(part + way * 0.045, 0.68)).add(0, 0.06, 0), 0xCFEFFF, 0.6f);
                }
            }
            case SUNNY -> {
                for (int i = 0; i < 4; i++) {
                    double part = (ticks / 80.0 + i / 4.0) % 1;
                    int green = (int) (0x39 + part * (0xA5 - 0x39));
                    Runes.dust(mc, feet.add(Aura.ring(part * 1.28 + i * 0.55, 0.97)).add(0, (0.12 + 1.9 * part) * size, 0), 0xF70018 | green << 8, 1);
                }
            }
            case PUMPKIN -> {
                if (ticks % 3 != 0) return;
                double turn = ticks / 90.0;
                for (int i = 0; i < 4; i++) {
                    double[] at = pumpkin((ticks / 3 + i * 5) % 20 / 20.0);
                    for (int rib = 0; rib < 6; rib++) Runes.dust(mc, feet.add(Aura.ring(rib / 6.0 + turn, at[0])).add(0, at[1] * size, 0), 0xFF7518, 1);
                }
                for (int i = 0; i < 4; i++) Runes.dust(mc, feet.add(Aura.ring(ticks * 0.047, i * 0.1)).add(0, (2.02 + i * 0.2) * size, 0), 0xAFD322, 0.9f);
            }
            default -> { }
        }
    }

    /** Half of a heart from its top to its tip: to the side and up, as high as 0.75 blocks. */
    static double[] heart(double part) {
        double turn = Math.PI * part;
        return new double[] {0.61 * Math.pow(Math.sin(turn), 3), (13 * Math.cos(turn) - 5 * Math.cos(2 * turn) - 2 * Math.cos(3 * turn) - Math.cos(4 * turn)) / 17 * 0.75};
    }

    /** A rib of the pumpkin from its bottom to its top: out from the middle and up. */
    static double[] pumpkin(double part) {
        double turn = Math.PI * (part - 0.5);
        return new double[] {1.57 * Math.pow(Math.cos(turn), 0.6), 0.83 + 0.52 * Math.signum(turn) * Math.pow(Math.abs(Math.sin(turn)), 0.6)};
    }

    /** A fan of three rows behind you. */
    private static void feathers(Minecraft mc, Vec3 behind, Vec3 right, int[] colours, long ticks, double size) {
        if (ticks % 3 != 0) return;
        Vec3 middle = behind.add(0, 0.62 * size, 0);
        Runes.dust(mc, middle, colours[0], 0.8f);
        for (int row = 1; row <= 3; row++) for (int i = 0; i < 11; i++) {
            double turn = Math.toRadians(-20 + 22 * i);
            Runes.dust(mc, middle.add(right.scale(row * 0.5 * size * Math.cos(turn))).add(0, row * 0.5 * size * Math.sin(turn), 0), colours[row], 0.8f);
        }
    }

    private static Vec3[] opposite(double part, double radius) {
        return new Vec3[] {Aura.ring(part, radius), Aura.ring(part + 0.5, radius)};
    }

    private static void put(Minecraft mc, ParticleOptions particle, Vec3 at) {
        Runes.put(mc, particle, at);
    }

    private static void push(Minecraft mc, ParticleOptions particle, Vec3 at, Vec3 way) {
        mc.particleEngine.createParticle(particle, at.x, at.y, at.z, way.x, way.y, way.z);
    }
}
