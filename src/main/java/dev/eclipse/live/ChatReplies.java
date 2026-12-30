package dev.eclipse.live;

import dev.eclipse.Eclipse;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.ThreadLocalRandom;
import java.util.regex.Pattern;
import net.minecraft.client.Minecraft;

/** Answers commands such as !ping for the player. */
final class ChatReplies {
    /** Who asked what, and the command that answers in the same chat. */
    record Question(String from, String command, String answerWith, String words) {}

    private static final Pattern ASKED = Pattern.compile("(?i)(?:(party|guild|from|to)(?: >)? )?(?:\\[[^]]*] ?)*(\\w{1,16})(?: ?\\[[^]]*])* ?: !(\\w+)\\s*(.*)");
    private static final List<String> BALL = List.of("Yes", "No", "Maybe", "Definitely", "Ask again later", "Better not", "Looks good", "I doubt it");
    /** Between two messages, so nobody can make you spam. */
    private static final long PAUSE = 2500;
    /** As much of a reason as a banner has room for. */
    private static final int REASON = 60;

    /** The game takes no longer message. */
    private static final int MOST = 200;

    private final ServerSpeed speed;
    private long lastSent = -PAUSE;
    private String waiting;
    private long due;

    ChatReplies(ServerSpeed speed) {
        this.speed = speed;
    }

    void chat(Minecraft mc, String line) {
        long now = System.nanoTime() / 1_000_000;
        if (mc.player == null || now - lastSent < PAUSE) return;
        if (!Eclipse.CONFIG.on("chat_commands", true)) return;
        Question question = question(line, Eclipse.CONFIG.get("chat_commands.chats", "Party"), mc.getUser().getName());
        String own = question == null ? null : own(question.command, Widget.OWN_REPLIES.pairs());
        String command = question == null ? null : own != null ? question.answerWith + " " + own : question.command.matches("inv(ite)?") ? invite(question, Widget.PARTY_LIST.mayInvite(mc.getUser().getName())) : question.command.matches("w(arp)?") ? warp(question) : answer(mc, question);
        // You are in your own party.
        if (command == null || command.equals("p invite " + mc.getUser().getName())) return;
        lastSent = now;
        waiting = command;
        // Guild and public chat refuse a message right after another.
        due = now + (question.answerWith.isEmpty() || question.answerWith.equals("guildchat") ? 2000 : 0);
    }

    void tick(Minecraft mc) {
        if (waiting == null || System.nanoTime() / 1_000_000 < due) return;
        String command = waiting;
        waiting = null;
        if (mc.player == null) return;
        if (!command.startsWith(" ")) {
            mc.player.connection.sendCommand(command);
            return;
        }
        if (!Widget.CHANNEL.isPublic()) {
            mc.player.connection.sendCommand("allchat" + command);
            return;
        }
        mc.player.connection.sendChat(command.strip());
    }

    /** The command that invites the player someone names, or else who asks. Null when that is nobody, or someone who is in the party already, or when only others in your party can do it. */
    static String invite(Question question, boolean may) {
        if (!may && question.answerWith.equals("pc")) return null;
        String player = question.words.split(" ", 2)[0];
        if (player.isEmpty() && !question.answerWith.equals("pc")) player = question.from;
        // Others write this, so nothing but a name gets into the command.
        return player.matches("\\w{1,16}") ? "p invite " + player : null;
    }

    /** Brings your party to you, which only its leader can. Null in every other chat. */
    static String warp(Question question) {
        return question.answerWith.equals("pc") ? "p warp" : null;
    }

    /** Your own answer to a command, or null. */
    static String own(String command, Map<String, String> answers) {
        String answer = answers.getOrDefault(command, answers.get("!" + command));
        return answer == null || answer.length() <= MOST ? answer : answer.substring(0, MOST);
    }

    /** What the banner says when someone writes !dt or !downtime in one of your chats, or an empty text. */
    static String downtime(String message) {
        Question question = question(Text.plain(message), "All", "");
        if (question == null || !question.command.matches("dt|downtime")) return "";
        // From the whole message, because the plain one has lost letters such as ü.
        String reason = Text.uncoloured(message).replaceFirst("(?i)^.*?: *!(?:dt|downtime)\\b", "").strip();
        return question.from + " needs downtime" + (reason.isEmpty() ? "" : ": " + (reason.length() <= REASON ? reason : reason.substring(0, REASON).strip() + "..."));
    }

    /** The question in a chat line, or null when there is none or that chat is switched off. Your own count in every chat. */
    static Question question(String line, String chats, String me) {
        var found = ASKED.matcher(line);
        if (!found.lookingAt()) return null;
        String chat = found.group(1) == null ? "public" : found.group(1).toLowerCase(Locale.ROOT);
        String from = chat.equals("to") ? me : found.group(2);
        boolean mine = !me.isEmpty() && from.equals(me);
        if ((chat.equals("public") || chat.equals("to")) && !mine) return null;
        if (!mine && !chat.equals("party") && !chats.equals("All") && !chats.toLowerCase(Locale.ROOT).contains(chat)) return null;
        String answerWith = switch (chat) {
            case "party" -> "pc";
            // On DragSim /gc is the global chat.
            case "guild" -> "guildchat";
            case "public" -> "";
            default -> "msg " + found.group(2);
        };
        return new Question(from, found.group(3).toLowerCase(Locale.ROOT), answerWith, found.group(4));
    }

    /** The whole command that answers, or null for a question it does not know. */
    private String answer(Minecraft mc, Question question) {
        ThreadLocalRandom random = ThreadLocalRandom.current();
        boolean party = question.answerWith.equals("pc") || question.from.equals(mc.getUser().getName());
        String answer = switch (question.command) {
            case "ping" -> {
                String ping = Widget.ping(mc);
                // The first measured one is still on its way.
                var info = mc.getConnection().getPlayerInfo(mc.player.getUUID());
                yield "Ping: " + (ping.equals("-") && info != null ? info.getLatency() + " ms" : ping);
            }
            case "tps" -> "TPS: %.1f".formatted(speed.tps());
            case "time" -> "Time: " + LocalTime.now().format(DateTimeFormatter.ofPattern("HH:mm"));
            // Where you are is nobody else's business than your party's, unless you say it yourself.
            case "coords", "location", "loc" -> party ? "x: %d, y: %d, z: %d".formatted(mc.player.getBlockX(), mc.player.getBlockY(), mc.player.getBlockZ()) : null;
            case "holding" -> "Holding: " + (mc.player.getMainHandItem().isEmpty() ? "nothing" : Text.uncoloured(mc.player.getMainHandItem().getHoverName().getString()));
            case "cf" -> random.nextBoolean() ? "Heads" : "Tails";
            case "8ball" -> BALL.get(random.nextInt(BALL.size()));
            default -> null;
        };
        return answer == null ? null : question.answerWith + " " + answer;
    }
}
