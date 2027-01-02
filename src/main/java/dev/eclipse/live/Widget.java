package dev.eclipse.live;

import dev.eclipse.Eclipse;
import java.lang.management.ManagementFactory;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.EnumMap;
import java.util.EnumSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.function.Function;
import java.util.function.ToDoubleFunction;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Collectors;
import java.util.stream.IntStream;
import java.util.stream.Stream;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.multiplayer.chat.GuiMessage;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.protocol.ping.ServerboundPingRequestPacket;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.util.Mth;
import net.minecraft.util.Util;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

/** One HUD tile. Text is refreshed per tick, so a frame only draws. */
enum Widget {
    FPS("FPS", 0.2f, mc -> String.valueOf(mc.getFps())),
    PING("Ping", 0.27f, Widget::ping),
    POSITION("Position", 0.34f, Widget::position),
    TIME("Time", 0.41f, Widget::time),
    SLAYER("Slayer", 0.48f, Widget::slayer),
    BOSS("Boss", 0.55f, Widget::boss),
    PROFIT("Profit", 0.62f, false, Widget::profit),
    SESSION("Session", 0.13f, false, Widget::session),
    TIMERS("Timers", 0.5f, 0.17f, true, Widget::timers),
    DARK_AUCTION("Dark Auction", 0.5f, 0.1f, false, mc -> DarkAuction.text(System.currentTimeMillis())),
    PET("Pet", 1, 0.24f, false, mc -> Widget.pet()),
    ARMOR("Active armor", 1, 0.31f, false, Widget::armor),
    MAGIC_FIND("Magic Find", 1, 0.38f, false, Widget::magicFind),
    FORGE("Forge", 0.76f, false, mc -> ForgeTimers.text()),
    CPS("CPS", 1, 0.9f, false, Widget::cps),
    TPS("TPS", 1, 0.83f, false, mc -> Widget.speedText()),
    SKILL("Skill", 1, 0.76f, false, Widget::skill),
    DRAGON("Dragon", 0.69f, false, mc -> Widget.dragon()),
    DRILL("Drill", 1, 0.69f, false, Widget::drill),
    SECOND_CHAT("Second chat", 1, 0.62f, false, mc -> Widget.secondChat(mc)),
    THIRD_CHAT("Third chat", 1, 0.5f, false, mc -> Widget.thirdChat(mc)),
    PARTY("Party", 0.25f, 0.24f, false, mc -> Widget.party(mc)),
    MUSIC("Music", 1, 0.3f, false, Widget::music),
    GOALS("Goals", 0.32f, 0.4f, true, mc -> Widget.goals()),
    DPS("DPS", 0.5f, 0.72f, false, mc -> Widget.dps()),
    CHECKLIST("Today", 0.32f, 0.66f, true, mc -> Widget.checklist()),
    NOTES("Notes", 1, 0.17f, true, mc -> Widget.notes()),
    EFFECTS("Effects", 1, 0.45f, false, EffectTile::text),
    TAB_LINES("Tab lines", 1, 0.3f, true, mc -> Widget.tabLines()),
    SIDEBAR("Sidebar", 1, 0.5f, false, Sidebar::update),
    KILLS_PER_HOUR("Kills", 0.5f, 0.8f, false, Widget::kills),
    RIFT("Rift", 0.5f, 0.36f, true, mc -> Widget.rift()),
    DISTURBED("Disturbed", 0.5f, 0.43f, true, mc -> Widget.disturbed()),
    BAIT("Goop Bait timer", 0.5f, 0.5f, false, mc -> Widget.bait()),
    BOSS_HEALTH("Boss health", 0.5f, 0.58f, true, mc -> HealthBars.text()),
    TARGET("Target", 0.5f, 0.18f, false, Target::update),
    ZEALOTS("Zealots", 1, 0.07f, true, Widget::zealots),
    PROTECTOR("Protector", 0.9f, false, mc -> Widget.protector()),
    INVENTORY("Inventory", 1, 0.75f, false, Widget::inventory),
    ORDERS("Orders", 1, 0.95f, false, mc -> Widget.orders()),
    REVENANT_PROFIT("Revenant tracker", 0.3f, 0.12f, true, mc -> Widget.tracker(Trackers.Kind.REVENANT)),
    VOIDGLOOM_PROFIT("Voidgloom tracker", 0.3f, 0.12f, true, mc -> Widget.tracker(Trackers.Kind.VOIDGLOOM)),
    VOIDBOUND_PROFIT("Voidbound tracker", 0.3f, 0.12f, true, mc -> Widget.tracker(Trackers.Kind.VOIDBOUND)),
    SVEN_PROFIT("Sven tracker", 0.3f, 0.12f, true, mc -> Widget.tracker(Trackers.Kind.SVEN)),
    CACHES_PROFIT("Crypt Cache tracker", 0.3f, 0.12f, true, mc -> Widget.tracker(Trackers.Kind.CACHES)),
    ORION_PROFIT("Orion tracker", 0.3f, 0.12f, true, mc -> Widget.tracker(Trackers.Kind.ORION)),
    ZEALOTS_PROFIT("Zealot tracker", 0.3f, 0.12f, true, mc -> Widget.tracker(Trackers.Kind.ZEALOTS)),
    DRAGONS_PROFIT("Dragon tracker", 0.3f, 0.12f, true, mc -> Widget.tracker(Trackers.Kind.DRAGONS)),
    WARDENS_PROFIT("Warden tracker", 0.3f, 0.12f, true, mc -> Widget.tracker(Trackers.Kind.WARDENS)),
    DISTURBED_PROFIT("Disturbed tracker", 0.3f, 0.12f, true, mc -> Widget.tracker(Trackers.Kind.DISTURBED)),
    MINING_PROFIT("Mining tracker", 0.3f, 0.12f, true, mc -> Widget.tracker(Trackers.Kind.MINING)),
    KEYS("Keys", 1, 0.6f, false, mc -> "shown"),
    HEALTH("Health", 0, 0.93f, false, mc -> Widget.vitals(mc, true)),
    MANA("Mana", 1, 0.93f, false, mc -> Widget.vitals(mc, false)),
    RNG("RNG meter", 0.5f, 0.26f, false, mc -> Widget.meter()),
    COOLDOWN("Cooldowns", 0.5f, 0.1f, false, mc -> Widget.cooldowns()),
    // Of the games in the arcade, called like them.
    MINER("Block Miner", 0.2f, 0.2f),
    DUNGEON("Dungeon Run", 0.2f, 0.33f),
    ROCK("Rock Simulator", 0.2f, 0.07f),
    PHANTOM("Flappy Phantom", 0.2f, 0.46f),
    SNAKE("Snake", 0.2f, 0.59f),
    MERGE("2048", 0.2f, 0.72f),
    BLOCKS("Falling Blocks", 0.8f, 0.07f),
    SLOTS("Slots", 0.2f, 0.85f),
    BLACKJACK("Blackjack", 0.8f, 0.2f),
    POKER("Poker", 0.8f, 0.33f),
    ROULETTE("Roulette", 0.8f, 0.46f),
    HIGHER_LOWER("Higher or Lower", 0.8f, 0.59f),
    MINES("Creeper Mines", 0.8f, 0.72f),
    ROCKET("Rocket", 0.8f, 0.85f),
    // Draws itself over the menu with the sack, so for the HUD it is always empty.
    SACK_PREVIEW("Sack preview", 0, 1, true, mc -> "");

