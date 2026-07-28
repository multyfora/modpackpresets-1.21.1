package net.multyfora.modpackpresets.screen;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.ObjectSelectionList;
import net.minecraft.client.gui.screens.ConfirmScreen;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.multyfora.modpackpresets.config.PresetConfig;
import net.multyfora.modpackpresets.config.PresetState;
import net.multyfora.modpackpresets.preset.ModPreset;

public class PresetSelectionScreen extends Screen {
    private static final int TITLE_COLOR = 0xFFAA00;
    private static final int SUBTITLE_COLOR = 0xAAAAAA;
    private static final int ACTIVE_BADGE_COLOR = 0xFF00AA00;

    private final Screen parent;
    private PresetListWidget presetList;

    public PresetSelectionScreen(Screen parent) {
        super(Component.literal("Mod Presets"));
        this.parent = parent;
    }

    @Override
    protected void init() {
        this.presetList = new PresetListWidget(this.minecraft, this.width, this.height - 96, 40, 40);
        this.addRenderableWidget(this.presetList);

        this.addRenderableWidget(Button.builder(
                        Component.literal("Done"),
                        button -> this.onClose()
                )
                .bounds(this.width / 2 + 4, this.height - 36, 150, 20)
                .build());

        this.addRenderableWidget(Button.builder(
                        Component.literal("Reload Config"),
                        button -> {
                            PresetConfig.loadConfig();
                            this.minecraft.setScreen(new PresetSelectionScreen(parent));
                        }
                )
                .bounds(this.width / 2 - 154, this.height - 36, 150, 20)
                .build());
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        renderBackground(graphics, mouseX, mouseY, partialTick);
        super.render(graphics, mouseX, mouseY, partialTick);

        graphics.drawCenteredString(this.font, this.title, this.width / 2, 8, TITLE_COLOR);
        graphics.drawCenteredString(this.font,
                Component.literal("Select a preset to view and apply options"),
                this.width / 2, 22, SUBTITLE_COLOR);
    }

    @Override
    public void onClose() {
        if (PresetState.isRestartRequired()) {
            this.minecraft.setScreen(new ConfirmScreen(
                    confirmed -> {
                        if (confirmed) {
                            if (this.minecraft.level != null) {
                                this.minecraft.level.disconnect();
                            }
                            this.minecraft.stop();
                        } else {
                            this.minecraft.setScreen(parent);
                        }
                    },
                    Component.literal("Restart Required"),
                    Component.literal("Mod changes need a restart to take effect. Restart now?"),
                    Component.literal("Restart"),
                    Component.literal("Leave")
            ));
        } else {
            this.minecraft.setScreen(parent);
        }
    }

    @Override
    public void renderBackground(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        super.renderBackground(graphics, mouseX, mouseY, partialTick);
        graphics.fillGradient(0, 0, this.width, this.height, 0x80000000, 0xC0000000);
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
            return this.width - 16;
        }

        @Override
        public int getRowLeft() {
            return 8;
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

                boolean hasActive = PresetState.getAppliedOption(preset.name) != null;
                int bgColor = hasActive ? 0x2200AA00 : (isMouseOver ? 0x22FFFFFF : 0x11000000);
                graphics.fill(left, top, left + width, top + height, bgColor);
                graphics.fill(left, top + height - 1, left + width, top + height, 0x30FFFFFF);

                graphics.drawString(minecraft.font, preset.name, left + 8, top + 6, TITLE_COLOR);

                String info;
                if (hasActive) {
                    info = "\u2713 " + PresetState.getAppliedOption(preset.name);
                } else {
                    info = preset.description != null ? preset.description : preset.options.size() + " options";
                }
                graphics.drawString(minecraft.font, info, left + 8, top + 20, hasActive ? ACTIVE_BADGE_COLOR : SUBTITLE_COLOR);

                if (selectButton == null) {
                    selectButton = Button.builder(
                                    Component.literal("Select"),
                                    button -> minecraft.setScreen(new PresetOptionsScreen(PresetSelectionScreen.this, preset))
                            )
                            .bounds(left + width - 85, top + (height - 20) / 2, 75, 20)
                            .build();
                }
                selectButton.setX(left + width - 90);
                selectButton.setY(top + (height - 20) / 2);
                selectButton.render(graphics, mouseX, mouseY, partialTick);
            }

            @Override
            public boolean mouseClicked(double mouseX, double mouseY, int button) {
                if (selectButton != null && selectButton.mouseClicked(mouseX, mouseY, button)) {
                    return true;
                }
                return super.mouseClicked(mouseX, mouseY, button);
            }

            @Override
            public Component getNarration() {
                return Component.literal(preset.name);
            }
        }
    }
}
