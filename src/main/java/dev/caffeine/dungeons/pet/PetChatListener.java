package dev.caffeine.dungeons.pet;

import java.util.regex.Matcher;
import java.util.regex.Pattern;

public class PetChatListener {

    public static final PetChatListener INSTANCE = new PetChatListener();

    private static final Pattern LEVEL_UP_PATTERN =
            Pattern.compile("^Your\\s+.+?\\s+leveled up to level\\s+(\\d+)!$");

    private PetChatListener() {}

    public void onChatMessage(String rawText) {
        String plain = rawText.replaceAll("§[0-9a-fk-orA-FK-OR]", "").trim();
        Matcher m = LEVEL_UP_PATTERN.matcher(plain);
        if (!m.matches()) return;

        int newLevel = Integer.parseInt(m.group(1));
        PetTracker.getInstance().updateSelectedLevel(newLevel);
    }
}