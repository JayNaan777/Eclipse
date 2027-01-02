package dev.eclipse.live;

import com.mojang.blaze3d.vertex.PoseStack;
import dev.eclipse.Eclipse;
import dev.eclipse.Live;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Supplier;
import net.fabricmc.fabric.api.client.screen.v1.ScreenEvents;
import net.fabricmc.fabric.api.event.Event;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.multiplayer.ClientPacketListener;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.client.renderer.fog.FogData;
import net.minecraft.client.renderer.item.ItemStackRenderState;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.inventory.ContainerInput;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.SwingAnimationType;
import net.minecraft.world.level.block.state.BlockState;
import org.joml.Matrix4fc;

public final class LiveMod implements Live {
    private final Minecraft mc = Minecraft.getInstance();
    private final PhraseList spam = new PhraseList("spam_filter");
    private final PhraseList alerts = new PhraseList("chat_alerts");
    private final Sky sky = new Sky();
    private final KeepChat keepChat = new KeepChat();
    private final ChatTabs chatTabs = new ChatTabs(spam);
    private final GlassInventory glass = new GlassInventory();
    private final Waypoints waypoints = new Waypoints();
    private final Storage storage = new Storage();
    private final SlotHighlight highlight = new SlotHighlight();
    private final WardrobeKeys wardrobeKeys = new WardrobeKeys();
    private final ChatReplies replies = new ChatReplies(Widget.SERVER);
    private final ChatAlerts chatAlerts = new ChatAlerts(spam, alerts, waypoints, replies);
    private final CopyChat copyChat = new CopyChat();
    private final Reconnect reconnect = new Reconnect();
    private final Emojis emojis = new Emojis();
    private final Calculator calculator = new Calculator();
    private final CommandKeys commandKeys = new CommandKeys(new PhraseList("command_keys"));
    private final AutoSprint autoSprint = new AutoSprint();
    private final ServerText serverText = new ServerText();
    private final TrackerGoal trackerGoal = new TrackerGoal(chatAlerts);
    private final Warnings warnings = new Warnings(chatAlerts);
    private final DamageNumbers damageNumbers = new DamageNumbers();
    private final View view = new View(mc);
    private final ForgeTimers forgeTimers = new ForgeTimers();
    private final AutoClicker autoClicker = new AutoClicker();
    private final PetKeys petKeys = new PetKeys();
    private final SlayerAlert slayerAlert = new SlayerAlert(chatAlerts);
    private final SlayerBoss slayerBoss = new SlayerBoss(chatAlerts);
    private final MarketKey marketKey = new MarketKey();
    private final Sightings sightings = new Sightings(waypoints, chatAlerts);
    private final SackPreview sackPreview = new SackPreview();
    private final RngList rngList = new RngList();
    private final KeepCursor keepCursor = new KeepCursor();
    private final StoragePreview storagePreview = new StoragePreview(storage);
    private final EndNodes endNodes = new EndNodes();
    private final MiningSpread miningSpread = new MiningSpread();
    private final Souls souls = new Souls();
    private final RecentSearches recentSearches = new RecentSearches();
    private final MarkedMobs markedMobs = new MarkedMobs();
    private final HubCrowd hubCrowd = new HubCrowd();
    private final PartyOutline partyOutline = new PartyOutline();
    private final News news = new News();
    private final HitMarker hitMarker = new HitMarker();
    private final Achievements achievements = new Achievements();
    private final SellPrice sellPrice = new SellPrice();
    private final AuctionTotal auctionTotal = new AuctionTotal();
    private final EyeGuard eyeGuard = new EyeGuard();
    private final MobBoxes mobBoxes = new MobBoxes();
    private final SignKeys signKeys = new SignKeys();
    private final PauseButtons pauseButtons = new PauseButtons();
    private final Borderless borderless = new Borderless();
    private int ticks;
    private Event<?> dressed;
    private final QuickJoin quickJoin = new QuickJoin();
    private final Freelook freelook = new Freelook();
    /** Milliseconds. A whole frame has 16 of them at 60 FPS. */
    private static final long SLOW_FROM = 3;

    record Slow(int times, long most) {}

    /** The parts that held up the game, for "Copy server text". */
    static final Map<String, Slow> SLOW = new ConcurrentHashMap<>();

