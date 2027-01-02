package dev.eclipse.live;

import com.google.gson.Gson;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import dev.eclipse.Eclipse;
import java.io.IOException;
import java.net.URI;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse.BodyHandlers;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.MessageDigest;
import java.time.Duration;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HexFormat;
import java.util.List;
import java.util.Map;
import java.util.Properties;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.TimeUnit;
import java.util.function.Supplier;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.Minecraft;

/**
 * Who is best at the games of the arcade. They are in a small free database (see the folder supabase), so it is asked as little
 * as possible: one request brings all boards and takes your better scores along, and its answer stays on the disk.
 */
final class Leaderboards {
    static final String SHARE = "leaderboards.share";
    private static final URI SITE = URI.create("https://bjjhtesvyufcsilzvtjs.supabase.co/");
    /** Made to be public. What it can do is decided by the database. */
    private static final String KEY = "sb_publishable_upT03gw1zQsJxvVmZJBZuw_fZkY_nVB";
    /** While you look at the boards, and for better scores after you played. */
    static final long LOOK_EVERY = 600_000;
    static final long SEND_EVERY = 1_800_000;
    private static final long FAILED_WAITS = 60_000;

    record Best(String name, double score) {}

    /** The rank is 0 while you are not on it. */
    record Board(List<Best> top, int players, int rank) {}

    private record Joined(String secret, Throwable error) {}

    private final Path file = FabricLoader.getInstance().getConfigDir().resolve("eclipse-leaderboards.properties");
    private final Properties saved = new Properties();
    private Map<String, Board> boards = Map.of();
    /** When the last request was, by the clock of the computer, so that a restart does not ask again. */
    private long asked;
    private boolean busy;
    /** Why the last request did not work, or empty. */
    String problem = "";

    Leaderboards() {
        try {
            if (Files.exists(file)) try (var in = Files.newBufferedReader(file)) {
                saved.load(in);
            }
            boards = parse(JsonParser.parseString(saved.getProperty("boards", "{}")));
        } catch (IOException | RuntimeException e) {
            Eclipse.LOG.error("Could not read the saved leaderboards", e);
        }
        asked = (long) MiniGame.number(saved, "asked", 0);
    }

    static boolean shares() {
        return Eclipse.CONFIG.on(SHARE, false);
    }

    /** You want to be on the boards and the database knows you. */
    boolean joined() {
        return shares() && saved.containsKey("secret");
    }

    boolean busy() {
        return busy;
    }

    /** Null while nobody is on it. */
    Board board(String key) {
        return boards.get(key);
    }

    /** In minutes, or -1 when there never was an answer. */
    long age() {
        return !saved.containsKey("answered") ? -1 : Math.max(0, System.currentTimeMillis() - (long) MiniGame.number(saved, "answered", 0)) / 60_000;
    }

    static boolean due(long now, long asked, long every) {
        // A clock that was set back must not stop it for years.
        return now - asked >= every || asked > now;
    }

    /** Only what is worth a request: better than what was sent before. */
    static Map<String, Double> better(Map<String, Double> scores, Map<String, Double> sent) {
        Map<String, Double> better = new HashMap<>();
        scores.forEach((board, score) -> {
            if (score > sent.getOrDefault(board, 0.0)) better.put(board, score);
        });
        return better;
    }

    /** Names come from Mojang, but whatever is no name stays out. */
    static Map<String, Board> parse(JsonElement json) {
        Map<String, Board> found = new HashMap<>();
        for (var entry : json.getAsJsonObject().entrySet()) {
            JsonObject board = entry.getValue().getAsJsonObject();
            List<Best> top = new ArrayList<>();
            if (board.get("top") instanceof JsonArray list) for (JsonElement each : list) {
                String name = each.getAsJsonArray().get(0).getAsString();
                if (name.matches("\\w{1,16}")) top.add(new Best(name, each.getAsJsonArray().get(1).getAsDouble()));
            }
            JsonElement rank = board.get("rank");
            found.put(entry.getKey(), new Board(List.copyOf(top), board.get("players").getAsInt(), rank == null || rank.isJsonNull() ? 0 : rank.getAsInt()));
        }
        return Map.copyOf(found);
    }

    /** While the boards are on the screen. */
    void look(Minecraft mc, Supplier<Map<String, Double>> scores) {
        if (busy) return;
        account(mc);
        if (due(System.currentTimeMillis(), asked, LOOK_EVERY)) ask(mc, scores.get());
    }

    /** After somebody played. */
    void left(Minecraft mc, Supplier<Map<String, Double>> scores) {
        if (busy || !shares() || !due(System.currentTimeMillis(), asked, SEND_EVERY)) return;
        Map<String, Double> now = scores.get();
        if (!better(now, sent()).isEmpty()) ask(mc, now);
    }

    void share(Minecraft mc, Map<String, Double> scores) {
        if (busy) return;
        account(mc);
        Eclipse.CONFIG.set(SHARE, true);
        Settings.save();
        ask(mc, scores);
    }

    /** Takes you off all boards, also in the database. */
    void leave(Minecraft mc) {
        if (busy) return;
        busy = true;
        String secret = saved.getProperty("secret", "");
        JsonObject body = new JsonObject();
        body.addProperty("player", saved.getProperty("player", ""));
        body.addProperty("secret", secret);
        (secret.isEmpty() ? CompletableFuture.completedFuture("") : post("rest/v1/rpc/arcade_leave", body)).whenComplete((done, error) -> mc.execute(() -> {
            busy = false;
            problem = error == null ? "" : Market.why(error);
            if (error != null) return;
            Eclipse.CONFIG.set(SHARE, false);
            Settings.save();
            forget();
            // To see the boards without you.
            asked = 0;
        }));
    }

