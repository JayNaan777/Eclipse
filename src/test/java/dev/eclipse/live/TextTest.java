package dev.eclipse.live;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import org.junit.jupiter.api.Test;

final class TextTest {
    @Test
    void oneOddEntryDoesNotCostTheOthers() {
        String good = "{\"id\":\"goop\",\"best_bid\":5,\"buys\":[],\"sells\":[]}";
        assertEquals(java.util.Set.of("goop"), Market.parse("{\"products\":[{\"id\":null},7," + good + ",{\"id\":\"x\",\"best_bid\":\"many\",\"buys\":{}}]}").bazaar().keySet());
        assertEquals(0, Market.number(com.google.gson.JsonParser.parseString("{\"a\":\"many\"}").getAsJsonObject(), "a"));
        assertEquals("", Market.text(com.google.gson.JsonParser.parseString("{\"a\":[]}").getAsJsonObject(), "a"));
        assertEquals("its answer was broken", Market.why(new java.util.concurrent.CompletionException(assertThrows(RuntimeException.class, () -> Market.parse("{\"products\":[")))));
        assertThrows(RuntimeException.class, () -> Market.parse("{\"products\":[{\"name\":\"goop\"}]}"));
        assertEquals(java.util.Set.of("goop"), Catalog.parse("{\"items\":{\"a\":{\"name\":\"Goop\"},\"b\":{},\"c\":{\"name\":\"Rag\",\"color\":\"1,2,x\"}}}").items().keySet());
    }

    @Test
    void readsWholeNumbers() {
        assertEquals(1_250, Text.whole("1,250"));
        assertEquals(0, Text.whole(",,"));
        assertEquals(999_999_999_999_999_999L, Text.whole("999999999999999999"));
        assertEquals(ChatTabs.Tab.PARTY, ChatTabs.Tab.named("party"));
        assertEquals(ChatTabs.Tab.ALL, ChatTabs.Tab.named("nonsense"));
    }
}
