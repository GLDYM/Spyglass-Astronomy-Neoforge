package com.nettakrim.spyglass_astronomy.mixin;

import com.llamalad7.mixinextras.injector.v2.WrapWithCondition;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexBuffer;
import com.nettakrim.spyglass_astronomy.SpaceRenderingManager;
import com.nettakrim.spyglass_astronomy.SpyglassAstronomyClient;
import net.minecraft.client.Camera;
import net.minecraft.client.renderer.DimensionSpecialEffects;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.ShaderInstance;
import net.minecraft.world.level.material.FogType;

import org.joml.Matrix4f;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(LevelRenderer.class)
public class LevelRendererMixin {
    @Shadow
    private int ticks;

    @WrapWithCondition(
            method = "renderSky(Lorg/joml/Matrix4f;Lorg/joml/Matrix4f;FLnet/minecraft/client/Camera;ZLjava/lang/Runnable;)V",
            at = @At(
                    value = "INVOKE",
                    ordinal = 1,
                    target = "Lcom/mojang/blaze3d/vertex/VertexBuffer;drawWithShader(Lorg/joml/Matrix4f;Lorg/joml/Matrix4f;Lnet/minecraft/client/renderer/ShaderInstance;)V"
            )
    )
    private boolean stopStarRender(VertexBuffer buffer, Matrix4f modelViewMatrix, Matrix4f projectionMatrix, ShaderInstance shader) {
        return SpaceRenderingManager.oldStarsVisible;
    }

    @Inject(
            method = "renderSky(Lorg/joml/Matrix4f;Lorg/joml/Matrix4f;FLnet/minecraft/client/Camera;ZLjava/lang/Runnable;)V",
            at = @At(
                    value = "INVOKE",
                    ordinal = 1,
                    target = "Ljava/lang/Runnable;run()V"
            )
    )
    private void renderSpyglassAstronomySky(Matrix4f frustumMatrix, Matrix4f projectionMatrix, float partialTick, Camera camera, boolean isFoggy, Runnable skyFogSetup, CallbackInfo ci) {
        if (SpaceRenderingManager.isShadersActive() || SpyglassAstronomyClient.spaceRenderingManager == null) {
            return;
        }

        FogType fogType = camera.getFluidInCamera();
        if (fogType == FogType.POWDER_SNOW || fogType == FogType.LAVA) {
            return;
        }

        if (SpyglassAstronomyClient.world.effects().skyType() != DimensionSpecialEffects.SkyType.NORMAL) {
            return;
        }

        PoseStack poseStack = new PoseStack();

        poseStack.mulPose(frustumMatrix);
        SpyglassAstronomyClient.spaceRenderingManager.render(poseStack, projectionMatrix, partialTick);
    }

    @Inject(method = "tick", at = @At("HEAD"))
    private void updateSpyglassAstronomySky(CallbackInfo ci) {
        if (SpyglassAstronomyClient.spaceRenderingManager != null) {
            SpyglassAstronomyClient.spaceRenderingManager.updateSpace(ticks);
        }
    }
}
