package dev.eclipse.live;

import dev.eclipse.live.Figure.Body;
import dev.eclipse.live.Figure.Look;
import java.util.HashSet;
import java.util.List;
import java.util.Random;
import java.util.Set;

/** Somebody in the Dungeon Run: one of your team, or one of those who wait below. */
final class Fighter {
    enum Skill {
        TELEPORT("Teleport", 3, 0, "Dodges all, then hits x2", "Nothing can hit this hero until their next turn, and their next strike does twice the harm."),
        WARD("Taunt", 3, 0, "Draws all blows, half the harm", "Until the next turn, enemies go for this hero and do only half the harm. A block also has twice the time."),
        SNIPE("Aimed shot", 3, 1.8, "Never misses the head", "%1$s to the head of one enemy. Never misses, and without its head it is dead."),
        HEAL("Heal", 3, 0, "A third for everyone", "Everyone who lives gets back a third of their full health."),
        TWIN("Flurry", 2, 0.6, "Three quick hits, anywhere", "Three hits on one enemy, %1$s each, on parts picked at random. Each hits with 85%%."),
        REND("Rend", 3, 1, "Cuts limbs off 3x as fast", "%1$s to a limb, the legs first and then the arms. Never misses, and cuts three times as deep."),
        DRAIN("Thirst", 3, 1.5, "x1.5, and heals as much", "%1$s to the torso of one enemy, with 95%% to hit. Heals this hero by just as much."),
        STUN("Beam", 4, 1.3, "x1.3, it loses its turn", "%1$s to the torso of one enemy, with 90%% to hit. It then loses its turn, and its terrible blow if it had one ready."),
        FIRE("Fire", 3, 1.1, "x1.1 to all of them", "%1$s to the torso of every enemy. Never misses."),
        CHEER("Cheer", 4, 0, "Everyone's next strike x2", "The next strike of everyone in the team does twice the harm. That goes for harmful skills too."),
        POISON("Poison", 4, 0.6, "x0.6, and again every round", "%1$s to the torso of one enemy, and %2$s more after every round until it dies. Never misses. More poison does not add up."),
        BOOM("Boom", 4, 1.8, "x1.8 to all, and hurts itself", "%1$s to the torso of every enemy. Never misses, but costs this hero a fifth of their full health. It never kills them."),
        ECLIPSE("Eclipse", 5, 1.2, "x1.2 to all, none can move", "%1$s to the torso of every enemy. Never misses. All of them lose their turn, and a terrible blow if one was ready."),
        STARFALL("Starfall", 3, 0.8, "Seven stars, x0.8 each", "Seven stars, %1$s each, on enemies and parts picked at random. Each hits with 90%%."),
        BULWARK("Bulwark", 4, 0, "Draws all blows, heals all", "Everyone gets back a quarter of their full health. Until the next turn, enemies go for this hero and do only half the harm."),
        RESURRECT("Resurrect", 5, 0, "The dead rise, all are healed", "The dead get up again, and everyone gets back half of their full health."),
        NOVA("Supernova", 4, 2.5, "x2.5 to all of them", "%1$s to the torso of every enemy. Never misses.");

        /** Whether it is for the team and harms nobody. */
        boolean helps() {
            return List.of(TELEPORT, WARD, HEAL, CHEER, BULWARK, RESURRECT).contains(this);
        }

        final String label;
        final int waits;
        /** How hard each of its hits is, or 0. */
        final double times;
        final String about;
        /** All of it, with places for the harm of a hit and of the poison. */
        private final String exactly;

        Skill(String label, int waits, double times, String about, String exactly) {
            this.label = label;
            this.waits = waits;
            this.times = times;
            this.about = about;
            this.exactly = exactly;
        }

        /** What it does for somebody who is that strong. Blessings do not make poison stronger. */
        String exactly(double strength, double blessed) {
            return exactly.formatted(Math.round(strength * times * blessed) + " harm", Math.round(strength * times));
        }
    }

    /** What makes a champion special. */
    enum Trait {
        SWIFT("Swift", "It strikes twice", 0xFF70E0FF), ARMOURED("Armoured", "It feels only two thirds", 0xFFC0C0D0), THIRSTY("Bloodthirsty", "Its blows heal it", 0xFFFF4060), JAGGED("Jagged", "Each of its blows makes you bleed", 0xFFFFB040);

        final String label;
        final String about;
        final int colour;

        Trait(String label, String about, int colour) {
            this.label = label;
            this.about = about;
            this.colour = colour;
        }
    }

    enum Rarity {
        COMMON(0xFFB8B8C0, 44.5), UNCOMMON(0xFF55D060, 28), RARE(0xFF5A80FF, 17), EPIC(0xFFB050F0, 7), LEGENDARY(0xFFFFB020, 2), MYTHIC(0xFFFF60D8, 1), DIVINE(0xFF60F0FF, 0.5);

        final int colour;
        /** Of a hundred. */
        final double chance;

        Rarity(int colour, double chance) {
            this.colour = colour;
            this.chance = chance;
        }

        String label() {
            return name().charAt(0) + name().substring(1).toLowerCase();
        }
    }

    /** How you can strike. Cuts are for the part, the times for the health. */
    enum Strike {
        SLASH("Slash", "Cuts limbs off twice as fast", 0, 1, 2), THRUST("Thrust", "Hits more often, for less", 15, 0.75, 0.8), SMASH("Smash", "Often misses. Breaks a cover", -18, 1.35, 1);

        final String label;
        final String about;
        final int chance;
        final double times;
        final double cuts;

        Strike(String label, String about, int chance, double times, double cuts) {
            this.label = label;
            this.about = about;
            this.chance = chance;
            this.times = times;
            this.cuts = cuts;
        }
    }

