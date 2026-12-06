package com.paraboom;

import com.mojang.blaze3d.platform.InputConstants;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.arguments.LongArgumentType;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.command.v2.ClientCommandManager;
import net.fabricmc.fabric.api.client.command.v2.ClientCommandRegistrationCallback;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.message.v1.ClientReceiveMessageEvents;
import net.fabricmc.fabric.api.client.rendering.v1.HudRenderCallback;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import org.lwjgl.glfw.GLFW;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class ParaBoomClient implements ClientModInitializer {

    public static final Logger LOG = LoggerFactory.getLogger("paraboom");

    private static ParaBoomConfig config;
    private static MoneyParser parser;
    private static KeyMapping toggleKey;
    private static KeyMapping particleKey;

    public static ParaBoomConfig config() { return config; }

    /** /paraboom lockin: diger oyuncularin isimleri "?" olur */
    public static boolean lockin = false;
    /** Teshis: hangi isim kancalari gercekten calisiyor */
    public static int hookA, hookB, hookC, hookD, hookE;

    @Override
    public void onInitializeClient() {
        reload();

        // Sunucu/sistem mesajlari (/pay, ekonomi eklentileri genelde bunu kullanir)
        ClientReceiveMessageEvents.GAME.register((message, overlay) -> handle(message, true));

        // Oyuncu sohbeti (sadeceSistemMesajlari=false ise)
        ClientReceiveMessageEvents.CHAT.register((message, signedMessage, sender, params, receptionTimestamp) -> handle(message, false));

        // Ü tusu (Turkce klavye, US klavyede [ ): oyunun patlama parcaciklarini gizle/goster
        particleKey = KeyBindingHelper.registerKeyBinding(new KeyMapping(
                "key.paraboom.particles", InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_LEFT_BRACKET, KeyMapping.Category.MISC));
        // ParaBoom'u tamamen ac/kapat (varsayilan tus yok, Kontroller'den atanabilir)
        toggleKey = KeyBindingHelper.registerKeyBinding(new KeyMapping(
                "key.paraboom.toggle", InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_UNKNOWN, KeyMapping.Category.MISC));

        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            while (particleKey.consumeClick()) toggleParticles(client);
            while (toggleKey.consumeClick()) toggle(client);
            Effects.tick(client);
            Profit.tick();
        });

        // Sag ustteki odeme kartlari
        HudRenderCallback.EVENT.register((graphics, tickCounter) -> {
            if (!config.modAktif) return;
            Profit.render(graphics, config);
            PaymentToasts.render(graphics);
        });

        ClientCommandRegistrationCallback.EVENT.register((dispatcher, registryAccess) -> dispatcher.register(
                ClientCommandManager.literal("paraboom")
                        .then(ClientCommandManager.literal("test")
                                .then(ClientCommandManager.argument("miktar", LongArgumentType.longArg(1))
                                        .executes(ctx -> {
                                            long amount = LongArgumentType.getLong(ctx, "miktar");
                                            var me = net.minecraft.client.Minecraft.getInstance().player;
                                            Effects.trigger(amount, me != null ? me.getName().getString() : "Test", config);
                                            return 1;
                                        })))
                        .then(ClientCommandManager.literal("kazanc")
                                .executes(ctx -> {
                                    ctx.getSource().sendFeedback(Component.literal(
                                            "§6[ParaBoom] Bugun: §a+$" + Profit.compact2(Profit.income())
                                                    + " §7gelir, §c-$" + Profit.compact2(Profit.expense())
                                                    + " §7gider, §fnet: " + (Profit.total() < 0 ? "§c-$" : "§a+$") + Profit.compact2(Math.abs(Profit.total()))));
                                    return 1;
                                })
                                .then(ClientCommandManager.literal("sifirla")
                                        .executes(ctx -> {
                                            Profit.reset();
                                            ctx.getSource().sendFeedback(Component.literal("§a[ParaBoom] Gunluk kazanc sifirlandi."));
                                            return 1;
                                        })))
                        .then(ClientCommandManager.literal("ates")
                                .executes(ctx -> {
                                    config.dusukAtes = !config.dusukAtes;
                                    config.save();
                                    ctx.getSource().sendFeedback(Component.literal(config.dusukAtes
                                            ? "§a[ParaBoom] Low fire AÇIK" : "§e[ParaBoom] Low fire KAPALI (normal ateş)"));
                                    return 1;
                                }))
                        .then(ClientCommandManager.literal("lockin")
                                .executes(ctx -> {
                                    lockin = !lockin;
                                    ctx.getSource().sendFeedback(Component.literal(lockin
                                            ? "§c§l[LOCK-IN] §fRakip isimleri gizlendi §7(?)"
                                            : "§a§l[LOCK-IN] §fİsimler tekrar görünüyor"));
                                    ctx.getSource().sendFeedback(Component.literal("§8kontrol: A=" + hookA + " B=" + hookB
                                            + " C=" + hookC + " D=" + hookD + " E=" + hookE));
                                    return 1;
                                }))
                        .then(ClientCommandManager.literal("skor")
                                .executes(ctx -> {
                                    var src = ctx.getSource();
                                    src.sendFeedback(Component.literal("§6[ParaBoom] Skor tablosu satirlari:"));
                                    for (String line : Scoreboard.lines()) src.sendFeedback(Component.literal("§7- §f" + line));
                                    src.sendFeedback(Component.literal(Profit.usingBalance()
                                            ? "§a[ParaBoom] Para bulundu: $" + Profit.compact2(Profit.currentBalance())
                                                    + " §7(gun basi: $" + Profit.compact2(Profit.startBalance()) + ")"
                                            : "§c[ParaBoom] Skor tablosunda para satiri bulunamadi."));
                                    return 1;
                                }))
                        .then(ClientCommandManager.literal("panel")
                                .executes(ctx -> {
                                    config.kazancPaneli = !config.kazancPaneli;
                                    config.save();
                                    ctx.getSource().sendFeedback(Component.literal(config.kazancPaneli
                                            ? "§a[ParaBoom] Kazanc paneli acildi." : "§e[ParaBoom] Kazanc paneli gizlendi."));
                                    return 1;
                                })
                                .then(ClientCommandManager.literal("sol").executes(ctx -> hiza(ctx.getSource(), "sol")))
                                .then(ClientCommandManager.literal("orta").executes(ctx -> hiza(ctx.getSource(), "orta")))
                                .then(ClientCommandManager.literal("sag").executes(ctx -> hiza(ctx.getSource(), "sag")))
                                .then(ClientCommandManager.literal("yukari").executes(ctx -> kaydir(ctx.getSource(), 0, -10)))
                                .then(ClientCommandManager.literal("asagi").executes(ctx -> kaydir(ctx.getSource(), 0, 10)))
                                .then(ClientCommandManager.literal("solakaydir").executes(ctx -> kaydir(ctx.getSource(), -10, 0)))
                                .then(ClientCommandManager.literal("sagakaydir").executes(ctx -> kaydir(ctx.getSource(), 10, 0)))
                                .then(ClientCommandManager.literal("sifirla").executes(ctx -> {
                                    config.kazancPaneliHiza = "orta";
                                    config.kazancPaneliX = 0;
                                    config.kazancPaneliY = 22;
                                    config.save();
                                    ctx.getSource().sendFeedback(Component.literal("§a[ParaBoom] Panel ilk yerine dondu."));
                                    return 1;
                                }))
                                .then(ClientCommandManager.literal("konum")
                                        .then(ClientCommandManager.argument("x", IntegerArgumentType.integer(-2000, 2000))
                                                .then(ClientCommandManager.argument("y", IntegerArgumentType.integer(0, 2000))
                                                        .executes(ctx -> {
                                                            config.kazancPaneliX = IntegerArgumentType.getInteger(ctx, "x");
                                                            config.kazancPaneliY = IntegerArgumentType.getInteger(ctx, "y");
                                                            config.save();
                                                            ctx.getSource().sendFeedback(Component.literal("§a[ParaBoom] Panel tasindi."));
                                                            return 1;
                                                        })))))
                        .then(ClientCommandManager.literal("reload")
                                .executes(ctx -> {
                                    reload();
                                    ctx.getSource().sendFeedback(Component.literal("§a[ParaBoom] Ayarlar yeniden yuklendi."));
                                    return 1;
                                }))
        ));

        LOG.info("[ParaBoom] Hazir. Test icin: /paraboom test 100000000");
    }

    private static void toggleParticles(Minecraft client) {
        config.patlamaParcaciklariGizli = !config.patlamaParcaciklariGizli;
        config.save();
        client.gui.setOverlayMessage(Component.literal(config.patlamaParcaciklariGizli
                ? "§c§lPatlama parçacıkları: GİZLİ" : "§a§lPatlama parçacıkları: AÇIK"), false);
    }

    private static void toggle(Minecraft client) {
        config.modAktif = !config.modAktif;
        config.save();
        if (!config.modAktif) Effects.clear();
        client.gui.setOverlayMessage(Component.literal(config.modAktif
                ? "§a§lParaBoom: AÇIK" : "§c§lParaBoom: KAPALI §7(vanilla)"), false);
    }

    private static int hiza(net.fabricmc.fabric.api.client.command.v2.FabricClientCommandSource src, String h) {
        config.kazancPaneliHiza = h;
        config.kazancPaneliX = 0;
        config.save();
        src.sendFeedback(Component.literal("§a[ParaBoom] Panel hizasi: " + h));
        return 1;
    }

    private static int kaydir(net.fabricmc.fabric.api.client.command.v2.FabricClientCommandSource src, int dx, int dy) {
        config.kazancPaneliX += dx;
        config.kazancPaneliY = Math.max(0, config.kazancPaneliY + dy);
        config.save();
        src.sendFeedback(Component.literal("§a[ParaBoom] Panel kaydirildi."));
        return 1;
    }

    private static void reload() {
        config = ParaBoomConfig.load();
        parser = new MoneyParser(config.kaliplar);
        Profit.init(config);
    }

    private static void handle(Component message, boolean isSystem) {
        if (!isSystem && config.sadeceSistemMesajlari) return;
        try {
            String text = message.getString();
            MoneyParser.Payment pay = parser.parse(text);
            if (pay != null) {
                LOG.info("[ParaBoom] Para algilandi: {} (gonderen: {})", pay.amount(), pay.sender());
                Profit.addIncome(pay.amount());
                if (config.modAktif) Effects.trigger(pay.amount(), pay.sender(), config);
            } else {
                Profit.handleMessage(text);
            }
        } catch (Exception e) {
            LOG.error("[ParaBoom] Mesaj islenemedi", e);
        }
    }
}
