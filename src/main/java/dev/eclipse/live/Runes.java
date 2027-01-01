package dev.eclipse.live;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.EnumSet;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ThreadLocalRandom;
import java.util.stream.Collectors;
import net.minecraft.client.Minecraft;
import net.minecraft.client.particle.Particle;
import net.minecraft.client.particle.SingleQuadParticle;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ColorParticleOption;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.gizmos.Gizmos;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.ItemTags;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.animal.feline.CatSoundVariants;
import net.minecraft.world.entity.animal.wolf.WolfSoundVariants;
import net.minecraft.world.entity.projectile.arrow.AbstractArrow;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ProjectileWeaponItem;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;

/** Every rune of DragSim and some of our own, on any item you hold or wear. Only you see them. */
final class Runes {
    enum Kind {
        SWORD, BOW, AXE, HOE, WAND, PICKAXE, DRILL, HELMET, CHESTPLATE, LEGGINGS, BOOTS;

        /** What the last line of a description says, such as "LEGENDARY DUNGEON SWORD", or else what the item is. Null when no rune goes on it. */
        static Kind of(ItemStack stack) {
            List<String> lore = Lore.of(stack);
            Kind said = of(lore);
            if (said != null) return said;
            if (stack.getItem() instanceof ProjectileWeaponItem) return BOW;
            if (stack.is(ItemTags.SWORDS)) return SWORD;
            if (stack.is(ItemTags.AXES)) return AXE;
            if (stack.is(ItemTags.PICKAXES)) return PICKAXE;
            if (stack.is(ItemTags.HOES)) return HOE;
            return switch (Looks.slot(stack)) {
                // Every accessory with a head as its picture could be worn, too.
                case HEAD -> isSomethingElse(lore) ? null : HELMET;
                case CHEST -> CHESTPLATE;
                case LEGS -> LEGGINGS;
                case FEET -> BOOTS;
                case null, default -> null;
            };
        }

        boolean isWorn() {
            return this == HELMET || this == CHESTPLATE || this == LEGGINGS || this == BOOTS;
        }

        /** Whether a description ends with a type no rune goes on, such as "EPIC ACCESSORY". A plain "EPIC" says nothing. */
        static boolean isSomethingElse(List<String> lore) {
            for (String line : lore.reversed()) if (Rarity.of(List.of(line)) != null) return of(lore) == null && line.matches(".*\\b(?!VERY\\b|DUNGEON\\b|" + Arrays.stream(Rarity.values()).map(Rarity::name).collect(Collectors.joining("\\b|")) + "\\b)[A-Z]{2,}.*");
            return false;
        }

        static Kind of(List<String> lore) {
            for (String line : lore.reversed()) {
                if (Rarity.of(List.of(line)) == null) continue;
                for (Kind kind : values()) if (line.matches(".*\\b(LONG|SHORT)?" + kind + "\\b.*")) return kind;
                return null;
            }
            return null;
        }
    }

    enum Rune {
        SEARING("Grand Searing", "blaze_powder", "Spiraling flames surround you.", Kind.CHESTPLATE),
        MEOW("Meow Music", "note_block", "Slaying an enemy releases colorful notes and a cat meow.", Kind.SWORD, Kind.BOW),
        ICE("Ice Skating", "ice", "Leave sparkling ice trails beneath your feet.", Kind.BOOTS),
        RAINBOW("Rainbow Carpet", "magenta_carpet", "Leave a rainbow carpet bordered by white sparkles.", Kind.BOOTS),
        CROWNED("Crowned", "golden_helmet", "Stand still for 5 seconds to reveal a golden crown.", Kind.HELMET),
        RAINY("Rainy Day", "water_bucket", "A storm cloud rains above your head.", Kind.HELMET),
        HEARTS("Heartsplosion", "poppy", "Slain enemies burst into glowing hearts.", Kind.SWORD, Kind.BOW),
        END("End", "ender_eye", "Arrows and strikes leave dark smoke and witch sparks.", Kind.SWORD, Kind.BOW),
        EMBER("Embertrail", "magma_cream", "Apply to a sword to give its strike an ember trail.", Kind.SWORD),
        GHOST("Ghostlight", "soul_lantern", "Apply to a bow to give its arrows a pale violet trail.", Kind.BOW),
        SNOW("Snowfall", "snowball", "Apply to boots to leave snowflake footprints.", Kind.BOOTS),

        // Every other rune of SkyBlock, as SkyTrim lists them.
        BITE("Bite", "spider_eye", "Arrows leave a dark red trail.", Kind.BOW),
        FIRE_SPIRAL("Fire Spiral", "fire_charge", "Flames spiral around your arrows.", Kind.BOW),
        GEM("Gem", "emerald", "Arrows leave a trail of gems.", Kind.BOW),
        GOLDEN("Golden", "gold_ingot", "Arrows leave a golden trail.", Kind.BOW),
        ICY("Ice", "packed_ice", "Arrows leave snow and ice.", Kind.BOW),
        LAVA("Lava", "lava_bucket", "Arrows spit lava.", Kind.BOW),
        TEARS("Lavatears", "ghast_tear", "Arrows drip lava.", Kind.BOW),
        MAGICAL("Magical", "enchanted_book", "Arrows have a magical shine.", Kind.BOW),
        SLIMY("Slimy", "slime_ball", "Arrows leave slime.", Kind.BOW),
        SMOKEY("Smokey", "campfire", "Arrows leave smoke.", Kind.BOW),
        WAKE("Wake", "heart_of_the_sea", "Arrows leave splashing water.", Kind.BOW),
        WHITE_SPIRAL("White Spiral", "feather", "White sparks spiral around your arrows.", Kind.BOW),

