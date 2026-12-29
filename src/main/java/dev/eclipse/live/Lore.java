package dev.eclipse.live;

import com.google.common.cache.CacheBuilder;
import com.google.common.cache.CacheLoader;
import com.google.common.cache.LoadingCache;
import java.util.List;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.ItemLore;

/** The description of an item without colours and icons. Many modules look at the same open menu, so it is read only once. */
final class Lore {
    // Weak keys are told apart by being the same object. Comparing whole descriptions would cost more than reading them.
    private static final LoadingCache<ItemLore, List<String>> READ = CacheBuilder.newBuilder().weakKeys().build(CacheLoader.from(Lore::read));

    private Lore() {}

    /** Its lines, or none. */
    static List<String> of(ItemStack stack) {
        ItemLore lore = stack.get(DataComponents.LORE);
        return lore == null || lore.lines().isEmpty() ? List.of() : READ.getUnchecked(lore);
    }

    private static List<String> read(ItemLore lore) {
        return lore.lines().stream().map(line -> Text.plain(line.getString())).toList();
    }
}
