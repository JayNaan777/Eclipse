package dev.eclipse.live;

import dev.eclipse.Eclipse;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.inventory.EffectsInInventory;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;

/** Your inventory without the potion effects to the right of it. */
final class BareInventory extends EffectsInInventory {
    static final String KEY = "hide_inventory_effects";

    private BareInventory(InventoryScreen screen) {
        super(screen);
    }

    static void tick(Minecraft mc) {
        if (mc.screen instanceof InventoryScreen screen && Eclipse.CONFIG.on(KEY, false) && !(ServerText.read(InventoryScreen.class, "effects", screen) instanceof BareInventory)) ServerText.write(InventoryScreen.class, "effects", screen, new BareInventory(screen));
    }

    /** The game has the small ones at the top of the screen only while these are not seen. */
    @Override
    public boolean canSeeEffects() {
        return true;
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor g, int mouseX, int mouseY) {}
}
