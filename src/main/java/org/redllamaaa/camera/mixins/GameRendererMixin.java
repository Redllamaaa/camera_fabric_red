package org.redllamaaa.camera.mixins;

import net.minecraft.client.DeltaTracker;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.resources.Identifier;
import org.redllamaaa.camera.ClientEvents;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.List;

/** update() rebuilds the post effect list every frame; append the camera's shader to it. */
@Mixin(GameRenderer.class)
public abstract class GameRendererMixin {

    @Shadow @Final private List<Identifier> requestedPostEffects;

    @Inject(method = "update", at = @At("TAIL"))
    private void camera_fabric$addCameraShader(DeltaTracker deltaTracker, CallbackInfo ci) {
        Identifier shader = ClientEvents.getActiveShader();
        if (shader != null) {
            requestedPostEffects.add(shader);
        }
    }
}