        BARK("Bark Tunes", "bone", "Slain enemies release notes and a bark.", Kind.SWORD, Kind.BOW),
        BLOOD("Blood", "redstone", "Slain enemies bleed.", Kind.SWORD, Kind.BOW),
        LOVE("Hearts", "pink_dye", "Slain enemies leave a few hearts.", Kind.SWORD, Kind.BOW),
        JERRY("Jerry", "villager_spawn_egg", "Slain enemies leave a happy villager's voice.", Kind.SWORD, Kind.BOW),
        LIGHTNING("Lightning", "lightning_rod", "Sometimes lightning strikes what you slay.", Kind.SWORD, Kind.BOW),
        MUSIC("Music", "jukebox", "Slain enemies release notes.", Kind.SWORD, Kind.BOW),
        SNOWY("Snow", "snow_block", "Slain enemies burst into snow.", Kind.SWORD, Kind.BOW),
        SOULTWIST("Soultwist", "soul_torch", "Souls twist up from slain enemies.", Kind.SWORD, Kind.BOW),
        SPIRIT("Spirit", "soul_sand", "A white spirit leaves slain enemies.", Kind.SWORD, Kind.BOW),
        PESTILENCE("Pestilence", "rotten_flesh", "Slain enemies leave a green cloud.", Kind.SWORD, Kind.BOW),

        FADING_BLUE("Fading Blue", "blue_dye", "Your axe leaves a blue trail.", Kind.AXE),
        FADING_GREEN("Fading Green", "green_dye", "Your axe leaves a green trail.", Kind.AXE),
        FADING_WHITE("Fading White", "white_dye", "Your axe leaves a white trail.", Kind.AXE),
        FADING_RAINBOW("Fading Rainbow", "magenta_dye", "Your axe leaves a trail in every colour.", Kind.AXE),
        BARKSHATTER("Barkshatter", "oak_log", "Your axe throws bark all over the place.", Kind.AXE),
        SOUL_SLICE("Soul Slice", "sculk_catalyst", "Your axe slices souls.", Kind.AXE),
        FIERY_BURST("Fiery Burst", "blaze_rod", "Your hoe bursts into flames.", Kind.HOE),

        CLOUDS("Clouds", "white_wool", "Walk on clouds.", Kind.BOOTS),
        COUTURE("Couture", "arrow", "Sparks and flames wind around your way.", Kind.BOOTS),
        DARKNESS("Darkness Within", "coal", "Smoke and flames rise behind you.", Kind.BOOTS),
        ENDERSNAKE("Endersnake", "ender_pearl", "A purple snake follows you.", Kind.BOOTS),
        FLOWERY("Flowery Carpet", "green_carpet", "Leave a green carpet.", Kind.BOOTS),
        FLOWING("Flowing Fall", "orange_tulip", "Leave flowers in the colours of autumn.", Kind.BOOTS),
        GOLD_CARPET("Golden Carpet", "yellow_carpet", "Leave a golden carpet with burning edges.", Kind.BOOTS),
        HOT("Hot", "magma_block", "Your shoes drip lava.", Kind.BOOTS),
        COLOURS("Rainbow", "firework_star", "Leave sparks in every colour.", Kind.BOOTS),
        REDSTONE("Redstone", "redstone_torch", "Leave redstone dust.", Kind.BOOTS),
        SNAKE("Snake", "vine", "A green snake follows you.", Kind.BOOTS),
        SPARKLING("Sparkling", "firework_rocket", "Your shoes sparkle.", Kind.BOOTS),
        TIDAL("Tidal", "prismarine_shard", "A wave of drops follows you.", Kind.BOOTS),
        ZAP("Zap", "lime_dye", "Leave green sparks.", Kind.BOOTS),

        BLOOMING("Blooming", "flowering_azalea", "Stand still and the ground around you blooms.", Kind.CHESTPLATE),
        ENCHANT("Enchant", "enchanting_table", "Stand still in a pillar of runes.", Kind.CHESTPLATE),
        FREEZING("Grand Freezing", "blue_ice", "Stand still in a circle of ice.", Kind.CHESTPLATE),
        GARDENING("Grand Gardening", "wheat", "Stand still in a circle of green and gold.", Kind.CHESTPLATE),
        LEAFING("Grand Leaf-ing", "cherry_leaves", "Stand still in a circle of petals.", Kind.CHESTPLATE),
        HARMONY("Harmony", "music_disc_cat", "Stand still and notes float around you.", Kind.CHESTPLATE),
        ORNAMENTAL("Ornamental", "spruce_sapling", "Stand still to become a decorated tree.", Kind.CHESTPLATE),
        PEAFOWL("Peafowl", "warped_fungus", "Stand still to spread blue feathers.", Kind.CHESTPLATE),
        FEAR("Primal Fear", "wither_skeleton_skull", "Stand still in a dark circle.", Kind.CHESTPLATE),
        PUMPKINS("Prancin' Pumpkin", "jack_o_lantern", "Stand still and small pumpkins hop around you.", Kind.CHESTPLATE),
        SNOWRIDER("Snowrider", "powder_snow_bucket", "Stand still on a large snowflake.", Kind.CHESTPLATE),
        SUNNY("Sunny Spiral", "sunflower", "Stand still and the heat of the sun rises around you.", Kind.CHESTPLATE),
        PUMPKIN("Super Pumpkin", "carved_pumpkin", "Stand still in a giant pumpkin.", Kind.CHESTPLATE),
        TURKEY("Turkey", "chicken", "Stand still to spread brown feathers.", Kind.CHESTPLATE),

        ANTLERS("Antlers", "dead_bush", "Stand still to grow antlers.", Kind.HELMET),
        SUN("Blazing Sun", "blaze_powder", "Stand still and the sun blazes above you.", Kind.HELMET),
        SMITTEN("Smitten", "red_dye", "Stand still and a heart is drawn above you.", Kind.HELMET),
        SPELLBOUND("Spellbound", "lapis_lazuli", "Stand still under a halo of runes.", Kind.HELMET),

