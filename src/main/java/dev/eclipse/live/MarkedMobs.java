package dev.eclipse.live;

import java.util.HashSet;
import java.util.Set;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;

/** Outlines the mobs whose name is on your list, as long as you could see them yourself. */
final class MarkedMobs {
    private static final int EVERY = 5;

    final PhraseList names = new PhraseList("marked_mobs");
    private Set<Entity> marked = Set.of();
    private int ticks;

    void tick(Minecraft mc) {
        if (ticks++ % EVERY != 0) return;
        marked = new HashSet<>();
        if (mc.level == null || mc.player == null || names.phrases().isEmpty()) return;
        for (Entity entity : mc.level.entitiesForRendering()) {
            // Players could be called anything, and SkyBlock's mobs that look like players have their name on a stand.
            if (entity instanceof Player || !names.in(NameTags.text(entity))) continue;
            Entity mob = NameTags.mob(entity, other -> other != mc.player);
            // The outline shows through walls.
            if (mob != null && mc.player.hasLineOfSight(mob)) marked.add(mob);
        }
    }

    void look(Entity entity, EntityRenderState state) {
        if (marked.contains(entity)) state.outlineColor = 0xFF66CCFF;
    }
}
