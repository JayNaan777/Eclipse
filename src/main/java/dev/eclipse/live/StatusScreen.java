package dev.eclipse.live;

import dev.eclipse.live.StatusText.Letter;
import dev.eclipse.live.StatusText.Sign;
import dev.eclipse.live.StatusText.Style;
import java.awt.Color;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;

/** Each text with whose head it is above, its colours and its style, and how that looks. Saved when you leave. */
final class StatusScreen extends Screen {
    private static final int ROW = 64;
    private static final int TOP = 44;
    private static final int WHO = 66;
    private static final int PALETTE = 96;
    private static final String LOOKS = "lonmk";
    private static final String PLAYER = "Player";

    private static final class Row {
        String who = StatusText.ME;
        String name = "";
        String text = "";
        String colours = "#FFC46B";
        Style style = Style.PLAIN;
        String looks = "";

        Sign sign() {
            String whose = who.equals(PLAYER) ? name.strip() : who;
            return whose.isEmpty() || text.isBlank() ? null : new Sign(whose, colours, style, looks, text);
        }
    }

    private final List<Row> all = new ArrayList<>();
    private int first = Integer.MAX_VALUE;
    private int rows;
    private int left;
    private int wide;

    StatusScreen() {
        super(Component.literal("Texts above heads"));
        for (String saved : Widget.STATUS.saved.phrases()) {
            Sign sign = Sign.parse(saved);
            if (sign == null) continue;
            Row row = new Row();
            boolean named = !sign.who().equals(StatusText.ME) && !sign.who().equals(StatusText.EVERYONE);
            row.who = named ? PLAYER : sign.who();
            row.name = named ? sign.who() : "";
            row.text = sign.text();
            row.colours = sign.colours();
            row.style = sign.style();
            row.looks = sign.looks();
            all.add(row);
        }
        if (all.isEmpty()) all.add(new Row());
    }

    @Override
    protected void init() {
        wide = Math.min(420, width - 20);
        left = (width - wide) / 2;
        rows = Math.max(1, (height - TOP - 34) / ROW);
        first = Math.clamp(first, 0, Math.max(0, all.size() - rows));
        for (int i = first; i < Math.min(all.size(), first + rows); i++) row(all.get(i), i, TOP + (i - first) * ROW);
        addRenderableWidget(Sleek.of(Component.literal("Add another"), button -> {
            all.add(new Row());
            first = Integer.MAX_VALUE;
            rebuildWidgets();
        }).bounds(width / 2 - 50, height - 26, 100, 20).build());
    }

    private void row(Row row, int i, int y) {
        addRenderableWidget(Sleek.of(Component.literal(row.who), button -> {
            row.who = row.who.equals(StatusText.ME) ? PLAYER : row.who.equals(PLAYER) ? StatusText.EVERYONE : StatusText.ME;
            rebuildWidgets();
        }).bounds(left, y, WHO, 18).build());
        int x = left + WHO + 4;
        if (row.who.equals(PLAYER)) {
            EditBox name = box(x, y, 90, "Player of row " + (i + 1), "Their name", 16, row.name);
            name.setResponder(text -> row.name = text);
            x += 94;
        }
        EditBox text = box(x, y, left + wide - 22 - x, "Text of row " + (i + 1), "What to say. &c, &l and &#FF8800 work too", 100, row.text);
        text.setResponder(said -> row.text = said);
        addRenderableWidget(Sleek.of(Component.literal("X"), button -> {
            all.remove(row);
            rebuildWidgets();
        }).bounds(left + wide - 18, y, 18, 18).build());
        addRenderableWidget(Sleek.of(Component.literal(row.style.label), button -> {
            row.style = Style.values()[(row.style.ordinal() + 1) % Style.values().length];
            rebuildWidgets();
        }).bounds(left, y + 21, WHO, 18).build());
        EditBox colours = box(left + WHO + 4, y + 21, wide - WHO - 4 - PALETTE - 4 - LOOKS.length() * 20, "Colours of row " + (i + 1), "#FF8800 or red", 200, row.colours);
        colours.setResponder(chosen -> row.colours = chosen);
        for (int k = 0; k < LOOKS.length(); k++) {
            String look = LOOKS.substring(k, k + 1);
            boolean on = row.looks.contains(look);
            addRenderableWidget(Sleek.of(Component.literal((on ? "§a§" : "§7§") + look + "BIUS?".charAt(k)), button -> {
                row.looks = on ? row.looks.replace(look, "") : row.looks + look;
                rebuildWidgets();
            }).bounds(left + wide - PALETTE - 4 - (LOOKS.length() - k) * 20 + 2, y + 21, 18, 18).build());
        }
    }

