package org.redllamaaa.camera.gui;

import org.redllamaaa.camera.CameraMod;
import org.redllamaaa.camera.entities.ImageEntity;
import org.redllamaaa.camera.net.MessageResizeFrame;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.TextColor;
import net.minecraft.resources.Identifier;
import net.minecraft.util.ARGB;
import net.minecraft.world.phys.AABB;

import java.util.List;
import java.util.UUID;

public class ResizeFrameScreen extends Screen {

    private static final Identifier CAMERA_TEXTURE = CameraMod.id("textures/gui/resize_frame.png");
    private static final int GUI_WIDTH = 248;
    private static final int GUI_HEIGHT = 109;
    private static final int PADDING = 10;
    private static final int BUTTON_HEIGHT = 20;
    private static final int BUTTON_WIDTH = 50;

    private final UUID uuid;
    private float visibility;
    private Button visibilityButton;
    private long lastCheck;
    private int leftPos;
    private int topPos;

    public ResizeFrameScreen(UUID uuid) {
        super(Component.translatable("gui.frame.resize"));
        this.uuid = uuid;
        this.visibility = CameraMod.CLIENT_CONFIG.resizeGuiOpacity.get();
    }

    @Override
    protected void init() {
        leftPos = (width - GUI_WIDTH) / 2;
        topPos = (height - GUI_HEIGHT) / 2;
        int middleY = height / 2 - BUTTON_HEIGHT / 2;
        int middleX = width / 2 - BUTTON_WIDTH / 2;

        arrowButton(MessageResizeFrame.Direction.LEFT, leftPos + PADDING, middleY);
        arrowButton(MessageResizeFrame.Direction.RIGHT, leftPos + GUI_WIDTH - BUTTON_WIDTH - PADDING, middleY);
        arrowButton(MessageResizeFrame.Direction.UP, middleX, topPos + PADDING);
        arrowButton(MessageResizeFrame.Direction.DOWN, middleX, topPos + GUI_HEIGHT - PADDING - BUTTON_HEIGHT);

        visibilityButton = addRenderableWidget(Button.builder(
                Component.translatable("tooltip.visibility_short"),
                button -> {
                    visibility -= 0.25F;
                    if (visibility < 0F) {
                        visibility = 1F;
                    }
                    CameraMod.CLIENT_CONFIG.resizeGuiOpacity.set(visibility);
                    CameraMod.CLIENT_CONFIG.save();
                }
        ).bounds(leftPos + GUI_WIDTH - 20 - PADDING, topPos + PADDING, 20, 20).build());
    }

    private void arrowButton(MessageResizeFrame.Direction direction, int x, int y) {
        addRenderableWidget(Button.builder(Component.empty(), button -> ClientPlayNetworking.send(
                new MessageResizeFrame(uuid, direction, !minecraft.hasShiftDown())
        )).bounds(x, y, BUTTON_WIDTH, BUTTON_HEIGHT).build());
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor guiGraphics, int mouseX, int mouseY, float partialTicks) {
        if (visibility >= 1F) {
            extractTransparentBackground(guiGraphics);
        }

        guiGraphics.blit(RenderPipelines.GUI_TEXTURED, CAMERA_TEXTURE, leftPos, topPos, 0F, 0F,
                GUI_WIDTH, GUI_HEIGHT, GUI_WIDTH, GUI_HEIGHT, 256, 256, ARGB.colorFromFloat(visibility, 1F, 1F, 1F));

        super.extractRenderState(guiGraphics, mouseX, mouseY, partialTicks);

        guiGraphics.pose().pushMatrix();
        guiGraphics.pose().translate(leftPos, topPos);

        Component title = Component.translatable("gui.frame.resize");
        guiGraphics.text(font, title.getVisualOrderText(), GUI_WIDTH / 2 - font.width(title) / 2,
                GUI_HEIGHT / 2 - font.lineHeight - 1, ARGB.opaque(TextColor.DARK_GRAY.getValue()), false);

        Component description = Component.translatable("gui.frame.resize_description");
        guiGraphics.text(font, description.getVisualOrderText(), GUI_WIDTH / 2 - font.width(description) / 2,
                GUI_HEIGHT / 2 + 1, ARGB.opaque(TextColor.GRAY.getValue()), false);

        // Arrow icons: shift flips each one, since shift-clicking shrinks the frame instead of growing it.
        int grow = minecraft.hasShiftDown() ? 16 : 0;
        int shrink = 16 - grow;
        int sideY = GUI_HEIGHT / 2 - BUTTON_HEIGHT / 2 + 3;
        arrowIcon(guiGraphics, GUI_WIDTH / 2 - 8, PADDING + 2, grow, 109);
        arrowIcon(guiGraphics, GUI_WIDTH / 2 - 8, GUI_HEIGHT - PADDING - BUTTON_HEIGHT + 2, shrink, 109);
        arrowIcon(guiGraphics, PADDING + BUTTON_WIDTH / 2 - 8, sideY, shrink, 125);
        arrowIcon(guiGraphics, GUI_WIDTH - PADDING - BUTTON_WIDTH / 2 - 8, sideY, grow, 125);

        if (visibilityButton != null && visibilityButton.isHovered()) {
            guiGraphics.setTooltipForNextFrame(font,
                    List.of(Component.translatable("tooltip.visibility").getVisualOrderText()), mouseX, mouseY);
        }

        guiGraphics.pose().popMatrix();
    }

    private static void arrowIcon(GuiGraphicsExtractor guiGraphics, int x, int y, int u, int v) {
        guiGraphics.blit(RenderPipelines.GUI_TEXTURED, CAMERA_TEXTURE, x, y, u, v, 16, 16, 256, 256);
    }

    @Override
    public void extractBackground(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTicks) {
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }

    @Override
    public void tick() {
        if (System.currentTimeMillis() - lastCheck > 500L) {
            if (!isImagePresent()) {
                onClose();
            }
            lastCheck = System.currentTimeMillis();
        }
    }

    private boolean isImagePresent() {
        if (minecraft.player == null || minecraft.level == null) {
            return false;
        }
        AABB aabb = minecraft.player.getBoundingBox().inflate(32D);
        return minecraft.level.getEntitiesOfClass(ImageEntity.class, aabb).stream()
                .anyMatch(image -> image.getUUID().equals(uuid) && image.distanceTo(minecraft.player) <= 32F);
    }
}
