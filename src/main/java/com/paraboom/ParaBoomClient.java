package com.paraboom;

import com.mojang.brigadier.arguments.LongArgumentType;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.command.v2.ClientCommandManager;
import net.fabricmc.fabric.api.client.command.v2.ClientCommandRegistrationCallback;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.message.v1.ClientReceiveMessageEvents;
import net.minecraft.network.chat.Component;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class ParaBoomClient implements ClientModInitializer {

    public static final Logger LOG = LoggerFactory.getLogger("paraboom");

    private static ParaBoomConfig config;
    private static MoneyParser parser;

    @Override
    public void onInitializeClient() {
        reload();

        // Sunucu/sistem mesajlari (/pay, ekonomi eklentileri genelde bunu kullanir)
        ClientReceiveMessageEvents.GAME.register((message, overlay) -> handle(message, true));

        // Oyuncu sohbeti (sadeceSistemMesajlari=false ise)
        ClientReceiveMessageEvents.CHAT.register((message, signedMessage, sender, params, receptionTimestamp) -> handle(message, false));

        ClientTickEvents.END_CLIENT_TICK.register(Effects::tick);

        ClientCommandRegistrationCallback.EVENT.register((dispatcher, registryAccess) -> dispatcher.register(
                ClientCommandManager.literal("paraboom")
                        .then(ClientCommandManager.literal("test")
                                .then(ClientCommandManager.argument("miktar", LongArgumentType.longArg(1))
                                        .executes(ctx -> {
                                            long amount = LongArgumentType.getLong(ctx, "miktar");
                                            Effects.trigger(amount, "Test", config);
                                            return 1;
                                        })))
                        .then(ClientCommandManager.literal("reload")
                                .executes(ctx -> {
                                    reload();
                                    ctx.getSource().sendFeedback(Component.literal("§a[ParaBoom] Ayarlar yeniden yuklendi."));
                                    return 1;
                                }))
        ));

        LOG.info("[ParaBoom] Hazir. Test icin: /paraboom test 100000000");
    }

    private static void reload() {
        config = ParaBoomConfig.load();
        parser = new MoneyParser(config.kaliplar);
    }

    private static void handle(Component message, boolean isSystem) {
        if (!isSystem && config.sadeceSistemMesajlari) return;
        try {
            MoneyParser.Payment pay = parser.parse(message.getString());
            if (pay != null) {
                LOG.info("[ParaBoom] Para algilandi: {} (gonderen: {})", pay.amount(), pay.sender());
                Effects.trigger(pay.amount(), pay.sender(), config);
            }
        } catch (Exception e) {
            LOG.error("[ParaBoom] Mesaj islenemedi", e);
        }
    }
}
