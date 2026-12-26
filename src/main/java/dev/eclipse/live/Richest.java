package dev.eclipse.live;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.Minecraft;

/** The players with the highest networth on DragSim's site. Asks once, when you open it. */
final class Richest implements TextList {
    private List<String> lines = List.of();

    Richest() {
        Minecraft mc = Minecraft.getInstance();
        Market.get("leaderboards/networth").thenApply(Richest::lines).whenComplete((found, error) -> mc.execute(() -> lines = error == null ? found : List.of("Could not load it: " + Market.why(error))));
    }

    /** "1. Alex: 5.2B" for each. */
    static List<String> lines(String json) {
        List<String> lines = new ArrayList<>();
        for (var row : JsonParser.parseString(json).getAsJsonObject().getAsJsonArray("rows")) {
            JsonObject player = row.getAsJsonObject();
            lines.add(lines.size() + 1 + ". " + player.get("username").getAsString() + ": " + Market.coins(Market.number(player, "value")));
        }
        return lines;
    }

    @Override
    public List<String> phrases() {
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
        return "Profile";
    }

    @Override
    public boolean use(String line) {
        String name = line.replaceFirst("^\\d+\\. ", "").replaceFirst(":.*", "");
        // The other line is the one about an error.
        if (name.matches("\\w{1,16}")) Minecraft.getInstance().setScreen(new ProfilePage(name));
        return true;
    }
}