    private EditBox box(int x, int y, int wide, String about, String hint, int most, String value) {
        EditBox box = new EditBox(font, x, y, wide, 18, Component.literal(about));
        box.setMaxLength(most);
        box.setHint(Component.literal(hint));
        box.setValue(value);
        return addRenderableWidget(box);
    }

    /** From white over the full colour to black, and grey at the right end. */
    private static int palette(float across, float down) {
        if (across > 0.94f) return Color.HSBtoRGB(0, 0, 1 - down);
        return Color.HSBtoRGB(across / 0.94f, Math.min(1, down * 2 + 0.1f), Math.min(1, 2.15f - down * 2));
    }

    @Override
    public boolean mouseClicked(MouseButtonEvent event, boolean twice) {
        for (int i = first; i < Math.min(all.size(), first + rows); i++) {
            int y = TOP + (i - first) * ROW + 21;
            int x = left + wide - PALETTE;
            if (event.x() < x || event.x() >= x + PALETTE || event.y() < y || event.y() >= y + 18) continue;
            String chosen = "#%06X".formatted(palette((float) (event.x() - x) / PALETTE, (float) (event.y() - y) / 18) & 0xFFFFFF);
            Row row = all.get(i);
            row.colours = event.hasShiftDown() ? (row.colours + " " + chosen).strip() : chosen;
            rebuildWidgets();
            return true;
        }
        return super.mouseClicked(event, twice);
    }

    @Override
    public void removed() {
        List<String> wanted = all.stream().map(Row::sign).filter(sign -> sign != null).map(Sign::toString).distinct().toList();
        if (!wanted.equals(Widget.STATUS.saved.phrases())) Widget.STATUS.saved.replace(wanted);
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor g, int mouseX, int mouseY, float delta) {
        super.extractRenderState(g, mouseX, mouseY, delta);
        g.centeredText(font, title, width / 2, 10, Scheme.title());
        g.centeredText(font, "Shift-click the colours to add one more for Fade, Flow and Pulse", width / 2, 24, 0xFF9A9AAE);
        for (int i = first; i < Math.min(all.size(), first + rows); i++) {
            Row row = all.get(i);
            int y = TOP + (i - first) * ROW;
            for (int px = 0; px < PALETTE; px += 3) for (int py = 0; py < 18; py += 3) g.fill(left + wide - PALETTE + px, y + 21 + py, left + wide - PALETTE + px + 3, y + 24 + py, palette(px / (float) PALETTE, py / 18f));
            Sign sign = row.sign();
            if (sign == null) {
                g.centeredText(font, row.text.isBlank() ? "Write a text to see it here" : "Whose head? Write a name", width / 2, y + 45, 0xFF77778A);
                continue;
            }
            List<Letter> letters = StatusText.letters(sign, StatusText.seconds(), font::width);
            int half = letters.isEmpty() ? 0 : Math.round(letters.getLast().x() + font.width(letters.getLast().text())) / 2;
            g.fill(width / 2 - half - 3, y + 42, width / 2 + half + 3, y + 55, 0x60000000);
            for (Letter letter : letters) g.text(font, letter.text(), width / 2 - half + Math.round(letter.x()), y + 45 - Math.round(letter.y()), letter.colour(), true);
        }
    }

    @Override
    public boolean mouseScrolled(double x, double y, double scrollX, double scrollY) {
        first -= (int) Math.signum(scrollY);
        rebuildWidgets();
        return true;
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
