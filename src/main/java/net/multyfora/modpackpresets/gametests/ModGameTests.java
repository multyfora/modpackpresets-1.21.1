package net.multyfora.modpackpresets.gametests;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.multyfora.modpackpresets.ModpackPresets;
import net.multyfora.modpackpresets.config.PresetState;
import net.multyfora.modpackpresets.preset.ModFileMatcher;
import net.multyfora.modpackpresets.preset.ModPreset;
import net.multyfora.modpackpresets.preset.PresetApplier;
import net.multyfora.modpackpresets.preset.PresetOption;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.ModList;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.fml.loading.FMLPaths;
import net.neoforged.neoforge.event.server.ServerStartingEvent;
import net.neoforged.neoforge.gametest.GameTestHolder;

import java.io.IOException;
import java.io.Reader;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.concurrent.atomic.AtomicInteger;

@GameTestHolder(ModpackPresets.MODID)
@EventBusSubscriber(modid = ModpackPresets.MODID)
public class ModGameTests {
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    private static boolean testsRun = false;

    @GameTest(template = "empty")
    public static void smokeTest(GameTestHelper helper) {
        helper.assertTrue(
                ModList.get().getMods().stream().anyMatch(m -> m.getModId().equals(ModpackPresets.MODID)),
                "Modpack Presets mod not loaded"
        );
        helper.succeed();
    }

    @SubscribeEvent
    public static void onServerStarting(ServerStartingEvent event) {
        if (testsRun) return;
        testsRun = true;

        ModpackPresets.LOGGER.info("Modpack Presets GameTests Starting");
        AtomicInteger passed = new AtomicInteger();
        AtomicInteger failed = new AtomicInteger();

        test("config file exists at expected path", ModGameTests::testConfigFileExists, passed, failed);
        test("config deserializes correctly", ModGameTests::testConfigDeserialization, passed, failed);
        test("state persistence", ModGameTests::testStatePersistence, passed, failed);
        test("ModFileMatcher disambiguation", ModGameTests::testModFileMatcherDisambiguation, passed, failed);
        test("preset option JSON round-trip", ModGameTests::testPresetOptionJsonRoundTrip, passed, failed);
        test("mod preset JSON round-trip", ModGameTests::testModPresetJsonRoundTrip, passed, failed);
        test("ModList contains modpack_presets", ModGameTests::testModListAccessible, passed, failed);
        test("mod file toggle (disable → enable)", ModGameTests::testModFileToggle, passed, failed);

        ModpackPresets.LOGGER.info("GameTests complete: {}/{} passed",
                passed.get(), passed.get() + failed.get());
    }

    private static void test(String name, Runnable runnable, AtomicInteger passed, AtomicInteger failed) {
        try {
            runnable.run();
            passed.incrementAndGet();
            ModpackPresets.LOGGER.info("[PASS] {}", name);
        } catch (Throwable t) {
            failed.incrementAndGet();
            ModpackPresets.LOGGER.error("[FAIL] {}: {}", name, t.getMessage());
        }
    }

    private static void assertTrue(boolean condition, String message) {
        if (!condition) throw new AssertionError(message);
    }

    private static void assertEquals(Object expected, Object actual, String message) {
        if (!java.util.Objects.equals(expected, actual))
            throw new AssertionError(message + " - expected: " + expected + ", actual: " + actual);
    }

    private static void testConfigFileExists() {
        Path configPath = FMLPaths.CONFIGDIR.get().resolve("mod_presets.json");
        assertTrue(Files.exists(configPath), "Config file does not exist at " + configPath);
    }

    private static void testConfigDeserialization() {
        Path configPath = FMLPaths.CONFIGDIR.get().resolve("mod_presets.json");
        try (Reader reader = Files.newBufferedReader(configPath)) {
            ConfigData data = GSON.fromJson(reader, ConfigData.class);
            assertTrue(data != null, "Config data is null after deserialization");
            assertTrue(data.presets != null, "Presets list is null after deserialization");
            assertTrue(!data.presets.isEmpty(), "Presets list is empty after deserialization");
            ModPreset first = data.presets.get(0);
            assertTrue(first.name != null && !first.name.isEmpty(), "First preset name is null or empty");
            assertTrue(first.options != null && !first.options.isEmpty(), "First preset has no options");
            PresetOption firstOption = first.options.get(0);
            assertTrue(firstOption.name != null && !firstOption.name.isEmpty(), "First option name is null or empty");
        } catch (IOException e) {
            throw new AssertionError("Failed to read config: " + e.getMessage());
        }
    }

    private static void testStatePersistence() {
        String testPreset = "test_preset_game_test";
        String testOption = "test_option_game_test";

        PresetState.markApplied(testPreset, testOption, false);

        assertTrue(PresetState.isApplied(testPreset, testOption),
                "State should show option as applied after markApplied");
        assertTrue(!PresetState.isRestartRequired(),
                "Restart should not be required after non-restart apply");

        Path statePath = FMLPaths.CONFIGDIR.get().resolve("mod_presets_state.json");
        try (Reader reader = Files.newBufferedReader(statePath)) {
            StateData data = GSON.fromJson(reader, StateData.class);
            assertTrue(data != null, "State data is null after deserialization");
            assertTrue(data.applied != null, "Applied map is null");
            assertEquals(testOption, data.applied.get(testPreset), "Saved state value mismatch");
        } catch (IOException e) {
            throw new AssertionError("Failed to read state file: " + e.getMessage());
        }
    }

