package net.multyfora.modpackpresets.preset;

import java.util.ArrayList;
import java.util.List;

public class ModPreset {
    public String name;
    public String description;
    public List<PresetOption> options = new ArrayList<>();

    public ModPreset() {}

    public ModPreset(String name) {
        this.name = name;
    }
}