    /** What somebody does in the picture. Of those who wait below it also says how hard it is, and how long you see it come. */
    enum Move {
        SLASH("slashes at", 750, 1), STAB("lunges at", 620, 0.9), SLAM("jumps at", 1000, 1.35), SHOT("shoots at", 850, 0.95), LEAP("throws itself at", 800, 1.1), BREATH("breathes at", 1150, 0.6), BLINK("vanishes behind", 900, 1.05), CAST("", 420, 1), DRINK("", 420, 1);

        final String verb;
        final int takes;
        final double times;

        Move(String verb, int takes, double times) {
            this.verb = verb;
            this.takes = takes;
            this.times = times;
        }
    }

    record Hero(String name, Rarity rarity, Look look, double health, double power, Skill skill) {
        /** Who can get into the head of somebody. */
        boolean isMage() {
            return List.of(Skill.HEAL, Skill.STUN, Skill.ECLIPSE, Skill.RESURRECT).contains(skill);
        }
    }

    /** One that can be cut off, or that is deadly to lose. The share is of all its health, the chance is to hit it. */
    record Part(String id, String label, double share, int chance, boolean deadly) {}

    enum Plan {
        HUMAN("legs", new Part("body", "Torso", 1, 95, true), new Part("head", "Head", 0.72, 45, true), new Part("right_arm", "Right arm", 0.32, 78, false), new Part("left_arm", "Left arm", 0.32, 78, false), new Part("legs", "Legs", 0.4, 82, false)),
        DRAGON("wings", new Part("body", "Body", 1, 95, true), new Part("head", "Head", 0.75, 42, true), new Part("wings", "Wings", 0.35, 75, false), new Part("tail", "Tail", 0.3, 80, false)),
        BEAST("legs", new Part("body", "Body", 1, 95, true), new Part("head", "Head", 0.72, 48, true), new Part("legs", "Legs", 0.38, 80, false)),
        THREE(null, new Part("body", "Ribs", 1, 90, true), new Part("head", "Middle head", 0.8, 42, true), new Part("right_arm", "Right head", 0.34, 70, false), new Part("left_arm", "Left head", 0.34, 70, false)),
        BLOB(null, new Part("body", "Body", 1, 95, true));

        /** The part without which it lies there and is easy to hit, or null. */
        final String stands;
        final List<Part> parts;

        Plan(String stands, Part... parts) {
            this.stands = stands;
            this.parts = List.of(parts);
        }
    }

    record Mob(String name, Look look, double health, double power) {
        Plan plan() {
            return switch (look.body()) {
                case DRAGON -> Plan.DRAGON;
                case WITHER -> Plan.THREE;
                case WOLF, SPIDER, COW -> Plan.BEAST;
                case GOLEM, WARDEN, ILLAGER, COPPER, CREAKING -> Plan.HUMAN;
                default -> look.body().isHumanoid() ? Plan.HUMAN : Plan.BLOB;
            };
        }
    }

    static Look human(String skin) {
        return Look.mob(Body.HUMAN, "entity/player/wide/" + skin, -1, 1);
    }

