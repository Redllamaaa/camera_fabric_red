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
        int width = nativeImage.getWidth();
        int height = nativeImage.getHeight();
        BufferedImage bufferedImage = new BufferedImage(width, height, BufferedImage.TYPE_INT_RGB);
        bufferedImage.setRGB(0, 0, width, height, nativeImage.getPixels(), 0, width);
        return bufferedImage;
    }

    public static NativeImage toNativeImage(BufferedImage bufferedImage) {
        int width = bufferedImage.getWidth();
        int height = bufferedImage.getHeight();
        int[] pixels = bufferedImage.getRGB(0, 0, width, height, null, 0, width);
        NativeImage nativeImage = new NativeImage(width, height, false);
        for (int i = 0; i < pixels.length; i++) {
            nativeImage.setPixel(i % width, i / width, pixels[i]);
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
