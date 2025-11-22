package net.multyfora.modpackpresets.preset;


import java.util.ArrayList;
import java.util.List;

public class ModPreset {
    public String name;
    public List<PresetOption> options;

    public ModPreset(String name) {
        this.name = name;
        this.options = new ArrayList<>();
    }
}
