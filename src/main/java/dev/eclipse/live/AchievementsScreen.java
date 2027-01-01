package dev.eclipse.live;

import dev.eclipse.live.Achievements.Medal;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

/** All medals, with the way to the next one. */
final class AchievementsScreen extends Screen {
    private static final int TOP = 34;
    private static final int WIDE = 196;
    private static final int HIGH = 38;
    private static final int GAP = 4;
    /** One that is not earned. */
    private static final int EMPTY = 0xFF50505E;

    private final Screen back;
    private final Map<Medal, Double> values = new EnumMap<>(Medal.class);
    private int ticks;
    /** In rows. */
    private int first;

    AchievementsScreen(Screen back) {
        super(Component.literal("Achievements"));
        this.back = back;
        count();
    }

    private void count() {
        Achievements.Source source = Achievements.source();
        for (Medal medal : Medal.values()) values.put(medal, medal.value(source));
    }

    @Override
    public void tick() {
        if (++ticks % 20 == 0) count();
    }

    /** Also what was reached since it was last remembered. */
    private int rank(Medal medal) {
        return Math.max(medal.earned(), medal.rank(values.get(medal)));
    }

    private int columns() {
        return Math.clamp((width - 12) / (WIDE + GAP), 1, 3);
    }

    private int rows() {
        return Math.max(1, (height - TOP - 4) / (HIGH + GAP));
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor g, int mouseX, int mouseY, float delta) {
        super.extractRenderState(g, mouseX, mouseY, delta);
        Scheme scheme = Scheme.now();
        Medal[] all = Medal.values();
        int columns = columns();
        int left = (width - columns * (WIDE + GAP) + GAP) / 2;
        g.centeredText(font, title, width / 2, 8, Scheme.title());
        int earned = 0;
        for (Medal medal : all) earned += rank(medal);
        int most = all.length * Achievements.RANKS.size();
        String sum = earned + " of " + most + " medals";
        g.centeredText(font, sum, width / 2, 19, 0xFF9A9AAE);
        first = Math.clamp(first, 0, Math.max(0, (all.length + columns - 1) / columns - rows()));
        for (int i = first * columns; i < Math.min(all.length, (first + rows()) * columns); i++) {
            int x = left + i % columns * (WIDE + GAP);
            int y = TOP + (i / columns - first) * (HIGH + GAP);
            boolean over = mouseX >= x && mouseX < x + WIDE && mouseY >= y && mouseY < y + HIGH;
            draw(g, scheme, all[i], x, y, over);
            if (over) g.setComponentTooltipForNextFrame(font, about(all[i], values.get(all[i]), rank(all[i])), mouseX, mouseY);
        }
    }

    private void draw(GuiGraphicsExtractor g, Scheme scheme, Medal medal, int x, int y, boolean over) {
        int rank = rank(medal);
        int colour = rank == 0 ? EMPTY : Achievements.COLOURS[rank - 1];
        double value = values.get(medal);
        g.fill(x, y, x + WIDE, y + HIGH, 0xFF000000 | (over ? scheme.over : scheme.card));
        g.fill(x, y, x + 2, y + HIGH, colour);
        g.fill(x + 7, y + 7, x + 31, y + 31, colour);
        g.fill(x + 8, y + 8, x + 30, y + 30, 0xFF000000 | scheme.inner);
        g.item(medal.icon.getDefaultInstance(), x + 11, y + 11);
        g.text(font, medal.label, x + 37, y + 5, scheme.text, scheme.shadow());
        for (int i = 0; i < medal.steps.length; i++) {
            int at = x + WIDE - 6 - (medal.steps.length - i) * 7;
            g.fill(at, y + 6, at + 5, y + 11, i < rank ? Achievements.COLOURS[i] : scheme.track);
        }
        boolean done = rank == medal.steps.length;
        double next = done ? medal.steps[rank - 1] : medal.steps[rank];
        String far = done ? Market.coins(value) : Market.coins(value) + " / " + Market.coins(next);
        g.text(font, far, x + WIDE - 6 - font.width(far), y + 17, scheme.faint, scheme.shadow());
        g.text(font, done ? "Complete" : "Next: " + Achievements.RANKS.get(rank), x + 37, y + 17, scheme.faint, scheme.shadow());
        int wide = WIDE - 43;
        g.fill(x + 37, y + 30, x + 37 + wide, y + 32, scheme.track);
        g.fill(x + 37, y + 30, x + 37 + (int) (wide * (done ? 1 : Math.clamp(value / next, 0, 1))), y + 32, Achievements.COLOURS[Math.min(rank, medal.steps.length - 1)]);
    }

    private static List<Component> about(Medal medal, double value, int rank) {
        List<Component> lines = new ArrayList<>();
        lines.add(Component.literal(medal.label).withColor(Scheme.title() & 0xFFFFFF));
        lines.add(Component.literal("§7" + medal.about + ": §f" + Market.coins(value)));
        for (int i = 0; i < medal.steps.length; i++) lines.add(Component.literal((i < rank ? "✔ " : "✘ ") + Achievements.RANKS.get(i) + " at " + Market.coins(medal.steps[i])).withColor(i < rank ? Achievements.COLOURS[i] & 0xFFFFFF : 0x77778A));
        return lines;
    }

    @Override
    public boolean mouseScrolled(double x, double y, double sideways, double up) {
        first -= (int) Math.signum(up);
        return true;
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
