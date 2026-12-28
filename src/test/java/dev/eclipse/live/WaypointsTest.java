package dev.eclipse.live;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;

import com.google.gson.Gson;
import com.google.gson.JsonParseException;
import dev.eclipse.live.Waypoints.Waypoint;
import java.util.List;
import org.junit.jupiter.api.Test;

final class WaypointsTest {
    @Test
    void readsWhatItSaves() {
        var saved = List.of(new Waypoint("play.example|minecraft:overworld", "Büro = \"home\"", -12, 64, 300, Shade.GREEN));
        assertEquals(saved, Waypoints.parse(new Gson().toJson(saved)));
        assertEquals(List.of(), Waypoints.parse("[]"));
        assertEquals(List.of(new Waypoint("here", "Old", 1, 2, 3, Shade.AMBER)), Waypoints.parse("[{\"place\":\"here\",\"name\":\"Old\",\"x\":1,\"y\":2,\"z\":3}]"));
    }

    @Test
    void readsPostedCoordinates() {
        assertEquals(new Waypoint("here", "Alex", 12, 64, -300, Shade.BLUE), Waypoints.posted("here", "Party > [MVP+] Alex: x: 12, y: 64, z: -300 come"));
        assertEquals(new Waypoint("here", "Alex", -5, 70, 8, Shade.BLUE), Waypoints.posted("here", "Alex: X -5 Y70 Z8"));
        for (String other : new String[] {"x: 1, y: 2, z: 3", "Alex: x: 12, y: 64", "Alex: lobby 12 64 300", "Alex: x: 999999999999, y: 1, z: 1", ": x 1 y 2"}) {
            assertNull(Waypoints.posted("here", other), other);
        }
    }

    @Test
    void readsWhereAChestIs() {
        assertEquals(new Waypoint("me|minecraft:the_nether", "Large Chest", -1, 64, 300, Shade.GREEN), Waypoints.chest("me", "Large Chest at -1, 64, 300 (the_nether)"));
        assertNull(Waypoints.chest("me", "Ender Chest (1/9)"));
    }

    @Test
    void refusesBrokenData() {
        for (String broken : new String[] {"", "[{", "[null]", "[{\"name\":\"x\"}]", "{}"}) {
            assertThrows(JsonParseException.class, () -> Waypoints.parse(broken), broken);
        }
    }
}
