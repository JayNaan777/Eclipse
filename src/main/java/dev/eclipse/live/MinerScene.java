package dev.eclipse.live;

import com.mojang.blaze3d.vertex.PoseStack;
import java.util.List;
import org.joml.Quaternionf;

/** Where the Block Miner digs: an island in the End, further down a wormhole, and at its end a star. */
final class MinerScene {
    /** What the block of some layers looks like. A model stands in for the blocks that have none of their own. */
    record Tier(String name, String side, String top, int dust, boolean wormhole) {
        Tier(String name, String side, int dust, boolean wormhole) {
            this(name, side, side, dust, wormhole);
        }
    }

    static final List<Tier> TIERS = List.of(new Tier("End Stone", "block/end_stone", 0xFFDFE0A6, false), new Tier("End Stone Bricks", "block/end_stone_bricks", 0xFFDDE0A5, false), new Tier("Obsidian", "block/obsidian", 0xFF2A1E40, false),
        new Tier("Purpur", "block/purpur_block", 0xFFAA7EAA, false), new Tier("Purpur Pillar", "block/purpur_pillar", "block/purpur_pillar_top", 0xFFB48AB4, false), new Tier("Chorus Flower", "block/chorus_flower", 0xFF9A6A9A, false),
        new Tier("Shulker Shell", "block/shulker_box", 0xFF956295, false), new Tier("Rift Slime", "block/slime_block", 0xFF7AD06A, true), new Tier("Amethyst", "block/amethyst_block", 0xFFA078E0, true),
        new Tier("Crying Obsidian", "block/crying_obsidian", 0xFF8A2AF0, true), new Tier("Volcanic Rock", "block/magma", 0xFFE07020, true), new Tier("Budding Amethyst", "block/budding_amethyst", 0xFFB090F0, true),
        new Tier("Sculk", "block/sculk", 0xFF20A0A0, true), new Tier("Portal Frame", "block/end_portal_frame_side", "block/end_portal_frame_top", 0xFF50B090, true), new Tier("Void Core", "block/respawn_anchor_side4", "block/respawn_anchor_top", 0xFFB050FF, true),
        new Tier("Star Crust", "block/glowstone", 0xFFFFD080, true), new Tier("Star Vein", "block/raw_gold_block", 0xFFFFC040, true), new Tier("Gilded Rock", "block/gilded_blackstone", 0xFF8A6030, true), new Tier("Glowing Flesh", "block/shroomlight", 0xFFFFA040, true),
        new Tier("Old Alloy", "block/netherite_block", 0xFF504848, true), new Tier("Star Diamond", "block/diamond_block", 0xFF70F0E8, true), new Tier("Frozen Light", "block/sea_lantern", 0xFFC0E8E0, true), new Tier("Lost Gate", "block/reinforced_deepslate_side", "block/reinforced_deepslate_top", 0xFF707878, true),
        new Tier("Star Shell", "block/gold_block", 0xFFFFE060, true), new Tier("Bedrock", "block/bedrock", 0xFF606060, true));
    private static final int LAYERS_EACH = 5;
    /** From this layer on the hole is a star. */
    static final int STAR = 75;
    private static final String[] PICKAXES = {"wooden", "stone", "iron", "golden", "diamond", "netherite"};
    /** Every so many layers a crystal takes the place of the block. */
    static final int CORE_EVERY = 10;
    static final long BREAKS = 900;
    private static final float PITCH = 0.4f;
    private static final float FAR = 6.8f;

