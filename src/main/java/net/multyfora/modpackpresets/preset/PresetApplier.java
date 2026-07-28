package net.multyfora.modpackpresets.preset;

import net.minecraft.client.AttackIndicatorStatus;
import net.minecraft.client.CloudStatus;
import net.minecraft.client.GraphicsStatus;
import net.minecraft.client.Minecraft;
import net.minecraft.client.NarratorStatus;
import net.minecraft.client.Options;
import net.minecraft.client.ParticleStatus;
import net.minecraft.client.PrioritizeChunkUpdates;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.player.ChatVisiblity;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.fml.ModList;
import net.neoforged.fml.loading.FMLEnvironment;
import net.neoforged.fml.loading.FMLPaths;
import net.neoforged.neoforgespi.language.IModInfo;

import java.io.IOException;
import java.nio.file.*;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.regex.Pattern;
import java.util.stream.Stream;

import static net.multyfora.modpackpresets.ModpackPresets.LOGGER;

public class PresetApplier {
    private static final Path MODS_PATH = FMLPaths.MODSDIR.get();
    private static final Path CONFIG_PATH = FMLPaths.CONFIGDIR.get();
    private static final Path GAME_DIR = FMLPaths.GAMEDIR.get();
    private static final Path CUSTOM_RESOURCE_PACKS = CONFIG_PATH.resolve("modpack_presets").resolve("resourcepacks");
    private static final Path CUSTOM_DATA_PACKS = CONFIG_PATH.resolve("modpack_presets").resolve("datapacks");
    private static final Path RESOURCE_PACKS_DIR = GAME_DIR.resolve("resourcepacks");
    private static final Path GLOBAL_DATA_PACKS_DIR = GAME_DIR.resolve("global_datapacks");

    public static void applyOption(PresetOption option) {
        for (String modId : option.enableMods) {
            setModEnabled(modId, true);
        }
        for (String modId : option.disableMods) {
            setModEnabled(modId, false);
        }

        for (Map.Entry<String, Map<String, String>> entry : option.modConfigs.entrySet()) {
            applyModConfig(entry.getKey(), entry.getValue());
        }

        applyGameSettings(option.gameSettings);

        applyResourcePacks(option.enableResourcePacks, option.disableResourcePacks);
        applyDataPacks(option.enableDataPacks, option.disableDataPacks);
    }

    private static void setModEnabled(String modId, boolean enabled) {
        Path modPath = findModPath(modId);
        if (modPath == null) {
            boolean existsInModList = ModList.get().getMods().stream()
                    .anyMatch(mod -> mod.getModId().equals(modId));
            if (existsInModList) {
                LOGGER.debug("Cannot toggle mod '{}' because it is bundled inside another jar", modId);
            } else {
                LOGGER.warn("Mod not found for enable/disable: {}", modId);
            }
            return;
        }
        try {
            String name = modPath.getFileName().toString();
            if (enabled && name.endsWith(".jar.disabled")) {
                Path newPath = modPath.resolveSibling(name.substring(0, name.length() - ".disabled".length()));
                Files.move(modPath, newPath, StandardCopyOption.REPLACE_EXISTING);
                LOGGER.info("Enabled mod: {}", modId);
            } else if (!enabled && name.endsWith(".jar")) {
                Path newPath = modPath.resolveSibling(name + ".disabled");
                Files.move(modPath, newPath, StandardCopyOption.REPLACE_EXISTING);
                LOGGER.info("Disabled mod: {}", modId);
            }
        } catch (UnsupportedOperationException e) {
            LOGGER.warn("Cannot toggle mod {} because it is bundled inside another jar: {}", modId, e.getMessage());
        } catch (IOException e) {
            LOGGER.error("Failed to toggle mod {}: {}", modId, e.getMessage(), e);
        }
    }

