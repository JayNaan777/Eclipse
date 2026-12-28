package dev.eclipse.live;

import dev.eclipse.DevMode;
import dev.eclipse.Eclipse;
import java.util.ArrayList;
import java.util.EnumSet;
import java.util.List;
import java.util.Objects;
import java.util.Set;
import java.util.function.IntFunction;
import java.util.function.Supplier;
import java.util.stream.Collectors;
import java.util.stream.Stream;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.AbstractButton;
import net.minecraft.client.gui.components.AbstractSliderButton;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.narration.NarrationElementOutput;
import net.minecraft.client.gui.screens.AlertScreen;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.InputWithModifiers;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;

/** Categories on the left, a card for each module of the chosen one on the right. */
final class MenuScreen extends Screen {
    private enum Category {
        FAVOURITES("Favourites"), HUD("HUD"), SKYBLOCK_HUD("SkyBlock HUD"), CHAT("Chat"), ALERTS("Alerts"), COMBAT("Combat"), WORLD("World"), DROPS("Drops"), INVENTORY("Inventory"), SHORTCUTS("Shortcuts"), PRICES("Prices"), BAZAAR("Bazaar"), AUCTIONS("Auctions"), LOOKS("Looks"), GAME("Game"), DEVELOPER("Developer");

        final String label;

        Category(String label) {
            this.label = label;
        }
    }

    /** A setting that steps through its choices, is a number in a range, or opens a screen of its own. */
    private record Option(String name, String key, String unit, String fallback, List<String> choices, Range range, Supplier<Screen> screen) {
        Option(String name, String key, String unit, String fallback, List<String> choices) {
            this(name, key, unit, fallback, choices, null, null);
        }

        Option(String name, String key, String unit, String fallback, Range range) {
            this(name, key, unit, fallback, List.of(), range, null);
        }

        /** One that takes the next key you press. */
        Option(String name, String key, String fallback) {
            this(name, key, "", fallback, null, null, null);
        }

        Option(String name, Supplier<Screen> screen) {
            this(name, null, "", "Open", List.of(), null, screen);
        }

        String value() {
            return key == null ? fallback : Eclipse.CONFIG.get(key, fallback);
        }

        String shown() {
            return choices == null ? Keys.shown(value()) : value() + unit;
        }

        double number() {
            double saved = Range.read(value());
            return range.fit(saved < 0 ? Range.read(fallback) : saved);
        }
    }

    /** Either a switch saved under a key, or a screen of its own. */
    private record Module(Category category, String name, String about, String key, boolean fallback, Supplier<Screen> screen, List<Option> options) {
        Module(Category category, String name, String about, String key, boolean fallback, Option... options) {
            this(category, name, about, key, fallback, null, List.of(options));
        }

        Module(Category category, String name, String about, Supplier<Screen> screen, Option... options) {
            this(category, name, about, null, false, screen, List.of(options));
        }

        boolean found(String search) {
            StringBuilder text = new StringBuilder(name).append(' ').append(about).append(' ').append(category.label);
            for (Option option : options) text.append(' ').append(option.name);
            return Text.hasWords(text.toString(), search);
        }

        boolean on() {
            return key != null && Eclipse.CONFIG.on(key, fallback);
        }
    }

    private static final int SIDEBAR = 88;
    private static final int HEADER = 26;
    private static final int ROW = 26;
    /** Tiles that have nothing to do with SkyBlock. */
    private static final Set<Widget> EVERYWHERE = EnumSet.of(Widget.FPS, Widget.PING, Widget.TPS, Widget.POSITION, Widget.TIME, Widget.SPEED, Widget.SESSION, Widget.CPS, Widget.KEYS, Widget.COMPASS, Widget.HELD, Widget.INVENTORY, Widget.SECOND_CHAT, Widget.THIRD_CHAT, Widget.NOTES, Widget.TIMERS, Widget.TAB_LINES, Widget.EFFECTS, Widget.ACTIVE);
    /** Kept while the game runs, so the menu opens where you left it. */
    private static Category category = Category.HUD;

    private final Stage stage = new Stage();
    private final List<Module> modules;
    /** Names of modules. */
    private final PhraseList favourites = new PhraseList("favourites");
    private final List<AbstractWidget> shown = new ArrayList<>();
    private String search = "";
    private Scheme scheme = Scheme.NORMAL;
    private int accent;
    private Module expanded;
    /** The setting that takes the next key. */
    private Choice waiting;
    private List<IntFunction<AbstractWidget>> lines = List.of();
    private int left;
    private int top;
    private int right;
    private int bottom;
    private int first;
    private int rows;