    private final ScytheBeam scytheBeam = new ScytheBeam();
    private final Looks looks = new Looks(mc);
    private final Weapons weapons = new Weapons(looks);
    private final Inspect inspect = new Inspect();
    private final Hands ownHands = new Hands(mc);
    private final Runes runes = new Runes(looks.runes);
    private final Swings swings = new Swings();
    private final BreakReminder breakReminder = new BreakReminder(chatAlerts);
    private final SlotBinds slotBinds = new SlotBinds();
    private final QuickForge quickForge = new QuickForge();
    private final SlotLock slotLock = new SlotLock(mc);
    private final Etherwarp etherwarp = new Etherwarp();
    private final FishingAlert fishingAlert = new FishingAlert(chatAlerts);
    private final Routes routes = new Routes();
    private final AutoAfk autoAfk = new AutoAfk();
    private final Arcade arcade = Widget.ARCADE = new Arcade();
    private final TileClicks tileClicks = new TileClicks();
    private final InventoryButtons inventoryButtons = new InventoryButtons();
    private final Zoom zoom = new Zoom();
    private final ChatTimes chatTimes = new ChatTimes();
    /** The server you are on, to notice the next one. */
    private ClientPacketListener connection;
    private final ChatSize chatSize = new ChatSize();
    private final Profiles profiles = new Profiles(() -> menu().keys());
    private final SlotSearch slotSearch = new SlotSearch();
    private final TooltipScroll tooltipScroll = new TooltipScroll();
    private final PhraseList muted = new PhraseList("muted_sounds");
    private final PhraseList hiddenParticles = new PhraseList("hidden_particles");
    private final Suggestions suggestions = new Suggestions();
    private final Swaps shortCommands = new Swaps(new PhraseList("short_commands"), (from, to) -> from.matches("/?\\w+"));

    /** Modules that failed. They stay off until the next start or live update. */
    static final Set<String> stopped = new HashSet<>();
    private static final Retries retries = new Retries(stopped);

    {
        // The totals of the old list of profit per boss, which the profit trackers replaced.
        if (Profiles.values().remove("boss_profit") != null) Settings.save();
        if (SlayerLine.move(Profiles.values())) Settings.save();
        if (Trackers.split(Profiles.values())) Settings.save();
        if (TileLook.move(Profiles.values())) Settings.save();
        // Background FPS is gone. An update that comes while the game is in the background would keep its limit.
        mc.execute(() -> mc.getFramerateLimitTracker().setFramerateLimit(mc.options.framerateLimit().get()));
    }

