package org.redllamaaa.camera;

import net.minecraft.world.item.ItemStack;

import java.util.List;
import java.util.UUID;

/** Common-side callbacks implemented by the client entrypoint. */
public final class ClientHooks {
    private static ImageOpener imageOpener = stack -> {};
    private static AlbumOpener albumOpener = (images, names) -> {};
    private static UuidOpener resizeFrameOpener = id -> {};
    private static StringOpener cameraOpener = shader -> {};

    private ClientHooks() {}

    public static void register(ImageOpener images, AlbumOpener albums,
                                UuidOpener resizeFrames, StringOpener cameras) {
        imageOpener = images;
        albumOpener = albums;
        resizeFrameOpener = resizeFrames;
        cameraOpener = cameras;
    }

    public static void openImage(ItemStack stack) { imageOpener.open(stack); }
    public static void openAlbum(List<UUID> images, List<String> names) { albumOpener.open(images, names); }
    public static void openResizeFrame(UUID id) { resizeFrameOpener.open(id); }
    public static void openCamera(String shader) { cameraOpener.open(shader); }

    @FunctionalInterface public interface ImageOpener { void open(ItemStack stack); }
    @FunctionalInterface public interface AlbumOpener { void open(List<UUID> images, List<String> names); }
    @FunctionalInterface public interface UuidOpener { void open(UUID id); }
    @FunctionalInterface public interface StringOpener { void open(String value); }
}
