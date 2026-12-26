package dev.eclipse.live;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;

final class SwapsTest {
    @Test
    void readsPairs() {
        assertArrayEquals(new String[] {"stone", "Glass"}, Swaps.parse(" Stone >  Glass "));
        for (String wrong : new String[] {"", "stone", "stone >", "> glass", "a > b > c"}) assertNull(Swaps.parse(wrong), wrong);
    }

    @Test
    void lengthensCommands() {
        Map<String, String> pairs = Map.of("w", "warp", "/pv", "/profile view");
        assertEquals("warp hub", LiveMod.lengthen("w hub", pairs));
        assertEquals("warp", LiveMod.lengthen("W", pairs));
        assertEquals("profile view Alex", LiveMod.lengthen("pv Alex", pairs));
        assertEquals("warp hub", LiveMod.lengthen("warp hub", pairs));
    }

    @Test
    void readsTheEtherwarpRange() {
        assertEquals(61, Etherwarp.range(List.of("Ability: Ether Transmission SNEAK RIGHT CLICK", "Teleport to your targeted", "block up to 61 blocks away.")));
        assertEquals(57, Etherwarp.range(List.of("Etherwarp")));
        assertEquals(0, Etherwarp.range(List.of("Ability: Instant Transmission", "Teleport 8 blocks ahead")));
    }
}
