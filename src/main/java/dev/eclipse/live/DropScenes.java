package dev.eclipse.live;

import dev.eclipse.Eclipse;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.Queue;
import java.util.Set;
import java.util.function.Supplier;
import java.util.function.UnaryOperator;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.Style;

/** Plays a short film over the game for a very rare drop. */
final class DropScenes {
    /** A drop with a film of its own. Some pets have one only when they are legendary. */
    record Film(String title, Pattern name, String label, boolean legendary, Supplier<DropScene> make) {}

    private record Showing(Film film, String label) {}

    private static final String STARFALL = "STARFALL DROP!";
    static final List<Film> FILMS = List.of(
        new Film("Phoenix", name("phoenix"), "PET DROP!", false, PhoenixScene::new),
        item("Warden Heart", "warden heart", WardenHeartScene::new),
        item("Warden Core", "warden core", WardenCoreScene::new),
        item("Giant's Core", "giant'?s core", GiantsCoreScene::new),
        item("Necron's Handle", "necron'?s handle", NecronsHandleScene::new),
        pet("Scatha", ScathaScene::new),
        pet("Bal", BalScene::new),
        pet("Obsidian Golem", ObsidianGolemScene::new),
        pet("Endermite", EndermiteScene::new),
        pet("Silverfish", SilverfishScene::new),
        item("Shard of the Shredded", "shards? of the shredded", ShreddedScene::new),
        item("Scythe Blade", "scythe blade", ScytheBladeScene::new),
        item("Implosion Scroll", "implosion(?: scroll)?", ImplosionScene::new),
        item("Wither Shield Scroll", "wither shield(?: scroll)?", WitherShieldScene::new),
        item("Shadow Warp Scroll", "shadow warp(?: scroll)?", ShadowWarpScene::new),
        item("Judgement Core", "judge?ment core", JudgementCoreScene::new),
        pet("Ender Dragon", EnderDragonScene::new),
        item("Golden Egg", "golden egg", GoldenEggScene::new),
        item("Frozen Core", "frozen core", FrozenCoreScene::new),
        item("Void Core", "void core", VoidCoreScene::new),
        item("Soul of the Void", "soul of the void", VoidSoulScene::new),
        item("Archfiend Dye", "archfiend dye", ArchfiendDyeScene::new),
        star("Fallen Star", "fallen star", FallenStarScene::new),
        star("Starfall Dye", "starfall dye", StarDyeScene.Starfall::new),
        star("Antares Dye", "antares dye", StarDyeScene.Antares::new),
        star("Labyrinth Dye", "labyrinth dye", StarDyeScene.Labyrinth::new),
        star("Lionheart Dye", "lionheart dye", StarDyeScene.Lionheart::new),
        star("Bronze Dye", "bronze dye", StarDyeScene.Bronze::new),
        star("Hesperian Apple", "hesperian apple", DracoScene.Apple::new),
        star("Bough of the Hesperides", "bough of the hesperides", DracoScene.Bough::new),
        star("Nebula Dye", "nebula dye", TyphonScene.Nebula::new),
        star("Eye of Typhon", "eye of typhon", TyphonScene.Eye::new),
        star("Thunderbolt of Zeus", "thunderbolt of zeus", TyphonScene.Thunderbolt::new),
        star("Ultimate Wise I", "ultimate wise(?: i| 1)?", PythonScene.Wise::new),
        star("Delphic Tribute", "delphic tribute", PythonScene.Tribute::new),
        star("Oracle Dye", "oracle dye", PythonScene.Oracle::new),
        star("Chimera I", "chimera(?: i| 1)?", ChimeraScene.Book::new),
        star("Pegasus Feather", "pegasus feather", ChimeraScene.Feather::new),
        star("Chimera Dye", "chimera dye", ChimeraScene.Dye::new),
        star("Immortal Head", "immortal head", HydraScene.Head::new),
        star("Fang of Lerna", "fang of lerna", HydraScene.Fang::new),
        star("Hydra Dye", "hydra dye", HydraScene.Dye::new));

