package dev.eclipse.live;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Arrays;
import java.util.List;
import org.junit.jupiter.api.Test;

final class ServerChatterTest {
    @Test
    void sortsTheMessages() {
        assertEquals(List.of(ServerChatter.BOSSES), kinds("SONIC BOOM You took 5,000 true damage!"));
        assertEquals(List.of(ServerChatter.BOSSES), kinds("The Disturbed: WHO DARES"));
        assertEquals(List.of(ServerChatter.ABILITIES), kinds("OOPS! You don't have enough mana!"));
        assertEquals(List.of(ServerChatter.ROLLS), kinds("1.24468 → Defender Talisman miss (✯ 277.33462 | 1/88)"));
        assertEquals(List.of(ServerChatter.JOINS), kinds("§8[§a+§8] [DRAGON] Mingkyy ♲"));
        assertEquals(List.of(ServerChatter.JOINS), kinds("§7[§c-§7] [MVP+] Alex"));
        assertEquals(List.of(), kinds("§8[§a+§8] [DRAGON] Alex joined your party"));
        assertEquals(List.of(ServerChatter.DEATHS), kinds("§c ☠ §b[MVP§c+§b] JustWalter_§7 was killed by §4Atoned Horror §8[§dstreak 5§8]§7."));
        assertEquals(List.of(), kinds("§b[MVP] Alex§f: Steve was killed by me"));
        assertEquals(List.of(ServerChatter.DEATHS), kinds(" ☠ [DRAGON] 7Someone ♲ was killed by Scorpius, Bane of Orion."));
        assertEquals(List.of(), kinds(" ☠ You died and lost 5,000 coins!"));
        assertEquals(List.of(), kinds("[VIP] Sam: Alex was killed by a Zealot"));
        assertEquals(List.of(ServerChatter.CALENDAR), kinds("§c❄ §6§lADVENT CALENDAR §a❄ §r§b[MVP§c+§b] Alex §eopened a present and found §a§l24x Frozen Fragment§e! §c🎁"));
        assertEquals(List.of(ServerChatter.ROLLS), kinds("MOST WANTED · Roll 21.49/100"));
        assertEquals(List.of(ServerChatter.ROLLS), kinds("RIFT OVERFLOW · Roll 4.38/100"));
        assertEquals(List.of(), kinds("+10 minutes for this Rift visit"));
    }

    @Test
    void keepsWhatMatters() {
        for (String line : new String[] {"☠ SLAYER BOSS SPAWNING!", "☠ NICE! SLAYER BOSS SLAIN!", "SLAYER QUEST FAILED!", "[MVP] Alex squeezes the goop into the altar.", "THE DISTURBED DROPPED",
            "RARE DROP! 2x Null Ovoid (+50% Magic Find)", "Alex: OOPS! You don't have enough mana!", "Party > Alex: 1.2 → x (✯ 1 | 1/2)"}) assertEquals(List.of(), kinds(line), line);
        assertTrue(ServerChatter.hides(1 << ServerChatter.ABILITIES.ordinal(), 3, "This ability is on cooldown for 3s."));
        assertFalse(ServerChatter.hides(0, 3, "This ability is on cooldown for 3s."));
    }

    @Test
    void knowsHowCloseARollWas() {
        assertEquals(0, ServerChatter.missedBy("1.24468 → Defender Talisman (✯ 277.33462 | 1/88)"));
        assertEquals(3, ServerChatter.missedBy("4 → Null Ovoid miss (✯ 277.33462 | 1/100)"));
        assertEquals(12.5, ServerChatter.missedBy("[Debug] Roll 14.5/100 · Null Ovoid miss · 1/50"));
        assertEquals(2.4, ServerChatter.missedBy("[Debug] Roll 14.5/100 · Null Ovoid miss · To hit 2.4"));
        assertEquals(Double.POSITIVE_INFINITY, ServerChatter.missedBy("12 item odds (hover)"));
        int close = 1 << 8;
        assertFalse(ServerChatter.hides(close, 3, "4 → Null Ovoid miss (✯ 277.33462 | 1/100)"));
        assertTrue(ServerChatter.hides(close, 3, "4.1 → Null Ovoid miss (✯ 277.33462 | 1/100)"));
        // 1 in 50,000 is 0.002.
        assertFalse(ServerChatter.hides(close, 0.00001, "0.00201 → Warden Heart miss (✯ 277.33462 | 1/50,000)"));
        assertTrue(ServerChatter.hides(close, 0.00001, "0.00202 → Warden Heart miss (✯ 277.33462 | 1/50,000)"));
        assertFalse(ServerChatter.hides(close, 0.00001, "0.00199 → Warden Heart (✯ 277.33462 | 1/50,000)"));
        assertFalse(ServerChatter.hides(close, 3, "This ability is on cooldown for 3s."));
    }

    @Test
    void solvesTheSum() {
        assertEquals("60", DragonMath.answer("§6[BOSS] Golden Dragon: Find the answer to 12 × 5?"));
        assertEquals("2.5", DragonMath.answer("Find the answer to 10 ÷ 4 ?"));
        assertEquals("8", DragonMath.answer("Find the answer to 5 - -3?"));
        assertEquals("", DragonMath.answer("Find the answer to 5 ÷ 0?"));
        assertEquals("", DragonMath.answer("What is 5 + 5?"));
    }

    private static List<ServerChatter> kinds(String line) {
        return Arrays.stream(ServerChatter.values()).filter(kind -> kind.has(line)).toList();
    }
}
