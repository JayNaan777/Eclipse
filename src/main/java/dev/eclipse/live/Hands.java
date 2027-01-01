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
import net.minecraft.world.item.ItemDisplayContext;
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
    /** How far the wrist is turned in at rest. */
    private static final float WRIST = 0.45f;

    /** An arm from a hand to where its shoulder is, all seen from the camera. */
    private record Arm(boolean left, Vector3f hand, Vector3f shoulder) {}

    /** Goes to where it should be and a little past it, and never jumps. */
    static final class Spring {
        float at;
        private float speed;

        void push(float more) {
            speed += more;
        }

        void move(float to, float seconds) {
            // In small steps, or it would fly away in a slow frame.
            for (float left = seconds; left > 0; left -= 0.01f) {
                float step = Math.min(left, 0.01f);
                speed += (60 * (to - at) - 9 * speed) * step;
                at += speed * step;
            }
        }
    }

    private final Minecraft mc;
    /** How far the wrist is turned in. It is straight to inspect something. */
    private float wrist;
    /** Where the hands are drawn from in this frame. */
    private final Matrix4f base = new Matrix4f();
    /** The middle of the fist that is drawn next, seen from the camera. */
    private final Vector3f palm = new Vector3f();
    private long before;
    private float step;
    private float walks;
    private float runs;
    /** Up while you fall, and down for a moment as you land. */
    private final Spring lift = new Spring();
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
            // The game lets the hands hang behind when you turn. With an arm on them that looks as if it came off.
            mc.player.yBob = mc.player.yBobO = mc.player.getViewYRot(mc.getDeltaTracker().getGameTimeDeltaPartialTick(false));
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
        wrist = near(wrist, Inspect.time() >= 0 ? 0 : WRIST, seconds, 12);
        runs = near(runs, player.isSprinting() && !busy ? 1 : 0, seconds, 9);
        if (player.onGround() && !ground) lift.push(-Math.min(8, falls * 7));
        ground = player.onGround();
        falls = ground ? 0 : Math.max(0, -up);
        lift.move(ground || player.getAbilities().flying ? 0 : Math.clamp(-up, -0.5f, 0.8f), seconds);
        step += seconds * (7 + 5 * runs) * walks;
        float much = Settings.number(KEY + ".motion", 100) / 100;
        if (much == 0) return;
        float side = player.getMainArm() == HumanoidArm.LEFT ? -1 : 1;
        float swing = Mth.sin(step);
        pose.translate(much * (0.014f * swing * walks + 0.05f * swing * runs - side * 0.05f * runs), much * (0.004f * Mth.sin(now % 100_000 / 600f) - 0.012f * Math.abs(Mth.cos(step)) * walks - 0.05f * runs + 0.14f * lift.at), much * 0.04f * runs);
        // Around the hand with the item.
        pose.translate(side * 0.56f, -0.52f, -0.72f);
        pose.mulPose(Axis.YP.rotationDegrees(much * side * 14 * runs));
        pose.mulPose(Axis.XP.rotationDegrees(much * (-9 * runs + 10 * lift.at + 1.5f * swing * walks)));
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

    /** Whether the fist holds it as others see it. A gun already has its grip there, and a bow would lie on its side. */
    private static boolean isGripped(ItemStack stack, Weapons.Arm weapon) {
        return hasArms() && !isFist(stack) && (weapon == null ? !(stack.getItem() instanceof BowItem) : !weapon.weapon().isGun());
    }

    private static boolean hasArms() {
        return on() && !Minecraft.getInstance().player.isInvisible() && option("arms");
    }

    /** How a weapon is turned on the screen while your hand is at rest. */
    static Quaternionf turned(Weapon weapon, boolean left) {
        PoseStack pose = new PoseStack();
        boolean fist = !weapon.isGun() && hasArms();
        if (fist) pose.mulPose(inFist(new Vector3f(), left ? -1 : 1, WRIST));
        Weapons.place(weapon, fist ? third(left) : left ? ItemDisplayContext.FIRST_PERSON_LEFT_HAND : ItemDisplayContext.FIRST_PERSON_RIGHT_HAND, 0).apply(left, pose.last());
        return pose.last().pose().getUnnormalizedRotation(new Quaternionf());
    }

    /** The same for an item that is no weapon. */
    static Quaternionf atRest(ItemStack stack, boolean left) {
        return isGripped(stack, null) ? inFist(new Vector3f(), left ? -1 : 1, WRIST).getUnnormalizedRotation(new Quaternionf()) : new Quaternionf();
    }

    /** What is drawn in this hand, which for a moment is still the item before. */
    static ItemStack drawn(Minecraft mc, boolean left) {
        return (ItemStack) ServerText.read(ItemInHandRenderer.class, left == (mc.player.getMainArm() == HumanoidArm.LEFT) ? "mainHandItem" : "offHandItem", mc.gameRenderer.itemInHandRenderer);
    }

    /** Puts an item into the fist, after everything that moves the hand. */
    void grip(Weapons weapons, PoseStack pose, boolean left) {
        ItemStack stack = drawn(mc, left);
        Weapons.Arm weapon = weapons.of(stack);
        int side = left ? -1 : 1;
        palm.set(weapon != null && weapon.weapon().isGun() ? Weapons.hold(weapon.weapon(), left, -1, -2.4) : weapon == null && stack.getItem() instanceof BowItem ? new Vector3f(side * 0.07f, 0.24f, -0.08f) : new Vector3f(side * 0.07f, 0.06f, 0.07f));
        Vector3f fist = new Vector3f(palm);
        palm.mulPosition(pose.last().pose());
        if (isGripped(stack, weapon)) pose.mulPose(inFist(fist, side, wrist));
    }

    /** From where the game holds an item to where a fist at this place does, with the arm as it is at rest. */
    private static Matrix4f inFist(Vector3f fist, int side, float wrist) {
        Vector3f way = new Vector3f(side * 0.56f, -0.52f, -0.72f).add(fist).sub(shoulder(side));
        // As the game puts an item into the hand of a player: at the end of the arm, and in front of it. The wrist turns in a little, or long things
        // would stand outside of the screen.
        return new Matrix4f().translate(fist).mul(along(way)).rotateY(-side * wrist).translate(0, 1.5f / 16, -1.4f / 16).scale(0.8f).rotateX(-Mth.HALF_PI).rotateY(Mth.PI);
    }

    /** Whether the picture that is made right now is for your own hand, and not for you in a menu. */
    static boolean drawing;

    /** What the game has as the picture for its own way of holding is made anew as others see it. */
    void look(ItemStack stack, Weapons.Arm weapon, boolean left, ItemStackRenderState item) {
        if (!isGripped(stack, weapon)) return;
        drawing = true;
        try {
            mc.getItemModelResolver().updateForTopItem(item, stack, third(left), mc.level, mc.player, mc.player.getId() + third(left).ordinal());
        } finally {
            drawing = false;
        }
    }

    static ItemDisplayContext third(boolean left) {
        return left ? ItemDisplayContext.THIRD_PERSON_LEFT_HAND : ItemDisplayContext.THIRD_PERSON_RIGHT_HAND;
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
        Vector3f hand = new Vector3f(palm);
        if (main && Motion.tossed != 0) hand.sub(base.transformDirection(new Vector3f(0, Motion.tossed, 0)));
        List<Vector3f> second = List.of();
        if (main && mc.player.getOffhandItem().isEmpty() && option("both")) {
            Vector3f other = other(weapon, left);
            boolean frees = Inspect.time() >= 0 || weapon != null && !weapon.weapon().isGun() && mc.player.swinging;
            helps = near(helps, other == null || frees ? 0 : 1, mc.getDeltaTracker().getRealtimeDeltaTicks() / 20, 12);
            if (other != null && helps > 0.02f) second = List.of(new Vector3f(side * -0.5f, -1.5f, -0.5f).mulPosition(base).lerp(other.mulPosition(pose), helps));
        }
        add(item, new Arm(left, hand, shoulderNow(side)));
        for (Vector3f at : second) add(item, new Arm(!left, at, shoulderNow(-side)));
    }

    /** Seen from your eyes. */
    private static Vector3f shoulder(int side) {
        return new Vector3f(side * 0.8f, -0.95f, 0.35f);
    }

    private Vector3f shoulderNow(int side) {
        return shoulder(side).mulPosition(base);
    }

    /** Turns an arm as the game has it into this direction, with its front up. */
    private static Matrix4f along(Vector3fc way) {
        Vector3f y = new Vector3f(way).normalize();
        Vector3f z = new Vector3f(0, -1, 0).add(new Vector3f(y).mul(y.y)).normalize();
        Vector3f x = new Vector3f(y).cross(z);
        return new Matrix4f(x.x, x.y, x.z, 0, y.x, y.y, y.z, 0, z.x, z.y, z.z, 0, 0, 0, 0, 1);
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
        return new Arm(left, rest.add(0, Math.min(0, low) - (ready < 1 && left != (mc.player.getMainArm() == HumanoidArm.LEFT) ? 0.6f * (1 - ready) : 0), 0).mulPosition(base), shoulderNow(side));
    }

    private static void add(ItemStackRenderState item, Arm arm) {
        item.newLayer().setupSpecialModel(RENDERER, arm);
    }

    /** From an arm as the game has it to one with its hand and its shoulder at these places. */
    static Matrix4f place(Vector3fc hand, Vector3fc shoulder, boolean left, boolean slim) {
        int side = left ? 1 : -1;
        // The game turns the arm a little around its shoulder.
        Vector3f palm = new Vector3f(side * (slim ? 0.5f : 1), 8.5f, 0).rotateZ(side * -0.1f).add(side * 5, 2, 0).div(16);
        Vector3f way = new Vector3f(hand).sub(shoulder);
        // Never so short that you see its end.
        float longer = Math.max(1, way.length() / 0.62f);
        return new Matrix4f().translate(hand).mul(along(way)).scale(THICK, longer, THICK).rotateZ(side * 0.1f).translate(palm.negate());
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
