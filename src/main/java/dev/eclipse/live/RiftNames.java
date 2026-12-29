package dev.eclipse.live;

import dev.eclipse.Eclipse;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.WeakHashMap;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Collectors;
import java.util.stream.Stream;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.world.entity.Entity;

/** Turns the backwards names of mobs in the Rift around. */
final class RiftNames {
    /** "]55vL[", so the whole text is backwards. */
    private static final Pattern LEVEL = Pattern.compile("\\]\\d+vL\\[");
    private static final Pattern NAMES = Pattern.compile("(?<![A-Za-z])(?:" + Stream.of("Zealot Bruiser", "Zealot", "Enderman", "Endstone Protector", "Obsidian Defender", "Watcher", "Gate Tendril").map(RiftNames::backwards).collect(Collectors.joining("|")) + ")(?![A-Za-z])");

    /** The text every mob had when it was last looked at. */
    private static final Map<Entity, Component> SEEN = new WeakHashMap<>();

    private RiftNames() {}

    static void tick(Minecraft mc) {
        if (mc.level == null || !Eclipse.CONFIG.on("rift_names", true)) return;
        for (Entity entity : mc.level.entitiesForRendering()) {
            Component name = NameTags.get(entity);
            Component turned = name == null || SEEN.put(entity, name) == name ? null : turn(name);
            if (turned != null) NameTags.set(entity, turned);
        }
    }

    private static String backwards(String text) {
        return new StringBuilder(text).reverse().toString();
    }

    /** The readable name with the colours it had, or null when it is not backwards. */
    static Component turn(Component name) {
        String text = name.getString();
        boolean all = LEVEL.matcher(text).find();
        Matcher found = NAMES.matcher(text);
        if (!all && !found.find()) return null;
        List<Component> letters = new ArrayList<>();
        for (Component part : name.toFlatList()) part.getString().codePoints().forEach(letter -> letters.add(Component.literal(Character.toString(letter)).withStyle(part.getStyle())));
        if (all) {
            Collections.reverse(letters);
        } else {
            // Icons can take two chars each, and the letters are counted as one.
            int from = text.codePointCount(0, found.start());
            Collections.reverse(letters.subList(from, from + found.group().length()));
        }
        MutableComponent turned = Component.empty();
        letters.forEach(turned::append);
        return turned;
    }
}
