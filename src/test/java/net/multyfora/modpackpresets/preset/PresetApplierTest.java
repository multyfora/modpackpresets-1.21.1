package net.multyfora.modpackpresets.preset;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.*;

class PresetApplierTest {

    @Test
    void copyPackCopiesFile(@TempDir Path tempDir) throws IOException {
        Path src = tempDir.resolve("pack.zip");
        Path dst = tempDir.resolve("out/pack.zip");
        Files.writeString(src, "zip content");

        String result = PackFileUtils.copyPack(src, dst);

        assertTrue(Files.exists(dst));
        assertEquals("pack", result);
        assertEquals("zip content", Files.readString(dst));
    }

    @Test
    void copyPackStripsZipExtension(@TempDir Path tempDir) throws IOException {
        Path src = tempDir.resolve("overlay.zip");
        Path dst = tempDir.resolve("out/overlay.zip");
        Files.writeString(src, "data");

        String result = PackFileUtils.copyPack(src, dst);

        assertEquals("overlay", result);
    }

    @Test
    void copyPackDoesNotStripNonZip(@TempDir Path tempDir) throws IOException {
        Path src = tempDir.resolve("pack.jar");
        Path dst = tempDir.resolve("out/pack.jar");
        Files.writeString(src, "data");

        String result = PackFileUtils.copyPack(src, dst);

        assertEquals("pack.jar", result);
    }

    @Test
    void copyPackCopiesDirectory(@TempDir Path tempDir) throws IOException {
        Path src = tempDir.resolve("my_pack");
        Path meta = src.resolve("pack.mcmeta");
        Path assets = src.resolve("assets/test/lang/en_us.json");
        Files.createDirectories(assets.getParent());
        Files.writeString(meta, "{}");
        Files.writeString(assets, "{}");

        Path dst = tempDir.resolve("packs/my_pack");
        PackFileUtils.copyPack(src, dst);

        assertTrue(Files.exists(dst.resolve("pack.mcmeta")));
        assertTrue(Files.exists(dst.resolve("assets/test/lang/en_us.json")));
        assertEquals("{}", Files.readString(dst.resolve("pack.mcmeta")));
    }

    @Test
    void copyPackCreatesParentDirectories(@TempDir Path tempDir) throws IOException {
        Path src = tempDir.resolve("pack.zip");
        Path deep = tempDir.resolve("a/b/c/pack.zip");
        Files.writeString(src, "x");

        PackFileUtils.copyPack(src, deep);

        assertTrue(Files.exists(deep));
    }

    @Test
    void deleteRecursivelyDeletesFile(@TempDir Path tempDir) throws IOException {
        Path file = tempDir.resolve("test.txt");
        Files.writeString(file, "content");

        PackFileUtils.deleteRecursively(file);

        assertFalse(Files.exists(file));
    }

    @Test
    void deleteRecursivelyDeletesEmptyDirectory(@TempDir Path tempDir) throws IOException {
        Path dir = tempDir.resolve("empty");
        Files.createDirectory(dir);

        PackFileUtils.deleteRecursively(dir);

        assertFalse(Files.exists(dir));
    }

    @Test
    void deleteRecursivelyDeletesNestedDirectory(@TempDir Path tempDir) throws IOException {
        Path dir = tempDir.resolve("parent");
        Path child = dir.resolve("child/deep/file.txt");
        Files.createDirectories(child.getParent());
        Files.writeString(child, "data");

        PackFileUtils.deleteRecursively(dir);

        assertFalse(Files.exists(dir));
    }

    @Test
    void deleteRecursivelyDoesNothingForMissingPath(@TempDir Path tempDir) throws IOException {
        Path missing = tempDir.resolve("does_not_exist");

        assertDoesNotThrow(() -> PackFileUtils.deleteRecursively(missing));
    }

    @Test
    void copyThenDeleteRoundTrip(@TempDir Path tempDir) throws IOException {
        Path src = tempDir.resolve("screenshot.png");
        Path dst = tempDir.resolve("target/screenshot.png");
        Files.writeString(src, "image");

        PackFileUtils.copyPack(src, dst);
        assertTrue(Files.exists(dst));

        PackFileUtils.deleteRecursively(dst);
        assertFalse(Files.exists(dst));
    }

    @Test
    void copyDirectoryThenDeleteRoundTrip(@TempDir Path tempDir) throws IOException {
        Path src = tempDir.resolve("resourcepack");
        Files.createDirectories(src.resolve("assets/minecraft/textures"));
        Files.writeString(src.resolve("pack.mcmeta"), "{}");
        Files.writeString(src.resolve("pack.png"), "icon");

        Path dst = tempDir.resolve("installed_pack");
        PackFileUtils.copyPack(src, dst);
        assertTrue(Files.exists(dst.resolve("pack.mcmeta")));
        assertTrue(Files.exists(dst.resolve("assets/minecraft/textures")));

        PackFileUtils.deleteRecursively(dst);
        assertFalse(Files.exists(dst));
    }
}
