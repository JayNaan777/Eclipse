package dev.eclipse.live;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import dev.eclipse.live.StatusText.Letter;
import dev.eclipse.live.StatusText.Sign;
import dev.eclipse.live.StatusText.Style;
import java.util.List;
import org.junit.jupiter.api.Test;

class StatusTextTest {
    private static List<Letter> letters(Style style, String colours, String looks, String text) {
        return StatusText.letters(new Sign("Me", colours, style, looks, text), 1, letter -> 6);
    }

    @Test
    void isSavedAsItWasWritten() {
        Sign sign = new Sign("SomePlayer", "#FF8800 red", Style.FLOW, "ln", "a > b &cwow");
        assertEquals(sign, Sign.parse(sign.toString()));
        // Without colours and looks there is still something between the separators.
        assertEquals(new Sign("Everyone", "white", Style.PLAIN, "", "hi"), Sign.parse(new Sign("Everyone", "", Style.PLAIN, "", "hi").toString()));
        assertNull(Sign.parse("Me > red > Plain > -"));
        assertTrue(sign.above("someplayer", false));
        assertFalse(sign.above("Other", true));
        assertTrue(new Sign("Me", "", Style.PLAIN, "", "x").above("Any", true));
        assertTrue(new Sign("Everyone", "", Style.PLAIN, "", "x").above("Any", false));
    }

    @Test
    void takesAnyColour() {
        assertEquals(List.of(0xFF8800, 0xAA0000, 0x123ABC), StatusText.colours("#ff8800, dark_red nonsense 123abc"));
        assertEquals(List.of(0xFFFFFF), StatusText.colours(" bold "));
        assertEquals(0xFF804000, StatusText.between(List.of(0xFF8000, 0), 0.5));
    }

    @Test
    void codesChangeWhatComesAfterThem() {
        List<Letter> letters = letters(Style.PLAIN, "blue", "l", "a&cb&#00FF00&oc&rd&");
        assertEquals(List.of("§la", "§lb", "§l§oc", "§ld", "§l&"), letters.stream().map(Letter::text).toList());
        assertEquals(List.of(0xFF5555FF, 0xFFFF5555, 0xFF00FF00, 0xFF5555FF, 0xFF5555FF), letters.stream().map(Letter::colour).toList());
        assertEquals(List.of(0f, 6f, 12f, 18f, 24f), letters.stream().map(Letter::x).toList());
        // A sign of two chars is one letter.
        assertEquals(2, letters(Style.RAINBOW, "", "", "\uD83D\uDE00!").size());
    }

    @Test
    void fadesFromTheFirstToTheLast() {
        List<Letter> letters = letters(Style.FADE, "#FF0000 #00FF00 #0000FF", "", "abc");
        assertEquals(List.of(0xFFFF0000, 0xFF00FF00, 0xFF0000FF), letters.stream().map(Letter::colour).toList());
        assertEquals(1, letters(Style.FADE, "red blue", "", "a").size());
        // After a second eight letters are typed.
        assertEquals(8, letters(Style.TYPING, "red", "", "a long enough text").size());
    }
}
