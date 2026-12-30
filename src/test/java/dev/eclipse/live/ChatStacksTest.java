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

    @Test
    void renewsWhatWaitedForAFilm() {
        say(100, "Before");
        say(120, "RARE DROP! Golden Egg", "Hi");
        ChatAlerts.renew(history, 120, 400, stacks);
        assertEquals(List.of(400, 400, 100), history.stream().map(GuiMessage::addedTime).toList());
        say(410, "Hi");
        assertEquals(List.of("Hi x2", "RARE DROP! Golden Egg", "Before"), shown());
        assertEquals(1 + 0.5 / 280, ChatSize.share(320, 40, 320, 900), 1e-9);
        assertEquals(2 + 0.5 / 280, ChatSize.share(2000, 40, 320, 600), 1e-9);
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
