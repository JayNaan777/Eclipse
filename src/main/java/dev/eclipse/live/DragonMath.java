package dev.eclipse.live;

import java.math.BigDecimal;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** Solves the sum the Golden Dragon asks for. */
final class DragonMath {
    private static final Pattern ASKED = Pattern.compile("Find the answer to\\s*(-?[\\d.]+)\\s*([-+*/x×÷])\\s*(-?[\\d.]+)\\s*\\?");

    private DragonMath() {}

    /** The answer, or an empty text when nothing was asked. */
    static String answer(String line) {
        Matcher asked = ASKED.matcher(Text.uncoloured(line));
        if (!asked.find()) return "";
        String sign = asked.group(2).replace('×', '*').replace('÷', '/');
        BigDecimal answer = Calculator.result("=" + asked.group(1) + sign + asked.group(3));
        return answer == null ? "" : answer.toPlainString();
    }
}
