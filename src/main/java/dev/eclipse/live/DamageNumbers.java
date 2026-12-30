package dev.eclipse.live;

import dev.eclipse.Eclipse;
import java.util.Collections;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.Set;
import java.util.WeakHashMap;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.chat.Style;
import net.minecraft.network.chat.TextColor;
import net.minecraft.world.entity.Display;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.decoration.ArmorStand;

/** Shortens or hides the floating numbers the server shows for each hit. Only what you see changes. */
final class DamageNumbers {
    private static final Pattern HIT = Pattern.compile("([✧✯]?)(\\d{1,3}(?:,\\d{3})+|\\d{4,18})([✧✯]?)([^\\w\\s]*)");
    /** Any size, for hiding them. */
    private static final Pattern NUMBER = Pattern.compile("([✧✯]?)\\d[\\d,.]*([✧✯]?)[^\\w\\s]*");
    static final String SHOW = "damage_numbers.show";
    static final String STYLE = "damage_numbers.style";
    static final String CRITS = "damage_numbers.only_crits";
    /** What 12,345,678 becomes. */
    static final List<String> STYLES = List.of("12.3M", "12M", "12.34M", "12.345M", "12.3m", "12M 345k");
    /** A hit gets its text as it appears. Anything older that reads as a number belongs to the world. */
    private static final int FRESH = 5;
    /** Those that are not drawn. */
    private static final Set<Entity> HIDDEN = Collections.newSetFromMap(new WeakHashMap<>());
    private static final String[] UNITS = {"", "k", "M", "B", "T", "Q"};

    void tick(Minecraft mc) {
        String show = show();
        boolean shorten = show.equals("Short");
        boolean count = mc.player != null && Widget.DPS.shown();
        if (mc.level == null || !shorten && !hides(show) && !count) return;
        double range = Settings.number("hud.dps.range", 10);
        String style = Eclipse.CONFIG.get(STYLE, STYLES.getFirst());
        Shade crit = Shade.named(Eclipse.CONFIG.get("damage_numbers.crit", ""));
        for (var entity : mc.level.entitiesForRendering()) {
            if (!(entity instanceof ArmorStand || entity instanceof Display.TextDisplay) || entity.tickCount > FRESH) continue;
            Component name = NameTags.get(entity);
            if (name == null) continue;
            if (count && entity.distanceTo(mc.player) <= range && damage(name.getString()) instanceof Long damage) Widget.FIGHT.hit(entity.getId(), damage, System.nanoTime() / 1_000_000);
            if (hidden(show, onlyCrits(), name.getString())) {
                HIDDEN.add(entity);
                continue;
            }
            Component shorter = shorten ? shorten(name, crit, style) : null;
            if (shorter != null) NameTags.set(entity, shorter);
        }
    }

    private static String show() {
        return Eclipse.CONFIG.on("damage_numbers", true) ? Eclipse.CONFIG.get(SHOW, "Short") : "Original";
    }

    private static boolean onlyCrits() {
        return Eclipse.CONFIG.on("damage_numbers", true) && Eclipse.CONFIG.get(CRITS, "Off").equals("On");
    }

    private static boolean hides(String show) {
        return show.equals("Hidden") || onlyCrits();
    }

    /** Asked in every frame, so that a new one does not flash before the next tick. */
    static boolean shows(Entity entity) {
        if (!(entity instanceof ArmorStand || entity instanceof Display.TextDisplay)) return true;
        String show = show();
        return !hides(show) || !HIDDEN.contains(entity) && (entity.tickCount > FRESH || !hidden(show, onlyCrits(), NameTags.text(entity)));
    }

    static boolean hidden(String show, boolean onlyCrits, String name) {
        if (!show.equals("Hidden") && !onlyCrits) return false;
        Matcher hit = NUMBER.matcher(Text.uncoloured(name).strip());
        return hit.matches() && (show.equals("Hidden") || hit.group(1).isEmpty() && hit.group(2).isEmpty());
    }

    /** Or null when this is not a hit. */
    static Long damage(String name) {
        Matcher hit = HIT.matcher(Text.uncoloured(name));
        return hit.matches() ? Long.valueOf(hit.group(2).replace(",", "")) : null;
    }

    /** The shorter name, or null when this is not a hit worth shortening. */
    static Component shorten(Component name, Shade crit, String style) {
        Matcher hit = HIT.matcher(Text.uncoloured(name.getString()));
        if (!hit.matches()) return null;
        String number = compact(Long.parseLong(hit.group(2).replace(",", "")), style);
        if (!hit.group(1).isEmpty()) return fade(hit.group(1) + number + hit.group(3) + hit.group(4), crit);
        // Keeps the server's colour, which can tell fire or poison from a normal hit.
        TextColor colour = name.toFlatList().stream().map(part -> part.getStyle().getColor()).filter(Objects::nonNull).findFirst().orElse(null);
        return Component.literal(number + hit.group(3) + hit.group(4)).withStyle(Style.EMPTY.withColor(colour));
    }

    /** In one of STYLES. Rounds down like the usual one. */
    static String compact(long value, String style) {
        int unit = value < 1000 ? 0 : (String.valueOf(value).length() - 1) / 3;
        if (unit == 0 || unit >= UNITS.length) return compact(value);
        long scale = 1;
        for (int i = 0; i < unit; i++) scale *= 1000;
        String whole = value / scale + "";
        String rest = "%03d".formatted(value / (scale / 1000) % 1000);
        if (style.equals("12M 345k")) return whole + UNITS[unit] + (rest.equals("000") ? "" : " " + Integer.parseInt(rest) + UNITS[unit - 1]);
        int digits = switch (style) {
            case "12M" -> 0;
            case "12.34M" -> 2;
            case "12.345M" -> 3;
            default -> 1;
        };
        String tail = rest.substring(0, digits).replaceFirst("0+$", "");
        String unitName = style.equals("12.3m") ? UNITS[unit].toLowerCase(Locale.ROOT) : UNITS[unit];
        return whole + (tail.isEmpty() ? "" : "." + tail) + unitName;
    }

    /** Rounds down, so 999,999 stays 999.9k. */
    static String compact(long value) {
        int unit = 0;
        long scale = 1;
        while (unit < UNITS.length - 1 && value / scale >= 1000) {
            scale *= 1000;
            unit++;
        }
        long tenth = unit == 0 ? 0 : value / (scale / 10) % 10;
        return value / scale + (tenth == 0 ? "" : "." + tenth) + UNITS[unit];
    }

    private static Component fade(String text, Shade crit) {
        MutableComponent faded = Component.empty();
        for (int i = 0; i < text.length(); i++) {
            float at = (float) i / Math.max(1, text.length() - 1);
            int colour = 0;
            for (int shift = 16; shift >= 0; shift -= 8) {
                int from = crit.from >> shift & 0xFF;
                colour |= Math.round(from + ((crit.to >> shift & 0xFF) - from) * at) << shift;
            }
            faded.append(Component.literal(text.substring(i, i + 1)).withStyle(Style.EMPTY.withColor(colour).withBold(true)));
        }
        return faded;
    }
}
