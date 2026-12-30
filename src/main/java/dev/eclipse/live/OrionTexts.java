package dev.eclipse.live;

import dev.eclipse.Eclipse;
import java.util.regex.Pattern;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Gui;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.Display;
import net.minecraft.world.entity.Entity;

/** Takes away the big texts of Orion. The waypoint still reads the sign, because only drawing it stops. */
final class OrionTexts {
    static final String KEY = "orion_texts";
    /** Under the name of a star's boss, and under what its next phase is called. */
    private static final Pattern BOSS = Pattern.compile("has woken from the stars|.+ phase [ivx]+ of [ivx]+");

    private OrionTexts() {}

    private static boolean hidden(String which) {
        return Eclipse.CONFIG.on(KEY, true) && Eclipse.CONFIG.get(KEY + which, "Hidden").equals("Hidden");
    }

    /** Every frame, so it does not even flash. */
    static void hideTitle(Minecraft mc) {
        if (!(ServerText.read(Gui.class, "title", mc.gui) instanceof Component title)) return;
        String below = ServerText.read(Gui.class, "subtitle", mc.gui) instanceof Component text ? text.getString() : "";
        if (isTitle(title.getString()) && hidden(".title") || isBoss(below) && hidden(".boss")) mc.gui.clearTitles();
    }

    static boolean isBoss(String below) {
        return BOSS.matcher(Text.clean(below)).matches();
    }

    static boolean isTitle(String text) {
        return Text.clean(text).startsWith("constellation");
    }

    private static boolean isHiddenSign(Entity entity) {
        return !Sightings.star(NameTags.text(entity)).isEmpty() && hidden(".sign");
    }

    static boolean shows(Entity entity) {
        return !(entity instanceof Display.TextDisplay) || !isHiddenSign(entity);
    }

    /** Whatever else carries the text can be the star itself, so only its text goes. */
    static void look(Entity entity, EntityRenderState state) {
        if (state.nameTag != null && isHiddenSign(entity)) state.nameTag = null;
    }
}
