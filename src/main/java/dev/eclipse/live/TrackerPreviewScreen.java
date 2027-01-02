package dev.eclipse.live;

import java.util.Arrays;
import java.util.EnumMap;
import java.util.Map;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

/** All profit trackers side by side as you set them up, with made-up numbers. */
final class TrackerPreviewScreen extends Screen {
    private static final int TOP = 36;
    private static final int GAP = 6;
    private final Screen menu;

    TrackerPreviewScreen(Screen menu) {
        super(Component.literal("All trackers"));
        this.menu = menu;
    }

    /** Where each one goes, always into the shortest column, or null when they do not all fit at this size. */
    static int[][] places(int[][] sizes, double scale, int width, int height) {
        int wide = (int) Math.ceil(Arrays.stream(sizes).mapToInt(size -> size[0]).max().orElse(1) * scale) + GAP;
        int[] columns = new int[Math.clamp((width + GAP) / wide, 1, sizes.length)];
        int left = (width - columns.length * wide + GAP) / 2;
        int[][] places = new int[sizes.length][];
        for (int i = 0; i < sizes.length; i++) {
            int shortest = 0;
            for (int column = 1; column < columns.length; column++) if (columns[column] < columns[shortest]) shortest = column;
            places[i] = new int[] {left + shortest * wide, columns[shortest]};
            columns[shortest] += (int) Math.ceil(sizes[i][1] * scale) + GAP;
        }
        return wide - GAP <= width && Arrays.stream(columns).max().getAsInt() - GAP <= height ? places : null;
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor g, int mouseX, int mouseY, float delta) {
        super.extractRenderState(g, mouseX, mouseY, delta);
        g.centeredText(font, title, width / 2, 8, Scheme.title());
        g.centeredText(font, "Made-up numbers, in the look you chose for each", width / 2, 20, 0xFF9A9AAE);
        LiveMod.guard("All trackers", () -> {
            Map<Widget, int[]> sizes = new EnumMap<>(Widget.class);
            for (Widget tile : Widget.PROFITS) tile.preview(minecraft, () -> sizes.put(tile, new int[] {tile.width, tile.height}));
            double scale = 1;
            int[][] places = null;
            while (places == null && scale > 0.2) {
                places = places(sizes.values().toArray(int[][]::new), scale, width - 2 * GAP, height - TOP - GAP);
                if (places == null) scale -= 0.05;
            }
            if (places == null) return;
            int i = 0;
            for (Widget tile : sizes.keySet()) {
                int[] at = places[i++];
                float size = (float) scale;
                tile.preview(minecraft, () -> tile.draw(g, minecraft, GAP + at[0], TOP + at[1], size));
            }
        });
    }

    @Override
    public void onClose() {
        minecraft.setScreen(menu);
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
