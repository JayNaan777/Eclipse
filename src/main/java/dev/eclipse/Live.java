package dev.eclipse;

import com.mojang.blaze3d.vertex.PoseStack;
import java.util.List;
import net.minecraft.client.Camera;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.client.renderer.fog.FogData;
import net.minecraft.client.renderer.item.ItemStackRenderState;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.inventory.ContainerInput;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.SwingAnimationType;
import net.minecraft.world.level.block.state.BlockState;
import org.joml.Matrix4fc;

/**
 * Everything developer mode can replace while the game runs. Implemented in dev.eclipse.live.
 * What has a default changes nothing about the game until a live class overrides it.
 */
public interface Live {
    void tick();

    void render(GuiGraphicsExtractor g);

    void openMenu();

    /** Once per frame, to add boxes and lines to the world. */
    default void renderWorld() {}

    /** Before the game handles the keys pressed since the last tick. */
    default void beforeKeys() {}

    /** The command to send, without the slash. Null sends nothing. */
    default String command(String command) {
        return command;
    }

    default boolean allowChat(String message) {
        return true;
    }

    /** The slot number is negative when the click was outside the window. */
    default boolean allowSlotClick(int slot, int button, ContainerInput input) {
        return true;
    }

    /** Dropping from the hotbar. */
    default boolean allowDrop() {
        return true;
    }

    /** After a slot and its item were drawn. */
    default void slot(GuiGraphicsExtractor g, Slot slot) {}

    default void tooltip(ItemStack stack, List<Component> lines) {}

    default boolean allowSound(SoundInstance sound) {
        return true;
    }

    default boolean allowParticle(ParticleOptions particle) {
        return true;
    }

    default boolean shows(Entity entity) {
        return true;
    }

    /** Can change how an entity is drawn in this frame. */
    default void look(Entity entity, EntityRenderState state) {}

    /** The item to draw in its place. */
    default ItemStack look(ItemStack stack) {
        return stack;
    }

    /** Can move the item in your hand before it is drawn. */
    default void hand(PoseStack pose, boolean left) {}

    /** Can move everything that is drawn as your hands, also by other mods. */
    default void hands(PoseStack pose) {}

    /** How it swings. Can also move it in its own way, and then answer that it does not. The progress goes from 0 to 1. */
    default SwingAnimationType swing(ItemStack stack, PoseStack pose, boolean left, float progress, SwingAnimationType type) {
        return type;
    }

    /** How long your swing with it takes. */
    default int swingTicks(ItemStack stack, int ticks) {
        return ticks;
    }

    /** Whether your hand goes down and up again for another item. */
    default boolean reequips() {
        return true;
    }

    /** An item in your hand is about to be drawn: how the view stood before the hands, and how the item stands. */
    default void held(ItemStack stack, boolean left, ItemStackRenderState item, Matrix4fc before, Matrix4fc pose) {}

    /** The block to draw in its place. Called from several threads, and often. */
    default BlockState look(BlockState state) {
        return state;
    }

    /** False when a mouse movement must not turn the player. */
    default boolean turn(double x, double y) {
        return true;
    }

    default float yaw(float yaw) {
        return yaw;
    }

    default float pitch(float pitch) {
        return pitch;
    }

    default float cameraDistance(float distance) {
        return distance;
    }

    /** Whether walls bring the camera closer. */
    default boolean cameraStopsAtWalls() {
        return true;
    }

    default float fov(float fov) {
        return fov;
    }

    default void fog(FogData fog, Camera camera) {}

    /** Whether the view shakes after a hit. */
    default boolean shakes() {
        return true;
    }

    default boolean crosshair(boolean firstPerson) {
        return firstPerson;
    }
}
