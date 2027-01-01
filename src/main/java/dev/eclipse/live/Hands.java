package dev.eclipse.live;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import dev.eclipse.Eclipse;
import java.util.List;
import java.util.function.Consumer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.ItemInHandRenderer;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.item.ItemStackRenderState;
import net.minecraft.client.renderer.special.SpecialModelRenderer;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.player.PlayerModelPart;
import net.minecraft.world.entity.player.PlayerModelType;
import net.minecraft.world.item.BowItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import org.joml.Matrix4f;
import org.joml.Matrix4fc;
import org.joml.Quaternionf;
import org.joml.Vector3f;
import org.joml.Vector3fc;

/** Your own arms hold what you hold, punch, and move as you walk, run, jump and land. Stays off next to the Punchy mod, which does the same. */
final class Hands {
    static final String KEY = "hands";
    static final Range MOTION = new Range(0, 300, 10);

    /** The game draws an empty hand in its own way, and asks nobody. So for the time of drawing there is something in it. Made late, because while the game starts there are no items. */
    private static ItemStack fist;
    /** How long your fists stay up after a punch. */
    private static final long READY = 2500;
    private static final float THICK = 0.7f;

    /** An arm from a hand to where its shoulder is, all seen from the camera. */
    private record Arm(boolean left, Vector3f hand, Vector3f shoulder) {}

    private final Minecraft mc;
    /** Where the hands are drawn from in this frame. */
    private final Matrix4f base = new Matrix4f();
    private long before;
    private float step;
    private float walks;
    private float runs;
    private float flies;
    private float lands;
    private float falls;
    private float helps;
    private boolean ground = true;
    private float punch;
    private boolean leftPunch;
    private long punched = -READY;

    Hands(Minecraft mc) {
        this.mc = mc;
    }

    static boolean on() {
        return Eclipse.CONFIG.on(KEY, false) && !Weapons.punchy();
    }

    private static boolean option(String name) {
        return Eclipse.CONFIG.get(KEY + "." + name, "On").equals("On");
    }

    /** Moves both hands, before they are drawn. */
    void hands(PoseStack pose) {
        if (on()) {
            long now = System.nanoTime() / 1_000_000;
            sway(pose, now, Math.min(100, now - before) / 1000f);
            before = now;
            fist();
        }
        base.set(pose.last().pose());
    }

    /** As far as something gets in this time on its way to another value. */
    private static float near(float from, float to, float seconds, float speed) {
        return Mth.lerp(1 - (float) Math.exp(-seconds * speed), from, to);
    }

    private void sway(PoseStack pose, long now, float seconds) {
        LocalPlayer player = mc.player;
        float up = (float) player.getDeltaMovement().y;
        float speed = (float) player.getDeltaMovement().horizontalDistance();
        boolean busy = player.swinging || player.isUsingItem() || Inspect.time() >= 0;
        walks = near(walks, player.onGround() ? Math.min(1, speed * 5) : 0, seconds, 9);
        runs = near(runs, player.isSprinting() && !busy ? 1 : 0, seconds, 9);
        flies = near(flies, player.onGround() || player.getAbilities().flying ? 0 : Math.clamp(-up, -0.5f, 0.8f), seconds, 8);
        if (player.onGround() && !ground) lands = Math.min(1, falls * 1.4f);
        ground = player.onGround();
        falls = ground ? 0 : Math.max(0, -up);
        lands = near(lands, 0, seconds, 7);
        step += seconds * (7 + 5 * runs) * walks;
        float much = Settings.number(KEY + ".motion", 100) / 100;
        if (much == 0) return;
        float side = player.getMainArm() == HumanoidArm.LEFT ? -1 : 1;
        float swing = Mth.sin(step);
        pose.translate(much * (0.014f * swing * walks + 0.05f * swing * runs - side * 0.05f * runs), much * (0.004f * Mth.sin(now % 100_000 / 600f) - 0.012f * Math.abs(Mth.cos(step)) * walks - 0.05f * runs + 0.14f * flies - 0.13f * lands), much * 0.04f * runs);
        // Around the hand with the item.
        pose.translate(side * 0.56f, -0.52f, -0.72f);
        pose.mulPose(Axis.YP.rotationDegrees(much * side * 14 * runs));
        pose.mulPose(Axis.XP.rotationDegrees(much * (-9 * runs + 10 * flies - 8 * lands + 1.5f * swing * walks)));
        pose.mulPose(Axis.ZP.rotationDegrees(much * (side * 6 * runs + 2 * swing * walks)));
        pose.translate(side * -0.56f, 0.52f, 0.72f);
    }