        // Our own, named as in KillEffects.
        BLACK_HOLE("Black Hole", "obsidian", "A black hole swallows what you slay.", Kind.SWORD, Kind.BOW, Kind.WAND),
        TORNADO("Tornado", "wind_charge", "A tornado carries off what you slay.", Kind.SWORD, Kind.BOW, Kind.WAND),
        FIREWORK("Firework", "firework_rocket", "Slain enemies go up as a firework.", Kind.SWORD, Kind.BOW, Kind.WAND),
        DISSOLVE("Dissolve", "diamond", "Slain enemies float away as pixels.", Kind.SWORD, Kind.BOW, Kind.WAND),
        THUNDER("Thunder", "trident", "Lightning and a shock wave hit what you slay.", Kind.SWORD, Kind.BOW, Kind.WAND),
        FROZEN("Frozen", "packed_ice", "Slain enemies freeze and shatter.", Kind.SWORD, Kind.BOW, Kind.WAND),
        COINS("Coins", "gold_nugget", "Slain enemies are a fountain of gold.", Kind.SWORD, Kind.BOW, Kind.WAND),
        SOULS("Souls", "soul_campfire", "Blue fire winds up from slain enemies.", Kind.SWORD, Kind.BOW, Kind.WAND),

        // Around you all the time, in third person.
        HALO("Halo", "glowstone_dust", "A golden halo above your head.", Kind.HELMET),
        STAR("Star Crown", "nether_star", "A star turns above your head.", Kind.HELMET),
        HELIX("Helix", "pink_dye", "Two strands of light wind around you.", Kind.CHESTPLATE),
        ORBIT("Orbit", "light_blue_dye", "Blue lights circle around you.", Kind.CHESTPLATE),
        ATOM("Atom", "heart_of_the_sea", "Three lights race around you on their rings.", Kind.CHESTPLATE),
        ANGEL("Angel Wings", "feather", "White wings on your back.", Kind.CHESTPLATE),
        DEMON("Demon Wings", "dragon_breath", "Dark red wings on your back.", Kind.CHESTPLATE),
        VORTEX("Vortex", "wind_charge", "A green whirl around your legs.", Kind.LEGGINGS),
        SATURN("Saturn", "gold_ingot", "The rings of a planet around your waist.", Kind.LEGGINGS),
        CIRCLE("Summoning Circle", "amethyst_shard", "A magic circle turns below you.", Kind.BOOTS),
        RIPPLES("Ripples", "prismarine_crystals", "Waves spread from your feet.", Kind.BOOTS),

        // While you mine a block, and when it breaks.
        GEM_BURST("Gem Burst", "emerald", "Blocks burst into gems.", Kind.PICKAXE, Kind.DRILL),
        MOLTEN("Molten Core", "magma_block", "Blocks melt and spit lava.", Kind.PICKAXE, Kind.DRILL),
        CRYSTAL("Crystal", "amethyst_cluster", "Blocks shatter into amethyst.", Kind.PICKAXE, Kind.DRILL),
        PRISM("Prism", "magenta_glazed_terracotta", "Blocks end in a whirl of every colour.", Kind.PICKAXE, Kind.DRILL),
        METEOR("Meteor", "firework_star", "A shooting star hits what you break.", Kind.PICKAXE, Kind.DRILL),
        STORM("Storm", "lightning_rod", "Sparks fly, and lightning strikes what you break.", Kind.PICKAXE, Kind.DRILL),
        PERMAFROST("Permafrost", "blue_ice", "Blocks freeze and burst into ice.", Kind.PICKAXE, Kind.DRILL),
        RIFT("Rift", "ender_eye", "A rift swallows what you break.", Kind.PICKAXE, Kind.DRILL);

        /** What Aura draws. */
        private static final Set<Rune> AURAS = EnumSet.range(HALO, RIPPLES);

        private static final Set<Rune> ALIKE = EnumSet.of(END, EMBER, GHOST);
        /** What arrows leave behind. */
        private static final Set<Rune> ARROWS = Arrays.stream(values()).filter(rune -> ALIKE.contains(rune) || rune.on.equals(Set.of(Kind.BOW))).collect(Collectors.toCollection(() -> EnumSet.noneOf(Rune.class)));
        /** What strikes leave behind. */
        // shortcut: an axe you throw has its trail on the swing, because it looks like any other entity to the game
        private static final Set<Rune> STRIKES = Arrays.stream(values()).filter(rune -> ALIKE.contains(rune) || rune.on.contains(Kind.AXE) || rune.on.contains(Kind.HOE)).collect(Collectors.toCollection(() -> EnumSet.noneOf(Rune.class)));
        /** What happens to those you slay. */
        private static final Set<Rune> KILLS = EnumSet.of(MEOW, HEARTS, BARK, BLOOD, LOVE, JERRY, LIGHTNING, MUSIC, SNOWY, SOULTWIST, SPIRIT, PESTILENCE, BLACK_HOLE, TORNADO, FIREWORK, DISSOLVE, THUNDER, FROZEN, COINS, SOULS);

        final String label;
        /** The item that stands for it in the menu. */
        final String icon;
        final String about;
        /** What it goes on. */
        final Set<Kind> on;

        Rune(String label, String icon, String about, Kind... on) {
            this.label = label;
            this.icon = icon;
            this.about = about;
            this.on = Set.of(on);
        }

        /** "sword, bow". */
        String places() {
            return on.stream().sorted().map(kind -> kind.name().toLowerCase(Locale.ROOT)).collect(Collectors.joining(", "));
        }

        static Rune named(String name) {
            for (Rune rune : values()) if (rune.label.equalsIgnoreCase(name)) return rune;
            return null;
        }
    }

    private static final class Flight {
        private final boolean mine;
        private Vec3 at;
        private boolean flew;
        private boolean landed;

