package org.redllamaaa.camera.gui;

import org.redllamaaa.camera.ClientImageUploadManager;
import org.redllamaaa.camera.ClientImageTools;
import org.redllamaaa.camera.ImageTools;
import org.redllamaaa.camera.CameraMod;
import org.redllamaaa.camera.CameraClientMod;
import org.redllamaaa.camera.Shaders;
import org.redllamaaa.camera.net.MessageRequestUploadCustomImage;
import org.redllamaaa.camera.net.MessageSetShader;
import org.redllamaaa.util.FontColorUtils;
import org.redllamaaa.util.inventory.ScreenBase;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.resources.Identifier;
import net.minecraft.world.inventory.AbstractContainerMenu;
import org.jetbrains.annotations.Nullable;

import java.awt.image.BufferedImage;
import java.io.IOException;
import java.util.UUID;

public class CameraScreen extends ScreenBase<AbstractContainerMenu> {

    private static final Identifier CAMERA_TEXTURE = CameraMod.id("textures/gui/camera.png");

    private static final int PADDING = 10;
    private static final int BUTTON_WIDTH = 70;
    private static final int BUTTON_HEIGHT = 20;

    private int index = 0;

    @Nullable
    private Button upload;

    public CameraScreen(String currentShader) {
        super(
                CAMERA_TEXTURE,
                new DummyContainer(),
                Minecraft.getInstance().player.getInventory(),
                Component.translatable("gui.camera.title"),
                248,
                109
        );

        for (int i = 0; i < Shaders.SHADER_LIST.size(); i++) {
            String shader = Shaders.SHADER_LIST.get(i);

            if (currentShader == null) {
                if (shader.equals("none")) {
                    index = i;
                    break;
                }
            } else if (shader.equals(currentShader)) {
                index = i;
                break;
            }
        }
    }

    @Override
    protected void init() {
        super.init();
        clearWidgets();

        addRenderableWidget(Button.builder(
                Component.translatable("button.camera.prev"),
                button -> {
                    index--;
                    if (index < 0) {
                        index = Shaders.SHADER_LIST.size() - 1;
                    }
                    sendShader();
                }
        ).bounds(
                leftPos + PADDING,
                topPos + PADDING + font.lineHeight + PADDING,
                BUTTON_WIDTH,
                BUTTON_HEIGHT
        ).build());

        addRenderableWidget(Button.builder(
                Component.translatable("button.camera.next"),
                button -> {
                    index++;
                    if (index >= Shaders.SHADER_LIST.size()) {
                        index = 0;
                    }
                    sendShader();
                }
        ).bounds(
                leftPos + imageWidth - BUTTON_WIDTH - PADDING,
                topPos + PADDING + font.lineHeight + PADDING,
                BUTTON_WIDTH,
                BUTTON_HEIGHT
        ).build());

        if (CameraClientMod.serverAllowsImageUpload) {
            upload = addRenderableWidget(Button.builder(
                    Component.translatable("button.camera.upload"),
                    button -> ClientImageTools.chooseImage(file -> {
                        try {
                            UUID uuid = UUID.randomUUID();
                            BufferedImage image = ImageTools.loadImage(file);

                            ClientImageUploadManager.addImage(uuid, image);
                            ClientPlayNetworking.send(new MessageRequestUploadCustomImage(uuid));
                        } catch (IOException e) {
                            Minecraft.getInstance().player.sendOverlayMessage(
                                    Component.translatable("message.upload_error", e.getMessage())
                            );
                            e.printStackTrace();
                        }

                        Minecraft.getInstance().gui.setScreen(null);
                    })
            ).bounds(
                    leftPos + imageWidth / 2 - BUTTON_WIDTH / 2,
                    topPos + imageHeight - BUTTON_HEIGHT - PADDING,
                    BUTTON_WIDTH,
                    BUTTON_HEIGHT
            ).build());
        }
    }

    @Override
    public void containerTick() {
        super.containerTick();

        if (upload != null) {
            upload.active = !ClientImageTools.isFileChooserOpen();
        }
    }

    private void sendShader() {
        ClientPlayNetworking.send(new MessageSetShader(Shaders.SHADER_LIST.get(index)));
    }

    @Override
    protected void extractLabels(GuiGraphicsExtractor guiGraphics, int mouseX, int mouseY) {
        super.extractLabels(guiGraphics, mouseX, mouseY);

        MutableComponent chooseFilter = Component.translatable("gui.camera.choose_filter");
        int chooseFilterWidth = font.width(chooseFilter);

        guiGraphics.text(
                font,
                chooseFilter.getVisualOrderText(),
                imageWidth / 2 - chooseFilterWidth / 2,
                10,
                FONT_COLOR,
                false
        );

        MutableComponent shaderName = Component.translatable("shader." + Shaders.SHADER_LIST.get(index));
        int shaderWidth = font.width(shaderName);

        guiGraphics.text(
                font,
                shaderName.getVisualOrderText(),
                imageWidth / 2 - shaderWidth / 2,
                PADDING + font.lineHeight + PADDING + BUTTON_HEIGHT / 2 - font.lineHeight / 2,
                FontColorUtils.WHITE,
                false
        );

        MutableComponent uploadImage = Component.translatable("gui.camera.upload_image");
        int uploadImageWidth = font.width(uploadImage);

        guiGraphics.text(
                font,
                uploadImage.getVisualOrderText(),
                imageWidth / 2 - uploadImageWidth / 2,
                imageHeight - PADDING - BUTTON_HEIGHT - PADDING - font.lineHeight,
                FONT_COLOR,
                false
        );
    }
}
