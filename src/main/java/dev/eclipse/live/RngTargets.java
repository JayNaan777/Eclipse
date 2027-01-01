package dev.eclipse.live;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Collectors;
import java.util.stream.Stream;

/** Everything /rng lets you pick, as DragSim's wiki lists it. */
// shortcut: the wiki of December 2026, with the only dungeon floor that is out. Add the others when they open
final class RngTargets {
    /** How many it takes to fill the meter, and how rare it is without one: 1 in odds, for each tier of a slayer, where 0 is never. Capped means that the meter only fills and does not raise the chance. */
    record Target(String id, String name, int required, List<Integer> odds, boolean capped, double amount) {
        boolean isPet() {
            return id.matches(".+_pet_(?:common|uncommon|rare|epic|legendary)");
        }
    }

    /** Each has a meter of its own. The unit is what fills it, and the id is what DragSim's site calls it. */
    record Activity(String name, String unit, String id, List<Target> targets) {}

    static final List<Activity> ALL = parse("""
        # Revenant Horror|boss|revenant
        revenant_viscera|Revenant Viscera|1|2,1,2,1,1
        undead_catalyst|Undead Catalyst|50|0,100,100,67,50
        revenant_catalyst|Revenant Catalyst|67|0,67,67,286,167
        rose_of_lies|Rose of Lies|200|0,0,0,0,200
        beheaded_horror|Beheaded Horror|200|0,0,200,333,200
        crypt_cache_item|Crypt Cache|334|0,0,0,667,333
        flesh_fang|Flesh Fang|1250|0,0,0,1250,1250
        shard_of_the_shredded|Shard Of The Shredded|1667|0,0,0,3333,1667
        scythe_blade|Scythe Blade|3334|0,0,0,5000,3333
        warden_heart|Warden Heart|20000|0,0,0,0,20000
        # Voidgloom Seraph|boss|voidgloom
        summoning_eye|Summoning Eye|5|0,20,10,5,5
        null_atom|Null Atom|20|0,0,33,20,0
        void_talisman|Void Talisman|100|0,0,200,100,100
        golden_eye|Golden Eye|125|0,0,333,125,125
        etherwarp_conduit|Etherwarp Conduit|200|0,0,0,200,200
        crypt_cache_item|Crypt Cache|334|0,0,667,333,333
        transmission_tuner|Transmission Tuner|334|0,0,1000,333,333
        soulflow_pile|Soulflow Pile|750|0,0,0,750,750
        high_class_archfiend_dice|High Class Archfiend Dice|1000|0,0,0,1000,1000
        void_fang|Void Fang|1250|0,0,0,1250,875
        void_upgrade_stone|Void Upgrade Stone|2000|0,0,0,2000,2000
        judgement_core|Judgement Core|5000|0,0,0,5000,5000
        # Riftborn Seraph|boss|voidgloom_5
        riftstring|Riftstring|584|0,0,0,0,583
        streak_anchor|Streak Anchor|700|0,0,0,0,700
        flesh_fang|Flesh Fang|875|0,0,0,0,875
        void_fang|Void Fang|875|0,0,0,0,875
        seraphs_tally|Seraph's Tally|1167|0,0,0,0,1167
        seraphs_halo|Seraph's Halo|2334|0,0,0,0,2333
        magical_scroll|Magical Scroll|2625|0,0,0,0,2625
        black_hole_fragment|Black Hole Fragment|2626|0,0,0,0,2625
        seraph_quill|Seraph Quill|2917|0,0,0,0,2917
        art_of_war|The Art of War|4375|0,0,0,0,4375
        shadow_warp_scroll|Shadow Warp Scroll|29400|0,0,0,0,29400|!
        # Endermauler|boss|voidbound_4
        mana_soulstone|Mana Soulstone|40
        enquickening|Enquickening|80
        voidstalker_carapace|Voidstalker Carapace|572
        rune_etched_blade|Rune-etched Blade|58
        slimy_engraving|Slimy Engraving|50
        rift_apex|Rift Apex|200
        riftspirit|Riftspirit|100
        # Nihil|boss|voidbound_5
        mana_soulstone|Mana Soulstone|34
        enquickening|Enquickening|50
        rune_etched_blade|Rune-etched Blade|40
        slimy_engraving|Slimy Engraving|40
        voidstalker_carapace|Voidstalker Carapace|320
        rift_apex|Rift Apex|200
        riftspirit|Riftspirit|67
        empyrean|Empyrean|50
        peak_of_the_void|Peak of the Void|160
        # Sven Packmaster|boss|sven_packmaster
        howl_rune|Howl Rune I|100
        gleipnir_link|Gleipnir Link|200
        red_claw_egg|Red Claw Egg|250
        moonbitten_fang|Moonbitten Fang|286
        grizzly_salmon|Grizzly Salmon|400
        high_class_archfiend_dice|High Class Archfiend Dice|445|444
        # Fenrir|boss|fenrir
        howl_rune|Howl Rune I|100
        gleipnir_link|Gleipnir Link|200
        red_claw_egg|Red Claw Egg|250
        moonbitten_fang|Moonbitten Fang|286
        grizzly_salmon|Grizzly Salmon|400
        high_class_archfiend_dice|High Class Archfiend Dice|445|444
        # The Disturbed|kill|the_disturbed
        rift_shard|Rift Shard|350
        primordial_ooze|Primordial Ooze|1167
        heart_of_the_disturbed|Heart of the Disturbed|1459
        rift_hourglass|Rift Hourglass|1750
        corrupted_core|Corrupted Core|2188
        art_of_war|The Art of War|3500
        implosion_scroll|Implosion Scroll|13125||!
        necron_handle|Necron's Handle|17500||!
        # Protector Dragon|kill|dragon_protector
        aspect_of_the_dragons|Aspect of the Dragons|15
        dragon_scale|Dragon Scale|34
        dragon_claw|Dragon Claw|34
        hot_potato_book|Hot Potato Book|200
        pure_seeds|Pure Seeds|250
        pet_item_hardened_scales_uncommon|Hardened Scales|250
        jolly_pink_rock|Jolly Pink Rock|500
        ender_dragon_pet_epic|Epic Ender Dragon|770
        dwarf_turtle_shelmet|Dwarf Turtle Shelmet|1000
        mythic_carrot|Mythic Carrot|2000
        mysterious_handle|Mysterious Handle|3334
        ender_dragon_pet_legendary|Legendary Ender Dragon|5000
        # Old Dragon|kill|dragon_old
        aspect_of_the_dragons|Aspect of the Dragons|15
        dragon_scale|Dragon Scale|34
        dragon_claw|Dragon Claw|34
        hot_potato_book|Hot Potato Book|200
        fierce_feather|Fierce Feather|334
        ender_dragon_pet_epic|Epic Ender Dragon|770
        mythic_carrot|Mythic Carrot|2000
        mysterious_handle|Mysterious Handle|3334
        ender_dragon_pet_legendary|Legendary Ender Dragon|5000
        # Unstable Dragon|kill|dragon_unstable
        scroll_dragon_nest|Travel Scroll to Dragon's Nest|7
        aspect_of_the_dragons|Aspect of the Dragons|15
        dragon_scale|Dragon Scale|34
        dragon_claw|Dragon Claw|34
        suspicious_vial|Suspicious Vial|200
        maxors_wand|Maxor's Wand|500
        ender_dragon_pet_epic|Epic Ender Dragon|770
        mythic_carrot|Mythic Carrot|2000
        mysterious_handle|Mysterious Handle|3334
        ender_dragon_pet_legendary|Legendary Ender Dragon|5000
        # Young Dragon|kill|dragon_young
        aspect_of_the_dragons|Aspect of the Dragons|15
        dragon_scale|Dragon Scale|34
        dragon_claw|Dragon Claw|34
        rapid_cannon|Rapid Cannon|250
        optical_lens|Optical Lens|334
        spirit_stone|Spirit Stone|500
        ender_dragon_pet_epic|Epic Ender Dragon|770
        mythic_carrot|Mythic Carrot|2000
        mysterious_handle|Mysterious Handle|3334
        ender_dragon_pet_legendary|Legendary Ender Dragon|5000
        # Strong Dragon|kill|dragon_strong
        aspect_of_the_dragons|Aspect of the Dragons|15
        dragon_scale|Dragon Scale|34
        dragon_claw|Dragon Claw|34
        tiger_pet_legendary|Legendary Tiger|50
        pet_item_sharpened_claws_uncommon|Sharpened Claws|200
        pet_item_iron_claws_rare|Iron Claws|334
        necron_aegis|Necron's Aegis|500
        ender_dragon_pet_epic|Epic Ender Dragon|770
        mythic_carrot|Mythic Carrot|2000
        mysterious_handle|Mysterious Handle|3334
        ender_dragon_pet_legendary|Legendary Ender Dragon|5000
        # Wise Dragon|kill|dragon_wise
        aspect_of_the_dragons|Aspect of the Dragons|15
        dragon_scale|Dragon Scale|34
        dragon_claw|Dragon Claw|34
        necromancers_brooch|Necromancer's Brooch|40
        crown_of_greed|Crown of Greed|200
        maxor_wand|Storm's Wand|500
        sheep_pet_legendary|Legendary Sheep|500
        pet_item_textbook|Textbook|500
        ender_dragon_pet_epic|Epic Ender Dragon|770
        heroic_stone|Heroic Stone|1500
        mythic_carrot|Mythic Carrot|2000
        mysterious_handle|Mysterious Handle|3334
        ender_dragon_pet_legendary|Legendary Ender Dragon|5000
        # Superior Dragon|kill|dragon_superior
        aspect_of_the_dragons|Aspect of the Dragons|15
        dragon_horn|Dragon Horn|20
        dragon_scale|Dragon Scale|34
        dragon_claw|Dragon Claw|34
        black_cat_pet_legendary|Legendary Black Cat|334
        pet_item_lucky_clover|Lucky Clover|500
        ender_dragon_pet_epic|Epic Ender Dragon|770
        golden_gun|Golden Gun|1000
        mythic_carrot|Mythic Carrot|2000
        ender_dragon_pet_legendary|Legendary Ender Dragon|5000
        # Golden Dragon|kill|dragon_golden
        golden_hot_potato_book|Golden Hot Potato Book|30
        midas_jewel|Midas Jewel|50
        recombobulator_3000|Recombobulator 3000|50
        golden_droplet|Golden Droplet|75
        golden_egg|Golden Egg|3000
        # Arcane Dragon|kill|dragon_arcane
        aspect_of_the_dragons|Aspect of the Dragons|15
        ancestral_scale|Ancestral Scale|15
        hot_potato_book|Hot Potato Book|20
        arcane_heart|Arcane Heart|25
        dragon_scale|Dragon Scale|34
        dragon_claw|Dragon Claw|34
        sheep_pet_legendary|Legendary Sheep|100
        ender_dragon_pet_epic|Epic Ender Dragon|770
        mythic_carrot|Mythic Carrot|2000
        mysterious_handle|Mysterious Handle|3334
        ender_dragon_pet_legendary|Legendary Ender Dragon|5000
        # Chaotic Dragon|kill|dragon_chaotic
        aspect_of_the_dragons|Aspect of the Dragons|15
        ancestral_scale|Ancestral Scale|15
        hot_potato_book|Hot Potato Book|20
        chaotic_stinger|Chaotic Stinger|25
        dragon_scale|Dragon Scale|34
        dragon_claw|Dragon Claw|34
        enderman_pet_legendary|Legendary Enderman|100
        ender_dragon_pet_epic|Epic Ender Dragon|770
        mythic_carrot|Mythic Carrot|2000
        mysterious_handle|Mysterious Handle|3334
        ender_dragon_pet_legendary|Legendary Ender Dragon|5000
        # Berserk Dragon|kill|dragon_berserk
        aspect_of_the_dragons|Aspect of the Dragons|15
        ancestral_scale|Ancestral Scale|15
        hot_potato_book|Hot Potato Book|20
        berserk_fang|Berserk Fang|25
        dragon_scale|Dragon Scale|34
        dragon_claw|Dragon Claw|34
        tiger_pet_legendary|Legendary Tiger|100
        ender_dragon_pet_epic|Epic Ender Dragon|770
        mythic_carrot|Mythic Carrot|2000
        mysterious_handle|Mysterious Handle|3334
        ender_dragon_pet_legendary|Legendary Ender Dragon|5000
        # Ender Node|node|mine_node
        endermite_pet_common|Common Endermite|1500
        endermite_pet_uncommon|Uncommon Endermite|3000
        endermite_pet_rare|Rare Endermite|7500
        endermite_pet_epic|Epic Endermite|30000
        endermite_pet_legendary|Legendary Endermite|150000
        # End Stone|block|mine_end_stone
        silverfish_pet_common|Common Silverfish|300000
        silverfish_pet_uncommon|Uncommon Silverfish|600000
        silverfish_pet_rare|Rare Silverfish|1500000
        silverfish_pet_epic|Epic Silverfish|6000000
        silverfish_pet_legendary|Legendary Silverfish|30000000
        # Obsidian|block|mine_obsidian
        obsidian_golem_pet_common|Common Obsidian Golem|20000
        obsidian_golem_pet_uncommon|Uncommon Obsidian Golem|40000
        obsidian_golem_pet_rare|Rare Obsidian Golem|100000
        obsidian_golem_pet_epic|Epic Obsidian Golem|400000
        obsidian_golem_pet_legendary|Legendary Obsidian Golem|2000001
        # Amethyst Block|block|mine_amethyst_block
        void_fragment|Void Fragment|100000
        scatha_pet_rare|Rare Scatha|600000
        scatha_pet_epic|Epic Scatha|1200000
        scatha_pet_legendary|Legendary Scatha|3600001
        # Crying Obsidian|block|mine_crying_obsidian
        bal_pet_epic|Epic Bal|60000
        bal_pet_legendary|Legendary Bal|150000
        # Wormhole Runs|core|wormhole_run
        flawless_amethyst|Flawless Amethyst|13
        wormhole_cell|Wormhole Cell|9
        void_fragment|Void Fragment|20||1.5
        gemstone_core|Gemstone Core|40
        void_core|Void Core|500
        soul_of_the_void|Soul of the Void|60|100
        # Floor 1|S+ run|dungeon_f1
        awakened_sanctifier|Dawnbreaker|467|714|!
        dungeonbreaker_pickaxe|Dungeonbreaker|300|381|!
        oathguard_helmet|Oathguard Helmet|75|53|!
        oathguard_chestplate|Oathguard Chestplate|234|238|!
        oathguard_leggings|Oathguard Leggings|117|79|!
        oathguard_boots|Oathguard Boots|75|53|!
        catacombs_expert_ring|Catacombs Expert Ring|240|153|!
        wither_artifact|Wither Artifact|420|318|!
        excavators_heart|Excavator's Heart|360|381|!
        cartographers_charm|Cartographer's Charm|240|254|!
        reinforced_plating|Reinforced Plating|150|95|!
        warrior_soul|Warrior Rune|150|95|!
        dungeon_sack|Dungeon Sack|300|429|!
        recall_totem|Recall Totem|225|214|!
        # Floor 1 Class Items|S run|dungeon_class_f1
        skeletal_warrior_totem|Skeletal Warrior Totem|20|0|!
        sanctuary_relic|Sanctuary Relic|20|0|!
        ravaging_dagger|Ravaging Dagger|20|0|!
        oathbound_blade|Oathbound Blade|20|0|!
        dusk_shiv|Dusk Shiv|20|0|!
        warrior_soul|Warrior Soul|20|0|!
        wither_soul|Wither Soul|20|0|!
        """);

