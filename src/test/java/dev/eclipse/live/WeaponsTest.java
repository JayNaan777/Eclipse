package dev.eclipse.live;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.HashSet;
import java.util.List;
import java.util.Set;
import net.minecraft.SharedConstants;
import net.minecraft.server.Bootstrap;
import org.joml.Matrix4f;
import org.joml.Quaternionf;
import org.joml.Vector3f;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

class WeaponsTest {
    @BeforeAll
    static void start() {
        SharedConstants.tryDetectVersion();
        Bootstrap.bootStrap();
    }

    @Test
    void everyWeaponInEveryPaintCanBeSavedAndRead() {
        Set<String> names = new HashSet<>();
        for (Weapon weapon : Weapon.values()) for (Finish finish : Finish.values()) {
            Weapons.Arm arm = new Weapons.Arm(weapon, finish);
            String line = "every sword > " + Looks.WEAPON + arm.text();
            assertTrue(names.add(line), line);
            String look = Swaps.parse(line)[1];
            assertTrue(Looks.exists(look), line);
            assertEquals(arm, Weapons.read(look.substring(Looks.WEAPON.length())), line);
        }
        assertTrue(Looks.exists("weapon:None"));
        assertEquals(Finish.NORMAL, Weapons.read("katana").finish());
        for (String wrong : List.of("", "Spoon", "Katana/Spoon", "Katana/Gold/Gold")) assertFalse(Looks.exists(Looks.WEAPON + wrong), wrong);
    }

    @Test
    void everySideLooksOutAndHasItsPlaceOnThePaint() {
        for (Weapon weapon : Weapon.values()) {
            assertTrue(weapon.quads().size() > 10, weapon.label);
            for (Shape.Quad quad : weapon.quads()) {
                Vector3f[] at = quad.at();
                assertEquals(1, quad.normal().length(), 0.001, weapon.label);
                assertTrue(new Vector3f(at[2]).sub(at[0]).cross(new Vector3f(at[3]).sub(at[1])).dot(quad.normal()) > 0, weapon.label);
                for (float[] places : List.of(quad.u(), quad.v())) for (float place : places) assertTrue(place >= 0 && place < 1, weapon.label + " " + place);
            }
        }
    }

    @Test
    void weaponsWithoutAChoiceGetOneThatFits() {
        assertEquals(Weapon.SCYTHE, Weapons.standard("Heroic Frozen Scythe ✪✪✪", Runes.Kind.SWORD).weapon());
        assertEquals(Weapons.standard("Hyperion", Runes.Kind.SWORD), Weapons.standard("Hyperion ✪✪✪✪✪", Runes.Kind.SWORD));
        assertEquals(Weapons.standard("Night Blade", Runes.Kind.SWORD), Weapons.standard("Withered Night Blade ✪", Runes.Kind.SWORD));
        for (String name : List.of("Terminator", "Scythe Bow", "Juju Shortbow", "")) assertTrue(Weapons.standard(name, Runes.Kind.BOW).weapon().isGun(), name);
        for (Runes.Kind kind : List.of(Runes.Kind.HOE, Runes.Kind.PICKAXE, Runes.Kind.DRILL, Runes.Kind.HELMET)) assertNull(Weapons.standard("Scythe", kind));
        assertNull(Weapons.standard("Scythe", null));
    }

    /** A gun that points away from you, with 1/16 of a block per pixel. */
    @Test
    void movesAWeaponAsYouSeeIt() {
        Quaternionf turned = new Quaternionf().rotateY((float) Math.PI / 2);
        Matrix4f held = new Matrix4f().rotate(turned).scale(1 / 16f);
        Vector3f grip = new Vector3f(-1, -2.4f, 0);
        Vector3f at = new Vector3f(grip).mulPosition(held);
        for (boolean left : new boolean[] {false, true}) {
            Matrix4f moved = new Matrix4f(held).mul(Weapons.moved(new float[] {10, 20, 30, 40, 50, 60, 200}, turned, 1 / 16f, grip, left));
            assertTrue(new Vector3f(grip).mulPosition(moved).sub(at).equals(new Vector3f(left ? -0.1f : 0.1f, 0.2f, -0.3f), 1e-4f));
            assertEquals(2 / 16f, moved.getScale(new Vector3f()).x, 1e-4f);
        }
        // Its end, which points away from you, goes up with the tilt.
        Vector3f end = new Vector3f(15, -2.4f, 0);
        Matrix4f tilted = new Matrix4f(held).mul(Weapons.moved(new float[] {0, 0, 0, 30, 0, 0, 100}, turned, 1 / 16f, grip, false));
        assertEquals(0.5f, new Vector3f(end).mulPosition(tilted).y - new Vector3f(end).mulPosition(held).y, 1e-4f);
    }

    @Test
    void theNumberOfKillsIsOnEveryWeapon() {
        for (Weapon weapon : Weapon.values()) {
            Vector3f at = Weapons.plate(weapon);
            assertTrue(at.z > 0.05f, weapon.label + " has nothing there");
            assertTrue(at.x >= weapon.shape().least.x && at.x <= weapon.shape().most.x && at.y >= weapon.shape().least.y && at.y <= weapon.shape().most.y, weapon.label);
        }
    }

    @Test
    void everyWeaponHasAHook() {
        for (Weapon weapon : Weapon.values()) {
            var hook = Weapons.hook(weapon);
            // Where nothing is, it would be in the middle.
            assertTrue(hook.x != 0 && hook.y != 0, weapon.label + " " + hook);
        }
    }

    @Test
    void theKickFadesAway() {
        assertEquals(1, Weapons.left(0, 150));
        assertEquals(0.25f, Weapons.left(75, 150));
        assertEquals(0, Weapons.left(150, 150));
        assertEquals(0, Weapons.left(-5, 150));
        assertEquals(0, Weapons.left(0, 0));
    }
}
