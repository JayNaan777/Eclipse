package dev.eclipse.live;

import dev.eclipse.Eclipse;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Stream;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;

/** Outlines the mobs whose name is on your list and the minibosses of your slayer quest, as long as you could see them yourself. */
final class MarkedMobs {
    static final String MINIBOSSES = "minibosses";
    private static final int EVERY = 5;
    /** The last three are those of the Voidbound boss itself. */
    private static final List<String> MINIBOSS = List.of("Deformed Revenant", "Revenant Sycophant", "Revenant Champion", "Voidling Devotee", "Voidling Radical", "Voidcrazed Maniac", "Pack Enforcer", "Sven Follower", "Sven Alpha", "Duskfang Stalker", "Voidscale Reaper",
        "Abyssal Reflection", "Abyssal Wraith", "Wraith Harbinger");
    /** What the chat said has come, for those that are not in the list. */
    static final Set<String> APPEARED = new HashSet<>();

    final PhraseList names = new PhraseList("marked_mobs");
    private Map<Entity, Integer> marked = Map.of();
    private List<Entity> minibosses = List.of();
    private int colour;
    private int ticks;

    void tick(Minecraft mc) {
        if (ticks++ % EVERY != 0) return;
        marked = new HashMap<>();
        minibosses = new ArrayList<>();
        boolean quest = Eclipse.CONFIG.on(MINIBOSSES, true) && !SlayerTimer.name(Widget.INFO.sidebar()).isEmpty();
        if (mc.level == null || mc.player == null || names.phrases().isEmpty() && !quest) return;
        colour = 0xFF000000 | Shade.named(Eclipse.CONFIG.get(MINIBOSSES + ".colour", "Red")).from;
        for (Entity entity : mc.level.entitiesForRendering()) {
            // Players could be called anything, and SkyBlock's mobs that look like players have their name on a stand.
            if (entity instanceof Player) continue;
            String text = NameTags.text(entity);
            boolean miniboss = quest && isMiniboss(text);
            boolean named = names.in(text);
            if (!miniboss && !named) continue;
            Entity mob = NameTags.mob(entity, other -> other != mc.player);
            // The outline shows through walls.
            if (mob == null || !mc.player.hasLineOfSight(mob)) continue;
            marked.put(mob, named ? 0xFF66CCFF : colour);
            if (miniboss) minibosses.add(mob);
        }
    }

    /** The Rift writes names backwards. */
    static boolean isMiniboss(String text) {
        return !text.isEmpty() && Stream.concat(MINIBOSS.stream(), APPEARED.stream()).anyMatch(name -> text.contains(name) || text.contains(RiftNames.backwards(name)));
    }

    void draw(Minecraft mc) {
        if (minibosses.isEmpty() || !MobBoxes.marks(MINIBOSSES)) return;
        try (var drawing = mc.levelRenderer.collectPerFrameGizmos()) {
            for (Entity miniboss : minibosses) MobBoxes.mark(mc, miniboss, MINIBOSSES, colour);
        }
    }

    void look(Entity entity, EntityRenderState state) {
        Integer colour = marked.get(entity);
        if (colour != null) state.outlineColor = colour;
    }
}
