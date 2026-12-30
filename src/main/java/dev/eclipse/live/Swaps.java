package dev.eclipse.live;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.function.BiPredicate;

/** Entries such as "stone > glass", at most one for each left side. */
final class Swaps implements TextList {
    private final PhraseList saved;
    private final BiPredicate<String, String> fits;
    private Runnable changed = () -> {};
    private Map<String, String> pairs = Map.of();

    Swaps(PhraseList saved, BiPredicate<String, String> fits) {
        this.saved = saved;
        this.fits = fits;
        read();
    }

    /** Runs now and after every change. */
    void onChange(Runnable action) {
        changed = action;
        action.run();
    }

    /** Left sides in lower case. Never changed, only replaced. */
    Map<String, String> pairs() {
        return pairs;
    }

    @Override
    public List<String> phrases() {
        return saved.phrases();
    }

    @Override
    public boolean add(String text) {
        String[] pair = parse(text);
        if (pair == null || !fits.test(pair[0], pair[1])) return false;
        for (String old : new ArrayList<>(phrases())) if (parse(old) instanceof String[] other && other[0].equals(pair[0])) saved.remove(old);
        saved.add(text);
        read();
        changed.run();
        return true;
    }

    @Override
    public void remove(String text) {
        saved.remove(text);
        read();
        changed.run();
    }

    void replace(List<String> wanted) {
        saved.replace(wanted);
        read();
        changed.run();
    }

    private void read() {
        Map<String, String> next = new LinkedHashMap<>();
        for (String phrase : phrases()) {
            String[] pair = parse(phrase);
            // The file can be changed by hand.
            if (pair != null && fits.test(pair[0], pair[1])) next.put(pair[0], pair[1]);
        }
        pairs = next;
    }

    static String[] parse(String text) {
        String[] parts = text.split(">", -1);
        if (parts.length != 2 || parts[0].isBlank() || parts[1].isBlank()) return null;
        return new String[] {parts[0].strip().toLowerCase(Locale.ROOT), parts[1].strip()};
    }
}
