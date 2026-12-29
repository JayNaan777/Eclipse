package dev.eclipse.live;

import com.google.gson.Gson;
import dev.eclipse.Eclipse;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gizmos.GizmoStyle;
import net.minecraft.gizmos.Gizmos;
import net.minecraft.resources.Identifier;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;

/** Learns which blocks break together with the one you mine, and outlines them on the next one. */
final class MiningSpread {
    private static final int REACH = 3;
    private static final String FORGET = "mining_spread.forget";
    private static final String KEEP = "Keep";
    private static final Gson GSON = new Gson();
    /** Your game takes the block away first. The server answers with bedrock a ping later, and the others go with that. */
    private static final int SETTLED = 3;
    /** Where it leaves no bedrock, long enough for a bad ping. */
    private static final int WAIT = 10;

    /** How often a neighbour was there, and how often it went too. */
    static final class Seen {
        int there;
        int went;

        void add(boolean gone) {
            // Half of what is old, so new gear shows after a few blocks.
            if (there >= 8) {
                there /= 2;
                went /= 2;
            }
            there++;
            if (gone) went++;
        }

        boolean usual() {
            return there >= 3 && went * 2 >= there;
        }
    }

    /** For the side you mine from, by how far away the neighbour is. */
    private final Map<Direction, Map<Long, Seen>> learned = new EnumMap<>(Direction.class);
    /** Kinds of blocks that were seen breaking. Others around them do not count. */
    private final Set<Block> minable = new HashSet<>();
    private final Path file = FabricLoader.getInstance().getConfigDir().resolve("eclipse-spread.json");
    private boolean changed;
    private final Map<BlockPos, Block> before = new HashMap<>();
    private BlockPos mined;
    private Direction side;
    private int broken;
    private int settled;

    void tick(Minecraft mc) {
        if (mc.level == null || mc.player == null || !Eclipse.CONFIG.on("mining_spread", true)) {
            mined = null;
            return;
        }
        if (Eclipse.CONFIG.get(FORGET, KEEP).equals("Forget")) {
            learned.clear();
            minable.clear();
            changed = true;
            Eclipse.CONFIG.set(FORGET, KEEP);
            Settings.save();
            PriceCheck.say(mc, "Mining spread starts over.");
        }
        if (changed && !mc.options.keyAttack.isDown()) save();
        if (Eclipse.CONFIG.get("mining_spread.learn", "On").equals("Off")) mined = null;
        if (mined != null && gone(mc.level.getBlockState(mined))) {
            broken++;
            if (mc.level.getBlockState(mined).is(Blocks.BEDROCK)) settled++;
            if (settled > SETTLED || broken > WAIT) {
                learn(mc);
                mined = null;
            }
        }
        BlockHitResult aimed = Eclipse.CONFIG.get("mining_spread.learn", "On").equals("Off") ? null : aimed(mc);
        // While the last one is still settling, its neighbours must stay as they were noted.
        if (broken > 0 && mined != null || aimed == null || !mc.options.keyAttack.isDown() || aimed.getBlockPos().equals(mined) && aimed.getDirection() == side) return;
        mined = aimed.getBlockPos().immutable();
        side = aimed.getDirection();
        broken = 0;
        settled = 0;
        before.clear();
        for (BlockPos near : BlockPos.withinManhattan(mined, REACH, REACH, REACH)) {
            BlockState state = mc.level.getBlockState(near);
            if (!gone(state)) before.put(near.immutable(), state.getBlock());
        }
    }

    /** What is saved: names of blocks, because their numbers change with the game. */
    record Saved(Map<Direction, Map<Long, Seen>> learned, Set<String> minable) {}

    MiningSpread() {
        try {
            Saved saved = Files.exists(file) ? GSON.fromJson(Files.readString(file), Saved.class) : null;
            if (saved == null || saved.learned == null || saved.minable == null) return;
            learned.putAll(saved.learned);
            for (String name : saved.minable) minable.add(BuiltInRegistries.BLOCK.getValue(Identifier.parse(name)));
        } catch (IOException | RuntimeException e) {
            Eclipse.LOG.error("Could not read the mining spread, it is learned again as you mine", e);
        }
    }

    private void save() {
        changed = false;
        Disk.write(file, GSON.toJson(new Saved(learned, minable.stream().map(block -> BuiltInRegistries.BLOCK.getKey(block).toString()).collect(Collectors.toSet()))));
    }

    private void learn(Minecraft mc) {
        changed = true;
        before.forEach((at, block) -> {
            if (gone(mc.level.getBlockState(at))) minable.add(block);
        });
        var neighbours = learned.computeIfAbsent(side, any -> new HashMap<>());
        before.forEach((at, block) -> {
            if (!at.equals(mined) && minable.contains(block)) neighbours.computeIfAbsent(at.subtract(mined).asLong(), any -> new Seen()).add(gone(mc.level.getBlockState(at)));
        });
    }

    /** DragSim puts bedrock where a block was mined. */
    private static boolean gone(BlockState state) {
        return state.isAir() || state.is(Blocks.BEDROCK);
    }

    /** What you point at with a mining tool, or null. */
    private static BlockHitResult aimed(Minecraft mc) {
        if (!(mc.hitResult instanceof BlockHitResult hit) || hit.getType() != HitResult.Type.BLOCK || gone(mc.level.getBlockState(hit.getBlockPos()))) return null;
        return isTool(mc.player.getMainHandItem()) ? hit : null;
    }

    private static ItemStack asked;
    private static boolean tool;

    static boolean isTool(ItemStack held) {
        // Asked for every frame, and the server replaces a stack when it changes.
        if (held != asked) {
            asked = held;
            String name = Text.clean(held.getHoverName().getString());
            var lore = held.get(DataComponents.LORE);
            tool = held.is(ItemTags.PICKAXES) || name.contains("drill") || name.contains("pickaxe") || name.contains("gauntlet") || lore != null && !Drill.fuel(held, lore).isEmpty();
        }
        return tool;
    }

    /** What would break together with the block you point at. */
    private List<BlockPos> spread(Minecraft mc) {
        BlockHitResult aimed = mc.player == null || mc.screen != null || !Eclipse.CONFIG.on("mining_spread", true) ? null : aimed(mc);
        if (aimed == null) return List.of();
        return learned.getOrDefault(aimed.getDirection(), Map.of()).entrySet().stream().filter(entry -> entry.getValue().usual()).map(entry -> aimed.getBlockPos().offset(BlockPos.of(entry.getKey())))
            .filter(at -> minable.contains(mc.level.getBlockState(at).getBlock())).toList();
    }

    void draw(Minecraft mc) {
        var spread = learned.isEmpty() || Eclipse.CONFIG.get("mining_spread.show", "On").equals("Off") ? List.<BlockPos>of() : spread(mc);
        if (spread.isEmpty()) return;
        int colour = 0xFF000000 | Shade.named(Eclipse.CONFIG.get("mining_spread.colour", "Green")).from;
        try (var drawing = mc.levelRenderer.collectPerFrameGizmos()) {
            for (BlockPos at : spread) Gizmos.cuboid(at, 0.01f, GizmoStyle.strokeAndFill(colour, 3, 0x40000000 | colour & 0xFFFFFF));
        }
    }
}
