package dev.eclipse.live;

import dev.eclipse.Eclipse;
import dev.eclipse.live.RngTargets.Activity;
import dev.eclipse.live.RngTargets.Target;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import java.util.function.Predicate;
import java.util.stream.Collectors;
import java.util.stream.Stream;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.ContainerInput;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.component.ItemLore;

/** Sets the RNG meter in /rng by the rules you made for each boss. */
// shortcut: nobody has shown us the menus of /rng, so it goes by the names of the bosses and items in them. "Copy server text" has them once someone reports a problem
final class MeterSwitch {
    /** From is an item's id, or empty for anything. */
    record Rule(String activity, String from, long at, String to) {
        /** Or null when the file was changed by hand and it makes no sense. */
        static Rule parse(String line) {
            String[] parts = line.split("\\|", -1);
            if (parts.length != 4 || !parts[2].matches("\\d{1,9}")) return null;
            Activity activity = RngTargets.ALL.stream().filter(each -> each.id().equals(parts[0])).findFirst().orElse(null);
            return activity == null || !parts[1].isEmpty() && target(activity, parts[1]) == null || target(activity, parts[3]) == null ? null : new Rule(parts[0], parts[1], Long.parseLong(parts[2]), parts[3]);
        }

        String line() {
            return String.join("|", activity, from, String.valueOf(at), to);
        }
    }

    static final String KEY = "rng_switch";
    private static final String RULES = "rng_switch.rules";
    /** What each meter is on, because DragSim's site does not tell. */
    private static final String ON = "rng_switch.on";
    /** The switches to undo once the item dropped, as rules. */
    private static final String LAST = "rng_switch.last";
    /** How long the server has to answer. */
    private static final long ANSWER = 4000;
    /** Between two clicks. */
    private static final long PAUSE = 300;
    private static final long AGAIN = 10_000;
    private static final int TRIES = 3;

    private String read = "";
    private List<Rule> rules = List.of();
    private int ticks;

    /** What it is about to set, or null. */
    private Rule job;
    /** What the meter was on before, because the menu can tell the new one first. */
    private String before = "";
    /** What was on the pages it has clicked something on. */
    private final Set<String> passed = new HashSet<>();
    /** Whether it went into the menu of the boss, and whether it clicked the item. */
    private boolean opened;
    private boolean picked;
    private boolean clicking;
    private long until;
    private long next;

    /** The boss and its meter at the last try, because every new boss is worth another one. */
    private String tried = "";
    private int tries;
    private final Set<Rule> failed = new HashSet<>();
    private final Set<String> asked = new HashSet<>();
    /** How much was on a meter when it was switched, by the site's id. */
    private final Map<String, Long> switched = new HashMap<>();

    /** Until when the menus that open belong to /rng. */
    private long menus;

    void tick(Minecraft mc, long now) {
        if (mc.player == null) {
            job = null;
            return;
        }
        ticks++;
        if (mc.screen instanceof AbstractContainerScreen<?> screen && (now < menus || Text.clean(screen.getTitle().getString()).contains("rng"))) {
            menus = now + 1000;
            if (ticks % 10 == 0) look(screen);
        }
        if (job != null) {
            work(mc, now);
            return;
        }
        // Never while a boss can kill you behind the menu.
        if (ticks % 20 != 0 || !Eclipse.CONFIG.on(KEY, false) || mc.screen != null || now < next || Widget.SLAYER_TIMER.fighting()) return;
        for (Activity activity : RngTargets.ALL) {
            List<Rule> own = rules(activity);
            Long filled = own.isEmpty() ? null : Widget.METER.filled(mc, now, activity);
            if (filled == null) continue;
            String on = on(activity);
            Rule last = last(activity);
            // You picked something else since.
            if (last != null && !last.to.equals(on)) setLast(activity, last = null);
            long settled = settled(switched, activity.id(), filled);
            Rule rule = next(own, on, settled);
            if (rule == null) rule = back(own, last, on, settled);
            // A full meter waits, but what you had on it would be lost.
            if (rule != null && on.isEmpty() && !canReturn(own, rule)) rule = null;
            if (rule == null) {
                if (on.isEmpty() && asked.add(activity.id())) PriceCheck.say(mc, "Auto RNG meter does not know what your meter for " + activity.name() + " is on, so it could not go back to that after the drop. Pick it once in /rng, or in the rules of Auto RNG meter.");
                continue;
            }
            String state = activity.id() + filled;
            if (!state.equals(tried)) tries = 0;
            tried = state;
            if (tries >= TRIES) continue;
            job = rule;
            before = on;
            passed.clear();
            opened = picked = false;
            until = now + ANSWER;
            mc.player.connection.sendCommand("rng");
            return;
        }
    }