    static final ServerInfo INFO = new ServerInfo();
    static ChatChannel CHANNEL = new ChatChannel();
    static PartyList PARTY_LIST = new PartyList();
    static final Music SONG = new Music();
    static final Friends FRIENDS = new Friends();
    static final ServerSpeed SERVER = new ServerSpeed();
    static final Cooldowns COOLDOWNS = new Cooldowns();
    static final MiningAbility MINING_ABILITY = new MiningAbility();
    /** These count nothing while they are off. */
    private static final Set<Widget> ONLY_TEXT = EnumSet.of(PARTY, FORGE, MUSIC, FPS, PING, POSITION, TIME, SESSION, CPS, TPS, DRILL, BAIT, TARGET, NOTES, EFFECTS, TAB_LINES, SIDEBAR, INVENTORY, KEYS, ARMOR, ORDERS, HEALTH, MANA, COOLDOWN);
    /** What each boss and the rest brings you. */
    static final Set<Widget> PROFITS = EnumSet.range(REVENANT_PROFIT, MINING_PROFIT);
    static final Range SIZES = new Range(50, 200, 5);
    private static final Tint AMBER = Tint.read("Amber");
    private static final Tint WHITE = Tint.flat(0xFFFFFF);
    private static final Tint GREY = Tint.flat(0x9A9AAE);
    /** Those that are a picture themselves. */
    private static final Set<Widget> PLAIN = EnumSet.of(INVENTORY, MUSIC, SIDEBAR, KEYS, ARMOR, BOSS_HEALTH, TARGET, SACK_PREVIEW);
    static final String HOTBAR = "hud.inventory.hotbar";
    static final String SELECTED = "hud.inventory.selected";
    static final String HIDE_EMPTY = "hud.inventory.hide_empty";
    private static final int HEIGHT = 15;
    private static final int LINE = 10;
    private static final int CHAT_LINES = 5;
    private static final int CHAT_WIDTH = 180;
    /** Names of the modules that are on, one per line. */
    static String active = "";
    private static final String ACTIVE_PET = "active_pet";
    static final Pattern FIND = Pattern.compile("([\\d,.]+)\\s*[✯✮★⭐]?\\s*Magic Find");
    /** Other messages take the place above the hotbar now and then. */
    private static final long FIND_LASTS = 8000;
    private static String find = "";
    private static long foundAt;
    private static final Vitals LIFE = new Vitals(Vitals.HEALTH);
    private static final Vitals MAGIC = new Vitals(Vitals.MANA);
    private static final int BAR = 110;
    private static final String ALONE = "Click to invite somebody";
    private static final int MARGIN = 4;
    private static final int SLOT = 18;
    private static final EquipmentSlot[] WORN = {EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET};
    private static List<ItemStack> worn = List.of();
    /** Lines of the small names above the pieces when they are side by side. */
    private static List<List<FormattedCharSequence>> names = List.of();
    private static final int NAME_WIDTH = 64;
    /** Half of the usual size, or a bit more where half would not end on whole pixels of the screen and blur. */
    private static float small = 0.5f;
    private static final long PING_EVERY = 2000;
    private static long pinged;
    private static final long STARTED = ManagementFactory.getRuntimeMXBean().getStartTime();
    private static final DateTimeFormatter CLOCK = DateTimeFormatter.ofPattern("HH:mm");
    static final Prices PRICES = new Prices();
    static final Pickups PICKUPS = new Pickups(Widget::pickedUp);
    private static final Clicks LEFT = new Clicks();
    private static final Clicks RIGHT = new Clicks();
    private static final Profit COINS = new Profit();
    private static final SkillXp SKILLS = new SkillXp();
    static final DragonInfo DRAGONS = new DragonInfo();
    static final RiftTime RIFT_TIME = new RiftTime();
    static final Disturbed DISTURBED_FORMS = new Disturbed();
    static final Zealots ZEALOT_KILLS = new Zealots();
    static final Checklist TASKS = new Checklist();
    static final PhraseList NOTED = new PhraseList("notes");
    static final PhraseList TAB_WANTED = new PhraseList("hud.tab_lines.wanted");
    static final PhraseList SIDEBAR_HIDDEN = new PhraseList("hud.sidebar.hidden");
    private static final int MOST_TAB_LINES = 8;
    static final LearnedDrops DROPS = new LearnedDrops();
    static final Kills KILLED = new Kills();
    static final KillCounter KILL_COUNTER = new KillCounter();
    static final Dps FIGHT = new Dps();
    static final Goals GOAL_LIST = new Goals();
    static final Sacks SACKS = new Sacks();
    static final SackOpener SACK_OPENER = new SackOpener();
    static final DropScenes SCENES = new DropScenes();
    static final Recap RECAP = new Recap();
    /** "Alex > good tank". */
    static final Swaps PLAYER_NOTES = new Swaps(new PhraseList("player_notes"), (name, note) -> name.matches("\\w{1,16}"));
    static final PlayerLevels LEVELS = new PlayerLevels();
    static final Recipes RECIPES = new Recipes(PRICES::cost, PRICES::of);
    static final RecipeLearner RECIPE_LEARNER = new RecipeLearner();
    static final RngMeter METER = new RngMeter();
    static final KillTimes KILLS = new KillTimes();
    static final SlayerTimer SLAYER_TIMER = new SlayerTimer();
    static final Catalog CATALOG = new Catalog();
    static final Market MARKET = new Market();
    /** Items whose drops stay out of chat. The profit trackers count them all the same. */
    static final PhraseList HIDDEN_DROPS = new PhraseList("hidden_drops");
    static final Paid PAID = new Paid();
    static final Swaps ITEM_NOTES = new Swaps(new PhraseList("item_notes"), (item, note) -> true);
    /** Your own chat commands, such as "discord > our invite link". They come before those Eclipse knows. */
    static final Swaps OWN_REPLIES = new Swaps(new PhraseList("own_replies"), (command, answer) -> command.matches("!?\\w+"));
    static final Auctions AUCTIONS = new Auctions();
    static final MarketSearch SEARCH = new MarketSearch();
    static final Bazaar BAZAAR = new Bazaar();
    static Arcade ARCADE;
    static final PhraseList MINED = new PhraseList("tracker.mining");
    /** Drops you keep, so they are not in the profit. */
    static final PhraseList LEFT_OUT = new PhraseList("tracker.left_out");
    static final Trackers TRACKERS = new Trackers(Trackers.file(), MINED::phrases);
    static final Timers TIMES = new Timers();
    static final StatusText STATUS = new StatusText();
    static final Executables EXECUTABLES = new Executables(new PhraseList("executables"));
    static final DarkAuction REMINDERS = new DarkAuction();
    static final PhraseList BOSSES = new PhraseList("hud.boss.names");
    private static final BossTimer BOSS_TIMER = new BossTimer(BOSSES, Widget::timed);

