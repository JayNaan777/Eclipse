package dev.eclipse.live;

import dev.eclipse.Eclipse;
import java.io.IOException;
import java.nio.file.Path;
import java.util.Arrays;
import java.util.Comparator;
import java.util.List;
import java.util.stream.Stream;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.util.Util;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

/** Colours, gradients and icons of the tiles: one on the left, or all at once, and how it looks right above what you change. */
final class HudCustomizer extends Screen {
    /** The setting of one tile is its key and the end, that of all tiles has a name of its own. */
    private enum Part {
        BORDER("Border", "Border, bars and the name above a list", ".colour", TileLook.ACCENT),
        BACKGROUND("Back", "What is behind the tile", ".background", TileLook.BEHIND),
        NAME("Name", "The name of the tile", ".name_colour", TileLook.NAME),
        TEXT("Text", "Everything that has no colour of its own", ".letters", TileLook.TEXT),
        ICON("Icon", "Click an item, or drop a picture onto this window", ".icon", "");

        final String label;
        final String about;
        final String end;
        final String all;

        Part(String label, String about, String end, String all) {
            this.label = label;
            this.about = about;
            this.end = end;
            this.all = all;
        }
    }

    private enum Drag { NONE, SQUARE, HUE, STRENGTH }

    private record Icon(String id, String name, ItemStack stack) {}

    /** For a click: both colours with a gradient, only the first one without. */
    private static final List<Tint> READY = Stream.concat(Arrays.stream(Shade.values()).map(shade -> new Tint(shade.from, shade.to, false)),
        Stream.of("#FFFFFF > #9A9AAE", "#FFE97A > #D98A00", "#D0A2FF > #7A35E0", "#7FFFE0 > #0E8C8C", "#FFB36B > #D0308C", "#8CD8FF > #B46BFF", "#101018 > #3A3A4A").map(Tint::read)).toList();
    private static final int LIST = 120;
    private static final int ROW = 13;
    private static final int SQUARE = 96;
    private static final int CELL = 18;
    private static List<Icon> items;

    private final Screen back;
    private final List<Widget> tiles;
    private Widget tile;
    private Part part = Part.BORDER;
    private Pad pad;
    /** Which end of the gradient the square changes. */
    private boolean second;
    /** Kept apart, because grey and black have no hue that could be read back. */
    private float hue;
    private float strong;
    private float bright;
    private Drag drag = Drag.NONE;
    private int first;
    private int firstIcon;
    private String search = "";
    private List<Icon> icons = List.of();
    private EditBox code;
    private boolean sure;
    private String news = "";
    private int left;
    private int top;
    private int wide;
    private int high;
    /** Of the preview. */
    private int tall;

    /** The tile is null for all of them. */
    HudCustomizer(Screen back, Widget tile) {
        super(Component.literal("HUD Customizer"));
        this.back = back;
        this.tile = tile;
        // Those on your screen first, and they stay where they are while this is open.
        tiles = Stream.of(Widget.values()).sorted(Comparator.comparing(one -> !one.shown())).toList();
        first = Math.max(0, tiles.indexOf(tile) - 3);
        if (items == null) items = BuiltInRegistries.ITEM.stream().filter(item -> item != Items.AIR).map(item -> new Icon(BuiltInRegistries.ITEM.getKey(item).getPath(), new ItemStack(item).getHoverName().getString(), new ItemStack(item))).toList();
        pick();
    }

