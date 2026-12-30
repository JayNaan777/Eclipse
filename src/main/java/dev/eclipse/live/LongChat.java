package dev.eclipse.live;

import dev.eclipse.Eclipse;
import java.util.ArrayList;
import java.util.Collection;
import java.util.ListIterator;
import java.util.function.IntSupplier;

/** Takes the place of the game's own list of messages, or of their lines, which the game cuts to 100. */
final class LongChat<T> extends ArrayList<T> {
    // shortcut: a message takes about 2 KB, so not really without end, raise it when someone gets there
    private static final int MOST = 20_000;
    private static final int GAME = 100;

    private final IntSupplier limit;
    private boolean enough;
    private boolean cleared;

    LongChat(Collection<? extends T> before, IntSupplier limit) {
        super(before);
        this.limit = limit;
    }

    static int limit() {
        return Eclipse.CONFIG.on("long_chat", true) ? MOST : GAME;
    }

    /** The game takes off the last one and asks for the size again, until that is 100. So it hears that once. */
    @Override
    public T removeLast() {
        T last = getLast();
        while (super.size() > limit.getAsInt()) super.removeLast();
        enough = true;
        return last;
    }

    @Override
    public int size() {
        if (!enough) return super.size();
        enough = false;
        return GAME;
    }

    /** The game makes all lines again from the oldest message on. It only gets to do that for the newest ones, the rest follows bit by bit. */
    @Override
    public ListIterator<T> listIterator(int index) {
        return super.listIterator(Math.min(index, GAME));
    }

    @Override
    public void clear() {
        super.clear();
        cleared = true;
    }

    /** Whether that happened since the last time you asked. */
    boolean wasCleared() {
        boolean was = cleared;
        cleared = false;
        return was;
    }
}
