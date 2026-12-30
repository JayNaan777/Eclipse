package dev.eclipse.live;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.function.Consumer;
import net.minecraft.resources.Identifier;

/** What you heard or saw lately, so you can pick it from a list and need not know its name. */
final class Recent {
    static final Recent SOUNDS = new Recent();
    static final Recent PARTICLES = new Recent();
    static final int MOST = 60;
    /** The newest is last. */
    private final LinkedHashSet<String> names = new LinkedHashSet<>();
    private String newest = "";

    void add(Identifier id) {
        // Particles come by the hundred, mostly of one kind.
        if (id.getPath().equals(newest)) return;
        newest = id.getPath();
        names.remove(newest);
        names.add(newest);
        if (names.size() > MOST) names.removeFirst();
    }

    /** Those of this moment that are not on the list yet, newest first. New ones must not move the buttons while you aim. */
    TextList list(PhraseList hidden, String button, Consumer<String> play) {
        List<String> now = new ArrayList<>(names.reversed());
        now.removeIf(hidden::in);
        return new TextList() {
            @Override
            public List<String> phrases() {
                return now;
            }

            @Override
            public boolean canAdd() {
                return false;
            }

            @Override
            public boolean add(String text) {
                return false;
            }

            @Override
            public String removal() {
                return button;
            }

            @Override
            public void remove(String name) {
                hidden.add(name);
                now.removeIf(hidden::in);
            }

            @Override
            public String action() {
                return play == null ? null : "Play";
            }

            @Override
            public boolean use(String name) {
                play.accept(name);
                return true;
            }
        };
    }
}