    @Override
    public void tick() {
        guard("Keep chat", () -> keepChat.tick(mc));
        guard("Glass inventory", () -> glass.tick(mc));
        guard("Chat alerts", () -> chatAlerts.tick(mc));
        guard("Chat customizer", () -> chatSize.tick(mc));
        guard("Chat commands", () -> replies.tick(mc));
        guard("Server info", () -> Widget.INFO.tick(mc));
        guard("Hidden commands", () -> CommandOwner.hide(mc));
        guard("Suggestions", () -> suggestions.tick(mc, shortCommands, () -> menu().switches(), profiles::phrases));
        guard("Face lookup", () -> FaceLookup.tick(mc));
        guard("TPS", () -> Widget.SERVER.tick(mc));
        guard("Cooldowns", () -> Widget.COOLDOWNS.tick(mc));
        guard("Mining ability", () -> Widget.MINING_ABILITY.tick(mc, System.nanoTime() / 1_000_000, chatAlerts));
        guard("Prices", () -> Widget.PRICES.tick(mc));
        guard("Recipes", () -> Widget.RECIPES.tick(mc));
        guard("Recipe learner", () -> Widget.RECIPE_LEARNER.tick(mc, System.nanoTime() / 1_000_000));
        guard("Market search", () -> Widget.SEARCH.tick(mc, System.nanoTime() / 1_000_000));
        guard("Bazaar", () -> Widget.BAZAAR.tick(mc, chatAlerts, System.nanoTime() / 1_000_000));
        guard("Sacks", () -> Widget.SACKS.tick(mc));
        guard("Forge timers", () -> forgeTimers.tick(mc));
        guard("Pickups", () -> Widget.PICKUPS.tick(mc));
        guard("Profit trackers", () -> Widget.TRACKERS.update(mc, System.nanoTime() / 1_000_000));
        guard("Tracker goals", () -> trackerGoal.tick(mc));
        if (mc.getConnection() != connection) {
            connection = mc.getConnection();
            if (connection != null) guard("Import from another mod", () -> ImportScreen.joined(mc));
        }
        for (Widget widget : Widget.values()) guard(widget.label, () -> widget.tick(mc));
        guard("Waypoints", () -> waypoints.tick(mc));
        guard("Damage numbers", () -> damageNumbers.tick(mc));
        guard("Warnings", () -> warnings.tick(mc));
        guard("Timers", () -> Widget.TIMES.tick(mc, chatAlerts));
        guard("Dark Auction reminders", () -> Widget.REMINDERS.tick(mc, chatAlerts));
        guard("Server text", () -> serverText.tick(mc));
        guard("Storage search", () -> storage.tick(mc));
        guard("Goals", () -> Widget.GOAL_LIST.tick(mc, storage, chatAlerts));
        guard("Tooltip scroll", () -> tooltipScroll.tick(mc));
        guard("Route", () -> routes.tick(mc));
        // Before the AFK, because Esc in a game must not end it.
        dress();
        guard("Auto AFK", () -> autoAfk.tick(mc));
        guard("Scythe Beam", () -> scytheBeam.tick(mc));
        guard("Auto sprint", () -> autoSprint.tick(mc));
        guard("Drop sources", () -> Widget.DROPS.tick(mc));
        guard("Zoom", () -> zoom.tick(mc));
        guard("Fishing alert", () -> fishingAlert.tick(mc));
        guard("Freelook", () -> freelook.tick(mc));
        guard("Slot lock", slotLock::tick);
        guard("Slot binds", () -> slotBinds.tick(mc));
        guard("Break reminder", () -> breakReminder.tick(mc, System.nanoTime() / 1_000_000));
        guard("Weapons", () -> weapons.tick(mc));
        guard("Inspect", () -> {
            if (inspect.tick(mc, mc.player == null ? null : weapons.of(mc.player.getMainHandItem()))) weapons.act(mc);
        });
        guard("Camera", view::skipFront);
        guard("Quest swap", () -> chatAlerts.questSwap.tick(mc, System.nanoTime() / 1_000_000));
        guard("Copy chat", () -> copyChat.tick(mc));
        guard("Auto reconnect", () -> reconnect.tick(mc, autoAfk.on()));
        guard("Emoji codes", () -> emojis.tick(mc));
        guard("Chat calculator", () -> calculator.tick(mc));
        guard("Command keys", () -> commandKeys.tick(mc));
        guard("Custom executables", () -> Widget.EXECUTABLES.tick(mc, chatAlerts, System.nanoTime() / 1_000_000));
        guard("Accept key", () -> chatAlerts.invites.tick(mc));
        guard("Pet keys", () -> petKeys.tick(mc));
        guard("Storage search", () -> Widget.SACK_OPENER.tick(mc));
        guard("Slayer boss", () -> slayerBoss.tick(mc));
        guard("Rift time", () -> Widget.RIFT_TIME.tick(mc, chatAlerts));
        guard("Slayer alert", () -> slayerAlert.tick(mc));
        guard("Market key", () -> marketKey.tick(mc));
        guard("Items", () -> Widget.CATALOG.tick(mc, System.nanoTime() / 1_000_000));
        guard("Corpses and Protector", () -> sightings.tick(mc));
        guard("Hide item name", view::hideItemName);
        guard("Mob boxes", () -> mobBoxes.tick(mc));
        guard("End nodes", () -> endNodes.tick(mc, System.nanoTime() / 1_000_000));
        guard("Mining spread", () -> miningSpread.tick(mc));
        guard("Rift names", () -> RiftNames.tick(mc));
        guard("Faded souls", () -> souls.tick(mc));
        guard("Drop scenes", () -> chatAlerts.scenes.tick(mc, chatAlerts.preview));
        guard("Marked mobs", () -> markedMobs.tick(mc));
        guard("Hide players in the Hub", () -> hubCrowd.tick(mc));
        guard("Party outline", () -> partyOutline.tick(mc));
        guard("What's new", () -> news.tick(mc, chatAlerts));
        guard("Sign Enter", () -> signKeys.tick(mc));
        guard("Borderless window", () -> borderless.tick(mc));
        guard("Quick join", () -> quickJoin.tick(mc));
        guard("Wardrobe keys", () -> wardrobeKeys.tick(mc));
        guard("Sky", () -> sky.tick(mc));
        guard("Runes", () -> runes.tick(mc));
        guard("RNG meter", () -> Widget.METER.tick(mc, System.nanoTime() / 1_000_000));
        guard("Profiles", () -> profiles.tick(mc));
        guard("Recap", Widget.RECAP::tick);
        guard("Hit marker", () -> hitMarker.tick(mc, System.nanoTime() / 1_000_000));
        guard("Achievements", () -> achievements.tick(mc, chatAlerts));
        guard("Hide game bars", GameBars::tick);
        guard("Kill counter", () -> Widget.KILL_COUNTER.tick(mc));
    }

