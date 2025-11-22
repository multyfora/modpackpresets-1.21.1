package net.multyfora.modpackpresets.render;

import com.mojang.blaze3d.platform.NativeImage;
import com.mojang.blaze3d.systems.RenderSystem;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.fml.loading.FMLPaths;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.Map;

public class ImageTooltipRenderer {
    private static final Map<String, ResourceLocation> imageCache = new HashMap<>();
    private static final Path TOOLTIP_IMAGES_PATH = FMLPaths.CONFIGDIR.get().resolve("preset_images");

    static {
        // Create tooltip images directory if it doesn't exist
        try {
            Files.createDirectories(TOOLTIP_IMAGES_PATH);
        } catch (IOException e) {
            e.printStackTrace();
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

        // Get texture dimensions
        DynamicTexture texture = (DynamicTexture) mc.getTextureManager().getTexture(textureLocation);
        if (texture == null) {
            return;
        }

        int imageWidth = texture.getPixels().getWidth();
        int imageHeight = texture.getPixels().getHeight();

        // Scale image if too large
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

        // Position tooltip near mouse
        int tooltipX = mouseX + 12;
        int tooltipY = mouseY - 12;

        // Adjust position to keep tooltip on screen
        if (tooltipX + displayWidth + 8 > screenWidth) {
            tooltipX = mouseX - displayWidth - 12;
        }
        if (tooltipY + displayHeight + 8 > screenHeight) {
            tooltipY = screenHeight - displayHeight - 8;
        }
        if (tooltipY < 0) {
            tooltipY = 0;
        }

        // Draw background
        graphics.fill(tooltipX - 4, tooltipY - 4, tooltipX + displayWidth + 4, tooltipY + displayHeight + 4, 0xF0100010);

        // Draw border
        graphics.fill(tooltipX - 5, tooltipY - 5, tooltipX + displayWidth + 5, tooltipY - 4, 0xFF5000FF);
        graphics.fill(tooltipX - 5, tooltipY + displayHeight + 4, tooltipX + displayWidth + 5, tooltipY + displayHeight + 5, 0xFF5000FF);
        graphics.fill(tooltipX - 5, tooltipY - 4, tooltipX - 4, tooltipY + displayHeight + 4, 0xFF5000FF);
        graphics.fill(tooltipX + displayWidth + 4, tooltipY - 4, tooltipX + displayWidth + 5, tooltipY + displayHeight + 4, 0xFF5000FF);

        // Draw image
        RenderSystem.enableBlend();
        graphics.blit(textureLocation, tooltipX, tooltipY, 0, 0, displayWidth, displayHeight, displayWidth, displayHeight);
        RenderSystem.disableBlend();
    }

    private static ResourceLocation loadImage(String imagePath) {
        // Check cache first
        if (imageCache.containsKey(imagePath)) {
            return imageCache.get(imagePath);
        }

        try {
            Path fullPath = TOOLTIP_IMAGES_PATH.resolve(imagePath);

            if (!Files.exists(fullPath)) {
                System.err.println("Tooltip image not found: " + fullPath);
                return null;
            }

            // Load image as NativeImage
            NativeImage nativeImage;
            try (var inputStream = Files.newInputStream(fullPath)) {
                nativeImage = NativeImage.read(inputStream);
            }

            if (nativeImage == null) {
                System.err.println("Failed to read image: " + fullPath);
                return null;
            }

            Minecraft mc = Minecraft.getInstance();
            DynamicTexture dynamicTexture = new DynamicTexture(nativeImage);
            ResourceLocation location = mc.getTextureManager().register("preset_tooltip_" + imagePath.replace("/", "_"), dynamicTexture);

            imageCache.put(imagePath, location);
            return location;

        } catch (IOException e) {
            System.err.println("Error loading tooltip image: " + imagePath);
            e.printStackTrace();
            return null;
        }
    }

    public static void clearCache() {
        imageCache.clear();
    }
}
