package dev.eclipse.live;

import dev.eclipse.DevMode;
import dev.eclipse.Eclipse;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.function.Supplier;
import java.util.stream.Collectors;
import java.util.stream.Stream;
import net.minecraft.client.Minecraft;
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
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

/** Categories on the left, a card for each group of the chosen one on the right. */
final class MenuScreen extends Screen {
    enum Category {
        FAVOURITES("Favourites", Items.NETHER_STAR), HUD("HUD", Items.ITEM_FRAME), CHAT("Chat", Items.WRITABLE_BOOK), PLAYERS("Players", Items.NAME_TAG), ALERTS("Alerts", Items.BELL), SLAYER("Slayer", Items.ROTTEN_FLESH),
        COMBAT("Combat", Items.DIAMOND_SWORD), WORLD("World", Items.GRASS_BLOCK), MINING("Mining", Items.DIAMOND_PICKAXE), ITEMS("Items", Items.CHEST), MARKET("Market", Items.GOLD_INGOT), LOOKS("Looks", Items.ENDER_EYE),
        ARCADE("Arcade", Items.JUKEBOX), GAME("Game", Items.COMPARATOR), DEVELOPER("Developer", Items.COMMAND_BLOCK);

        final String label;
        final Item icon;

        Category(String label, Item icon) {
            this.label = label;
            this.icon = icon;
        }
    }

    /** What stands in the list: a group, a module of it, or a setting of that. */
    sealed interface Line {}

    /** Modules that belong together share one card, which opens to show them. */
    enum Group implements Line {
        SETUP(Category.HUD, "HUD setup", "All tiles, colours and the grid"),
        YOU(Category.HUD, "About you", "Health, mana, pet, armor, effects, skill"),
        INFO(Category.HUD, "Game and server", "FPS, ping, position, time, keys, clicks"),
        LISTS(Category.HUD, "Lists and texts", "Goals, today, notes, sidebar, tab list"),
        BARS(Category.HUD, "Hide the game's own HUD", "Hearts, effects, item name, maxed XP"),
        CHAT_WINDOW(Category.CHAT, "Chat window", "Size, stacking, heads, times"),
        CHAT_READ(Category.CHAT, "Tabs and history", "Tabs, search, copy, chats as tiles"),
        CHAT_FILTER(Category.CHAT, "Hide messages", "Your phrases, deaths, server chatter"),
        TYPING(Category.CHAT, "Writing and commands", "Sums, emojis, answers, short commands"),
        PARTY(Category.PLAYERS, "Party", "Tile, invites, joins, outline"),
        PEOPLE(Category.PLAYERS, "Friends and others", "Friends, notes, trades, status"),
        CROWD(Category.PLAYERS, "How players look", "Hide them or their armor, size"),
        MESSAGES(Category.ALERTS, "Messages", "Private messages, your name, phrases"),
        WARNINGS(Category.ALERTS, "Warnings about you", "Health, mana, inventory, breaks"),
        EVENTS(Category.ALERTS, "Events and timers", "Fireballs, fishing, Dark Auction"),
        QUEST(Category.SLAYER, "Quest", "Its time, levels, messages to hide"),
        SLAYER(Category.SLAYER, "Boss and minibosses", "Alert, outline, health, fight time"),
        SERAPH(Category.SLAYER, "Voidgloom Seraph", "Glyphs, beams and heads"),
        METER(Category.SLAYER, "RNG meter", "What is best, and where to sell it"),
        SLAYER_PROFIT(Category.SLAYER, "Profit trackers", "One for each slayer, and the caches"),
        WEAPONS(Category.COMBAT, "Weapons and damage", "Numbers, cooldowns, scythes, clicks"),
        MOBS(Category.COMBAT, "Mobs", "Marked mobs, target, kills per hour"),
        ORION(Category.COMBAT, "Orion", "Profit, the next star, its texts"),
        SPOTS(Category.WORLD, "Waypoints and routes", "Saved spots and routes"),
        END(Category.WORLD, "The End", "Zealots, Wardens, Protector, nodes"),
        DRAGON(Category.WORLD, "Dragons", "Fight, profit, eyes, hitboxes"),
        RIFT(Category.WORLD, "Rift", "Time left, The Disturbed, names"),
        MINING(Category.MINING, "Ores and drill", "Profit, drill, spread, corpses"),
        WORMHOLE(Category.MINING, "Wormholes", "Cores, portals, tendrils, alert"),
        FORGE(Category.MINING, "Forge", "Your last picks, and timers"),
        INVENTORY(Category.ITEMS, "Inventory and menus", "Lock, binds, search, buttons, tile"),
        MENU_LOOK(Category.ITEMS, "Look of the inventory", "Rarity, glass, effects beside it"),
        DESCRIPTIONS(Category.ITEMS, "Item descriptions", "Notes, compare, where you have more"),
        STORAGE(Category.ITEMS, "Storage and sacks", "Search, overview, preview, worth"),
        GEAR(Category.ITEMS, "Pets, armor and accessories", "Their keys, wardrobe view, missing ones"),
        DROPS(Category.ITEMS, "Drops and progress", "Films, recap, achievements"),
        PRICES(Category.MARKET, "Item prices", "Worth, crafting cost, history"),
        COINS(Category.MARKET, "Your coins", "Purse, trades, what you paid"),
        OFFERS(Category.MARKET, "Good offers", "Price alerts, flips, deals, movers"),
        BAZAAR(Category.MARKET, "Bazaar orders", "Tile, outbid, filled, best price"),
        AUCTIONS(Category.MARKET, "Auction house", "Alerts, searches, prices, guard"),
        ITEM_LOOKS(Category.LOOKS, "Weapons and item looks", "Own weapons, dyes, skins, runes"),
        VIEWMODEL(Category.LOOKS, "Hands and animations", "Position, swings, inspect, idle"),
        CAMERA(Category.LOOKS, "Camera and zoom", "Zoom, freelook, third person"),
        SKY(Category.LOOKS, "Sky and light", "Fullbright, fog, weather, time"),
        AIM(Category.LOOKS, "Crosshair and blocks", "Crosshair, outline, block looks"),
        HIDE(Category.LOOKS, "Hide things", "Explosions, particles, pop-ups"),
        ARCADE(Category.ARCADE, "Games", "Fourteen games and their boards"),
        ARCADE_TILES(Category.ARCADE, "Arcade tiles", "Click one to open its game"),
        KEYS(Category.GAME, "Keys and automation", "Command keys, executables, sprint"),
        AFK(Category.GAME, "AFK and joining", "Auto AFK, joining again, last server"),
        SOUNDS(Category.GAME, "Music and sounds", "What plays, sounds to mute or swap"),
        WINDOW(Category.GAME, "Window and screenshots", "Borderless, pause menu, pictures"),
        PROFILES(Category.GAME, "Settings and news", "Profiles, import, colours, what's new"),
        DEVELOPER(Category.DEVELOPER, "Developer", "Live updates and server text");

        final Category category;
        final String label;
        final String about;

        Group(Category category, String label, String about) {
            this.category = category;
            this.label = label;
            this.about = about;
        }
    }

    /** A setting that steps through its choices, is a number in a range, or opens a screen of its own. */
    record Option(String name, String key, String unit, String fallback, List<String> choices, Range range, Supplier<Screen> screen) implements Line {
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
            // From the HUD Customizer.
            return choices == null ? Keys.shown(value()) : value().startsWith("#") ? "Your own" : value() + unit;
        }