    MenuScreen(Waypoints waypoints, Storage storage, SlotHighlight highlight, PhraseList spam, PhraseList alerts, CommandKeys commandKeys, ServerText serverText, Looks looks, PhraseList muted, PhraseList hiddenParticles, Swaps shortCommands, Swaps petKeys, Profiles profiles, Routes routes, Swaps inventoryButtons, DropLog dropLog, PhraseList markedMobs, DropScenes scenes) {
        super(Component.literal("Eclipse"));
        modules = Stream.of(
            new Module(Category.HUD, "All tiles", "Show or hide the whole HUD", "hud.tiles", true,
                new Option("Style", "hud.tiles.style", "", "Tile", List.of("Tile", "Outline", "Plain")),
                new Option("Background", "hud.tiles.background", "%", "70", new Range(0, 100, 5))),
            new Module(Category.HUD, "Colour scheme", "The whole menu in other colours", Scheme.KEY, false,
                new Option("Scheme", "menu.scheme.name", "", "Light", Scheme.NAMES),
                new Option("Colour when off", "menu.colour", "", "Amber", Shade.NAMES)),
            new Module(Category.HUD, "Grid", "Lines in Move HUD to line up tiles", HudScreen.GRID, false,
                new Option("Size", "hud.grid.size", "", "20", HudScreen.SIZES),
                new Option("Tiles snap to it", "hud.grid.snap", "", "On", List.of("On", "Off"))),
            tile(Widget.COOLDOWN, "Until a right-click ability is ready",
                new Option("Sound when an ability is ready", "cooldowns.sound", "", "Off", ChatAlerts.SOUNDS)),
            tile(Widget.FPS, "Frames per second"),
            tile(Widget.PING, "Delay to the server"),
            tile(Widget.POSITION, "Coordinates and facing"),
            tile(Widget.TIME, "Your computer's clock"),
            tile(Widget.SLAYER, "Times your slayer quest"),
            tile(Widget.BOSS, "Times the boss fight",
                new Option("More boss names", () -> new PhraseScreen("More boss names", "Words in the boss bar of other bosses", Widget.BOSSES)),
                new Option("Best kill times", () -> new PhraseScreen("Best kill times", "Win a boss fight and its time shows up here", Widget.KILLS))),
            tile(Widget.PROFIT, "Coins won, off and on to restart"),
            tile(Widget.SAVING, "How far your purse is from a goal",
                new Option("Goal", "saving.goal", "M coins", "100", new Range(1, 10000, 1))),
            tile(Widget.TRACKER, "Bosses, Zealots, caches, mining",
                new Option("All trackers and reset", TrackerScreen::new),
                new Option("Show", Trackers.TIME, "", Trackers.TIMES.getFirst(), Trackers.TIMES),
                new Option("Prices from", Trackers.PRICES, "", Trackers.MARKETS.getFirst(), Trackers.MARKETS),
                new Option("Tracker", "tracker.shows", "", Trackers.NOW, Stream.concat(Stream.of(Trackers.NOW), Stream.of(Trackers.Kind.values()).map(kind -> kind.label)).toList()),
                new Option("Drops listed", "tracker.drops", "", "5", new Range(0, 20, 1)),
                new Option("Hide when idle for", "tracker.quiet", " min", "5", new Range(1, 120, 1)),
                new Option("Discount on slayer quests", "tracker.discount", "%", "0", new Range(0, 100, 5)),
                new Option("Past sessions", () -> new PhraseScreen("Past sessions", "Each one ends when you reset it or close the game", Widget.TRACKERS.past)),
                new Option("Drops not counted", () -> new PhraseScreen("Drops not counted", "Items you keep. Clicking one in the tracker puts it here too", Widget.LEFT_OUT)),
                new Option("More mining items", () -> new PhraseScreen("More mining items", "The whole name of an item that counts as mined", Widget.MINED))),
            tile(Widget.CASINO, "Coins won and lost at it since /casino",
                new Option("Start over with each /casino", "casino.restart", "", "On", List.of("On", "Off")),
                new Option("Clicks this close are one spin", "casino.pause", " s", "0.5", new Range(0, 10, 0.5f))),
            tile(Widget.SPEED, "How fast you move"),
            tile(Widget.SESSION, "Time since you started the game"),
            tile(Widget.PICKUPS, "Items you just got"),
            tile(Widget.HELD, "Total of the item in your hand"),
            tile(Widget.PET, "The pet you have out"),
            tile(Widget.MAGIC_FIND, "From the text above the hotbar"),
            tile(Widget.CPS, "Your clicks per second"),
            tile(Widget.KEYS, "Keys and buttons you hold"),
            tile(Widget.COMPASS, "Which way you look"),
            tile(Widget.SKILL, "Progress, XP per hour, time to level"),
            tile(Widget.DRAGON, "Eyes placed, and which dragon came",
                new Option("Who placed the eyes", "hud.dragon.who", "", "On", List.of("On", "Off"))),
            tile(Widget.LOOT, "What you picked up and its worth",
                new Option("See all", () -> new PhraseScreen("Loot", "Nothing yet. Switch the tile off and on to start over.", Widget.LOOTED))),
            tile(Widget.WORTH, "What you carry is worth"),
            tile(Widget.DRILL, "Fuel of the drill in your hand"),
            tile(Widget.DPS, "Damage numbers near you per second",
                new Option("Within", "hud.dps.range", " blocks", "10", new Range(1, 100, 1))),
            tile(Widget.KILLS_PER_HOUR, "What you kill, and how many per hour",
                new Option("See all", () -> new PhraseScreen("Kills", "Nothing yet. Switch the tile off and on to start over.", Widget.KILLED))),
            tile(Widget.GOALS, "Items you collect, with missing parts",
                new Option("Set goals", () -> new PhraseScreen("Goals", "An item and how many, such as null ovoid > 500", Widget.GOAL_LIST.wanted)),
                sound("goals", "Level up")),
            tile(Widget.CHECKLIST, "What you do every day, until it is done",
                new Option("Set tasks", () -> new PhraseScreen("Today", "Things you do every day, open again at midnight", Widget.TASKS))),
            tile(Widget.NOTES, "Your own text on the screen",
                new Option("Write notes", () -> new PhraseScreen("Notes", "Each entry is one line on the screen", Widget.NOTED))),
            tile(Widget.TAB_LINES, "Lines you pick from the tab list",
                new Option("Pick lines", () -> new PhraseScreen("Tab lines", "A word from the line, such as Gems or Next expiry", Widget.TAB_WANTED))),
            tile(Widget.EFFECTS, "Your potion effects and their time"),
            tile(Widget.RIFT, "Time left in the Rift"),
            tile(Widget.DISTURBED, "Its next form, and when to place goop"),
            tile(Widget.BOSS_HEALTH, "And distance of your slayer boss"),
            tile(Widget.ZEALOTS, "Kills, and how many since a special one"),
            tile(Widget.PROTECTOR, "What the tab list says about it"),
            tile(Widget.SECOND_CHAT, "One chat in a tile of its own",
                new Option("Shows", "hud.second_chat.shows", "", "Party", List.of("Party", "Guild", "Instance", "Private"))),
            tile(Widget.THIRD_CHAT, "Another chat in a tile",
                new Option("Shows", "hud.third_chat.shows", "", "Guild", List.of("Party", "Guild", "Instance", "Private"))),
            tile(Widget.INVENTORY, "Your items without opening it"),
            tile(Widget.ORDERS, "Red when outbid, and how many are ahead"),
            tile(Widget.ACTIVE, "What is switched on"),
            tile(Widget.TPS, "How fast the server runs, 20 is full speed"),
            tile(Widget.TIMERS, "Your own countdowns",
                new Option("Set timers", () -> new PhraseScreen("Timers", "A time and a name, such as 20m Forge or every 30m Potion", Widget.TIMES)),
                sound("timers", "Bell")),
            new Module(Category.CHAT, "Chat tabs", "Party, guild, private and search", "chat_tabs", true),
            new Module(Category.CHAT, "Chat stacking", "Repeats become one line", "chat_stacking", true,
                new Option("Merge within", "chat_stacking.seconds", " s", "60", new Range(5, 600, 5))),
            new Module(Category.CHAT, "Chat calculator", "Type a sum, such as =1.5m*3", "chat_calculator", true),
            new Module(Category.CHAT, "Emoji codes", "Codes such as :heart: and :star:", "emojis", true,
                new Option("All codes", () -> new AlertScreen(() -> minecraft.setScreen(this), Component.literal("Emoji codes"), Component.literal(Emojis.all())))),
            new Module(Category.CHAT, "Chat commands", "Answers !ping !tps !time !holding !cf", "chat_commands", false,
                new Option("Answer in", "chat_commands.chats", "", "Party", List.of("Party", "Party and guild", "All"))),
            new Module(Category.SHORTCUTS, "Short commands", "Your own names, such as /w for /warp", () -> new PhraseScreen("Short commands", "Type the short one and the full one, such as w > warp", shortCommands)),
            new Module(Category.CHAT, "Hidden commands", "Keeps the server's commands out of the suggestions", () -> new PhraseScreen("Hidden commands", "One you remove here comes back when you change worlds", CommandOwner.HIDDEN)),
            new Module(Category.CHAT, "Public chat guard", "Asks before you write to everyone", "chat_guard", false),
            new Module(Category.CHAT, "Keep chat", "Old messages stay after you rejoin", "keep_chat", false),
            new Module(Category.CHAT, "Copy chat", "Right-click a message to copy it", "copy_chat", true),
            new Module(Category.CHAT, "Chat times", "Point at a message to see when it came", "chat_times", true),
            new Module(Category.ALERTS, "Message alerts", "Banner and sound for private messages", "message_alerts", true,
                sound("message_alerts", "Bell")),
            new Module(Category.ALERTS, "Name pings", "A sound when someone says your name", "name_pings", true,
                sound("name_pings", "Orb")),
            new Module(Category.CHAT, "Spam filter", "Hide messages with your phrases", () -> new PhraseScreen("Spam filter", "Chat messages with these words will be hidden", spam)),
            new Module(Category.DROPS, "Hidden drops", "Rare drops you do not care about", () -> new PhraseScreen("Hidden drops", "The name of an item, such as Null Ovoid", Widget.HIDDEN_DROPS)),
            new Module(Category.CHAT, "Hide server chatter", "Joins, deaths, quests, mana, rolls", "hide_chatter", false,
                chatter("Who joins and leaves", ServerChatter.JOINS), chatter("Deaths of others", ServerChatter.DEATHS), chatter("Advent calendar", ServerChatter.CALENDAR), chatter("Slayer quests", ServerChatter.SLAYER), chatter("Warden and Disturbed", ServerChatter.BOSSES), chatter("Mana and abilities", ServerChatter.ABILITIES), new Option("Loot rolls", ServerChatter.ROLLS.key, "", "Hidden", List.of("Hidden", "Close ones", "Shown")),
                new Option("Close means missed by", "hide_chatter.close", "", "3", new Range(1, 100, 1))),
            new Module(Category.ALERTS, "Own alerts", "Banner and sound for your phrases", () -> new PhraseScreen("Own alerts", "Chat messages with these words show a banner", alerts),
                sound("chat_alerts", "Level up")),
            new Module(Category.DROPS, "Loot alerts", "Banner and sound for rare drops", "loot_alerts", true,
                new Option("Only from a worth of", "loot_alerts.least", "M coins", "0", new Range(0, 1000, 0.5)),
                new Option("Banner time", "loot_alerts.seconds", " s", "3", new Range(1, 30, 0.5)),
                sound("loot_alerts", "Level up")),
            new Module(Category.DROPS, "Ground loot", "Marks valuable items that lie around", "ground_loot", false,
                new Option("From a worth of", "ground_loot.least", "k coins", "100", new Range(0, 10000, 10))),
            new Module(Category.DROPS, "Drop log", "Your rare drops, with date and price", () -> new PhraseScreen("Drop log", "Your next rare drop shows up here", dropLog)),
            new Module(Category.DROPS, "Drop scenes", "A short film for the rarest drops", "drop_scenes", true,
                Stream.concat(Stream.of(new Option("Length", "drop_scenes.seconds", " s", "" + DropScenes.SECONDS, new Range(2, 12, 0.5))), DropScenes.FILMS.stream().map(film -> new Option(film.title(), null, "", "Play", List.of(), null, () -> {
                    scenes.play(film, film.label());
                    return null;
                }))).toArray(Option[]::new)),
            new Module(Category.DROPS, "Kills per drop", "Chat tells how many a rare one took", "drop_kills", false),
            new Module(Category.DROPS, "Drop pop-up", "Shows rare drops like a totem", "drop_popup", false),
            new Module(Category.COMBAT, "Damage numbers", "Shorter hits, coloured crits", "damage_numbers", true,
                new Option("Crit colour", "damage_numbers.crit", "", "Amber", Shade.NAMES)),
            new Module(Category.INVENTORY, "Item rarity", "Colours slots by rarity", "rarity", true),
            new Module(Category.INVENTORY, "Slot lock", "Point at a slot and press L", "slot_lock", true,
                new Option("Key", "slot_lock.key", "L")),
            new Module(Category.INVENTORY, "Slot binds", "Lines show what swaps on shift-click", "slot_binds", true,
                new Option("Key, over one slot and then the other", "slot_binds.key", "K"),
                new Option("Lines", SlotBinds.LINES, "", "All", List.of("All", "Where I point", "Off"))),
            new Module(Category.INVENTORY, "Armor guard", "Locks the armor you wear", "armor_guard", false),
            new Module(Category.INVENTORY, "Sneak to swap armor", "Stops accidental right-clicks", "armor_swap", false),
            new Module(Category.INVENTORY, "Offhand guard", "Blocks the swap hands key", "offhand_guard", false),
            new Module(Category.COMBAT, "Etherwarp outline", "Shows where you land while you sneak", "etherwarp", true),
            new Module(Category.LOOKS, "Item looks", "Another item, a dye or a head skin", () -> new LookScreen(looks),
                new Option("As a list", () -> new PhraseScreen("Item looks", "Its name and an item, dye or skin: hyperion > iron_sword", looks.items))),
            new Module(Category.LOOKS, "Scythe Beam", "A line in place of its trail", ScytheBeam.KEY, true,
                new Option("Width", "scythe_beam.width", " cm", "5", ScytheBeam.SIZES),
                new Option("Height", "scythe_beam.height", " cm", "5", ScytheBeam.SIZES),
                new Option("Colour", "scythe_beam.colour", "", "Blue", ScytheBeam.COLOURS),
                new Option("Own red", "scythe_beam.red", "", "255", ScytheBeam.PARTS),
                new Option("Own green", "scythe_beam.green", "", "255", ScytheBeam.PARTS),
                new Option("Own blue", "scythe_beam.blue", "", "255", ScytheBeam.PARTS)),
            new Module(Category.ALERTS, "Low health", "Red screen edges and a sound", "low_health", true,
                new Option("Below", "low_health.below", "%", "25", new Range(1, 99, 1)),
                sound("low_health", "Pling")),
            new Module(Category.ALERTS, "Inventory full", "A banner when no slot is free", "inventory_full", true,
                sound("inventory_full", "Bell")),
            new Module(Category.ALERTS, "Supplies", "Low arrows, carrot buff and booster", "supplies", true,
                new Option("Arrows left", "supplies.arrows", "", "64", new Range(1, 2000, 10)),
                new Option("Potion effects", "supplies.effects", "", "Off", List.of("On", "Off")),
                sound("supplies", "Bell")),
            new Module(Category.ALERTS, "Break reminder", "A banner after you played for a while", "break_reminder", false,
                new Option("Every", "break_reminder.every", " min", "60", new Range(5, 300, 5)),
                sound("break_reminder", "Bell")),
            new Module(Category.COMBAT, "Kill times", "Tells in chat how long a boss took", "kill_messages", true),
            new Module(Category.COMBAT, "Slayer levels", "Tells how many bosses are left", "slayer_levels", true),
            new Module(Category.COMBAT, "Slayer alert", "When your boss spawns", "slayer_alert", true,
                new Option("Hotbar slot for the boss (0: off)", "slayer_alert.boss_slot", "", "0", new Range(0, 9, 1)),
                new Option("Hotbar slot afterwards (0: off)", "slayer_alert.quest_slot", "", "0", new Range(0, 9, 1)),
                sound("slayer_alert", "Pling")),
            new Module(Category.COMBAT, "Quest swap", "A new slayer quest cancels the old one", "quest_swap", false),
            new Module(Category.COMBAT, "Slayer boss outline", "Finds your boss in a crowd", "slayer_outline", true,
                new Option("Line to it", "slayer_outline.line", "", "Off", List.of("Off", "On"))),
            new Module(Category.COMBAT, "Marked mobs", "Outlines the mobs you name", () -> new PhraseScreen("Marked mobs", "Type part of a name, such as Special Zealot", markedMobs)),
            new Module(Category.COMBAT, "Slayer spawn marker", "Shows where your boss will appear", "slayer_spawn", true),
            new Module(Category.COMBAT, "Yang Glyphs", "Marks the beacons of a Seraph", "slayer_beacons", true,
                sound("slayer_beacons", "Bell")),
            new Module(Category.COMBAT, "Radiation beams", "Marks them and how far you can go", "slayer_beams", true),
            new Module(Category.COMBAT, "Nukekubi heads", "Boxes around the heads of a Seraph", "nukekubi", true),
            new Module(Category.COMBAT, "Crypt zombies", "Boxes around zombies in the Crypts", "crypt_zombies", false,
                new Option("Up to", "crypt_zombies.range", " blocks", "30", new Range(1, 100, 1))),
            new Module(Category.ALERTS, "Trade alert", "When someone wants to trade with you", "trade_alert", true,
                sound("trade_alert", "Pling")),
            new Module(Category.ALERTS, "Broadcasts", "Banner for giveaways and other news", "broadcast_alert", false,
                sound("broadcast_alert", "Bell")),
            new Module(Category.ALERTS, "Event alerts", "Fireball, Protector, radiation, ...", "event_alerts", true,
                new Option("Open the menu at a fire sale", "event_alerts.firesale", "", "Off", List.of("Off", "On")),
                sound("event_alerts", "Bell")),
            new Module(Category.WORLD, "Corpse waypoints", "Marks those you saw until searched", "corpses", true),
            new Module(Category.WORLD, "Protector waypoint", "Marks it while it is up", "protector_waypoint", true),
            new Module(Category.WORLD, "End nodes", "Boxes around the shiny ones", "end_nodes", true),
            new Module(Category.WORLD, "Mining spread", "Outlines what breaks along", "mining_spread", true),
            new Module(Category.WORLD, "Rift names", "Turns backwards names around", "rift_names", true),
            new Module(Category.WORLD, "Rift mob size", "Mobs keep their normal size there", "rift_mob_size", true),
            new Module(Category.WORLD, "Wormhole Core", "Marks it once you have seen it", "wormhole_core", true,
                sound("wormhole_core", "Pling")),
            new Module(Category.COMBAT, "Faded souls", "Raised souls look like ghosts", "faded_souls", false),
            new Module(Category.WORLD, "Rift alert", "Use your Phoenix before it closes", "rift_alert", true,
                new Option("Seconds left", "rift_alert.seconds", " s", "30", new Range(5, 600, 5)),
                sound("rift_alert", "Pling")),
            new Module(Category.WORLD, "Dragon alert", "Says which dragon spawned", "dragon_alert", true,
                sound("dragon_alert", "Pling")),
            new Module(Category.WORLD, "Golden Dragon math", "Solves what it asks", "dragon_math", true,
                new Option("Copy the answer", "dragon_math.copy", "", "Off", List.of("Off", "On"))),
            new Module(Category.PRICES, "Prices", "Shows what items are worth", "prices", true,
                new Option("Own prices", () -> new PhraseScreen("Own prices", "An item and its price, such as summoning eye > 1.2m", Widget.PRICES.own))),
            new Module(Category.PRICES, "What you paid", "In the description, and what it is now", "paid", true,
                new Option("Your purchases", () -> new PhraseScreen("Your purchases", "Nothing yet. What you buy from now on shows up here", Widget.PAID.bought))),
            new Module(Category.PRICES, "Price history", "Hold Shift over an item", "price_history", true),
            new Module(Category.AUCTIONS, "Cheap offers", "Green frame in the auction house", "bargains", true,
                new Option("Cheaper by", "bargains.percent", "%", "30", new Range(1, 95, 1))),
            new Module(Category.AUCTIONS, "Overprice guard", "Asks before you pay far too much", "overprice", false,
                new Option("Dearer than usual by", "overprice.percent", "%", "100", new Range(10, 1000, 10))),
            new Module(Category.PRICES, "Crafting cost", "What the parts of an item cost", "recipes", true,
                new Option("Learned recipes", () -> new PhraseScreen("Learned recipes", "Eclipse knows most. Others you open in /recipe show up here", Widget.RECIPES)),
                new Option("Worth crafting", () -> new PhraseScreen("Worth crafting", "Items that sell for more than their parts cost, before fees", Widget.RECIPES.paying)),
                new Option("From what you own", () -> new PhraseScreen("You can craft", "Open your storages and sacks once. What earns the most is first", new Finds(() -> PriceCheck.craftable(minecraft, storage), "Open")))),
            new Module(Category.INVENTORY, "Sacks", "Shows how much of an item is in them", "sacks", true,
                new Option("What is in them", () -> new PhraseScreen("Sacks", "Open a sack and its items show up here", Widget.SACKS))),
            new Module(Category.INVENTORY, "Item notes", "Your own text in a description", () -> new PhraseScreen("Item notes", "An item and your text, such as null ovoid > keep ten", Widget.ITEM_NOTES)),
            new Module(Category.INVENTORY, "Also stored in", "Where you have more of an item", "stored_in", true),
            new Module(Category.DROPS, "Drop sources", "Tells who drops an item", "drop_sources", true),
            new Module(Category.AUCTIONS, "Auction total", "What your auctions make", "auction_total", true),
            new Module(Category.WORLD, "Eye guard", "A second click leaves a placed eye in", "eye_guard", true),
            new Module(Category.AUCTIONS, "Recent searches", "Your last ones on the auction sign", "recent_searches", true),
            new Module(Category.AUCTIONS, "Sell price", "Types an auction price on the sign", "sell_price", true,
                new Option("Less than the lowest", "sell_price.less", "", "1", new Range(1, 10_000_000, 0))),
            new Module(Category.BAZAAR, "Outbid alert", "When someone beats your order", "bazaar.alert", true,
                new Option("Asks every", "bazaar.every", " s", "60", new Range(30, 600, 5)),
                sound("bazaar", "Bell"),
                new Option("Watched orders", () -> new PhraseScreen("Watched orders", "Open your orders in the bazaar once, then they are here", Widget.BAZAAR.watched))),
            new Module(Category.BAZAAR, "Cancel when outbid", "Opens your orders and cancels it", "bazaar.cancel", false),
            new Module(Category.BAZAAR, "Open a new order", "When outbid, you type it in yourself", "bazaar.renew", false),
            new Module(Category.BAZAAR, "Filled alert", "When an order is complete", "bazaar.filled", true,
                sound("bazaar.filled", "Orb")),
            new Module(Category.BAZAAR, "Best price", "Types it on the sign of an order", "bazaar.sign", true),
            new Module(Category.PRICES, "DragSim prices", "Asks its market what items are worth", "market_prices", true),
            new Module(Category.PRICES, "Stack price", "When buyers want less than a stack", "stack_price", true),
            new Module(Category.PRICES, "Ironman prices", "Items are worth what shops pay", "ironman", false),
            new Module(Category.PRICES, "Price alerts", "Tells you when a price is reached", () -> new PhraseScreen("Price alerts", "Such as null ovoid < 300k to buy, or null ovoid > 2m to sell", Widget.MARKET.wishes),
                sound("price_watch", "Bell")),
            new Module(Category.PRICES, "Upgrade worth", "What was put into an item", "upgrade_worth", true),
            new Module(Category.PRICES, "Shop price", "Green when a shop pays more", "shop_price", true),
            new Module(Category.BAZAAR, "Flips", "What pays between order and offer", () -> new PhraseScreen("Flips, before fees", "Nothing yet, it comes a moment after you join DragSim", Widget.MARKET.flips)),
            new Module(Category.AUCTIONS, "Auction alerts", "Undercut, sold, bid on or not sold", "auction_alerts", true,
                sound("auction_alerts", "Bell"),
                new Option("Your auctions", () -> new PhraseScreen("Your auctions", "None that DragSim's market knows", Widget.AUCTIONS.yours))),
            new Module(Category.PRICES, "Price movers", "What rose or fell since the last day", () -> new PhraseScreen("Price movers", "Nothing yet. Eclipse has to see the prices of two days first", new Finds(Widget.PRICES::movers, "Open"))),
            new Module(Category.PRICES, "Networth by day", "Asks DragSim's site for yours", "networth_days", true,
                new Option("Show the days", () -> new PhraseScreen("Networth by day", "Nothing yet, it comes a moment after you join DragSim", new Finds(() -> NetworthDays.lines(NetworthDays.saved(minecraft)), null)))),
            new Module(Category.PRICES, "Your player page", "Your skills, items and pets on DragSim", () -> new ProfilePage(minecraft.getUser().getName())),
            new Module(Category.PRICES, "Richest players", "DragSim's top list, open their profiles", () -> new PhraseScreen("Richest players", "Loading. If nothing comes, DragSim's site does not answer", new Richest())),
            new Module(Category.PRICES, "What you own", "Your items, the most valuable first", () -> new PhraseScreen("What you own", "Open your storages and sacks once", new Finds(() -> PriceCheck.owned(minecraft, storage), "Open"))),
            new Module(Category.AUCTIONS, "Your sales", "What you sold, and how much each day", () -> new PhraseScreen("Your sales", "Nothing yet. What you sell to players shows up here", Widget.SALES)),
            new Module(Category.AUCTIONS, "Deal alert", "When a cheap one is listed", "deal_alert", false,
                new Option("Saves at least", "deal_alert.least", "", "10000000", new Range(1000, 1_000_000_000, 0)),
                sound("deal_alert", "Pling")),
            new Module(Category.AUCTIONS, "Auction deals", "Listed for less than it sells for", () -> new PhraseScreen("Auction deals", "Nothing much cheaper than usual right now", Widget.MARKET.deals)),
            new Module(Category.SHORTCUTS, "Market key", "Point at an item to look it up", "market_key", true,
                new Option("Key", "market_key.key", "O"),
                new Option("Opens", "market_key.opens", "", "Auction house", List.of("Auction house", "Bazaar", "Price graph", "Item page"))),
            new Module(Category.INVENTORY, "Item list", "All items beside your inventory", "item_list", true,
                new Option("Beside", "item_list.beside", "", "Inventory", List.of("Inventory", "Every menu")),
                new Option("Side", "item_list.side", "", "Right", List.of("Right", "Left"))),
            new Module(Category.SHORTCUTS, "Quick forge", "Your last picks beside the forge menu", "quick_forge", true),
            new Module(Category.SHORTCUTS, "Forge timers", "Sets timers when you open the forge", "forge_timers", true),
            new Module(Category.ALERTS, "Chat timers", "Dragon Egg and Goop Bait", "chat_timers", true),
            new Module(Category.COMBAT, "Hotbar cooldowns", "Shows on the item when it is ready", "hotbar_cooldowns", false),
            new Module(Category.COMBAT, "Scythe pause", "Frozen and Glacial Scythe shoot only when they can", "scythe_pause", true,
                new Option("Time between shots", "scythe_pause.seconds", " s", "0.1", ScythePause.STEPS)),
            new Module(Category.COMBAT, "Auto clicker", "Clicks while you hold the button", "auto_clicker", false,
                new Option("Clicks per second", "auto_clicker.cps", "", "8", new Range(1, 20, 1)),
                new Option("Button", "auto_clicker.button", "", "Left", List.of("Left", "Right", "Both"))),
            new Module(Category.SHORTCUTS, "Pet keys", "One key press picks one pet", () -> new KeyScreen("Pet keys", "A pet, such as golden dragon", petKeys, " > ")),
            new Module(Category.SHORTCUTS, "Wardrobe keys", "Number keys pick an armor set", "wardrobe_keys", true),
            new Module(Category.SHORTCUTS, "Auto AFK", "Joins again, goes to /hub, opens /afk", AutoAfk.KEY, true),
            new Module(Category.GAME, "AFK games", "Ten games beside the /afk menu", Arcade.KEY, true,
                new Option("Side", Arcade.SIDE, "", "Left", List.of("Left", "Right"))),
            new Module(Category.INVENTORY, "Inventory buttons", "Your commands around the inventory", () -> new PhraseScreen("Inventory buttons", "Type a name and a command, such as Hub > /warp hub", inventoryButtons)),
            new Module(Category.SHORTCUTS, "Command keys", "One key press sends one command", () -> new KeyScreen("Command keys", "/warp hub or /eclipse toggle zoom", commandKeys, " ")),
            new Module(Category.INVENTORY, "Storage search", "Find items in your storages", () -> new StorageScreen(storage, highlight, waypoints),
                new Option("More storage titles", () -> new PhraseScreen("More storage titles", "Words in the title of other storage pages", storage.titles))),
            new Module(Category.INVENTORY, "Storage overview", "All your storages side by side", () -> new StorageOverview(storage, highlight, waypoints)),
            new Module(Category.INVENTORY, "Trade total", "What each of you gives in a trade", "trade_total", true),
            new Module(Category.INVENTORY, "Storage total", "What an open storage is worth", "storage_total", true),
            new Module(Category.INVENTORY, "Storage preview", "Point at a page in the Storage menu", "storage_preview", true),
            new Module(Category.INVENTORY, "Slot search", "Ctrl+F in a chest or menu", "slot_search", true),
            new Module(Category.INVENTORY, "Compare", "Hold Shift to compare with what you use", "compare", true),
            new Module(Category.ALERTS, "Fishing alert", "Banner and sound for a bite", "fishing_alert", true,
                sound("fishing_alert", "Pling")),
            new Module(Category.INVENTORY, "Tooltip scroll", "Mouse wheel for long descriptions", "tooltip_scroll", true),
            new Module(Category.SHORTCUTS, "Sign Enter", "Enter finishes a sign", "sign_enter", false),
            new Module(Category.LOOKS, "Fullbright", "See in the dark", "fullbright", false),
            new Module(Category.LOOKS, "Zoom", "Hold a key to look closer", "zoom", false,
                new Option("Key", "zoom.key", "C"),
                new Option("Times", "zoom.times", "x", "4", new Range(1, 20, 0.5))),
            new Module(Category.LOOKS, "Freelook", "Hold a key to look around", "freelook", false,
                new Option("Key", "freelook.key", "Left Alt")),
            new Module(Category.LOOKS, "Camera", "Third person and hit shake", "camera", false,
                new Option("Distance", "camera.distance", " blocks", "4", new Range(1, 50, 0.5)),
                new Option("Skip the front view", "camera.no_front", "", "Off", List.of("Off", "On")),
                new Option("Through walls", "camera.walls", "", "Off", List.of("Off", "On")),
                new Option("Shake when hit", "camera.shake", "", "On", List.of("On", "Off")),
                new Option("Crosshair in third person", "camera.crosshair", "", "Off", List.of("Off", "On"))),
            new Module(Category.LOOKS, "No fog", "Clear view to the horizon", "no_fog", false,
                new Option("In water and lava", "no_fog.fluids", "", "Off", List.of("Off", "On"))),
            new Module(Category.LOOKS, "Crosshair", "Your own shape, size and colour", "crosshair", false,
                new Option("Colour", "crosshair.colour", "", "White", Shade.AND_WHITE),
                new Option("On mobs", "crosshair.mobs", "", "Red", List.of("Red", "Same")),
                new Option("Length", "crosshair.length", " px", "8", new Range(0, 60, 1)),
                new Option("Gap", "crosshair.gap", " px", "4", new Range(0, 40, 1)),
                new Option("Thickness", "crosshair.thick", " px", "2", new Range(1, 20, 1)),
                new Option("Dot", "crosshair.dot", " px", "2", new Range(0, 20, 1)),
                new Option("Black edge", "crosshair.edge", "", "On", List.of("On", "Off"))),
            new Module(Category.LOOKS, "Block outline", "Around the block you point at", "block_outline", false,
                new Option("Colour", "block_outline.colour", "", "Amber", Shade.NAMES),
                new Option("Width", "block_outline.width", " px", "3", new Range(1, 12, 0.5)),
                new Option("Filled", "block_outline.fill", "%", "15", new Range(0, 100, 5))),
            new Module(Category.LOOKS, "Clear weather", "No rain, snow or thunder", "no_weather", false),
            new Module(Category.LOOKS, "Time of day", "The sky stays at your hour", "sky_time", false,
                new Option("Hour", "sky_time.hour", " h", "12", new Range(0, 23.5, 0.5))),
            new Module(Category.LOOKS, "Hide explosions", "No explosion clouds", "no_explosions", false),
            new Module(Category.LOOKS, "Hide armor", "Shows players without armor", "hide_armor", false,
                new Option("For", "hide_armor.who", "", "You", List.of("You", "Everyone"))),
            new Module(Category.LOOKS, "Hide close players", "When they stand in your view", "hide_players", false,
                new Option("Closer than", "hide_players.range", " blocks", "2", new Range(0.5, 50, 0.5))),
            new Module(Category.LOOKS, "Hide item name", "No name above the hotbar", "hide_item_name", false),
            new Module(Category.LOOKS, "Player size", "Draws players smaller or bigger", "player_size", false,
                new Option("Size", "player_size.size", "%", "75", new Range(10, 300, 5)),
                new Option("For", "player_size.who", "", "You", List.of("You", "Everyone"))),
            new Module(Category.LOOKS, "Aura", "Lights around you in third person", "aura", false,
                new Option("Shape", "aura.shape", "", "Halo", List.of("Halo", "Orbit", "Helix")),
                new Option("Colour", "aura.colour", "", "Amber", Shade.NAMES)),
            new Module(Category.LOOKS, "Block looks", "Draw a block as another one", () -> new PhraseScreen("Block looks", "Two blocks, such as stone > glass", looks.blocks)),
            new Module(Category.GAME, "Swapped sounds", "Plays another sound instead of one", () -> new PhraseScreen("Swapped sounds", "Two sounds, such as anvil.place > note_block.bell", SoundSwaps.SWAPS)),
            new Module(Category.GAME, "Muted sounds", "Sounds you never want to hear", () -> new PhraseScreen("Muted sounds", "Part of a sound name, such as anvil", muted)),
            new Module(Category.LOOKS, "Hide particles", "Particles you never want to see", () -> new PhraseScreen("Hide particles", "Part of a particle name, such as snowflake for scythe trails", hiddenParticles)),
            new Module(Category.GAME, "Borderless window", "Fills the screen without a frame", "borderless", false),
            new Module(Category.GAME, "Pause menu buttons", "Eclipse and Quit game", "pause_buttons", true),
            new Module(Category.GAME, "Quick join", "Your last server on the title screen", "quick_join", true),
            new Module(Category.GAME, "Screenshot preview", "Shows it for a moment after F2", "screenshot_preview", true),
            new Module(Category.GAME, "Screenshots", "Look through your pictures", () -> new Gallery(minecraft.gameDirectory.toPath())),
            new Module(Category.GAME, "Auto sprint", "You sprint without holding the key", "auto_sprint", true),
            new Module(Category.GAME, "Auto reconnect", "Joins again after a lost connection", "reconnect", false),
            new Module(Category.WORLD, "Waypoints", "Save spots and see them in the world", () -> new WaypointScreen(waypoints),
                new Option("Markers", "waypoints.show", "", "Shown", List.of("Shown", "Hidden")),
                new Option("Beams", "waypoints.beams", "", "On", List.of("On", "Off")),
                new Option("Lines", "waypoints.lines", "", "Off", List.of("Off", "On")),
                new Option("From chat", "waypoints.chat", "", "On", List.of("On", "Off"))),
            new Module(Category.WORLD, "Last death", "Marks where you died for two minutes", "last_death", true),
            new Module(Category.WORLD, "Route", "Spots in order, such as veins to mine", "route", false,
                new Option("Your routes", () -> new PhraseScreen("Routes", "Type a name for a new route, then add spots with the key", routes)),
                new Option("Key to add a spot", "route.key", "N"),
                new Option("Next one within", "route.within", " blocks", "4", new Range(1, 50, 0.5)),
                new Option("Paste a route", () -> told("Paste a route", routes.paste(minecraft))),
                new Option("Copy the route in use", () -> told("Copy the route in use", routes.copy(minecraft)))),
            new Module(Category.GAME, "Hide pop-ups", "Recipes, advancements and tutorial", "hide_popups", false),
            new Module(Category.GAME, "Profiles", "Save all settings under a name", () -> new PhraseScreen("Profiles", "Type a name to save what is on now. /eclipse and the name uses it", profiles),
                new Option("Copy your settings", () -> told("Copy your settings", profiles.copy(minecraft))),
                new Option("Paste settings", () -> told("Paste settings", profiles.paste(minecraft)))),
            new Module(Category.DEVELOPER, "Developer mode", "Load new builds while you play", "developer_mode", false),
            new Module(Category.DEVELOPER, "Paste GitHub token", "From your clipboard, for updates", () -> told("Paste GitHub token", pasteToken())),
            new Module(Category.DEVELOPER, "Copy server text", "To report wording Eclipse misses", () -> copy(serverText))).map(this::withReset).toList();
    }

