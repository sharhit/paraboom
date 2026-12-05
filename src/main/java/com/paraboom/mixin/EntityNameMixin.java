package com.paraboom.mixin;

import com.paraboom.ParaBoomClient;
import net.minecraft.client.player.RemotePlayer;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Yedek: isim Entity uzerinden alinirsa da "?" olsun. */
@Mixin(value = Entity.class, priority = 2000)
public abstract class EntityNameMixin {

    @Inject(method = {"getDisplayName", "getName"}, at = @At("HEAD"), cancellable = true, require = 0)
    private void paraboom$lockin(CallbackInfoReturnable<Component> cir) {
        ParaBoomClient.hookC++;
        if (ParaBoomClient.lockin && (Object) this instanceof RemotePlayer) {
            cir.setReturnValue(Component.literal("?"));
        }
    }
}