        Flight(boolean mine, Vec3 at) {
            this.mine = mine;
            this.at = at;
        }
    }

    /** A flower has a colour. A snowflake has none and is 0. */
    private record Print(Vec3 at, double way, long tick, int colour) {}

    private static final int[] RAINBOW = {0xFF4040, 0xFF9A30, 0xFFF040, 0x50E050, 0x40D0FF, 0x5070FF, 0xB050FF};
    private static final int[] EMBERS = {0xFF3A10, 0xFF6A18, 0xFFA030, 0xC01810};
    private static final int[] GEMS = {0x2EE56B, 0x5DE8F0, 0xE84A5F, 0xB05CFF};
    private static final int[] AUTUMN = {0xD15F40, 0xDA4444, 0xE99615, 0xE9C315, 0xFBD3DF, 0xCC4E74};
    private static final int CROWN_AFTER = 100;
    /** Ticks one strike takes, and its points in each. */
    private static final int STRIKE = 3;
    private static final int POINTS = 12;
    /** A slash is wide in the middle and thin at its ends. */
    private static final double WIDE = 0.45;
    private static final int LAYERS = 4;
    private static final double ARC = Math.toRadians(140);
    private static final double REACH = 2.2;
    /** Further than this in one tick, you were teleported. */
    private static final double JUMP = 4;
    /** Closer to your eyes, a trail would only be in the way. */
    private static final double CLEAR = 1.5;
    private static final double NEAR = 16;
    private static final int MOST = 40;
    private static final double STEP = 0.8;
    private static final int PRINT_LASTS = 120;

    private final Swaps runes;
    private final Map<AbstractArrow, Flight> arrows = new HashMap<>();
    private final Set<Mob> alive = new HashSet<>();
    private final List<Print> prints = new ArrayList<>();
    private final KillEffects effects = new KillEffects();
    private final MineRunes mining = new MineRunes();
    /** Around you since the last tick. */
    private Set<Rune> auras = Set.of();
    private Object level;
    private long ticks;
    private Vec3 last;
    private int still;
    private boolean left;
    private boolean swinging;
    private int swung;
    private int strike = STRIKE;
    private Vec3 eye = Vec3.ZERO;
    private Vec3 way = Vec3.ZERO;
    private Vec3 right = Vec3.ZERO;

    Runes(Swaps runes) {
        this.runes = runes;
    }

    /** What is on everything you hold and wear. */
    private Set<Rune> active(LocalPlayer player) {
        Set<Rune> on = EnumSet.noneOf(Rune.class);
        if (runes.pairs().isEmpty()) return on;
        for (EquipmentSlot slot : EquipmentSlot.values()) {
            Rune rune = on(player.getItemBySlot(slot), runes.pairs());
            if (rune != null) on.add(rune);
        }
        return on;
    }

    private static Set<Rune> both(Set<Rune> on, Set<Rune> of) {
        Set<Rune> both = EnumSet.copyOf(of);
        both.retainAll(on);
        return both;
    }

    /** The rune on an item, or null. One for something else, such as a boots rune on a sword, does nothing. When it is not clear what an item is, its rune stays. */
    static Rune on(ItemStack stack, Map<String, String> pairs) {
        Rune rune = stack.isEmpty() ? null : on(stack.getHoverName().getString(), pairs);
        if (rune == null) return null;
        Kind kind = Kind.of(stack);
        return kind == null || rune.on.contains(kind) ? rune : null;
    }

    static Rune on(String item, Map<String, String> pairs) {
        String fits = pairs.isEmpty() ? null : Looks.fits(item, pairs.keySet());
        return fits == null ? null : Rune.named(pairs.get(fits));
    }

    void tick(Minecraft mc) {
        if (level != mc.level) {
            level = mc.level;
            arrows.clear();
            alive.clear();
            prints.clear();
            effects.clear();
            last = null;
        }
        if (mc.level == null || mc.player == null || mc.isPaused()) return;
        ticks++;
        prints.removeIf(print -> ticks - print.tick > PRINT_LASTS);
        Set<Rune> on = active(mc.player);
        auras = both(on, Rune.AURAS);
        walk(mc, on);
        if (!mc.player.isInvisible()) wear(mc, on);
        strike(mc, both(on, Rune.STRIKES));
        fly(mc, both(on, Rune.ARROWS));
        slay(mc, on);
        mining.tick(mc, on(mc.player.getMainHandItem(), runes.pairs()), ticks);
        effects.tick(mc);
    }

    private void walk(Minecraft mc, Set<Rune> on) {
        Vec3 now = mc.player.position();
        Vec3 from = last;
        last = now;
        still = now.equals(from) ? still + 1 : 0;
        if (from == null || !mc.player.onGround()) return;
        Vec3 moved = now.subtract(from).multiply(1, 0, 1);
        if (moved.length() < 0.03 || moved.length() > JUMP) return;
        Vec3 side = side(moved);
        for (Vec3 at : along(from, now, 0.2)) {
            if (on.contains(Rune.ICE)) {
                for (double foot : new double[] {-0.15, 0.15}) dust(mc, at.add(side.scale(foot)).add(0, 0.05, 0), 0xA8E4FF, 0.7f);
                if (chance(5)) put(mc, ParticleTypes.END_ROD, at.add(side.scale(spread(0.3))).add(0, 0.1, 0));
            }
            if (on.contains(Rune.RAINBOW)) {
                for (int i = 0; i < RAINBOW.length; i++) dust(mc, at.add(side.scale((i - 3) * 0.14)).add(0, 0.05, 0), RAINBOW[i], 0.9f);
                for (double edge : new double[] {-0.58, 0.58}) dust(mc, at.add(side.scale(edge)).add(0, 0.08, 0), 0xFFFFFF, 0.6f);
            }
        }
        for (Rune rune : on) if (rune.on.contains(Kind.BOOTS)) step(mc, rune, now, side);
        if (on.contains(Rune.FLOWING) && ticks % 2 == 0) print(new Print(now.add(side.scale(spread(0.5))).add(0, 0.02, 0), spread(Math.PI), ticks, AUTUMN[ThreadLocalRandom.current().nextInt(AUTUMN.length)]));
        if (!on.contains(Rune.SNOW) || !prints.isEmpty() && prints.getLast().at.distanceTo(now) < STEP) return;
        left = !left;
        print(new Print(now.add(side.scale(left ? -0.16 : 0.16)).add(0, 0.02, 0), Math.atan2(moved.z, moved.x), ticks, 0));
    }