    /** One more button under the settings, for modules with a few of them. */
    private Module withReset(Module module) {
        List<String> keys = module.options.stream().map(Option::key).filter(Objects::nonNull).toList();
        if (keys.size() < 2) return module;
        Option reset = new Option("Default settings", null, "", "Reset", List.of(), null, () -> {
            // A number box that is still open would save its number again.
            clearFocus();
            Profiles.values().keySet().removeAll(keys);
            Settings.save();
            return this;
        });
        return new Module(module.category, module.name, module.about, module.key, module.fallback, module.screen, Stream.concat(module.options.stream(), Stream.of(reset)).toList());
    }

    List<String> switches() {
        return modules.stream().filter(module -> module.key != null).map(Module::name).toList();
    }

    /** Switches a module by its name, or by words that fit only one. Tells how it is now. */
    String toggle(String name) {
        List<Module> switches = modules.stream().filter(module -> module.key != null).toList();
        List<Module> found = switches.stream().filter(module -> module.name.equalsIgnoreCase(name)).toList();
        if (found.isEmpty()) found = switches.stream().filter(module -> Text.hasWords(module.name, name)).toList();
        if (name.isBlank() || found.isEmpty()) return "No switch called " + name;
        if (found.size() > 1) return found.stream().limit(3).map(Module::name).collect(Collectors.joining(", ")) + (found.size() > 3 ? "..." : "") + "?";
        Module module = found.getFirst();
        Eclipse.CONFIG.set(module.key, !module.on());
        Settings.save();
        return module.name + (module.on() ? ": On" : ": Off");
    }

