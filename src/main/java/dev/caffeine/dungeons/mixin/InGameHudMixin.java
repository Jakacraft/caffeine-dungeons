package dev.caffeine.dungeons.mixin;

import dev.caffeine.dungeons.hud.RarityHudRenderer;
import net.minecraft.client.gui.Gui;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.DeltaTracker;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Gui.class)
public class InGameHudMixin {

    @Inject(
            method = "renderHotbarItem",
            at = @At("HEAD")
    )
    private void onRenderHotbarItemPre(GuiGraphics context, int x, int y,
                                       DeltaTracker tickCounter, Player player,
                                       ItemStack stack, int seed, CallbackInfo ci) {
        RarityHudRenderer.renderSlotIndicator(context, x, y, stack);
    }
}