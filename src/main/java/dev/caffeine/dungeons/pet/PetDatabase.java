package dev.caffeine.dungeons.pet;

import com.google.gson.*;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.net.URI;
import java.net.http.*;
import java.util.*;

public class PetDatabase {
    private static final Logger LOGGER =
            LoggerFactory.getLogger("CaffeineDungeons/PetDatabase");
    private static final String URL =
            "https://raw.githubusercontent.com/Jakacraft/caffeine-dungeons-data/main/pets.json";
    private static final Gson GSON = new Gson();

    private static final PetDatabase INSTANCE = new PetDatabase();

    public static PetDatabase getInstance() {
        return INSTANCE;
    }

    private final HttpClient http = HttpClient.newHttpClient();
    private volatile List<PetEntry> masterList = List.of();
    private volatile Map<String, PetEntry> byId = Map.of();

    private PetDatabase() {
    }

    public List<PetEntry> getMasterList() {
        return masterList;
    }

    public PetEntry getById(String id) {
        return byId.get(id);
    }

    public void fetch() {
        http.sendAsync(
                HttpRequest.newBuilder().uri(URI.create(URL)).GET().build(),
                HttpResponse.BodyHandlers.ofString()
        ).thenAccept(r -> {
            if (r.statusCode() != 200) {
                LOGGER.warn("[CDM] pets.json fetch failed: HTTP {}", r.statusCode());
                return;
            }
            try {
                JsonArray arr = GSON.fromJson(r.body(), JsonArray.class);
                List<PetEntry> list = new ArrayList<>();
                Map<String, PetEntry> map = new HashMap<>();
                for (var el : arr) {
                    JsonObject obj = el.getAsJsonObject();
                    String id = obj.get("id").getAsString();
                    String name = obj.get("name").getAsString();
                    PetRarity maxRarity = PetRarity.fromString(obj.get("maxRarity").getAsString());
                    PetEntry entry = new PetEntry(id, name, maxRarity);
                    list.add(entry);
                    map.put(id, entry);
                }
                list.sort(PetEntry.SORT_ORDER);
                masterList = Collections.unmodifiableList(list);
                byId = Collections.unmodifiableMap(map);
                PetTracker.getInstance().setDirty();
                LOGGER.info("[CDM] Loaded {} pets.", list.size());
            } catch (Exception e) {
                LOGGER.error("[CDM] Failed to parse pets.json", e);
            }
        }).exceptionally(e -> {
            LOGGER.error("[CDM] Failed to fetch pets.json", e);
            return null;
        });
    }
}