package dev.eclipse.live;

import dev.eclipse.Eclipse;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;

/** Who drops an item: what you saw in the bestiary, or else what DragSim's wiki has. */
final class DropSources {
    private static final int MOST = 5;
    private static final Map<String, String> SOURCES = read("""
        Arcane Dragon: arcane dragon fragment, arcane heart
        Berserk Dragon: berserk dragon fragment, berserk fang
        Chaotic Dragon: chaotic dragon fragment, chaotic stinger
        Arcane, Berserk and Chaotic Dragon: ancestral scale, dragon scale, dragon claw
        Golden Dragon: golden droplet, midas jewel, golden fragment
        Zealots and Zealot Bruisers: null ovoid, infinieye
        Special Zealots, Voidgloom Seraph III and IV, Riftborn Seraph: golden eye
        Voidgloom Seraph, Riftborn Seraph: summoning eye
        Warden, Endstone Protector, Arcane, Berserk and Chaotic Dragon: hot potato book
        Warden, Endstone Protector: tier boost core, endstone rose bush, defender talisman
        Warden: golem upgrader
        Goop, The Disturbed: rift goo
        Goop: gooey talisman
        Revenant Horror II to V: undead catalyst
        Revenant Horror II, IV and V: revenant catalyst
        Revenant Horror: revenant viscera
        Revenant Horror III to V: beheaded horror
        Revenant Horror IV and V: shard of the shredded
        Revenant Horror V: rose of lies
        Crypt Ghouls: zombie talisman
        """);

    private DropSources() {}

    private static Map<String, String> read(String text) {
        Map<String, String> sources = new HashMap<>();
        text.lines().map(line -> line.split(": ")).forEach(line -> List.of(line[1].split(", ")).forEach(item -> sources.put(item, line[0])));
        return sources;
    }

    /** Or null when unknown. The name as Prices has it. */
    static String of(String item) {
        return SOURCES.get(item);
    }

    static void tooltip(ItemStack stack, List<Component> lines) {
        if (stack.isEmpty() || !Eclipse.CONFIG.on("drop_sources", true)) return;
        Map<String, String> learned = Widget.DROPS.of(Prices.name(stack));
        learned.entrySet().stream().limit(MOST).forEach(drop -> lines.add(Component.literal("Dropped by " + drop.getKey() + ", " + drop.getValue()).withStyle(ChatFormatting.DARK_AQUA)));
        String source = learned.isEmpty() ? of(Prices.name(stack)) : null;
        if (source != null) lines.add(Component.literal("Dropped by " + source).withStyle(ChatFormatting.DARK_AQUA));
    }
}
