package com.mehemedmpo.smpmpoclient.client.hud;

import com.mehemedmpo.smpmpoclient.client.config.ClientConfig;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.network.PlayerListEntry;
import net.minecraft.client.render.RenderTickCounter;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.item.ItemStack;
import net.minecraft.util.math.BlockPos;

import java.util.ArrayDeque;
import java.util.Deque;

/**
 * Implements the ~12 "wired" quick-settings from ClientConfig (see that
 * file's class comment for which ones). Everything here uses only public
 * Minecraft/Fabric API (KeyBinding.isPressed(), player stats, etc.) rather
 * than mixins into internals, specifically so this part of the mod is NOT
 * the fragile-across-versions part - the mixins (tab-list tag, skin
 * override) are where version-specific care is needed; this file should
 * keep working across more Minecraft versions with little to no changes.
 */
public class HudOverlay {

    private int frameCount = 0;
    private long lastFpsSampleTime = System.currentTimeMillis();
    private int currentFps = 0;

    private double lastTickX, lastTickY, lastTickZ;
    private long lastSpeedSampleTime = System.currentTimeMillis();
    private double currentSpeedBps = 0;

    private final Deque<Long> attackClickTimestamps = new ArrayDeque<>();
    private boolean lastAttackPressed = false;

    public void render(DrawContext context, RenderTickCounter tickCounter) {
        MinecraftClient client = MinecraftClient.getInstance();
        if (client.player == null || client.world == null || client.options.hudHidden) return;

        trackFps();
        trackSpeed(client);
        trackClicks(client);

        ClientConfig cfg = ClientConfig.INSTANCE;
        int x = 4;
        int y = 4;
        int color = 0xFFFFFF;
        int lineHeight = 10;

        if (cfg.showFps) {
            context.drawTextWithShadow(client.textRenderer, "FPS: " + currentFps, x, y, color);
            y += lineHeight;
        }
        if (cfg.showCoords) {
            BlockPos pos = client.player.getBlockPos();
            context.drawTextWithShadow(client.textRenderer,
                    String.format("XYZ: %d / %d / %d", pos.getX(), pos.getY(), pos.getZ()), x, y, color);
            y += lineHeight;
        }
        if (cfg.showChunkCoords) {
            BlockPos pos = client.player.getBlockPos();
            context.drawTextWithShadow(client.textRenderer,
                    String.format("Chunk: %d %d %d (in %d %d)", pos.getX() & 15, pos.getY(), pos.getZ() & 15,
                            pos.getX() >> 4, pos.getZ() >> 4), x, y, color);
            y += lineHeight;
        }
        if (cfg.showDirectionFacing) {
            context.drawTextWithShadow(client.textRenderer, "Facing: " + facingName(client.player.getYaw()), x, y, color);
            y += lineHeight;
        }
        if (cfg.showTime) {
            long ticks = client.world.getTimeOfDay() % 24000;
            context.drawTextWithShadow(client.textRenderer, "Time: " + formatTime(ticks), x, y, color);
            y += lineHeight;
        }
        if (cfg.showDayCounter) {
            long day = client.world.getTimeOfDay() / 24000;
            context.drawTextWithShadow(client.textRenderer, "Day: " + day, x, y, color);
            y += lineHeight;
        }
        if (cfg.showLightLevel) {
            int light = client.world.getLightLevel(client.player.getBlockPos());
            context.drawTextWithShadow(client.textRenderer, "Light: " + light, x, y, color);
            y += lineHeight;
        }
        if (cfg.showSpeed) {
            context.drawTextWithShadow(client.textRenderer,
                    String.format("Speed: %.1f blocks/s", currentSpeedBps), x, y, color);
            y += lineHeight;
        }
        if (cfg.showMemoryUsage) {
            Runtime rt = Runtime.getRuntime();
            long usedMb = (rt.totalMemory() - rt.freeMemory()) / (1024 * 1024);
            long maxMb = rt.maxMemory() / (1024 * 1024);
            context.drawTextWithShadow(client.textRenderer, "Mem: " + usedMb + " / " + maxMb + " MB", x, y, color);
            y += lineHeight;
        }
        if (cfg.showPing) {
            int ping = getPing(client);
            if (ping >= 0) {
                context.drawTextWithShadow(client.textRenderer, "Ping: " + ping + "ms", x, y, color);
                y += lineHeight;
            }
        }
        if (cfg.showCps) {
            context.drawTextWithShadow(client.textRenderer, "CPS: " + attackClickTimestamps.size(), x, y, color);
            y += lineHeight;
        }
        if (cfg.showArmorDurability) {
            y = renderArmorDurability(context, client, x, y, color, lineHeight);
        }
        if (cfg.showPotionEffects) {
            renderPotionEffects(context, client, x, y, color, lineHeight);
        }
        if (cfg.showKeystrokes) {
            renderKeystrokes(context, client);
        }
    }

