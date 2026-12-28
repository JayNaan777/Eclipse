package dev.eclipse.live;

import static org.junit.jupiter.api.Assertions.assertEquals;

import dev.eclipse.live.ChatTabs.Tab;
import java.util.Arrays;
import java.util.List;
import org.junit.jupiter.api.Test;

final class ChatTabsTest {
    @Test
    void sortsMessages() {
        assertEquals(List.of(Tab.ALL, Tab.PARTY), tabs("§9Party §8> §b[MVP] Steve§f: guild > hi"));
        assertEquals(List.of(Tab.ALL, Tab.GUILD), tabs("§2Guild > §fAlex: hello"));
        assertEquals(List.of(Tab.ALL, Tab.GUILD), tabs("Officer > Alex: hello"));
        assertEquals(List.of(Tab.ALL, Tab.PRIVATE), tabs("§dFrom §b[VIP] Steve§7: hey"));
        assertEquals(List.of(Tab.ALL, Tab.INSTANCE), tabs("Instance > [MVP] Alex: hello"));
        assertEquals(List.of(Tab.ALL, Tab.PRIVATE), tabs("To Alex: hey"));
        assertEquals(List.of(Tab.ALL), tabs("Steve: party > is my favourite"));
        assertEquals(List.of(Tab.ALL), tabs("To start, talk to the NPC"));
    }

    private static List<Tab> tabs(String message) {
        return Arrays.stream(Tab.values()).filter(tab -> tab.shows(message)).toList();
    }
}
