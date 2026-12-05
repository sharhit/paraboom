package com.paraboom.mixin;

import com.mojang.blaze3d.vertex.PoseStack;
import com.paraboom.ParaBoomClient;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.player.AvatarRenderer;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import net.minecraft.client.renderer.state.CameraRenderState;
import net.minecraft.network.chat.Component;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * 1.21.11: oyuncu isimleri AvatarRenderer.submitNameTag icinde cizilir.
 * Lock-in acikken cizilmeden hemen once isim "?" yapilir.
 * (Kendi ismin zaten kafanin ustunde cizilmez.)
 */
@Mixin(value = AvatarRenderer.class, priority = 2000)
public abstract class AvatarRendererMixin {

    private static final Component HIDDEN = Component.literal("?");

    @Inject(method = "submitNameTag", at = @At("HEAD"))
    private void paraboom$lockin(AvatarRenderState state, PoseStack pose, SubmitNodeCollector collector,
                                 CameraRenderState camera, CallbackInfo ci) {
        ParaBoomClient.hookA++;
        if (ParaBoomClient.lockin && state.nameTag != null) {
            state.nameTag = HIDDEN;
        }
    }
}