    private void print(Print print) {
        prints.add(print);
        if (prints.size() > MOST) prints.removeFirst();
    }

    /** What boots leave in one tick. The measures are those of SkyBlock, where there are any. */
    private void step(Minecraft mc, Rune rune, Vec3 now, Vec3 side) {
        switch (rune) {
            case CLOUDS -> {
                if (ticks % 4 == 0) put(mc, ParticleTypes.CLOUD, now.add(side.scale(spread(0.14))).add(0, 0.1 + spread(0.1), 0));
            }
            case COUTURE -> {
                double turn = ticks / 6.0;
                Vec3 out = side.scale(0.6 * Math.cos(turn));
                put(mc, ParticleTypes.CRIT, now.add(out).add(0, 0.27 + 0.25 * Math.sin(turn), 0));
                put(mc, ParticleTypes.FLAME, now.subtract(out).add(0, 0.27 - 0.25 * Math.sin(turn), 0));
            }
            case DARKNESS -> {
                if (ticks % 5 != 0) return;
                Vec3 at = now.add(0, ticks / 5 % 3 * 0.5, 0);
                put(mc, ParticleTypes.LARGE_SMOKE, at);
                put(mc, ParticleTypes.FLAME, at);
            }
            case ENDERSNAKE -> put(mc, ParticleTypes.WITCH, wave(now, side, 0.9, 36));
            case SNAKE -> put(mc, ParticleTypes.HAPPY_VILLAGER, wave(now, side, 1, 50));
            case TIDAL -> {
                put(mc, ParticleTypes.FALLING_WATER, wave(now, side, 1, 50));
                put(mc, ParticleTypes.SPLASH, wave(now, side, 1, 50).add(0, -0.2, 0));
            }
            case FLOWERY -> carpet(mc, now, side, 0x0D9F0F, ParticleTypes.HAPPY_VILLAGER);
            case GOLD_CARPET -> carpet(mc, now, side, chance(2) ? 0xD7A600 : 0xF0D020, ParticleTypes.FLAME);
            case FLOWING -> {
                if (ticks % 3 == 0) dust(mc, now.add(side.scale(spread(0.48))).add(0, 0.5, 0), AUTUMN[ThreadLocalRandom.current().nextInt(AUTUMN.length)], 0.8f);
            }
            case HOT -> {
                if (ticks % 2 == 0) put(mc, ParticleTypes.DRIPPING_LAVA, now.add(side.scale(spread(0.2))).add(0, 0.1, 0));
            }
            case COLOURS -> put(mc, ColorParticleOption.create(ParticleTypes.ENTITY_EFFECT, 0xFF000000 | hue(ThreadLocalRandom.current().nextFloat())), now.add(side.scale(spread(0.25))).add(0, 0.1, 0));
            case REDSTONE -> {
                if (ticks % 3 == 0) dust(mc, now.add(0, 0.1, 0), 0xE00000, 1);
            }
            case SPARKLING -> {
                if (ticks % 4 == 0) put(mc, ParticleTypes.FIREWORK, now.add(side.scale(spread(0.2))).add(0, 0.2, 0));
            }
            case ZAP -> {
                if (ticks % 4 == 0) dust(mc, now.add(0, 0.1, 0), 0x00FF00, 1);
            }
            default -> { }
        }
    }

    private Vec3 wave(Vec3 now, Vec3 side, double wide, int period) {
        return now.add(side.scale(wide * Math.sin(2 * Math.PI * ticks / period))).add(0, 0.3, 0);
    }

    private static void carpet(Minecraft mc, Vec3 now, Vec3 side, int colour, ParticleOptions edge) {
        for (int i = 0; i < 10; i++) dust(mc, now.add(side.scale(i / 10.0 - 0.45)).add(0, 0.05, 0), colour, 0.8f);
        for (double end : new double[] {-0.55, 0.55}) put(mc, edge, now.add(side.scale(end)).add(0, 0.05, 0));
    }

    static int hue(double part) {
        return Mth.hsvToRgb((float) (part - Math.floor(part)), 1, 1) & 0xFFFFFF;
    }

    private void wear(Minecraft mc, Set<Rune> on) {
        Vec3 feet = mc.player.position();
        double height = mc.player.getBbHeight() * Aura.size();
        if (on.contains(Rune.SEARING)) {
            for (int i = 0; i < 4; i++) {
                double time = ticks + i / 4.0;
                put(mc, i % 2 == 0 ? ParticleTypes.FLAME : ParticleTypes.SMALL_FLAME, feet.add(Aura.ring(time / 20 + i % 2 / 2.0, 0.7 * Aura.size())).add(0, height * (0.1 + 0.7 * (time / 30 % 1)), 0));
            }
        }
        if (on.contains(Rune.RAINY)) {
            for (int i = 0; i < 3; i++) dust(mc, feet.add(spread(0.45), height + 0.9 + spread(0.08), spread(0.45)), i == 0 ? 0x8A8F9C : 0x5C616E, 2);
            put(mc, ParticleTypes.FALLING_WATER, feet.add(spread(0.4), height + 0.75, spread(0.4)));
            if (ticks % 30 == 0) bolt(mc, feet.add(spread(0.4), 0, spread(0.4)), height + 0.75, 0xEEFF00);
        }
        if (on.contains(Rune.CROWNED) && still >= CROWN_AFTER && ticks % 3 == 0) {
            for (int i = 0; i < 16; i++) {
                Vec3 at = feet.add(Aura.ring(i / 16.0, 0.3 * Aura.size())).add(0, height + 0.15, 0);
                dust(mc, at, 0xFFC928, 0.45f);
                // Its points, with a ruby or a sapphire each.
                if (i % 4 == 0) dust(mc, at.add(0, 0.14, 0), i % 8 == 0 ? 0xFF2020 : 0x3050FF, 0.5f);
            }
        }
        // As on SkyBlock, so that they are not in your way.
        if (still >= 2) for (Rune rune : on) RuneShapes.show(mc, rune, feet, mc.player.yBodyRot, mc.player.getYHeadRot(), ticks, Aura.size());
    }

