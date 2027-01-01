package dev.eclipse.live;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.EnumMap;
import java.util.HashMap;
import java.util.Map;
import org.junit.jupiter.api.Test;

final class SlayerLineTest {
    private static final int ALL = -1;

    @Test
    void hidesEachByItself() {
        Map<SlayerLine, String> lines = new EnumMap<>(SlayerLine.class);
        lines.put(SlayerLine.SPAWNING, "§c☠ §lSLAYER BOSS SPAWNING!");
        lines.put(SlayerLine.SLAIN, "☠ NICE! SLAYER BOSS SLAIN!");
        lines.put(SlayerLine.STREAK, "Revenant Streak 5! The next Tier 5: +250% Health, +100% Damage, +100% Slayer XP, +25% drop chance.");
        lines.put(SlayerLine.STARTED, "  §5§lSLAYER QUEST STARTED!");
        lines.put(SlayerLine.OBJECTIVE, " » Slay 13,750 Combat XP worth of Endermen.");
        lines.put(SlayerLine.MINIBOSS, "⚠ Voidcrazed Maniac has appeared!");
        lines.put(SlayerLine.COMPLETE, "SLAYER QUEST COMPLETE!");
        lines.put(SlayerLine.REWARD, "» Collecting reward...");
        lines.put(SlayerLine.LEVEL, "   Enderman Slayer LVL 7 - Next LVL in 15,500 XP!");
        lines.put(SlayerLine.SERAPH, "☠ The Voidgloom Seraph IV has spawned! Land 100 hits to break its hitshield.");
        lines.put(SlayerLine.HITSHIELD, "§d☠ Malevolent Hitshield! Land 100 hits to break it.");
        lines.put(SlayerLine.SHATTERS, "☠ The hitshield shatters! The Seraph can be damaged now.");
        lines.put(SlayerLine.HEAD, "☠ Nukekubi head destroyed!");
        lines.put(SlayerLine.HEADS, "☠ All Nukekubi heads destroyed!");
        lines.put(SlayerLine.RADIATION, "☠ BROKEN HEART RADIATION! Stay within 15 blocks and dodge the beams!");
        lines.put(SlayerLine.SOULCRY, "☠ Soulcry! +400 Ferocity against Endermen for 4s.");
        for (SlayerLine line : SlayerLine.values()) {
            assertTrue(SlayerLine.hides(1 << line.ordinal(), lines.get(line)), line.name());
            assertFalse(SlayerLine.hides(~(1 << line.ordinal()), lines.get(line)), line.name());
        }
        assertTrue(SlayerLine.hides(1 << SlayerLine.STREAK.ordinal(), "Streak 3 Start another and it comes back harder."));
    }

    @Test
    void keepsWhatMatters() {
        for (String line : new String[] {"SLAYER QUEST FAILED!", "Alex: SLAYER BOSS SPAWNING!", "[MVP] Alex: Revenant Streak 5! The next Tier 5: x", "RARE DROP! 2x Null Ovoid", "", "\n",
            "☠ NICE! SLAYER BOSS SLAIN!\nRARE DROP! Beheaded Horror"}) assertFalse(SlayerLine.hides(ALL, line), line);
        assertTrue(SlayerLine.hides(ALL, "\n  SLAYER QUEST COMPLETE!\n   » Collecting reward...\n"));
    }

    @Test
    void keepsTheOldSwitch() {
        Map<String, String> used = new HashMap<>(Map.of("hide_chatter", "true"));
        assertTrue(SlayerLine.move(used));
        assertEquals("true", used.get("hide_slayer"));
        assertEquals("Shown", used.get("hide_slayer.spawning"));
        assertFalse(SlayerLine.move(used));
        for (Map<String, String> unused : java.util.List.of(new HashMap<String, String>(), new HashMap<>(Map.of("hide_chatter", "true", "hide_chatter.slayer", "Shown")))) {
            SlayerLine.move(unused);
            assertEquals("false", unused.get("hide_slayer"));
        }
    }

    @Test
    void knowsWhichMinibossCame() {
        assertEquals("Revenant Champion", SlayerLine.miniboss(Text.plain("\u00a7c\u00a7l\u26a0 Revenant Champion has appeared!"), false));
        assertEquals("Duskfang Stalker", SlayerLine.miniboss("Duskfang Stalker has appeared!", false));
        assertEquals("Sven Follower", SlayerLine.miniboss(Text.plain("\u00a7c\u26a0 Sven Follower has appeared!"), false));
        // One that is not in the list.
        assertEquals("Moonlit Howler", SlayerLine.miniboss("Moonlit Howler has appeared!", true));
        assertEquals("", SlayerLine.miniboss("Moonlit Howler has appeared!", false));
        for (String line : new String[] {"Sam: Revenant Champion has appeared!", "Endstone Protector has appeared!", ""}) assertEquals("", SlayerLine.miniboss(line, true));
        assertTrue(MarkedMobs.isMiniboss("[Lv150] Revenant Champion 3M/3M\u2764"));
        assertTrue(MarkedMobs.isMiniboss("[Lv260] Sven Follower\n1.3M/1.3M\u2764"));
        assertTrue(MarkedMobs.isMiniboss("[Lv296] SVEN\u00a0Alpha"));
        assertTrue(MarkedMobs.isMiniboss("reklatS gnafksuD"));
        // Slayer bosses and usual mobs.
        for (String name : new String[] {"Revenant Horror", "Abyssal Harbinger", "Voidling Extremist", "[Lv11] Wolf", "Sven Packmaster", ""}) assertFalse(MarkedMobs.isMiniboss(name), name);
    }
}
