package net.multyfora.modpackpresets.preset;

import org.junit.jupiter.api.Test;
import java.util.List;
import java.util.Map;
import static org.junit.jupiter.api.Assertions.*;

class PresetOptionTest {

    @Test
    void noArgsConstructorInitializesCollections() {
        PresetOption opt = new PresetOption();
        assertNotNull(opt.enableMods);
        assertNotNull(opt.disableMods);
        assertNotNull(opt.modConfigs);
        assertNotNull(opt.gameSettings);
        assertNotNull(opt.enableResourcePacks);
        assertNotNull(opt.disableResourcePacks);
        assertNotNull(opt.enableDataPacks);
        assertNotNull(opt.disableDataPacks);
        assertTrue(opt.enableMods.isEmpty());
        assertTrue(opt.disableMods.isEmpty());
    }

    @Test
    void nameConstructorSetsName() {
        PresetOption opt = new PresetOption("test");
        assertEquals("test", opt.name);
    }

    @Test
    void nameConstructorInitializesCollections() {
        PresetOption opt = new PresetOption("x");
        assertNotNull(opt.enableMods);
        assertNotNull(opt.disableMods);
        assertNotNull(opt.modConfigs);
        assertNotNull(opt.gameSettings);
        assertTrue(opt.enableMods.isEmpty());
        assertTrue(opt.disableMods.isEmpty());
        assertTrue(opt.modConfigs.isEmpty());
        assertTrue(opt.gameSettings.isEmpty());
    }

    @Test
    void mutableFieldsWork() {
        PresetOption opt = new PresetOption("test");
        opt.enableMods.add("mod_a");
        opt.enableMods.add("mod_b");
        opt.disableMods.add("mod_c");
        opt.gameSettings.put("gamma", "1.0");
        assertEquals(2, opt.enableMods.size());
        assertEquals(1, opt.disableMods.size());
        assertEquals("1.0", opt.gameSettings.get("gamma"));
    }

    @Test
    void imagePathDefaultsToNull() {
        PresetOption opt = new PresetOption("test");
        assertNull(opt.imagePath);
    }

    @Test
    void descriptionDefaultsToNull() {
        PresetOption opt = new PresetOption("test");
        assertNull(opt.description);
    }

    @Test
    void packListsAreIndependent() {
        PresetOption opt = new PresetOption("test");
        opt.enableResourcePacks.add("a.zip");
        opt.disableResourcePacks.add("b.zip");
        assertTrue(opt.enableDataPacks.isEmpty());
        assertTrue(opt.disableDataPacks.isEmpty());
    }
}
