package dev.eclipse.live;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.google.gson.JsonParseException;
import java.util.List;
import java.util.Map;
import java.util.Properties;
import java.util.Set;
import net.minecraft.core.BlockPos;
import org.junit.jupiter.api.Test;

final class ProfilesTest {
    @Test
    void changesOnlyItsOwnSettings() {
        Properties values = new Properties();
        values.putAll(Map.of("prices", "false", "aura", "true", "github_token", "secret"));
        Set<String> keys = Set.of("prices", "aura", "no_fog");
        assertEquals(Map.of("prices", "false", "aura", "true"), Profiles.pick(values, keys));

        Profiles.apply(values, Map.of("prices", "true", "no_fog", "true"), keys);
        // Aura was at its default in the profile.
        assertEquals(Map.of("prices", "true", "no_fog", "true", "github_token", "secret"), values);
        assertThrows(JsonParseException.class, () -> Profiles.parse("{\"a\":null}"));
    }

    @Test
    void changesByAreaWithoutLosingAnything() {
        Map<String, String> areas = Map.of("mines", "Mining", "deep mines", "Deep");
        assertEquals("Mining", Profiles.wanted("Gold Mines", areas));
        assertEquals("Deep", Profiles.wanted("Deep Gold Mines", areas));
        assertEquals(Profiles.ELSEWHERE, Profiles.wanted("Village", areas));

        Set<String> keys = Set.of("aura", "no_fog");
        Properties values = new Properties();
        values.setProperty("aura", "true");
        Map<String, Map<String, String>> saved = new java.util.HashMap<>(Map.of("Mining", Map.of("no_fog", "true"), "Party", Map.of()));
        // "Party" was used by hand and has changed since.
        Profiles.change(values, saved, "Party", "Mining", keys);
        assertEquals(Map.of("no_fog", "true"), values);
        assertEquals(Map.of("aura", "true"), saved.get("Party"));
        values.setProperty("aura", "false");
        Profiles.change(values, saved, "Mining", Profiles.ELSEWHERE, keys);
        assertEquals(Map.of("aura", "true"), values);
        assertEquals(Map.of("aura", "false", "no_fog", "true"), saved.get("Mining"));
    }

    @Test
    void addsUpAFight() {
        Dps fight = new Dps();
        assertEquals("", fight.text(0));
        fight.hit(1, 6_000, 10_000);
        fight.hit(1, 6_000, 10_050);
        assertEquals("6k/s, best 6k", fight.text(10_100));
        fight.hit(2, 14_000, 14_000);
        assertEquals("5k/s, best 14k", fight.text(20_000));
        fight.hit(3, 1_000, 30_000);
        assertEquals("1k/s, best 1k", fight.text(30_000));
        assertEquals("", fight.text(61_000));
        assertEquals(12_345L, DamageNumbers.damage("✧12,345✧"));
        assertNull(DamageNumbers.damage("Zealot 12,345"));
    }

    @Test
    void searchesNamesAndDescriptions() {
        assertTrue(SlotSearch.matches("Null Ovoid", List.of("RARE"), "ovoid rare"));
        assertFalse(SlotSearch.matches("Null Ovoid", List.of("RARE"), "ovoid epic"));
    }

    @Test
    void putsInYourPlace() {
        BlockPos at = new BlockPos(1, 64, -3);
        assertEquals("pc x: 1, y: 64, z: -3", LiveMod.place("pc {pos}", at));
        assertEquals("BLUE", Waypoints.posted("w", "Alex: " + LiveMod.place("{pos}", at)).colour().name());
    }
}
