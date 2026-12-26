package dev.eclipse.live;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Arrays;
import java.util.List;
import java.util.Properties;
import java.util.Random;
import net.minecraft.SharedConstants;
import net.minecraft.server.Bootstrap;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

final class ArcadeTest {
    @BeforeAll
    static void loadItems() {
        SharedConstants.tryDetectVersion();
        Bootstrap.bootStrap();
    }

    /** "AS" is the ace of spades. */
    private static List<Integer> cards(String cards) {
        return Arrays.stream(cards.split(" ")).map(card -> "SHCD".indexOf(card.charAt(card.length() - 1)) * 13 + List.of("2", "3", "4", "5", "6", "7", "8", "9", "10", "J", "Q", "K", "A").indexOf(card.substring(0, card.length() - 1))).toList();
    }

    @Test
    void knowsPokerHands() {
        assertEquals(Cards.Hand.ROYAL, Cards.hand(cards("10H JH QH KH AH")));
        assertEquals(Cards.Hand.STRAIGHT_FLUSH, Cards.hand(cards("AS 2S 3S 4S 5S")));
        assertEquals(Cards.Hand.FOUR, Cards.hand(cards("9S 9H 9C 9D 2S")));
        assertEquals(Cards.Hand.FULL, Cards.hand(cards("9S 9H 9C 2D 2S")));
        assertEquals(Cards.Hand.FLUSH, Cards.hand(cards("2D 9D 4D KD 7D")));
        assertEquals(Cards.Hand.STRAIGHT, Cards.hand(cards("9S 10H JC QD KS")));
        assertEquals(Cards.Hand.THREE, Cards.hand(cards("9S 9H 9C 2D 3S")));
        assertEquals(Cards.Hand.TWO_PAIR, Cards.hand(cards("9S 9H 3C 3D 2S")));
        assertEquals(Cards.Hand.JACKS, Cards.hand(cards("JS JH 3C 4D 2S")));
        assertEquals(Cards.Hand.NOTHING, Cards.hand(cards("10S 10H 3C 4D 2S")));
        // Not a straight around the corner.
        assertEquals(Cards.Hand.NOTHING, Cards.hand(cards("QS KH AC 2D 3S")));
    }

    @Test
    void knowsBlackjack() {
        assertEquals(21, Cards.points(cards("AS KH")));
        assertEquals(12, Cards.points(cards("AS AH KC")));
        assertEquals(2.5, Blackjack.pays(cards("AS KH"), cards("10S 9S")));
        assertEquals(1, Blackjack.pays(cards("AS KH"), cards("AH KD")));
        assertEquals(0, Blackjack.pays(cards("7S 7H 7C"), cards("AH KD")));
        assertEquals(2, Blackjack.pays(cards("10S 2H"), cards("10H 6D 9C")));
        assertEquals(0, Blackjack.pays(cards("10S 6H 9C"), cards("10H 6D 9C")));
        assertEquals(1, Blackjack.pays(cards("10S 9H"), cards("10H 9D")));
    }

    /** Every game gives back a little less than it takes, in the long run. */
    @Test
    void theHouseIsFair() {
        double back = 0;
        for (int a = 0; a < 6; a++) for (int b = 0; b < 6; b++) for (int c = 0; c < 6; c++) {
            back += SlotMachine.pays(a, b, c) * SlotMachine.SYMBOLS.get(a).often() * SlotMachine.SYMBOLS.get(b).often() * SlotMachine.SYMBOLS.get(c).often() / 1e6;
        }
        assertEquals(0.95, back, 0.01);
        for (String bet : List.of("0", "17", "Red", "Black", "Even", "Odd", "1-18", "19-36", "1-12", "13-24", "25-36")) {
            int all = 0;
            for (int number = 0; number <= 36; number++) all += Roulette.pays(bet, number);
            assertEquals(36, all, bet);
        }
        assertEquals(0.97 * 25 / 22, Mines.times(3, 1), 1e-9);
        assertEquals(1, Mines.times(3, 0));
        assertEquals(0.97 * 12 / 6, HigherLower.times(6, true), 1e-9);
        assertEquals(0, HigherLower.times(Cards.ACE, true));
        assertEquals(1, Rocket.end(0));
        assertEquals(1.94, Rocket.end(0.5), 1e-9);
    }

    @Test
    void minesOnItsOwn() {
        BlockMiner game = new BlockMiner();
        game.mine(100);
        game.buy(2);
        assertEquals(0, game.blocks);
        assertEquals(115, game.cost(2));
        game.buy(2);
        assertEquals(1, game.bought[2]);
        game.tick(1000);
        game.tick(1500);
        assertEquals(0.5, game.blocks, 1e-9);
        // An hour without the computer is one second at most.
        game.tick(3_601_500);
        assertEquals(1.5, game.blocks, 1e-9);
        Properties saved = new Properties();
        game.save(saved);
        BlockMiner again = new BlockMiner();
        again.load(saved);
        assertEquals(1, again.bought[2]);
        saved.setProperty("miner.blocks", "broken");
        again.load(saved);
        assertEquals(0, again.blocks);
    }

    /** Somebody who spends their gold gets somewhere, but not everywhere. */
    @Test
    void theDungeonCanBePlayed() {
        DungeonRun game = new DungeonRun(new Random(5));
        int deepest = 0;
        for (int turn = 0; turn < 3000; turn++) {
            if (game.fighting) {
                if (game.health < game.most() / 3 && game.potions > 0) game.drink();
                else game.hit(false);
            } else {
                if (game.gold >= game.restCost()) {
                    game.gold -= game.restCost();
                    game.health = game.most();
                }
                while (game.gold >= game.swordCost()) {
                    game.gold -= game.swordCost();
                    game.sword++;
                    if (game.gold >= game.armourCost()) {
                        game.gold -= game.armourCost();
                        game.armour++;
                    }
                }
                game.fight();
            }
            deepest = Math.max(deepest, game.floor);
            assertTrue(game.health > 0 && game.health <= game.most() && game.gold >= 0);
        }
        System.out.println("deepest floor " + deepest);
        assertTrue(deepest > 15 && deepest < 300, "floor " + deepest);
    }

    @Test
    void aPhantomFallsAndScores() {
        FlappyPhantom game = new FlappyPhantom();
        boolean hit = false;
        for (int i = 0; i < 40 && !hit; i++) hit = game.move(0.05);
        assertTrue(hit);
        game.start();
        for (int i = 0; i < 400; i++) {
            // Someone who always finds the gap.
            for (double[] pillar : game.pillars) if (pillar[0] < FlappyPhantom.PHANTOM + 30 && pillar[0] + FlappyPhantom.PILLAR > FlappyPhantom.PHANTOM - 10) game.y = pillar[1];
            game.speed = 0;
            game.y = Math.min(game.y, 120);
            assertFalse(game.move(0.02));
        }
        assertTrue(game.score >= 3, "" + game.score);
    }
}
