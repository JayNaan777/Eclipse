package dev.eclipse.live;

import dev.eclipse.Eclipse;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.TreeMap;
import java.util.function.Function;
import java.util.regex.Pattern;
import java.util.stream.Collectors;
import net.fabricmc.loader.api.FabricLoader;

/** What you sold, or bought, day by day. DragSim's market has the sales of about a day, so it also finds those from while you were away. */
final class Sales implements TextList {
    record Sale(long time, String id, double price, String item) {}

    private static final int MOST = 1000;
    private static final Pattern SAVED = Pattern.compile("(\\d{1,18}) (\\S+) (\\d{1,18}) (.+)");
    private static final DateTimeFormatter DAY = DateTimeFormatter.ofPattern("EEE d MMM", Locale.ENGLISH);
    private static final DateTimeFormatter TIME = DateTimeFormatter.ofPattern("HH:mm");

    private final Path file;
    /** What several of them are called. */
    private final String several;
    /** What was won with one, or null when that is not known. */
    private final Function<Sale, Double> won;
    private List<Sale> sales;
    private List<String> lines;

    Sales(String file, String several, Function<Sale, Double> won) {
        this.file = FabricLoader.getInstance().getConfigDir().resolve(file);
        this.several = several;
        this.won = won;
        sales = load();
        lines = lines(sales, ZoneId.systemDefault(), several, won);
    }

    List<Sale> all() {
        return sales;
    }

    void add(Sale sale) {
        List<Sale> all = new ArrayList<>(sales);
        all.addFirst(sale);
        keep(all);
    }

    void add(Collection<Market.Auction> sold) {
        List<Sale> all = merge(sales, sold);
        if (all.size() != sales.size()) keep(all);
    }

    private void keep(List<Sale> all) {
        sales = all.subList(0, Math.min(MOST, all.size()));
        lines = lines(sales, ZoneId.systemDefault(), several, won);
        Disk.write(file, sales.stream().map(sale -> sale.time + " " + sale.id + " " + Math.round(sale.price) + " " + sale.item).collect(Collectors.joining("\n")));
    }

    /** The newest first, each only once. */
    static List<Sale> merge(List<Sale> known, Collection<Market.Auction> sold) {
        List<Sale> all = new ArrayList<>(known);
        for (Market.Auction each : sold) {
            if (all.stream().noneMatch(sale -> sale.id.equals(each.id()))) all.add(new Sale(each.ends(), each.id(), each.price(), (each.count() > 1 ? each.count() + "x " : "") + each.name()));
        }
        all.sort(Comparator.comparingLong(Sale::time).reversed());
        return all;
    }

    /** A line with the total of each day, and under it what was traded. */
    static List<String> lines(List<Sale> sales, ZoneId zone, String several, Function<Sale, Double> won) {
        TreeMap<LocalDate, List<Sale>> days = sales.stream().collect(Collectors.groupingBy(sale -> LocalDate.ofInstant(Instant.ofEpochMilli(sale.time), zone), TreeMap::new, Collectors.toList()));
        List<String> lines = new ArrayList<>();
        days.descendingMap().forEach((day, sold) -> {
            lines.add("§6" + DAY.format(day) + ": " + Market.coins(sold.stream().mapToDouble(Sale::price).sum()) + (sold.size() > 1 ? " from " + sold.size() + " " + several : "") + won(sold.stream().map(won).filter(Objects::nonNull).reduce(Double::sum).orElse(null)));
            for (Sale sale : sold) lines.add("  " + TIME.format(Instant.ofEpochMilli(sale.time).atZone(zone)) + "  " + sale.item + ", " + Market.coins(sale.price) + won(won.apply(sale)));
        });
        return lines;
    }

    private static String won(Double coins) {
        return coins == null ? "" : (coins < 0 ? " §c" : " §a") + Trackers.signed(coins);
    }

    private List<Sale> load() {
        try {
            if (Files.exists(file)) return parse(Files.readString(file));
        } catch (IOException e) {
            Eclipse.LOG.error("Could not read {}, the old file is kept as .broken", file, e);
            Disk.putAside(file);
        }
        return List.of();
    }

    /** Lines someone broke by hand are left out. */
    static List<Sale> parse(String text) {
        return text.lines().map(SAVED::matcher).filter(line -> line.matches()).map(line -> new Sale(Long.parseLong(line.group(1)), line.group(2), Double.parseDouble(line.group(3)), line.group(4))).toList();
    }

    @Override
    public List<String> phrases() {
        return lines;
    }

    @Override
    public boolean canAdd() {
        return false;
    }

    @Override
    public boolean canRemove() {
        return false;
    }

    @Override
    public boolean add(String text) {
        return false;
    }

    @Override
    public void remove(String phrase) {}
}
