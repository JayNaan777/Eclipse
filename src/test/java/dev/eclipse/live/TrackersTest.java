package dev.eclipse.live;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;

final class TrackersTest {
    @Test
    void followsASkill() {
        SkillXp xp = new SkillXp();
        assertEquals("", xp.update("100/100 Health", 0));
        assertEquals("Combat 25.0%", xp.update("100/100 Health   +50 Combat (250/1,000)   50/50 Mana", 0));
        // The same text again is the same gain.
        assertEquals("Combat 25.0%", xp.update("+50 Combat (250/1,000)", 20_000));
        assertEquals("Combat 30.0%, 3k/h, level in 14m", xp.update("+50 Combat (300/1,000)", 60_000));
        assertEquals("2h 5m", SkillXp.time(2.08));
        assertEquals("Mining 12.5%", xp.update("+3.5 Mining (12.5%)", 70_000));
        assertEquals("", xp.update("", 400_000));
        assertEquals("max", SkillXp.progress("5,000/0"));
        assertEquals("50.0%", SkillXp.progress("1.5k/3k"));
    }

    @Test
    void followsTheDragon() {
        DragonInfo dragon = new DragonInfo();
        assertEquals("", dragon.chat("Alex placed a Summoning Eye! (5/8)", "Steve", 0));
        assertEquals("5/8 eyes", dragon.text(0));
        dragon.chat("You placed a Golden Eye! (6/8)", "Steve", 5);
        assertEquals("6/8 eyes, 1 yours", dragon.text(5));
        assertEquals("Superior", dragon.chat("The Superior Dragon has spawned!", "Steve", 10));
        assertEquals("Superior 0:00.0", dragon.text(10));
        assertEquals("", dragon.chat("Alex: The Fake Dragon has spawned!", "Steve", 20));
        assertEquals("Superior 1:05.0", dragon.text(65_010));
        dragon.chat("SUPERIOR DRAGON DOWN!", "Steve", 30);
        assertEquals("", dragon.text(30));
        dragon.chat("The Arcane Dragon has spawned!", "Steve", 40);
        dragon.chat("The Arcane Dragon has de-spawned.", "Steve", 50);
        assertEquals("", dragon.text(50));
        dragon.chat("The Dragon Egg is respawning in 2 minutes.", "Steve", 60);
        assertEquals("egg in 1:30.0", dragon.text(30_060));
        dragon.chat("The Egg has Spawned!", "Steve", 30_070);
        assertEquals("", dragon.text(30_070));
        dragon.chat("» [MVP] Steve placed a Summoning Eye! (1/8)", "Steve", 40_000);
        dragon.chat("» NotSteve placed a Summoning Eye! (2/8)", "Steve", 40_001);
        assertEquals("2/8 eyes, 1 yours", dragon.text(40_001));
        dragon.chat("» NotSteve placed a Summoning Eye! (3/8)", "Steve", 40_002);
        assertEquals("3/8 eyes, 1 yours\nNotSteve 2\nSteve 1", dragon.list(40_002));
        dragon.chat("The Old Dragon has spawned!", "Steve", 40_003);
        assertEquals("Old 0:00.0", dragon.list(40_003));
    }

    @Test
    void tellsHowTheDragonFightGoes() {
        DragonInfo dragon = new DragonInfo();
        dragon.chat("You placed a Summoning Eye! (8/8)", "Steve", 0);
        dragon.chat("The Superior Dragon has spawned!", "Steve", 0);
        dragon.sidebar("dragon hp: 10,000,000\nyour damage: 0", 0);
        assertEquals("10M, 100%\nYou 0", dragon.fight(0));
        dragon.sidebar("the end\ndragon hp: 7.5m\nyour damage: 1,000,000", 10_000);
        assertEquals("7.5M, 75%, 0:30 to go\nYou 1M, 40%", dragon.fight(10_000));
        assertEquals("", dragon.chat("Alex: Your Damage: 5 (Position #1)", "Steve", 10_000));
        // All in one message, and the sidebar still has the last numbers for a moment.
        dragon.chat("§6SUPERIOR DRAGON DOWN!\n Alex dealt the final blow.\n §eYour Damage: §a2,500,000 §7(Position #2)", "Steve", 40_000);
        dragon.sidebar("dragon hp: 12,000\nyour damage: 2,500,000", 40_100);
        assertEquals("#2 with 2.5M, score 450", dragon.fight(40_100));
        assertEquals("", dragon.text(40_100));
        assertEquals("", dragon.fight(101_000));
        // Came late: what it had at first is not known, and neither are the eyes.
        dragon.chat("The Dragon Egg is respawning in 2 minutes.", "Steve", 102_000);
        dragon.chat("The Egg has Spawned!", "Steve", 103_000);
        dragon.sidebar("dragon hp: 4,000,000\nyour damage: 10", 200_000);
        assertEquals("4M\nYou 10", dragon.fight(200_000));
        dragon.chat("OLD DRAGON DOWN!", "Steve", 210_000);
        dragon.chat("  Your Damage: 10 (Position #9)", "Steve", 210_001);
        dragon.sidebar("", 210_002);
        assertEquals("#9 with 10", dragon.fight(210_002));
        // Away for a while, and back at another one.
        dragon.chat("The Old Dragon has spawned!", "Steve", 300_000);
        dragon.sidebar("dragon hp: 9,000,000", 300_100);
        dragon.sidebar("", 301_000);
        dragon.sidebar("dragon hp: 5,000,000", 400_000);
        assertEquals("5M\nYou 0", dragon.fight(400_000));
        assertEquals(0, DragonInfo.number("."));
    }

    @Test
    void readsPets() {
        assertTrue(PetKeys.isPet("§7[Lvl 100] §6Golden Dragon", "golden dragon"));
        assertFalse(PetKeys.isPet("Golden Dragon Egg", "golden dragon"));
        assertTrue(PetKeys.isPetMenu("(1/2) Pets"));
        assertTrue(PetKeys.isPetMenu("Pets"));
        assertTrue(PetKeys.isPetMenu("Pets Menu (1/2)"));
        assertTrue(PetKeys.isOut("§cClick to despawn!"));
        assertFalse(PetKeys.isOut("§eClick to summon!"));
        assertFalse(PetKeys.isPetMenu("Petshop"));
    }

    @Test
    void loadsKillTimes() {
        assertEquals(Map.of("Ender Dragon", 61_000L), KillTimes.load("61000 Ender Dragon\nbroken\n12"));
        assertEquals(0.4f, AutoClicker.perTick(8));
        assertEquals(0.5f, AutoClicker.perTick(20));
    }

    @Test
    void onlyAKillCounts() {
        BossTimer timer = new BossTimer(new PhraseList("", List.of()), (boss, took) -> "new best");
        timer.update("Ender Dragon", 0.05f, 0);
        assertTrue(timer.update("", 0, 5000).contains("new best"));
        timer.update("Ender Dragon", 0.6f, 10_000);
        assertFalse(timer.update("", 0, 15_000).contains("new best"));
    }
}
