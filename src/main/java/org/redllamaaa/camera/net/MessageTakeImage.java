
package org.redllamaaa.camera.net;

import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.core.UUIDUtil;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;
import org.redllamaaa.camera.CameraMod;

import java.util.UUID;

public record MessageTakeImage(UUID uuid, String shader) implements CustomPacketPayload {

    public static final Type<MessageTakeImage> TYPE = new Type<>(
            CameraMod.id("take_image")
    );

    public static final StreamCodec<RegistryFriendlyByteBuf, MessageTakeImage> CODEC =
            StreamCodec.composite(
                    UUIDUtil.STREAM_CODEC,
                    MessageTakeImage::uuid,
                    net.minecraft.network.codec.ByteBufCodecs.stringUtf8(128),
                    MessageTakeImage::shader,
                    MessageTakeImage::new
            );

    @Override
    public Type<MessageTakeImage> type() {
        return TYPE;
    }

    public static void registerType() {
        PayloadTypeRegistry.clientboundPlay().register(TYPE, CODEC);
    }

    public static void sendToPlayer(net.minecraft.server.level.ServerPlayer player, UUID uuid, String shader) {
        ServerPlayNetworking.send(player, new MessageTakeImage(uuid, shader));
    }
}