    /** Another account on this computer has to say itself that it wants to be seen. A new name has to be confirmed again. */
    private void account(Minecraft mc) {
        String player = mc.getUser().getProfileId().toString();
        boolean other = !player.equals(saved.getProperty("player", player));
        if (other || !mc.getUser().getName().equals(saved.getProperty("name"))) forget();
        if (other && shares()) {
            Eclipse.CONFIG.set(SHARE, false);
            Settings.save();
        }
        saved.setProperty("player", player);
        saved.setProperty("name", mc.getUser().getName());
    }

    private void forget() {
        saved.remove("secret");
        saved.keySet().removeIf(key -> key.toString().startsWith("sent."));
    }

    private Map<String, Double> sent() {
        Map<String, Double> sent = new HashMap<>();
        for (String key : saved.stringPropertyNames()) if (key.startsWith("sent.")) sent.put(key.substring(5), MiniGame.number(saved, key, 0));
        return sent;
    }

    private void ask(Minecraft mc, Map<String, Double> scores) {
        account(mc);
        busy = true;
        asked = System.currentTimeMillis();
        UUID player = mc.getUser().getProfileId();
        String name = mc.getUser().getName();
        boolean shares = shares();
        String secret = saved.getProperty("secret", "");
        boolean joins = shares && secret.isEmpty();
        Map<String, Double> better = shares ? better(scores, sent()) : Map.of();
        (joins ? join(mc, player, name) : CompletableFuture.completedFuture(new Joined(shares ? secret : "", null))).thenCompose(joined -> {
            JsonObject body = new JsonObject();
            if (!joined.secret.isEmpty()) {
                body.addProperty("player", player.toString());
                body.addProperty("secret", joined.secret);
                body.add("scores", new Gson().toJsonTree(better));
            }
            return post("rest/v1/rpc/arcade", body).thenAccept(text -> {
                JsonObject answer = JsonParser.parseString(text).getAsJsonObject();
                Map<String, Board> now = parse(answer.get("boards"));
                mc.execute(() -> answered(joined, joins, better, answer, now));
            });
        }).whenComplete((done, error) -> {
            if (error != null) mc.execute(() -> {
                busy = false;
                problem = Market.why(error);
                asked = System.currentTimeMillis() - LOOK_EVERY + FAILED_WAITS;
            });
        });
    }

    private void answered(Joined joined, boolean joins, Map<String, Double> better, JsonObject answer, Map<String, Board> now) {
        busy = false;
        boards = now;
        problem = joined.error == null ? "" : Market.why(joined.error);
        if (answer.get("known").getAsBoolean()) {
            saved.setProperty("secret", joined.secret);
            better.forEach((board, score) -> saved.setProperty("sent." + board, score.toString()));
        } else if (!joined.secret.isEmpty()) {
            forget();
            // The database started over, so join again. Not twice in a row.
            if (!joins) asked = 0;
        }
        saved.setProperty("boards", answer.get("boards").toString());
        saved.setProperty("asked", Long.toString(asked));
        saved.setProperty("answered", Long.toString(System.currentTimeMillis()));
        Disk.write(file, saved, null);
    }

    /** Proves to the database that the account is yours, the way every server asks for it: Mojang tells it, and your login never leaves for anyone else. */
    private static CompletableFuture<Joined> join(Minecraft mc, UUID player, String name) {
        String nonce = UUID.randomUUID().toString().replace("-", "");
        return CompletableFuture.supplyAsync(() -> {
            try {
                // The function arcade-join hashes it the same way.
                String server = HexFormat.of().formatHex(MessageDigest.getInstance("SHA-1").digest(("eclipse-arcade:" + nonce).getBytes(StandardCharsets.UTF_8)));
                mc.services().sessionService().joinServer(player, mc.getUser().getAccessToken(), server);
            } catch (Exception e) {
                throw new IllegalStateException("Mojang did not confirm your login");
            }
            JsonObject body = new JsonObject();
            body.addProperty("name", name);
            body.addProperty("nonce", nonce);
            return body;
        }).thenCompose(body -> post("functions/v1/arcade-join", body)).thenApply(answer -> JsonParser.parseString(answer).getAsJsonObject().get("secret").getAsString())
            // The boards are there for everybody.
            .handle((secret, error) -> new Joined(error == null ? secret : "", error));
    }

    private static CompletableFuture<String> post(String what, JsonObject body) {
        HttpRequest request = HttpRequest.newBuilder(SITE.resolve(what)).timeout(Duration.ofSeconds(20)).header("User-Agent", "Eclipse").header("apikey", KEY)
            .header("Content-Type", "application/json").header("Accept-Encoding", "gzip").POST(HttpRequest.BodyPublishers.ofString(body.toString())).build();
        return Market.HTTP.sendAsync(request, BodyHandlers.ofByteArray()).thenApply(answer -> {
            String text = Market.text(answer.body(), answer.headers().firstValue("Content-Encoding").orElse(""));
            if (answer.statusCode() / 100 != 2) throw new IllegalStateException(Market.refusal(answer.statusCode(), text));
            return text;
        }).orTimeout(40, TimeUnit.SECONDS);
    }
}
