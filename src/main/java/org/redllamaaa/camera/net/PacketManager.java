
package org.redllamaaa.camera.net;

import org.redllamaaa.camera.CameraMod;
import org.redllamaaa.camera.ImageData;
import org.redllamaaa.camera.ImageTools;
import org.redllamaaa.camera.items.CameraItem;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Containers;
import net.minecraft.world.item.ItemStack;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.util.BitSet;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.concurrent.TimeUnit;
import java.util.UUID;

public class PacketManager {
    private static final int MAX_CACHED_IMAGES = 256;
    private static final int MAX_ACTIVE_UPLOADS = 128;
    private static final int MAX_UPLOADS_PER_PLAYER = 4;
    private static final long UPLOAD_TIMEOUT_MS = 120_000L;

    private final Map<UUID, UploadBuffer> uploads = new HashMap<>();
    private final Map<UUID, PendingUpload> pendingUploads = new HashMap<>();

    /** Encoded JPEG bytes, exactly as sent to clients. */
    private final Map<UUID, byte[]> imageCache =
            new LinkedHashMap<>(32, 0.75F, true) {
                @Override
                protected boolean removeEldestEntry(Map.Entry<UUID, byte[]> eldest) {
                    return size() > MAX_CACHED_IMAGES;
                }
            };

    private final Map<UUID, Long> cooldowns = new HashMap<>();

    public synchronized boolean authorizeUpload(ServerPlayer player, UUID imageId) {
        if (player == null || imageId == null) {
            return false;
        }

        long now = System.currentTimeMillis();
        cleanupExpiredUploads(now);

        if (uploads.containsKey(imageId)
                || pendingUploads.containsKey(imageId)
                || pendingUploads.size() + uploads.size() >= MAX_ACTIVE_UPLOADS) {
            return false;
        }

        UUID playerId = player.getUUID();
        if (countUploads(playerId) + countPendingUploads(playerId) >= MAX_UPLOADS_PER_PLAYER) {
            return false;
        }

        pendingUploads.put(imageId, new PendingUpload(playerId, now));
        return true;
    }

    public synchronized void cancelAuthorizedUpload(ServerPlayer player, UUID imageId) {
        if (player == null || imageId == null) {
            return;
        }

        PendingUpload pending = pendingUploads.get(imageId);
        if (pending != null && pending.owner().equals(player.getUUID())) {
            pendingUploads.remove(imageId);
        }
    }

    public synchronized void addBytes(
            ServerPlayer player,
            UUID imageId,
            int offset,
            int length,
            byte[] bytes
    ) {
        if (player == null || imageId == null || bytes == null || bytes.length == 0) {
            return;
        }

        int maxSize = CameraMod.SERVER_CONFIG.maxImageSizeKb.get() * 1000;
        UUID playerId = player.getUUID();

        UploadBuffer upload = uploads.get(imageId);
        UUID activeOwner = upload == null ? null : upload.owner;
        PendingUpload pendingUpload = pendingUploads.get(imageId);
        if ((activeOwner != null && !activeOwner.equals(playerId))
                || (activeOwner == null && pendingUpload != null
                && !pendingUpload.owner().equals(playerId))) {
            CameraMod.LOGGER.warn("Rejected image upload from a non-owner: {}",
                    player.getGameProfile().name());
            return;
        }

        if (length <= 0 || length > maxSize || offset < 0
                || offset > length || bytes.length > length - offset) {
            clearUpload(imageId);
            CameraMod.LOGGER.warn("Rejected invalid image upload from {}", player.getGameProfile().name());
            return;
        }

        if (upload == null) {
            PendingUpload pending = pendingUploads.get(imageId);
            if (pending == null) {
                CameraMod.LOGGER.warn("Rejected unauthorized image upload from {}",
                        player.getGameProfile().name());
                return;
            }
            if (System.currentTimeMillis() - pending.startedAt() > UPLOAD_TIMEOUT_MS) {
                pendingUploads.remove(imageId);
                CameraMod.LOGGER.warn("Rejected expired image upload from {}",
                        player.getGameProfile().name());
                return;
            }

            if (uploads.size() >= MAX_ACTIVE_UPLOADS
                    || countUploads(playerId) >= MAX_UPLOADS_PER_PLAYER) {
                CameraMod.LOGGER.warn("Rejected image upload: too many active uploads for {}",
                        player.getGameProfile().name());
                return;
            }

            pendingUploads.remove(imageId);
            upload = new UploadBuffer(playerId, System.currentTimeMillis(), length);
            uploads.put(imageId, upload);
        } else if (upload.data.length != length) {
            clearUpload(imageId);
            CameraMod.LOGGER.warn("Rejected conflicting image upload from {}",
                    player.getGameProfile().name());
            return;
        }

        for (int i = 0; i < bytes.length; i++) {
            int index = offset + i;

            if (!upload.received.get(index)) {
                upload.received.set(index);
                upload.receivedCount++;
            }

            upload.data[index] = bytes[i];
        }

        if (upload.receivedCount != upload.data.length) {
            return;
        }

        byte[] image = completeImage(imageId);

        if (image == null) {
            CameraMod.LOGGER.warn("Failed to decode uploaded image from {}",
                    player.getGameProfile().name());
            return;
        }

        if (!CameraItem.consumePaper(player)) {
            player.sendOverlayMessage(Component.translatable("message.no_consumable"));
            return;
        }

        imageCache.put(imageId, image);
        saveImageAndGiveItem(player, imageId, image);
    }