    /** The crew, in the order in which you can hire it. The first one is your own pickaxe. */
    private static final Figure.Look[] CREW = {null, Figure.Look.mob(Figure.Body.MITE, "entity/endermite/endermite", -1, 1.3f), Figure.Look.mob(Figure.Body.HUMAN, "entity/player/wide/sunny", -1, 0.62f).wears("iron", -1, "item/iron_pickaxe"),
        Figure.Look.mob(Figure.Body.ENDERMAN, "entity/enderman/enderman", -1, 0.55f), Figure.Look.mob(Figure.Body.GOLEM, "entity/iron_golem/iron_golem", 0xFFE8D8FF, 0.6f), Figure.Look.mob(Figure.Body.CART, "entity/minecart/minecart", -1, 0.8f),
        Figure.Look.mob(Figure.Body.SHULKER, "entity/shulker/shulker", -1, 0.7f), Figure.Look.mob(Figure.Body.DRAGON, "entity/enderdragon/dragon", 0xFFFFD890, 0.16f), Figure.Look.mob(Figure.Body.ENDERMAN, "entity/enderman/enderman", 0xFFD070FF, 0.7f).wears("leather", 0xFF7030C0, "item/diamond_shovel"),
        Figure.Look.mob(Figure.Body.WARDEN, "entity/warden/warden", -1, 0.6f), Figure.Look.mob(Figure.Body.MAGMA, "entity/slime/magmacube", -1, 1.6f), Figure.Look.mob(Figure.Body.CRYSTAL, "entity/end_crystal/end_crystal", -1, 0.5f),
        Figure.Look.mob(Figure.Body.CREEPER, "entity/creeper/creeper", -1, 0.6f), Figure.Look.mob(Figure.Body.SKELETON, "entity/skeleton/wither_skeleton", -1, 0.75f).wears("gold", -1, "item/netherite_pickaxe"), Figure.Look.mob(Figure.Body.SLIME, "entity/slime/slime", 0xFFE0A0FF, 2),
        Figure.Look.mob(Figure.Body.GOLEM, "entity/iron_golem/iron_golem", 0xFF9050E0, 0.7f), Figure.Look.mob(Figure.Body.WITHER, "entity/wither/wither", -1, 0.55f), Figure.Look.mob(Figure.Body.ENDERMAN, "entity/enderman/enderman", 0xFFFFD040, 0.9f).wears("gold", -1, "item/netherite_shovel"),
        Figure.Look.mob(Figure.Body.WARDEN, "entity/warden/warden", 0xFFFFB060, 0.95f), Figure.Look.mob(Figure.Body.DRAGON, "entity/enderdragon/dragon", 0xFFFF70D0, 0.2f)};
    /** Where on the island each of them works, in turns around the block. */
    private static final float[] PLACES = {0, 0.1f, 0.87f, 0.2f, 0.77f, 0.3f, 0.68f, 0, 0.39f, 0.6f, 0.46f, 0.53f, 0.15f, 0.25f, 0.82f, 0.73f, 0.35f, 0.64f, 0.5f, 0};

    // What happens in the picture right now.
    int depth;
    /** From 0 for whole to 1. */
    float cracks;
    /** Since the last hit and the last layer, in milliseconds. */
    long sinceHit = 10_000;
    long sinceBreak = 10_000;
    int broken;
    boolean crit;
    boolean rush;
    int[] crew = {};
    boolean vein;
    float veinTurn;
    /** Where the block is weak, or null. */
    float[] weak;
    /** Where the thief is, as for {@link #thief}, or -1. */
    float thief = -1;
    boolean frenzy;
    long sinceBlast = 10_000;
    /** Which one stands where the block would be, or -1, and how far it has raised its arms. */
    int guardian = -1;
    long sinceStruck = 10_000;
    float raises;
    int pet = -1;
    final Figure figure = new Figure();
    private static final Figure.Look[] GUARDIANS = {Figure.Look.mob(Figure.Body.GOLEM, "entity/iron_golem/iron_golem", 0xFF7048B0, 0.72f), Figure.Look.mob(Figure.Body.WARDEN, "entity/warden/warden", 0xFFE0A0FF, 0.62f),
        Figure.Look.mob(Figure.Body.WITHER, "entity/wither/wither", 0xFFFFC060, 0.7f), Figure.Look.mob(Figure.Body.SKELETON, "entity/skeleton/wither_skeleton", -1, 0.95f).wears("gold", -1, "item/netherite_axe")};
    /** In the order of the pets in the game. */
    private static final Figure.Look[] PETS = {Figure.Look.mob(Figure.Body.SLIME, "entity/slime/slime", -1, 0.7f), Figure.Look.mob(Figure.Body.MAGMA, "entity/slime/magmacube", -1, 0.7f), Figure.Look.mob(Figure.Body.GOLEM, "entity/iron_golem/iron_golem", -1, 0.2f),
        Figure.Look.mob(Figure.Body.CREEPER, "entity/creeper/creeper", -1, 0.28f), Figure.Look.mob(Figure.Body.SHULKER, "entity/shulker/shulker", -1, 0.38f), Figure.Look.mob(Figure.Body.SKELETON, "entity/skeleton/skeleton", -1, 0.28f),
        Figure.Look.mob(Figure.Body.WITHER, "entity/wither/wither", -1, 0.22f), Figure.Look.mob(Figure.Body.DRAGON, "entity/enderdragon/dragon", 0xFFE0A0FF, 0.08f)};

