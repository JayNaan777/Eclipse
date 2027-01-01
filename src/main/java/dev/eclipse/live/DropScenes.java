package dev.eclipse.live;

import dev.eclipse.Eclipse;
import dev.eclipse.live.Story.Kind;
import dev.eclipse.live.Story.Look;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.Queue;
import java.util.Set;
import java.util.concurrent.ThreadLocalRandom;
import java.util.function.Supplier;
import java.util.function.UnaryOperator;
import java.util.random.RandomGenerator;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.IntStream;
import java.util.stream.Stream;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.Style;
import net.minecraft.sounds.SoundEvents;

/** Plays a short film over the game for a very rare drop. */
final class DropScenes {
    /** A drop with films of its own, one of which is shown. Some pets have them only when they are legendary. */
    record Film(Look look, Pattern name, String label, boolean legendary, List<Supplier<DropScene>> takes) {
        String title() {
            return look.title();
        }
    }

    private record Showing(Film film, String label) {}

    private static final String STARFALL = "STARFALL DROP!";
    static final List<Film> FILMS = List.of(
        film("PET DROP!", false, new Look("Phoenix", Kind.HEAD, 1.6, () -> Textures.head(Textures.PHOENIX, 2), 0xFFFFF4B4, 0xFFF2560E, 0xFFFF9A2A, 0xFFA85A50, () -> SoundEvents.BLAZE_AMBIENT, 0xFFFFD24A, 0xFFFF7A1A, 0xFFD0301A), "phoenix",
            PhoenixScene::new, MagicStories.Ritual::new, MagicStories.Whirl::new, WildStories.Peek::new),
        item(new Look("Warden Heart", Kind.HEAD, 1.5, () -> Textures.head(Textures.WARDEN_HEART, 2), 0xFFFFD98A, 0xFFC4182A, 0xFFFF3A4A, 0xFF9A9AA8, () -> SoundEvents.WARDEN_HEARTBEAT, 0xFFC4182A, 0xFF7A0E1E, 0xFFFFC04A), "warden heart",
            WardenHeartScene::new, LootStories.Grave::new, LootStories.Chains::new, MagicStories.Ritual::new),
        item(new Look("Warden Core", Kind.HEAD, 1.5, () -> Textures.head(Textures.WARDEN_CORE, 2), 0xFFE8FFFF, 0xFF12909E, 0xFF4AE8F0, 0xFF70707E, () -> SoundEvents.WARDEN_SONIC_CHARGE, 0xFF12909E, 0xFF7AF0F0, 0xFF0A3A4A), "warden core",
            WardenCoreScene::new, LootStories.Geode::new, LootStories.Chains::new, LootStories.Chest::new),
        item(new Look("Giant's Core", Kind.ITEM, 1.5, () -> Textures.block(Textures.game("block/gold_block")), 0xFFFFF0D8, 0xFFD0803A, 0xFFFFC84A, 0xFF9A9AA8, () -> SoundEvents.IRON_GOLEM_HURT, 0xFFFFD84A, 0xFFD3C9BC, 0xFFE0A030), "giant'?s core",
            GiantsCoreScene::new, LootStories.Geode::new, LootStories.Forge::new, LootStories.Chest::new),
        item(new Look("Necron's Handle", Kind.ITEM, 1, () -> Textures.flat(Textures.game("item/stick"), 2), 0xFFF4E6FF, 0xFF7B3FE0, 0xFFB07AFF, 0xFF70707E, () -> SoundEvents.WITHER_AMBIENT, 0xFF7B3FE0, 0xFF2A1A4A, 0xFFE04A3A), "necron'?s handle",
            NecronsHandleScene::new, LootStories.Forge::new, LootStories.Chains::new, LootStories.Chest::new),
        pet(new Look("Scatha", Kind.HEAD, 1.6, () -> Textures.head(Textures.SCATHA, 2), 0xFFF8E4FF, 0xFF8A3FE0, 0xFFC07AFF, 0xFF70707E, () -> SoundEvents.SILVERFISH_AMBIENT, 0xFF3A3F60, 0xFF8A3FE0, 0xFF20243A),
            ScathaScene::new, WildStories.Serpent::new, LootStories.Geode::new, WildStories.Peek::new),
        pet(new Look("Bal", Kind.ITEM, 0.85, () -> new Voxels().add(new BalScene().bal, 0, -15, 0).done(), 0xFFFFF0A8, 0xFFE8380C, 0xFFFF7A1A, 0xFFA85A50, () -> SoundEvents.BLAZE_AMBIENT, 0xFFFF9A24, 0xFF8A2A06, 0xFFD0301A),
            BalScene::new, MagicStories.Whirl::new, LootStories.Chains::new, MagicStories.Ritual::new),
        pet(new Look("Obsidian Golem", Kind.HEAD, 1.6, () -> Textures.head(Textures.OBSIDIAN_GOLEM, 2), 0xFFEBD4FF, 0xFF6A38C8, 0xFF9A5AF0, 0xFF70707E, () -> SoundEvents.IRON_GOLEM_HURT, 0xFF3D2C58, 0xFF2F8F8A, 0xFF6B3FB0),
            ObsidianGolemScene::new, LootStories.Geode::new, WildStories.Peek::new, LootStories.Forge::new),
        pet(new Look("Endermite", Kind.HEAD, 1.6, () -> Textures.head(Textures.ENDERMITE, 2), 0xFFF6E0FF, 0xFF9038E0, 0xFFD070FF, 0xFFE8E6A8, () -> SoundEvents.ENDERMITE_AMBIENT, 0xFF9038E0, 0xFF36204A, 0xFFE08AFF),
            EndermiteScene::new, MagicStories.Portal::new, MagicStories.Swarm::new, WildStories.Peek::new),
        pet(new Look("Silverfish", Kind.HEAD, 1.6, () -> Textures.head(Textures.SILVERFISH, 2), 0xFFFFFFFF, 0xFF7C93B0, 0xFFC8DCF0, 0xFF9A9AA8, () -> SoundEvents.SILVERFISH_AMBIENT, 0xFF9DA6AA, 0xFF54606C, 0xFFD8E4F0),
            SilverfishScene::new, MagicStories.Swarm::new, LootStories.Geode::new, WildStories.Peek::new),
        item(new Look("Shard of the Shredded", Kind.HEAD, 1.5, () -> Textures.head(Textures.SHREDDED, 2), 0xFFE8FFFC, 0xFF14A8A4, 0xFF4AF0E8, 0xFF9A9AA8, () -> SoundEvents.ZOMBIE_AMBIENT, 0xFF14A8A4, 0xFF5AF0E0, 0xFF0A5A60), "shards? of the shredded",
            ShreddedScene::new, LootStories.Grave::new, LootStories.Forge::new, MagicStories.Swarm::new),
        item(new Look("Scythe Blade", Kind.ITEM, 1, () -> Textures.flat(Textures.game("item/diamond"), 2), 0xFFFFFFFF, 0xFF35B8C0, 0xFF6AF4F4, 0xFF9A9AA8, () -> SoundEvents.PLAYER_ATTACK_CRIT, 0xFF35E0D0, 0xFFB4FFF4, 0xFF138F88), "scythe blade",
            ScytheBladeScene::new, LootStories.Grave::new, LootStories.Forge::new, LootStories.Reel::new),
        item(new Look("Implosion Scroll", Kind.MAGIC, 1, Story::scroll, 0xFFFFF0FF, 0xFFB040D8, 0xFFD87AFF, 0xFF70707E, () -> SoundEvents.EVOKER_CAST_SPELL, 0xFFB040D8, 0xFF3E8A30, 0xFFF0B0FF), "implosion(?: scroll)?",
            ImplosionScene::new, MagicStories.Enchant::new, MagicStories.Portal::new, LootStories.Chest::new),
        item(new Look("Wither Shield Scroll", Kind.MAGIC, 1, Story::scroll, 0xFFFFF6D8, 0xFFE09A1E, 0xFFFFD04A, 0xFF70707E, () -> SoundEvents.SHIELD_BLOCK.value(), 0xFFFFD04A, 0xFF4A7AE0, 0xFFE09A1E), "wither shield(?: scroll)?",
            WitherShieldScene::new, MagicStories.Enchant::new, LootStories.Chains::new, LootStories.Reel::new),
        item(new Look("Shadow Warp Scroll", Kind.MAGIC, 1, Story::scroll, 0xFFF4E8FF, 0xFF6A2AD8, 0xFFA86AFF, 0xFF70707E, () -> SoundEvents.ENDERMAN_TELEPORT, 0xFF6A2AD8, 0xFF1E1040, 0xFFC89AFF), "shadow warp(?: scroll)?",
            ShadowWarpScene::new, MagicStories.Portal::new, MagicStories.Enchant::new, MagicStories.Whirl::new),
        item(new Look("Judgement Core", Kind.HEAD, 1.5, () -> Textures.head(Textures.JUDGEMENT_CORE, 2), 0xFFFFF4D0, 0xFFA45CF0, 0xFFC890FF, 0xFFE8E6A8, () -> SoundEvents.BELL_RESONATE, 0xFFA45CF0, 0xFFFFE8A0, 0xFFE0405A), "judge?ment core",
            JudgementCoreScene::new, MagicStories.Ritual::new, LootStories.Chains::new, LootStories.Chest::new),
        pet(new Look("Ender Dragon", Kind.HEAD, 1.6, () -> Textures.head(Textures.ENDER_DRAGON, 2), 0xFFFBEAFF, 0xFF9A30E8, 0xFFD070FF, 0xFFE8E6A8, () -> SoundEvents.ENDER_DRAGON_GROWL, 0xFF2C2638, 0xFF6A4A8A, 0xFFD070FF),
            EnderDragonScene::new, WildStories.Serpent::new, MagicStories.Portal::new, WildStories.Peek::new),
        item(new Look("Golden Egg", Kind.ITEM, 1, DropScenes::goldenEgg, 0xFFFFFBE0, 0xFFE8A018, 0xFFFFD84A, 0xFF8AA06A, () -> SoundEvents.CHICKEN_EGG, 0xFFFFD84A, 0xFFFFF4B0, 0xFFE8A018), "golden egg",
            GoldenEggScene::new, WildStories.Bloom::new, MagicStories.Swarm::new, LootStories.Reel::new),
        item(new Look("Frozen Core", Kind.ITEM, 1, () -> Textures.flat(Textures.picture(Textures.FROZEN_CORE), 2), 0xFFFFFFFF, 0xFF4AB0F0, 0xFF9AE0FF, 0xFFE0F0FF, () -> SoundEvents.PLAYER_HURT_FREEZE, 0xFFE0F6FF, 0xFF9AD8FF, 0xFF4AB0F0), "frozen core",
            FrozenCoreScene::new, MagicStories.Whirl::new, LootStories.Geode::new, LootStories.Reel::new),
        item(new Look("Void Core", Kind.ITEM, 1, () -> Textures.flat(Textures.game("item/heart_of_the_sea"), 2), 0xFFEFFBFF, 0xFF7E52F0, 0xFF8A9CFF, 0xFFE8E6A8, () -> SoundEvents.RESPAWN_ANCHOR_CHARGE, 0xFF7E52F0, 0xFF5CEBFF, 0xFF2B1A4C), "void core",
            VoidCoreScene::new, MagicStories.Portal::new, LootStories.Geode::new, LootStories.Chains::new),
        item(new Look("Soul of the Void", Kind.ITEM, 1.1, DropScenes::voidSoul, 0xFFF2FDFF, 0xFF6C5CF0, 0xFF9CD0FF, 0xFFE8E6A8, () -> SoundEvents.SOUL_ESCAPE.value(), 0xFF6C5CF0, 0xFF9CF6FF, 0xFF24164F), "soul of the void",
            VoidSoulScene::new, MagicStories.Ritual::new, MagicStories.Outline::new, MagicStories.Portal::new),
        // The Astral Dragon.
        drop(new Look("Astral Core", Kind.ITEM, 1.1, () -> Textures.flat(Textures.game("item/nether_star"), 2), 0xFFFFFFFF, 0xFFFFE070, 0xFFBFE4FF, 0xFF6A78B0, () -> SoundEvents.BEACON_ACTIVATE, 0xFFFFFFFF, 0xFFBFE4FF, 0xFFFFF0A0),
            AstralScene.Core::new, MagicStories.Outline::new, LootStories.Geode::new, MagicStories.Ritual::new),
        drop(new Look("Astral Rune I", Kind.MAGIC, 1, () -> Textures.flat(Textures.game("item/light_blue_dye"), 2), 0xFFF0F8FF, 0xFF6AA8F0, 0xFF8AC4FF, 0xFF6A78B0, () -> SoundEvents.ENCHANTMENT_TABLE_USE, 0xFF8AC4FF, 0xFFC8E4FF, 0xFFB06AFF),
            AstralScene.Rune::new, MagicStories.Enchant::new, MagicStories.Portal::new, WildStories.Brush::new),
        drop(new Look("Captured Starlight", Kind.ITEM, 1, () -> Textures.flat(Textures.game("item/echo_shard"), 2), 0xFFE8FFFF, 0xFF1E9AA0, 0xFF7AF0F0, 0xFF6A78B0, () -> SoundEvents.AMETHYST_BLOCK_CHIME, 0xFF2AC8D0, 0xFFC8FFFF, 0xFF0E5A66),
            AstralScene.Starlight::new, MagicStories.Outline::new, LootStories.Chains::new, MagicStories.Swarm::new),
        drop(new Look("Astral Orrery", Kind.OPEN, 1.5, AstralScene::orrery, 0xFFFBE0FF, 0xFFA03CE0, 0xFFD07AFF, 0xFF6A78B0, () -> SoundEvents.BEACON_POWER_SELECT, 0xFF8A3CB0, 0xFFFFD0FF, 0xFF4A78C8),
            AstralScene.Orrery::new, MagicStories.Whirl::new, LootStories.Chest::new, MagicStories.Portal::new),
        drop(new Look("Stagehand's Binding", Kind.ITEM, 1, () -> Textures.flat(Textures.game("item/lead"), 2), 0xFFFFEBD0, 0xFFC8703A, 0xFFFFC07A, 0xFF6A78B0, () -> SoundEvents.LEAD_TIED, 0xFFD08A50, 0xFF7A1E7E, 0xFFFFD86A),
            AstralScene.Binding::new, LootStories.Chest::new, LootStories.Chains::new, LootStories.Reel::new),
        drop(new Look("Arcane Capacitor", Kind.ITEM, 1, AstralScene::rod, 0xFFFFF0E4, 0xFFE0703A, 0xFFB89AFF, 0xFF6A78B0, () -> SoundEvents.COPPER_PLACE, 0xFFD87A4A, 0xFFB89AFF, 0xFFFFE8D0),
            AstralScene.Capacitor::new, LootStories.Forge::new, MagicStories.Ritual::new, LootStories.Geode::new),
        drop(new Look("Astral Dye", Kind.DYE, 1, () -> Textures.flat(Textures.game("item/lapis_lazuli"), 2), 0xFFE4ECFF, 0xFF4A5CF0, 0xFF7A9AFF, 0xFF6A78B0, () -> SoundEvents.DYE_USE, 0xFF2A3CC8, 0xFF5A8AFF, 0xFF8A5AF0, 0xFFB8D8FF),
            AstralScene.Dye::new, WildStories.Cauldron::new, WildStories.Brush::new, WildStories.Bloom::new),
        drop(new Look("Astral Egg", Kind.HEAD, 0.9, AstralScene::egg, 0xFFF4E4FF, 0xFF7A3CE0, 0xFFB07AFF, 0xFF6A78B0, () -> SoundEvents.ENDER_DRAGON_AMBIENT, 0xFFB07AFF, 0xFFFFFFFF, 0xFF7AB0FF),
            AstralScene.Egg::new, LootStories.Grave::new, LootStories.Geode::new, MagicStories.Ritual::new),
        // The Glacial Dragon.
        drop(new Look("Glacial Heart", Kind.OPEN, 1.4, GlacialScene::heart, 0xFFF8FEFF, 0xFF7AA0B4, 0xFF8AE0FF, 0xFFB4D4E8, () -> SoundEvents.WARDEN_HEARTBEAT, 0xFFB0BEC6, 0xFF7AE0FF, 0xFFFFFFFF),
            GlacialScene.Heart::new, LootStories.Geode::new, LootStories.Grave::new, LootStories.Chains::new),
        drop(new Look("Glacial Snow Globe", Kind.HEAD, 1.4, GlacialScene::globe, 0xFFFFFFFF, 0xFF5AB0E0, 0xFFBFE8FF, 0xFFB4D4E8, () -> SoundEvents.SNOW_PLACE, 0xFFFFFFFF, 0xFF7AC0DC, 0xFF3A88B0),
            GlacialScene.Globe::new, MagicStories.Whirl::new, LootStories.Chest::new, LootStories.Reel::new),
        pet(new Look("Glacial Whelp", Kind.HEAD, 1.3, GlacialScene::whelp, 0xFFF0FCFF, 0xFF2A9AE8, 0xFF7AD4FF, 0xFFB4D4E8, () -> SoundEvents.PARROT_AMBIENT, 0xFF6AD0F8, 0xFFFFFFFF, 0xFF1E6AA8),
            GlacialScene.Whelp::new, WildStories.Peek::new, MagicStories.Swarm::new, MagicStories.Whirl::new),
        drop(new Look("Glacial Dye", Kind.OPEN, 1.4, GlacialScene::dyePot, 0xFFF0FFFC, 0xFFE040B8, 0xFF7AE8F0, 0xFFB4D4E8, () -> SoundEvents.DYE_USE, 0xFF3AA8C8, 0xFF5ACCA8, 0xFFE83AC0, 0xFF2A62C0),
            GlacialScene.Dye::new, WildStories.Cauldron::new, WildStories.Brush::new, WildStories.Bloom::new),
        // Sven and Fenrir.
        drop(new Look("Howl Rune I", Kind.MAGIC, 1, () -> Textures.flat(Textures.game("item/light_gray_dye"), 2), 0xFFFFFFFF, 0xFF98A8C0, 0xFFDCE8FF, 0xFF7C8490, () -> SoundEvents.ENCHANTMENT_TABLE_USE, 0xFFDCE8FF, 0xFF98A8C0, 0xFFFFFFFF),
            FenrirScene.Howl::new, MagicStories.Enchant::new, MagicStories.Ritual::new, LootStories.Grave::new),
        drop(new Look("Gleipnir Link", Kind.ITEM, 1.1, () -> Textures.flat(Textures.game("item/iron_chain"), 2), 0xFFFFF8E0, 0xFFD09A3A, 0xFFFFD27A, 0xFF7C8490, () -> SoundEvents.CHAIN_PLACE, 0xFF6A7088, 0xFFFFD27A, 0xFF9AA0B4),
            FenrirScene.Gleipnir::new, LootStories.Chains::new, LootStories.Forge::new, LootStories.Grave::new),
        drop(new Look("Red Claw Egg", Kind.ITEM, 1, () -> Textures.flat(Textures.game("item/mooshroom_spawn_egg"), 2), 0xFFFFF0EC, 0xFFE02A20, 0xFFFF6A4A, 0xFF7C8490, () -> SoundEvents.TURTLE_EGG_CRACK, 0xFFD01A14, 0xFFFFFFFF, 0xFF8A0E0E),
            FenrirScene.Claw::new, WildStories.Peek::new, LootStories.Chest::new, WildStories.Cauldron::new),
        drop(new Look("Moonbitten Fang", Kind.HEAD, 1, FenrirScene::fang, 0xFFFFFBEC, 0xFFD8AC84, 0xFFFFEEC8, 0xFF7C8490, () -> SoundEvents.BONE_BLOCK_PLACE, 0xFFF2E2C4, 0xFFC8A48E, 0xFFFFFFFF),
            FenrirScene.Fang::new, LootStories.Grave::new, MagicStories.Outline::new, WildStories.Serpent::new),
        drop(new Look("Grizzly Salmon", Kind.ITEM, 1, () -> Textures.flat(Textures.game("item/salmon"), 2), 0xFFFFE8E0, 0xFFE0584A, 0xFFFF9A7A, 0xFF7C8490, () -> SoundEvents.SALMON_FLOP, 0xFFD85048, 0xFF7A9A86, 0xFFFFC8B0),
            FenrirScene.Salmon::new, WildStories.Cauldron::new, WildStories.Serpent::new, LootStories.Reel::new),
        drop(new Look("High Class Archfiend Dice", Kind.HEAD, 1.25, () -> Textures.head(Textures.HIGH_CLASS_DICE, 2), 0xFFFFF0B8, 0xFFE0184A, 0xFFFF5A7A, 0xFF7C8490, () -> SoundEvents.NOTE_BLOCK_BELL.value(), 0xFFB80036, 0xFFFFC83A, 0xFFFF5A7A),
            FenrirScene.Dice::new, LootStories.Reel::new, MagicStories.Ritual::new, LootStories.Chest::new),
        drop(new Look("Empyrean", Kind.ITEM, 1, () -> Textures.flat(Textures.game("item/nether_star"), 2), 0xFFFFFFFF, 0xFFFFC84A, 0xFFFFE08A, 0xFF7A6CA0, () -> SoundEvents.AMETHYST_BLOCK_CHIME, 0xFFFFF4C8, 0xFFFFC84A, 0xFFB89AFF),
            VoidboundScene.Empyrean::new, LootStories.Geode::new, MagicStories.Outline::new, MagicStories.Ritual::new),
        drop(new Look("Voidstalker Carapace", Kind.ITEM, 1, () -> Textures.flat(Textures.game("item/turtle_scute"), 2), 0xFFF0E4FF, 0xFF7A4CE0, 0xFFB08AFF, 0xFF7A6CA0, () -> SoundEvents.TURTLE_EGG_BREAK, 0xFF7A4CE0, 0xFF3A2A6A, 0xFF4AD0A0),
            VoidboundScene.Carapace::new, LootStories.Grave::new, LootStories.Forge::new, WildStories.Peek::new),
        drop(new Look("Soul of the Forgotten", Kind.HEAD, 1.4, VoidboundScene::soul, 0xFFF0FFFF, 0xFF2A9AD8, 0xFF7AE8FF, 0xFF7A6CA0, () -> SoundEvents.SOUL_ESCAPE.value(), 0xFF2A9AD8, 0xFF8AF4FF, 0xFF2A4A9A),
            VoidboundScene.Forgotten::new, LootStories.Grave::new, MagicStories.Ritual::new, LootStories.Chains::new),
        drop(new Look("Eye of Nihility", Kind.ITEM, 1, () -> Textures.flat(Textures.game("item/ender_eye"), 2), 0xFFF4E8FF, 0xFF8A2CE0, 0xFFC07AFF, 0xFF7A6CA0, () -> SoundEvents.ENDER_EYE_DEATH, 0xFF8A2CE0, 0xFF2A1040, 0xFFFFE8A0),
            VoidboundScene.Eye::new, MagicStories.Portal::new, LootStories.Chains::new, MagicStories.Outline::new),
        drop(new Look("Singularity Core", Kind.HEAD, 1.35, VoidboundScene::core, 0xFFFFF0D8, 0xFFFF7A2A, 0xFFFFA45A, 0xFF7A6CA0, () -> SoundEvents.RESPAWN_ANCHOR_CHARGE, 0xFFFF8A3A, 0xFF8A3CE8, 0xFFFFE8B0),
            VoidboundScene.Singularity::new, MagicStories.Whirl::new, LootStories.Chest::new, LootStories.Geode::new),
        drop(new Look("Peak of the Void", Kind.ITEM, 1, () -> Textures.flat(Textures.game("item/ender_eye"), 2), 0xFFFFFFFF, 0xFF6A7AF0, 0xFFA0B4FF, 0xFF7A6CA0, () -> SoundEvents.ENDER_EYE_DEATH, 0xFF6A7AF0, 0xFFE4D8FF, 0xFF3A2E66),
            VoidboundScene.Peak::new, WildStories.Serpent::new, MagicStories.Portal::new, LootStories.Reel::new),
        drop(new Look("Rift Apex", Kind.ITEM, 1, () -> Textures.flat(Textures.game("item/wind_charge"), 2), 0xFFF4F8FF, 0xFF5A8AF0, 0xFF8AC4FF, 0xFF7A6CA0, () -> SoundEvents.WIND_CHARGE_BURST.value(), 0xFF5A8AF0, 0xFFC07AFF, 0xFFD8F0FF),
            VoidboundScene.Apex::new, MagicStories.Portal::new, MagicStories.Whirl::new, LootStories.Geode::new),
        drop(new Look("Void Knight Skin", Kind.HEAD, 1.4, VoidboundScene::voidHelmet, 0xFFF8E0FF, 0xFF8A2CE0, 0xFFC86AFF, 0xFF7A6CA0, () -> SoundEvents.ARMOR_EQUIP_NETHERITE.value(), 0xFF8A2CE0, 0xFF3E2E66, 0xFFE08AFF),
            VoidboundScene.VoidKnight::new, LootStories.Forge::new, MagicStories.Portal::new, LootStories.Chains::new),
        drop(new Look("Eclipsed Knight Skin", Kind.HEAD, 1.4, VoidboundScene::eclipsedHelmet, 0xFFFFF4D0, 0xFFF08A1A, 0xFFFFB84A, 0xFF7A6CA0, () -> SoundEvents.ARMOR_EQUIP_NETHERITE.value(), 0xFFFFB03A, 0xFF2A2230, 0xFFFFD86A),
            VoidboundScene.EclipsedKnight::new, MagicStories.Ritual::new, LootStories.Forge::new, LootStories.Reel::new),
        item(new Look("Archfiend Dye", Kind.HEAD, 1.4, () -> Textures.head(Textures.ARCHFIEND_DYE, 2), 0xFFFFD9E2, 0xFFB80036, 0xFFFF2A5A, 0xFFA85A50, () -> SoundEvents.DYE_USE, 0xFFB80036, 0xFFE0184A, 0xFF7A0024, 0xFFFF5A7A), "archfiend dye",
            ArchfiendDyeScene::new, WildStories.Cauldron::new, LootStories.Reel::new, MagicStories.Ritual::new),
        star(new Look("Fallen Star", Kind.ITEM, 1, () -> Textures.flat(Textures.game("item/nether_star"), 2), 0xFFFFFFFF, 0xFFFF8AF0, 0xFFFF9AF0, 0xFFE8E6A8, () -> SoundEvents.AMETHYST_BLOCK_CHIME, 0xFFFF8AF0, 0xFF9AC4FF, 0xFFFFFFFF), "fallen star",
            FallenStarScene::new, MagicStories.Outline::new, LootStories.Geode::new, LootStories.Chest::new),
        star(new Look("Starfall Dye", Kind.DYE, 1, StarfallScene::dye, 0xFFFFFFFF, 0xFFFFA0F0, 0xFFFFB0F0, 0xFFE8E6A8, () -> SoundEvents.DYE_USE, StarDyeScene.Starfall.COLOURS), "starfall dye",
            StarDyeScene.Starfall::new, MagicStories.Outline::new, WildStories.Cauldron::new, WildStories.Brush::new),
        star(new Look("Antares Dye", Kind.DYE, 1, StarfallScene::dye, 0xFFFFE0D0, 0xFFD8183A, 0xFFFF3A3A, 0xFFE8E6A8, () -> SoundEvents.DYE_USE, StarDyeScene.Antares.COLOURS), "antares dye",
            StarDyeScene.Antares::new, WildStories.Brush::new, WildStories.Cauldron::new, MagicStories.Whirl::new),
        star(new Look("Labyrinth Dye", Kind.DYE, 1, StarfallScene::dye, 0xFFFFF0C8, 0xFFB07A2A, 0xFFFFD75A, 0xFFE8E6A8, () -> SoundEvents.DYE_USE, StarDyeScene.Labyrinth.COLOURS), "labyrinth dye",
            StarDyeScene.Labyrinth::new, LootStories.Chest::new, WildStories.Brush::new, LootStories.Reel::new),
        star(new Look("Lionheart Dye", Kind.DYE, 1, StarfallScene::dye, 0xFFFFF4C0, 0xFFF08A1A, 0xFFFFB03A, 0xFFE8E6A8, () -> SoundEvents.DYE_USE, StarDyeScene.Lionheart.COLOURS), "lionheart dye",
            StarDyeScene.Lionheart::new, MagicStories.Ritual::new, WildStories.Brush::new, WildStories.Cauldron::new),
        star(new Look("Bronze Dye", Kind.DYE, 1, StarfallScene::dye, 0xFFFFE0B0, 0xFFB0662A, 0xFFFFA04A, 0xFFE8E6A8, () -> SoundEvents.DYE_USE, StarDyeScene.Bronze.COLOURS), "bronze dye",
            StarDyeScene.Bronze::new, LootStories.Forge::new, WildStories.Cauldron::new, LootStories.Geode::new),
        star(new Look("Hesperian Apple", Kind.ITEM, 1, () -> Textures.flat(Textures.game("item/golden_apple"), 2), 0xFFFFF6D0, 0xFFE8A020, 0xFFFFD04A, 0xFF8AA06A, () -> SoundEvents.PLAYER_BURP, 0xFFFFD04A, 0xFFFFF0B0, 0xFFE8A020), "hesperian apple",
            DracoScene.Apple::new, WildStories.Bloom::new, WildStories.Serpent::new, LootStories.Chest::new),
        star(new Look("Bough of the Hesperides", Kind.ITEM, 1, () -> new DracoScene.Bough().bough, 0xFFFFFBE0, 0xFF8FD04A, 0xFFB8F06A, 0xFF8AA06A, () -> SoundEvents.AZALEA_LEAVES_PLACE, 0xFF6CC04A, 0xFFFFE07A, 0xFF3E8A3A), "bough of the hesperides",
            DracoScene.Bough::new, WildStories.Bloom::new, MagicStories.Whirl::new, WildStories.Serpent::new),
        star(new Look("Nebula Dye", Kind.DYE, 1, StarfallScene::dye, 0xFFFFE0FA, 0xFF7A4CFF, 0xFFB07AFF, 0xFFE8E6A8, () -> SoundEvents.DYE_USE, TyphonScene.Nebula.COLOURS), "nebula dye",
            TyphonScene.Nebula::new, MagicStories.Whirl::new, WildStories.Brush::new, MagicStories.Portal::new),
        star(new Look("Eye of Typhon", Kind.ITEM, 1, () -> Textures.flat(Textures.game("item/ender_eye"), 2), 0xFFFFF0C0, 0xFFFF6A1E, 0xFFFF8A3A, 0xFFE8E6A8, () -> SoundEvents.ENDER_EYE_DEATH, 0xFFFF6A1E, 0xFF4AC08A, 0xFF5A5A70), "eye of typhon",
            TyphonScene.Eye::new, MagicStories.Whirl::new, LootStories.Chains::new, MagicStories.Outline::new),
        star(new Look("Thunderbolt of Zeus", Kind.ITEM, 1, () -> new TyphonScene.Thunderbolt().bolt, 0xFFFFFFF0, 0xFFFFC020, 0xFFFFF08A, 0xFFE8E6A8, () -> SoundEvents.LIGHTNING_BOLT_THUNDER, 0xFFFFF08A, 0xFF8A98C0, 0xFFFFC020), "thunderbolt of zeus",
            TyphonScene.Thunderbolt::new, LootStories.Forge::new, MagicStories.Whirl::new, MagicStories.Outline::new),
        star(new Look("Ultimate Wise I", Kind.MAGIC, 1, () -> Textures.flat(Textures.game("item/enchanted_book"), 2), 0xFFF8F0FF, 0xFF9A5CF0, 0xFFC890FF, 0xFFE8E6A8, () -> SoundEvents.ENCHANTMENT_TABLE_USE, 0xFF9A5CF0, 0xFFFFD84A, 0xFFE0B0FF), "ultimate wise(?: i| 1)?",
            PythonScene.Wise::new, MagicStories.Enchant::new, MagicStories.Ritual::new, WildStories.Serpent::new),
        star(new Look("Delphic Tribute", Kind.ITEM, 1, () -> Textures.flat(Textures.game("item/raw_gold"), 2), 0xFFFFF8D8, 0xFFE8A41E, 0xFFFFD04A, 0xFFE8E6A8, () -> SoundEvents.EXPERIENCE_ORB_PICKUP, 0xFFFFD04A, 0xFF8A6AC0, 0xFFFFF4B0), "delphic tribute",
            PythonScene.Tribute::new, LootStories.Chest::new, WildStories.Serpent::new, LootStories.Reel::new),
        star(new Look("Oracle Dye", Kind.DYE, 1, StarfallScene::dye, 0xFFFFFBE0, 0xFFF0A020, 0xFFFFD04A, 0xFFE8E6A8, () -> SoundEvents.DYE_USE, PythonScene.Oracle.COLOURS), "oracle dye",
            PythonScene.Oracle::new, WildStories.Cauldron::new, WildStories.Brush::new, MagicStories.Ritual::new),
        star(new Look("Chimera I", Kind.MAGIC, 1, () -> Textures.flat(Textures.game("item/enchanted_book"), 2), 0xFFFFF0F8, 0xFFFF5A9A, 0xFFFF8ABA, 0xFFE8E6A8, () -> SoundEvents.ENCHANTMENT_TABLE_USE, 0xFFFF5A9A, 0xFFFFB03A, 0xFF8AE06A), "chimera(?: i| 1)?",
            ChimeraScene.Book::new, MagicStories.Enchant::new, MagicStories.Portal::new, LootStories.Reel::new),
        star(new Look("Pegasus Feather", Kind.ITEM, 1, () -> Textures.flat(Textures.game("item/feather"), 2), 0xFFFFFFFF, 0xFF8FC4FF, 0xFFBFE0FF, 0xFFE8E6A8, () -> SoundEvents.PHANTOM_FLAP, 0xFFFFFFFF, 0xFF8FC4FF, 0xFFE8D8FF), "pegasus feather",
            ChimeraScene.Feather::new, MagicStories.Whirl::new, WildStories.Bloom::new, LootStories.Chest::new),
        star(new Look("Chimera Dye", Kind.DYE, 1, StarfallScene::dye, 0xFFFFF6D8, 0xFFFF7A2E, 0xFFFF9A4A, 0xFFE8E6A8, () -> SoundEvents.DYE_USE, ChimeraScene.Dye.COLOURS), "chimera dye",
            ChimeraScene.Dye::new, WildStories.Cauldron::new, WildStories.Brush::new, MagicStories.Swarm::new),
        star(new Look("Immortal Head", Kind.ITEM, 1.9, () -> new HydraScene.Head().trophy(), 0xFFFFFBE0, 0xFFE8A41E, 0xFFFFD04A, 0xFF8AA06A, () -> SoundEvents.RAVAGER_AMBIENT, 0xFFFFD84A, 0xFFB8861E, 0xFF3E8F6A), "immortal head",
            HydraScene.Head::new, LootStories.Grave::new, LootStories.Forge::new, LootStories.Chains::new),
        star(new Look("Fang of Lerna", Kind.ITEM, 1, () -> new HydraScene.Fang().fang, 0xFFFBFFE8, 0xFF7AE03A, 0xFF9AF05A, 0xFF8AA06A, () -> SoundEvents.SLIME_ATTACK, 0xFF3E8F6A, 0xFF8CF04A, 0xFFFFFBEA), "fang of lerna",
            HydraScene.Fang::new, WildStories.Serpent::new, LootStories.Geode::new, WildStories.Cauldron::new),
        star(new Look("Hydra Dye", Kind.DYE, 1, StarfallScene::dye, 0xFFF4FFE0, 0xFF3FC07A, 0xFF6AF09A, 0xFF8AA06A, () -> SoundEvents.DYE_USE, HydraScene.Dye.COLOURS), "hydra dye",
            HydraScene.Dye::new, WildStories.Cauldron::new, WildStories.Brush::new, WildStories.Serpent::new));