    /**
     * The rule to follow, or null. The one with the most on the meter counts, unless it is already on what that one wants. Each switch goes to a later rule
     * then, so rules can never take turns while the meter fills.
     */
    static Rule next(List<Rule> rules, String on, long filled) {
        List<Rule> sorted = rules.stream().filter(rule -> rule.at <= filled).sorted(Comparator.comparingLong((Rule rule) -> -rule.at).thenComparing(rule -> rule.from.isEmpty())).toList();
        for (Rule rule : sorted) {
            if (rule.to.equals(on)) return null;
            if (rule.from.isEmpty() || rule.from.equals(on)) return rule;
        }
        return null;
    }

    /** After the drop the meter goes back to what it was on, unless your rules say what it is on then. Null when there is nothing to undo. */
    static Rule back(List<Rule> rules, Rule last, String on, long filled) {
        if (last == null || filled >= last.at || !last.to.equals(on) || rules.stream().anyMatch(rule -> rule.at <= filled && rule.to.equals(on))) return null;
        return new Rule(last.activity, on, 0, last.from);
    }

    /** Whether your rules say what comes after the drop, so it does not have to know what the meter was on. */
    static boolean canReturn(List<Rule> rules, Rule rule) {
        return rule.at == 0 || rules.stream().anyMatch(other -> other.at == 0 && (other.from.isEmpty() || other.from.equals(rule.to) || other.to.equals(rule.to)));
    }

    /** What to undo later. Several switches in one round go back to where the first one started. */
    static Rule undo(Rule done, String before, Rule last) {
        if (done.at == 0 || before.isEmpty() || before.equals(done.to)) return null;
        String from = last != null && last.to.equals(before) ? last.from : before;
        return from.equals(done.to) ? null : new Rule(done.activity, from, done.at, done.to);
    }

    /** DragSim's site can be a few bosses behind, and that must not undo a switch. A meter that started over has far less. */
    static long settled(Map<String, Long> switched, String id, long filled) {
        Long at = switched.get(id);
        if (at == null || filled >= at) return filled;
        if (filled * 2 >= at) return at;
        switched.remove(id);
        return filled;
    }

    /** One step through the menus. */
    private void work(Minecraft mc, long now) {
        if (now > until) {
            fail(mc, now);
            return;
        }
        if (!(mc.screen instanceof AbstractContainerScreen<?> screen)) {
            // Some menus close when you pick something.
            if (picked) done(mc);
            return;
        }
        if (now < next) return;
        List<Slot> slots = slots(screen);
        // The items come a moment after the menu.
        if (slots.isEmpty()) return;
        String page = page(slots);
        if (picked) {
            if (!passed.contains(page)) done(mc);
            return;
        }
        // The old page stays for a moment after a click.
        if (passed.contains(page)) return;
        Activity activity = activity(job.activity);
        if (opened || activity.equals(activity(screen, slots))) {
            look(screen);
            before = on(activity);
            Target wanted = target(activity, job.to);
            Slot item = slots.stream().filter(slot -> RngMeter.key(slot.getItem()).equals(RngMeter.key(wanted.name()))).findFirst().orElse(null);
            if (item != null && isOn(item)) {
                done(mc);
                return;
            }
            picked = item != null;
            press(mc, screen, item != null ? item : named(slots, name -> name.matches("next(?: page)?")), page, now);
            return;
        }
        Slot boss = named(slots, name -> Text.hasWords(name, activity.name().toLowerCase(Locale.ROOT)));
        opened = boss != null;
        press(mc, screen, boss != null ? boss : named(slots, name -> name.matches(".*\\b(?:" + group(activity) + ")\\b.*")), page, now);
    }

