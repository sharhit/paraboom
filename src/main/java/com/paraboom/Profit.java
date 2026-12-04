package com.paraboom;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;

import java.io.Reader;
import java.io.Writer;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Gunluk kar/zarar takibi + ekranda "GUNLUK KAZANC" paneli.
 * Gelen odemeler (+), satislar (+), gonderilen odemeler (-), alisverisler (-).
 * Her gece yarisi (bilgisayarin saatine gore) sifirlanir.
 */
public final class Profit {

    // ------------------------------------------------------------------ kayit

    private static final class Data {
        String tarih = LocalDate.now().toString();
        /** Skor tablosundan: gunun ilk gorulen bakiyesi ve son bakiye (-1 = henuz yok) */
        long baslangic = -1;
        long son = -1;
        /** Yedek: mesajlardan sayilan gelir/gider (skor tablosu yoksa) */
        long gelir = 0;
        long gider = 0;
    }

    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    private static Data data = new Data();

    private static final List<Pattern> GELIR = new ArrayList<>();
    private static final List<Pattern> GIDER = new ArrayList<>();
    private static final List<Pattern> BAKIYE = new ArrayList<>();
    private static int tickCounter = 0;
    /** Son tanınan para mesajinin zamani: skor tablosu gec guncellendigi icin bir sure duzeltme yapilmaz */
    private static long lastMessageAt = 0;
    private static final long SETTLE_MS = 6000;

    private Profit() {}

    private static Path path() {
        return FabricLoader.getInstance().getConfigDir().resolve("paraboom-kazanc.json");
    }

    public static void init(ParaBoomConfig cfg) {
        GELIR.clear();
        GIDER.clear();
        BAKIYE.clear();
        for (String r : cfg.bakiyeKaliplari) compile(r, BAKIYE);
        for (String r : cfg.kazancKaliplari) compile(r, GELIR);
        for (String r : cfg.harcamaKaliplari) compile(r, GIDER);
        load();
    }

    private static void compile(String r, List<Pattern> into) {
        try {
            into.add(Pattern.compile(r, Pattern.CASE_INSENSITIVE | Pattern.UNICODE_CASE));
        } catch (Exception e) {
            ParaBoomClient.LOG.error("[ParaBoom] Gecersiz kazanc kalibi: {}", r, e);
        }
    }

    private static void load() {
        try {
            if (Files.exists(path())) {
                try (Reader r = Files.newBufferedReader(path(), StandardCharsets.UTF_8)) {
                    Data d = GSON.fromJson(r, Data.class);
                    if (d != null) data = d;
                }
            }
        } catch (Exception e) {
            ParaBoomClient.LOG.error("[ParaBoom] Kazanc dosyasi okunamadi", e);
        }
        checkDay();
    }

    private static void save() {
        try {
            Files.createDirectories(path().getParent());
            try (Writer w = Files.newBufferedWriter(path(), StandardCharsets.UTF_8)) {
                GSON.toJson(data, w);
            }
        } catch (Exception e) {
            ParaBoomClient.LOG.error("[ParaBoom] Kazanc dosyasi yazilamadi", e);
        }
    }

    /** Gun degistiyse sifirla. */
    private static void checkDay() {
        String today = LocalDate.now().toString();
        if (!today.equals(data.tarih)) {
            data = new Data();
            save();
        }
    }

    public static void reset() {
        long current = data.son;
        data = new Data();
        data.baslangic = current;
        data.son = current;
        save();
    }

    /** Skor tablosu okunabiliyorsa true (o zaman kar = bakiye farki). */
    public static boolean usingBalance() {
        return data.baslangic >= 0 && data.son >= 0;
    }

    public static long total() {
        checkDay();
        if (usingBalance()) return data.son - data.baslangic;
        return data.gelir - data.gider;
    }

    public static long startBalance() { return data.baslangic; }
    public static long currentBalance() { return data.son; }

    /** Saniyede bir skor tablosundaki parayi okur. */
    public static void tick() {
        if (++tickCounter < 20) return;
        tickCounter = 0;
        if (Minecraft.getInstance().level == null) return;
        checkDay();
        Scoreboard.Reading r;
        try {
            r = Scoreboard.balance(BAKIYE);
        } catch (Exception e) {
            return;
        }
        if (r == null) return;

        if (data.baslangic < 0 || data.son < 0) {
            // gunun ilk okumasi
            data.baslangic = r.value();
            data.son = r.value();
            save();
            return;
        }
        // Mesajlardan tam hesaplanan para, skor tablosundaki (yuvarlanmis) degerle uyusuyor mu?
        // Uyusmuyorsa mesaji taninmayan bir islem olmus demektir -> skor tablosuna guven.
        if (System.currentTimeMillis() - lastMessageAt < SETTLE_MS) return;
        long tol = r.step();
        if (data.son < r.value() - tol || data.son > r.value() + tol) {
            data.son = r.value();
            save();
        }
    }