    final String label;
    final String key = "hud." + name().toLowerCase(Locale.ROOT);
    /** The setting with the areas it is for. None means everywhere. */
    final String areas = key + ".areas";
    /** Later tiles start switched off, so an update does not fill the screen. */
    final boolean defaultOn;
    /** Whether it belongs to a game of the arcade, which opens with a click on it. */
    final boolean game;
    private final float defaultX;
    private final float defaultY;
    private final Function<Minecraft, String> source;
    private String value = "";
    private float scale = 1;
    private TileLook look = new TileLook(TileLook.BORDERS.getFirst(), TileLook.DARK, Tint.read("Amber"), null, null);
    private int opacity;
    private String icon = HudIcons.NONE;
    private boolean named = true;
    /** The items of the last lines, when they have pictures. */
    private List<String> pictures = List.of();
    private boolean here = true;
    /** Whether what it shows is made up. */
    private boolean example;
    /** For the tiles with bars, how full they are. */
    private List<HealthBars.Bar> bars = List.of();
    /** For tiles with more than one line, which go under the label. */
    private List<String> lines = List.of();
    /** Before scaling. Measured once per tick, not in every frame. */
    private int wide;
    int width = 1;
    int height = HEIGHT;

    Widget(String label, float defaultY, Function<Minecraft, String> source) {
        this(label, 0, defaultY, true, source);
    }

    Widget(String label, float defaultY, boolean defaultOn, Function<Minecraft, String> source) {
        this(label, 0, defaultY, defaultOn, source);
    }

    Widget(String game, float defaultX, float defaultY) {
        this(game, defaultX, defaultY, false, true, mc -> Widget.game(game));
    }

    Widget(String label, float defaultX, float defaultY, boolean defaultOn, Function<Minecraft, String> source) {
        this(label, defaultX, defaultY, defaultOn, false, source);
    }

    Widget(String label, float defaultX, float defaultY, boolean defaultOn, boolean game, Function<Minecraft, String> source) {
        this.label = label;
        this.game = game;
        this.defaultOn = defaultOn;
        this.defaultX = defaultX;
        this.defaultY = defaultY;
        this.source = source;
    }

    boolean shown() {
        // Not a module, but a setting of one.
        if (this == FORGE) return Eclipse.CONFIG.on(ForgeTimers.KEY, true) && Eclipse.CONFIG.get(key, "Off").equals("On");
        return Eclipse.CONFIG.on(key, defaultOn);
    }

    /** What its switch is saved as. */
    String isOn() {
        return this == FORGE ? Eclipse.CONFIG.get(key, "Off") : String.valueOf(shown());
    }

    void toggle() {
        Eclipse.CONFIG.set(key, this == FORGE ? shown() ? "Off" : "On" : !shown());
    }

    /** Some tiles can have nothing to show, or not here; Move HUD still draws them so they can be moved. */
    boolean empty() {
        // Nothing made up stays for a moment when Move HUD closes.
        return value.isEmpty() || !here || example && !HudScreen.hasExamples();
    }

    /** In one of the areas it is for. */
    boolean isHere() {
        return here;
    }

    boolean isMoved() {
        return !Eclipse.CONFIG.get(key + ".x", "").isEmpty();
    }

