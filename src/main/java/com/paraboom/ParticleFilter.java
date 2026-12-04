package com.paraboom;

import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;

/** Oyunun patlama parcaciklarini (end crystal, TNT, creeper) gizler. */
public final class ParticleFilter {

    /** true iken ParaBoom'un kendi efektleri filtreye takilmaz. */
    public static boolean bypass = false;

    private ParticleFilter() {}

    public static boolean shouldHide(ParticleOptions options) {
        if (bypass || ParaBoomClient.config() == null || !ParaBoomClient.config().patlamaParcaciklariGizli) return false;
        var type = options.getType();
        return type == ParticleTypes.EXPLOSION || type == ParticleTypes.EXPLOSION_EMITTER;
    }
}
