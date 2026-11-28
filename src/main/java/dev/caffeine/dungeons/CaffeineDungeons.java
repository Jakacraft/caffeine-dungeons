package dev.caffeine.dungeons;

import dev.caffeine.dungeons.ability.AbilityDatabase;
import dev.caffeine.dungeons.ability.CooldownHudRenderer;
import dev.caffeine.dungeons.ability.CooldownTracker;
import dev.caffeine.dungeons.accessory.AccessoryDatabase;
import dev.caffeine.dungeons.accessory.AccessoryTracker;
import dev.caffeine.dungeons.buff.BoosterTablistReader;
import dev.caffeine.dungeons.buff.BuffDatabase;
import dev.caffeine.dungeons.buff.BuffHudRenderer;
import dev.caffeine.dungeons.buff.BuffTracker;
import dev.caffeine.dungeons.command.AdminCommandRegistry;
import dev.caffeine.dungeons.command.CommandRegistry;
import dev.caffeine.dungeons.config.CaffeineConfig;
import dev.caffeine.dungeons.essence.EssenceDetector;
import dev.caffeine.dungeons.essence.EssenceHighlightRenderer;
import dev.caffeine.dungeons.hud.GuiEditManager;
import dev.caffeine.dungeons.pet.PetDatabase;
import dev.caffeine.dungeons.pet.PetDisplayHudRenderer;
import dev.caffeine.dungeons.pet.PetTracker;
import dev.caffeine.dungeons.pickup.PickupHudRenderer;
import dev.caffeine.dungeons.pickup.PickupTracker;
import dev.caffeine.dungeons.realtime.RealtimeClient;
import dev.caffeine.dungeons.realtime.RemoteCustomSoundHandler;
import dev.caffeine.dungeons.realtime.RemoteSoundHandler;
import dev.caffeine.dungeons.screen.PartyChatListener;
import dev.caffeine.dungeons.screen.PartyScreen;
import dev.caffeine.dungeons.Backend.BackendService;
import dev.caffeine.dungeons.skillxp.SkillXpHudRenderer;
import dev.caffeine.dungeons.skillxp.SkillXpTracker;
import dev.caffeine.dungeons.title.TitleDatabase;
import dev.caffeine.dungeons.title.TitleRegistry;
import dev.caffeine.dungeons.vitals.VitalsHudRenderer;
import dev.caffeine.dungeons.vitals.VitalsTracker;
import dev.caffeine.dungeons.tooltip.TooltipScreenshot;
import dev.caffeine.dungeons.tooltip.TooltipTracker;
import dev.caffeine.dungeons.util.DnsResolver;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientLifecycleEvents;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.rendering.v1.HudRenderCallback;
import net.fabricmc.fabric.api.client.rendering.v1.world.WorldRenderContext;
import net.fabricmc.fabric.api.client.rendering.v1.world.WorldRenderEvents;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.client.util.InputUtil;
import net.minecraft.util.math.BlockPos;
import org.lwjgl.glfw.GLFW;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.nio.file.Path;
import java.util.UUID;

@Environment(EnvType.CLIENT)
public class CaffeineDungeons implements ClientModInitializer {

    public static final String MOD_ID = "caffeine_dungeons";
    public static final Logger LOGGER = LoggerFactory.getLogger(MOD_ID);

    public static KeyBinding tooltipScreenshotKey;
    private static KeyBinding partyScreenKey;
    private static KeyBinding hudEditorKey;
    private static KeyBinding testEssenceKey;

