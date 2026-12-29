package dev.eclipse.live;

import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.item.Items;

/** The rocket climbs and your bet with it. Get out before it blows up. */
final class Rocket extends ChanceGame {
    private static final double FAIR = 0.97;
    private static final double MOST = 1000;

    private long stake;
    private long started;
    private double end = 1;
    private boolean flies;
    /** Where you got out, or 0. */
    private double out;
    private boolean bang;

    Rocket(Purse purse) {
        super("Rocket", Items.FIREWORK_ROCKET, 0x6A3AC0, purse);
    }

    /** Where it blows up, for a random number from 0 to 1. Half of them do not reach 2. */
    static double end(double random) {
        return Math.clamp(FAIR / (1 - random), 1, MOST);
    }

    static double times(long since) {
        return Math.exp(since / 7000.0);
    }

    private void start() {
        stake = purse.pay();
        if (stake == 0) return;
        end = end(random.nextDouble());
        started = System.nanoTime() / 1_000_000;
        flies = true;
        out = 0;
    }

    private void take() {
        long now = System.nanoTime() / 1_000_000;
        double times = Math.floor(times(now - started) * 100) / 100;
        // It may have blown up since the last tick.
        if (times(now - started) >= end) return;
        out = times;
        end(stake, stake * times, "Out at %.2f".formatted(times));
        stake = 0;
    }

    @Override
    void tick(long now) {
        if (!flies || times(now - started) < end) return;
        flies = false;
        bang = true;
        if (stake > 0) end(stake, 0, "Blew up at %.2f".formatted(end));
        stake = 0;
    }

    @Override
    void draw(Pad pad, long now) {
        if (bang) pad.play(SoundEvents.FIREWORK_ROCKET_BLAST, 0.6f, 1);
        bang = false;
        double times = flies ? Math.min(end, times(now - started)) : end;
        pad.fade(6, 4, 188, 104, pad.scheme.inner, Stage.blend(pad.scheme.inner, 0xFF000000 | tint, 0.45f));
        pad.outline(5, 3, 190, 106, pad.scheme.track);
        // The way so far always fills the picture.
        double height = Math.max(2, times * 1.15) - 1;
        double long1 = Math.max(Math.log(2), Math.log(times) * 1.1);
        for (int i = 0; i <= 90; i++) {
            double share = i / 90.0 * Math.log(times);
            pad.fill(10 + (int) (share / long1 * 160), 102 - (int) ((Math.exp(share) - 1) / height * 86), 2, 2, flies ? pad.scheme.accent() : Pad.BAD);
        }
        int x = 10 + (int) (Math.log(times) / long1 * 160);
        int y = 102 - (int) ((times - 1) / height * 86);
        pad.item(flies ? Items.FIREWORK_ROCKET : Items.FIRE_CHARGE, x - 6, y - 8, 16);
        pad.above();
        pad.big("%.2fx".formatted(times), 60, 16, 2, flies ? pad.scheme.text : Pad.BAD);
        if (out > 0) pad.middle("You got out at %.2f".formatted(out), 60, 38, Pad.GOOD);
        if (stake > 0) {
            pad.right("Worth " + Market.coins(stake * times), Pad.WIDTH - 6, Pad.HEIGHT - 32, pad.scheme.accent());
            pad.button("Get out", Pad.WIDTH - 72, Pad.HEIGHT - 18, 66, true, this::take);
        }
        table(pad, !flies, "Start", this::start);
    }
}
