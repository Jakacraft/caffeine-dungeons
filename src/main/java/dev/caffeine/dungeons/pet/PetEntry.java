package dev.caffeine.dungeons.pet;

import java.util.Comparator;

public record PetEntry(String id, String name, PetRarity maxRarity) {

    public static final Comparator<PetEntry> SORT_ORDER =
            Comparator.comparingInt((PetEntry e) -> e.maxRarity().ordinal())
                    .thenComparing(e -> e.name().toLowerCase());
}