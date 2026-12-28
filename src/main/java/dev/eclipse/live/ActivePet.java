package dev.eclipse.live;

import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** The pet you have out, from what chat says about it. Without its level when chat does not tell. */
final class ActivePet {
    private static final Pattern OUT = Pattern.compile("(?:Autopet equipped your|You summoned your|Activated(?: your)?) ((?:\\[Lvl \\d+] )?.+?) *!.*");
    private static final Pattern AWAY = Pattern.compile("(?:You despawned your|Deactivated) .+!");
    private static final Pattern LEVEL = Pattern.compile("Your (.+?) +leveled up to level (\\d+)!");

    private ActivePet() {}

    /** Which one it is after this line of chat. */
    static String after(String line, String before) {
        Matcher out = OUT.matcher(line);
        if (out.matches()) return out.group(1);
        if (AWAY.matcher(line).matches()) return "";
        Matcher level = LEVEL.matcher(line);
        return level.matches() && before.replaceFirst("^\\[Lvl \\d+] ", "").equals(level.group(1)) ? "[Lvl " + level.group(2) + "] " + level.group(1) : before;
    }
}
