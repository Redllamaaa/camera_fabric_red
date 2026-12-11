package org.redllamaaa.camera.net;

import com.mojang.brigadier.Command;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.fabricmc.fabric.api.networking.v1.PlayerLookup;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.permissions.PermissionCheck;
import net.minecraft.server.permissions.Permissions;
import org.redllamaaa.camera.CameraMod;

public final class ConfigNetworking {
    private ConfigNetworking() {
    }

    public static void register() {
        PayloadTypeRegistry.clientboundPlay().register(
                ConfigSyncPayload.Open.TYPE,
                ConfigSyncPayload.Open.CODEC
        );
        PayloadTypeRegistry.clientboundPlay().register(
                ConfigSyncPayload.Settings.TYPE,
                ConfigSyncPayload.Settings.CODEC
        );
        PayloadTypeRegistry.serverboundPlay().register(
                ConfigSyncPayload.Update.TYPE,
                ConfigSyncPayload.Update.CODEC
        );

        ServerPlayConnectionEvents.JOIN.register((handler, sender, server) ->
                ServerPlayNetworking.send(handler.player, createSettingsPayload())
        );

        ServerPlayNetworking.registerGlobalReceiver(
                ConfigSyncPayload.Update.TYPE,
                (payload, context) -> {
                    ServerPlayer player = context.player();

                    if (!player.permissions().hasPermission(Permissions.COMMANDS_GAMEMASTER)) {
                        player.sendSystemMessage(Component.literal(
                                "You do not have permission to change camera settings."
                        ));
                        return;
                    }

                    apply(player.level().getServer(), payload.values());

                    player.sendSystemMessage(Component.literal("Camera settings saved."));
                    ServerPlayNetworking.send(player, createOpenPayload());
                }
        );

        CommandRegistrationCallback.EVENT.register((dispatcher, registryAccess, environment) ->
                dispatcher.register(
                        Commands.literal("camera")
                                .then(Commands.literal("config")
                                        .requires(Commands.hasPermission(new PermissionCheck.Require(Permissions.COMMANDS_GAMEMASTER)))
                                        .executes(context -> {
                                            ServerPlayer player = context.getSource().getPlayerOrException();
                                            ServerPlayNetworking.send(player, createOpenPayload());
                                            return Command.SINGLE_SUCCESS;
                                        })
                                )
                )
        );
    }

    /** Clamps and saves the values, then syncs the client-visible settings to everyone on {@code server} (nullable). */
    public static void apply(MinecraftServer server, ConfigSyncPayload.Values values) {
        var config = CameraMod.SERVER_CONFIG;

        config.imageCooldown.set(Math.clamp(values.imageCooldown(), 100, Integer.MAX_VALUE));
        config.cameraConsumeItemAmount.set(Math.clamp(values.cameraConsumeItemAmount(), 1, Short.MAX_VALUE));
        config.maxImageSizeKb.set(Math.clamp(values.maxImageSizeKb(), 50, 1000));
        config.imageCompression.set(
                Double.isFinite(values.imageCompression())
                        ? Math.clamp(values.imageCompression(), 0.1D, 1.0D)
                        : 0.5D
        );
        config.allowImageUpload.set(values.allowImageUpload());
        config.frameOnlyOwnerModify.set(values.frameOnlyOwnerModify());
        config.advancedImageData.set(values.advancedImageData());
        config.advancedDataMaxEntities.set(Math.clamp(values.advancedDataMaxEntities(), 1, 128));

        config.save();

        if (server != null) {
            ConfigSyncPayload.Settings settings = createSettingsPayload();
            PlayerLookup.all(server).forEach(player -> ServerPlayNetworking.send(player, settings));
        }
    }

    private static ConfigSyncPayload.Open createOpenPayload() {
        return new ConfigSyncPayload.Open(currentValues());
    }

    public static ConfigSyncPayload.Values currentValues() {
        var config = CameraMod.SERVER_CONFIG;

        return new ConfigSyncPayload.Values(
                config.imageCooldown.get(),
                config.cameraConsumeItemAmount.get(),
                config.maxImageSizeKb.get(),
                config.imageCompression.get(),
                config.allowImageUpload.get(),
                config.frameOnlyOwnerModify.get(),
                config.advancedImageData.get(),
                config.advancedDataMaxEntities.get()
        );
    }

    private static ConfigSyncPayload.Settings createSettingsPayload() {
        return new ConfigSyncPayload.Settings(CameraMod.SERVER_CONFIG.allowImageUpload.get());
    }
}
