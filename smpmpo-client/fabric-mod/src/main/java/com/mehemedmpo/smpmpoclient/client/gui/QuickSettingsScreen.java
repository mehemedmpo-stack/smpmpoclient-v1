package com.mehemedmpo.smpmpoclient.client.gui;

import com.mehemedmpo.smpmpoclient.client.config.ClientConfig;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.text.Text;

import java.lang.reflect.Field;
import java.util.ArrayList;
import java.util.List;

/**
 * Auto-generates one toggle button per public boolean field in
 * ClientConfig via reflection - add a field there, it shows up here with
 * no changes needed in this file. Paginated (12 per page) rather than a
 * true scroll widget, to keep this simple and robust across screen sizes.
 */
public class QuickSettingsScreen extends Screen {

    private static final int ROWS_PER_PAGE = 12;

    private final Screen parent;
    private final List<Field> fields = new ArrayList<>();
    private int page = 0;

    public QuickSettingsScreen(Screen parent) {
        super(Text.literal("Quick Settings"));
        this.parent = parent;
        for (Field field : ClientConfig.class.getFields()) {
            if (field.getType() == boolean.class) fields.add(field);
        }
    }

    @Override
    protected void init() {
        this.clearChildren();

        int totalPages = Math.max(1, (int) Math.ceil(fields.size() / (double) ROWS_PER_PAGE));
        page = Math.max(0, Math.min(page, totalPages - 1));

        int start = page * ROWS_PER_PAGE;
        int end = Math.min(start + ROWS_PER_PAGE, fields.size());

        int y = 32;
        for (int i = start; i < end; i++) {
            Field field = fields.get(i);
            ButtonWidget button = ButtonWidget.builder(label(field), b -> toggle(field, (ButtonWidget) b))
                    .dimensions(this.width / 2 - 150, y, 300, 18).build();
            this.addDrawableChild(button);
            y += 20;
        }

        int navY = this.height - 56;
        this.addDrawableChild(ButtonWidget.builder(Text.literal("<< Prev"), b -> { page--; init(); })
                .dimensions(this.width / 2 - 150, navY, 95, 20).build());
        this.addDrawableChild(ButtonWidget.builder(Text.literal("Next >>"), b -> { page++; init(); })
                .dimensions(this.width / 2 + 55, navY, 95, 20).build());

        this.addDrawableChild(ButtonWidget.builder(Text.literal("Back"), b -> {
                    ClientConfig.save();
                    this.client.setScreen(parent);
                })
                .dimensions(this.width / 2 - 150, this.height - 30, 300, 20).build());
    }

    private Text label(Field field) {
        boolean value;
        try {
            value = field.getBoolean(ClientConfig.INSTANCE);
        } catch (IllegalAccessException e) {
            value = false;
        }
        return Text.literal((value ? "[ON] " : "[off] ") + humanize(field.getName()));
    }

    private void toggle(Field field, ButtonWidget button) {
        try {
            boolean current = field.getBoolean(ClientConfig.INSTANCE);
            field.setBoolean(ClientConfig.INSTANCE, !current);
            button.setMessage(label(field));
        } catch (IllegalAccessException ignored) {
            // Shouldn't happen - all fields here are public - but don't crash the menu if it does.
        }
    }

    /** "showArmorDurability" -> "Show Armor Durability" */
    private String humanize(String fieldName) {
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < fieldName.length(); i++) {
            char c = fieldName.charAt(i);
            if (i == 0) {
                sb.append(Character.toUpperCase(c));
            } else if (Character.isUpperCase(c)) {
                sb.append(' ').append(c);
            } else {
                sb.append(c);
            }
        }
        return sb.toString();
    }

    @Override
    public void render(DrawContext context, int mouseX, int mouseY, float delta) {
        super.render(context, mouseX, mouseY, delta);
        context.drawCenteredTextWithShadow(this.textRenderer, this.title, this.width / 2, 10, 0xFFFFFF);

        int totalPages = Math.max(1, (int) Math.ceil(fields.size() / (double) ROWS_PER_PAGE));
        context.drawCenteredTextWithShadow(this.textRenderer,
                Text.literal("Page " + (page + 1) + " / " + totalPages + " (" + fields.size() + " settings)"),
                this.width / 2, this.height - 78, 0xAAAAAA);
    }

    @Override
    public boolean shouldPause() {
        return false;
    }
}
