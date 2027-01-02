package dev.eclipse.live;

import dev.eclipse.Eclipse;
import java.util.ArrayDeque;
import java.util.EnumMap;
import java.util.EnumSet;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Queue;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Collectors;
import java.util.stream.IntStream;
import java.util.stream.Stream;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

/** Sends a command of yours, or shows a banner, when something of your choice happens. Saved as "Mob dies > Voidgloom > /warp hub" or "Mob dies > Voidgloom > !Well done". */
final class Executables {
    static final String WAIT = "executables.wait";

    enum When {
        CHAT("Chat says", "SLAYER BOSS SLAIN"), SPAWN("Mob appears", "Voidgloom"), DEATH("Mob dies", "Voidgloom"),
        MOB_HEALTH("Mob's health under", "Voidgloom 50% or Zealot 2M"), MOB_NEAR("Mob comes near", "Voidgloom 6 blocks"), MOB_HITS("Mob attacks", "Voidgloom"), MOB_HURT("Mob gets hit", "Voidgloom"),
        MOB_TELEPORTS("Mob teleports", "Voidgloom"), MOB_SAYS("Name tag says", "Voidgloom: Hits"), ENTER("I enter", "Crypts"), LEAVE("I leave", "Crypts"),
        PET("I equip pet", "Golden Dragon"), HOLD("I hold item", "Hyperion"), WEAR("I wear", "Necron Helmet, Necron Boots"), WARDROBE("I use wardrobe slot", "3"), HAVE("I have item", "Summoning Eye"),
        MINE("I mine", "Obsidian, or any"), PROFILE("Profile in use", "mining"), MENU("I open menu", "Auctions"), HEALTH("Health under %", "30"), SIDEBAR("Sidebar says", "Boss slain");

        /** About one mob, seen through its name tag. */
        private static final Set<When> MOBS = EnumSet.of(MOB_HEALTH, MOB_NEAR, MOB_HITS, MOB_HURT, MOB_TELEPORTS, MOB_SAYS);
        /** True or not at any time, so a profile can go with it. */
        static final List<When> LASTING = List.of(WARDROBE, WEAR, HAVE, HOLD, MINE, PET);

        final String label;
        final String example;

        When(String label, String example) {
            this.label = label;
            this.example = example;
        }
    }

    record Rule(When when, String what, String command) {
        /** Null while something is missing. */
        static Rule parse(String saved) {
            int first = saved.indexOf(" > ");
            int last = Math.max(saved.lastIndexOf(" > /"), saved.lastIndexOf(" > " + BANNER));
            if (first < 0 || last <= first) return null;
            for (When when : When.values()) if (when.label.equals(saved.substring(0, first))) return of(when, saved.substring(first + 3, last), saved.substring(last + 3));
            return null;
        }

        static Rule of(When when, String what, String command) {
            String bare = command.strip().replaceFirst("^/", "").strip();
            // Or nobody could tell where it starts.
            if (what.isBlank() || bare.isEmpty() || bare.equals(BANNER) || bare.startsWith(BANNER) && bare.contains(" > ") || when == When.HEALTH && Text.amount(what.replace("%", "")) < 0) return null;
            Rule rule = new Rule(when, what.strip(), bare);
            return (when == When.MOB_HEALTH || when == When.MOB_NEAR || when == When.MOB_SAYS) && rule.mob().more.isEmpty() ? null : rule;
        }

        /** Which mob, and what else there is to know about it. */
        Aim mob() {
            Matcher found = (when == When.MOB_SAYS ? SAYS : NUMBER).matcher(what);
            boolean more = when == When.MOB_HEALTH || when == When.MOB_NEAR || when == When.MOB_SAYS;
            return more && found.matches() ? new Aim(found.group(1).strip().toLowerCase(Locale.ROOT), found.group(2).strip().toLowerCase(Locale.ROOT)) : new Aim(what.toLowerCase(Locale.ROOT), "");
        }

        @Override
        public String toString() {
            return when.label + " > " + what + " > " + typed();
        }

        /** As you type it. */
        String typed() {
            return command.startsWith(BANNER) ? command : "/" + command;
        }

        boolean fits(String text) {
            if (when == When.HEALTH) return Text.amount(text) >= 0 && Text.amount(text) < Text.amount(what.replace("%", ""));
            String wanted = what.toLowerCase(Locale.ROOT);
            String is = Text.uncoloured(text).toLowerCase(Locale.ROOT);
            return switch (when) {
                case WARDROBE, PROFILE -> is.strip().equals(wanted);
                case MINE -> !is.isBlank() && (wanted.equals("any") || is.contains(wanted));
                // All of them.
                case WEAR, HAVE -> Stream.of(wanted.split(",")).map(String::strip).allMatch(is::contains);
                default -> is.contains(wanted);
            };
        }
    }

    record Aim(String mob, String more) {}

    /** Before a text that is for you and not for the server. */
    static final String BANNER = "!";