    /** You are the first one. The order is saved, so new ones go to the end. */
    static final List<Hero> HEROES = List.of(new Hero("You", Rarity.RARE, Look.mob(Body.HUMAN, Figure.YOU, -1, 1).wears("", -1, "item/diamond_sword"), 1.15, 1.1, Skill.TELEPORT),
        new Hero("Squire", Rarity.COMMON, human("steve").wears("iron", -1, "item/iron_sword"), 1.1, 0.85, Skill.WARD), new Hero("Crypt Digger", Rarity.COMMON, human("noor").wears("leather", 0xFF8A6A40, "item/iron_shovel"), 0.95, 0.95, Skill.REND),
        new Hero("Bowman", Rarity.COMMON, human("kai").wears("chainmail", -1, "item/bow"), 0.8, 1.05, Skill.SNIPE), new Hero("Healer", Rarity.UNCOMMON, human("makena").wears("leather", 0xFFF4F0E8, "item/golden_hoe"), 0.9, 0.75, Skill.HEAL),
        new Hero("Tame Endermite", Rarity.UNCOMMON, Look.mob(Body.MITE, "entity/endermite/endermite", -1, 2), 0.75, 0.95, Skill.TWIN), new Hero("Miner", Rarity.UNCOMMON, human("sunny").wears("gold", -1, "item/diamond_pickaxe"), 1.15, 0.9, Skill.REND),
        new Hero("Shredder", Rarity.RARE, human("efe").wears("diamond", -1, "item/diamond_axe"), 1, 1.2, Skill.REND), new Hero("Frost Mage", Rarity.RARE, human("ari").wears("leather", 0xFF70C8FF, "item/blaze_rod"), 0.85, 1.2, Skill.STUN),
        new Hero("Reaper", Rarity.RARE, Look.mob(Body.SKELETON, "entity/skeleton/wither_skeleton", -1, 1).wears("leather", 0xFF301818, "item/netherite_hoe"), 0.95, 1.2, Skill.DRAIN),
        new Hero("Voidwalker", Rarity.EPIC, human("zuri").wears("leather", 0xFF6A20B8, "item/diamond_shovel"), 1, 1.4, Skill.TELEPORT), new Hero("Turned Zealot", Rarity.EPIC, Look.mob(Body.ENDERMAN, "entity/enderman/enderman", 0xFFD080FF, 0.8f), 1.05, 1.35, Skill.STUN),
        new Hero("Bal", Rarity.EPIC, Look.mob(Body.MAGMA, "entity/slime/magmacube", -1, 2), 1.3, 1.2, Skill.FIRE), new Hero("Iron Golem", Rarity.EPIC, Look.mob(Body.GOLEM, "entity/iron_golem/iron_golem", -1, 0.85f), 1.7, 1.1, Skill.WARD),
        new Hero("Golden Dragon", Rarity.LEGENDARY, Look.mob(Body.DRAGON, "entity/enderdragon/dragon", 0xFFFFC850, 0.2f), 1.4, 1.7, Skill.FIRE), new Hero("Bound Warden", Rarity.LEGENDARY, Look.mob(Body.WARDEN, "entity/warden/warden", -1, 0.8f), 1.7, 1.6, Skill.STUN),
        new Hero("Brave Hen", Rarity.COMMON, Look.mob(Body.CHICKEN, "entity/chicken/chicken_temperate", -1, 1.3f), 0.8, 0.7, Skill.CHEER), new Hero("Poison Frog", Rarity.UNCOMMON, Look.mob(Body.FROG, "entity/frog/frog_cold", -1, 2), 0.9, 1, Skill.POISON),
        new Hero("Creeper", Rarity.RARE, Look.mob(Body.CREEPER, "entity/creeper/creeper", -1, 1), 1, 1.15, Skill.BOOM), new Hero("Tamed Wither", Rarity.LEGENDARY, Look.mob(Body.WITHER, "entity/wither/wither", -1, 0.75f), 1.5, 1.75, Skill.POISON),
        new Hero("Nihil, the Eclipsed", Rarity.MYTHIC, Look.mob(Body.ENDERMAN, "entity/enderman/enderman", 0xFF9090FF, 0.85f).wears("netherite", -1, "item/diamond_shovel"), 1.7, 1.95, Skill.ECLIPSE), new Hero("Draco, the Starbound", Rarity.MYTHIC, Look.mob(Body.DRAGON, "entity/enderdragon/dragon", 0xFFC080FF, 0.22f), 1.7, 2, Skill.STARFALL),
        new Hero("Talos", Rarity.MYTHIC, Look.mob(Body.GOLEM, "entity/iron_golem/iron_golem", 0xFFE0A050, 0.95f), 2.2, 1.6, Skill.BULWARK),
        new Hero("Seraph of Light", Rarity.DIVINE, Look.mob(Body.ENDERMAN, "entity/enderman/enderman", 0xFFFFF0B0, 0.85f).wears("gold", -1, "item/golden_sword"), 2.1, 2.1, Skill.RESURRECT), new Hero("Heart of Orion", Rarity.DIVINE, Look.mob(Body.CRYSTAL, "entity/end_crystal/end_crystal", 0xFF90F0FF, 1.6f), 1.9, 2.5, Skill.NOVA));

    /** Where you walk: five floors, with the boss on the last one. */
    record Place(String name, String wall, String other, String floor, String ceiling, int fog, int light, List<Mob> mobs, Mob boss) {}

    static Mob zombie(String name, int tint, float size, String armour, String weapon, double health, double power) {
        return new Mob(name, Look.mob(Body.ZOMBIE, "entity/zombie/zombie", tint, size).wears(armour, -1, weapon), health, power);
    }

    static Mob ender(String name, int tint, float size, String armour, int dye, String weapon, double health, double power) {
        return new Mob(name, Look.mob(Body.ENDERMAN, "entity/enderman/enderman", tint, size).wears(armour, dye, weapon), health, power);
    }

    private static Look mirrored(String skin, String armour, String weapon) {
        return Look.mob(Body.HUMAN, "entity/player/wide/" + skin, 0xFFA0C0FF, 1).wears(armour, -1, weapon);
    }

