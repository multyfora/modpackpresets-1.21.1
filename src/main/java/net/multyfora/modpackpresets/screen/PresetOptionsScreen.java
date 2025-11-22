package net.multyfora.modpackpresets.screen;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.ObjectSelectionList;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.multyfora.modpackpresets.config.PresetConfig;
import net.multyfora.modpackpresets.preset.ModPreset;
import net.multyfora.modpackpresets.preset.PresetApplier;
import net.multyfora.modpackpresets.preset.PresetOption;
import net.multyfora.modpackpresets.render.ImageTooltipRenderer;

public class PresetOptionsScreen extends Screen {
    private final Screen parent;
    private final ModPreset preset;
    private OptionListWidget optionList;

    public PresetOptionsScreen(Screen parent, ModPreset preset) {
        super(Component.literal(preset.name));
        this.parent = parent;
        this.preset = preset;
    }

    @Override
    protected void init() {
        this.optionList = new OptionListWidget(this.minecraft, this.width, this.height - 96, 32, 36);
        this.addRenderableWidget(this.optionList);

        // Back button (move it to the left)
        this.addRenderableWidget(Button.builder(
                        Component.literal("Back"),
                        button -> this.minecraft.setScreen(parent)
                )
                .bounds(this.width / 2 - 154, this.height - 28, 150, 20)
                .build());

        // ADD THIS: Reload Game button
        this.addRenderableWidget(Button.builder(
                        Component.literal("Reload Game"),
                        button -> {
                            // Save any pending changes
                            PresetConfig.saveConfig();
                            // Disconnect from current world/server if connected
                            if (this.minecraft.level != null) {
                                this.minecraft.level.disconnect();
                            }
                            // Schedule game reload
                            this.minecraft.execute(() -> {
                                this.minecraft.stop();
                            });
                        }
                )
                .bounds(this.width / 2 + 4, this.height - 28, 150, 20)
                .build());
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        super.render(graphics, mouseX, mouseY, partialTick);
        graphics.drawCenteredString(this.font, this.title, this.width / 2, 8, 0xFFFFFF);
        graphics.drawCenteredString(this.font,
                Component.literal("Click an option to apply it (Requires Restart)"),
                this.width / 2, 20, 0xAAAAAA);
    }

    private class OptionListWidget extends ObjectSelectionList<OptionListWidget.OptionEntry> {

        public OptionListWidget(net.minecraft.client.Minecraft mc, int width, int height, int y, int itemHeight) {
            super(mc, width, height, y, itemHeight);

            for (PresetOption option : preset.options) {
                this.addEntry(new OptionEntry(option));
            }
        }

        @Override
        protected int getScrollbarPosition() {
            return this.width - 6;
        }

        @Override
        public int getRowWidth() {
            return this.width - 12;
        }

        public class OptionEntry extends ObjectSelectionList.Entry<OptionEntry> {
            private final PresetOption option;
            private Button applyButton;
            private boolean isHovered = false;

            public OptionEntry(PresetOption option) {
                this.option = option;
            }

            @Override
            public void render(GuiGraphics graphics, int index, int top, int left, int width, int height,
                               int mouseX, int mouseY, boolean isMouseOver, float partialTick) {

                graphics.drawString(minecraft.font, option.name, left + 5, top + 5, 0xFFFFFF);

                String details = String.format("Mods: %d | Configs: %d | Settings: %d",
                        option.enableMods.size() + option.disableMods.size(),
                        option.modConfigs.size(),
                        option.gameSettings.size());
                graphics.drawString(minecraft.font, details, left + 5, top + 17, 0x808080);

                if (applyButton == null) {
                    applyButton = Button.builder(
                                    Component.literal("Apply"),
                                    button -> {
                                        PresetApplier.applyOption(option);
                                        minecraft.setScreen(PresetOptionsScreen.this);
                                    }
                            )
                            .bounds(left + width - 85, top + 2, 80, 20)
                            .build();
                }

                applyButton.setX(left + width - 85);
                applyButton.setY(top + 2);
                applyButton.render(graphics, mouseX, mouseY, partialTick);

                // Check if mouse is hovering over this entry
                isHovered = mouseX >= left && mouseX <= left + width &&
                        mouseY >= top && mouseY <= top + height;

                // Render image tooltip if hovering and image path exists
                if (isHovered && option.imagePath != null && !option.imagePath.isEmpty()) {
                    ImageTooltipRenderer.renderImageTooltip(graphics, option.imagePath,
                            mouseX, mouseY, PresetOptionsScreen.this.width, PresetOptionsScreen.this.height);
                }
            }

            @Override
            public boolean mouseClicked(double mouseX, double mouseY, int button) {
                if (applyButton != null) {
                    return applyButton.mouseClicked(mouseX, mouseY, button);
                }
                return false;
            }

            @Override
            public Component getNarration() {
                return Component.literal(option.name);
            }
        }

    }
}
