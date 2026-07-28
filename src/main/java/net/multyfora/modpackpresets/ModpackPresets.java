package net.multyfora.modpackpresets;

import org.slf4j.Logger;

import com.mojang.logging.LogUtils;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.event.lifecycle.FMLCommonSetupEvent;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.server.ServerStartingEvent;

import java.util.ArrayList;
import java.util.List;

@Mod(ModpackPresets.MODID)
public class ModpackPresets {
    public static final String MODID = "modpack_presets";
    public static final Logger LOGGER = LogUtils.getLogger();
    private static final List<String> configErrors = new ArrayList<>();

    public ModpackPresets(IEventBus modEventBus, ModContainer modContainer) {
        modEventBus.addListener(this::commonSetup);
        NeoForge.EVENT_BUS.register(this);
    }

    private void commonSetup(FMLCommonSetupEvent event) {
    }

    @SubscribeEvent
    public void onServerStarting(ServerStartingEvent event) {
        LOGGER.info("Modpack Presets loaded on server");
    }

    @SubscribeEvent
    public void onPlayerLogin(PlayerEvent.PlayerLoggedInEvent event) {
        if (!configErrors.isEmpty()) {
            var player = event.getEntity();
            for (var error : configErrors) {
                player.sendSystemMessage(Component.literal(error).withStyle(ChatFormatting.RED));
            }
        }
    }

    public static void addConfigError(String message) {
        configErrors.add(message);
        LOGGER.warn("Config error recorded: {}", message);
    }
}
