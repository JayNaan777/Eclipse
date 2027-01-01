package dev.eclipse.live;

import java.util.function.BooleanSupplier;
import java.util.function.Supplier;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElement;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.resources.Identifier;

/** Stands in for a part of the game's HUD. A live update finds the real one behind it, instead of putting one in front of the other. */
record HudCover(HudElement game, BooleanSupplier hidden) implements HudElement, Supplier<HudElement> {
    /** Once for each part after a live update. */
    static void over(Identifier part, BooleanSupplier hidden) {
        HudElementRegistry.replaceElement(part, now -> new HudCover(real(now), hidden));
    }

    static HudElement real(HudElement now) {
        return now instanceof Supplier<?> cover && cover.get() instanceof HudElement game ? game : now;
    }

    @Override
    public HudElement get() {
        return game;
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor g, DeltaTracker delta) {
        if (!hidden.getAsBoolean()) game.extractRenderState(g, delta);
    }
}
