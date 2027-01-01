package dev.eclipse.live;

import java.util.List;
import java.util.stream.Stream;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.ConfirmScreen;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;

/** Every film of every drop: play it, switch it off or remove it. */
final class DropScenesScreen extends Screen {
    private static final int TOP = 50;
    private static final int ROW = 14;
    private static final int LIST = 160;
    private static final int LINE = 22;
    private static final int GREY = 0xFF9A9AAE;
    private final DropScenes scenes;
    private final Screen back;
    private final PhraseList off = DropScenes.Unwanted.OFF;
    private final PhraseList removed = DropScenes.Unwanted.REMOVED;
    private String search = "";
    private DropScenes.Film chosen;
    /** Of the chosen drop's films, read from the films themselves. */
    private List<String> names = List.of();
    private int first;

    DropScenesScreen(DropScenes scenes, Screen back) {
        super(Component.literal("Drop scenes"));
        this.scenes = scenes;
        this.back = back;
    }

    /** What is left of a drop's films. */
    private List<Integer> left(DropScenes.Film film) {
        return DropScenes.without(film, removed.phrases());
    }

    private List<DropScenes.Film> films() {
        return DropScenes.all().filter(film -> !left(film).isEmpty() && Text.hasWords(film.title(), search)).toList();
    }

    private void choose(DropScenes.Film film) {
        chosen = film;
        names = film == null ? List.of() : film.takes().stream().map(take -> name(take.get().getClass().getSimpleName())).toList();
    }

    /** "WardenHeartScene" is "Warden Heart". */
    static String name(String type) {
        return type.replaceFirst("Scene$", "").replaceAll("(?<=[a-z])(?=[A-Z])", " ");
    }

    @Override
    protected void init() {
        if (chosen == null || left(chosen).isEmpty()) choose(films().stream().findFirst().orElse(null));
        EditBox box = new EditBox(font, side(), 26, LIST, 18, Component.literal("Search"));
        box.setHint(Component.literal("Search a drop"));
        box.setValue(search);
        box.setResponder(text -> {
            search = text;
            first = 0;
        });
        addRenderableWidget(box);
        int gone = removed.phrases().size();
        if (gone > 0) button("Bring back " + gone + " removed", side(), height - 24, LIST, () -> removed.replace(List.of()));
        if (chosen == null) return;
        DropScenes.Film film = chosen;
        List<Integer> takes = left(film);
        line(film, takes, TOP);
        for (int i = 0; i < takes.size(); i++) {
            int take = takes.get(i);
            int y = TOP + (i + 1) * LINE;
            button("Play", buttons(), y, 40, () -> scenes.play(film, take));
            line(film, List.of(take), y);
        }
    }

    /** The switch and the button to remove, for one film or for all of a drop. */
    private void line(DropScenes.Film film, List<Integer> takes, int y) {
        List<String> ids = takes.stream().map(take -> DropScenes.id(film, take)).toList();
        boolean on = !off.phrases().containsAll(ids);
        button(on ? "On" : "Off", buttons() + 43, y, 34, () -> off.replace(on ? Stream.concat(off.phrases().stream(), ids.stream()).distinct().toList() : off.phrases().stream().filter(id -> !ids.contains(id)).toList()));
        addRenderableWidget(Sleek.of(Component.literal("Remove"), button -> minecraft.setScreen(new ConfirmScreen(yes -> {
            if (yes) removed.replace(Stream.concat(removed.phrases().stream(), ids.stream()).distinct().toList());
            minecraft.setScreen(this);
        }, Component.literal(ids.size() == 1 ? "Remove this film?" : "Remove all " + ids.size() + " films?"), Component.literal(film.title() + (ids.size() == 1 ? ": " + names.get(takes.getFirst()) : "") + "\nIt never plays again and leaves this list, until you bring back what you removed."))))
            .bounds(buttons() + 80, y, 50, 18).build());
    }

    private Button button(String label, int x, int y, int wide, Runnable press) {
        return addRenderableWidget(Sleek.of(Component.literal(label), button -> {
            press.run();
            rebuildWidgets();
        }).bounds(x, y, wide, 18).build());
    }

    private int side() {
        return width / 2 - 200;
    }

    private int buttons() {
        return side() + 270;
    }

    private int rows() {
        return Math.max(1, (height - 28 - TOP) / ROW);
    }

    @Override
    public boolean mouseClicked(MouseButtonEvent event, boolean doubled) {
        if (scenes.playing()) {
            scenes.stop();
            return true;
        }
        if (super.mouseClicked(event, doubled)) return true;
        int row = Math.floorDiv((int) event.y() - TOP, ROW);
        List<DropScenes.Film> films = films();
        if (event.x() < side() || event.x() >= side() + LIST || row < 0 || row >= rows() || first + row >= films.size()) return false;
        choose(films.get(first + row));
        rebuildWidgets();
        return true;
    }

    @Override
    public boolean mouseScrolled(double x, double y, double sideways, double up) {
        first = Math.clamp(first - 3 * (int) Math.signum(up), 0, Math.max(0, films().size() - rows()));
        return true;
    }

    /** Nothing in front of a film, and nothing that blurs it. */
    @Override
    public void extractBackground(GuiGraphicsExtractor g, int mouseX, int mouseY, float delta) {
        if (!scenes.playing()) super.extractBackground(g, mouseX, mouseY, delta);
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor g, int mouseX, int mouseY, float delta) {
        if (scenes.playing()) {
            g.centeredText(font, "Click to stop", width / 2, height - 12, GREY);
            return;
        }
        super.extractRenderState(g, mouseX, mouseY, delta);
        g.centeredText(font, title, width / 2, 10, Scheme.title());
        List<DropScenes.Film> films = films();
        if (films.isEmpty()) g.text(font, "Nothing found", side() + 4, TOP + 3, GREY);
        for (int i = first; i < Math.min(films.size(), first + rows()); i++) {
            DropScenes.Film film = films.get(i);
            int y = TOP + (i - first) * ROW;
            boolean pointed = mouseX >= side() && mouseX < side() + LIST && mouseY >= y && mouseY < y + ROW;
            g.fill(side(), y, side() + LIST, y + ROW - 1, film == chosen ? 0xC0404058 : pointed ? 0xB0303040 : 0xC0101018);
            int on = DropScenes.without(film, off.phrases(), removed.phrases()).size();
            String count = on == 0 ? "Off" : on + "/" + film.takes().size();
            g.text(font, font.plainSubstrByWidth(film.title(), LIST - 12 - font.width(count)), side() + 4, y + 3, on == 0 ? GREY : -1);
            g.text(font, count, side() + LIST - 4 - font.width(count), y + 3, GREY);
        }
        if (chosen == null) return;
        int x = side() + LIST + 10;
        g.text(font, chosen.title(), x, 31, Scheme.title());
        List<Integer> takes = left(chosen);
        g.text(font, "All of them", x, TOP + 5, -1);
        for (int i = 0; i < takes.size(); i++) g.text(font, font.plainSubstrByWidth(names.get(takes.get(i)), 96), x, TOP + (i + 1) * LINE + 5, off.phrases().contains(DropScenes.id(chosen, takes.get(i))) ? GREY : -1);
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
