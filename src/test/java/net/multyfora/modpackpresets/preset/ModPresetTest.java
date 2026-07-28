package net.multyfora.modpackpresets.preset;

import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class ModPresetTest {

    @Test
    void noArgsConstructorInitializesOptions() {
        ModPreset preset = new ModPreset();
        assertNotNull(preset.options);
        assertTrue(preset.options.isEmpty());
    }

    @Test
    void nameConstructorSetsName() {
        ModPreset preset = new ModPreset("My Preset");
        assertEquals("My Preset", preset.name);
    }

    @Test
    void nameConstructorInitializesOptions() {
        ModPreset preset = new ModPreset("x");
        assertNotNull(preset.options);
        assertTrue(preset.options.isEmpty());
    }

    @Test
    void descriptionDefaultsToNull() {
        ModPreset preset = new ModPreset("x");
        assertNull(preset.description);
    }

    @Test
    void canAddOptions() {
        ModPreset preset = new ModPreset("Test");
        PresetOption opt = new PresetOption("opt1");
        preset.options.add(opt);
        assertEquals(1, preset.options.size());
        assertSame(opt, preset.options.getFirst());
    }
}
