package dev.eclipse.live;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Random;
import java.util.stream.Stream;

/** One table of Texas hold'em: you and three others, without a limit. With powers, everyone can also cheat a little. */
final class Holdem {
    /** What you can do besides betting, and what it costs. */
    enum Power {
        LOOK("Look", 2, "One card of everyone"),
        SIGHT("Foresight", 1, "The next card on the table"),
        SWAP("Swap", 2, "Two new cards for you"),
        BURN("Burn", 2, "Another last card on the table"),
        FREEZE("Freeze", 3, "Nobody raises until the next card"),
        SHIELD("Shield", 3, "Half of what you lose comes back"),
        GREED("Greed", 4, "The house doubles what you win"),
        JOKER("Joker", 5, "Your lower card becomes the best one");

        final String label;
        final int cost;
        final String about;

        Power(String label, int cost, String about) {
            this.label = label;
            this.cost = cost;
            this.about = about;
        }
    }

    static final class Seat {
        String name;
        long chips;
        final List<Integer> cards = new ArrayList<>();
        /** Put in during this hand, and since the last card. */
        long put;
        long round;
        boolean folded;
        boolean acted;
        boolean joker;
        String said = "";
        long won;
        /** How often it bets with nothing. */
        final double nerve;

        Seat(String name, double nerve) {
            this.name = name;
            this.nerve = nerve;
        }

        boolean in() {
            return !folded;
        }
    }

    static final List<String> HANDS = List.of("High card", "A pair", "Two pair", "Three of a kind", "Straight", "Flush", "Full house", "Four of a kind", "Straight flush");
    static final int STACK = 100;
    static final int MOST_MANA = 8;
    private static final int RANKS = 1 << 20;
    private static final int RAISES = 4;
    private static final int GUESSES = 150;
    private static final List<String> NAMES = List.of("Blaze", "Witch", "Piglin", "Enderman", "Villager", "Creeper", "Drowned", "Evoker", "Allay");

    final Random random;
    final boolean powers;
    final List<Seat> seats = new ArrayList<>();
    final List<Integer> table = new ArrayList<>();
    private List<Integer> deck = List.of();
    private int dealer;
    /** Who is next, or -1 when nobody can do anything. */
    int turn = -1;
    boolean over = true;
    private long blind;
    private long step;
    private int raises;
    boolean frozen;
    int mana = 3;
    boolean looked;
    boolean foresees;
    boolean shielded;
    boolean greedy;
    /** The last thing one of the others did with a power. */
    String magic = "";

    Holdem(Random random, boolean powers) {
        this.random = random;
        this.powers = powers;
        seats.add(new Seat("You", 0));
        for (int i = 0; i < 3; i++) seats.add(new Seat("", 0.05 + 0.07 * i));
        dealer = random.nextInt(4);
    }

    Seat me() {
        return seats.getFirst();
    }

    /** Your chips for this hand are all that you can lose in it. */
    void start(long blind, long chips) {
        boolean other = blind != this.blind;
        this.blind = blind;
        me().chips = chips;
        for (Seat seat : seats) {
            if (seat != me() && (other || seat.chips < 2 * blind)) {
                seat.chips = STACK * blind;
                List<String> free = NAMES.stream().filter(name -> seats.stream().noneMatch(there -> there.name.equals(name))).toList();
                seat.name = free.get(random.nextInt(free.size()));
            }
            seat.cards.clear();
            seat.put = seat.round = seat.won = 0;
            seat.folded = seat.acted = seat.joker = false;
            seat.said = "";
        }
        table.clear();
        deck = Cards.deck(random);
        for (int i = 0; i < 8; i++) seats.get(i % 4).cards.add(deck.removeLast());
        over = looked = foresees = shielded = greedy = frozen = false;
        magic = "";
        mana = Math.min(MOST_MANA, mana + 2);
        dealer = (dealer + 1) % 4;
        step = blind;
        raises = 1;
        pay(seats.get((dealer + 1) % 4), blind / 2);
        pay(seats.get((dealer + 2) % 4), blind);
        turn = (dealer + 2) % 4;
        next();
    }