    private void press(Minecraft mc, AbstractContainerScreen<?> screen, Slot slot, String page, long now) {
        if (slot == null) return;
        passed.add(page);
        next = now + PAUSE;
        until = now + ANSWER;
        clicking = true;
        mc.gameMode.handleContainerInput(screen.getMenu().containerId, slot.index, 0, ContainerInput.PICKUP, mc.player);
        clicking = false;
    }

    private void done(Minecraft mc) {
        Activity activity = activity(job.activity);
        setOn(activity, job.to);
        setLast(activity, undo(job, before, last(activity)));
        switched.put(job.activity, job.at);
        failed.remove(job);
        PriceCheck.say(mc, "RNG meter for " + activity.name() + ": " + (before.isEmpty() || before.equals(job.to) ? "" : target(activity, before).name() + " > ") + target(activity, job.to).name() + ".");
        close(mc);
    }

    private void fail(Minecraft mc, long now) {
        next = now + AGAIN;
        if (++tries == TRIES && failed.add(job)) {
            PriceCheck.say(mc, "Could not set your RNG meter for " + activity(job.activity).name() + " to " + target(activity(job.activity), job.to).name() + (picked ? ", because nothing changed after the click" : ", because it is not in the menus of /rng") + ". Set it yourself, and send what Developer, Copy server text copies.");
        }
        close(mc);
    }

    private void close(Minecraft mc) {
        job = null;
        if (mc.screen instanceof AbstractContainerScreen<?>) mc.player.closeContainer();
    }

    /** Remembers what you pick yourself. */
    void clicked(Minecraft mc, int index, long now) {
        if (clicking || now > menus || !(mc.screen instanceof AbstractContainerScreen<?> screen) || index < 0 || index >= screen.getMenu().slots.size()) return;
        Slot slot = screen.getMenu().getSlot(index);
        Activity activity = activity(screen, slots(screen));
        if (activity != null && slot.hasItem() && !(slot.container instanceof Inventory) && !isOn(slot)) learn(activity, slot);
    }

    /** What the menu says it is on is always right. */
    private void look(AbstractContainerScreen<?> screen) {
        List<Slot> slots = slots(screen);
        Activity activity = activity(screen, slots);
        if (activity != null) slots.stream().filter(MeterSwitch::isOn).findFirst().ifPresent(slot -> learn(activity, slot));
    }

    private void learn(Activity activity, Slot slot) {
        activity.targets().stream().filter(target -> RngMeter.key(target.name()).equals(RngMeter.key(slot.getItem()))).findFirst().ifPresent(target -> setOn(activity, target.id()));
    }

    boolean inMenus(long now) {
        return now < menus || job != null;
    }

    /** Whether it takes care of this one, so nobody has to tell you what to pick. */
    boolean handles(Activity activity) {
        return Eclipse.CONFIG.on(KEY, false) && !rules(activity).isEmpty();
    }

    private static List<Slot> slots(AbstractContainerScreen<?> screen) {
        return screen.getMenu().slots.stream().filter(slot -> slot.hasItem() && !(slot.container instanceof Inventory)).toList();
    }

    private static String page(List<Slot> slots) {
        return slots.stream().map(slot -> slot.index + name(slot) + lore(slot) + slot.getItem().hasFoil()).collect(Collectors.joining("\n"));
    }

    private static String name(Slot slot) {
        return Text.clean(slot.getItem().getHoverName().getString()).strip();
    }

    private static List<String> lore(Slot slot) {
        return slot.getItem().getOrDefault(DataComponents.LORE, ItemLore.EMPTY).lines().stream().map(line -> line.getString()).toList();
    }

    /** The shortest name that fits, because it is the closest. */
    private static Slot named(List<Slot> slots, Predicate<String> fits) {
        return slots.stream().filter(slot -> fits.test(name(slot))).min(Comparator.comparingInt(slot -> name(slot).length())).orElse(null);
    }

    private static boolean isOn(Slot slot) {
        return lore(slot).stream().anyMatch(MeterSwitch::isOn);
    }

    /** Whether a line of an item says that the meter is on it. A click could take it off then. */
    static boolean isOn(String lore) {
        return Text.uncoloured(lore).toLowerCase(Locale.ROOT).matches("\\W*(?:(?:currently |already )?selected\\W*|click to (?:deselect|unselect|remove).*)");
    }

