package dev.eclipse.live;

import dev.eclipse.Eclipse;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.ThreadLocalRandom;
import java.util.regex.Pattern;
import net.minecraft.client.Minecraft;

/** Sends short messages for the player: "gg" after the messages they choose, and answers to commands such as !ping. */
final class ChatReplies {
    /** Who asked what, and the command that answers in the same chat. */
    record Question(String command, String answerWith, String words) {}

    private static final Pattern ASKED = Pattern.compile("(?i)(?:(party|guild) > |from )(?:\\[[^]]*] ?)*(\\w{1,16})(?: ?\\[[^]]*])* ?: !(\\w+)\\s*(.*)");
    private static final List<String> BALL = List.of("Yes", "No", "Maybe", "Definitely", "Ask again later", "Better not", "Looks good", "I doubt it");
    /** Between two messages, so nobody can make you spam. */
    private static final long PAUSE = 2500;
    private static final long GG_PAUSE = 15_000;

    private final PhraseList ggAfter;
    private final ServerSpeed speed;
    private long lastSent = -PAUSE;
    private long lastGg = -GG_PAUSE;

    ChatReplies(PhraseList ggAfter, ServerSpeed speed) {
        this.ggAfter = ggAfter;
        this.speed = speed;
    }

    void chat(Minecraft mc, String line) {
        long now = System.nanoTime() / 1_000_000;
        if (mc.player == null || now - lastSent < PAUSE) return;
        // Only server messages count, or anyone could make you say it.
        if (now - lastGg >= GG_PAUSE && ServerText.fromServer(line) && ggAfter.in(line)) {
            lastGg = lastSent = now;
            String where = Eclipse.CONFIG.get("auto_gg.chat", "Public");
            if (where.equals("Party")) mc.player.connection.sendCommand("pc gg");
            else ChatGuard.send(mc, "gg");
            return;
        }
        if (!Eclipse.CONFIG.on("chat_commands", false)) return;
        Question question = question(line, Eclipse.CONFIG.get("chat_commands.chats", "Party"));
        String answer = question == null ? null : answer(mc, question);
        if (answer == null) return;
        lastSent = now;
        mc.player.connection.sendCommand(question.answerWith + " " + answer);
    }

    /** The question in a chat line, or null when there is none or that chat is switched off. */
    static Question question(String line, String chats) {
        var found = ASKED.matcher(line);
        if (!found.lookingAt()) return null;
        String chat = found.group(1) == null ? "private" : found.group(1).toLowerCase(Locale.ROOT);
        if (!chat.equals("party") && !chats.equals("All") && !chats.toLowerCase(Locale.ROOT).contains(chat)) return null;
        String answerWith = switch (chat) {
            case "party" -> "pc";
            // On DragSim /gc is the global chat.
            case "guild" -> "guildchat";
            default -> "msg " + found.group(2);
        };
        return new Question(found.group(3).toLowerCase(Locale.ROOT), answerWith, found.group(4));
    }

    private String answer(Minecraft mc, Question question) {
        ThreadLocalRandom random = ThreadLocalRandom.current();
        return switch (question.command) {
            case "ping" -> "Ping: " + Widget.ping(mc);
            case "tps" -> "TPS: %.1f".formatted(speed.tps());
            case "time" -> "Time: " + LocalTime.now().format(DateTimeFormatter.ofPattern("HH:mm"));
            // Where you are is nobody else's business than your party's.
            case "coords" -> question.answerWith.equals("pc") ? "x: %d, y: %d, z: %d".formatted(mc.player.getBlockX(), mc.player.getBlockY(), mc.player.getBlockZ()) : null;
            case "holding" -> "Holding: " + (mc.player.getMainHandItem().isEmpty() ? "nothing" : Text.uncoloured(mc.player.getMainHandItem().getHoverName().getString()));
            case "cf" -> random.nextBoolean() ? "Heads" : "Tails";
            case "8ball" -> BALL.get(random.nextInt(BALL.size()));
            default -> null;
        };
    }
}
