package dev.eclipse.live;

import dev.eclipse.Eclipse;
import java.awt.Color;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.OptionalDouble;
import java.util.function.ToIntFunction;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.gizmos.GizmoStyle;
import net.minecraft.gizmos.Gizmos;
import net.minecraft.gizmos.TextGizmo;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import org.joml.Quaternionf;
import org.joml.Vector3f;

/** Your own words above heads: yours, those of one player, or everyone's. Only on your screen. */
final class StatusText {
    static final String KEY = "status_text";
    static final String ME = "Me";
    static final String EVERYONE = "Everyone";
    static final Range SIZES = new Range(25, 400, 5);
    static final Range HEIGHTS = new Range(-100, 300, 5);
    static final Range DISTANCES = new Range(5, 200, 5);

    enum Style { PLAIN("Plain"), FADE("Fade"), FLOW("Flow"), RAINBOW("Rainbow"), PULSE("Pulse"), WAVE("Wave"), TYPING("Typing");

        final String label;

        Style(String label) {
            this.label = label;
        }
    }

    /** One text. The looks are the letters of the game's own codes: l bold, o italic, n underlined, m struck through, k scrambled. */
    record Sign(String who, String colours, Style style, String looks, String text) {
        private static final String BETWEEN = " > ";

        /** Null when it is broken or says nothing. */
        static Sign parse(String saved) {
            // The text comes last, because it can hold anything.
            String[] parts = saved.split(BETWEEN, 5);
            if (parts.length < 5 || parts[0].isBlank() || parts[4].isBlank()) return null;
            Style style = Arrays.stream(Style.values()).filter(each -> each.label.equals(parts[2])).findFirst().orElse(Style.PLAIN);
            return new Sign(parts[0].strip(), parts[1], style, parts[3].replaceAll("[^lonmk]", ""), parts[4]);
        }

        @Override
        public String toString() {
            // An empty part would glue its two separators together.
            return String.join(BETWEEN, who, colours.isBlank() ? "white" : colours.strip(), style.label, looks.isEmpty() ? "-" : looks, text);
        }

        boolean above(String name, boolean me) {
            return who.equals(EVERYONE) || (who.equals(ME) ? me : who.equalsIgnoreCase(name));
        }
    }

    /** One letter with its codes, so far from the left and up, in pixels. */
    record Letter(String text, int colour, float x, float y) {}

    private static final List<Integer> WHITE = List.of(0xFFFFFF);
    private static final float LINE = 11;

    final PhraseList saved = new PhraseList(KEY + ".texts");
    private List<String> read;
    private List<Sign> signs = List.of();

    /** Whatever of it is a colour: #FF8800, FF8800 or a name of the game's, such as dark_red. White without any. */
    static List<Integer> colours(String text) {
        List<Integer> found = new ArrayList<>();
        for (String word : text.strip().split("[\\s,]+")) {
            ChatFormatting named = ChatFormatting.getByName(word);
            if (word.matches("#?[0-9a-fA-F]{6}")) found.add(Integer.parseInt(word.replace("#", ""), 16));
            else if (named != null && named.getColor() != null) found.add(named.getColor());
        }
        return found.isEmpty() ? WHITE : found;
    }

    /** Somewhere between the colours, from the first at 0 to the last at 1. */
    static int between(List<Integer> colours, double share) {
        double at = Math.clamp(share, 0, 1) * (colours.size() - 1);
        int first = Math.min((int) at, Math.max(0, colours.size() - 2));
        return Stage.blend(0xFF000000 | colours.get(first), 0xFF000000 | colours.get(Math.min(first + 1, colours.size() - 1)), (float) (at - first));
    }

