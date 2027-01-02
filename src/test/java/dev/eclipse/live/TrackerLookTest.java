package dev.eclipse.live;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Stream;
import net.minecraft.SharedConstants;
import net.minecraft.server.Bootstrap;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

final class TrackerLookTest {
    @BeforeAll
    static void start() {
        SharedConstants.tryDetectVersion();
        Bootstrap.bootStrap();
    }

    private static List<String> lines(TrackerLook look) {
        Trackers.Stats stats = new Trackers.Stats();
        stats.kills = 10;
        stats.active = 3_600_000;
        stats.fees = 1_000;
        stats.drops.putAll(Map.of("scythe blade", 1L, "flesh fang", 7L));
        return Text.uncoloured(look.text(Trackers.Kind.REVENANT, stats, false, item -> item.equals("scythe blade") ? 10_000 : 1_000, Catalog::words)).lines().toList();
    }

    @Test
    void showsOnlyWhatYouWant() {
        assertEquals(List.of("Session", "+16k +16k/h", "10 kills +1.6k each", "Costs -1k", "1x Scythe Blade 10k", "7x Flesh Fang 7k"), lines(TrackerLook.USUAL));
        assertEquals(List.of("+16k/h", "10 kills", "7x Flesh Fang"), lines(new TrackerLook(false, "Only per hour", "Only how many", false, false, 1, true, false, false)));
        assertEquals(List.of(), lines(new TrackerLook(false, "Off", "Off", false, false, 0, false, true, false)));
    }

    @Test
    void examplesHaveOnlyRealDrops() {
        for (Trackers.Kind kind : Trackers.Kind.values()) {
            Trackers.Stats stats = TrackerLook.example(kind);
            assertTrue(stats.drops.size() >= 5, kind.label);
            if (kind != Trackers.Kind.CACHES) stats.drops.keySet().forEach(item -> assertTrue(kind.drops(item), kind + " " + item));
        }
    }

    @Test
    void copiesTheLookAndNothingElse() {
        Map<String, String> settings = new HashMap<>(Map.of("hud.revenant_profit.border", "Top", "hud.revenant_profit.time", "All time", "hud.zealots_profit.drops", "9", "hud.zealots_profit.quiet", "3"));
        TrackerLook.share(settings, Trackers.Kind.REVENANT);
        assertEquals("Top", settings.get("hud.zealots_profit.border"));
        assertNull(settings.get("hud.zealots_profit.drops"));
        assertEquals("3", settings.get("hud.zealots_profit.quiet"));
        assertNull(settings.get("hud.zealots_profit.time"));
    }

    @Test
    void keepsTheOldStyles() {
        Map<String, String> outline = new HashMap<>(Map.of("hud.tiles.style", "Outline"));
        assertTrue(TileLook.move(outline));
        assertEquals(Map.of(TileLook.BORDER, "All around"), outline);
        Map<String, String> plain = new HashMap<>(Map.of("hud.tiles.style", "Plain"));
        assertTrue(TileLook.move(plain));
        assertEquals(Map.of(TileLook.BORDER, "None", TileLook.BEHIND, "None"), plain);
        assertFalse(TileLook.move(plain));

        for (String side : List.of("left", "right", "top", "bottom")) {
            assertEquals(side.equals("left") || side.equals("right"), look("Left and right", "Dark").has(side));
            assertEquals(side.equals("top"), look("Top", "Dark").has(side));
            assertTrue(look("All around", "Dark").has(side));
            assertFalse(look("None", "Dark").has(side));
        }
        assertEquals(Tint.flat(0x101018), look("Left", "Dark").background());
        assertEquals(new Tint(0x3A0D60, 0x0D3A60, true), look("Left", "#3A0D60 >> #0D3A60").background());
        assertEquals(Shade.values().length, Stream.of(Shade.values()).map(shade -> look("Left", shade.name()).background()).distinct().count());
    }

    @Test
    void putsAllTrackersOnOnePage() {
        int[][] sizes = {{100, 50}, {80, 90}, {100, 20}};
        int[][] places = TrackerPreviewScreen.places(sizes, 1, 210, 100);
        assertEquals(places[0][0], places[2][0]);
        assertEquals(56, places[2][1]);
        assertEquals(106, places[1][0] - places[0][0]);
        assertNull(TrackerPreviewScreen.places(sizes, 1, 210, 80));
        assertNull(TrackerPreviewScreen.places(sizes, 1, 90, 1000));
    }

    private static TileLook look(String border, String behind) {
        return new TileLook(border, behind, Tint.read("Amber"), null, null);
    }
}
