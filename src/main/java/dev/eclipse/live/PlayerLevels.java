package dev.eclipse.live;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CompletableFuture;
import java.util.function.Function;
import java.util.stream.Collectors;

/** The Combat and slayer levels of other players, from DragSim's site. Each is asked about once in a while. */
final class PlayerLevels {
    private static final long KEEP = 300_000;

    /** The profile is empty until it is there, and stays so when the site does not know the player. */
    private record Asked(CompletableFuture<JsonObject> profile, long at) {}

    private final Map<String, Asked> asked = new HashMap<>();

    /** Never fails. */
    private CompletableFuture<JsonObject> profile(String name) {
        long now = System.nanoTime() / 1_000_000;
        asked.values().removeIf(before -> now - before.at > KEEP);
        return asked.computeIfAbsent(name, who -> {
            Widget.CATALOG.want();
            return new Asked(load(who, "").exceptionally(error -> new JsonObject()), now);
        }).profile;
    }

    private static CompletableFuture<JsonObject> load(String name, String id) {
        return Market.get("player/" + name + (id.isEmpty() ? "" : "?profile=" + id)).thenCompose(body -> {
            JsonObject answer = JsonParser.parseString(body).getAsJsonObject();
            JsonObject found = ProfilePage.object(answer, "profile");
            List<ProfilePage.Choice> choices = ProfilePage.choices(answer);
            // Without one in use, the first is as good as any.
            if (found.isEmpty() && id.isEmpty() && !choices.isEmpty()) return load(name, choices.getFirst().id());
            JsonObject kept = new JsonObject();
            for (String part : List.of("skills", "slayer")) kept.add(part, ProfilePage.object(found, part));
            return CompletableFuture.completedFuture(kept);
        });
    }

    /** Empty while it is not known. */
    List<ProfilePage.Line> of(String name) {
        return levels(profile(name).getNow(new JsonObject()), Widget.CATALOG::levels);
    }

    /** "Combat 55, Voidgloom 7", once the site has answered. */
    CompletableFuture<String> text(String name) {
        return profile(name).thenApply(found -> text(levels(found, Widget.CATALOG::levels)));
    }

    static List<ProfilePage.Line> levels(JsonObject profile, Function<String, double[]> steps) {
        List<ProfilePage.Line> lines = new ArrayList<>();
        // A maximum of 0 means that the steps of the levels are not loaded yet.
        ProfilePage.skills(profile, steps).stream().filter(skill -> skill.name().equals("Combat") && skill.max() > 0).forEach(skill -> lines.add(new ProfilePage.Line("Combat", "" + skill.level())));
        ProfilePage.slayers(profile).stream().filter(slayer -> !slayer.number().equals("0")).forEach(lines::add);
        return lines;
    }

    static String text(List<ProfilePage.Line> levels) {
        return levels.stream().map(level -> level.name() + " " + level.number()).collect(Collectors.joining(", "));
    }
}
