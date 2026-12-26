package dev.eclipse.live;

import static dev.eclipse.live.Stage.blend;
import static dev.eclipse.live.Stage.bright;
import static dev.eclipse.live.Stage.hash;

/** What comes out of a Wormhole Core starts with the core itself: a crystal in a frame. */
abstract class WormholeFilm extends Film {
    protected static final int PINK = 0xFFF07CFF;
    protected static final int CYAN = 0xFF5CEBFF;
    protected static final int VIOLET = 0xFF8A4CFF;
    /** Lines on the frame that glow. */
    protected static final int SEAM = 0xFFD9A8FF;
    private static final int GLASS = 0xFF9C7FD8;

    protected final Voxels frame = new Voxels();
    protected final Voxels crystal = new Voxels();

    WormholeFilm() {
        for (int x = -8; x <= 8; x++) for (int y = -8; y <= 8; y++) for (int z = -8; z <= 8; z++) {
            int ax = Math.abs(x);
            int ay = Math.abs(y);
            int az = Math.abs(z);
            int edges = (ax > 6 ? 1 : 0) + (ay > 6 ? 1 : 0) + (az > 6 ? 1 : 0);
            boolean outside = Math.max(ax, Math.max(ay, az)) == 8;
            if (edges == 3) frame.put(x, y, z, ax + ay + az == 24 ? SEAM : bright(0xFF6A3FB4, 0.8f + 0.4f * hash(x, y, z)));
            else if (edges == 2) frame.put(x, y, z, outside && (ax == 0 || ay == 0 || az == 0) ? SEAM : bright(0xFF2B1A4C, 0.75f + 0.5f * hash(x, y, z)));
            // A few streaks are enough to look like glass.
            else if (edges == 1 && outside && Math.floorMod(x + y + z, 7) == 0 && hash(x, y, z) < 0.6f) frame.put(x, y, z, GLASS);
        }
        frame.done();
        for (int x = -5; x <= 5; x++) for (int y = -6; y <= 6; y++) for (int z = -5; z <= 5; z++) {
            if (Math.abs(x) + Math.abs(y) * 0.8f + Math.abs(z) <= 5) crystal.put(x, y, z, blend(CYAN, PINK, (y + 6) / 12f));
        }
        crystal.done();
    }

    /** The colour and light of a cube of the frame. */
    protected void lit(float light) {
        if (colour == SEAM) glow = 1;
        else if (colour == GLASS) glow = 0.7f;
        colour = blend(colour, 0xFFFFFFFF, light);
    }
}
