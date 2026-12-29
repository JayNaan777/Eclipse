package dev.eclipse.live;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.world.item.Items;

/** Five cards, keep the ones you like, and the rest is dealt again. */
final class Poker extends ChanceGame {
    private List<Integer> deck = new ArrayList<>();
    private final List<Integer> cards = new ArrayList<>();
    private final boolean[] kept = new boolean[5];
    private long stake;

    Poker(Purse purse) {
        super("Poker", Items.EMERALD, 0x1F7A6A, purse);
    }

    private void deal() {
        stake = purse.pay();
        if (stake == 0) return;
        deck = Cards.deck(random);
        cards.clear();
        for (int i = 0; i < 5; i++) {
            cards.add(deck.removeLast());
            kept[i] = false;
        }
    }

    private void draw() {
        for (int i = 0; i < 5; i++) if (!kept[i]) cards.set(i, deck.removeLast());
        Cards.Hand hand = Cards.hand(cards);
        end(stake, (double) stake * hand.pays, hand.label);
        stake = 0;
    }

    @Override
    void draw(Pad pad, long now) {
        boolean plays = stake > 0;
        Cards.Hand hand = cards.isEmpty() ? Cards.Hand.NOTHING : Cards.hand(cards);
        Cards.Hand[] hands = Cards.Hand.values();
        // The best at the top, in two columns.
        for (int i = 1; i < hands.length; i++) {
            Cards.Hand each = hands[hands.length - i];
            int x = i <= 5 ? 6 : 104;
            int y = 3 + (i - 1) % 5 * 10;
            pad.text(each.label, x, y, each == hand ? pad.scheme.accent() : pad.scheme.faint);
            pad.right(String.valueOf(each.pays), x + 90, y, each == hand ? pad.scheme.accent() : pad.scheme.faint);
        }
        for (int i = 0; i < cards.size(); i++) {
            int card = i;
            int x = 16 + i * 36;
            pad.card(cards.get(i), x, kept[i] && plays ? 60 : 66);
            if (!plays) continue;
            if (kept[i]) pad.middle("Keep", x + 12, 100, pad.scheme.accent());
            pad.spot(x - 4, 56, 34, 54, () -> kept[card] = !kept[card]);
        }
        if (plays) {
            pad.middle("Click the cards you keep", 100, 114, pad.scheme.faint);
            pad.button("Draw", Pad.WIDTH - 72, Pad.HEIGHT - 18, 66, true, this::draw);
        }
        table(pad, !plays, "Deal", this::deal);
    }
}