    @Override
    protected void init() {
        pad = new Pad(minecraft);
        wide = Math.min(440, width - 8);
        high = Math.min(300, height - 8);
        tall = high - 178;
        left = (width - wide) / 2;
        top = (height - high) / 2;
        if (part == Part.ICON) {
            find();
            EditBox box = addRenderableWidget(new EditBox(font, right(), editor() + 12, 96, 14, Component.literal("Search icons")));
            box.setHint(Component.literal("Search"));
            box.setValue(search);
            box.setResponder(text -> {
                search = text;
                find();
            });
            return;
        }
        code = addRenderableWidget(new EditBox(font, right() + SQUARE + 10, editor() + 30, 56, 14, Component.literal("Colour code")));
        code.setMaxLength(7);
        code.setValue("#%06X".formatted(colour()));
        code.setResponder(text -> {
            if (!code.isFocused() || !text.matches("#?[0-9a-fA-F]{6}")) return;
            change(Integer.parseInt(text.replace("#", ""), 16));
            pick();
        });
    }

    private int right() {
        return left + LIST + 8;
    }

    private int space() {
        return left + wide - 6 - right();
    }

    /** Where what you change begins, below the picture and the parts. */
    private int editor() {
        return top + 20 + tall + 20;
    }

    private void find() {
        firstIcon = 0;
        icons = Stream.concat(HudIcons.yours().stream().map(file -> new Icon(HudIcons.FILE + file, file, null)), items.stream()).filter(icon -> Text.hasWords(icon.name, search)).toList();
    }

    private String key() {
        return tile == null ? part.all : tile.key + part.end;
    }

    /** As it is now, whoever decided it. */
    private Tint tint() {
        TileLook look = TileLook.of(tile == null ? "" : tile.key, tile == null ? Tint.read("Amber") : tile.normal());
        Tint found = switch (part) {
            case BACKGROUND -> look.background();
            case NAME -> look.name();
            case TEXT -> look.text();
            default -> look.accent();
        };
        return found != null ? found : Tint.flat(part == Part.NAME ? 0x9A9AAE : 0xFFFFFF);
    }

    private int colour() {
        return second ? tint().to() : tint().from();
    }

    /** Puts the square and the hue to the colour that is there. */
    private void pick() {
        if (tint().isFlat()) second = false;
        float[] parts = hsv(colour());
        if (parts[1] > 0) hue = parts[0];
        strong = parts[1];
        bright = parts[2];
        if (code != null && !code.isFocused()) code.setValue("#%06X".formatted(colour()));
    }

    /** Hue, saturation and brightness, each from 0 to 1. */
    static float[] hsv(int rgb) {
        float red = (rgb >> 16 & 255) / 255f;
        float green = (rgb >> 8 & 255) / 255f;
        float blue = (rgb & 255) / 255f;
        float most = Math.max(red, Math.max(green, blue));
        float range = most - Math.min(red, Math.min(green, blue));
        if (range == 0) return new float[] {0, 0, most};
        float turn = most == red ? (green - blue) / range + 6 : most == green ? (blue - red) / range + 2 : (red - green) / range + 4;
        return new float[] {turn / 6 % 1, range / most, most};
    }

    private void change(int rgb) {
        Tint now = tint();
        set(now.isFlat() && !second ? Tint.flat(rgb) : second ? new Tint(now.from(), rgb, now.across()) : new Tint(rgb, now.to(), now.across()));
    }

    private void set(Object value) {
        Eclipse.CONFIG.set(key(), value);
        sure = false;
        news = "";
    }

    /** With a click, unlike while you drag. */
    private void choose(Object value) {
        set(value);
        Settings.save();
        pick();
    }

    private void open(Widget tile, Part part) {
        this.tile = tile;
        this.part = has(part) ? part : Part.BORDER;
        second = false;
        sure = false;
        news = "";
        if (code != null) code.setFocused(false);
        pick();
        rebuildWidgets();
    }