    void tick(Minecraft mc) {
        boolean off = !shown();
        String before = value;
        if (!off || !game && !ONLY_TEXT.contains(this)) value = source.apply(mc);
        if (off && !HudScreen.has(this)) return;
        String wanted = Eclipse.CONFIG.get(areas, "");
        here = wanted.isEmpty() || new PhraseList(areas, wanted.lines().toList()).in(INFO.area());
        if (PROFITS.contains(this) && (!value.equals(before) || pictures.isEmpty() == TrackerLook.of(kind()).pictures())) pictures(TRACKERS.stats(kind(), kind().isTotal()), Trackers::price);
        bars = bars();
        example = HudScreen.hasExamples() && (off || hasNothing());
        if (this == SACK_PREVIEW) SackPreview.example(example);
        if (example) makeUp(mc);
        style(mc);
    }

    /** Everything about how it looks, from its settings and its text. */
    void style(Minecraft mc) {
        look = TileLook.of(key, normal());
        icon = icon();
        // Never nothing at all.
        named = !hasName() || !Eclipse.CONFIG.get(key + ".name", "").equals("Hidden") || value.isEmpty() && icon.equals(HudIcons.NONE);
        lines = game || this == SECOND_CHAT || this == THIRD_CHAT || this == PARTY || this == FORGE || this == GOALS || this == CHECKLIST || this == NOTES || this == TAB_LINES || this == EFFECTS || this == ORDERS || hasBars() || PROFITS.contains(this) || this == DRAGON && value.contains("\n") ? value.lines().toList() : List.of();
        opacity = TileLook.opacity(key);
        scale = (float) SIZES.fit(Settings.number(key + ".size", 100)) / 100;
        wide = fullWidth(mc);
        width = Math.round(wide * scale);
        height = Math.round(fullHeight() * scale);
    }

    /** The boss of a profit tracker. */
    private Trackers.Kind kind() {
        return Trackers.Kind.valueOf(name().replace("_PROFIT", ""));
    }

    private void pictures(Trackers.Stats stats, ToDoubleFunction<String> price) {
        TrackerLook wanted = TrackerLook.of(kind());
        pictures = value.isEmpty() || !wanted.pictures() ? List.of() : wanted.listed(stats, price).stream().map(Map.Entry::getKey).toList();
    }

    /** As it looks right now, also while it is off. A profit tracker has made-up numbers meanwhile. */
    void preview(Minecraft mc, Runnable use) {
        String real = value;
        List<String> had = pictures;
        List<HealthBars.Bar> full = bars;
        boolean made = example;
        example = PROFITS.contains(this) || hasNothing();
        if (example) makeUp(mc);
        style(mc);
        try {
            use.run();
        } finally {
            value = real;
            pictures = had;
            bars = full;
            example = made;
            style(mc);
        }
    }

    private boolean hasNothing() {
        return value.isEmpty() || value.equals("-") || value.equals(ALONE) || this == MUSIC && !value.equals("shown");
    }

    private List<HealthBars.Bar> bars() {
        return this == TARGET ? Target.bars : this == BOSS_HEALTH ? HealthBars.all() : List.of();
    }

    private void makeUp(Minecraft mc) {
        if (PROFITS.contains(this)) {
            Trackers.Stats stats = TrackerLook.example(kind());
            value = TrackerGoal.text(kind(), stats, TrackerLook::examplePrice) + TrackerLook.of(kind()).text(kind(), stats, kind().isTotal(), TrackerLook::examplePrice, CATALOG::title);
            pictures(stats, TrackerLook::examplePrice);
            return;
        }
        if (hasBars()) {
            bars = this == TARGET ? List.of(HealthBars.of("Zealot", "8.2k/13k", 0, "")) : List.of(HealthBars.of("Voidgloom Seraph", "1.2B/3B", 0, ""), HealthBars.of("Voidling Radical", "38M/60M", 0, ""));
            value = bars.stream().map(HealthBars.Bar::text).collect(Collectors.joining("\n"));
            return;
        }
        value = switch (this) {
            case MUSIC -> SONG.example(mc);
            case SIDEBAR -> Sidebar.example(mc);
            case EFFECTS -> EffectTile.example();
            case ARMOR -> armor(mc, Stream.of(Items.DIAMOND_HELMET, Items.DIAMOND_CHESTPLATE, Items.DIAMOND_LEGGINGS, Items.DIAMOND_BOOTS).map(ItemStack::new).toList());
            case INVENTORY -> "shown";
            default -> TileExample.of(this);
        };
        // These always have something, also while they are off.
        if (value.isEmpty() && ONLY_TEXT.contains(this) || this == DARK_AUCTION) value = source.apply(mc);
    }

    /** What it has until you pick another one. */
    Tint normal() {
        return this == HEALTH || hasBars() ? Tint.read("Red") : this == MANA ? Tint.read("Blue") : AMBER;
    }

    private boolean hasBars() {
        return this == BOSS_HEALTH || this == TARGET;
    }

    boolean hasIcon() {
        return !PLAIN.contains(this);
    }

    boolean hasName() {
        return hasIcon() && this != HEALTH && this != MANA;
    }

    /** The games have one from the start. */
    String icon() {
        String wanted = hasIcon() ? Eclipse.CONFIG.get(key + ".icon", "") : HudIcons.NONE;
        return !wanted.isEmpty() ? wanted : game ? BuiltInRegistries.ITEM.getKey(ARCADE.game(label).icon).getPath() : HudIcons.NONE;
    }

    private boolean pictured() {
        return !icon.equals(HudIcons.NONE);
    }

    /** The icon and the name. */
    private int headWidth(Minecraft mc) {
        return (pictured() ? 13 : 0) + (named ? mc.font.width(label) : 0);
    }

    /** With a name or an icon above the lines. */
    private int headRows() {
        return pictured() || named ? 1 : 0;
    }

    TileLook look() {
        return look;
    }

