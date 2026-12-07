package io.github.skizos.sbmod;

import io.github.skizos.sbmod.config.ConfigManager;
import io.github.skizos.sbmod.config.SbModConfig;
import io.github.skizos.sbmod.core.Commands;
import io.github.skizos.sbmod.core.OverlayManager;
import io.github.skizos.sbmod.features.pets.PetTracker;
import io.github.skizos.sbmod.features.pets.PetXpOverlay;
import io.github.skizos.sbmod.features.skills.SkillTracker;
import io.github.skizos.sbmod.features.skills.SkillXpOverlay;
import io.github.skizos.sbmod.updater.AutoUpdater;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.command.v2.ClientCommandRegistrationCallback;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientLifecycleEvents;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.message.v1.ClientReceiveMessageEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.hud.VanillaHudElements;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.resources.Identifier;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class SbMod implements ClientModInitializer {
    public static final Logger LOGGER = LoggerFactory.getLogger(BuildInfo.MOD_NAME);

    public static ConfigManager configManager;

    /** Screen to open on the next tick (opening from a chat command would otherwise be closed by the chat screen). */
    private static volatile Screen screenToOpen;

    public static SbModConfig config() {
        return configManager.config();
    }

    public static void openScreen(Screen screen) {
        screenToOpen = screen;
    }

    @Override
    public void onInitializeClient() {
        configManager = new ConfigManager(FabricLoader.getInstance().getConfigDir()
            .resolve(BuildInfo.MOD_ID).resolve("config.json"));
        configManager.load();
        AutoUpdater.INSTANCE.cleanup();

        // ---- Overlays ----
        OverlayManager.INSTANCE.add(new PetXpOverlay());
        OverlayManager.INSTANCE.add(new SkillXpOverlay());
        HudElementRegistry.attachElementBefore(VanillaHudElements.CHAT,
            Identifier.fromNamespaceAndPath(BuildInfo.MOD_ID, "overlays"), OverlayManager.INSTANCE::render);

        // ---- Events ----
        ClientCommandRegistrationCallback.EVENT.register((dispatcher, registryAccess) -> Commands.register(dispatcher));

        ClientReceiveMessageEvents.GAME.register((message, overlay) -> {
            try {
                if (overlay) SkillTracker.INSTANCE.onActionBar(message);
                else PetTracker.INSTANCE.onChat(message);
            } catch (Exception e) {
                LOGGER.error("Error handling chat message", e);
            }
        });

        ClientTickEvents.END_CLIENT_TICK.register(SbMod::onTick);
        ClientPlayConnectionEvents.JOIN.register((handler, sender, client) -> AutoUpdater.INSTANCE.onJoinServer());
        ClientLifecycleEvents.CLIENT_STOPPING.register(client -> configManager.save());

        LOGGER.info("{} {} loaded", BuildInfo.MOD_NAME, BuildInfo.VERSION);
    }

    private static void onTick(Minecraft mc) {
        Screen pending = screenToOpen;
        if (pending != null) {
            screenToOpen = null;
            mc.gui.setScreen(pending);
        }
        try {
            PetTracker.INSTANCE.onTick(mc);
        } catch (Exception e) {
            LOGGER.error("Pet tracker tick failed", e);
        }
        configManager.tick();
    }
}