    /** What Eclipse adds to a menu. In every tick, and before the first picture of a new one, or it would be missing there for a moment. */
    private void dress() {
        dressed = mc.screen == null ? null : ScreenEvents.afterExtract(mc.screen);
        guard("Chat tabs", () -> chatTabs.tick(mc));
        guard("Best price", () -> Widget.BAZAAR.sign(mc));
        guard("Storage preview", () -> storagePreview.tick(mc));
        guard("Sack preview", () -> sackPreview.tick(mc));
        guard("Slot search", () -> slotSearch.tick(mc));
        guard("AFK games", () -> arcade.tick(mc));
        guard("Inventory buttons", () -> inventoryButtons.tick(mc));
        guard("Chat times", () -> chatTimes.tick(mc));
        guard("Slot colours", () -> highlight.tick(mc));
        guard("Hide effects beside the inventory", () -> BareInventory.tick(mc));
        guard("RNG meter list", () -> rngList.tick(mc));
        guard("Quick forge", () -> quickForge.tick(mc, System.nanoTime() / 1_000_000));
        guard("Recent searches", () -> recentSearches.tick(mc, System.nanoTime() / 1_000_000));
        guard("Sell price", () -> sellPrice.tick(mc, System.nanoTime() / 1_000_000));
        guard("Auction total", () -> auctionTotal.tick(mc, storage));
        guard("Pause menu buttons", () -> pauseButtons.tick(mc, this::openMenu));
        // Last, because everything else is on top of the tiles.
        guard("Tile clicks", () -> tileClicks.tick(mc));
    }

    @Override
    public void render(GuiGraphicsExtractor g) {
        guard("Storage view", () -> StorageView.replace(mc, storage, highlight));
        guard("Wardrobe view", () -> WardrobeView.replace(mc, wardrobeKeys, looks));
        // Every new screen, and every resize, comes with a fresh event.
        if (mc.screen != null && ScreenEvents.afterExtract(mc.screen) != dressed) dress();
        guard("Keep cursor", () -> keepCursor.look(mc));
        guard("CPS", () -> Widget.lookAtMouse(mc));
        if (mc.options.hideGui || mc.screen instanceof HudScreen) return;
        guard("Warnings", () -> warnings.draw(g));
        guard("Crosshair", () -> Crosshair.draw(g, mc));
        guard("Hit marker", () -> hitMarker.draw(g, mc, System.nanoTime() / 1_000_000));
        guard("Slot colours", () -> highlight.drawHotbar(g, mc));
        guard("Hotbar cooldowns", () -> Widget.COOLDOWNS.drawHotbar(g, mc));
        guard("Waypoints", () -> waypoints.draw(g, mc));
        guard("Route", () -> routes.drawLabel(g, mc));
        // The F3 text is in the same corner.
        if (!TranslucentBlocks.hidesTiles(mc) && Eclipse.CONFIG.on("hud.tiles", true)) {
            for (Widget widget : Widget.values()) if (widget.shown() && !widget.empty()) guard(widget.label, () -> TranslucentBlocks.draw(widget, g, mc));
        }
        // Over the tiles, because it is gone in a moment.
        guard("Chat alerts", () -> chatAlerts.draw(g, mc));
        guard("Drop scenes", () -> chatAlerts.scenes.draw(g));
    }