    private boolean has(Part part) {
        return switch (part) {
            case ICON -> tile != null && tile.hasIcon();
            case NAME -> tile == null || tile.hasName() || tile == Widget.MUSIC;
            default -> true;
        };
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor g, int mouseX, int mouseY, float delta) {
        pad.begin(g, mouseX, mouseY);
        Scheme scheme = pad.scheme;
        g.fill(left, top, left + wide, top + high, scheme.panel);
        g.fill(left, top, left + LIST, top + high, scheme.side);
        pad.outline(left - 1, top - 1, wide + 2, high + 2, scheme.accent());
        pad.text("HUD Customizer", left + 6, top + 5, scheme.accent());
        list();
        preview(g);
        List<Part> parts = Stream.of(Part.values()).filter(this::has).toList();
        int each = space() / parts.size();
        for (Part one : parts) {
            int x = right() + parts.indexOf(one) * each;
            int y = top + 20 + tall + 3;
            pad.plate(x, y, each - 2, 14, scheme.card, true, one == part);
            pad.middle(one.label, x + each / 2 - 1, y + 3, scheme.text);
            pad.spot(x, y, each - 2, 14, () -> {
                click();
                open(tile, one);
            });
        }
        pad.text(font.plainSubstrByWidth(news.isEmpty() ? part.about : news, space()), right(), editor(), news.isEmpty() ? scheme.faint : Pad.BAD);
        if (part == Part.ICON) icons(mouseX, mouseY, g);
        else colours(g);
        pad.button(sure ? "Sure? Click again" : tile == null ? "Reset all tiles" : "Reset this tile", right(), top + high - 18, 110, true, () -> {
            if (sure) reset();
            sure = !sure;
        });
        pad.button("Move HUD", left + wide - 76, top + high - 18, 70, true, () -> minecraft.setScreen(back instanceof HudScreen ? back : new HudScreen(this)));
        super.extractRenderState(g, mouseX, mouseY, delta);
    }

    private void click() {
        pad.play(SoundEvents.UI_BUTTON_CLICK.value(), 0.25f, 1.2f);
    }

    private int rows() {
        return (high - 24) / ROW;
    }

    private void list() {
        first = Math.clamp(first, 0, Math.max(0, tiles.size() + 1 - rows()));
        for (int i = first; i < Math.min(tiles.size() + 1, first + rows()); i++) {
            Widget one = i == 0 ? null : tiles.get(i - 1);
            int y = top + 20 + (i - first) * ROW;
            pad.plate(left + 4, y, LIST - 10, ROW - 1, pad.scheme.card, true, one == tile);
            pad.text(one == null ? "All tiles" : one.label, left + 9, y + 2, one == null ? pad.scheme.accent() : one.shown() ? pad.scheme.text : pad.scheme.faint);
            pad.spot(left + 4, y, LIST - 10, ROW - 1, () -> {
                click();
                open(one, part);
            });
        }
        int bar = Math.max(8, rows() * ROW * rows() / (tiles.size() + 1));
        pad.fill(left + LIST - 4, top + 20 + (rows() * ROW - bar) * first / Math.max(1, tiles.size() + 1 - rows()), 2, bar, pad.scheme.faint);
    }

    /** In front of sky and grass, because that is where it has to be read. */
    private void preview(GuiGraphicsExtractor g) {
        int y = top + 20;
        pad.fade(right(), y, space(), tall / 2, 0xFF6FA0E0, 0xFFA8C8F0);
        pad.fade(right(), y + tall / 2, space(), tall - tall / 2, 0xFF5F9A48, 0xFF3F6E32);
        List<Widget> shown = tile == null ? List.of(Widget.FPS, Widget.HEALTH, Widget.REVENANT_PROFIT) : List.of(tile);
        int room = space() / shown.size();
        for (int i = 0; i < shown.size(); i++) {
            Widget one = shown.get(i);
            int x = right() + i * room;
            one.preview(minecraft, () -> {
                float size = Math.min(tile == null ? 1 : 2, Math.min((room - 8) / (float) one.width, (tall - 8) / (float) one.height));
                one.draw(g, minecraft, x + Math.round((room - one.width * size) / 2), y + Math.round((tall - one.height * size) / 2), size);
            });
        }
    }

