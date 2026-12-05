package com.paraboom.mixin;

import com.paraboom.ParaBoomClient;
import net.minecraft.client.player.RemotePlayer;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Lock-in modu: diger oyuncularin kafasinin ustundeki isim "?" olur. */
@Mixin(value = Player.class, priority = 2000)
public abstract class PlayerNameMixin {

    @Inject(method = {"getDisplayName", "getName"}, at = @At("HEAD"), cancellable = true, require = 0)
    private void paraboom$lockin(CallbackInfoReturnable<Component> cir) {
        ParaBoomClient.hookB++;
        if (ParaBoomClient.lockin && (Object) this instanceof RemotePlayer) {
            cir.setReturnValue(Component.literal("?"));
        }
    }
}
