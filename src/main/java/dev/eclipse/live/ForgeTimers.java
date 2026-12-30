package dev.eclipse.live;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.stream.Collectors;
import java.util.stream.IntStream;
import dev.eclipse.Eclipse;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.Slot;

/** Opening the forge sets a timer for everything in it, and can keep all of it in a box on the screen. */
final class ForgeTimers {
    static final String KEY = "forge_timers";
    private static final String NOW = "forge_timers.now";
    private static final Pattern DONE = Pattern.compile("(?i)(?:time (?:remaining|left): )?(?:completed|ready|done)\\b.*");
    private static List<Timers.Timer> forging;
    // shortcut: matches the usual SkyBlock wording, adjust if DragSim words it differently
    private static final Pattern LEFT = Pattern.compile("(?i)time (?:remaining|left): ((?:\\d{1,4} ?[dhms] ?)+)");
    private static final Pattern PART = Pattern.compile("(\\d+) ?([dhms])");
    private static final int EVERY = 10;

    private int ticks;

    void tick(Minecraft mc) {
        if (ticks++ % EVERY != 0 || !(mc.screen instanceof AbstractContainerScreen<?> screen) || !Eclipse.CONFIG.on(KEY, true)) return;
        if (!Text.clean(screen.getTitle().getString()).contains("forge")) return;
        List<Timers.Timer> found = new ArrayList<>();
        for (Slot slot : screen.getMenu().slots) {
            if (slot.container instanceof Inventory || !slot.hasItem()) continue;
            for (String line : Lore.of(slot.getItem())) {
                long left = left(line);
                String name = Text.plain(slot.getItem().getHoverName().getString());
                if (left > 0) Widget.TIMES.follow(name, System.currentTimeMillis() + left);
                if (left > 0 || DONE.matcher(line.strip()).matches()) found.add(new Timers.Timer(System.currentTimeMillis() + left, name));
            }
        }
        keep(found);
    }

    /** Its other menus have no times in them, so those only take away what was ready. */
    private static void keep(List<Timers.Timer> found) {
        long now = System.currentTimeMillis();
        List<Timers.Timer> next = found.isEmpty() ? forging().stream().filter(timer -> timer.ends() > now).toList() : found;
        if (same(next, forging())) return;
        forging = next.stream().sorted(Comparator.comparingLong(Timers.Timer::ends)).toList();
        Eclipse.CONFIG.set(NOW, forging.stream().map(timer -> timer.ends() + " " + timer.name()).collect(Collectors.joining("\n")));
        Settings.save();
    }

    /** The server rounds the time it shows, so a second more or less is no news. */
    static boolean same(List<Timers.Timer> a, List<Timers.Timer> b) {
        List<Timers.Timer> sorted = a.stream().sorted(Comparator.comparingLong(Timers.Timer::ends)).toList();
        return a.size() == b.size() && IntStream.range(0, a.size()).allMatch(i -> sorted.get(i).name().equals(b.get(i).name()) && (Math.abs(sorted.get(i).ends() - b.get(i).ends()) < Timers.SAME || Math.max(sorted.get(i).ends(), b.get(i).ends()) <= System.currentTimeMillis()));
    }

    /** What was in the forge when you last saw it. */
    private static List<Timers.Timer> forging() {
        return forging == null ? forging = Timers.load(Eclipse.CONFIG.get(NOW, "")) : forging;
    }

    static boolean has(Timers.Timer timer) {
        return forging().stream().anyMatch(each -> each.name().equals(timer.name()) && Math.abs(each.ends() - timer.ends()) < Timers.SAME);
    }

    static String text() {
        return lines(forging(), System.currentTimeMillis());
    }

    static String lines(List<Timers.Timer> forging, long now) {
        return forging.stream().map(timer -> timer.name() + (timer.ends() <= now ? " §aready" : " §7" + Timers.time(timer.ends() - now))).collect(Collectors.joining("\n"));
    }

    /** Milliseconds, or 0 when the line says something else. */
    static long left(String line) {
        Matcher found = LEFT.matcher(line);
        return found.lookingAt() ? millis(found.group(1)) : 0;
    }

    /** Of a time such as "3d 3h" or "95m 14s". */
    static long millis(String time) {
        Matcher part = PART.matcher(time.toLowerCase());
        long seconds = 0;
        while (part.find()) {
            seconds += Long.parseLong(part.group(1)) * switch (part.group(2)) {
                case "d" -> 86_400;
                case "h" -> 3600;
                case "m" -> 60;
                default -> 1;
            };
        }
        return seconds * 1000;
    }
}
