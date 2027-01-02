package dev.eclipse.live;

import dev.eclipse.Eclipse;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.regex.Pattern;
import java.util.stream.Collectors;
import java.util.stream.Stream;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;

/** Outlines the mobs whose name is on your list and the minibosses of your slayer quest, as long as you could see them yourself. */
final class MarkedMobs {
    static final String MINIBOSSES = "minibosses";
    private static final int EVERY = 5;
    /** The last three are those of the Voidbound boss itself. */
    static final List<String> MINIBOSS_NAMES = List.of("Deformed Revenant", "Revenant Sycophant", "Revenant Champion", "Voidling Devotee", "Voidling Radical", "Voidcrazed Maniac", "Pack Enforcer", "Sven Follower", "Sven Alpha", "Duskfang Stalker", "Voidscale Reaper",
        "Abyssal Reflection", "Abyssal Wraith", "Wraith Harbinger");
    private static final Pattern MINIBOSS = Pattern.compile(MINIBOSS_NAMES.stream()
        // The Rift writes names backwards.
        .flatMap(name -> Stream.of(name, RiftNames.backwards(name))).map(name -> name.replace(" ", "\\W+")).collect(Collectors.joining("|")), Pattern.CASE_INSENSITIVE);
    /** What the chat said has come, for those that are not in the list. */
    static final Set<String> APPEARED = new HashSet<>();

    /** "[Lv260] Sven Follower", but not the "[Lvl 100] Wolf" of a pet, which can have a player's name. */
    private static final Pattern TAG = Pattern.compile("\\[Lv ?\\d|\\d+ ?vL\\[");
    private static final int REPORTED = 12;
    /** What was found at the last minibosses, for "Copy server text". */
    private static List<String> last = List.of();

    final PhraseList names = new PhraseList("marked_mobs");
    private Map<Entity, Integer> marked = Map.of();
    private List<Entity> minibosses = List.of();
    private int colour;
    private int ticks;

    void tick(Minecraft mc) {
        if (ticks++ % EVERY != 0) return;
        marked = new HashMap<>();
        minibosses = new ArrayList<>();
        HealthBars.minibosses = List.of();
        boolean on = Eclipse.CONFIG.on(MINIBOSSES, true);
        boolean quest = on && !SlayerTimer.name(Widget.INFO.sidebar()).isEmpty();
        if (mc.level == null || mc.player == null || names.phrases().isEmpty() && !on) return;
        List<String> report = new ArrayList<>();
        Map<Entity, HealthBars.Bar> bars = new HashMap<>();
        colour = 0xFF000000 | Shade.named(Eclipse.CONFIG.get(MINIBOSSES + ".colour", "Red")).from;
        for (Entity entity : mc.level.entitiesForRendering()) {
            // Players could be called anything, and SkyBlock's mobs that look like players have their name on a stand.
            if (entity instanceof Player) continue;
            String text = NameTags.text(entity);
            boolean miniboss = on && isMiniboss(text) || quest && hasAppeared(text);
            boolean named = names.in(text);
            if (!miniboss && !named) continue;
            Entity mob = body(mc, entity);
            if (miniboss && report.size() < REPORTED) report.add(describe(mc, entity, text, mob));
            // The outline shows through walls.
            if (mob == null || !MobBoxes.sees(mc, mob)) continue;
            marked.put(mob, named ? 0xFF66CCFF : colour);
            if (!miniboss) continue;
            minibosses.add(mob);
            String health = SlayerBoss.health(text);
            if (!health.isEmpty()) bars.put(mob, HealthBars.of(name(text), health, 0, ", " + Math.round(mob.distanceTo(mc.player)) + "m"));
        }
        if (!report.isEmpty()) last = report;
        if (Eclipse.CONFIG.get(HealthBars.MINIBOSSES, "On").equals("On")) HealthBars.minibosses = bars.entrySet().stream().sorted(Comparator.comparingDouble(bar -> bar.getKey().distanceTo(mc.player))).map(Map.Entry::getValue).toList();
    }

    /** Servers can have an unseen mob below the one you see. */
    private static Entity body(Minecraft mc, Entity tag) {
        Entity seen = NameTags.mob(tag, other -> other != mc.player && !other.isInvisible());
        return seen != null ? seen : NameTags.mob(tag, other -> other != mc.player);
    }

    private static String describe(Minecraft mc, Entity tag, String text, Entity mob) {
        return tag.getType().toShortString() + " \"" + text.replace("\n", " | ") + "\"" + (tag.getVehicle() == null ? "" : " on " + tag.getVehicle().getType().toShortString()) + ", "
            + (mob == null ? "no mob" : mob.getType().toShortString() + " " + Math.round(mob.distanceTo(mc.player)) + "m away" + (mob.isInvisible() ? ", invisible" : "") + (MobBoxes.sees(mc, mob) ? ", seen" : ", behind something"));
    }

    /** Why a miniboss is marked or not. */
    static List<String> report(Minecraft mc) {
        List<String> lines = new ArrayList<>();
        lines.add("Slayer minibosses " + (Eclipse.CONFIG.on(MINIBOSSES, true) ? "On" : "Off") + ", line " + Eclipse.CONFIG.get(MINIBOSSES + ".line", "On") + ", hitbox " + Eclipse.CONFIG.get(MINIBOSSES + ".hitbox", "On") + ", quest \"" + SlayerTimer.name(Widget.INFO.sidebar()) + "\"");
        last.forEach(line -> lines.add("Last miniboss: " + line));
        if (mc.level == null || mc.player == null) return lines;
        for (Entity entity : mc.level.entitiesForRendering()) {
            String text = entity instanceof Player ? "" : NameTags.text(entity);
            if (lines.size() < 2 * REPORTED && TAG.matcher(text).find()) lines.add(describe(mc, entity, text, body(mc, entity)));
        }
        return lines;
    }

    /** The name alone out of "[Lv260] Sven Follower 1.2M", or empty when it is no mob's. */
    static String bare(String text) {
        if (!TAG.matcher(text).find() && SlayerBoss.health(text).isEmpty()) return "";
        return Text.plain(text.lines().findFirst().orElse("")).replaceFirst("^.*?\\[Lv ?\\d+] *", "").replaceFirst("\\d.*", "").replaceAll("^[^A-Za-z]+|[^A-Za-z]+$", "");
    }

    static boolean isMiniboss(String text) {
        return !text.isEmpty() && MINIBOSS.matcher(text).find();
    }

    /** "Sven Follower" out of "[Lv260] Sven Follower" and its health. */
    static String name(String text) {
        var found = MINIBOSS.matcher(text);
        return found.find() ? found.group() : APPEARED.stream().filter(text::contains).findFirst().orElse("Miniboss");
    }

    private static boolean hasAppeared(String text) {
        return !text.isEmpty() && APPEARED.stream().anyMatch(name -> text.contains(name) || text.contains(RiftNames.backwards(name)));
    }

    void draw(Minecraft mc) {
        if (minibosses.isEmpty() || !MobBoxes.marks(MINIBOSSES)) return;
        try (var drawing = mc.levelRenderer.collectPerFrameGizmos()) {
            for (Entity miniboss : minibosses) MobBoxes.mark(mc, miniboss, MINIBOSSES, colour);
        }
    }

    void look(Entity entity, EntityRenderState state) {
        Integer colour = marked.get(entity);
        if (colour != null) state.outlineColor = colour;
    }
}
