package net.multyfora.modpackpresets.preset;

import net.minecraft.client.Minecraft;
import net.minecraft.client.Options;
import net.neoforged.fml.ModList;
import net.neoforged.fml.loading.FMLPaths;
import net.neoforged.neoforgespi.language.IModInfo;

import java.io.*;
import java.nio.file.*;
import java.util.Map;
import java.util.Optional;

public class PresetApplier {
    private static final Path MODS_PATH = FMLPaths.MODSDIR.get();
    private static final Path CONFIG_PATH = FMLPaths.CONFIGDIR.get();

    public static void applyOption(PresetOption option) {
        // Apply mod enable/disable
        for (String modId : option.enableMods) {
            setModEnabled(modId, true);
        }
        for (String modId : option.disableMods) {
            setModEnabled(modId, false);
        }

        // Apply mod configs
        for (Map.Entry<String, Map<String, String>> entry : option.modConfigs.entrySet()) {
            String modId = entry.getKey();
            Map<String, String> settings = entry.getValue();
            applyModConfig(modId, settings);
        }

        // Apply game settings
        applyGameSettings(option.gameSettings);
    }

    private static void setModEnabled(String modId, boolean enabled) {
        Path modPath = findModPath(modId);
        if (modPath == null) return;

        try {
            String currentPath = modPath.toString();
            Path newPath;

            if (enabled && currentPath.endsWith(".jar.disabled")) {
                newPath = Path.of(currentPath.replace(".jar.disabled", ".jar"));
                Files.move(modPath, newPath, StandardCopyOption.REPLACE_EXISTING);
            } else if (!enabled && currentPath.endsWith(".jar")) {
                newPath = Path.of(currentPath + ".disabled");
                Files.move(modPath, newPath, StandardCopyOption.REPLACE_EXISTING);
            }
        } catch (IOException e) {
            e.printStackTrace();
        }
    }

    private static Path findModPath(String modId) {
        Optional<IModInfo> modInfo = ModList.get().getMods().stream()
                .filter(mod -> mod.getModId().equals(modId))
                .findFirst();

        if (modInfo.isPresent()) {
            return modInfo.get().getOwningFile().getFile().getFilePath();
        }

        // Check for disabled mods
        try {
            return Files.list(MODS_PATH)
                    .filter(path -> {
                        String name = path.getFileName().toString().toLowerCase();
                        return name.contains(modId.toLowerCase()) &&
                                (name.endsWith(".jar") || name.endsWith(".jar.disabled"));
                    })
                    .findFirst()
                    .orElse(null);
        } catch (IOException e) {
            e.printStackTrace();
            return null;
        }
    }

    private static void applyModConfig(String modId, Map<String, String> settings) {
        Path configFile = CONFIG_PATH.resolve(modId + ".toml");
        if (!Files.exists(configFile)) {
            configFile = CONFIG_PATH.resolve(modId + ".properties");
        }
        if (!Files.exists(configFile)) {
            configFile = CONFIG_PATH.resolve(modId + "-common.toml");
        }

        if (!Files.exists(configFile)) {
            System.err.println("Config file not found for mod: " + modId);
            return;
        }

        try {
            String content = Files.readString(configFile);

            for (Map.Entry<String, String> setting : settings.entrySet()) {
                String key = setting.getKey();
                String value = setting.getValue();

                // Simple replacement for TOML/properties files
                content = content.replaceAll(
                        "(?m)^\\s*" + key + "\\s*=.*$",
                        key + " = " + value
                );
            }

            Files.writeString(configFile, content);
        } catch (IOException e) {
            e.printStackTrace();
        }
    }

    private static void applyGameSettings(Map<String, String> settings) {
        Minecraft mc = Minecraft.getInstance();
        Options options = mc.options;

        for (Map.Entry<String, String> entry : settings.entrySet()) {
            String key = entry.getKey();
            String value = entry.getValue();

            try {
                switch (key.toLowerCase()) {
                    case "renderdistance":
                        options.renderDistance().set(Integer.parseInt(value));
                        break;
                    case "particles":
                        // options.particles().set(ParticleStatus.valueOf(value));
                        break;
                    case "entityshadows":
                        options.entityShadows().set(Boolean.parseBoolean(value));
                        break;
                    case "difficulty":
                        // Difficulty setting requires world context
                        break;
                    case "fov":
                        options.fov().set(Integer.parseInt(value));
                        break;
                    case "gamma":
                        options.gamma().set(Double.parseDouble(value));
                        break;
                    case "fullscreen":
                        options.fullscreen().set(Boolean.parseBoolean(value));
                        break;
                    // Add more settings as needed
                }
            } catch (Exception e) {
                System.err.println("Failed to apply setting: " + key + " = " + value);
                e.printStackTrace();
            }
        }

        options.save();
    }
}
