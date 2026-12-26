package dev.eclipse.live;

import dev.eclipse.Eclipse;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import java.util.UUID;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.core.RegistryAccess;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtAccounter;
import net.minecraft.nbt.NbtIo;
import net.minecraft.nbt.NbtOps;
import net.minecraft.world.item.ItemStack;

/** The items of each storage with everything about them, so they can be drawn. One small file per storage. */
final class StoragePages {
    private static final long MAX_BYTES = 32 << 20;

    private final Path folder = FabricLoader.getInstance().getConfigDir().resolve("eclipse-storage");
    /** What was read last, and for which world. */
    private Map<String, List<ItemStack>> pages = new TreeMap<>();
    private String loaded;

    void save(RegistryAccess registries, String world, String where, List<ItemStack> items) {
        if (world.equals(loaded)) pages.put(where, items);
        try {
            CompoundTag tag = new CompoundTag();
            tag.putString("world", world);
            tag.putString("where", where);
            tag.store("items", ItemStack.OPTIONAL_CODEC.listOf(), registries.createSerializationContext(NbtOps.INSTANCE), items);
            Files.createDirectories(folder);
            NbtIo.writeCompressed(tag, file(world, where));
        } catch (IOException | IllegalArgumentException e) {
            Eclipse.LOG.error("Could not save the items of {}", where, e);
        }
    }

    void forget(String world, String where) {
        pages.remove(where);
        try {
            Files.deleteIfExists(file(world, where));
        } catch (IOException e) {
            Eclipse.LOG.error("Could not forget {}", where, e);
        }
    }

    /** By name. Files from another game version that no longer fit are left out. */
    Map<String, List<ItemStack>> of(RegistryAccess registries, String world) {
        if (world.equals(loaded)) return pages;
        pages = new TreeMap<>();
        loaded = world;
        if (!Files.isDirectory(folder)) return pages;
        List<Path> files = new ArrayList<>();
        try (var found = Files.newDirectoryStream(folder, "*.nbt")) {
            found.forEach(files::add);
        } catch (IOException e) {
            Eclipse.LOG.error("Could not list the storages", e);
        }
        for (Path file : files) {
            try {
                CompoundTag tag = NbtIo.readCompressed(file, NbtAccounter.create(MAX_BYTES));
                if (!tag.getStringOr("world", "").equals(world)) continue;
                tag.read("items", ItemStack.OPTIONAL_CODEC.listOf(), registries.createSerializationContext(NbtOps.INSTANCE)).ifPresent(items -> pages.put(tag.getStringOr("where", "?"), items));
            } catch (IOException | RuntimeException e) {
                Eclipse.LOG.warn("Could not read {}", file, e);
            }
        }
        return pages;
    }

    /** Names can contain anything, so the file is called after a hash of them. */
    private Path file(String world, String where) {
        return folder.resolve(UUID.nameUUIDFromBytes((world + "\n" + where).getBytes(StandardCharsets.UTF_8)) + ".nbt");
    }
}
