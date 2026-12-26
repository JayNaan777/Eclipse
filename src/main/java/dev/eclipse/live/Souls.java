package dev.eclipse.live;

import dev.eclipse.Eclipse;
import java.util.HashSet;
import java.util.Set;
import java.util.regex.Pattern;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;

/** Draws raised souls, such as "Zealot (Alex's soul)", as ghosts, so you can see past them. */
final class Souls {
    private static final Pattern SOUL = Pattern.compile("\\(\\S+['’]s soul\\)");
    private static final int EVERY = 4;

    private Set<Entity> souls = Set.of();
    private int ticks;

    void tick(Minecraft mc) {
        if (ticks++ % EVERY != 0) return;
        souls = Set.of();
        if (mc.level == null || !Eclipse.CONFIG.on("faded_souls", false)) return;
        souls = new HashSet<>();
        for (Entity tag : mc.level.entitiesForRendering()) {
            if (isSoul(NameTags.text(tag)) && NameTags.mob(tag, other -> !(other instanceof Player)) instanceof Entity mob) souls.add(mob);
        }
    }

    static boolean isSoul(String name) {
        // In the Rift names are written backwards.
        return SOUL.matcher(name).find() || SOUL.matcher(new StringBuilder(name).reverse()).find();
    }

    void look(Entity entity, EntityRenderState drawn) {
        if (!souls.contains(entity) || !(drawn instanceof LivingEntityRenderState state)) return;
        // The way the game shows an invisible team mate.
        state.isInvisible = true;
        state.isInvisibleToPlayer = false;
    }
}
