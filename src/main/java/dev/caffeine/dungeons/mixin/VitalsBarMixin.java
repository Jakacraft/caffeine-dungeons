package dev.caffeine.dungeons.mixin;

import dev.caffeine.dungeons.config.CaffeineConfig;
import dev.caffeine.dungeons.vitals.VitalsTracker;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.hud.InGameHud;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(InGameHud.class)
public class VitalsBarMixin {

    @Inject(method = "renderStatusBars", at = @At("HEAD"), cancellable = true)
    private void onRenderStatusBars(DrawContext context, CallbackInfo ci) {
        if (!CaffeineConfig.get().vitalsHud.health.enabled || !CaffeineConfig.get().vitalsHud.mana.enabled) return;
        if (VitalsTracker.INSTANCE.getHealth() == null) return;
        if (VitalsTracker.INSTANCE.getMana() == null) return;
        if (VitalsTracker.INSTANCE.isStale(System.currentTimeMillis())) return;
        ci.cancel();
    }
}