    private static final Pattern NUMBER = Pattern.compile("(?i)(.+?)[:,]? +(?:under |at |within )?(\\d[\\d.,]*[kmb]?%?)(?: ?(?:m|blocks?|hp|❤))?");
    private static final Pattern SAYS = Pattern.compile("(.+?): *(.+)");

    /** Something with a text, and the mob below it once somebody wants to know when that dies. */
    static final class Known {
        Entity mob;
        boolean dead;
        /** What was true a moment ago. */
        final Set<Rule> is = new HashSet<>();
        double most;
        Vec3 at;

        /** By its tag, such as "7.5B/15B", or what the game knows when that says nothing. Wanted is "50%" or "2m". */
        boolean under(String tag, LivingEntity body, String wanted) {
            String[] parts = tag.split(", ")[0].replace("\u2764", "").split("/");
            double left = tag.isEmpty() ? body == null ? -1 : body.getHealth() : Text.amount(parts[0]);
            if (left < 0) return false;
            most = Math.max(most, tag.isEmpty() ? body.getMaxHealth() : parts.length > 1 ? Text.amount(parts[1]) : left);
            double limit = Text.amount(wanted.replace("%", ""));
            return wanted.endsWith("%") ? left < most * limit / 100 : left < limit;
        }
    }

    /** Between two commands, so the server does not take them for spam. */
    private static final long APART = 500;
    private static final int MOBS_EVERY = 2;
    /** One that vanishes this close to you did not just get too far away. */
    private static final double NEAR = 24;
    /** Nothing walks that far between two looks. */
    private static final double JUMP = 5;

    final PhraseList saved;
    private ChatAlerts alerts;
    private List<String> read;
    private List<Rule> rules = List.of();
    /** Those about mobs, with what they are about. */
    private Map<Rule, Aim> aims = Map.of();
    /** What each of these was a tick ago. */
    private final Map<When, String> before = new EnumMap<>(When.class);
    private final Map<Entity, Known> mobs = new HashMap<>();
    private Object level;
    private final Map<Rule, Long> last = new HashMap<>();
    private final Queue<String> waiting = new ArrayDeque<>();
    private long next;
    private long pause = 3000;
    private int ticks;

    Executables(PhraseList saved) {
        this.saved = saved;
    }

    void read() {
        if (saved.phrases() == read) return;
        read = saved.phrases();
        rules = read.stream().map(Rule::parse).filter(rule -> rule != null).toList();
        aims = rules.stream().filter(rule -> When.MOBS.contains(rule.when)).collect(Collectors.toMap(rule -> rule, Rule::mob, (one, other) -> one));
        // A new one starts with a look, too.
        before.clear();
        level = null;
    }

    /** What a rule about you is compared with. A blank is nothing of the kind, and an empty text that nobody knows. */
    static String now(When when, Minecraft mc) {
        return switch (when) {
            case ENTER, LEAVE -> Widget.INFO.area();
            case PET -> Widget.pet().replaceFirst("^\\[Lvl \\d+] *", "");
            case HEALTH -> Widget.healthLeft(mc);
            case SIDEBAR -> Widget.INFO.sidebar();
            case HOLD -> " " + mc.player.getMainHandItem().getHoverName().getString();
            case MENU -> " " + (mc.screen == null ? "" : mc.screen.getTitle().getString());
            case WEAR -> " " + Stream.of(EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET, EquipmentSlot.OFFHAND).map(slot -> mc.player.getItemBySlot(slot)).filter(stack -> !stack.isEmpty()).map(stack -> stack.getHoverName().getString()).collect(Collectors.joining("\n"));
            case HAVE -> " " + IntStream.range(0, 36).mapToObj(mc.player.getInventory()::getItem).filter(stack -> !stack.isEmpty()).map(stack -> stack.getHoverName().getString()).collect(Collectors.joining("\n"));
            case WARDROBE -> " " + WardrobeSets.number(mc);
            case PROFILE -> " " + Eclipse.CONFIG.get(Profiles.USED, Profiles.ELSEWHERE);
            case MINE -> " " + mined(mc);
            default -> "";
        };
    }

    /** The block you are breaking. With the right tool it can break so fast that the game never starts to. */
    private static String mined(Minecraft mc) {
        if (mc.screen != null || !mc.options.keyAttack.isDown() || !(mc.hitResult instanceof BlockHitResult hit) || hit.getType() == HitResult.Type.MISS) return "";
        Runes.Kind held = Runes.Kind.of(mc.player.getMainHandItem());
        return mc.gameMode.isDestroying() || held == Runes.Kind.PICKAXE || held == Runes.Kind.DRILL ? mc.level.getBlockState(hit.getBlockPos()).getBlock().getName().getString() : "";
    }

