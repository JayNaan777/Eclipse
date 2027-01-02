package dev.eclipse.live;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.function.Predicate;
import java.util.stream.Stream;
import net.fabricmc.fabric.api.client.rendering.v1.hud.VanillaHudElements;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.network.chat.Component;
import net.minecraft.world.scores.DisplaySlot;
import net.minecraft.world.scores.PlayerScoreEntry;
import net.minecraft.world.scores.PlayerTeam;

/** The server's sidebar as a tile, which can be moved, sized and freed of some of its lines. The one of the game is away meanwhile. */
final class Sidebar {
    /** As many as the game shows. */
    private static final int MOST = 15;
    private static final int LINE = 10;
    private static final long FRESH = 1_000_000_000L;
    private static final Comparator<PlayerScoreEntry> ORDER = Comparator.comparingInt(PlayerScoreEntry::value).reversed().thenComparing(PlayerScoreEntry::owner, String.CASE_INSENSITIVE_ORDER);

    private static Component title = Component.empty();
    private static List<Component> lines = List.of();
    private static boolean installed;
    private static long ticked;

    private Sidebar() {}

    /** Empty when the server shows none. */
    static String update(Minecraft mc) {
        // After a crash of a live update nobody ticks the tile any more.
        if (!installed) HudCover.over(VanillaHudElements.SCOREBOARD, () -> Widget.SIDEBAR.shown() && !Widget.SIDEBAR.empty() && System.nanoTime() - ticked <= FRESH);
        installed = true;
        ticked = System.nanoTime();
        var board = mc.level == null ? null : mc.level.getScoreboard();
        var team = board == null || mc.player == null ? null : board.getPlayersTeam(mc.player.getScoreboardName());
        var colour = team == null ? null : DisplaySlot.teamColorToSlot(team.getColor());
        var objective = board == null ? null : colour != null && board.getDisplayObjective(colour) != null ? board.getDisplayObjective(colour) : board.getDisplayObjective(DisplaySlot.SIDEBAR);
        if (objective == null) return "";
        title = objective.getDisplayName();
        lines = tidy(board.listPlayerScores(objective).stream().filter(entry -> !entry.isHidden()).sorted(ORDER).limit(MOST)
            .map(entry -> entry.display() != null ? entry.display() : PlayerTeam.formatNameForTeam(board.getPlayersTeam(entry.owner()), entry.ownerName())).toList(), Widget.SIDEBAR_HIDDEN::in);
        return "shown";
    }

    /** The real one when there is one, because this is also for the tile while it is off. */
    static String example(Minecraft mc) {
        if (!update(mc).isEmpty()) return "shown";
        title = Component.literal("SKYBLOCK").withStyle(ChatFormatting.BOLD, ChatFormatting.GOLD);
        lines = Stream.of("Late Spring 12th", "", "Dragon's Nest", "Purse: 12,500,000", "", "Voidgloom Seraph IV", "5,200/11,000 XP").map(line -> (Component) Component.literal(line)).toList();
        return "shown";
    }

    /** Without the hidden lines, and without the gaps they leave. */
    static List<Component> tidy(List<Component> all, Predicate<String> hidden) {
        List<Component> kept = new ArrayList<>();
        for (Component line : all) {
            String text = Text.uncoloured(line.getString());
            if (!hidden.test(text) && !(text.isBlank() && (kept.isEmpty() || kept.getLast().getString().isBlank()))) kept.add(text.isBlank() ? Component.empty() : line);
        }
        while (!kept.isEmpty() && kept.getLast().getString().isBlank()) kept.removeLast();
        return kept;
    }

    static int wide(Minecraft mc) {
        return Math.max(mc.font.width(title), lines.stream().mapToInt(mc.font::width).max().orElse(0)) + 12;
    }

    static int high() {
        return 15 + lines.size() * LINE;
    }

    static void draw(GuiGraphicsExtractor g, Minecraft mc, int wide, Tint text) {
        text.text(g, mc.font, title, (wide + 2 - mc.font.width(title)) / 2, 4);
        for (int i = 0; i < lines.size(); i++) text.text(g, mc.font, lines.get(i), 7, 4 + (i + 1) * LINE);
    }
}
