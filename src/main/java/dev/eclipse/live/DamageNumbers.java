package dev.eclipse.live;

import dev.eclipse.Eclipse;
import java.util.Objects;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.chat.Style;
import net.minecraft.network.chat.TextColor;
import net.minecraft.world.entity.Display;
import net.minecraft.world.entity.decoration.ArmorStand;

/** Shortens the floating numbers the server shows for each hit. Only the text you see changes. */
final class DamageNumbers {
    private static final Pattern HIT = Pattern.compile("([✧✯]?)(\\d{1,3}(?:,\\d{3})+|\\d{4,18})([✧✯]?)([^\\w\\s]*)");
    private static final String[] UNITS = {"", "k", "M", "B", "T", "Q"};

    void tick(Minecraft mc) {
        boolean shorten = Eclipse.CONFIG.on("damage_numbers", true);
        boolean count = mc.player != null && Widget.DPS.shown();
        if (mc.level == null || !shorten && !count) return;
        double range = Eclipse.CONFIG.number("hud.dps.range", 10);
        Shade crit = Shade.named(Eclipse.CONFIG.get("damage_numbers.crit", ""));
        for (var entity : mc.level.entitiesForRendering()) {
            // Hits get their name as they appear, so older ones need no look.
            if (!(entity instanceof ArmorStand || entity instanceof Display.TextDisplay) || entity.tickCount > 5) continue;
            Component name = NameTags.get(entity);
            if (name == null) continue;
            if (count && entity.distanceTo(mc.player) <= range && damage(name.getString()) instanceof Long damage) Widget.FIGHT.hit(entity.getId(), damage, System.nanoTime() / 1_000_000);
            Component shorter = shorten ? shorten(name, crit) : null;
            if (shorter != null) NameTags.set(entity, shorter);
        }
    }

    /** Or null when this is not a hit. */
    static Long damage(String name) {
        Matcher hit = HIT.matcher(Text.uncoloured(name));
        return hit.matches() ? Long.valueOf(hit.group(2).replace(",", "")) : null;
    }

    /** The shorter name, or null when this is not a hit worth shortening. */
    static Component shorten(Component name, Shade crit) {
        Matcher hit = HIT.matcher(Text.uncoloured(name.getString()));
        if (!hit.matches()) return null;
        String number = compact(Long.parseLong(hit.group(2).replace(",", "")));
        if (!hit.group(1).isEmpty()) return fade(hit.group(1) + number + hit.group(3) + hit.group(4), crit);
        // Keeps the server's colour, which can tell fire or poison from a normal hit.
        TextColor colour = name.toFlatList().stream().map(part -> part.getStyle().getColor()).filter(Objects::nonNull).findFirst().orElse(null);
        return Component.literal(number + hit.group(3) + hit.group(4)).withStyle(Style.EMPTY.withColor(colour));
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