    public synchronized byte[] getCachedImage(UUID uuid) {
        return imageCache.get(uuid);
    }

    /** Reads the stored file as-is; does disk IO, so call it off the server thread. */
    public byte[] loadImage(ServerPlayer player, UUID uuid) throws IOException {
        File file = ImageTools.getImageFileLegacy(player, uuid);
        byte[] image = Files.readAllBytes(file.toPath());
        if (image.length > MessageImage.MAX_IMAGE_SIZE) {
            // Legacy PNGs can be too big for one packet: re-encode those as JPEG.
            image = ImageTools.toBytes(ImageTools.loadImage(file));
        }

        synchronized (this) {
            imageCache.put(uuid, image);
        }

        return image;
    }

    private byte[] completeImage(UUID imageId) {
        UploadBuffer upload = uploads.get(imageId);

        if (upload == null || upload.receivedCount != upload.data.length) {
            return null;
        }

        uploads.remove(imageId);

        try {
            ImageTools.checkJpeg(upload.data);
            return upload.data;
        } catch (IOException | RuntimeException e) {
            CameraMod.LOGGER.warn("Failed to decode image {}", imageId, e);
            return null;
        }
    }

    public synchronized boolean isImageOnCooldown(UUID playerId) {
        long now = System.nanoTime();
        cleanupExpiredUploads(System.currentTimeMillis());
        long cooldown = TimeUnit.MILLISECONDS.toNanos(
                CameraMod.SERVER_CONFIG.imageCooldown.get()
        );

        Long lastTaken = cooldowns.get(playerId);

        if (lastTaken == null || now - lastTaken >= cooldown) {
            return false;
        }

        return true;
    }

    public synchronized void recordImageTaken(ServerPlayer player) {
        UUID playerId = player.getUUID();
        long now = System.nanoTime();
        long cooldownMillis = CameraMod.SERVER_CONFIG.imageCooldown.get();
        long cooldown = TimeUnit.MILLISECONDS.toNanos(cooldownMillis);
        cooldowns.put(playerId, now);

        long cooldownTicks = Math.max(1L, (cooldownMillis + 49L) / 50L);
        player.getCooldowns().addCooldown(new ItemStack(CameraMod.CAMERA),
                (int) Math.min(cooldownTicks, Integer.MAX_VALUE));

        if (cooldowns.size() > 1024) {
            cooldowns.entrySet().removeIf(entry -> now - entry.getValue() > cooldown);
        }
        cleanupExpiredUploads(System.currentTimeMillis());
    }

    public synchronized void removePlayer(UUID playerId) {
        cooldowns.remove(playerId);
        uploads.values().removeIf(upload -> upload.owner.equals(playerId));
        pendingUploads.values().removeIf(pending -> pending.owner().equals(playerId));
    }

    private void saveImageAndGiveItem(ServerPlayer player, UUID imageId, byte[] image) {
        MinecraftServer server = player.level().getServer();
        File imageFile = ImageTools.getImageFile(player, imageId);

        if (server == null) {
            return;
        }

        Thread.startVirtualThread(() -> {
            try {
                File parent = imageFile.getParentFile();

                if (parent != null) {
                    Files.createDirectories(parent.toPath());
                }

                Files.write(imageFile.toPath(), image);

                server.execute(() -> {
                    if (server.getPlayerList().getPlayer(player.getUUID()) != player) {
                        return;
                    }

                    ItemStack stack = new ItemStack(CameraMod.IMAGE);
                    ImageData imageData = ImageData.create(player, imageId);
                    imageData.addToImage(stack);

                    if (!player.addItem(stack)) {
                        Containers.dropItemStack(
                                player.level(),
                                player.getX(),
                                player.getY(),
                                player.getZ(),
                                stack
                        );
                    }
                });
            } catch (IOException | RuntimeException e) {
                CameraMod.LOGGER.error("Failed to save uploaded image {}", imageId, e);
            }
        });
    }

    private long countUploads(UUID playerId) {
        return uploads.values().stream().filter(upload -> upload.owner.equals(playerId)).count();
    }

    private long countPendingUploads(UUID playerId) {
        return pendingUploads.values().stream().filter(pending -> pending.owner().equals(playerId)).count();
    }

    private void clearUpload(UUID imageId) {
        uploads.remove(imageId);
        pendingUploads.remove(imageId);
    }

    private void cleanupExpiredUploads(long now) {
        pendingUploads.values().removeIf(pending -> now - pending.startedAt() > UPLOAD_TIMEOUT_MS);
        uploads.values().removeIf(upload -> now - upload.startedAt > UPLOAD_TIMEOUT_MS);
    }

    private static final class UploadBuffer {
        private final UUID owner;
        private final long startedAt;
        private final byte[] data;
        private final BitSet received;
        private int receivedCount;

        private UploadBuffer(UUID owner, long startedAt, int length) {
            this.owner = owner;
            this.startedAt = startedAt;
            this.data = new byte[length];
            this.received = new BitSet(length);
        }
    }

    private record PendingUpload(UUID owner, long startedAt) {
    }
}