    /** Two that are only known by their names. */
    private static final Map<String, Dyes.Dye> NAMED = Map.of("Starlight", Dyes.read("FFFFFF FFF2B8 C8DCFF"), "Bleach", Dyes.read("F6F6F2 DCE6EE"));
    /** Every other dye, in its own colours. */
    static final List<Film> DYES = Stream.concat(Dyes.ALL.entrySet().stream(), NAMED.entrySet().stream())
        // Two have the same name, and the Devil Clover is nothing that drops.
        .filter(dye -> !Set.of("Devil Clover", "DragSim Treasure").contains(dye.getKey()) && FILMS.stream().noneMatch(film -> film.title().equals(dye.getKey() + " Dye")))
        .map(dye -> dye(dye.getKey(), dye.getValue())).toList();

    private static final Pattern LABEL = Pattern.compile("(?i)[a-z ]*?(?:drop|(?:rare|legendary|mythic) dye)!");
    /** "Endermite Pet (Common)", with a group only when it is less than legendary. */
    private static final Pattern RARITY = Pattern.compile("\\((?:(common|uncommon|rare|epic)|legendary|mythic)\\)");
    /** Uncommon, rare and epic. */
    private static final Set<Integer> LOWER = Set.of(0x55FF55, 0x5555FF, 0xAA00AA);

