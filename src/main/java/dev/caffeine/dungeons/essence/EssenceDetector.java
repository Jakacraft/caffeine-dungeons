package dev.caffeine.dungeons.essence;

import dev.caffeine.dungeons.config.CaffeineConfig;
import net.minecraft.world.level.block.entity.SkullBlockEntity;
import com.mojang.authlib.properties.Property;
import java.util.Base64;
import java.util.Collection;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.Map;
import java.util.Optional;
import com.mojang.authlib.GameProfile;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.ResolvableProfile;

public class EssenceDetector {
        private static final long EXPIRY_MS = 60000;

    public static volatile net.minecraft.core.BlockPos lastDetectedSkullPos = null;
    public static final Map<net.minecraft.core.BlockPos, Long> detectedSkulls = new ConcurrentHashMap<>();

    private static final Map<net.minecraft.core.BlockPos, Long> firstDetected = new ConcurrentHashMap<>();

    private static final Map<net.minecraft.core.BlockPos, String> skullOwners = new ConcurrentHashMap<>();

    private static final Set<String> suppressedOwners = ConcurrentHashMap.newKeySet();

    public static boolean checkAndTrackEssenceSkull(SkullBlockEntity blockEntity, net.minecraft.core.BlockPos pos) {
        if (!CaffeineConfig.get().essenceHighlight.enabled) {
            return false;
        }

        boolean isEssence = isEssenceSkull(blockEntity);
        if (isEssence) {
            String owner = ownerNameOf(blockEntity);
            if (owner != null && suppressedOwners.contains(owner)) {
                detectedSkulls.remove(pos);
                skullOwners.remove(pos);
                firstDetected.remove(pos);
                return false;
            }

            lastDetectedSkullPos = pos;
            detectedSkulls.put(pos, System.currentTimeMillis());
            firstDetected.putIfAbsent(pos, System.currentTimeMillis());
            skullOwners.put(pos, owner);
        }
        return isEssence;
    }

    public static void forgetSkull(net.minecraft.core.BlockPos pos) {
        detectedSkulls.remove(pos);
        skullOwners.remove(pos);
        firstDetected.remove(pos);
    }

    private static String ownerNameOf(SkullBlockEntity blockEntity) {
        ResolvableProfile resolvable = blockEntity.getOwnerProfile();
        if (resolvable == null) return null;
        GameProfile profile = resolvable.partialProfile();
        return profile != null ? profile.name() : null;
    }

    private static int debugCount = 0;

    public static boolean isEssenceSkull(SkullBlockEntity blockEntity) {
        ResolvableProfile resolvable = blockEntity.getOwnerProfile();
        if (resolvable == null) return false;

        GameProfile profile = resolvable.partialProfile();
        if (profile == null) return false;

        CaffeineConfig.EssenceHighlight cfg = CaffeineConfig.get().essenceHighlight;

        UUID skullUuid = profile.id();
        if (skullUuid != null && CaffeineConfig.parseUuids(cfg.essenceUuids).contains(skullUuid)) {
            return true;
        }

        String configuredUrl = extractTextureUrlFromBase64(cfg.headTextureBase64);
        if (configuredUrl == null) return false;
        for (Property property : profile.properties().get("textures")) {
            if (configuredUrl.equals(extractTextureUrlFromBase64(property.value()))) {
                return true;
            }
        }
        return false;
    }

    private static Object extractGameProfile(Object profileComponent) {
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
        detectedSkulls.keySet().removeIf(pos -> {
            long first = firstDetected.getOrDefault(pos, now);
            return now - first > EXPIRY_MS;
        });
        skullOwners.keySet().removeIf(pos -> !detectedSkulls.containsKey(pos));
        firstDetected.keySet().removeIf(pos -> !detectedSkulls.containsKey(pos));
    }

    public static void touch(net.minecraft.core.BlockPos pos, long now) {
        detectedSkulls.computeIfPresent(pos, (k, v) -> now);
    }

    public static Optional<net.minecraft.core.BlockPos> getLastDetectedSkullPos() {
        return Optional.ofNullable(lastDetectedSkullPos);
    }
    public static Map<net.minecraft.core.BlockPos, Long> getDetectedSkulls() {
        return detectedSkulls;
    }
    public static void clear() {
        detectedSkulls.clear();
        skullOwners.clear();
        firstDetected.clear();
        suppressedOwners.clear();
        lastDetectedSkullPos = null;
    }

    public static void removeUsed(String ownerName) {
        if (ownerName == null) {
            clear();
            return;
        }
        suppressedOwners.add(ownerName);
        detectedSkulls.entrySet().removeIf(e -> ownerName.equals(skullOwners.get(e.getKey())));
        skullOwners.entrySet().removeIf(e -> ownerName.equals(e.getValue()));
        firstDetected.keySet().removeIf(pos -> !detectedSkulls.containsKey(pos));
    }

    public static String skullOwnerNameOf(ItemStack stack) {
        ResolvableProfile profile = stack.get(DataComponents.PROFILE);
        return profile != null ? profile.name().orElse(null) : null;
    }

    public static void onEssenceSkullDetected(net.minecraft.core.BlockPos pos) {
        lastDetectedSkullPos = pos;
        detectedSkulls.put(pos, System.currentTimeMillis());
        firstDetected.putIfAbsent(pos, System.currentTimeMillis());
    }
}