    /** Before scaling. */
    private int fullHeight() {
        if (this == ARMOR && !worn.isEmpty() && sideways()) return namesHeight() + (armor("texture") ? 20 : 5);
        if (this == ARMOR && !worn.isEmpty()) return worn.size() * armorRow() + (armor("texture") ? 2 : 6);
        if (this == SACK_PREVIEW) return SackPreview.height();
        return this == INVENTORY ? 3 * SLOT + 4 + (hotbar() ? SLOT + 3 : 0) : this == MUSIC ? SONG.high() : this == SIDEBAR ? Sidebar.high() : this == KEYS ? HudKeys.HEIGHT : HEIGHT + (lines.isEmpty() ? 0 : lines.size() - (hasBars() ? 1 : 1 - headRows())) * LINE;
    }

    /** Before scaling. */
    private int fullWidth(Minecraft mc) {
        if (this == INVENTORY) return 9 * SLOT + 6;
        if (this == KEYS) return HudKeys.WIDTH;
        if (this == SACK_PREVIEW) return SackPreview.WIDTH;
        if (this == MUSIC) return SONG.wide();
        if (this == SIDEBAR) return Sidebar.wide(mc);
        if (this == HEALTH || this == MANA) return BAR;
        if (this == ARMOR && !worn.isEmpty()) {
            var pieces = IntStream.range(0, worn.size()).map(piece -> armorWidth(mc, piece));
            return (armor("texture") ? 9 : 11) + (sideways() ? pieces.sum() + (worn.size() - 1) * 4 : pieces.max().getAsInt());
        }
        // In steps, so that it does not shake while its numbers change.
        if (game) return Math.max(9, (Math.max(headWidth(mc), lines.stream().mapToInt(mc.font::width).max().orElse(0)) + 21) / 10) * 10;
        if (hasBars() && !lines.isEmpty()) return Math.max(BAR, (lines.stream().mapToInt(mc.font::width).max().getAsInt() + 21) / 10 * 10);
        if (!lines.isEmpty()) return Math.max(headWidth(mc), lines.stream().mapToInt(mc.font::width).max().getAsInt()) + (this == PARTY || this == EFFECTS && EffectTile.hasIcons() || !pictures.isEmpty() ? 23 : 12);
        return headWidth(mc) + mc.font.width(value) + (headRows() == 0 ? 12 : 16);
    }

    /** Saved as a share of the free space, so tiles stay on screen at any size. */
    int x(int screenWidth) {
        // On the right side of the screen, the right ends are in line anyway.
        if (above() instanceof Widget above && Eclipse.CONFIG.get(key + ".x", "").isEmpty() && Settings.number(Trackers.PLACE + ".x", defaultX) < 0.5f) return Math.max(MARGIN, Math.min(above.x(screenWidth), screenWidth - width - MARGIN));
        return MARGIN + Math.round(Settings.number(key + ".x", this == ARMOR ? Settings.number(PET.key + ".x", PET.defaultX) : PROFITS.contains(this) ? Settings.number(Trackers.PLACE + ".x", defaultX) : defaultX) * (screenWidth - width - 2 * MARGIN));
    }

    int y(int screenHeight) {
        // Right under the pet, wherever that is, until you move it.
        if (this == ARMOR && Eclipse.CONFIG.get(key + ".y", "").isEmpty()) return Math.max(MARGIN, Math.min(PET.y(screenHeight) + PET.height + 2, screenHeight - height - MARGIN));
        if (above() instanceof Widget above) return Math.max(MARGIN, Math.min(above.y(screenHeight) + above.height + 2, screenHeight - height - MARGIN));
        return MARGIN + Math.round(Settings.number(key + ".y", PROFITS.contains(this) ? Settings.number(Trackers.PLACE + ".y", defaultY) : defaultY) * (screenHeight - height - 2 * MARGIN));
    }

    /** The profit tracker this one is right below, because several can show at once. Null for the first, and for one you have moved. */
    private Widget above() {
        return isStacked() ? PROFITS.stream().filter(other -> other.ordinal() < ordinal() && other.isStacked() && other.isSeen()).reduce((first, second) -> second).orElse(null) : null;
    }

    private boolean isStacked() {
        return PROFITS.contains(this) && Eclipse.CONFIG.get(key + ".y", "").isEmpty();
    }

    /** Move HUD has them all. */
    private boolean isSeen() {
        return shown() && !empty() || HudScreen.has(this);
    }

    void moveTo(double x, double y, int screenWidth, int screenHeight) {
        Eclipse.CONFIG.set(key + ".x", (float) Math.clamp((x - MARGIN) / Math.max(1, screenWidth - width - 2 * MARGIN), 0, 1));
        Eclipse.CONFIG.set(key + ".y", (float) Math.clamp((y - MARGIN) / Math.max(1, screenHeight - height - 2 * MARGIN), 0, 1));
    }

    void resize(int steps) {
        Eclipse.CONFIG.set(key + ".size", (int) SIZES.fit(Settings.number(key + ".size", 100) + 5 * steps));
    }

    boolean isAt(double mouseX, double mouseY, int screenWidth, int screenHeight) {
        double dx = mouseX - x(screenWidth);
        double dy = mouseY - y(screenHeight);
        return dx >= 0 && dy >= 0 && dx < width && dy < height;
    }

    void resetPosition() {
        boolean follows = this == ARMOR || this == SACK_PREVIEW || PROFITS.contains(this);
        Eclipse.CONFIG.set(key + ".x", follows ? "" : defaultX);
        Eclipse.CONFIG.set(key + ".y", follows ? "" : defaultY);
    }

    void draw(GuiGraphicsExtractor g, Minecraft mc) {
        draw(g, mc, x(g.guiWidth()), y(g.guiHeight()), 1);
    }

