package com.mehemedmpo.smpmpoclient.client;

import com.mehemedmpo.smpmpoclient.client.gui.ModHubScreen;
import com.mehemedmpo.smpmpoclient.client.network.BackendClient;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.client.util.InputUtil;
import org.lwjgl.glfw.GLFW;

public class SmpmpoClientMod implements ClientModInitializer {

    public static final BackendClient BACKEND = new BackendClient();

    private static KeyBinding openHubKey;

    private int tickCounter = 0;
    private static final int HEARTBEAT_INTERVAL_TICKS = 20 * 30; // every 30s
    private static final int PRESENCE_REFRESH_TICKS = 20 * 15;   // every 15s

    @Override
    public void onInitializeClient() {
        openHubKey = KeyBindingHelper.registerKeyBinding(new KeyBinding(
                "key.smpmpo-client.open-hub",
                InputUtil.Type.KEYSYM,
                GLFW.GLFW_KEY_RIGHT_SHIFT, // Right Shift by default, changeable in Controls menu
                "category.smpmpo-client"
        ));

        com.mehemedmpo.smpmpoclient.client.config.ClientConfig.load();
        net.fabricmc.fabric.api.client.rendering.v1.HudRenderCallback.EVENT.register(
                new com.mehemedmpo.smpmpoclient.client.hud.HudOverlay()::render);

        ClientTickEvents.END_CLIENT_TICK.register(this::onTick);
    }

    private void onTick(MinecraftClient client) {
        while (openHubKey.wasPressed()) {
            client.setScreen(new ModHubScreen());
        }

        if (client.player == null || client.world == null) return; // not in a world - no presence pings

        tickCounter++;
        if (tickCounter % HEARTBEAT_INTERVAL_TICKS == 0) {
            BACKEND.sendHeartbeat(
                    client.player.getUuid().toString(),
                    client.player.getGameProfile().getName()
            );
        }
        if (tickCounter % PRESENCE_REFRESH_TICKS == 0) {
            BACKEND.refreshOnlineUsers();
        }
    }
}
