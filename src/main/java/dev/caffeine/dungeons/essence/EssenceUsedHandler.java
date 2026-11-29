package dev.caffeine.dungeons.essence;

import net.fabricmc.fabric.api.event.player.UseBlockCallback;
import net.fabricmc.fabric.api.event.player.UseItemCallback;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

public final class EssenceUsedHandler {

    private static final String ESSENCE_ITEM_NAME = "Dungeon Essence";

    private EssenceUsedHandler() {}

    public static void register() {
        UseItemCallback.EVENT.register(EssenceUsedHandler::onUseItem);
        UseBlockCallback.EVENT.register(EssenceUsedHandler::onUseBlock);
    }

    private static InteractionResult onUseItem(Player player, Level level, InteractionHand hand) {
        return handleUse(player, level, hand);
    }

    private static InteractionResult onUseBlock(Player player, Level level, InteractionHand hand,
                                                net.minecraft.world.phys.BlockHitResult hitResult) {
        return handleUse(player, level, hand);
    }

    private static InteractionResult handleUse(Player player, Level level, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);

        if (level.isClientSide() && !EssenceDetector.getDetectedSkulls().isEmpty()) {
            String displayName = stack.getHoverName().getString();

            if (isEssenceItem(stack)) {
                String ownerName = EssenceDetector.skullOwnerNameOf(stack);
                EssenceDetector.removeUsed(ownerName);
            } else {
            }
        }

        return InteractionResult.PASS;
    }

    private static boolean isEssenceItem(ItemStack stack) {
        if (stack == null || stack.isEmpty()) return false;

        String name = stack.getHoverName().getString().replaceAll("\\s+", " ").trim();
        return ESSENCE_ITEM_NAME.equalsIgnoreCase(name);
    }
}