    private void colours(GuiGraphicsExtractor g) {
        Tint now = tint();
        int x = right();
        int y = editor() + 12;
        for (int i = 0; i < SQUARE; i++) {
            pad.fade(x + i, y, 1, SQUARE - 20, 0xFF000000 | Mth.hsvToRgb(hue, i / (SQUARE - 1f), 1), 0xFF000000);
            pad.fill(x + i, y + SQUARE - 16, 1, 10, 0xFF000000 | Mth.hsvToRgb(i / (float) SQUARE, 1, 1));
        }
        pad.outline(x + Math.round(strong * (SQUARE - 1)) - 2, y + Math.round((1 - bright) * (SQUARE - 21)) - 2, 5, 5, bright > 0.6f && strong < 0.6f ? 0xFF000000 : 0xFFFFFFFF);
        pad.outline(x + Math.round(hue * (SQUARE - 1)) - 1, y + SQUARE - 17, 3, 12, 0xFFFFFFFF);

        x += SQUARE + 10;
        int room = left + wide - 6 - x;
        int half = room / 2;
        end(x, y, half - 2, "First", now.from(), false, true);
        end(x + half, y, half, "Second", now.to(), true, !now.isFlat());
        new Tint(now.from(), now.to(), true).fill(g, x + 60, y + 19, x + room, y + 31, 255);
        pad.button("Gradient: " + (now.isFlat() ? "Off" : now.across() ? "Across" : "Down"), x, y + 36, room, true, () -> {
            if (now.isFlat()) choose(new Tint(now.from(), darker(now.from()), false));
            else choose(now.across() ? Tint.flat(now.from()) : new Tint(now.from(), now.to(), true));
        });
        int size = Math.min(14, room / READY.size());
        for (int i = 0; i < READY.size(); i++) {
            Tint ready = READY.get(i);
            int at = x + i * size;
            pad.fade(at, y + 54, size - 2, 10, 0xFF000000 | ready.from(), 0xFF000000 | ready.to());
            if (pad.over(at, y + 54, size - 2, 10)) pad.outline(at - 1, y + 53, size, 12, 0xFFFFFFFF);
            pad.spot(at, y + 54, size - 2, 10, () -> {
                click();
                choose(now.isFlat() ? Tint.flat(ready.from()) : new Tint(ready.from(), ready.to(), now.across()));
            });
        }
        y += 68;
        String same = tile == null ? TileLook.NORMAL : TileLook.SAME;
        switch (part) {
            case BORDER -> {
                String key = tile == null ? TileLook.BORDER : tile.key + ".border";
                List<String> sides = tile == null ? TileLook.BORDERS : Stream.concat(Stream.of(TileLook.SAME), TileLook.BORDERS.stream()).toList();
                String side = Eclipse.CONFIG.get(key, sides.getFirst());
                pad.button("Side: " + side, x, y, room, true, () -> {
                    Eclipse.CONFIG.set(key, sides.get((sides.indexOf(side) + 1) % sides.size()));
                    Settings.save();
                });
            }
            case BACKGROUND -> {
                pad.button("None", x, y + 17, half - 2, true, () -> choose(TileLook.NONE));
                int strength = Math.round(TileLook.opacity(tile == null ? "" : tile.key) / 2.55f);
                pad.fill(x, y, room, 14, pad.scheme.inner);
                pad.fill(x, y, room * strength / 100, 14, pad.scheme.over);
                pad.middle("Strength: " + strength + "%", x + room / 2, y + 3, pad.scheme.text);
            }
            case NAME -> {
                if (tile != null && tile.hasName()) {
                    boolean hidden = Eclipse.CONFIG.get(tile.key + ".name", "").equals("Hidden");
                    pad.button("Name: " + (hidden ? "Hidden" : "Shown"), x, y, room, true, () -> {
                        Eclipse.CONFIG.set(tile.key + ".name", hidden ? "Shown" : "Hidden");
                        Settings.save();
                    });
                }
            }
            default -> {
            }
        }
        String normal = tile == null && part == Part.BACKGROUND ? TileLook.DARK : same;
        int beside = part == Part.BACKGROUND ? half : 0;
        pad.button(same, x + beside, y + 17, room - beside, !List.of(normal, "").contains(Eclipse.CONFIG.get(key(), "")), () -> choose(normal));
    }

