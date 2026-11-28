package dev.caffeine.dungeons.realtime;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import dev.caffeine.dungeons.config.CaffeineConfig;

import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;

public class RealtimeSender {

    private static final HttpClient http = HttpClient.newHttpClient();

    public static CompletableFuture<Optional<UUID>> resolveUuidByUsername(String username) {
        String base = CaffeineConfig.get().developer.backendUrl.trim();
        if (base.isEmpty()) return CompletableFuture.completedFuture(Optional.empty());
        base = base.endsWith("/")
                ? base.substring(0, base.length() - 1)
                : base;
        String encoded = URLEncoder.encode(username, StandardCharsets.UTF_8);
        String url = base + "/rest/players?username=eq." + encoded + "&select=uuid&limit=1";

        HttpRequest request = HttpRequest.newBuilder()
                .uri(URI.create(url))
                .GET()
                .build();

        return http.sendAsync(request, HttpResponse.BodyHandlers.ofString()).thenApply(response -> {
            if (response.statusCode() / 100 != 2) return Optional.<UUID>empty();
            JsonArray rows = JsonParser.parseString(response.body()).getAsJsonArray();
            if (rows.isEmpty()) return Optional.<UUID>empty();
            return Optional.of(UUID.fromString(rows.get(0).getAsJsonObject().get("uuid").getAsString()));
        });
    }

    public static void sendToPlayer(UUID targetUuid, String type, JsonObject data) {
        RealtimeClient.getInstance().publish(targetUuid, type, data);
    }
}