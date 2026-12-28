package dev.eclipse.live;

import java.util.HashMap;
import java.util.Map;

/** Big letters out of single pixels, so that each can glow or blow away on its own. */
final class PixelText {
    interface Pixel {
        /** Its colour, or 0 for none. May move it through the stage's x and y. */
        int at(int column, int row, float across);
    }

    private static final int WIDE = 5;
    static final int HIGH = 7;
    private static final Map<Character, String> LETTERS = new HashMap<>();

    static {
        // Two digits for each row, and a bit for each pixel in it.
        String[] all = {"A0E11111F111111", "B1E11111E11111E", "C0E11101010110E", "D1E11111111111E", "E1F10101E10101F", "F1F10101E101010", "G0E11101711110F",
            "H1111111F111111", "I0E04040404040E", "J0702020202120C", "K11121418141211", "L1010101010101F", "M111B1515111111", "N11191915131311", "O0E11111111110E",
            "P1E11111E101010", "Q0E11111115120D", "R1E11111E141211", "S0F10100E01011E", "T1F040404040404", "U1111111111110E", "V11111111110A04", "W1111111515150A",
            "X11110A040A1111", "Y1111110A040404", "Z1F01020408101F", "00E11131519110E", "1040C040404040E", "20E11010204081F", "31F02040201110E", "402060A121F0202",
            "51F101E0101110E", "60608101E11110E", "71F010204080808", "80E11110E11110E", "90E11110F01020C", "'04040800000000", "!04040404040004", "-0000001F000000"};
        for (String letter : all) LETTERS.put(letter.charAt(0), letter.substring(1));
    }

    private PixelText() {}

    static int columns(String text) {
        return Math.max(1, text.length() * (WIDE + 1) - 1);
    }

    /** With its middle at the given place. Letters it does not know stay empty. */
    static void draw(Stage stage, Stage.Mesh mesh, String text, float centerX, float top, float size, Pixel pixel) {
        int columns = columns(text);
        for (int i = 0; i < text.length(); i++) {
            String rows = LETTERS.get(Character.toUpperCase(text.charAt(i)));
            if (rows == null) continue;
            for (int row = 0; row < HIGH; row++) {
                int bits = Integer.parseInt(rows.substring(row * 2, row * 2 + 2), 16);
                for (int bit = 0; bit < WIDE; bit++) {
                    if ((bits >> WIDE - 1 - bit & 1) == 0) continue;
                    int column = i * (WIDE + 1) + bit;
                    stage.x = centerX + (column - columns / 2f) * size;
                    stage.y = top + row * size;
                    int colour = pixel.at(column, row, column / (float) columns);
                    if (colour >>> 24 < 3) continue;
                    float x = stage.x;
                    float y = stage.y;
                    mesh.quad(x, y, x, y + size, x + size, y + size, x + size, y, colour, colour, colour, colour, 0);
                }
            }
        }
    }
}
