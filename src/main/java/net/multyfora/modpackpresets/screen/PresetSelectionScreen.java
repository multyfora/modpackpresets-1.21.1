package net.multyfora.modpackpresets.screen;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.ObjectSelectionList;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.multyfora.modpackpresets.preset.ModPreset;
import net.multyfora.modpackpresets.config.PresetConfig;

public class PresetSelectionScreen extends Screen {
    private final Screen parent;
    private PresetListWidget presetList;

    public PresetSelectionScreen(Screen parent) {
        super(Component.literal("Mod Presets"));
        this.parent = parent;
    }

    @Override
    protected void init() {
        this.presetList = new PresetListWidget(this.minecraft, this.width, this.height - 96, 32, 36);
        this.addRenderableWidget(this.presetList);


        // Done button
        this.addRenderableWidget(Button.builder(
                        Component.literal("Done"),
                        button -> this.minecraft.setScreen(parent)
                )
                .bounds(this.width / 2 + 4, this.height - 52, 150, 20)
                .build());

        // Reload presets button
        this.addRenderableWidget(Button.builder(
                        Component.literal("Reload Config"),
                        button -> {
                            PresetConfig.loadConfig();
                            this.minecraft.setScreen(new PresetSelectionScreen(parent));
                        }
                )
                .bounds(this.width / 2 - 154, this.height - 52, 150, 20)
                .build());
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        super.render(graphics, mouseX, mouseY, partialTick);
        graphics.drawCenteredString(this.font, this.title, this.width / 2, 8, 0xFFFFFF);
        graphics.drawCenteredString(this.font,
                Component.literal("Select a preset to view options"),
                this.width / 2, 20, 0xAAAAAA);
    }

    private class PresetListWidget extends ObjectSelectionList<PresetListWidget.PresetEntry> {

        public PresetListWidget(net.minecraft.client.Minecraft mc, int width, int height, int y, int itemHeight) {
            super(mc, width, height, y, itemHeight);

            for (ModPreset preset : PresetConfig.getPresets()) {
                this.addEntry(new PresetEntry(preset));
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

        public class PresetEntry extends ObjectSelectionList.Entry<PresetEntry> {
            private final ModPreset preset;
            private Button selectButton;

            public PresetEntry(ModPreset preset) {
                this.preset = preset;
            }

            @Override
            public void render(GuiGraphics graphics, int index, int top, int left, int width, int height,
                               int mouseX, int mouseY, boolean isMouseOver, float partialTick) {

                graphics.drawString(minecraft.font, preset.name, left + 5, top + 5, 0xFFFFFF);
                graphics.drawString(minecraft.font,
                        preset.options.size() + " options",
                        left + 5, top + 17, 0x808080);

                if (selectButton == null) {
                    selectButton = Button.builder(
                                    Component.literal("Select"),
                                    button -> minecraft.setScreen(new PresetOptionsScreen(PresetSelectionScreen.this, preset))
                            )
                            .bounds(left + width - 85, top + 2, 80, 20)
                            .build();

                }
                selectButton.setX(left + width - 85);
                selectButton.setY(top + 2);

                selectButton.render(graphics, mouseX, mouseY, partialTick);
            }

            @Override
            public boolean mouseClicked(double mouseX, double mouseY, int button) {
                if (selectButton != null && selectButton.mouseClicked(mouseX, mouseY, button)) {
                    return true;
                }
                return false;
            }

            @Override
            public Component getNarration() {
                return Component.literal(preset.name);
            }
        }
    }
}
