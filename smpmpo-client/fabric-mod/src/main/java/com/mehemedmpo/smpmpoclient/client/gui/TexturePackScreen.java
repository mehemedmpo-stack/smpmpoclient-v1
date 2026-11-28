package com.mehemedmpo.smpmpoclient.client.gui;

import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.resource.ResourcePackManager;
import net.minecraft.resource.ResourcePackProfile;
import net.minecraft.text.Text;

import java.util.ArrayList;
import java.util.List;

/**
 * Lists every resource pack Minecraft can see (vanilla "resourcepacks" folder
 * contents) and lets the player toggle + apply them without leaving the
 * game or opening the vanilla Options menu. This does NOT download or
 * install new packs for you - drop .zip files into .minecraft/resourcepacks
 * as usual; this screen just makes switching between already-installed
 * packs quick, mid-game.
 */
public class TexturePackScreen extends Screen {

    private final Screen parent;
    private final List<ToggleRow> rows = new ArrayList<>();

    public TexturePackScreen(Screen parent) {
        super(Text.literal("Texture Packs"));
        this.parent = parent;
    }

    @Override
    protected void init() {
        ResourcePackManager manager = this.client.getResourcePackManager();
        manager.scanPacks();

        int y = 40;
        for (ResourcePackProfile profile : manager.getProfiles()) {
            boolean enabled = manager.getEnabledNames().contains(profile.getId());
            ToggleRow row = new ToggleRow(profile, enabled);

            ButtonWidget button = ButtonWidget.builder(rowLabel(profile, enabled), b -> toggle(row))
                    .dimensions(this.width / 2 - 100, y, 200, 20).build();
            row.button = button;
            this.addDrawableChild(button);
            rows.add(row);
            y += 24;
        }

        this.addDrawableChild(ButtonWidget.builder(Text.literal("Apply & Reload"), b -> applyAndReload())
                .dimensions(this.width / 2 - 100, this.height - 50, 95, 20).build());

        this.addDrawableChild(ButtonWidget.builder(Text.literal("Back"), b -> this.client.setScreen(parent))
                .dimensions(this.width / 2 + 5, this.height - 50, 95, 20).build());
    }

    private Text rowLabel(ResourcePackProfile profile, boolean enabled) {
        String prefix = enabled ? "[ON] " : "[off] ";
        return Text.literal(prefix + profile.getDisplayName().getString());
    }

    private void toggle(ToggleRow row) {
        row.enabled = !row.enabled;
        row.button.setMessage(rowLabel(row.profile, row.enabled));
    }

    private void applyAndReload() {
        ResourcePackManager manager = this.client.getResourcePackManager();
        List<String> enabledIds = new ArrayList<>();
        for (ToggleRow row : rows) {
            if (row.enabled) enabledIds.add(row.profile.getId());
        }
        manager.setEnabledProfiles(enabledIds);
        this.client.reloadResources();
    }

    @Override
    public void render(DrawContext context, int mouseX, int mouseY, float delta) {
        super.render(context, mouseX, mouseY, delta);
        context.drawCenteredTextWithShadow(this.textRenderer, this.title, this.width / 2, 15, 0xFFFFFF);
    }

    private static class ToggleRow {
        final ResourcePackProfile profile;
        boolean enabled;
        ButtonWidget button;

        ToggleRow(ResourcePackProfile profile, boolean enabled) {
            this.profile = profile;
            this.enabled = enabled;
        }
    }
}
