package dev.eclipse.live;

import dev.eclipse.Eclipse;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;

/** When the ability of your pickaxe or drill is ready again, from what the server says. All your mining tools share it. */
final class MiningAbility {
    /** For a tool that does not say how long it takes. */
    private static final long USUAL = 108_000;
    private static final Set<String> NAMES = Set.of("pickaxe ability", "drill ability", "mining ability", "mining speed boost", "pickobulus", "maniac miner", "vein seeker", "gemstone infusion", "void infusion");
    private static final String KIND = "(?: (?:pickaxe|drill|mining) ability)?";
    private static final String TIME = "((?:\\d{1,3} ?m\\w*,? ?)?(?:\\d{1,5}(?:\\.\\d+)? ?s\\w*)?)";
    private static final Pattern LENGTH = Pattern.compile("(?:(\\d+) ?m\\w*,? ?)?(?:([\\d.]+) ?s\\w*)?");
    private static final Pattern PICKED = Pattern.compile("selected (.+?) as your (?:pickaxe|drill|mining) ability.*");
    private static final Pattern USED = Pattern.compile("you (?:used|activated) (?:your )?(.+?)" + KIND + "(?:[!.:(].*)?");
    private static final Pattern ACTIVE = Pattern.compile("wait for your active (?:pickaxe|drill|mining) ability to end.*");
    private static final Pattern WAIT = Pattern.compile("(?:your |this |the )?(.+?)" + KIND + " (?:(?:is )?(?:still )?on cooldown(?: for)?|(?:will be |is )?ready in):? " + TIME + "(?:[^\\w].*)?");
    private static final Pattern READY = Pattern.compile("(?:your |the )?(.+?)" + KIND + " (?:is (?:now )?(?:ready|available)(?: to use)?(?: again)?|has (?:recharged|cooled down))[!.]?");
    private static final Pattern HEADER = Pattern.compile("(?:(?:item|pickaxe|drill|mining) )?ability: (.+?)(?:\\s+\\W?right click.*)?");
    private static final Pattern COOLDOWN = Pattern.compile("(?:(?:pickaxe |drill |mining )?ability )?cooldown:? " + TIME + ".*");

    private String picked = "";
    private long ends;
    private boolean guessed;
    private boolean waiting;

    void chat(Minecraft mc, String line, long now) {
        ItemStack held = mc.player.getMainHandItem();
        boolean tool = MiningSpread.isTool(held);
        chat(line, now, tool ? of(held) : null, tool);
    }

    void chat(String text, long now, Cooldowns.Ability held, boolean tool) {
        String line = text.strip().toLowerCase(Locale.ROOT);
        Matcher found = PICKED.matcher(line);
        if (found.matches()) picked = found.group(1);
        else if ((found = USED.matcher(line)).matches()) {
            if (known(found.group(1), held)) start(now, held);
        } else if (ACTIVE.matcher(line).matches()) {
            // It was used while nobody was looking. More clicks do not start it again.
            if (left(now) == 0) start(now, held);
        } else if ((found = WAIT.matcher(line)).matches()) {
            long left = millis(found.group(2));
            if (left == 0 || !known(found.group(1), held) && !(tool && found.group(1).equals("ability"))) return;
            ends = now + left;
            guessed = false;
            waiting = true;
        } else if ((found = READY.matcher(line)).matches() && known(found.group(1), held)) ends = now;
    }

    private void start(long now, Cooldowns.Ability held) {
        ends = now + (held == null ? USUAL : held.millis());
        guessed = held == null;
        waiting = true;
    }

    private boolean known(String name, Cooldowns.Ability held) {
        return NAMES.contains(name) || name.equals(picked) || held != null && name.equals(held.name());
    }

    long left(long now) {
        return waiting ? Math.max(0, ends - now) : 0;
    }

    /** "ready", or how long it takes, with a ~ when that is a guess. */
    String text(long now) {
        long left = left(now);
        return left == 0 ? "§aready" : "§6" + (guessed ? "~" : "") + (left < 60_000 ? (left + 999) / 1000 + "s" : "%dm %02ds".formatted((left + 999) / 60_000, (left + 999) / 1000 % 60));
    }

    /** True once, when it is ready again. */
    boolean done(long now) {
        if (!waiting || ends > now) return false;
        waiting = false;
        return true;
    }

    void tick(Minecraft mc, long now, ChatAlerts alerts) {
        if (!done(now) || !Widget.DRILL.shown() || Eclipse.CONFIG.get("hud.drill.alert", "On").equals("Off")) return;
        alerts.show(Component.literal("Mining ability ready").withColor(0x55FFFF));
        ChatAlerts.play(mc, "hud.drill.sound", "Bell");
    }

    // Asked for every tick, and the server replaces a stack when it changes.
    private static ItemStack asked;
    private static Cooldowns.Ability known;

    static Cooldowns.Ability of(ItemStack tool) {
        if (tool != asked) {
            asked = tool;
            known = read(Lore.of(tool));
        }
        return known;
    }

    /** The ability a description gives a cooldown, or null. */
    static Cooldowns.Ability read(List<String> lore) {
        String name = "";
        for (String text : lore) {
            String line = text.toLowerCase(Locale.ROOT);
            Matcher header = HEADER.matcher(line);
            if (header.matches()) name = header.group(1);
            Matcher cooldown = COOLDOWN.matcher(line);
            // Filling the tank has a cooldown of its own.
            if (!cooldown.matches() || name.equals("refuel") || name.endsWith("sneak")) continue;
            long millis = millis(cooldown.group(1));
            if (millis > 0) return new Cooldowns.Ability(name, millis);
        }
        return null;
    }

    private static long millis(String time) {
        Matcher found = LENGTH.matcher(time);
        if (!found.lookingAt()) return 0;
        return (found.group(1) == null ? 0 : Long.parseLong(found.group(1)) * 60_000) + (found.group(2) == null ? 0 : Math.round(Text.amount(found.group(2)) * 1000));
    }
}
