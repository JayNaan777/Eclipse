package dev.eclipse.live;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import net.minecraft.core.BlockPos;
import org.junit.jupiter.api.Test;

final class AuctionTotalTest {
    @Test
    void addsUpTheAuctions() {
        List<String> active = List.of("Buy it now: 1,500,000 coins", "Status: Active");
        List<String> sold = List.of("Buy it now: 2m coins", "Status: Sold!");
        List<String> expired = List.of("Buy it now: 9m coins", "Status: Expired");
        assertEquals("If all sell: 1.5M", AuctionTotal.text(List.of(active, expired, List.of("Click to go back"))));
        assertEquals("Sold: 2M, if all sell: 3.5M", AuctionTotal.text(List.of(active, sold)));
        assertEquals("", AuctionTotal.text(List.of(expired)));
    }

    @Test
    void knowsWhoDropsIt() {
        assertEquals("Golden Dragon", DropSources.of("midas jewel"));
        assertEquals("Special Zealots, Voidgloom Seraph III and IV, Riftborn Seraph", DropSources.of("golden eye"));
        assertNull(DropSources.of("dirt"));
    }

    @Test
    void guardsOneAltar() {
        BlockPos altar = new BlockPos(5, 60, 5);
        assertTrue(EyeGuard.same(altar, altar.above()));
        assertFalse(EyeGuard.same(altar, altar.east()));
    }
}
