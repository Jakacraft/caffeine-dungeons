package dev.caffeine.dungeons.pet;

import net.minecraft.component.DataComponentTypes;
import net.minecraft.component.type.LoreComponent;
import net.minecraft.component.type.NbtComponent;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.text.Text;

import java.util.*;
import java.util.concurrent.CopyOnWriteArraySet;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public class PetTracker {
    private static final long BAG_PAGE_GRACE_MS = 500L;
    private static final int DEFAULT_MAX_LEVEL = 100;

    private static final Pattern PROGRESS_PATTERN = Pattern.compile("\\((\\d+)%\\)");

    private static final PetTracker INSTANCE = new PetTracker();

    public static PetTracker getInstance() {
        return INSTANCE;
    }

    public record SelectedPet(String id, PetRarity rarity, int level, int maxLevel,
                              float exp, int progressPercent, ItemStack iconStack) {}

    private final Set<String> foundIds = new CopyOnWriteArraySet<>();
    private final Set<String> hiddenIds = new CopyOnWriteArraySet<>();
    private volatile List<PetEntry> missingList = List.of();
    private volatile boolean dirty = false;
    private volatile boolean inBagSession = false;
    private volatile long lastBagTime = 0L;
    private volatile SelectedPet selected = null;

    private PetTracker() {
    }

    public void tickInBag() {
        long now = System.currentTimeMillis();
        if (!inBagSession) {
            foundIds.clear();
            dirty = true;
            inBagSession = true;
            PetHudRenderer.resetScroll();
        }
        lastBagTime = now;
    }

    public void tickOutOfBag() {
        if (inBagSession && System.currentTimeMillis() - lastBagTime > BAG_PAGE_GRACE_MS) {
            inBagSession = false;
        }
    }

    public void scanSlot(ItemStack stack) {
        NbtComponent customData = stack.get(DataComponentTypes.CUSTOM_DATA);
        if (customData == null) return;

        NbtCompound nbt = customData.copyNbt();
        if (!nbt.contains("pet")) return;

        String id = nbt.getString("id").orElse("");
        if (id.isBlank()) return;

        NbtCompound petNbt = nbt.getCompound("pet").orElse(new NbtCompound());
        int level = petNbt.getInt("level").orElse(0);
        int maxLevel = petNbt.getInt("max_level").orElse(DEFAULT_MAX_LEVEL);
        float exp = petNbt.getFloat("exp").orElse(0.0f);
        PetRarity rarity = PetRarity.fromString(nbt.getString("rarity").orElse(""));

        boolean selectedLine = false;
        int progressPercent = -1;
        LoreComponent lore = stack.get(DataComponentTypes.LORE);
        if (lore != null) {
            for (Text line : lore.lines()) {
                String plain = line.getString().replaceAll("§[0-9a-fk-orA-FK-OR]", "").trim();
                if (plain.replace("!", "").trim().equalsIgnoreCase("Selected")) {
                    selectedLine = true;
                }
                Matcher progressM = PROGRESS_PATTERN.matcher(plain);
                if (progressM.find()) {
                    progressPercent = Integer.parseInt(progressM.group(1));
                }
            }
        }
        if (progressPercent == -1) progressPercent = 0;

        markSeen(id, rarity);
        if (selectedLine) setSelected(id, rarity, level, maxLevel, exp, progressPercent, stack.copy());
    }

    private void markSeen(String id, PetRarity rarity) {
        PetEntry master = PetDatabase.getInstance().getById(id);
        if (master != null && rarity == master.maxRarity()) {
            if (foundIds.add(id)) dirty = true;
        }
    }

    private void setSelected(String id, PetRarity rarity, int level, int maxLevel,
                             float exp, int progressPercent, ItemStack iconStack) {
        this.selected = new SelectedPet(id, rarity, level, maxLevel, exp, progressPercent, iconStack);
    }

    public void updateSelectedLevel(int newLevel) {
        SelectedPet cur = this.selected;
        if (cur == null) return;
        this.selected = new SelectedPet(cur.id(), cur.rarity(), newLevel, cur.maxLevel(),
                cur.exp(), cur.progressPercent(), cur.iconStack());
    }

    public SelectedPet getSelected() {
        return selected;
    }

    public void hide(String id) {
        if (hiddenIds.add(id)) dirty = true;
    }

    public boolean isHidden(String id) {
        return hiddenIds.contains(id);
    }

    public void unhideAll() {
        if (!hiddenIds.isEmpty()) {
            hiddenIds.clear();
            dirty = true;
        }
    }

    public void setDirty() {
        dirty = true;
    }

    public List<PetEntry> getMissing() {
        if (dirty) recompute();
        return missingList;
    }

    public boolean isInBagSession() {
        return inBagSession;
    }

    public int hiddenCount() {
        return hiddenIds.size();
    }

    public void clear() {
        foundIds.clear();
        hiddenIds.clear();
        missingList = List.of();
        inBagSession = false;
        lastBagTime = 0L;
        dirty = false;
        selected = null;
    }

    private void recompute() {
        List<PetEntry> master = PetDatabase.getInstance().getMasterList();
        List<PetEntry> missing = new ArrayList<>();
        for (PetEntry e : master) {
            if (!foundIds.contains(e.id()) && !hiddenIds.contains(e.id())) missing.add(e);
        }
        missingList = Collections.unmodifiableList(missing);
        dirty = false;
    }
}