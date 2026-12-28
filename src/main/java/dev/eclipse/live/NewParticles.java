package dev.eclipse.live;

import com.google.common.collect.EvictingQueue;
import java.lang.invoke.MethodHandles;
import java.lang.invoke.VarHandle;
import java.util.ArrayList;
import java.util.Deque;
import java.util.Iterator;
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
    enum Kind {
        PORTAL(PortalParticle.class, PortalParticle.class, "Start"),
        // These only drift a little, the others know where they started.
        WITCH(SpellParticle.class, Particle.class, ""),
        ENCHANT(FlyTowardsPositionParticle.class, FlyTowardsPositionParticle.class, "Start");

        private final Class<?> made;
        private final VarHandle x;
        private final VarHandle y;
        private final VarHandle z;

        Kind(Class<?> made, Class<?> owner, String start) {
            this.made = made;
            x = field(owner, "x" + start, double.class);
            y = field(owner, "y" + start, double.class);
            z = field(owner, "z" + start, double.class);
        }
    }

    /** Where the server put it. */
    record Mote(Kind kind, Vec3 at) {}

    /** Asked for thousands of particles on every tick, where plain reflection is far too slow. */
    private static final VarHandle AGE = field(Particle.class, "age", int.class);

    private static VarHandle field(Class<?> owner, String name, Class<?> type) {
        try {
            return MethodHandles.privateLookupIn(owner, MethodHandles.lookup()).findVarHandle(owner, name, type);
        } catch (ReflectiveOperationException e) {
            throw new ExceptionInInitializerError(e);
        }
    }

    private NewParticles() {}

    /** Those that are at most this many ticks old. */
    static List<Mote> of(Minecraft mc, int age) {
        List<Mote> motes = new ArrayList<>();
        for (Object group : ((Map<?, ?>) ServerText.read(ParticleEngine.class, "particles", mc.particleEngine)).values()) {
            // The newest are at the end, and there can be thousands before them.
            for (Iterator<?> newest = ((Deque<?>) ServerText.read(EvictingQueue.class, "delegate", ((ParticleGroup<?>) group).getAll())).descendingIterator(); newest.hasNext();) {
                Object made = newest.next();
                Kind kind = made.getClass() == Kind.PORTAL.made ? Kind.PORTAL : made.getClass() == Kind.WITCH.made ? Kind.WITCH : made.getClass() == Kind.ENCHANT.made ? Kind.ENCHANT : null;
                if (kind == null) continue;
                if ((int) AGE.get((Particle) made) > age) break;
                motes.add(new Mote(kind, new Vec3((double) kind.x.get(made), (double) kind.y.get(made), (double) kind.z.get(made))));
            }
        }
        return motes;
    }
}
