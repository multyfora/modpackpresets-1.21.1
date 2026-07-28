package net.multyfora.modpackpresets.screen;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.multyfora.modpackpresets.preset.PresetOption;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

public class PresetOptionDetailScreen extends Screen {
    private static final int TITLE_COLOR = 0xFFAA00;
    private static final int SECTION_COLOR = 0xFFDD88;
    private static final int VALUE_COLOR = 0xFFFFFF;
    private static final int SUBTLE_COLOR = 0xAAAAAA;
    private static final int POSITIVE_COLOR = 0x55FF55;
    private static final int NEGATIVE_COLOR = 0xFF5555;
    private static final int LABEL_COLOR = 0xCCCCCC;

    private final Screen parent;
    private final PresetOption option;
    private final List<String> lines = new ArrayList<>();
    private int scrollOffset;

    public PresetOptionDetailScreen(Screen parent, PresetOption option) {
        super(Component.literal(option.name));
        this.parent = parent;
        this.option = option;
        buildLines();
    }

    private void buildLines() {
        if (!option.enableMods.isEmpty()) {
            lines.add(""); lines.add("Enable Mods:");
            for (String s : option.enableMods) lines.add("\u2713 " + s);
        }
        if (!option.disableMods.isEmpty()) {
            lines.add(""); lines.add("Disable Mods:");
            for (String s : option.disableMods) lines.add("\u2717 " + s);
        }
        if (!option.modConfigs.isEmpty()) {
            lines.add(""); lines.add("Mod Config Changes:");
            for (Map.Entry<String, Map<String, String>> modEntry : option.modConfigs.entrySet()) {
                lines.add("  [" + modEntry.getKey() + "]");
                for (Map.Entry<String, String> cfg : modEntry.getValue().entrySet()) {
                    lines.add("    " + cfg.getKey() + " = " + cfg.getValue());
                }
            }
        }
        if (!option.gameSettings.isEmpty()) {
            lines.add(""); lines.add("Game Settings:");
            for (Map.Entry<String, String> e : option.gameSettings.entrySet()) {
                lines.add("  " + e.getKey() + " = " + e.getValue());
            }
        }
        if (!option.enableResourcePacks.isEmpty()) {
            lines.add(""); lines.add("Enable Resource Packs:");
            for (String s : option.enableResourcePacks) lines.add("  " + s);
        }
        if (!option.disableResourcePacks.isEmpty()) {
            lines.add(""); lines.add("Disable Resource Packs:");
            for (String s : option.disableResourcePacks) lines.add("  " + s);
        }
        if (!option.enableDataPacks.isEmpty()) {
            lines.add(""); lines.add("Enable Data Packs:");
            for (String s : option.enableDataPacks) lines.add("  " + s);
        }
        if (!option.disableDataPacks.isEmpty()) {
            lines.add(""); lines.add("Disable Data Packs:");
            for (String s : option.disableDataPacks) lines.add("  " + s);
        }
        if (lines.isEmpty()) {
            lines.add("No changes defined for this option.");
        }
    }

    @Override
    protected void init() {
        this.addRenderableWidget(Button.builder(
                        Component.literal("Back"),
                        button -> this.minecraft.setScreen(parent)
                )
                .bounds(this.width / 2 - 50, this.height - 28, 100, 20)
                .build());
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double scrollX, double scrollY) {
        scrollOffset = (int) Math.clamp(scrollOffset - scrollY * 12, 0, Math.max(0, getContentHeight() - (this.height - 60)));
        return true;
    }

    private int getContentHeight() {
        return lines.size() * (this.font.lineHeight + 2);
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        renderBackground(graphics, mouseX, mouseY, partialTick);
        super.render(graphics, mouseX, mouseY, partialTick);

        graphics.drawCenteredString(this.font, this.title, this.width / 2, 8, TITLE_COLOR);
        if (option.description != null) {
            graphics.drawCenteredString(this.font, option.description, this.width / 2, 22, SUBTLE_COLOR);
        }

        int y = 40 - scrollOffset;
        for (String line : lines) {
            if (y + this.font.lineHeight > 40 && y < this.height - 40) {
                int color = VALUE_COLOR;
                if (line.startsWith("Enable Mods:") || line.startsWith("Disable Mods:")
                        || line.startsWith("Mod Config Changes:") || line.startsWith("Game Settings:")
                        || line.startsWith("Enable") || line.startsWith("Disable")) {
                    color = SECTION_COLOR;
                } else if (line.startsWith("\u2713")) {
                    color = POSITIVE_COLOR;
                } else if (line.startsWith("\u2717")) {
                    color = NEGATIVE_COLOR;
                } else if (line.startsWith("  [") || line.startsWith("    ")) {
                    color = SUBTLE_COLOR;
                } else if (line.startsWith("  ")) {
                    color = LABEL_COLOR;
                }
                graphics.drawString(this.font, line, 16, y, color);
            }
            y += this.font.lineHeight + 2;
        }

        if (scrollOffset > 0) {
            graphics.drawString(this.font, "\u25B2", this.width - 14, 40, 0x888888);
        }
        if (y + 20 > this.height - 40) {
            graphics.drawString(this.font, "\u25BC", this.width - 14, this.height - 50, 0x888888);
        }
    }

    @Override
    public void renderBackground(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        super.renderBackground(graphics, mouseX, mouseY, partialTick);
        graphics.fillGradient(0, 0, this.width, this.height, 0x80000000, 0xC0000000);
    }
}
