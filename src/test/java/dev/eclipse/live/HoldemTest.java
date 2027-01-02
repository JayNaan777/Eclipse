package dev.eclipse.live;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import java.util.Random;
import java.util.stream.Stream;
import org.junit.jupiter.api.Test;

final class HoldemTest {
    /** Such as "As Kh 10c". */
    private static long strength(String cards) {
        return Holdem.strength(Stream.of(cards.split(" ")).map(card -> {
            int rank = List.of("2", "3", "4", "5", "6", "7", "8", "9", "10", "J", "Q", "K", "A").indexOf(card.substring(0, card.length() - 1));
            return "shcd".indexOf(card.charAt(card.length() - 1)) * 13 + rank;
        }).toList());
    }

    @Test
    void ranksTheHands() {
        // Each beats the ones before it.
        List<String> order = List.of("2s 4h 6c 8d 10s Qh Kc", "3s 4h 6c 8d 10s Qh Ac", "2s 2h 6c 8d 10s Qh Ac", "3s 3h 5c 6d 8s 9h Jc", "3s 3h 5c 5d 8s 9h Jc", "3s 3h 5c 5d 9s 9h Jc", "3s 3h 5c 5d 9s 9h Ac",
            "3s 3h 3c 5d 9s Kh Ac", "As 2h 3c 4d 5s 9h Kc", "2s 3h 4c 5d 6s Ah Ac", "10s Jh Qc Kd As 2h 3c", "2s 4s 6s 8s 10s Ah Ac", "2s 4s 6s 8s Qs Ah Ac", "2s 2h 2c 3d 3s Ah Kc", "2s 2h 2c 3d 3s Ah Ac", "3s 3h 3c 2d 2s 2h Kc",
            "2s 2h 2c 2d 3s 4h 5c", "2s 2h 2c 2d 3s 4h Ac", "As 2s 3s 4s 5s Kh Kc", "9h 10h Jh Qh Kh Ah Ac");
        for (int i = 1; i < order.size(); i++) assertTrue(strength(order.get(i)) > strength(order.get(i - 1)), order.get(i));
        assertEquals(strength("As Kh Qc Jd 9s 2h 3c"), strength("Ah Kc Qd Js 9h 4c 5d"));
        assertEquals("Full house", Holdem.HANDS.get((int) (strength("2s 2h 2c 3d 3s Ah Kc") >> 20)));
    }

    @Test
    void sharesThePot() {
        assertArrayEquals(new long[] {400, 0, 0, 0}, Holdem.share(new long[] {100, 100, 100, 100}, new long[] {9, 3, 2, -1}));
        // All in with less wins less, and the rest goes to the next best.
        assertArrayEquals(new long[] {200, 300, 0, 0}, Holdem.share(new long[] {50, 150, 150, 150}, new long[] {9, 5, 4, -1}));
        assertArrayEquals(new long[] {150, 149, 0, 0}, Holdem.share(new long[] {100, 100, 99, 0}, new long[] {5, 5, -1, -1}));
        // What nobody could answer comes back.
        assertArrayEquals(new long[] {200, 100, 0, 0}, Holdem.share(new long[] {100, 200, 0, 0}, new long[] {9, 5, -1, -1}));
    }

    @Test
    void playsWholeHandsAndKeepsTheChips() {
        Random random = new Random(4);
        for (boolean powers : new boolean[] {false, true}) {
            Holdem game = new Holdem(random, powers);
            int shown = 0;
            for (int round = 0; round < 150; round++) {
                game.start(10, 1000);
                long all = game.pot() + game.seats.stream().mapToLong(seat -> seat.chips).sum();
                for (int steps = 0; !game.over; steps++) {
                    assertTrue(steps < 100);
                    if (game.turn < 0) {
                        game.deal();
                    } else if (game.turn > 0) {
                        game.think();
                    } else {
                        game.use(Holdem.Power.values()[random.nextInt(8)]);
                        int does = random.nextInt(10);
                        if (does == 0) game.fold();
                        else if (does > 6 && game.canRaise(game.me())) game.raise(does == 9 ? game.me().chips : game.pot());
                        else game.call();
                    }
                }
                assertEquals(all, game.seats.stream().mapToLong(seat -> seat.chips).sum());
                assertTrue(game.mana >= 0 && game.back() >= 0);
                if (game.shown()) {
                    shown++;
                    assertEquals(5, game.table.size());
                }
            }
            assertTrue(shown > 30, "shown " + shown);
        }
    }

    @Test
    void powersPay() {
        Holdem game = new Holdem(new Random(1), true);
        game.start(10, 1000);
        game.mana = 99;
        while (game.turn != 0) {
            if (game.turn < 0) game.deal();
            else game.think();
        }
        game.use(Holdem.Power.SHIELD);
        game.use(Holdem.Power.GREED);
        assertEquals(99 - 7, game.mana);
        assertFalse(game.canUse(Holdem.Power.GREED));
        game.me().put = 100;
        game.me().won = 0;
        assertEquals(50, game.back());
        game.me().won = 300;
        assertEquals(500, game.back());
    }
}