    private static Path findModPath(String modId) {
        Optional<IModInfo> modInfo = ModList.get().getMods().stream()
                .filter(mod -> mod.getModId().equals(modId))
                .findFirst();

        if (modInfo.isPresent()) {
            Path path = modInfo.get().getOwningFile().getFile().getFilePath();
            if (path.getFileSystem() == FileSystems.getDefault() && Files.exists(path)) {
                return path;
            }
            LOGGER.debug("Mod '{}' is bundled inside another jar and cannot be toggled individually", modId);
        }

        String lowerModId = modId.toLowerCase();
        String normalizedSearchId = lowerModId.replace('_', '-');
        Set<String> knownModIds = new java.util.HashSet<>();
        for (var mod : ModList.get().getMods()) {
            knownModIds.add(mod.getModId().toLowerCase().replace('_', '-'));
        }

        try (Stream<Path> stream = Files.list(MODS_PATH)) {
            return stream.filter(path -> {
                        String name = path.getFileName().toString();
                        if (!ModFileMatcher.isModJarFile(name)) return false;
                        String normalizedBase = ModFileMatcher.getNormalizedBase(name);
                        return ModFileMatcher.matchesModId(normalizedBase, normalizedSearchId, knownModIds);
                    })
                    .findFirst()
                    .orElse(null);
        } catch (IOException e) {
            LOGGER.error("Failed to list mods directory: {}", e.getMessage(), e);
            return null;
        }
    }

    private static void applyModConfig(String modId, Map<String, String> settings) {
        Path configFile = findConfigFile(modId);
        if (configFile == null) {
            LOGGER.warn("Config file not found for mod: {}", modId);
            return;
        }
        try {
            String content = Files.readString(configFile);
            String original = content;

            for (Map.Entry<String, String> setting : settings.entrySet()) {
                String key = Pattern.quote(setting.getKey());
                String value = setting.getValue();
                content = content.replaceAll(
                        "(?m)^[ \t]*" + key + "[ \t]*=.*$",
                        setting.getKey() + " = " + value
                );
            }

            if (!content.equals(original)) {
                Files.copy(configFile, configFile.resolveSibling(configFile.getFileName() + ".bak"),
                        StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.COPY_ATTRIBUTES);
                Files.writeString(configFile, content);
                LOGGER.info("Updated config for mod: {}", modId);
            }
        } catch (IOException e) {
            LOGGER.error("Failed to apply config for mod {}: {}", modId, e.getMessage(), e);
        }
    }

    private static Path findConfigFile(String modId) {
        Path toml = CONFIG_PATH.resolve(modId + ".toml");
        if (Files.exists(toml)) return toml;
        Path props = CONFIG_PATH.resolve(modId + ".properties");
        if (Files.exists(props)) return props;
        Path commonToml = CONFIG_PATH.resolve(modId + "-common.toml");
        if (Files.exists(commonToml)) return commonToml;
        Path commonProps = CONFIG_PATH.resolve(modId + "-common.properties");
        if (Files.exists(commonProps)) return commonProps;
        return null;
    }

