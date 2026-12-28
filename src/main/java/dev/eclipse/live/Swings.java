package dev.eclipse.live;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import dev.eclipse.Eclipse;
import java.util.List;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.SwingAnimationType;

/** How your hand swings, with entries such as "hyperion > 50% Spin" for single items. Only you see it: clicks and damage stay the same. */
final class Swings implements TextList {
    static final List<String> STYLES = List.of("Normal", "Stab", "Spin", "Push", "None");
    static final Range SPEEDS = new Range(10, 200, 5);

    record Swing(double speed, String style) {
        String shown() {
            return Range.text(speed) + "% " + style;
        }

        Swing next() {
            return new Swing(speed, STYLES.get((STYLES.indexOf(style) + 1) % STYLES.size()));
        }

        int ticks(int normal) {
            return Math.max(1, (int) Math.round(normal * 100 / speed));
        }
    }

    private final Swaps items = new Swaps(new PhraseList("animation.items"), (name, how) -> read(how) != null);

    /** A speed, a style or both. Null when there is anything else. */
    static Swing read(String text) {
        double speed = 100;
        String style = STYLES.getFirst();
        for (String word : text.strip().split("[\\s%]+")) {
            double number = Range.read(word);
            String named = STYLES.stream().filter(word::equalsIgnoreCase).findFirst().orElse(null);
            if (named != null) style = named;
            else if (number > 0) speed = Math.clamp(number, SPEEDS.least(), SPEEDS.most());
            else return null;
        }
        return new Swing(speed, style);
    }

    private Swing of(ItemStack stack) {
        String fits = items.pairs().isEmpty() ? null : Looks.fits(stack.getHoverName().getString(), items.pairs().keySet());
        return fits == null ? new Swing(SPEEDS.fit(Settings.number("animation.speed", 100)), Eclipse.CONFIG.get("animation.style", "Normal")) : read(items.pairs().get(fits));
    }

    private static boolean on() {
        return Eclipse.CONFIG.on("animation", false);
    }

    int ticks(ItemStack stack, int normal) {
        return on() ? of(stack).ticks(normal) : normal;
    }

    /** The game's own way to swing it, or none after moving it here. */
    SwingAnimationType swing(ItemStack stack, PoseStack pose, boolean left, float progress, SwingAnimationType normal) {
        if (!on()) return normal;
        switch (of(stack).style) {
            case "Stab" -> {
                return SwingAnimationType.STAB;
            }
            case "Spin" -> {
                // Around where the viewmodel puts it, not around where it would be without.
                View.move(pose, left, 1);
                pose.mulPose(Axis.XP.rotationDegrees(-360 * progress));
                View.move(pose, left, -1);
            }
            case "Push" -> pose.translate(0, 0, -0.5 * Math.sin(Math.PI * progress));
            case "None" -> {}
            default -> {
                return normal;
            }
        }
        return SwingAnimationType.NONE;
    }

    /** Sorted, so that a row stays where it is while its button changes it. */
    @Override
    public List<String> phrases() {
        return items.phrases().stream().sorted().toList();
    }

    @Override
    public boolean add(String text) {
        String[] pair = Swaps.parse(text.contains(">") ? text : text + "> 100");
        Swing swing = pair == null ? null : read(pair[1]);
        return swing != null && items.add(pair[0] + " > " + swing.shown());
    }

    @Override
    public void remove(String phrase) {
        items.remove(phrase);
    }

    @Override
    public String action() {
        return "Style";
    }

    @Override
    public boolean use(String phrase) {
        String[] pair = Swaps.parse(phrase);
        Swing swing = pair == null ? null : read(pair[1]);
        return swing != null && items.add(pair[0] + " > " + swing.next().shown());
    }
}
