package com.paraboom.mixin;

import com.paraboom.ParaBoomClient;
import net.minecraft.client.player.RemotePlayer;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Isim kafa ustune hazirlanirken (extractRenderState) ve uretilirken (getNameTag) "?" yap. */
@Mixin(value = EntityRenderer.class, priority = 2000)
public abstract class EntityRendererMixin {

    private static final Component HIDDEN = Component.literal("?");

    @Inject(method = "getNameTag", at = @At("HEAD"), cancellable = true, require = 0)
    private void paraboom$nameTag(Entity entity, CallbackInfoReturnable<Component> cir) {
        ParaBoomClient.hookD++;
        if (ParaBoomClient.lockin && entity instanceof RemotePlayer) cir.setReturnValue(HIDDEN);
    }

    @Inject(method = "extractRenderState", at = @At("TAIL"), require = 0)
    private void paraboom$extract(Entity entity, EntityRenderState state, float partialTick, CallbackInfo ci) {
        ParaBoomClient.hookE++;
        if (ParaBoomClient.lockin && entity instanceof RemotePlayer && state.nameTag != null) state.nameTag = HIDDEN;
    }
}