    /** The films you do not want, as their names. In a class of its own, because tests have no settings. */
    static final class Unwanted {
        static final PhraseList OFF = new PhraseList("drop_scenes.off");
        static final PhraseList REMOVED = new PhraseList("drop_scenes.removed");

        private Unwanted() {}
    }

    private final Stage stage = new Stage();
    private final Queue<Showing> waiting = new ArrayDeque<>();
    /** Which of its films came last. */
    private final Map<Film, Integer> seen = new HashMap<>();
    private Film film;
    private DropScene scene;
    private String label = "";
    private long start;
    /** Chat messages from this game tick on wait until the films are over. Without one it is the highest number. */
    int held = Integer.MAX_VALUE;
    /** Sounds up to here have been played. */
    private float heard;
    /** Whether this one still needs its picture. */
    private boolean picture;
    private boolean pressed;

    private static Film film(String label, boolean legendary, Look look, String name, Supplier<DropScene> own, Story.Take... more) {
        return new Film(look, name(name), label, legendary, Stream.concat(Stream.of(own), Stream.of(more).map(take -> () -> take.of(look))).toList());
    }

    private static Film item(Look look, String name, Supplier<DropScene> own, Story.Take... more) {
        return film("RARE DROP!", false, look, name, own, more);
    }

    private static Film star(Look look, String name, Supplier<DropScene> own, Story.Take... more) {
        return film(STARFALL, false, look, name, own, more);
    }