    /** Somewhere else, and that much bigger than it is. */
    void draw(GuiGraphicsExtractor g, Minecraft mc, int left, int top, float bigger) {
        float scale = this.scale * bigger;
        g.pose().pushMatrix();
        g.pose().translate(left, top);
        g.pose().scale(scale);
        int width = wide;
        int height = fullHeight();
        Tint accent = look.accent();
        Tint text = look.text() == null ? WHITE : look.text();
        Tint name = look.name() == null ? GREY : look.name();
        if (!look.behind().equals(TileLook.NONE)) {
            look.background().fill(g, 0, 0, width, height, opacity);
            if (game && look.behind().equals(TileLook.DARK)) g.fillGradient(0, 0, width, height, 0xB0000000 | ARCADE.game(label).tint, 0x30000000 | ARCADE.game(label).tint);
        }
        look.drawBorder(g, width, height);
        if (pictured() && this != HEALTH && this != MANA) HudIcons.draw(g, icon, 5, 2, 11);
        int head = pictured() ? 20 : 7;
        if (this == INVENTORY) {
            drawInventory(g, mc);
        } else if (this == MUSIC) {
            SONG.draw(g, mc, accent, text, look.name());
        } else if (this == SIDEBAR) {
            Sidebar.draw(g, mc, width, text);
        } else if (this == SACK_PREVIEW) {
            SackPreview.drawItems(g, mc, accent, text);
        } else if (this == KEYS) {
            HudKeys.draw(g, mc, accent, text);
        } else if (this == HEALTH || this == MANA) {
            accent.fill(g, 4, 2, 4 + Math.round((width - 6) * (example ? 0.7f : (this == HEALTH ? LIFE : MAGIC).share())), height - 2, 255);
            String shown = value.isEmpty() ? label : value;
            text.text(g, mc.font, shown, width / 2 + 1 - mc.font.width(shown) / 2, 4);
            if (pictured()) HudIcons.draw(g, icon, 5, 2, 11);
        } else if (this == ARMOR && !worn.isEmpty()) {
            drawArmor(g, mc, text);
        } else if (hasBars() && !lines.isEmpty()) {
            for (int i = 0; i < lines.size(); i++) {
                int y = 4 + i * LINE;
                if (i < bars.size()) accent.fill(g, 4, y - 1, 4 + Math.round((width - 6) * bars.get(i).share()), y + 8, 255);
                text.text(g, mc.font, lines.get(i), 7, y);
            }
        } else if (!lines.isEmpty()) {
            if (named) (look.name() == null ? Tint.flat(accent.from()) : name).text(g, mc.font, label, head, 4);
            // Those below the screen cost as much time as the others.
            int seen = Math.min(lines.size(), (int) ((g.guiHeight() - top) / scale) / LINE);
            for (int i = 0; i < seen; i++) {
                int y = 4 + (i + headRows()) * LINE;
                boolean member = this == PARTY && PARTY_LIST.members().contains(lines.get(i).split(" ")[0]);
                if (member) PartyScreen.face(g, lines.get(i).split(" ")[0], 7, y, 8);
                boolean effect = this == EFFECTS && EffectTile.hasIcons();
                if (effect) EffectTile.icon(g, i, 7, y - 1);
                int pictured = i - lines.size() + pictures.size();
                if (pictured >= 0) {
                    g.pose().pushMatrix();
                    g.pose().translate(7, y - 1).scale(9 / 16f);
                    g.item(CATALOG.stack(pictures.get(pictured)), 0, 0);
                    g.pose().popMatrix();
                }
                text.text(g, mc.font, lines.get(i), member || effect || pictured >= 0 ? 18 : 7, y);
            }
        } else {
            if (named) name.text(g, mc.font, label, head, 4);
            text.text(g, mc.font, value, 7 + headWidth(mc) + 4 * headRows(), 4);
        }
        g.pose().popMatrix();
    }

    /** Empty when nothing is worn, or when neither its text nor its texture is wanted. */
    private static String armor(Minecraft mc) {
        return armor(mc, mc.player == null ? List.of() : Stream.of(WORN).map(mc.player::getItemBySlot).filter(piece -> !piece.isEmpty()).toList());
    }

    private static String armor(Minecraft mc, List<ItemStack> pieces) {
        worn = armor("text") || armor("texture") ? pieces : List.of();
        int pixels = mc.getWindow().getGuiScale();
        small = (float) ((pixels + 1) / 2) / pixels;
        names = sideways() ? worn.stream().map(piece -> armor("text") ? mc.font.split(piece.getHoverName(), NAME_WIDTH) : List.<FormattedCharSequence>of()).toList() : List.of();
        return worn.isEmpty() ? "" : "shown";
    }

    private static boolean armor(String part) {
        return Eclipse.CONFIG.get(ARMOR.key + "." + part, "On").equals("On");
    }

    private static int armorRow() {
        return armor("texture") ? SLOT : LINE;
    }

    private static boolean sideways() {
        return Eclipse.CONFIG.get(ARMOR.key + ".direction", "Vertical").equals("Horizontal");
    }

    /** Side by side, a name is as wide as its longest line. */
    private static int armorWidth(Minecraft mc, int piece) {
        if (sideways()) return Math.max(armor("texture") ? 16 : 0, names.get(piece).stream().mapToInt(line -> Mth.ceil(mc.font.width(line) * small)).max().orElse(0));
        return (armor("texture") ? 16 : 0) + (armor("text") ? mc.font.width(worn.get(piece).getHoverName()) + (armor("texture") ? 4 : 0) : 0);
    }

    /** How high the names above the pieces are. */
    private static int namesHeight() {
        return names.stream().mapToInt(List::size).max().orElse(0) * smallLine();
    }

    private static int smallLine() {
        return Mth.ceil(LINE * small);
    }

    private static void drawArmor(GuiGraphicsExtractor g, Minecraft mc, Tint text) {
        boolean texture = armor("texture");
        int x = texture ? 5 : 7;
        int y = texture ? 2 : 4;
        for (int i = 0; i < worn.size(); i++) {
            if (sideways()) {
                int wide = armorWidth(mc, i);
                List<FormattedCharSequence> name = names.get(i);
                // The last line of each name is right above its piece.
                for (int line = 0; line < name.size(); line++) smallText(g, mc, text, name.get(line), x + wide / 2f, 3 + namesHeight() - (name.size() - line) * smallLine());
                if (texture) g.item(worn.get(i), x + (wide - 16) / 2, y + namesHeight());
                x += wide + 4;
                continue;
            }
            if (texture) g.item(worn.get(i), x, y);
            if (armor("text")) text.text(g, mc.font, worn.get(i).getHoverName(), texture ? x + 20 : x, texture ? y + 4 : y);
            y += armorRow();
        }
    }

