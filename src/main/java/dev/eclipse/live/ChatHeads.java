package dev.eclipse.live;

import dev.eclipse.Eclipse;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.Set;
import java.util.function.Predicate;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.chat.GuiMessage;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.chat.contents.ObjectContents;
import net.minecraft.network.chat.contents.objects.PlayerSprite;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.util.Mth;
import net.minecraft.world.item.component.ResolvableProfile;

/** The head of whoever wrote it before a chat message. Only on the screen: the message itself stays as it came, for the search, copies and alerts. */
final class ChatHeads {
    static final String KEY = "chat_heads";
    private static final Pattern WRITTEN = Pattern.compile("(?i)(?:(party|guild|officer|instance|from|to)(?: >)? )?((?:\\[[^]]*] ?)*)(\\w{2,16})(?: ?\\[[^]]*])* ?: .*");
    /** Those who talk like players. */
    private static final Set<String> OTHERS = Set.of("npc", "boss", "mob", "crowd", "statue", "pet", "server", "system");

    private ChatHeads() {}

    /** Who wrote it, or an empty text when it was no player. Without a chat or a rank in front it can be anything, such as "Profit: 5". */
    static String writer(String message, Predicate<String> online) {
        Matcher found = WRITTEN.matcher(Text.plain(message).strip());
        if (!found.matches()) return "";
        String tags = found.group(2).strip().toLowerCase(Locale.ROOT);
        for (String tag : tags.split("[\\[\\] ]+")) if (OTHERS.contains(tag)) return "";
        return found.group(1) != null || !tags.isEmpty() || online.test(found.group(3)) ? found.group(3) : "";
    }

    /** Its lines on the screen, with the head in the first one when there is one. */
    static List<FormattedCharSequence> lines(Minecraft mc, GuiMessage message, int width) {
        Component head = head(mc, message);
        if (head == null) return message.splitLines(mc.font, width);
        return new GuiMessage(message.addedTime(), Component.empty().append(head).append(" ").append(message.content()), message.signature(), message.source(), message.tag()).splitLines(mc.font, width);
    }

    private static Component head(Minecraft mc, GuiMessage message) {
        var connection = mc.getConnection();
        if (connection == null || !Eclipse.CONFIG.on(KEY, true)) return null;
        String name = writer(message.content().getString(), player -> connection.getPlayerInfo(player) != null);
        if (name.isEmpty()) return null;
        var player = connection.getPlayerInfo(name);
        // Somebody on another server is looked up by name, as the party tile does it.
        var profile = player == null ? ResolvableProfile.createUnresolved(name) : ResolvableProfile.createResolved(player.getProfile());
        return MutableComponent.create(new ObjectContents(new PlayerSprite(profile, true), Optional.of(Component.empty())));
    }

    /** The game's own lines of a message, which get the head as they come in. */
    static final class Lines extends LongChat<GuiMessage.Line> {
        /** The one the game still adds lines of, while all of its own are in here already. */
        private GuiMessage done;

        Lines(List<GuiMessage.Line> before) {
            super(before, LongChat::limit);
        }

        @Override
        public void addFirst(GuiMessage.Line line) {
            Minecraft mc = Minecraft.getInstance();
            GuiMessage message = line.parent();
            if (message != done) {
                if (head(mc, message) == null) {
                    super.addFirst(line);
                    return;
                }
                List<FormattedCharSequence> parts = lines(mc, message, width(mc));
                for (int i = 0; i < parts.size(); i++) super.addFirst(new GuiMessage.Line(message, parts.get(i), i == parts.size() - 1));
            }
            done = line.endOfEntry() ? null : message;
        }
    }

    static int width(Minecraft mc) {
        var chat = mc.gui.getChat();
        return Mth.floor((int) CopyChat.read(chat, "getWidth") / (double) CopyChat.read(chat, "getScale"));
    }
}
