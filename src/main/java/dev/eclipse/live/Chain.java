package dev.eclipse.live;

import com.mojang.blaze3d.vertex.PoseStack;
import dev.eclipse.live.Shape.Part;
import java.util.List;
import java.util.Map;
import java.util.function.BiConsumer;
import net.minecraft.client.Minecraft;
import org.joml.Matrix3f;
import org.joml.Matrix4f;
import org.joml.Vector3f;

/** What hangs from the handle of a flail or from one half of nunchucks, and swings. It is stiffer than the chain of a charm: a link bends only so far against the next. */
final class Chain {
    /** In the pixels of a weapon: the handle, up to where the chain begins, the links, and what hangs there, drawn downwards, with how far down its weight is and how far that stays from the handle. */
    record Make(List<Shape.Quad> handle, float top, int links, float link, List<Shape.Quad> load, float weight, float apart, double bend) {}

    private static final Map<Weapon, Make> ALL = Map.of(
        Weapon.FLAIL, new Make(Weapon.flail(new Shape()).quads(), 11, 5, 1.5f,
            Weapon.spikes(new Shape(), 0, -3.6).ball(Part.BODY, 0, -3.6, 2.4).rod(Part.METAL, 0, 0, 0, -1.6, 0.4, 0.9).quads(), 3.6f, 4.4f, 38),
        Weapon.NUNCHUCKS, new Make(Weapon.nunchuck(new Shape()).quads(), 5.6f, 4, 1.2f,
            new Shape().rod(Part.METAL, 0, 0, 0, -1.2, 1, 1).rod(Part.BODY, 0, -1.2, 0, -10.6, 0.8, 0.95).box(Part.GLOW, -1, -9.2, 1, -8.6, 1).quads(), 9, 4.2f, 48));
    private static final List<Shape.Quad> LINK = new Shape().ring(Part.METAL, 0, -0.65, 0.45, 0.85, 0.22).quads();

    private static final float STEP = 0.005f;
    private static final int TRIES = 20;
    /** In blocks and seconds, as they are in front of your eyes. */
    private static final float GRAVITY = 24;
    private static final float DRAG = 1.8f;
    /** How much a link drags on the next one. */
    private static final float RUB = 7;
    /** Before your eyes it hangs a little ahead and to the middle, where you see it. */
    private static final float ASIDE = 6;
    private static final float FASTEST = 25;
    /** What hangs there is heavier than a link, so it pulls the links along. */
    private static final float HEAVY = 0.25f;

    private final Make make;
    private final boolean first;
    /** Where each link begins, and last the weight. */
    final Vector3f[] at;
    private final Vector3f[] speed;
    private final Vector3f up = new Vector3f();
    private float size;
    private long last;
    private float yaw;
    private float pitch;

    /** The first is as you see it through your own eyes, where turning your head makes it swing a little. */
    Chain(Make make, boolean first) {
        this.make = make;
        this.first = first;
        at = new Vector3f[make.links + 2];
        speed = new Vector3f[at.length];
        for (int i = 0; i < at.length; i++) {
            at[i] = new Vector3f();
            speed[i] = new Vector3f();
        }
    }

    static Make of(Weapon weapon) {
        return ALL.get(weapon);
    }

    /** From one place to the next. */
    private float length(int i) {
        return size * (i < make.links ? make.link : make.weight);
    }

    /** Out to the side and not moving. It falls from there. */
    private void begin(Vector3f top) {
        at[0].set(top);
        for (int i = 1; i < at.length; i++) {
            at[i].set(at[i - 1]).add(-length(i - 1), 0, 0);
            speed[i].zero();
        }
    }

    /** The top of the handle is there now, and points up like this. Down is where things fall, the push is a change of speed, and the time is in seconds. */
    void move(Vector3f top, Vector3f up, float size, Vector3f down, Vector3f push, float time) {
        boolean begins = this.size == 0 || time > 0.5f || top.distance(at[0]) > 1.5f;
        this.size = size;
        if (begins) {
            begin(top);
            this.up.set(up);
            time = 1.5f;
        }
        for (int i = 1; i < at.length; i++) speed[i].add(push);
        float aside = first ? ASIDE : 0;
        // Towards you it would lie against you, out of sight, when you look up.
        down = first ? new Vector3f(down.x, down.y, Math.min(0, down.z)) : down;
        int steps = (int) Math.ceil(time / STEP);
        Vector3f from = new Vector3f(at[0]);
        Vector3f upFrom = new Vector3f(this.up);
        Vector3f[] was = new Vector3f[at.length];
        for (int step = 1; step <= steps; step++) {
            float dt = time / steps;
            // On the outer side it is stuck between the handle and you, so it has to go around the front.
            float ahead = Math.signum(top.x) * (at[at.length - 1].x - at[0].x) > 0 ? 4 * aside : aside;
            at[0].set(from).lerp(top, (float) step / steps);
            this.up.set(upFrom).lerp(up, (float) step / steps);
            if (this.up.lengthSquared() < 1e-4f) this.up.set(up);
            this.up.normalize();
            for (int i = 1; i < at.length; i++) {
                was[i] = new Vector3f(at[i]);
                speed[i].fma(GRAVITY * dt, down).add(-Math.signum(top.x) * aside * dt, 0, -ahead * dt).mul(1 - DRAG * dt);
                if (i > 1) speed[i].lerp(speed[i - 1], RUB * ease(i) * dt);
                at[i].fma(dt, speed[i]);
            }
            Vector3f handle = new Vector3f(this.up).mul(-size * make.link).add(at[0]);
            for (int i = 0; i < TRIES; i++) hold(handle);
            for (int i = 1; i < at.length; i++) {
                speed[i].set(at[i]).sub(was[i]).div(dt);
                float fast = speed[i].length();
                if (fast > FASTEST) speed[i].mul(FASTEST / fast);
            }
        }
    }

