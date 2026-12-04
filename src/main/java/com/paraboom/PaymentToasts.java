package com.paraboom;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.PlayerFaceRenderer;
import net.minecraft.client.multiplayer.ClientPacketListener;
import net.minecraft.client.multiplayer.PlayerInfo;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * Sag ustte, oyuncunun kafasi + "+$10M" yazan odeme kartlari.
 * Yeni kart en uste eklenir, eskiler asagi kayar, 6 sn sonra kaybolur.
 */
public final class PaymentToasts {

    private record Entry(String sender, long amount, long start) {}

    private static final List<Entry> ENTRIES = new ArrayList<>();

    private static final long LIFE_MS = 6000;
    private static final long SLIDE_IN_MS = 250;
    private static final long SLIDE_OUT_MS = 350;
    private static final int MAX = 6;

    private static final int W = 112;
    private static final int H = 26;
    private static final int GAP = 3;

    // Renkler (ARGB — alfa mutlaka FF olmali yoksa yazi gorunmez)
    private static final int BG = 0xD0101418;
    private static final int BORDER = 0xFF2E7D32;
    private static final int ACCENT = 0xFF55FF55;
    private static final int NAME = 0xFFFFFFFF;
    private static final int MONEY = 0xFF55FF55;

    private PaymentToasts() {}

    public static void add(String sender, long amount) {
        ENTRIES.add(0, new Entry(sender == null || sender.isBlank() ? "?" : sender, amount, System.currentTimeMillis()));
        while (ENTRIES.size() > MAX) ENTRIES.remove(ENTRIES.size() - 1);
    }

    public static void clear() {
        ENTRIES.clear();
    }

    public static void render(GuiGraphics g) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.options.hideGui || ENTRIES.isEmpty()) return;

        long now = System.currentTimeMillis();
        ENTRIES.removeIf(e -> now - e.start() > LIFE_MS);

        Font font = mc.font;
        int screenW = g.guiWidth();
        int y = 4;

        for (Entry e : ENTRIES) {
            long age = now - e.start();
            float in = Math.min(1f, age / (float) SLIDE_IN_MS);
            float out = Math.min(1f, (LIFE_MS - age) / (float) SLIDE_OUT_MS);
            float shown = easeOut(Math.max(0f, Math.min(in, out)));
            int offset = Math.round((1f - shown) * (W + 8));

            int x = screenW - W - 4 + offset;

            // arka plan + cerceve
            g.fill(x, y, x + W, y + H, BG);
            g.fill(x, y, x + W, y + 1, BORDER);
            g.fill(x, y + H - 1, x + W, y + H, BORDER);
            g.fill(x + W - 1, y, x + W, y + H, BORDER);
            // soldaki yesil serit
            g.fill(x, y, x + 2, y + H, ACCENT);

            // oyuncu kafasi
            drawHead(g, mc, font, e.sender(), x + 6, y + 5);

            // isim + miktar
            String name = e.sender();
            if (font.width(name) > W - 32) {
                while (name.length() > 1 && font.width(name + "…") > W - 32) name = name.substring(0, name.length() - 1);
                name = name + "…";
            }
            g.drawString(font, name, x + 26, y + 4, NAME, true);
            g.drawString(font, "+$" + compact(e.amount()), x + 26, y + 15, MONEY, true);

            y += H + GAP;
        }
    }

    private static void drawHead(GuiGraphics g, Minecraft mc, Font font, String sender, int x, int y) {
        PlayerInfo info = null;
        ClientPacketListener conn = mc.getConnection();
        if (conn != null && !"?".equals(sender)) info = conn.getPlayerInfo(sender);

        if (info != null) {
            PlayerFaceRenderer.draw(g, info.getSkin(), x, y, 16);
        } else {
            // oyuncu listede yoksa: bas harfli gri kare
            g.fill(x, y, x + 16, y + 16, 0xFF555555);
            String initial = sender.substring(0, 1).toUpperCase(Locale.ROOT);
            g.drawString(font, initial, x + 8 - font.width(initial) / 2, y + 4, NAME, true);
        }
    }

    /** 1 -> 1, 1500 -> 1.5K, 10000000 -> 10M, 2500000 -> 2.5M */
    public static String compact(long v) {
        String[] units = {"", "K", "M", "B", "T"};
        double d = v;
        int i = 0;
        while (d >= 1000 && i < units.length - 1) {
            d /= 1000;
            i++;
        }
        String num;
        if (i == 0 || d >= 100 || d == Math.floor(d)) num = String.valueOf((long) Math.floor(d));
        else num = String.format(Locale.ROOT, "%.1f", Math.floor(d * 10) / 10).replaceAll("\\.0$", "");
        return num + units[i];
    }

    private static float easeOut(float t) {
        return 1f - (1f - t) * (1f - t);
    }
}
