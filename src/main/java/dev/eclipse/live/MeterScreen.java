package dev.eclipse.live;

import dev.eclipse.Eclipse;
import dev.eclipse.live.MeterSwitch.Rule;
import dev.eclipse.live.RngTargets.Activity;
import dev.eclipse.live.RngTargets.Target;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;
import java.util.function.UnaryOperator;
import java.util.stream.Stream;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

/** The rules of one boss: from what, at how much on the meter, and to what it switches. */
final class MeterScreen extends Screen {
    private static final int ROW = 22;
    private static final int LIST_TOP = 86;
    private static final String ANYTHING = "Anything";
    private static final int GREY = 0xFF9A9AAE;
    private final Activity activity;
    private final List<Rule> rules;
    private int first;
    private int rows;
    private int left;
    /** Of the buttons for the items. */
    private int wide;
    /** Whether the next click on "Use the best" replaces your own rules. */
    private boolean sure;

    MeterScreen(Activity activity) {
        super(Component.literal("Auto RNG meter, " + activity.name()));
        this.activity = activity;
        rules = new ArrayList<>(Widget.METER_SWITCH.rules(activity));
    }

    @Override
    protected void init() {
        int all = Math.min(400, width - 20);
        left = (width - all) / 2;
        wide = (all - 125) / 2;
        rows = Math.max(1, (height - LIST_TOP - 20) / ROW);
        first = Math.clamp(first, 0, Math.max(0, rules.size() - rows));

        boolean on = Eclipse.CONFIG.on(MeterSwitch.KEY, false);
        button("Auto: " + (on ? "On" : "Off"), left, 28, 70, () -> {
            Eclipse.CONFIG.set(MeterSwitch.KEY, !on);
            Settings.save();
        });
        button("Add rule", left + 75, 28, 70, () -> {
            rules.add(new Rule(activity.id(), "", 0, activity.targets().getFirst().id()));
            first = Integer.MAX_VALUE; // init() clamps this, so the new one is in view
            save();
        });
        boolean asked = sure;
        sure = false;
        button(asked ? "Replace yours?" : "Use the best", left + 150, 28, 90, () -> {
            List<Rule> best = Widget.METER.best(activity);
            // Without prices there is none, and yours stay.
            if (best.isEmpty()) return;
            sure = !asked && !rules.isEmpty();
            if (sure) return;
            rules.clear();
            rules.addAll(best);
            save();
        });
        button("Back", left + all - 50, 28, 50, () -> minecraft.setScreen(Widget.METER_SWITCH.screen()));
        String now = Widget.METER_SWITCH.on(activity);
        addRenderableWidget(Button.builder(Component.literal(now.isEmpty() ? "Not known, click to pick" : name(now)), button -> pick(false, id -> Widget.METER_SWITCH.setOn(activity, id)))
            .bounds(left + 75, 50, wide + 20, 18).build());

        for (int i = first; i < Math.min(rules.size(), first + rows); i++) {
            int index = i;
            Rule rule = rules.get(i);
            int y = LIST_TOP + (i - first) * ROW;
            addRenderableWidget(Button.builder(Component.literal(rule.from().isEmpty() ? ANYTHING : name(rule.from())), button -> pick(true, id -> change(index, old -> new Rule(old.activity(), id, old.at(), old.to()))))
                .bounds(left, y, wide, 20).build());
            EditBox at = new EditBox(font, left + wide + 5, y, 60, 20, Component.literal("At how much on the meter"));
            at.setMaxLength(9);
            at.setValue(String.valueOf(rule.at()));
            at.setResponder(value -> {
                String digits = value.replaceAll("\\D", "");
                change(index, old -> new Rule(old.activity(), old.from(), digits.isEmpty() ? 0 : Long.parseLong(digits), old.to()));
            });
            addRenderableWidget(at);
            addRenderableWidget(Button.builder(Component.literal(name(rule.to())), button -> pick(false, id -> change(index, old -> new Rule(old.activity(), old.from(), old.at(), id))))
                .bounds(left + wide + 70, y, wide, 20).build());
            button("Delete", left + all - 50, y, 50, () -> {
                rules.remove(index);
                save();
            });
        }
    }

    private void button(String label, int x, int y, int wide, Runnable press) {
        addRenderableWidget(Button.builder(Component.literal(label), button -> {
            press.run();
            if (minecraft.screen == this) rebuildWidgets();
        }).bounds(x, y, wide, 20).build());
    }

    private void change(int index, UnaryOperator<Rule> change) {
        rules.set(index, change.apply(rules.get(index)));
        save();
    }

    private void save() {
        Widget.METER_SWITCH.setRules(activity, rules);
    }

    private String name(String id) {
        return MeterSwitch.target(activity, id).name();
    }

    /** A list of everything its meter can be on, and then back to here. */
    private void pick(boolean anything, Consumer<String> then) {
        Minecraft mc = minecraft;
        mc.setScreen(new PhraseScreen("Pick an item", "", new RngMeter.Lines() {
            @Override
            public List<String> phrases() {
                return Stream.concat(anything ? Stream.of(ANYTHING) : Stream.of(), activity.targets().stream().map(MeterScreen::line)).toList();
            }

            @Override
            public String action() {
                return "Pick";
            }

            @Override
            public boolean use(String line) {
                then.accept(activity.targets().stream().filter(target -> line(target).equals(line)).map(Target::id).findFirst().orElse(""));
                mc.setScreen(MeterScreen.this);
                return true;
            }
        }));
    }

    private static String line(Target target) {
        return target.name() + "§7, full at %,d".formatted(target.required());
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor g, int mouseX, int mouseY, float delta) {
        super.extractRenderState(g, mouseX, mouseY, delta);
        g.centeredText(font, title, width / 2, 12, Scheme.title());
        g.text(font, "It is now on", left, 55, GREY);
        Long filled = Widget.METER.filled(minecraft, System.nanoTime() / 1_000_000, activity);
        g.text(font, filled == null ? "meter not known yet" : "at %,d".formatted(filled), left + wide + 101, 55, GREY);
        if (rules.isEmpty()) {
            g.centeredText(font, "No rules yet, so nothing is switched", width / 2, LIST_TOP + 6, GREY);
            return;
        }
        g.centeredText(font, "After the drop it goes back to what it was on, unless a rule says otherwise", width / 2, height - 14, GREY);
        g.text(font, "From", left + 2, LIST_TOP - 11, GREY);
        g.text(font, "At", left + wide + 7, LIST_TOP - 11, GREY);
        g.text(font, "To", left + wide + 72, LIST_TOP - 11, GREY);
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
