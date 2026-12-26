package dev.eclipse.live;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Collectors;

/** Eyes placed for the next dragon, and which one came, from the server's chat messages. */
final class DragonInfo {
    private static final Pattern EYES = Pattern.compile("(?i)(\\w{1,16}) placed an? \\w+ eye!.*\\((\\d+/\\d+)\\)");
    private static final Pattern SPAWNED = Pattern.compile("(?i)the (\\w+) dragon has spawned");
    private static final Pattern DOWN = Pattern.compile("(?i)dragon down|dragon has de-spawned|the egg has spawned|dragon egg has respawned");
    private static final long OLD = 600_000;

    private static final Pattern EGG = Pattern.compile("(?i)dragon egg is respawning in (\\d{1,4}) (second|minute)");

    private String text = "";
    /** Who placed how many eyes. */
    private final Map<String, Integer> placed = new LinkedHashMap<>();
    private long egg = Long.MIN_VALUE;
    private long since;

    /** The dragon that just spawned, or an empty text. */
    String chat(String line, String player, long now) {
        if (!ServerText.fromServer(line)) return "";
        Matcher eyes = EYES.matcher(line);
        Matcher spawned = SPAWNED.matcher(line);
        Matcher respawning = EGG.matcher(line);
        if (eyes.find()) {
            String name = eyes.group(1).equalsIgnoreCase("you") ? player : eyes.group(1);
            placed.merge(name, 1, Integer::sum);
            Integer mine = placed.get(player);
            text = eyes.group(2) + " eyes" + (mine == null ? "" : ", " + mine + " yours");
        } else if (spawned.find()) {
            text = spawned.group(1);
            placed.clear();
            egg = now;
        } else if (DOWN.matcher(line).find()) {
            text = "";
            placed.clear();
            egg = now;
        } else if (respawning.find()) {
            text = "";
            placed.clear();
            egg = now + Long.parseLong(respawning.group(1)) * (respawning.group(2).equalsIgnoreCase("minute") ? 60_000 : 1000);
        } else {
            return "";
        }
        since = now;
        return text.isEmpty() || text.contains(" eyes") ? "" : text;
    }

    /** The same, and below it who placed the eyes. */
    String list(long now) {
        String first = text(now);
        if (!first.contains(" eyes")) return first;
        return first + placed.entrySet().stream().sorted(Map.Entry.<String, Integer>comparingByValue().reversed()).map(entry -> "\n" + entry.getKey() + " " + entry.getValue()).collect(Collectors.joining());
    }

    String text(long now) {
        // An unfinished set of eyes, or a dragon you flew away from, is old news at some point.
        if (now - since > OLD) return "";
        if (text.isEmpty()) return egg > now ? "egg in " + SlayerTimer.time(egg - now) : "";
        return text.contains(" eyes") ? text : text + " " + SlayerTimer.time(now - since);
    }
}