    private static void pay(Seat seat, long most) {
        long paid = Math.min(most, seat.chips);
        seat.chips -= paid;
        seat.put += paid;
        seat.round += paid;
    }

    long pot() {
        return seats.stream().mapToLong(seat -> seat.put).sum();
    }

    private long high() {
        return seats.stream().mapToLong(seat -> seat.round).max().orElse(0);
    }

    long toCall(Seat seat) {
        return Math.min(seat.chips, high() - seat.round);
    }

    boolean canRaise(Seat seat) {
        return !frozen && raises < RAISES && seat.chips > toCall(seat);
    }

    void fold() {
        Seat seat = seats.get(turn);
        seat.folded = true;
        seat.said = "Folds";
        next();
    }

    void call() {
        Seat seat = seats.get(turn);
        long missing = toCall(seat);
        pay(seat, missing);
        seat.said = missing == 0 ? "Checks" : seat.chips == 0 ? "All in" : "Calls";
        next();
    }

    /** By that much more than what there is to call, at least as much as the last raise. */
    void raise(long more) {
        Seat seat = seats.get(turn);
        long before = high();
        pay(seat, before - seat.round + Math.max(step, more));
        // Less than a whole raise, because it was all there was.
        step = Math.max(step, seat.round - before);
        raises++;
        for (Seat other : seats) if (other != seat && seat.round > before) other.acted = false;
        seat.said = seat.chips == 0 ? "All in" : before == 0 ? "Bets " + Market.coins(seat.round) : "Raises to " + Market.coins(seat.round);
        next();
    }

    /** Whoever still has to answer. Otherwise the next card comes with {@link #deal}. */
    private void next() {
        if (turn >= 0) seats.get(turn).acted |= !seats.get(turn).said.isEmpty();
        if (seats.stream().filter(Seat::in).count() == 1) {
            finish();
            return;
        }
        long high = high();
        boolean alone = seats.stream().filter(seat -> seat.in() && seat.chips > 0).count() < 2;
        for (int i = 1; i <= 4; i++) {
            int at = (Math.max(0, turn) + i) % 4;
            Seat seat = seats.get(at);
            if (seat.folded || seat.chips == 0 || (seat.acted || alone) && seat.round == high) continue;
            turn = at;
            return;
        }
        turn = -1;
    }

    /** The next cards on the table, once everyone has answered. */
    void deal() {
        if (table.size() == 5) {
            finish();
            return;
        }
        for (int i = table.isEmpty() ? 3 : 1; i > 0; i--) table.add(deck.removeLast());
        frozen = foresees = false;
        step = blind;
        raises = 0;
        for (Seat seat : seats) {
            seat.round = 0;
            seat.acted = false;
            if (seat.in() && seat.chips > 0) seat.said = "";
        }
        turn = dealer;
        next();
    }

    private void finish() {
        over = true;
        turn = -1;
        long best = seats.stream().filter(Seat::in).mapToLong(seat -> strength(seat, table)).max().orElse(0);
        boolean shown = seats.stream().filter(Seat::in).count() > 1;
        long[] won = share(seats.stream().mapToLong(seat -> seat.put).toArray(), seats.stream().mapToLong(seat -> seat.folded ? -1 : shown ? strength(seat, table) : best).toArray());
        for (int i = 0; i < 4; i++) {
            Seat seat = seats.get(i);
            seat.won = won[i];
            seat.chips += won[i];
            if (shown && seat.in()) seat.said = HANDS.get((int) (strength(seat, table) / RANKS));
        }
    }

    boolean shown() {
        return over && seats.stream().filter(Seat::in).count() > 1;
    }