    /** Where a menu could put it, when it has groups. */
    private static String group(Activity activity) {
        String id = activity.id();
        return id.startsWith("dragon") ? "dragons?" : id.startsWith("mine") ? "mining" : id.startsWith("dungeon") ? "dungeons?|catacombs" : id.startsWith("wormhole") ? "wormholes?" : id.equals("the_disturbed") ? "disturbed" : "slayers?";
    }

    /** By the title, or by what is in the menu. */
    private static Activity activity(AbstractContainerScreen<?> screen, List<Slot> slots) {
        String title = screen.getTitle().getString();
        return RngTargets.ALL.stream().filter(activity -> Text.hasWords(title, activity.name())).max(Comparator.comparingInt(activity -> activity.name().length()))
            .orElseGet(() -> RngMeter.shown(slots.stream().map(slot -> RngMeter.key(slot.getItem())).collect(Collectors.toSet())));
    }

    private static Activity activity(String id) {
        return RngTargets.ALL.stream().filter(activity -> activity.id().equals(id)).findFirst().orElseThrow();
    }

    static Target target(Activity activity, String id) {
        return activity.targets().stream().filter(target -> target.id().equals(id)).findFirst().orElse(null);
    }

    /** The id of what a meter is on, or nothing when that is not known. */
    String on(Activity activity) {
        return ons().getOrDefault(activity.id(), "");
    }

    void setOn(Activity activity, String target) {
        Map<String, String> all = ons();
        if (target.equals(all.put(activity.id(), target))) return;
        Eclipse.CONFIG.set(ON, all.entrySet().stream().map(each -> each.getKey() + "|" + each.getValue()).collect(Collectors.joining("\n")));
        Settings.save();
    }

    private static Map<String, String> ons() {
        Map<String, String> all = new TreeMap<>();
        for (Activity activity : RngTargets.ALL) Eclipse.CONFIG.get(ON, "").lines().filter(line -> line.startsWith(activity.id() + "|")).map(line -> line.substring(activity.id().length() + 1)).filter(id -> target(activity, id) != null).forEach(id -> all.put(activity.id(), id));
        return all;
    }

    private static Rule last(Activity activity) {
        return Eclipse.CONFIG.get(LAST, "").lines().map(Rule::parse).filter(rule -> rule != null && rule.activity.equals(activity.id())).findFirst().orElse(null);
    }

    private static void setLast(Activity activity, Rule last) {
        Eclipse.CONFIG.set(LAST, Stream.concat(Eclipse.CONFIG.get(LAST, "").lines().filter(line -> !line.startsWith(activity.id() + "|")), Stream.ofNullable(last).map(Rule::line)).collect(Collectors.joining("\n")));
        Settings.save();
    }

    List<Rule> rules(Activity activity) {
        String saved = Eclipse.CONFIG.get(RULES, "");
        if (!saved.equals(read)) {
            read = saved;
            rules = saved.lines().map(Rule::parse).filter(rule -> rule != null).toList();
        }
        return rules.stream().filter(rule -> rule.activity.equals(activity.id())).toList();
    }

    void setRules(Activity activity, List<Rule> changed) {
        rules(activity);
        Eclipse.CONFIG.set(RULES, Stream.concat(rules.stream().filter(rule -> !rule.activity.equals(activity.id())), changed.stream()).map(Rule::line).collect(Collectors.joining("\n")));
        Settings.save();
        // Something else is worth another try.
        tried = "";
        failed.clear();
    }

    /** All bosses, with a button for the rules of each. */
    PhraseScreen screen() {
        return new PhraseScreen("Auto RNG meter", "", new RngMeter.Lines() {
            @Override
            public List<String> phrases() {
                return RngTargets.ALL.stream().map(activity -> {
                    int count = rules(activity).size();
                    return (count == 0 ? "§7" : "§6") + activity.name() + (count == 0 ? "" : "§f: " + count + (count == 1 ? " rule" : " rules"));
                }).toList();
            }

            @Override
            public String action() {
                return "Rules";
            }

            @Override
            public boolean use(String line) {
                String name = Text.uncoloured(line).split(":", 2)[0];
                RngTargets.ALL.stream().filter(activity -> activity.name().equals(name)).findFirst().ifPresent(activity -> Minecraft.getInstance().setScreen(new MeterScreen(activity)));
                return true;
            }
        });
    }
}