    private void end(int x, int y, int width, String label, int rgb, boolean last, boolean active) {
        pad.plate(x, y, width, 14, active ? pad.scheme.card : pad.scheme.inner, active, active && second == last && !tint().isFlat());
        pad.fill(x + 3, y + 3, 8, 8, active ? 0xFF000000 | rgb : pad.scheme.track);
        pad.text(label, x + 14, y + 3, active ? pad.scheme.text : pad.scheme.faint);
        if (active) pad.spot(x, y, width, 14, () -> {
            click();
            second = last;
            pick();
        });
    }

    private static int darker(int rgb) {
        return Stage.blend(0xFF000000 | rgb, 0xFF000000, 0.55f) & 0xFFFFFF;
    }

    private int iconRows() {
        return Math.max(1, (top + high - 22 - editor() - 30) / CELL);
    }

    private void icons(int mouseX, int mouseY, GuiGraphicsExtractor g) {
        int x = right() + 100;
        int y = editor() + 12;
        int room = left + wide - 6 - x;
        int each = room / (tile.game ? 3 : 2);
        pad.button("No icon", x, y, each - 2, true, () -> choose(HudIcons.NONE));
        pad.button("My pictures", x + each, y, each - 2, true, () -> Util.getPlatform().openPath(HudIcons.folder()));
        if (tile.game) pad.button("Normal", x + 2 * each, y, each, true, () -> choose(""));
        x = right();
        y += 18;
        int columns = space() / CELL;
        int lines = Math.ceilDiv(icons.size(), columns);
        firstIcon = Math.clamp(firstIcon, 0, Math.max(0, lines - iconRows()));
        pad.fill(x, y, columns * CELL, iconRows() * CELL, pad.scheme.inner);
        if (icons.isEmpty()) pad.text("Nothing found", x + 4, y + 5, pad.scheme.faint);
        FirstDraw slowly = new FirstDraw();
        String chosen = tile.icon();
        for (int i = firstIcon * columns; i < Math.min(icons.size(), (firstIcon + iconRows()) * columns); i++) {
            Icon icon = icons.get(i);
            int cellX = x + i % columns * CELL;
            int cellY = y + (i / columns - firstIcon) * CELL;
            boolean over = pad.over(cellX, cellY, CELL, CELL);
            if (over || icon.id.equals(chosen)) pad.fill(cellX, cellY, CELL, CELL, (over ? 0x60000000 : 0xC0000000) | pad.scheme.accent() & 0xFFFFFF);
            if (icon.stack == null) HudIcons.draw(g, icon.id, cellX + 1, cellY + 1, 16);
            else if (slowly.allows(icon.stack)) g.item(icon.stack, cellX + 1, cellY + 1);
            if (over) g.setTooltipForNextFrame(Component.literal(icon.name), mouseX, mouseY);
            pad.spot(cellX, cellY, CELL, CELL, () -> {
                click();
                choose(icon.id);
            });
        }
    }

    /** Only how the tile looks. Where it is and what it shows stays. */
    private void reset() {
        if (tile == null) {
            Eclipse.CONFIG.set(TileLook.ACCENT, TileLook.NORMAL);
            Eclipse.CONFIG.set(TileLook.BORDER, TileLook.BORDERS.getFirst());
            Eclipse.CONFIG.set(TileLook.BEHIND, TileLook.DARK);
            Eclipse.CONFIG.set(TileLook.STRENGTH, 70);
            for (String key : List.of(TileLook.NAME, TileLook.TEXT)) Eclipse.CONFIG.set(key, "");
        } else {
            for (String end : List.of(".colour", ".border", ".background")) Eclipse.CONFIG.set(tile.key + end, TileLook.SAME);
            for (String end : List.of(".strength", ".name_colour", ".letters", ".name", ".icon")) Eclipse.CONFIG.set(tile.key + end, "");
        }
        Settings.save();
        pick();
    }

