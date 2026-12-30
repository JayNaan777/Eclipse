package dev.eclipse.live;

import dev.eclipse.Eclipse;
import java.util.List;
import java.util.stream.Stream;

/** Words the player adds in the menu, for example to hide a chat message. Capitals and colours do not matter. */
final class PhraseList implements TextList {
    private final String key;
    /** Replaced on every change, so a changed list is easy to notice. */
    private List<String> phrases;
    private List<String> cleaned;

    PhraseList(String key) {
        this(key, Eclipse.CONFIG.get(key, "").lines().toList());
    }

    PhraseList(String key, List<String> phrases) {
        this.key = key;
        use(phrases);
    }

    @Override
    public List<String> phrases() {
        return phrases;
    }

    /** Whether the text contains one of the phrases. */
    boolean in(String message) {
        if (cleaned.isEmpty()) return false;
        String text = Text.clean(message);
        return cleaned.stream().anyMatch(text::contains);
    }

    @Override
    public boolean add(String phrase) {
        use(Stream.concat(phrases.stream(), Stream.of(phrase.strip())).distinct().toList());
        save();
        return true;
    }

    @Override
    public void remove(String phrase) {
        use(phrases.stream().filter(other -> !other.equals(phrase)).toList());
        save();
    }

    void replace(List<String> wanted) {
        use(wanted);
        save();
    }

    private void use(List<String> wanted) {
        // Without any plain letters a phrase would match, every text.
        phrases = wanted.stream().filter(phrase -> !Text.clean(phrase).isEmpty()).toList();
        cleaned = phrases.stream().map(Text::clean).toList();
    }

    private void save() {
        Eclipse.CONFIG.set(key, String.join("\n", phrases));
        Settings.save();
    }
}
