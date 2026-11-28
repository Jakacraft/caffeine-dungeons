package dev.caffeine.dungeons.mixin;

import dev.caffeine.dungeons.config.CaffeineConfig;
import dev.caffeine.dungeons.essence.EssenceDetector;
import net.minecraft.block.entity.SkullBlockEntity;
import net.minecraft.client.render.block.entity.SkullBlockEntityRenderer;
import net.minecraft.client.render.block.entity.state.SkullBlockEntityRenderState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import com.llamalad7.mixinextras.sugar.Share;
import com.llamalad7.mixinextras.sugar.ref.LocalBooleanRef;

import java.util.UUID;

// Target the modern SkullBlockEntityRenderer with render state
@Mixin(SkullBlockEntityRenderer.class)
public class PlayerHeadBlockEntityRendererMixin {

    @Unique
    private static java.lang.reflect.Field profileField = null;

    // 1. Detect essence skulls when rendering SkullBlockEntity (block entity version)
    @Inject(
        method = "renderSkull(Lnet/minecraft/block/SkullBlock$SkullType;Lnet/minecraft/block/entity/SkullBlockEntity;)Lnet/minecraft/client/render/RenderLayer;",
        at = @At("HEAD")
    )
    private void onRenderSkullEntityStart(net.minecraft.block.SkullBlock.SkullType type, SkullBlockEntity blockEntity,
                                           CallbackInfoReturnable<net.minecraft.client.render.RenderLayer> cir) {
        if (!CaffeineConfig.get().essenceHighlight.enabled) return;

        boolean isEssence = EssenceDetector.checkAndTrackEssenceSkull(blockEntity, blockEntity.getPos());
        if (isEssence) {
            System.out.println("[EssenceHighlightMixin] Essence skull detected at " + blockEntity.getPos());
        }
    }
}