    private static Film pet(Look look, Supplier<DropScene> own, Story.Take... more) {
        return film("PET DROP!", true, look, look.title().toLowerCase(Locale.ROOT), own, more);
    }

    private static Film pet(Look look, Story.Take own, Story.Take... more) {
        return pet(look, () -> own.of(look), more);
    }

    private static Film drop(Look look, Story.Take own, Story.Take... more) {
        // Messages leave the ' out now and then.
        return item(look, look.title().toLowerCase(Locale.ROOT).replace("'", "'?"), () -> own.of(look), more);
    }

    private static Film dye(String name, Dyes.Dye dye) {
        int[] all = dye.colours();
        int[] paint = all.length == 1 ? new int[] {all[0], Stage.blend(all[0], 0xFFFFFFFF, 0.25f), Stage.blend(all[0], 0xFF000000, 0.3f)} : IntStream.range(0, Math.min(5, all.length)).map(i -> all[i * all.length / Math.min(5, all.length)]).toArray();
        int most = Arrays.stream(paint).boxed().max(Comparator.comparingInt(DropScenes::bright)).orElseThrow();
        // Nothing of a black one would be seen in the dark.
        int light = Stage.blend(most, 0xFFFFFFFF, Math.max(0.15f, 0.6f - bright(most) / 255f));
        Look look = new Look(name + " Dye", Kind.DYE, 1, StarfallScene::dye, Stage.blend(light, 0xFFFFFFFF, 0.7f), light, light, 0xFFE8E6A8, () -> SoundEvents.DYE_USE, paint);
        String words = name.toLowerCase(Locale.ROOT);
        return film("RARE DYE!", false, look, words + " dye|dye of the " + words, () -> new WildStories.Cauldron(look), WildStories.Brush::new, MagicStories.Whirl::new, MagicStories.Outline::new);
    }

