package com.mehemedmpo.smpmpoclient.client.gui;

import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.text.Text;

/** Opened with the configurable "open hub" keybind (default: ']'). */
public class ModHubScreen extends Screen {

    public ModHubScreen() {
        super(Text.literal("SmpMPO Client"));
    }

    @Override
    protected void init() {
        int centerX = this.width / 2;
        int startY = this.height / 2 - 70;
        int buttonWidth = 200;
        int spacing = 24;

        this.addDrawableChild(ButtonWidget.builder(Text.literal("Texture Packs"), b ->
                this.client.setScreen(new TexturePackScreen(this)))
                .dimensions(centerX - buttonWidth / 2, startY, buttonWidth, 20).build());

        this.addDrawableChild(ButtonWidget.builder(Text.literal("Skin Manager"), b ->
                this.client.setScreen(new SkinManagerScreen(this)))
                .dimensions(centerX - buttonWidth / 2, startY + spacing, buttonWidth, 20).build());

        this.addDrawableChild(ButtonWidget.builder(Text.literal("Mod Manager"), b ->
                this.client.setScreen(new ModManagerScreen(this)))
                .dimensions(centerX - buttonWidth / 2, startY + spacing * 2, buttonWidth, 20).build());

        this.addDrawableChild(ButtonWidget.builder(Text.literal("Quick Settings (50+)"), b ->
                this.client.setScreen(new QuickSettingsScreen(this)))
                .dimensions(centerX - buttonWidth / 2, startY + spacing * 3, buttonWidth, 20).build());

        this.addDrawableChild(ButtonWidget.builder(Text.literal("Close"), b ->
                this.close())
                .dimensions(centerX - buttonWidth / 2, startY + spacing * 5, buttonWidth, 20).build());
    }

    @Override
    public boolean shouldPause() {
        return false; // let the game keep running behind this menu, like a vanilla pause-less overlay
    }
}
