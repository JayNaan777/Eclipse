package dev.eclipse.live;

import com.mojang.blaze3d.pipeline.RenderPipeline;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.textures.FilterMode;
import com.mojang.blaze3d.vertex.VertexConsumer;
import dev.eclipse.Eclipse;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.navigation.ScreenRectangle;
import net.minecraft.client.gui.render.GuiItemAtlas;
import net.minecraft.client.gui.render.GuiRenderer;
import net.minecraft.client.gui.render.TextureSetup;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.client.renderer.state.gui.BlitRenderState;
import net.minecraft.client.renderer.state.gui.GuiElementRenderState;
import net.minecraft.client.renderer.state.gui.GuiItemRenderState;
import net.minecraft.client.renderer.state.gui.GuiRenderState;
import net.minecraft.client.renderer.state.gui.GuiTextRenderState;
import net.minecraft.client.renderer.state.gui.pip.PictureInPictureRenderState;

/** While F3 is open, the tiles behind its text fade instead of all of them being gone. */
final class TranslucentBlocks {
    static final String KEY = "translucent_blocks";
    private static final long LOOKS = 500;
    /** What F3 covers. */
    private static List<ScreenRectangle> areas = List.of();
    private static long looked = -LOOKS;

    private TranslucentBlocks() {}

    /** Without this module, F3 has the screen for itself. */
    static boolean hidesTiles(Minecraft mc) {
        return mc.getDebugOverlay().showDebugScreen() && !Eclipse.CONFIG.on(KEY, false);
    }

    static void draw(Widget tile, GuiGraphicsExtractor g, Minecraft mc) {
        if (!mc.getDebugOverlay().showDebugScreen()) {
            tile.draw(g, mc);
            return;
        }
        look(g, mc);
        var place = new ScreenRectangle(tile.x(g.guiWidth()), tile.y(g.guiHeight()), tile.width, tile.height);
        if (areas.stream().noneMatch(place::intersects)) {
            tile.draw(g, mc);
            return;
        }
        float opacity = Math.clamp(Settings.number(KEY + ".opacity", 30), 1, 100) / 100;
        var faded = new GuiGraphicsExtractor(mc, new Faded(mc.gameRenderer.getGameRenderState().guiRenderState, opacity), -1, -1);
        faded.pose().set(g.pose());
        tile.draw(faded, mc);
    }

    /** The game tells nobody where its text is, so F3 is drawn once more, to where nobody sees it. Twice a second is enough. */
    private static void look(GuiGraphicsExtractor g, Minecraft mc) {
        long now = System.nanoTime() / 1_000_000;
        if (now - looked < LOOKS) return;
        looked = now;
        List<ScreenRectangle> found = new ArrayList<>();
        mc.getDebugOverlay().extractRenderState(new GuiGraphicsExtractor(mc, new GuiRenderState() {
            @Override
            public void addGuiElement(GuiElementRenderState element) {
                if (element.bounds() != null) found.add(element.bounds());
            }
        }, -1, -1));
        areas = paragraphs(found);
    }

    /** Lines right below each other are one, because a line that gets longer and shorter would make a tile beside it flicker. */
    static List<ScreenRectangle> paragraphs(List<ScreenRectangle> lines) {
        List<ScreenRectangle> all = new ArrayList<>();
        for (ScreenRectangle line : lines) {
            ScreenRectangle last = all.isEmpty() ? null : all.getLast();
            // The lines on the right start anywhere, but end at the same place.
            if (last == null || line.top() != last.bottom() || line.left() != last.left() && line.right() != last.right()) {
                all.add(line);
                continue;
            }
            int x = Math.min(last.left(), line.left());
            all.set(all.size() - 1, new ScreenRectangle(x, last.top(), Math.max(last.right(), line.right()) - x, line.bottom() - last.top()));
        }
        return all;
    }

    static int fade(int colour, float opacity) {
        return Math.round((colour >>> 24) * opacity) << 24 | colour & 0xFFFFFF;
    }

    /** Gives on everything that is drawn, with less opacity. */
    private static final class Faded extends GuiRenderState {
        private final GuiRenderState game;
        private final float opacity;

        Faded(GuiRenderState game, float opacity) {
            this.game = game;
            this.opacity = opacity;
        }

        @Override
        public void addGuiElement(GuiElementRenderState element) {
            game.addGuiElement(new Element(element, opacity));
        }

        @Override
        public void addText(GuiTextRenderState text) {
            game.addText(new GuiTextRenderState(text.font, text.text, text.pose, text.x, text.y, fade(text.color, opacity), fade(text.backgroundColor, opacity), text.dropShadow, false, text.scissor));
        }