    static Tier tier(int depth) {
        return TIERS.get(Math.min(TIERS.size() - 1, depth / LAYERS_EACH));
    }

    static boolean isCore(int depth) {
        return tier(depth).wormhole && depth % CORE_EVERY == CORE_EVERY - 1;
    }

    static float[] vein(float turn) {
        return new float[] {(float) Math.cos(turn) * 1.35f, 1.5f + 0.5f * (float) Math.sin(turn * 3), (float) Math.sin(turn) * 0.5f + 1};
    }

    /** Before the block, from its left to its right for 0 to 1. */
    static float[] thief(float way) {
        float turn = 0.62f + (way - 0.5f) * 2;
        return new float[] {(float) Math.sin(-turn) * 1.75f, 0, (float) Math.cos(turn) * 1.75f};
    }

    private static final Figure.Look THIEF = Figure.Look.mob(Figure.Body.ZOMBIE, "entity/zombie/zombie", 0xFF90FF70, 0.5f).wears("leather", 0xFF303038, "item/bundle");

    void build(Diorama d, float time) {
        Tier tier = tier(depth);
        boolean hole = tier.wormhole;
        boolean star = depth >= STAR;
        float pulse = 0.5f + 0.5f * (float) Math.sin(time * 1.7f);
        if (star) d.begin(0xFF2A0E04, 0xFF8A4A10, 0.5f, 0.42f, 0.66f);
        else if (hole) d.begin(0xFF12041E, 0xFF3A0E5A, 0.5f, 0.42f, 0.66f);
        else d.begin(0xFF0E0A18, 0xFF33264A, 0.62f, 0.58f, 0.66f);
        float yaw = 0.62f + 0.12f * (float) Math.sin(time * 0.35f);
        float shake = sinceHit < 120 && crit ? 0.05f * (float) Math.sin(sinceHit) : 0;
        d.orbit(shake, 0.75f, 0, yaw, PITCH, FAR, 1.4f);
        d.fog(9, 24, star ? 0x50280A : hole ? 0x2A0A48 : 0x1C1430);
        d.light(1.6f, 2.6f, 2.2f, 7, hole && !star ? 0xD890FF : 0xFFE8C0, 0.85f);
        d.light(-2.5f, 1.2f, -1.5f, 5, star ? 0xFF9020 : hole ? 0xFF50D0 : 0x9060FF, 0.5f + 0.4f * pulse);
        if (rush) d.light(0, 2, 1.5f, 6, 0xFFC040, 0.8f + 0.3f * pulse);
        if (frenzy) d.light(0, 1.5f, 1.8f, 6, 0xFF4020, 1 + 0.4f * (float) Math.sin(time * 14));
        if (hole) tunnel(d, star, time);
        else sky(d, time);
        island(d, hole, star, time);
        block(d, tier, time);
        if (pet >= 0) {
            Figure.Look look = PETS[pet];
            boolean flies = look.body() == Figure.Body.DRAGON || look.body() == Figure.Body.WITHER;
            // To the left of the block, and glad about every hit.
            figure.lost = java.util.Set.of();
            figure.x = -1.55f;
            figure.z = 1.05f;
            figure.y = flies ? 0.9f + 0.12f * (float) Math.sin(time * 2) : (sinceHit < 400 ? 0.22f : 0.06f) * Math.abs((float) Math.sin(time * 5));
            figure.yaw = 0.62f + 0.3f * (float) Math.sin(time * 0.8f);
            figure.glow = 0.35f;
            figure.draw(d, look, time);
            figure.glow = figure.yaw = 0;
            d.shade(-1.55f, 0.012f, 1.05f, 0.22f, 0.5f);
        }
        for (int i = 1; i < CREW.length && i < crew.length; i++) if (crew[i] > 0) helper(d, i, time);
        if (thief >= 0) {
            float[] at = thief(thief);
            figure.lost = java.util.Set.of();
            figure.x = at[0];
            figure.y = 0.18f * Math.abs((float) Math.sin(time * 9));
            figure.z = at[2];
            figure.yaw = time * 5;
            figure.glow = 0.4f;
            figure.draw(d, THIEF, time);
            figure.glow = figure.yaw = 0;
            d.shade(at[0], 0.012f, at[2], 0.35f, 0.5f);
            d.dot(at[0], 0.5f, at[2], 0.7f, 0x70FF4040, true);
        }
        if (weak != null) {
            d.dot(weak[0], weak[1], weak[2], 0.2f + 0.05f * (float) Math.sin(time * 6), 0xE0E080FF, true);
            for (int i = 0; i < 6; i++) d.dot(weak[0] + 0.16f * (float) Math.cos(time * 3 + i * 1.05f), weak[1] + 0.16f * (float) Math.sin(time * 3 + i * 1.05f), weak[2], 0.022f, 0xFFFFFFFF, false);
        }
        if (sinceBlast < 1100) blast(d, sinceBlast / 1100f);
        if (vein) {
            float[] at = vein(veinTurn);
            PoseStack pose = new PoseStack();
            pose.translate(at[0], at[1], at[2]);
            pose.mulPose(new Quaternionf().rotateY(time * 2).rotateX(0.5f));
            pose.scale(0.36f, 0.36f, 0.36f);
            d.look(null, -1, 0.6f, false).box(pose.last(), -0.5f, -0.5f, -0.5f, 0.5f, 0.5f, 0.5f, Diorama.skin("block/raw_gold_block"), Diorama.skin("block/raw_gold_block"));
            d.dot(at[0], at[1], at[2], 0.55f + 0.1f * pulse, 0x90FFD040, true);
        }
        d.hand("item/" + PICKAXES[crew.length == 0 ? 0 : Math.min(PICKAXES.length - 1, crew[0] / 5)] + "_pickaxe", sinceHit < 220 ? (float) Math.sin(Math.PI * sinceHit / 220) : 0, 0, false);
    }

