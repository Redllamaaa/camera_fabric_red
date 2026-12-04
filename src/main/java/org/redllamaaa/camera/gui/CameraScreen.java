package org.redllamaaa.camera.gui;

import org.redllamaaa.camera.ClientImageUploadManager;
import org.redllamaaa.camera.ClientImageTools;
import org.redllamaaa.camera.ImageTools;
import org.redllamaaa.camera.CameraClientMod;
import org.redllamaaa.camera.Shaders;
import org.redllamaaa.camera.net.MessageRequestUploadCustomImage;
import org.redllamaaa.camera.net.MessageSetShader;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.network.chat.Component;
import org.jetbrains.annotations.Nullable;

import java.awt.image.BufferedImage;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/** Filter picker plus a short how-to, laid out like a vanilla options screen. */
public class CameraScreen extends Screen {

    private static final int COLUMNS = 4;
    private static final int BUTTON_WIDTH = 74;
    private static final int BUTTON_HEIGHT = 20;
    private static final int GAP = 4;
    private static final int GRID_WIDTH = COLUMNS * BUTTON_WIDTH + (COLUMNS - 1) * GAP;
    private static final int GRAY = 0xFFA0A0A0;
    private static final List<Component> HELP = List.of(
            Component.translatable("gui.camera.help.raise"),
            Component.translatable("gui.camera.help.zoom"),
            Component.translatable("gui.camera.help.paper"),
            Component.translatable("gui.camera.help.menu"));

    private final List<Button> filterButtons = new ArrayList<>();
    private int index;
    private int top;
    private int helpY;

    @Nullable
    private Button upload;

    public CameraScreen(String currentShader) {
        super(Component.translatable("gui.camera.title"));
        // "none" is first in the list, so an unknown or missing shader falls back to it.
        index = currentShader == null ? 0 : Math.max(0, Shaders.SHADER_LIST.indexOf(currentShader));
    }

    @Override
    protected void init() {
        int rows = Math.ceilDiv(Shaders.SHADER_LIST.size(), COLUMNS);
        int gridHeight = rows * BUTTON_HEIGHT + (rows - 1) * GAP;
        int helpHeight = (HELP.size() + 1) * (font.lineHeight + 3);
        // title, filter label, grid, help, bottom buttons
        int contentHeight = 20 + 14 + gridHeight + 14 + helpHeight + 10 + BUTTON_HEIGHT;
        top = Math.max(8, (height - contentHeight) / 2);

        int left = (width - GRID_WIDTH) / 2;
        int gridY = top + 34;
        filterButtons.clear();
        for (int i = 0; i < Shaders.SHADER_LIST.size(); i++) {
            int filter = i;
            filterButtons.add(addRenderableWidget(Button.builder(
                    Component.translatable("shader." + Shaders.SHADER_LIST.get(i)), button -> selectShader(filter))
                    .bounds(left + i % COLUMNS * (BUTTON_WIDTH + GAP), gridY + i / COLUMNS * (BUTTON_HEIGHT + GAP),
                            BUTTON_WIDTH, BUTTON_HEIGHT)
                    .build()));
        }
        updateFilterButtons();

        helpY = gridY + gridHeight + 14;
        int bottomY = helpY + helpHeight + 10;
        int half = (GRID_WIDTH - GAP) / 2;

        if (CameraClientMod.serverAllowsImageUpload) {
            upload = addRenderableWidget(Button.builder(Component.translatable("button.camera.upload"), button -> chooseImage())
                    .tooltip(Tooltip.create(Component.translatable("button.camera.upload.tooltip")))
                    .bounds(left, bottomY, half, BUTTON_HEIGHT).build());
            addRenderableWidget(Button.builder(CommonComponents.GUI_DONE, button -> onClose())
                    .bounds(left + half + GAP, bottomY, half, BUTTON_HEIGHT).build());
        } else {
            addRenderableWidget(Button.builder(CommonComponents.GUI_DONE, button -> onClose())
                    .bounds((width - half) / 2, bottomY, half, BUTTON_HEIGHT).build());
        }
    }

    private void chooseImage() {
        ClientImageTools.chooseImage(file -> {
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
        });
    }

    @Override
    public void tick() {
        if (upload != null) {
            upload.active = !ClientImageTools.isFileChooserOpen();
        }
    }

    private void selectShader(int filter) {
        index = filter;
        updateFilterButtons();
        ClientPlayNetworking.send(new MessageSetShader(Shaders.SHADER_LIST.get(index)));
    }

    /** The selected filter's button is disabled, so it reads as "already chosen". */
    private void updateFilterButtons() {
        for (int i = 0; i < filterButtons.size(); i++) {
            filterButtons.get(i).active = i != index;
        }
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor guiGraphics, int mouseX, int mouseY, float partialTicks) {
        super.extractRenderState(guiGraphics, mouseX, mouseY, partialTicks);
        int centerX = width / 2;
        guiGraphics.centeredText(font, title, centerX, top, 0xFFFFFFFF);
        guiGraphics.centeredText(font, Component.translatable("gui.camera.filter",
                Component.translatable("shader." + Shaders.SHADER_LIST.get(index))), centerX, top + 20, GRAY);

        int y = helpY;
        guiGraphics.centeredText(font, Component.translatable("gui.camera.help"), centerX, y, 0xFFFFFFFF);
        for (Component line : HELP) {
            y += font.lineHeight + 3;
            guiGraphics.centeredText(font, line, centerX, y, GRAY);
        }
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
