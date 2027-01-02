package dev.eclipse.live;

import java.lang.reflect.Field;
import java.util.Comparator;
import java.util.Map;
import java.util.WeakHashMap;
import java.util.function.Predicate;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.world.entity.Display;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.decoration.ArmorStand;

/** The text floating at mobs, which servers put on armor stands, text displays or the mob itself. */
final class NameTags {
    // Reflection, because a mixin accessor could not be updated live.
    private static final EntityDataAccessor<Component> DISPLAYED = displayed();

    private NameTags() {}

    @SuppressWarnings("unchecked")
    private static EntityDataAccessor<Component> displayed() {
        try {
            Field field = Display.TextDisplay.class.getDeclaredField("DATA_TEXT_ID");
            field.setAccessible(true);
            return (EntityDataAccessor<Component>) field.get(null);
        } catch (ReflectiveOperationException e) {
            throw new ExceptionInInitializerError(e);
        }
    }

    /** Or null when it has none. */
    static Component get(Entity entity) {
        return entity instanceof Display.TextDisplay ? entity.getEntityData().get(DISPLAYED) : entity.getCustomName();
    }

    static void set(Entity entity, Component text) {
        if (entity instanceof Display.TextDisplay) entity.getEntityData().set(DISPLAYED, text);
        else entity.setCustomName(text);
    }

    private record Read(Component from, String text) {}

    /** Many modules ask for every mob on every tick, and a text rarely changes. */
    private static final Map<Entity, Read> READ = new WeakHashMap<>();

    /** Without colour codes, or empty when it has none. */
    static String text(Entity entity) {
        Component text = get(entity);
        if (text == null) return "";
        Read read = READ.get(entity);
        if (read == null || read.from != text) READ.put(entity, read = new Read(text, Text.uncoloured(text.getString())));
        return read.text;
    }

    /** The mob you see below a text. Servers can have an unseen one there too, which only counts when there is no other. */
    static Entity body(Minecraft mc, Entity tag) {
        Entity seen = mob(tag, other -> other != mc.player && !other.isInvisible());
        return seen != null ? seen : mob(tag, other -> other != mc.player);
    }

    /** The mob a text belongs to: the one that carries it, or the nearest one under it. Null when there is none. */
    static Entity mob(Entity tag, Predicate<Entity> kind) {
        Predicate<Entity> fits = kind.and(other -> other instanceof LivingEntity && !(other instanceof ArmorStand) && other.isAlive());
        if (fits.test(tag)) return tag;
        // A dead mob keeps its own text, which is not about the one beside it.
        if (tag instanceof LivingEntity body && !body.isAlive()) return null;
        if (tag.getVehicle() != null && fits.test(tag.getVehicle())) return tag.getVehicle();
        // To the body and not to the feet, because a tall mob has its text far above those.
        return tag.level().getEntities(tag, tag.getBoundingBox().inflate(2, 4, 2), fits).stream()
            .min(Comparator.comparingDouble(other -> other.getBoundingBox().distanceToSqr(tag.position()))).orElse(null);
    }
}