    /** Zigzag down to a place. */
    static void bolt(Minecraft mc, Vec3 to, double height, int colour) {
        double x = 0;
        double z = 0;
        for (double y = 0; y < height; y += 0.12) {
            x = Math.clamp(x + spread(0.12), -0.4, 0.4);
            z = Math.clamp(z + spread(0.12), -0.4, 0.4);
            pure(put(mc, new DustParticleOptions(colour, 0.8f), to.add(x, y, z)), colour);
        }
    }

    private void strike(Minecraft mc, Set<Rune> trails) {
        boolean fresh = isFresh(swinging, swung, mc.player.swinging, mc.player.swingTime);
        swinging = mc.player.swinging;
        swung = mc.player.swingTime;
        // Mining swings your hand all the time.
        if (fresh && !trails.isEmpty() && (mc.gameMode == null || !mc.gameMode.isDestroying())) {
            strike = 0;
            eye = mc.player.getEyePosition().add(0, -0.3, 0);
            way = mc.player.getLookAngle();
            right = side(Vec3.directionFromRotation(0, mc.player.getYRot())).scale(right.dot(side(way)) > 0 ? -1 : 1);
        }
        if (strike >= STRIKE) return;
        for (int i = 0; i < POINTS; i++) {
            double part = (strike + (double) i / POINTS) / STRIKE;
            Vec3 out = arc(way, right, part);
            for (int layer = 0; layer < LAYERS; layer++) {
                Vec3 at = eye.add(out.scale(REACH)).add(0, WIDE * Math.sin(Math.PI * part) * (layer / (LAYERS - 1.0) - 0.5), 0);
                for (Rune rune : trails) trail(mc, rune, at, Vec3.ZERO);
            }
        }
        strike++;
    }

    /** Whether a new swing began since the last tick. The game counts up while one lasts. */
    static boolean isFresh(boolean before, int ticksBefore, boolean now, int ticksNow) {
        return now && (!before || ticksNow <= ticksBefore);
    }

    /** The way to a point of a slash, which goes from 0 to 1, from one side down to the other. */
    static Vec3 arc(Vec3 way, Vec3 right, double part) {
        double turn = (0.5 - part) * ARC;
        Vec3 up = way.cross(right);
        if (up.y < 0) up = up.scale(-1);
        return way.scale(Math.cos(turn)).add(right.scale(Math.sin(turn))).add(up.scale(0.5 * (0.5 - part)));
    }

    private void fly(Minecraft mc, Set<Rune> trails) {
        if (trails.isEmpty()) {
            arrows.clear();
            return;
        }
        arrows.entrySet().removeIf(entry -> {
            if (!entry.getKey().isRemoved()) return false;
            land(mc, trails, entry.getValue());
            return true;
        });
        Vec3 eyes = mc.player.getEyePosition();
        for (Entity entity : mc.level.entitiesForRendering()) {
            if (!(entity instanceof AbstractArrow arrow)) continue;
            Vec3 now = arrow.position();
            Flight flight = arrows.get(arrow);
            if (flight == null) {
                boolean fresh = arrow.tickCount <= 2;
                Entity owner = arrow.getOwner();
                // Without an owner, a new one that close is most likely yours.
                flight = new Flight(owner == mc.player || owner == null && fresh && now.closerThan(eyes, 6), fresh ? eyes : now);
                arrows.put(arrow, flight);
            }
            if (!flight.mine || flight.landed) continue;
            if (now.closerThan(flight.at, 0.1)) {
                land(mc, trails, flight);
                continue;
            }
            Vec3 way = now.subtract(flight.at);
            for (Vec3 at : along(flight.at, now, 0.3)) if (!at.closerThan(eyes, CLEAR)) for (Rune rune : trails) trail(mc, rune, at, way);
            flight.at = now;
            flight.flew = true;
        }
    }

    private static void land(Minecraft mc, Set<Rune> trails, Flight flight) {
        if (!flight.mine || !flight.flew || flight.landed) return;
        flight.landed = true;
        for (Rune rune : trails) for (int i = 0; i < 12; i++) trail(mc, rune, flight.at.add(spread(0.4), spread(0.4), spread(0.4)), Vec3.ZERO);
    }