    private static void blast(Diorama d, float share) {
        for (int i = 0; i < 70; i++) {
            float turn = i * 2.4f;
            float out = 3.2f * (float) Math.sqrt(share) * (0.3f + 0.7f * Stage.hash(i, 1, 7));
            d.dot((float) Math.cos(turn) * out, 0.6f + 2.4f * share * Stage.hash(i, 2, 7), (float) Math.sin(turn) * out, 0.5f * (1.1f - share), Stage.alpha(Stage.blend(0xFFFFF0A0, i % 3 == 0 ? 0xFF404040 : 0xFFFF6010, share * 2), 1 - share), true);
        }
        if (share < 0.25f) d.dot(0, 0.8f, 1, 5 * (1 - share * 4), 0xFFFFFFFF, true);
    }

    private static void sky(Diorama d, float time) {
        for (int i = 0; i < 90; i++) {
            float turn = Stage.hash(i, 1, 2) * 6.3f;
            float up = Stage.hash(i, 3, 4) * 16 - 7;
            float shine = 0.4f + 0.6f * Stage.hash(i, 5, (int) (time * 2 + i));
            d.dot((float) Math.sin(turn) * 20, up, (float) Math.cos(turn) * 20, 0.05f + 0.05f * Stage.hash(i, 7, 8), Stage.bright(0xFFB9A2E0, shine), false);
        }
        // Other islands far away.
        for (int i = 0; i < 6; i++) {
            float turn = 2.4f + i * 0.62f;
            float far = 11 + 3 * Stage.hash(i, 9, 9);
            float up = -1.5f + 4 * Stage.hash(i, 2, 9) + 0.15f * (float) Math.sin(time * 0.5f + i);
            PoseStack pose = new PoseStack();
            pose.translate((float) Math.sin(turn) * far, up, (float) Math.cos(turn) * far);
            pose.mulPose(new Quaternionf().rotateY(i));
            var stone = Diorama.skin("block/end_stone");
            d.look(null, -1, 0.1f, false).box(pose.last(), -1.4f, -0.4f, -1, 1.4f, 0, 1, stone, stone);
            d.box(pose.last(), -0.8f, -1, -0.6f, 0.8f, -0.4f, 0.6f, stone, stone);
            var side = Diorama.skin(i % 2 == 0 ? "block/purpur_pillar" : "block/obsidian");
            d.box(pose.last(), -0.3f, 0, -0.3f, 0.3f, 1.2f + i % 3, 0.3f, side, side);
        }
    }