        double number() {
            double saved = Range.read(value());
            return range.fit(Double.isNaN(saved) ? Range.read(fallback) : saved);
        }
    }

    /** Either a switch saved under a key, or a screen of its own. */
    record Module(Group group, String name, String about, String key, boolean fallback, Supplier<Screen> screen, List<Option> options) implements Line {
        Module(Group group, String name, String about, String key, boolean fallback, Option... options) {
            this(group, name, about, key, fallback, null, List.of(options));
        }

        Module(Group group, String name, String about, Supplier<Screen> screen, Option... options) {
            this(group, name, about, null, false, screen, List.of(options));
        }

        boolean found(String search) {
            StringBuilder text = new StringBuilder(name).append(' ').append(about).append(' ').append(group.category.label).append(' ').append(group.label);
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
    /** Kept while the game runs, so the menu opens where you left it. */
    private static Category category = Category.HUD;
    /** The group that shows its modules, or null. */
    private static Group open;

    private final Stage stage = new Stage();
    private final List<Module> fixed;
    private final Swings swings;
    private final Looks looks;
    /** With one for each item that swings in its own way or has its own place. */
    private List<Module> modules;
    /** Names of modules. */
    private final PhraseList favourites = new PhraseList("favourites");
    private final List<AbstractWidget> shown = new ArrayList<>();
    private String search = "";
    private Scheme scheme = Scheme.NORMAL;
    private int accent;
    private Module expanded;
    /** The setting that takes the next key. */
    private Choice waiting;
    private List<Line> lines = List.of();
    private int left;
    private int top;
    private int right;
    private int bottom;
    private int first;
    private int rows;

    MenuScreen(Waypoints waypoints, Storage storage, SlotHighlight highlight, PhraseList spam, PhraseList alerts, CommandKeys commandKeys, ServerText serverText, Looks looks, Swings swings, PhraseList muted, PhraseList hiddenParticles, Swaps shortCommands, Swaps petKeys, Swaps wardrobeKeys, Profiles profiles, Routes routes, Swaps inventoryButtons, DropLog dropLog, PhraseList markedMobs, DropScenes scenes) {
        super(Component.literal("Eclipse"));
        this.swings = swings;
        this.looks = looks;
        fixed = Stream.of(
            new Module(Group.SETUP, "All tiles", "Show or hide the whole HUD", "hud.tiles", true,
                new Option("Colour", TileLook.ACCENT, "", TileLook.NORMAL, Stream.concat(Stream.of(TileLook.NORMAL), Shade.NAMES.stream()).toList()),
                new Option("Border", TileLook.BORDER, "", "Left", TileLook.BORDERS),
                new Option("Background colour", TileLook.BEHIND, "", TileLook.DARK, TileLook.COLOURS),
                new Option("Background strength", TileLook.STRENGTH, "%", "70", new Range(0, 100, 5))),
            new Module(Group.SETUP, "HUD Customizer", "Your own colours, gradients and icons", () -> new HudCustomizer(this, null)),
            new Module(Group.SETUP, "Translucent blocks", "Tiles behind the F3 text fade, not hide", TranslucentBlocks.KEY, false,
                new Option("Opacity", TranslucentBlocks.KEY + ".opacity", "%", "30", new Range(1, 100, 1))),
            new Module(Group.PROFILES, "Colour scheme", "The whole menu in other colours", Scheme.KEY, false,
                new Option("Scheme", "menu.scheme.name", "", "Light", Scheme.NAMES),
                new Option("Colour when off", "menu.colour", "", "Amber", Shade.NAMES)),
            new Module(Group.SETUP, "Grid", "Lines in Move HUD to line up tiles", HudScreen.GRID, false,
                new Option("Size", "hud.grid.size", "", "20", HudScreen.SIZES),
                new Option("Tiles snap to it", "hud.grid.snap", "", "On", List.of("On", "Off"))),
            tile(Group.WEAPONS, Widget.COOLDOWN, "Until a right-click ability is ready",
                new Option("Sound when an ability is ready", "cooldowns.sound", "", "Off", ChatAlerts.SOUNDS)),
            tile(Group.INFO, Widget.FPS, "Frames per second"),
            tile(Group.INFO, Widget.PING, "Delay to the server"),
            tile(Group.INFO, Widget.POSITION, "Coordinates and facing"),
            tile(Group.INFO, Widget.TIME, "Your computer's clock"),
            tile(Group.QUEST, Widget.SLAYER, "Times your slayer quest"),
            tile(Group.SLAYER, Widget.BOSS, "Times the boss fight",
                new Option("More boss names", () -> new PhraseScreen("More boss names", "Words in the boss bar of other bosses", Widget.BOSSES)),
                new Option("Best kill times", () -> new PhraseScreen("Best kill times", "Win a boss fight and its time shows up here", Widget.KILLS))),
            tile(Group.COINS, Widget.PROFIT, "Coins won, off and on to restart"),
            tile(Group.INFO, Widget.SESSION, "Time since you started the game"),
            tile(Group.YOU, Widget.PET, "The pet you have out"),
            new Module(Group.YOU, Widget.ARMOR.label, "What you wear", Widget.ARMOR.key, Widget.ARMOR.defaultOn,
                new Option("Text", Widget.ARMOR.key + ".text", "", "On", List.of("On", "Off")),
                new Option("Texture", Widget.ARMOR.key + ".texture", "", "On", List.of("On", "Off")),
                new Option("Direction", Widget.ARMOR.key + ".direction", "", "Vertical", List.of("Vertical", "Horizontal")),
                TileLook.options(Widget.ARMOR.key).getFirst(), TileLook.options(Widget.ARMOR.key).getLast()),
            tile(Group.YOU, Widget.MAGIC_FIND, "From the text above the hotbar"),
            tile(Group.YOU, Widget.HEALTH, "A bar, from the text above the hotbar"),
            tile(Group.YOU, Widget.MANA, "A bar, from the text above the hotbar"),
            tile(Group.INFO, Widget.CPS, "Your clicks per second"),
            tile(Group.INFO, Widget.KEYS, "Keys and buttons you hold"),
            tile(Group.YOU, Widget.SKILL, "Progress, XP per hour, time to level"),
            tile(Group.DRAGON, Widget.DRAGON, "Eyes, its health, your damage and score",
                new Option("Health and your damage", "hud.dragon.fight", "", "On", List.of("On", "Off")),
                new Option("Who placed the eyes", "hud.dragon.who", "", "On", List.of("On", "Off"))),
            tile(Group.MINING, Widget.DRILL, "Its fuel, and when the ability is ready",
                new Option("Shows", "hud.drill.shows", "", "Both", List.of("Both", "Fuel", "Ability")),
                new Option("Say when the ability is ready", "hud.drill.alert", "", "On", List.of("On", "Off")),
                sound("hud.drill", "Bell")),
            tile(Group.WEAPONS, Widget.DPS, "Damage numbers near you per second",
                new Option("Within", "hud.dps.range", " blocks", "10", new Range(1, 100, 1))),
            tile(Group.MOBS, Widget.KILLS_PER_HOUR, "What you kill, and how many per hour",
                new Option("See all", () -> new PhraseScreen("Kills", "Nothing yet. Switch the tile off and on to start over.", Widget.KILLED))),
            tile(Group.LISTS, Widget.GOALS, "Items you collect, with missing parts",
                new Option("Set goals", () -> new PhraseScreen("Goals", "An item and how many, such as null ovoid > 500", Widget.GOAL_LIST.wanted)),
                sound("goals", "Level up")),
            tile(Group.LISTS, Widget.CHECKLIST, "What you do every day, until it is done",
                new Option("Set tasks", () -> new PhraseScreen("Today", "Things you do every day, open again at midnight", Widget.TASKS))),
            tile(Group.LISTS, Widget.NOTES, "Your own text on the screen",
                new Option("Write notes", () -> new PhraseScreen("Notes", "Each entry is one line on the screen", Widget.NOTED))),
            tile(Group.LISTS, Widget.TAB_LINES, "Lines you pick from the tab list",
                new Option("Pick lines", () -> new PhraseScreen("Tab lines", "A word from the line, such as Gems or Next expiry", Widget.TAB_WANTED))),
            tile(Group.LISTS, Widget.SIDEBAR, "The server's sidebar, to move, size and shorten",
                new Option("Hide lines", () -> new PhraseScreen("Sidebar", "A word from the line you do not want, such as www", Widget.SIDEBAR_HIDDEN))),
            tile(Group.YOU, Widget.EFFECTS, "Your potion effects with icons and their time",
                new Option("Icons", EffectTile.ICONS, "", "Shown", EffectTile.CHOICES),
                new Option("Names", EffectTile.NAMES, "", "Shown", EffectTile.CHOICES),
                new Option("Those without an end", EffectTile.ENDLESS, "", "Shown", EffectTile.CHOICES),
                new Option("Time turns red in the last", EffectTile.SOON, " s", "30", new Range(0, 300, 5))),
            tile(Group.METER, Widget.RNG, "What to set it on for your slayer"),
            tile(Group.RIFT, Widget.RIFT, "Time left in the Rift"),
            tile(Group.RIFT, Widget.DISTURBED, "Its next form, and when to place goop"),
            tile(Group.RIFT, Widget.BAIT, "How long your bait lasts, always there",
                sound("timers", "Bell")),
            tile(Group.MOBS, Widget.TARGET, "Name and health of the mob you look at"),
            tile(Group.SLAYER, Widget.BOSS_HEALTH, "Bars for your slayer boss and its minibosses",
                new Option("Minibosses", HealthBars.MINIBOSSES, "", "On", List.of("On", "Off"))),
            tile(Group.END, Widget.ZEALOTS, "Kills, and how many since a special one"),
            tile(Group.END, Widget.PROTECTOR, "What the tab list says about it"),
            tile(Group.CHAT_READ, Widget.SECOND_CHAT, "One chat in a tile of its own",
                new Option("Shows", "hud.second_chat.shows", "", "Party", List.of("Party", "Guild", "Instance", "Private"))),
            tile(Group.CHAT_READ, Widget.THIRD_CHAT, "Another chat in a tile",
                new Option("Shows", "hud.third_chat.shows", "", "Guild", List.of("Party", "Guild", "Instance", "Private"))),
            tile(Group.INVENTORY, Widget.INVENTORY, "Your items without opening it",
                new Option("Hotbar", Widget.HOTBAR, "", "Off", List.of("On", "Off")),
                new Option("Mark the selected slot", Widget.SELECTED, "", "On", List.of("On", "Off")),
                new Option("Hide while it is empty", Widget.HIDE_EMPTY, "", "Off", List.of("On", "Off"))),
            tile(Group.ARCADE_TILES, Widget.MINER, "Blocks, what the crew mines, gold veins"),
            tile(Group.ARCADE_TILES, Widget.DUNGEON, "Floor, level, health and gold"),
            tile(Group.ARCADE_TILES, Widget.ROCK, "How long you were a rock"),
            tile(Group.ARCADE_TILES, Widget.PHANTOM, "Your best and your last flight"),
            tile(Group.ARCADE_TILES, Widget.SNAKE, "Your best and your last length"),
            tile(Group.ARCADE_TILES, Widget.MERGE, "Score and best"),
            tile(Group.ARCADE_TILES, Widget.BLOCKS, "Your best and your last score"),
            tile(Group.ARCADE_TILES, Widget.SLOTS, "Chips and the last spin"),
            tile(Group.ARCADE_TILES, Widget.BLACKJACK, "Chips and the last hand"),
            tile(Group.ARCADE_TILES, Widget.POKER, "Chips and the last hand"),
            tile(Group.ARCADE_TILES, Widget.ROULETTE, "Chips and the last number"),
            tile(Group.ARCADE_TILES, Widget.HIGHER_LOWER, "Chips and the last round"),
            tile(Group.ARCADE_TILES, Widget.MINES, "Chips and the last field"),
            tile(Group.ARCADE_TILES, Widget.ROCKET, "Chips and the last flight"),
            tile(Group.BAZAAR, Widget.ORDERS, "Red when outbid, and how many are ahead"),
            tile(Group.PARTY, Widget.PARTY, "Your party. Click it to manage everyone",
                new Option("Promote, kick, invite", () -> new PartyScreen(null)),
                new Option("Without a party", Widget.PARTY.key + ".alone", "", "Shown", List.of("Shown", "Hidden"))),
            tile(Group.SOUNDS, Widget.MUSIC, "Spotify, YouTube, SoundCloud and others",
                new Option("Cover", Widget.MUSIC.key + ".cover", "", "On", List.of("On", "Off")),
                new Option("Song name", Widget.MUSIC.key + ".title", "", "On", List.of("On", "Off")),
                new Option("Artist", Widget.MUSIC.key + ".artist", "", "On", List.of("On", "Off")),
                new Option("Time and bar", Widget.MUSIC.key + ".time", "", "On", List.of("On", "Off")),
                new Option("Lyrics", Widget.MUSIC.key + ".lyrics", "", "On", List.of("On", "Off")),
                new Option("Lyrics light up", Widget.MUSIC.key + ".reading", "", Music.BY_WORD, List.of(Music.BY_LETTER, Music.BY_WORD, Music.BY_LINE)),
                new Option("Rows of lyrics", Widget.MUSIC.key + ".rows", "", "4", new Range(1, 10, 1)),
                new Option("Lyrics earlier or later", Widget.MUSIC.key + ".shift", " s", "0", new Range(-10, 10, 0.5f)),
                new Option("Show while paused", Widget.MUSIC.key + ".paused", "", "On", List.of("On", "Off"))),
            tile(Group.INFO, Widget.TPS, "How fast the server runs, 20 is full speed"),
            tile(Group.EVENTS, Widget.TIMERS, "Your own countdowns",
                new Option("Set timers", () -> new PhraseScreen("Timers", "A time and a name, such as 20m Forge or every 30m Potion", Widget.TIMES)),
                sound("timers", "Bell")),
            tile(Group.EVENTS, Widget.DARK_AUCTION, "Time to the next one, with reminders",
                reminder(60), reminder(30), reminder(15), reminder(5), reminder(1),
                new Option("Your own reminders", () -> new PhraseScreen("Dark Auction reminders", "Minutes before it starts, such as 45 or 1h 30m", Widget.REMINDERS)),
                sound(Widget.DARK_AUCTION.key, "Bell")),
            new Module(Group.CHAT_READ, "Chat tabs", "Read and write in one chat, and search", "chat_tabs", true),
            new Module(Group.CHAT_READ, "Long chat", "Scroll back 20,000 messages instead of 100", "long_chat", true),
            new Module(Group.CHAT_WINDOW, "Chat customizer", "How wide and how high the chat is", ChatSize.KEY, false,
                new Option("Width", ChatSize.KEY + ".width", " px", "320", new Range(40, 1000, 10)),
                new Option("Height while you type", ChatSize.KEY + ".open", " px", "180", new Range(20, 600, 10)),
                new Option("Height while you play", ChatSize.KEY + ".closed", " px", "90", new Range(20, 600, 10))),
            new Module(Group.CHAT_WINDOW, "Chat stacking", "Repeats become one line", "chat_stacking", true,
                new Option("Merge within", "chat_stacking.seconds", " s", "60", new Range(5, 600, 5))),
            new Module(Group.TYPING, "Chat calculator", "Type a sum, such as =1.5m*3", "chat_calculator", true),
            new Module(Group.TYPING, "Emoji codes", "Codes such as :heart: and :star:", "emojis", true,
                new Option("All codes", () -> new AlertScreen(() -> minecraft.setScreen(this), Component.literal("Emoji codes"), Component.literal(Emojis.all())))),
            new Module(Group.PEOPLE, "Friends", "Who is online, to message or invite", FriendsScreen::new),
            new Module(Group.PEOPLE, "Player notes", "Shown when they join, invite or trade", () -> new PhraseScreen("Player notes", "A player and your note, such as Alex > good tank", Widget.PLAYER_NOTES)),
            new Module(Group.TYPING, "Chat commands", "Answers !ping !loc !inv !warp !cf, ...", "chat_commands", true,
                new Option("Answer others in", "chat_commands.chats", "", "Party", List.of("Party", "Party and guild", "All")),
                new Option("Your own", () -> new PhraseScreen("Your own chat commands", "The command and your answer, such as discord > our invite link", Widget.OWN_REPLIES))),
            new Module(Group.TYPING, "Short commands", "Your own names, such as /w for /warp", () -> new PhraseScreen("Short commands", "Type the short one and the full one, such as w > warp", shortCommands)),
            new Module(Group.TYPING, "Hidden commands", "Keeps the server's commands out of the suggestions", () -> new PhraseScreen("Hidden commands", "One you remove here comes back when you change worlds", CommandOwner.HIDDEN)),
            new Module(Group.CHAT_READ, "Keep chat", "Old messages stay after you rejoin", "keep_chat", false),
            new Module(Group.CHAT_READ, "Copy chat", "Right-click a message to copy it", "copy_chat", true),
            new Module(Group.CHAT_WINDOW, "Chat times", "Point at a message to see when it came", "chat_times", true),
            new Module(Group.CHAT_WINDOW, "Chat heads", "The head of whoever wrote it", ChatHeads.KEY, true),
            new Module(Group.MESSAGES, "Message alerts", "Banner and sound for private messages", "message_alerts", true,
                sound("message_alerts", "Bell")),
            new Module(Group.MESSAGES, "Name pings", "A sound when someone says your name", "name_pings", true,
                sound("name_pings", "Orb")),
            new Module(Group.CHAT_FILTER, "Spam filter", "Hide messages with your phrases", () -> new PhraseScreen("Spam filter", "Chat messages with these words will be hidden", spam)),
            new Module(Group.DROPS, "Hidden drops", "Rare drops you do not care about", () -> new PhraseScreen("Hidden drops", "The name of an item, such as Null Ovoid", Widget.HIDDEN_DROPS)),
            new Module(Group.CHAT_FILTER, "Death hider", "Who was killed by what, except you", ServerChatter.DEATH_HIDER, true),
            new Module(Group.CHAT_FILTER, "Hide server chatter", "Joins, boss talk, mana, loot rolls", "hide_chatter", false,
                chatter("Who joins and leaves", ServerChatter.JOINS), chatter("Advent calendar", ServerChatter.CALENDAR), chatter("Warden and Disturbed", ServerChatter.BOSSES), chatter("Mana and abilities", ServerChatter.ABILITIES), new Option("Loot rolls", ServerChatter.ROLLS.key, "", "Hidden", List.of("Hidden", "Close ones", "Shown")),
                new Option("Close means missed by", "hide_chatter.close", "", "3", new Range(0.00001, 100, 0))),
            new Module(Group.MESSAGES, "Own alerts", "Banner and sound for your phrases", () -> new PhraseScreen("Own alerts", "Chat messages with these words show a banner", alerts),
                new Option("Banner time", "loot_alerts.seconds", " s", "3", new Range(1, 30, 0.5)),
                sound("chat_alerts", "Level up")),
            new Module(Group.DROPS, "Recap", "Profit and drops since the game started", () -> new RecapScreen(Widget.RECAP, dropLog, this)),
            new Module(Group.DROPS, "Achievements", "Medals for bosses, drops and arcade games", () -> new AchievementsScreen(this),
                new Option("Banner", Achievements.KEY + ".banner", "", "On", List.of("On", "Off")),
                sound(Achievements.KEY, "Level up")),
            new Module(Group.DROPS, "Drop scenes", "One of four films for each rare drop", "drop_scenes", true,
                new Option("Every film: play, switch off, remove", () -> new DropScenesScreen(scenes, this)),
                new Option("Key to skip one", "drop_scenes.skip", "Backspace"),
                new Option("Save a picture of it", "drop_scenes.picture", "", "Off", List.of("Off", "On"))),
            new Module(Group.DROPS, "Kills per drop", "Chat tells how many a rare one took", "drop_kills", false),
            new Module(Group.WEAPONS, "Damage numbers", "Shorter, only crits, or none at all", "damage_numbers", true,
                new Option("Numbers", DamageNumbers.SHOW, "", "Short", List.of("Short", "Original", "Hidden")),
                new Option("Short 12,345,678 is", DamageNumbers.STYLE, "", DamageNumbers.STYLES.getFirst(), DamageNumbers.STYLES),
                new Option("Only crits", DamageNumbers.CRITS, "", "Off", List.of("Off", "On")),
                new Option("Crit colour", "damage_numbers.crit", "", "Amber", Shade.NAMES)),
            new Module(Group.MENU_LOOK, "Item rarity", "Colours slots by rarity", "rarity", true,
                new Option("Background", Rarity.LOOK, "", Rarity.Look.LABELS.getFirst(), Rarity.Look.LABELS),
                new Option("Opacity", Rarity.OPACITY, "%", "45", Rarity.OPACITIES)),
            new Module(Group.INVENTORY, "Slot lock", "Point at a slot and press L", "slot_lock", true,
                new Option("Key", "slot_lock.key", "L")),
            new Module(Group.INVENTORY, "Slot binds", "Lines show what swaps on shift-click", "slot_binds", true,
                new Option("Key, over one slot and then the other", "slot_binds.key", "K"),
                new Option("Lines", SlotBinds.LINES, "", "All", List.of("All", "Where I point", "Off"))),
            new Module(Group.WEAPONS, "Etherwarp outline", "Shows where you land while you sneak", "etherwarp", true),
            new Module(Group.ITEM_LOOKS, "Weapons", "Yours look and shoot like guns and blades", Weapons.KEY, false,
                new Option("Choose weapons", () -> LookScreen.weapons(looks)),
                new Option("Charms", () -> LookScreen.charms(looks)),
                new Option("Charm size", Charm.SIZE, "%", "100", Charm.SIZES),
                new Option("Move only the item you hold", null, "", "Move", List.of(), null, this::moveHeld),
                new Option("All others get one", Weapons.KEY + ".all", "", "On", List.of("On", "Off")),
                new Option("In menus", Weapons.KEY + ".menus", "", "On", List.of("On", "Off")),
                new Option("Shoots with", Weapons.KEY + ".buttons", "", "Both", Weapons.BUTTONS),
                new Option("Draw moves", Inspect.DRAWS, "", "On", List.of("On", "Off")),
                new Option("Right click moves", Inspect.USES, "", "On", List.of("On", "Off")),
                new Option("Volume", Weapons.KEY + ".volume", "%", "60", Weapons.VOLUME),
                new Option("Kick", Weapons.KEY + ".recoil", "%", "100", Weapons.KICK),
                new Option("Flash", Weapons.KEY + ".flash", "", "On", List.of("On", "Off")),
                new Option("Trail", Weapons.KEY + ".tracer", " ms", "90", Weapons.TRACER),
                new Option("Trail colour", Weapons.KEY + ".colour", "", "Weapon", Weapons.COLOURS)),
            new Module(Group.ITEM_LOOKS, "Kill counter", "Your weapons count what they kill", KillCounter.KEY, true,
                new Option("On the weapon", KillCounter.KEY + ".colour", "", "By kills", KillCounter.COLOURS),
                new Option("All your weapons", () -> new PhraseScreen("Kills of your weapons", "Nothing yet. Kill something with a sword, bow, axe or wand", Widget.KILL_COUNTER))),
            new Module(Group.PEOPLE, "Status", "Any text above your head or that of others", StatusText.KEY, true,
                new Option("Write texts", StatusScreen::new),
                new Option("Size", StatusText.KEY + ".size", "%", "100", StatusText.SIZES),
                new Option("Higher by", StatusText.KEY + ".height", "%", "0", StatusText.HEIGHTS),
                new Option("Dark plate", StatusText.KEY + ".plate", "%", "25", new Range(0, 100, 5)),
                new Option("Seen from", StatusText.KEY + ".distance", " blocks", "64", StatusText.DISTANCES)),
            new Module(Group.ITEM_LOOKS, "Item looks", "Another item, a dye, a skin or a rune", () -> new LookScreen(looks),
                new Option("Outfits", () -> Outfits.screen(looks)),
                new Option("As a list", () -> new PhraseScreen("Item looks", "Its name and an item, dye, skin or weapon: every bow > weapon:Sniper/Gold", looks.items)),
                new Option("Runes as a list", () -> new PhraseScreen("Item runes", "Its name and a rune: hyperion > Embertrail", looks.runes))),
            new Module(Group.WEAPONS, "Scythe Beam", "A line in place of its trail", ScytheBeam.KEY, true,
                new Option("Width", "scythe_beam.width", " cm", "5", ScytheBeam.SIZES),
                new Option("Height", "scythe_beam.height", " cm", "5", ScytheBeam.SIZES),
                new Option("Colour", "scythe_beam.colour", "", "Blue", ScytheBeam.COLOURS),
                new Option("Own red", "scythe_beam.red", "", "255", ScytheBeam.PARTS),
                new Option("Own green", "scythe_beam.green", "", "255", ScytheBeam.PARTS),
                new Option("Own blue", "scythe_beam.blue", "", "255", ScytheBeam.PARTS)),
            new Module(Group.WARNINGS, "Low health", "Red screen edges and a sound", "low_health", true,
                new Option("Below", "low_health.below", "%", "25", new Range(1, 99, 1)),
                sound("low_health", "Pling")),
            new Module(Group.WARNINGS, "Low mana", "A banner and a sound", "low_mana", false,
                new Option("Below", "low_mana.below", "%", "20", new Range(1, 99, 1)),
                sound("low_mana", "Bell")),
            new Module(Group.WARNINGS, "Inventory full", "A banner when no slot is free", "inventory_full", true,
                sound("inventory_full", "Bell")),
            new Module(Group.WARNINGS, "Effect ending", "A banner before a potion effect is over", "effect_ending", false,
                new Option("Seconds before", "effect_ending.at", " s", "30", new Range(5, 300, 5)),
                sound("effect_ending", "Bell")),
            new Module(Group.WARNINGS, "Break reminder", "A banner after you played for a while", "break_reminder", false,
                new Option("Every", "break_reminder.every", " min", "60", new Range(5, 300, 5)),
                sound("break_reminder", "Bell")),
            tracker(Group.SLAYER_PROFIT, Widget.REVENANT_PROFIT, Trackers.Kind.REVENANT, "Profit of Revenant Horrors",
                new Option("Discount on slayer quests", "tracker.discount", "%", "0", new Range(0, 100, 5))),
            tracker(Group.SLAYER_PROFIT, Widget.VOIDGLOOM_PROFIT, Trackers.Kind.VOIDGLOOM, "Profit of Voidgloom Seraphs",
                new Option("Discount on slayer quests", "tracker.discount", "%", "0", new Range(0, 100, 5))),
            tracker(Group.SLAYER_PROFIT, Widget.VOIDBOUND_PROFIT, Trackers.Kind.VOIDBOUND, "Profit of the Voidbound slayer",
                new Option("Discount on slayer quests", "tracker.discount", "%", "0", new Range(0, 100, 5))),
            tracker(Group.SLAYER_PROFIT, Widget.SVEN_PROFIT, Trackers.Kind.SVEN, "Profit of Sven Packmasters and Fenrir",
                new Option("Discount on slayer quests", "tracker.discount", "%", "0", new Range(0, 100, 5))),
            tracker(Group.SLAYER_PROFIT, Widget.CACHES_PROFIT, Trackers.Kind.CACHES, "Profit of the Crypt Caches you open"),
            new Module(Group.SLAYER, "Kill times", "Tells in chat how long a boss took", "kill_messages", true),
            new Module(Group.QUEST, "Slayer levels", "How many bosses are left, and how long it takes", "slayer_levels", true),
            new Module(Group.METER, "Best RNG meter", "What to pick in /rng to earn the most", "rng_meter", true,
                new Option("All meters", Widget.METER::screen),
                new Option("List beside the meter", RngList.KEY, "", "On", List.of("On", "Off")),
                new Option("You sell to", "rng_meter.sell", "", RngMeter.WAYS.getFirst(), RngMeter.WAYS),
                new Option("Time for this many", "rng_meter.count", "", "1", new Range(1, 100, 1))),
            new Module(Group.QUEST, "Hide slayer messages", "Each one by itself, and alerts still work", SlayerLine.KEY, false, Stream.of(SlayerLine.values()).map(SlayerLine::option).toArray(Option[]::new)),
            new Module(Group.SLAYER, "Slayer alert", "When your boss spawns", "slayer_alert", true,
                sound("slayer_alert", "Pling")),
            new Module(Group.QUEST, "Quest swap", "A new slayer quest cancels the old one", "quest_swap", false),
            new Module(Group.SLAYER, "Slayer boss outline", "Your boss, from where it will appear", "slayer_outline", true,
                new Option("Line to it", "slayer_outline.line", "", "On", List.of("On", "Off")),
                new Option("Hitbox", "slayer_outline.hitbox", "", "On", List.of("On", "Off"))),
            new Module(Group.SLAYER, "Slayer minibosses", "A banner and an outline when one comes", MarkedMobs.MINIBOSSES, true,
                new Option("Line to it", MarkedMobs.MINIBOSSES + ".line", "", "On", List.of("On", "Off")),
                new Option("Hitbox", MarkedMobs.MINIBOSSES + ".hitbox", "", "On", List.of("On", "Off")),
                new Option("Colour", MarkedMobs.MINIBOSSES + ".colour", "", "Red", Shade.NAMES),
                sound(MarkedMobs.MINIBOSSES, "Pling")),
            new Module(Group.MOBS, "Marked mobs", "Outlines the mobs you name", () -> new PhraseScreen("Marked mobs", "Type part of a name, such as Special Zealot", markedMobs)),
            new Module(Group.SERAPH, "Yang Glyphs", "Marks the beacons of a Seraph", "slayer_beacons", true,
                sound("slayer_beacons", "Bell")),
            new Module(Group.SERAPH, "Radiation beams", "Marks them and how far you can go", "slayer_beams", true),
            new Module(Group.SERAPH, "Nukekubi heads", "Boxes around the heads of a Seraph", "nukekubi", true),
            new Module(Group.PARTY, "Party invite alert", "When someone wants you in their party", "party_alert", true,
                sound("party_alert", "Pling")),
            new Module(Group.PARTY, "Party joins", "Who joined your party, with their levels", "party_joins", false,
                sound("party_joins", "Pling")),
            new Module(Group.PEOPLE, "Trade alert", "When someone wants to trade with you", "trade_alert", true,
                sound("trade_alert", "Pling")),
            new Module(Group.MESSAGES, "Downtime alert", "Who writes !dt in your chats, and why", "downtime_alert", true,
                sound("downtime_alert", "Bell")),
            new Module(Group.MESSAGES, "Broadcasts", "Banner for giveaways and other news", "broadcast_alert", false,
                sound("broadcast_alert", "Bell")),
            new Module(Group.EVENTS, "Event alerts", "Fireball, Protector, radiation, ...", "event_alerts", true,
                new Option("Open the menu at a fire sale", "event_alerts.firesale", "", "Off", List.of("Off", "On")),
                sound("event_alerts", "Bell")),
            tracker(Group.MINING, Widget.MINING_PROFIT, Trackers.Kind.MINING, "Profit of what you mine",
                new Option("More mining items", () -> new PhraseScreen("More mining items", "The whole name of an item that counts as mined", Widget.MINED))),
            new Module(Group.MINING, "Corpse waypoints", "Marks those you saw until searched", "corpses", true,
                new Option("Banner", "corpses.banner", "", "On", List.of("On", "Off")),
                sound("corpses", "Off")),
            new Module(Group.END, "Warden/Protector waypoint", "Marks them while they are up", "protector_waypoint", true,
                new Option("Warden", "protector_waypoint.warden", "", "On", List.of("On", "Off")),
                new Option("Protector", "protector_waypoint.protector", "", "On", List.of("On", "Off"))),
            tracker(Group.ORION, Widget.ORION_PROFIT, Trackers.Kind.ORION, "Profit of the stars and their bosses"),
            new Module(Group.ORION, "Orion stars", "Your next star and the way there", "orion_stars", true,
                new Option("Waypoint", "orion_stars.mark", "", "On", List.of("On", "Off")),
                new Option("Path along the ground", "orion_stars.path", "", "On", List.of("On", "Off")),
                new Option("Straight line", "orion_stars.line", "", "Off", List.of("Off", "On")),
                new Option("Colour", "orion_stars.colour", "", "Pink", Shade.NAMES)),
            new Module(Group.ORION, "Hide Orion texts", "Big titles, star signs and their chat", OrionTexts.KEY, true,
                new Option("Constellation complete", OrionTexts.KEY + ".title", "", "Hidden", List.of("Hidden", "Shown")),
                new Option("Bosses and their phases", OrionTexts.KEY + ".boss", "", "Hidden", List.of("Hidden", "Shown")),
                new Option("Fallen Star, over the star", OrionTexts.KEY + ".sign", "", "Hidden", List.of("Hidden", "Shown")),
                new Option("Chat: You read the night sky", OrionTexts.KEY + ".sky", "", "Hidden", List.of("Hidden", "Shown")),
                new Option("Chat: Why no stars fall here", OrionTexts.KEY + ".failed", "", "Hidden", List.of("Hidden", "Shown")),
                new Option("Chat: Next star and its distance", OrionTexts.KEY + ".next", "", "Hidden", List.of("Hidden", "Shown")),
                new Option("Chat: The star cracks open", OrionTexts.KEY + ".cracks", "", "Hidden", List.of("Hidden", "Shown")),
                new Option("Chat: A star woke a boss", OrionTexts.KEY + ".erupts", "", "Hidden", List.of("Hidden", "Shown")),
                new Option("Chat: How to fight the boss", OrionTexts.KEY + ".tips", "", "Hidden", List.of("Hidden", "Shown")),
                new Option("Ophion, big titles and chat", OrionTexts.KEY + ".ophion", "", "Hidden", List.of("Hidden", "Shown")),
                new Option("Banner: who spawned Ophion", OrionTexts.KEY + ".spawned", "", "On", List.of("On", "Off")),
                new Option("Chat: You defeated", OrionTexts.KEY + ".defeated", "", "Hidden", List.of("Hidden", "Shown")),
                new Option("Chat: The star held", OrionTexts.KEY + ".held", "", "Hidden", List.of("Hidden", "Shown")),
                new Option("Chat: BONUS! also dropped", OrionTexts.KEY + ".bonus", "", "Hidden", List.of("Hidden", "Shown"))),
            tracker(Group.DRAGON, Widget.DRAGONS_PROFIT, Trackers.Kind.DRAGONS, "Profit of dragons, minus your eyes"),
            tracker(Group.END, Widget.WARDENS_PROFIT, Trackers.Kind.WARDENS, "Profit of Wardens and Protectors"),
            tracker(Group.END, Widget.ZEALOTS_PROFIT, Trackers.Kind.ZEALOTS, "Profit of Zealots and their eyes"),
            new Module(Group.END, "End nodes", "Boxes around the shiny ones", "end_nodes", true),
            new Module(Group.MINING, "Mining spread", "Outlines what breaks along", "mining_spread", true,
                new Option("Outlines", "mining_spread.show", "", "On", List.of("On", "Off")),
                new Option("Learn as you mine", "mining_spread.learn", "", "On", List.of("On", "Off")),
                new Option("Colour", "mining_spread.colour", "", "Green", Shade.NAMES),
                new Option("What it learned", "mining_spread.forget", "", "Keep", List.of("Keep", "Forget"))),
            tracker(Group.RIFT, Widget.DISTURBED_PROFIT, Trackers.Kind.DISTURBED, "Profit of the Disturbed, minus goop"),
            new Module(Group.RIFT, "Rift names", "Turns backwards names around", "rift_names", true),
            new Module(Group.RIFT, "Rift mob size", "Mobs keep their normal size there", "rift_mob_size", true),
            new Module(Group.WORMHOLE, "Wormhole Core", "Marks it once you have seen it", "wormhole_core", true,
                new Option("Banner", "wormhole_core.banner", "", "On", List.of("On", "Off")),
                sound("wormhole_core", "Pling")),
            new Module(Group.WORMHOLE, "Portals", "The way out of a wormhole, and tendrils", "return_portal", true,
                new Option("Highlight tendrils", "return_portal.tendrils", "", "On", List.of("On", "Off")),
                new Option("Banner", "return_portal.banner", "", "Off", List.of("Off", "On")),
                sound("return_portal", "Off")),
            new Module(Group.WORMHOLE, "Wormhole alert", "Says when one opens near you", "wormhole_alert", true,
                sound("wormhole_alert", "Pling")),
            new Module(Group.MOBS, "Faded souls", "Raised souls look like ghosts", "faded_souls", false),
            new Module(Group.RIFT, "Rift alert", "Use your Phoenix before it closes", "rift_alert", true,
                new Option("Seconds left", "rift_alert.seconds", " s", "30", new Range(5, 600, 5)),
                sound("rift_alert", "Pling")),
            new Module(Group.DRAGON, "Dragon hitboxes", "Lines around the parts you can hit", "dragon_hitboxes", false),
            new Module(Group.DRAGON, "Golden Dragon math", "Solves what it asks", "dragon_math", true,
                new Option("Copy the answer", "dragon_math.copy", "", "Off", List.of("Off", "On"))),
            new Module(Group.PRICES, "Prices", "Shows what items are worth", "prices", true,
                new Option("Own prices", () -> new PhraseScreen("Own prices", "An item and its price, such as summoning eye > 1.2m", Widget.PRICES.own))),
            new Module(Group.COINS, "What you paid", "In the description, and what it is now", "paid", true,
                new Option("Your purchases", () -> new PhraseScreen("Your purchases", "Nothing yet. What you buy from now on shows up here", Widget.PAID.bought))),
            new Module(Group.PRICES, "Price history", "Hold Shift over an item", "price_history", true),
            new Module(Group.OFFERS, "Cheap offers", "Green frame in the auction house", "bargains", true,
                new Option("Cheaper by", "bargains.percent", "%", "30", new Range(1, 95, 1))),
            new Module(Group.AUCTIONS, "Overprice guard", "Asks before you pay far too much", "overprice", false,
                new Option("Dearer than usual by", "overprice.percent", "%", "100", new Range(10, 1000, 10))),
            new Module(Group.PRICES, "Crafting cost", "What the parts of an item cost", "recipes", true,
                new Option("Learned recipes", () -> new PhraseScreen("Learned recipes", "Eclipse knows most. Others you open in /recipe show up here", Widget.RECIPES)),
                new Option("Not learned yet", () -> new PhraseScreen("Not learned yet", "Eclipse knows every recipe DragSim lists", Widget.RECIPE_LEARNER)),
                new Option("Learn them on its own", RecipeLearner.KEY, "", "On", List.of("On", "Off")),
                new Option("Worth crafting", () -> new PhraseScreen("Worth crafting, " + Market.fees(), "Items that sell for more than their parts cost", Widget.RECIPES.paying)),
                new Option("Market fee", "market_fee", "%", "0", new Range(0, 20, 0.05)),
                new Option("From what you own", () -> new PhraseScreen("You can craft", "Open your storages and sacks once. What earns the most is first", new Finds(() -> PriceCheck.craftable(minecraft, storage), "Open")))),
            new Module(Group.STORAGE, "Sacks", "Shows how much of an item is in them", "sacks", true,
                new Option("Ask DragSim, also for profit", "sacks.ask", "", "On", List.of("On", "Off")),
                new Option("What is in them", () -> new PhraseScreen("Sacks", "They come a moment after you join. Or open a sack", Widget.SACKS))),
            new Module(Group.DESCRIPTIONS, "Item notes", "Your own text in a description", () -> new PhraseScreen("Item notes", "An item and your text, such as null ovoid > keep ten", Widget.ITEM_NOTES)),
            new Module(Group.DESCRIPTIONS, "Also stored in", "Where you have more of an item", "stored_in", true),
            new Module(Group.DESCRIPTIONS, "Drop sources", "Tells who drops an item", "drop_sources", true),
            new Module(Group.AUCTIONS, "Undercut items", "Red in your auctions when others ask less", "undercut_slots", true),
            new Module(Group.AUCTIONS, "Auction total", "What your auctions make", "auction_total", true),
            new Module(Group.DRAGON, "Eye guard", "A second click leaves a placed eye in", "eye_guard", true),
            new Module(Group.AUCTIONS, "Recent searches", "Your last ones on the auction sign", "recent_searches", true),
            new Module(Group.AUCTIONS, "Sell price", "Types an auction price on the sign", "sell_price", true,
                new Option("Less than the lowest", "sell_price.less", "", "1", new Range(1, 10_000_000, 0))),
            new Module(Group.BAZAAR, "Outbid alert", "When someone beats your order", "bazaar.alert", true,
                new Option("Asks every", "bazaar.every", " s", "30", new Range(30, 600, 5)),
                sound("bazaar", "Bell")),
            new Module(Group.BAZAAR, "Cancel when outbid", "Opens your orders and cancels it", "bazaar.cancel", false),
            new Module(Group.BAZAAR, "Open a new order", "When outbid, you type it in yourself", "bazaar.renew", false),
            new Module(Group.BAZAAR, "Filled alert", "When an order is complete", "bazaar.filled", true,
                sound("bazaar.filled", "Orb")),
            new Module(Group.BAZAAR, "Best price", "Types it on the sign of an order", "bazaar.sign", true),
            new Module(Group.PRICES, "Stack price", "When buyers want less than a stack", "stack_price", true),
            new Module(Group.PRICES, "Ironman prices", "Items are worth what shops pay", "ironman", false),
            new Module(Group.OFFERS, "Price alerts", "Tells you when a price is reached", () -> new PhraseScreen("Price alerts", "Such as null ovoid < 300k to buy, or null ovoid > 2m to sell", Widget.MARKET.wishes),
                sound("price_watch", "Bell")),
            new Module(Group.PRICES, "Shop price", "Green when a shop pays more", "shop_price", true),
            new Module(Group.OFFERS, "Flips", "What pays between order and offer", () -> new PhraseScreen("Flips, " + Market.fees(), "Nothing yet, it comes a moment after you join DragSim", Widget.MARKET.flips),
                new Option("Market fee", "market_fee", "%", "0", new Range(0, 20, 0.05))),
            new Module(Group.AUCTIONS, "Auction alerts", "Undercut, sold, bid on or not sold", "auction_alerts", true,
                sound("auction_alerts", "Bell"),
                new Option("Your auctions", () -> new PhraseScreen("Your auctions", "None that DragSim's market knows", Widget.AUCTIONS.yours))),
            new Module(Group.OFFERS, "Price movers", "What rose or fell since the last day", () -> new PhraseScreen("Price movers", "Nothing yet. Eclipse has to see the prices of two days first", new Finds(Widget.PRICES::movers, "Open"))),
            new Module(Group.OFFERS, "Deal alert", "When something you can sell on is listed", "deal_alert", false,
                new Option("Earns at least", "deal_alert.least", "", "10000000", new Range(1000, 1_000_000_000, 0)),
                sound("deal_alert", "Pling")),
            new Module(Group.OFFERS, "Auction deals", "What earns coins when you sell it on", () -> new PhraseScreen("Auction deals", "Nothing sells for more than it is listed for right now", Widget.MARKET.deals)),
            new Module(Group.PRICES, "Market key", "Point at an item to look it up", "market_key", true,
                new Option("Key", "market_key.key", "O"),
                new Option("Opens", "market_key.opens", "", "Auction house", List.of("Auction house", "Bazaar", "Price graph", "Item page"))),
            new Module(Group.FORGE, "Quick forge", "Your last picks beside the forge menu", "quick_forge", true,
                new Option("How many", "quick_forge.count", "", "6", new Range(1, 12, 1))),
            new Module(Group.FORGE, "Forge timers", "Sets timers when you open the forge", ForgeTimers.KEY, true,
                new Option("Box on the screen", Widget.FORGE.key, "", "Off", List.of("Off", "On")),
                new Option("Size", Widget.FORGE.key + ".size", "%", "100", Widget.SIZES),
                TileLook.colour(Widget.FORGE.key),
                TileLook.options(Widget.FORGE.key).getFirst(), TileLook.options(Widget.FORGE.key).getLast()),
            new Module(Group.EVENTS, "Chat timers", "Dragon Egg and Goop Bait", "chat_timers", true),
            new Module(Group.WEAPONS, "Hotbar cooldowns", "Shows on the item when it is ready", "hotbar_cooldowns", false),
            new Module(Group.WEAPONS, "Auto clicker", "Clicks while you hold the button", "auto_clicker", false,
                new Option("Clicks per second", "auto_clicker.cps", "", "8", new Range(1, AutoClicker.MOST, 1)),
                new Option("Button", "auto_clicker.button", "", "Left", List.of("Left", "Right", "Both"))),
            new Module(Group.GEAR, "Pet keys", "One key press picks one pet", () -> new KeyScreen("Pet keys", "A pet, such as golden dragon", petKeys, " > ")),
            new Module(Group.GEAR, "Wardrobe keys", "One key press puts on one armor set", () -> new KeyScreen("Wardrobe keys", "The number of a set, or an item in it", wardrobeKeys, " > "),
                new Option("1 to 9 in the wardrobe", WardrobeKeys.NUMBERS, "", WardrobeKeys.numbers(), List.of("On", "Off"))),
            new Module(Group.AFK, "Auto AFK", "Joins again, goes to /hub, opens /afk", AutoAfk.KEY, true),
            new Module(Group.ARCADE, "AFK games", "Fourteen games beside the /afk menu", Arcade.KEY, true,
                new Option("Side", Arcade.SIDE, "", "Left", List.of("Left", "Right"))),
            new Module(Group.ARCADE, "Leaderboards", "Who is best at each game of the arcade", () -> Widget.ARCADE.leaderboards()),
            new Module(Group.INVENTORY, "Inventory buttons", "Your commands around the inventory", () -> new PhraseScreen("Inventory buttons", "Type a name and a command, such as Hub > /warp hub", inventoryButtons)),
            new Module(Group.PARTY, "Accept key", "Say yes to a party invite or trade", Invites.KEY, false,
                new Option("Key", Invites.KEY + ".key", "Y")),
            new Module(Group.KEYS, "Command keys", "One key press sends one command", () -> new KeyScreen("Command keys", "/warp hub or /eclipse toggle zoom", commandKeys, " ")),
            new Module(Group.KEYS, "Custom executables", "Mobs, chat, items: they send a command or warn you", () -> new ExecutableScreen(true, Widget.EXECUTABLES.saved, profiles.phrases()),
                new Option("Each at most every", Executables.WAIT, " s", "3", new Range(1, 600, 1)), sound("executables", "Bell")),
            new Module(Group.STORAGE, "Storage search", "Find items in your storages", () -> new StorageScreen(storage, highlight),
                new Option("More storage titles", () -> new PhraseScreen("More storage titles", "Words in the title of other storage pages", storage.titles))),
            new Module(Group.STORAGE, "Storage overview", "All your storages side by side", () -> new StorageOverview(storage, highlight)),
            new Module(Group.INVENTORY, "Keep cursor", "It stays where it was in the next menu", KeepCursor.KEY, true),
            new Module(Group.MENU_LOOK, "Glass inventory", "See through your inventory and menus", GlassInventory.KEY, false,
                new Option("Darkness", GlassInventory.KEY + ".darkness", "%", "55", new Range(0, 90, 5)),
                new Option("Outline", GlassInventory.KEY + ".outline", "", "Amber", Stream.concat(Stream.of(GlassInventory.NONE), Shade.NAMES.stream()).toList()),
                new Option("Show slots", GlassInventory.KEY + ".slots", "", "On", List.of("On", "Off"))),
            new Module(Group.GEAR, "Missing accessories", "The cheapest first, to craft or to buy", () -> new PhraseScreen("Missing accessories", "Loading. Stays empty when DragSim's site does not answer or hides your items", new Finds(new Accessories()::lines, "Open"))),
            new Module(Group.COINS, "Trade total", "What each of you gives in a trade", "trade_total", true),
            new Module(Group.STORAGE, "Storage total", "What an open storage is worth", "storage_total", true),
            new Module(Group.STORAGE, "Storage view", "All of /pv and /ec side by side", StorageView.KEY, true,
                new Option("Pages in a row", StorageView.KEY + ".columns", "", "5", new Range(1, 9, 1))),
            new Module(Group.GEAR, "Wardrobe view", "All your armor sets on figures of you", WardrobeView.KEY, true),
            new Module(Group.STORAGE, "Storage preview", "Point at a page in the Storage menu", "storage_preview", true),
            tile(Group.STORAGE, Widget.SACK_PREVIEW, "Point at a sack to see what is in it",
                new Option("Items shown", SackPreview.SHOWN, "", SackPreview.CHOICES.getFirst(), SackPreview.CHOICES)),
            new Module(Group.INVENTORY, "Slot search", "Ctrl+F in a chest or menu", "slot_search", true),
            new Module(Group.DESCRIPTIONS, "Compare", "Hold Shift to compare with what you use", "compare", true),
            new Module(Group.EVENTS, "Fishing alert", "Banner and sound for a bite", "fishing_alert", true,
                sound("fishing_alert", "Pling")),
            new Module(Group.DESCRIPTIONS, "Tooltip scroll", "Mouse wheel, with Shift to the side", "tooltip_scroll", true),
            new Module(Group.KEYS, "Sign Enter", "Enter finishes a sign", "sign_enter", false),
            new Module(Group.SKY, "Fullbright", "See in the dark", "fullbright", false),
            new Module(Group.CAMERA, "Zoom", "Hold a key to look closer", "zoom", false,
                new Option("Key", "zoom.key", "C"),
                new Option("Times", "zoom.times", "x", "4", new Range(1, 20, 0.5))),
            new Module(Group.CAMERA, "Freelook", "Hold a key to look around", "freelook", false,
                new Option("Key", "freelook.key", "Left Alt")),
            new Module(Group.CAMERA, "Camera", "Third person and hit shake", "camera", false,
                new Option("Distance", "camera.distance", " blocks", "4", new Range(1, 50, 0.5)),
                new Option("Skip the front view", "camera.no_front", "", "Off", List.of("Off", "On")),
                new Option("Through walls", "camera.walls", "", "Off", List.of("Off", "On")),
                new Option("Shake when hit", "camera.shake", "", "On", List.of("On", "Off")),
                new Option("Crosshair in third person", "camera.crosshair", "", "Off", List.of("Off", "On"))),
            new Module(Group.VIEWMODEL, "Viewmodel", "Move, turn and resize your item", "viewmodel", false,
                new Option("Move only the item you hold", null, "", "Move", List.of(), null, this::moveHeld),
                new Option("Left to right", "viewmodel.x", " cm", "0", View.MOVES),
                new Option("Down to up", "viewmodel.y", " cm", "0", View.MOVES),
                new Option("Near to far", "viewmodel.z", " cm", "0", View.MOVES),
                new Option("Tilt", "viewmodel.tilt", "°", "0", View.TURNS),
                new Option("Turn", "viewmodel.turn", "°", "0", View.TURNS),
                new Option("Roll", "viewmodel.roll", "°", "0", View.TURNS),
                new Option("Size", "viewmodel.size", "%", "100", new Range(10, 300, 5)),
                new Option("What moves", View.WHAT_MOVES, "", "Auto", List.of("Auto", "Item", "Arms and item"))),
            new Module(Group.VIEWMODEL, "Animation", "How fast and where everything swings", Swings.ALL, false, swing(Swings.ALL,
                new Option("The item you hold", null, "", "Add", List.of(), null, this::addHeld),
                new Option("Items by name", () -> new PhraseScreen("Items with their own animation", "Part of a name, such as hyperion. Each gets a card under Viewmodel", swings.items)))),
            new Module(Group.VIEWMODEL, "Own hands", "Arms that hold, punch and sway, without Punchy", Hands.KEY, false,
                new Option("Arms with items", Hands.KEY + ".arms", "", "On", List.of("On", "Off")),
                new Option("Both hands on big weapons", Hands.KEY + ".both", "", "On", List.of("On", "Off")),
                new Option("Punch with both fists", Hands.KEY + ".fists", "", "On", List.of("On", "Off")),
                new Option("How much they move", Hands.KEY + ".motion", "%", "100", Hands.MOTION)),
            new Module(Group.VIEWMODEL, "Inspect", "A key to look at what you hold", Inspect.KEY, true,
                new Option("Key", Inspect.KEY + ".key", "V"),
                new Option("Speed", Inspect.KEY + ".speed", "%", "100", Inspect.SPEEDS)),
            new Module(Group.VIEWMODEL, "Idle moves", "Your weapon moves while nothing happens", Inspect.IDLE, true,
                new Option("About every", Inspect.IDLE + ".pause", " s", "12", Inspect.PAUSES),
                new Option("Breathing", Inspect.IDLE + ".breath", "", "On", List.of("On", "Off")),
                new Option("For", Inspect.IDLE + ".for", "", "Weapons", List.of("Weapons", "Everything"))),
            new Module(Group.VIEWMODEL, "Weapon speed", "How fast all or each one moves", Weapons.SPEED, true, speeds()),
            new Module(Group.VIEWMODEL, "No re-equip", "Items change at once when you swap", "no_reequip", false),
            new Module(Group.SKY, "No fog", "Clear view to the horizon", "no_fog", false,
                new Option("In water and lava", "no_fog.fluids", "", "Off", List.of("Off", "On"))),
            new Module(Group.AIM, "Crosshair", "Your own shape, size and colour", "crosshair", false,
                new Option("Colour", "crosshair.colour", "", "White", Shade.AND_WHITE),
                new Option("On mobs", "crosshair.mobs", "", "Red", List.of("Red", "Same")),
                new Option("Length", "crosshair.length", " px", "8", new Range(0, 60, 1)),
                new Option("Gap", "crosshair.gap", " px", "4", new Range(0, 40, 1)),
                new Option("Thickness", "crosshair.thick", " px", "2", new Range(1, 20, 1)),
                new Option("Dot", "crosshair.dot", " px", "2", new Range(0, 20, 1)),
                new Option("Black edge", "crosshair.edge", "", "On", List.of("On", "Off"))),
            new Module(Group.AIM, "Hit marker", "Lines at the crosshair when you hit a mob", HitMarker.KEY, false,
                new Option("Colour", HitMarker.KEY + ".colour", "", "White", Shade.AND_WHITE),
                new Option("Size", HitMarker.KEY + ".size", " px", "10", new Range(4, 40, 1)),
                sound(HitMarker.KEY, "Off")),
            new Module(Group.AIM, "Block outline", "Around the block you point at", "block_outline", false,
                new Option("Colour", "block_outline.colour", "", "Amber", Shade.NAMES),
                new Option("Width", "block_outline.width", " px", "3", new Range(1, 12, 0.5)),
                new Option("Filled", "block_outline.fill", "%", "15", new Range(0, 100, 5))),
            new Module(Group.SKY, "Clear weather", "No rain, snow or thunder", "no_weather", false),
            new Module(Group.SKY, "Time of day", "The sky stays at your hour", "sky_time", false,
                new Option("Hour", "sky_time.hour", " h", "12", new Range(0, 23.5, 0.5))),
            new Module(Group.HIDE, "Hide explosions", "No explosion clouds", "no_explosions", false),
            new Module(Group.CROWD, "Hide armor", "Shows players without armor", "hide_armor", false,
                new Option("For", "hide_armor.who", "", "You", List.of("You", "Everyone"))),
            new Module(Group.PARTY, "Party outline", "Finds your party and friends in a crowd", PartyOutline.KEY, false,
                new Option("Party colour", PartyOutline.KEY + ".colour", "", "Blue", Shade.NAMES),
                new Option("Friends", PartyOutline.KEY + ".friends", "", "Off", List.of("Off", "Amber", "Red", "Pink", "Blue", "Green"))),
            new Module(Group.CROWD, "Hide close players", "When they stand in your view", "hide_players", false,
                new Option("Closer than", "hide_players.range", " blocks", "2", new Range(0.5, 50, 0.5))),
            new Module(Group.CROWD, "Hide players in the Hub", "The whole crowd, for more FPS", HubCrowd.KEY, false,
                new Option("Your party", HubCrowd.KEY + ".party", "", "Shown", List.of("Shown", "Hidden")),
                new Option("Friends", HubCrowd.KEY + ".friends", "", "Shown", List.of("Shown", "Hidden"))),
            new Module(Group.MENU_LOOK, "Hide effects beside the inventory", "No potion effects to the right of it", BareInventory.KEY, false),
            new Module(Group.BARS, "Hide maxed skill XP", "No +XP above the hotbar at max level", MaxedSkills.KEY, false),
            new Module(Group.BARS, "Hide game bars", "Hearts, hunger, armor, XP, effects, boss bars", GameBars.KEY, false, Stream.of(GameBars.values()).map(GameBars::option).toArray(Option[]::new)),
            new Module(Group.BARS, "Hide item name", "No name above the hotbar", "hide_item_name", false),
            new Module(Group.CROWD, "Player size", "Draws players smaller or bigger", "player_size", false,
                new Option("Size", "player_size.size", "%", "75", new Range(10, 300, 5)),
                new Option("For", "player_size.who", "", "You", List.of("You", "Everyone"))),
            new Module(Group.AIM, "Block looks", "Draw a block as another one", () -> new BlockScreen(looks.blocks),
                new Option("As a list", () -> new PhraseScreen("Block looks", "Two blocks, such as stone > glass", looks.blocks))),
            new Module(Group.SOUNDS, "Swapped sounds", "Plays another sound instead of one", () -> new PhraseScreen("Swapped sounds", "Two sounds, such as anvil.place > note_block.bell", SoundSwaps.SWAPS)),
            new Module(Group.SOUNDS, "Muted sounds", "Sounds you never want to hear", () -> new PhraseScreen("Muted sounds", "Sounds you hear show up here", Recent.SOUNDS.list(muted, "Mute", MenuScreen::play)),
                new Option("Muted now", () -> new PhraseScreen("Muted sounds", "Part of a sound name, such as anvil", muted))),
            new Module(Group.HIDE, "Hide particles", "Particles you never want to see", () -> new PhraseScreen("Hide particles", "Particles you see show up here", Recent.PARTICLES.list(hiddenParticles, "Hide", null)),
                new Option("Hidden now", () -> new PhraseScreen("Hide particles", "Part of a particle name, such as snowflake for scythe trails", hiddenParticles))),
            new Module(Group.WINDOW, "Borderless window", "Fills the screen without a frame", "borderless", false),
            new Module(Group.WINDOW, "Pause menu buttons", "Eclipse and Quit game", "pause_buttons", true),
            new Module(Group.AFK, "Quick join", "Your last server on the title screen", "quick_join", true),
            new Module(Group.WINDOW, "Screenshot preview", "Shows it for a moment after F2", "screenshot_preview", true),
            new Module(Group.WINDOW, "Screenshots", "Look through your pictures", () -> new Gallery(minecraft.gameDirectory.toPath()),
                new Option("Copy new ones to the clipboard", "screenshots.copy", "", "On", List.of("On", "Off"))),
            new Module(Group.KEYS, "Auto sprint", "You sprint without holding the key", "auto_sprint", true),
            new Module(Group.AFK, "Auto reconnect", "Joins again after a lost connection", "reconnect", false),
            new Module(Group.SPOTS, "Waypoints", "Save spots and see them in the world", () -> new WaypointScreen(waypoints),
                new Option("Markers", "waypoints.show", "", "Shown", List.of("Shown", "Hidden")),
                new Option("Beams", "waypoints.beams", "", "On", List.of("On", "Off")),
                new Option("Lines", "waypoints.lines", "", "Off", List.of("Off", "On")),
                new Option("From chat", "waypoints.chat", "", "On", List.of("On", "Off"))),
            new Module(Group.SPOTS, "Route", "Spots in order, such as veins to mine", "route", false,
                new Option("Your routes", () -> new PhraseScreen("Routes", "Type a name for a new route, then add spots with the key", routes)),
                new Option("Key to add a spot", "route.key", "N"),
                new Option("Next one within", "route.within", " blocks", "4", new Range(1, 50, 0.5)),
                new Option("Paste a route", () -> told("Paste a route", routes.paste(minecraft))),
                new Option("Copy the route in use", () -> told("Copy the route in use", routes.copy(minecraft)))),
            new Module(Group.HIDE, "Hide pop-ups", "Recipes, advancements and tutorial", "hide_popups", false),
            new Module(Group.PROFILES, "Import from another mod", "Drop totals, lists, keys and waypoints", () -> new ImportScreen(Map.of(Import.HIDDEN, spam, Import.KEYS, commandKeys, Import.SHORT, shortCommands, Import.BUTTONS, inventoryButtons, Import.REPLIES, Widget.OWN_REPLIES, Import.PRICES, Widget.PRICES.own), waypoints),
                new Option("Drops when you join", ImportScreen.AUTO, "", "On", List.of("On", "Off"))),
            new Module(Group.PROFILES, "What's new", "What the last builds brought", () -> new PhraseScreen("What's new", "", new Finds(() -> News.LINES, null)),
                new Option("Banner after an update", News.KEY + ".banner", "", "On", List.of("On", "Off"))),
            new Module(Group.PROFILES, "Profiles", "Save all settings under a name", () -> new PhraseScreen("Profiles", "Type a name to save what is on now. /eclipse and the name uses it", profiles),
                new Option("By armor, items or mining", () -> new ExecutableScreen(false, profiles.rules, profiles.phrases())),
                new Option("Mining ends after", Profiles.STAY, " s", "30", new Range(5, 600, 5)),
                new Option("By area", () -> new PhraseScreen("Profiles by area", "A place and a profile, such as mines > mining", profiles.areas)),
                new Option("Copy your settings", () -> told("Copy your settings", profiles.copy(minecraft))),
                new Option("Paste settings", () -> told("Paste settings", profiles.paste(minecraft)))),
            new Module(Group.DEVELOPER, "Developer mode", "Load new builds while you play", "developer_mode", false),
            new Module(Group.DEVELOPER, "Paste GitHub token", "From your clipboard, for updates", () -> told("Paste GitHub token", pasteToken())),
            new Module(Group.DEVELOPER, "Copy server text", "To report wording Eclipse misses", () -> copy(serverText))).map(this::withReset).toList();
        addItems();
    }

    private void addItems() {
        modules = Stream.concat(Stream.concat(fixed.stream(), ItemMoves.ITEMS.phrases().stream().map(item -> withReset(moved(item)))), swings.items.phrases().stream().map(item -> withReset(new Module(Group.VIEWMODEL, "Animation: " + item, "Only for this item", Swings.key(item), true, swing(Swings.key(item),
            new Option("This item", null, "", "Remove", List.of(), null, () -> {
                swings.items.remove(item);
                addItems();
                return this;
            })))))).toList();
    }

    /** The weapon in your hand comes first. */
    private Option[] speeds() {
        Player player = Minecraft.getInstance().player;
        Weapons.Arm arm = player == null || !Weapons.on() ? null : Weapons.arm(looks.look(player.getMainHandItem()));
        Weapon held = arm == null ? null : arm.weapon();
        return Stream.concat(Stream.of(new Option("All weapons", Weapons.SPEED + ".all", "%", "100", Inspect.SPEEDS)),
            Arrays.stream(Weapon.values()).sorted(Comparator.comparing((Weapon weapon) -> weapon != held).thenComparing(weapon -> weapon.label))
                .map(weapon -> new Option(weapon.label + (weapon == held ? " (in your hand)" : ""), Weapons.speedKey(weapon), "%", "100", Inspect.SPEEDS))).toArray(Option[]::new);
    }

    private static Option[] swing(String key, Option... more) {
        return Stream.concat(Stream.of(
            new Option("Speed", key + ".speed", "%", "100", new Range(10, 300, 5)),
            new Option("Swing left to right", key + ".x", " cm", "0", View.MOVES),
            new Option("Swing down to up", key + ".y", " cm", "0", View.MOVES),
            new Option("Swing near to far", key + ".z", " cm", "0", View.MOVES),
            new Option("Tilt", key + ".tilt", "°", "0", View.TURNS),
            new Option("Turn", key + ".turn", "°", "0", View.TURNS),
            new Option("Roll", key + ".roll", "°", "0", View.TURNS),
            new Option("On top of", key + ".style", "", "Normal", List.of("Normal", "Stab", "Spin", "Push", "None"))), Stream.of(more)).toArray(Option[]::new);
    }

    private Module moved(String item) {
        String key = ItemMoves.key(item);
        return new Module(Group.VIEWMODEL, "Item: " + item, "Moves only it, your hands stay", key, true,
            new Option("Left to right", key + ".x", " cm", "0", View.MOVES),
            new Option("Down to up", key + ".y", " cm", "0", View.MOVES),
            new Option("Near to far", key + ".z", " cm", "0", View.MOVES),
            new Option("Tilt", key + ".tilt", "°", "0", View.TURNS),
            new Option("Turn", key + ".turn", "°", "0", View.TURNS),
            new Option("Roll", key + ".roll", "°", "0", View.TURNS),
            new Option("Size", key + ".size", "%", "100", new Range(10, 300, 5)),
            new Option("This item", null, "", "Remove", List.of(), null, () -> {
                ItemMoves.ITEMS.remove(item);
                addItems();
                return this;
            }));
    }

    private Screen moveHeld() {
        ItemStack stack = minecraft.player == null ? ItemStack.EMPTY : minecraft.player.getMainHandItem();
        String item = stack.isEmpty() ? "" : ItemMoves.add(stack, Weapons.on() ? Weapons.arm(looks.look(stack)) : null);
        if (item.isEmpty()) return told("The item you hold", "Take an item in your hand first.");
        addItems();
        category = Group.VIEWMODEL.category;
        open = Group.VIEWMODEL;
        search = "";
        expanded = modules.stream().filter(module -> ItemMoves.key(item).equals(module.key)).findFirst().orElse(null);
        reveal(expanded, expanded.options.size());
        return this;
    }

    private Screen addHeld() {
        String item = minecraft.player == null ? "" : Text.clean(minecraft.player.getMainHandItem().getHoverName().getString());
        if (item.isEmpty() || minecraft.player.getMainHandItem().isEmpty()) return told("The item you hold", "Take an item in your hand first.");
        swings.items.add(item);
        addItems();
        expanded = modules.stream().filter(module -> Swings.key(item).equals(module.key)).findFirst().orElse(null);
        reveal(expanded, expanded.options.size());
        return this;
    }

    /** Swings your hand while you change how it swings. Without the server, so nobody else sees it and nothing is hit. */
    @Override
    public void tick() {
        if (expanded != null && expanded.key != null && (expanded.key.startsWith(Swings.ALL) || expanded.key.equals(Weapons.SPEED)) && minecraft.player != null && !minecraft.player.swinging) minecraft.player.swing(InteractionHand.MAIN_HAND, false);
    }

    /** One more button under the settings, for modules with a few of them. */
    private Module withReset(Module module) {
        List<String> keys = module.options.stream().map(Option::key).filter(Objects::nonNull).toList();
        // The armor has only what was asked for.
        if (keys.size() < 2 || Widget.ARMOR.key.equals(module.key)) return module;
        Option reset = new Option("Default settings", null, "", "Reset", List.of(), null, () -> {
            // A number box that is still open would save its number again.
            clearFocus();
            Profiles.values().keySet().removeAll(keys);
            Settings.save();
            return this;
        });
        return new Module(module.group, module.name, module.about, module.key, module.fallback, module.screen, Stream.concat(module.options.stream(), Stream.of(reset)).toList());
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
        Stream<String> settings = modules.stream().filter(module -> module.group.category != Category.DEVELOPER).flatMap(module -> Stream.concat(Stream.of(module), module.options.stream()).map(entry -> entry instanceof Module whole ? whole.key : ((Option) entry).key));
        Stream<String> places = Stream.of(Widget.values()).flatMap(widget -> Stream.of(widget.key + ".x", widget.key + ".y", widget.key + ".size"));
        places = Stream.concat(places, Stream.of(Trackers.PLACE + ".x", Trackers.PLACE + ".y"));
        // What decides about the profiles is the same in all of them.
        return Stream.concat(settings, places).filter(key -> key != null && !key.startsWith("profiles.")).collect(Collectors.toSet());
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
    private static void play(String sound) {
        Minecraft.getInstance().getSoundManager().play(SimpleSoundInstance.forUI(SoundEvent.createVariableRangeEvent(Identifier.parse(sound)), 1f));
    }

    private static Option sound(String key, String fallback) {
        return new Option("Sound", key + ".sound", "", fallback, ChatAlerts.SOUNDS);
    }

    private static Option reminder(int minutes) {
        return new Option("Remind " + DarkAuction.before(minutes) + " before", DarkAuction.key(minutes), "", "On", List.of("On", "Off"));
    }

    private static Option chatter(String name, ServerChatter kind) {
        return new Option(name, kind.key, "", "Hidden", List.of("Hidden", "Shown"));
    }

    private Module tracker(Group group, Widget widget, Trackers.Kind kind, String about, Option... more) {
        List<Option> options = new ArrayList<>(List.of(
            new Option("See all trackers with an example", () -> new TrackerPreviewScreen(this)),
            new Option("Loot, costs and reset", () -> new TrackerScreen(kind)),
            new Option("Count from", kind.key() + ".time", "", Trackers.TIMES.getFirst(), Trackers.TIMES),
            new Option("Shown", kind.key() + ".when", "", Trackers.WHEN.getFirst(), Trackers.WHEN),
            new Option("Hide when idle for", kind.key() + ".quiet", " min", "5", new Range(1, 120, 1))));
        options.addAll(TrackerGoal.options(kind));
        options.addAll(TrackerLook.options(kind));
        options.add(new Option("This look for all trackers", null, "", "Copy", List.of(), null, () -> {
            TrackerLook.share(Profiles.values(), kind);
            Settings.save();
            return new TrackerPreviewScreen(this);
        }));
        options.add(new Option("Prices from, for all trackers", Trackers.PRICES, "", Trackers.MARKETS.getFirst(), Trackers.MARKETS));
        options.addAll(List.of(more));
        options.add(new Option("Drops not counted", () -> new PhraseScreen("Drops not counted", "Items you keep. Clicking one in the tracker puts it here too", Widget.LEFT_OUT)));
        return tile(group, widget, about, options.toArray(Option[]::new));
    }

    private static Module tile(Group group, Widget widget, String about, Option... more) {
        List<Option> options = new ArrayList<>(List.of(more));
        options.add(new Option("Own colours, gradients and icon", () -> new HudCustomizer(Minecraft.getInstance().screen, widget)));
        options.add(new Option("Only in some areas", () -> new PhraseScreen(widget.label + " only in", "Part of an area's name, such as Crypts" + (Widget.INFO.area().isEmpty() ? "" : ". You are in " + Widget.INFO.area()), new PhraseList(widget.areas))));
        options.addAll(0, TileLook.options(widget.key));
        options.addFirst(TileLook.colour(widget.key));
        options.addFirst(new Option("Size", widget.key + ".size", "%", "100", Widget.SIZES));
        return new Module(group, widget.label, about, widget.key, widget.defaultOn, options.toArray(Option[]::new));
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
                open = null;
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

    /** Only below the card of its group. */
    private int indent(Module module) {
        return search.isBlank() && category != Category.FAVOURITES && module.group == open ? 8 : 0;
    }

    /** What the search finds anywhere, the favourites, or the groups of the chosen category. */
    private List<Line> lines() {
        if (!search.isBlank()) return lines(modules.stream().filter(module -> module.found(search)).toList(), expanded);
        if (category == Category.FAVOURITES) return lines(modules.stream().filter(module -> favourites.phrases().contains(module.name)).toList(), expanded);
        return lines(modules, category, open, expanded);
    }

    /** A group with nothing beside it needs no card of its own, so its modules show right away. */
    static List<Line> lines(List<Module> modules, Category category, Group open, Module expanded) {
        Map<Group, List<Module>> groups = modules.stream().filter(module -> module.group.category == category).collect(Collectors.groupingBy(Module::group, () -> new EnumMap<>(Group.class), Collectors.toList()));
        List<Line> lines = new ArrayList<>();
        groups.forEach((group, members) -> {
            boolean alone = groups.size() == 1 || members.size() == 1;
            if (!alone) lines.add(group);
            if (alone || group == open) lines.addAll(lines(members, expanded));
        });
        return lines;
    }

    private static List<Line> lines(List<Module> modules, Module expanded) {
        return modules.stream().flatMap(module -> Stream.concat(Stream.of(module), module == expanded ? module.options.stream() : Stream.empty())).map(Line.class::cast).toList();
    }

    /** Scrolls so that as much as possible of what just opened under this line can be seen. */
    private void reveal(Line head, int under) {
        int at = lines().indexOf(head);
        first = Math.max(Math.min(first, at), Math.min(at, at + under - rows + 1));
    }

    private AbstractWidget widget(Line line, int y) {
        return switch (line) {
            case Group group -> new GroupCard(group, y);
            case Module module -> new Card(module, y);
            case Option option -> option.range == null ? new Choice(option, y) : new Slider(option, y);
        };
    }

    /** Replaces only the cards, so the search box keeps its cursor while you type. */
    private void list() {
        shown.forEach(this::removeWidget);
        shown.clear();
        waiting = null;
        lines = lines();
        rows = Math.max(1, (bottom - top - HEADER - 4) / ROW);
        first = Math.clamp(first, 0, Math.max(0, lines.size() - rows));
        for (int i = first; i < Math.min(lines.size(), first + rows); i++) {
            int y = top + HEADER + (i - first) * ROW;
            AbstractWidget line = addRenderableWidget(widget(lines.get(i), y));
            shown.add(line);
            if (line instanceof Card card && !card.module.options.isEmpty()) shown.add(addRenderableWidget(new Expand(card.module, y)));
            if (line instanceof Slider slider) shown.add(addRenderableWidget(slider.box));
        }
    }

    /** While you change how your hand looks, you have to see it. */
    private boolean showsHand() {
        return minecraft.level != null && expanded != null && expanded.group == Group.VIEWMODEL;
    }

    @Override
    protected void extractBlurredBackground(GuiGraphicsExtractor g) {
        if (!showsHand()) super.extractBlurredBackground(g);
    }

    @Override
    protected void extractMenuBackground(GuiGraphicsExtractor g) {
        if (!showsHand()) super.extractMenuBackground(g);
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
        if (expanded != null) Stream.of(Widget.values()).filter(tile -> tile.key.equals(expanded.key)).forEach(tile -> LiveMod.guard("Preview", () -> preview(g, tile)));
        int space = width - right - 12;
        if (expanded != null && "rarity".equals(expanded.key) && space >= 40) LiveMod.guard("Preview", () -> Rarity.sample(g, minecraft, right + 8, top + 2, space / 20));
    }

    /** The tile whose settings are open, beside the menu. */
    // shortcut: a window with no room there has none, and the page with all trackers still shows those
    private void preview(GuiGraphicsExtractor g, Widget tile) {
        int space = width - right - 12;
        if (space < 60) return;
        g.fill(right + 2, top, width - 2, top + 14, scheme.panel);
        write(g, font.plainSubstrByWidth(Widget.PROFITS.contains(tile) ? "Example" : "How it looks", space), right + 6, top + 3, accent);
        tile.preview(minecraft, () -> tile.draw(g, minecraft, right + 6, top + 20, Math.min(1, Math.min(space / (float) tile.width, (height - top - 24) / (float) tile.height))));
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
            float glow = Plate.glow(this);
            if (chosen) Plate.draw(g, getX(), getY(), getRight(), getBottom(), scheme, scheme.card, glow, true);
            else g.fill(getX(), getY(), getRight(), getBottom(), Math.round((scheme.over >>> 24) * glow) << 24 | scheme.over & 0xFFFFFF);
            int size = Math.min(12, getHeight() - 2);
            g.pose().pushMatrix();
            g.pose().translate(getX() + 4, getY() + (getHeight() - size) / 2f).scale(size / 16f);
            g.item(new ItemStack(opens == null ? Items.PAINTING : opens.icon), 0, 0);
            g.pose().popMatrix();
            write(g, getMessage().getString(), getX() + 19, getY() + (getHeight() - 8) / 2, chosen ? accent : scheme.text);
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
            Plate.under(g, this, scheme, scheme.card, false);
            g.fill(getX() + 4, getY() + 4, getX() + 8, getBottom() - 4, accent);
            g.fill(getX() + 8, getY() + 4, getRight() - 4, getBottom() - 4, scheme.faint);
        }

        @Override
        protected void updateWidgetNarration(NarrationElementOutput output) {
            defaultButtonNarrationText(output);
        }
    }

    /** Stands for all modules of a group, and shows or hides them. */
    private final class GroupCard extends AbstractButton {
        private final Group group;
        private final List<Module> members;

        GroupCard(Group group, int y) {
            super(left + SIDEBAR + 8, y, right - left - SIDEBAR - 16, ROW - 2, Component.literal(group.label));
            this.group = group;
            members = modules.stream().filter(module -> module.group == group).toList();
            if (font.width(group.about) > space()) setTooltip(Tooltip.create(Component.literal(group.about)));
        }

        private int space() {
            return getWidth() - 36 - font.width(count());
        }

        /** Asked in every frame, because the switches below change it. */
        private String count() {
            List<Module> switches = members.stream().filter(module -> module.key != null).toList();
            return switches.isEmpty() ? "" : switches.stream().filter(Module::on).count() + "/" + switches.size() + " on";
        }

        @Override
        public void onPress(InputWithModifiers input) {
            open = open == group ? null : group;
            expanded = null;
            if (open != null) reveal(group, members.size());
            list();
        }

        @Override
        protected void extractContents(GuiGraphicsExtractor g, int mouseX, int mouseY, float delta) {
            Plate.under(g, this, scheme, scheme.card, group == open);
            write(g, group.label, getX() + 8, getY() + 3, scheme.text);
            write(g, font.plainSubstrByWidth(group.about, space()), getX() + 8, getY() + 13, scheme.faint);
            write(g, count(), getRight() - 20 - font.width(count()), getY() + 8, scheme.faint);
            write(g, group == open ? "-" : "+", getRight() - 12, getY() + 8, accent);
        }

        @Override
        protected void updateWidgetNarration(NarrationElementOutput output) {
            defaultButtonNarrationText(output);
        }
    }

    private final class Card extends AbstractButton {
        private final Module module;

        Card(Module module, int y) {
            super(left + SIDEBAR + 8 + indent(module), y, right - left - SIDEBAR - 16 - indent(module) - (module.options.isEmpty() ? 0 : 20), ROW - 2, label(module));
            this.module = module;
            // Only when it is cut off.
            if (font.width(about()) > getWidth() - 50) setTooltip(Tooltip.create(Component.literal(about())));
        }

        private String about() {
            return search.isBlank() ? module.about : module.group.category.label + ", " + module.group.label + ": " + module.about;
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
            Plate.under(g, this, scheme, scheme.card, false);
            write(g, module.name, getX() + 8, getY() + 3, scheme.text);
            if (favourites.phrases().contains(module.name)) write(g, "★", getX() + 12 + font.width(module.name), getY() + 3, accent);
            write(g, font.plainSubstrByWidth(about(), getWidth() - 50), getX() + 8, getY() + 13, scheme.faint);
            if (module.screen != null) {
                write(g, "Open", getRight() - 8 - font.width("Open"), getY() + 8, accent);
                return;
            }
            Plate.toggle(g, getRight() - 30, getY() + 7, scheme, module.key, module.on());
        }

        @Override
        protected void updateWidgetNarration(NarrationElementOutput output) {
            defaultButtonNarrationText(output);
        }
    }

    /** Shows or hides the settings under a card. */
    private final class Expand extends AbstractButton {
        private final Module module;

        Expand(Module module, int y) {
            super(right - 26, y, 18, ROW - 2, Component.literal(module.name + " settings"));
            this.module = module;
        }

        @Override
        public void onPress(InputWithModifiers input) {
            expanded = expanded == module ? null : module;
            if (expanded != null) reveal(module, module.options.size());
            list();
        }

        @Override
        protected void extractContents(GuiGraphicsExtractor g, int mouseX, int mouseY, float delta) {
            Plate.under(g, this, scheme, scheme.card, false);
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
            Plate.under(g, this, scheme, scheme.inner, waiting == this);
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
            double step = option.range.step() > 0 ? option.range.step() : Math.max(Math.min(1, option.range.least()), number / 10);
            box.setValue(Range.text(option.range.fit(number + (event.isLeft() ? -step : step))));
            return true;
        }

        @Override
        public void extractWidgetRenderState(GuiGraphicsExtractor g, int mouseX, int mouseY, float delta) {
            Plate.draw(g, left + SIDEBAR + 20, row, right - 8, row + ROW - 2, scheme, scheme.inner, Plate.glow(this), false);
            write(g, option.name, getX() + 4, row + 3, scheme.faint);
            write(g, option.unit, right - 12 - font.width(option.unit), row + 8, scheme.faint);
            int from = getX() + 4;
            int to = getRight() - 4;
            int at = from + (int) Math.round((to - from) * value);
            int middle = getY() + 6;
            g.fill(from, middle - 1, to, middle + 1, scheme.track);
            g.fill(from, middle - 1, at, middle + 1, accent);
            g.fill(at - 2, middle - 4, at + 2, middle + 4, Plate.isHot(this) ? scheme.text : accent);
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
                if (option.range.fit(number) != number) return;
                Eclipse.CONFIG.set(option.key, Range.text(number));
                slider.follow(number);
            });
        }

        @Override
        public void setFocused(boolean focused) {
            if (!focused && isFocused()) {
                double number = Range.read(getValue());
                setValue(Range.text(Double.isNaN(number) ? option.number() : option.range.fit(number)));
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