    /** The wiki does not have these yet, so the rest of their drops comes from their menu in /rng. */
    static final List<Activity> LEARNED = ALL.stream().filter(activity -> activity.id.matches("sven_packmaster|fenrir")).toList();
    private static final Pattern ODDS = Pattern.compile("Odds: 1/([\\d,.]+[kmb]?)\\b.*", Pattern.CASE_INSENSITIVE);
    private static final Pattern KILLS = Pattern.compile("Kills: [\\d,.]+[kmb]?/([\\d,.]+[kmb]?)", Pattern.CASE_INSENSITIVE);
    private static final Pattern SAVED = Pattern.compile("([a-z0-9_]+)\\|([^|;]+)\\|(\\d{1,9})\\|(\\d{1,9})");

    private RngTargets() {}

    /** Those whose menu has this title. DragSim has one for both, "Sven and Fenrir RNG Meter". */
    static List<Activity> learned(String title) {
        return LEARNED.stream().filter(activity -> title.toLowerCase(Locale.ROOT).contains(activity.name.split(" ")[0].toLowerCase(Locale.ROOT))).toList();
    }

    /** One in such a menu, or null for a button. */
    static Target read(String id, String name, List<String> lore) {
        long odds = number(ODDS, lore);
        long kills = number(KILLS, lore);
        return odds < 1 || kills < 1 || name.isBlank() ? null : new Target(id, name.replaceAll("[|;]", " ").strip(), (int) kills, List.of((int) odds), false, 1);
    }

