package org.redllamaaa.camera;

import com.mojang.blaze3d.platform.NativeImage;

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
                bufferedImage.setRGB(x, y, nativeImage.getPixel(x, y));
            }
        }

        return bufferedImage;
    }

    public static NativeImage toNativeImage(BufferedImage bufferedImage) {
        NativeImage nativeImage = new NativeImage(bufferedImage.getWidth(), bufferedImage.getHeight(), false);
        for (int x = 0; x < bufferedImage.getWidth(); x++) {
            for (int y = 0; y < bufferedImage.getHeight(); y++) {
                nativeImage.setPixel(x, y, bufferedImage.getRGB(x, y));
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
