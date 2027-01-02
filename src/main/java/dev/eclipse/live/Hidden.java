package dev.eclipse.live;

import static dev.eclipse.live.Fighter.ender;
import static dev.eclipse.live.Fighter.human;
import static dev.eclipse.live.Fighter.zombie;

import dev.eclipse.live.Fighter.Mob;
import dev.eclipse.live.Fighter.Place;
import dev.eclipse.live.Figure.Body;
import dev.eclipse.live.Figure.Look;
import java.util.List;

/**
 * The secret floors of the Dungeon Run, between two others. Their hatch is always on the same floor, and it opens for a keepsake
 * that you wear, for the heroes whom the books name, or for something else. The order is saved, so new ones go to the end.
 */
enum Hidden {
    TREASURY(3, 9, Keepsake.CROWN, "Floor 3 wants a crown", "There is a hollow in the lid, like a crown.", new Place("The King's Treasury", "block/gold_block", "block/gilded_blackstone", "block/polished_blackstone_bricks", "block/blackstone", 0x140C02, 0xFFD060,
        List.of(zombie("Gilded Ghoul", 0xFFFFE080, 1, "gold", "item/golden_axe", 1, 1), new Mob("Coin Mite", Look.mob(Body.MITE, "entity/endermite/endermite", 0xFFFFD040, 2.4f), 0.6, 1)), zombie("The Rusty King", 0xFFFFD070, 1.6f, "gold", "item/golden_sword", 0.6, 0.75))),
    HENHOUSE(5, 3, "Floor 5, ask the books", "Somebody clucks behind it.", new Place("The Hen House", "block/oak_planks", "block/hay_block_side", "block/hay_block_top", "block/dark_oak_planks", 0x1A1206, 0xFFD890,
        List.of(new Mob("Angry Hen", chicken("temperate", 1.6f), 0.7, 1), new Mob("Frozen Hen", chicken("cold", 1.9f), 1, 0.9), new Mob("Desert Hen", chicken("warm", 1.7f), 0.8, 1.1)), new Mob("The Mother Hen", chicken("temperate", 2.9f), 0.65, 0.75)), 16, 2),
    CLOUDS(10, 3, "Floor 10, ask the books", "It is wet, and something rumbles below.", new Place("Above the Clouds", "block/white_wool", "block/snow", "block/white_wool", "block/blue_ice", 0x8098B8, 0xE0F0FF,
        List.of(new Mob("Lost Raindrop", Look.mob(Body.SLIME, "entity/slime/slime", 0xFF70A0FF, 1.8f), 0.9, 1), new Mob("Cloud Archer", Look.mob(Body.SKELETON, "entity/skeleton/stray", -1, 1).wears("leather", 0xFFE8F0FF, "item/bow"), 0.8, 1.2)),
        ender("The Thunderhead", 0xFFC0E0FF, 1.3f, "leather", 0xFFE0E8FF, "item/trident", 0.65, 0.75)), 8, 3),
    HATCHERY(13, 3, Keepsake.SHELL, "Floor 13, something broke", "Pieces of an eggshell lie around it.", new Place("The Hatchery", "block/end_stone_bricks", "block/obsidian", "block/hay_block_top", "block/purpur_block", 0x180820, 0xFF90E0,
        List.of(new Mob("Hatchling", dragon(0xFFFF90C0, 0.16f), 0.8, 1), new Mob("Nest Guard", Look.mob(Body.GOLEM, "entity/iron_golem/iron_golem", 0xFFE0C0FF, 0.9f), 1.5, 1)), new Mob("The Brood Mother", dragon(0xFFFF70B0, 0.45f), 0.65, 0.75))),
    UNSEEN(17, 3, "Floor 17, with one eye", "Who has both eyes will never see the handle.", new Place("The Place Nobody Saw", "block/black_wool", "block/black_concrete", "block/smooth_basalt", "block/black_concrete", 0x000000, 0xFFFFFF,
        List.of(ender("Forgotten One", 0xFF505058, 1, "", -1, "", 1.1, 1.1), new Mob("Blind Watcher", Look.mob(Body.SKELETON, "entity/skeleton/skeleton", 0xFF606068, 1.05f).wears("", -1, "item/bow"), 0.8, 1.2)),
        new Mob("The Unseen", Look.mob(Body.WARDEN, "entity/warden/warden", 0xFF707078, 1.1f), 0.65, 0.75))),
    POND(20, 3, "Floor 20, ask the books", "It croaks, and it sounds hungry.", new Place("The Old Pond", "block/mud_bricks", "block/moss_block", "block/moss_block", "block/mud", 0x08140A, 0xB0FF90,
        List.of(new Mob("Pond Frog", frog("temperate", 2.4f), 0.9, 1.1), new Mob("Tadpole Slime", Look.mob(Body.SLIME, "entity/slime/slime", -1, 2), 1.1, 0.9), zombie("Drowned Angler", 0xFF90D0C0, 1, "leather", "item/fishing_rod", 1.1, 1.1)), new Mob("The Frog King", frog("warm", 6), 0.65, 0.75)), 17, 5),
    BALLROOM(23, 3, Keepsake.DISC, "Floor 23, bring music", "A slot, round and thin. It is very quiet.", new Place("The Last Ballroom", "block/red_wool", "block/dark_oak_planks", "block/quartz_bricks", "block/dark_oak_planks", 0x180408, 0xFFC0A0,
        List.of(new Mob("Dancing Bones", Look.mob(Body.SKELETON, "entity/skeleton/skeleton", -1, 1).wears("leather", 0xFF181018, "item/blaze_rod"), 1, 1.1), zombie("Old Admirer", 0xFFD0C0C0, 1, "leather", "", 1.2, 1), new Mob("Violinist", Look.mob(Body.SKELETON, "entity/skeleton/bogged", -1, 1).wears("leather", 0xFF701020, "item/bow"), 0.8, 1.3)),
        new Mob("The Conductor", Look.mob(Body.SKELETON, "entity/skeleton/wither_skeleton", -1, 1.5f).wears("gold", -1, "item/stick"), 0.65, 0.75))),
    MINE(30, 5, "Floor 30, ask the books", "Rubble. Too much of it for your hands.", new Place("The Collapsed Mine", "block/tuff_bricks", "block/raw_iron_block", "block/cobbled_deepslate", "block/dark_oak_planks", 0x0C0A08, 0xFFC070,
        List.of(zombie("Buried Miner", 0xFFC0B0A0, 1, "iron", "item/iron_pickaxe", 1.3, 1.1), new Mob("Ore Mite", Look.mob(Body.MITE, "entity/endermite/endermite", 0xFFE0B090, 2.6f), 0.7, 1.2), new Mob("Old Fuse", Look.mob(Body.CREEPER, "entity/creeper/creeper", 0xFFFFC0A0, 1.1f), 1, 1.3)),
        new Mob("The First Golem", Look.mob(Body.GOLEM, "entity/iron_golem/iron_golem", 0xFFC8A890, 1.2f), 0.7, 0.75)), 6, 18),
    FROST(34, 3, Keepsake.HEART, "Floor 34, bring the cold", "The only cold spot here, shaped like a heart.", new Place("The Cold Room", "block/packed_ice", "block/blue_ice", "block/snow", "block/packed_ice", 0x142838, 0xA0E0FF,
        List.of(new Mob("Frozen Guard", Look.mob(Body.SKELETON, "entity/skeleton/stray", -1, 1.1f).wears("diamond", -1, "item/diamond_sword"), 1.3, 1.2), new Mob("Ice Cube", Look.mob(Body.SLIME, "entity/slime/slime", 0xFFA0E8FF, 2.6f), 1.3, 1.1)),
        new Mob("The Winter Warden", Look.mob(Body.WARDEN, "entity/warden/warden", 0xFFA0E0FF, 1.2f), 0.65, 0.75))),
    THRONE(40, 3, "Floor 40, ask the books", "It asks for a life, and for a death.", new Place("The Throne of Orion", "block/quartz_bricks", "block/gold_block", "block/calcite", "block/lapis_block", 0x101840, 0xFFF0C0,
        List.of(new Mob("Star Hound", Look.mob(Body.MITE, "entity/endermite/endermite", 0xFF90D0FF, 3), 1, 1.3), new Mob("Hunter of Orion", human("kai").wears("diamond", -1, "item/bow"), 1.1, 1.4), new Mob("Marble Guard", Look.mob(Body.GOLEM, "entity/iron_golem/iron_golem", 0xFFF8F0FF, 1.05f), 1.8, 1.2)),
        new Mob("Orion, the Hunter", human("zuri").wears("gold", -1, "item/diamond_sword"), 0.7, 0.8)), 4, 9);