    static final List<Place> PLACES = List.of(
        new Place("The Crypts", "block/stone_bricks", "block/mossy_stone_bricks", "block/cobblestone", "block/deepslate_bricks", 0x08060A, 0xFFB060, List.of(zombie("Crypt Ghoul", -1, 1, "", "", 0.9, 0.9), zombie("Golden Ghoul", -1, 1, "gold", "item/golden_sword", 1.1, 1),
            zombie("Revenant Sycophant", 0xFFE0B0A0, 1, "chainmail", "item/iron_sword", 1.1, 1.1), zombie("Deformed Revenant", 0xFFFF9080, 1.15f, "", "item/golden_sword", 1.4, 1.1)), zombie("Revenant Horror", 0xFFFFB0A0, 1.45f, "diamond", "item/diamond_axe", 1, 1)),
        new Place("The End", "block/end_stone_bricks", "block/purpur_block", "block/end_stone", "block/obsidian", 0x100A1C, 0xE0A0FF, List.of(new Mob("Endermite", Look.mob(Body.MITE, "entity/endermite/endermite", -1, 2.4f), 0.6, 0.8), ender("Enderman", -1, 0.9f, "", -1, "", 1, 1),
            ender("Zealot", 0xFFFF90FF, 0.95f, "", -1, "", 1.1, 1.1), new Mob("Watcher", Look.mob(Body.SKELETON, "entity/skeleton/skeleton", 0xFFE0D0FF, 1.05f).wears("", -1, "item/bow"), 0.8, 1.2), new Mob("Obsidian Defender", Look.mob(Body.SKELETON, "entity/skeleton/wither_skeleton", -1, 1.1f).wears("netherite", -1, "item/stone_sword"), 1.4, 1)),
            ender("Voidgloom Seraph", 0xFFFF70D0, 1.2f, "leather", 0xFF501080, "", 1, 1)),
        new Place("The Dragon's Nest", "block/obsidian", "block/end_stone_bricks", "block/end_stone", "block/obsidian", 0x0C0614, 0xFFA0F0, List.of(ender("Zealot Bruiser", 0xFFFF80A0, 1.05f, "iron", -1, "", 1.3, 1.1), ender("Voidling Fanatic", 0xFFB080FF, 0.95f, "leather", 0xFF402060, "item/iron_sword", 1, 1.2),
            ender("Voidling Extremist", 0xFFA060FF, 1, "leather", 0xFF7020A0, "item/diamond_sword", 1.1, 1.3), new Mob("Endstone Protector", Look.mob(Body.GOLEM, "entity/iron_golem/iron_golem", 0xFFF0E8A0, 1), 1.8, 1.2)),
            new Mob("Superior Dragon", Look.mob(Body.DRAGON, "entity/enderdragon/dragon", 0xFFFFE090, 0.48f), 1.1, 1.05)),
        new Place("The Rift", "block/warped_planks", "block/warped_wart_block", "block/warped_nylium", "block/warped_wart_block", 0x04141A, 0x80FFE0, List.of(new Mob("Goop", Look.mob(Body.SLIME, "entity/slime/slime", -1, 2.6f), 1.3, 0.9), new Mob("Rift Slimeling", Look.mob(Body.SLIME, "entity/slime/slime", 0xFFC080FF, 1.8f), 0.8, 1),
            zombie("Corrupted Revenant", 0xFFC070FF, 1.1f, "netherite", "item/golden_sword", 1.3, 1.2), ender("Riftborn Seraph", 0xFF70FFE0, 1, "leather", 0xFF106060, "", 1.3, 1.3)), new Mob("The Disturbed", Look.mob(Body.SLIME, "entity/slime/slime", 0xFFFF70FF, 5.5f), 1.4, 1)),
        new Place("The Deep Dark", "block/deepslate_bricks", "block/sculk", "block/sculk", "block/deepslate_bricks", 0x021014, 0x40D0D0, List.of(ender("Voidling Devotee", 0xFF90A0FF, 0.95f, "chainmail", -1, "item/iron_sword", 1.1, 1.1), ender("Voidling Radical", 0xFF7070FF, 1, "diamond", -1, "item/diamond_sword", 1.2, 1.2),
            ender("Voidcrazed Maniac", 0xFFFF6060, 1.1f, "leather", 0xFF600010, "item/diamond_axe", 1.3, 1.4), new Mob("Voidscale Reaper", Look.mob(Body.SKELETON, "entity/skeleton/wither_skeleton", 0xFFB0A0FF, 1.15f).wears("netherite", -1, "item/netherite_hoe"), 1.3, 1.3)),
            new Mob("Warden", Look.mob(Body.WARDEN, "entity/warden/warden", -1, 1.1f), 1.2, 1.1)),
        new Place("The Wormhole", "block/crying_obsidian", "block/amethyst_block", "block/end_stone", "block/obsidian", 0x1A0630, 0xD070FF, List.of(new Mob("Corrupted Endermite", Look.mob(Body.MITE, "entity/endermite/endermite", 0xFFFF70FF, 3), 0.8, 1.2), new Mob("Rift Watcher", Look.mob(Body.SKELETON, "entity/skeleton/skeleton", 0xFFC080FF, 1.1f).wears("leather", 0xFF40106A, "item/bow"), 1, 1.4),
            new Mob("Volcanic Guardian", Look.mob(Body.MAGMA, "entity/slime/magmacube", -1, 2.8f), 1.4, 1.2), new Mob("Crystal Guardian", Look.mob(Body.GOLEM, "entity/iron_golem/iron_golem", 0xFFD090FF, 1), 1.8, 1.2), new Mob("Umbral Wyrmling", Look.mob(Body.DRAGON, "entity/enderdragon/dragon", 0xFFA080FF, 0.2f), 1.2, 1.4)),
            ender("Nihil, the Eclipsed", 0xFF9090FF, 1.4f, "netherite", -1, "item/diamond_shovel", 1.3, 1.2)),
        new Place("The Magma Halls", "block/polished_blackstone_bricks", "block/magma", "block/blackstone", "block/netherrack", 0x1A0602, 0xFF8030, List.of(new Mob("Lava Blob", Look.mob(Body.MAGMA, "entity/slime/magmacube", -1, 2.4f), 1.2, 1.1), new Mob("Burning Bones", Look.mob(Body.SKELETON, "entity/skeleton/wither_skeleton", 0xFFFFA060, 1.1f).wears("gold", -1, "item/golden_sword"), 1.2, 1.4),
            zombie("Ash Walker", 0xFF907068, 1.1f, "netherite", "item/netherite_axe", 1.5, 1.2), new Mob("Ember Archer", Look.mob(Body.SKELETON, "entity/skeleton/skeleton", 0xFFFF9060, 1).wears("leather", 0xFF601000, "item/bow"), 1, 1.5), new Mob("Blackstone Golem", Look.mob(Body.GOLEM, "entity/iron_golem/iron_golem", 0xFF806870, 1.05f), 2, 1.2)),
            new Mob("Bal", Look.mob(Body.MAGMA, "entity/slime/magmacube", 0xFFFFC080, 5.5f), 1.4, 1.1)),
        new Place("The Starfall", "block/lapis_block", "block/sea_lantern", "block/calcite", "block/black_concrete", 0x04081C, 0xA0D0FF, List.of(new Mob("Fallen Star", Look.mob(Body.CRYSTAL, "entity/end_crystal/end_crystal", 0xFFA0F0FF, 0.9f), 0.9, 1.5), new Mob("Bronze Sentinel", Look.mob(Body.GOLEM, "entity/iron_golem/iron_golem", 0xFFE0A050, 1), 2, 1.3),
            new Mob("Star Hunter", Look.mob(Body.SKELETON, "entity/skeleton/stray", 0xFFB0D0FF, 1.1f).wears("diamond", -1, "item/bow"), 1.1, 1.5), new Mob("Serpent Hatchling", Look.mob(Body.DRAGON, "entity/enderdragon/dragon", 0xFF80FFB0, 0.2f), 1.3, 1.4), ender("Oracle of Delphi", 0xFFFFD0F0, 1, "gold", -1, "item/blaze_rod", 1.4, 1.4)),
            new Mob("Draco, the Wyrm", Look.mob(Body.DRAGON, "entity/enderdragon/dragon", 0xFFC080FF, 0.5f), 1.3, 1.15)),
        new Place("The Wolf Den", "block/spruce_planks", "block/spruce_log", "block/snow", "block/spruce_planks", 0x0A121C, 0xC0E0FF, List.of(new Mob("Old Wolf", Look.mob(Body.WOLF, "entity/wolf/wolf_angry", -1, 1.2f), 1, 1.2), new Mob("Sven Follower", Look.mob(Body.WOLF, "entity/wolf/wolf_snowy_angry", -1, 1.5f), 1.3, 1.2),
            new Mob("Sven Alpha", Look.mob(Body.WOLF, "entity/wolf/wolf_black_angry", -1, 1.8f), 1.6, 1.3), new Mob("Lost Trapper", Look.mob(Body.ZOMBIE, "entity/zombie/zombie", 0xFFD0E0F0, 1).wears("leather", 0xFF70584A, "item/iron_axe"), 1.2, 1.3)),
            new Mob("Fenrir", Look.mob(Body.WOLF, "entity/wolf/wolf_ashen_angry", 0xFFB8C8E8, 2.7f), 1.3, 1.15)),
        new Place("The Spider's Cellar", "block/cobbled_deepslate", "block/mossy_cobblestone", "block/podzol_top", "block/cobbled_deepslate", 0x0A0806, 0xFFA080, List.of(new Mob("Cellar Spider", Look.mob(Body.SPIDER, "entity/spider/spider", -1, 1.2f), 1.1, 1.2), new Mob("Cave Spider", Look.mob(Body.SPIDER, "entity/spider/cave_spider", -1, 0.9f), 0.8, 1.4),
            new Mob("Tarantula Vermin", Look.mob(Body.SPIDER, "entity/spider/spider", 0xFFC08060, 1.5f), 1.5, 1.2), new Mob("Web Archer", Look.mob(Body.SKELETON, "entity/skeleton/skeleton", -1, 1).wears("leather", 0xFFD8D8D8, "item/bow"), 1, 1.5)),
            new Mob("The Broodfather", Look.mob(Body.SPIDER, "entity/spider/spider", 0xFFFF9080, 3.2f), 1.3, 1.15)),
        new Place("The Sunken Temple", "block/prismarine_bricks", "block/dark_prismarine", "block/prismarine", "block/dark_prismarine", 0x04202A, 0x80FFF0, List.of(new Mob("Guardian", Look.mob(Body.GUARDIAN, "entity/guardian/guardian", -1, 1.3f), 1.2, 1.3), new Mob("Drowned Priest", Look.mob(Body.ZOMBIE, "entity/zombie/drowned", -1, 1).wears("gold", -1, "item/trident"), 1.3, 1.3),
            new Mob("Tide Archer", Look.mob(Body.SKELETON, "entity/skeleton/stray", 0xFFA0FFF0, 1).wears("leather", 0xFF107080, "item/bow"), 1, 1.5), new Mob("Coral Golem", Look.mob(Body.GOLEM, "entity/iron_golem/iron_golem", 0xFFFFA0B8, 1), 2, 1.2)),
            new Mob("The Elder Guardian", Look.mob(Body.GUARDIAN, "entity/guardian/guardian_elder", -1, 2.4f), 1.35, 1.1)),
        new Place("The Mushroom Halls", "block/mushroom_stem", "block/red_mushroom_block", "block/mycelium_top", "block/brown_mushroom_block", 0x181014, 0xFFC0B0, List.of(new Mob("Spore Cow", Look.mob(Body.COW, "entity/cow/mooshroom_brown", -1, 1), 1.5, 1.2), new Mob("Puffball", Look.mob(Body.SLIME, "entity/slime/slime", 0xFFFFC0A0, 2.6f), 1.3, 1.2),
            new Mob("Mouldy Ghoul", Look.mob(Body.ZOMBIE, "entity/zombie/zombie", 0xFFD0B0C0, 1.05f).wears("leather", 0xFF903030, "item/iron_hoe"), 1.4, 1.3), new Mob("Bog Archer", Look.mob(Body.SKELETON, "entity/skeleton/bogged", -1, 1).wears("", -1, "item/bow"), 1, 1.5)),
            new Mob("The Great Mooshroom", Look.mob(Body.COW, "entity/cow/mooshroom_red", -1, 2.1f), 1.35, 1.15)),
        new Place("The Fortress", "block/nether_bricks", "block/red_nether_bricks", "block/soul_sand", "block/nether_bricks", 0x180404, 0xFF7040, List.of(new Mob("Blaze", Look.mob(Body.BLAZE, "entity/blaze/blaze", -1, 1), 1.1, 1.5), new Mob("Fortress Knight", Look.mob(Body.SKELETON, "entity/skeleton/wither_skeleton", -1, 1.2f).wears("netherite", -1, "item/netherite_sword"), 1.5, 1.4),
            new Mob("Pigman Butcher", Look.mob(Body.ZOMBIE, "entity/zombie/zombie", 0xFFFFB0B0, 1.1f).wears("gold", -1, "item/golden_axe"), 1.5, 1.3), new Mob("Ember Mite", Look.mob(Body.MITE, "entity/endermite/endermite", 0xFFFF8040, 3), 0.9, 1.5)),
            new Mob("The Great Ghast", Look.mob(Body.GHAST, "entity/ghast/ghast", -1, 0.5f), 1.35, 1.15)),
        new Place("The Copper Works", "block/cut_copper", "block/weathered_cut_copper", "block/smooth_stone", "block/oxidized_cut_copper", 0x100C08, 0xFFC890, List.of(new Mob("Copper Helper", Look.mob(Body.COPPER, "entity/copper_golem/copper_golem", -1, 1.5f), 1.2, 1.3), new Mob("Rusty Helper", Look.mob(Body.COPPER, "entity/copper_golem/copper_golem_oxidized", -1, 1.9f), 1.8, 1.2),
            new Mob("Foundry Hand", Look.mob(Body.ZOMBIE, "entity/zombie/zombie", 0xFFE0B090, 1.05f).wears("copper", -1, "item/iron_pickaxe"), 1.4, 1.4), new Mob("Short Circuit", Look.mob(Body.CREEPER, "entity/creeper/creeper", 0xFFA0E0FF, 1.1f), 1.1, 1.6)),
            new Mob("The Copper Colossus", Look.mob(Body.COPPER, "entity/copper_golem/copper_golem_exposed", -1, 2.5f), 1.35, 1.15)),
        new Place("The Pale Garden", "block/pale_oak_log", "block/pale_moss_block", "block/pale_moss_block", "block/pale_oak_planks", 0x50545A, 0xFFE0C0, List.of(new Mob("Creaking", Look.mob(Body.CREAKING, "entity/creaking/creaking", -1, 0.85f), 1.6, 1.4), new Mob("Moss Ghoul", Look.mob(Body.ZOMBIE, "entity/zombie/zombie", 0xFFD8E0D8, 1), 1.4, 1.3),
            new Mob("Pale Archer", Look.mob(Body.SKELETON, "entity/skeleton/skeleton", -1, 1).wears("leather", 0xFFE0E0E0, "item/bow"), 1.1, 1.6), new Mob("Pale Spider", Look.mob(Body.SPIDER, "entity/spider/spider", 0xFFF0F0F0, 1.3f), 1.3, 1.4)),
            new Mob("The Oldest Creaking", Look.mob(Body.CREAKING, "entity/creaking/creaking", 0xFFE8D8D0, 1.35f), 1.35, 1.15)),
        new Place("The Mansion", "block/bookshelf", "block/dark_oak_planks", "block/birch_planks", "block/dark_oak_planks", 0x100804, 0xFFD090, List.of(new Mob("Evoker", Look.mob(Body.ILLAGER, "entity/illager/evoker", -1, 1), 1.3, 1.5), new Mob("Vindicator", Look.mob(Body.ILLAGER, "entity/illager/vindicator", -1, 1.05f), 1.5, 1.5),
            new Mob("Mansion Cat", Look.mob(Body.CAT, "entity/cat/cat_black", -1, 1.4f), 0.9, 1.5), new Mob("The Help", Look.mob(Body.ZOMBIE, "entity/zombie/zombie", -1, 1).wears("leather", 0xFF181818, "item/iron_shovel"), 1.5, 1.3)),
            new Mob("The Illusioner", Look.mob(Body.ILLAGER, "entity/illager/illusioner", -1, 1.45f), 1.35, 1.15)),
        new Place("The Pyramid", "block/sandstone", "block/chiseled_sandstone", "block/sandstone_top", "block/cut_sandstone", 0x1C1408, 0xFFE0A0, List.of(new Mob("Husk", Look.mob(Body.ZOMBIE, "entity/zombie/husk", -1, 1.05f), 1.5, 1.3), new Mob("Parched Archer", Look.mob(Body.SKELETON, "entity/skeleton/parched", -1, 1).wears("gold", -1, "item/bow"), 1.1, 1.6),
            new Mob("Tomb Scarab", Look.mob(Body.MITE, "entity/endermite/endermite", 0xFF60C0A0, 3), 1, 1.5), new Mob("Jackal Guard", Look.mob(Body.SKELETON, "entity/skeleton/wither_skeleton", -1, 1.2f).wears("gold", -1, "item/golden_sword"), 1.5, 1.5)),
            new Mob("The Last Pharaoh", Look.mob(Body.ZOMBIE, "entity/zombie/husk", 0xFFFFF0C0, 1.5f).wears("gold", -1, "item/golden_hoe"), 1.35, 1.15)),
        new Place("The Storm Peak", "block/diorite", "block/light_gray_wool", "block/snow", "block/light_gray_wool", 0x283040, 0xD0E0FF, List.of(new Mob("Phantom", Look.mob(Body.PHANTOM, "entity/phantom/phantom", -1, 1.3f), 1.1, 1.5), new Mob("Summit Archer", Look.mob(Body.SKELETON, "entity/skeleton/stray", -1, 1).wears("iron", -1, "item/bow"), 1.2, 1.6),
            new Mob("Snow Wolf", Look.mob(Body.WOLF, "entity/wolf/wolf_snowy_angry", -1, 1.5f), 1.4, 1.5), new Mob("Cloud Golem", Look.mob(Body.GOLEM, "entity/iron_golem/iron_golem", 0xFFE0E8FF, 1.1f), 2.1, 1.3)),
            new Mob("The Night Terror", Look.mob(Body.PHANTOM, "entity/phantom/phantom", 0xFFC0A0FF, 2.4f), 1.35, 1.15)),
        new Place("The Hall of Mirrors", "block/quartz_pillar", "block/iron_block", "block/polished_diorite", "block/black_concrete", 0x181C24, 0xF0F4FF, List.of(new Mob("Mirrored Squire", mirrored("steve", "iron", "item/iron_sword"), 1.5, 1.4), new Mob("Mirrored Bowman", mirrored("kai", "chainmail", "item/bow"), 1.2, 1.7),
            new Mob("Mirrored Shredder", mirrored("efe", "diamond", "item/diamond_axe"), 1.5, 1.6), new Mob("Mirrored Golem", Look.mob(Body.GOLEM, "entity/iron_golem/iron_golem", 0xFFA0C0FF, 1), 2.1, 1.3)),
            new Mob("Your Reflection", Look.mob(Body.HUMAN, Figure.YOU, 0xFFB0C8FF, 1.35f).wears("diamond", -1, "item/diamond_sword"), 1.4, 1.2)),
        new Place("The Eclipse", "block/black_concrete", "block/ochre_froglight_side", "block/polished_deepslate", "block/black_concrete", 0x0C0402, 0xFFB050, List.of(ender("Shadow of Nihil", 0xFF6060A0, 1.05f, "netherite", -1, "item/diamond_shovel", 1.5, 1.6), new Mob("Shadow of Draco", Look.mob(Body.DRAGON, "entity/enderdragon/dragon", 0xFF706090, 0.24f), 1.5, 1.6),
            new Mob("Shadow of Fenrir", Look.mob(Body.WOLF, "entity/wolf/wolf_black_angry", 0xFF8080A0, 1.9f), 1.6, 1.6), new Mob("Eclipsed Knight", Look.mob(Body.SKELETON, "entity/skeleton/wither_skeleton", -1, 1.2f).wears("netherite", -1, "item/netherite_sword"), 1.7, 1.5), new Mob("Dark Star", Look.mob(Body.CRYSTAL, "entity/end_crystal/end_crystal", 0xFFFFB040, 1), 1.1, 1.8)),
            new Mob("The Eclipse", Look.mob(Body.WITHER, "entity/wither/wither", 0xFFFFB070, 1.7f), 1.4, 1.1)));
    static final int FLOORS_EACH = 5;

