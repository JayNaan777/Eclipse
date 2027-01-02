package dev.eclipse.live;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Arrays;
import java.util.List;
import java.util.Properties;
import java.util.Random;
import java.util.stream.Stream;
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
    void everyGameFitsOnItsTile() {
        Purse purse = new Purse();
        purse.chips = 123_456_789;
        for (MiniGame game : List.of(new BlockMiner(), new DungeonRun(), new RockSimulator(), new FlappyPhantom(), new Snake(), new Merge(), new FallingBlocks(), new SlotMachine(purse), new Blackjack(purse), new Poker(purse), new Roulette(purse), new HigherLower(purse), new Mines(purse), new Rocket(purse))) {
            assertEquals(2, game.info().size(), game.name);
            for (String line : game.info()) assertTrue(!line.isBlank() && line.length() < 30, game.name + ": " + line);
        }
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
        assertEquals(115, game.cost(2, 1));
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

    @Test
    void minerGrowsAndStartsOver() {
        assertEquals(List.of(0, 1, 2, 3, 4, 5), Stream.of(9, 10, 25, 99, 100, 200).map(BlockMiner::doubled).toList());
        // A save from before there were layers: nothing is lost, and its layers give gems.
        Properties old = new Properties();
        old.setProperty("miner.blocks", "1000");
        old.setProperty("miner.all", "80000000");
        old.setProperty("miner.helper2", "10");
        BlockMiner game = new BlockMiner();
        game.load(old, 0);
        assertEquals(1000, game.blocks);
        assertEquals(20, game.perSecond());
        assertEquals(30, game.depth);
        assertEquals(42, game.gems);
        // As many as it can pay: six cost 876 and seven 1107.
        game.bought[2] = 0;
        game.amount = 3;
        assertTrue(game.buy(2));
        assertEquals(6, game.bought[2]);
        assertTrue(game.blocks >= 0 && game.blocks < game.cost(2, 1));
        assertFalse(game.buy(2));
        // Two hours of night shift, for half of what the crew does, are the most for level two.
        assertTrue(game.upgrade(5) && game.upgrade(5));
        assertEquals(39, game.gems);
        Properties saved = new Properties();
        game.save(saved, 1000);
        BlockMiner slept = new BlockMiner();
        slept.load(saved, 1000 + 10 * 3_600_000L);
        assertEquals(game.blocks + 6 * 7200 / 2, slept.blocks, 1e-6);
        // 80 million are two stars, which are a fifth more. Tools and gems stay.
        game.startOver();
        assertEquals(2, game.stars);
        assertEquals(0, game.blocks + game.run + game.depth + game.bought[2]);
        assertEquals(39, game.gems);
        assertEquals(2, game.tools[5]);
        assertEquals(1.2, game.perClick(), 1e-9);
        game.startOver();
        assertEquals(2, game.stars);
    }

    @Test
    void aRebirthGivesSoulsAndKeepsRelics() {
        BlockMiner game = new BlockMiner();
        game.stars = 99;
        game.rebirth();
        assertEquals(0, game.rebirths);
        game.stars = 100;
        game.gems = 50;
        game.tools[6] = 2;
        // The first and the last of a hundred rolls: 2% and 50%.
        game.find(0);
        game.find(99);
        game.rebirth();
        assertEquals(List.of(1.0, 3.0, 0.0, 0.0), List.of((double) game.rebirths, game.souls, game.stars, game.gems));
        assertEquals(0, game.tools[6]);
        assertEquals(3 * 1.52, game.perClick(), 1e-9);
        assertEquals(300, game.rebirthStars());
        // The crew is four times as dear, and the rock as hard.
        assertEquals(400, game.cost(2, 1));
        assertEquals(4 * 50 * 1.6, game.through(1), 1e-9);
        // Two perks for three souls: the first helper comes along, and the foreman hires on his own.
        assertTrue(game.learn(BlockMiner.FOREMAN) && game.learn(BlockMiner.FRIENDS));
        assertFalse(game.learn(BlockMiner.FRIENDS) || game.learn(BlockMiner.FOREMAN));
        game.mine(1e7);
        assertEquals(0, game.starsNow());
        game.mine(3e7);
        game.startOver();
        assertEquals(10, game.bought[1]);
        // In one tick he hires until the money is gone.
        game.blocks = 1e5;
        game.tick(1000);
        int crew = java.util.Arrays.stream(game.bought).sum();
        assertTrue(crew > 30, "" + crew);
        for (int i = 0; i < game.bought.length; i++) assertTrue(game.blocks < game.cost(i, 1));
        Properties saved = new Properties();
        game.save(saved);
        BlockMiner again = new BlockMiner();
        again.load(saved);
        assertEquals(List.of(1, 1, 1, 1, 1), List.of(again.rebirths, again.relics[0], again.relics[11], again.perks[0], again.perks[2]));
        // Without the box gems and tools would go.
        again.perks[BlockMiner.TOOLBOX] = 1;
        again.stars = 2e6;
        again.gems = 7;
        again.rebirth();
        assertEquals(List.of(2.0, 7.0), List.of((double) again.rebirths, again.gems));
    }

    /** Before, a rebirth later was as quick as the first one. */
    @Test
    void manyStarsCountLess() {
        BlockMiner game = new BlockMiner();
        game.stars = 100;
        assertEquals(11, game.perClick(), 1e-9);
        game.stars = 1e6;
        assertTrue(game.perClick() > 100 && game.perClick() < 200);
        assertEquals(List.of("1.0Qa", "2.5Qi", "1.0Dc", "1.0e36"), Stream.of(1e15, 2.5e18, 1e33, 1e36).map(BlockMiner::far).toList());
        // A run from before is not as deep any more.
        Properties old = new Properties();
        old.setProperty("miner.rebirths", "2");
        old.setProperty("miner.run", "3000");
        old.setProperty("miner.depth", "8");
        game.load(old, 0);
        assertEquals(2, game.depth);
        assertEquals(3000, game.run);
    }

    @Test
    void weakSpotsSkillsAndJobs() {
        BlockMiner game = new BlockMiner();
        game.tick(1000);
        // Always a crit of five, and a tenth more for each one in a row.
        game.hit(null, 1000, true);
        game.hit(null, 1000, true);
        assertEquals(5 * 1.1 + 5 * 1.2, game.blocks, 1e-9);
        game.hit(null, 1000, false);
        assertEquals(0, game.combo);
        // Nobody knows a skill in the first layers, and it takes its time to come back.
        assertFalse(game.use(0));
        game.mine(game.through(12) - game.run);
        double before = game.blocks;
        assertTrue(game.use(0));
        assertEquals(before + 50, game.blocks, 1e-6);
        assertFalse(game.use(0) || game.use(1));
        game.tick(90_999);
        assertFalse(game.use(0));
        game.tick(91_000);
        assertTrue(game.use(0));
        // Three different jobs, which are paid once.
        assertEquals(3, Stream.of(game.jobs).map(job -> job[0]).distinct().count());
        game.jobs[1] = new int[] {0, 2, 0};
        assertFalse(game.collect(1));
        game.hit(null, 91_000, false);
        game.hit(null, 91_000, false);
        game.hit(null, 91_000, false);
        double gems = game.gems;
        assertEquals(2, game.jobs[1][2]);
        Properties saved = new Properties();
        game.save(saved);
        saved.setProperty("miner.job2", "9:1:1");
        BlockMiner again = new BlockMiner();
        again.load(saved);
        assertTrue(again.jobs[2][0] < 9);
        assertTrue(again.collect(1));
        assertEquals(gems + 4, again.gems);
        assertFalse(again.collect(1));
    }

    @Test
    void aGuardianBlocksTheWayAndLeavesAnEgg() {
        BlockMiner game = new BlockMiner();
        game.mine(game.through(40));
        assertEquals(24, game.depth);
        assertTrue(game.guarded());
        double gems = game.gems;
        // The hit takes half a point, a crit one, and a weak spot two of a hundred.
        game.hit(null, 1000, true);
        assertEquals(98, game.guardLife);
        game.strike(98, 99);
        // Everything that was mined meanwhile counts, and the next one is stronger.
        assertEquals(40, game.depth);
        assertEquals(125, game.guardLife);
        assertEquals(1, java.util.Arrays.stream(game.pets).sum());
        // 16 layers, two chests and the guardian.
        assertEquals(gems + 16 + 8 + 5, game.gems);
        game.mine(game.through(60) - game.run);
        assertEquals(49, game.depth);
        // A crew that fights alone needs five minutes.
        game.bought[1] = 1;
        game.tick(1000);
        int seconds = 0;
        while (game.beaten < 2) game.tick(1000 + 1000L * ++seconds);
        assertEquals(300, seconds, 1);
        Properties saved = new Properties();
        game.save(saved);
        BlockMiner again = new BlockMiner();
        again.load(saved);
        assertEquals(List.of(2, game.depth, game.pet), List.of(again.beaten, again.depth, again.pet));
        // Only the one with you helps, and a full one makes room.
        java.util.Arrays.fill(game.pets, 0);
        game.pets[BlockMiner.WYRM] = 10;
        game.pet = BlockMiner.BONES;
        double without = game.perClick();
        game.pet = BlockMiner.WYRM;
        assertEquals(1.3, game.perClick() / without, 1e-9);
        game.hatch(99);
        assertEquals(1, game.pets[0]);
    }

    @Test
    void trialsHaveTheirRules() {
        BlockMiner game = new BlockMiner();
        assertFalse(game.dare(BlockMiner.BARE));
        game.stars = 1;
        game.mine(1e7);
        // The star of the last run is not lost.
        assertTrue(game.dare(BlockMiner.BARE));
        assertEquals(List.of(2.0, 0.0), List.of(game.stars, game.run));
        game.blocks = 1e6;
        assertFalse(game.buy(1));
        assertTrue(game.buy(0));
        game.mine(game.through(15));
        game.tick(1000);
        assertEquals(List.of(1, -1, 17), List.of(game.trials[BlockMiner.BARE], game.trial, game.ends(BlockMiner.BARE)));
        assertTrue(game.dare(BlockMiner.HANDS_OFF));
        double before = game.blocks;
        game.hit(null, 1000, true);
        assertEquals(before, game.blocks);
        assertTrue(game.perSecond() > 0);
        assertTrue(game.dare(BlockMiner.FIRST_DAY));
        assertEquals(1.03 * 1.02, game.perClick(), 1e-9);
        assertTrue(game.dare(BlockMiner.HARD));
        assertEquals(500, game.cost(0, 1));
        assertTrue(game.dare(BlockMiner.RACE));
        for (int i = 1; i <= 902; i++) game.tick(1000 + 1000L * i);
        assertEquals(List.of(-1, 0), List.of(game.trial, game.trials[BlockMiner.RACE]));
    }

    @Test
    void secretsAreFoundOnce() {
        assertTrue(BlockMiner.GOALS.size() <= 53);
        BlockMiner game = new BlockMiner();
        game.tick(1000);
        assertEquals(0, game.goals);
        for (int i = 0; i < 20; i++) game.hit(null, 1000 + 200 * i, true);
        game.hit(null, 5000, false);
        game.tick(5100);
        assertEquals(1, BlockMiner.secrets(game.goals));
        for (int i = 0; i < 10; i++) game.hit(null, 9000 + 100 * i, false);
        game.bought[3] = 42;
        game.tick(10_000);
        assertEquals(3, BlockMiner.secrets(game.goals));
        // A thief takes a twentieth, and the third one is a secret.
        game.blocks = 1000;
        game.rob();
        assertEquals(950, game.blocks);
        game.rob();
        game.rob();
        double gems = game.gems;
        game.seize();
        assertEquals(gems + game.pay(), game.gems);
        game.tick(10_000);
        assertEquals(4, BlockMiner.secrets(game.goals));
        Properties saved = new Properties();
        game.save(saved);
        BlockMiner again = new BlockMiner();
        again.load(saved);
        assertEquals(game.goals, again.goals);
        again.tick(1000);
        assertEquals(game.goals, again.goals);
    }

    @Test
    void mergesTheSame() {
        Merge game = new Merge(new Random(1));
        game.board = new int[] {1, 1, 1, 1, 0, 2, 0, 2, 3, 0, 0, 0, 0, 0, 0, 0};
        assertTrue(game.push(1, 0));
        // Four of the same become two pairs, not one of all.
        assertEquals(List.of(2, 2, 3, 3), List.of(game.board[2], game.board[3], game.board[7], game.board[11]));
        assertEquals(4 + 4 + 8, game.score);
        // Nothing moves, so nothing new comes.
        game.board = new int[] {1, 2, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0};
        assertFalse(game.push(-1, 0));
        assertFalse(game.push(0, -1));
        assertTrue(game.push(0, 1));
        assertEquals(2, game.board[13]);
        assertFalse(game.isOver());
        game.board = new int[] {1, 2, 1, 2, 2, 1, 2, 1, 1, 2, 1, 2, 2, 1, 2, 1};
        assertTrue(game.isOver());
        Properties saved = new Properties();
        game.save(saved);
        Merge again = new Merge(new Random(1));
        again.load(saved);
        assertEquals(2, again.board[15] + again.board[0]);
        assertTrue(again.isOver());
        saved.setProperty("merge.board", "1,x,2");
        again.load(saved);
        assertTrue(again.isOver());
    }

    @Test
    void fullRowsGoAway() {
        FallingBlocks game = new FallingBlocks();
        // All but the place of a standing bar at the right, and something on top.
        for (int row = 14; row < 18; row++) for (int column = 0; column < 9; column++) game.board[row][column] = 1;
        game.board[13][0] = 3;
        game.appear(0);
        assertTrue(game.turn());
        while (game.move(1, 0)) ;
        game.drop();
        assertEquals(4, game.lines);
        assertEquals(800 + 2 * 14, game.score);
        for (int row = 0; row < 17; row++) for (int cell : game.board[row]) assertEquals(0, cell);
        assertEquals(3, game.board[17][0]);
        // At the left wall a bar still turns back.
        game.appear(0);
        game.turn();
        while (game.move(-1, 0)) ;
        assertTrue(game.turn());
        assertEquals(0, game.x);
        // Four turns are none, for every shape.
        for (int shape = 0; shape < 7; shape++) {
            game.start();
            game.appear(shape);
            game.move(0, 5);
            int x = game.x;
            for (int i = 0; i < 4; i++) assertTrue(game.turn());
            assertEquals(x, game.x);
        }
    }

    @Test
    void aFullBoardEndsIt() {
        FallingBlocks game = new FallingBlocks();
        // Every shape once, and then again.
        java.util.Set<Integer> shapes = new java.util.HashSet<>();
        for (int i = 0; i < 7; i++) {
            shapes.add(game.shape);
            game.drop();
            for (int[] row : game.board) Arrays.fill(row, 0);
        }
        assertEquals(7, shapes.size());
        int pieces = 0;
        while (game.info().getLast().startsWith("Waits") || pieces == 0) {
            game.drop();
            assertTrue(++pieces < 100);
        }
        assertTrue(pieces >= 9);
    }

    @Test
    void onlyANewHitGoesUp() {
        assertTrue(HitMarker.isHit(0, 10));
        assertTrue(HitMarker.isHit(4, 9));
        assertFalse(HitMarker.isHit(9, 8));
    }

    @Test
    void theSnakeGrowsAndBites() {
        Snake game = new Snake();
        game.golden = false;
        game.food = game.body.getFirst() + 1;
        assertTrue(game.step());
        assertEquals(4, game.body.size());
        game.food = 0;
        assertTrue(game.step());
        assertEquals(5, game.body.size());
        // Not straight back, but around the corner twice, and with five that is a bite.
        game.turn(-1, 0);
        game.turn(0, 1);
        game.turn(-1, 0);
        game.turn(0, -1);
        assertTrue(game.step());
        assertTrue(game.step());
        assertFalse(game.step());
        game.start();
        game.food = 0;
        int steps = 0;
        while (game.step()) steps++;
        assertEquals(Snake.WIDE - 8, steps);
    }

    @Test
    void aPhantomFallsAndScores() {
        FlappyPhantom game = new FlappyPhantom();
        boolean hit = false;
        for (int i = 0; i < 100 && !hit; i++) hit = game.move(0.02);
        assertTrue(hit);
        game.start();
        // Someone who always finds the way, up to the dragon.
        for (int i = 0; i < 6000 && game.dragon == null; i++) {
            game.towers.stream().filter(tower -> tower.x + 35 > FlappyPhantom.PHANTOM).findFirst().ifPresent(tower -> game.y = (tower.gap + tower.open / 2.0) * FlappyPhantom.BLOCK);
            game.speed = 0;
            assertFalse(game.move(0.017));
        }
        assertEquals(FlappyPhantom.DRAGON, game.score);
        assertEquals(FlappyPhantom.DRAGON, game.built);
        // A beam at its height ends it, and the towers come back.
        for (int i = 0; i < 2000 && game.dragon != null; i++) {
            game.y = Math.min(150, game.dragon.y);
            game.speed = 0;
            game.left[FlappyPhantom.Thing.LASER.ordinal()] = game.left[FlappyPhantom.Thing.STAR.ordinal()] = 1;
            assertFalse(game.move(0.017));
        }
        assertEquals(FlappyPhantom.DRAGON + 10, game.score);
        assertEquals(1, game.towers.size());
    }

    @Test
    void crystalsOpenAnotherWay() {
        FlappyPhantom game = new FlappyPhantom();
        FlappyPhantom.Tower tower = game.towers.getFirst();
        int before = solid(tower);
        tower.crystal = tower.gap > 4 ? 1 : FlappyPhantom.ROWS - 2;
        game.explode(tower.x + FlappyPhantom.BLOCK, (tower.crystal + 0.5) * FlappyPhantom.BLOCK, 20);
        assertEquals(-1, tower.crystal);
        assertTrue(solid(tower) <= before - 6, before + " " + solid(tower));
        // And a totem saves you once.
        game.totem = true;
        game.y = 400;
        assertFalse(game.move(0.01));
        assertFalse(game.totem);
    }

    private static int solid(FlappyPhantom.Tower tower) {
        int many = 0;
        for (int[] column : tower.blocks) for (int block : column) if (block != 0) many++;
        return many;
    }
}