    void tick(Minecraft mc, ChatAlerts alerts, long now) {
        this.alerts = alerts;
        read();
        pause = (long) (Math.max(1, Settings.number(WAIT, 3)) * 1000);
        if (mc.player == null || mc.level == null || rules.isEmpty()) {
            before.clear();
            mobs.clear();
            level = null;
            waiting.clear();
            return;
        }
        for (When when : When.values()) if (rules.stream().anyMatch(rule -> rule.when == when)) turned(when, now(when, mc), now);
        if (ticks++ % MOBS_EVERY == 0 && (!aims.isEmpty() || rules.stream().anyMatch(rule -> rule.when == When.SPAWN || rule.when == When.DEATH))) mobs(mc, now);
        if (waiting.isEmpty() || now < next) return;
        next = now + APART;
        mc.player.connection.sendCommand(waiting.remove());
    }

    void chat(String text, long now) {
        for (Rule rule : rules) if (rule.when == When.CHAT && rule.fits(text)) run(rule, now);
    }

    /** Runs what starts to fit now, and for leaving what stops to. The first look only remembers, and so does nothing after a live update. */
    void turned(When when, String text, long now) {
        // Between two servers, the sidebar is gone for a moment.
        if (text.isEmpty()) return;
        String old = before.put(when, text);
        if (old == null || old.equals(text)) return;
        for (Rule rule : rules) if (rule.when == when && rule.fits(old) != rule.fits(text) && rule.fits(text) == (when != When.LEAVE)) run(rule, now);
    }

    private void mobs(Minecraft mc, long now) {
        boolean first = level != mc.level;
        // What is there when you arrive has not just appeared.
        if (first) mobs.clear();
        level = mc.level;
        mobs.entrySet().removeIf(known -> {
            Known it = known.getValue();
            Entity mob = it.mob == null ? known.getKey() : it.mob;
            if (!it.dead && (mob.isRemoved() || mob instanceof LivingEntity body && body.isDeadOrDying())) {
                it.dead = true;
                if (mob.distanceToSqr(mc.player) < NEAR * NEAR) for (Rule rule : rules) if (rule.when == When.DEATH && rule.fits(NameTags.text(known.getKey()))) run(rule, now);
            }
            return known.getKey().isRemoved();
        });
        for (Entity entity : mc.level.entitiesForRendering()) {
            // Players could be called anything, and SkyBlock's mobs that look like players have their name on a stand.
            String text = entity instanceof Player ? "" : NameTags.text(entity);
            if (text.isEmpty()) continue;
            boolean seen = mobs.containsKey(entity);
            Known known = mobs.computeIfAbsent(entity, key -> new Known());
            for (Rule rule : rules) {
                if (rule.when == When.SPAWN && !seen && !first && rule.fits(text)) run(rule, now);
                if (rule.when == When.DEATH && known.mob == null && rule.fits(text)) known.mob = NameTags.mob(entity, other -> other != mc.player);
            }
            if (!aims.isEmpty()) about(mc, entity, text, known, first, now);
        }
    }

    /** What the mob below this tag does. Only close to you, because others fight the same ones. */
    private void about(Minecraft mc, Entity tag, String text, Known known, boolean first, long now) {
        String name = text.toLowerCase(Locale.ROOT);
        List<Rule> fits = aims.keySet().stream().filter(rule -> name.contains(aims.get(rule).mob)).toList();
        if (fits.isEmpty() || tag.distanceToSqr(mc.player) > NEAR * NEAR) return;
        Entity mob = NameTags.mob(tag, other -> other != mc.player);
        if (mob == null) return;
        LivingEntity body = mob instanceof LivingEntity living ? living : null;
        boolean jumped = known.at != null && known.at.distanceToSqr(mob.position()) > JUMP * JUMP;
        known.at = mob.position();
        for (Rule rule : fits) {
            String more = aims.get(rule).more;
            boolean is = switch (rule.when) {
                case MOB_HEALTH -> {
                    String health = SlayerBoss.health(text);
                    yield known.under(health.isEmpty() ? SlayerBoss.health(mob) : health, body, more);
                }
                case MOB_NEAR -> mob.distanceTo(mc.player) <= Text.amount(more.replaceAll("[a-z%]", ""));
                case MOB_HITS -> body != null && body.swinging;
                case MOB_HURT -> body != null && body.hurtTime > 0;
                case MOB_TELEPORTS -> jumped;
                default -> name.contains(more);
            };
            if (!is) known.is.remove(rule);
            else if (known.is.add(rule) && !first) run(rule, now);
        }
    }

    /** With a pause, or the answer to a command could set it off again and again. */
    private void run(Rule rule, long now) {
        Long then = last.get(rule);
        if (then != null && now - then < pause) return;
        last.put(rule, now);
        if (!rule.command.startsWith(BANNER)) {
            waiting.add(rule.command);
            return;
        }
        if (alerts == null) return;
        alerts.show(Component.literal(rule.command.substring(BANNER.length()).strip()).withColor(0xFFAA00));
        ChatAlerts.play(Minecraft.getInstance(), "executables.sound", "Bell");
    }

    /** What is about to be sent, without a slash. */
    List<String> waiting() {
        return List.copyOf(waiting);
    }
}