    /** Light that turns into the hole behind the island. */
    private static void tunnel(Diorama d, boolean star, float time) {
        float back = -6.2f;
        for (int i = 0; i < 260; i++) {
            float way = (Stage.hash(i, 1, 1) + time * (0.05f + 0.04f * Stage.hash(i, 2, 2))) % 1;
            float wide = 9 * (1 - way) * (1 - way) + 0.3f;
            float turn = i * 2.4f + time * 0.5f + way * 5;
            int colour = Stage.blend(star ? i % 3 == 0 ? 0xFFFFE080 : i % 3 == 1 ? 0xFFFF8020 : 0xFFFF4030 : i % 3 == 0 ? 0xFFFF60E0 : i % 3 == 1 ? 0xFF7A40FF : 0xFF40D0FF, 0xFFFFFFFF, way * 0.4f);
            float dx = (float) Math.cos(turn) * wide;
            float dy = 1 + (float) Math.sin(turn) * wide * 0.7f;
            // The way behind the island, seen from the camera.
            float z = back - 3 * way;
            float x = -0.71f * z;
            d.dot(x + dx * 0.81f, dy, z + dx * 0.58f, 0.1f + 0.35f * (1 - way), Stage.alpha(colour, 0.75f * Math.min(1, 4 * way)), true);
        }
        d.dot(6.5f, 1, back - 3, star ? 4.5f : 2.6f, star ? 0xE0FFE0A0 : 0xC0F0B0FF, true);
    }

    private static boolean ground(int x, int z) {
        return Math.hypot(x, z) < 3.5 + 1.1 * Stage.hash(x, z, 5);
    }

    private static void island(Diorama d, boolean hole, boolean star, float time) {
        PoseStack.Pose here = new PoseStack().last();
        for (int x = -5; x <= 5; x++) for (int z = -5; z <= 5; z++) {
            if (!ground(x, z)) continue;
            float kind = Stage.hash(x, z, hole ? 8 : 7);
            String name = star ? kind < 0.15 ? "block/glowstone" : kind < 0.3 ? "block/magma" : kind < 0.55 ? "block/gilded_blackstone" : "block/blackstone" : hole ? kind < 0.2 ? "block/crying_obsidian" : kind < 0.35 ? "block/obsidian" : kind < 0.45 ? "block/amethyst_block" : "block/end_stone" : kind < 0.08 ? "block/obsidian" : kind < 0.25 ? "block/end_stone_bricks" : "block/end_stone";
            var skin = Diorama.skin(name);
            float deep = 0.6f + 2.2f * Stage.hash(x, z, 3) * (1 - (float) Math.hypot(x, z) / 5);
            d.look(null, -1, name.contains("crying") || name.contains("glow") || name.contains("magma") ? 0.35f : 0, false).box(here, x - 0.5f, -deep, z - 0.5f, x + 0.5f, 0, z + 0.5f, skin, skin);
        }
        // At the back, where nobody works.
        float[][] spots = {{-1.6f, -3.2f}, {3.6f, -1}, {-3.4f, -0.8f}, {0.9f, -3.7f}};
        for (int i = 0; i < spots.length; i++) {
            float x = spots[i][0];
            float z = spots[i][1];
            if (hole) {
                var skin = Diorama.skin(star ? i % 2 == 0 ? "block/glowstone" : "block/raw_gold_block" : i % 2 == 0 ? "block/crying_obsidian" : "block/amethyst_block");
                float tall = 0.9f + 0.9f * Stage.hash(i, 4, 4);
                PoseStack pose = new PoseStack();
                pose.translate(x, 0, z);
                pose.mulPose(new Quaternionf().rotateY(i).rotateZ(0.25f - 0.15f * i));
                d.look(null, -1, 0.35f, false).box(pose.last(), -0.22f, -0.2f, -0.22f, 0.22f, tall, 0.22f, skin, skin);
                d.dot(x, tall * 0.7f, z, 0.9f, star ? 0x50FFC040 : 0x50C060FF, true);
            } else if (i % 2 == 0) {
                var plant = Diorama.skin("block/chorus_plant");
                var flower = Diorama.skin("block/chorus_flower");
                float tall = 1 + 0.5f * i;
                d.look(null, -1, 0.1f, false).box(here, x - 0.16f, 0, z - 0.16f, x + 0.16f, tall, z + 0.16f, plant, plant);
                d.box(here, x - 0.3f, tall, z - 0.3f, x + 0.3f, tall + 0.5f, z + 0.3f, flower, flower);
                d.box(here, x + 0.16f, tall * 0.5f, z - 0.12f, x + 0.6f, tall * 0.5f + 0.24f, z + 0.12f, plant, plant);
            } else {
                var rod = Diorama.skin("block/end_rod");
                float shines = 0.75f + 0.1f * (float) Math.sin(time * 3 + i);
                d.look(null, 0xFFFFF4E0, shines, false).box(here, x - 0.07f, 0, z - 0.07f, x + 0.07f, 1, z + 0.07f, Diorama.plain(-1), rod);
                d.dot(x, 0.9f, z, 0.6f, 0x70F0D0FF, true);
            }
        }
        d.shade(0, 0.01f, 0, 1, 0.65f);
    }

