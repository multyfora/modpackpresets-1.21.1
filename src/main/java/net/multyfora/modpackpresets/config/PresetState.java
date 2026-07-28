package net.multyfora.modpackpresets.config;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonIOException;
import com.google.gson.JsonSyntaxException;
import net.multyfora.modpackpresets.ModpackPresets;
import net.neoforged.fml.loading.FMLPaths;

import java.io.IOException;
import java.io.Reader;
import java.io.Writer;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

public class PresetState {
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    private static final Path STATE_PATH = FMLPaths.CONFIGDIR.get().resolve("mod_presets_state.json");
    private static final Map<String, String> appliedOptions = new ConcurrentHashMap<>();
    private static boolean restartRequired;

    static {
        load();
    }

    public static void markApplied(String presetName, String optionName, boolean requiresRestart) {
        appliedOptions.put(presetName, optionName);
        save();
        if (requiresRestart) {
            restartRequired = true;
        }
    }

    public static boolean isRestartRequired() {
        return restartRequired;
    }

    public static void clearRestartRequired() {
        restartRequired = false;
    }

    public static String getAppliedOption(String presetName) {
        return appliedOptions.get(presetName);
    }

    public static boolean isApplied(String presetName, String optionName) {
        return optionName.equals(appliedOptions.get(presetName));
    }

    private static void load() {
        if (Files.exists(STATE_PATH)) {
            try (Reader reader = Files.newBufferedReader(STATE_PATH)) {
                StateData data = GSON.fromJson(reader, StateData.class);
                if (data != null && data.applied != null) {
                    appliedOptions.putAll(data.applied);
                }
            } catch (IOException e) {
                ModpackPresets.LOGGER.error("Failed to load preset state: {}", e.getMessage(), e);
                ModpackPresets.LOGGER.warn("State reset to empty");
            } catch (JsonSyntaxException | JsonIOException e) {
                ModpackPresets.LOGGER.error("State file has syntax errors, ignoring: {}", e.getMessage(), e);
                ModpackPresets.addConfigError("mod_presets_state.json has syntax errors — state was reset. Fix or delete the file to clear this warning.");
            }
        }
    }

    private static void save() {
        try (Writer writer = Files.newBufferedWriter(STATE_PATH)) {
            StateData data = new StateData();
            data.applied = new HashMap<>(appliedOptions);
            GSON.toJson(data, writer);
        } catch (IOException e) {
            ModpackPresets.LOGGER.error("Failed to save preset state: {}", e.getMessage(), e);
        }
    }

    private static class StateData {
        Map<String, String> applied;
    }
}