    /** Every setting in this menu and the places of the tiles, but not developer mode, so a profile cannot stop updates. */
    Set<String> keys() {
        Stream<String> settings = modules.stream().filter(module -> module.category != Category.DEVELOPER).flatMap(module -> Stream.concat(Stream.of(module), module.options.stream()).map(entry -> entry instanceof Module whole ? whole.key : ((Option) entry).key));
        Stream<String> places = Stream.of(Widget.values()).flatMap(widget -> Stream.of(widget.key + ".x", widget.key + ".y"));
        return Stream.concat(settings, places).filter(Objects::nonNull).collect(Collectors.toSet());
    }

    /** Names of what is switched on, without the tiles, which you can see anyway. */
    String active() {
        return modules.stream().filter(module -> module.category != Category.HUD && module.category != Category.SKYBLOCK_HUD && module.on()).map(Module::name).sorted().collect(Collectors.joining("\n"));
    }

    private Screen told(String title, String text) {
        return new AlertScreen(() -> minecraft.setScreen(this), Component.literal(title), Component.literal(text));
    }

    /** In the game, because a change in the file is lost when the game is open. */
    private String pasteToken() {
        String token = Text.token(minecraft.keyboardHandler.getClipboard());
        if (token.isEmpty()) return "There is no GitHub token on your clipboard. Copy the whole token, which starts with github_pat_, and click this again.";
        Eclipse.CONFIG.set("github_token", token);
        Settings.save();
        // So it does not end up in chat by accident. The game ignores an empty text here.
        minecraft.keyboardHandler.setClipboard(" ");
        return "Saved, and taken off your clipboard. Switch on Developer mode, then the Live updates line says within two minutes whether it works. Keep it secret: do not share config/eclipse.properties.";
    }

