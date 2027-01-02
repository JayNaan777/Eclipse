package dev.eclipse.live;

import java.util.ArrayList;
import java.util.List;
import java.util.Properties;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.item.Items;

/** Five cards against the house, Texas hold'em against three others, or the same with powers. */
final class Poker extends ChanceGame {
    private static final List<String> MODES = List.of("Five cards", "Texas hold'em", "With powers");
    /** In ms, for the others to think and for the next card. */
    private static final long THINK = 750;
    /** The five cards are a smaller game in the middle of the table. */
    private static final int LEFT = 50;
    private static final int TOP = 20;
    private final boolean[] kept = new boolean[5];
    private final List<Integer> cards = new ArrayList<>();
    private List<Integer> deck = new ArrayList<>();
    private long stake;
    private int mode;
    private Holdem hand = new Holdem(random, false);
    private long due;
    /** What you had before this hand. */
    private long before;
    private boolean counted = true;

    Poker(Purse purse) {
        super("Poker", Items.EMERALD, 0x1F7A6A, purse);
        width = 300;
        height = 204;
    }

    @Override
    void load(Properties saved) {
        super.load(saved);
        choose((int) Math.min(MODES.size() - 1, number(saved, "poker.mode", 0)));
    }

    @Override
    void save(Properties saved) {
        super.save(saved);
        saved.setProperty("poker.mode", Integer.toString(mode));
    }

    private void choose(int next) {
        mode = next;
        told = "";
        hand = new Holdem(random, mode == 2);
    }