    private static final Pattern LABEL = Pattern.compile("(?i)[a-z ]*?drop!");
    /** "Endermite Pet (Common)", with a group only when it is less than legendary. */
    private static final Pattern RARITY = Pattern.compile("\\((?:(common|uncommon|rare|epic)|legendary|mythic)\\)");
    /** Uncommon, rare and epic. */
    private static final Set<Integer> LOWER = Set.of(0x55FF55, 0x5555FF, 0xAA00AA);

    private final Stage stage = new Stage();
    private final Queue<Showing> waiting = new ArrayDeque<>();
    private Film film;
    private DropScene scene;
    private String label = "";
    private long start;
    /** Chat messages from this game tick on wait until the films are over. Without one it is the highest number. */
    int held = Integer.MAX_VALUE;
    /** Sounds up to here have been played. */
    private float heard;

    private static Film item(String title, String name, Supplier<DropScene> make) {
        return new Film(title, name(name), "RARE DROP!", false, make);
    }

    private static Film star(String title, String name, Supplier<DropScene> make) {
        return new Film(title, name(name), STARFALL, false, make);
    }

    private static Film pet(String title, Supplier<DropScene> make) {
        return new Film(title, name(title.toLowerCase(Locale.ROOT)), "PET DROP!", true, make);
    }

    /** "2x Warden Heart", "[Lvl 1] Scatha" or "Legendary Bal Pet", but not "Ender Dragon Fragment". */
    private static Pattern name(String name) {
        return Pattern.compile("(?:\\[lvl \\d+] ?)?(?:\\d+x )?(?:legendary )?(?:" + name + ")(?: pet)?(?! *[a-z](?!\\d))");
    }

    /** The film for your drop in this message, or null. */
    static Film filmOf(Component message, String player) {
        String text = message.getString();
        for (Pattern star : List.of(Trackers.STAR, Trackers.STAR_BONUS, Trackers.HOARD)) {
            Matcher found = star.matcher(Text.uncoloured(text).strip());
            if (!found.matches()) continue;
            for (int i = 1; i <= found.groupCount(); i++) {
                // Not at the commas in a number.
                for (String part : found.group(i) == null ? new String[0] : found.group(i).split(", (?:and )?| and (?=\\d)")) if (ofStar(part) != null) return ofStar(part);
            }
            return null;
        }
        // shortcut: how Hypixel words other rolls, and only a 7 gives the dye. Adjust it when somebody has seen DragSim's
        String item = Text.clean(text).matches("your (?:high class )?archfiend dice rolled an? 7\\b.*") ? "archfiend dye" : Text.clean(ChatAlerts.isLoot(text) || Trackers.STAR_DROP.matcher(Text.plain(text).strip()).matches() ? DropLog.item(text) : found(Text.clean(text), player));
        for (Film film : FILMS) {
            if (!film.name.matcher(item).lookingAt()) continue;
            if (!film.legendary) return film;
            Matcher rarity = RARITY.matcher(Text.clean(text));
            // shortcut: without a written rarity, a pet in another colour than its rarity's counts as legendary, read its tooltip if that is ever wrong.
            boolean lower = rarity.find() ? rarity.group(1) != null : LOWER.contains(colour(message, item, film.title));
            return lower ? null : film;
        }
        return null;
    }

    /** The film for something of Orion's stars, such as "1x Fallen Star", or null. */
    private static Film ofStar(String item) {
        return FILMS.stream().filter(film -> film.label.equals(STARFALL) && film.name.matcher(Text.clean(item)).lookingAt()).findFirst().orElse(null);
    }

    /** The film for what DragSim tells mods, see SackFeed. What goes into a sack at once has no other message. With a menu open, you put it there yourself. */
    static Film filmOf(SackFeed.Told line, boolean menu, UnaryOperator<String> name) {
        if (Market.number(line.data(), "count") <= 0) return null;
        return switch (line.type()) {
            case "drop" -> ofStar(Market.text(line.data(), "name"));
            case "sack" -> menu ? null : ofStar(name.apply(Market.text(line.data(), "item")));
            default -> null;
        };
    }

