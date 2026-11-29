package dev.caffeine.dungeons.essence;

import dev.caffeine.dungeons.config.CaffeineConfig;
import net.minecraft.world.level.block.entity.SkullBlockEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.world.phys.Vec3;

import com.mojang.authlib.properties.Property;
import java.util.Base64;
import java.util.Collection;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.Map;
import java.util.Optional;

public class EssenceDetector {
    public static volatile net.minecraft.core.BlockPos lastDetectedSkullPos = null;
    public static final Map<net.minecraft.core.BlockPos, Long> detectedSkulls = new ConcurrentHashMap<>();
    public static boolean checkAndTrackEssenceSkull(SkullBlockEntity blockEntity, net.minecraft.core.BlockPos pos) {
        if (!CaffeineConfig.get().essenceHighlight.enabled) {
            return false;
        }

        boolean isEssence = isEssenceSkull(blockEntity);
        if (isEssence) {
            lastDetectedSkullPos = pos;
            detectedSkulls.put(pos, System.currentTimeMillis());
            System.out.println("[EssenceDetector] Essence skull detected at " + pos);
        }
        return isEssence;
    }

    public static boolean isEssenceSkull(SkullBlockEntity blockEntity) {
        Object profileComponent = blockEntity.getOwnerProfile();
        if (profileComponent == null) {
            return false;
        }

        try {
            Object profile = extractGameProfile(profileComponent);
            if (profile == null) {
                return false;
            }
            UUID skullUuid = extractUuid(profile);
            if (skullUuid != null) {
                List<UUID> configuredUuids = CaffeineConfig.parseUuids(
                    CaffeineConfig.get().essenceHighlight.essenceUuids
                );
                if (configuredUuids.contains(skullUuid)) {
                    return true;
                }
            }
            String textureUrl = extractTextureUrl(profile);
            if (textureUrl != null) {
                String configuredUrl = extractTextureUrlFromBase64(
                    CaffeineConfig.get().essenceHighlight.headTextureBase64
                );
                if (textureUrl.equals(configuredUrl)) {
                    return true;
                }
            }
            return false;
        } catch (Exception e) {
            e.printStackTrace();
            return false;
        }
    }

    private static Object extractGameProfile(Object profileComponent) {
        // Try all declared fields
        for (java.lang.reflect.Field f : profileComponent.getClass().getDeclaredFields()) {
            f.setAccessible(true);
            try {
                Object val = f.get(profileComponent);
                if (val != null && val.getClass().getSimpleName().contains("GameProfile")) {
                    return val;
                }
            } catch (Exception ignored) {}
        }
        String[] fieldNames = {"profile", "gameProfile", "owner", "profileComponent"};
        for (String fieldName : fieldNames) {
            try {
                java.lang.reflect.Field f = profileComponent.getClass().getDeclaredField(fieldName);
                f.setAccessible(true);
                Object val = f.get(profileComponent);
                if (val != null && val.getClass().getSimpleName().contains("GameProfile")) {
                    return val;
                }
            } catch (Exception ignored) {}
        }
        return null;
    }

    private static UUID extractUuid(Object profile) {
        try {
            java.lang.reflect.Method getIdMethod = profile.getClass().getDeclaredMethod("id");
            getIdMethod.setAccessible(true);
            Object result = getIdMethod.invoke(profile);
            if (result instanceof UUID) {
                return (UUID) result;
            }
        } catch (NoSuchMethodException | IllegalAccessException | java.lang.reflect.InvocationTargetException ignored) {}
        try {
            java.lang.reflect.Field idField = profile.getClass().getDeclaredField("id");
            idField.setAccessible(true);
            Object result = idField.get(profile);
            if (result instanceof UUID) {
                return (UUID) result;
            }
        } catch (Exception ignored) {}

        return null;
    }

