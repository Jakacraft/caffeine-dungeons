package dev.caffeine.dungeons.mixin;

import dev.caffeine.dungeons.CaffeineDungeons;
import dev.caffeine.dungeons.config.CaffeineConfig;
import dev.caffeine.dungeons.essence.EssenceDetector;
import net.minecraft.client.renderer.blockentity.SkullBlockRenderer;
import net.minecraft.client.renderer.blockentity.state.SkullBlockRenderState;
import net.minecraft.client.renderer.feature.ModelFeatureRenderer;
import net.minecraft.world.level.block.entity.SkullBlockEntity;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(SkullBlockRenderer.class)
public class PlayerHeadBlockEntityRendererMixin {
    private static boolean hookLogged = false;

    @Inject(method = "extractRenderState", at = @At("HEAD"))
    private void onExtract(SkullBlockEntity blockEntity, SkullBlockRenderState state,
                           float partialTick, Vec3 cameraPos,
                           ModelFeatureRenderer.CrumblingOverlay crumbling,
                           CallbackInfo ci) {
        if (!CaffeineConfig.get().essenceHighlight.enabled) return;
        if (!hookLogged) {
            hookLogged = true;
            CaffeineDungeons.LOGGER.info("[CDM-DBG] skull hook fired at {}", blockEntity.getBlockPos());
        }
        EssenceDetector.checkAndTrackEssenceSkull(blockEntity, blockEntity.getBlockPos());
    }
}