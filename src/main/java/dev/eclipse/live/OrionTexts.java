package dev.eclipse.live;

import dev.eclipse.Eclipse;
import java.util.Map;
import java.util.Set;
import java.util.regex.Pattern;
import java.util.stream.Collectors;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Gui;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.Display;
import net.minecraft.world.entity.Entity;

/** Takes away the big texts of Orion and some of its chat. The waypoint and the profit tracker still read them, because only showing them stops. */
final class OrionTexts {
    static final String KEY = "orion_texts";
    /** Under the name of a star's boss, and under what its next phase is called. */
    private static final Pattern BOSS = Pattern.compile("has woken from the stars|.+ phase [ivx]+ of [ivx]+");

    /** What the chat says about a star, by its switch. Rare drops have a message of their own, which stays. */
    private static final Map<String, Pattern> CHAT = Map.of(
        ".cracks", Pattern.compile("The star cracks open: "),
        ".held", Pattern.compile("The star held [\\d,]+x "),
        ".bonus", Pattern.compile("BONUS! .+ also dropped [\\d,]+x "));

    private OrionTexts() {}

    private static boolean hidden(String which) {
        return Eclipse.CONFIG.on(KEY, true) && Eclipse.CONFIG.get(KEY + which, "Hidden").equals("Hidden");
    }

    /** Which chat messages are hidden now. */
    static Set<String> chosen() {
        return CHAT.keySet().stream().filter(OrionTexts::hidden).collect(Collectors.toSet());
    }

    static boolean hides(Set<String> chosen, String message) {
        String line = chosen.isEmpty() ? "" : Text.plain(message);
        return chosen.stream().anyMatch(which -> CHAT.get(which).matcher(line).lookingAt());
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