    private Screen copy(ServerText serverText) {
        minecraft.keyboardHandler.setClipboard(serverText.collect(minecraft));
        return new AlertScreen(() -> minecraft.setScreen(this), Component.literal("Copied to your clipboard"),
            Component.literal("Sidebar, tab list, boss bars, held item, chest titles, the last bazaar and recipe menus and server messages. Player chat should be left out, but names or a stray message can be in it, so read it before you share it."));
    }

    /** Saved under the key with ".sound" behind it. */
    private static Option sound(String key, String fallback) {
        return new Option("Sound", key + ".sound", "", fallback, ChatAlerts.SOUNDS);
    }

    private static Option chatter(String name, ServerChatter kind) {
        return new Option(name, kind.key, "", "Hidden", List.of("Hidden", "Shown"));
    }

    private static Module tile(Widget widget, String about, Option... more) {
        List<Option> options = new ArrayList<>(List.of(more));
        options.add(new Option("Only in some areas", () -> new PhraseScreen(widget.label + " only in", "Part of an area's name, such as Crypts" + (Widget.INFO.area().isEmpty() ? "" : ". You are in " + Widget.INFO.area()), new PhraseList(widget.areas))));
        options.addFirst(new Option("Colour", widget.key + ".colour", "", "Amber", Shade.NAMES));
        options.addFirst(new Option("Size", widget.key + ".size", "%", "100", new Range(50, 200, 5)));
        return new Module(EVERYWHERE.contains(widget) ? Category.HUD : Category.SKYBLOCK_HUD, widget.label, about, widget.key, widget.defaultOn, options.toArray(Option[]::new));
    }