    private static String extractTextureUrl(Object profile) {
        Object propertyMap = null;
        try {
            java.lang.reflect.Method getPropertiesMethod = profile.getClass().getDeclaredMethod("properties");
            getPropertiesMethod.setAccessible(true);
            Object result = getPropertiesMethod.invoke(profile);
            if (result != null) {
                propertyMap = result;
            }
        } catch (NoSuchMethodException | IllegalAccessException | java.lang.reflect.InvocationTargetException ignored) {}

        if (propertyMap == null) {
            try {
                java.lang.reflect.Field propField = profile.getClass().getDeclaredField("properties");
                propField.setAccessible(true);
                Object result = propField.get(profile);
                if (result != null) {
                    propertyMap = result;
                }
            } catch (Exception ignored) {}
        }

        if (propertyMap == null) {
            return null;
        }
        Object textureProperty = getTextureProperty(propertyMap);
        if (textureProperty == null) return null;

        String base64Texture = getPropertyValue(textureProperty);
        if (base64Texture == null) {
            return null;
        }
        return extractTextureUrlFromBase64(base64Texture);
    }

    private static Object getTextureProperty(Object propertyMap) {
        Object multimap = null;
        try {
            java.lang.reflect.Method delegateMethod = propertyMap.getClass().getDeclaredMethod("delegate");
            delegateMethod.setAccessible(true);
            multimap = delegateMethod.invoke(propertyMap);
        } catch (Exception ignored) {}
        if (multimap != null) {
            try {
                java.lang.reflect.Method getMethod = multimap.getClass().getDeclaredMethod("get", Object.class);
                getMethod.setAccessible(true);
                Object result = getMethod.invoke(multimap, "textures");
                if (result != null) {
                    Collection<?> coll = (Collection<?>) result;
                    if (!coll.isEmpty()) {
                        return coll.iterator().next();
                    }
                }
            } catch (Exception ignored) {}
        }
        String[] getMethodNames = {"get", "getProperty", "getValue"};
        for (String methodName : getMethodNames) {
            try {
                java.lang.reflect.Method getPropertyMethod = propertyMap.getClass().getDeclaredMethod(methodName, String.class);
                getPropertyMethod.setAccessible(true);
                Object result = getPropertyMethod.invoke(propertyMap, "textures");
                if (result != null) {
                    if (result instanceof Collection) {
                        Collection<?> coll = (Collection<?>) result;
                        if (!coll.isEmpty()) {
                            return coll.iterator().next();
                        }
                    } else {
                        return result;
                    }
                }
            } catch (Exception ignored) {}
        }
        return null;
    }
    private static String getPropertyValue(Object textureProperty) {
        String[] valueMethodNames = {"getValue", "value"};
        for (String methodName : valueMethodNames) {
            try {
                java.lang.reflect.Method getValueMethod = textureProperty.getClass().getDeclaredMethod(methodName);
                getValueMethod.setAccessible(true);
                Object result = getValueMethod.invoke(textureProperty);
                if (result instanceof String) {
                    return (String) result;
                }
            } catch (Exception ignored) {}
        }
        return null;
    }
    public static String extractTextureUrlFromBase64(String base64) {
        try {
            byte[] decoded = Base64.getDecoder().decode(base64);
            String json = new String(decoded, java.nio.charset.StandardCharsets.UTF_8);

            int skinIndex = json.indexOf("\"SKIN\"");
            if (skinIndex == -1) return null;

            int urlIndex = json.indexOf("\"url\":\"", skinIndex);
            if (urlIndex == -1) return null;

            urlIndex += 7;
            int endIndex = json.indexOf("\"", urlIndex);
            if (endIndex == -1) return null;

            return json.substring(urlIndex, endIndex);
        } catch (Exception e) {
            return null;
        }
    }
    public static void cleanupOldSkulls() {
        long now = System.currentTimeMillis();
        detectedSkulls.entrySet().removeIf(entry -> now - entry.getValue() > 60000);
    }
    public static Optional<net.minecraft.core.BlockPos> getLastDetectedSkullPos() {
        return Optional.ofNullable(lastDetectedSkullPos);
    }
    public static Map<net.minecraft.core.BlockPos, Long> getDetectedSkulls() {
        return detectedSkulls;
    }
    public static void clear() {
        detectedSkulls.clear();
        lastDetectedSkullPos = null;
    }
    public static void onEssenceSkullDetected(net.minecraft.core.BlockPos pos) {
        lastDetectedSkullPos = pos;
        detectedSkulls.put(pos, System.currentTimeMillis());
    }
}