    private static boolean within(double x, double y, int left, int top, int width, int height) {
        return x >= left && x < left + width && y >= top && y < top + height;
    }

    private Drag dragAt(double x, double y) {
        int from = editor() + 12;
        if (part == Part.ICON) return Drag.NONE;
        if (within(x, y, right(), from, SQUARE, SQUARE - 20)) return Drag.SQUARE;
        if (within(x, y, right(), from + SQUARE - 16, SQUARE, 10)) return Drag.HUE;
        int side = right() + SQUARE + 10;
        return part == Part.BACKGROUND && within(x, y, side, from + 68, left + wide - 6 - side, 14) ? Drag.STRENGTH : Drag.NONE;
    }

    private void drag(double x, double y) {
        float across = Math.clamp((float) (x - right()) / (SQUARE - 1), 0, 1);
        switch (drag) {
            case SQUARE -> {
                strong = across;
                bright = 1 - Math.clamp((float) (y - editor() - 12) / (SQUARE - 21), 0, 1);
            }
            case HUE -> hue = Math.min(across, 0.999f);
            case STRENGTH -> {
                int side = right() + SQUARE + 10;
                Eclipse.CONFIG.set(tile == null ? TileLook.STRENGTH : tile.key + ".strength", Math.clamp(Math.round((x - side) * 100 / (left + wide - 6 - side)), 0, 100));
                return;
            }
            default -> {
                return;
            }
        }
        change(Mth.hsvToRgb(hue, strong, bright) & 0xFFFFFF);
        code.setValue("#%06X".formatted(colour()));
    }

    @Override
    public boolean mouseClicked(MouseButtonEvent event, boolean doubled) {
        if (super.mouseClicked(event, doubled)) return true;
        clearFocus();
        drag = dragAt(event.x(), event.y());
        if (drag == Drag.NONE) pad.click(event.x(), event.y());
        else drag(event.x(), event.y());
        return true;
    }

    @Override
    public boolean mouseDragged(MouseButtonEvent event, double dragX, double dragY) {
        if (drag == Drag.NONE) return super.mouseDragged(event, dragX, dragY);
        drag(event.x(), event.y());
        return true;
    }

    @Override
    public boolean mouseReleased(MouseButtonEvent event) {
        if (drag == Drag.NONE) return super.mouseReleased(event);
        drag = Drag.NONE;
        Settings.save();
        return true;
    }

    @Override
    public boolean mouseScrolled(double x, double y, double scrollX, double scrollY) {
        int by = (int) Math.signum(scrollY);
        if (x < left + LIST) first -= 2 * by;
        else if (part == Part.ICON) firstIcon -= by;
        return true;
    }

    @Override
    public void onFilesDrop(List<Path> files) {
        if (tile == null || !tile.hasIcon()) {
            news = "Choose a tile with an icon first";
            return;
        }
        Widget wanted = tile;
        Util.ioPool().execute(() -> {
            String added = "";
            String problem = "";
            for (Path file : files) {
                try {
                    added = HudIcons.add(file, HudIcons.folder());
                } catch (IOException | RuntimeException e) {
                    problem = e.getMessage() == null ? "Could not read the picture" : e.getMessage();
                    Eclipse.LOG.warn("Could not add the icon {}: {}", file, e.toString());
                }
            }
            String name = added;
            String wrong = problem;
            minecraft.execute(() -> {
                open(wanted, Part.ICON);
                if (!name.isEmpty()) choose(HudIcons.FILE + name);
                news = wrong;
            });
        });
    }

    /** A code typed into the box is only saved here. */
    @Override
    public void removed() {
        Settings.save();
    }

    @Override
    public void onClose() {
        minecraft.setScreen(back);
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
