package dev.caffeine.dungeons.mixin;

import dev.caffeine.dungeons.tooltip.TooltipTracker;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.tooltip.TooltipRenderUtil;
import net.minecraft.resources.Identifier;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(TooltipRenderUtil.class)
public class TooltipBackgroundRendererMixin {

    @Inject(method = "renderTooltipBackground", at = @At("HEAD"))
    private static void captureTooltipBounds(GuiGraphics context, int x, int y,
                                             int width, int height,
                                             Identifier texture, CallbackInfo ci) {
        int padding = 4;
        TooltipTracker.set(x - padding, y - padding, width + padding * 2, height + padding * 2);
    }
}