package org.redllamaaa.camera.net;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import org.redllamaaa.camera.CameraMod;

public final class ConfigSyncPayload {
    private ConfigSyncPayload() {
    }

    public record Settings(boolean allowImageUpload) implements CustomPacketPayload {
        public static final Type<Settings> TYPE = new Type<>(CameraMod.id("settings_sync"));
        public static final StreamCodec<RegistryFriendlyByteBuf, Settings> CODEC =
                ByteBufCodecs.BOOL.map(Settings::new, Settings::allowImageUpload).cast();

        @Override
        public Type<? extends CustomPacketPayload> type() {
            return TYPE;
        }
    }

    /** The editable server settings, sent to the config screen (Open) and back (Update). */
    public record Values(
            int imageCooldown,
            int cameraConsumeItemAmount,
            int maxImageSizeKb,
            double imageCompression,
            boolean allowImageUpload,
            boolean frameOnlyOwnerModify,
            boolean advancedImageData,
            int advancedDataMaxEntities
    ) {
        public static final StreamCodec<RegistryFriendlyByteBuf, Values> CODEC = StreamCodec.composite(
                ByteBufCodecs.VAR_INT, Values::imageCooldown,
                ByteBufCodecs.VAR_INT, Values::cameraConsumeItemAmount,
                ByteBufCodecs.VAR_INT, Values::maxImageSizeKb,
                ByteBufCodecs.DOUBLE, Values::imageCompression,
                ByteBufCodecs.BOOL, Values::allowImageUpload,
                ByteBufCodecs.BOOL, Values::frameOnlyOwnerModify,
                ByteBufCodecs.BOOL, Values::advancedImageData,
                ByteBufCodecs.VAR_INT, Values::advancedDataMaxEntities,
                Values::new
        );
    }

    public record Open(Values values) implements CustomPacketPayload {
        public static final Type<Open> TYPE = new Type<>(CameraMod.id("config_open"));
        public static final StreamCodec<RegistryFriendlyByteBuf, Open> CODEC = Values.CODEC.map(Open::new, Open::values);

        @Override
        public Type<? extends CustomPacketPayload> type() {
            return TYPE;
        }
    }

    public record Update(Values values) implements CustomPacketPayload {
        public static final Type<Update> TYPE = new Type<>(CameraMod.id("config_update"));
        public static final StreamCodec<RegistryFriendlyByteBuf, Update> CODEC = Values.CODEC.map(Update::new, Update::values);

        @Override
        public Type<? extends CustomPacketPayload> type() {
            return TYPE;
        }
    }
}
