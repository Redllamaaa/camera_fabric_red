
package org.redllamaaa.camera;

import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerEntityEvents;
import net.fabricmc.fabric.api.event.player.AttackEntityCallback;
import net.fabricmc.fabric.api.event.player.UseBlockCallback;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;

public class ServerEvents {

    public static void register() {
        ServerTickEvents.END_LEVEL_TICK.register(world -> {
            for (Player player : world.players()) {
                if (player.getMainHandItem().is(CameraMod.CAMERA)
                        || player.getOffhandItem().is(CameraMod.CAMERA)) {
                    continue;
                }

                for (int i = 0; i < player.getInventory().getContainerSize(); i++) {
                    disableCamera(player.getInventory().getItem(i));
                }
            }
        });

        UseBlockCallback.EVENT.register((player, world, hand, hitResult) -> {
            for (InteractionHand interactionHand : InteractionHand.values()) {
                ItemStack stack = player.getItemInHand(interactionHand);

                if (stack.is(CameraMod.CAMERA) && CameraMod.CAMERA.isActive(stack)) {
                    return InteractionResult.FAIL;
                }
            }

            return InteractionResult.PASS;
        });

        AttackEntityCallback.EVENT.register((player, world, hand, entity, hitResult) -> {
            for (InteractionHand interactionHand : InteractionHand.values()) {
                ItemStack stack = player.getItemInHand(interactionHand);

                if (stack.is(CameraMod.CAMERA) && CameraMod.CAMERA.isActive(stack)) {
                    return InteractionResult.FAIL;
                }
            }

            return InteractionResult.PASS;
        });

        ServerLivingEntityEvents.ALLOW_DAMAGE.register((entity, source, amount) -> {
            Entity attacker = source.getDirectEntity();

            if (!(attacker instanceof Player player)) {
                return true;
            }

            for (InteractionHand hand : InteractionHand.values()) {
                ItemStack stack = player.getItemInHand(hand);

                if (stack.is(CameraMod.CAMERA) && CameraMod.CAMERA.isActive(stack)) {
                    return false;
                }
            }

            return true;
        });

        ServerPlayConnectionEvents.DISCONNECT.register((handler, server) ->
                CameraMod.PACKET_MANAGER.removePlayer(handler.player.getUUID()));

        ServerEntityEvents.ENTITY_LOAD.register((entity, world) -> {
            if (entity instanceof ItemEntity itemEntity) {
                disableCamera(itemEntity.getItem());
            }
        });
    }

    private static void disableCamera(ItemStack stack) {
        if (stack.is(CameraMod.CAMERA)) {
            CameraMod.CAMERA.setActive(stack, false);
        }
    }
}
