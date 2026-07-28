package net.multyfora.modpackpresets.render;

import com.mojang.blaze3d.platform.NativeImage;
import com.mojang.blaze3d.systems.RenderSystem;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.renderer.texture.AbstractTexture;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.fml.loading.FMLPaths;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.LinkedHashMap;
import java.util.Map;

import static net.multyfora.modpackpresets.ModpackPresets.LOGGER;

public class ImageTooltipRenderer {
    private static final int MAX_CACHE_SIZE = 32;
    private static final Map<String, ResourceLocation> imageCache = new LinkedHashMap<>() {
        @Override
        protected boolean removeEldestEntry(Map.Entry<String, ResourceLocation> eldest) {
            if (size() > MAX_CACHE_SIZE) {
                Minecraft mc = Minecraft.getInstance();
                if (mc != null) {
                    mc.getTextureManager().release(eldest.getValue());
                }
                return true;
            }
            return false;
        }
    };
    private static final Path TOOLTIP_IMAGES_PATH = FMLPaths.CONFIGDIR.get().resolve("preset_images");

    static {
        try {
            Files.createDirectories(TOOLTIP_IMAGES_PATH);
        } catch (IOException e) {
            LOGGER.error("Failed to create preset_images directory: {}", e.getMessage(), e);
        }
    }

    public static void renderImageTooltip(GuiGraphics graphics, String imagePath, int mouseX, int mouseY, int screenWidth, int screenHeight) {
        if (imagePath == null || imagePath.isEmpty()) {
            return;
        }

        ResourceLocation textureLocation = loadImage(imagePath);
        if (textureLocation == null) {
            return;
        }

        Minecraft mc = Minecraft.getInstance();
        AbstractTexture abstractTexture = mc.getTextureManager().getTexture(textureLocation);
        if (!(abstractTexture instanceof DynamicTexture texture)) {
            return;
        }

        NativeImage pixels = texture.getPixels();
        if (pixels == null) {
            return;
        }

        int imageWidth = pixels.getWidth();
        int imageHeight = pixels.getHeight();

        int maxWidth = 300;
        int maxHeight = 200;

        float scale = 1.0f;
        if (imageWidth > maxWidth || imageHeight > maxHeight) {
            float scaleWidth = (float) maxWidth / imageWidth;
            float scaleHeight = (float) maxHeight / imageHeight;
            scale = Math.min(scaleWidth, scaleHeight);
        }

        int displayWidth = (int) (imageWidth * scale);
        int displayHeight = (int) (imageHeight * scale);

        int tooltipX = mouseX + 12;
        int tooltipY = mouseY - 12;

        if (tooltipX + displayWidth + 8 > screenWidth) {
            tooltipX = mouseX - displayWidth - 12;
        }
        if (tooltipY + displayHeight + 8 > screenHeight) {
            tooltipY = screenHeight - displayHeight - 8;
        }
        if (tooltipY < 0) {
            tooltipY = 0;
        }

        graphics.fill(tooltipX - 4, tooltipY - 4, tooltipX + displayWidth + 4, tooltipY + displayHeight + 4, 0xF0100010);
        graphics.fill(tooltipX - 5, tooltipY - 5, tooltipX + displayWidth + 5, tooltipY - 4, 0xFF5000FF);
        graphics.fill(tooltipX - 5, tooltipY + displayHeight + 4, tooltipX + displayWidth + 5, tooltipY + displayHeight + 5, 0xFF5000FF);
        graphics.fill(tooltipX - 5, tooltipY - 4, tooltipX - 4, tooltipY + displayHeight + 4, 0xFF5000FF);
        graphics.fill(tooltipX + displayWidth + 4, tooltipY - 4, tooltipX + displayWidth + 5, tooltipY + displayHeight + 4, 0xFF5000FF);

        RenderSystem.enableBlend();
        graphics.blit(textureLocation, tooltipX, tooltipY, 0, 0, displayWidth, displayHeight, displayWidth, displayHeight);
        RenderSystem.disableBlend();
    }

    private static ResourceLocation loadImage(String imagePath) {
        if (imageCache.containsKey(imagePath)) {
            return imageCache.get(imagePath);
        }

        Path fullPath = TOOLTIP_IMAGES_PATH.resolve(imagePath);
        if (!Files.exists(fullPath)) {
            LOGGER.warn("Tooltip image not found: {}", fullPath);
            return null;
        }

        try (InputStream inputStream = Files.newInputStream(fullPath)) {
            NativeImage nativeImage = NativeImage.read(inputStream);
            if (nativeImage == null) {
                LOGGER.warn("Failed to read image: {}", fullPath);
                return null;
            }

            Minecraft mc = Minecraft.getInstance();
            DynamicTexture dynamicTexture = new DynamicTexture(nativeImage);
            ResourceLocation location = mc.getTextureManager().register("preset_tooltip_" + imagePath.replace("/", "_").replace(":", "_"), dynamicTexture);
            imageCache.put(imagePath, location);
            return location;
        } catch (IOException e) {
            LOGGER.error("Error loading tooltip image {}: {}", imagePath, e.getMessage(), e);
            return null;
        }
    }

    public static void clearCache() {
        Minecraft mc = Minecraft.getInstance();
        if (mc != null) {
            for (ResourceLocation loc : imageCache.values()) {
                mc.getTextureManager().release(loc);
            }
        }
        imageCache.clear();
    }
}