    private void block(Diorama d, Tier tier, float time) {
        float grown = sinceBreak < BREAKS ? Stage.smooth(sinceBreak / (float) BREAKS, 0.15f, 0.7f) : 1;
        float squash = sinceHit < 160 ? 0.1f * (1 - sinceHit / 160f) * (crit ? 2 : 1) : 0;
        if (guardian >= 0) {
            Figure.Look look = GUARDIANS[guardian % GUARDIANS.length];
            figure.x = figure.z = 0;
            figure.y = look.body() == Figure.Body.WITHER ? 0.25f + 0.1f * (float) Math.sin(time * 1.5f) : 0;
            figure.yaw = 0.62f;
            figure.lost = java.util.Set.of();
            figure.hurt = sinceStruck < 250 ? 0.5f * (1 - sinceStruck / 250f) : 0;
            figure.attack = raises * 0.6f;
            figure.glow = 0.25f;
            figure.draw(d, look, time);
            figure.hurt = figure.attack = figure.glow = figure.yaw = 0;
            d.dot(0, 1.1f, -0.4f, 1.9f, Stage.alpha(0xFFFF3020, 0.25f + 0.35f * raises), true);
        } else if (isCore(depth)) {
            figure.x = figure.z = 0;
            figure.y = 0.25f;
            figure.lost = java.util.Set.of();
            figure.hurt = squash * 4;
            figure.draw(d, Figure.Look.mob(Figure.Body.CRYSTAL, "entity/end_crystal/end_crystal", -1, 1.8f * grown + 0.01f), time);
            figure.hurt = 0;
            d.dot(0, 0.8f, 0, 1.3f, 0x80FF90FF, true);
        } else {
            PoseStack pose = new PoseStack();
            pose.translate(0, 0.02f + 0.03f * (float) Math.sin(time * 2), 0);
            pose.mulPose(new Quaternionf().rotateY(0.15f * (float) Math.sin(time * 0.6f)));
            pose.scale((1 + squash) * 1.2f * grown, (1 - squash) * 1.2f * grown, (1 + squash) * 1.2f * grown);
            boolean slime = tier.side.contains("slime");
            float glow = tier.wormhole ? 0.4f : 0.12f;
            // The slime block has a second one inside, and the other is clear.
            if (slime) d.look(null, 0xFFB070FF, 0.5f, false).box(pose.last(), -0.3f, 0.2f, -0.3f, 0.3f, 0.8f, 0.3f, Diorama.plain(0xFF60C050), Diorama.plain(0xFF60C050));
            d.look(null, slime ? 0xFFC890FF : -1, glow, slime).box(pose.last(), -0.5f, 0, -0.5f, 0.5f, 1, 0.5f, Diorama.skin(tier.side), Diorama.skin(tier.top));
            if (cracks > 0.04f) {
                var crack = Diorama.skin("block/destroy_stage_" + Math.min(9, (int) (cracks * 10)));
                pose.translate(0, -0.002f, 0);
                pose.scale(1.005f, 1.004f, 1.005f);
                d.look(null, 0xC0FFFFFF, 0, true).box(pose.last(), -0.5f, 0, -0.5f, 0.5f, 1, 0.5f, crack, crack);
            }
        }
        if (sinceBreak < BREAKS) pieces(d, tier(broken), sinceBreak / (float) BREAKS);
        if (sinceHit < 350) for (int i = 0; i < (crit ? 22 : 9); i++) {
            float way = sinceHit / 350f;
            float turn = Stage.hash(i, broken + 1, 6) * 6.3f;
            float out = 0.75f + way * (0.6f + Stage.hash(i, 2, 6));
            d.dot((float) Math.cos(turn) * out, 0.7f + (1.4f * way - 2.2f * way * way) * (0.4f + Stage.hash(i, 3, 6)) * 1.4f, (float) Math.sin(turn) * out, 0.045f, crit ? 0xFFFFD040 : tier.dust, false);
        }
    }

