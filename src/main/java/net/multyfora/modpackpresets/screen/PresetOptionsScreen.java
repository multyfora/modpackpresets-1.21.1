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
import net.multyfora.modpackpresets.preset.PresetApplier;
import net.multyfora.modpackpresets.preset.PresetOption;
import net.multyfora.modpackpresets.render.ImageTooltipRenderer;

import java.util.ArrayList;
import java.util.List;

public class PresetOptionsScreen extends Screen {
    private static final int TITLE_COLOR = 0xFFAA00;
    private static final int SUBTITLE_COLOR = 0xAAAAAA;
    private static final int LABEL_COLOR = 0xCCCCCC;
    private static final int VALUE_COLOR = 0xFFFFFF;
    private static final int ACTIVE_BG = 0x2200AA00;
    private static final int HOVER_BG = 0x18FFFFFF;
    private static final int DEFAULT_BG = 0x0A000000;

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
        this.optionList = new OptionListWidget(this.minecraft, this.width, this.height - 96, 40, 68);
        this.addRenderableWidget(this.optionList);

        this.addRenderableWidget(Button.builder(
                        Component.literal("Back"),
                        button -> this.onClose()
                )
                .bounds(this.width / 2 - 154, this.height - 28, 150, 20)
                .build());

        this.addRenderableWidget(Button.builder(
                        Component.literal("Restart Game"),
                        button -> {
                            PresetConfig.saveConfig();
                            this.minecraft.setScreen(new ConfirmScreen(
                                    confirmed -> {
                                        if (confirmed) {
                                            if (this.minecraft.level != null) {
                                                this.minecraft.level.disconnect();
                                            }
                                            this.minecraft.stop();
                                        } else {
                                            this.minecraft.setScreen(this);
                                        }
                                    },
                                    Component.literal("Restart Game"),
                                    Component.literal("You need to restart Minecraft for some changes to take effect. Restart now?"),
                                    Component.literal("Restart"),
                                    Component.literal("Cancel")
                            ));
                        }
                )
                .bounds(this.width / 2 + 4, this.height - 28, 150, 20)
                .build());
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        renderBackground(graphics, mouseX, mouseY, partialTick);
        super.render(graphics, mouseX, mouseY, partialTick);

        graphics.drawCenteredString(this.font, this.title, this.width / 2, 8, TITLE_COLOR);
        if (preset.description != null) {
            graphics.drawCenteredString(this.font, preset.description, this.width / 2, 22, SUBTITLE_COLOR);
        } else {
            graphics.drawCenteredString(this.font,
                    Component.literal("Click an option to apply it (requires restart for mod toggles)"),
                    this.width / 2, 22, SUBTITLE_COLOR);
        }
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

    private static String formatChanges(PresetOption opt) {
        List<String> parts = new ArrayList<>();
        if (opt.enableMods != null && !opt.enableMods.isEmpty()) parts.add("+" + opt.enableMods.size() + " mods");
        if (opt.disableMods != null && !opt.disableMods.isEmpty()) parts.add("-" + opt.disableMods.size() + " mods");
        if (opt.modConfigs != null && !opt.modConfigs.isEmpty()) parts.add(opt.modConfigs.size() + " configs");
        if (opt.gameSettings != null && !opt.gameSettings.isEmpty()) parts.add(opt.gameSettings.size() + " settings");
        int packs = (opt.enableResourcePacks != null ? opt.enableResourcePacks.size() : 0)
                + (opt.disableResourcePacks != null ? opt.disableResourcePacks.size() : 0)
                + (opt.enableDataPacks != null ? opt.enableDataPacks.size() : 0)
                + (opt.disableDataPacks != null ? opt.disableDataPacks.size() : 0);
        if (packs > 0) parts.add(packs + " packs");
        return parts.isEmpty() ? "No changes" : String.join(", ", parts);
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
            return this.width - 16;
        }

        @Override
        public int getRowLeft() {
            return 8;
        }

        public class OptionEntry extends ObjectSelectionList.Entry<OptionEntry> {
            private final PresetOption option;
            private Button actionButton;
            private Button detailButton;
            private boolean isHovered;

            public OptionEntry(PresetOption option) {
                this.option = option;
            }

            @Override
            public void render(GuiGraphics graphics, int index, int top, int left, int width, int height,
                               int mouseX, int mouseY, boolean isMouseOver, float partialTick) {

                boolean isApplied = PresetState.isApplied(preset.name, option.name);
                isHovered = isMouseOver;

                int bgColor = isApplied ? ACTIVE_BG : (isMouseOver ? HOVER_BG : DEFAULT_BG);
                graphics.fill(left, top, left + width, top + height, bgColor);
                graphics.fill(left, top + height - 1, left + width, top + height, 0x15FFFFFF);

                graphics.drawString(minecraft.font, option.name, left + 8, top + 5, isApplied ? 0xFF55FF55 : VALUE_COLOR);

                if (option.description != null) {
                    graphics.drawString(minecraft.font, option.description, left + 8, top + 18, LABEL_COLOR);
                }

                String changes = formatChanges(option);
                graphics.drawString(minecraft.font, changes, left + 8, top + (option.description != null ? 30 : 20), SUBTITLE_COLOR);

                int btnRight = left + width - 8;

                if (detailButton == null) {
                    detailButton = Button.builder(
                                    Component.literal("\u2026"),
                                    btn -> minecraft.setScreen(new PresetOptionDetailScreen(PresetOptionsScreen.this, option))
                            )
                            .bounds(btnRight - 20, top + (height - 14) / 2, 14, 14)
                            .build();
                }
                detailButton.setX(btnRight - 20);
                detailButton.setY(top + (height - 14) / 2 + 3);
                detailButton.render(graphics, mouseX, mouseY, partialTick);

                if (actionButton == null) {
                    actionButton = Button.builder(
                                    Component.literal("Apply"),
                                    btn -> {
                                        PresetApplier.applyOption(option);
                                        boolean modsAffected = !option.enableMods.isEmpty() || !option.disableMods.isEmpty();
                                        PresetState.markApplied(preset.name, option.name, modsAffected);
                                        minecraft.setScreen(PresetOptionsScreen.this);
                                    }
                            )
                            .bounds(btnRight - 100, top + (height - 20) / 2, 75, 20)
                            .build();
                }

                actionButton.setX(btnRight - 100);
                actionButton.setY(top + (height - 20) / 2);

                if (isApplied) {
                    graphics.fill(actionButton.getX(), actionButton.getY(),
                            actionButton.getX() + actionButton.getWidth(), actionButton.getY() + actionButton.getHeight(),
                            0x4400AA00);
                    graphics.drawString(minecraft.font, "\u2713 Applied",
                            actionButton.getX() + 5, actionButton.getY() + 6, 0xFF55FF55);
                } else {
                    actionButton.render(graphics, mouseX, mouseY, partialTick);
                }

                if (isHovered && option.imagePath != null && !option.imagePath.isEmpty()) {
                    ImageTooltipRenderer.renderImageTooltip(graphics, option.imagePath,
                            mouseX, mouseY, PresetOptionsScreen.this.width, PresetOptionsScreen.this.height);
                }
            }

            @Override
            public boolean mouseClicked(double mouseX, double mouseY, int button) {
                if (detailButton != null && detailButton.mouseClicked(mouseX, mouseY, button)) {
                    return true;
                }
                if (actionButton != null && !PresetState.isApplied(preset.name, option.name)) {
                    return actionButton.mouseClicked(mouseX, mouseY, button);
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
