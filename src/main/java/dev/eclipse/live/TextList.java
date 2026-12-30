package dev.eclipse.live;

import java.util.List;

/** Entries the player types in and deletes again on a PhraseScreen. */
interface TextList {
    List<String> phrases();

    /** Whether the player can type new ones. */
    default boolean canAdd() {
        return true;
    }

    /** Whether the player can delete them. */
    default boolean canRemove() {
        return true;
    }

    /** False when it makes no sense, so the player can correct it. */
    boolean add(String text);

    void remove(String phrase);

    /** What the button for that says. */
    default String removal() {
        return "Delete";
    }

    /** What the extra button of an entry says, or null when there is none. */
    default String action() {
        return null;
    }

    /** That button was pressed. */
    default boolean use(String phrase) {
        return false;
    }
}
