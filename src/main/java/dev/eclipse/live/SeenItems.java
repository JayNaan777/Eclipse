package dev.eclipse.live;

import dev.eclipse.Eclipse;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.concurrent.ConcurrentHashMap;
import java.util.stream.Stream;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.core.RegistryAccess;
import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtAccounter;
import net.minecraft.nbt.NbtIo;
import net.minecraft.nbt.NbtOps;
import net.minecraft.world.item.ItemStack;

/** How items look that DragSim's list has no picture of, or a wrong one. Kept from the sacks and menus you open. */
final class SeenItems {
    private static final long MAX_BYTES = 8 << 20;

    private final Map<String, ItemStack> seen = new ConcurrentHashMap<>();
    private boolean loaded;
    private boolean changed;

    /** Or null. */
    ItemStack of(String name) {
        return seen.get(name);
    }

    void add(String name, ItemStack stack) {
        ItemStack before = seen.get(name);
        if (name.isEmpty() || before != null && isSame(before, stack)) return;
        seen.put(name, stack.copyWithCount(1));
        changed = true;
    }

    /** What one sees of it. The text changes with every item you get. */
    static boolean isSame(ItemStack one, ItemStack other) {
        return one.is(other.getItem()) && one.hasFoil() == other.hasFoil()
            && Stream.of(DataComponents.PROFILE, DataComponents.DYED_COLOR, DataComponents.ITEM_MODEL, DataComponents.CUSTOM_MODEL_DATA, DataComponents.POTION_CONTENTS).allMatch(part -> Objects.equals(one.get(part), other.get(part)));
    }

    /** A moment later, beside the game. */
    void load(RegistryAccess registries) {
        if (loaded) return;
        loaded = true;
        Path file = file();
        Disk.WRITER.execute(() -> {
            if (!Files.exists(file)) return;
            try {
                CompoundTag tag = NbtIo.readCompressed(file, NbtAccounter.create(MAX_BYTES));
                for (ItemStack stack : StoragePages.read(registries.createSerializationContext(NbtOps.INSTANCE), tag.getListOrEmpty("items"))) if (!stack.isEmpty()) seen.putIfAbsent(Prices.name(stack), stack);
            } catch (IOException | RuntimeException e) {
                Eclipse.LOG.warn("Could not read how items look, they come again as you open your sacks", e);
            }
        });
    }

    void save(RegistryAccess registries) {
        if (!changed) return;
        changed = false;
        Path file = file();
        List<ItemStack> items = List.copyOf(seen.values());
        Disk.WRITER.execute(() -> {
            try {
                CompoundTag tag = new CompoundTag();
                tag.put("items", StoragePages.write(registries.createSerializationContext(NbtOps.INSTANCE), items));
                NbtIo.writeCompressed(tag, file);
            } catch (IOException | RuntimeException e) {
                Eclipse.LOG.error("Could not save how items look", e);
            }
        });
    }

    private static Path file() {
        return FabricLoader.getInstance().getConfigDir().resolve("eclipse-item-looks.nbt");
    }
}
