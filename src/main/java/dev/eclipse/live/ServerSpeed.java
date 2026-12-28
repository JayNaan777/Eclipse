package dev.eclipse.live;

import java.util.ArrayDeque;
import net.minecraft.client.Minecraft;

/** Works out the server's ticks per second from how often it has to correct our clock. */
final class ServerSpeed {
    private record Sample(long real, long game) {}

    private static final long WINDOW = 15_000;
    private static final int STEADY = 40;

    private final ArrayDeque<Sample> samples = new ArrayDeque<>();
    private long last = Long.MIN_VALUE;
    private int steady;

    void tick(Minecraft mc) {
        if (mc.level == null) {
            samples.clear();
            last = Long.MIN_VALUE;
        } else {
            tick(mc.level.getGameTime(), System.nanoTime() / 1_000_000);
        }
    }

    void tick(long game, long now) {
        // Our own clock adds one per tick, so any other step came from the server.
        boolean corrected = game != last + 1;
        steady = corrected ? 0 : steady + 1;
        // It tells the time once a second, so two seconds without a correction were at full speed.
        if (steady == STEADY) {
            steady = 0;
            corrected = true;
        }
        // A big jump is another world, not lag.
        if (Math.abs(game - last) > 1200) samples.clear();
        if (corrected || samples.isEmpty()) samples.add(new Sample(now, game));
        while (samples.size() > 1 && samples.peek().real < now - WINDOW) samples.remove();
        last = game;
    }

    double tps() {
        if (samples.size() < 2) return 20;
        Sample from = samples.getFirst();
        Sample to = samples.getLast();
        // A few milliseconds apart says nothing yet.
        return to.real - from.real < 2000 ? 20 : Math.clamp((to.game - from.game) * 1000.0 / (to.real - from.real), 0, 20);
    }
}
