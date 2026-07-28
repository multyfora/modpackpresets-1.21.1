package net.multyfora.modpackpresets.config;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import net.multyfora.modpackpresets.preset.ModPreset;
import net.multyfora.modpackpresets.preset.PresetOption;
import org.junit.jupiter.api.Test;
import java.util.List;
import static org.junit.jupiter.api.Assertions.*;

class ConfigDeserializationTest {

    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();

    @Test
    void deserializeSimpleConfig() {
        String json = """
                {
                  "presets": [
                    {
                      "name": "Test Preset",
                      "options": [
                        {
                          "name": "Option A",
                          "enableMods": ["sodium"],
                          "disableMods": ["create"]
                        }
                      ]
                    }
                  ]
                }
                """;

        ConfigData data = GSON.fromJson(json, ConfigData.class);
        assertNotNull(data);
        assertNotNull(data.presets);
        assertEquals(1, data.presets.size());
        assertEquals("Test Preset", data.presets.getFirst().name);
        assertEquals(1, data.presets.getFirst().options.size());
        assertEquals("Option A", data.presets.getFirst().options.getFirst().name);
        assertEquals(List.of("sodium"), data.presets.getFirst().options.getFirst().enableMods);
        assertEquals(List.of("create"), data.presets.getFirst().options.getFirst().disableMods);
    }

    @Test
    void missingEnableDisableDefaultsToEmpty() {
        String json = """
                {
                  "presets": [
                    {
                      "name": "Minimal",
                      "options": [
                        {
                          "name": "Empty"
                        }
                      ]
                    }
                  ]
                }
                """;

        ConfigData data = GSON.fromJson(json, ConfigData.class);
        PresetOption opt = data.presets.getFirst().options.getFirst();
        assertNotNull(opt.enableMods);
        assertNotNull(opt.disableMods);
        assertTrue(opt.enableMods.isEmpty());
        assertTrue(opt.disableMods.isEmpty());
    }

    @Test
    void missingGameSettingsDefaultsToEmpty() {
        String json = """
                {
                  "presets": [
                    {
                      "name": "Test",
                      "options": [{"name": "O"}]
                    }
                  ]
                }
                """;

        ConfigData data = GSON.fromJson(json, ConfigData.class);
        assertNotNull(data.presets.getFirst().options.getFirst().gameSettings);
        assertTrue(data.presets.getFirst().options.getFirst().gameSettings.isEmpty());
    }

    @Test
    void deserializeWithAllFields() {
        String json = """
                {
                  "presets": [
                    {
                      "name": "Full",
                      "description": "A full test preset",
                      "options": [
                        {
                          "name": "Full Option",
                          "description": "Does everything",
                          "enableMods": ["a", "b"],
                          "disableMods": ["c"],
                          "modConfigs": {"modid": {"key": "val"}},
                          "gameSettings": {"renderDistance": "12"},
                          "enableResourcePacks": ["rp1.zip"],
                          "disableResourcePacks": ["rp2.zip"],
                          "enableDataPacks": ["dp1.zip"],
                          "disableDataPacks": ["dp2.zip"],
                          "imagePath": "test.png"
                        }
                      ]
                    }
                  ]
                }
                """;

        ConfigData data = GSON.fromJson(json, ConfigData.class);
        PresetOption opt = data.presets.getFirst().options.getFirst();
        assertEquals("Full", data.presets.getFirst().name);
        assertEquals("A full test preset", data.presets.getFirst().description);
        assertEquals("Full Option", opt.name);
        assertEquals("Does everything", opt.description);
        assertEquals(List.of("a", "b"), opt.enableMods);
        assertEquals(List.of("c"), opt.disableMods);
        assertEquals("val", opt.modConfigs.get("modid").get("key"));
        assertEquals("12", opt.gameSettings.get("renderDistance"));
        assertEquals(List.of("rp1.zip"), opt.enableResourcePacks);
        assertEquals(List.of("rp2.zip"), opt.disableResourcePacks);
        assertEquals(List.of("dp1.zip"), opt.enableDataPacks);
        assertEquals(List.of("dp2.zip"), opt.disableDataPacks);
        assertEquals("test.png", opt.imagePath);
    }

    @Test
    void multiplePresetsAndOptions() {
        String json = """
                {
                  "presets": [
                    {
                      "name": "P1",
                      "options": [
                        {"name": "O1", "enableMods": ["x"]},
                        {"name": "O2", "disableMods": ["y"]}
                      ]
                    },
                    {
                      "name": "P2",
                      "options": [
                        {"name": "O3", "enableMods": ["z"]}
                      ]
                    }
                  ]
                }
                """;

        ConfigData data = GSON.fromJson(json, ConfigData.class);
        assertEquals(2, data.presets.size());
        assertEquals("P1", data.presets.get(0).name);
        assertEquals("P2", data.presets.get(1).name);
        assertEquals(2, data.presets.get(0).options.size());
        assertEquals(1, data.presets.get(1).options.size());
    }

    @Test
    void emptyPresetsList() {
        String json = "{\"presets\": []}";
        ConfigData data = GSON.fromJson(json, ConfigData.class);
        assertNotNull(data.presets);
        assertTrue(data.presets.isEmpty());
    }

    @Test
    void nullPresetsFieldDefaultsToNull() {
        String json = "{}";
        ConfigData data = GSON.fromJson(json, ConfigData.class);
        assertNull(data.presets);
    }

    private static class ConfigData {
        List<ModPreset> presets;
    }
}
