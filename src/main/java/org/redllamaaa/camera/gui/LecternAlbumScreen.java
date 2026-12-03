
package org.redllamaaa.camera.gui;

import org.redllamaaa.camera.CameraMod;
import org.redllamaaa.camera.net.MessageAlbumPage;
import org.redllamaaa.camera.net.MessageTakeBook;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.gui.components.Button;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerListener;
import net.minecraft.world.item.ItemStack;

public class LecternAlbumScreen extends AlbumScreen {

    private final ContainerListener listener = new ContainerListener() {
        @Override
        public void slotChanged(
                AbstractContainerMenu containerToSend,
                int slotInd,
                ItemStack stack
        ) {
            updateContents();
        }

        @Override
        public void dataChanged(
                AbstractContainerMenu containerIn,
                int varToUpdate,
                int newValue
        ) {
            if (varToUpdate == 0) {
                updatePage();
            }
        }
    };

    public LecternAlbumScreen(
            AlbumContainer albumContainer,
            Inventory inv,
            Component titleIn
    ) {
        super(albumContainer, inv, titleIn);
    }


    @Override
    protected void init() {
        super.init();
        menu.addSlotListener(listener);

        if (minecraft.player != null && minecraft.player.mayBuild()) {
            addRenderableWidget(Button.builder(
                    Component.translatable("lectern.take_book"),
                    button -> ClientPlayNetworking.send(new MessageTakeBook())
            ).bounds(
                    width / 2 - 50,
                    height - 25,
                    100,
                    20
            ).build());
        }
    }

    @Override
    public void onClose() {
        super.onClose();
        menu.removeSlotListener(listener);
    }

    @Override
    protected void next() {
        super.next();
        sendPageUpdate(index);
    }

    @Override
    protected void previous() {
        super.previous();
        sendPageUpdate(index);
    }

    private void sendPageUpdate(int page) {
        ClientPlayNetworking.send(new MessageAlbumPage(page));
    }

    @Override
    protected void playPageTurnSound() {
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }

    private void updateContents() {
        images = CameraMod.ALBUM.getImages(menu.getAlbum());
        imageNames = CameraMod.ALBUM.getImageNames(menu.getAlbum());
    }

    private void updatePage() {
        setIndex(menu.getPage());
    }
}
