package dev.eclipse.live;

import java.util.regex.Pattern;

/** Coins won or lost since it started, and what that makes per hour. */
final class Profit {
    /** Before this, a single sale would look like a fortune per hour. */
    private static final long RATE_AFTER = 60_000;
    private static final Pattern DECIMALS = Pattern.compile("[.,]\\d{1,2}$");

    private long start = -1;
    private long since;
    private long coins;

    void restart() {
        start = -1;
    }

    /** The purse as the sidebar writes it, or an empty text while it is not shown. */
    String update(String purse, long now) {
        // "1.5m" has no digits to spare, so take it as it is.
        if (purse.matches(".*[kKmMbB]")) purse = String.valueOf(Math.max(0, Math.round(Text.amount(purse))));
        String digits = DECIMALS.matcher(purse).replaceFirst("").replaceAll("\\D", "");
        if (!digits.isEmpty() && digits.length() <= 18) {
            coins = Long.parseLong(digits);
            if (start < 0) {
                start = coins;
                since = now;
            }
        }
        if (start < 0) return "-";
        long gain = coins - start;
        long time = now - since;
        return signed(gain) + (time < RATE_AFTER ? "" : ", " + signed(Math.round(gain * 3_600_000.0 / time)) + "/h");
    }

    /** How far the purse is from what you save for, and how long that takes at the rate so far. */
    String towards(double goal, long now) {
        if (start < 0) return "-";
        if (coins >= goal) return "reached, " + DamageNumbers.compact(coins);
        double perHour = now - since < RATE_AFTER ? 0 : (coins - start) * 3_600_000.0 / (now - since);
        return DamageNumbers.compact(coins) + " of " + DamageNumbers.compact(Math.round(goal)) + ", " + (int) (100 * coins / goal) + "%" + (perHour <= 0 ? "" : ", " + SkillXp.time((goal - coins) / perHour) + " left");
    }

    static String signed(long coins) {
        return (coins < 0 ? "-" : "+") + DamageNumbers.compact(Math.abs(coins));
    }
}