    /** An arrow has a way, for those that go around it. */
    private static void trail(Minecraft mc, Rune rune, Vec3 at, Vec3 way) {
        switch (rune) {
            case EMBER -> {
                dust(mc, at, EMBERS[ThreadLocalRandom.current().nextInt(EMBERS.length)], 1);
                if (chance(5)) put(mc, ParticleTypes.SMALL_FLAME, at);
                if (chance(40)) put(mc, ParticleTypes.LAVA, at);
            }
            case GHOST -> {
                // The sparks of a witch, in another colour.
                if (put(mc, ParticleTypes.WITCH, at) instanceof SingleQuadParticle spark) spark.setColor(0.8f, 0.7f, 1);
                if (chance(8)) put(mc, ParticleTypes.SOUL, at);
            }
            case BITE -> dust(mc, at, chance(3) ? 0x3A0A0A : 0xA01414, 0.8f);
            case FIRE_SPIRAL -> put(mc, ParticleTypes.FLAME, around(at, way));
            case WHITE_SPIRAL -> put(mc, ParticleTypes.FIREWORK, around(at, way));
            case GEM -> dust(mc, at.add(spread(0.08), spread(0.08), spread(0.08)), GEMS[ThreadLocalRandom.current().nextInt(GEMS.length)], 0.8f);
            case GOLDEN -> dust(mc, at, chance(3) ? 0xFFF3A0 : 0xFFC21A, 0.9f);
            case ICY -> {
                dust(mc, at, 0xA8E4FF, 0.7f);
                if (chance(3)) put(mc, ParticleTypes.SNOWFLAKE, at);
            }
            case LAVA -> {
                if (chance(3)) put(mc, ParticleTypes.LAVA, at);
                else dust(mc, at, 0xFF6A18, 0.8f);
            }
            case TEARS -> put(mc, ParticleTypes.FALLING_LAVA, at);
            case MAGICAL -> put(mc, chance(3) ? ParticleTypes.WITCH : ParticleTypes.ENCHANTED_HIT, at);
            case SLIMY -> put(mc, ParticleTypes.ITEM_SLIME, at);
            case SMOKEY -> put(mc, chance(4) ? ParticleTypes.LARGE_SMOKE : ParticleTypes.SMOKE, at);
            case WAKE -> {
                put(mc, ParticleTypes.FISHING, at);
                if (chance(3)) put(mc, ParticleTypes.SPLASH, at);
            }
            case FADING_BLUE -> dust(mc, at, chance(3) ? 0x9CC4FF : 0x2A6BFF, 0.9f);
            case FADING_GREEN -> dust(mc, at, chance(3) ? 0xB4FFB0 : 0x2ED03A, 0.9f);
            case FADING_WHITE -> dust(mc, at, chance(3) ? 0xC8C8D0 : 0xFFFFFF, 0.9f);
            case FADING_RAINBOW -> dust(mc, at, hue((at.x + at.y + at.z) / 4), 0.9f);
            case BARKSHATTER -> put(mc, new BlockParticleOption(ParticleTypes.BLOCK, Blocks.OAK_LOG.defaultBlockState()), at);
            case SOUL_SLICE -> put(mc, chance(3) ? ParticleTypes.SCULK_SOUL : ParticleTypes.SOUL_FIRE_FLAME, at);
            case FIERY_BURST -> {
                put(mc, ParticleTypes.FLAME, at);
                if (chance(12)) put(mc, ParticleTypes.LAVA, at);
            }
            default -> put(mc, chance(4) ? ParticleTypes.WITCH : ParticleTypes.SMOKE, at);
        }
    }

    /** A place on a spiral around a way. */
    static Vec3 around(Vec3 at, Vec3 way) {
        if (way.lengthSqr() < 1e-6) return at;
        Vec3 ahead = way.normalize();
        Vec3 right = side(ahead);
        double turn = at.dot(ahead) * 3;
        return at.add(right.scale(0.3 * Math.cos(turn))).add(ahead.cross(right).scale(0.3 * Math.sin(turn)));
    }

    private void slay(Minecraft mc, Set<Rune> on) {
        Set<Rune> kills = both(on, Rune.KILLS);
        if (kills.isEmpty()) {
            alive.clear();
            return;
        }
        alive.removeIf(mob -> {
            if (mob.isDeadOrDying() && isMine(mc, mob)) for (Rune rune : kills) burst(mc, rune, mob);
            return mob.isDeadOrDying() || mob.isRemoved();
        });
        for (Entity entity : mc.level.entitiesForRendering()) if (entity instanceof Mob mob && mob.isAlive()) alive.add(mob);
    }

    // shortcut: when the server does not say who hit it, what dies near you counts as yours, as for the kill counter
    private static boolean isMine(Minecraft mc, Mob mob) {
        var hit = mob.getLastDamageSource();
        Entity by = hit == null ? null : hit.getEntity();
        return by == null ? mob.closerThan(mc.player, NEAR) : by == mc.player;
    }

    private void burst(Minecraft mc, Rune rune, Mob mob) {
        Vec3 middle = mob.position().add(0, mob.getBbHeight() * 0.6, 0);
        double wide = 0.3 + mob.getBbWidth() / 2;
        switch (rune) {
            case HEARTS -> burst(mc, ParticleTypes.HEART, 14, middle, wide);
            case LOVE -> burst(mc, ParticleTypes.HEART, 5, middle, wide);
            case MEOW -> {
                notes(mc, middle, wide);
                sound(mc, middle, SoundEvents.CAT_SOUNDS.get(CatSoundVariants.SoundSet.CLASSIC).adultSounds().ambientSound().value());
            }
            case BARK -> {
                notes(mc, middle, wide);
                sound(mc, middle, SoundEvents.WOLF_SOUNDS.get(WolfSoundVariants.SoundSet.ANGRY).adultSounds().ambientSound().value());
            }
            case MUSIC -> notes(mc, middle, wide);
            case BLOOD -> {
                burst(mc, new BlockParticleOption(ParticleTypes.BLOCK, Blocks.REDSTONE_BLOCK.defaultBlockState()), 30, middle, wide);
                burst(mc, new DustParticleOptions(0x8A0A0A, 1.2f), 8, middle, wide);
            }
            case JERRY -> {
                burst(mc, ParticleTypes.HAPPY_VILLAGER, 14, middle, wide);
                sound(mc, middle, SoundEvents.VILLAGER_YES);
            }
            case LIGHTNING -> {
                if (!chance(3)) return;
                bolt(mc, mob.position(), 6, 0xD8ECFF);
                burst(mc, ParticleTypes.ELECTRIC_SPARK, 16, middle, wide);
                sound(mc, middle, SoundEvents.LIGHTNING_BOLT_IMPACT);
            }
            case SNOWY -> {
                burst(mc, ParticleTypes.SNOWFLAKE, 14, middle, wide);
                burst(mc, ParticleTypes.ITEM_SNOWBALL, 14, middle, wide);
            }
            case SOULTWIST -> {
                for (int i = 0; i < 20; i++) put(mc, i % 4 == 0 ? ParticleTypes.SOUL : ParticleTypes.SOUL_FIRE_FLAME, mob.position().add(Aura.ring(i / 10.0, wide)).add(0, i * 0.1, 0));
            }
            case SPIRIT -> {
                for (int i = 0; i < 16; i++) mc.particleEngine.createParticle(i % 4 == 0 ? ParticleTypes.SOUL : ParticleTypes.CLOUD, middle.x + spread(wide / 2), middle.y, middle.z + spread(wide / 2), 0, 0.05 + i * 0.01, 0);
            }
            case PESTILENCE -> {
                burst(mc, new DustParticleOptions(0x4E8A1E, 1.6f), 20, middle, wide);
                burst(mc, ParticleTypes.SNEEZE, 6, middle, wide);
            }
            default -> effects.start(KillEffects.Effect.valueOf(rune.name()), mob.position(), mob.getBbHeight(), mob.getBbWidth() / 2);
        }
    }

