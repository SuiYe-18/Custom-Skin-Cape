package com.suiyetr.customskincape.client.online;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.mojang.logging.LogUtils;
import net.minecraft.client.Minecraft;
import org.slf4j.Logger;

import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.Base64;
import java.util.concurrent.CompletableFuture;
import java.util.function.Consumer;

/**
 * Downloads a skin (and cape when available) by player name, from either the
 * official Mojang profile service or LittleSkin's CustomSkinLoader endpoint.
 */
public final class OnlineSkinFetcher {

    private static final Logger LOGGER = LogUtils.getLogger();
    private static final HttpClient CLIENT = HttpClient.newBuilder()
            .followRedirects(HttpClient.Redirect.NORMAL)
            .connectTimeout(Duration.ofSeconds(10))
            .build();

    private OnlineSkinFetcher() {
    }

    public enum Source {
        MOJANG("Mojang"),
        LITTLESKIN("LittleSkin");

        private final String label;

        Source(String label) {
            this.label = label;
        }

        public String label() {
            return label;
        }

        public Source next() {
            return this == MOJANG ? LITTLESKIN : MOJANG;
        }
    }

    public record Result(String name, byte[] skin, byte[] cape, String model) {
    }

    public static void fetch(String name, Source source,
                             Consumer<Result> onSuccess, Consumer<String> onError) {
        CompletableFuture.runAsync(() -> {
            try {
                Result result = source == Source.MOJANG ? fetchMojang(name) : fetchLittleSkin(name);
                Minecraft.getInstance().execute(() -> onSuccess.accept(result));
            } catch (Throwable t) {
                LOGGER.warn("Online skin fetch failed for {} via {}", name, source, t);
                String message = t.getMessage() == null ? t.getClass().getSimpleName() : t.getMessage();
                Minecraft.getInstance().execute(() -> onError.accept(message));
            }
        });
    }

    private static Result fetchLittleSkin(String name) throws Exception {
        String body = get("https://littleskin.cn/csl/" + name + ".json").trim();
        if (!body.startsWith("{")) {
            throw new IllegalStateException("No profile found for " + name);
        }
        JsonObject root = JsonParser.parseString(body).getAsJsonObject();
        JsonObject textures = root.has("textures") ? root.getAsJsonObject("textures") : new JsonObject();
        String skinUrl = firstUrl(textures, "skin", "SKIN");
        String capeUrl = firstUrl(textures, "cape", "CAPE");
        if (skinUrl == null) {
            throw new IllegalStateException("No skin texture for " + name);
        }
        String model = root.has("model") ? root.get("model").getAsString() : "classic";
        return new Result(name, getBytes(skinUrl),
                capeUrl == null ? null : getBytes(capeUrl), model);
    }

    private static Result fetchMojang(String name) throws Exception {
        String profile = get("https://api.mojang.com/users/profiles/minecraft/" + name);
        JsonObject profileJson = JsonParser.parseString(profile).getAsJsonObject();
        String id = profileJson.get("id").getAsString();
        String session = get("https://sessionserver.mojang.com/session/minecraft/profile/" + id);
        JsonObject root = JsonParser.parseString(session).getAsJsonObject();
        String encoded = null;
        for (var element : root.getAsJsonArray("properties")) {
            JsonObject property = element.getAsJsonObject();
            if ("textures".equals(property.get("name").getAsString())) {
                encoded = property.get("value").getAsString();
                break;
            }
        }
        if (encoded == null) {
            throw new IllegalStateException("No textures for " + name);
        }
        JsonObject decoded = JsonParser.parseString(
                new String(Base64.getDecoder().decode(encoded), StandardCharsets.UTF_8)).getAsJsonObject();
        JsonObject textures = decoded.getAsJsonObject("textures");
        String skinUrl = firstUrl(textures, "SKIN", "skin");
        String capeUrl = firstUrl(textures, "CAPE", "cape");
        String model = "classic";
        if (textures.has("SKIN")) {
            JsonObject skin = textures.getAsJsonObject("SKIN");
            if (skin.has("metadata")) {
                JsonObject metadata = skin.getAsJsonObject("metadata");
                if (metadata.has("model")) {
                    model = metadata.get("model").getAsString();
                }
            }
        }
        if (skinUrl == null) {
            throw new IllegalStateException("No skin texture for " + name);
        }
        return new Result(name, getBytes(skinUrl),
                capeUrl == null ? null : getBytes(capeUrl), model);
    }

    private static String firstUrl(JsonObject textures, String... keys) {
        for (String key : keys) {
            if (textures.has(key) && textures.get(key).isJsonObject()) {
                JsonObject node = textures.getAsJsonObject(key);
                if (node.has("url")) {
                    return node.get("url").getAsString();
                }
            }
        }
        return null;
    }

    private static String get(String url) throws Exception {
        HttpResponse<String> response = CLIENT.send(
                HttpRequest.newBuilder(URI.create(url))
                        .header("User-Agent", "CustomSkinCape/1.0.0")
                        .timeout(Duration.ofSeconds(15))
                        .GET().build(),
                HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8));
        if (response.statusCode() / 100 != 2) {
            throw new IllegalStateException("HTTP " + response.statusCode());
        }
        return response.body();
    }

    private static byte[] getBytes(String url) throws Exception {
        HttpResponse<InputStream> response = CLIENT.send(
                HttpRequest.newBuilder(URI.create(url))
                        .header("User-Agent", "CustomSkinCape/1.0.0")
                        .timeout(Duration.ofSeconds(20))
                        .GET().build(),
                HttpResponse.BodyHandlers.ofInputStream());
        if (response.statusCode() / 100 != 2) {
            throw new IllegalStateException("HTTP " + response.statusCode());
        }
        try (InputStream in = response.body(); ByteArrayOutputStream out = new ByteArrayOutputStream()) {
            byte[] buffer = new byte[8192];
            int read;
            while ((read = in.read(buffer)) > 0) {
                out.write(buffer, 0, read);
                if (out.size() > 64 * 1024) {
                    throw new IllegalStateException("File is too large. Maximum size is 32 KB.");
                }
            }
            return out.toByteArray();
        }
    }
}
