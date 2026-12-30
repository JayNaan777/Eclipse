package dev.eclipse.live;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import dev.eclipse.Eclipse;
import java.lang.reflect.Field;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.Camera;
import net.minecraft.client.CameraType;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Gui;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.client.renderer.entity.state.HumanoidRenderState;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import net.minecraft.client.renderer.fog.FogData;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.material.FogType;

/** How the world and the players in it look. */
final class View {
    static final Range MOVES = new Range(-150, 150, 1);
    static final Range TURNS = new Range(-180, 180, 1);
    private static final float FAR = 1_000_000;
    // Reflection, because a mixin accessor could not be updated live.
    private static final Field NAME_TIMER;

    static {
        try {
            NAME_TIMER = Gui.class.getDeclaredField("toolHighlightTimer");
            NAME_TIMER.setAccessible(true);
        } catch (NoSuchFieldException e) {
            throw new ExceptionInInitializerError(e);
        }
    }

    /** To where the viewmodel puts the item in the hand, or back with -1. */
    static void move(PoseStack pose, boolean left, int way) {
        if (!whole && Eclipse.CONFIG.on("viewmodel", false)) shift(pose, left, way);
    }

    /** The left hand is moved as in a mirror. */
    private static void shift(PoseStack pose, boolean left, int way) {
        float cm = way / 100F;
        pose.translate((left ? -cm : cm) * Settings.number("viewmodel.x", 0), cm * Settings.number("viewmodel.y", 0), -cm * Settings.number("viewmodel.z", 0));
    }

    /** Punchy draws the hands in its own way, so all of it has to move at once. */
    static void hands(PoseStack pose, boolean left) {
        String moves = Eclipse.CONFIG.get(WHAT_MOVES, "Auto");
        whole = moves.equals("Arms and item") || moves.equals("Auto") && FabricLoader.getInstance().isModLoaded("punchy");
        if (!whole) return;
        // Around the place where Minecraft holds an item.
        float side = left ? -0.56f : 0.56f;
        pose.translate(side, -0.52f, -0.72f);
        place(pose, left);
        pose.translate(-side, 0.52f, 0.72f);
    }

    static void hand(PoseStack pose, boolean left) {
        if (!whole) place(pose, left);
    }

    private static void place(PoseStack pose, boolean left) {
        if (!Eclipse.CONFIG.on("viewmodel", false)) return;
        int side = left ? -1 : 1;
        shift(pose, left, 1);
        pose.mulPose(Axis.XP.rotationDegrees(Settings.number("viewmodel.tilt", 0)));
        pose.mulPose(Axis.YP.rotationDegrees(side * Settings.number("viewmodel.turn", 0)));
        pose.mulPose(Axis.ZP.rotationDegrees(side * Settings.number("viewmodel.roll", 0)));
        float size = Settings.number("viewmodel.size", 100) / 100;
        pose.scale(size, size, size);
    }

    static final String WHAT_MOVES = "viewmodel.moves";
    /** Stays off with an older jar, which only knows the item. */
    private static boolean whole;

    private final Minecraft mc;

    View(Minecraft mc) {
        this.mc = mc;
    }

    static boolean camera(String option, String fallback) {
        return Eclipse.CONFIG.on("camera", false) && Eclipse.CONFIG.get("camera." + option, fallback).equals("On");
    }

    /** F5 goes from the back straight to your own eyes. */
    void skipFront() {
        if (camera("no_front", "Off") && mc.options.getCameraType() == CameraType.THIRD_PERSON_FRONT) mc.options.setCameraType(CameraType.FIRST_PERSON);
    }

    float distance(float normal) {
        // Minecraft's 4 blocks, already scaled for the player's size.
        return Eclipse.CONFIG.on("camera", false) ? normal * Settings.number("camera.distance", 4) / 4 : normal;
    }

    boolean stopsAtWalls() {
        return !camera("walls", "Off");
    }

