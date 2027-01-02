package dev.eclipse.live;

import java.util.List;
import java.util.Properties;
import net.minecraft.client.Minecraft;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.item.Items;

/** You are a rock. Rocks see nothing and hear nothing, until Esc. */
final class RockSimulator extends MiniGame {
    private static final long HINT = 4000;

    /** In milliseconds. */
    private double longest;
    private double all;
    private long since;
    private long last;
    /** A game that was closed or loaded anew while it was quiet starts with its sound. */
    private boolean deaf = true;

    RockSimulator() {
        super("Rock Simulator", Items.COBBLESTONE, 0x606068);
    }

    /** Turns the sound off while you are a rock. Only for now, so your settings stay as they are. */
    void listen(Minecraft mc, boolean rock) {
        long now = System.nanoTime() / 1_000_000;
        if (rock) {
            if (since == 0) since = last = now;
            all += now - last;
            last = now;
            longest = Math.max(longest, now - since);
        } else {
            since = 0;
        }
        // Again and again while it is quiet, because the game's music fades on its own.
        if (rock || deaf) for (SoundSource source : SoundSource.values()) mc.getSoundManager().updateCategoryVolume(source, rock ? 0 : 1);
        deaf = rock;
    }

    @Override
    boolean alone() {
        return true;
    }

    @Override
    void fit(int wide, int high) {
        // With what the screen around it takes for itself.
        width = wide + 8;
        height = high + 26;
    }

    @Override
    void draw(Pad pad, long now) {
        pad.fill(0, 0, width, height, 0xFF000000);
        float left = since == 0 ? 1 : Stage.clamp(1.5f - (now - since) / (float) HINT);
        // The game draws a text with almost no colour as a full one.
        if (left > 0.05f) pad.middle("You are a rock now. Esc to stop.", width / 2, height / 2 - 4, Stage.alpha(0xFF808088, left));
    }

    static String time(double millis) {
        long seconds = (long) (millis / 1000);
        return seconds < 60 ? seconds + "s" : seconds < 3600 ? seconds / 60 + "m " + seconds % 60 + "s" : seconds / 3600 + "h " + seconds / 60 % 60 + "m";
    }

    @Override
    List<Score> scores() {
        return List.of(new Score("rock.longest", "Longest", "Longest time as a rock", Kind.TIME, longest));
    }

    @Override
    List<String> info() {
        return List.of("A rock for " + time(all), "Longest: " + time(longest));
    }

    @Override
    void load(Properties saved) {
        longest = number(saved, "rock.longest", 0);
        all = number(saved, "rock.all", 0);
    }

    @Override
    void save(Properties saved) {
        saved.setProperty("rock.longest", Long.toString((long) longest));
        saved.setProperty("rock.all", Long.toString((long) all));
    }
}
