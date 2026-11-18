package org.redllamaaa.camera.gui;

import org.redllamaaa.camera.CameraClientMod;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.player.Inventory;
import org.redllamaaa.camera.CameraMod;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

public class AlbumScreen extends AbstractContainerScreen<AlbumContainer> {

    protected int index;
    protected List<UUID> images;
    protected List<String> imageNames;

    public AlbumScreen(AlbumContainer screenContainer, Inventory inv, Component titleIn, List<UUID> images) {
        this(screenContainer, inv, titleIn, images, new ArrayList<>());
    }

    public AlbumScreen(AlbumContainer screenContainer, Inventory inv, Component titleIn, List<UUID> images, List<String> names) {
        super(screenContainer, inv, titleIn);
        this.images = images;
        this.imageNames = names;
    }

    public AlbumScreen(AlbumContainer screenContainer, Inventory inv, Component titleIn) {
        this(screenContainer, inv, titleIn, new ArrayList<>());
    }

    public AlbumScreen(List<UUID> images) {
        this(images, new ArrayList<>());
    }

    public AlbumScreen(List<UUID> images, List<String> names) {
        this(new AlbumContainer(-1), Minecraft.getInstance().player.getInventory(), Component.translatable("gui.album.title"), images, names);
    }

    @Override
    public void extractBackground(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float a) {

    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor guiGraphics, int mouseX, int mouseY, float partialTicks) {
        extractBlurredBackground(guiGraphics);

        if (images.isEmpty()) {
            return;
        }
        UUID uuid = images.get(index);
        ImageScreen.drawImage(guiGraphics, width, height, uuid);
        Component count = Component.translatable("gui.album.picture_count", index + 1, images.size());
        guiGraphics.text(font, count.getVisualOrderText(), (width - font.width(count)) / 2, 12, 0xFFFFFFFF, true);
        Component hint = Component.translatable("gui.album.scroll_hint");
        guiGraphics.text(font, hint.getVisualOrderText(), (width - font.width(hint)) / 2, height - 20, 0xFFFFFFFF, true);
        if (index < imageNames.size() && !imageNames.get(index).isBlank()) {
            Component name = Component.literal(imageNames.get(index));
            guiGraphics.text(font, name.getVisualOrderText(), (width - font.width(name)) / 2, height - 34, 0xFFFFFFFF, true);
        }
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double deltaX, double deltaY) {
        if (deltaY < 0D) {
            next();
        } else {
            previous();
        }
        return true;
    }

    protected void next() {
        setIndex(index + 1);
    }

    protected void previous() {
        setIndex(index - 1);
    }

    protected void setIndex(int i) {
        if (index == i) {
            return;
        }
        index = i;
        if (index >= images.size()) {
            index = 0;
        } else if (index < 0) {
            index = images.size() - 1;
        }
        playPageTurnSound();
    }

    protected void playPageTurnSound() {
        minecraft.level.playLocalSound(minecraft.player.getX(), minecraft.player.getY(), minecraft.player.getZ(), SoundEvents.BOOK_PAGE_TURN, SoundSource.MASTER, 1F, minecraft.level.getRandom().nextFloat() * 0.1F + 0.9F, false);
    }

    private boolean wasNextDown;
    private boolean wasPreviousDown;

    @Override
    public void containerTick() {
        super.containerTick();
        boolean isNextDown = CameraClientMod.KEY_NEXT.isDown();
        boolean isPreviousDown = CameraClientMod.KEY_PREVIOUS.isDown();
        if (wasNextDown != (wasNextDown = isNextDown) && !isNextDown) {
            next();
        } else if (wasPreviousDown != (wasPreviousDown = isPreviousDown) && !isPreviousDown) {
            previous();
        }
    }

    @Override
    protected void extractLabels(GuiGraphicsExtractor graphics, int xm, int ym) {

    }
}
