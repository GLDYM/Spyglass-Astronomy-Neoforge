package com.nettakrim.spyglass_astronomy.mixin;

import com.llamalad7.mixinextras.sugar.Local;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.PoseStack;
import com.nettakrim.spyglass_astronomy.SpaceRenderingManager;
import com.nettakrim.spyglass_astronomy.SpyglassAstronomyClient;
import net.minecraft.client.Camera;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.GameRenderer;
import org.joml.Matrix4f;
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

    @Inject(
            method = "renderLevel(Lnet/minecraft/client/DeltaTracker;)V",
            at = @At(
                    value = "INVOKE",
                    target = "Lnet/minecraft/client/renderer/LevelRenderer;renderLevel(Lnet/minecraft/client/DeltaTracker;ZLnet/minecraft/client/Camera;Lnet/minecraft/client/renderer/GameRenderer;Lnet/minecraft/client/renderer/LightTexture;Lorg/joml/Matrix4f;Lorg/joml/Matrix4f;)V",
                    shift = At.Shift.AFTER
            )
    )
    private void renderSpyglassAstronomyShaderSky(
            DeltaTracker deltaTracker,
            CallbackInfo ci,
            @Local Camera camera,
            @Local(ordinal = 0) Matrix4f projectionMatrix,
            @Local(ordinal = 1) Matrix4f frustumMatrix
    ) {
        if (!SpaceRenderingManager.isShadersActive()) {
            return;
        }

        if (SpaceRenderingManager.isRenderingShadowPass()) {
            return;
        }

        if (SpyglassAstronomyClient.spaceRenderingManager == null) {
            return;
        }

        PoseStack poseStack = new PoseStack();
        poseStack.mulPose(frustumMatrix);
        poseStack.pushPose();
        SpyglassAstronomyClient.spaceRenderingManager.render(
                poseStack,
                projectionMatrix,
                deltaTracker.getGameTimeDeltaPartialTick(true),
                camera,
                false,
                () -> {}
        );
        RenderSystem.setShaderColor(1.0f, 1.0f, 1.0f, 1.0f);
    }
}