    private static void burst(Minecraft mc, ParticleOptions particle, int count, Vec3 middle, double wide) {
        for (int i = 0; i < count; i++) put(mc, particle, middle.add(spread(wide), spread(0.6), spread(wide)));
    }

    private static void notes(Minecraft mc, Vec3 middle, double wide) {
        for (int i = 0; i < 12; i++) note(mc, middle.add(spread(wide), spread(0.6), spread(wide)), i / 12.0);
    }

    /** A note takes its colour, from 0 to 1, from its speed. */
    static void note(Minecraft mc, Vec3 at, double colour) {
        mc.particleEngine.createParticle(ParticleTypes.NOTE, at.x, at.y, at.z, colour, 0, 0);
    }

    private static void sound(Minecraft mc, Vec3 at, SoundEvent sound) {
        mc.level.playLocalSound(at.x, at.y, at.z, sound, SoundSource.PLAYERS, 0.8f, (float) (1 + spread(0.15)), false);
    }

    /** The auras, and the snowflakes and flowers on the ground. Lines, because no particle lies flat. */
    void draw(Minecraft mc) {
        if (mc.level != level) return;
        Aura.draw(mc, auras);
        if (prints.isEmpty()) return;
        try (var drawing = mc.levelRenderer.collectPerFrameGizmos()) {
            for (Print print : prints) {
                int seen = Math.round(230 * Math.min(1, 2 * (1 - (ticks - print.tick) / (float) PRINT_LASTS))) << 24;
                if (print.colour != 0) {
                    flower(print, seen);
                    continue;
                }
                int colour = seen | 0xE8F6FF;
                for (int arm = 0; arm < 6; arm++) {
                    double turn = print.way + arm * Math.PI / 3;
                    Vec3 fork = print.at.add(flat(turn, 0.09));
                    Gizmos.line(print.at, print.at.add(flat(turn, 0.16)), colour, 2);
                    for (int branch = -1; branch <= 1; branch += 2) Gizmos.line(fork, fork.add(flat(turn + branch * Math.PI / 4, 0.055)), colour, 2);
                }
            }
        }
    }

    /** Five petals around a yellow middle. */
    private static void flower(Print print, int seen) {
        for (int petal = 0; petal < 5; petal++) {
            double turn = print.way + petal * Math.PI * 2 / 5;
            Vec3 tip = print.at.add(flat(turn, 0.13));
            for (int edge = -1; edge <= 1; edge++) Gizmos.line(print.at.add(flat(turn, 0.04)).add(flat(turn + Math.PI / 2, edge * 0.03)), tip, seen | print.colour, 4);
        }
        for (int i = 0; i < 2; i++) Gizmos.line(print.at.add(flat(i * Math.PI / 2, 0.03)), print.at.add(flat(i * Math.PI / 2, -0.03)), seen | 0xFFE060, 5);
    }

    private static Vec3 flat(double turn, double length) {
        return new Vec3(length * Math.cos(turn), 0, length * Math.sin(turn));
    }

    /** To the right of a way, level with the ground. */
    static Vec3 side(Vec3 way) {
        return new Vec3(-way.z, 0, way.x).normalize();
    }

    /** Places on a line, without the first. Never more than MOST, however far it is. */
    static List<Vec3> along(Vec3 from, Vec3 to, double step) {
        int count = Mth.clamp(Mth.ceil(from.distanceTo(to) / step), 1, MOST);
        List<Vec3> places = new ArrayList<>();
        for (int i = 1; i <= count; i++) places.add(from.lerp(to, (double) i / count));
        return places;
    }

    static void dust(Minecraft mc, Vec3 at, int colour, float size) {
        put(mc, new DustParticleOptions(colour, size), at);
    }

    /** The game darkens each speck of dust at random, which makes white look like dirt. */
    static void pure(Particle dust, int colour) {
        if (dust instanceof SingleQuadParticle speck) speck.setColor((colour >> 16 & 255) / 255f, (colour >> 8 & 255) / 255f, (colour & 255) / 255f);
    }

    static Particle put(Minecraft mc, ParticleOptions particle, Vec3 at) {
        return mc.particleEngine.createParticle(particle, at.x, at.y, at.z, 0, 0, 0);
    }

    static boolean chance(int in) {
        return ThreadLocalRandom.current().nextInt(in) == 0;
    }

    static double spread(double most) {
        return ThreadLocalRandom.current().nextDouble(-most, most);
    }
}
