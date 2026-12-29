package dev.eclipse.live;

import java.util.List;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;

/** Three reels. Two or three of the same pay. */
final class SlotMachine extends ChanceGame {
    /** How often it comes, out of 100, and what two and three of them pay. */
    record Symbol(Item item, int often, int two, int three) {}

    static final List<Symbol> SYMBOLS = List.of(new Symbol(Items.COAL, 30, 0, 5), new Symbol(Items.IRON_INGOT, 25, 0, 8), new Symbol(Items.GOLD_INGOT, 20, 1, 15), new Symbol(Items.EMERALD, 13, 2, 40), new Symbol(Items.DIAMOND, 8, 5, 150), new Symbol(Items.NETHER_STAR, 4, 15, 1000));
    private static final int SPIN = 900;
    private static final int NEXT = 450;

    private final int[] reels = {5, 5, 5};
    private long stake;
    private long started;
    private int stopped = 3;

    SlotMachine(Purse purse) {
        super("Slots", Items.GOLD_INGOT, 0xC08A20, purse);
    }

    /** How many times the bet comes back. */
    static int pays(int a, int b, int c) {
        if (a == b && b == c) return SYMBOLS.get(a).three;
        return a == b || a == c ? SYMBOLS.get(a).two : b == c ? SYMBOLS.get(b).two : 0;
    }

    private int symbol() {
        int left = random.nextInt(100);
        int symbol = 0;
        while ((left -= SYMBOLS.get(symbol).often) >= 0) symbol++;
        return symbol;
    }

    private void spin() {
        stake = purse.pay();
        if (stake == 0) return;
        for (int i = 0; i < 3; i++) reels[i] = symbol();
        started = System.nanoTime() / 1_000_000;
        stopped = 0;
    }

    @Override
    void tick(long now) {
        if (stake == 0 || now - started < SPIN + 2 * NEXT) return;
        int pays = pays(reels[0], reels[1], reels[2]);
        end(stake, (double) stake * pays, pays == 0 ? "No luck" : pays + " times");
        stake = 0;
    }

    @Override
    void draw(Pad pad, long now) {
        for (int i = 0; i < 3; i++) {
            int x = 10 + i * 40;
            // Bright in the middle, as if the reel were round.
            pad.fade(x, 18, 36, 30, pad.scheme.inner, pad.scheme.over);
            pad.fade(x, 48, 36, 30, pad.scheme.over, pad.scheme.inner);
            pad.outline(x - 1, 17, 38, 62, stake == 0 && good && !told.isEmpty() ? pad.scheme.accent() : pad.scheme.track);
            boolean turns = stake > 0 && now - started < SPIN + i * NEXT;
            if (!turns && stake > 0 && stopped == i) {
                stopped++;
                pad.play(SoundEvents.STONE_PLACE, 0.6f, 1);
            }
            if (turns) {
                // Two of them pass by, only inside the window.
                long step = now / 70 + i * 3;
                float share = now % 70 / 70f;
                pad.item(SYMBOLS.get((int) (step % 6)).item, x + 6, 18 + share * 36, 24);
                pad.item(SYMBOLS.get((int) ((step + 5) % 6)).item, x + 10, 56 - share * 6, 16);
            } else {
                pad.item(SYMBOLS.get(reels[i]).item, x + 2, 32, 32);
            }
        }
        for (int i = 0; i < SYMBOLS.size(); i++) {
            Symbol symbol = SYMBOLS.get(SYMBOLS.size() - 1 - i);
            int y = 4 + i * 19;
            pad.item(symbol.item, 138, y, 14);
            pad.right(symbol.two == 0 ? "" : symbol.two + "", 162, y + 4, pad.scheme.faint);
            pad.right(symbol.three + "", 194, y + 4, pad.scheme.accent());
        }
        pad.right("2x", 162, 120, pad.scheme.faint);
        pad.right("3x", 194, 120, pad.scheme.faint);
        table(pad, stake == 0, "Spin", this::spin);
    }
}
