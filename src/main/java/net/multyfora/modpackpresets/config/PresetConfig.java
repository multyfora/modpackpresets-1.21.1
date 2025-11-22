package net.multyfora.modpackpresets.config;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import net.multyfora.modpackpresets.preset.ModPreset;
import net.multyfora.modpackpresets.preset.PresetOption;
import net.neoforged.fml.loading.FMLPaths;

import java.io.*;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

public class PresetConfig {
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    private static final Path CONFIG_PATH = FMLPaths.CONFIGDIR.get().resolve("mod_presets.json");
    private static List<ModPreset> presets = new ArrayList<>();

    static {
        loadConfig();
    }

    public static void loadConfig() {
        if (Files.exists(CONFIG_PATH)) {
            try (Reader reader = Files.newBufferedReader(CONFIG_PATH)) {
                PresetData data = GSON.fromJson(reader, PresetData.class);
                if (data != null && data.presets != null) {
                    presets = data.presets;
                }
            } catch (IOException e) {
                e.printStackTrace();
                createDefaultPresets();
            }
        } else {
            createDefaultPresets();
            saveConfig();
        }
    }

    private static void createDefaultPresets() {
//        // Example preset 1: Performance Mode
//        ModPreset performance = new ModPreset("Performance Mode");
//
//        PresetOption lowGraphics = new PresetOption("Low Graphics");
//        lowGraphics.disableMods.addAll(Arrays.asList("shadermod", "betterfoliage", "dynamiclights"));
//        lowGraphics.gameSettings.put("renderDistance", "8");
//        lowGraphics.gameSettings.put("particles", "MINIMAL");
//        lowGraphics.gameSettings.put("entityShadows", "false");
//        performance.options.add(lowGraphics);
//
//        PresetOption mediumGraphics = new PresetOption("Medium Graphics");
//        mediumGraphics.enableMods.add("optifine");
//        mediumGraphics.gameSettings.put("renderDistance", "12");
//        mediumGraphics.gameSettings.put("particles", "DECREASED");
//        performance.options.add(mediumGraphics);
//
//        presets.add(performance);
//
//        // Example preset 2: Game Mode
//        ModPreset gameMode = new ModPreset("Game Modes");
//
//        PresetOption creative = new PresetOption("Creative Mode");
//        creative.enableMods.addAll(Arrays.asList("worldedit", "buildingtools"));
//        creative.disableMods.addAll(Arrays.asList("hungeroverhaul", "hardcoremode"));
//        gameMode.options.add(creative);
//
//        PresetOption survival = new PresetOption("Hardcore Survival");
//        survival.enableMods.addAll(Arrays.asList("hungeroverhaul", "hardcoremode", "realisticpain"));
//        survival.disableMods.add("worldedit");
//        survival.gameSettings.put("difficulty", "HARD");
//        gameMode.options.add(survival);
//
//        presets.add(gameMode);
    }

    public static void saveConfig() {
        try (Writer writer = Files.newBufferedWriter(CONFIG_PATH)) {
            PresetData data = new PresetData();
            data.presets = presets;
            GSON.toJson(data, writer);
        } catch (IOException e) {
            e.printStackTrace();
        }
    }

    public static List<ModPreset> getPresets() {
        return new ArrayList<>(presets);
    }

    public static void addPreset(ModPreset preset) {
        presets.add(preset);
    }

    public static void deletePreset(String name) {
        presets.removeIf(p -> p.name.equals(name));
        saveConfig();
    }

    private static class PresetData {
        List<ModPreset> presets;
    }
}
