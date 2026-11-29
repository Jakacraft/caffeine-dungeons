package dev.caffeine.dungeons.mixin;

import dev.caffeine.dungeons.CaffeineDungeons;
import dev.caffeine.dungeons.screen.PartyChatListener;
import dev.caffeine.dungeons.screen.PartyScreen;
import dev.caffeine.dungeons.tooltip.TooltipScreenshot;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.gui.screens.ChatScreen;
import net.minecraft.client.input.KeyEvent;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(Screen.class)
public class ScreenMixin {

    @Inject(method = "keyPressed", at = @At("HEAD"))
    private void onKeyPressed(KeyEvent keyEvent, CallbackInfoReturnable<Boolean> cir) {
        Minecraft client = Minecraft.getInstance();
        boolean isScreenshot = false;
        try {
            java.lang.reflect.Field screenshotField = net.minecraft.client.Options.class.getDeclaredField("keyScreenshot");
            screenshotField.setAccessible(true);
            KeyMapping screenshotKey = (KeyMapping) screenshotField.get(client.options);
            if (screenshotKey != null && screenshotKey.matches(keyEvent)) {
                isScreenshot = true;
            }
        } catch (Exception e) {
            try {
                java.lang.reflect.Field screenshotField = net.minecraft.client.Options.class.getDeclaredField("screenshotKey");
                screenshotField.setAccessible(true);
                KeyMapping screenshotKey = (KeyMapping) screenshotField.get(client.options);
                if (screenshotKey != null && screenshotKey.matches(keyEvent)) {
                    isScreenshot = true;
                }
            } catch (Exception ignored) {}
        }
        if (isScreenshot) return;

        KeyMapping tooltipBinding = CaffeineDungeons.getTooltipScreenshotKey();
        if (tooltipBinding != null && tooltipBinding.matches(keyEvent)) {
            TooltipScreenshot.capture();
        }

        KeyMapping partyBinding = CaffeineDungeons.getPartyScreenKey();
        if (partyBinding != null && partyBinding.matches(keyEvent)) {
            if (client.screen instanceof ChatScreen) return;
            if (((Screen) (Object) this).getFocused() instanceof EditBox) return;
            PartyScreen screen = new PartyScreen();
            PartyChatListener.INSTANCE.setActiveScreen(screen);
            client.setScreen(screen);
            if (client.player != null) {
                client.player.connection.sendCommand("party list");
            }
        }
    }
}