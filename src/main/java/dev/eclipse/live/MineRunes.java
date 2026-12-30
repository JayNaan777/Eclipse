package dev.eclipse.live;

import net.minecraft.client.Minecraft;
import net.minecraft.client.particle.Particle;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

/** What the runes of pickaxes and drills do while you mine a block, and when it breaks. */
final class MineRunes {
    private static final int[] GEMS = {0xE8374A, 0x37D66B, 0x4AA8FF, 0xB05CFF, 0xFFC83A};

    /** What you looked at in the last tick. A drill can break a block at once, and then this is all there is of it. */
    private BlockPos aimed;
    private BlockState was;

    void tick(Minecraft mc, Runes.Rune rune, long ticks) {
        boolean mining = mc.options.keyAttack.isDown() && mc.screen == null;
        // The kind of block only, because redstone ore begins to glow when you hit it.
        if (rune != null && mining && aimed != null && !mc.level.getBlockState(aimed).is(was.getBlock())) broke(mc, rune, aimed, was);
        aimed = null;
        if (!(mc.hitResult instanceof BlockHitResult hit) || hit.getType() == HitResult.Type.MISS) return;
        BlockState state = mc.level.getBlockState(hit.getBlockPos());
        if (state.isAir()) return;
        aimed = hit.getBlockPos().immutable();
        was = state;
        if (rune != null && mining && mc.gameMode.isDestroying()) digs(mc, rune, hit.getLocation().add(Vec3.atLowerCornerOf(hit.getDirection().getUnitVec3i()).scale(0.08)), ticks);
    }

    /** A little in every tick, where you hit it. */
    private static void digs(Minecraft mc, Runes.Rune rune, Vec3 at, long ticks) {
        Vec3 near = at.add(spread(0.2), spread(0.2), spread(0.2));
        switch (rune) {
            case GEM_BURST -> Runes.dust(mc, near, GEMS[(int) (ticks % GEMS.length)], 0.7f);
            case MOLTEN -> {
                Runes.put(mc, ParticleTypes.SMALL_FLAME, near);
                if (ticks % 6 == 0) Runes.put(mc, ParticleTypes.LAVA, at);
            }
            case CRYSTAL -> {
                if (ticks % 2 == 0) Runes.dust(mc, near, 0xC79BFF, 0.8f);
            }
            case PRISM -> Runes.dust(mc, near, Runes.hue(ticks / 24.0), 0.9f);
            case METEOR -> {
                if (ticks % 3 == 0) Runes.put(mc, ParticleTypes.END_ROD, near);
            }
            case STORM -> Runes.put(mc, ParticleTypes.ELECTRIC_SPARK, near);
            case PERMAFROST -> Runes.put(mc, ParticleTypes.SNOWFLAKE, near);
            case RIFT -> Runes.put(mc, ParticleTypes.PORTAL, near);
            default -> { }
        }
    }

    private static void broke(Minecraft mc, Runes.Rune rune, BlockPos pos, BlockState was) {
        Vec3 middle = Vec3.atCenterOf(pos);
        switch (rune) {
            case GEM_BURST -> {
                for (int i = 0; i < 36; i++) Runes.dust(mc, middle.add(sphere(i, 36).scale(0.35 + 0.35 * (i % 3) / 2)), GEMS[i % GEMS.length], 1);
            }
            case MOLTEN -> {
                for (int i = 0; i < 24; i++) move(mc, ParticleTypes.FLAME, middle, sphere(i, 24).scale(0.09));
                for (int i = 0; i < 6; i++) Runes.put(mc, ParticleTypes.LAVA, middle);
            }
            case CRYSTAL -> {
                for (int i = 0; i < 24; i++) move(mc, new BlockParticleOption(ParticleTypes.BLOCK, Blocks.AMETHYST_CLUSTER.defaultBlockState()), middle, sphere(i, 24).scale(0.25));
                for (int i = 0; i < 16; i++) move(mc, ParticleTypes.END_ROD, middle, Aura.ring(i / 16.0, 0.1));
                mc.level.playLocalSound(middle.x, middle.y, middle.z, SoundEvents.AMETHYST_BLOCK_BREAK, SoundSource.PLAYERS, 0.5f, 1.2f, false);
            }
            case PRISM -> {
                for (int i = 0; i < 42; i++) Runes.dust(mc, middle.add(Aura.ring(i / 14.0, 0.75 - i * 0.008)).add(0, i / 42.0 - 0.5, 0), Runes.hue(i / 42.0), 1);
            }
            case METEOR -> {
                for (int i = 0; i < 14; i++) {
                    Vec3 at = middle.add(i * 0.14, i * 0.22, i * 0.05);
                    Runes.dust(mc, at, i < 3 ? 0xFFFFFF : i < 8 ? 0xFFE27A : 0xFF9A3A, 1.5f - i * 0.08f);
                }
                for (int i = 0; i < 12; i++) move(mc, ParticleTypes.FIREWORK, middle, sphere(i, 12).scale(0.09));
            }
            case STORM -> {
                Runes.bolt(mc, middle, 3, 0xBFE4FF);
                for (int i = 0; i < 20; i++) move(mc, ParticleTypes.ELECTRIC_SPARK, middle, sphere(i, 20).scale(0.6));
            }
            case PERMAFROST -> {
                for (int i = 0; i < 20; i++) move(mc, new BlockParticleOption(ParticleTypes.BLOCK, Blocks.BLUE_ICE.defaultBlockState()), middle, sphere(i, 20).scale(0.2));
                for (int i = 0; i < 24; i++) move(mc, ParticleTypes.SNOWFLAKE, middle, Aura.ring(i / 24.0, 0.12));
            }
            case RIFT -> {
                // These fly from where they are to where they are put, so they fall into the hole.
                for (int i = 0; i < 40; i++) move(mc, ParticleTypes.PORTAL, middle, sphere(i, 40).scale(1.4));
                for (int i = 0; i < 12; i++) Runes.dust(mc, middle.add(sphere(i, 12).scale(0.2)), 0x1A0630, 1.6f);
            }
            default -> { }
        }
    }

    /** Places all around, evenly. */
    private static Vec3 sphere(int point, int points) {
        double up = 1 - 2 * (point + 0.5) / points;
        return Aura.ring(point * 0.381966, Math.sqrt(1 - up * up)).add(0, up, 0);
    }

    private static Particle move(Minecraft mc, ParticleOptions particle, Vec3 at, Vec3 way) {
        return mc.particleEngine.createParticle(particle, at.x, at.y, at.z, way.x, way.y, way.z);
    }

    private static double spread(double most) {
        return Runes.spread(most);
    }
}
