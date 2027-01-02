package dev.eclipse.live;

import dev.eclipse.Eclipse;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.function.ToDoubleFunction;
import java.util.function.UnaryOperator;
import java.util.stream.Stream;

/** What a profit tracker writes into its tile. */
record TrackerLook(boolean heading, String profit, String kills, boolean costs, boolean time, int drops, boolean byCount, boolean worth, boolean pictures) {
    private static final List<String> SWITCH = List.of("On", "Off");
    private static final String TOTAL = "Only the total";
    private static final String HOURLY = "Only per hour";
    private static final String COUNT = "Only how many";
    static final List<String> PROFIT = List.of("With per hour", TOTAL, HOURLY, "Off");
    static final List<String> KILLS = List.of("With profit each", COUNT, "Off");
    /** What a tile has until you change it. */
    static final TrackerLook USUAL = new TrackerLook(true, PROFIT.getFirst(), KILLS.getFirst(), true, false, 5, false, true, false);
    /** To send to someone. */
    static final TrackerLook EVERYTHING = new TrackerLook(true, PROFIT.getFirst(), KILLS.getFirst(), true, false, Integer.MAX_VALUE, false, true, false);
    /** The settings of any tile that are part of how it looks. */
    private static final List<String> OF_TILES = List.of(".size", ".colour", ".border", ".background", ".strength", ".name_colour", ".letters", ".name", ".icon");

    static TrackerLook of(Trackers.Kind kind) {
        String key = kind.key();
        return new TrackerLook(on(key + ".heading", "On"), Eclipse.CONFIG.get(key + ".profit", PROFIT.getFirst()), Eclipse.CONFIG.get(key + ".kills", KILLS.getFirst()), on(key + ".costs", "On"), on(key + ".spent", "Off"),
            Math.round(Settings.number(key + ".drops", 5)), Eclipse.CONFIG.get(key + ".sorted", "").equals("How many"), on(key + ".worth", "On"), on(key + ".pictures", "Off"));
    }

    private static boolean on(String key, String fallback) {
        return Eclipse.CONFIG.get(key, fallback).equals("On");
    }

    static List<MenuScreen.Option> options(Trackers.Kind kind) {
        String key = kind.key();
        List<MenuScreen.Option> options = new ArrayList<>(List.of(
            new MenuScreen.Option("Session or all time on top", key + ".heading", "", "On", SWITCH),
            new MenuScreen.Option("Profit", key + ".profit", "", PROFIT.getFirst(), PROFIT)));
        // What you mine has neither.
        if (kind != Trackers.Kind.MINING) {
            options.add(new MenuScreen.Option("Kills", key + ".kills", "", KILLS.getFirst(), KILLS));
            options.add(new MenuScreen.Option("Costs", key + ".costs", "", "On", SWITCH));
        }
        options.addAll(List.of(
            new MenuScreen.Option("How long you did it", key + ".spent", "", "Off", SWITCH),
            new MenuScreen.Option("Drops listed", key + ".drops", "", "5", new Range(0, 20, 1)),
            new MenuScreen.Option("Drops sorted by", key + ".sorted", "", "Worth", List.of("Worth", "How many")),
            new MenuScreen.Option("Worth of each drop", key + ".worth", "", "On", SWITCH),
            new MenuScreen.Option("Pictures of drops", key + ".pictures", "", "Off", SWITCH)));
        return options;
    }

    /** Gives all trackers the look of this one. What they count stays. */
    static void share(Map<? super String, ? super String> settings, Trackers.Kind from) {
        List<String> parts = Stream.concat(OF_TILES.stream(), options(from).stream().map(option -> option.key().substring(from.key().length()))).toList();
        for (Trackers.Kind to : Trackers.Kind.values()) for (String part : parts) {
            Object value = settings.get(from.key() + part);
            if (value == null) settings.remove(to.key() + part);
            else settings.put(to.key() + part, value.toString());
        }
    }

    /** The drops in the tile, the first on top. */
    List<Map.Entry<String, Long>> listed(Trackers.Stats stats, ToDoubleFunction<String> price) {
        Stream<Map.Entry<String, Long>> all = stats.best(price).stream().filter(item -> !Trackers.isLeftOut(item.getKey()));
        if (byCount) all = all.sorted(Map.Entry.comparingByValue((a, b) -> Long.compare(b, a)));
        return all.limit(drops).toList();
    }

