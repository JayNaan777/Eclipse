package dev.eclipse.live;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.item.Items;

/** One zero. Put chips on as many fields as you like, then spin. */
final class Roulette extends ChanceGame {
    private static final List<Integer> RED = List.of(1, 3, 5, 7, 9, 12, 14, 16, 18, 19, 21, 23, 25, 27, 30, 32, 34, 36);
    /** As they are on the wheel. */
    private static final int[] WHEEL = {0, 32, 15, 19, 4, 21, 2, 25, 17, 34, 6, 27, 13, 36, 11, 30, 8, 23, 10, 5, 24, 16, 33, 1, 20, 14, 31, 9, 22, 18, 29, 7, 28, 12, 35, 3, 26};
    private static final int SPIN = 4000;
    private static final int CELL = 14;

    private final Map<String, Long> bets = new HashMap<>();
    private final List<Integer> before = new ArrayList<>();
    private int number;
    private long started;
    private boolean spins;
    private int heard;

    Roulette(Purse purse) {
        super("Roulette", Items.ENDER_PEARL, 0xA02038, purse);
    }

    /** How many times a bet comes back when that number wins. */
    static int pays(String bet, int number) {
        boolean wins = switch (bet) {
            case "Red" -> RED.contains(number);
            case "Black" -> number != 0 && !RED.contains(number);
            case "Even" -> number != 0 && number % 2 == 0;
            case "Odd" -> number % 2 == 1;
            case "1-18" -> number >= 1 && number <= 18;
            case "19-36" -> number >= 19;
            case "1-12" -> number >= 1 && number <= 12;
            case "13-24" -> number >= 13 && number <= 24;
            case "25-36" -> number >= 25;
            default -> bet.equals(String.valueOf(number));
        };
        return !wins ? 0 : List.of("1-12", "13-24", "25-36").contains(bet) ? 3 : bet.matches("\\d+") ? 36 : 2;
    }

    private static int colour(int number) {
        return number == 0 ? 0xFF1F8A3C : RED.contains(number) ? 0xFFB02424 : 0xFF23232C;
    }

    private long staked() {
        return bets.values().stream().mapToLong(Long::longValue).sum();
    }

    private void spin() {
        number = random.nextInt(37);
        started = System.nanoTime() / 1_000_000;
        spins = true;
        told = "";
    }

    @Override
    void tick(long now) {
        if (!spins || now - started < SPIN) return;
        spins = false;
        double back = 0;
        for (var bet : bets.entrySet()) back += (double) bet.getValue() * pays(bet.getKey(), number);
        end(staked(), back, String.valueOf(number));
        bets.clear();
        before.addFirst(number);
        if (before.size() > 9) before.removeLast();
    }

    @Override
    void draw(Pad pad, long now) {
        // The wheel rolls out flat, slower and slower, until the number is in the middle.
        double left = spins ? 1 - Math.min(1, (now - started) / (double) SPIN) : 0;
        double at = 37 * 40 + Arrays.stream(WHEEL).boxed().toList().indexOf(number) - 37 * 2.5 * left * left * left;
        int middle = (int) Math.round(at);
        if (spins && middle != heard) pad.play(SoundEvents.UI_BUTTON_CLICK.value(), 0.12f, 1.8f);
        heard = middle;
        for (int i = middle - 5; i <= middle + 5; i++) {
            int x = (int) Math.round(100 + (i - at) * 20 - 9);
            if (x < 2 || x > 180) continue;
            int each = WHEEL[Math.floorMod(i, 37)];
            pad.fill(x, 4, 18, 16, colour(each));
            pad.middle(String.valueOf(each), x + 9, 8, 0xFFFFFFFF);
        }
        pad.fill(99, 1, 2, 4, pad.scheme.accent());
        pad.fill(99, 19, 2, 4, pad.scheme.accent());
        for (int i = 0; i < before.size(); i++) pad.text(String.valueOf(before.get(i)), 6 + i * 21, 26, RED.contains(before.get(i)) ? Pad.BAD : before.get(i) == 0 ? Pad.GOOD : pad.scheme.faint);

        field(pad, "0", 6, 38, CELL, 3 * CELL, colour(0));
        for (int i = 1; i <= 36; i++) field(pad, String.valueOf(i), 20 + (i - 1) / 3 * CELL, 38 + (2 - (i - 1) % 3) * CELL, CELL, CELL, colour(i));
        String[] dozens = {"1-12", "13-24", "25-36"};
        for (int i = 0; i < 3; i++) field(pad, dozens[i], 20 + i * 56, 80, 56, 13, pad.scheme.card);
        String[] halves = {"1-18", "Even", "Red", "Black", "Odd", "19-36"};
        for (int i = 0; i < 6; i++) field(pad, halves[i], 6 + i * 31, 93, i == 5 ? 33 : 31, 13, halves[i].equals("Red") ? colour(1) : halves[i].equals("Black") ? colour(2) : pad.scheme.card);
        purse.draw(pad, Pad.HEIGHT - 18, !spins && bets.isEmpty() || !spins && purse.chips >= 10);
        long staked = staked();
        pad.middle(spins ? "The ball rolls" : staked > 0 ? "On the table: " + Market.coins(staked) : told.isEmpty() ? "Click fields to bet on them" : told, 100, 114, staked == 0 && good ? Pad.GOOD : pad.scheme.faint);
        pad.button("Clear", 126, 126, 68, !spins && staked > 0, () -> {
            purse.win(staked());
            bets.clear();
        });
        pad.button("Spin", 126, 142, 68, !spins && staked > 0, this::spin);
        if (!spins && good && staked == 0 && !told.isEmpty() && !told.equals(cheered)) pad.play(SoundEvents.EXPERIENCE_ORB_PICKUP, 0.5f, 1);
        cheered = told;
    }

    private String cheered = "";

    private void field(Pad pad, String bet, int x, int y, int width, int height, int argb) {
        boolean free = !spins && purse.canPay();
        pad.fill(x, y, width - 1, height - 1, free && pad.over(x, y, width - 1, height - 1) ? Stage.blend(argb, 0xFFFFFFFF, 0.25f) : argb);
        boolean light = argb == pad.scheme.card;
        pad.middle(bet, x + width / 2, y + (height - 8) / 2, light ? pad.scheme.text : 0xFFFFFFFF);
        Long on = bets.get(bet);
        if (on != null) {
            pad.fill(x, y + height - 3, width - 1, 2, 0xFFFFD040);
            if (pad.over(x, y, width, height)) pad.right(bet + ": " + Market.coins(on), 118, 130, pad.scheme.text);
        }
        if (free) pad.spot(x, y, width, height, () -> {
            bets.merge(bet, purse.pay(), Long::sum);
            pad.play(SoundEvents.STONE_BUTTON_CLICK_ON, 0.4f, 1.4f);
        });
    }
}