    private static void smallText(GuiGraphicsExtractor g, Minecraft mc, Tint tint, FormattedCharSequence text, float middle, int y) {
        g.pose().pushMatrix();
        int pixels = mc.getWindow().getGuiScale();
        g.pose().translate((float) Math.round((middle - mc.font.width(text) * small / 2) * pixels) / pixels, y);
        g.pose().scale(small);
        int[] length = {0};
        text.accept((index, style, code) -> ++length[0] > 0);
        tint.text(g, mc.font, text, length[0], 0, 0);
        g.pose().popMatrix();
    }

    private static boolean hotbar() {
        return Eclipse.CONFIG.get(HOTBAR, "Off").equals("On");
    }

    /** The three rows above the hotbar, and the hotbar under them when it is wanted. */
    private static void drawInventory(GuiGraphicsExtractor g, Minecraft mc) {
        if (mc.player == null) return;
        for (int i = 0; i < (hotbar() ? 36 : 27); i++) {
            int slot = (9 + i) % 36;
            var stack = mc.player.getInventory().getItem(slot);
            int x = 4 + i % 9 * SLOT;
            int y = 3 + i / 9 * SLOT + (i < 27 ? 0 : 3);
            if (slot == mc.player.getInventory().getSelectedSlot() && !Eclipse.CONFIG.get(SELECTED, "On").equals("Off")) g.fill(x - 1, y - 1, x + SLOT - 1, y + SLOT - 1, 0xFF000000 | INVENTORY.look.accent().from());
            g.fill(x, y, x + SLOT - 2, y + SLOT - 2, slot == mc.player.getInventory().getSelectedSlot() ? 0xA0202028 : 0x20FFFFFF);
            if (stack.isEmpty()) continue;
            Rarity.draw(g, stack, x, y);
            g.item(stack, x, y);
            g.itemDecorations(mc.font, stack, x, y);
        }
    }

    private static void pickedUp(String item, int count) {
        TRACKERS.pickedUp(item, count, System.nanoTime() / 1_000_000);
    }

    /** Gives back the word about your best time. */
    private static String timed(String boss, long took) {
        if (took < KillTimes.LEAST) return "";
        String record = KILLS.add(boss, took);
        if (Eclipse.CONFIG.on("kill_messages", true)) PriceCheck.say(Minecraft.getInstance(), boss + " took " + SlayerTimer.time(took) + (record.isEmpty() ? "" : ", " + record));
        return record;
    }

    private static String time(Minecraft mc) {
        return LocalTime.now().format(CLOCK);
    }

    private static String slayer(Minecraft mc) {
        long now = System.nanoTime() / 1_000_000;
        String text = SLAYER_TIMER.update(INFO.sidebar(), now);
        String slain = SLAYER_TIMER.takeKill();
        if (!slain.isEmpty()) timed(slain, SLAYER_TIMER.took());
        return text;
    }

    private static String boss(Minecraft mc) {
        return BOSS_TIMER.update(mc);
    }

    private static String game(String name) {
        return ARCADE.info(name);
    }

    /** Move HUD draws it anyway. */
    private static String inventory(Minecraft mc) {
        if (mc.player == null) return "";
        boolean hides = Eclipse.CONFIG.get(HIDE_EMPTY, "Off").equals("On");
        return hides && IntStream.range(hotbar() ? 0 : 9, 36).allMatch(slot -> mc.player.getInventory().getItem(slot).isEmpty()) ? "" : "shown";
    }

    private static String tracker(Trackers.Kind kind) {
        return TRACKERS.text(kind);
    }

    private static String cooldowns() {
        return COOLDOWNS.text();
    }

    private static String profit(Minecraft mc) {
        if (!PROFIT.shown()) COINS.restart();
        return COINS.update(INFO.purse(), System.nanoTime() / 1_000_000);
    }

    private static String timers(Minecraft mc) {
        return TIMES.text();
    }

    /** Every frame. Clicks in menus do not count. */
    static void lookAtMouse(Minecraft mc) {
        long now = System.nanoTime() / 1_000_000;
        LEFT.look(mc.screen == null && mc.mouseHandler.isLeftPressed(), now);
        RIGHT.look(mc.screen == null && mc.mouseHandler.isRightPressed(), now);
    }

    private static String cps(Minecraft mc) {
        long now = System.nanoTime() / 1_000_000;
        return LEFT.count(now) + " left, " + RIGHT.count(now) + " right";
    }

    private static String music(Minecraft mc) {
        return SONG.tick(mc);
    }

    private static String party(Minecraft mc) {
        String all = PARTY_LIST.shown(mc);
        return all.isEmpty() && Market.isDragSim(mc) && Eclipse.CONFIG.get(PARTY.key + ".alone", "Shown").equals("Shown") ? ALONE : all;
    }

    private static String session(Minecraft mc) {
        long minutes = (System.currentTimeMillis() - STARTED) / 60_000;
        return "%d:%02d h".formatted(minutes / 60, minutes % 60);
    }

    private static String secondChat(Minecraft mc) {
        return chat(mc, SECOND_CHAT, "Party");
    }

    private static String thirdChat(Minecraft mc) {
        return chat(mc, THIRD_CHAT, "Guild");
    }

    private record ChatSeen(GuiMessage last, ChatTabs.Tab tab, String text) {}

    private static final Map<Widget, ChatSeen> CHATS = new EnumMap<>(Widget.class);

