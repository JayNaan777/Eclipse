package dev.eclipse.live;

import dev.eclipse.Eclipse;
import java.time.Instant;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.regex.Pattern;
import java.util.stream.Collectors;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;

/** Countdowns the player sets. They use the real clock, so they carry on while the game is closed. */
final class Timers implements TextList {
    /** One that repeats keeps what you typed, such as "every 20m Potion". */
    record Timer(long ends, String name) {
        String title() {
            Timer again = again(0);
            return again == null ? name : parse(name.substring(EVERY.length()), 0).name;
        }

        /** The next round, or null when it does not repeat. */
        Timer again(long now) {
            Timer next = name.regionMatches(true, 0, EVERY, 0, EVERY.length()) ? parse(name.substring(EVERY.length()), now) : null;
            return next == null ? null : new Timer(next.ends, name);
        }

        String left(long now) {
            return title() + " " + time(ends - now);
        }
    }

    private static final String KEY = "timers";
    private static final String EVERY = "every ";
    private static final int SHOWN = 3;
    /** The server rounds the time it shows. */
    static final long SAME = 90_000;
    private static final Pattern INPUT = Pattern.compile("(?i)(?:(\\d{1,3}) ?h)? ?(?:(\\d{1,4})(?: ?m(?:in)?|(?=\\s|$)(?! s\\b)))? ?(?:(\\d{1,5}) ?s)?(?:\\s+(.*))?");
    private static final DateTimeFormatter CLOCK = DateTimeFormatter.ofPattern("EEE HH:mm", Locale.ENGLISH);

    private List<Timer> timers = load(Eclipse.CONFIG.get(KEY, ""));

    void tick(Minecraft mc, ChatAlerts alerts) {
        long now = System.currentTimeMillis();
        if (mc.player == null || timers.isEmpty() || timers.getFirst().ends > now) return;
        // One banner at a time; the next tick takes the next one.
        Timer done = timers.getFirst();
        Timer again = done.again(now);
        alerts.show(Component.literal(done.title() + (again == null ? " is done" : "")).withColor(0xFFC46B));
        ChatAlerts.play(mc, "timers.sound", "Bell");
        List<Timer> rest = new ArrayList<>(timers.subList(1, timers.size()));
        if (again != null) rest.add(again);
        use(rest);
    }

    /** Adds a countdown the server shows, unless it is already there. */
    void follow(String name, long ends) {
        if (timers.stream().anyMatch(timer -> timer.name.equals(name) && Math.abs(timer.ends - ends) < SAME)) return;
        List<Timer> all = new ArrayList<>(timers);
        all.add(new Timer(ends, name));
        use(all);
    }

    /** Sets a countdown the server announced, in place of an older one for the same thing. */
    void replace(String name, long ends) {
        List<Timer> all = new ArrayList<>(timers);
        all.removeIf(timer -> timer.name.equals(name));
        all.add(new Timer(ends, name));
        use(all);
    }

    String text() {
        long now = System.currentTimeMillis();
        // Those with a tile of their own are not here too.
        return timers.stream().filter(timer -> !Widget.FORGE.shown() || !ForgeTimers.has(timer)).filter(timer -> !Widget.BAIT.shown() || !timer.name.equals(ChatTimers.GOOP)).limit(SHOWN).map(timer -> timer.left(now)).collect(Collectors.joining(", "));
    }

    /** What is left of your Goop Bait. Never empty, so its tile always stays there. */
    String bait() {
        long now = System.currentTimeMillis();
        return timers.stream().filter(timer -> timer.name.equals(ChatTimers.GOOP)).findFirst().map(timer -> time(timer.ends - now)).orElse("§cnone");
    }

    @Override
    public List<String> phrases() {
        return timers.stream().map(Timers::label).toList();
    }

    @Override
    public boolean add(String text) {
        long now = System.currentTimeMillis();
        Timer timer = new Timer(0, text.strip()).again(now);
        if (timer == null) timer = parse(text, now);
        if (timer == null) return false;
        List<Timer> all = new ArrayList<>(timers);
        all.add(timer);
        use(all);
        return true;
    }

    @Override
    public void remove(String label) {
        int at = phrases().indexOf(label);
        if (at < 0) return; // it ran out in the meantime
        List<Timer> rest = new ArrayList<>(timers);
        rest.remove(at);
        use(rest);
    }

    private void use(List<Timer> wanted) {
        timers = sorted(wanted);
        Eclipse.CONFIG.set(KEY, timers.stream().map(timer -> timer.ends + " " + timer.name).collect(Collectors.joining("\n")));
        Settings.save();
    }

    private static String label(Timer timer) {
        return timer.name + ", " + CLOCK.format(Instant.ofEpochMilli(timer.ends).atZone(ZoneId.systemDefault()));
    }

    private static List<Timer> sorted(List<Timer> timers) {
        return timers.stream().sorted(Comparator.comparingLong(Timer::ends)).toList();
    }

    /** What is left, from milliseconds. */
    static String time(long left) {
        long seconds = Math.max(0, left + 999) / 1000;
        return seconds < 3600 ? "%d:%02d".formatted(seconds / 60, seconds % 60) : "%dh %02dm".formatted(seconds / 3600, seconds / 60 % 60);
    }

    /** "1h 30m Forge", "45s" or "20 Forge", where a bare number means minutes. Null when there is no time in it. */
    static Timer parse(String text, long now) {
        var found = INPUT.matcher(text.strip());
        if (!found.matches()) return null;
        long seconds = number(found.group(1)) * 3600 + number(found.group(2)) * 60 + number(found.group(3));
        String name = found.group(4) == null || found.group(4).isBlank() ? "Timer" : found.group(4).strip();
        return seconds == 0 ? null : new Timer(now + seconds * 1000, name);
    }

    private static long number(String digits) {
        return digits == null ? 0 : Long.parseLong(digits);
    }

    /** One timer per line. Lines someone broke by hand are left out. */
    static List<Timer> load(String saved) {
        return sorted(saved.lines().filter(line -> line.matches("\\d{1,18} .+")).map(line -> {
            int space = line.indexOf(' ');
            return new Timer(Long.parseLong(line.substring(0, space)), line.substring(space + 1));
        }).toList());
    }
}
