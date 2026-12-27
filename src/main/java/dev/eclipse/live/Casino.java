package dev.eclipse.live;

import dev.eclipse.Eclipse;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.ItemLore;

/** What the slot machine Huff N' Even More Puff took from you and gave back. */
final class Casino {
    /** The tile goes away this long after the last spin. */
    private static final long QUIET = 600_000;
    private static final Pattern WIN = Pattern.compile("(?i)\\W*huff n\\b.*?\\bpuff[^\\w-]+([\\d,.]*\\d ?[kmb]?) coins?\\b.*");
    /** Below the word SPIN, such as "500,000 Coins". */
    private static final Pattern PRICE = Pattern.compile("(?i)(?:.* )?(\\d[\\d,.]*[kmb]?) coins?\\b.*");
    private static final int LOG = 120;

    /** What happened and how it was counted, for "Copy server text". */
    private final List<String> log = new ArrayList<>();
    private double purseBefore = -1;
    private boolean playing;
    private long active;
    private long clicked;
    private double start = -1;
    private int spins;
    private double bet;
    private double won;
    private boolean told;

    void restart() {
        playing = false;
        start = -1;
        spins = 0;
        bet = 0;
        won = 0;
    }

    private void log(long now, String what) {
        log.add(now % 10_000_000 + " " + what);
        if (log.size() > LOG) log.removeFirst();
    }

    List<String> log() {
        return log;
    }

    /** The purse is less than 0 while it is not known. */
    void typed(String command, double purse, boolean fresh, long now) {
        if (!command.strip().toLowerCase(Locale.ROOT).matches("casino(?: .*)?")) return;
        if (fresh) restart();
        enter(purse, now);
        log(now, "/casino with " + Math.round(purse));
    }

    private void enter(double purse, long now) {
        playing = true;
        active = now;
        if (start < 0) start = purse;
    }

    void clicked(Minecraft mc, int slot, long now) {
        if (!(mc.screen instanceof AbstractContainerScreen<?> screen) || slot < 0 || slot >= screen.getMenu().slots.size()) return;
        Slot button = screen.getMenu().getSlot(slot);
        if (button.container instanceof Inventory || !playing && !Text.hasWords(screen.getTitle().getString(), "huff puff")) return;
        List<String> lines = lines(button.getItem());
        if (!isSpin(lines)) {
            log(now, "other click: " + String.join(" | ", lines));
            return;
        }
        // shortcut: a click while the reels still turn is told from a new spin only by the time, raise the setting if spins are counted twice
        if (clicked != 0 && now - clicked < Eclipse.CONFIG.number("casino.pause", 0.5f) * 1000) {
            log(now, "click too soon");
            return;
        }
        clicked = now;
        enter(Text.amount(Widget.INFO.purse()), now);
        double price = price(lines);
        log(now, "spin for " + Math.round(price) + ": " + String.join(" | ", lines));
        if (price >= 0) spin(price);
        else if (!told) {
            told = true;
            PriceCheck.say(mc, "Eclipse finds no price on the spin button: " + String.join(" | ", lines));
        }
    }

    void spin(double price) {
        spins++;
        bet += price;
    }

    void chat(String line, double purse, long now) {
        double coins = win(line);
        if (playing && line.toLowerCase(Locale.ROOT).matches("\\W*huff n.*")) log(now, "chat " + Math.round(coins) + ": " + line);
        if (coins < 0) return;
        enter(purse, now);
        won += coins;
    }

    /** The coins that a chat message says you won, or less than 0. */
    static double win(String line) {
        Matcher found = WIN.matcher(line);
        return found.matches() ? Text.amount(found.group(1).replace(" ", "")) : -1;
    }

    static List<String> lines(ItemStack stack) {
        List<String> lines = new ArrayList<>(List.of(Text.plain(stack.getHoverName().getString())));
        stack.getOrDefault(DataComponents.LORE, ItemLore.EMPTY).lines().forEach(line -> lines.add(Text.plain(line.getString())));
        return lines;
    }

    /** Not QUICK SPIN, which only hurries the reels, and not a spin for bits. */
    static boolean isSpin(List<String> lines) {
        return lines.getFirst().equalsIgnoreCase("spin") && lines.stream().noneMatch(line -> line.toLowerCase(Locale.ROOT).matches(".*\\bbits?\\b.*"));
    }

    /** What the button says a spin costs, 0 when it is free, or less than 0 when it does not say. */
    static double price(List<String> lines) {
        for (String line : lines) {
            Matcher found = PRICE.matcher(line);
            if (found.matches()) return Text.amount(found.group(1));
        }
        return lines.stream().anyMatch(line -> line.toLowerCase(Locale.ROOT).contains("free")) ? 0 : -1;
    }

    /** Whether you are at the machine, or were a short time ago. */
    boolean isPlaying() {
        return playing;
    }

    String text(double purse, long now) {
        if (playing && now - active > QUIET) playing = false;
        if (!playing) return "";
        if (purse != purseBefore) log(now, "purse " + Math.round(purse));
        purseBefore = purse;
        if (start < 0) start = purse;
        long total = Math.round(won - bet);
        return (total < 0 ? "§c" : "§a+") + String.format(Locale.ROOT, "%,d", total) + "\n"
            + spins + (spins == 1 ? " spin for " : " spins for ") + DamageNumbers.compact(Math.round(bet)) + "\n"
            + "Won " + DamageNumbers.compact(Math.round(won))
            + (start < 0 ? "" : "\nPurse at start " + DamageNumbers.compact(Math.round(start)))
            + (start < 0 || purse < 0 ? "" : "\nPurse since then " + Profit.signed(Math.round(purse - start)));
    }
}