    @Override
    protected void init() {
        int panelWidth = Math.min(380, width - 16);
        int panelHeight = Math.min(290, height - 16);
        left = (width - panelWidth) / 2;
        top = (height - panelHeight) / 2;
        right = left + panelWidth;
        bottom = top + panelHeight;
        // All of them have to fit, also in a small window.
        int step = Math.min(20, (panelHeight - HEADER - 24) / Category.values().length);
        for (Category each : Category.values()) {
            addRenderableWidget(new Tab(each.label, top + HEADER + each.ordinal() * step, step - 1, each, () -> {
                category = each;
                search = "";
                expanded = null;
                first = 0;
                rebuildWidgets();
            }));
        }
        addRenderableWidget(new Tab("Move HUD", bottom - 22, 18, null, () -> minecraft.setScreen(new HudScreen(this))));

        addRenderableWidget(new SchemeSwitch());
        EditBox box = new EditBox(font, right - 118, top + 5, 110, 16, Component.literal("Search modules"));
        box.setHint(Component.literal("Search"));
        box.setValue(search);
        box.setResponder(text -> {
            search = text;
            expanded = null;
            first = 0;
            list();
        });
        addRenderableWidget(box);
        list();
    }

    /** The chosen category, or what the search finds anywhere. */
    private List<Module> modules() {
        return modules.stream().filter(module -> !search.isBlank() ? module.found(search) : category == Category.FAVOURITES ? favourites.phrases().contains(module.name) : module.category == category).toList();
    }