    /** What everyone gets. Whoever had less to put in can only win as much from each of the others. */
    static long[] share(long[] put, long[] strength) {
        long[] won = new long[put.length];
        long below = 0;
        while (true) {
            long from = below;
            long level = Long.MAX_VALUE;
            long best = -1;
            for (int i = 0; i < put.length; i++) if (strength[i] >= 0 && put[i] > from) {
                level = Math.min(level, put[i]);
                best = Math.max(best, strength[i]);
            }
            if (best < 0) return won;
            long limit = level;
            long top = best;
            long pot = Arrays.stream(put).map(each -> Math.max(0, Math.min(each, limit) - from)).sum();
            int[] winners = java.util.stream.IntStream.range(0, put.length).filter(i -> strength[i] == top && put[i] > from).toArray();
            for (int i : winners) won[i] += pot / winners.length;
            won[winners[0]] += pot % winners.length;
            below = level;
        }
    }

    /** What you have right now, in words. */
    String hand(Seat seat) {
        return HANDS.get((int) (strength(seat, table) / RANKS));
    }

    private static long strength(Seat seat, List<Integer> table) {
        List<Integer> all = new ArrayList<>(table);
        all.addAll(seat.cards);
        if (!seat.joker) return strength(all);
        int lower = all.size() - (seat.cards.get(0) % 13 < seat.cards.get(1) % 13 ? 2 : 1);
        long best = 0;
        for (int card = 0; card < 52; card++) {
            if (all.contains(card)) continue;
            int was = all.set(lower, card);
            best = Math.max(best, strength(all));
            all.set(lower, was);
        }
        return best;
    }

    /** The best five of two to seven cards. Higher is better, and divided by 2^20 it is the place in HANDS. */
    static long strength(List<Integer> cards) {
        int[] ranks = new int[13];
        int[] suits = new int[4];
        int mask = 0;
        for (int card : cards) {
            ranks[card % 13]++;
            suits[card / 13] |= 1 << card % 13;
            mask |= 1 << card % 13;
        }
        int flush = 0;
        for (int suit : suits) if (Integer.bitCount(suit) >= 5) flush = suit;
        if (straight(flush) >= 0) return 8L * RANKS + straight(flush);
        // Four of them first, then three, pairs and single ones. Each from the highest.
        int[] order = new int[13];
        int kinds = 0;
        for (int many = 4; many > 0; many--) for (int rank = 12; rank >= 0; rank--) if (ranks[rank] == many) order[kinds++] = rank;
        int first = ranks[order[0]];
        int second = kinds > 1 ? ranks[order[1]] : 0;
        if (first == 4) return 7L * RANKS + order[0] * 13 + highest(mask & ~(1 << order[0]), 1);
        if (first == 3 && second >= 2) {
            int pair = order[1];
            for (int i = 2; i < kinds; i++) if (ranks[order[i]] >= 2) pair = Math.max(pair, order[i]);
            return 6L * RANKS + order[0] * 13 + pair;
        }
        if (flush != 0) return 5L * RANKS + highest(flush, 5);
        if (straight(mask) >= 0) return 4L * RANKS + straight(mask);
        if (first == 3) return 3L * RANKS + order[0] * 169 + highest(mask & ~(1 << order[0]), 2);
        if (first == 2 && second == 2) return 2L * RANKS + order[0] * 169 + order[1] * 13 + highest(mask & ~(1 << order[0] | 1 << order[1]), 1);
        if (first == 2) return RANKS + order[0] * 2197 + highest(mask & ~(1 << order[0]), 3);
        return highest(mask, 5);
    }

    /** The highest card of five in a row, or -1. An ace is also a one. */
    private static int straight(int mask) {
        int low = mask << 1 | mask >> 12 & 1;
        for (int top = 12; top >= 3; top--) if ((low >> top - 3 & 31) == 31) return top;
        return -1;
    }

    private static int highest(int mask, int many) {
        int value = 0;
        for (int i = 0; i < many; i++) {
            int top = mask == 0 ? 0 : 31 - Integer.numberOfLeadingZeros(mask);
            value = value * 13 + top;
            mask &= ~(1 << top);
        }
        return value;
    }

