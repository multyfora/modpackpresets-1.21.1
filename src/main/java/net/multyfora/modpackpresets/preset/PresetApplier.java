package net.multyfora.modpackpresets.preset;

import net.minecraft.client.Minecraft;
import net.minecraft.client.Options;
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
                    case "entityshadows" -> options.entityShadows().set(Boolean.parseBoolean(value));
                    case "fov" -> options.fov().set(Integer.parseInt(value));
                    case "gamma" -> options.gamma().set(Double.parseDouble(value));
                    case "fullscreen" -> options.fullscreen().set(Boolean.parseBoolean(value));
                    case "particles" -> LOGGER.warn("Particles setting is not directly supported in game options");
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