    private void trackFps() {
        frameCount++;
        long now = System.currentTimeMillis();
        if (now - lastFpsSampleTime >= 500) {
            currentFps = (int) (frameCount * 1000.0 / (now - lastFpsSampleTime));
            frameCount = 0;
            lastFpsSampleTime = now;
        }
    }

    private void trackSpeed(MinecraftClient client) {
        long now = System.currentTimeMillis();
        if (now - lastSpeedSampleTime >= 200) {
            double dx = client.player.getX() - lastTickX;
            double dy = client.player.getY() - lastTickY;
            double dz = client.player.getZ() - lastTickZ;
            double distance = Math.sqrt(dx * dx + dy * dy + dz * dz);
            currentSpeedBps = distance / ((now - lastSpeedSampleTime) / 1000.0);

            lastTickX = client.player.getX();
            lastTickY = client.player.getY();
            lastTickZ = client.player.getZ();
            lastSpeedSampleTime = now;
        }
    }

    private void trackClicks(MinecraftClient client) {
        boolean pressed = client.options.attackKey.isPressed();
        long now = System.currentTimeMillis();

        if (pressed && !lastAttackPressed) {
            attackClickTimestamps.addLast(now);
        }
        lastAttackPressed = pressed;

        while (!attackClickTimestamps.isEmpty() && now - attackClickTimestamps.peekFirst() > 1000) {
            attackClickTimestamps.pollFirst();
        }
    }

    private int getPing(MinecraftClient client) {
        if (client.getNetworkHandler() == null || client.player == null) return -1;
        PlayerListEntry entry = client.getNetworkHandler().getPlayerListEntry(client.player.getUuid());
        return entry != null ? entry.getLatency() : -1;
    }

    private int renderArmorDurability(DrawContext context, MinecraftClient client, int x, int y, int color, int lineHeight) {
        for (ItemStack armor : client.player.getArmorItems()) {
            if (armor.isEmpty()) continue;
            int max = armor.getMaxDamage();
            if (max <= 0) continue; // unbreakable or non-damageable item
            int remaining = max - armor.getDamage();
            int percent = (int) ((remaining / (double) max) * 100);
            context.drawTextWithShadow(client.textRenderer,
                    armor.getItem().getName().getString() + ": " + percent + "%", x, y, color);
            y += lineHeight;
        }
        return y;
    }

    private void renderPotionEffects(DrawContext context, MinecraftClient client, int x, int y, int color, int lineHeight) {
        for (StatusEffectInstance effect : client.player.getStatusEffects()) {
            String name = effect.getEffectType().value().getName().getString();
            int seconds = effect.getDuration() / 20;
            context.drawTextWithShadow(client.textRenderer,
                    name + " " + (effect.getAmplifier() + 1) + " (" + seconds + "s)", x, y, color);
            y += lineHeight;
        }
    }

    private void renderKeystrokes(DrawContext context, MinecraftClient client) {
        int boxSize = 20;
        int baseX = context.getScaledWindowWidth() - 90;
        int baseY = context.getScaledWindowHeight() - 90;

        drawKey(context, client, "W", baseX + boxSize, baseY, client.options.forwardKey.isPressed());
        drawKey(context, client, "A", baseX, baseY + boxSize, client.options.leftKey.isPressed());
        drawKey(context, client, "S", baseX + boxSize, baseY + boxSize, client.options.backKey.isPressed());
        drawKey(context, client, "D", baseX + boxSize * 2, baseY + boxSize, client.options.rightKey.isPressed());
        drawKey(context, client, "SPC", baseX, baseY + boxSize * 2, client.options.jumpKey.isPressed());
    }

    private void drawKey(DrawContext context, MinecraftClient client, String label, int x, int y, boolean active) {
        int bg = active ? 0x80FFFFFF : 0x80000000;
        context.fill(x, y, x + 18, y + 18, bg);
        context.drawText(client.textRenderer, label, x + 4, y + 5, active ? 0x000000 : 0xFFFFFF, false);
    }

    private String facingName(float yaw) {
        float normalized = yaw % 360;
        if (normalized < 0) normalized += 360;
        String[] directions = {"S", "SW", "W", "NW", "N", "NE", "E", "SE", "S"};
        return directions[(int) Math.round(normalized / 45.0)];
    }

    private String formatTime(long ticks) {
        int hours = (int) (((ticks / 1000) + 6) % 24);
        int minutes = (int) ((ticks % 1000) * 60 / 1000);
        return String.format("%02d:%02d", hours, minutes);
    }
}
