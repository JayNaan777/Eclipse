package dev.eclipse.live;

import java.util.Collections;
import java.util.List;
import java.util.ArrayList;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.item.Items;

/** Dig for emeralds between hidden creepers, and stop in time. */
final class Mines extends ChanceGame {
    private static final int SIDE = 5;
    private static final int CELLS = SIDE * SIDE;
    private static final int CELL = 21;
    private static final int[] CREEPERS = {1, 3, 5, 8, 12};
    private static final double FAIR = 0.97;

    private final boolean[] creeper = new boolean[CELLS];
    private final boolean[] dug = new boolean[CELLS];
    private int choice = 1;
    private int found;
    private long stake;
    private boolean over;

    Mines(Purse purse) {
        super("Creeper Mines", purse);
    }

    /** What the bet is worth after that many emeralds. */
    static double times(int creepers, int found) {
        double times = found == 0 ? 1 : FAIR;
        for (int i = 0; i < found; i++) times *= (double) (CELLS - i) / (CELLS - creepers - i);
        return times;
    }

    private void start() {
        stake = purse.pay();
        if (stake == 0) return;
        List<Integer> cells = new ArrayList<>();
        for (int i = 0; i < CELLS; i++) {
            cells.add(i);
            creeper[i] = dug[i] = false;
        }
        Collections.shuffle(cells, random);
        for (int i = 0; i < CREEPERS[choice]; i++) creeper[cells.get(i)] = true;
        found = 0;
        over = false;
    }

    private void dig(Pad pad, int cell) {
        dug[cell] = true;
        if (creeper[cell]) {
            pad.play(SoundEvents.GENERIC_EXPLODE.value(), 0.35f, 1.2f);
            end(stake, 0, "Boom");
            stake = 0;
            over = true;
            return;
        }
        pad.play(SoundEvents.STONE_BREAK, 0.5f, 1 + found * 0.05f);
        if (++found == CELLS - CREEPERS[choice]) take();
    }

    private void take() {
        end(stake, stake * times(CREEPERS[choice], found), "%.2f times".formatted(times(CREEPERS[choice], found)));
        stake = 0;
        over = true;
    }

    @Override
    void draw(Pad pad, long now) {
        boolean plays = stake > 0;
        for (int i = 0; i < CELLS; i++) {
            int cell = i;
            int x = 6 + i % SIDE * CELL;
            int y = 4 + i / SIDE * CELL;
            boolean open = dug[i] || over;
            pad.fill(x, y, CELL - 2, CELL - 2, dug[i] && creeper[i] ? Pad.BAD : dug[i] ? pad.scheme.inner : plays && pad.over(x, y, CELL - 2, CELL - 2) ? pad.scheme.over : pad.scheme.card);
            if (open) pad.item(creeper[i] ? Items.CREEPER_HEAD : dug[i] ? Items.EMERALD : Items.STONE, x + 2, y + 2, 15);
            if (plays && !dug[i]) pad.spot(x, y, CELL - 2, CELL - 2, () -> dig(pad, cell));
        }
        pad.middle(CREEPERS[choice] + (CREEPERS[choice] == 1 ? " creeper" : " creepers"), 156, 8, pad.scheme.text);
        if (plays) {
            pad.big("%.2fx".formatted(times(CREEPERS[choice], found)), 156, 32, 1.5f, pad.scheme.accent());
            pad.middle("next %.2fx".formatted(times(CREEPERS[choice], found + 1)), 156, 50, pad.scheme.faint);
            pad.button("Take " + Market.coins(stake * times(CREEPERS[choice], found)), 120, 70, 74, found > 0, this::take);
        } else {
            pad.button("Fewer", 120, 22, 36, choice > 0, () -> choice--);
            pad.button("More", 158, 22, 36, choice < CREEPERS.length - 1, () -> choice++);
        }
        table(pad, !plays, "Dig", this::start);
    }
}
