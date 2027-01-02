package dev.eclipse.live;

import dev.eclipse.Eclipse;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.WeakHashMap;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Collectors;
import java.util.stream.Stream;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.world.item.ItemStack;

/** Counts down right-click abilities, reading name and length from the held item's own description. */
final class Cooldowns {
    record Ability(String name, long millis) {}

    private static final Pattern NAME = Pattern.compile("(?i)(?:item )?ability: (.+?)\\s+(sneak )?right click");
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
    private final Map<ItemStack, Optional<Ability>> sneaking = new WeakHashMap<>();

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
        Ability ability = of(mc.player.getMainHandItem(), mc.player.isShiftKeyDown());
        last = null;
        if (ability == null) return;
        // The key is still down, and this is the same click.
        if (ends.putIfAbsent(ability.name, now + ability.millis) == null) lastAt = now;
        last = ability.name;
    }

    private Ability of(ItemStack stack, boolean sneak) {
        return (sneak ? sneaking : known).computeIfAbsent(stack, item -> Optional.ofNullable(parse(Lore.of(item), sneak))).orElse(null);
    }

    /** A shade over the item that sinks until it is ready, and the seconds. */
    void drawHotbar(GuiGraphicsExtractor g, Minecraft mc) {
        if (ends.isEmpty() || mc.player == null || mc.player.isSpectator() || !Eclipse.CONFIG.on("hotbar_cooldowns", false)) return;
        long now = System.nanoTime() / 1_000_000;
        for (int slot = 0; slot < 9; slot++) {
            ItemStack stack = mc.player.getInventory().getItem(slot);
            if (stack.isEmpty()) continue;
            // Of two abilities, the one that takes longer.
            Ability ability = Stream.of(false, true).map(sneak -> of(stack, sneak)).filter(each -> each != null && ends.getOrDefault(each.name, now) > now).max(Comparator.comparing(each -> ends.get(each.name))).orElse(null);
            if (ability == null) continue;
            long end = ends.get(ability.name);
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

    /** What a right-click starts a cooldown of, or null. While you sneak it is another ability, if the item has one for that. */
    static Ability parse(List<String> lore, boolean sneaking) {
        String name = null;
        boolean sneak = false;
        boolean two = false;
        Ability[] found = new Ability[2];
        for (String line : lore) {
            if (line.toLowerCase(Locale.ROOT).contains("ability: ")) {
                var ability = NAME.matcher(line);
                name = ability.lookingAt() ? ability.group(1) : null;
                sneak = name != null && ability.group(2) != null;
                two |= sneak;
            }
            var length = LENGTH.matcher(line);
            if (name == null || found[sneak ? 1 : 0] != null || !length.lookingAt()) continue;
            double seconds = (length.group(1) == null ? 0 : 60 * Integer.parseInt(length.group(1))) + (length.group(2) == null ? 0 : Double.parseDouble(length.group(2)));
            if (seconds > 0) found[sneak ? 1 : 0] = new Ability(name, Math.round(seconds * 1000));
        }
        return found[sneaking && two ? 1 : 0];
    }
}
