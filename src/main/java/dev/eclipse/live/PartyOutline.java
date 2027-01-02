package dev.eclipse.live;

import dev.eclipse.Eclipse;
import java.util.Collection;
import java.util.HashMap;
import java.util.Map;
import java.util.Set;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.world.entity.Entity;

/** Outlines the players of your party, and your friends if you like, as long as you could see them yourself. */
final class PartyOutline {
    static final String KEY = "party_outline";
    private static final int EVERY = 5;

    private Map<Entity, Integer> marked = Map.of();
    private int ticks;

    void tick(Minecraft mc) {
        if (ticks++ % EVERY != 0) return;
        marked = new HashMap<>();
        if (mc.level == null || mc.player == null || !Eclipse.CONFIG.on(KEY, false)) return;
        // This also asks the server for the party when Eclipse does not know everyone.
        Widget.PARTY_LIST.shown(mc);
        Collection<String> party = Widget.PARTY_LIST.members();
        Set<String> friends = friends(mc);
        if (party.isEmpty() && friends.isEmpty()) return;
        int partyColour = colour(".colour", "Blue");
        int friendColour = colour(".friends", "Off");
        for (var player : mc.level.players()) {
            if (player == mc.player) continue;
            String name = player.getScoreboardName();
            int colour = party.contains(name) ? partyColour : friends.contains(name) ? friendColour : 0;
            // The outline shows through walls.
            if (colour != 0 && !player.isInvisibleTo(mc.player) && MobBoxes.sees(mc, player)) marked.put(player, colour);
        }
    }

    private static int colour(String key, String fallback) {
        return 0xFF000000 | Shade.named(Eclipse.CONFIG.get(KEY + key, fallback)).from;
    }

    private Set<String> friends(Minecraft mc) {
        return Eclipse.CONFIG.get(KEY + ".friends", "Off").equals("Off") ? Set.of() : Widget.FRIENDS.names(mc);
    }


    void look(Entity entity, EntityRenderState state) {
        Integer colour = marked.get(entity);
        if (colour != null) state.outlineColor = colour;
    }
}
