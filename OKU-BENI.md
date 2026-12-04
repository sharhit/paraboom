# ParaBoom — Para gelince patlama modu (Minecraft 1.21.11, Fabric)

Sana para geldiğinde sohbetteki mesajı okur ve miktara göre efekt patlatır:

| Gelen miktar        | Efekt |
|---------------------|-------|
| $1 ve üstü (her ödeme) | Mini efekt: küçük patlama, totem parçacıkları, XP sesi, ekranın altında "+$miktar — gönderen" |
| 1.000.000 ve üstü   | Küçük patlama + totem parçacıkları + ekranın altında "+miktar" |
| 10.000.000 ve üstü  | Zincirleme dev patlama, ateş/duman sütunu, para yağmuru, ekran sarsıntısı, büyük "BOOM!" yazısı |
| 100.000.000 ve üstü | **Atom bombası:** 45 blok ileride beyaz parlama, yerde genişleyen şok dalgası, yükselen ateş topu, mantar bulutu, ses dalgasının gecikmeli gelişi, güçlü sarsıntı, "☢ ATOM BOMBASI ☢" yazısı (~11 saniye) |

Efektler **sadece senin ekranında** görünür. Sunucuya hiçbir şey gönderilmez, dünyaya zarar vermez.
Bu yüzden sunucu kurallarına aykırı bir şey yapmaz (sadece görsel bir istemci modu).

---

## 1) .jar dosyasını almak (GitHub ile, bilgisayarına hiçbir şey kurmadan)

1. https://github.com adresinde ücretsiz bir hesap aç / giriş yap.
2. Sağ üstteki **+** → **New repository** → ad: `paraboom` → **Create repository**.
3. Açılan sayfada **"uploading an existing file"** bağlantısına tıkla.
4. Bu zip'in içindeki **tüm dosya ve klasörleri** (`.github` klasörü dahil!) sürükleyip bırak → **Commit changes**.
   - Not: Bazı sistemler `.github` gibi noktayla başlayan klasörleri gizler. Görünmüyorsa gizli dosyaları göster.
5. Üstteki **Actions** sekmesine gir. "ParaBoom modunu derle" işi kendiliğinden başlar (2-4 dakika).
   - Başlamazsa: soldan iş adına tıkla → **Run workflow**.
6. Yeşil tik çıkınca işe tıkla → en altta **Artifacts** → **paraboom-mod** indir.
   İçindeki `paraboom-1.0.0.jar` senin modun. (`-sources` ile biten dosyayı kullanma.)

Kırmızı çarpı çıkarsa: işe tıkla → hatalı adımın kırmızı satırlarını kopyalayıp bana gönder, düzeltirim.

## 2) Lunar Client'a eklemek

1. Lunar Client başlatıcısında sürümü **1.21.11** seç ve yanındaki **Fabric** seçeneğini aç.
2. Sürüm ayarlarındaki **Mods** bölümünden `paraboom-1.0.0.jar` dosyasını ekle
   (ya da klasörü aç ve jar'ı içine kopyala).
3. Mod **Fabric API** gerektirir. Lunar'da Fabric API yoksa,
   https://modrinth.com/mod/fabric-api adresinden **1.21.11** için olanı indirip aynı klasöre koy.
4. Oyunu başlat.

## 3) Denemek

Oyunda sohbete yaz:

```
/paraboom test 1000000      → küçük patlama
/paraboom test 10000000     → dev patlama
/paraboom test 100000000    → atom bombası
```

## 4) Sunucunun para mesajı tanınmıyorsa

Mod şu tip mesajları zaten tanıyor:

- `Ahmet paid you $2.5m.` (Donut SMP)
- `$10,000,000 has been received from Ahmet.` (EssentialsX /pay)
- `You received 10,000,000 coins from Ali` / `You have received $1.5M from Veli`
- `Zeynep sent you 250k coins` / `Ahmet paid you $10,000,000`
- `Ahmet sana 10.000.000$ gönderdi`
- `Mert adlı oyuncudan 100.000.000 TL aldınız`
- `Hesabına 5.000.000$ yatırıldı`

Senin sunucunun mesajı farklıysa, oyunu bir kez açtıktan sonra şu dosya oluşur:
`.minecraft/config/paraboom.json` (Lunar'da: `.lunarclient/profiles/...` içindeki `config` klasörü).

İçindeki `kaliplar` listesine yeni bir kalıp ekle, sonra oyunda `/paraboom reload` yaz.
En kolayı: sunucuda para geldiğinde çıkan mesajın **birebir kopyasını** bana gönder, kalıbı ben yazayım.

Diğer ayarlar:

- `miniEfektEsigi`: her ödemedeki mini efekt için alt sınır (1 = her ödeme). Kapatmak için çok büyük bir sayı yaz.
- `kucukPatlamaEsigi`, `devPatlamaEsigi`, `atomBombasiEsigi`: eşik miktarları
- `ekranSarsintisi`: `false` yaparsan ekran sallanmaz
- `sesSeviyesi`: 0.0 – 2.0
- `sadeceSistemMesajlari`: `true` iken başka oyuncular genel sohbete sahte "para aldın" mesajı yazıp efekti tetikleyemez. Sunucun para mesajını oyuncu sohbeti gibi gönderiyorsa `false` yap.