    private static int bright(int colour) {
        return ((colour >> 16 & 255) * 3 + (colour >> 8 & 255) * 6 + (colour & 255)) / 10;
    }

    /** The dragon egg in gold, as big as an item. */
    private static Voxels goldenEgg() {
        Voxels egg = Textures.egg();
        Voxels gold = new Voxels();
        for (int i = 0; i < egg.size; i++) gold.put(egg.x[i], egg.y[i], egg.z[i], Stage.bright(Stage.blend(0xFFE8A018, 0xFFFFF0A0, (egg.colour[i] >> 8 & 255) / 60f), 0.9f + 0.15f * Stage.hash(egg.x[i], egg.y[i], egg.z[i])));
        return gold.done();
    }

    private static Voxels voidSoul() {
        VoidSoulScene soul = new VoidSoulScene();
        return new Voxels().add(soul.body, 0, 0, 0).add(soul.head, 0, 11, 0).done();
    }

    /** "2x Warden Heart", "[Lvl 1] Scatha" or "Legendary Bal Pet", but not "Ender Dragon Fragment". */
    private static Pattern name(String name) {
        return Pattern.compile("(?:\\[lvl \\d+] ?)?(?:\\d+x )?(?:legendary )?(?:" + name + ")(?: pet)?(?! *[a-z](?!\\d))");
    }