    String text(Trackers.Kind kind, Trackers.Stats stats, boolean total, ToDoubleFunction<String> price, UnaryOperator<String> title) {
        double made = stats.profit(price);
        double spent = stats.spent(price);
        String hourly = stats.hourly(made);
        List<String> lines = new ArrayList<>();
        if (heading) lines.add("§7" + (total ? "All time" : "Session"));
        String colour = made < 0 ? "§c" : "§a";
        if (profit.equals(HOURLY)) lines.add(hourly.isEmpty() ? "§7Per hour after a minute" : colour + hourly);
        else if (!profit.equals("Off")) lines.add(colour + Trackers.signed(made) + (hourly.isEmpty() || profit.equals(TOTAL) ? "" : " §7" + hourly));
        if (kind != Trackers.Kind.MINING && !kills.equals("Off")) {
            lines.add("%,d ".formatted(stats.kills) + (kind == Trackers.Kind.CACHES ? "opened" : kind.counted(stats.kills)) + (stats.kills == 0 || kills.equals(COUNT) ? "" : " §7" + Trackers.signed(made / stats.kills) + " each"));
        }
        if (costs && spent > 0) lines.add("Costs §c" + Trackers.signed(-spent));
        if (time) lines.add("For §7" + SkillXp.time(stats.active / 3_600_000.0));
        listed(stats, price).forEach(item -> {
            double each = price.applyAsDouble(item.getKey());
            lines.add("%,dx ".formatted(item.getValue()) + title.apply(item.getKey()) + (worth ? " §6" + (each < 0 ? "?" : Market.coins(each * item.getValue())) : ""));
        });
        return String.join("\n", lines);
    }

    /** Made up, to show what a tracker looks like before you did anything. */
    static Trackers.Stats example(Trackers.Kind kind) {
        Trackers.Stats stats = new Trackers.Stats();
        stats.kills = 214;
        stats.active = 9_000_000;
        if (kind == Trackers.Kind.REVENANT || kind == Trackers.Kind.VOIDGLOOM || kind == Trackers.Kind.VOIDBOUND || kind == Trackers.Kind.SVEN) stats.fees = 5_350_000;
        if (kind == Trackers.Kind.CACHES) stats.costs.put("crypt cache", 214L);
        if (kind == Trackers.Kind.DRAGONS) stats.costs.put("summoning eye", 48L);
        if (kind == Trackers.Kind.DISTURBED) stats.costs.put("goop", 80L);
        String drops = switch (kind) {
            case REVENANT -> "1840 revenant viscera, 61 undead catalyst, 14 beheaded horror, 12 crypt cache, 9 rose of lies, 3 flesh fang, 1 scythe blade";
            case VOIDGLOOM -> "96 null ovoid, 41 summoning eye, 6 golden eye, 4 void talisman, 3 soulflow pile, 2 etherwarp conduit, 1 judgement core";
            case VOIDBOUND -> "310 rift coagulant, 60 cystblob, 18 end sludgestone, 12 worldshard, 3 mana soulstone, 1 voidstalker carapace, 1 rift apex";
            case SVEN -> "14 howl rune i, 5 gleipnir link, 3 red claw egg, 2 moonbitten fang, 1 high class archfiend dice";
            case DRAGONS -> "120 superior dragon fragment, 14 dragon scale, 9 dragon claw, 2 aspect of the dragons, 1 necromancer's brooch, 1 ender dragon";
            case WARDENS -> "14 hot potato book, 3 precursor gear, 2 golem, 2 endstone rose bush, 1 livid dagger, 1 tier boost core";
            case DISTURBED -> "60 goop, 22 rift goo, 18 crypt cache, 5 training weights, 4 rift shard, 1 necron's handle";
            case CACHES -> "150 revenant viscera, 35 crystal fragment, 21 hot potato book, 8 dragon claw, 2 midas jewel, 1 tiger";
            case ORION -> "900 stardust, 7 dragon's tooth, 5 storm core, 4 scorpius stinger, 2 heart of draco, 1 nebula dye";
            case ZEALOTS -> "12 summoning eye, 9 null ovoid, 4 rift pass, 3 warden catalyst, 2 golden eye, 1 warped stone";
            case MINING -> "320 enchanted end stone, 40 refined obsidian, 12 flawless amethyst, 1 wormhole core, 1 scatha";
        };
        Arrays.stream(drops.split(", ")).map(drop -> drop.split(" ", 2)).forEach(drop -> stats.drops.put(drop[1], Long.valueOf(drop[0])));
        return stats;
    }

    /** An example without a price would look like a loss. */
    static double examplePrice(String item) {
        double price = Trackers.price(item);
        return price > 0 ? price : 40_000;
    }
}
