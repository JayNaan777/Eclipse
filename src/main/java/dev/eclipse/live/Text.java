package dev.eclipse.live;

import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

final class Text {
    private static final Pattern COLOURS = Pattern.compile("§.");
    private static final Pattern COLOURS_AND_ICONS = Pattern.compile("§.|[^ -~]");

    private static final Pattern AMOUNT = Pattern.compile("(\\d[\\d,]{0,17}(?:\\.\\d{1,9})?)([kKmMbB]?)");

    private static final Pattern TOKEN = Pattern.compile("(?:github_token\\s*=\\s*)?((?:github_pat_|ghp_)\\w{20,250})");

    private Text() {}

    static String uncoloured(String text) {
        return text.indexOf('§') < 0 ? text : COLOURS.matcher(text).replaceAll("");
    }

    /** Server text without colour codes or icons. */
    static String plain(String text) {
        return text.chars().allMatch(letter -> letter >= ' ' && letter <= '~') ? text.strip() : COLOURS_AND_ICONS.matcher(text).replaceAll("").strip();
    }

    /** The same in lower case, for matching. */
    static String clean(String text) {
        return plain(text).toLowerCase(Locale.ROOT);
    }

    /** The GitHub token in what was copied, or an empty text. */
    static String token(String copied) {
        Matcher found = TOKEN.matcher(copied.strip());
        return found.matches() ? found.group(1) : "";
    }

    /** "1,250.5", "1.5m" or "3k" as a number, or -1 when it is something else. */
    static double amount(String text) {
        Matcher found = AMOUNT.matcher(text.strip());
        if (!found.matches()) return -1;
        double times = switch (found.group(2).toLowerCase(Locale.ROOT)) {
            case "k" -> 1e3;
            case "m" -> 1e6;
            case "b" -> 1e9;
            default -> 1;
        };
        return times * Double.parseDouble(found.group(1).replace(",", ""));
    }

    /** "1,250" as a number, and 0 for commas without a digit. For at most 18 digits. */
    static long whole(String text) {
        String digits = text.replace(",", "");
        return digits.isEmpty() ? 0 : Long.parseLong(digits);
    }

    /** Whether the text has every word of a search, in any order. An empty search fits everything. */
    static boolean hasWords(String text, String search) {
        String lower = text.toLowerCase(Locale.ROOT);
        for (String word : search.toLowerCase(Locale.ROOT).strip().split("\\s+")) if (!lower.contains(word)) return false;
        return true;
    }
}