    /** The film for your drop in this message, or null. */
    static Film filmOf(Component message, String player) {
        String text = message.getString();
        for (Pattern star : List.of(Trackers.STAR, Trackers.STAR_BONUS, Trackers.HOARD)) {
            Matcher found = star.matcher(Text.uncoloured(text).strip());
            if (!found.matches()) continue;
            for (int i = 1; i <= found.groupCount(); i++) {
                // Not at the commas in a number.
                for (String part : found.group(i) == null ? new String[0] : found.group(i).split(", (?:and )?| and (?=\\d)")) if (ofStar(part) != null) return ofStar(part);
            }
            return null;
        }
        // shortcut: how Hypixel words other rolls, and only a 7 gives the dye. Adjust it when somebody has seen DragSim's
        String item = Text.clean(text).matches("your (?:high class )?archfiend dice rolled an? 7\\b.*") ? "archfiend dye" : Text.clean(ChatAlerts.isLoot(text) || Trackers.STAR_DROP.matcher(Text.plain(text).strip()).matches() ? DropLog.item(text) : found(Text.clean(text), player));
        for (Film film : all().toList()) {
            if (!film.name.matcher(item).lookingAt()) continue;
            if (!film.legendary) return film;
            Matcher rarity = RARITY.matcher(Text.clean(text));
            // shortcut: without a written rarity, a pet in another colour than its rarity's counts as legendary, read its tooltip if that is ever wrong.
            boolean lower = rarity.find() ? rarity.group(1) != null : LOWER.contains(colour(message, item, film.title()));
            return lower ? null : film;
        }
        return null;
    }

