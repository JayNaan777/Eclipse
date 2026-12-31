package dev.eclipse.live;

import dev.eclipse.Eclipse;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;

/** Outlines the mobs whose name is on your list and the minibosses of your slayer quest, as long as you could see them yourself. */
final class MarkedMobs {
    static final String MINIBOSSES = "minibosses";
    private static final int EVERY = 5;
    /** The last three are those of the Voidbound boss itself. */
    private static final List<String> MINIBOSS = List.of("Deformed Revenant", "Revenant Sycophant", "Revenant Champion", "Voidling Devotee", "Voidling Radical", "Voidcrazed Maniac", "Duskfang Stalker", "Voidscale Reaper",
        "Abyssal Reflection", "Abyssal Wraith", "Wraith Harbinger");

    final PhraseList names = new PhraseList("marked_mobs");
    private Map<Entity, Integer> marked = Map.of();
    private int ticks;

    void tick(Minecraft mc) {
        if (ticks++ % EVERY != 0) return;
        marked = new HashMap<>();
        boolean quest = Eclipse.CONFIG.on(MINIBOSSES, true) && !SlayerTimer.name(Widget.INFO.sidebar()).isEmpty();
        if (mc.level == null || mc.player == null || names.phrases().isEmpty() && !quest) return;
        int miniboss = 0xFF000000 | Shade.named(Eclipse.CONFIG.get(MINIBOSSES + ".colour", "Red")).from;
        for (Entity entity : mc.level.entitiesForRendering()) {
            // Players could be called anything, and SkyBlock's mobs that look like players have their name on a stand.
            if (entity instanceof Player) continue;
            String text = NameTags.text(entity);
            int colour = names.in(text) ? 0xFF66CCFF : quest && isMiniboss(text) ? miniboss : 0;
            if (colour == 0) continue;
            Entity mob = NameTags.mob(entity, other -> other != mc.player);
            // The outline shows through walls.
            if (mob != null && mc.player.hasLineOfSight(mob)) marked.put(mob, colour);
        }
    }

    /** The Rift writes names backwards. */
    static boolean isMiniboss(String text) {
        return !text.isEmpty() && MINIBOSS.stream().anyMatch(name -> text.contains(name) || text.contains(RiftNames.backwards(name)));
    }

    void look(Entity entity, EntityRenderState state) {
        Integer colour = marked.get(entity);
        if (colour != null) state.outlineColor = colour;
    }
}
