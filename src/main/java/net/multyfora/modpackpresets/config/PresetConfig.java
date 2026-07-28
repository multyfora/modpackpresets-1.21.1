package net.multyfora.modpackpresets.config;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonIOException;
import com.google.gson.JsonSyntaxException;
import net.multyfora.modpackpresets.ModpackPresets;
import net.multyfora.modpackpresets.preset.ModPreset;
import net.neoforged.fml.loading.FMLPaths;

import java.io.IOException;
import java.io.Reader;
import java.io.Writer;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;

public class PresetConfig {
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    private static final Path CONFIG_PATH = FMLPaths.CONFIGDIR.get().resolve("mod_presets.json");
    private static final List<ModPreset> presets = new CopyOnWriteArrayList<>();

    static {
        loadConfig();
    }

    public static void loadConfig() {
        if (Files.exists(CONFIG_PATH)) {
            try (Reader reader = Files.newBufferedReader(CONFIG_PATH)) {
                PresetData data = GSON.fromJson(reader, PresetData.class);
                if (data != null && data.presets != null) {
                    presets.clear();
                    presets.addAll(data.presets);
                }
            } catch (IOException e) {
                ModpackPresets.LOGGER.error("Failed to read config: {}", e.getMessage(), e);
            } catch (JsonSyntaxException | JsonIOException e) {
                ModpackPresets.LOGGER.error("Config file has syntax errors: {}", e.getMessage(), e);
                ModpackPresets.addConfigError("mod_presets.json has syntax errors. Fix or delete the file to clear this warning.");
            }
        } else {
            saveConfig();
        }
    }

    public static void saveConfig() {
        try (Writer writer = Files.newBufferedWriter(CONFIG_PATH)) {
            PresetData data = new PresetData();
            data.presets = new ArrayList<>(presets);
            GSON.toJson(data, writer);
        } catch (IOException e) {
            ModpackPresets.LOGGER.error("Failed to save config: {}", e.getMessage(), e);
        }
    }

    public static List<ModPreset> getPresets() {
        return new ArrayList<>(presets);
    }

    public static void addPreset(ModPreset preset) {
        presets.add(preset);
        saveConfig();
    }

    public static void deletePreset(String name) {
        presets.removeIf(p -> p.name.equals(name));
        saveConfig();
    }

    private static class PresetData {
        List<ModPreset> presets;
    }
}
