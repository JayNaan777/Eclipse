package dev.eclipse.live;

import dev.eclipse.Eclipse;
import java.util.List;
import java.util.Map;
import java.util.WeakHashMap;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.gizmos.GizmoStyle;
import net.minecraft.gizmos.Gizmos;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

/** Shows the block an etherwarp would take you to, green when there is room and red when not. */
final class Etherwarp {
    // shortcut: matches the usual SkyBlock description, adjust if DragSim words it differently
    private static final Pattern ABILITY = Pattern.compile("(?i)ether ?(?:warp|transmission)");
    private static final Pattern RANGE = Pattern.compile("(?i)up to (\\d{1,3}) blocks");
    private static final int USUAL = 57;

    /** The server replaces a stack when it changes, so what was read stays right. */
    private final Map<ItemStack, Integer> ranges = new WeakHashMap<>();

    void draw(Minecraft mc) {
        if (mc.player == null || !mc.player.isShiftKeyDown() || !Eclipse.CONFIG.on("etherwarp", true)) return;
        BlockPos block = aimed(mc, mc.player.getEyePosition());
        if (block == null) return;
        int colour = hasRoom(mc, block) ? 0x55FF55 : 0xFF5555;
        try (var drawing = mc.levelRenderer.collectPerFrameGizmos()) {
            Gizmos.cuboid(block, 0.002f, GizmoStyle.strokeAndFill(0xFF000000 | colour, 2, 0x40000000 | colour));
        }
    }

    /** The block in the way of your look from there, or null when there is none or you hold something else. */
    BlockPos aimed(Minecraft mc, Vec3 eye) {
        int range = ranges.computeIfAbsent(mc.player.getMainHandItem(), stack -> range(Lore.of(stack)));
        if (range == 0) return null;
        var hit = mc.level.clip(new ClipContext(eye, eye.add(mc.player.getLookAngle().scale(range)), ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, mc.player));
        return hit.getType() == HitResult.Type.MISS ? null : hit.getBlockPos();
    }

    static boolean hasRoom(Minecraft mc, BlockPos block) {
        return free(mc, block.above()) && free(mc, block.above(2));
    }

    private static boolean free(Minecraft mc, BlockPos pos) {
        return mc.level.getBlockState(pos).getCollisionShape(mc.level, pos).isEmpty();
    }

    /** 0 when the item cannot etherwarp. */
    static int range(List<String> lore) {
        for (int i = 0; i < lore.size(); i++) {
            if (!ABILITY.matcher(lore.get(i)).find()) continue;
            // The number can be a line or two further down.
            Matcher range = RANGE.matcher(String.join(" ", lore.subList(i, Math.min(lore.size(), i + 5))));
            return range.find() ? Integer.parseInt(range.group(1)) : USUAL;
        }
        return 0;
    }
}