    private float ease(int i) {
        return i <= 0 ? 0 : i < at.length - 1 ? 1 : HEAVY;
    }

    /** As long as it is, and not bent too far. */
    private void hold(Vector3f handle) {
        for (int i = at.length - 2; i >= 0; i--) {
            keep(at[i], ease(i), at[i + 1], ease(i + 1), length(i), false);
            // Two links that are bent have their ends closer together.
            float one = i == 0 ? size * make.link : length(i - 1);
            float other = length(i);
            keep(i == 0 ? handle : at[i - 1], ease(i - 1), at[i + 1], ease(i + 1), (float) Math.sqrt(one * one + other * other + 2 * one * other * Math.cos(Math.toRadians(make.bend))), true);
        }
        // You are behind it.
        if (first) for (int i = 1; i < at.length; i++) at[i].z = Math.min(at[i].z, at[0].z + size);
        // Not through the handle or the hand.
        Vector3f weight = at[at.length - 1];
        float down = Math.clamp(new Vector3f(at[0]).sub(weight).dot(up), 0, 2 * size * make.top);
        keep(new Vector3f(up).mul(-down).add(at[0]), 0, weight, HEAVY, size * make.apart, true);
    }

    private static void keep(Vector3f one, float easeOne, Vector3f other, float easeOther, float far, boolean least) {
        Vector3f way = new Vector3f(other).sub(one);
        float now = way.length();
        if (least && now >= far || now < 1e-6f) return;
        way.mul((far - now) / now / (easeOne + easeOther));
        one.fma(-easeOne, way);
        other.fma(easeOther, way);
    }

    void draw(PoseStack pose, BiConsumer<List<Shape.Quad>, PoseStack> draws) {
        // The game has the hand turned as the world is. Seen from you it does not fly around when you turn your head.
        Matrix4f view = first ? new Matrix4f(Minecraft.getInstance().gameRenderer.getGameRenderState().levelRenderState.cameraRenderState.viewRotationMatrix) : new Matrix4f();
        Matrix4f weapon = new Matrix4f(view).mul(pose.last().pose());
        var player = Minecraft.getInstance().player;
        long now = System.nanoTime();
        float turned = player.getYRot() - yaw;
        float tilted = player.getXRot() - pitch;
        yaw += turned;
        pitch += tilted;
        Vector3f push = first ? new Vector3f(-0.05f * Math.clamp(turned, -60, 60), 0.03f * Math.clamp(tilted, -60, 60), 0) : new Vector3f();
        move(new Vector3f(0, make.top, 0).mulPosition(weapon), weapon.transformDirection(new Vector3f(0, 1, 0)).normalize(), weapon.getScale(new Vector3f()).x, view.transformDirection(new Vector3f(0, -1, 0)), push, (now - last) / 1e9f);
        last = now;
        view.invert();
        draws.accept(make.handle, pose);
        Vector3f from = new Vector3f(at[0]);
        Vector3f side = weapon.transformDirection(new Vector3f(0, 0, 1)).normalize();
        for (int i = 0; i + 1 < at.length; i++) {
            Vector3f back = new Vector3f(at[i]).sub(at[i + 1]).normalize();
            // As little turned around itself as it can be.
            side.fma(-side.dot(back), back);
            if (side.lengthSquared() < 1e-6f) side.set(back.y, back.z, back.x).cross(back);
            side.normalize();
            pose.pushPose();
            pose.setIdentity();
            pose.mulPose(new Matrix4f(view).translate(from).mul(new Matrix4f(new Matrix3f(new Vector3f(back).cross(side), back, side))).scale(size));
            // Every other link is on its edge.
            if (i < make.links && i % 2 == 0) pose.mulPose(new Matrix4f().rotateY((float) Math.PI / 2));
            draws.accept(i < make.links ? LINK : make.load, pose);
            pose.popPose();
            // Exactly as long as it is, whatever is left to hold.
            from.fma(-length(i), back);
        }
    }
}
