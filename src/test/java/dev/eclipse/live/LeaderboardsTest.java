package dev.eclipse.live;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.google.gson.JsonParser;
import dev.eclipse.live.Leaderboards.Best;
import dev.eclipse.live.Leaderboards.Board;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;
import java.util.Properties;
import java.util.Set;
import java.util.TreeSet;
import java.util.regex.Pattern;
import java.util.stream.Collectors;
import net.minecraft.SharedConstants;
import net.minecraft.server.Bootstrap;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

class LeaderboardsTest {
    @BeforeAll
    static void start() {
        SharedConstants.tryDetectVersion();
        Bootstrap.bootStrap();
    }

    private static List<MiniGame> games(Purse purse) {
        return List.of(new BlockMiner(), new DungeonRun(), new RockSimulator(), new FlappyPhantom(), new Snake(), new Merge(), new FallingBlocks(), new SlotMachine(purse), new Blackjack(purse), new Poker(purse), new Roulette(purse), new HigherLower(purse), new Mines(purse), new Rocket(purse));
    }

    /** A board the database does not know would stay empty without a word. */
    @Test
    void theDatabaseKnowsEveryBoard() throws Exception {
        StringBuilder sql = new StringBuilder();
        try (var files = Files.list(Path.of("supabase/migrations"))) {
            for (Path file : files.toList()) sql.append(Files.readString(file));
        }
        Set<String> known = Pattern.compile("\\('([a-z.]+)', [0-9e]+\\)").matcher(sql).results().map(found -> found.group(1)).collect(Collectors.toCollection(TreeSet::new));
        Set<String> used = new TreeSet<>();
        for (MiniGame game : games(new Purse())) {
            assertFalse(game.scores().isEmpty(), game.name);
            game.scores().forEach(score -> used.add(score.board()));
        }
        assertEquals(known, used);
    }

    @Test
    void asksAsLittleAsPossible() {
        assertEquals(Map.of("snake.best", 20.0, "merge.best", 4.0), Leaderboards.better(Map.of("snake.best", 20.0, "merge.best", 4.0, "chips.most", 900.0), Map.of("snake.best", 19.0, "chips.most", 1000.0)));
        assertFalse(Leaderboards.due(1_000_000, 500_000, Leaderboards.LOOK_EVERY));
        assertTrue(Leaderboards.due(1_100_000, 500_000, Leaderboards.LOOK_EVERY));
        assertTrue(Leaderboards.due(1000, 999_999_999, Leaderboards.SEND_EVERY));
    }

    @Test
    void readsTheAnswer() {
        var boards = Leaderboards.parse(JsonParser.parseString("{\"snake.best\": {\"top\": [[\"PlayerB\", 30], [\"§cNo name\", 29], [\"PlayerA\", 20]], \"rank\": 2, \"players\": 7}, \"miner.all\": {\"top\": null, \"rank\": null, \"players\": 0}}"));
        assertEquals(new Board(List.of(new Best("PlayerB", 30), new Best("PlayerA", 20)), 7, 2), boards.get("snake.best"));
        assertEquals(new Board(List.of(), 0, 0), boards.get("miner.all"));
    }

    @Test
    void completionGoesFromNothingToEverything() {
        BlockMiner game = new BlockMiner();
        assertEquals(0, game.done());
        game.goals = (1L << BlockMiner.GOALS.size()) - 1;
        java.util.Arrays.fill(game.relics, 1);
        java.util.Arrays.fill(game.pets, 10);
        java.util.Arrays.fill(game.trials, 5);
        assertEquals(400 / 6.0, game.done(), 1e-9);
    }

    @Test
    void keepsTheBiggestWin() {
        Purse purse = new Purse();
        SlotMachine slots = new SlotMachine(purse);
        slots.end(100, 500, "Yes");
        slots.end(100, 0, "No");
        purse.chips = 5;
        Properties saved = new Properties();
        slots.save(saved);
        SlotMachine again = new SlotMachine(purse);
        again.load(saved);
        assertEquals(List.of(400.0, 1500.0), again.scores().stream().map(MiniGame.Score::value).toList());
        assertEquals(List.of("9,999", "12.3k", "1.0Qa"), List.of(MiniGame.Kind.BIG.text(9999), MiniGame.Kind.BIG.text(12_345), MiniGame.Kind.BIG.text(1e15)));
    }
}
