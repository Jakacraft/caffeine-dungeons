package dev.caffeine.dungeons.config;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.reflect.TypeToken;
import dev.caffeine.dungeons.hud.HudPosition;

import java.io.IOException;
import java.lang.reflect.Type;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/**
 * Simple configuration for Caffeine Dungeons Mod.
 * Replaces DungeonConfig with a lightweight custom solution.
 * Uses Gson for JSON persistence.
 */
public class CaffeineConfig {

    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    private static final Type STRING_LIST_TYPE = new TypeToken<List<String>>(){}.getType();

    private static CaffeineConfig INSTANCE;
    private static Path CONFIG_FILE;

    // ==================== GENERAL ====================
    public RarityIndicator rarityIndicator = new RarityIndicator();

    // ==================== HUDS ====================
    public CooldownHud cooldownHud = new CooldownHud();
    public BuffHud buffHud = new BuffHud();
    public AccessoryHud accessoryHud = new AccessoryHud();
    public PickupHud pickupHud = new PickupHud();
    public SkillXpHud skillXpHud = new SkillXpHud();
    public VitalsHud vitalsHud = new VitalsHud();
    public PetHud petHud = new PetHud();
    public PetDisplayHud petDisplayHud = new PetDisplayHud();

    // ==================== ESSENCE HIGHLIGHT ====================
    public EssenceHighlight essenceHighlight = new EssenceHighlight();

    // ==================== DEVELOPER ====================
    public Developer developer = new Developer();

    // ==================== NESTED CLASSES ====================

    public static class RarityIndicator {
        public boolean enabled = true;
        public String style = "CIRCLE"; // CIRCLE, SQUARE, BORDER
        public int alpha = 50; // 10-100
    }

    public static class CooldownHud {
        public boolean enabled = true;
        public String style = "PANELS"; // PANELS, TEXT
        public HudPosition pos = new HudPosition();
    }

    public static class BuffHud {
        public boolean enabled = true;
        public String style = "PANELS"; // PANELS, TEXT
        public HudPosition pos = new HudPosition();
    }

    public static class AccessoryHud {
        public boolean enabled = true;
        public String style = "PANELS"; // PANELS, TEXT
        public HudPosition pos = new HudPosition();
    }

    public static class PickupHud {
        public boolean enabled = true;
        public String style = "PANELS"; // PANELS, TEXT
        public HudPosition pos = new HudPosition(0.7f);
    }

    public static class SkillXpHud {
        public boolean enabled = true;
        public String style = "PANELS"; // PANELS, TEXT
        public HudPosition pos = new HudPosition();
    }

    public static class VitalsHud {
        public VitalBar health = new VitalBar();
        public VitalBar mana = new VitalBar();
        public VitalBar defense = new VitalBar();
        public VitalBar speed = new VitalBar();
    }

    public static class VitalBar {
        public boolean enabled = true;
        public HudPosition pos = new HudPosition();
    }

    public static class PetHud {
        public boolean enabled = true;
        public String style = "PANELS"; // PANELS, TEXT
        public HudPosition pos = new HudPosition();
    }

    public static class PetDisplayHud {
        public boolean enabled = true;
        public String style = "PANELS"; // PANELS, TEXT
        public boolean showXpRing = true;
        public HudPosition pos = new HudPosition();
    }

    public static class EssenceHighlight {
        public boolean enabled = true;
        // Base64 encoded texture for the essence player head
        public String headTextureBase64 = "eyJ0ZXh0dXJlcyI6eyJTS0lOIjp7InVybCI6Imh0dHA6Ly90ZXh0dXJlcy5taW5lY3JhZnQubmV0L3RleHR1cmUvMjgwZDQ0Y2ExNWUzMDNhMTcxNGQ4ZDY4OGJjM2QwYzQ4NDhhZjQ4YmJlMTZiMzg4OTNlNjQyOThkZGNmZTEwZSJ9fX0=";
        // Essence skull UUIDs (from NBT int array: [I;672693450,-1872252911,1897564433,-1935801148])
        public List<String> essenceUuids = java.util.Arrays.asList(
            "280d44ca-15e3-03a1-714d-8d688bc3d0c4",
            "280d44ca-8e3c-fc11-711e-3d118a68bc3c"
        );
        // Blackberry purple default color (ARGB)
        public int color = 0xFF5C3A6E;
    }