    private static void applyGameSettings(Map<String, String> settings) {
        if (settings.isEmpty()) return;
        Minecraft mc = Minecraft.getInstance();
        Options options = mc.options;

        for (Map.Entry<String, String> entry : settings.entrySet()) {
            String key = entry.getKey().toLowerCase();
            String value = entry.getValue();
            try {
                switch (key) {
                    case "renderdistance" -> options.renderDistance().set(Integer.parseInt(value));
                    case "simulationdistance" -> options.simulationDistance().set(Integer.parseInt(value));
                    case "frameratelimit" -> options.framerateLimit().set(Integer.parseInt(value));
                    case "mipmaplevels" -> options.mipmapLevels().set(Integer.parseInt(value));
                    case "biomeblendradius" -> options.biomeBlendRadius().set(Integer.parseInt(value));
                    case "guiscale" -> options.guiScale().set(Integer.parseInt(value));
                    case "fov" -> options.fov().set(Integer.parseInt(value));
                    case "menubackgroundblurriness" -> options.menuBackgroundBlurriness().set(Integer.parseInt(value));

                    case "gamma" -> options.gamma().set(Double.parseDouble(value));
                    case "sensitivity" -> options.sensitivity().set(Double.parseDouble(value));
                    case "entitydistancescaling" -> options.entityDistanceScaling().set(Double.parseDouble(value));
                    case "mousewheelsensitivity" -> options.mouseWheelSensitivity().set(Double.parseDouble(value));
                    case "chatopacity" -> options.chatOpacity().set(Double.parseDouble(value));
                    case "chatlinespacing" -> options.chatLineSpacing().set(Double.parseDouble(value));
                    case "chatscale" -> options.chatScale().set(Double.parseDouble(value));
                    case "chatwidth" -> options.chatWidth().set(Double.parseDouble(value));
                    case "chatheightunfocused" -> options.chatHeightUnfocused().set(Double.parseDouble(value));
                    case "chatheightfocused" -> options.chatHeightFocused().set(Double.parseDouble(value));
                    case "chatdelay" -> options.chatDelay().set(Double.parseDouble(value));
                    case "notificationdisplaytime" -> options.notificationDisplayTime().set(Double.parseDouble(value));
                    case "textbackgroundopacity" -> options.textBackgroundOpacity().set(Double.parseDouble(value));
                    case "panoramaspeed" -> options.panoramaSpeed().set(Double.parseDouble(value));
                    case "screeneffectscale" -> options.screenEffectScale().set(Double.parseDouble(value));
                    case "foveffectscale" -> options.fovEffectScale().set(Double.parseDouble(value));
                    case "darknesseffectscale" -> options.darknessEffectScale().set(Double.parseDouble(value));
                    case "glintspeed" -> options.glintSpeed().set(Double.parseDouble(value));
                    case "glintstrength" -> options.glintStrength().set(Double.parseDouble(value));
                    case "damagetiltstrength" -> options.damageTiltStrength().set(Double.parseDouble(value));

                    case "entityshadows" -> options.entityShadows().set(Boolean.parseBoolean(value));
                    case "fullscreen" -> options.fullscreen().set(Boolean.parseBoolean(value));
                    case "darkmojangstudiosbackground" -> options.darkMojangStudiosBackground().set(Boolean.parseBoolean(value));
                    case "hidelightningflash" -> options.hideLightningFlash().set(Boolean.parseBoolean(value));
                    case "hidesplashtexts" -> options.hideSplashTexts().set(Boolean.parseBoolean(value));
                    case "ambientocclusion" -> options.ambientOcclusion().set(Boolean.parseBoolean(value));
                    case "highcontrast" -> options.highContrast().set(Boolean.parseBoolean(value));
                    case "narratorhotkey" -> options.narratorHotkey().set(Boolean.parseBoolean(value));
                    case "rawmouseinput" -> options.rawMouseInput().set(Boolean.parseBoolean(value));
                    case "autojump" -> options.autoJump().set(Boolean.parseBoolean(value));
                    case "operatoritemstab" -> options.operatorItemsTab().set(Boolean.parseBoolean(value));
                    case "autosuggestions" -> options.autoSuggestions().set(Boolean.parseBoolean(value));
                    case "chatcolors" -> options.chatColors().set(Boolean.parseBoolean(value));
                    case "chatlinks" -> options.chatLinks().set(Boolean.parseBoolean(value));
                    case "chatlinksprompt" -> options.chatLinksPrompt().set(Boolean.parseBoolean(value));
                    case "enablevsync" -> options.enableVsync().set(Boolean.parseBoolean(value));
                    case "forceunicodefont" -> options.forceUnicodeFont().set(Boolean.parseBoolean(value));
                    case "japaneseglyphvariants" -> options.japaneseGlyphVariants().set(Boolean.parseBoolean(value));
                    case "invertymouse" -> options.invertYMouse().set(Boolean.parseBoolean(value));
                    case "discretemousescroll" -> options.discreteMouseScroll().set(Boolean.parseBoolean(value));
                    case "realmsnotifications" -> options.realmsNotifications().set(Boolean.parseBoolean(value));
                    case "allowserverlisting" -> options.allowServerListing().set(Boolean.parseBoolean(value));
                    case "reduceddebuginfo" -> options.reducedDebugInfo().set(Boolean.parseBoolean(value));
                    case "showsubtitles" -> options.showSubtitles().set(Boolean.parseBoolean(value));
                    case "directionalaudio" -> options.directionalAudio().set(Boolean.parseBoolean(value));
                    case "backgroundforchatonly" -> options.backgroundForChatOnly().set(Boolean.parseBoolean(value));
                    case "touchscreen" -> options.touchscreen().set(Boolean.parseBoolean(value));
                    case "bobview" -> options.bobView().set(Boolean.parseBoolean(value));
                    case "togglecrouch" -> options.toggleCrouch().set(Boolean.parseBoolean(value));
                    case "togglesprint" -> options.toggleSprint().set(Boolean.parseBoolean(value));
                    case "hidematchednames" -> options.hideMatchedNames().set(Boolean.parseBoolean(value));
                    case "showautosaveindicator" -> options.showAutosaveIndicator().set(Boolean.parseBoolean(value));
                    case "onlyshowsecurechat" -> options.onlyShowSecureChat().set(Boolean.parseBoolean(value));
                    case "telemetryoptinextra" -> options.telemetryOptInExtra().set(Boolean.parseBoolean(value));

                    case "cloudstatus" -> options.cloudStatus().set(CloudStatus.valueOf(value.toUpperCase()));
                    case "graphicsmode" -> options.graphicsMode().set(GraphicsStatus.valueOf(value.toUpperCase()));
                    case "particles" -> options.particles().set(ParticleStatus.valueOf(value.toUpperCase()));
                    case "attackindicator" -> options.attackIndicator().set(AttackIndicatorStatus.valueOf(value.toUpperCase()));
                    case "prioritizechunkupdates" -> options.prioritizeChunkUpdates().set(PrioritizeChunkUpdates.valueOf(value.toUpperCase()));
                    case "mainhand" -> options.mainHand().set(HumanoidArm.valueOf(value.toUpperCase()));
                    case "chatvisibility" -> options.chatVisibility().set(ChatVisiblity.valueOf(value.toUpperCase()));
                    case "narrator" -> options.narrator().set(NarratorStatus.valueOf(value.toUpperCase()));

                    case "sounddevice" -> options.soundDevice().set(value);

                    case "soundcategory_master" -> options.getSoundSourceOptionInstance(SoundSource.MASTER).set(Double.parseDouble(value));
                    case "soundcategory_music" -> options.getSoundSourceOptionInstance(SoundSource.MUSIC).set(Double.parseDouble(value));
                    case "soundcategory_record" -> options.getSoundSourceOptionInstance(SoundSource.RECORDS).set(Double.parseDouble(value));
                    case "soundcategory_weather" -> options.getSoundSourceOptionInstance(SoundSource.WEATHER).set(Double.parseDouble(value));
                    case "soundcategory_block" -> options.getSoundSourceOptionInstance(SoundSource.BLOCKS).set(Double.parseDouble(value));
                    case "soundcategory_hostile" -> options.getSoundSourceOptionInstance(SoundSource.HOSTILE).set(Double.parseDouble(value));
                    case "soundcategory_neutral" -> options.getSoundSourceOptionInstance(SoundSource.NEUTRAL).set(Double.parseDouble(value));
                    case "soundcategory_player" -> options.getSoundSourceOptionInstance(SoundSource.PLAYERS).set(Double.parseDouble(value));
                    case "soundcategory_ambient" -> options.getSoundSourceOptionInstance(SoundSource.AMBIENT).set(Double.parseDouble(value));
                    case "soundcategory_voice" -> options.getSoundSourceOptionInstance(SoundSource.VOICE).set(Double.parseDouble(value));

                    case "difficulty" -> LOGGER.warn("Difficulty requires world context and cannot be set via options");
                    default -> LOGGER.warn("Unknown game setting: {}", key);
                }
            } catch (Exception e) {
                LOGGER.error("Failed to apply game setting {} = {}: {}", key, value, e.getMessage(), e);
            }
        }
        options.save();
    }