    /** What is left of the block of the last layer. */
    private static void pieces(Diorama d, Tier tier, float share) {
        for (int i = 0; i < 27; i++) {
            float px = i % 3 - 1;
            float py = i / 3 % 3;
            float pz = i / 9 - 1;
            float out = 1 + 3.2f * share * (0.6f + Stage.hash(i, 1, 9));
            PoseStack pose = new PoseStack();
            pose.translate(px * 0.4f * out, 0.2f + py * 0.4f + (2.6f * share - 5 * share * share) * (0.5f + Stage.hash(i, 2, 9)), pz * 0.4f * out);
            pose.mulPose(new Quaternionf().rotateXYZ(share * 6 * Stage.hash(i, 3, 9), share * 5, share * 6 * Stage.hash(i, 4, 9)));
            float half = 0.2f * (1 - share * share);
            d.look(null, -1, 0.25f, false).box(pose.last(), -half, -half, -half, half, half, half, Diorama.skin(tier.side), Diorama.skin(tier.top));
        }
        d.dot(0, 0.6f, 0, 0.6f + 2.4f * share, Stage.alpha(0xFFFFFFFF, 0.8f * (1 - share)), true);
    }

    private void helper(Diorama d, int i, float time) {
        Figure.Look look = CREW[i];
        float turn = PLACES[i] * (float) Math.TAU + 0.62f;
        float far = i > 11 ? 3.5f : i == 9 || i == 10 ? 3.3f : 2.4f;
        figure.lost = java.util.Set.of();
        figure.x = (float) Math.sin(turn) * -far;
        figure.z = (float) Math.cos(turn) * far;
        figure.y = 0;
        figure.yaw = turn;
        figure.walks = 0;
        // More of them work faster.
        float speed = (rush ? 2.2f : 1) * (0.5f + Math.min(1.5f, crew[i] / 40f));
        figure.attack = Math.min(1, (time * speed + i * 0.37f) % 1.6f / 0.8f) % 1;
        if (look.body() == Figure.Body.DRAGON) {
            // The second one on the other side.
            float fly = time * 0.7f + (i > 11 ? (float) Math.PI : 0);
            figure.x = 1.6f + (float) Math.sin(fly) * 3.4f;
            figure.z = (float) Math.cos(fly) * 3.4f - 2.2f;
            figure.y = 1.9f + 0.25f * (float) Math.sin(time);
            figure.yaw = (float) Math.PI / 2 - fly;
            figure.attack = 0;
        } else if (look.body() == Figure.Body.CRYSTAL) {
            figure.y = 0.9f + 0.1f * (float) Math.sin(time);
        } else if (look.body() == Figure.Body.WITHER) {
            figure.y = 1.5f + 0.15f * (float) Math.sin(time * 1.3f);
        }
        if (figure.y == 0) d.shade(figure.x, 0.012f, figure.z, 0.45f, 0.5f);
        figure.glow = 0.15f;
        figure.draw(d, look, time + i);
        if (look.body() == Figure.Body.CART) {
            PoseStack pose = new PoseStack();
            pose.translate(figure.x, 0.12f, figure.z);
            pose.mulPose(new Quaternionf().rotateY(-turn));
            pose.scale(0.55f, 0.55f, 0.55f);
            d.look(null, -1, 0.15f, false).box(pose.last(), -0.5f, 0, -0.5f, 0.5f, 1, 0.5f, Diorama.skin("block/tnt_side"), Diorama.skin("block/tnt_top"));
        }
        figure.glow = 0;
        figure.attack = 0;
        figure.yaw = 0;
    }
}
