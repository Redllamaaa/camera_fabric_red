package org.redllamaaa.camera;

import com.mojang.blaze3d.platform.NativeImage;
import org.redllamaaa.util.client.RenderUtils;

import java.awt.image.BufferedImage;
import java.io.File;
import java.util.function.Consumer;

/** Client-only image operations that depend on Minecraft rendering or UI classes. */
public final class ClientImageTools {
    private ClientImageTools() {
    }

    public static BufferedImage fromNativeImage(NativeImage nativeImage) {
        BufferedImage bufferedImage = new BufferedImage(
                nativeImage.getWidth(), nativeImage.getHeight(), BufferedImage.TYPE_INT_RGB);

        for (int x = 0; x < nativeImage.getWidth(); x++) {
            for (int y = 0; y < nativeImage.getHeight(); y++) {
                int rgba = nativeImage.getPixel(x, y);
                int alpha = RenderUtils.getAlpha(rgba);
                int red = RenderUtils.getRed(rgba);
                int green = RenderUtils.getGreen(rgba);
                int blue = RenderUtils.getBlue(rgba);
                bufferedImage.setRGB(x, y, RenderUtils.getArgb(alpha, red, green, blue));
            }
        }

        return bufferedImage;
    }

    public static NativeImage toNativeImage(BufferedImage bufferedImage) {
        NativeImage nativeImage = new NativeImage(bufferedImage.getWidth(), bufferedImage.getHeight(), false);
        for (int x = 0; x < bufferedImage.getWidth(); x++) {
            for (int y = 0; y < bufferedImage.getHeight(); y++) {
                int rgba = bufferedImage.getRGB(x, y);
                int alpha = RenderUtils.getAlpha(rgba);
                int red = RenderUtils.getRed(rgba);
                int green = RenderUtils.getGreen(rgba);
                int blue = RenderUtils.getBlue(rgba);
                nativeImage.setPixel(x, y, RenderUtils.getArgb(alpha, red, green, blue));
            }
        }
        return nativeImage;
    }

    public static void chooseImage(Consumer<File> onResult) {
        File dir = new File(System.getProperty("user.home"));
        String lastPath = CameraMod.CLIENT_CONFIG.lastImagePath.get();
        if (!lastPath.isEmpty()) {
            File last = new File(lastPath);
            if (last.exists()) {
                dir = last;
            }
        }

        ImageFileChooser.open(dir, image -> {
            if (!image.exists() || image.isDirectory()) {
                return;
            }
            CameraMod.CLIENT_CONFIG.lastImagePath.set(image.getParent());
            CameraMod.CLIENT_CONFIG.save();
            onResult.accept(image);
        });
    }

    public static boolean isFileChooserOpen() {
        return ImageFileChooser.isOpen();
    }
}
