package dev.eclipse.live;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import dev.eclipse.Eclipse;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.CompletableFuture;
import java.util.function.BiFunction;
import java.util.function.Function;
import java.util.stream.Collectors;
import net.minecraft.client.Minecraft;

/** The accessories you do not have, with the cheapest way to each. DragSim's site tells which ones you have. Asks once, when you open the list. */
final class Accessories {
    /** What one costs. The most there is when it is not for sale and cannot be crafted, so it comes last. */
    record Way(String text, double coins) {}

    /** Ids of all your items. Null until the site answered. */
    private Set<String> owned;

    Accessories() {
        Widget.CATALOG.want();
        Minecraft mc = Minecraft.getInstance();
        ask(mc.getUser().getName()).exceptionallyCompose(error -> ask(mc.getUser().getProfileId().toString())).whenComplete((profile, error) -> mc.execute(() -> {
            if (error != null) Eclipse.LOG.warn("Could not ask for your accessories: {}", Market.why(error));
            // Everything would seem to be missing.
            else if (!profile.isEmpty() && !ProfilePage.isHidden(profile)) owned = ids(profile);
        }));
    }

    private static CompletableFuture<JsonObject> ask(String who) {
        return Market.get("player/" + who).thenCompose(text -> {
            JsonObject answer = JsonParser.parseString(text).getAsJsonObject();
            JsonObject profile = ProfilePage.object(answer, "profile");
            var choices = ProfilePage.choices(answer);
            if (!profile.isEmpty() || choices.isEmpty()) return CompletableFuture.completedFuture(profile);
            return Market.get("player/" + who + "?profile=" + choices.getFirst().id()).thenApply(other -> ProfilePage.object(JsonParser.parseString(other).getAsJsonObject(), "profile"));
        });
    }

    static Set<String> ids(JsonObject profile) {
        return ProfilePage.items(profile).stream().map(item -> Market.text(item, "entry").toLowerCase(Locale.ROOT)).collect(Collectors.toSet());
    }

    List<String> lines() {
        Map<String, String> all = Widget.CATALOG.accessories();
        if (owned == null || all.isEmpty()) return List.of();
        return lines(all, owned, item -> {
            var recipe = Widget.RECIPES.of(item);
            return recipe == null ? Set.of() : recipe.from().keySet();
        }, Accessories::way, Widget.CATALOG::title);
    }

    private static Way way(String item, Set<String> have) {
        double bought = Widget.PRICES.cost(item);
        double crafted = Widget.RECIPES.cost(item, have);
        if (crafted >= 0 && (bought < 0 || crafted < bought)) return new Way("craft it for " + Market.coins(crafted), crafted);
        if (bought >= 0) return new Way("buy it for " + Market.coins(bought), bought);
        String source = DropSources.of(item);
        return new Way(source != null ? "from " + source : Widget.RECIPES.of(item) != null ? "craft it, but a part has no price now" : "nobody sells one now", Double.MAX_VALUE);
    }

    /** The cheapest first. Only the next one of those that are made out of each other. */
    static List<String> lines(Map<String, String> all, Set<String> owned, Function<String, Collection<String>> parts, BiFunction<String, Set<String>, Way> way, Function<String, String> title) {
        Set<String> accessories = new HashSet<>(all.values());
        Set<String> have = all.entrySet().stream().filter(item -> owned.contains(item.getKey())).map(Map.Entry::getValue).collect(Collectors.toSet());
        Set<String> done = new HashSet<>();
        List<String> open = new ArrayList<>(have);
        // A better one was made out of the ones before it.
        while (!open.isEmpty()) {
            String item = open.removeLast();
            if (done.add(item)) parts.apply(item).stream().filter(accessories::contains).forEach(open::add);
        }
        record Missing(String title, Way way) {}
        return accessories.stream().filter(item -> !done.contains(item) && parts.apply(item).stream().noneMatch(part -> accessories.contains(part) && !done.contains(part)))
            .map(item -> new Missing(title.apply(item), way.apply(item, have)))
            .sorted(Comparator.<Missing>comparingDouble(item -> item.way.coins).thenComparing(Missing::title))
            .map(item -> item.title + ": " + item.way.text).toList();
    }
}
