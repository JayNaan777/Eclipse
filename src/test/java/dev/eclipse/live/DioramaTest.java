package dev.eclipse.live;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import net.minecraft.SharedConstants;
import net.minecraft.server.Bootstrap;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

final class DioramaTest {
    @BeforeAll
    static void loadModels() {
        SharedConstants.tryDetectVersion();
        Bootstrap.bootStrap();
    }

    private static void wall(Diorama picture, float z, int argb) {
        picture.look(Diorama.plain(argb), -1, 1, false).quad(0, 0, 1, -1, 1, z, 0, 0, -1, -1, z, 0, 1, 1, -1, z, 1, 1, 1, 1, z, 1, 0);
    }

    @Test
    void whatIsNearerHidesTheRest() {
        Diorama picture = new Diorama();
        picture.size(64, 64);
        picture.begin(0, 0, 1, 1, 1);
        picture.camera(0, 0, 0, 0, 0, 0.5f);
        wall(picture, -2, 0xFFFF0000);
        wall(picture, -4, 0xFF00FF00);
        // Behind you, and through you.
        wall(picture, 3, 0xFF0000FF);
        picture.quad(0, 1, 0, -1, -1, -9, 0, 0, -1, -1, 9, 0, 1, 1, -1, 9, 1, 1, 1, -1, -9, 1, 0);
        picture.paint();
        assertEquals(0xFFFF0000, picture.pixels[32 * 64 + 32]);
        assertEquals(0xFF000000, picture.pixels[0]);
        assertEquals(0xFF0000FF, picture.pixels[63 * 64 + 32]);
        assertTrue(picture.project(0, 0, -2));
        assertEquals(0.5f, picture.x, 1e-5);
        assertTrue(picture.project(1, 1, -4) && picture.x > 0.5f && picture.y < 0.5f);
        assertFalse(picture.project(0, 0, 2));
    }

    /** Every block and everyone of the crew can be drawn, in the End, in the wormhole and in the star. */
    @Test
    void theMinerHasAPicture() {
        MinerScene scene = new MinerScene();
        scene.crew = new int[20];
        java.util.Arrays.fill(scene.crew, 1);
        scene.vein = scene.frenzy = true;
        scene.weak = new float[] {0, 1.2f, 0};
        scene.sinceBlast = 300;
        scene.sinceBreak = scene.sinceHit = 100;
        Diorama picture = new Diorama();
        picture.size(96, 80);
        for (int depth = 0; depth < 130; depth++) {
            scene.depth = depth + 1;
            scene.broken = depth;
            scene.cracks = depth % 10 / 10f;
            scene.build(picture, depth);
            picture.paint();
            assertNotEquals(picture.pixels[0], picture.pixels[40 * 96 + 48]);
        }
    }
}
