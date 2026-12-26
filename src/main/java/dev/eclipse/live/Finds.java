package dev.eclipse.live;

import java.util.List;
import java.util.function.Supplier;
import net.minecraft.client.Minecraft;

/** A list Eclipse makes itself. Every line starts with an item and ":", and a button looks that up in the bazaar or the auction house. */
final class Finds implements TextList {
    /** The screen asks for the lines in every frame, and some take long to make. */
    private static final long KEEP = 1000;

    private final Supplier<List<String>> find;
    private final String action;
    private List<String> lines = List.of();
    private long made = -1;

    Finds(Supplier<List<String>> find, String action) {
        this.find = find;
        this.action = action;
    }

    @Override
    public List<String> phrases() {
        long now = System.nanoTime() / 1_000_000;
        if (made < 0 || now - made > KEEP) {
            lines = find.get();
            made = now;
        }
        return lines;
    }

    @Override
    public boolean canAdd() {
        return false;
    }

    @Override
    public boolean canRemove() {
        return false;
    }

    @Override
    public boolean add(String text) {
        return false;
    }

    @Override
    public void remove(String phrase) {}

    @Override
    public String action() {
        return action;
    }

    @Override
    public boolean use(String line) {
        var player = Minecraft.getInstance().player;
        String item = line.substring(0, line.indexOf(':'));
        if (player != null) player.connection.sendCommand(MarketKey.command(item, Widget.MARKET.bazaar().containsKey(Market.id(item)) ? "Bazaar" : ""));
        return player != null;
    }
}