    static Stream<Film> all() {
        return Stream.concat(FILMS.stream(), DYES.stream());
    }

    /** The film for something of Orion's stars, such as "1x Fallen Star", or null. */
    private static Film ofStar(String item) {
        return all().filter(film -> (film.label.equals(STARFALL) || DYES.contains(film)) && film.name.matcher(Text.clean(item)).lookingAt()).findFirst().orElse(null);
    }

    /** The film for what DragSim tells mods, see SackFeed. What goes into a sack at once has no other message. With a menu open, you put it there yourself. */
    static Film filmOf(SackFeed.Told line, boolean menu, UnaryOperator<String> name) {
        if (Market.number(line.data(), "count") <= 0) return null;
        return switch (line.type()) {
            case "drop" -> ofStar(Market.text(line.data(), "name"));
            case "sack" -> menu ? null : ofStar(name.apply(Market.text(line.data(), "item")));
            default -> null;
        };
    }

    /** What you found in "WOW! [MVP+] Steve found a Warden Heart from the Atoned Horror!", or nothing. */
    private static String found(String text, String player) {
        Matcher found = Pattern.compile("[a-z]+! *(?:\\[[^]]*] *)*" + Pattern.quote(player.toLowerCase(Locale.ROOT)) + " found (?:an? |the )?(.+?)(?: (?:from|mining|while|by|killing|fishing|digging|breaking|opening|rolling|in|at|on) .*)?!*").matcher(text);
        return found.matches() ? found.group(1) : "";
    }