    private boolean plays() {
        return stake > 0 || !hand.over;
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

    private void sit() {
        if (!purse.canPay()) return;
        long most = Math.min(purse.chips, Holdem.STACK * purse.bet());
        before = purse.chips - most;
        counted = false;
        hand.start(purse.bet(), most);
        due = System.nanoTime() / 1_000_000 + THINK;
        settle();
    }

    /** Your chips are always what is not on the table, so leaving in the middle of a hand loses only what you bet. */
    private void settle() {
        if (counted) return;
        Holdem.Seat me = hand.me();
        purse.chips = before + me.chips - me.won;
        if (!hand.over) return;
        counted = true;
        String winner = hand.seats.stream().filter(seat -> seat.won > seat.put).map(seat -> seat.name).findFirst().orElse("Nobody");
        end(me.put, hand.back(), me.won > me.put ? hand.shown() ? me.said : "All folded" : winner + (winner.equals("Nobody") ? " wins" : hand.shown() ? " wins: " + hand.seats.stream().filter(seat -> seat.name.equals(winner)).findFirst().orElseThrow().said : " wins"));
    }

    @Override
    void tick(long now) {
        if (hand.over || hand.turn == 0 || now < due) return;
        if (hand.turn < 0) hand.deal();
        else hand.think();
        due = now + THINK;
        settle();
    }

    private void act(Runnable action) {
        action.run();
        due = System.nanoTime() / 1_000_000 + THINK;
        settle();
    }

    @Override
    void draw(Pad pad, long now) {
        for (int i = 0; i < MODES.size(); i++) {
            int chosen = i;
            int x = 4 + i * 98;
            pad.plate(x, 3, 96, 13, pad.scheme.card, !plays(), mode == i);
            pad.middle(MODES.get(i), x + 48, 6, mode == i ? pad.scheme.accent() : plays() ? pad.scheme.faint : pad.scheme.text);
            if (!plays()) pad.spot(x, 3, 96, 13, () -> choose(chosen));
        }
        if (mode == 0) five(pad);
        else holdem(pad);
        table(pad, !plays(), "Deal", mode == 0 ? this::deal : this::sit);
    }

    private void five(Pad pad) {
        boolean plays = stake > 0;
        Cards.Hand hand = cards.isEmpty() ? Cards.Hand.NOTHING : Cards.hand(cards);
        Cards.Hand[] hands = Cards.Hand.values();
        // The best at the top, in two columns.
        for (int i = 1; i < hands.length; i++) {
            Cards.Hand each = hands[hands.length - i];
            int x = LEFT + (i <= 5 ? 6 : 104);
            int y = TOP + 3 + (i - 1) % 5 * 10;
            pad.text(each.label, x, y, each == hand ? pad.scheme.accent() : pad.scheme.faint);
            pad.right(String.valueOf(each.pays), x + 90, y, each == hand ? pad.scheme.accent() : pad.scheme.faint);
        }
        for (int i = 0; i < cards.size(); i++) {
            int card = i;
            int x = LEFT + 16 + i * 36;
            pad.card(cards.get(i), x, TOP + (kept[i] && plays ? 66 : 72));
            if (!plays) continue;
            if (kept[i]) pad.middle("Keep", x + 12, TOP + 108, pad.scheme.accent());
            pad.spot(x - 4, TOP + 62, 34, 54, () -> kept[card] = !kept[card]);
        }
        if (plays) {
            pad.middle("Click the cards you keep", width / 2, TOP + 126, pad.scheme.faint);
            pad.button("Draw", width - 72, height - 18, 66, true, this::draw);
        }
    }

    private void holdem(Pad pad) {
        Holdem.Seat me = hand.me();
        if (me.cards.isEmpty()) {
            pad.middle("Two cards for you, five for everyone", width / 2, 70, pad.scheme.text);
            pad.middle("The bet is the big blind. You can lose up to " + Holdem.STACK + " of them", width / 2, 84, pad.scheme.faint);
            if (hand.powers) pad.middle("Powers cost mana, 2 more with each hand", width / 2, 98, pad.scheme.faint);
            return;
        }
        for (int i = 1; i < 4; i++) other(pad, hand.seats.get(i), 4 + (i - 1) * 98, i);
        pad.fill(4, 72, width - 8, 44, 0x40000000);
        for (int i = 0; i < 5; i++) {
            int x = 12 + i * 32;
            if (i < hand.table.size()) pad.card(hand.table.get(i), x, 77);
            else pad.outline(x, 77, 24, 34, 0x30FFFFFF);
        }
        List<Integer> coming = hand.coming();
        for (int i = 0; i < coming.size(); i++) {
            pad.card(coming.get(i), 12 + (hand.table.size() + i) * 32, 77);
            pad.fill(12 + (hand.table.size() + i) * 32, 77, 24, 34, 0x808050C0);
        }
        pad.text("Pot", 178, 78, pad.scheme.faint);
        pad.text(Market.coins(hand.pot()), 178, 89, pad.scheme.accent());
        if (hand.frozen) pad.text("No raises", 178, 101, 0xFF8FD8FF);
        for (int i = 0; i < 2; i++) pad.card(me.cards.get(i), 12 + i * 28, 122);
        pad.text(me.folded ? "You folded" : hand.hand(me) + (me.joker ? " (Joker)" : ""), 74, 122, me.folded ? pad.scheme.faint : pad.scheme.text);
        pad.text("In: " + Market.coins(me.put), 74, 134, pad.scheme.faint);
        pad.text("Left: " + Market.coins(me.chips), 74, 146, pad.scheme.faint);
        if (hand.powers) powers(pad);
        if (hand.turn != 0) return;
        long call = hand.toCall(me);
        pad.button("Fold", 4, 166, 50, true, () -> act(hand::fold));
        pad.button(call == 0 ? "Check" : "Call " + Market.coins(call), 57, 166, 76, true, () -> act(hand::call));
        boolean raises = hand.canRaise(me);
        pad.button("+1/2 pot", 136, 166, 54, raises, () -> act(() -> hand.raise(hand.pot() / 2)));
        pad.button("+Pot", 193, 166, 48, raises, () -> act(() -> hand.raise(hand.pot())));
        pad.button("All in", 244, 166, 52, raises, () -> act(() -> hand.raise(me.chips)));
    }

    private void other(Pad pad, Holdem.Seat seat, int x, int at) {
        boolean next = hand.turn == at;
        pad.fill(x, 19, 96, 51, next ? 0x60FFFFFF : 0x40000000);
        boolean open = hand.shown() && seat.in();
        for (int i = 0; i < 2; i++) if (seat.in()) pad.card(open || hand.looked && i == 0 ? seat.cards.get(i) : -1, x + 4 + i * 14, 22);
        pad.text(seat.name, x + 46, 24, seat.won > seat.put ? pad.scheme.accent() : seat.in() ? pad.scheme.text : pad.scheme.faint);
        pad.text(Market.coins(seat.chips), x + 46, 35, pad.scheme.faint);
        pad.text(Market.coins(seat.put) + " in", x + 46, 46, pad.scheme.faint);
        pad.above();
        pad.middle(next ? "..." : seat.said, x + 48, 60, seat.won > seat.put ? pad.scheme.accent() : pad.scheme.text);
    }

    private void powers(Pad pad) {
        pad.right("Mana " + hand.mana + "/" + Holdem.MOST_MANA, width - 6, 78, 0xFF9F8CFF);
        if (!hand.magic.isEmpty()) pad.right(hand.magic, width - 6, 104, 0xFF9F8CFF);
        String about = "";
        for (Holdem.Power power : Holdem.Power.values()) {
            int x = 168 + power.ordinal() % 2 * 65;
            int y = 118 + power.ordinal() / 2 * 11;
            boolean can = hand.canUse(power);
            pad.plate(x, y, 63, 10, pad.scheme.card, can, false);
            pad.text(power.label, x + 3, y + 1, can ? pad.scheme.text : pad.scheme.faint);
            pad.right(String.valueOf(power.cost), x + 60, y + 1, 0xFF9F8CFF);
            if (can) pad.spot(x, y, 63, 10, () -> {
                hand.use(power);
                pad.play(SoundEvents.ENCHANTMENT_TABLE_USE, 0.4f, 1.2f);
            });
            if (pad.over(x, y, 63, 10)) about = power.about;
        }
        if (about.isEmpty()) return;
        pad.above();
        pad.fill(width - pad.wide(about) - 10, 103, pad.wide(about) + 8, 13, 0xF0101018);
        pad.text(about, width - pad.wide(about) - 6, 106, 0xFFFFFFFF);
    }

    @Override
    List<String> info() {
        return hand.turn == 0 ? List.of(Market.coins(purse.chips) + " chips", "Your turn, pot " + Market.coins(hand.pot())) : super.info();
    }
}
