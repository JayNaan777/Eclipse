package dev.eclipse.live;

import dev.eclipse.Eclipse;
import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** Kinds of server messages that can stay out of the chat, besides those of SlayerLine. Everything in Eclipse that reads the chat still sees them. */
enum ServerChatter {
    /** The Warden and the Disturbed. Loot and who placed goop stay. */
    BOSSES("The Warden (?:unleashes a|summons \\d+) ", "DARKNESS The Warden", "SONIC BOOM You took ", "MANA DRAIN You lost ",
        "(?:\\[[A-Z ]+] )?(?:Rift (?:Slime|Colony|Corruptor|Devourer)|The Disturbed) ?[:>]", "Rift (?:Slime|Colony|Corruptor|Devourer)\\b", "GOO TIDE ", "IT RISES under you!", "It (?:sheds a|pulls itself back|bursts into pieces|is coming up|drags you under|stops moving|spits you back)",
        "The (?:rift (?:is crumbling|slime swells|swallows everything|throws you|falls silent)|ground (?:is shaking|begins to shake|bulges under|softens under)|slime (?:hurls you|sinks into)|island (?:itself starts|pulls itself)|corruption (?:begins|tide)|lance runs you)",
        "Corruption rains from the sky!", "Stones tear loose and ", "Something is coming up through the altar!", "What was left of it dissolves", "A (?:dreg crawls back|glob reaches the core)", "\\d+ pieces? of it (?:is|are) still ", "Your bowstring turns to smoke", "\\?\\?\\? \\.\\.\\.under you"),
    ABILITIES("(?:OOPS! )?You (?:don't|do not) have enough mana", "This ability is on cooldown", "Your .+ hit [\\d,]+ enem(?:y|ies) for ", "Salvation found nothing "),
    /** Chances, with or without a drop. The drop has a message of its own. */
    ROLLS("\\[Debug] ", "(?:MOST WANTED|RIFT OVERFLOW) +Roll ", "[\\d.]+ +.+\\( *[\\d.]+ \\| [^)]*\\)", ".+ rolled like .+! Loot number: ", "\\d+ item odds \\(hover\\)"),
    JOINS("\\[[+-]] (?:\\[[A-Z+]+] )?\\w{1,16}\\s*$"),
    /** Those of others, which are a module of their own. The game says "You" about yours. */
    DEATHS("(?:\\[[A-Z+]+] *)?(?!You\\b)\\w{1,16} +(?:was (?:killed|slain) by |died\\b|(?:burned|froze|starved) to death|fell (?:into|from|out|to) |drowned\\b|suffocated\\b)"),
    CALENDAR("ADVENT CALENDAR +(?:\\[[A-Z+]+] )?\\w{1,16} opened a present ");

    static final String DEATH_HIDER = "death_hider";
    private static final int CLOSE = 1 << 8;
    /** So that missed by exactly as much still counts as close. */
    private static final double ROUNDING = 1e-9;
    private static final Pattern MISS = Pattern.compile("(?i)\\b(?:miss|nothing)\\b(?! chance)|item odds");
    private static final Pattern MISSED_BY = Pattern.compile("(?i)\\b(?:to hit|margin) +(\\d[\\d,.]*)");
    private static final Pattern ROLLED = Pattern.compile("(?i)^(?:\\[debug] *)?(?:.*?\\broll +)?(\\d[\\d,.]*)");
    private static final Pattern ODDS = Pattern.compile("\\b1 ?/ ?(\\d[\\d,.]*)");

    final String key = "hide_chatter." + name().toLowerCase(Locale.ROOT);
    private final Pattern start;

    ServerChatter(String... starts) {
        start = Pattern.compile(String.join("|", starts));
    }

    boolean has(String line) {
        return start.matcher(Text.plain(line)).lookingAt();
    }

    private boolean hidden() {
        return this == DEATHS ? Eclipse.CONFIG.on(DEATH_HIDER, true) : Eclipse.CONFIG.on("hide_chatter", false) && Eclipse.CONFIG.get(key, "Hidden").equals("Hidden");
    }

    /** What is switched on, as bits, so a change is easy to notice. */
    static int chosen() {
        int bits = 0;
        for (ServerChatter kind : values()) if (kind.hidden()) bits |= 1 << kind.ordinal();
        if (Eclipse.CONFIG.on("hide_chatter", false) && Eclipse.CONFIG.get(ROLLS.key, "").equals("Close ones")) bits |= CLOSE;
        return bits;
    }

    /** How far a close roll can be from the drop. Not a float, because it can be tiny. */
    static double close() {
        double saved = Range.read(Eclipse.CONFIG.get("hide_chatter.close", ""));
        return Double.isNaN(saved) ? 3 : saved;
    }

    static boolean hides(int chosen, double close, String line) {
        for (ServerChatter kind : values()) if ((chosen & 1 << kind.ordinal()) != 0 && kind.has(line)) return true;
        return (chosen & CLOSE) != 0 && ROLLS.has(line) && missedBy(Text.plain(line)) > close + ROUNDING;
    }

    /** How far a roll was from the drop, 0 when it hit, and endless when the message does not say. */
    static double missedBy(String line) {
        if (!MISS.matcher(line).find()) return 0;
        Matcher by = MISSED_BY.matcher(line);
        if (by.find()) return number(by);
        Matcher rolled = ROLLED.matcher(line);
        Matcher odds = ODDS.matcher(line);
        return rolled.find() && odds.find() && number(odds) > 0 ? Math.max(0, number(rolled) - 100 / number(odds)) : Double.POSITIVE_INFINITY;
    }

    private static double number(Matcher found) {
        return Text.amount(found.group(1).replaceFirst("[,.]+$", ""));
    }
}
