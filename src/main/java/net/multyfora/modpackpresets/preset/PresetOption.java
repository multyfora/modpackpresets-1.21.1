package net.multyfora.modpackpresets.preset;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class PresetOption {
    public String name;
    public String description;
    public String imagePath;
    public List<String> enableMods = new ArrayList<>();
    public List<String> disableMods = new ArrayList<>();
    public Map<String, Map<String, String>> modConfigs = new HashMap<>();
    public Map<String, String> gameSettings = new HashMap<>();
    public List<String> enableResourcePacks = new ArrayList<>();
    public List<String> disableResourcePacks = new ArrayList<>();
    public List<String> enableDataPacks = new ArrayList<>();
    public List<String> disableDataPacks = new ArrayList<>();

    public PresetOption() {}

    public PresetOption(String name) {
        this.name = name;
    }
}
