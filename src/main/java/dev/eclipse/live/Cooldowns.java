package dev.eclipse.live;

import dev.eclipse.Eclipse;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.WeakHashMap;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Collectors;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.item.ItemStack;

/** Counts down right-click abilities, reading name and length from the held item's own description. */
final class Cooldowns {
    record Ability(String name, long millis) {}

    private static final Pattern NAME = Pattern.compile("(?i)(?:item )?ability: (.+?)\\s+right click");
    private static final Pattern LENGTH = Pattern.compile("(?i)cooldown: (?:(\\d{1,4})m ?)?(?:(\\d{1,6}(?:\\.\\d+)?)s)?");

    private static final Pattern WAIT = Pattern.compile("(?i)on cooldown for ([\\d.]{1,9})s");
    /** An answer of the server is about the click just before it. */
    private static final long ANSWER = 1500;

    private boolean clicked;
    private String last;
    private long lastAt;
    private final Map<String, Long> ends = new LinkedHashMap<>();
    /** The server replaces a stack when it changes, so what was read stays right. */
    private final Map<ItemStack, Optional<Ability>> known = new WeakHashMap<>();

    /** Before the game uses up the clicks, because one can be shorter than a tick. */
    void beforeKeys(Minecraft mc) {
        clicked = mc.options.keyUse.isDown() || (int) ServerText.read(KeyMapping.class, "clickCount", mc.options.keyUse) > 0;
    }

    void tick(Minecraft mc) {
        boolean used = clicked;
        clicked = false;
        long now = System.nanoTime() / 1_000_000;
        if (ends.values().removeIf(end -> end <= now) && mc.player != null) ChatAlerts.play(mc, "cooldowns.sound", "Off");
        if (mc.player == null || !used) return;
        Ability ability = of(mc.player.getMainHandItem());
        if (ability == null) return;
        // The key is still down, and this is the same click.
        if (ends.putIfAbsent(ability.name, now + ability.millis) == null) lastAt = now;
        last = ability.name;
    }

    private Ability of(ItemStack stack) {
        return known.computeIfAbsent(stack, item -> {
            var lore = item.get(DataComponents.LORE);
            return Optional.ofNullable(lore == null ? null : parse(lore.lines().stream().map(line -> Text.plain(line.getString())).toList()));
        }).orElse(null);
    }

    /** A shade over the item that sinks until it is ready, and the seconds. */
    void drawHotbar(GuiGraphicsExtractor g, Minecraft mc) {
        if (ends.isEmpty() || mc.player == null || mc.player.isSpectator() || !Eclipse.CONFIG.on("hotbar_cooldowns", false)) return;
        long now = System.nanoTime() / 1_000_000;
        for (int slot = 0; slot < 9; slot++) {
            ItemStack stack = mc.player.getInventory().getItem(slot);
            Ability ability = stack.isEmpty() ? null : of(stack);
            Long end = ability == null ? null : ends.get(ability.name);
            if (end == null || end <= now) continue;
            int x = g.guiWidth() / 2 - 88 + slot * 20;
            int y = g.guiHeight() - 19;
            g.fill(x, y + 16 - (int) Math.ceil(16.0 * Math.min(1, (double) (end - now) / ability.millis)), x + 16, y + 16, 0xA0000000);
            String left = left(end - now);
            g.text(mc.font, left, x + 8 - mc.font.width(left) / 2, y + 4, 0xFFFFFFFF);
        }
    }

    /** "0.4", "12" or "3m", because a slot has no room for more. */
    static String left(long millis) {
        return millis < 1000 ? "%.1f".formatted(millis / 1000.0) : millis < 100_000 ? String.valueOf((millis + 999) / 1000) : (millis + 59_999) / 60_000 + "m";
    }

    /** The server says when the ability did not happen. */
    void chat(String line, long now) {
        if (last == null || now - lastAt > ANSWER) return;
        Matcher wait = WAIT.matcher(line);
        if (wait.find()) ends.put(last, now + Math.round(Text.amount(wait.group(1)) * 1000));
        else if (line.toLowerCase(Locale.ROOT).contains("have enough mana")) ends.remove(last);
    }

    String text() {
        long now = System.nanoTime() / 1_000_000;
        return ends.entrySet().stream().map(entry -> entry.getKey() + " §c%.1fs".formatted(Math.max(0, entry.getValue() - now) / 1000.0)).collect(Collectors.joining(" §8| §f"));
    }

    /** The first right-click ability with a cooldown, or null. */
    static Ability parse(List<String> lore) {
        String name = null;
        for (String line : lore) {
            if (line.toLowerCase().contains("ability: ")) {
                var found = NAME.matcher(line);
                // "SNEAK RIGHT CLICK" ends up in the name and is a different action.
                name = found.lookingAt() && !found.group(1).toLowerCase().endsWith("sneak") ? found.group(1) : null;
            }
            var length = LENGTH.matcher(line);
            if (name == null || !length.lookingAt()) continue;
            double seconds = (length.group(1) == null ? 0 : 60 * Integer.parseInt(length.group(1))) + (length.group(2) == null ? 0 : Double.parseDouble(length.group(2)));
            if (seconds > 0) return new Ability(name, Math.round(seconds * 1000));
        }
        return null;
    }
}