    static Place place(int floor) {
        return PLACES.get((floor - 1) / FLOORS_EACH % PLACES.size());
    }

    static boolean isBoss(int floor) {
        return floor % FLOORS_EACH == 0;
    }

    final String name;
    final Look look;
    final Plan plan;
    /** Null for a mob. */
    final Hero hero;
    final boolean boss;
    /** Somebody from a floor who came along, and why. Null for all others. */
    Npc npc;
    Fate bond;
    /** Null for everyone but a champion. */
    Trait trait;
    /** What it loses in each round. */
    double poison;
    double most;
    double health;
    double power;
    /** What is left of each part of a mob. */
    final double[] parts;

    // What one of the team has lost.
    boolean rightArm = true;
    boolean leftArm = true;
    int legs = 2;
    int eyes = 2;
    boolean bleeds;

    // In this fight.
    int waits;
    boolean guards;
    boolean away;
    /** Its next blow is twice as hard. */
    boolean poised;
    boolean taunts;
    boolean stunned;
    /** Its next blow is the one that takes a limb. */
    boolean charges;
    /** The part that it holds its arms before, or -1. */
    int covers = -1;
    /** Its cover was broken, or its blow was blocked: until its next turn it is easy to hit. */
    boolean reels;
    /** How well it knows what comes, for each part. Less, when something else is struck. */
    final int[] wary;
    /** How often each part was struck in this round. */
    final int[] struckAt;
    /** Your secret worked on it. */
    boolean tricked;

