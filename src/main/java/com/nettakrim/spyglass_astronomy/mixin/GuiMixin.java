package com.nettakrim.spyglass_astronomy.mixin;

import com.llamalad7.mixinextras.sugar.Local;
import com.nettakrim.spyglass_astronomy.SpyglassAstronomyClient;
import net.minecraft.client.gui.Gui;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.resources.ResourceLocation;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Gui.class)
public class GuiMixin {
    @Unique
    private static final ResourceLocation CONSTELLATION_SPYGLASS_SCOPE = ResourceLocation.fromNamespaceAndPath(SpyglassAstronomyClient.MODID, "textures/constellation_spyglass_scope.png");
    @Unique
    private static final ResourceLocation STAR_SPYGLASS_SCOPE = ResourceLocation.fromNamespaceAndPath(SpyglassAstronomyClient.MODID, "textures/star_spyglass_scope.png");

    @Inject(
            method = "renderSpyglassOverlay",
            at = @At(
                    value = "INVOKE",
                    target = "Lnet/minecraft/client/gui/GuiGraphics;blit(Lnet/minecraft/resources/ResourceLocation;IIIFFIIII)V",
                    shift = At.Shift.AFTER
            )
    )
    public void renderSpyglassMode(GuiGraphics guiGraphics, float scopeScale, CallbackInfo ci, @Local(ordinal = 0) int width, @Local(ordinal = 1) int height, @Local(ordinal = 2) int left, @Local(ordinal = 3) int top) {
        if (SpyglassAstronomyClient.editMode != 0) {
            guiGraphics.blit(SpyglassAstronomyClient.editMode == 1 ? CONSTELLATION_SPYGLASS_SCOPE : STAR_SPYGLASS_SCOPE, left, top, -90, 0.0F, 0.0F, width, height, width, height);
        }
    }
}
