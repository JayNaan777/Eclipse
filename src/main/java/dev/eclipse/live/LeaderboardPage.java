package dev.eclipse.live;

import dev.eclipse.live.Leaderboards.Best;
import dev.eclipse.live.Leaderboards.Board;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.item.Items;

/** The leaderboards, in the place of a game: the games on the left, and who is best at the chosen one. */
final class LeaderboardPage extends MiniGame {
    private static final int GAMES = 104;
    private static final int[] MEDALS = {0xFFFFD040, 0xFFD0D8E0, 0xFFE09050};

    private final Arcade arcade;
    private final List<MiniGame> games;
    private MiniGame game;
    private int tab;
    private boolean sure;

    LeaderboardPage(Arcade arcade, List<MiniGame> games) {
        super("Leaderboards", Items.GOLDEN_HELMET, 0xB08020);
        this.arcade = arcade;
        this.games = games;
        game = games.getFirst();
    }

    LeaderboardPage open(MiniGame game) {
        if (game != null) this.game = game;
        tab = 0;
        sure = false;
        return this;
    }

    @Override
    void fit(int wide, int high) {
        width = Math.clamp(wide, 290, 340);
        height = Math.clamp(high, 190, 214);
    }

    @Override
    List<String> info() {
        return List.of();
    }

    @Override
    void draw(Pad pad, long now) {
        Minecraft mc = Minecraft.getInstance();
        Leaderboards boards = arcade.boards;
        boards.look(mc, arcade::scores);
        int row = (height - 6) / games.size();
        for (int i = 0; i < games.size(); i++) {
            MiniGame each = games.get(i);
            int y = 4 + i * row;
            pad.plate(4, y, GAMES - 6, row - 1, Stage.blend(pad.scheme.card, 0xFF000000 | each.tint, 0.3f), true, each == game);
            pad.item(each.icon, 6, y + 1, row - 3);
            pad.text(each.name, 20, y + (row - 8) / 2, pad.scheme.text);
            pad.spot(4, y, GAMES - 6, row - 1, () -> {
                pad.play(SoundEvents.UI_BUTTON_CLICK.value(), 0.25f, 1.2f);
                open(each);
            });
        }
        int left = GAMES + 4;
        int wide = width - left - 4;
        List<Score> scores = game.scores();
        int each = wide / scores.size();
        for (int i = 0; i < scores.size(); i++) {
            int number = i;
            pad.plate(left + i * each, 4, each - 2, 14, pad.scheme.card, true, i == tab);
            pad.middle(scores.get(i).tab(), left + i * each + each / 2 - 1, 7, pad.scheme.text);
            pad.spot(left + i * each, 4, each - 2, 14, () -> {
                pad.play(SoundEvents.UI_BUTTON_CLICK.value(), 0.25f, 1.2f);
                tab = number;
            });
        }
        Score score = scores.get(tab);
        Board board = boards.board(score.board());
        int foot = height - 46;
        int line = (foot - 34) / 10;
        pad.text(score.title(), left, 22, pad.scheme.accent());
        if (board != null) pad.right(board.players() + (board.players() == 1 ? " player" : " players"), width - 6, 22, pad.scheme.faint);
        if (board == null || board.top().isEmpty()) pad.middle(boards.busy() ? "One moment" : boards.age() < 0 ? "Not loaded yet" : "Nobody yet. Be the first!", left + wide / 2, 70, pad.scheme.faint);
        else for (int i = 0; i < board.top().size(); i++) {
            Best best = board.top().get(i);
            int y = 34 + i * line;
            if (best.name().equals(mc.getUser().getName())) pad.fill(left, y - 1, wide, line - 1, Stage.alpha(pad.scheme.accent(), 0.25f));
            int colour = i < MEDALS.length ? MEDALS[i] : pad.scheme.text;
            pad.right(i + 1 + ".", left + 16, y + 1, colour);
            pad.text(best.name(), left + 20, y + 1, colour);
            pad.right(score.kind().text(best.score()), width - 6, y + 1, colour);
        }
        pad.fill(left, foot - 2, wide, 1, pad.scheme.track);
        boolean on = board != null && board.rank() > 0 && boards.joined();
        pad.text("You" + (on ? ", place " + board.rank() : ""), left, foot + 2, pad.scheme.text);
        pad.right(score.value() > 0 ? score.kind().text(score.value()) : "-", width - 6, foot + 2, pad.scheme.text);
        boolean shares = boards.joined();
        pad.button(!shares ? "Put me on the boards" : sure ? "Sure? Click again" : "Take me off", left, foot + 14, wide, !boards.busy(), () -> {
            if (!shares) boards.share(mc, arcade.scores());
            else if (sure) boards.leave(mc);
            sure = shares && !sure;
        });
        long age = boards.age();
        String state = boards.busy() ? "One moment" : !boards.problem.isEmpty() ? boards.problem : !shares ? "Everyone sees your name then" : age < 0 ? "" : age == 0 ? "Just now" : "From " + age + " min ago";
        pad.middle(state, left + wide / 2, foot + 33, boards.problem.isEmpty() || boards.busy() ? pad.scheme.faint : Pad.BAD);
    }
}
