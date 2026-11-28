package dev.caffeine.dungeons.buff;

import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.PlayerInfo;
import net.minecraft.network.chat.Component;

import java.util.HashSet;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public class BoosterTablistReader {

    private static final Pattern BOOSTER_LINE =
            Pattern.compile("^.*?([A-Za-z][A-Za-z ]*?)\\s+Booster:\\s*(ACTIVE|INACTIVE)\\s*$");

    private BoosterTablistReader() {}

    public static void tick() {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || mc.player.connection == null) return;

        Set<String> active = new HashSet<>();
        for (PlayerInfo entry : mc.player.connection.getOnlinePlayers()) {
            com.mojang.authlib.GameProfile profile = entry.getProfile();
            if (profile == null) continue;
            Component displayName = Component.literal(profile.name());
            if (displayName == null) continue;

            Matcher m = BOOSTER_LINE.matcher(displayName.getString());
            if (m.matches() && "ACTIVE".equals(m.group(2))) {
                active.add(m.group(1).trim());
            }
        }
        BuffTracker.getInstance().setActiveBoosterNames(active);
    }
}