    /** Replaces only the cards, so the search box keeps its cursor while you type. */
    private void list() {
        shown.forEach(this::removeWidget);
        shown.clear();
        waiting = null;
        lines = new ArrayList<>();
        for (Module module : modules()) {
            lines.add(y -> new Card(module, y));
            if (module == expanded) for (Option option : module.options) lines.add(y -> option.range == null ? new Choice(option, y) : new Slider(option, y));
        }
        rows = Math.max(1, (bottom - top - HEADER - 4) / ROW);
        first = Math.clamp(first, 0, Math.max(0, lines.size() - rows));
        for (int i = first; i < Math.min(lines.size(), first + rows); i++) {
            int y = top + HEADER + (i - first) * ROW;
            AbstractWidget line = addRenderableWidget(lines.get(i).apply(y));
            shown.add(line);
            if (line instanceof Card card && !card.module.options.isEmpty()) shown.add(addRenderableWidget(new Expand(card.module, i, y)));
            if (line instanceof Slider slider) shown.add(addRenderableWidget(slider.box));
        }
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor g, int mouseX, int mouseY, float delta) {
        // In every frame, so a change shows at once.
        scheme = Scheme.now();
        accent = scheme.accent();
        g.fill(left, top, right, bottom, scheme.panel);
        g.fill(left, top, left + SIDEBAR, bottom, scheme.side);
        g.fillGradient(left, top, left + 2, bottom, accent, scheme.end());
        logo(g, left + 13, top + 12.5f, 5.5f);
        write(g, title.getString(), left + 23, top + 9, accent);
        write(g, search.isBlank() ? category.label : "Search", left + SIDEBAR + 8, top + 9, scheme.text);
        if (lines.isEmpty()) write(g, search.isBlank() ? "Right-click a module to put it here" : "Nothing found", left + SIDEBAR + 8, top + HEADER + 6, scheme.faint);
        if (search.isBlank() && category == Category.DEVELOPER) {
            write(g, font.plainSubstrByWidth("Live updates: " + DevMode.status, right - left - SIDEBAR - 16), left + SIDEBAR + 8, top + HEADER + lines.size() * ROW + 6, scheme.faint);
        }
        if (lines.size() > rows) {
            int track = rows * ROW - 2;
            int bar = top + HEADER + track * first / lines.size();
            g.fill(right - 5, bar, right - 3, bar + track * rows / lines.size(), scheme.faint);
        }
        super.extractRenderState(g, mouseX, mouseY, delta);
    }

    private void write(GuiGraphicsExtractor g, String text, int x, int y, int colour) {
        g.text(font, text, x, y, colour, scheme.shadow());
    }

    /** The moon in front of the sun, in the menu's colour. */
    private void logo(GuiGraphicsExtractor g, float x, float y, float size) {
        stage.begin(width, height);
        stage.disc(stage.lightBehind, x, y, size * 2, size * 2, Stage.alpha(accent, 0.7f));
        float[] radii = {0, 0.95f, 1.05f};
        float[] shares = {1, 1, 0};
        stage.rings(stage.text, x, y, size, size, radii, shares, accent);
        stage.rings(stage.text, x - size * 0.13f, y + size * 0.13f, size * 0.8f, size * 0.8f, radii, shares, 0xFF000000 | scheme.panel);
        stage.draw(g);
    }

    @Override
    public boolean mouseScrolled(double x, double y, double scrollX, double scrollY) {
        first -= (int) Math.signum(scrollY);
        list();
        return true;
    }

    @Override
    public boolean keyPressed(KeyEvent event) {
        if (waiting == null) return super.keyPressed(event);
        take(event.isEscape() ? "" : Keys.name(event));
        return true;
    }

    @Override
    public boolean mouseClicked(MouseButtonEvent event, boolean doubled) {
        if (waiting == null || !Keys.MOUSE_TOO.contains(waiting.option.key) || Keys.name(event).isEmpty()) return super.mouseClicked(event, doubled);
        take(Keys.name(event));
        return true;
    }

    private void take(String key) {
        if (!key.isEmpty()) {
            Eclipse.CONFIG.set(waiting.option.key, key);
            Settings.save();
            waiting.setMessage(Choice.label(waiting.option));
        }
        waiting = null;
    }

    /** Takes over a number that is still being typed, and saves what the sliders have set. */
    @Override
    public void removed() {
        clearFocus();
        Settings.save();
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }

    private final class Tab extends AbstractButton {
        private final Category opens;
        private final Runnable action;

        Tab(String label, int y, int high, Category opens, Runnable action) {
            super(left + 6, y, SIDEBAR - 12, high, Component.literal(label));
            this.opens = opens;
            this.action = action;
        }

        @Override
        public void onPress(InputWithModifiers input) {
            action.run();
        }

        @Override
        protected void extractContents(GuiGraphicsExtractor g, int mouseX, int mouseY, float delta) {
            boolean chosen = opens == category && search.isBlank();
            if (chosen || isHoveredOrFocused()) g.fill(getX(), getY(), getRight(), getBottom(), chosen ? 0x40000000 | accent & 0xFFFFFF : scheme.over);
            write(g, getMessage().getString(), getX() + 6, getY() + (getHeight() - 8) / 2, chosen ? accent : scheme.text);
        }

        @Override
        protected void updateWidgetNarration(NarrationElementOutput output) {
            defaultButtonNarrationText(output);
        }
    }

    /** Beside the search on every page: the whole menu in the other colours. */
    private final class SchemeSwitch extends AbstractButton {
        SchemeSwitch() {
            super(right - 138, top + 5, 16, 16, Component.literal("Colour scheme"));
        }

        @Override
        public void onPress(InputWithModifiers input) {
            Eclipse.CONFIG.set(Scheme.KEY, !Eclipse.CONFIG.on(Scheme.KEY, false));
            Settings.save();
            // The card of it says On or Off too.
            list();
        }

        @Override
        protected void extractContents(GuiGraphicsExtractor g, int mouseX, int mouseY, float delta) {
            g.fill(getX(), getY(), getRight(), getBottom(), isHoveredOrFocused() ? scheme.over : scheme.card);
            g.fill(getX() + 4, getY() + 4, getX() + 8, getBottom() - 4, accent);
            g.fill(getX() + 8, getY() + 4, getRight() - 4, getBottom() - 4, scheme.faint);
        }

        @Override
        protected void updateWidgetNarration(NarrationElementOutput output) {
            defaultButtonNarrationText(output);
        }
    }

    private final class Card extends AbstractButton {
        private final Module module;

        Card(Module module, int y) {
            super(left + SIDEBAR + 8, y, right - left - SIDEBAR - 16 - (module.options.isEmpty() ? 0 : 20), ROW - 2, label(module));
            this.module = module;
            // Only when it is cut off.
            if (font.width(about()) > getWidth() - 50) setTooltip(Tooltip.create(Component.literal(about())));
        }

        private String about() {
            return search.isBlank() ? module.about : module.category.label + ": " + module.about;
        }

        private static Component label(Module module) {
            return Component.literal(module.name + (module.screen != null ? "..." : module.on() ? ": On" : ": Off"));
        }

        @Override
        public void onPress(InputWithModifiers input) {
            if (module.screen != null) {
                minecraft.setScreen(module.screen.get());
                return;
            }
            Eclipse.CONFIG.set(module.key, !module.on());
            Settings.save();
            setMessage(label(module));
        }

