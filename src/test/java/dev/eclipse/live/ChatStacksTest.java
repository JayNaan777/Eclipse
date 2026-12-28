package dev.eclipse.live;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.multiplayer.chat.GuiMessage;
import net.minecraft.client.multiplayer.chat.GuiMessageSource;
import net.minecraft.network.chat.Component;
import org.junit.jupiter.api.Test;

final class ChatStacksTest {
    private final ChatStacks stacks = new ChatStacks();
    private final List<GuiMessage> history = new ArrayList<>();

    @Test
    void countsRepeats() {
        say(0, "Not enough mana!");
        say(5, "Alex: hi");
        say(10, "Not enough mana!");
        assertEquals(List.of("Not enough mana! x2", "Alex: hi"), shown());
        say(20, "Not enough mana!", "Not enough mana!");
        assertEquals(List.of("Not enough mana! x4", "Alex: hi"), shown());
    }

    @Test
    void startsOverAfterAMinuteOrAClear() {
        say(0, "Saved");
        say(1300, "Saved");
        assertEquals(List.of("Saved", "Saved"), shown());
        history.clear();
        say(1310, "Saved");
        assertEquals(List.of("Saved"), shown());
    }

    @Test
    void leavesDividersAlone() {
        say(0, "-----", "", "-----", "");
        assertEquals(4, history.size());
    }

    private void say(int time, String... lines) {
        List<GuiMessage> fresh = new ArrayList<>();
        for (String line : lines) {
            GuiMessage message = new GuiMessage(time, Component.literal(line), null, GuiMessageSource.SYSTEM_SERVER, null);
            history.addFirst(message);
            fresh.add(message);
        }
        stacks.merge(history, fresh, 1200);
    }

    private List<String> shown() {
        return history.stream().map(message -> message.content().getString()).toList();
    }
}
