package org.redllamaaa.camera.gui;

import org.redllamaaa.camera.ClientImageUploadManager;
import org.redllamaaa.camera.ClientImageTools;
import org.redllamaaa.camera.ImageTools;
import org.redllamaaa.camera.CameraMod;
import org.redllamaaa.camera.CameraClientMod;
import org.redllamaaa.camera.Shaders;
import org.redllamaaa.camera.net.MessageRequestUploadCustomImage;
import org.redllamaaa.camera.net.MessageSetShader;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import org.jetbrains.annotations.Nullable;

import java.awt.image.BufferedImage;
import java.io.IOException;
import java.util.UUID;

public class CameraScreen extends Screen {

    private static final Identifier CAMERA_TEXTURE = CameraMod.id("textures/gui/camera.png");
    private static final int GUI_WIDTH = 248;
    private static final int GUI_HEIGHT = 109;
    private static final int FONT_COLOR = 0xFF404040;
    private static final int PADDING = 10;
    private static final int BUTTON_WIDTH = 70;
    private static final int BUTTON_HEIGHT = 20;

    private int index;
    private int leftPos;
    private int topPos;

    @Nullable
    private Button upload;

    public CameraScreen(String currentShader) {
        super(Component.translatable("gui.camera.title"));
        // "none" is first in the list, so an unknown or missing shader falls back to it.
        index = currentShader == null ? 0 : Math.max(0, Shaders.SHADER_LIST.indexOf(currentShader));
    }

    @Override
    protected void init() {
        leftPos = (width - GUI_WIDTH) / 2;
        topPos = (height - GUI_HEIGHT) / 2;
        int filterButtonY = topPos + PADDING + font.lineHeight + PADDING;

        addRenderableWidget(Button.builder(Component.translatable("button.camera.prev"), button -> cycleShader(-1))
                .bounds(leftPos + PADDING, filterButtonY, BUTTON_WIDTH, BUTTON_HEIGHT).build());
        addRenderableWidget(Button.builder(Component.translatable("button.camera.next"), button -> cycleShader(1))
                .bounds(leftPos + GUI_WIDTH - BUTTON_WIDTH - PADDING, filterButtonY, BUTTON_WIDTH, BUTTON_HEIGHT).build());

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
                    leftPos + GUI_WIDTH / 2 - BUTTON_WIDTH / 2,
                    topPos + GUI_HEIGHT - BUTTON_HEIGHT - PADDING,
                    BUTTON_WIDTH,
                    BUTTON_HEIGHT
            ).build());
        }
    }

    @Override
    public void tick() {
        if (upload != null) {
            upload.active = !ClientImageTools.isFileChooserOpen();
        }
    }

    private void cycleShader(int step) {
        index = Math.floorMod(index + step, Shaders.SHADER_LIST.size());
        ClientPlayNetworking.send(new MessageSetShader(Shaders.SHADER_LIST.get(index)));
    }

    @Override
    public void extractBackground(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTicks) {
        graphics.blit(RenderPipelines.GUI_TEXTURED, CAMERA_TEXTURE, leftPos, topPos, 0, 0, GUI_WIDTH, GUI_HEIGHT, 256, 256);
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor guiGraphics, int mouseX, int mouseY, float partialTicks) {
        super.extractRenderState(guiGraphics, mouseX, mouseY, partialTicks);
        drawCentered(guiGraphics, Component.translatable("gui.camera.choose_filter"), topPos + PADDING, FONT_COLOR);
        drawCentered(guiGraphics, Component.translatable("shader." + Shaders.SHADER_LIST.get(index)),
                topPos + PADDING + font.lineHeight + PADDING + BUTTON_HEIGHT / 2 - font.lineHeight / 2, 0xFFFFFFFF);
        drawCentered(guiGraphics, Component.translatable("gui.camera.upload_image"),
                topPos + GUI_HEIGHT - PADDING - BUTTON_HEIGHT - PADDING - font.lineHeight, FONT_COLOR);
    }

    private void drawCentered(GuiGraphicsExtractor guiGraphics, Component text, int y, int color) {
        guiGraphics.text(font, text.getVisualOrderText(), leftPos + (GUI_WIDTH - font.width(text)) / 2, y, color, false);
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
