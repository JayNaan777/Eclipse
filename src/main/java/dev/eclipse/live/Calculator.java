package dev.eclipse.live;

import dev.eclipse.Eclipse;
import java.math.BigDecimal;
import java.math.MathContext;
import java.math.RoundingMode;
import java.util.Locale;
import net.fabricmc.fabric.api.client.screen.v1.ScreenKeyboardEvents;
import net.fabricmc.fabric.api.event.Event;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.ChatScreen;

/** Works out "=1.5m*3" in the chat box. Enter puts the result there instead of sending it. */
final class Calculator {
    private Event<?> attached;

    void tick(Minecraft mc) {
        if (!(mc.screen instanceof ChatScreen screen) || !Eclipse.CONFIG.on("chat_calculator", true)) return;
        EditBox box = chatBox(screen);
        if (box == null) return;
        BigDecimal result = result(box.getValue());
        if (result != null) box.setSuggestion(" = " + String.format(Locale.ENGLISH, "%,.2f", result).replaceFirst("\\.?0+$", ""));
        // Every new screen, and every resize, comes with a fresh event.
        var event = ScreenKeyboardEvents.allowKeyPress(screen);
        if (event == attached) return;
        attached = event;
        event.register((current, key) -> LiveMod.ask("Chat calculator", true, () -> {
            BigDecimal answer = key.isConfirmation() && screen.getFocused() == box && Eclipse.CONFIG.on("chat_calculator", true) ? result(box.getValue()) : null;
            if (answer != null) screen.insertText(answer.toPlainString(), true);
            return answer == null;
        }));
    }

    /** The chat box itself comes first, the search box is added after it. */
    static EditBox chatBox(ChatScreen screen) {
        return screen.children().stream().filter(EditBox.class::isInstance).map(EditBox.class::cast).findFirst().orElse(null);
    }

    /** The answer to a sum that starts with "=", or null when it is none. */
    static BigDecimal result(String text) {
        if (!text.startsWith("=")) return null;
        try {
            Sum sum = new Sum(text.substring(1).replaceAll("[\\s,]", "").toLowerCase(Locale.ROOT));
            BigDecimal answer = sum.add();
            if (sum.at < sum.text.length() || answer.precision() - answer.scale() > 18) return null;
            BigDecimal rounded = answer.setScale(2, RoundingMode.HALF_UP).stripTrailingZeros();
            return rounded.scale() < 0 ? rounded.setScale(0) : rounded;
        } catch (ArithmeticException | NumberFormatException e) {
            return null; // divided by zero, or not finished typing
        }
    }

    /** Reads from left to right; brackets first, then times and divide, then plus and minus. */
    private static final class Sum {
        private final String text;
        private int at;

        Sum(String text) {
            this.text = text;
        }

        private boolean next(char wanted) {
            if (at >= text.length() || text.charAt(at) != wanted) return false;
            at++;
            return true;
        }

        BigDecimal add() {
            BigDecimal value = times();
            while (true) {
                if (next('+')) value = value.add(times(), MathContext.DECIMAL64);
                else if (next('-')) value = value.subtract(times(), MathContext.DECIMAL64);
                else return value;
            }
        }

        private BigDecimal times() {
            BigDecimal value = number();
            while (true) {
                if (next('*') || next('x')) value = value.multiply(number(), MathContext.DECIMAL64);
                else if (next('/')) value = value.divide(number(), MathContext.DECIMAL64);
                else return value;
            }
        }

        private BigDecimal number() {
            if (next('-')) return number().negate();
            if (next('(')) {
                BigDecimal value = add();
                if (!next(')')) throw new NumberFormatException("open bracket");
                return value;
            }
            int start = at;
            while (at < text.length() && (Character.isDigit(text.charAt(at)) || text.charAt(at) == '.')) at++;
            BigDecimal value = new BigDecimal(text.substring(start, at));
            return next('k') ? value.scaleByPowerOfTen(3) : next('m') ? value.scaleByPowerOfTen(6) : next('b') ? value.scaleByPowerOfTen(9) : value;
        }
    }
}