    /** How likely those cards win against that many others, by playing it out. */
    double chance(Seat seat, int others) {
        List<Integer> left = Cards.deck(random);
        left.removeAll(seat.cards);
        left.removeAll(table);
        double won = 0;
        for (int i = 0; i < GUESSES; i++) {
            java.util.Collections.shuffle(left, random);
            int at = 0;
            List<Integer> shown = new ArrayList<>(table);
            while (shown.size() < 5) shown.add(left.get(at++));
            long mine = strength(Stream.concat(shown.stream(), seat.cards.stream()).toList());
            double share = 1;
            for (int j = 0; j < others && share > 0; j++) {
                List<Integer> theirs = new ArrayList<>(shown);
                theirs.add(left.get(at++));
                theirs.add(left.get(at++));
                long other = strength(theirs);
                share = other > mine ? 0 : other == mine ? share / 2 : share;
            }
            won += share;
        }
        return won / GUESSES;
    }

    /** One of the others thinks about its cards and does something. */
    void think() {
        Seat seat = seats.get(turn);
        int others = (int) seats.stream().filter(Seat::in).count() - 1;
        double chance = chance(seat, others);
        if (powers && chance < 0.3 && random.nextInt(7) == 0) {
            boolean burns = !table.isEmpty() && random.nextBoolean();
            change(seat, burns);
            magic = seat.name + (burns ? " burned the last card" : " took new cards");
            chance = chance(seat, others);
        }
        // Someone who raises has something, most of the time.
        chance -= 0.03 * Math.max(0, raises - 1);
        long call = toCall(seat);
        double fair = 1.0 / (others + 1);
        boolean bluffs = random.nextDouble() < seat.nerve;
        if (canRaise(seat) && (chance > fair + 0.22 && random.nextInt(4) > 0 || bluffs && raises < 2)) {
            long size = Math.round(pot() * (0.4 + random.nextDouble() * 0.6) / blind) * blind;
            // All of it only with the best.
            raise(chance > 0.85 && random.nextInt(4) == 0 ? seat.chips : Math.min(size, Math.max(blind, seat.chips / 3)));
        } else if (call == 0 || chance + seat.nerve / 2 > (double) call / (pot() + call) + (call > seat.chips / 3 ? 0.1 : 0)) {
            call();
        } else {
            fold();
        }
    }

    private void change(Seat seat, boolean burns) {
        if (burns) table.set(table.size() - 1, deck.removeLast());
        else seat.cards.replaceAll(card -> deck.removeLast());
    }

    boolean canUse(Power power) {
        if (!powers || turn != 0 || mana < power.cost) return false;
        return switch (power) {
            case LOOK -> !looked;
            case SIGHT -> !foresees && table.size() < 5;
            case SWAP -> !me().joker;
            case BURN -> !table.isEmpty();
            case FREEZE -> !frozen;
            case SHIELD -> !shielded;
            case GREED -> !greedy;
            case JOKER -> !me().joker;
        };
    }

    void use(Power power) {
        if (!canUse(power)) return;
        mana -= power.cost;
        switch (power) {
            case LOOK -> looked = true;
            case SIGHT -> foresees = true;
            case SWAP -> change(me(), false);
            case BURN -> change(me(), true);
            case FREEZE -> frozen = true;
            case SHIELD -> shielded = true;
            case GREED -> greedy = true;
            case JOKER -> me().joker = true;
        }
    }

    /** What the next card will be, while you know it. */
    List<Integer> coming() {
        return foresees && !over && table.size() < 5 ? deck.subList(deck.size() - (table.isEmpty() ? 3 : 1), deck.size()).reversed() : List.of();
    }

    /** What you get back in the end, with your powers. */
    long back() {
        long won = me().won;
        long gain = won - me().put;
        return gain > 0 && greedy ? won + gain : gain < 0 && shielded ? won - gain / 2 : won;
    }
}