    // For the picture, in the time of the game.
    long struck = -10_000;
    Move move = Move.SLASH;
    /** Who it goes for. */
    Fighter goal;
    /** How long it takes until the blow is there. */
    long takes = 420;
    long guarded = -10_000;
    long wounded = -10_000;
    long died = -10_000;

    private Fighter(String name, Look look, Plan plan, Hero hero, boolean boss, double most, double power) {
        this.name = name;
        this.look = look;
        this.plan = plan;
        this.hero = hero;
        this.boss = boss;
        this.most = health = most;
        this.power = power;
        parts = plan.parts.stream().mapToDouble(part -> part.share * most).toArray();
        wary = new int[parts.length];
        struckAt = new int[parts.length];
    }

    static Fighter hero(Hero hero, int stars, int level, int sword, int armour) {
        double more = 1 + 0.15 * (stars - 1);
        return new Fighter(hero.name, hero.look, Plan.HUMAN, hero, false, Math.round((45 + 10 * level + 4 * armour) * hero.health * more), (8 + 2 * level + 3 * sword) * hero.power * more);
    }

    private static final double BOSS_HEALTH = 11;
    private static final double BOSS_POWER = 1.45;

    /** One of so many who come at once. */
    static Fighter mob(Mob mob, int floor, int of, boolean boss) {
        double alone = boss ? BOSS_HEALTH : of == 1 ? 1.6 : 1;
        return new Fighter(mob.name, mob.look, mob.plan(), null, boss, Math.round((20 + 9 * floor * (1 + floor / 14d)) * mob.health * alone), (7 + 2.6 * floor * (1 + floor / 16d)) * mob.power * (boss ? BOSS_POWER : of == 1 ? 1.45 : 1.2));
    }