    /** The colour of the pet's name in the message, white when it is not known. */
    static int colour(Component message, String item, String name) {
        StringBuilder text = new StringBuilder();
        List<Integer> colours = new ArrayList<>();
        message.visit((style, part) -> {
            int own = style.getColor() == null ? 0xFFFFFF : style.getColor().getValue();
            int now = own;
            for (int i = 0; i < part.length(); i++) {
                if (part.charAt(i) == '\u00a7' && i + 1 < part.length()) {
                    ChatFormatting code = ChatFormatting.getByCode(part.charAt(++i));
                    if (code == ChatFormatting.RESET) now = own;
                    else if (code != null && code.getColor() != null) now = code.getColor();
                    continue;
                }
                text.append(part.charAt(i));
                colours.add(now);
            }
            return Optional.empty();
        }, Style.EMPTY);
        Matcher found = Pattern.compile("(?i)" + Pattern.quote(item)).matcher(text);
        return found.find() ? colours.get(found.start() + item.indexOf(name.toLowerCase(Locale.ROOT))) : 0xFFFFFF;
    }

    static String label(String message, String fallback) {
        Matcher found = LABEL.matcher(Text.plain(message));
        return found.find() ? found.group().strip().toUpperCase(Locale.ROOT) : fallback;
    }

    /** Whether there is a film for this message. It starts now, or after the one that is on. */
    boolean drop(Component message, String player) {
        Film next = filmOf(message, player);
        return start(next, next == null ? "" : label(message.getString(), next.label));
    }

    void told(SackFeed.Told line, boolean menu, UnaryOperator<String> name) {
        Film next = filmOf(line, menu, name);
        start(next, next == null ? "" : next.label);
    }

    boolean playing() {
        return scene != null || !waiting.isEmpty();
    }

    /** Whether this message is about to start one. */
    static boolean starts(Component message, String player) {
        return Eclipse.CONFIG.on("drop_scenes", true) && filmOf(message, player) instanceof Film film && !wanted(film).isEmpty();
    }

    private boolean start(Film next, String label) {
        if (next == null || !Eclipse.CONFIG.on("drop_scenes", true) || wanted(next).isEmpty()) return false;
        // The server can tell you twice about the same drop.
        if (next == film || waiting.stream().anyMatch(one -> one.film == next)) return true;
        waiting.add(new Showing(next, label));
        return true;
    }

    /** What one film is saved as. New ones of a drop go to the end, or the saved ones would be others. */
    static String id(Film film, int take) {
        return film.title() + " " + (take + 1);
    }

    /** The films of a drop that are on none of these lists. */
    @SafeVarargs
    static List<Integer> without(Film film, List<String>... lists) {
        return IntStream.range(0, film.takes.size()).filter(take -> Stream.of(lists).noneMatch(list -> list.contains(id(film, take)))).boxed().toList();
    }

    private static List<Integer> wanted(Film film) {
        return without(film, Unwanted.OFF.phrases(), Unwanted.REMOVED.phrases());
    }

    void stop() {
        scene = null;
        film = null;
    }

    /** From the menu. */
    void play(Film film, int take) {
        picture = false;
        play(film, film.label, take);
    }

    private void play(Film film, String label, int take) {
        this.film = film;
        seen.put(film, take);
        scene = film.takes.get(take).get();
        this.label = label;
        start = System.nanoTime();
        heard = -1;
    }

    /** One of these, and another one than the last if there is one. */
    static int roll(List<Integer> takes, int last, RandomGenerator random) {
        List<Integer> others = takes.stream().filter(take -> take != last).toList();
        return others.isEmpty() ? takes.getFirst() : others.get(random.nextInt(others.size()));
    }

    private float time() {
        return (System.nanoTime() - start) / 1e9f;
    }

    void tick(Minecraft mc, ScreenshotPreview preview) {
        boolean down = mc.screen == null && Keys.down(mc, "drop_scenes.skip", "Backspace");
        boolean skip = down && !pressed;
        pressed = down;
        if (mc.level == null) waiting.clear();
        if (scene == null && !waiting.isEmpty()) {
            Showing next = waiting.remove();
            // Nobody wants a picture of every star.
            picture = Eclipse.CONFIG.get("drop_scenes.picture", "Off").equals("On") && !next.film.title().equals("Fallen Star");
            List<Integer> takes = wanted(next.film);
            // Switched off while it waited.
            if (!takes.isEmpty()) play(next.film, next.label, roll(takes, seen.getOrDefault(next.film, -1), ThreadLocalRandom.current()));
        }
        if (scene == null) return;
        float now = time();
        if (mc.level == null || now >= scene.length() || skip) {
            stop();
            return;
        }
        if (picture && mc.screen == null && now > scene.picture()) {
            picture = false;
            Screenshot.grab(mc.gameDirectory, mc.getMainRenderTarget(), message -> mc.execute(() -> preview.chat(mc, message)));
        }
        for (DropScene.Cue cue : scene.cues()) {
            if (cue.at() > heard && cue.at() <= now) mc.getSoundManager().play(SimpleSoundInstance.forUI(cue.sound(), cue.pitch(), cue.volume()));
        }
        heard = now;
    }

    void draw(GuiGraphicsExtractor g) {
        if (scene == null) return;
        stage.begin(g.guiWidth(), g.guiHeight());
        scene.draw(stage, label, Math.min(time(), scene.length()));
        stage.draw(g);
    }
}
