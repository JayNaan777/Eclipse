package dev.eclipse.live;

import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** Times a slayer quest from the sidebar and the chat: quest start to boss spawn, then boss spawn to kill. */
final class SlayerTimer {
    private enum Phase { NONE, QUEST, BOSS, SLAIN }

    /** The sidebar can blink out while it is rebuilt or the world changes. */
    private static final long GONE_AFTER = 5000;
    private static final Pattern SPAWNING = Pattern.compile("\\W*SLAYER BOSS SPAWNING");
    private static final Pattern SLAIN = Pattern.compile("\\W*(?:NICE! )?SLAYER BOSS SLAIN");
    private static final Pattern OVER = Pattern.compile("(?i)\\W*slayer quest (?:failed|cancelled)");
    // The bosses of DragSim's slayers. The strongest have no number.
    private static final Pattern NAME = Pattern.compile("(?m)^[^\\w\\n]*((?:revenant horror|atoned horror|voidgloom seraph|riftborn seraph|voidbound|umbral wyrmling|dreadfang drake|abyssal harbinger|endermauler|nihil|sven packmaster|fenrir)[a-z, ]*)$");

    /** The last question and its answer, because the sidebar stays the same for a long time. */
    private static String asked = "";
    private static String named = "";

    private Phase phase = Phase.NONE;
    private long since;
    private long lastSeen;
    private long spawnTook;
    private long killTook;
    /** When the chat last said something, which is quicker than the sidebar and right when they differ. */
    private long told;
    private boolean toldEver;
    private String boss = "";
    private boolean killed;

    void chat(String line, long now) {
        if (SPAWNING.matcher(line).lookingAt()) enter(Phase.BOSS, now);
        else if (SLAIN.matcher(line).lookingAt()) enter(Phase.SLAIN, now);
        else if (OVER.matcher(line).lookingAt()) enter(Phase.NONE, now);
        else return;
        lastSeen = told = now;
        toldEver = true;
    }

    String update(String sidebar, long now) {
        String named = name(sidebar);
        if (!named.isEmpty()) boss = named;
        Phase seen = sidebar.contains("boss slain") ? Phase.SLAIN
            : sidebar.contains("slay the boss") ? Phase.BOSS
            : sidebar.contains("slayer quest") || !named.isEmpty() ? Phase.QUEST
            : Phase.NONE;

        if (seen != Phase.NONE) lastSeen = now;
        if (seen == Phase.NONE) {
            if (phase != Phase.SLAIN && now - lastSeen > GONE_AFTER) phase = Phase.NONE;
        } else if (!toldEver || now - told > GONE_AFTER && !(phase == Phase.BOSS && seen == Phase.QUEST)) {
            // The sidebar names the quest all the time, so after a spawn in chat that is no new quest.
            enter(seen, now);
        }

        return switch (phase) {
            case NONE -> "-";
            case QUEST -> "Spawning " + time(now - since);
            case BOSS -> "Boss " + time(now - since);
            case SLAIN -> killTook == 0 ? "Slain" : "Slain " + time(killTook) + (spawnTook == 0 ? "" : ", spawn " + time(spawnTook));
        };
    }

    private void enter(Phase next, long now) {
        if (next == phase) return;
        switch (next) {
            case BOSS -> spawnTook = phase == Phase.QUEST ? now - since : 0;
            case SLAIN -> {
                killTook = phase == Phase.BOSS ? now - since : 0;
                killed = phase == Phase.BOSS;
            }
            default -> { }
        }
        phase = next;
        since = now;
    }

    /** How long the last kill took, or 0 when its start was not seen. */
    long took() {
        return killTook;
    }

    boolean fighting() {
        return phase == Phase.BOSS;
    }

    /** The boss you just killed after seeing it alive, only once, or an empty text. */
    String takeKill() {
        if (!killed) return "";
        killed = false;
        return boss.isEmpty() ? "Slayer boss" : boss;
    }

    /** The slayer boss in the sidebar, such as "Voidgloom Seraph IV", or an empty text. */
    static String name(String sidebar) {
        if (!sidebar.equals(asked)) {
            named = find(sidebar);
            asked = sidebar;
        }
        return named;
    }

    private static String find(String sidebar) {
        Matcher found = NAME.matcher(sidebar);
        if (!found.find()) return "";
        String upper = Pattern.compile("\\b[a-z]").matcher(found.group(1).strip()).replaceAll(letter -> letter.group().toUpperCase(Locale.ROOT));
        return Pattern.compile(" [IiVv]+$").matcher(upper).replaceFirst(number -> number.group().toUpperCase(Locale.ROOT));
    }

    static String time(long millis) {
        return "%d:%02d.%d".formatted(millis / 60_000, millis / 1000 % 60, millis / 100 % 10);
    }
}