    private static long number(Pattern pattern, List<String> lore) {
        return lore.stream().map(line -> pattern.matcher(line.strip())).filter(Matcher::matches).mapToLong(found -> Math.min(Integer.MAX_VALUE, Math.round(Text.amount(found.group(1))))).findFirst().orElse(0);
    }

    static String save(List<Target> targets) {
        return targets.stream().map(target -> target.id + "|" + target.name + "|" + target.required + "|" + target.odds.getFirst()).collect(Collectors.joining(";"));
    }

    /** Without what somebody broke in the file. */
    static List<Target> load(String saved) {
        return Stream.of(saved.split(";")).map(SAVED::matcher).filter(Matcher::matches).map(found -> new Target(found.group(1), found.group(2), Integer.parseInt(found.group(3)), List.of(Integer.parseInt(found.group(4))), false, 1)).filter(target -> target.required > 0 && target.odds.getFirst() > 0).toList();
    }

    static void set(Activity activity, List<Target> targets) {
        if (targets.isEmpty()) return;
        activity.targets.clear();
        activity.targets.addAll(targets);
    }

    private static List<Activity> parse(String text) {
        List<Activity> all = new ArrayList<>();
        text.lines().forEach(line -> {
            String[] parts = line.split("\\|");
            if (line.startsWith("# ")) {
                all.add(new Activity(parts[0].substring(2), parts[1], parts[2], new ArrayList<>()));
                return;
            }
            int required = Integer.parseInt(parts[2]);
            List<Integer> odds = parts.length < 4 || parts[3].isEmpty() ? List.of(required) : Stream.of(parts[3].split(",")).map(Integer::valueOf).toList();
            String mark = parts.length < 5 ? "" : parts[4];
            all.getLast().targets.add(new Target(parts[0], parts[1], required, odds, mark.equals("!"), mark.isEmpty() || mark.equals("!") ? 1 : Double.parseDouble(mark)));
        });
        return List.copyOf(all);
    }

