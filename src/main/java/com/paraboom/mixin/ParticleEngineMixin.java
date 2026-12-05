package com.paraboom.mixin;

import com.paraboom.ParticleFilter;
import net.minecraft.client.particle.Particle;
import net.minecraft.client.particle.ParticleEngine;
import net.minecraft.core.particles.ParticleOptions;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(ParticleEngine.class)
public abstract class ParticleEngineMixin {

    @Inject(method = {"createParticle", "makeParticle"}, at = @At("HEAD"), cancellable = true, require = 0)
    private void paraboom$hideExplosions(ParticleOptions options, double x, double y, double z,
                                         double xd, double yd, double zd,
                                         CallbackInfoReturnable<Particle> cir) {
        if (ParticleFilter.shouldHide(options)) cir.setReturnValue(null);
    }
}
