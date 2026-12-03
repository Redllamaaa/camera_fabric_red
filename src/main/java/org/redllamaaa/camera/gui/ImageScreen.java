package org.redllamaaa.camera.gui;

import com.mojang.blaze3d.platform.NativeImage;
import org.redllamaaa.camera.ImageData;
import org.redllamaaa.camera.TextureCache;
import org.redllamaaa.camera.entities.ImageRenderer;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.ItemStack;

import org.jetbrains.annotations.Nullable;
import java.util.UUID;

public class ImageScreen extends Screen {

    @Nullable
    private final UUID imageID;

    public ImageScreen(ItemStack image) {
        super(Component.translatable("gui.image.title"));
        ImageData imageData = ImageData.fromStack(image);
        imageID = imageData == null ? null : imageData.getId();
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float a) {
        extractBlurredBackground(graphics);
        if (imageID != null) {
            drawImage(graphics, width, height, imageID);
        }
    }

    @Override
    public void extractBackground(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float a) {
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }

    /** Draws the image as large as fits in 80% of the screen, centred, keeping its aspect ratio. */
    public static void drawImage(GuiGraphicsExtractor guiGraphics, int width, int height, UUID uuid) {
        Identifier location = TextureCache.instance().getImage(uuid);
        int imageWidth = 12;
        int imageHeight = 8;
        if (location == null) {
            location = ImageRenderer.DEFAULT_IMAGE;
        } else {
            NativeImage image = TextureCache.instance().getNativeImage(uuid);
            imageWidth = image.getWidth();
            imageHeight = image.getHeight();
        }

        float scale = 0.8F * Math.min((float) width / imageWidth, (float) height / imageHeight);
        int drawWidth = (int) (imageWidth * scale);
        int drawHeight = (int) (imageHeight * scale);
        guiGraphics.blit(RenderPipelines.GUI_TEXTURED, location, (width - drawWidth) / 2, (height - drawHeight) / 2,
                0F, 0F, drawWidth, drawHeight, imageWidth, imageHeight, imageWidth, imageHeight);
    }
}