        @Override
        public void addItem(GuiItemRenderState item) {
            // shortcut: items larger than their slot stay as they are, until one of them shows up in a tile.
            if (item.oversizedItemBounds() != null) {
                game.addItem(item);
                return;
            }
            game.getItemModelIdentities().add(item.itemStackRenderState().getModelIdentity());
            game.addGuiElement(new Element(new Item(item), opacity));
        }

        @Override
        public void addPicturesInPictureState(PictureInPictureRenderState picture) {
            game.addPicturesInPictureState(picture);
        }

        @Override
        public void nextStratum() {
            // The constructor of the game's class calls this one.
            if (game == null) super.nextStratum();
            else game.nextStratum();
        }
    }

    private record Element(GuiElementRenderState drawn, float opacity) implements GuiElementRenderState {
        @Override
        public void buildVertices(VertexConsumer to) {
            drawn.buildVertices(new Fader(to, opacity, pipeline() == RenderPipelines.GUI_TEXTURED_PREMULTIPLIED_ALPHA));
        }

        @Override
        public RenderPipeline pipeline() {
            return drawn.pipeline();
        }

        @Override
        public TextureSetup textureSetup() {
            return drawn.textureSetup();
        }

        @Override
        public ScreenRectangle scissorArea() {
            return drawn.scissorArea();
        }

        @Override
        public ScreenRectangle bounds() {
            return drawn.bounds();
        }
    }

    /** The game draws items without any opacity. This takes the same picture of one, once the game has made it. */
    private static final class Item implements GuiElementRenderState {
        private final GuiItemRenderState item;
        private BlitRenderState picture;

        Item(GuiItemRenderState item) {
            this.item = item;
        }

        private BlitRenderState picture() {
            if (picture == null) {
                var renderer = ServerText.read(GameRenderer.class, "guiRenderer", Minecraft.getInstance().gameRenderer);
                var slot = ((GuiItemAtlas) ServerText.read(GuiRenderer.class, "itemAtlas", renderer)).getOrUpdate(item.itemStackRenderState());
                // No room for more items, which the game leaves out as well.
                picture = slot == null ? new BlitRenderState(RenderPipelines.GUI, TextureSetup.noTexture(), item.pose(), 0, 0, 0, 0, 0, 0, 0, 0, 0, item.scissorArea(), null)
                    : new BlitRenderState(pipeline(), TextureSetup.singleTexture(slot.textureView(), RenderSystem.getSamplerCache().getRepeat(FilterMode.NEAREST)), item.pose(), item.x(), item.y(), item.x() + 16, item.y() + 16, slot.u0(), slot.u1(), slot.v0(), slot.v1(), -1, item.scissorArea(), null);
            }
            return picture;
        }

        @Override
        public void buildVertices(VertexConsumer to) {
            picture().buildVertices(to);
        }

        @Override
        public RenderPipeline pipeline() {
            return RenderPipelines.GUI_TEXTURED_PREMULTIPLIED_ALPHA;
        }

        @Override
        public TextureSetup textureSetup() {
            return picture().textureSetup();
        }

        @Override
        public ScreenRectangle scissorArea() {
            return item.scissorArea();
        }

        @Override
        public ScreenRectangle bounds() {
            return item.bounds();
        }
    }

    /** With a premultiplied texture, the colours have to fade as well. */
    private record Fader(VertexConsumer to, float opacity, boolean premultiplied) implements VertexConsumer {
        @Override
        public VertexConsumer setColor(int colour) {
            return setColor(colour >> 16 & 255, colour >> 8 & 255, colour & 255, colour >>> 24);
        }

        @Override
        public VertexConsumer setColor(int red, int green, int blue, int alpha) {
            float colours = premultiplied ? opacity : 1;
            to.setColor(Math.round(red * colours), Math.round(green * colours), Math.round(blue * colours), Math.round(alpha * opacity));
            return this;
        }

        @Override
        public VertexConsumer addVertex(float x, float y, float z) {
            to.addVertex(x, y, z);
            return this;
        }

        @Override
        public VertexConsumer setUv(float u, float v) {
            to.setUv(u, v);
            return this;
        }

        @Override
        public VertexConsumer setUv1(int u, int v) {
            to.setUv1(u, v);
            return this;
        }

        @Override
        public VertexConsumer setUv2(int u, int v) {
            to.setUv2(u, v);
            return this;
        }

        @Override
        public VertexConsumer setNormal(float x, float y, float z) {
            to.setNormal(x, y, z);
            return this;
        }

        @Override
        public VertexConsumer setLineWidth(float width) {
            to.setLineWidth(width);
            return this;
        }
    }
}
