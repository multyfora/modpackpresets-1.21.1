package net.multyfora.modpackpresets.preset;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class PresetOption {
    public String name;
    public String imagePath;
    public List<String> enableMods;
    public List<String> disableMods;
    public Map<String, Map<String, String>> modConfigs; // modId -> {key -> value}
    public Map<String, String> gameSettings; // setting name -> value

    public PresetOption(String name) {
        this.name = name;
        this.enableMods = new ArrayList<>();
        this.imagePath = null;
        this.disableMods = new ArrayList<>();
        this.modConfigs = new HashMap<>();
        this.gameSettings = new HashMap<>();
    }
}
