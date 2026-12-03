package org.redllamaaa.camera;

import net.minecraft.world.item.ItemStack;

import java.util.List;
import java.util.UUID;
import java.util.function.BiConsumer;
import java.util.function.Consumer;

/** Common-side callbacks implemented by the client entrypoint. */
public final class ClientHooks {
    private static Consumer<ItemStack> imageOpener = stack -> {};
    private static BiConsumer<List<UUID>, List<String>> albumOpener = (images, names) -> {};
    private static Consumer<UUID> resizeFrameOpener = id -> {};
    private static Consumer<String> cameraOpener = shader -> {};

    private ClientHooks() {}

    public static void register(Consumer<ItemStack> images, BiConsumer<List<UUID>, List<String>> albums,
                                Consumer<UUID> resizeFrames, Consumer<String> cameras) {
        imageOpener = images;
        albumOpener = albums;
        resizeFrameOpener = resizeFrames;
        cameraOpener = cameras;
    }

    public static void openImage(ItemStack stack) { imageOpener.accept(stack); }
    public static void openAlbum(List<UUID> images, List<String> names) { albumOpener.accept(images, names); }
    public static void openResizeFrame(UUID id) { resizeFrameOpener.accept(id); }
    public static void openCamera(String shader) { cameraOpener.accept(shader); }
}
