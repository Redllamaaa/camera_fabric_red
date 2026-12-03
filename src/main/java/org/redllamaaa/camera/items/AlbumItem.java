package org.redllamaaa.camera.items;

import org.redllamaaa.camera.ClientHooks;
import org.redllamaaa.camera.ImageData;
import org.redllamaaa.camera.CameraMod;
import org.redllamaaa.camera.gui.AlbumInventoryContainer;
import org.redllamaaa.camera.inventory.AlbumInventory;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.*;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LecternBlock;
import net.minecraft.world.level.block.state.BlockState;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

public class AlbumItem extends Item {

    public AlbumItem(Properties properties) {
        super(properties.stacksTo(1));
    }

    @Override
    public InteractionResult use(Level worldIn, Player playerIn, InteractionHand handIn) {
        ItemStack stack = playerIn.getItemInHand(handIn);
        if (playerIn.isShiftKeyDown()) {
            if (!playerIn.level().isClientSide() && playerIn instanceof ServerPlayer serverPlayer) {
                serverPlayer.openMenu(new MenuProvider() {

                    @Override
                    public AbstractContainerMenu createMenu(int id, Inventory playerInventory, Player playerEntity) {
                        return new AlbumInventoryContainer(id, playerInventory, new AlbumInventory(stack));
                    }

                    @Override
                    public Component getDisplayName() {
                        return Component.translatable(AlbumItem.this.getDescriptionId());
                    }
                });
            }
        } else {
            openAlbum(playerIn, stack);
        }
        return InteractionResult.SUCCESS;
    }

    public static void openAlbum(Player player, ItemStack album) {
        if (player.level().isClientSide()) {
            List<UUID> images = CameraMod.ALBUM.getImages(album);
            if (!images.isEmpty()) {
                ClientHooks.openAlbum(images, CameraMod.ALBUM.getImageNames(album));
            }
        }
    }

    @Override
    public InteractionResult useOn(UseOnContext context) {
        Level world = context.getLevel();
        BlockPos blockpos = context.getClickedPos();
        BlockState blockstate = world.getBlockState(blockpos);
        if (blockstate.is(Blocks.LECTERN)) {
            return LecternBlock.tryPlaceBook(context.getPlayer(), world, blockpos, blockstate, context.getItemInHand()) ? InteractionResult.SUCCESS : InteractionResult.PASS;
        } else {
            return InteractionResult.PASS;
        }
    }

    public List<UUID> getImages(ItemStack stack) {
        return imageStacks(stack).stream().map(image -> ImageData.fromStack(image).getId()).toList();
    }

    public List<String> getImageNames(ItemStack stack) {
        return imageStacks(stack).stream()
                .map(image -> image.get(DataComponents.CUSTOM_NAME) != null ? image.getHoverName().getString() : "")
                .toList();
    }

    /** The album's slots that hold an image with data, in slot order. */
    private static List<ItemStack> imageStacks(ItemStack album) {
        if (album.isEmpty()) {
            return List.of();
        }
        Container inventory = new AlbumInventory(album);
        List<ItemStack> images = new ArrayList<>();
        for (int i = 0; i < inventory.getContainerSize(); i++) {
            ItemStack image = inventory.getItem(i);
            if (ImageData.fromStack(image) != null) {
                images.add(image);
            }
        }
        return images;
    }
}