    /** What you found in "WOW! [MVP+] Steve found a Warden Heart from the Atoned Horror!", or nothing. */
    private static String found(String text, String player) {
        Matcher found = Pattern.compile("[a-z]+! *(?:\\[[^]]*] *)*" + Pattern.quote(player.toLowerCase(Locale.ROOT)) + " found (?:an? |the )?(.+?)(?: (?:from|mining|while|by|killing|fishing|digging|breaking|opening|rolling|in|at|on) .*)?!*").matcher(text);
        return found.matches() ? found.group(1) : "";
    }

    /** The colour of the pet's name in the message, white when it is not known. */
    static int colour(Component message, String item, String name) {
        StringBuilder text = new StringBuilder();
        List<Integer> colours = new ArrayList<>();
        message.visit((style, part) -> {
            int own = style.getColor() == null ? 0xFFFFFF : style.getColor().getValue();
            int now = own;
            for (int i = 0; i < part.length(); i++) {
                if (part.charAt(i) == '\u00a7' && i + 1 < part.length()) {
                    ChatFormatting code = ChatFormatting.getByCode(part.charAt(++i));
                    if (code == ChatFormatting.RESET) now = own;
                    else if (code != null && code.getColor() != null) now = code.getColor();
                    continue;
                }
                text.append(part.charAt(i));
                colours.add(now);
            }
            return Optional.empty();
        }, Style.EMPTY);
        Matcher found = Pattern.compile("(?i)" + Pattern.quote(item)).matcher(text);
        return found.find() ? colours.get(found.start() + item.indexOf(name.toLowerCase(Locale.ROOT))) : 0xFFFFFF;
    }

    static String label(String message, String fallback) {
        Matcher found = LABEL.matcher(Text.plain(message));
        return found.find() ? found.group().strip().toUpperCase(Locale.ROOT) : fallback;
    }

    /** Whether there is a film for this message. It starts now, or after the one that is on. */
    boolean drop(Component message, String player) {
        Film next = filmOf(message, player);
        return start(next, next == null ? "" : label(message.getString(), next.label));
    }

    void told(SackFeed.Told line, boolean menu, UnaryOperator<String> name) {
        Film next = filmOf(line, menu, name);
        start(next, next == null ? "" : next.label);
    }

    boolean playing() {
        return scene != null || !waiting.isEmpty();
    }

    /** Whether this message is about to start one. */
    static boolean starts(Component message, String player) {
        return Eclipse.CONFIG.on("drop_scenes", true) && filmOf(message, player) != null;
    }

    private boolean start(Film next, String label) {
        if (next == null || !Eclipse.CONFIG.on("drop_scenes", true)) return false;
        // The server can tell you twice about the same drop.
        if (next == film || waiting.stream().anyMatch(one -> one.film == next)) return true;
        waiting.add(new Showing(next, label));
        return true;
    }

    void play(Film film, String label) {
        this.film = film;
        scene = film.make.get();
        this.label = label;
        start = System.nanoTime();
        heard = -1;
    }

    private float time() {
        return (System.nanoTime() - start) / 1e9f;
    }

    void tick(Minecraft mc) {
        if (mc.level == null) waiting.clear();
        if (scene == null && !waiting.isEmpty()) {
            Showing next = waiting.remove();
            play(next.film, next.label);
        }
        if (scene == null) return;
        float now = time();
        if (mc.level == null || now >= scene.length()) {
            scene = null;
            film = null;
            return;
        }
        for (DropScene.Cue cue : scene.cues()) {
            if (cue.at() > heard && cue.at() <= now) mc.getSoundManager().play(SimpleSoundInstance.forUI(cue.sound(), cue.pitch(), cue.volume()));
        }
        heard = now;
    }

    void draw(GuiGraphicsExtractor g) {
        if (scene == null) return;
        stage.begin(g.guiWidth(), g.guiHeight());
        scene.draw(stage, label, Math.min(time(), scene.length()));
        stage.draw(g);
    }
}
