package dev.eclipse.live;

import java.lang.invoke.MethodHandles;
import java.lang.invoke.VarHandle;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import net.minecraft.client.Minecraft;
import net.minecraft.client.particle.FlyTowardsPositionParticle;
import net.minecraft.client.particle.Particle;
import net.minecraft.client.particle.ParticleEngine;
import net.minecraft.client.particle.ParticleGroup;
import net.minecraft.client.particle.PortalParticle;
import net.minecraft.client.particle.SpellParticle;
import net.minecraft.world.phys.Vec3;

/** The particles DragSim marks places with, read from those the game made. */
// shortcut: with the game's particle setting on Minimal there is nothing to read
final class NewParticles {
    enum Kind { PORTAL, WITCH, ENCHANT }

    /** Where the server put it. */
    record Mote(Kind kind, Vec3 at) {}

    /** Asked for thousands of particles on every tick, where plain reflection is far too slow. */
    private static final VarHandle AGE;

    static {
        try {
            AGE = MethodHandles.privateLookupIn(Particle.class, MethodHandles.lookup()).findVarHandle(Particle.class, "age", int.class);
        } catch (ReflectiveOperationException e) {
            throw new ExceptionInInitializerError(e);
        }
    }

    private NewParticles() {}

    /** Those that are at most this many ticks old. */
    static List<Mote> of(Minecraft mc, int age) {
        List<Mote> motes = new ArrayList<>();
        for (Object group : ((Map<?, ?>) ServerText.read(ParticleEngine.class, "particles", mc.particleEngine)).values()) {
            for (Object made : ((ParticleGroup<?>) group).getAll()) {
                Kind kind = made.getClass() == PortalParticle.class ? Kind.PORTAL : made.getClass() == SpellParticle.class ? Kind.WITCH : made.getClass() == FlyTowardsPositionParticle.class ? Kind.ENCHANT : null;
                if (kind == null || (int) AGE.get((Particle) made) > age) continue;
                // Witch particles only drift a little, the others know where they started.
                Class<?> type = kind == Kind.WITCH ? Particle.class : made.getClass();
                String start = kind == Kind.WITCH ? "" : "Start";
                motes.add(new Mote(kind, new Vec3((double) ServerText.read(type, "x" + start, made), (double) ServerText.read(type, "y" + start, made), (double) ServerText.read(type, "z" + start, made))));
            }
        }
        return motes;
    }
}