    @Override
    public void renderWorld() {
        guard("Waypoints", () -> waypoints.drawBeams(mc));
        guard("Slayer boss", () -> slayerBoss.draw(mc));
        guard("Hide pop-ups", () -> PopUps.hide(mc));
        guard("Hide Orion texts", () -> OrionTexts.hideTitle(mc));
        guard("Hide maxed skill XP", () -> MaxedSkills.hide(mc));
        guard("Route", () -> routes.draw(mc));
        guard("Runes", () -> runes.draw(mc));
        guard("Status", () -> Widget.STATUS.draw(mc));
        guard("Scythe Beam", () -> scytheBeam.draw(mc));
        guard("Weapons", () -> weapons.draw(mc));
        guard("Mob boxes", () -> mobBoxes.draw(mc));
        guard("Marked mobs", () -> markedMobs.draw(mc));
        guard("End nodes", () -> endNodes.draw(mc));
        guard("Mining spread", () -> miningSpread.draw(mc));
        guard("Portals", () -> sightings.drawBoxes(mc));
        guard("Way to the star", () -> sightings.draw(mc));
        guard("Block outline", () -> BlockOutline.draw(mc));
        guard("Etherwarp outline", () -> etherwarp.draw(mc));
    }

    @Override
    public void hand(PoseStack pose, boolean left) {
        // First, because it puts the hand back to where the game has it.
        guard("Weapons", () -> weapons.hand(mc, pose, left));
        guard("Inspect", () -> {
            Motion.tossed = 0;
            View.move(pose, left, 1);
            if (!Inspect.move(mc, pose, left)) weapons.strike(mc, pose, left);
            View.move(pose, left, -1);
        });
        guard("Viewmodel", () -> View.hand(pose, left));
        guard("Own hands", () -> ownHands.grip(weapons, pose, left));
        // Last, because it moves the item in the hand.
        guard("Item moves", () -> ItemMoves.move(mc, weapons, pose, left));
    }

    @Override
    public void hands(PoseStack pose) {
        guard("Weapons", () -> Weapons.hands(pose));
        guard("Viewmodel", () -> View.hands(pose, mc.player.getMainArm() == HumanoidArm.LEFT));
        guard("Own hands", () -> ownHands.hands(pose));
        guard("Weapons", () -> weapons.moved(pose));
    }

    @Override
    public SwingAnimationType swing(ItemStack stack, PoseStack pose, boolean left, float progress, SwingAnimationType type) {
        return ask("Animation", type, () -> {
            if (Hands.isFist(stack)) {
                ownHands.punches(progress, System.nanoTime() / 1_000_000);
                return SwingAnimationType.NONE;
            }
            return weapons.of(stack) == null ? swings.swing(stack, pose, left, progress, type) : weapons.swing(left, progress);
        });
    }

    @Override
    public int swingTicks(ItemStack stack, int ticks) {
        return ask("Animation", ticks, () -> weapons.of(stack) instanceof Weapons.Arm arm ? weapons.ticks(arm, ticks) : swings.ticks(stack, ticks));
    }

    @Override
    public boolean reequips() {
        return !Eclipse.CONFIG.on("no_reequip", false) && !weapons.acts(mc);
    }

    @Override
    public void held(ItemStack stack, boolean left, ItemStackRenderState item, Matrix4fc before, Matrix4fc pose) {
        guard("Own hands", () -> ownHands.look(stack, weapons.of(stack), left, item));
        guard("Scythe Beam", () -> scytheBeam.held(mc, stack, left, item, before, pose));
        // After the scythe, which looks for its blade in the item alone.
        guard("Own hands", () -> ownHands.held(stack, weapons.of(stack), left, item, pose));
    }

    @Override
    public void beforeKeys() {
        guard("Slot lock", slotLock::beforeKeys);
        guard("Auto clicker", () -> autoClicker.beforeKeys(mc));
        guard("Eye guard", () -> eyeGuard.beforeKeys(mc, System.nanoTime() / 1_000_000));
        // After those that make clicks or take them away.
        guard("Scythe Beam", () -> scytheBeam.beforeKeys(mc, mc.player != null && weapons.of(mc.player.getMainHandItem()) != null));
        guard("Weapons", () -> weapons.beforeKeys(mc));
        guard("Cooldowns", () -> Widget.COOLDOWNS.beforeKeys(mc));
    }

