package dev.eclipse.live;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.world.item.Items;

/** The dealer draws to 17. A Blackjack pays 3 to 2. */
final class Blackjack extends ChanceGame {
    private List<Integer> deck = new ArrayList<>();
    private final List<Integer> mine = new ArrayList<>();
    private final List<Integer> dealers = new ArrayList<>();
    private long stake;

    Blackjack(Purse purse) {
        super("Blackjack", Items.PAPER, 0x1F8A4A, purse);
    }

    /** How many times the bet comes back. */
    static double pays(List<Integer> mine, List<Integer> dealers) {
        int points = Cards.points(mine);
        int against = Cards.points(dealers);
        boolean blackjack = Cards.isBlackjack(mine);
        if (points > 21) return 0;
        if (blackjack != Cards.isBlackjack(dealers)) return blackjack ? 2.5 : 0;
        return against > 21 || points > against ? 2 : points == against ? 1 : 0;
    }

    private void deal() {
        stake = purse.pay();
        if (stake == 0) return;
        deck = Cards.deck(random);
        mine.clear();
        dealers.clear();
        for (int i = 0; i < 2; i++) {
            mine.add(deck.removeLast());
            dealers.add(deck.removeLast());
        }
        if (Cards.isBlackjack(mine)) stand();
    }

    private void hit() {
        mine.add(deck.removeLast());
        if (Cards.points(mine) >= 21) stand();
    }

    private void twice() {
        purse.chips -= stake;
        stake *= 2;
        mine.add(deck.removeLast());
        stand();
    }

    private void stand() {
        if (Cards.points(mine) <= 21 && !Cards.isBlackjack(mine)) while (Cards.points(dealers) < 17) dealers.add(deck.removeLast());
        double pays = pays(mine, dealers);
        end(stake, stake * pays, Cards.points(mine) > 21 ? "Too many" : pays == 2.5 ? "Blackjack" : pays == 2 ? "You win" : pays == 1 ? "Even" : "Dealer wins");
        stake = 0;
    }

    @Override
    void draw(Pad pad, long now) {
        boolean plays = stake > 0;
        if (!mine.isEmpty()) {
            pad.text("Dealer" + (plays ? "" : ": " + Cards.points(dealers)), 6, 3, pad.scheme.faint);
            row(pad, dealers, 14, plays);
            pad.text("You: " + Cards.points(mine), 6, 58, pad.scheme.text);
            row(pad, mine, 69, false);
        } else {
            pad.middle("Closer to 21 than the dealer wins", 100, 50, pad.scheme.faint);
        }
        if (plays) {
            pad.button("Hit", 6, 122, 60, true, this::hit);
            pad.button("Stand", 70, 122, 60, true, this::stand);
            pad.button("Double", 134, 122, 60, mine.size() == 2 && purse.chips >= stake, this::twice);
        }
        table(pad, !plays, "Deal", this::deal);
    }

    /** Closer together the more there are. */
    private static void row(Pad pad, List<Integer> cards, int y, boolean hidden) {
        int step = Math.min(30, 160 / cards.size());
        for (int i = 0; i < cards.size(); i++) pad.card(hidden && i == 1 ? -1 : cards.get(i), 7 + i * step, y);
    }
}