    /** For somebody that strong to show on what they can. It hardly strikes back. */
    static Fighter target(double strength) {
        Mob mob = PLACES.getFirst().mobs().getFirst();
        return new Fighter("Target", mob.look, mob.plan(), null, false, Math.round(7 * strength), 1);
    }

    /** Stronger than the others, and with a trait. */
    static Fighter champion(Mob mob, int floor, int of, Trait trait) {
        Fighter one = mob(new Mob(trait.label + " " + mob.name, mob.look, mob.health * 1.6, mob.power * 1.15), floor, of, false);
        one.trait = trait;
        return one;
    }

    /** One whom you only bring to the way down. */
    boolean isGuest() {
        return bond == Fate.SAVIOUR;
    }

    boolean lives() {
        return health > 0;
    }

    boolean has(String part) {
        for (int i = 0; i < parts.length; i++) if (plan.parts.get(i).id.equals(part)) return parts[i] > 0;
        return false;
    }

    /** The parts of the model that are gone. */
    Set<String> lost() {
        Set<String> lost = new HashSet<>();
        if (hero != null) {
            // Heroes without arms or legs of their own only show it in their numbers.
            if (!look.body().isHumanoid()) return lost;
            if (!rightArm) lost.add("right_arm");
            if (!leftArm) lost.add("left_arm");
            if (legs < 2) lost.add("right_leg");
            if (legs < 1) lost.add("left_leg");
        } else {
            for (int i = 1; i < parts.length; i++) if (parts[i] <= 0) lost.add(plan.parts.get(i).id);
        }
        return lost;
    }