    @Override
    public String command(String command) {
        guard("Quest swap", () -> chatAlerts.questSwap.typed(command, System.nanoTime() / 1_000_000));
        if (command.strip().equalsIgnoreCase("eclipse")) {
            // Later, because the chat closes after sending and would take the menu with it.
            mc.schedule(this::openMenu);
            return null;
        }
        if (command.strip().toLowerCase(Locale.ROOT).startsWith("eclipse ")) {
            String profile = command.strip().substring(8).strip();
            if (profile.toLowerCase(Locale.ROOT).startsWith("price ")) {
                PriceCheck.tell(mc, profile.substring(6).strip());
                return null;
            }
            if (profile.toLowerCase(Locale.ROOT).matches("timer( .*)?")) {
                boolean set = Widget.TIMES.add(profile.substring(5));
                PriceCheck.say(mc, set ? "Timer set: " + Widget.TIMES.text() : "Type a time and a name, such as /eclipse timer 20m Forge");
                return null;
            }
            if (profile.toLowerCase(Locale.ROOT).matches("toggle( .*)?")) {
                chatAlerts.show(Component.literal(menu().toggle(profile.substring(6).strip())).withColor(0xFFC46B));
                return null;
            }
            if (profile.equalsIgnoreCase("profit")) {
                mc.schedule(() -> mc.setScreen(new TrackerScreen(null)));
                return null;
            }
            if (profile.equalsIgnoreCase("friends")) {
                mc.schedule(() -> mc.setScreen(new FriendsScreen()));
                return null;
            }
            if (profile.equalsIgnoreCase("party")) {
                mc.schedule(() -> mc.setScreen(new PartyScreen(null)));
                return null;
            }
            if (profile.toLowerCase(Locale.ROOT).matches("leaderboards?")) {
                mc.schedule(() -> mc.setScreen(arcade.leaderboards()));
                return null;
            }
            if (profile.equalsIgnoreCase("recap")) {
                mc.schedule(() -> mc.setScreen(new RecapScreen(Widget.RECAP, chatAlerts.dropLog, null)));
                return null;
            }
            if (profile.toLowerCase(Locale.ROOT).startsWith("note ")) {
                String[] words = profile.substring(5).strip().split("\\s+", 2);
                boolean noted = words.length == 2 && Widget.PLAYER_NOTES.add(words[0] + " > " + words[1].replace(">", ""));
                chatAlerts.show(Component.literal(noted ? "Noted for " + words[0] : "Type a player and a note, such as /eclipse note Alex good tank").withColor(0xFFC46B));
                return null;
            }
            if (profile.equalsIgnoreCase("achievements")) {
                mc.schedule(() -> mc.setScreen(new AchievementsScreen(null)));
                return null;
            }
            if (profile.equalsIgnoreCase("profit reset")) {
                for (Trackers.Kind kind : Trackers.Kind.values()) Widget.TRACKERS.resetSession(kind);
                PriceCheck.say(mc, "All profit trackers start a new session. All time is kept.");
                return null;
            }
            if (profile.toLowerCase(Locale.ROOT).startsWith("who ")) {
                CommandOwner.tell(mc, profile.substring(4));
                return null;
            }
            if (profile.equalsIgnoreCase("rng")) {
                mc.schedule(() -> mc.setScreen(Widget.METER.screen()));
                return null;
            }
            if (profile.toLowerCase(Locale.ROOT).startsWith("rng ")) {
                Widget.METER.estimate(mc, profile.substring(4));
                return null;
            }
            if (profile.equalsIgnoreCase("help")) {
                PriceCheck.help(mc);
                return null;
            }
            if (profile.toLowerCase(Locale.ROOT).startsWith("item ")) {
                String item = profile.substring(5).strip();
                mc.schedule(() -> mc.setScreen(new ItemPage(item, null)));
                return null;
            }
            if (profile.toLowerCase(Locale.ROOT).matches("(player|profile)( .*)?")) {
                String player = profile.replaceFirst("^\\S+", "").strip();
                mc.schedule(() -> mc.setScreen(new ProfilePage(player.isEmpty() ? mc.getUser().getName() : player)));
                return null;
            }
            if (profile.toLowerCase(Locale.ROOT).startsWith("graph ")) {
                String item = profile.substring(6).strip();
                mc.schedule(() -> mc.setScreen(new PriceGraph(item)));
                return null;
            }
            if (profile.toLowerCase(Locale.ROOT).startsWith("networth")) {
                String player = profile.substring(8).strip();
                Market.tellNetworth(mc, player.isEmpty() ? mc.getUser().getName() : player);
                return null;
            }
            if (profile.equalsIgnoreCase("worth")) {
                PriceCheck.worth(mc, storage);
                return null;
            }
            boolean used = profiles.use(profile);
            // Any other word can be a player.
            if (!used && profile.matches("\\w{3,16}")) mc.schedule(() -> mc.setScreen(new ProfilePage(profile)));
            else chatAlerts.show(Component.literal(used ? "Using your settings " + profile : "Eclipse has no command or settings called " + profile).withColor(0xFFC46B));
            return null;
        }
        String full = ask("Short commands", command, () -> lengthen(command, shortCommands.pairs()));
        return place(ask("Auto AFK", full, () -> autoAfk.typed(mc, full)), mc.player == null ? null : mc.player.blockPosition());
    }

