
package org.redllamaaa.camera.net;

import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.core.UUIDUtil;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;
import org.redllamaaa.camera.CameraMod;

import java.io.IOException;
import java.util.UUID;

public record MessageRequestImage(UUID imgUUID) implements CustomPacketPayload {

    public static final Type<MessageRequestImage> TYPE = new Type<>(
            CameraMod.id("request_image")
    );

    public static final StreamCodec<RegistryFriendlyByteBuf, MessageRequestImage> CODEC =
            StreamCodec.composite(
                    UUIDUtil.STREAM_CODEC,
                    MessageRequestImage::imgUUID,
                    MessageRequestImage::new
            );

    @Override
    public Type<MessageRequestImage> type() {
        return TYPE;
    }

    public static void register() {
        PayloadTypeRegistry.serverboundPlay().register(TYPE, CODEC);

        ServerPlayNetworking.registerGlobalReceiver(TYPE, (payload, context) -> {
            UUID uuid = payload.imgUUID();
            byte[] cached = CameraMod.PACKET_MANAGER.getCachedImage(uuid);
            if (cached != null) {
                context.responseSender().sendPacket(new MessageImage(uuid, cached));
                return;
            }

            // Cache miss: read the file off the server thread. Connection.send is thread-safe.
            ServerPlayer sender = context.player();
            Thread.startVirtualThread(() -> {
                try {
                    byte[] data = CameraMod.PACKET_MANAGER.loadImage(sender, uuid);
                    context.responseSender().sendPacket(new MessageImage(uuid, data));
                } catch (IOException | IllegalArgumentException e) {
                    CameraMod.LOGGER.error("Failed to retrieve image {}", uuid, e);
                    context.responseSender().sendPacket(new MessageImageUnavailable(uuid));
                }
            });
        });
    }
}
