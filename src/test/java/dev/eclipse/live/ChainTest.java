package dev.eclipse.live;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import net.minecraft.SharedConstants;
import net.minecraft.server.Bootstrap;
import org.joml.Vector3f;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

class ChainTest {
    private static final float SIZE = 0.0425f;
    private static final Vector3f DOWN = new Vector3f(0, -1, 0);

    @BeforeAll
    static void start() {
        SharedConstants.tryDetectVersion();
        Bootstrap.bootStrap();
    }

    private static void check(Chain chain, Chain.Make make, float slack) {
        for (int i = 0; i < chain.at.length; i++) assertTrue(chain.at[i].isFinite());
        for (int i = 0; i + 1 < chain.at.length; i++) {
            float length = SIZE * (i < make.links() ? make.link() : make.weight());
            assertEquals(1, chain.at[i].distance(chain.at[i + 1]) / length, slack, "length of " + i);
        }
        for (int i = 1; i + 1 < chain.at.length; i++) {
            // How much closer together the ends of two links are because of the bend.
            float one = chain.at[i].distance(chain.at[i - 1]);
            float other = chain.at[i].distance(chain.at[i + 1]);
            double least = Math.sqrt(one * one + other * other + 2 * one * other * Math.cos(Math.toRadians(make.bend())));
            assertTrue(chain.at[i - 1].distance(chain.at[i + 1]) > least * (1 - slack), "bend at " + i);
        }
    }

    @Test
    void hangsStillAndKeepsItsShapeWhateverTheHandDoes() {
        for (Weapon weapon : new Weapon[] {Weapon.FLAIL, Weapon.NUNCHUCKS}) {
            Chain.Make make = Chain.of(weapon);
            Chain chain = new Chain(make, true);
            // As you hold it: it leans towards you.
            Vector3f up = new Vector3f(-0.38f, 0.72f, 0.58f).normalize();
            Vector3f top = new Vector3f(0.41f, 0.2f, -0.46f);
            for (int i = 0; i < 400; i++) chain.move(top, up, SIZE, DOWN, new Vector3f(), 1 / 60f);
            check(chain, make, 0.05f);
            Vector3f weight = new Vector3f(chain.at[chain.at.length - 1]);
            assertTrue(weight.y < top.y - SIZE * 3, weapon + " hangs down");
            assertTrue(weight.x < top.x, weapon + " hangs to the middle");
            Vector3f handle = new Vector3f(up).mul(new Vector3f(weight).sub(top).dot(up)).add(top);
            assertTrue(weight.distance(handle) > SIZE * make.apart() * 0.95f, weapon + " is beside its handle");
            chain.move(top, up, SIZE, DOWN, new Vector3f(), 1 / 60f);
            assertTrue(weight.distance(chain.at[chain.at.length - 1]) < 1e-3f, weapon + " comes to rest");
            // Around and around, with many pictures in a second or few.
            for (float frame : new float[] {1 / 240f, 1 / 60f, 1 / 20f}) for (float time = 0; time < 3; time += frame) {
                float turn = time * 20;
                chain.move(new Vector3f(top).add(0.1f * (float) Math.sin(turn), 0.1f * (float) Math.cos(turn), 0), new Vector3f((float) Math.sin(turn), (float) Math.cos(turn), 0), SIZE, DOWN, new Vector3f(), frame);
                // It is drawn as long as it is, so only what hangs there must not fly off.
                Vector3f far = chain.at[chain.at.length - 1];
                assertTrue(far.isFinite() && far.distance(chain.at[0]) < 1.1f * SIZE * (make.links() * make.link() + make.weight()), weapon + " holds");
            }
            // Wherever it was thrown, and while you look up.
            for (int i = 0; i < 40; i++) {
                float turn = i * 0.4f;
                chain.move(top, up, SIZE, DOWN, new Vector3f(9 * (float) Math.cos(turn), i % 4 * 3, 9 * (float) Math.sin(turn)), 0.05f);
                for (int k = 0; k < 150; k++) chain.move(top, up, SIZE, new Vector3f(0, -0.94f, i % 2 * 0.34f), new Vector3f(), 1 / 60f);
                assertTrue(chain.at[chain.at.length - 1].x < top.x, weapon + " comes back to the middle from " + i);
            }
        }
    }
}
