package org.redllamaaa.camera.gui;

import org.redllamaaa.camera.CameraMod;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.player.Inventory;

public class AlbumInventoryScreen extends AbstractContainerScreen<AlbumInventoryContainer> {

    private static final Identifier TEXTURE = CameraMod.id("textures/gui/album.png");

    public AlbumInventoryScreen(AlbumInventoryContainer albumInventory, Inventory playerInventory, Component name) {
        super(albumInventory, playerInventory, name, 176, 222);
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor guiGraphics, int mouseX, int mouseY, float partialTicks) {
        super.extractRenderState(guiGraphics, mouseX, mouseY, partialTicks);
        extractTooltip(guiGraphics, mouseX, mouseY);
    }

    @Override
    public void extractBackground(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTicks) {
        graphics.blit(RenderPipelines.GUI_TEXTURED, TEXTURE, leftPos, topPos, 0, 0, imageWidth, imageHeight, 256, 256);
    }
}
