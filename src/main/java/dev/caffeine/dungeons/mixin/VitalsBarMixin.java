package dev.caffeine.dungeons.mixin;

import dev.caffeine.dungeons.config.CaffeineConfig;
import dev.caffeine.dungeons.vitals.VitalsTracker;
import net.minecraft.client.gui.Gui;
import net.minecraft.client.gui.GuiGraphics;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Gui.class)
public class VitalsBarMixin {

    @Inject(method = "renderPlayerHealth", at = @At("HEAD"), cancellable = true)
    private void onRenderPlayerHealth(GuiGraphics context, CallbackInfo ci) {
        CaffeineConfig config = CaffeineConfig.get();
        if (!config.vitalsHud.health.enabled || !config.vitalsHud.mana.enabled) return;
        if (VitalsTracker.INSTANCE.getHealth() == null) return;
        if (VitalsTracker.INSTANCE.getMana() == null) return;
        if (VitalsTracker.INSTANCE.isStale(System.currentTimeMillis())) return;
        ci.cancel();
    }
}