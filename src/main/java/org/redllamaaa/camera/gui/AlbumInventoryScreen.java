package org.redllamaaa.camera.gui;

import org.redllamaaa.camera.CameraMod;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.gui.GuiPipeline;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.player.Inventory;

public class AlbumInventoryScreen extends AbstractContainerScreen<AlbumInventoryContainer> {

    private static final Identifier TEXTURE = CameraMod.id("textures/gui/album.png");

    public AlbumInventoryScreen(AlbumInventoryContainer albumInventory, Inventory playerInventory, Component name) {
        super(albumInventory, playerInventory, name, 176, 222);
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor guiGraphics) {
        super.extractRenderState(guiGraphics);
    }

    @Override
    public void extractBackground(GuiGraphicsExtractor graphics) {
        graphics.blit(GuiPipeline.TEXTURED, TEXTURE, leftPos, topPos, 0, 0, imageWidth, imageHeight, 256, 256);
    }
}
