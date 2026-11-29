package dev.caffeine.dungeons.mixin;

import dev.caffeine.dungeons.hud.RarityHudRenderer;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.Minecraft;
import net.minecraft.world.inventory.Slot;
import org.lwjgl.glfw.GLFW;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import dev.caffeine.dungeons.accessory.AccessoryHudRenderer;
import dev.caffeine.dungeons.accessory.AccessoryTracker;
import dev.caffeine.dungeons.config.CaffeineConfig;
import dev.caffeine.dungeons.hud.HudPosition;
import dev.caffeine.dungeons.pet.PetHudRenderer;
import dev.caffeine.dungeons.pet.PetTracker;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(AbstractContainerScreen.class)
public class HandledScreenMixin {

    private static boolean accessoryHudMouseWasDown = false;
    private static boolean petHudMouseWasDown = false;

    @Inject(method = "renderSlot", at = @At("HEAD"))
    private void onRenderSlot(GuiGraphics context, Slot slot, int mouseX, int mouseY, CallbackInfo ci) {
        RarityHudRenderer.renderSlotIndicator(context, slot.x, slot.y, slot.getItem());
    }

    @Inject(method = "mouseScrolled", at = @At("HEAD"), cancellable = true)
    private void onScrollAccessoryHud(double mouseX, double mouseY,
                                      double horizAmount, double vertAmount,
                                      CallbackInfoReturnable<Boolean> cir) {
        if (!AccessoryTracker.getInstance().isInBagSession()) return;
        if (!CaffeineConfig.get().accessoryHud.enabled) return;
        HudPosition pos = CaffeineConfig.accessoryHudPos();
        if (AccessoryHudRenderer.isMouseOver(pos, (int) mouseX, (int) mouseY)) {
            AccessoryHudRenderer.scroll((int)(-vertAmount * 11));
            cir.setReturnValue(true);
        }
    }

    @Inject(method = "render", at = @At("TAIL"))
    private void onRenderAccessoryHud(GuiGraphics context, int mouseX, int mouseY,
                                      float delta, CallbackInfo ci) {
        if (AccessoryTracker.getInstance().isInBagSession()) {
            AccessoryHudRenderer.render(context);
            pollAccessoryHudClick();
        }
    }

    private void pollAccessoryHudClick() {
        long handle = Minecraft.getInstance().getWindow().handle();
        boolean isDown = GLFW.glfwGetMouseButton(handle, GLFW.GLFW_MOUSE_BUTTON_LEFT) == GLFW.GLFW_PRESS;

        if (isDown && !accessoryHudMouseWasDown) {
            Minecraft mc = Minecraft.getInstance();
            double scale = mc.getWindow().getGuiScale();
            double mouseX = mc.mouseHandler.xpos() / scale;
            double mouseY = mc.mouseHandler.ypos() / scale;
            AccessoryHudRenderer.handleClick(mouseX, mouseY);
        }
        accessoryHudMouseWasDown = isDown;
    }

    @Inject(method = "mouseScrolled", at = @At("HEAD"), cancellable = true)
    private void onScrollPetHud(double mouseX, double mouseY,
                                double horizAmount, double vertAmount,
                                CallbackInfoReturnable<Boolean> cir) {
        if (!CaffeineConfig.get().petHud.enabled) return;
        if (!PetTracker.getInstance().isInBagSession()) return;
        HudPosition pos = CaffeineConfig.petHudPos();
        if (PetHudRenderer.isMouseOver(pos, (int) mouseX, (int) mouseY)) {
            PetHudRenderer.scroll((int)(-vertAmount * 11));
            cir.setReturnValue(true);
        }
    }

    @Inject(method = "render", at = @At("TAIL"))
    private void onRenderPetHud(GuiGraphics context, int mouseX, int mouseY,
                                float delta, CallbackInfo ci) {
        if (PetTracker.getInstance().isInBagSession()) {
            PetHudRenderer.render(context);
            pollPetHudClick();
        }
    }

    private void pollPetHudClick() {
        long handle = Minecraft.getInstance().getWindow().handle();
        boolean isDown = GLFW.glfwGetMouseButton(handle, GLFW.GLFW_MOUSE_BUTTON_LEFT) == GLFW.GLFW_PRESS;

        if (isDown && !petHudMouseWasDown) {
            Minecraft mc = Minecraft.getInstance();
            double scale = mc.getWindow().getGuiScale();
            double mouseX = mc.mouseHandler.xpos() / scale;
            double mouseY = mc.mouseHandler.ypos() / scale;
            PetHudRenderer.handleClick(mouseX, mouseY);
        }
        petHudMouseWasDown = isDown;
    }
}