    /** The letters as they look at that moment. In the text, &c, &l or &#FF8800 change what comes after them. */
    static List<Letter> letters(Sign sign, double seconds, ToIntFunction<String> wide) {
        List<String> shown = new ArrayList<>();
        List<Integer> own = new ArrayList<>();
        String looks = codes(sign.looks);
        Integer colour = null;
        for (int i = 0; i < sign.text.length(); ) {
            String rest = sign.text.substring(i);
            if (rest.matches("(?s)&#[0-9a-fA-F]{6}.*")) {
                colour = Integer.parseInt(rest.substring(2, 8), 16);
                i += 8;
                continue;
            }
            ChatFormatting code = rest.length() > 1 && rest.charAt(0) == '&' ? ChatFormatting.getByCode(rest.charAt(1)) : null;
            if (code != null) {
                if (code == ChatFormatting.RESET) {
                    colour = null;
                    looks = codes(sign.looks);
                } else if (code.getColor() != null) {
                    colour = code.getColor();
                } else {
                    looks += "§" + code.getChar();
                }
                i += 2;
                continue;
            }
            int size = Character.charCount(rest.codePointAt(0));
            shown.add(looks + rest.substring(0, size));
            own.add(colour);
            i += size;
        }
        List<Integer> colours = colours(sign.colours);
        int count = sign.style == Style.TYPING ? (int) Math.min(shown.size(), seconds * 8 % (shown.size() + 20)) : shown.size();
        List<Letter> letters = new ArrayList<>();
        float x = 0;
        for (int i = 0; i < count; i++) {
            double share = shown.size() < 2 ? 0 : i / (shown.size() - 1d);
            // There and back again, so that the end meets the beginning.
            double wave = 0.5 + 0.5 * Math.sin(seconds * 2.5 - (sign.style == Style.FLOW ? i * 0.35 : 0));
            int argb = switch (sign.style) {
                case FADE, WAVE, TYPING -> between(colours, share);
                case FLOW, PULSE -> between(colours.size() > 1 ? colours : List.of(colours.getFirst(), Stage.blend(0xFF000000 | colours.getFirst(), 0xFF000000, 0.6f) & 0xFFFFFF), wave);
                case RAINBOW -> 0xFF000000 | Color.HSBtoRGB((float) ((i * 0.05 - seconds * 0.4) % 1), 0.65f, 1);
                case PLAIN -> 0xFF000000 | colours.getFirst();
            };
            letters.add(new Letter(shown.get(i), own.get(i) != null ? 0xFF000000 | own.get(i) : argb, x, sign.style == Style.WAVE ? (float) Math.sin(seconds * 5 - i * 0.6) * 1.5f : 0));
            x += wide.applyAsInt(shown.get(i));
        }
        return letters;
    }

    private static String codes(String looks) {
        return looks.replaceAll("([lonmk])", "§$1");
    }

    static double seconds() {
        return System.nanoTime() / 1e9 % 3600;
    }

    void draw(Minecraft mc) {
        if (saved.phrases() != read) {
            read = saved.phrases();
            signs = read.stream().map(Sign::parse).filter(sign -> sign != null).toList();
        }
        if (signs.isEmpty() || mc.level == null || mc.player == null || !Eclipse.CONFIG.on(KEY, true)) return;
        double far = Settings.number(KEY + ".distance", 64);
        float partial = mc.getDeltaTracker().getGameTimeDeltaPartialTick(true);
        Vec3 eye = mc.gameRenderer.getMainCamera().position();
        try (var drawing = mc.levelRenderer.collectPerFrameGizmos()) {
            for (Player player : mc.level.players()) {
                boolean me = player == mc.player;
                // Without an entry in the list of players it is a character of the server.
                if (me ? mc.options.getCameraType().isFirstPerson() : mc.player.connection.getPlayerInfo(player.getUUID()) == null) continue;
                if (player.isInvisible() || player.isSpectator() || player.distanceToSqr(eye) > far * far) continue;
                List<Sign> here = signs.stream().filter(sign -> sign.above(player.getScoreboardName(), me)).toList();
                // Above the name, which your own head does not have.
                Vec3 at = player.getPosition(partial).add(0, player.getBbHeight() + (me ? 0.45 : 0.85) + Settings.number(KEY + ".height", 0) / 100, 0);
                for (int i = 0; i < here.size(); i++) draw(mc, here.get(i), at, here.size() - 1 - i);
            }
        }
    }

    private static void draw(Minecraft mc, Sign sign, Vec3 at, int line) {
        // As large as the name of a player for 100.
        float scale = 0.4f * Settings.number(KEY + ".size", 100) / 100;
        float pixel = scale / 16;
        Quaternionf turned = mc.gameRenderer.getMainCamera().rotation();
        Vec3 up = new Vec3(new Vector3f(0, pixel, 0).rotate(turned));
        Vec3 right = new Vec3(new Vector3f(pixel, 0, 0).rotate(turned));
        Vec3 away = new Vec3(new Vector3f(0, 0, -0.02f).rotate(turned));
        List<Letter> letters = letters(sign, seconds(), mc.font::width);
        if (letters.isEmpty()) return;
        float half = (letters.getLast().x + mc.font.width(letters.getLast().text)) / 2;
        // Larger ones grow up and not down over the head.
        Vec3 base = at.add(0, line * LINE * pixel + 9 * (pixel - 0.025), 0);
        for (Letter letter : letters) Gizmos.billboardText(letter.text, base.add(up.scale(letter.y)), new TextGizmo.Style(letter.colour, scale, OptionalDouble.of((half - letter.x) * scale)));
        int dark = (int) (Settings.number(KEY + ".plate", 25) * 2.55);
        if (dark == 0) return;
        Vec3 middle = base.add(away);
        Vec3 side = right.scale(half + 1);
        // The letters hang down from their place.
        Vec3 top = up.scale(1);
        Vec3 bottom = up.scale(-9);
        Gizmos.rect(middle.subtract(side).add(top), middle.subtract(side).add(bottom), middle.add(side).add(bottom), middle.add(side).add(top), GizmoStyle.fill(dark << 24));
    }
}