    @Override
    @SuppressWarnings({"deprecation"})
    public void onInitializeClient() {
        // Configure JVM DNS caching early (affects all InetAddress resolution)
        DnsResolver.configureJvmDnsProperties();

        AdminCommandRegistry.register();
        RemoteSoundHandler.init();
        RemoteCustomSoundHandler.init();

        tooltipScreenshotKey = KeyBindingHelper.registerKeyBinding(new KeyBinding(
                "key.caffeine_dungeons.tooltip_screenshot",
                InputUtil.Type.KEYSYM,
                GLFW.GLFW_KEY_F7,
                KeyBinding.Category.MISC
        ));

        partyScreenKey = KeyBindingHelper.registerKeyBinding(new KeyBinding(
                "key.caffeine_dungeons.party_screen",
                InputUtil.Type.KEYSYM,
                GLFW.GLFW_KEY_P,
                KeyBinding.Category.MISC
        ));

        hudEditorKey = KeyBindingHelper.registerKeyBinding(new KeyBinding(
                "key.caffeine_dungeons.open_hud_editor",
                InputUtil.Type.KEYSYM,
                GLFW.GLFW_KEY_UNKNOWN,
                KeyBinding.Category.MISC
        ));

        testEssenceKey = KeyBindingHelper.registerKeyBinding(new KeyBinding(
                "key.caffeine_dungeons.test_essence",
                InputUtil.Type.KEYSYM,
                GLFW.GLFW_KEY_K,
                KeyBinding.Category.MISC
        ));

        ClientTickEvents.START_CLIENT_TICK.register(client -> TooltipTracker.clear());

        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            // Test essence skull render
            while (testEssenceKey.wasPressed()) {
                addTestEssenceSkull();
            }

            while (tooltipScreenshotKey.wasPressed()) {
                TooltipScreenshot.capture();
            }
            while (partyScreenKey.wasPressed()) {
                PartyScreen screen = new PartyScreen();
                PartyChatListener.INSTANCE.setActiveScreen(screen);
                client.setScreen(screen);
                if (client.player != null) {
                    client.player.networkHandler.sendChatCommand("partylist");
                }
            }
            if (hudEditorKey.wasPressed()) {
                GuiEditManager.open();
            }

            if (CaffeineConfig.get().accessoryHud.enabled) {
                if (client.currentScreen instanceof net.minecraft.client.gui.screen.ingame.HandledScreen<?> screen) {
                    String title = screen.getTitle().getString()
                            .replaceAll("§[0-9a-fk-orA-FK-OR]", "").trim();
                    if (title.contains("Accessory Bag")) {
                        AccessoryTracker.getInstance().tickInBag();
                        for (var slot : screen.getScreenHandler().slots) {
                            net.minecraft.item.ItemStack stack = slot.getStack();
                            if (!stack.isEmpty()) {
                                String name = stack.getName().getString()
                                        .replaceAll("§[0-9a-fk-orA-FK-OR]", "").trim();
                                if (!name.isBlank()) AccessoryTracker.getInstance().markFound(name);
                            }
                        }
                    } else {
                        AccessoryTracker.getInstance().tickOutOfBag();
                    }
                } else {
                    AccessoryTracker.getInstance().tickOutOfBag();
                }
            }

            if (CaffeineConfig.get().cooldownHud.enabled) CooldownTracker.INSTANCE.tick();
            if (CaffeineConfig.get().buffHud.enabled) {
                BuffTracker.getInstance().tick();
                BoosterTablistReader.tick();
            }
            if (CaffeineConfig.get().pickupHud.enabled) PickupTracker.INSTANCE.tick(client.player);
            if (CaffeineConfig.get().skillXpHud.enabled) SkillXpTracker.INSTANCE.tick();
            if (CaffeineConfig.get().vitalsHud.health.enabled || CaffeineConfig.get().vitalsHud.mana.enabled
                    || CaffeineConfig.get().vitalsHud.defense.enabled || CaffeineConfig.get().vitalsHud.speed.enabled) {
                VitalsTracker.INSTANCE.tick();
            }

            if (CaffeineConfig.get().petHud.enabled || CaffeineConfig.get().petDisplayHud.enabled) {
                if (client.currentScreen instanceof net.minecraft.client.gui.screen.ingame.HandledScreen<?> screen) {
                    String title = screen.getTitle().getString()
                            .replaceAll("§[0-9a-fk-orA-FK-OR]", "").trim();
                    if (title.contains("Pets")) {
                        PetTracker.getInstance().tickInBag();
                        for (var slot : screen.getScreenHandler().slots) {
                            net.minecraft.item.ItemStack stack = slot.getStack();
                            if (!stack.isEmpty()) PetTracker.getInstance().scanSlot(stack);
                        }
                    } else {
                        PetTracker.getInstance().tickOutOfBag();
                    }
                } else {
                    PetTracker.getInstance().tickOutOfBag();
                }
            }
        });

        HudRenderCallback.EVENT.register((context, tickCounter) -> {
            if (CaffeineConfig.get().cooldownHud.enabled) CooldownHudRenderer.render(context);
            if (CaffeineConfig.get().buffHud.enabled) BuffHudRenderer.render(context);
            if (CaffeineConfig.get().pickupHud.enabled) PickupHudRenderer.render(context);
            if (CaffeineConfig.get().skillXpHud.enabled) SkillXpHudRenderer.render(context);
            VitalsHudRenderer.render(context);
            PetDisplayHudRenderer.render(context);
        });

        ClientPlayConnectionEvents.JOIN.register((handler, sender, client) -> {
            if (client.player != null) {
                UUID playerUuid = client.player.getUuid();
                BackendService.INSTANCE.registerLocalPlayer(client.player);
                if (CaffeineConfig.get().pickupHud.enabled) PickupTracker.INSTANCE.initializeBaseline(client.player);
                RealtimeClient.getInstance().connect(playerUuid);
            }
            if (CaffeineConfig.get().cooldownHud.enabled) AbilityDatabase.INSTANCE.fetch();
            if (CaffeineConfig.get().buffHud.enabled) BuffDatabase.getInstance().fetchAll();
            TitleDatabase.getInstance().fetch();
            TitleDatabase.getInstance().startActivePolling();
            if (CaffeineConfig.get().accessoryHud.enabled) AccessoryDatabase.getInstance().fetch();
            if (CaffeineConfig.get().petHud.enabled) PetDatabase.getInstance().fetch();
        });

        ClientPlayConnectionEvents.DISCONNECT.register((handler, client) -> {
            RealtimeClient.getInstance().disconnect();
            BackendService.INSTANCE.clearCache();
            CooldownTracker.INSTANCE.clear();
            BuffTracker.getInstance().clear();
            GuiEditManager.clear();
            TitleRegistry.getInstance().clear();
            TitleDatabase.getInstance().stopActivePolling();
            AccessoryTracker.getInstance().clear();
            PickupTracker.INSTANCE.clear();
            SkillXpTracker.INSTANCE.clear();
            VitalsTracker.INSTANCE.clear();
            PetTracker.getInstance().clear();
            EssenceDetector.clear();
        });

        // Register world render event for essence ESP (following Fabric wiki waypoint pattern)
        System.out.println("[CaffeineDungeons] >>> Registering BEFORE_TRANSLUCENT...");
        try {
            WorldRenderEvents.BEFORE_TRANSLUCENT.register(this::onWorldRender);
            System.out.println("[CaffeineDungeons] >>> BEFORE_TRANSLUCENT registered OK!");
        } catch (Exception e) {
            System.err.println("[CaffeineDungeons] Registration failed: " + e.getMessage());
            e.printStackTrace();
        }
        System.out.println("[CaffeineDungeons] >>> Registration block complete");

        // Initialize config after client starts, then register commands
        ClientLifecycleEvents.CLIENT_STARTED.register(client -> {
            Path configDir = FabricLoader.getInstance().getConfigDir();
            CaffeineConfig.init(configDir);
            CommandRegistry.register();
        });

        LOGGER.info("[CDM] Go get them dyes!");
    }

    // World render callback for essence ESP (following Fabric wiki waypoint pattern)
    private void onWorldRender(WorldRenderContext context) {
        System.out.println("[CaffeineDungeons] >>> BEFORE_TRANSLUCENT fired!");
        if (CaffeineConfig.get().essenceHighlight.enabled && !EssenceDetector.getDetectedSkulls().isEmpty()) {
            try {
                System.out.println("[CaffeineDungeons] >>> Calling render, skulls: " + EssenceDetector.getDetectedSkulls().size());
                EssenceHighlightRenderer.render(context);
            } catch (Exception e) {
                System.err.println("[CaffeineDungeons] Context error: " + e.getMessage());
                e.printStackTrace();
            }
        }
    }

    // Test command to add a fake essence skull for testing render
    private void addTestEssenceSkull() {
        if (MinecraftClient.getInstance().player != null && MinecraftClient.getInstance().world != null) {
            BlockPos playerPos = MinecraftClient.getInstance().player.getBlockPos();
            BlockPos testPos = playerPos.add(5, 0, 5); // 5 blocks east
            EssenceDetector.onEssenceSkullDetected(testPos);
            System.out.println("[CaffeineDungeons] Added test essence skull at " + testPos);
        }
    }

    public static KeyBinding getTooltipScreenshotKey() {
        return tooltipScreenshotKey;
    }

    public static KeyBinding getPartyScreenKey() {
        return partyScreenKey;
    }
}