    boolean shakes() {
        return !Eclipse.CONFIG.on("camera", false) || camera("shake", "On");
    }

    boolean crosshair(boolean firstPerson) {
        return !Crosshair.on() && (firstPerson || camera("crosshair", "Off"));
    }

    void fog(FogData fog, Camera camera) {
        if (!Eclipse.CONFIG.on("no_fog", false)) return;
        // Blindness and darkness are part of the game, not weather.
        if (mc.player != null && (mc.player.hasEffect(MobEffects.BLINDNESS) || mc.player.hasEffect(MobEffects.DARKNESS))) return;
        if (camera.getFluidInCamera() != FogType.NONE && !Eclipse.CONFIG.get("no_fog.fluids", "Off").equals("On")) return;
        fog.environmentalStart = fog.renderDistanceStart = FAR;
        fog.environmentalEnd = fog.renderDistanceEnd = FAR + 1;
    }

    boolean allows(ParticleOptions particle) {
        return particle.getType() != ParticleTypes.EXPLOSION && particle.getType() != ParticleTypes.EXPLOSION_EMITTER || !Eclipse.CONFIG.on("no_explosions", false);
    }

    /** The game counts down how long the name stays. */
    void hideItemName() {
        if (!Eclipse.CONFIG.on("hide_item_name", false)) return;
        try {
            NAME_TIMER.setInt(mc.gui, 0);
        } catch (IllegalAccessException e) {
            throw new IllegalStateException(e);
        }
    }

    boolean shows(Entity entity) {
        if (!(entity instanceof Player) || entity == mc.player || mc.player == null || !Eclipse.CONFIG.on("hide_players", false)) return true;
        float range = Settings.number("hide_players.range", 2);
        return entity.distanceToSqr(mc.player) > range * range;
    }

    void look(Entity entity, EntityRenderState drawn) {
        if (Eclipse.CONFIG.on("rift_mob_size", true) && Widget.RIFT_TIME.inside(System.nanoTime() / 1_000_000)) normalSize(entity, drawn);
        if (!(entity instanceof Player player) || !(drawn instanceof HumanoidRenderState state)) return;
        if (wanted("hide_armor", player)) {
            state.headEquipment = state.chestEquipment = state.legsEquipment = state.feetEquipment = ItemStack.EMPTY;
            // Most SkyBlock helmets are player heads, which are drawn on their own.
            state.headItem.clear();
            state.wornHeadType = null;
        }
        if (wanted("player_size", player)) {
            float size = Settings.number("player_size.size", 75) / 100;
            state.scale *= size;
            state.shadowRadius *= size;
            if (state.nameTagAttachment != null) state.nameTagAttachment = state.nameTagAttachment.scale(size);
        }
    }

    /** The Rift makes some mobs tiny and others huge. */
    static void normalSize(Entity entity, EntityRenderState drawn) {
        if (isResized(entity) && drawn instanceof LivingEntityRenderState state) {
            float scale = ((LivingEntity) entity).getScale();
            state.scale /= scale;
            state.shadowRadius /= scale;
            // A mob on its head is lifted by its height.
            state.boundingBoxHeight /= scale;
            state.boundingBoxWidth /= scale;
        }
        // What rides one sits where the resized back would be.
        if (isResized(entity.getVehicle())) drawn.y -= (entity.getY() - entity.getVehicle().getY()) * (1 - 1 / ((LivingEntity) entity.getVehicle()).getScale());
    }

    private static boolean isResized(Entity entity) {
        return entity instanceof LivingEntity mob && !(mob instanceof Player) && !(mob instanceof ArmorStand) && mob.getScale() > 0 && mob.getScale() != 1;
    }

    private boolean wanted(String module, Player player) {
        return Eclipse.CONFIG.on(module, false) && (player == mc.player || Eclipse.CONFIG.get(module + ".who", "You").equals("Everyone"));
    }
}
