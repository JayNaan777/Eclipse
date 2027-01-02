package dev.eclipse.live;

import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.builder.RequiredArgumentBuilder;
import java.util.List;
import java.util.Locale;
import java.util.function.Supplier;
import java.util.stream.Stream;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientSuggestionProvider;

/** What chat offers while you type /eclipse, and your own short commands. */
final class Suggestions {
    private static final int MOST = 50;

    private Object done;
    private Object shortened;

    /** The server sends its list of commands anew when you change worlds. */
    void tick(Minecraft mc, Swaps shortCommands, Supplier<List<String>> modules, Supplier<List<String>> profiles) {
        if (mc.getConnection() == null || mc.getConnection().getCommands() == done && shortCommands.pairs() == shortened) return;
        var root = mc.getConnection().getCommands().getRoot();
        done = mc.getConnection().getCommands();
        shortened = shortCommands.pairs();
        // Those of an older version, after a live update.
        root.getChildren().removeIf(node -> node.getName().equals("eclipse"));
        Supplier<List<String>> items = () -> {
            Widget.CATALOG.want();
            return Widget.CATALOG.search("");
        };
        Supplier<List<String>> players = () -> List.copyOf(mc.getConnection().getSuggestionsProvider().getOnlinePlayerNames());
        var eclipse = with("eclipse", profiles);
        for (String word : List.of("price", "item", "graph")) eclipse.then(with(word, items));
        for (String word : List.of("player", "networth")) eclipse.then(with(word, players));
        eclipse.then(with("toggle", modules));
        eclipse.then(with("profit", () -> List.of("reset")));
        eclipse.then(with("rng", () -> RngTargets.ALL.stream().flatMap(activity -> activity.targets().stream()).map(RngTargets.Target::name).distinct().sorted().toList()));
        eclipse.then(with("timer", List::of));
        eclipse.then(with("who", List::of));
        for (String word : List.of("worth", "recap", "friends", "party", "leaderboard", "help")) eclipse.then(LiteralArgumentBuilder.<ClientSuggestionProvider>literal(word).executes(sent -> 0));
        root.addChild(eclipse.build());
        for (String name : shortCommands.pairs().keySet()) {
            String word = name.replaceFirst("^/", "");
            if (root.getChild(word) == null) root.addChild(with(word, List::of).build());
        }
    }

    /** A word and what can follow it. Eclipse, or the short command, handles it before the game would, so running it does nothing. */
    private static LiteralArgumentBuilder<ClientSuggestionProvider> with(String word, Supplier<List<String>> texts) {
        return LiteralArgumentBuilder.<ClientSuggestionProvider>literal(word).executes(sent -> 0).then(RequiredArgumentBuilder.<ClientSuggestionProvider, String>argument("text", StringArgumentType.greedyString()).executes(sent -> 0).suggests((context, builder) -> {
            LiveMod.ask("Suggestions", Stream.<String>empty(), () -> found(texts.get(), builder.getRemaining())).forEach(builder::suggest);
            return builder.buildFuture();
        }));
    }

    /** Those that begin with it come first. */
    static Stream<String> found(List<String> texts, String typed) {
        String wanted = typed.toLowerCase(Locale.ROOT);
        return Stream.concat(texts.stream().filter(text -> text.toLowerCase(Locale.ROOT).startsWith(wanted)), texts.stream().filter(text -> text.toLowerCase(Locale.ROOT).indexOf(wanted) > 0)).limit(MOST);
    }
}
