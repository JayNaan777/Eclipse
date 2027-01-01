package dev.eclipse.live;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.mojang.serialization.DynamicOps;
import java.util.List;
import net.minecraft.SharedConstants;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.NbtOps;
import net.minecraft.nbt.StringTag;
import net.minecraft.nbt.Tag;
import net.minecraft.server.Bootstrap;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

final class StoragePagesTest {
    private static final DynamicOps<Tag> OPS = NbtOps.INSTANCE;

    @BeforeAll
    static void start() {
        SharedConstants.tryDetectVersion();
        Bootstrap.bootStrap();
    }

    /** One of them used to take the whole page with it, or moved all behind it. */
    @Test
    void badItemsLeaveTheOthersInPlace() {
        CompoundTag unknown = new CompoundTag();
        unknown.putString("id", "minecraft:no_such_thing");
        ListTag saved = new ListTag();
        saved.add(unknown);
        saved.add(new CompoundTag());
        saved.add(StringTag.valueOf("?"));
        var items = StoragePages.read(OPS, saved);
        assertEquals(3, items.size());
        assertTrue(items.stream().allMatch(stack -> stack.isEmpty()));
        assertEquals(List.of(new CompoundTag(), new CompoundTag(), new CompoundTag()), List.copyOf(StoragePages.write(OPS, items)));
    }
}
