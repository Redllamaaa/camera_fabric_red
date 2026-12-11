
package org.redllamaaa.camera;

import org.redllamaaa.camera.entities.ImageRenderer;
import org.redllamaaa.camera.ImageProcessor;
import org.redllamaaa.camera.ImageTaker;
import org.redllamaaa.camera.ClientImageUploadManager;
import org.redllamaaa.camera.TextureCache;
import org.redllamaaa.camera.gui.*;
import org.redllamaaa.camera.items.render.ImageSpecialRenderer;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import org.redllamaaa.camera.gui.CameraConfigScreen;
import org.redllamaaa.camera.net.ConfigSyncPayload;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingHelper;
import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.MenuScreens;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import org.redllamaaa.camera.entities.ImageEntity;
import net.minecraft.client.core.registries.BuiltInClientRegistries;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.item.ItemStack;
import org.redllamaaa.camera.net.MessageImage;
import org.redllamaaa.camera.net.MessageImageUnavailable;
import org.redllamaaa.camera.net.MessageTakeImage;
import org.redllamaaa.camera.net.MessageUploadCustomImage;
import java.util.List;
import java.util.UUID;

public class CameraClientMod implements ClientModInitializer {
    public static boolean serverAllowsImageUpload = true;

    public static KeyMapping KEY_NEXT;
    public static KeyMapping KEY_PREVIOUS;

    @Override
    public void onInitializeClient() {
        ClientHooks.register(CameraClientMod::openImageScreen, CameraClientMod::openAlbumScreen,
                CameraClientMod::openResizeFrameScreen, CameraClientMod::openCameraScreen);
        CameraMod.CLIENT_CONFIG.load();
        registerConfigNetworking();

        registerKeyBinds();
        registerRenderers();
        registerItemModels();
        registerScreens();
        ImageTaker.register();
        ClientPlayNetworking.registerGlobalReceiver(MessageImage.TYPE, (payload, context) -> {
            try {
                java.awt.image.BufferedImage image = ImageTools.fromBytes(payload.image());
                context.client().execute(() -> TextureCache.instance().addImage(payload.uuid(), image));
            } catch (java.io.IOException e) {
                CameraMod.LOGGER.error("Failed to decode received image {}", payload.uuid(), e);
                // Placeholder, so a broken image isn't re-requested every 10 seconds.
                context.client().execute(() -> TextureCache.instance().addImage(payload.uuid(),
                        new java.awt.image.BufferedImage(1, 1, java.awt.image.BufferedImage.TYPE_INT_RGB)));
            }
        });
        ClientPlayNetworking.registerGlobalReceiver(MessageTakeImage.TYPE, (payload, context) ->
                context.client().execute(() -> ImageTaker.takeScreenshot(payload.uuid(), payload.shader())));
        ClientPlayNetworking.registerGlobalReceiver(MessageUploadCustomImage.TYPE, (payload, context) -> {
            java.awt.image.BufferedImage image = ClientImageUploadManager.getAndRemoveImage(payload.uuid());
            if (image != null) ImageProcessor.sendScreenshotThreaded(payload.uuid(), image);
        });
        ClientPlayNetworking.registerGlobalReceiver(MessageImageUnavailable.TYPE, (payload, context) ->
                TextureCache.instance().addImage(payload.imgUUID(),
                        new java.awt.image.BufferedImage(1, 1, java.awt.image.BufferedImage.TYPE_INT_RGB)));

        ClientEvents.register();

    }

    private static void registerKeyBinds() {
        KEY_NEXT = KeyMappingHelper.registerKeyMapping(
                new KeyMapping(
                        "key.camera.next_image",
                        InputConstants.Type.KEYBOARD,
                        InputConstants.KEY_DOWN,
                        KeyMapping.Category.MISC
                )
        );

        KEY_PREVIOUS = KeyMappingHelper.registerKeyMapping(
                new KeyMapping(
                        "key.camera.previous_image",
                        InputConstants.Type.KEYBOARD,
                        InputConstants.KEY_UP,
                        KeyMapping.Category.MISC
                )
        );
    }

    private static void registerRenderers() {
        EntityRendererProvider<ImageEntity> renderer = ImageRenderer::new;
        Registry.register(BuiltInClientRegistries.ENTITY_RENDERER,
                BuiltInRegistries.ENTITY_TYPE.getKey(CameraMod.IMAGE_ENTITY_TYPE), renderer);
    }

    private static void registerItemModels() {
        Registry.register(BuiltInClientRegistries.SPECIAL_MODEL_RENDERER_TYPE,
                CameraMod.id("image"), ImageSpecialRenderer.Unbaked.MAP_CODEC);
    }

    private static void registerScreens() {
        MenuScreens.ScreenConstructor<AlbumInventoryContainer, AlbumInventoryScreen> inventory = AlbumInventoryScreen::new;
        MenuScreens.ScreenConstructor<AlbumContainer, LecternAlbumScreen> lectern = LecternAlbumScreen::new;
        Registry.register(BuiltInClientRegistries.MENU_SCREEN,
                BuiltInRegistries.MENU.getKey(CameraMod.ALBUM_INVENTORY_CONTAINER), inventory);
        Registry.register(BuiltInClientRegistries.MENU_SCREEN,
                BuiltInRegistries.MENU.getKey(CameraMod.ALBUM_CONTAINER), lectern);
    }

    private static void registerConfigNetworking() {
        ClientPlayNetworking.registerGlobalReceiver(
                ConfigSyncPayload.Open.TYPE,
                (payload, context) -> context.client().execute(
                        () -> CameraConfigScreen.open(payload.values())
                )
        );
        ClientPlayNetworking.registerGlobalReceiver(
                ConfigSyncPayload.Settings.TYPE,
                (payload, context) -> context.client().execute(
                        () -> serverAllowsImageUpload = payload.allowImageUpload()
                )
        );
    }

    public static void openImageScreen(ItemStack stack) {
        Minecraft.getInstance().gui.setScreen(new ImageScreen(stack));
    }

    public static void openAlbumScreen(List<UUID> images, List<String> names) {
        Minecraft.getInstance().gui.setScreen(new AlbumScreen(images, names));
    }

    public static void openResizeFrameScreen(UUID id) {
        Minecraft.getInstance().gui.setScreen(new ResizeFrameScreen(id));
    }

    public static void openCameraScreen(String currentShader) {
        Minecraft.getInstance().gui.setScreen(new CameraScreen(currentShader));
    }
}
