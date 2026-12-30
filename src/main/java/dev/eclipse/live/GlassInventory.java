package dev.eclipse.live;

import com.mojang.blaze3d.platform.NativeImage;
import dev.eclipse.Eclipse;
import java.io.IOException;
import java.io.InputStream;
import java.lang.reflect.Field;
import java.util.List;
import java.util.function.IntBinaryOperator;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.gui.screens.inventory.ContainerScreen;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.util.ARGB;
import net.minecraft.util.Util;
import net.minecraft.world.inventory.Slot;

/** See-through windows for your inventory and for chests, which all menus of the server are. Puts its own pictures in place of the game's, so it needs no mixin. */
final class GlassInventory {
    static final String KEY = "glass_inventory";
    static final String NONE = "Off";
    private static final List<Identifier> WINDOWS = List.of(Identifier.withDefaultNamespace("textures/gui/container/generic_54.png"), Identifier.withDefaultNamespace("textures/gui/container/inventory.png"));
    private static final int TINT = 0x101018;
    private static final int FRAME = 3;
    private static final int GREY = 0xFFC6C6C6;
    private static final int SLOT = 0xFF8B8B8B;
    private static final int BLACK = 0xFF000000;
    private static final int LABEL = 0xFFE6E6F0;

    // Reflection, because mixin accessors could not be updated live.
    private static final Field TITLE_X = field("titleLabelX");
    private static final Field TITLE_Y = field("titleLabelY");
    private static final Field INVENTORY_X = field("inventoryLabelX");
    private static final Field INVENTORY_Y = field("inventoryLabelY");

    /** The settings the pictures were made with, an empty text for the game's own, and null before the first look. */
    private String applied;

    private static Field field(String name) {
        try {
            Field field = AbstractContainerScreen.class.getDeclaredField(name);
            field.setAccessible(true);
            return field;
        } catch (ReflectiveOperationException e) {
            throw new ExceptionInInitializerError(e);
        }
    }

    void tick(Minecraft mc) {
        int darkness = (int) Math.clamp(Settings.number(KEY + ".darkness", 55), 0, 90);
        String outline = Eclipse.CONFIG.get(KEY + ".outline", "Amber");
        boolean slots = Eclipse.CONFIG.get(KEY + ".slots", "On").equals("On");
        String wanted = Eclipse.CONFIG.on(KEY, false) ? darkness + outline + slots : "";
        if (wanted.equals(applied)) return;
        applied = wanted;
        int panel = Math.round(darkness * 2.55f) << 24 | TINT;
        int ring = outline.equals(NONE) ? panel : 0xFF000000 | Shade.named(outline).from;
        for (Identifier window : WINDOWS) {
            // The game loads its own again when it needs it.
            if (wanted.isEmpty()) mc.getTextureManager().release(window);
            // Looking at every pixel takes a moment, and the game must not wait for it.
            else Util.ioPool().execute(() -> {
                try {
                    NativeImage glass = picture(window, panel, ring, slots);
                    mc.execute(() -> {
                        // Changed or switched off in the meantime.
                        if (!wanted.equals(applied)) glass.close();
                        else mc.getTextureManager().register(window, new DynamicTexture(window::toString, glass));
                    });
                } catch (IOException e) {
                    Eclipse.LOG.error("Could not read {}", window, e);
                }
            });
        }
    }

    /** Always from the game itself, because the windows of a resource pack can have any colours. */
    private static NativeImage picture(Identifier window, int panel, int ring, boolean slots) throws IOException {
        try (InputStream in = Minecraft.class.getResourceAsStream("/assets/minecraft/" + window.getPath()); NativeImage game = NativeImage.read(in)) {
            NativeImage glass = new NativeImage(game.getWidth(), game.getHeight(), true);
            IntBinaryOperator pixels = (x, y) -> x < 0 || y < 0 || x >= game.getWidth() || y >= game.getHeight() ? 0 : game.getPixel(x, y);
            for (int x = 0; x < game.getWidth(); x++) for (int y = 0; y < game.getHeight(); y++) glass.setPixel(x, y, glass(pixels, x, y, panel, ring, slots));
            return glass;
        }
    }

    /** One pixel of the game's window in glass. Outside of the window it is 0. */
    static int glass(IntBinaryOperator game, int x, int y, int panel, int ring, boolean slots) {
        int colour = game.applyAsInt(x, y);
        if (colour >>> 24 == 0) return 0;
        // The frame has the same colours as the slots.
        if (isNearEdge(game, x, y, 1) && colour == BLACK) return ring;
        if (colour == GREY || isNearEdge(game, x, y, FRAME)) return panel;
        // Behind the player.
        if (colour == BLACK) return ARGB.alphaBlend(panel, 0x60000000);
        if (!slots) return panel;
        return ARGB.alphaBlend(panel, colour == SLOT ? 0x24FFFFFF : 0x40FFFFFF);
    }

    private static boolean isNearEdge(IntBinaryOperator game, int x, int y, int far) {
        for (int a = -far; a <= far; a++) for (int b = -far; b <= far; b++) if (game.applyAsInt(x + a, y + b) >>> 24 == 0) return true;
        return false;
    }

    /** The game writes in dark grey, which nobody can read on glass, so the same goes over it in white. Called with the first slot, right after the game wrote it. */
    void draw(Minecraft mc, GuiGraphicsExtractor g, Slot slot) {
        if (applied == null || applied.isEmpty() || slot.index != 0 || !(mc.screen instanceof AbstractContainerScreen<?> screen)) return;
        boolean chest = screen instanceof ContainerScreen;
        if (!chest && !(screen instanceof InventoryScreen)) return;
        write(mc, g, screen, screen.getTitle(), TITLE_X, TITLE_Y);
        if (chest) write(mc, g, screen, mc.player.getInventory().getDisplayName(), INVENTORY_X, INVENTORY_Y);
    }

    private static void write(Minecraft mc, GuiGraphicsExtractor g, AbstractContainerScreen<?> screen, Component text, Field x, Field y) {
        try {
            g.text(mc.font, text, x.getInt(screen), y.getInt(screen), LABEL, false);
        } catch (IllegalAccessException e) {
            throw new IllegalStateException(e);
        }
    }
}
