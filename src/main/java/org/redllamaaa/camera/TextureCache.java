package org.redllamaaa.camera;

import com.mojang.blaze3d.platform.NativeImage;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import org.redllamaaa.camera.net.MessageRequestImage;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.resources.Identifier;

import java.awt.image.BufferedImage;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

public class TextureCache {

    private static final TextureCache INSTANCE = new TextureCache();
    private static final long REQUEST_RETRY_MS = 10_000L;

    private final Map<UUID, DynamicTexture> clientImageCache = new HashMap<>();
    private final Map<UUID, Long> awaitingImages = new HashMap<>();

    public static TextureCache instance() {
        return INSTANCE;
    }

    private static Identifier textureId(UUID uuid) {
        return CameraMod.id("textures/camera/" + uuid);
    }

    public void addImage(UUID uuid, BufferedImage image) {
        awaitingImages.remove(uuid);
        Identifier id = textureId(uuid);
        DynamicTexture texture = new DynamicTexture(id::toString, ClientImageTools.toNativeImage(image));
        clientImageCache.put(uuid, texture);
        Minecraft.getInstance().getTextureManager().register(id, texture);
    }

    /** Frees every downloaded image; called on disconnect so textures don't pile up across servers. */
    public void clear() {
        var textureManager = Minecraft.getInstance().getTextureManager();
        clientImageCache.keySet().forEach(uuid -> textureManager.release(textureId(uuid)));
        clientImageCache.clear();
        awaitingImages.clear();
    }

    public Identifier getImage(UUID uuid) {
        return requestIfMissing(uuid) == null ? null : textureId(uuid);
    }

    public NativeImage getNativeImage(UUID uuid) {
        DynamicTexture texture = requestIfMissing(uuid);
        return texture == null ? null : texture.getPixels();
    }

    /** Returns the cached texture, or null after asking the server for it (at most every 10 seconds). */
    private DynamicTexture requestIfMissing(UUID uuid) {
        DynamicTexture texture = clientImageCache.get(uuid);
        if (texture != null) {
            return texture;
        }
        long now = System.currentTimeMillis();
        Long requestedAt = awaitingImages.get(uuid);
        if (requestedAt == null || requestedAt + REQUEST_RETRY_MS <= now) {
            awaitingImages.put(uuid, now);
            ClientPlayNetworking.send(new MessageRequestImage(uuid));
        }
        return null;
    }
}
