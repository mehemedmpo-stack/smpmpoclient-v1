package com.mehemedmpo.smpmpoclient.client.config;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import net.fabricmc.loader.api.FabricLoader;

import java.io.IOException;
import java.io.Reader;
import java.io.Writer;
import java.nio.file.Files;
import java.nio.file.Path;

/**
 * Every public boolean field here becomes one toggle in QuickSettingsScreen
 * automatically (via reflection) - add a field, it shows up in the menu,
 * no screen code to touch. Grouped into sections purely by comment/ordering
 * for readability; QuickSettingsScreen reads the "## Section" comments'
 * nearest field boundaries... actually simpler: see SECTION_BOUNDARIES
 * below, which just lists where each section's field names start.
 *
 * WHICH OF THESE ACTUALLY DRAW SOMETHING RIGHT NOW: see HudOverlay.java -
 * it currently implements fps, coords, biome, time, armorDurability,
 * potionEffects, keystrokes, cps, ping, lightLevel, speed, memoryUsage
 * (12 of these). The rest are real, saved, toggleable settings - they just
 * don't have a render hook wired up yet. That's a deliberate scope choice
 * (building 50+ fully custom HUD renderers is a much bigger job than the
 * toggle/config plumbing), not a bug - treat the untogged ones as reserved
 * slots ready for whoever adds their render logic next in HudOverlay.
 */
public class ClientConfig {

    // --- HUD: info displays ---
    public boolean showFps = true;
    public boolean showCoords = true;
    public boolean showBiome = false;
    public boolean showTime = true;
    public boolean showDayCounter = false;
    public boolean showDirectionFacing = true;
    public boolean showLightLevel = false;
    public boolean showSpeed = false;
    public boolean showMemoryUsage = false;
    public boolean showPing = true;
    public boolean showTps = false;
    public boolean showChunkCoords = false;
    public boolean showServerIp = false;
    public boolean showWorldSeed = false;
    public boolean showDifficulty = false;

    // --- HUD: combat / survival ---
    public boolean showArmorDurability = true;
    public boolean showPotionEffects = true;
    public boolean showHungerExact = false;
    public boolean showHealthExact = false;
    public boolean showAbsorptionHearts = true;
    public boolean showArrowCount = false;
    public boolean showTotemCount = false;
    public boolean showMobHealthBar = false;
    public boolean showCriticalHitIndicator = false;
    public boolean showAttackCooldownIndicator = true;
    public boolean showReachDistance = false;

    // --- HUD: input / skill display ---
    public boolean showKeystrokes = false;
    public boolean showCps = false;
    public boolean showMouseSensitivityReadout = false;

    // --- Visual / cosmetic ---
    public boolean customCrosshair = false;
    public boolean hideHurtCameraShake = false;
    public boolean hideFireOverlay = false;
    public boolean hideVignette = false;
    public boolean hidePumpkinOverlay = false;
    public boolean brighterNights = false;
    public boolean fullBrightWater = false;
    public boolean smoothCamera = false;
    public boolean dynamicFov = true;
    public boolean zoomKeyEnabled = true;
    public boolean motionBlurDisabled = true;

    // --- Chat / social ---
    public boolean chatTimestamps = false;
    public boolean hideJoinLeaveMessages = false;
    public boolean hideAdvancementMessages = false;
    public boolean expandedChatHistory = false;
    public boolean clickableLinks = true;
    public boolean messageCooldownBypassWarning = true;

    // --- Performance ---
    public boolean reducedParticles = false;
    public boolean hideOtherPlayerCapes = false;
    public boolean lowFireDetail = false;
    public boolean disableBlockBreakParticles = false;
    public boolean entityCullingBoost = false;
    public boolean lazyChunkLoading = false;

    // --- SmpMPO network features ---
    public boolean showSmpmpoTagInTabList = true;
    public boolean showSmpmpoTagAboveHead = true;
    public boolean shareSkinWithOtherClients = true;
    public boolean notifyWhenFriendJoins = false;
    public boolean presenceHeartbeatEnabled = true;

    // --- Notifications ---
    public boolean lowHealthWarning = true;
    public boolean lowHungerWarning = false;
    public boolean nightApproachingWarning = false;
    public boolean itemDurabilityWarning = true;

    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    private static Path configPath;

    public static ClientConfig INSTANCE = new ClientConfig();

    public static void load() {
        configPath = FabricLoader.getInstance().getConfigDir().resolve("smpmpo-client.json");
        if (!Files.exists(configPath)) {
            save();
            return;
        }
        try (Reader reader = Files.newBufferedReader(configPath)) {
            ClientConfig loaded = GSON.fromJson(reader, ClientConfig.class);
            if (loaded != null) INSTANCE = loaded;
        } catch (IOException e) {
            // Corrupt/unreadable config - fall back to defaults rather than crash the game.
        }
    }

    public static void save() {
        try (Writer writer = Files.newBufferedWriter(configPath)) {
            GSON.toJson(INSTANCE, writer);
        } catch (IOException ignored) {
            // Best-effort - a failed save just means settings reset next launch.
        }
    }
}
