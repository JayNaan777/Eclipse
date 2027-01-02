package dev.eclipse.live;

import dev.eclipse.Eclipse;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;

/** Hides the other players in the Hub, so the game has less to draw. */
final class HubCrowd {
    static final String KEY = "hide_hub";
    private static final int EVERY = 4;
    // shortcut: the Hub's own names, add the areas inside of it if DragSim's sidebar names those
    private static final Set<String> HUB = Set.of("hub", "village", "spawn");

    private Set<Entity> hidden = Set.of();
    private int ticks;

    void tick(Minecraft mc) {
        if (ticks++ % EVERY != 0) return;
        hidden = Set.of();
        if (mc.level == null || mc.player == null || !Eclipse.CONFIG.on(KEY, false)) return;
        if (!HUB.contains(mc.level.dimension().identifier().getPath()) && !HUB.contains(Widget.INFO.area().toLowerCase(Locale.ROOT))) return;
        Set<String> party = Eclipse.CONFIG.get(KEY + ".party", "Shown").equals("Shown") ? Widget.PARTY_LIST.members() : Set.of();
        Set<String> friends = Eclipse.CONFIG.get(KEY + ".friends", "Shown").equals("Shown") ? Widget.FRIENDS.names(mc) : Set.of();
        Map<String, Player> crowd = new HashMap<>();
        for (Player player : mc.level.players()) {
            // Shopkeepers are players for the game too, but nobody has them in the player list.
            if (player != mc.player && mc.player.connection.getPlayerInfo(player.getUUID()) != null && !party.contains(player.getScoreboardName()) && !friends.contains(player.getScoreboardName())) crowd.put(player.getScoreboardName(), player);
        }
        if (crowd.isEmpty()) return;
        hidden = new HashSet<>(crowd.values());
        for (Entity entity : mc.level.entitiesForRendering()) if (!(entity instanceof Player) && names(NameTags.text(entity), entity, crowd)) hidden.add(entity);
    }

    /** Servers can write a name as a text of its own above the player. Those on a leaderboard stay. */
    private static boolean names(String text, Entity tag, Map<String, Player> crowd) {
        if (text.isEmpty()) return false;
        for (String word : text.split("\\W+")) if (crowd.get(word) instanceof Player player && tag.distanceToSqr(player) < 16) return true;
        return false;
    }

    boolean shows(Entity entity) {
        return !hidden.contains(entity);
    }
}
