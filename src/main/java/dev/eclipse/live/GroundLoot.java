package dev.eclipse.live;

import dev.eclipse.Eclipse;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.gizmos.GizmoStyle;
import net.minecraft.gizmos.Gizmos;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.phys.Vec3;

/** Boxes and names on valuable items that lie on the ground. */
final class GroundLoot {
    private static final int EVERY = 5;

    private record Lying(ItemEntity item, String text, int width, int colour) {}

    private List<Lying> items = List.of();
    private int ticks;

    void tick(Minecraft mc) {
        if (ticks++ % EVERY != 0) return;
        items = List.of();
        if (mc.level == null || mc.player == null || !Eclipse.CONFIG.on("ground_loot", false)) return;
        double least = Settings.number("ground_loot.least", 100) * 1_000;
        items = new ArrayList<>();
        for (var entity : mc.level.entitiesForRendering()) {
            if (!(entity instanceof ItemEntity item) || item.getItem().isEmpty()) continue;
            double worth = Widget.PRICES.of(item.getItem());
            int colour = Rarity.colour(item.getItem());
            if (!marks(worth, colour, least)) continue;
            String text = Text.uncoloured(item.getItem().getHoverName().getString()) + (item.getItem().getCount() > 1 ? " x" + item.getItem().getCount() : "") + (worth > 0 ? " " + Market.coins(worth) : "");
            items.add(new Lying(item, text, mc.font.width(text), 0xFF000000 | (colour == 0 ? 0xFFFFFF : colour)));
        }
    }

    /** One without a price counts when it is epic or better. */
    static boolean marks(double worth, int colour, double least) {
        return worth > 0 ? worth >= least : colour != 0 && colour != Rarity.COMMON.colour && colour != Rarity.UNCOMMON.colour && colour != Rarity.RARE.colour;
    }

    void draw(Minecraft mc) {
        if (items.isEmpty()) return;
        try (var drawing = mc.levelRenderer.collectPerFrameGizmos()) {
            for (Lying lying : items) if (!lying.item.isRemoved()) Gizmos.cuboid(lying.item.getBoundingBox().move(moved(mc, lying.item)).inflate(0.08), GizmoStyle.strokeAndFill(lying.colour, 2, lying.colour & 0x40FFFFFF));
        }
    }

    void drawLabels(GuiGraphicsExtractor g, Minecraft mc) {
        for (Lying lying : items) if (!lying.item.isRemoved()) Waypoints.label(g, mc, lying.item.position().add(moved(mc, lying.item)).add(0, 0.8, 0), lying.text, lying.width, lying.colour);
    }

    private static Vec3 moved(Minecraft mc, ItemEntity item) {
        return item.getPosition(mc.getDeltaTracker().getGameTimeDeltaPartialTick(true)).subtract(item.position());
    }
}
