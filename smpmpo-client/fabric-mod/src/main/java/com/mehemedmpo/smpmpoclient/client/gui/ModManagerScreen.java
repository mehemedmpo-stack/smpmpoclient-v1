package com.mehemedmpo.smpmpoclient.client.gui;

import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.text.Text;

import java.io.File;
import java.util.ArrayList;
import java.util.List;

/**
 * Lets the player see which .jar mods are installed and toggle them
 * on/off by renaming the file (disabled mods get a ".disabled" suffix,
 * which Fabric Loader ignores). Fabric cannot hot-swap mods while the
 * game is running, so toggling here takes effect on the NEXT game launch
 * - this screen is upfront about that rather than pretending otherwise.
 */
public class ModManagerScreen extends Screen {

    private final Screen parent;
    private final List<ModRow> rows = new ArrayList<>();
    private boolean anyChanges = false;

    public ModManagerScreen(Screen parent) {
        super(Text.literal("Mod Manager"));
        this.parent = parent;
    }

    @Override
    protected void init() {
        File modsFolder = FabricLoader.getInstance().getGameDir().resolve("mods").toFile();
        File[] files = modsFolder.listFiles((dir, name) -> name.endsWith(".jar") || name.endsWith(".jar.disabled"));

        int y = 40;
        if (files != null) {
            for (File file : files) {
                boolean enabled = file.getName().endsWith(".jar");
                ModRow row = new ModRow(file, enabled);
                ButtonWidget button = ButtonWidget.builder(label(row), b -> toggle(row))
                        .dimensions(this.width / 2 - 120, y, 240, 20).build();
                row.button = button;
                this.addDrawableChild(button);
                rows.add(row);
                y += 24;
                if (y > this.height - 90) break; // keep it on one screen; a scrollable list is a future improvement
            }
        }

        this.addDrawableChild(ButtonWidget.builder(Text.literal("Back (restart to apply changes)"), b ->
                this.client.setScreen(parent))
                .dimensions(this.width / 2 - 120, this.height - 40, 240, 20).build());
    }

    private Text label(ModRow row) {
        String name = row.file.getName().replace(".disabled", "");
        return Text.literal((row.enabled ? "[ON] " : "[off] ") + name);
    }

    private void toggle(ModRow row) {
        try {
            File target = row.enabled
                    ? new File(row.file.getParentFile(), row.file.getName() + ".disabled")
                    : new File(row.file.getParentFile(), row.file.getName().replace(".disabled", ""));

            if (row.file.renameTo(target)) {
                row.file = target;
                row.enabled = !row.enabled;
                row.button.setMessage(label(row));
                anyChanges = true;
            }
        } catch (Exception ignored) {
            // File might be locked/in-use - leave it as-is, player can retry.
        }
    }

    @Override
    public void render(DrawContext context, int mouseX, int mouseY, float delta) {
        super.render(context, mouseX, mouseY, delta);
        context.drawCenteredTextWithShadow(this.textRenderer, this.title, this.width / 2, 15, 0xFFFFFF);
        if (anyChanges) {
            context.drawCenteredTextWithShadow(this.textRenderer,
                    Text.literal("Restart the game for changes to take effect"),
                    this.width / 2, this.height - 55, 0xFFFF55);
        }
    }

    private static class ModRow {
        File file;
        boolean enabled;
        ButtonWidget button;

        ModRow(File file, boolean enabled) {
            this.file = file;
            this.enabled = enabled;
        }
    }
}
