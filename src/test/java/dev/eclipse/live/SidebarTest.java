package dev.eclipse.live;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import java.util.stream.Stream;
import net.minecraft.network.chat.Component;
import org.junit.jupiter.api.Test;

final class SidebarTest {
    private static List<String> tidy(String hidden, String... lines) {
        return Sidebar.tidy(Stream.of(lines).map(line -> (Component) Component.literal(line)).toList(), line -> line.contains(hidden)).stream().map(Component::getString).toList();
    }

    @Test
    void hidesLinesWithoutLeavingGaps() {
        assertEquals(List.of("01/01/27", "", "Purse: 5", "", "www"), tidy("Bits", "01/01/27", "\u00a7a ", "Purse: 5", "Bits: 3", " ", "www"));
        assertEquals(List.of("a", "", "b"), tidy("x", "x", "", "a", "", "x", "  ", "b", "", "x"));
        assertEquals(List.of(), tidy("x", "", "x"));
    }

    private static String writer(String message) {
        return ChatHeads.writer(message, "Alex"::equals);
    }

    @Test
    void knowsWhoWrote() {
        for (String line : new String[] {"Alex: hi", "[MVP+] Alex: hi", "\u00a78[12] \u00a7b[MVP\u00a7c+\u00a7b] Alex\u00a7f: hi", "Party > [VIP] Alex: hi", "Guild > Alex [Member]: hi", "From [VIP] Alex: hi", "To Alex: hi"}) assertEquals("Alex", writer(line), line);
        // On another server, but with a chat or a rank.
        for (String line : new String[] {"Party > Sam: hi", "[DRAGON] Sam : hi: there"}) assertEquals("Sam", writer(line), line);
        for (String line : new String[] {"Profit: 5", "Sam: hi", "[NPC] Bob: hello", "[BOSS] The Watcher: hello", "RARE DROP! Alex", "Alex joined the party", "You have 3 items: a, b"}) assertEquals("", writer(line), line);
    }

    @Test
    void knowsAShop() {
        assertTrue(ValueGuard.isBuyback("\u00a7aBuyback", List.of()));
        assertTrue(ValueGuard.isBuyback("Null Ovoid", List.of("", "\u00a7eClick to buy back!")));
        assertTrue(ValueGuard.isBuyback("\u00a7aSell Item", List.of()));
        assertFalse(ValueGuard.isBuyback("Sell Instantly", List.of("Click to sell items")));
    }
}