    /** After so many floors the same hatches come again. */
    static final int EVERY = 40;
    /** So much deeper than their floor are those who live there. */
    static final int DEEPER = 2;

    final int floor;
    /** How many chests there are at least. */
    final int chests;
    /** What you have to wear, or null. */
    final Keepsake wants;
    /** Of these heroes each has to be there and alive. */
    final List<Integer> heroes;
    /** In the camp, until you were there. */
    final String hint;
    /** What you see while it is shut. */
    final String closed;
    final Place place;

    Hidden(int floor, int chests, Keepsake wants, String hint, String closed, Place place, Integer... heroes) {
        this.floor = floor;
        this.chests = chests;
        this.wants = wants;
        this.hint = hint;
        this.closed = closed;
        this.place = place;
        this.heroes = List.of(heroes);
    }

    Hidden(int floor, int chests, String hint, String closed, Place place, Integer... heroes) {
        this(floor, chests, null, hint, closed, place, heroes);
    }

    /** The one with its hatch on that floor, or null. */
    static Hidden at(int floor) {
        for (Hidden hidden : values()) if (hidden.floor == (floor - 1) % EVERY + 1) return hidden;
        return null;
    }

    /** What floats over its hatch. */
    String sign() {
        return wants != null ? wants.picture : heroes.isEmpty() ? "item/ender_eye" : "item/written_book";
    }

    private static Look chicken(String kind, float size) {
        return Look.mob(Body.CHICKEN, "entity/chicken/chicken_" + kind, -1, size);
    }

    private static Look frog(String kind, float size) {
        return Look.mob(Body.FROG, "entity/frog/frog_" + kind, -1, size);
    }

    private static Look dragon(int tint, float size) {
        return Look.mob(Body.DRAGON, "entity/enderdragon/dragon", tint, size);
    }
}
