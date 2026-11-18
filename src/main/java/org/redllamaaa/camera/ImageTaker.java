package org.redllamaaa.camera;

import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;

import java.util.UUID;
import java.awt.image.BufferedImage;
import java.awt.image.ConvolveOp;
import java.awt.image.Kernel;

public class ImageTaker {

    private static UUID pendingImage;
    private static int delay;
    private static boolean hide;
    private static String shader;

    public static void register() {
        ClientTickEvents.END_CLIENT_TICK.register(ImageTaker::onClientTick);
    }

    public static boolean isTakingImage() {
        return pendingImage != null;
    }

    public static void takeScreenshot(UUID id, String selectedShader) {
        if (id.equals(pendingImage)) {
            return;
        }
        Minecraft mc = Minecraft.getInstance();

        hide = mc.gui.hud.isHidden();
        if (!hide) {
            mc.gui.hud.toggle();
        }

        pendingImage = id;
        shader = selectedShader;
        delay = 2;
        mc.gui.setScreen(null);
    }

    private static void onClientTick(Minecraft mc) {
        if (pendingImage == null) {
            return;
        }
        if (delay > 0) {
            delay--;
            return;
        }

        UUID id = pendingImage;
        String selectedShader = shader;
        pendingImage = null;

        Screenshot.takeScreenshot(mc.gameRenderer.mainRenderTarget(), image -> {
            if (mc.gui.hud.isHidden() != hide) {
                mc.gui.hud.toggle();
            }
            BufferedImage bufferedImage = ClientImageTools.fromNativeImage(image);
            ImageProcessor.sendScreenshotThreaded(id, applyFilter(bufferedImage, selectedShader));
        });
    }

    private static BufferedImage applyFilter(BufferedImage source, String filter) {
        if (filter == null || filter.equals("none")) return source;
        if (filter.equals("blurry")) {
            float[] kernel = new float[9];
            java.util.Arrays.fill(kernel, 1f / 9f);
            return new ConvolveOp(new Kernel(3, 3, kernel), ConvolveOp.EDGE_NO_OP, null).filter(source, null);
        }

        BufferedImage result = new BufferedImage(source.getWidth(), source.getHeight(), BufferedImage.TYPE_INT_ARGB);
        for (int y = 0; y < source.getHeight(); y++) {
            for (int x = 0; x < source.getWidth(); x++) {
                int argb = source.getRGB(x, y);
                int a = (argb >>> 24) & 0xff;
                int r = (argb >>> 16) & 0xff;
                int g = (argb >>> 8) & 0xff;
                int b = argb & 0xff;
                float nr = r, ng = g, nb = b;
                switch (filter) {
                    case "black_and_white" -> { float gray = (r + g + b) / 3f; nr = ng = nb = gray; }
                    case "sepia" -> { nr = .393f*r + .769f*g + .189f*b; ng = .349f*r + .686f*g + .168f*b; nb = .272f*r + .534f*g + .131f*b; }
                    case "desaturated" -> { float gray = (r + g + b) / 3f; nr = gray + (r-gray)*.35f; ng = gray + (g-gray)*.35f; nb = gray + (b-gray)*.35f; }
                    case "overexposed" -> { nr = r*1.5f; ng = g*1.5f; nb = b*1.5f; }
                    case "oversaturated" -> { float gray = (r+g+b)/3f; nr = gray+(r-gray)*1.8f; ng = gray+(g-gray)*1.8f; nb = gray+(b-gray)*1.8f; }
                    case "inverted" -> { nr = 255-r; ng = 255-g; nb = 255-b; }
                    default -> { return source; }
                }
                result.setRGB(x, y, (a << 24) | (clamp(nr) << 16) | (clamp(ng) << 8) | clamp(nb));
            }
        }
        return result;
    }

    private static int clamp(float value) { return Math.max(0, Math.min(255, Math.round(value))); }

}