    private static void testModFileMatcherDisambiguation() {
        Set<String> knownModIds = new HashSet<>(Set.of(
                "sodium", "sodium-extra", "iris", "oculus",
                "worldedit", "lithium", "phosphor"
        ));

        assertTrue(ModFileMatcher.matchesModId("sodium.jar", "sodium", knownModIds),
                "sodium.jar should match sodium");
        assertTrue(!ModFileMatcher.matchesModId("sodium-extra.jar", "sodium", knownModIds),
                "sodium-extra.jar should not match sodium (disambiguation)");
        assertTrue(ModFileMatcher.matchesModId("sodium-extra.jar", "sodium-extra", knownModIds),
                "sodium-extra.jar should match sodium-extra");

        assertTrue(!ModFileMatcher.matchesModId("sodium-fabric.jar", "sodium", knownModIds),
                "sodium-fabric.jar should not match sodium");
        assertTrue(!ModFileMatcher.matchesModId("sodium-fabric.jar", "sodium", new HashSet<>()),
                "sodium-fabric.jar should not match sodium even without knownModIds");

        assertTrue(ModFileMatcher.isModJarFile("test.jar"), "test.jar should be a mod jar");
        assertTrue(ModFileMatcher.isModJarFile("test.jar.disabled"), "test.jar.disabled should be a mod jar");
        assertTrue(!ModFileMatcher.isModJarFile("test.txt"), "test.txt should not be a mod jar");
        assertTrue(!ModFileMatcher.isModJarFile("test"), "test (no extension) should not be a mod jar");

        assertEquals("library", ModFileMatcher.getNormalizedBase("Library.jar"),
                "getNormalizedBase with case change");
        assertEquals("mod-name", ModFileMatcher.getNormalizedBase("Mod_Name.jar.disabled"),
                "getNormalizedBase with underscores and disabled");
        assertEquals("a.jar", ModFileMatcher.getNormalizedBase("a.jar.disabled.disabled"),
                "getNormalizedBase with double disabled");
    }

    private static void testPresetOptionJsonRoundTrip() {
        PresetOption original = new PresetOption("Test Option");
        original.description = "A test option";
        original.enableMods.add("sodium");
        original.disableMods.add("iris");
        original.gameSettings.put("renderDistance", "8");

        String json = GSON.toJson(original);
        PresetOption decoded = GSON.fromJson(json, PresetOption.class);

        assertEquals(original.name, decoded.name, "Round-trip name mismatch");
        assertEquals(original.enableMods, decoded.enableMods, "Round-trip enableMods mismatch");
        assertEquals(original.disableMods, decoded.disableMods, "Round-trip disableMods mismatch");
        assertEquals(original.gameSettings, decoded.gameSettings, "Round-trip gameSettings mismatch");
    }

    private static void testModPresetJsonRoundTrip() {
        ModPreset original = new ModPreset("Test Preset");
        original.description = "A test preset";

        PresetOption option = new PresetOption("Test Option");
        option.enableMods.add("sodium");
        original.options.add(option);

        String json = GSON.toJson(original);
        ModPreset decoded = GSON.fromJson(json, ModPreset.class);

        assertEquals(original.name, decoded.name, "Round-trip preset name mismatch");
        assertTrue(decoded.options != null && decoded.options.size() == 1,
                "Round-trip options size mismatch");
        assertEquals(original.options.get(0).name, decoded.options.get(0).name,
                "Round-trip option name mismatch");
    }

    private static void testModListAccessible() {
        var mods = ModList.get().getMods();
        assertTrue(mods != null && !mods.isEmpty(), "ModList is empty or null");
        boolean foundSelf = mods.stream().anyMatch(m -> m.getModId().equals(ModpackPresets.MODID));
        assertTrue(foundSelf, "Modpack Presets not found in ModList");
    }

    private static void testModFileToggle() {
        String testId = "modpackpresets_test_toggle";
        Path modsDir = FMLPaths.MODSDIR.get();
        Path jarPath = modsDir.resolve(testId + ".jar");
        Path disabledPath = modsDir.resolve(testId + ".jar.disabled");

        try {
            try {
                Files.writeString(jarPath, "test");
            } catch (IOException e) {
                throw new AssertionError("Failed to create test jar: " + e.getMessage());
            }
            assertTrue(Files.exists(jarPath), "Test jar should exist after creation");

            // Disable it
            PresetOption disable = new PresetOption(testId);
            disable.disableMods.add(testId);
            PresetApplier.applyOption(disable);
            assertTrue(Files.exists(disabledPath), "Disabled file should exist after disable");
            assertTrue(!Files.exists(jarPath), "Original jar should not exist after disable");

            // Enable it back
            PresetOption enable = new PresetOption(testId);
            enable.enableMods.add(testId);
            PresetApplier.applyOption(enable);
            assertTrue(Files.exists(jarPath), "Jar should exist after re-enable");
            assertTrue(!Files.exists(disabledPath), "Disabled file should not exist after re-enable");
        } finally {
            try { Files.deleteIfExists(jarPath); } catch (IOException ignored) {}
            try { Files.deleteIfExists(disabledPath); } catch (IOException ignored) {}
        }
    }

    private static class ConfigData {
        List<ModPreset> presets;
    }

    private static class StateData {
        java.util.Map<String, String> applied;
    }
}
