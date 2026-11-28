package com.mehemedmpo.smpmpoclient.client.gui;

import com.mehemedmpo.smpmpoclient.client.SmpmpoClientMod;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.text.Text;

import javax.swing.JFileChooser;
import javax.swing.filechooser.FileNameExtensionFilter;
import java.io.File;
import java.nio.file.Files;

/**
 * Lets the player upload a custom 64x64 PNG skin to the SmpMPO backend.
 * This is NOT the same as Mojang's official skin system - other players
 * only see this custom skin if they're ALSO running SmpMPO Client (the
 * mod renders it client-side after fetching it from the backend). To
 * everyone else (vanilla clients, other mods), the player still shows
 * their normal Mojang-account skin.
 */
public class SkinManagerScreen extends Screen {

    private final Screen parent;
    private String statusMessage = "";

    public SkinManagerScreen(Screen parent) {
        super(Text.literal("Skin Manager"));
        this.parent = parent;
    }

    @Override
    protected void init() {
        int centerX = this.width / 2;

        this.addDrawableChild(ButtonWidget.builder(Text.literal("Upload Skin (PNG)"), b -> pickAndUpload())
                .dimensions(centerX - 100, this.height / 2 - 20, 200, 20).build());

        this.addDrawableChild(ButtonWidget.builder(Text.literal("Back"), b -> this.client.setScreen(parent))
                .dimensions(centerX - 100, this.height / 2 + 10, 200, 20).build());
    }

    private void pickAndUpload() {
        // Swing's file chooser runs fine from the game thread for a one-off
        // blocking dialog; we still push the actual network call off-thread
        // via the backend client's async okhttp calls.
        JFileChooser chooser = new JFileChooser();
        chooser.setFileFilter(new FileNameExtensionFilter("PNG skin (64x64 or 64x32)", "png"));
        int result = chooser.showOpenDialog(null);
        if (result != JFileChooser.APPROVE_OPTION) return;

        File file = chooser.getSelectedFile();
        try {
            byte[] bytes = Files.readAllBytes(file.toPath());
            if (bytes.length > 100_000) {
                statusMessage = "File too large - skins should be a few KB.";
                return;
            }

            String uuid = this.client.getSession().getUuidOrNull() != null
                    ? this.client.getSession().getUuidOrNull().toString()
                    : null;
            if (uuid == null) {
                statusMessage = "Could not determine your account UUID.";
                return;
            }

            statusMessage = "Uploading...";
            SmpmpoClientMod.BACKEND.uploadSkin(uuid, bytes, success ->
                    statusMessage = success ? "Uploaded! Other SmpMPO Client users will see it shortly."
                            : "Upload failed - is the backend reachable?");
        } catch (Exception e) {
            statusMessage = "Error reading file: " + e.getMessage();
        }
    }

    @Override
    public void render(DrawContext context, int mouseX, int mouseY, float delta) {
        super.render(context, mouseX, mouseY, delta);
        context.drawCenteredTextWithShadow(this.textRenderer, this.title, this.width / 2, 15, 0xFFFFFF);
        if (!statusMessage.isEmpty()) {
            context.drawCenteredTextWithShadow(this.textRenderer, Text.literal(statusMessage),
                    this.width / 2, this.height / 2 + 45, 0xFFFF55);
        }
    }
}