    /** Puts your coordinates where it says {pos}, the way the waypoints read them from chat. */
    static String place(String command, BlockPos at) {
        return at == null ? command : command.replace("{pos}", "x: " + at.getX() + ", y: " + at.getY() + ", z: " + at.getZ());
    }

    /** "w hub" is "warp hub" when w stands for warp. */
    static String lengthen(String command, Map<String, String> pairs) {
        String[] parts = command.split(" ", 2);
        String word = parts[0].toLowerCase(Locale.ROOT);
        String full = pairs.getOrDefault(word, pairs.get("/" + word));
        if (full == null) return command;
        return (full.startsWith("/") ? full.substring(1) : full) + (parts.length == 2 ? " " + parts[1] : "");
    }

    @Override
    public boolean allowChat(String message) {
        return true;
    }

    @Override
    public boolean allowSlotClick(int slot, int button, ContainerInput input) {
        if (!ask("Slot lock", true, () -> slotLock.allowClick(slot, button, input))) return false;
        if (!ask("Slot binds", true, () -> slotBinds.allowClick(mc, slot, input))) return false;
        if (!ask("Overprice guard", true, () -> OverpriceGuard.allow(mc, slot))) return false;
        guard("Auto AFK", () -> autoAfk.clicked(mc, slot));
        guard("Quick forge", () -> quickForge.clicked(mc, slot));
        guard("Bazaar", () -> Widget.BAZAAR.clicked(mc, slot));
        // The first row is where DragSim has the buttons to the other pages.
        if (slot >= 0 && slot < 9) guard("Storage search", () -> storage.leave(mc.screen));
        guard("Quest swap", () -> chatAlerts.questSwap.clicked(mc, slot, System.nanoTime() / 1_000_000));
        return true;
    }

    @Override
    public boolean allowDrop() {
        return ask("Slot lock", true, slotLock::allowDrop);
    }

    @Override
    public void slot(GuiGraphicsExtractor g, Slot slot) {
        guard("Glass inventory", () -> glass.draw(mc, g, slot));
        guard("Slot lock", () -> slotLock.draw(g, slot));
        guard("Slot binds", () -> slotBinds.draw(mc, g, slot));
        guard("Cheap offers", () -> Widget.PRICES.draw(g, slot));
        guard("Slot search", () -> slotSearch.draw(g, slot));
    }

    @Override
    public void tooltip(ItemStack stack, List<Component> lines) {
        guard("Slot lock", () -> slotLock.tooltip(stack, lines));
        guard("Item notes", () -> {
            String note = stack.isEmpty() ? null : Widget.ITEM_NOTES.pairs().get(Prices.name(stack));
            if (note != null) lines.add(Component.literal("✎ " + note).withColor(0xFFC46B));
        });
        guard("Runes", () -> {
            Runes.Rune rune = Runes.on(stack, looks.runes.pairs());
            if (rune != null) lines.add(Component.literal("◆ " + rune.label + " Rune").withColor(0xCDB4FF));
        });
        guard("Kill counter", () -> Widget.KILL_COUNTER.tooltip(stack, lines));
        guard("Overprice guard", () -> OverpriceGuard.tooltip(stack, lines));
        guard("Prices", () -> Widget.PRICES.tooltip(stack, lines, mc.hasShiftDown()));
        guard("What you paid", () -> Widget.PAID.tooltip(stack, lines));
        guard("Recipes", () -> Widget.RECIPES.tooltip(mc, stack, lines));
        guard("Sacks", () -> Widget.SACKS.tooltip(stack, lines));
        guard("Also stored in", () -> storage.tooltip(mc, stack, lines));
        guard("Drop sources", () -> DropSources.tooltip(stack, lines));
        guard("Compare", () -> Compare.tooltip(mc, stack, lines));
    }

    @Override
    public boolean allowSound(SoundInstance sound) {
        guard("Recent sounds", () -> Recent.SOUNDS.add(sound.getIdentifier()));
        return ask("Muted sounds", true, () -> !muted.in(sound.getIdentifier().toString())) && ask("Swapped sounds", true, () -> SoundSwaps.allow(mc, sound));
    }

