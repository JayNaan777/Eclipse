package dev.eclipse.live;

import java.util.List;
import java.util.Locale;
import java.util.Properties;
import java.util.Random;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.item.Item;

/** A game for play chips. */
abstract class ChanceGame extends MiniGame {
    private static final long PARTY = 1500;
    protected final Purse purse;
    protected final Random random = new Random();
    /** How the last round went. */
    protected String told = "";
    protected boolean good;
    private boolean heard = true;
    /** When the last win was, for the confetti. */
    private long won = -PARTY;
    private double most;

    ChanceGame(String name, Item icon, int tint, Purse purse) {
        super(name, icon, tint);
        this.purse = purse;
    }

    /** Pays out the bet and what it won, 0 when it is lost. */
    protected void end(long stake, double back, String what) {
        purse.win(back);
        most = Math.max(most, back - stake);
        good = back > stake;
        heard = false;
        told = what + (back > stake ? ", won " + Market.coins(back - stake) : back == stake ? ", bet back" : ", lost " + Market.coins(stake - back));
    }

    /** Of its biggest win, such as win.slots. */
    private String key() {
        return "win." + name.replace("Creeper ", "").split(" ")[0].toLowerCase(Locale.ROOT);
    }

    @Override
    void load(Properties saved) {
        most = number(saved, key(), 0);
    }

    @Override
    void save(Properties saved) {
        saved.setProperty(key(), Double.toString(most));
    }

    @Override
    List<Score> scores() {
        return List.of(new Score(key(), "Win", "Biggest win", Kind.BIG, most), new Score("chips.most", "Chips", "Most chips at once", Kind.BIG, purse.most));
    }

    @Override
    List<String> info() {
        return List.of(Market.coins(purse.chips) + " chips", told.isEmpty() ? "Bet " + Market.coins(purse.bet()) : told);
    }

    /** Thrown up from both lower corners. */
    private void confetti(Pad pad, float share) {
        pad.above();
        for (int i = 0; i < 48; i++) {
            float wide = 20 + Stage.hash(i, 1, 7) * 85;
            float high = 90 + Stage.hash(i, 2, 7) * 90;
            int x = Math.round(i % 2 == 0 ? wide * share * 1.3f : width - wide * share * 1.3f);
            int y = Math.round(height - 20 - high * 4 * share * (1 - share * 0.8f));
            int colour = Shade.values()[i % Shade.values().length].from;
            if (y > 0 && y < height - 2) pad.fill(x, y, 2 + i % 2, 2, Math.round(255 * (1 - share * share)) << 24 | colour);
        }
    }

    /** The bet, the last result above it, and the button that starts a round. */
    protected void table(Pad pad, boolean free, String start, Runnable action) {
        purse.draw(pad, height - 18, free);
        if (free) {
            pad.button(start, width - 72, height - 18, 66, purse.canPay(), action);
            pad.middle(told, width / 2, height - 32, good ? Pad.GOOD : pad.scheme.faint);
        }
        long now = System.nanoTime() / 1_000_000;
        if (!heard && good) {
            pad.play(SoundEvents.EXPERIENCE_ORB_PICKUP, 0.5f, 1);
            won = now;
        }
        heard = true;
        if (now - won < PARTY) confetti(pad, (now - won) / (float) PARTY);
    }
}
