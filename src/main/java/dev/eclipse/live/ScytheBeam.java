package dev.eclipse.live;

import dev.eclipse.Eclipse;
import java.lang.reflect.Field;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.stream.Stream;
import net.minecraft.client.Minecraft;
import net.minecraft.client.particle.Particle;
import net.minecraft.client.particle.ParticleEngine;
import net.minecraft.client.particle.ParticleGroup;
import net.minecraft.client.particle.PlayerCloudParticle;
import net.minecraft.client.particle.SnowflakeParticle;
import net.minecraft.gizmos.GizmoStyle;
import net.minecraft.gizmos.Gizmos;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;

/** The trail of a Frozen or Glacial Scythe as one line. Its clouds and snowflakes are taken away, those of others stay. */
final class ScytheBeam {
    static final String KEY = "scythe_beam";
    static final Range SIZES = new Range(1, 100, 1);
    static final Range PARTS = new Range(0, 255, 1);
    static final List<String> COLOURS = Stream.concat(Shade.NAMES.stream(), Stream.of("Own")).toList();

    /** Where someone with a scythe looked. */
    record Look(int player, Vec3 eye, Vec3 way, long at) {
        double along(Vec3 spot) {
            return (spot.x - eye.x) * way.x + (spot.y - eye.y) * way.y + (spot.z - eye.z) * way.z;
        }

        /** How far a place is from what the scythe can reach, or far too much. */
        double off(Vec3 spot) {
            double along = along(spot);
            return along < -1 || along > REACH ? Double.MAX_VALUE : Math.sqrt(Math.max(0, spot.distanceToSqr(eye) - along * along));
        }
    }

    static final class Beam {
        final Look look;
        double far;
        /** When it was last shot or got longer. */
        long at;
        /** When something of its trail last came, which can go on for long after the shot. */
        private long seen;

        private Beam(Look look) {
            this.look = look;
        }
    }

    private static final double REACH = 60;
    private static final double WIDE = 2;
    /** Closer to the player it is not clear yet which way it goes. */
    private static final double CLOSE = 3;
    /** A trail that is this close again is a new shot. */
    private static final double NEW = 6;
    /** The trail comes after the server has heard of the click. */
    private static final long REMEMBER = 2000;
    private static final long STAY = 100;
    private static final long FADE = 150;
    /** About three degrees. */
    private static final double SAME = 0.9987;

    // Reflection, because mixin accessors could not be updated live. Looked up once, because there are hundreds of particles.
    private static final Field AGE = field("age");
    private static final Field X = field("x");
    private static final Field Y = field("y");
    private static final Field Z = field("z");

    private final List<Look> looks = new ArrayList<>();
    final List<Beam> beams = new ArrayList<>();

    private static Field field(String name) {
        try {
            Field field = Particle.class.getDeclaredField(name);
            field.setAccessible(true);
            return field;
        } catch (NoSuchFieldException e) {
            throw new IllegalStateException(e);
        }
    }

    static boolean isScythe(ItemStack held) {
        String name = Text.clean(held.getHoverName().getString());
        return name.contains("frozen scythe") || name.contains("glacial scythe");
    }

    void tick(Minecraft mc) {
        long now = System.nanoTime() / 1_000_000;
        looks.removeIf(look -> now - look.at > REMEMBER);
        beams.removeIf(beam -> now - beam.seen > STAY + FADE);
        if (mc.level == null || !Eclipse.CONFIG.on(KEY, true)) {
            looks.clear();
            return;
        }
        for (var player : mc.level.players()) {
            if (!isScythe(player.getMainHandItem())) continue;
            Look look = new Look(player.getId(), player.getEyePosition(), player.getLookAngle(), now);
            // Standing still, one is enough.
            looks.removeIf(old -> old.player == look.player && old.eye.equals(look.eye) && old.way.equals(look.way));
            looks.add(look);
        }
        if (looks.isEmpty()) return;
        for (Object group : ((Map<?, ?>) ServerText.read(ParticleEngine.class, "particles", mc.particleEngine)).values()) {
            ((ParticleGroup<?>) group).getAll().removeIf(made -> (made instanceof SnowflakeParticle || made instanceof PlayerCloudParticle) && isTrail(made, now));
        }
    }

