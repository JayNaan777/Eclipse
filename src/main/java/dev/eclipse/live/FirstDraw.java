package dev.eclipse.live;

import java.util.Map;
import java.util.WeakHashMap;

/** For one frame of a grid of items. The game draws an item the slow way the first time and keeps the picture, so many new ones in one frame would make it stand still. */
final class FirstDraw {
    private static final int MOST = 12;
    // shortcut: the game forgets pictures when it has no more room or the GUI scale changes, and then draws them all at once again
    private static final Map<Object, Boolean> DRAWN = new WeakHashMap<>();

    private int left = MOST;

    /** Whether it can be drawn in this frame already. */
    boolean allows(Object item) {
        if (DRAWN.containsKey(item)) return true;
        if (left == 0) return false;
        left--;
        DRAWN.put(item, true);
        return true;
    }
}
