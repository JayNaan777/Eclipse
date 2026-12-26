package dev.eclipse.live;

import java.util.Collection;
import java.util.Comparator;
import java.util.HashMap;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.WeakHashMap;
import net.minecraft.client.Minecraft;
import net.minecraft.core.Registry;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;

/** Draws blocks and items as others. Only you see it, and nothing about them changes. */
final class Looks {
    final Swaps blocks = new Swaps(new PhraseList("block_looks"), (from, to) -> find(BuiltInRegistries.BLOCK, from).isPresent() && find(BuiltInRegistries.BLOCK, to).isPresent());
    final Swaps items = new Swaps(new PhraseList("item_looks"), (from, to) -> find(BuiltInRegistries.ITEM, to).isPresent());

    /** Read by the threads that build the world, so it is only ever replaced. */
    private volatile Map<Block, BlockState> blockLooks = Map.of();
    private final Map<ItemStack, ItemStack> itemLooks = new WeakHashMap<>();

    Looks(Minecraft mc) {
        blocks.onChange(() -> {
            Map<Block, BlockState> next = new HashMap<>();
            blocks.pairs().forEach((from, to) -> next.put(find(BuiltInRegistries.BLOCK, from).get(), find(BuiltInRegistries.BLOCK, to).get().defaultBlockState()));
            boolean same = next.equals(blockLooks);
            blockLooks = next;
            // A live update is created on another thread, and the world already looks like this then.
            if (!same && mc.level != null && mc.isSameThread()) mc.levelRenderer.allChanged();
        });
        items.onChange(itemLooks::clear);
    }

    BlockState look(BlockState state) {
        return blockLooks.isEmpty() ? state : blockLooks.getOrDefault(state.getBlock(), state);
    }

    ItemStack look(ItemStack stack) {
        if (items.pairs().isEmpty() || stack.isEmpty()) return stack;
        ItemStack look = itemLooks.computeIfAbsent(stack, this::make);
        return look.isEmpty() ? stack : look;
    }

    /** Empty when it keeps its own look. */
    private ItemStack make(ItemStack stack) {
        String fits = fits(stack.getHoverName().getString(), items.pairs().keySet());
        if (fits == null) return ItemStack.EMPTY;
        ItemStack look = new ItemStack(find(BuiltInRegistries.ITEM, items.pairs().get(fits)).get());
        look.set(DataComponents.ENCHANTMENT_GLINT_OVERRIDE, stack.hasFoil());
        return look;
    }

    /** The words that say the most about an item, or null when none fit. */
    static String fits(String item, Collection<String> words) {
        String name = Text.uncoloured(item);
        return words.stream().filter(each -> Text.hasWords(name, each)).max(Comparator.comparingInt(String::length)).orElse(null);
    }

    /** By its id, where spaces work too: "Diamond Sword" is diamond_sword. */
    static <T> Optional<T> find(Registry<T> all, String name) {
        Identifier id = Identifier.tryParse(name.toLowerCase(Locale.ROOT).replace(' ', '_'));
        return id == null ? Optional.empty() : all.getOptional(id);
    }
}
