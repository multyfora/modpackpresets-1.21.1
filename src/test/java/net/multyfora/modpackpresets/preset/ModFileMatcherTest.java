package net.multyfora.modpackpresets.preset;

import org.junit.jupiter.api.Test;
import java.util.Set;
import static org.junit.jupiter.api.Assertions.*;

class ModFileMatcherTest {

    private static final Set<String> KNOWN = Set.of("sodium", "sodium-extra", "create", "createbigcannons");

    @Test
    void isModJarFileAcceptsJar() {
        assertTrue(ModFileMatcher.isModJarFile("mod.jar"));
        assertTrue(ModFileMatcher.isModJarFile("mod-1.0.jar"));
    }

    @Test
    void isModJarFileAcceptsDisabledJar() {
        assertTrue(ModFileMatcher.isModJarFile("mod.jar.disabled"));
    }

    @Test
    void isModJarFileRejectsNonJar() {
        assertFalse(ModFileMatcher.isModJarFile("mod.zip"));
        assertFalse(ModFileMatcher.isModJarFile("mod.toml"));
        assertFalse(ModFileMatcher.isModJarFile(""));
    }

    @Test
    void getNormalizedBaseRemovesDisabled() {
        assertEquals("sodium-1.0.jar", ModFileMatcher.getNormalizedBase("Sodium-1.0.jar.disabled"));
    }

    @Test
    void getNormalizedBaseLowercases() {
        assertEquals("sodium.jar", ModFileMatcher.getNormalizedBase("SODIUM.JAR"));
    }

    @Test
    void getNormalizedBaseReplacesUnderscore() {
        assertEquals("sodium-extra.jar", ModFileMatcher.getNormalizedBase("sodium_extra.jar"));
    }

    @Test
    void matchesExactJarName() {
        assertTrue(ModFileMatcher.matchesModId("sodium.jar", "sodium", KNOWN));
    }

    @Test
    void matchesVersionedJar() {
        assertTrue(ModFileMatcher.matchesModId(
                "sodium-neoforge-0.8.12-beta.2+mc1.21.1.jar", "sodium", KNOWN));
    }

    @Test
    void rejectsLongerModIdFileWhenSearchingShorter() {
        assertFalse(ModFileMatcher.matchesModId(
                "sodium-extra-neoforge-0.8.7+mc1.21.1.jar", "sodium", KNOWN));
    }

    @Test
    void matchesLongerModIdCorrectly() {
        assertTrue(ModFileMatcher.matchesModId(
                "sodium-extra-neoforge-0.8.7+mc1.21.1.jar", "sodium-extra", KNOWN));
    }

    @Test
    void matchesDisabledFileForEnablement() {
        assertTrue(ModFileMatcher.matchesModId(
                "create-1.21.1-6.0.10.jar.disabled", "create", KNOWN));
    }

    @Test
    void matchesCreateBigCannons() {
        assertTrue(ModFileMatcher.matchesModId(
                "createbigcannons-5.11.7+mc1.21.1.jar", "createbigcannons", KNOWN));
    }

    @Test
    void sodiumDoesNotMatchCreateBigCannons() {
        assertFalse(ModFileMatcher.matchesModId(
                "createbigcannons-5.11.7+mc1.21.1.jar", "sodium", KNOWN));
    }

    @Test
    void emptyKnownModIdsAllowsBasicMatch() {
        assertTrue(ModFileMatcher.matchesModId(
                "sodium-extra.jar", "sodium-extra", Set.of()));
    }

    @Test
    void nullKnownModIdsAllowsBasicMatch() {
        assertTrue(ModFileMatcher.matchesModId("sodium.jar", "sodium", null));
    }

    @Test
    void rejectWhenNoMatch() {
        assertFalse(ModFileMatcher.matchesModId(
                "createbigcannons-5.11.7+mc1.21.1.jar", "sodium-extra", KNOWN));
    }

    @Test
    void createDoesNotMatchCreateBigCannons() {
        assertFalse(ModFileMatcher.matchesModId(
                "createbigcannons-5.11.7+mc1.21.1.jar", "create", KNOWN));
    }

    @Test
    void createDoesNotMatchCreateEncased() {
        Set<String> known = Set.of("create", "createcasing");
        assertFalse(ModFileMatcher.matchesModId(
                "Create Encased-1.21.1-1.8.1-ht2.jar", "create", known));
        assertFalse(ModFileMatcher.matchesModId(
                "Create Encased-1.21.1-1.8.1-ht2.jar", "createcasing", known));
    }

    @Test
    void aeronauticsVsAeronauticsBundled() {
        Set<String> known = Set.of("aeronautics", "aeronautics_bundled");
        assertTrue(ModFileMatcher.matchesModId(
                "aeronautics-neoforge-1.21.1-1.3.0.jar", "aeronautics", known));
        assertFalse(ModFileMatcher.matchesModId(
                "aeronautics_bundled-1.3.0.jar", "aeronautics", known));
        assertTrue(ModFileMatcher.matchesModId(
                "aeronautics_bundled-1.3.0.jar", "aeronautics_bundled", known));
        assertFalse(ModFileMatcher.matchesModId(
                "aeronautics_bundled-1.3.0.jar", "aeronautics", known));
    }
}
