package net.multyfora.modpackpresets.preset;

import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.network.chat.Component;
import net.multyfora.modpackpresets.ModpackPresets;
import net.multyfora.modpackpresets.screen.PresetSelectionScreen;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ScreenEvent;

@EventBusSubscriber(modid = ModpackPresets.MODID, value = Dist.CLIENT)
public class PresetButton {

    @SubscribeEvent
    public static void onScreenInit(ScreenEvent.Init.Post event) {
        Screen screen = event.getScreen();

        if (screen instanceof TitleScreen) {
            event.addListener(Button.builder(
                            Component.literal("Mod Presets"),
                            button -> screen.getMinecraft().setScreen(new PresetSelectionScreen(screen))
                    )
                    .bounds(screen.width / 2 - 100, screen.height / 4 + 48 + 72 + 12 + 24 + 5, 200, 20)
                    .build());
        }
    }
}
