package dev.eclipse.live;

import java.util.ArrayDeque;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Collectors;

/** Eyes placed for the next dragon, which one came and how you did, from the server's chat messages, and the fight from its sidebar. */
final class DragonInfo {
    private static final Pattern EYES = Pattern.compile("(?i)(\\w{1,16}) placed an? \\w+ eye!.*\\((\\d+/\\d+)\\)");
    private static final Pattern SPAWNED = Pattern.compile("(?i)the (\\w+) dragon has spawned");
    private static final Pattern DOWN = Pattern.compile("(?i)dragon down|dragon has de-spawned|the egg has spawned|dragon egg has respawned");
    private static final Pattern KILLED = Pattern.compile("(?i)\\W*\\w+ dragon down\\b.*");
    private static final Pattern DAMAGE = Pattern.compile("(?i)\\W*your damage: ([\\d,.]+[kmb]?) \\(position #(\\d{1,3})\\).*");
    private static final Pattern HEALTH = Pattern.compile("dragon hp: *([\\d,.]+[kmb]?)");
    private static final Pattern MINE = Pattern.compile("your damage: *([\\d,.]+[kmb]?)");
    private static final long OLD = 600_000;
    /** The damage is told in the lines after "dragon down". */
    private static final long SUMMARY = 5000;
    private static final long RESULT = 60_000;
    private static final long AWAY = 30_000;
    /** How far back it looks for how fast the health falls. */
    private static final long PACE = 15_000;
    private static final long LEAST_PACE = 4000;
    /** What an eye you placed and the first places are worth. */
    private static final int EYE = 150;
    private static final int[] PLACES = {300, 300, 200, 150};

    private static final Pattern EGG = Pattern.compile("(?i)dragon egg is respawning in (\\d{1,4}) (second|minute)");

    private String text = "";
    /** Who placed how many eyes. */
    private final Map<String, Integer> placed = new LinkedHashMap<>();
    private long egg = Long.MIN_VALUE;
    private long since;

    /** Health and when it was that much, the oldest first. */
    private final ArrayDeque<long[]> fall = new ArrayDeque<>();
    private long seen = -AWAY;
    private long left;
    private long most;
    private long mine;
    /** Whether it was there from the start, so the most it had is all it had. */
    private boolean whole;
    private int eyes;
    private long killed = -SUMMARY;
    private String result = "";
    private long told;

    /** The dragon that just spawned, or an empty text. */
    String chat(String message, String player, long now) {
        String came = "";
        for (String line : message.split("\n")) came += read(Text.plain(line), player, now);
        return came;
    }

    private String read(String line, String player, long now) {
        Matcher damage = DAMAGE.matcher(line);
        if (damage.matches() && now - killed < SUMMARY) {
            int place = Integer.parseInt(damage.group(2));
            // Nobody has written down what a later place is worth.
            result = "#" + place + " with " + DamageNumbers.compact(number(damage.group(1))) + (whole && place >= 1 && place <= PLACES.length ? ", score " + (eyes * EYE + PLACES[place - 1]) : "");
            told = now;
            whole = false;
            return "";
        }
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
            this.eyes = placed.getOrDefault(player, 0);
            placed.clear();
            forget();
            whole = true;
            result = "";
            egg = now;
        } else if (DOWN.matcher(line).find()) {
            text = "";
            forget();
            if (KILLED.matcher(line).matches()) killed = now;
            else if (now - killed >= SUMMARY) whole = false;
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

    private void forget() {
        fall.clear();
        left = most = mine = 0;
    }

    /** The lines about the fight. */
    void sidebar(String lines, long now) {
        Matcher health = HEALTH.matcher(lines);
        // The last numbers can stay for a moment.
        if (!health.find() || now - killed < SUMMARY) {
            left = 0;
            return;
        }
        // You were away, and this can be another dragon.
        if (now - seen > AWAY) {
            forget();
            whole &= now - since < AWAY;
        }
        seen = now;
        left = number(health.group(1));
        most = Math.max(most, left);
        Matcher damage = MINE.matcher(lines);
        mine = damage.find() ? number(damage.group(1)) : 0;
        if (fall.isEmpty() || now - fall.getLast()[0] >= 1000) fall.add(new long[] {now, left});
        while (now - fall.getFirst()[0] > PACE) fall.removeFirst();
    }

    /** "3.1M, 41%, 0:48 to go" and "You 1.2M, 28%", or how the last one went. */
    String fight(long now) {
        if (left <= 0) return result.isEmpty() || now - told > RESULT ? "" : result;
        long done = most - left;
        long[] first = fall.getFirst();
        long hit = first[1] - left;
        long pace = now - first[0] < LEAST_PACE || hit <= 0 ? 0 : Math.round((double) left * (now - first[0]) / hit / 1000);
        return DamageNumbers.compact(left) + (whole ? ", " + Math.max(1, Math.round(100.0 * left / most)) + "%" : "") + (pace == 0 || pace >= 3600 ? "" : ", %d:%02d to go".formatted(pace / 60, pace % 60))
            + "\nYou " + DamageNumbers.compact(mine) + (whole && done > 0 ? ", " + Math.min(100, Math.round(100.0 * mine / done)) + "%" : "");
    }

    /** "1,250,000" or "1.25M", and 0 when it is neither. */
    static long number(String text) {
        try {
            char unit = Character.toLowerCase(text.charAt(text.length() - 1));
            double scale = unit == 'k' ? 1e3 : unit == 'm' ? 1e6 : unit == 'b' ? 1e9 : 1;
            return (long) (Double.parseDouble(text.replaceAll("[,kKmMbB]", "")) * scale);
        } catch (NumberFormatException e) {
            return 0;
        }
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
