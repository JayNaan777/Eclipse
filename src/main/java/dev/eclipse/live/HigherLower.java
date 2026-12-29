package dev.eclipse.live;

import net.minecraft.world.item.Items;

/** Is the next card higher or lower? Every right answer makes it more. */
final class HigherLower extends ChanceGame {
    /** What the house keeps of each fair answer. */
    private static final double FAIR = 0.97;

    private int card = 6;
    private int was = -1;
    private double times;
    private long stake;

    HigherLower(Purse purse) {
        super("Higher or Lower", Items.LADDER, 0x2A7AAA, purse);
    }

    /** What a right answer multiplies by, or 0 when it cannot be right. The same rank again changes nothing. */
    static double times(int card, boolean higher) {
        int fit = higher ? Cards.ACE - card % 13 : card % 13;
        return fit == 0 ? 0 : FAIR * 12 / fit;
    }

    private void start() {
        stake = purse.pay();
        if (stake == 0) return;
        times = 1;
        was = -1;
        card = random.nextInt(52);
    }

    private void guess(boolean higher) {
        was = card;
        card = random.nextInt(52);
        int change = card % 13 - was % 13;
        if (change == 0) return;
        if (change > 0 == higher) {
            times *= times(was, higher);
            return;
        }
        end(stake, 0, "Wrong");
        stake = 0;
    }

    private void take() {
        end(stake, stake * times, "%.2f times".formatted(times));
        stake = 0;
    }

    @Override
    void draw(Pad pad, long now) {
        boolean plays = stake > 0;
        if (was >= 0) pad.card(was, 40, 26);
        pad.card(card, 88, 26);
        if (plays) {
            pad.big("%.2fx".formatted(times), 156, 34, 1.5f, pad.scheme.accent());
            double up = times(card, true);
            double down = times(card, false);
            pad.button("Higher" + (up > 0 ? "  x%.2f".formatted(up) : ""), 6, 84, 92, up > 0, () -> guess(true));
            pad.button("Lower" + (down > 0 ? "  x%.2f".formatted(down) : ""), 102, 84, 92, down > 0, () -> guess(false));
            pad.button("Take " + Market.coins(stake * times), 52, 104, 96, was >= 0, this::take);
        }
        table(pad, !plays, "Start", this::start);
    }
}
