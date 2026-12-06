package com.paraboom;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import net.fabricmc.loader.api.FabricLoader;

import java.io.Reader;
import java.io.Writer;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

/**
 * Ayar dosyasi: .minecraft/config/paraboom.json
 * Oyunu kapatmadan degistirip "/paraboom reload" yazabilirsin.
 */
public class ParaBoomConfig {

    /** Low fire: yanarken ekrandaki ates alcak olur (/paraboom ates ile ac/kapat) */
    public boolean dusukAtes = true;

    /** Ü tusu: oyunun patlama parcaciklarini (end crystal, TNT, creeper) gizler/gosterir */
    public boolean patlamaParcaciklariGizli = false;

    /** false iken mod gorunmez (kazanc yine arka planda sayilir). Tusu Kontroller'den atanabilir. */
    public boolean modAktif = true;

    /** Bu miktar ve ustu: mini efekt ($1 dahil her odeme). Kapatmak icin cok buyuk bir sayi yaz. */
    public long miniEfektEsigi = 1L;
    /** Bu miktar ve ustu: kucuk patlama */
    public long kucukPatlamaEsigi = 1_000_000L;
    /** Bu miktar ve ustu: dev patlama */
    public long devPatlamaEsigi = 10_000_000L;
    /** Bu miktar ve ustu: atom bombasi */
    public long atomBombasiEsigi = 100_000_000L;

    /**
     * true ise sadece sunucu (sistem) mesajlari dinlenir. Boylece baska bir oyuncu
     * genel sohbete sahte "para aldin" mesaji yazarak efekti tetikleyemez.
     */
    public boolean sadeceSistemMesajlari = true;

    /** Sag ustte oyuncu kafasi + "+$10M" karti */
    public boolean bildirimKarti = true;

    /** Ekranin ustundeki "GUNLUK KAZANC" paneli */
    public boolean kazancPaneli = true;
    /** Panelin hizasi: "sol", "orta" veya "sag" */
    public String kazancPaneliHiza = "orta";
    /** Panelin yeri: X = hizadan kayma (eksi sola, arti saga), Y = ustten uzaklik */
    public int kazancPaneliX = 0;
    public int kazancPaneliY = 22;

    /**
     * Sagdaki skor tablosunda paranin yazdigi satiri bulan kaliplar.
     * Bulunursa panel = (su anki para - gunun basindaki para). Bu en dogru yontemdir.
     */
    public List<String> bakiyeKaliplari = new ArrayList<>(List.of(
            // "Money: $1.23M" / "Money $1.23M" / "Bakiye: 1.23M"
            "(?:money|balance|bakiye|para)\\s*[:»>|-]?\\s*\\$?\\s*(?<amount>[\\d.,]*\\d(?:[kmbt](?![a-zçğıöşü]))?)",
            // "$1.23M" tek basina
            "^\\$\\s*(?<amount>[\\d.,]*\\d(?:[kmbt](?![a-zçğıöşü]))?)\\s*$"
    ));

    /** Para kazandiran mesajlar (gelen odemeler zaten otomatik sayilir) */
    public List<String> kazancKaliplari = new ArrayList<>(List.of(
            // "You sold 64 Diamonds for $1.2M" / "Your item was sold for $5M"
            "\\bsold\\b.*?\\bfor\\s+\\$?\\s*(?<amount>[\\d.,]*\\d(?:[kmbt](?![a-zçğıöşü]))?)"
    ));

    /** Para harcatan mesajlar */
    public List<String> harcamaKaliplari = new ArrayList<>(List.of(
            // DonutSMP: "You paid Ahmet $5k."
            "^you paid\\s+\\S+\\s+\\$?\\s*(?<amount>[\\d.,]*\\d(?:[kmbt](?![a-zçğıöşü]))?)",
            // "You bought 64 Bottles o' Enchanting for $ 204K"
            "\\byou (?:bought|purchased)\\b.*?\\bfor\\s+\\$?\\s*(?<amount>[\\d.,]*\\d(?:[kmbt](?![a-zçğıöşü]))?)",
            // EssentialsX: "$5,000 has been sent to Ahmet."
            "\\$?\\s*(?<amount>[\\d.,]*\\d(?:[kmbt](?![a-zçğıöşü]))?)\\s+has been sent to"
    ));