    private boolean isTrail(Object made, long now) {
        try {
            return AGE.getInt(made) <= 1 && take(new Vec3(X.getDouble(made), Y.getDouble(made), Z.getDouble(made)), now);
        } catch (IllegalAccessException e) {
            throw new IllegalStateException(e);
        }
    }

    void add(Look look) {
        looks.add(look);
    }

    /** Whether something at that place is part of a trail. Its beam then reaches there. */
    boolean take(Vec3 spot, long now) {
        Look best = null;
        double least = WIDE;
        for (Look look : looks) {
            double off = look.off(spot);
            // The newest of those that fit equally well.
            if (off > least) continue;
            least = off;
            best = look;
        }
        if (best == null) return false;
        Look look = best;
        double along = look.along(spot);
        Beam beam = beams.stream().filter(each -> each.look.player == look.player && each.look.way.dot(look.way) > SAME && each.look.eye.distanceToSqr(look.eye) < 1).findFirst().orElse(null);
        if (beam == null) {
            if (along < CLOSE) return true;
            beam = new Beam(look);
            beams.add(beam);
        }
        beam.seen = now;
        // Snow that comes later along the way must not keep the line on the screen.
        if (along < NEW || along > beam.far) beam.at = now;
        beam.far = Math.max(beam.far, along);
        return true;
    }

    void draw(Minecraft mc) {
        if (beams.isEmpty()) return;
        long now = System.nanoTime() / 1_000_000;
        double width = Settings.number("scythe_beam.width", 5) / 200;
        double height = Settings.number("scythe_beam.height", 5) / 200;
        String name = Eclipse.CONFIG.get("scythe_beam.colour", "Blue");
        int colour = name.equals("Own") ? part("red") << 16 | part("green") << 8 | part("blue") : Shade.named(name).from;
        try (var drawing = mc.levelRenderer.collectPerFrameGizmos()) {
            for (Beam beam : beams) {
                int alpha = (int) (255 * Math.clamp(1 - (now - beam.at - STAY) / (double) FADE, 0, 1));
                if (alpha < 8) continue;
                Vec3 way = beam.look.way;
                // Straight up and down there is no side, so any will do.
                Vec3 side = Math.abs(way.y) > 0.999 ? new Vec3(1, 0, 0) : way.cross(new Vec3(0, 1, 0)).normalize();
                Vec3 up = side.cross(way).normalize();
                // From the hand, because from the eye you would only see its end.
                Vec3 from = beam.look.eye.add(way.scale(1.6)).add(side.scale(0.5)).add(up.scale(-0.4));
                bar(from, beam.look.eye.add(way.scale(beam.far)), side.scale(width), up.scale(height), GizmoStyle.fill(alpha << 24 | colour));
            }
        }
    }

    private static int part(String name) {
        return Math.clamp((int) Settings.number("scythe_beam." + name, 255), 0, 255);
    }

    private static void bar(Vec3 from, Vec3 to, Vec3 side, Vec3 up, GizmoStyle style) {
        Vec3[] corners = {side.add(up), side.subtract(up), side.add(up).scale(-1), up.subtract(side)};
        for (int i = 0; i < 4; i++) {
            Vec3 a = corners[i];
            Vec3 b = corners[(i + 1) % 4];
            Gizmos.rect(from.add(a), from.add(b), to.add(b), to.add(a), style);
        }
        Gizmos.rect(from.add(corners[3]), from.add(corners[2]), from.add(corners[1]), from.add(corners[0]), style);
        Gizmos.rect(to.add(corners[0]), to.add(corners[1]), to.add(corners[2]), to.add(corners[3]), style);
    }
}
