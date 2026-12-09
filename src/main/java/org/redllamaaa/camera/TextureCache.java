package org.redllamaaa.camera;

import com.mojang.blaze3d.platform.NativeImage;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import org.redllamaaa.camera.net.MessageRequestImage;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.texture.ExternalTextureProvider;
import net.minecraft.client.renderer.texture.TextureResources;
import net.minecraft.resources.Identifier;

import java.awt.image.BufferedImage;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

public class TextureCache {

    private static final TextureCache INSTANCE = new TextureCache();
    private static final long REQUEST_RETRY_MS = 10_000L;

    private final Map<UUID, NativeImage> clientImageCache = new HashMap<>();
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
        NativeImage pixels = ClientImageTools.toNativeImage(image);
        clientImageCache.put(uuid, pixels);
        // The GPU copy is owned by the texture manager; we keep the pixels for cropping/rendering.
        Minecraft.getInstance().getTextureManager().registerProvider(id,
                new ExternalTextureProvider(TextureResources.from2dImage(id::toString, pixels)));
    }

    /** Frees every downloaded image; called on disconnect so textures don't pile up across servers. */
    public void clear() {
        var textureManager = Minecraft.getInstance().getTextureManager();
        clientImageCache.forEach((uuid, pixels) -> {
            textureManager.release(textureId(uuid));
            if (!pixels.isClosed()) {
                pixels.close();
            }
        });
        clientImageCache.clear();
        awaitingImages.clear();
    }

    public Identifier getImage(UUID uuid) {
        return requestIfMissing(uuid) == null ? null : textureId(uuid);
    }

    public NativeImage getNativeImage(UUID uuid) {
        return requestIfMissing(uuid);
    }

    /** Returns the cached texture, or null after asking the server for it (at most every 10 seconds). */
    private NativeImage requestIfMissing(UUID uuid) {
        NativeImage texture = clientImageCache.get(uuid);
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
