package dev.eclipse.live;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.mojang.blaze3d.vertex.PoseStack;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.SharedConstants;
import net.minecraft.server.Bootstrap;
import org.joml.Matrix4f;
import org.joml.Vector3f;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

class MotionTest {
    @BeforeAll
    static void start() {
        SharedConstants.tryDetectVersion();
        Bootstrap.bootStrap();
    }

    /** Or the hand would jump at the end. */
    @Test
    void everythingEndsWhereItBegan() {
        List<Motion> all = new ArrayList<>(Motion.inspects(null));
        for (Weapon weapon : Weapon.values()) {
            List<Motion> some = Motion.inspects(weapon);
            assertTrue(some.size() >= 2, weapon.label);
            for (Motion motion : some) assertTrue(motion.millis > 1000, weapon.label);
            assertEquals(weapon.isGun(), Motion.attacks(weapon).isEmpty(), weapon.label);
            all.addAll(some);
            all.addAll(Motion.attacks(weapon));
        }
        for (Motion motion : all) for (float time : new float[] {0, 1}) for (boolean left : new boolean[] {false, true}) {
            PoseStack pose = new PoseStack();
            motion.move(pose, left, time);
            assertTrue(pose.last().pose().equals(new Matrix4f(), 1e-3f));
            assertEquals(0, Motion.tossed);
        }
    }

    @Test
    void anArmReachesFromItsShoulderToTheHand() {
        Vector3f hand = new Vector3f(0.5f, -0.5f, -0.8f);
        Vector3f shoulder = new Vector3f(0.9f, -1.6f, 0.2f);
        for (boolean left : new boolean[] {false, true}) {
            Matrix4f arm = Hands.place(hand, shoulder, left, false);
            int side = left ? 1 : -1;
            // In the middle of the arm, a little before its end, turned as the game turns it.
            Vector3f palm = new Vector3f(side, 8.5f, 0).rotateZ(side * -0.1f).add(side * 5, 2, 0).div(16).mulPosition(arm);
            assertEquals(0, palm.distance(hand), 1e-4);
            Vector3f top = new Vector3f(side, -2, 0).rotateZ(side * -0.1f).add(side * 5, 2, 0).div(16).mulPosition(arm);
            Vector3f way = top.sub(hand).normalize();
            assertTrue(way.dot(new Vector3f(shoulder).sub(hand).normalize()) > 0.999);
        }
    }

    /** A jump used to end at once. */
    @Test
    void handsComeDownWithoutAJump() {
        for (float frame : new float[] {0.004f, 0.016f, 0.05f}) {
            Hands.Spring lift = new Hands.Spring();
            for (float time = 0; time < 1; time += frame) lift.move(0.4f, frame);
            assertEquals(0.4f, lift.at, 0.02f);
            lift.push(-3);
            float least = 0;
            for (float time = 0; time < 2; time += frame) {
                float before = lift.at;
                lift.move(0, frame);
                assertTrue(Math.abs(lift.at - before) < 7 * frame, "from " + before + " to " + lift.at);
                least = Math.min(least, lift.at);
            }
            // A little below, and then back.
            assertTrue(least < -0.05f && least > -0.5f, "" + least);
            assertEquals(0, lift.at, 0.01f);
        }
    }
}
