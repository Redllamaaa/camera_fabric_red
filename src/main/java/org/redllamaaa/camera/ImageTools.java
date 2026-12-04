package org.redllamaaa.camera;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.storage.LevelResource;

import javax.imageio.IIOImage;
import javax.imageio.ImageIO;
import javax.imageio.ImageWriteParam;
import javax.imageio.ImageWriter;
import javax.imageio.ImageReader;
import javax.imageio.stream.ImageInputStream;
import javax.imageio.stream.MemoryCacheImageOutputStream;
import java.awt.*;
import java.awt.image.BufferedImage;
import java.io.*;
import java.util.UUID;
import java.util.Iterator;

public class ImageTools {

    public static LevelResource CAMERA_IMAGES = new LevelResource("camera_images");

    private static final int MAX_IMAGE_SIZE = 1920;

    public static byte[] toBytes(BufferedImage image) throws IOException {
        ImageIO.setUseCache(false);
        ByteArrayOutputStream baos = new ByteArrayOutputStream();
        ImageIO.write(image, "jpg", baos);
        baos.flush();
        byte[] data = baos.toByteArray();
        baos.close();
        return data;
    }

    public static BufferedImage fromBytes(byte[] data) throws IOException {
        ImageIO.setUseCache(false);
        try (ImageInputStream input = ImageIO.createImageInputStream(new ByteArrayInputStream(data))) {
            return readBoundedImage(input);
        }
    }

    public static byte[] optimizeImage(BufferedImage image) throws IOException {
        float ratio = ((float) image.getHeight()) / ((float) image.getWidth());
        int newWidth = image.getWidth();
        int newHeight = image.getHeight();

        if (image.getHeight() > MAX_IMAGE_SIZE || image.getWidth() > MAX_IMAGE_SIZE) {
            if (ratio < 1F) {
                newHeight = ((int) (((float) MAX_IMAGE_SIZE) * ratio));
                newWidth = MAX_IMAGE_SIZE;
            } else {
                newWidth = ((int) (((float) MAX_IMAGE_SIZE) / ratio));
                newHeight = MAX_IMAGE_SIZE;
            }
        }

        image = ImageTools.resize(image, newWidth, newHeight);

        float factor = CameraMod.SERVER_CONFIG.imageCompression.get().floatValue();
        int maxSize = CameraMod.SERVER_CONFIG.maxImageSizeKb.get() * 1000;
        byte[] best = compressToBytes(image, factor);
        if (best.length <= maxSize) {
            return best;
        }

        // Binary-search the highest quality below the configured one that fits.
        best = null;
        float low = 0F;
        float high = factor;
        for (int i = 0; i < 6; i++) {
            float mid = (low + high) / 2F;
            byte[] data = compressToBytes(image, mid);
            if (data.length <= maxSize) {
                best = data;
                low = mid;
            } else {
                high = mid;
            }
        }

        if (best == null) {
            throw new IOException("Image could not be compressed (too large)");
        }
        CameraMod.LOGGER.debug("Image compressed to {}% ({} bytes)", Math.round(low * 100F), best.length);
        return best;
    }

    public static BufferedImage resize(BufferedImage img, int newW, int newH) {
        BufferedImage bufferedImage = new BufferedImage(newW, newH, BufferedImage.TYPE_INT_RGB);

        Graphics2D g2d = bufferedImage.createGraphics();
        g2d.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);
        g2d.drawImage(img, 0, 0, newW, newH, null);
        g2d.dispose();

        return bufferedImage;
    }

    public static byte[] compressToBytes(BufferedImage img, float factor) throws IOException {
        ImageWriter jpgWriter = ImageIO.getImageWritersByFormatName("jpg").next();
        ImageWriteParam jpgWriteParam = jpgWriter.getDefaultWriteParam();
        jpgWriteParam.setCompressionMode(ImageWriteParam.MODE_EXPLICIT);
        jpgWriteParam.setCompressionQuality(factor);
        ByteArrayOutputStream baos = new ByteArrayOutputStream();
        MemoryCacheImageOutputStream stream = new MemoryCacheImageOutputStream(baos);
        jpgWriter.setOutput(stream);
        IIOImage outputImage = new IIOImage(img, null, null);
        jpgWriter.write(null, outputImage, jpgWriteParam);
        jpgWriter.dispose();
        baos.flush();
        byte[] data = baos.toByteArray();
        baos.close();
        return data;
    }

    @Deprecated
    public static File getImageFileLegacy(ServerPlayer playerMP, UUID uuid) {
        File imageFolder = playerMP.level().getServer().getWorldPath(CAMERA_IMAGES).toFile();
        File image = new File(imageFolder, uuid.toString() + ".jpg");
        if (!image.exists()) {
            image = new File(imageFolder, uuid.toString() + ".png");
        }
        return image;
    }

    public static File getImageFile(ServerPlayer playerMP, UUID uuid) {
        File imageFolder = playerMP.level().getServer().getWorldPath(CAMERA_IMAGES).toFile();
        return new File(imageFolder, uuid.toString() + ".jpg");
    }

    public static BufferedImage loadImage(ServerPlayer playerMP, UUID uuid) throws IOException {
        return loadImage(ImageTools.getImageFileLegacy(playerMP, uuid));
    }

    public static BufferedImage loadImage(File file) throws IOException {
        ImageIO.setUseCache(false);
        try (ImageInputStream input = ImageIO.createImageInputStream(file)) {
            return readBoundedImage(input);
        }
    }

    /** Checks an uploaded image is a JPEG within the size limits, reading only its header. */
    public static void checkJpeg(byte[] data) throws IOException {
        ImageIO.setUseCache(false);
        try (ImageInputStream input = ImageIO.createImageInputStream(new ByteArrayInputStream(data))) {
            ImageReader reader = openBounded(input);
            try {
                if (!reader.getFormatName().equalsIgnoreCase("jpeg")) {
                    throw new IOException("Not a JPEG image");
                }
            } finally {
                reader.dispose();
            }
        }
    }

    private static BufferedImage readBoundedImage(ImageInputStream input) throws IOException {
        ImageReader reader = openBounded(input);
        try {
            BufferedImage image = reader.read(0);
            if (image == null) {
                throw new IOException("Failed to decode image");
            }
            return image;
        } finally {
            reader.dispose();
        }
    }

    /** Opens a reader on the input after checking the header dimensions. Caller disposes it. */
    private static ImageReader openBounded(ImageInputStream input) throws IOException {
        if (input == null) {
            throw new IOException("Failed to open image input");
        }

        Iterator<ImageReader> readers = ImageIO.getImageReaders(input);
        if (!readers.hasNext()) {
            throw new IOException("Unsupported or invalid image");
        }

        ImageReader reader = readers.next();
        try {
            reader.setInput(input, true, true);
            int width = reader.getWidth(0);
            int height = reader.getHeight(0);
            if (width <= 0 || height <= 0 || width > MAX_IMAGE_SIZE || height > MAX_IMAGE_SIZE) {
                throw new IOException("Image dimensions exceed maximum of " + MAX_IMAGE_SIZE + "x" + MAX_IMAGE_SIZE);
            }
            return reader;
        } catch (IOException | RuntimeException e) {
            reader.dispose();
            throw e;
        }
    }

}
