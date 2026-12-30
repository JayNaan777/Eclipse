package dev.eclipse.live;

import dev.eclipse.Eclipse;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Instant;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Collectors;
import net.fabricmc.loader.api.FabricLoader;

/** Every rare drop the server told you about, the newest first. */
final class DropLog implements TextList {
    record Drop(long time, String item) {}

    private static final int MOST = 500;
    /** "RARE DROP! (2x Null Ovoid) (+120% Magic Find)". */
    private static final Pattern ITEM = Pattern.compile("(?i).*?drop! *\\(?([^()]+?)\\)?(?: *\\(.*)?");
    private static final DateTimeFormatter WHEN = DateTimeFormatter.ofPattern("d MMM HH:mm", Locale.ENGLISH);

    private final Path file = FabricLoader.getInstance().getConfigDir().resolve("eclipse-rare-drops.txt");
    private final List<Drop> drops = load();

    void drop(String message, long time) {
        String item = item(message);
        if (item.isEmpty()) return;
        drops.addFirst(new Drop(time, item));
        if (drops.size() > MOST) drops.removeLast();
        save();
    }

    /** Compares the whole name, because "Goop Bait" has "Goop" in it too. */
    static boolean hides(List<String> hidden, String message) {
        if (hidden.isEmpty() || !ChatAlerts.isLoot(message)) return false;
        String item = Prices.name(item(message));
        return hidden.stream().anyMatch(name -> Prices.name(name).equals(item));
    }

    static String item(String message) {
        Matcher found = ITEM.matcher(Text.plain(message));
        return found.matches() ? found.group(1).strip() : "";
    }

    @Override
    public List<String> phrases() {
        return drops.stream().map(DropLog::line).toList();
    }

    /** The newest first. */
    List<String> since(long time) {
        return drops.stream().filter(drop -> drop.time >= time).map(DropLog::line).toList();
    }

    /** Those of one item as the trackers have it, the newest first. A pet can be of any rarity. */
    List<Drop> of(String item) {
        return of(drops, item);
    }

    static List<Drop> of(List<Drop> drops, String item) {
        return drops.stream().filter(drop -> {
            String name = Trackers.item(drop.item).replaceFirst(" pet$", "");
            return name.replace("'s", "").equals(item.replace("'s", "")) || Trackers.species(name).equals(item);
        }).toList();
    }

    static String when(Drop drop) {
        return WHEN.format(Instant.ofEpochMilli(drop.time).atZone(ZoneId.systemDefault()));
    }

    private static String line(Drop drop) {
        double price = Widget.PRICES.of(Prices.name(drop.item));
        return when(drop) + "  " + drop.item + (price < 0 ? "" : ", " + DamageNumbers.compact(Math.round(price)));
    }

    /** Only drops add to it. */
    @Override
    public boolean canAdd() {
        return false;
    }

    @Override
    public boolean add(String text) {
        return false;
    }

    @Override
    public void remove(String line) {
        // Two of the same in one minute look alike, so only one of them goes.
        drops.stream().filter(drop -> line(drop).equals(line)).findFirst().ifPresent(drops::remove);
        save();
    }

    private void save() {
        Disk.write(file, drops.stream().map(drop -> drop.time + " " + drop.item).collect(Collectors.joining("\n")));
    }

    private List<Drop> load() {
        try {
            if (Files.exists(file)) return parse(Files.readString(file));
        } catch (IOException e) {
            Eclipse.LOG.error("Could not read the rare drops, the old file is kept as .broken", e);
            Disk.putAside(file);
        }
        return new ArrayList<>();
    }

    /** Lines someone broke by hand are left out. */
    static List<Drop> parse(String text) {
        return text.lines().filter(line -> line.matches("\\d{1,18} .+")).map(line -> line.split(" ", 2)).map(parts -> new Drop(Long.parseLong(parts[0]), parts[1])).collect(Collectors.toCollection(ArrayList::new));
    }
}