    private static void applyResourcePacks(List<String> enablePacks, List<String> disablePacks) {
        for (String packName : enablePacks) {
            Path src = CUSTOM_RESOURCE_PACKS.resolve(packName);
            if (!Files.exists(src)) {
                LOGGER.warn("Custom resource pack not found: {}", src);
                continue;
            }
            try {
                copyPack(src, RESOURCE_PACKS_DIR.resolve(packName));
                LOGGER.info("Installed resource pack: {}", packName);
            } catch (IOException e) {
                LOGGER.error("Failed to install resource pack {}: {}", packName, e.getMessage(), e);
            }
        }

        for (String packName : disablePacks) {
            try {
                Path target = RESOURCE_PACKS_DIR.resolve(packName);
                if (Files.exists(target)) {
                    deleteRecursively(target);
                }
            } catch (IOException e) {
                LOGGER.warn("Failed to delete resource pack file {}: {}", packName, e.getMessage());
            }
        }

        if (FMLEnvironment.dist.isClient()) {
            applyResourcePacksClient(enablePacks, disablePacks);
        }
    }

    private static void applyResourcePacksClient(List<String> enablePacks, List<String> disablePacks) {
        Minecraft mc = Minecraft.getInstance();
        Options options = mc.options;
        boolean changed = false;

        for (String packName : enablePacks) {
            String packKey = "file/" + packName;
            if (!options.resourcePacks.contains(packKey)) {
                options.resourcePacks.add(packKey);
                changed = true;
                LOGGER.info("Enabled resource pack in options: {}", packName);
            }
        }

        for (String packName : disablePacks) {
            boolean removed = options.resourcePacks.remove("file/" + packName)
                    | options.resourcePacks.remove(packName);
            if (removed) {
                changed = true;
                LOGGER.info("Disabled resource pack in options: {}", packName);
            }
        }

        if (changed) {
            options.save();
            mc.reloadResourcePacks();
        }
    }

