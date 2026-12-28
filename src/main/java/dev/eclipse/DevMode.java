package dev.eclipse;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.net.http.HttpResponse.BodyHandlers;
import java.security.GeneralSecurityException;
import java.security.MessageDigest;
import java.time.Duration;
import java.util.HexFormat;
import net.minecraft.client.Minecraft;

/** Polls the repository's "dev" release and swaps new builds in without a restart. Off by default. */
public final class DevMode {
    private static final String RELEASE = "https://api.github.com/repos/JavaBasti0711er/Eclipse/releases/tags/dev";

    public static volatile String status = "Off";
    private static String etag = "";
    private static String digest = "";
    private static String result = "";

    private DevMode() {}

    static void start() {
        Thread.ofPlatform().daemon().name("Eclipse developer mode").start(() -> {
            // Redirects are followed by hand so the token never leaves api.github.com.
            HttpClient http = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(10)).build();
            while (true) {
                boolean on = Eclipse.CONFIG.on("developer_mode", false);
                if (!on) {
                    status = "Off";
                    etag = digest = ""; // switching back on applies the latest build again
                } else {
                    try {
                        check(http);
                    } catch (IOException | GeneralSecurityException | ReflectiveOperationException | RuntimeException | LinkageError e) {
                        status = "Failed: " + e.getMessage();
                        Eclipse.LOG.warn("Developer mode check failed", e);
                    } catch (InterruptedException e) {
                        return;
                    }
                }
                try {
                    // GitHub allows 60 requests an hour without a token, 5000 with one.
                    Thread.sleep(!on ? 1000 : token().isEmpty() ? 75_000 : 10_000);
                } catch (InterruptedException e) {
                    return;
                }
            }
        });
    }

    private static String token() {
        return Eclipse.CONFIG.get("github_token", "").trim();
    }

    private static void check(HttpClient http) throws IOException, InterruptedException, GeneralSecurityException, ReflectiveOperationException {
        HttpRequest.Builder ask = request(RELEASE, "application/vnd.github+json");
        if (!etag.isEmpty()) ask.header("If-None-Match", etag);
        HttpResponse<String> answer = http.send(ask.build(), BodyHandlers.ofString());
        if (answer.statusCode() == 304) {
            status = result;
            return;
        }
        if (answer.statusCode() != 200) {
            status = switch (answer.statusCode()) {
                case 401 -> "GitHub rejected github_token";
                case 404 -> token().isEmpty() ? "Private repo: set github_token" : "No dev build, or token lacks access";
                default -> "GitHub answered " + answer.statusCode();
            };
            return;
        }

        for (var element : JsonParser.parseString(answer.body()).getAsJsonObject().getAsJsonArray("assets")) {
            JsonObject asset = element.getAsJsonObject();
            if (!asset.get("name").getAsString().equals("eclipse.jar")) continue;
            String wanted = asset.get("digest").getAsString();
            if (!wanted.equals(digest)) {
                apply(download(http, asset.get("url").getAsString(), wanted));
                digest = wanted;
            }
            status = result;
            etag = answer.headers().firstValue("etag").orElse("");
            return;
        }
        status = "Waiting for a build";
    }

    private static byte[] download(HttpClient http, String url, String wanted) throws IOException, InterruptedException, GeneralSecurityException {
        HttpResponse<byte[]> answer = http.send(request(url, "application/octet-stream").build(), BodyHandlers.ofByteArray());
        if (answer.statusCode() == 302) {
            URI file = URI.create(answer.headers().firstValue("location").orElseThrow());
            answer = http.send(HttpRequest.newBuilder(file).timeout(Duration.ofSeconds(60)).build(), BodyHandlers.ofByteArray());
        }
        if (answer.statusCode() != 200) throw new IOException("download answered " + answer.statusCode());
        String actual = "sha256:" + HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(answer.body()));
        if (!actual.equals(wanted)) throw new IOException("download does not match its checksum");
        return answer.body();
    }

    private static void apply(byte[] jar) throws IOException, ReflectiveOperationException {
        LiveLoader loader = new LiveLoader(jar, Eclipse.class.getClassLoader());
        if (loader.needsRestart()) {
            result = "New build needs a reinstall";
            Eclipse.toast("This build changes the core. Install the new jar and restart.");
            return;
        }
        Live next = (Live) loader.loadClass("dev.eclipse.live.LiveMod").getConstructor().newInstance();
        Minecraft.getInstance().execute(() -> Eclipse.swap(next));
        result = "Up to date";
        Eclipse.toast("Live update applied.");
    }

    private static HttpRequest.Builder request(String url, String accept) {
        HttpRequest.Builder request = HttpRequest.newBuilder(URI.create(url)).timeout(Duration.ofSeconds(60)).header("Accept", accept).header("User-Agent", "eclipse-mod");
        if (!token().isEmpty()) request.header("Authorization", "Bearer " + token());
        return request;
    }
}
