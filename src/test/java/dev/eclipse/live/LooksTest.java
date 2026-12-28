package dev.eclipse.live;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import net.minecraft.SharedConstants;
import net.minecraft.server.Bootstrap;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import org.junit.jupiter.api.Test;

final class LooksTest {
    @Test
    void readsSavedLooksWhileTheGameStarts() {
        SharedConstants.tryDetectVersion();
        Bootstrap.bootStrap();
        // As in the game at that time.
        assertThrows(NullPointerException.class, () -> new ItemStack(Items.PLAYER_HEAD));
        for (String look : new String[] {"iron_sword", "Diamond Sword", "dye:#FF0000", "skin:" + "0a".repeat(32)}) assertTrue(Looks.exists(look), look);
        for (String wrong : new String[] {"no_such_item", "dye:red?", "skin:nothing"}) assertFalse(Looks.exists(wrong), wrong);
    }
}