    /** Buyuk patlamalarda ekran sarsintisi */
    public boolean ekranSarsintisi = true;

    /** Patlama sesi seviyesi (0.0 - 2.0) */
    public float sesSeviyesi = 1.0f;

    /**
     * Para mesajini taniyan kaliplar (Java regex, buyuk/kucuk harf duyarsiz).
     * (?<amount>...) miktari, (?<sender>...) gondereni yakalar (sender istege bagli).
     * Sunucunun mesaji tanınmazsa buraya kendi kalibini ekle.
     */
    public List<String> kaliplar = new ArrayList<>(List.of(
            // DonutSMP: "Ahmet paid you $2.5m."
            "(?<sender>\\.?[\\w*~-]+)\\s+paid you\\s+\\$?\\s*(?<amount>[\\d.,]*\\d(?:[kmbt](?![a-zçğıöşü]))?)",
            // EssentialsX: "$10,000,000 has been received from Ahmet."
            "\\$?\\s*(?<amount>[\\d.,]*\\d(?:[kmbt](?![a-zçğıöşü]))?)\\s+has been received from\\s+(?<sender>\\.?[\\w*~-]+)",
            // "You received 10,000,000 coins from Ahmet" / "You have received $10M from Ahmet"
            "received\\s+\\$?\\s*(?<amount>[\\d.,]*\\d(?:[kmbt](?![a-zçğıöşü]))?)\\s*(?:coins?|money|dollars?|\\$|tl|₺)?\\s+from\\s+(?<sender>\\.?[\\w*~-]+)",
            // "Ahmet sent you 10,000,000 coins" / "Ahmet paid you $10,000,000"
            "(?<sender>\\.?[\\w*~-]+)\\s+(?:sent|paid|gave)\\s+you\\s+\\$?\\s*(?<amount>[\\d.,]*\\d(?:[kmbt](?![a-zçğıöşü]))?)",
            // "Ahmet sana 10.000.000$ gonderdi" / "Ahmet size 10M para yolladi"
            "(?<sender>\\.?[\\w*~-]+)\\s+(?:sana|size)\\s+\\$?\\s*(?<amount>[\\d.,]*\\d(?:[kmbt](?![a-zçğıöşü]))?)\\S*\\s*(?:\\S+\\s+)?(?:gönderdi|gonderdi|yolladı|yolladi|verdi)",
            // "Ahmet adli oyuncudan 10.000.000$ aldiniz"
            "(?<sender>\\.?[\\w*~-]+)\\s+(?:adlı|adli)\\s+oyuncudan\\s+\\$?\\s*(?<amount>[\\d.,]*\\d(?:[kmbt](?![a-zçğıöşü]))?)",
            // "Hesabina 10.000.000$ yatirildi"
            "hesabına\\s+\\$?\\s*(?<amount>[\\d.,]*\\d(?:[kmbt](?![a-zçğıöşü]))?)\\S*\\s+(?:yatırıldı|yatirildi|eklendi)"
    ));

    // ------------------------------------------------------------------

    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().disableHtmlEscaping().create();

    public static Path path() {
        return FabricLoader.getInstance().getConfigDir().resolve("paraboom.json");
    }

    public static ParaBoomConfig load() {
        Path p = path();
        try {
            if (Files.exists(p)) {
                try (Reader r = Files.newBufferedReader(p, StandardCharsets.UTF_8)) {
                    ParaBoomConfig c = GSON.fromJson(r, ParaBoomConfig.class);
                    if (c != null) {
                        if (c.kaliplar == null) c.kaliplar = new ParaBoomConfig().kaliplar;
                        return c;
                    }
                }
            }
        } catch (Exception e) {
            ParaBoomClient.LOG.error("[ParaBoom] Ayar dosyasi okunamadi, varsayilanlar kullaniliyor", e);
            return new ParaBoomConfig();
        }
        ParaBoomConfig c = new ParaBoomConfig();
        c.save();
        return c;
    }

    public void save() {
        try {
            Files.createDirectories(path().getParent());
            try (Writer w = Files.newBufferedWriter(path(), StandardCharsets.UTF_8)) {
                GSON.toJson(this, w);
            }
        } catch (Exception e) {
            ParaBoomClient.LOG.error("[ParaBoom] Ayar dosyasi yazilamadi", e);
        }
    }
}
