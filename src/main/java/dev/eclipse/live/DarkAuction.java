package dev.eclipse.live;

import dev.eclipse.Eclipse;
import java.time.Instant;
import java.time.ZoneId;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.OptionalInt;
import java.util.Set;
import java.util.function.IntPredicate;
import java.util.regex.Pattern;
import java.util.stream.Collectors;
import java.util.stream.IntStream;
import java.util.stream.Stream;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;

/** Counts down to the next Dark Auction and reminds you before it. The list is that of your own reminders, in minutes. */
final class DarkAuction implements TextList {
    /** Those with a switch of their own in the menu, in minutes. */
    private static final Set<Integer> USUAL = Set.of(60, 30, 15, 5, 1);

    private static final int HOURS = 2;
    private static final int MINUTE = 60_000;
    // shortcut: follows German summer time, use a fixed offset if the server turns out not to
    private static final ZoneId ZONE = ZoneId.of("Europe/Berlin");
    private static final Pattern NUMBERS = Pattern.compile(" ");

    private long last;

    /** On every even hour in Germany, from midnight on. */
    static long next(long now) {
        var next = Instant.ofEpochMilli(now).atZone(ZONE).truncatedTo(ChronoUnit.HOURS).plusHours(1);
        while (next.getHour() % HOURS != 0) next = next.plusHours(1);
        return next.toInstant().toEpochMilli();
    }

    static String text(long now) {
        return Timers.time(next(now) - now);
    }

    static String key(int minutes) {
        return Widget.DARK_AUCTION.key + "." + minutes;
    }

    static String before(int minutes) {
        if (minutes < 60) return minutes + (minutes == 1 ? " minute" : " minutes");
        return minutes == 60 ? "1 hour" : "1 hour " + before(minutes - 60);
    }

    void tick(Minecraft mc, ChatAlerts alerts) {
        long now = System.currentTimeMillis();
        long since = last;
        last = now;
        if (mc.player == null || !Widget.DARK_AUCTION.shown()) return;
        due(since, now, this::wanted).ifPresent(minutes -> {
            alerts.show(Component.literal("Dark Auction in " + before(minutes)).withColor(0xFFC46B));
            ChatAlerts.play(mc, Widget.DARK_AUCTION.key + ".sound", "Bell");
        });
    }

    /** The reminder whose time came between the two, if you want it. */
    static OptionalInt due(long since, long now, IntPredicate wanted) {
        // After a break, such as a computer that slept, an old reminder would be wrong.
        if (now - since > MINUTE) return OptionalInt.empty();
        long next = next(since);
        return IntStream.range(1, HOURS * 60).filter(minutes -> since < next - minutes * MINUTE && next - minutes * MINUTE <= now).filter(wanted).findFirst();
    }

    private boolean wanted(int minutes) {
        return USUAL.contains(minutes) && Eclipse.CONFIG.get(key(minutes), "On").equals("On") || own().contains(minutes);
    }

    private static List<Integer> own() {
        return NUMBERS.splitAsStream(Eclipse.CONFIG.get(Widget.DARK_AUCTION.key + ".own", "")).filter(number -> number.matches("\\d{1,3}")).map(Integer::valueOf).toList();
    }

    private static void use(List<Integer> own) {
        Eclipse.CONFIG.set(Widget.DARK_AUCTION.key + ".own", own.stream().distinct().sorted((a, b) -> b - a).map(String::valueOf).collect(Collectors.joining(" ")));
        Settings.save();
    }

    /** "45", "45m" or "1h 30m" in minutes, or 0 when it is nothing between two auctions. */
    static int minutes(String text) {
        Timers.Timer typed = Timers.parse(text, 0);
        long minutes = typed == null ? 0 : typed.ends() / MINUTE;
        return minutes < HOURS * 60 ? (int) minutes : 0;
    }

    @Override
    public List<String> phrases() {
        return own().stream().map(minutes -> before(minutes) + " before").toList();
    }

    @Override
    public boolean add(String text) {
        int minutes = minutes(text);
        if (minutes == 0) return false;
        use(Stream.concat(own().stream(), Stream.of(minutes)).toList());
        return true;
    }

    @Override
    public void remove(String phrase) {
        use(own().stream().filter(minutes -> !phrase.equals(before(minutes) + " before")).toList());
    }
}