    @Override
    public boolean allowParticle(ParticleOptions particle) {
        guard("Recent particles", () -> Recent.PARTICLES.add(BuiltInRegistries.PARTICLE_TYPE.getKey(particle.getType())));
        return ask("Hide particles", true, () -> !hiddenParticles.in(BuiltInRegistries.PARTICLE_TYPE.getKey(particle.getType()).getPath())) && ask("Hide explosions", true, () -> view.allows(particle));
    }

    @Override
    public boolean shows(Entity entity) {
        return ask("Hide close players", true, () -> view.shows(entity)) && ask("Hide players in the Hub", true, () -> hubCrowd.shows(entity)) && ask("Hide Orion texts", true, () -> OrionTexts.shows(entity)) && ask("Damage numbers", true, () -> DamageNumbers.shows(entity));
    }

    @Override
    public void look(Entity entity, EntityRenderState state) {
        // Before Hide armour takes it all off.
        guard("Item looks", () -> looks.wear(entity, state));
        guard("Weapons", () -> weapons.aim(state));
        guard("Player looks", () -> view.look(entity, state));
        guard("Hide Orion texts", () -> OrionTexts.look(entity, state));
        // First, so the outline of your boss stays the one it is.
        guard("Marked mobs", () -> markedMobs.look(entity, state));
        guard("Party outline", () -> partyOutline.look(entity, state));
        guard("Slayer boss", () -> slayerBoss.look(entity, state));
        guard("Faded souls", () -> souls.look(entity, state));
    }

    @Override
    public ItemStack look(ItemStack stack) {
        return ask("Item looks", stack, () -> looks.look(stack));
    }

    /** Without a guard, because it runs on other threads and cannot fail. */
    @Override
    public BlockState look(BlockState state) {
        return looks.look(state);
    }

    @Override
    public boolean turn(double x, double y) {
        return ask("Freelook", true, () -> freelook.turn(x, y)) && ask("Zoom", true, () -> zoom.turn(mc, x, y));
    }

    @Override
    public float fov(float fov) {
        return ask("Zoom", fov, () -> zoom.fov(fov));
    }

    @Override
    public float yaw(float yaw) {
        return freelook.yaw(yaw);
    }

    @Override
    public float pitch(float pitch) {
        return freelook.pitch(pitch);
    }

    @Override
    public float cameraDistance(float distance) {
        return view.distance(distance);
    }

    @Override
    public boolean cameraStopsAtWalls() {
        return view.stopsAtWalls();
    }

    @Override
    public void fog(FogData fog, Camera camera) {
        guard("No fog", () -> view.fog(fog, camera));
    }

    @Override
    public boolean shakes() {
        return view.shakes();
    }

    @Override
    public boolean crosshair(boolean firstPerson) {
        return view.crosshair(firstPerson);
    }

    static <T> T ask(String module, T fallback, Supplier<T> question) {
        // An array, because a lambda cannot set a variable.
        Object[] answer = {fallback};
        guard(module, () -> answer[0] = question.get());
        @SuppressWarnings("unchecked")
        T result = (T) answer[0];
        return result;
    }

    /** One broken module must not take the others, or the game, down with it. */
    static void guard(String module, Runnable work) {
        long start = System.nanoTime();
        if (!retries.works(module, start / 1_000_000)) return;
        try {
            work.run();
            long took = (System.nanoTime() - start) / 1_000_000;
            if (took >= SLOW_FROM) SLOW.merge(module, new Slow(1, took), (a, b) -> new Slow(a.times + 1, Math.max(a.most, b.most)));
        } catch (RuntimeException | LinkageError e) {
            Eclipse.LOG.error("{} had an error", module, e);
            if (retries.failed(module, start / 1_000_000)) Minecraft.getInstance().gui.getChat().addClientSystemMessage(Component.literal("Eclipse: " + module + " stopped after three errors. Restart the game to try again.").withStyle(ChatFormatting.RED));
        }
    }

    @Override
    public void openMenu() {
        mc.setScreen(menu());
    }

    private MenuScreen menu() {
        return new MenuScreen(waypoints, storage, highlight, spam, alerts, commandKeys, serverText, looks, swings, muted, hiddenParticles, shortCommands, petKeys.keys, wardrobeKeys.keys, profiles, routes, inventoryButtons.commands, chatAlerts.dropLog, markedMobs.names, chatAlerts.scenes);
    }
}
