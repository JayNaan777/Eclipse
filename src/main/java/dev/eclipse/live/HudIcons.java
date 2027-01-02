package dev.eclipse.live;

import com.mojang.blaze3d.platform.NativeImage;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.textures.FilterMode;
import dev.eclipse.Eclipse;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import javax.imageio.ImageIO;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Util;
import net.minecraft.world.item.ItemStack;

/** The small pictures on tiles: an item such as "diamond_sword", or a picture of yours such as "file:me.png". */
final class HudIcons {
    static final String NONE = "None";
    static final String FILE = "file:";
    static final int SIDE = 64;
    private static final Map<String, ItemStack> ITEMS = new HashMap<>();
    /** Empty texts for those that are still read or cannot be read. */
    private static final Map<String, Identifier> PICTURES = new HashMap<>();

    private HudIcons() {}

    static Path folder() {
        return FabricLoader.getInstance().getConfigDir().resolve("eclipse-icons");
    }

    static void draw(GuiGraphicsExtractor g, String icon, float x, float y, float size) {
        g.pose().pushMatrix();
        g.pose().translate(x, y).scale(size / 16);
        if (!icon.startsWith(FILE)) g.item(ITEMS.computeIfAbsent(icon, name -> Looks.find(BuiltInRegistries.ITEM, name).map(ItemStack::new).orElse(ItemStack.EMPTY)), 0, 0);
        else if (picture(icon.substring(FILE.length())) instanceof Identifier texture) g.blit(texture, 0, 0, 16, 16, 0, 1, 0, 1);
        g.pose().popMatrix();
    }

    /** Null until it is there. */
    private static Identifier picture(String file) {
        if (PICTURES.containsKey(file)) return PICTURES.get(file);
        PICTURES.put(file, null);
        // Settings can come from someone else, and only name pictures in the folder.
        if (!isName(file)) return null;
        Util.ioPool().execute(() -> {
            try {
                BufferedImage picture = ImageIO.read(folder().resolve(file).toFile());
                if (picture == null) throw new IOException("Not a picture Eclipse can read");
                boolean smooth = Math.max(picture.getWidth(), picture.getHeight()) > SIDE / 2;
                BufferedImage square = fit(picture);
                Minecraft.getInstance().execute(() -> PICTURES.put(file, register(file, square, smooth)));
            } catch (IOException | RuntimeException e) {
                Eclipse.LOG.warn("Could not read the icon {}: {}", file, e.toString());
            }
        });
        return null;
    }

    static boolean isName(String file) {
        return !file.isBlank() && !file.startsWith(".") && file.chars().noneMatch(letter -> letter < ' ' || "/\\:".indexOf(letter) >= 0);
    }

    private static Identifier register(String file, BufferedImage square, boolean smooth) {
        int side = square.getWidth();
        NativeImage image = new NativeImage(side, side, false);
        for (int x = 0; x < side; x++) for (int y = 0; y < side; y++) image.setPixel(x, y, square.getRGB(x, y));
        Identifier id = Identifier.fromNamespaceAndPath("eclipse", "icon/" + Integer.toHexString(file.hashCode()));
        Minecraft.getInstance().getTextureManager().register(id, new DynamicTexture(id::toString, image) {{
            // Pixel art stays sharp.
            if (smooth) sampler = RenderSystem.getSamplerCache().getClampToEdge(FilterMode.LINEAR);
        }});
        return id;
    }

    /** All of it in the middle of a square, at most {@link #SIDE} wide. */
    static BufferedImage fit(BufferedImage picture) {
        // In halves, because a big step at once leaves out most of the pixels.
        while (Math.max(picture.getWidth(), picture.getHeight()) > 2 * SIDE) picture = scaled(picture, Math.max(1, picture.getWidth() / 2), Math.max(1, picture.getHeight() / 2));
        int longest = Math.max(picture.getWidth(), picture.getHeight());
        int side = Math.min(SIDE, longest);
        BufferedImage small = longest == side ? picture : scaled(picture, Math.max(1, picture.getWidth() * side / longest), Math.max(1, picture.getHeight() * side / longest));
        BufferedImage square = new BufferedImage(side, side, BufferedImage.TYPE_INT_ARGB);
        var paint = square.createGraphics();
        paint.drawImage(small, (side - small.getWidth()) / 2, (side - small.getHeight()) / 2, null);
        paint.dispose();
        return square;
    }

    private static BufferedImage scaled(BufferedImage picture, int width, int height) {
        BufferedImage small = new BufferedImage(width, height, BufferedImage.TYPE_INT_ARGB);
        var paint = small.createGraphics();
        paint.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);
        paint.drawImage(picture, 0, 0, width, height, null);
        paint.dispose();
        return small;
    }

    /** Your pictures by name. Reads the changed ones again. */
    static List<String> yours() {
        PICTURES.clear();
        List<String> names = new ArrayList<>();
        try {
            Files.createDirectories(folder());
            try (var all = Files.newDirectoryStream(folder(), "*.{png,jpg,jpeg,gif,bmp,PNG,JPG,JPEG,GIF,BMP}")) {
                all.forEach(file -> names.add(file.getFileName().toString()));
            }
        } catch (IOException e) {
            Eclipse.LOG.error("Could not list your icons", e);
        }
        names.sort(String.CASE_INSENSITIVE_ORDER);
        return names;
    }

    /** Puts a small copy into the folder and says its name. Nothing there is overwritten. */
    static String add(Path file, Path folder) throws IOException {
        BufferedImage picture = ImageIO.read(file.toFile());
        if (picture == null) throw new IOException("Only PNG, JPG, GIF and BMP pictures work");
        String name = file.getFileName().toString().replaceFirst("\\.\\w+$", "").replaceAll("[^\\w -]", "").strip();
        if (name.isEmpty()) name = "icon";
        Files.createDirectories(folder);
        Path to = folder.resolve(name + ".png");
        for (int i = 2; Files.exists(to); i++) to = folder.resolve(name + " " + i + ".png");
        ImageIO.write(fit(picture), "png", to.toFile());
        return to.getFileName().toString();
    }
}