    /** How hard it still hits, with the arms it has left. */
    double strength() {
        if (hero != null) return power * (rightArm ? leftArm ? 1 : 0.85 : leftArm ? 0.6 : 0.35);
        if (plan == Plan.HUMAN || plan == Plan.THREE) return power * (has("right_arm") ? has("left_arm") ? 1 : 0.65 : has("left_arm") ? 0.65 : 0.3);
        return power * (plan == Plan.DRAGON && !has("tail") || plan == Plan.BEAST && !has("legs") ? 0.75 : 1);
    }

    /** Only somebody with arms, or with what it stands on, can strike so hard that a limb is gone. */
    boolean canCharge() {
        return plan == Plan.BLOB || (plan == Plan.HUMAN || plan == Plan.THREE ? has("right_arm") || has("left_arm") : has(plan.stands));
    }

    /** It needs something to cover itself with. */
    boolean canCover() {
        return !tricked && !stunned && canCharge();
    }

    /** What it does when it strikes: one of these. */
    List<Move> moves() {
        Body body = look.body();
        if (look.weapon().endsWith("bow")) return List.of(Move.SHOT);
        return switch (body) {
            case DRAGON -> List.of(Move.BREATH, Move.SLASH, Move.SLAM);
            case ENDERMAN -> boss ? List.of(Move.BLINK, Move.SLASH, Move.BREATH) : List.of(Move.BLINK, Move.SLASH);
            case WARDEN -> List.of(Move.SLAM, Move.SLASH, Move.BREATH);
            case GOLEM -> List.of(Move.SLAM, Move.SLASH);
            case WITHER, GHAST, BLAZE, GUARDIAN -> List.of(Move.BREATH, Move.LEAP);
            case ILLAGER -> List.of(Move.SLASH, Move.BLINK);
            case CREAKING -> List.of(Move.SLAM, Move.SLASH);
            case MITE, SLIME, MAGMA, CREEPER, CHICKEN, FROG, CRYSTAL, WOLF, SPIDER, COW, CAT, PHANTOM -> boss ? List.of(Move.LEAP, Move.SLAM, Move.STAB) : List.of(Move.LEAP, Move.STAB);
            default -> boss ? List.of(Move.SLASH, Move.STAB, Move.SLAM) : List.of(Move.SLASH, Move.STAB);
        };
    }

    int chance(Fighter target, int part, Strike strike) {
        int chance = target.plan.parts.get(part).chance + strike.chance - 16 * target.wary[part];
        if (target.plan.stands != null && !target.has(target.plan.stands)) chance += 20;
        if (target.stunned || target.reels) chance += 25;
        if (eyes < 2) chance -= eyes == 1 ? 10 : 45;
        return Math.clamp(chance, 5, 100);
    }

    private static final String[] LIMBS = {"an eye", "a leg", "the left arm", "the right arm", "an eye", "a leg"};

    /** Takes one limb that is still there, and says which. Null when nothing is left to take. */
    String lose(Random random) {
        int from = random.nextInt(LIMBS.length);
        for (int i = 0; i < LIMBS.length; i++) {
            String limb = LIMBS[(from + i) % LIMBS.length];
            boolean there = limb.equals("an eye") ? eyes > 0 : limb.equals("a leg") ? legs > 0 : limb.equals("the left arm") ? leftArm : rightArm;
            if (!there) continue;
            if (limb.equals("an eye")) eyes--;
            else if (limb.equals("a leg")) legs--;
            else if (limb.equals("the left arm")) leftArm = false;
            else rightArm = false;
            bleeds = true;
            return limb;
        }
        return null;
    }

    boolean isWhole() {
        return rightArm && leftArm && legs == 2 && eyes == 2;
    }

    /** One limb grows back, the worst loss first. */
    String regrow() {
        if (eyes == 0 || eyes == 1 && rightArm && leftArm && legs == 2) {
            eyes++;
            return "an eye";
        }
        if (!rightArm) {
            rightArm = true;
            return "the right arm";
        }
        if (legs < 2) {
            legs++;
            return "a leg";
        }
        if (!leftArm) {
            leftArm = true;
            return "the left arm";
        }
        return null;
    }

    void heal(double amount) {
        if (lives()) health = Math.min(most, health + amount);
    }
}