        /** The right button puts it into the favourites, or takes it out. */
        @Override
        public boolean mouseClicked(MouseButtonEvent event, boolean doubled) {
            if (event.button() != 1 || !isMouseOver(event.x(), event.y())) return super.mouseClicked(event, doubled);
            if (favourites.phrases().contains(module.name)) favourites.remove(module.name);
            else favourites.add(module.name);
            playDownSound(minecraft.getSoundManager());
            list();
            return true;
        }

        @Override
        protected void extractContents(GuiGraphicsExtractor g, int mouseX, int mouseY, float delta) {
            g.fill(getX(), getY(), getRight(), getBottom(), isHoveredOrFocused() ? scheme.over : scheme.card);
            write(g, module.name, getX() + 8, getY() + 3, scheme.text);
            if (favourites.phrases().contains(module.name)) write(g, "★", getX() + 12 + font.width(module.name), getY() + 3, accent);
            write(g, font.plainSubstrByWidth(about(), getWidth() - 50), getX() + 8, getY() + 13, scheme.faint);
            if (module.screen != null) {
                write(g, "Open", getRight() - 8 - font.width("Open"), getY() + 8, accent);
                return;
            }
            int x = getRight() - 30;
            int y = getY() + 7;
            boolean on = module.on();
            g.fill(x, y, x + 22, y + 10, on ? accent : scheme.track);
            g.fill(on ? x + 13 : x + 1, y + 1, on ? x + 21 : x + 9, y + 9, on ? 0xFF000000 | scheme.panel : scheme.faint);
        }

        @Override
        protected void updateWidgetNarration(NarrationElementOutput output) {
            defaultButtonNarrationText(output);
        }
    }

    /** Shows or hides the settings under a card. */
    private final class Expand extends AbstractButton {
        private final Module module;
        private final int line;

        Expand(Module module, int line, int y) {
            super(right - 26, y, 18, ROW - 2, Component.literal(module.name + " settings"));
            this.module = module;
            this.line = line;
        }

        @Override
        public void onPress(InputWithModifiers input) {
            int above = expanded == null ? -1 : modules().indexOf(expanded);
            // An open module further up closes, which moves this one up.
            int at = above >= 0 && above < line ? line - expanded.options.size() : line;
            expanded = expanded == module ? null : module;
            if (expanded != null) first = Math.max(Math.min(first, at), Math.min(at, at + module.options.size() - rows + 1));
            list();
        }

        @Override
        protected void extractContents(GuiGraphicsExtractor g, int mouseX, int mouseY, float delta) {
            g.fill(getX(), getY(), getRight(), getBottom(), isHoveredOrFocused() ? scheme.over : scheme.card);
            write(g, module == expanded ? "-" : "+", getX() + 6, getY() + 8, accent);
        }

        @Override
        protected void updateWidgetNarration(NarrationElementOutput output) {
            defaultButtonNarrationText(output);
        }
    }

    /** One setting. Each click takes the next choice, and the right button the one before. */
    private final class Choice extends AbstractButton {
        private final Option option;

        Choice(Option option, int y) {
            super(left + SIDEBAR + 20, y, right - left - SIDEBAR - 28, ROW - 2, label(option));
            this.option = option;
        }

        private static Component label(Option option) {
            return Component.literal(option.name + (option.screen != null ? "..." : ": " + option.shown()));
        }

        @Override
        public void onPress(InputWithModifiers input) {
            if (option.screen != null) {
                minecraft.setScreen(option.screen.get());
                return;
            }
            if (option.choices == null) {
                waiting = waiting == this ? null : this;
                return;
            }
            step(1);
        }

        @Override
        public boolean mouseClicked(MouseButtonEvent event, boolean doubled) {
            if (event.button() != 1 || !isMouseOver(event.x(), event.y()) || option.screen != null || option.choices == null) return super.mouseClicked(event, doubled);
            playDownSound(minecraft.getSoundManager());
            step(-1);
            return true;
        }

        private void step(int by) {
            // A value typed into the file by hand is not found, so this starts at the first choice.
            int at = Math.max(option.choices.indexOf(option.value()), by < 0 ? 0 : -1);
            Eclipse.CONFIG.set(option.key, option.choices.get(Math.floorMod(at + by, option.choices.size())));
            Settings.save();
            setMessage(label(option));
        }

        @Override
        protected void extractContents(GuiGraphicsExtractor g, int mouseX, int mouseY, float delta) {
            g.fill(getX(), getY(), getRight(), getBottom(), isHoveredOrFocused() ? scheme.over : scheme.inner);
            write(g, option.name, getX() + 8, getY() + 8, scheme.faint);
            String value = waiting == this ? "Press a key" : option.shown();
            write(g, value, getRight() - 8 - font.width(value), getY() + 8, accent);
        }

        @Override
        protected void updateWidgetNarration(NarrationElementOutput output) {
            defaultButtonNarrationText(output);
        }
    }

    /** A setting that is a number: slide it, or type it into the box on the right. */
    private final class Slider extends AbstractSliderButton {
        private static final int BOX = 56;
        private final Option option;
        private final int row;
        final NumberBox box;

        Slider(Option option, int y) {
            super(left + SIDEBAR + 24, y + 11, right - left - SIDEBAR - 28 - BOX - 14 - font.width(option.unit), 12, Component.empty(), 0);
            this.option = option;
            row = y;
            box = new NumberBox(option, this);
        }

        /** The box is what saves the number, so both always say the same. */
        @Override
        protected void applyValue() {
            box.setValue(Range.text(option.range.at(value)));
        }

        private void follow(double number) {
            value = option.range.share(number);
            updateMessage();
        }

        @Override
        protected void updateMessage() {
            setMessage(Component.literal(option.name + ": " + Range.text(option.number()) + option.unit));
        }

        @Override
        public boolean keyPressed(KeyEvent event) {
            if (!event.isLeft() && !event.isRight()) return super.keyPressed(event);
            double number = option.number();
            double step = option.range.step() > 0 ? option.range.step() : Math.max(1, number / 10);
            box.setValue(Range.text(option.range.fit(number + (event.isLeft() ? -step : step))));
            return true;
        }

        @Override
        public void extractWidgetRenderState(GuiGraphicsExtractor g, int mouseX, int mouseY, float delta) {
            g.fill(left + SIDEBAR + 20, row, right - 8, row + ROW - 2, isHoveredOrFocused() ? scheme.over : scheme.inner);
            write(g, option.name, getX() + 4, row + 3, scheme.faint);
            write(g, option.unit, right - 12 - font.width(option.unit), row + 8, scheme.faint);
            int from = getX() + 4;
            int to = getRight() - 4;
            int at = from + (int) Math.round((to - from) * value);
            int middle = getY() + 6;
            g.fill(from, middle - 1, to, middle + 1, scheme.track);
            g.fill(from, middle - 1, at, middle + 1, accent);
            g.fill(at - 2, middle - 4, at + 2, middle + 4, isHoveredOrFocused() ? scheme.text : accent);
            handleCursor(g);
        }
    }

    /** The exact number of a slider. It counts while you type, and is put in order when you leave the box. */
    private final class NumberBox extends EditBox {
        private final Option option;

        NumberBox(Option option, Slider slider) {
            super(MenuScreen.this.font, right - 12 - MenuScreen.this.font.width(option.unit) - Slider.BOX - 4, slider.row + 4, Slider.BOX, 16, Component.literal(option.name + " number"));
            this.option = option;
            setMaxLength(10);
            slider.follow(option.number());
            setValue(Range.text(option.number()));
            setResponder(text -> {
                double number = Range.read(text);
                if (number < 0 || option.range.fit(number) != number) return;
                Eclipse.CONFIG.set(option.key, Range.text(number));
                slider.follow(number);
            });
        }

        @Override
        public void setFocused(boolean focused) {
            if (!focused && isFocused()) {
                double number = Range.read(getValue());
                setValue(Range.text(number < 0 ? option.number() : option.range.fit(number)));
            }
            super.setFocused(focused);
            // The first key replaces the old number.
            if (focused) {
                moveCursorToEnd(false);
                setHighlightPos(0);
            }
        }

        @Override
        public boolean keyPressed(KeyEvent event) {
            if (!event.isConfirmation()) return super.keyPressed(event);
            MenuScreen.this.clearFocus();
            return true;
        }
    }
}
