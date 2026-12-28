package dev.eclipse.live;

import dev.eclipse.Eclipse;
import net.minecraft.client.CameraType;
import net.minecraft.client.Minecraft;

/** While its key is held, the mouse turns the camera and the player keeps looking the same way. */
final class Freelook {
    private CameraType before;
    private float yaw;
    private float pitch;

    void tick(Minecraft mc) {
        boolean wanted = mc.player != null && mc.screen == null && Eclipse.CONFIG.on("freelook", false) && Keys.down(mc, "freelook.key", "Left Alt");
        if (wanted == (before != null)) return;
        if (wanted) {
            before = mc.options.getCameraType();
            yaw = mc.player.getYRot();
            pitch = mc.player.getXRot();
            mc.options.setCameraType(CameraType.THIRD_PERSON_BACK);
        } else {
            mc.options.setCameraType(before);
            before = null;
        }
    }

    boolean turn(double x, double y) {
        if (before == null) return true;
        // The same steps as when Minecraft turns the player.
        yaw += (float) x * 0.15f;
        pitch = Math.clamp(pitch + (float) y * 0.15f, -90, 90);
        return false;
    }

    float yaw(float normal) {
        return before == null ? normal : yaw;
    }

    float pitch(float normal) {
        return before == null ? normal : pitch;
    }
}