    public static long income() { return data.gelir; }
    public static long expense() { return data.gider; }

    // ------------------------------------------------------------------ mesajlar

    /** Gelen odeme (ParaBoom'un mevcut okuyucusu buldu). */
    public static void addIncome(long amount) {
        checkDay();
        data.gelir += amount;
        if (usingBalance()) data.son += amount;
        lastMessageAt = System.currentTimeMillis();
        save();
    }

    private static void addExpense(long amount) {
        data.gider += amount;
        if (usingBalance()) data.son -= amount;
        lastMessageAt = System.currentTimeMillis();
        save();
    }

    /** Odeme disindaki kazanc/harcama mesajlarini kontrol eder. */
    public static void handleMessage(String text) {
        checkDay();
        String clean = text.replaceAll("§.", "").trim();
        for (Pattern p : GIDER) {
            long v = match(p, clean);
            if (v > 0) {
                addExpense(v);
                return;
            }
        }
        for (Pattern p : GELIR) {
            long v = match(p, clean);
            if (v > 0) {
                addIncome(v);
                return;
            }
        }
    }

    private static long match(Pattern p, String s) {
        Matcher m = p.matcher(s);
        if (!m.find()) return -1;
        try {
            return MoneyParser.parseAmount(m.group("amount"));
        } catch (IllegalArgumentException e) {
            return -1;
        }
    }

    // ------------------------------------------------------------------ panel

    private static final int BORDER = 0xFFFF8C1A;
    private static final int BG = 0xE0141414;
    private static final int TITLE = 0xFFFFA040;
    private static final int GREEN = 0xFF55FF55;
    private static final int RED = 0xFFFF5555;
    private static final int GRAY = 0xFFBBBBBB;

    public static void render(GuiGraphics g, ParaBoomConfig cfg) {
        if (!cfg.kazancPaneli) return;
        Minecraft mc = Minecraft.getInstance();
        if (mc.options.hideGui || mc.player == null) return;

        Font font = mc.font;
        long t = total();
        String title = "GÜNLÜK KAZANÇ";
        String value = (t > 0 ? "+$" : t < 0 ? "-$" : "$") + compact2(Math.abs(t));
        int color = t > 0 ? GREEN : t < 0 ? RED : GRAY;

        int pad = 6;
        int w = Math.max(font.width(title), font.width(value)) + pad * 2;
        int h = 26;
        int gw = g.guiWidth();
        int gh = g.guiHeight();
        int x;
        if ("sol".equals(cfg.kazancPaneliHiza)) x = 4 + cfg.kazancPaneliX;
        else if ("sag".equals(cfg.kazancPaneliHiza)) x = gw - w - 4 + cfg.kazancPaneliX;
        else x = (gw - w) / 2 + cfg.kazancPaneliX;
        int y = cfg.kazancPaneliY;
        // ekrandan tasmasin
        x = Math.max(0, Math.min(x, gw - w));
        y = Math.max(0, Math.min(y, gh - h));

        g.fill(x - 1, y - 1, x + w + 1, y + h + 1, BORDER);
        g.fill(x, y, x + w, y + h, BG);
        g.drawString(font, title, x + (w - font.width(title)) / 2, y + 4, TITLE, true);
        g.drawString(font, value, x + (w - font.width(value)) / 2, y + 15, color, true);
    }

    /** 32580000 -> 32.58M, 204000 -> 204K, 1500 -> 1.5K */
    public static String compact2(long v) {
        String[] units = {"", "K", "M", "B", "T"};
        double d = v;
        int i = 0;
        while (d >= 1000 && i < units.length - 1) {
            d /= 1000;
            i++;
        }
        if (i == 0) return String.valueOf(v);
        String num = String.format(Locale.ROOT, "%.2f", Math.floor(d * 100) / 100)
                .replaceAll("0+$", "").replaceAll("\\.$", "");
        return num + units[i];
    }
}
