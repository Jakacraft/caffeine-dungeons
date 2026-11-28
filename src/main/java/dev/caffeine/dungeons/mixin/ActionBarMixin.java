package dev.caffeine.dungeons.mixin;

import dev.caffeine.dungeons.ability.CooldownTracker;
import dev.caffeine.dungeons.config.CaffeineConfig;
import net.minecraft.client.gui.Gui;
import net.minecraft.network.chat.Component;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.regex.Matcher;
import java.util.regex.Pattern;

@Mixin(Gui.class)
public class ActionBarMixin {
    private static final Pattern ABILITY_PATTERN =
            Pattern.compile(".*Used\\s+(.+?)!\\s*\\(-\\d+[^)]*mana\\).*", Pattern.DOTALL | Pattern.CASE_INSENSITIVE);

    @Inject(method = "setOverlayMessage", at = @At("HEAD"), cancellable = true)
    private void onSetOverlayMessage(Component message, boolean tinted, CallbackInfo ci) {
        String raw = message.getString();
        String plain = message.getString();
        Matcher matcher = ABILITY_PATTERN.matcher(raw);
        if (matcher.matches()) {
            CooldownTracker.INSTANCE.onAbilityUsed(matcher.group(1).trim());
        }
        if (CaffeineConfig.get().skillXpHud.enabled && dev.caffeine.dungeons.skillxp.SkillXpTracker.INSTANCE.onActionBarMessage(plain)) {
            ci.cancel();
        }
        boolean anyVitalsEnabled = CaffeineConfig.get().vitalsHud.health.enabled || CaffeineConfig.get().vitalsHud.mana.enabled
                || CaffeineConfig.get().vitalsHud.defense.enabled || CaffeineConfig.get().vitalsHud.speed.enabled;
        if (anyVitalsEnabled && dev.caffeine.dungeons.vitals.VitalsTracker.INSTANCE.onActionBarMessage(plain)) {
            ci.cancel();
        }
    }
}