package dev.eclipse.live;

import dev.eclipse.Eclipse;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Collectors;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Gui;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.Display;
import net.minecraft.world.entity.Entity;

/** Takes away the big texts of Orion and some of its chat. The waypoint and the profit tracker still read them, because only showing them stops. */
final class OrionTexts {
    static final String KEY = "orion_texts";
    /** Under the name of a star's boss, and under what its next phase is called. */
    private static final Pattern BOSS = Pattern.compile("has woken from the stars|.+ phase [ivx]+ of [ivx]+");

    /** Without a name it is your own, as in "Your star woke Draco". */
    private static final Pattern SPAWNED = Pattern.compile("(?im)^\\s*✦ OPHION(?:! |, THE WORLD SERPENT descends at )(?:\\[[^]]*] ?)*(?:your|(\\w{1,16})\\W?s) (?:constellation woke Ophion|call!)");

    /** What the chat says about the stars and their bosses, by its switch. Rare drops have a message of their own, which stays. */
    private static final Map<String, Pattern> CHAT = Map.of(
        ".sky", Pattern.compile("✦ You read the night sky\\."),
        ".failed", Pattern.compile("(?:✦ )?(?:A starfall needs at least |Stars only fall (?:below|above) Y |Defeat .+ before you read the sky again)"),
        ".next", Pattern.compile("✦ Star \\d+/\\d+ .*away"),
        ".cracks", Pattern.compile("✦ The star cracks open: "),
        ".erupts", Pattern.compile("✦ .+ (?:from the star|star woke .+)!"),
        ".held", Pattern.compile("✦ The star held [\\d,]+x "),
        ".bonus", Pattern.compile("✦ BONUS! .+ also dropped [\\d,]+x "),
        ".defeated", Pattern.compile("✦ You defeated "),
        ".ophion", Pattern.compile("✦ OPHION(?:, THE WORLD SERPENT)?(?: HAS FALLEN| descends at |! .+ woke Ophion)|(?:Anyone with|Only) a [A-Z][a-z]+ Ladon or better can "),
        // shortcut: only the bosses seen so far, add the lines of others when they show up
        ".tips", Pattern.compile("Monsters of myth take only "
            + "|The Lernaean Hydra is shielded by |The Hydra grows |The immortal head rises\\.|A head falls! Sear the stump |You sear the stump shut\\."
            + "|Scorpius\\W? stings stack |Scorpius digs in\\.|Scorpius goes for the kill "
            + "|Asterion raises the Labyrinth\\.|Asterion takes up the bronze guard |From the front he takes |The Labyrinth swallows the light\\."
            + "|Typhon calls the storm\\.|Typhon summons the hurricane\\.|Typhon wakes Etna\\.|Typhon calls his children!|[^:\\[]+ calls its servants\\. It takes "
            + "|Draco takes the sky\\.|Edasich wakes: |Altais wakes: |Thuban, the pole star, wakes |Draco lands!"
            + "|The Nemean Lion\\W?s hide |The Nemean Lion drags you |The Nemean Lion is dragged |Dodge a pounce and it is winded|Antares, the red heart, beats "
            + "|Python of Delphi speaks in prophecy\\.|The Delphic fumes rise\\.|Its spokes now turn on their own"
            + "|The Chimera\\W?s (?:lion|goat|serpent|snake) head |All three heads wake "
            + "|Talos guards Crete\\.|Talos pulls the nail |Stay off him, and strike when the nail glows"));

    private OrionTexts() {}

    private static boolean hidden(String which) {
        return Eclipse.CONFIG.on(KEY, true) && Eclipse.CONFIG.get(KEY + which, "Hidden").equals("Hidden");
    }

    /** Which chat messages are hidden now. */
    static Set<String> chosen() {
        return CHAT.keySet().stream().filter(OrionTexts::hidden).collect(Collectors.toSet());
    }

    /** A message with anything else in it stays. */
    static boolean hides(Set<String> chosen, String message) {
        List<String> lines = chosen.isEmpty() ? List.of() : Text.uncoloured(message).lines().map(String::strip).filter(line -> !line.isEmpty()).toList();
        return !lines.isEmpty() && lines.stream().allMatch(line -> chosen.stream().anyMatch(which -> CHAT.get(which).matcher(line).lookingAt()));
    }

    /** Every frame, so it does not even flash. */
    static void hideTitle(Minecraft mc) {
        if (!(ServerText.read(Gui.class, "title", mc.gui) instanceof Component title)) return;
        String below = ServerText.read(Gui.class, "subtitle", mc.gui) instanceof Component text ? text.getString() : "";
        if (isTitle(title.getString()) && hidden(".title") || isBoss(below) && hidden(".boss") || isOphion(title.getString()) && hidden(".ophion")) mc.gui.clearTitles();
    }

    static boolean isBoss(String below) {
        return BOSS.matcher(Text.clean(below)).matches();
    }

    /** The big text when Ophion comes, and the one when it is dead. */
    static boolean isOphion(String text) {
        return Text.clean(text).strip().matches("ophion(?: slain)?");
    }

    /** "Alex spawned Ophion" for the message that says so, or an empty text. */
    static String spawned(String message, String me) {
        Matcher found = SPAWNED.matcher(Text.uncoloured(message));
        return found.find() ? (found.group(1) == null ? me : found.group(1)) + " spawned Ophion" : "";
    }

    static boolean isTitle(String text) {
        return Text.clean(text).startsWith("constellation");
    }

    private static boolean isHiddenSign(Entity entity) {
        return !Sightings.star(NameTags.text(entity)).isEmpty() && hidden(".sign");
    }

    static boolean shows(Entity entity) {
        return !(entity instanceof Display.TextDisplay) || !isHiddenSign(entity);
    }

    /** Whatever else carries the text can be the star itself, so only its text goes. */
    static void look(Entity entity, EntityRenderState state) {
        if (state.nameTag != null && isHiddenSign(entity)) state.nameTag = null;
    }
}
