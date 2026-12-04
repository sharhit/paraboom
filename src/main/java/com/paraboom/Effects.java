package com.paraboom;

import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.phys.Vec3;

import java.text.NumberFormat;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.Locale;

/** Tum gorsel ve sesli efektler. Hepsi istemci tarafinda; sunucuya hicbir sey gonderilmez. */
public final class Effects {

    private static final List<Animation> ACTIVE = new ArrayList<>();
    private static int shakeTicks = 0;
    private static float shakeStrength = 0f;

    private Effects() {}

    // ------------------------------------------------------------------ giris noktasi

    public static void trigger(long amount, String sender, ParaBoomConfig cfg) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || mc.level == null) return;

        String miktar = NumberFormat.getIntegerInstance(Locale.forLanguageTag("tr-TR")).format(amount);
        String kimden = (sender == null || sender.isBlank()) ? "" : (" — " + sender);

        // Sag ustteki odeme karti (her odeme)
        if (cfg.bildirimKarti && amount > 0) PaymentToasts.add(sender, amount);

        if (amount >= cfg.atomBombasiEsigi) {
            title("§c§l☢ ATOM BOMBASI ☢", "§e" + miktar + kimden);
            ACTIVE.add(new Nuke(pointAhead(mc.player, 45), cfg));
        } else if (amount >= cfg.devPatlamaEsigi) {
            title("§6§l✸ BOOM! ✸", "§e" + miktar + kimden);
            ACTIVE.add(new BigBoom(pointAhead(mc.player, 10), cfg));
        } else if (amount >= cfg.kucukPatlamaEsigi) {
            ACTIVE.add(new SmallBoom(pointAhead(mc.player, 6), cfg));
        } else if (amount >= cfg.miniEfektEsigi) {
            ACTIVE.add(new MiniPop(pointAhead(mc.player, 3), cfg));
        }
    }

    /** Ekrandaki tum efektleri hemen durdurur. */
    public static void clear() {
        ACTIVE.clear();
        shakeTicks = 0;
        PaymentToasts.clear();
    }

    // ------------------------------------------------------------------ her tick

    public static void tick(Minecraft mc) {
        if (mc.player == null || mc.level == null) {
            ACTIVE.clear();
            shakeTicks = 0;
            return;
        }
        if (mc.isPaused()) return;

        Iterator<Animation> it = ACTIVE.iterator();
        while (it.hasNext()) {
            Animation a = it.next();
            try {
                if (!a.tick(mc.level, mc.player)) it.remove();
            } catch (Exception e) {
                ParaBoomClient.LOG.error("[ParaBoom] Efekt hatasi", e);
                it.remove();
            }
        }

        if (shakeTicks > 0) {
            shakeTicks--;
            float s = shakeStrength * (shakeTicks / 20f + 0.15f);
            s = Math.min(s, shakeStrength);
            RandomSource r = mc.level.random;
            LocalPlayer p = mc.player;
            p.setYRot(p.getYRot() + (r.nextFloat() - 0.5f) * s);
            p.setXRot(Mth.clamp(p.getXRot() + (r.nextFloat() - 0.5f) * s, -90f, 90f));
        }
    }

    // ------------------------------------------------------------------ yardimcilar

    private static void title(String title, String subtitle) {
        Minecraft mc = Minecraft.getInstance();
        mc.gui.setTimes(5, 50, 20);
        mc.gui.setSubtitle(Component.literal(subtitle));
        mc.gui.setTitle(Component.literal(title));
    }

    private static Vec3 pointAhead(LocalPlayer p, double distance) {
        Vec3 look = p.getLookAngle();
        Vec3 flat = new Vec3(look.x, 0, look.z);
        if (flat.lengthSqr() < 1.0E-4) flat = new Vec3(0, 0, 1);
        flat = flat.normalize();
        return new Vec3(p.getX() + flat.x * distance, p.getY(), p.getZ() + flat.z * distance);
    }

    private static void shake(int ticks, float strength, ParaBoomConfig cfg) {
        if (!cfg.ekranSarsintisi) return;
        shakeStrength = shakeTicks > 0 ? Math.max(shakeStrength, strength) : strength;
        shakeTicks = Math.max(shakeTicks, ticks);
    }

    private static void sound(ClientLevel level, LocalPlayer p, SoundEvent ev, float volume, float pitch, ParaBoomConfig cfg) {
        level.playLocalSound(p.getX(), p.getY(), p.getZ(), ev, SoundSource.MASTER, volume * cfg.sesSeviyesi, pitch, false);
    }

    private static void particle(ClientLevel level, ParticleOptions type, double x, double y, double z, double vx, double vy, double vz) {
        // "AlwaysVisible": uzaktaki parcaciklar da cizilsin (atom bombasi icin onemli)
        ParticleFilter.bypass = true;
        try {
            level.addAlwaysVisibleParticle(type, x, y, z, vx, vy, vz);
        } finally {
            ParticleFilter.bypass = false;
        }
    }

    private interface Animation {
        /** false donerse animasyon biter. */
        boolean tick(ClientLevel level, LocalPlayer player);
    }

    // ------------------------------------------------------------------ 0) mini efekt (her odeme)

    private static final class MiniPop implements Animation {
        private final Vec3 c;
        private final ParaBoomConfig cfg;
        private int t = 0;

        MiniPop(Vec3 c, ParaBoomConfig cfg) { this.c = c; this.cfg = cfg; }

        @Override
        public boolean tick(ClientLevel level, LocalPlayer p) {
            RandomSource r = level.random;
            if (t == 0) {
                particle(level, ParticleTypes.EXPLOSION, c.x, c.y + 1.5, c.z, 0, 0, 0);
                sound(level, p, SoundEvents.EXPERIENCE_ORB_PICKUP, 0.8f, 0.9f + r.nextFloat() * 0.3f, cfg);
                sound(level, p, SoundEvents.FIREWORK_ROCKET_BLAST, 0.6f, 1.2f, cfg);
            }
            if (t < 5) {
                for (int i = 0; i < 10; i++) {
                    particle(level, ParticleTypes.TOTEM_OF_UNDYING, c.x, c.y + 1.5, c.z,
                            (r.nextDouble() - 0.5) * 0.5, r.nextDouble() * 0.5, (r.nextDouble() - 0.5) * 0.5);
                    particle(level, ParticleTypes.HAPPY_VILLAGER, c.x + (r.nextDouble() - 0.5) * 1.5, c.y + 1 + r.nextDouble() * 1.5,
                            c.z + (r.nextDouble() - 0.5) * 1.5, 0, 0.05, 0);
                }
            }
            return ++t < 6;
        }
    }

    // ------------------------------------------------------------------ 1) kucuk patlama

    private static final class SmallBoom implements Animation {
        private final Vec3 c;
        private final ParaBoomConfig cfg;
        private int t = 0;

        SmallBoom(Vec3 c, ParaBoomConfig cfg) { this.c = c; this.cfg = cfg; }

        @Override
        public boolean tick(ClientLevel level, LocalPlayer p) {
            RandomSource r = level.random;
            if (t == 0) {
                particle(level, ParticleTypes.EXPLOSION_EMITTER, c.x, c.y + 1, c.z, 0, 0, 0);
                sound(level, p, SoundEvents.GENERIC_EXPLODE.value(), 1.0f, 1.0f, cfg);
                sound(level, p, SoundEvents.PLAYER_LEVELUP, 0.8f, 1.2f, cfg);
            }
            if (t < 10) {
                for (int i = 0; i < 12; i++) {
                    particle(level, ParticleTypes.TOTEM_OF_UNDYING, c.x, c.y + 1, c.z,
                            (r.nextDouble() - 0.5) * 0.8, r.nextDouble() * 0.8, (r.nextDouble() - 0.5) * 0.8);
                }
            }
            return ++t < 12;
        }
    }

    // ------------------------------------------------------------------ 2) dev patlama

    private static final class BigBoom implements Animation {
        private final Vec3 c;
        private final ParaBoomConfig cfg;
        private int t = 0;

        BigBoom(Vec3 c, ParaBoomConfig cfg) { this.c = c; this.cfg = cfg; }

        @Override
        public boolean tick(ClientLevel level, LocalPlayer p) {
            RandomSource r = level.random;

            // 4 dalga halinde zincirleme patlama
            if (t % 6 == 0 && t <= 18) {
                int wave = t / 6;
                double radius = 2 + wave * 3;
                for (int i = 0; i < 3 + wave; i++) {
                    double a = r.nextDouble() * Math.PI * 2;
                    particle(level, ParticleTypes.EXPLOSION_EMITTER,
                            c.x + Math.cos(a) * radius, c.y + 1 + r.nextDouble() * 3, c.z + Math.sin(a) * radius, 0, 0, 0);
                }
                sound(level, p, SoundEvents.GENERIC_EXPLODE.value(), 1.6f, 0.7f + wave * 0.1f, cfg);
                shake(10, 4f, cfg);
            }

            // Ates ve duman sutunu
            if (t < 30) {
                for (int i = 0; i < 25; i++) {
                    particle(level, ParticleTypes.FLAME, c.x, c.y + 1, c.z,
                            (r.nextDouble() - 0.5) * 1.2, r.nextDouble() * 1.0, (r.nextDouble() - 0.5) * 1.2);
                    particle(level, ParticleTypes.LARGE_SMOKE, c.x + (r.nextDouble() - 0.5) * 4, c.y + 1, c.z + (r.nextDouble() - 0.5) * 4,
                            0, 0.3 + r.nextDouble() * 0.3, 0);
                }
                for (int i = 0; i < 8; i++) {
                    particle(level, ParticleTypes.LAVA, c.x, c.y + 1, c.z, 0, 0, 0);
                }
            }

            // Para yagmuru hissi
            if (t >= 10 && t < 40) {
                for (int i = 0; i < 10; i++) {
                    particle(level, ParticleTypes.TOTEM_OF_UNDYING,
                            p.getX() + (r.nextDouble() - 0.5) * 8, p.getY() + 4 + r.nextDouble() * 2, p.getZ() + (r.nextDouble() - 0.5) * 8,
                            0, -0.2, 0);
                }
            }
            if (t == 12) sound(level, p, SoundEvents.TOTEM_USE, 0.9f, 1.0f, cfg);

            return ++t < 45;
        }
    }

    // ------------------------------------------------------------------ 3) atom bombasi

    private static final class Nuke implements Animation {
        private final Vec3 c;
        private final ParaBoomConfig cfg;
        private int t = 0;

        private static final double STEM_HEIGHT = 38;   // mantar sapinin boyu
        private static final double CAP_RADIUS = 16;    // mantar sapkasi yaricapi
        private static final int DURATION = 220;        // ~11 saniye

        Nuke(Vec3 c, ParaBoomConfig cfg) { this.c = c; this.cfg = cfg; }

        @Override
        public boolean tick(ClientLevel level, LocalPlayer p) {
            RandomSource r = level.random;

            // --- 0: parlama (flash)
            if (t == 0) {
                for (int i = 0; i < 14; i++) {
                    particle(level, ParticleTypes.EXPLOSION_EMITTER,
                            c.x + (r.nextDouble() - 0.5) * 8, c.y + 1 + r.nextDouble() * 6, c.z + (r.nextDouble() - 0.5) * 8, 0, 0, 0);
                }
                for (int i = 0; i < 300; i++) {
                    double a = r.nextDouble() * Math.PI * 2, b = r.nextDouble() * Math.PI - Math.PI / 2;
                    double sp = 1.5 + r.nextDouble() * 2;
                    particle(level, ParticleTypes.END_ROD, c.x, c.y + 3, c.z,
                            Math.cos(a) * Math.cos(b) * sp, Math.sin(b) * sp, Math.sin(a) * Math.cos(b) * sp);
                }
                sound(level, p, SoundEvents.LIGHTNING_BOLT_THUNDER, 2.0f, 0.5f, cfg);
                sound(level, p, SoundEvents.WARDEN_SONIC_BOOM, 2.0f, 0.5f, cfg);
                shake(25, 6f, cfg);
            }

            // --- 0-30: yerde genisleyen sok dalgasi halkasi
            if (t < 30) {
                double radius = 2 + t * 1.6;
                int n = 70;
                for (int i = 0; i < n; i++) {
                    double a = (Math.PI * 2 * i) / n + r.nextDouble() * 0.05;
                    double x = c.x + Math.cos(a) * radius, z = c.z + Math.sin(a) * radius;
                    particle(level, ParticleTypes.CLOUD, x, c.y + 0.3, z, Math.cos(a) * 0.4, 0.05, Math.sin(a) * 0.4);
                    if (i % 7 == 0) particle(level, ParticleTypes.EXPLOSION, x, c.y + 0.8, z, 0, 0, 0);
                }
            }

            // --- 12: ses dalgasi oyuncuya ulasir (isik sesten hizli!)
            if (t == 12) {
                sound(level, p, SoundEvents.GENERIC_EXPLODE.value(), 2.0f, 0.4f, cfg);
                sound(level, p, SoundEvents.GENERIC_EXPLODE.value(), 2.0f, 0.55f, cfg);
                sound(level, p, SoundEvents.ENDER_DRAGON_GROWL, 1.2f, 0.5f, cfg);
                shake(80, 9f, cfg);
            }
            if (t == 30 || t == 50) sound(level, p, SoundEvents.LIGHTNING_BOLT_THUNDER, 1.6f, 0.4f, cfg);

            // --- 0-70: yukselen ates topu + sap
            double top = Math.min(STEM_HEIGHT, t * 0.6);
            if (t < 140) {
                // sap: dipten tepeye duman ve ates
                for (int i = 0; i < 30; i++) {
                    double h = r.nextDouble() * top;
                    double w = 2.2 + (h / STEM_HEIGHT) * 1.5;
                    double a = r.nextDouble() * Math.PI * 2;
                    double x = c.x + Math.cos(a) * w * r.nextDouble(), z = c.z + Math.sin(a) * w * r.nextDouble();
                    particle(level, t < 60 && r.nextFloat() < 0.5f ? ParticleTypes.FLAME : ParticleTypes.LARGE_SMOKE,
                            x, c.y + 1 + h, z, 0, 0.15, 0);
                }
                // yukselen ates topu
                if (t < 70) {
                    for (int i = 0; i < 40; i++) {
                        double a = r.nextDouble() * Math.PI * 2, b = r.nextDouble() * Math.PI - Math.PI / 2;
                        double rad = 4 + r.nextDouble() * 2;
                        particle(level, r.nextFloat() < 0.6f ? ParticleTypes.FLAME : ParticleTypes.LAVA,
                                c.x + Math.cos(a) * Math.cos(b) * rad, c.y + 1 + top + Math.sin(b) * rad, c.z + Math.sin(a) * Math.cos(b) * rad,
                                0, 0.05, 0);
                    }
                }
            }

            // --- 40-200: mantar sapkasi (yuvarlanan duman halkasi)
            if (t >= 40 && t < 200) {
                double grow = Math.min(1.0, (t - 40) / 50.0);
                double capR = 5 + CAP_RADIUS * grow;
                double capY = c.y + 1 + STEM_HEIGHT;
                int n = 90;
                for (int i = 0; i < n; i++) {
                    double a = r.nextDouble() * Math.PI * 2;
                    // torus (simit) seklinde: dis halka + ust kubbe
                    double tube = r.nextDouble() * Math.PI * 2;
                    double tubeR = 4 + 3 * grow;
                    double ring = capR * 0.65 + Math.cos(tube) * tubeR;
                    double x = c.x + Math.cos(a) * ring;
                    double z = c.z + Math.sin(a) * ring;
                    double y = capY + Math.sin(tube) * tubeR * 0.8 + 2;
                    ParticleOptions type = (t < 90 && r.nextFloat() < 0.25f) ? ParticleTypes.FLAME
                            : (r.nextFloat() < 0.5f ? ParticleTypes.CAMPFIRE_SIGNAL_SMOKE : ParticleTypes.LARGE_SMOKE);
                    particle(level, type, x, y, z, Math.cos(a) * 0.05, 0.02, Math.sin(a) * 0.05);
                }
                // kubbe ustu
                for (int i = 0; i < 25; i++) {
                    double a = r.nextDouble() * Math.PI * 2;
                    double d = r.nextDouble() * capR * 0.7;
                    particle(level, ParticleTypes.CAMPFIRE_SIGNAL_SMOKE,
                            c.x + Math.cos(a) * d, capY + 6 + r.nextDouble() * 3 * grow, c.z + Math.sin(a) * d, 0, 0.03, 0);
                }
            }

            // --- 20-120: yerde yayilan toz bulutu
            if (t >= 20 && t < 120) {
                for (int i = 0; i < 20; i++) {
                    double a = r.nextDouble() * Math.PI * 2;
                    double d = 4 + r.nextDouble() * 25;
                    particle(level, ParticleTypes.CAMPFIRE_COSY_SMOKE,
                            c.x + Math.cos(a) * d, c.y + 0.5, c.z + Math.sin(a) * d, Math.cos(a) * 0.1, 0.02, Math.sin(a) * 0.1);
                }
            }

            // --- 70-130: oyuncunun etrafina "radyoaktif" para yagmuru :)
            if (t >= 70 && t < 130) {
                for (int i = 0; i < 6; i++) {
                    particle(level, ParticleTypes.TOTEM_OF_UNDYING,
                            p.getX() + (r.nextDouble() - 0.5) * 10, p.getY() + 5, p.getZ() + (r.nextDouble() - 0.5) * 10, 0, -0.15, 0);
                }
            }
            if (t == 75) sound(level, p, SoundEvents.TOTEM_USE, 1.0f, 0.8f, cfg);

            return ++t < DURATION;
        }
    }
}
