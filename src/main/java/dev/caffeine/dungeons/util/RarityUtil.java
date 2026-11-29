package dev.caffeine.dungeons.util;

import net.minecraft.world.item.ItemStack;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.TextColor;
import net.minecraft.core.component.DataComponents;

import java.util.List;
import java.util.Optional;

/**
 * Extracts a rarity colour from an ItemStack by inspecting:
 *  1. The item's display name colour (primary signal)
 *  2. A lore line whose first styled character carries a colour (fallback)
 *
 * Returns -1 if no colour could be determined (i.e. the slot is empty or
 * the name uses the default white/no-colour style).
 */
public final class RarityUtil {

    private RarityUtil() {}

    /**
     * Returns the ARGB-packed rarity colour for the given stack, or -1 if none.
     * Alpha is always 0xFF (fully opaque) — callers dim it when drawing.
     */
    public static int getRarityColor(ItemStack stack) {
        if (stack.isEmpty()) return -1;

        // --- 1. Item name colour ---
        int nameColor = extractColor(stack.getHoverName());
        if (nameColor != -1) return nameColor;

        // --- 2. First lore line colour ---
        var lore = stack.get(DataComponents.LORE);
        if (lore != null) {
            for (Component line : lore.lines()) {
                int loreColor = extractColor(line);
                if (loreColor != -1) return loreColor;
            }
        }

        return -1;
    }

    private static int extractColor(Component text) {
        int result = colorFromText(text);
        for (Component sibling : text.getSiblings()) {
            int sc = extractColor(sibling);
            if (sc != -1) result = sc;
        }
        return result;
    }

    private static int colorFromText(Component text) {
        TextColor tc = text.getStyle().getColor();
        if (tc == null) return -1;
        int rgb = tc.getValue();
        if (rgb == 0xFFFFFF) return -1;
        return 0xFF000000 | rgb;
    }
}