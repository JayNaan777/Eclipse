package dev.eclipse.live;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

final class ActivePetTest {
    @Test
    void followsWhatChatSays() {
        assertEquals("[Lvl 100] Golden Dragon", ActivePet.after("Autopet equipped your [Lvl 100] Golden Dragon ! VIEW RULE", ""));
        assertEquals("Enderman", ActivePet.after("You summoned your Enderman!", "Bee"));
        assertEquals("[Lvl 57] Enderman", ActivePet.after("Your Enderman  leveled up to level 57!", "Enderman"));
        assertEquals("[Lvl 57] Enderman", ActivePet.after("Your Bee leveled up to level 3!", "[Lvl 57] Enderman"));
        assertEquals("", ActivePet.after("You despawned your Enderman!", "Enderman"));
        assertEquals("Bee", ActivePet.after("[VIP] Alex: You summoned your Enderman!", "Bee"));
    }
}
