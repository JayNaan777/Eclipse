package dev.eclipse.live;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.CharacterEvent;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;

/** What to do on the left, and on the right a button that takes the next key you press. Saved when you leave. */
final class KeyScreen extends Screen {
    private static final int ROW = 24;
    private static final int LIST_TOP = 48;
    private static final int KEY = 90;

    private static final class Bind {
        String key = "";
        String text = "";
    }

    private final TextList list;
    private final String hint;
    /** What stands between the key and the rest in a saved entry. */
    private final String between;
    private final List<Bind> binds = new ArrayList<>();
    private Bind waiting;
    /** Its box is the one you type in next. */
    private Bind typing;
    /** The key you just picked is still down, and its letter does not belong into the box. */
    private boolean held;
    /** Clamped, so the empty one at the end is in view. */
    private int first = Integer.MAX_VALUE;
    private int rows;
    private int half;

    KeyScreen(String title, String hint, TextList list, String between) {
        super(Component.literal(title));
        this.list = list;
        this.hint = hint;
        this.between = between;
        for (String phrase : list.phrases()) {
            String[] parts = split(phrase, between);
            Bind bind = new Bind();
            bind.key = parts[0];
            bind.text = parts[1];
            binds.add(bind);
        }
        binds.add(typing = new Bind());
    }

    /** The key and the rest. */
    static String[] split(String phrase, String between) {
        String[] parts = phrase.strip().split(between.isBlank() ? "\\s+" : between.strip(), 2);
        return new String[] {parts[0].strip(), parts.length < 2 ? "" : parts[1].strip()};
    }

    /** An entry as it is saved, or an empty text while something is missing. */
    static String join(String key, String text, String between) {
        if (key.isEmpty() || text.isBlank()) return "";
        // Only commands have nothing but a space in between, and it is easy to forget their slash.
        return key.replace(' ', '.') + between + (between.isBlank() && !text.strip().startsWith("/") ? "/" : "") + text.strip();
    }

    @Override
    protected void init() {
        half = Math.min(180, width / 2 - 20);
        rows = Math.max(1, (height - LIST_TOP - 34) / ROW);
        first = Math.clamp(first, 0, Math.max(0, binds.size() - rows));
        int left = width / 2 - half;
        int right = width / 2 + half;
        for (int i = first; i < Math.min(binds.size(), first + rows); i++) {
            Bind bind = binds.get(i);
            int y = LIST_TOP + (i - first) * ROW;
            EditBox box = new EditBox(font, left, y, 2 * half - KEY - 30, 20, Component.literal("Entry " + (i + 1)));
            box.setMaxLength(200);
            box.setHint(Component.literal("Type here: " + hint));
            box.setValue(bind.text);
            box.setResponder(text -> bind.text = text);
            addRenderableWidget(box);
            if (bind == typing) setInitialFocus(box);
            String key = bind == waiting ? "> Press a key <" : bind.key.isEmpty() ? "Set key" : Keys.shown(bind.key);
            addRenderableWidget(Button.builder(Component.literal(key), button -> {
                waiting = bind;
                typing = null;
                rebuildWidgets();
            }).bounds(right - KEY - 25, y, KEY, 20).build());
            addRenderableWidget(Button.builder(Component.literal("X"), button -> {
                binds.remove(bind);
                rebuildWidgets();
            }).bounds(right - 20, y, 20, 20).build());
        }
        addRenderableWidget(Button.builder(Component.literal("Add another"), button -> {
            binds.add(typing = new Bind());
            first = Integer.MAX_VALUE;
            rebuildWidgets();
        }).bounds(width / 2 - 50, height - 28, 100, 20).build());
    }

    private void take(String key) {
        // One key does one thing.
        for (Bind other : binds) if (!key.isEmpty() && Keys.code(other.key) == Keys.code(key)) other.key = "";
        if (!key.isEmpty()) waiting.key = key;
        typing = waiting;
        waiting = null;
        rebuildWidgets();
    }

    @Override
    public boolean keyPressed(KeyEvent event) {
        if (waiting == null) return super.keyPressed(event);
        held = true;
        take(event.isEscape() ? "" : Keys.name(event));
        return true;
    }

    @Override
    public boolean keyReleased(KeyEvent event) {
        held = false;
        return super.keyReleased(event);
    }

    @Override
    public boolean charTyped(CharacterEvent event) {
        return held || super.charTyped(event);
    }

    @Override
    public boolean mouseClicked(MouseButtonEvent event, boolean doubled) {
        if (waiting == null) return super.mouseClicked(event, doubled);
        if (Keys.name(event).isEmpty()) {
            // You clicked something else, so what you press now is for that.
            waiting = null;
            typing = null;
            rebuildWidgets();
            return super.mouseClicked(event, doubled);
        }
        take(Keys.name(event));
        return true;
    }

    @Override
    public void removed() {
        List<String> wanted = binds.stream().map(bind -> join(bind.key, bind.text, between)).filter(entry -> !entry.isEmpty()).toList();
        if (wanted.equals(list.phrases())) return;
        List.copyOf(list.phrases()).forEach(list::remove);
        wanted.forEach(list::add);
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor g, int mouseX, int mouseY, float delta) {
        super.extractRenderState(g, mouseX, mouseY, delta);
        g.centeredText(font, title, width / 2, 14, Scheme.title());
        boolean keyless = binds.stream().anyMatch(bind -> bind.key.isEmpty() && !bind.text.isBlank());
        boolean textless = binds.stream().anyMatch(bind -> !bind.key.isEmpty() && bind.text.isBlank());
        String next = waiting != null ? "Press a key or an extra mouse button, or Escape to stop" : keyless ? "Not saved yet: click Set key and press a key" : textless ? "Not saved yet: type something on the left of the key" : "Type on the left, then click Set key and press a key";
        g.centeredText(font, next, width / 2, 30, waiting == null && (keyless || textless) ? 0xFFFF7777 : 0xFF9A9AAE);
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
