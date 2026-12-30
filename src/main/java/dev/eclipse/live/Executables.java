package dev.eclipse.live;

import java.util.ArrayDeque;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Queue;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;

/** Sends a command of yours when something of your choice happens. Saved as "Mob dies > Voidgloom > /warp hub". */
final class Executables {
    static final String WAIT = "executables.wait";

    enum When {
        CHAT("Chat says", "SLAYER BOSS SLAIN"), SPAWN("Mob appears", "Voidgloom"), DEATH("Mob dies", "Voidgloom"), ENTER("I enter", "Crypts"), LEAVE("I leave", "Crypts"),
        PET("I equip pet", "Golden Dragon"), HOLD("I hold item", "Hyperion"), MENU("I open menu", "Auctions"), HEALTH("Health under %", "30"), SIDEBAR("Sidebar says", "Boss slain");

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
            int last = saved.lastIndexOf(" > /");
            if (first < 0 || last <= first) return null;
            for (When when : When.values()) if (when.label.equals(saved.substring(0, first))) return of(when, saved.substring(first + 3, last), saved.substring(last + 3));
            return null;
        }

        static Rule of(When when, String what, String command) {
            String bare = command.strip().replaceFirst("^/", "").strip();
            return what.isBlank() || bare.isEmpty() || when == When.HEALTH && Text.amount(what.replace("%", "")) < 0 ? null : new Rule(when, what.strip(), bare);
        }

        @Override
        public String toString() {
            return when.label + " > " + what + " > /" + command;
        }

        boolean fits(String text) {
            if (when == When.HEALTH) return Text.amount(text) >= 0 && Text.amount(text) < Text.amount(what.replace("%", ""));
            return Text.uncoloured(text).toLowerCase(Locale.ROOT).contains(what.toLowerCase(Locale.ROOT));
        }
    }

    /** Something with a text, and the mob below it once somebody wants to know when that dies. */
    private static final class Known {
        Entity mob;
        boolean dead;
    }

    /** Between two commands, so the server does not take them for spam. */
    private static final long APART = 500;
    private static final int MOBS_EVERY = 2;
    /** One that vanishes this close to you did not just get too far away. */
    private static final double NEAR = 24;

    final PhraseList saved;
    private List<String> read;
    private List<Rule> rules = List.of();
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
    }

    void tick(Minecraft mc, long now) {
        read();
        pause = (long) (Math.max(1, Settings.number(WAIT, 3)) * 1000);
        if (mc.player == null || mc.level == null || rules.isEmpty()) {
            before.clear();
            mobs.clear();
            level = null;
            waiting.clear();
            return;
        }
        turned(When.ENTER, Widget.INFO.area(), now);
        turned(When.LEAVE, Widget.INFO.area(), now);
        turned(When.PET, Widget.pet().replaceFirst("^\\[Lvl \\d+] *", ""), now);
        turned(When.HEALTH, Widget.healthLeft(mc), now);
        turned(When.SIDEBAR, Widget.INFO.sidebar(), now);
        // Not empty, because no item and no menu are something else than not knowing it yet.
        turned(When.HOLD, " " + mc.player.getMainHandItem().getHoverName().getString(), now);
        turned(When.MENU, " " + (mc.screen == null ? "" : mc.screen.getTitle().getString()), now);
        if (ticks++ % MOBS_EVERY == 0 && rules.stream().anyMatch(rule -> rule.when == When.SPAWN || rule.when == When.DEATH)) mobs(mc, now);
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
        }
    }

    /** With a pause, or the answer to a command could set it off again and again. */
    private void run(Rule rule, long now) {
        Long then = last.get(rule);
        if (then != null && now - then < pause) return;
        last.put(rule, now);
        waiting.add(rule.command);
    }

    /** What is about to be sent, without a slash. */
    List<String> waiting() {
        return List.copyOf(waiting);
    }
}
