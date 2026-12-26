package dev.eclipse.live;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Random;

/** Playing cards from 0 to 51: 2 to ace of one suit, then the next. */
final class Cards {
    static final int ACE = 12;

    /** What five cards are worth, and how many times the bet they pay. */
    enum Hand {
        NOTHING("Nothing", 0), JACKS("Jacks or better", 1), TWO_PAIR("Two pair", 2), THREE("Three of a kind", 3), STRAIGHT("Straight", 4), FLUSH("Flush", 6), FULL("Full house", 9), FOUR("Four of a kind", 25), STRAIGHT_FLUSH("Straight flush", 50), ROYAL("Royal flush", 800);

        final String label;
        final int pays;

        Hand(String label, int pays) {
            this.label = label;
            this.pays = pays;
        }
    }

    private Cards() {}

    static List<Integer> deck(Random random) {
        List<Integer> deck = new ArrayList<>();
        for (int i = 0; i < 52; i++) deck.add(i);
        Collections.shuffle(deck, random);
        return deck;
    }

    static boolean isRed(int card) {
        return card / 13 % 2 == 1;
    }

    static String suit(int card) {
        return List.of("♠", "♥", "♣", "♦").get(card / 13);
    }

    static String rank(int card) {
        int rank = card % 13;
        return rank < 9 ? String.valueOf(rank + 2) : List.of("J", "Q", "K", "A").get(rank - 9);
    }

    /** In Blackjack. An ace is 11 until that is too much. */
    static int points(List<Integer> cards) {
        int points = 0;
        int aces = 0;
        for (int card : cards) {
            int rank = card % 13;
            if (rank == ACE) aces++;
            points += rank == ACE ? 11 : Math.min(10, rank + 2);
        }
        while (points > 21 && aces-- > 0) points -= 10;
        return points;
    }

    static boolean isBlackjack(List<Integer> cards) {
        return cards.size() == 2 && points(cards) == 21;
    }

    static Hand hand(List<Integer> cards) {
        int[] ranks = cards.stream().mapToInt(card -> card % 13).sorted().toArray();
        boolean flush = cards.stream().mapToInt(card -> card / 13).distinct().count() == 1;
        // Same ranks: a pair has 1, three have 3 and four have 6 ways to pick two of them.
        int same = 0;
        boolean high = false;
        for (int i = 0; i < 5; i++) for (int j = i + 1; j < 5; j++) if (ranks[i] == ranks[j]) {
            same++;
            high |= ranks[i] >= 9;
        }
        boolean straight = same == 0 && (ranks[4] - ranks[0] == 4 || ranks[4] == ACE && ranks[3] == 3);
        if (straight && flush) return ranks[0] == 8 ? Hand.ROYAL : Hand.STRAIGHT_FLUSH;
        if (same == 6) return Hand.FOUR;
        if (same == 4) return Hand.FULL;
        if (flush) return Hand.FLUSH;
        if (straight) return Hand.STRAIGHT;
        return same == 3 ? Hand.THREE : same == 2 ? Hand.TWO_PAIR : high ? Hand.JACKS : Hand.NOTHING;
    }
}
