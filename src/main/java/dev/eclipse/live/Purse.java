package dev.eclipse.live;

/** Play chips for the games of chance. They have nothing to do with coins, on the server or anywhere else. */
final class Purse {
    static final long START = 1000;
    private static final long MOST = 1_000_000_000_000_000L;
    private static final long[] BETS = {10, 25, 50, 100, 250, 500, 1000, 2500, 5000, 10_000, 50_000, 100_000, 1_000_000, 10_000_000, 100_000_000};

    long chips = START;
    /** As many as you ever had. */
    long most = START;
    private int bet = 3;

    long bet() {
        return BETS[bet];
    }

    boolean canPay() {
        return chips >= bet();
    }

    /** Takes the bet and gives back how much it was, or 0 when there is not enough. */
    long pay() {
        if (!canPay()) return 0;
        chips -= bet();
        return bet();
    }

    void win(double amount) {
        chips = Math.min(MOST, chips + Math.round(amount));
        most = Math.max(most, chips);
    }

    /** The bet with its buttons, at the lower left. */
    void draw(Pad pad, int y, boolean free) {
        if (free && chips < BETS[0]) {
            pad.button("Get " + START + " free chips", 6, y, 112, true, () -> chips += START);
            return;
        }
        // Not more than there is.
        while (free && bet > 0 && !canPay()) bet--;
        pad.button("-", 6, y, 14, free && bet > 0, () -> bet--);
        pad.middle("Bet " + Market.coins(bet()), 62, y + 3, pad.scheme.text);
        pad.button("+", 104, y, 14, free && bet < BETS.length - 1 && chips >= BETS[bet + 1], () -> bet++);
    }
}