    /** The newest messages of one chat, so they do not get lost between the others. */
    private static String chat(Minecraft mc, Widget tile, String fallback) {
        if (!tile.shown()) {
            CHATS.remove(tile);
            return "";
        }
        ChatTabs.Tab tab = ChatTabs.Tab.named(Eclipse.CONFIG.get(tile.key + ".shows", fallback));
        List<GuiMessage> history = ChatTabs.history(mc.gui.getChat());
        GuiMessage last = history.isEmpty() ? null : history.getFirst();
        ChatSeen before = CHATS.get(tile);
        if (before != null && Objects.equals(before.last, last) && before.tab == tab) return before.text;
        List<String> newest = history.stream().map(message -> Text.uncoloured(message.content().getString())).filter(tab::shows)
            .limit(CHAT_LINES).map(text -> mc.font.plainSubstrByWidth(text.replace('\n', ' '), CHAT_WIDTH)).toList();
        String text = String.join("\n", newest.reversed());
        CHATS.put(tile, new ChatSeen(last, tab, text));
        return text;
    }

    private static String rift() {
        return RIFT_TIME.text(System.nanoTime() / 1_000_000);
    }

    private static String bait() {
        return TIMES.bait();
    }

    private static String disturbed() {
        return DISTURBED_FORMS.text(System.nanoTime() / 1_000_000);
    }

    private static String zealots(Minecraft mc) {
        return ZEALOT_KILLS.update(mc, System.nanoTime() / 1_000_000);
    }

    private static String orders() {
        return BAZAAR.tile();
    }

    private static String dps() {
        return FIGHT.text(System.nanoTime() / 1_000_000);
    }

    private static String checklist() {
        return TASKS.text();
    }

    private static String notes() {
        return String.join("\n", NOTED.phrases());
    }

    private static String tabLines() {
        return INFO.listed().stream().filter(TAB_WANTED::in).limit(MOST_TAB_LINES).collect(Collectors.joining("\n"));
    }

    private static String kills(Minecraft mc) {
        long now = System.nanoTime() / 1_000_000;
        if (KILLS_PER_HOUR.shown()) KILLED.tick(mc, now);
        else KILLED.restart();
        return KILLED.text(now);
    }

    private static String goals() {
        return GOAL_LIST.text();
    }

    private static String protector() {
        return INFO.protector();
    }

    private static String drill(Minecraft mc) {
        if (mc.player == null || !DRILL.shown()) return "";
        ItemStack held = mc.player.getMainHandItem();
        String shows = Eclipse.CONFIG.get("hud.drill.shows", "Both");
        String fuel = Drill.fuel(held);
        String ability = shows.equals("Fuel") || fuel.isEmpty() && (!MiningSpread.isTool(held) || MiningAbility.of(held) == null) ? "" : MINING_ABILITY.text(System.nanoTime() / 1_000_000);
        // Below 10% it is time to fill it up.
        if (fuel.matches("\\d\\.\\d%")) fuel = "§c" + fuel;
        return shows.equals("Ability") || fuel.isEmpty() ? ability : ability.isEmpty() ? fuel : fuel + " §8| " + ability;
    }

    /** What the sidebar says, and without it what chat said last. */
    static String pet() {
        String pet = INFO.pet().isEmpty() ? Eclipse.CONFIG.get(ACTIVE_PET, "") : INFO.pet();
        return pet.equalsIgnoreCase("none") ? "" : pet;
    }

    static void petChat(String line) {
        String before = Eclipse.CONFIG.get(ACTIVE_PET, "");
        String now = ActivePet.after(line, before);
        if (now.equals(before)) return;
        Eclipse.CONFIG.set(ACTIVE_PET, now);
        Settings.save();
    }

    private static String meter() {
        return METER.text();
    }

    private static String magicFind(Minecraft mc) {
        Matcher found = FIND.matcher(SkillXp.actionBar(mc));
        long now = System.nanoTime() / 1_000_000;
        if (found.find()) {
            find = found.group(1);
            foundAt = now;
        }
        return now - foundAt > FIND_LASTS ? "" : find;
    }

    private static String vitals(Minecraft mc, boolean health) {
        return (health ? LIFE : MAGIC).update(SkillXp.actionBar(mc), System.nanoTime() / 1_000_000);
    }

    /** In percent, or an empty text while the server does not say it. */
    static String healthLeft(Minecraft mc) {
        return vitals(mc, true).isEmpty() ? "" : "%.1f".formatted(Locale.ROOT, LIFE.share() * 100);
    }

    private static String skill(Minecraft mc) {
        return SKILLS.update(mc);
    }

    private static String dragon() {
        long now = System.nanoTime() / 1_000_000;
        DRAGONS.sidebar(INFO.sidebar(), now);
        String fight = Eclipse.CONFIG.get("hud.dragon.fight", "On").equals("On") ? DRAGONS.fight(now) : "";
        return Stream.of(Eclipse.CONFIG.get("hud.dragon.who", "On").equals("On") ? DRAGONS.list(now) : DRAGONS.text(now), fight).filter(text -> !text.isEmpty()).collect(Collectors.joining("\n"));
    }

    private static String speedText() {
        return "%.1f".formatted(SERVER.tps());
    }

    /** Asks as the F3 chart does, because DragSim's tab list says 0 for everyone. */
    static String ping(Minecraft mc) {
        if (mc.getConnection() == null || mc.player == null) return "-";
        long now = Util.getMillis();
        if (now - pinged >= PING_EVERY) {
            pinged = now;
            mc.getConnection().send(new ServerboundPingRequestPacket(now));
        }
        var answers = mc.getDebugOverlay().getPingLogger();
        return answers.size() == 0 ? "-" : answers.get(answers.size() - 1) + " ms";
    }

    private static String position(Minecraft mc) {
        if (mc.player == null) return "-";
        var pos = mc.player.blockPosition();
        return pos.getX() + " " + pos.getY() + " " + pos.getZ() + " " + mc.player.getDirection().getName().substring(0, 1).toUpperCase(Locale.ROOT);
    }
}
