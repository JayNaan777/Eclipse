package dev.eclipse.live;

import com.mojang.blaze3d.vertex.PoseStack;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.item.ItemStackRenderState;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.AABB;
import org.joml.Matrix4f;
import org.joml.Quaternionf;
import org.joml.Vector3f;

/** Something small that hangs from your weapon on a chain, and swings when you move. */
final class Charm {
    static final String SIZE = Weapons.KEY + ".charm";
    static final Range SIZES = new Range(50, 300, 10);
    /** In the pixels of a weapon. */
    private static final float CHAIN = 2.6f;
    private static final float ITEM = 5.5f;
    private static final float MOST = 1.3f;
    private static final float STEP = 0.01f;
    private static final List<Shape.Quad> LINKS = new Shape().ring(Shape.Part.METAL, 0, -0.35, 0.18, 0.42, 0.08).bar(Shape.Part.METAL, 0, -0.7, 0, -1.3, 0.22, 0.22).ring(Shape.Part.METAL, 0, -1.6, 0.18, 0.42, 0.08).bar(Shape.Part.METAL, 0, -1.9, 0, -CHAIN, 0.22, 0.22).quads();

    /** One way it swings in: how far, in radians, and how fast. */
    static final class Swing {
        float at;
        private float speed;

        /** The push is how much its chain was moved, and the time is in seconds. */
        void move(float push, float time) {
            speed -= Math.clamp(push, -6, 6);
            for (float left = Math.min(time, 0.1f); left > 0; left -= STEP) {
                float step = Math.min(STEP, left);
                speed += (-90 * (float) Math.sin(at) - 3.5f * speed) * step;
                at += speed * step;
                if (Math.abs(at) > MOST) {
                    at = Math.copySign(MOST, at);
                    speed *= -0.3f;
                }
            }
        }
    }

    // Of the one in your own hand.
    private static final Swing SIDE = new Swing();
    private static final Swing AHEAD = new Swing();
    private static final Vector3f BEFORE = new Vector3f();
    private static float yaw;
    private static float pitch;
    private static long last;

    private Charm() {}

    /** Null when there is none. */
    static ItemStackRenderState picture(String text) {
        ItemStack stack = text.isEmpty() ? ItemStack.EMPTY : Looks.charm(text);
        if (stack.isEmpty()) return null;
        Minecraft mc = Minecraft.getInstance();
        ItemStackRenderState state = new ItemStackRenderState();
        mc.getItemModelResolver().updateForTopItem(state, stack, ItemDisplayContext.FIXED, mc.level, null, 0);
        return state;
    }

    private static void swing(Vector3f at) {
        var player = Minecraft.getInstance().player;
        long now = System.nanoTime();
        float time = (now - last) / 1e9f;
        last = now;
        float turned = player.getYRot() - yaw;
        float tilted = player.getXRot() - pitch;
        yaw += turned;
        pitch += tilted;
        // It was away, such as while you held something else.
        if (time > 0.5f) {
            turned = tilted = 0;
            BEFORE.set(at);
        }
        SIDE.move((at.x - BEFORE.x) * 14 + turned * 0.05f, time);
        AHEAD.move((at.z - BEFORE.z) * 14 + (at.y - BEFORE.y) * 8 + tilted * 0.05f, time);
        BEFORE.set(at);
    }

    /** Straight down from there, however the weapon is turned. In a menu, where you are drawn as a picture, down is up. */
    static void draw(ItemStackRenderState charm, Vector3f from, boolean mine, PoseStack pose, SubmitNodeCollector nodes, int light, int overlay, int outline) {
        Matrix4f weapon = pose.last().pose();
        Vector3f at = new Vector3f(from).mulPosition(weapon);
        float size = weapon.getScale(new Vector3f()).x * Settings.number(SIZE, 100) / 100;
        // Its front looks where the side of the weapon does.
        Vector3f side = weapon.transformDirection(new Vector3f(0, 0, 1));
        boolean picture = !mine && Minecraft.getInstance().screen != null;
        if (mine) swing(at);
        pose.pushPose();
        pose.setIdentity();
        pose.translate(at.x, at.y, at.z);
        if (picture) pose.mulPose(new Quaternionf().rotateX((float) Math.PI));
        if (mine) pose.mulPose(new Quaternionf().rotateZ(SIDE.at).rotateX(AHEAD.at).rotateY(SIDE.at * 0.6f));
        else pose.mulPose(new Quaternionf().rotateY((float) Math.atan2(side.x, picture ? -side.z : side.z)));
        pose.scale(size, size, size);
        nodes.submitCustomGeometry(pose, RenderTypes.entityCutout(Finish.NORMAL.texture()), (to, buffer) -> Weapons.put(LINKS, to, buffer, light, overlay, -1, -1));
        // What is thick seems larger. All of them hang from their top.
        AABB box = charm.getModelBoundingBox();
        float fit = ITEM / (float) Math.max(0.1, Math.max(box.getXsize(), box.getYsize()) + box.getZsize());
        pose.translate(0, -CHAIN, 0);
        pose.scale(fit, fit, fit);
        pose.translate(0, (float) -box.maxY, 0);
        pose.mulPose(new Quaternionf().rotateY((float) Math.PI));
        charm.submit(pose, nodes, light, overlay, outline);
        pose.popPose();
    }
}