    /** What a slayer boss belongs to, by its name in the sidebar, or null when its meter has nothing to pick. */
    static Activity slayer(String boss) {
        String name = boss.toLowerCase(Locale.ROOT);
        // shortcut: the menu does not say what tiers I to III drop, so they have no advice. Add them when someone shows their odds
        if (name.startsWith("sven packmaster") && tier(boss) < 4) return null;
        String wanted = name.startsWith("fenrir") || name.startsWith("sven packmaster") && tier(boss) == 5 ? "Fenrir" : name.startsWith("sven packmaster") ? "Sven" : name.contains("horror") ? "Revenant" : name.contains("voidgloom") ? "Voidgloom" : name.contains("riftborn") ? "Riftborn"
            : name.contains("endermauler") || name.contains("voidbound") && tier(boss) == 4 ? "Endermauler" : name.contains("nihil") || name.contains("voidbound") && tier(boss) == 5 ? "Nihil" : null;
        return wanted == null ? null : ALL.stream().filter(activity -> activity.name.startsWith(wanted)).findFirst().orElse(null);
    }

    /** 1 to 5. The strongest have no number. */
    static int tier(String boss) {
        String number = boss.substring(boss.lastIndexOf(' ') + 1).toUpperCase(Locale.ROOT);
        int tier = List.of("I", "II", "III", "IV", "V").indexOf(number) + 1;
        return tier == 0 ? 5 : tier;
    }
}