    private void fist() {
        ItemInHandRenderer hands = mc.gameRenderer.itemInHandRenderer;
        if (!option("fists") || mc.player.isInvisible() || !((ItemStack) ServerText.read(ItemInHandRenderer.class, "mainHandItem", hands)).isEmpty()) return;
        if (fist == null) fist = new ItemStack(Items.STICK);
        ServerText.write(ItemInHandRenderer.class, "mainHandItem", hands, fist);
        // Gone again before the game looks at it, which it does in the next tick.
        mc.schedule(() -> {
            if (ServerText.read(ItemInHandRenderer.class, "mainHandItem", hands) == fist) ServerText.write(ItemInHandRenderer.class, "mainHandItem", hands, ItemStack.EMPTY);
        });
    }

    static boolean isFist(ItemStack stack) {
        return stack == fist;
    }

    /** One after the other with both hands. */
    void punches(float progress, long now) {
        if (progress > 0 && (punch == 0 || progress < punch)) leftPunch = !leftPunch;
        if (progress > 0) punched = now;
        punch = progress;
    }

    /** Puts the arms to what is about to be drawn. */
    void held(ItemStack stack, Weapons.Arm weapon, boolean left, ItemStackRenderState item, Matrix4fc pose) {
        if (!on() || mc.player.isInvisible()) return;
        if (isFist(stack)) {
            item.clear();
            fists(left, item, pose);
            return;
        }
        if (!option("arms")) return;
        int side = left ? -1 : 1;
        boolean main = left == (mc.player.getMainArm() == HumanoidArm.LEFT);
        Vector3f hand = (weapon != null ? Weapons.hold(weapon.weapon(), left, weapon.weapon().isGun() ? -1 : 0, weapon.weapon().isGun() ? -2.4 : 0) : stack.getItem() instanceof BowItem ? new Vector3f(side * 0.07f, 0.24f, -0.08f) : grip(item, side)).mulPosition(pose);
        if (main && Motion.tossed != 0) hand.sub(base.transformDirection(new Vector3f(0, Motion.tossed, 0)));
        List<Vector3f> second = List.of();
        if (main && mc.player.getOffhandItem().isEmpty() && option("both")) {
            Vector3f other = other(weapon, left);
            boolean frees = Inspect.time() >= 0 || weapon != null && !weapon.weapon().isGun() && mc.player.swinging;
            helps = near(helps, other == null || frees ? 0 : 1, mc.getDeltaTracker().getRealtimeDeltaTicks() / 20, 12);
            if (other != null && helps > 0.02f) second = List.of(new Vector3f(side * -0.5f, -1.5f, -0.5f).mulPosition(base).lerp(other.mulPosition(pose), helps));
        }
        add(item, new Arm(left, hand, shoulder(side)));
        for (Vector3f at : second) add(item, new Arm(!left, at, shoulder(-side)));
    }

    private Vector3f shoulder(int side) {
        return new Vector3f(side * 0.95f, -1.6f, 0.15f).mulPosition(base);
    }

    /** Where you hold something that is no weapon of ours and no bow: flat things at their lower corner, others from below. */
    private static Vector3f grip(ItemStackRenderState item, int side) {
        if (!item.usesBlockLight()) return new Vector3f(side * 0.07f, -0.06f, 0.15f);
        Vector3f least = new Vector3f(Float.MAX_VALUE);
        Vector3f most = new Vector3f(-Float.MAX_VALUE);
        item.visitExtents(corner -> {
            least.min(corner);
            most.max(corner);
        });
        return least.x > most.x ? new Vector3f() : new Vector3f((least.x + most.x) / 2, least.y - 0.02f, (least.z + most.z) / 2);
    }