    public static class Developer {
        public String backendUrl = "https://caffeine-dungeons.duckdns.org";
        public String backendAdminKey = "";
    }

    // ==================== PUBLIC API ====================

    public static void init(Path configDir) {
        CONFIG_FILE = configDir.resolve("caffeine_dungeons.json");
        load();
    }

    public static CaffeineConfig get() {
        if (INSTANCE == null) {
            INSTANCE = new CaffeineConfig();
        }
        return INSTANCE;
    }

    public static void load() {
        if (CONFIG_FILE == null) return;

        try {
            if (Files.exists(CONFIG_FILE)) {
                String json = Files.readString(CONFIG_FILE);
                INSTANCE = GSON.fromJson(json, CaffeineConfig.class);
                if (INSTANCE == null) INSTANCE = new CaffeineConfig();
            } else {
                INSTANCE = new CaffeineConfig();
                save(); // Create default config file
            }
        } catch (IOException e) {
            System.err.println("[Caffeine Dungeons] Failed to load config: " + e.getMessage());
            INSTANCE = new CaffeineConfig();
        }
    }

    public static void save() {
        if (CONFIG_FILE == null || INSTANCE == null) return;

        try {
            String json = GSON.toJson(INSTANCE);
            Files.writeString(CONFIG_FILE, json);
        } catch (IOException e) {
            System.err.println("[Caffeine Dungeons] Failed to save config: " + e.getMessage());
        }
    }

    public static void reset() {
        INSTANCE = new CaffeineConfig();
        save();
    }

    // ==================== CONVENIENCE METHODS (DungeonConfigManager API compat) ====================

    public static HudPosition cooldownHudPos() { return get().cooldownHud.pos; }
    public static String cooldownHudStyle() { return get().cooldownHud.style; }

    public static HudPosition buffHudPos() { return get().buffHud.pos; }
    public static String buffHudStyle() { return get().buffHud.style; }

    public static HudPosition accessoryHudPos() { return get().accessoryHud.pos; }
    public static String accessoryHudStyle() { return get().accessoryHud.style; }

    public static HudPosition pickupHudPos() { return get().pickupHud.pos; }
    public static String pickupHudStyle() { return get().pickupHud.style; }

    public static HudPosition skillXpHudPos() { return get().skillXpHud.pos; }
    public static String skillXpHudStyle() { return get().skillXpHud.style; }

    public static HudPosition vitalsHealthPos() { return get().vitalsHud.health.pos; }
    public static HudPosition vitalsManaPos() { return get().vitalsHud.mana.pos; }
    public static HudPosition vitalsDefensePos() { return get().vitalsHud.defense.pos; }
    public static HudPosition vitalsSpeedPos() { return get().vitalsHud.speed.pos; }

    public static HudPosition petHudPos() { return get().petHud.pos; }
    public static String petHudStyle() { return get().petHud.style; }

    public static HudPosition petDisplayHudPos() { return get().petDisplayHud.pos; }
    public static String petDisplayHudStyle() { return get().petDisplayHud.style; }

    // For GuiPositionEditor
    public static CaffeineConfig getConfig() { return get(); }

    // ==================== VALIDATION HELPERS ====================

    public static boolean isValidStyle(String style, String... validStyles) {
        for (String valid : validStyles) {
            if (valid.equalsIgnoreCase(style)) return true;
        }
        return false;
    }

    public static boolean isValidUuid(String uuid) {
        try {
            UUID.fromString(uuid);
            return true;
        } catch (IllegalArgumentException e) {
            return false;
        }
    }

    public static boolean isValidTextureUrl(String url) {
        return url.startsWith("http://textures.minecraft.net/texture/") ||
               url.startsWith("https://textures.minecraft.net/texture/");
    }

    public static List<UUID> parseUuids(List<String> uuids) {
        List<UUID> result = new ArrayList<>();
        for (String s : uuids) {
            try {
                result.add(UUID.fromString(s));
            } catch (IllegalArgumentException ignored) {}
        }
        return result;
    }
}