    private static void applyDataPacks(List<String> enablePacks, List<String> disablePacks) {
        boolean changed = false;

        for (String packName : enablePacks) {
            Path src = CUSTOM_DATA_PACKS.resolve(packName);
            if (!Files.exists(src)) {
                LOGGER.warn("Custom data pack not found: {}", src);
                continue;
            }
            try {
                copyPack(src, GLOBAL_DATA_PACKS_DIR.resolve(packName));
                changed = true;
                LOGGER.info("Installed data pack: {}", packName);
            } catch (IOException e) {
                LOGGER.error("Failed to install data pack {}: {}", packName, e.getMessage(), e);
            }
        }

        for (String packName : disablePacks) {
            try {
                Path target = GLOBAL_DATA_PACKS_DIR.resolve(packName);
                if (Files.exists(target)) {
                    deleteRecursively(target);
                    changed = true;
                    LOGGER.info("Removed data pack: {}", packName);
                }
            } catch (IOException e) {
                LOGGER.warn("Failed to remove data pack {}: {}", packName, e.getMessage());
            }
        }

        if (changed) {
            if (Minecraft.getInstance().getSingleplayerServer() != null) {
                LOGGER.info("Data packs changed. Use /reload in-game or restart the world to apply them.");
            } else {
                LOGGER.info("Data packs installed to {}. They will apply on next world load.", GLOBAL_DATA_PACKS_DIR);
            }
        }
    }

    static String copyPack(Path source, Path target) throws IOException {
        return PackFileUtils.copyPack(source, target);
    }

    static void deleteRecursively(Path path) throws IOException {
        PackFileUtils.deleteRecursively(path);
    }
}