    /** Where the other hand takes it, or null when one is enough. */
    private static Vector3f other(Weapons.Arm weapon, boolean left) {
        return weapon != null && weapon.weapon().support() instanceof Vector3f at ? Weapons.hold(weapon.weapon(), left, at.x, at.y) : null;
    }

    private void fists(boolean left, ItemStackRenderState item, Matrix4fc pose) {
        long now = System.nanoTime() / 1_000_000;
        int side = left ? -1 : 1;
        // Out fast and back slowly.
        float out = punch == 0 ? 0 : Mth.sin(Mth.sqrt(punch) * Mth.PI);
        float ready = Math.clamp((READY - (now - punched)) / 400f, 0, 1);
        add(item, fist(left, side, leftPunch ? 0 : out, ready, pose));
        if (ready > 0 && mc.player.getOffhandItem().isEmpty()) add(item, fist(!left, -side, leftPunch ? out : 0, ready, pose));
    }

    private Arm fist(boolean left, int side, float out, float ready, Matrix4fc pose) {
        // How far the game has lowered the hand to change what is in it.
        float low = base.invert(new Matrix4f()).mul(pose).m31() + 0.52f;
        Vector3f rest = new Vector3f(side * 0.5f, -0.56f, -0.72f);
        rest.lerp(new Vector3f(side * 0.34f, -0.4f, -0.74f), ready).lerp(new Vector3f(side * 0.06f, -0.17f, -1.3f), out);
        return new Arm(left, rest.add(0, Math.min(0, low) - (ready < 1 && left != (mc.player.getMainArm() == HumanoidArm.LEFT) ? 0.6f * (1 - ready) : 0), 0).mulPosition(base), shoulder(side));
    }

    private static void add(ItemStackRenderState item, Arm arm) {
        item.newLayer().setupSpecialModel(RENDERER, arm);
    }

    /** From an arm as the game has it to one with its hand and its shoulder at these places. */
    static Matrix4f place(Vector3fc hand, Vector3fc shoulder, boolean left, boolean slim) {
        int side = left ? 1 : -1;
        // The game turns the arm a little around its shoulder.
        Vector3f down = new Vector3f(0, 1, 0).rotateZ(side * -0.1f);
        Vector3f palm = new Vector3f(side * (slim ? 0.5f : 1), 8.5f, 0).rotateZ(side * -0.1f).add(side * 5, 2, 0).div(16);
        Vector3f way = new Vector3f(hand).sub(shoulder);
        // Never so short that you see its end.
        float longer = Math.max(1, way.length() / 0.62f);
        return new Matrix4f().translate(hand).rotate(new Quaternionf().rotationTo(down, way.normalize())).rotateZ(side * -0.1f).scale(THICK, longer, THICK).rotateZ(side * 0.1f).translate(palm.negate());
    }

    private static final SpecialModelRenderer<Arm> RENDERER = new SpecialModelRenderer<>() {
        @Override
        public void submit(Arm arm, PoseStack pose, SubmitNodeCollector nodes, int light, int overlay, boolean foil, int outline) {
            Minecraft mc = Minecraft.getInstance();
            var skin = mc.player.getSkin();
            pose.pushPose();
            pose.setIdentity();
            pose.mulPose(place(arm.hand, arm.shoulder, arm.left, skin.model() == PlayerModelType.SLIM));
            var renderer = mc.getEntityRenderDispatcher().getPlayerRenderer(mc.player);
            if (arm.left) renderer.renderLeftHand(pose, nodes, light, skin.body().texturePath(), mc.player.isModelPartShown(PlayerModelPart.LEFT_SLEEVE));
            else renderer.renderRightHand(pose, nodes, light, skin.body().texturePath(), mc.player.isModelPartShown(PlayerModelPart.RIGHT_SLEEVE));
            pose.popPose();
        }

        @Override
        public void getExtents(Consumer<Vector3fc> corners) {}

        @Override
        public Arm extractArgument(ItemStack stack) {
            return null;
        }
    };
}
