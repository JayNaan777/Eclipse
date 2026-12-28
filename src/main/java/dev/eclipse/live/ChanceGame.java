package dev.eclipse.live;

import java.util.Random;
import net.minecraft.sounds.SoundEvents;

/** A game for play chips. */
abstract class ChanceGame extends MiniGame {
    protected final Purse purse;
    protected final Random random = new Random();
    /** How the last round went. */
    protected String told = "";
    protected boolean good;
    private boolean heard = true;

    ChanceGame(String name, Purse purse) {
        super(name);
        this.purse = purse;
    }

    /** Pays out the bet and what it won, 0 when it is lost. */
    protected void end(long stake, double back, String what) {
        purse.win(back);
        good = back > stake;
        heard = false;
        told = what + (back > stake ? ", won " + Market.coins(back - stake) : back == stake ? ", bet back" : ", lost " + Market.coins(stake - back));
    }

    /** The bet, the last result above it, and the button that starts a round. */
    protected void table(Pad pad, boolean free, String start, Runnable action) {
        purse.draw(pad, free);
        if (free) {
            pad.button(start, Pad.WIDTH - 72, Pad.HEIGHT - 18, 66, purse.canPay(), action);
            pad.middle(told, Pad.WIDTH / 2, Pad.HEIGHT - 32, good ? Pad.GOOD : pad.scheme.faint);
        }
        if (!heard && good) pad.play(SoundEvents.EXPERIENCE_ORB_PICKUP, 0.5f, 1);
        heard = true;
    }
}
