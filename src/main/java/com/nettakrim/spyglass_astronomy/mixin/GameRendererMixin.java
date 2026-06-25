package com.nettakrim.spyglass_astronomy.mixin;

import com.nettakrim.spyglass_astronomy.SpyglassAstronomyClient;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.GameRenderer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(GameRenderer.class)
public abstract class GameRendererMixin {
    @Shadow private float fov;
    @Shadow private float oldFov;

    @Inject(method = "tickFov", at = @At("HEAD"), cancellable = true)
    private void tickFov(CallbackInfo ci) {
        if (SpyglassAstronomyClient.zoom == 0) return;

        if (!(SpyglassAstronomyClient.client.player.isScoping() && SpyglassAstronomyClient.client.options.getCameraType().isFirstPerson())) {
            SpyglassAstronomyClient.zoom = 0;
        }

        float targetFov = 1.0f;
        if (SpyglassAstronomyClient.client.getCameraEntity() instanceof AbstractClientPlayer player) {
            targetFov = player.getFieldOfViewModifier();
        }
        targetFov *= (float) Math.pow(1.25d, SpyglassAstronomyClient.zoom);

        this.oldFov = this.fov;
        this.fov += (targetFov - this.fov) * 0.5f;
        if (this.fov > 1.5f) {
            this.fov = 1.5f;
        }
        if (this.fov < 0.1f) {
            this.fov = 0.1f;
        }

        ci.cancel();
    }
}
