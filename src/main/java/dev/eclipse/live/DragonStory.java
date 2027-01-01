package dev.eclipse.live;

import static dev.eclipse.live.Stage.alpha;
import static dev.eclipse.live.Stage.bright;
import static dev.eclipse.live.Stage.hash;

/** What the films of the Astral and the Glacial Dragon share: the dragon. */
abstract class DragonStory extends Story {
    private final Voxels body = new Voxels();
    private final Voxels link = new Voxels();
    private final Voxels wing;
    private final Maw maw;
    private final int eye;

    DragonStory(Look look, double got, Leave leave, Voxels.Paint skin, int eye, int bones, int wing, int edge) {
        super(look, got, leave);
        this.eye = eye;
        this.wing = EnderDragonScene.wing(bones, wing, edge);
        body.ball(0, 0, -3, 6.2f, 5.6f, 12, skin);
        link.box(-2, -2, -2, 2, 2, 2, skin).box(0, 3, -1, 0, 4, 0, (x, y, z) -> bones).done();
        for (int z = -12; z <= 6; z += 6) body.box(0, 6, z, 0, 8, z + 2, (x, y, a) -> bones);
        for (int side = -1; side <= 1; side += 2) {
            body.bar(side * 5, -3, 5, side * 7, -11, 10, 1.6f, 1, skin).bar(side * 5, -3, -9, side * 9, -13, -3, 2.6f, 1.4f, skin);
        }
        body.done();
        maw = maw(skin, edge, eye, bones, true);
    }

    /** A head with the same skin on all sides, empty inside. It goes from -8 to 7. */
    static Voxels cube(Voxels.Paint paint) {
        Voxels cube = new Voxels();
        for (int x = -8; x < 8; x++) for (int y = -8; y < 8; y++) for (int z = -8; z < 8; z++) {
            if (x == -8 || y == -8 || z == -8 || x == 7 || y == 7 || z == 7) cube.put(x, y, z, paint.at(x, y, z));
        }
        return cube.done();
    }

    /** It looks along the yaw and the pitch, with its mouth so far open. The move changes each of its cubes. */
    void dragon(Stage stage, float t, float px, float py, float pz, float yaw, float pitch, float size, float open, Move move) {
        if (size <= 0) return;
        stage.place(px, py, pz, yaw, pitch, 0.05f * sin(t * 1.1), size);
        float flap = 0.34f + 0.42f * sin(t * 3.4);
        show(stage, body, 0.1f, move);
        for (int side = -1; side <= 1; side += 2) {
            float turn = side;
            show(stage, wing, 0.12f, i -> {
                // The outer half follows a little later and bends more, as with the Ender Dragon.
                float second = flap - 0.25f + 0.5f * sin(t * 3.4 - 0.9);
                float inner = Math.min(x, 14);
                float outer = Math.max(0, x - 14);
                float hang = y + 0.8f * z;
                x = turn * (4 + inner * cos(flap) + outer * cos(second) - hang * sin(flap));
                y = 4 + inner * sin(flap) + outer * sin(second) + hang * cos(flap);
                z = 0.6f * z + 2;
                faces = Stage.ALL;
                move.at(i);
            });
        }
        for (int part = 0; part < 14; part++) {
            boolean tail = part >= 5;
            int number = tail ? part - 5 : part;
            float way = (number + 0.5f) * 3.7f;
            float bend = sin(t * 2.2 - number * 0.55) * number * (tail ? 0.9f : 0.3f);
            float thin = tail ? 1 - number * 0.085f : 1;
            show(stage, link, 0.1f, i -> {
                x = bend + x * thin;
                y = (tail ? 1 + 0.5f * number : 2 + number * 0.9f) + y * thin;
                z = (tail ? -15 - way : 7 + way * 0.9f) + z * thin;
                half *= thin;
                move.at(i);
            });
        }
        // The head looks straight on, however the body hangs.
        stage.join(1.2f * sin(t * 2.2 - 2.7), 6, 25, 0, -pitch * 0.7f, 0, 0.95f);
        bite(stage, maw, open, 0.16f, eye, move);
    }

    /** Scales in a colour with some lighter ones. */
    static Voxels.Paint scales(int argb) {
        return (x, y, z) -> bright(argb, (hash(x, y, z) < 0.1f ? 1.5f : 0.8f) + 0.3f * hash(z, x, y));
    }

    /** Snow or stars that drift down in the whole picture. */
    void snow(Stage stage, float t, int count, float size) {
        motes(stage, stage.light, t, count, -0.18f, size, alpha(0xFFE8F8FF, 0.8f * shown));
    }
}
