package com.paraboom.mixin;

import com.mojang.blaze3d.vertex.PoseStack;
import com.paraboom.ParaBoomClient;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.ScreenEffectRenderer;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Low fire: yanarken ekrandaki atesi asagi indirir. */
@Mixin(ScreenEffectRenderer.class)
public abstract class ScreenEffectRendererMixin {

    @Inject(method = "renderFire", at = @At("HEAD"), require = 0)
    private static void paraboom$lowFireStart(PoseStack pose, MultiBufferSource buffers, TextureAtlasSprite sprite, CallbackInfo ci) {
        pose.pushPose();
        if (ParaBoomClient.config() != null && ParaBoomClient.config().dusukAtes) {
            pose.translate(0.0F, -0.35F, 0.0F);
        }
    }

    @Inject(method = "renderFire", at = @At("RETURN"), require = 0)
    private static void paraboom$lowFireEnd(PoseStack pose, MultiBufferSource buffers, TextureAtlasSprite sprite, CallbackInfo ci) {
        pose.popPose();
    }
}
