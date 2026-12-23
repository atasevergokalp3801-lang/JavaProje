import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.TreeSet;

// Sistemin merkezi: butun listeleri tutar, is kurallarini uygular, yukler ve kaydeder.
public class SGM {
    private static final Locale TR = Locale.forLanguageTag("tr-TR");

    private static final int EN_BUYUK_RESIM = 10 * 1024 * 1024;

    private final List<Kullanici> kullanicilar = new ArrayList<>();
    private final List<Urun> urunler = new ArrayList<>();
    private final List<Ilan> ilanlar = new ArrayList<>();
    private final List<Siparis> siparisler = new ArrayList<>();
    private final List<Kart> kartlar = new ArrayList<>();
    private final List<ParaCekme> paraCekmeler = new ArrayList<>();
    private final List<Yorum> yorumlar = new ArrayList<>();
    private final List<Soru> sorular = new ArrayList<>();
    private final List<Favori> favoriler = new ArrayList<>();
    private final List<Reklam> reklamlar = new ArrayList<>();
    private final DosyaYoneticisi dosya;

    public SGM(DosyaYoneticisi dosya) {
        this.dosya = dosya;
    }

    // ---------- TXT yukleme ve kaydetme ----------

    // Sira onemli: baska kayitlara bagli olanlar sonra yuklenir.
    public void yukle() throws IOException {
        dosya.yedekle("yedek");
        for (String[] p : dosya.oku(Tablo.KULLANICILAR)) {
            // Ilk surumden kalan duz yazi sifreleri ozete cevir.
            String sifre = SifreAraci.ozetMi(p[4]) ? p[4] : SifreAraci.ozetle(p[4]);
            if (p[0].equals("SATICI")) {
                kullanicilar.add(new Satici(p[1], p[2], p[3], sifre, p[6], Double.parseDouble(p[7])));
            } else if (p[0].equals("MUSTERI")) {
                kullanicilar.add(new Musteri(p[1], p[2], p[3], sifre, p[5]));
            } else if (p[0].equals("ADMIN")) {
                kullanicilar.add(new Admin(p[1], p[2], p[3], sifre));
            } else {
                // Sessizce atlarsak bir sonraki kayitta bu satir silinirdi.
                throw new IOException("kullanicilar.txt icinde bilinmeyen rol: " + p[0]);
            }
            kullanicilar.get(kullanicilar.size() - 1).setAskida(p[8].equals("EVET"));
        }
        for (String[] p : dosya.oku(Tablo.URUNLER)) {
            urunler.add(new Urun(p[0], p[1], p[2], p[3], p[4], p[5]));
        }
        for (String[] p : dosya.oku(Tablo.ILANLAR)) {
            Ilan ilan = new Ilan(p[0], urunBul(p[1]), saticiBul(p[2]),
                    Double.parseDouble(p[3]), Integer.parseInt(p[4]), p[5].isEmpty() ? 0 : Integer.parseInt(p[5]));
            // Onay sistemi yokken eklenen ilanlar yayinda sayilir.
            ilan.durumDegistir(p[6].isEmpty() ? OnayDurumu.YAYINDA : OnayDurumu.valueOf(p[6]), p[7]);
            ilanlar.add(ilan);
        }
        for (String[] p : dosya.oku(Tablo.KARTLAR)) {
            // Onceki surumde SKT yoktu, o kartlara ileri bir tarih verilir.
            kartlar.add(new Kart(p[0], musteriBul(p[1]), p[2], p[3],
                    p[5].isEmpty() ? "12/30" : p[5], Double.parseDouble(p[4]), p[6].equals("EVET")));
        }
        for (String[] p : dosya.oku(Tablo.PARA_CEKMELER)) {
            paraCekmeler.add(new ParaCekme(p[0], saticiBul(p[1]), p[2], Double.parseDouble(p[3])));
        }
        for (String[] p : dosya.oku(Tablo.SIPARISLER)) {
            Musteri m = musteriBul(p[1]);
            siparisler.add(new Siparis(p[0], m, p[2], odemeOlustur(p[3], m), p[4]));
        }
        for (String[] p : dosya.oku(Tablo.ALT_SIPARISLER)) {
            Siparis s = siparisBul(p[1]);
            s.altSiparisEkle(new AltSiparis(p[0], s, saticiBul(p[2]), SiparisDurumu.valueOf(p[3])));
        }
        for (String[] p : dosya.oku(Tablo.SIPARIS_KALEMLERI)) {
            altSiparisBul(p[0]).kalemEkle(new SiparisKalemi(p[0], ilanBul(p[1]),
                    Integer.parseInt(p[2]), Double.parseDouble(p[3])));
        }
        for (String[] p : dosya.oku(Tablo.YORUMLAR)) {
            yorumlar.add(new Yorum(p[0], musteriBul(p[1]), ilanBul(p[2]),
                    Integer.parseInt(p[3]), Integer.parseInt(p[4]), p[5], p[6]));
        }
        for (String[] p : dosya.oku(Tablo.SORULAR)) {
            sorular.add(new Soru(p[0], musteriBul(p[1]), ilanBul(p[2]), p[3], p[4], p[5]));
        }
        for (String[] p : dosya.oku(Tablo.FAVORILER)) {
            favoriler.add(new Favori(musteriBul(p[0]), urunBul(p[1])));
        }
        if (kullanicilar.isEmpty() && urunler.isEmpty()) {
            ornekVeriEkle();
        }
        for (String[] p : dosya.oku(Tablo.REKLAMLAR)) {
            Reklam r = new Reklam(p[0], ReklamKonumu.valueOf(p[1]), p[2], p[3], p[4], p[5], p[6].equals("EVET"),
                    p[7].isEmpty() ? null : yonetilenKullaniciBul(p[7]), OnayDurumu.BEKLIYOR);
            // Talep sistemi yokken eklenen reklamlar onayli sayilir.
            r.durumDegistir(p[8].isEmpty() ? OnayDurumu.YAYINDA : OnayDurumu.valueOf(p[8]), p[9]);
            reklamlar.add(r);
        }
        if (rolSayisi("ADMIN") == 0) {
            adminVeOrnekReklamEkle();
        }
        kaydet();
    }

    public void kaydet() throws IOException {
        List<AltSiparis> altlar = new ArrayList<>();
        List<SiparisKalemi> kalemler = new ArrayList<>();
        for (Siparis s : siparisler) {
            for (AltSiparis a : s.getAltSiparisler()) {
                altlar.add(a);
                kalemler.addAll(a.getKalemler());
            }
        }
        dosya.yaz(Tablo.KULLANICILAR, kullanicilar);
        dosya.yaz(Tablo.URUNLER, urunler);
        dosya.yaz(Tablo.ILANLAR, ilanlar);
        dosya.yaz(Tablo.KARTLAR, kartlar);
        dosya.yaz(Tablo.YORUMLAR, yorumlar);
        dosya.yaz(Tablo.SORULAR, sorular);
        dosya.yaz(Tablo.FAVORILER, favoriler);
        dosya.yaz(Tablo.REKLAMLAR, reklamlar);
        dosya.yaz(Tablo.PARA_CEKMELER, paraCekmeler);
        dosya.yaz(Tablo.SIPARISLER, siparisler);
        dosya.yaz(Tablo.ALT_SIPARISLER, altlar);
        dosya.yaz(Tablo.SIPARIS_KALEMLERI, kalemler);
    }

    // ---------- Kullanici islemleri ----------

    public Kullanici girisYap(String eposta, String sifre) {
        for (Kullanici k : kullanicilar) {
            if (k.getEposta().equalsIgnoreCase(eposta) && k.sifreDogruMu(sifre)) {
                if (k.askidaMi()) {
                    throw new IllegalArgumentException("Hesabın yönetici tarafından askıya alındı.");
                }
                return k;
            }
        }
        throw new IllegalArgumentException("E-posta veya şifre yanlış.");
    }

    public Musteri musteriKaydet(String ad, String eposta, String sifre, String adres) {
        kayitKontrol(eposta, sifre);
        Musteri m = new Musteri("M" + (rolSayisi("MUSTERI") + 1), Dogrulama.adSoyad(ad),
                Dogrulama.eposta(eposta), SifreAraci.ozetle(sifre), Dogrulama.metin(adres, "Adres"));
        kullanicilar.add(m);
        return m;
    }

    public Satici saticiKaydet(String ad, String eposta, String sifre, String magazaAdi) {
        kayitKontrol(eposta, sifre);
        Satici s = new Satici("S" + (rolSayisi("SATICI") + 1), Dogrulama.adSoyad(ad),
                Dogrulama.eposta(eposta), SifreAraci.ozetle(sifre), Dogrulama.metin(magazaAdi, "Mağaza adı"), 0);
        kullanicilar.add(s);
        return s;
    }

    private void kayitKontrol(String eposta, String sifre) {
        Dogrulama.eposta(eposta);
        if (sifre.length() < 4) throw new IllegalArgumentException("Şifre en az 4 karakter olmalı.");
        for (Kullanici k : kullanicilar) {
            if (k.getEposta().equalsIgnoreCase(eposta.trim())) {
                throw new IllegalArgumentException("Bu e-posta zaten kayıtlı.");
            }
        }
    }

    private int rolSayisi(String rol) {
        int sayi = 0;
        for (Kullanici k : kullanicilar) {
            if (k.getRol().equals(rol)) sayi++;
        }
        return sayi;
    }

    // ---------- Urun ve ilan islemleri ----------

    public List<Urun> urunAra(String kelime, String kategori) {
        String aranan = kelime.trim().toLowerCase(TR);
        List<Urun> sonuc = new ArrayList<>();
        for (Urun u : urunler) {
            String yazi = (u.getAd() + " " + u.getMarka() + " " + u.getKategori()).toLowerCase(TR);
            if (urunYayindaMi(u) && yazi.contains(aranan) && (kategori.isEmpty() || u.getKategori().equals(kategori))) {
                sonuc.add(u);
            }
        }
        return sonuc;
    }

    public TreeSet<String> getKategoriler() {
        TreeSet<String> sonuc = new TreeSet<>();
        for (Urun u : urunler) {
            if (urunYayindaMi(u)) sonuc.add(u.getKategori());
        }
        return sonuc;
    }

    public Urun urunEkle(String ad, String marka, String kategori, String aciklama) {
        Urun u = new Urun(String.valueOf(101 + urunler.size()),
                Dogrulama.metin(ad, "Ürün adı"), Dogrulama.metin(marka, "Marka"), Dogrulama.metin(kategori, "Kategori"), "",
                Dogrulama.istegeBagli(aciklama, "Açıklama", 500));
        urunler.add(u);
        return u;
    }

    // Urunu siteye ilk ekleyen satici, urunun sahibi sayilir.
    public boolean urunSahibiMi(Satici satici, Urun urun) {
        for (Ilan i : ilanlar) {
            if (i.getUrun() == urun) return i.getSatici() == satici;
        }
        return false;
    }

    // Fotograf yoksa urunu satan herkes ekleyebilir, varsa sadece urunun sahibi degistirir.
    public boolean resimDegistirebilirMi(Satici satici, Urun urun) {
        if (urunSahibiMi(satici, urun)) return true;
        for (Ilan i : ilanlar) {
            if (i.getUrun() == urun && i.getSatici() == satici) return !urun.resimVarMi();
        }
        return false;
    }

    public void aciklamaDegistir(Satici satici, Urun urun, String aciklama) {
        if (!urunSahibiMi(satici, urun)) {
            throw new IllegalArgumentException("Açıklamayı sadece ürünü siteye ekleyen değiştirebilir.");
        }
        urun.setAciklama(Dogrulama.istegeBagli(aciklama, "Açıklama", 500));
    }

    public void resimEkle(Satici satici, Urun urun, byte[] veri) throws IOException {
        if (!resimDegistirebilirMi(satici, urun)) {
            throw new IllegalArgumentException("Bu ürünün fotoğrafını değiştiremezsin.");
        }
        // Zaman damgasi sayesinde yeni fotograf eskisinin ustune yazilmaz.
        String ad = urun.getId() + "-" + System.currentTimeMillis() + "." + resimTuru(veri);
        dosya.resimYaz(ad, veri);
        urun.setResim(ad);
    }

    public byte[] resimOku(String ad) throws IOException {
        return dosya.resimOku(ad);
    }

    // Dosyanin adina degil ilk baytlarina bakar: adi .jpg yapilmis baska dosyalari kabul etmez.
    public String resimTuru(byte[] v) {
        if (v.length == 0) throw new IllegalArgumentException("Önce bir fotoğraf seç.");
        if (v.length > EN_BUYUK_RESIM) throw new IllegalArgumentException("Fotoğraf en fazla 10 MB olabilir.");
        String bas = new String(v, 0, Math.min(v.length, 12), StandardCharsets.ISO_8859_1);
        if (bas.startsWith("\u00FF\u00D8\u00FF")) return "jpg";
        if (bas.startsWith("\u0089PNG")) return "png";
        if (bas.startsWith("RIFF") && bas.endsWith("WEBP")) return "webp";
        throw new IllegalArgumentException("Fotoğraf JPG, PNG veya WebP olmalı.");
    }

    public Ilan ilanEkle(Urun urun, Satici satici, double fiyat, int stok) {
        for (Ilan i : ilanlar) {
            if (i.getUrun() == urun && i.getSatici() == satici) {
                throw new IllegalArgumentException("Bu ürünü mağazanda zaten satıyorsun.");
            }
        }
        Ilan yeni = new Ilan("I" + (ilanlar.size() + 1), urun, satici, fiyat, stok, 0);
        ilanlar.add(yeni);
        return yeni;
    }

    // En az bir yayinda ilani olmayan urun sitede gorunmez.
    public boolean urunYayindaMi(Urun urun) {
        return !urununIlanlari(urun).isEmpty();
    }

    // Bir urunu satan magazalar (sadece yayindaki ilanlar): once stokta olanlar, sonra en ucuzdan pahaliya.
    public List<Ilan> urununIlanlari(Urun urun) {
        List<Ilan> sonuc = new ArrayList<>();
        for (Ilan i : ilanlar) {
            if (i.getUrun() == urun && i.yayindaMi()) sonuc.add(i);
        }
        sonuc.sort(Comparator.comparing((Ilan i) -> i.getStok() == 0)
                .thenComparingDouble(Ilan::getFiyat));
        return sonuc;
    }

    public List<Ilan> saticininIlanlari(Satici satici) {
        List<Ilan> sonuc = new ArrayList<>();
        for (Ilan i : ilanlar) {
            if (i.getSatici() == satici) sonuc.add(i);
        }
        return sonuc;
    }

    // ---------- Siparis islemleri ----------

    public Siparis siparisVer(Musteri musteri, Sepet sepet, Odeme odeme, String adres) {
        if (sepet.bosMu()) throw new IllegalArgumentException("Sepetin boş.");
        String temizAdres = Dogrulama.metin(adres, "Adres");

        // Once butun stoklari kontrol et ki siparis yarida kalmasin.
        for (Map.Entry<Ilan, Integer> k : sepet.getKalemler().entrySet()) {
            if (!k.getKey().yayindaMi()) {
                throw new IllegalArgumentException(k.getKey().getUrun().getAd()
                        + " artık satışta değil. Sepetinden çıkar.");
            }
            if (k.getValue() > k.getKey().getStok()) {
                throw new IllegalArgumentException(k.getKey().getUrun().getAd()
                        + " için yeterli stok kalmadı. Mevcut: " + k.getKey().getStok());
            }
        }

        String id = String.valueOf(1001 + siparisler.size());
        String tarih = simdi();
        Siparis siparis = new Siparis(id, musteri, tarih, odeme, temizAdres);

        // Sepeti saticilara gore bol: her satici icin bir AltSiparis.
        Map<Satici, AltSiparis> parcalar = new LinkedHashMap<>();
        for (Map.Entry<Ilan, Integer> k : sepet.getKalemler().entrySet()) {
            Ilan ilan = k.getKey();
            AltSiparis alt = parcalar.get(ilan.getSatici());
            if (alt == null) {
                alt = new AltSiparis(id + "-" + (parcalar.size() + 1), siparis,
                        ilan.getSatici(), SiparisDurumu.HAZIRLANIYOR);
                parcalar.put(ilan.getSatici(), alt);
                siparis.altSiparisEkle(alt);
            }
            alt.kalemEkle(new SiparisKalemi(alt.getId(), ilan, k.getValue(), ilan.getFiyat()));
        }

        // Para alinamazsa burada hata cikar, stoklar henuz degismemistir.
        odeme.tahsilEt(siparis.getToplam());
        for (Map.Entry<Ilan, Integer> k : sepet.getKalemler().entrySet()) {
            k.getKey().stokDus(k.getValue());
        }
        siparisler.add(siparis);
        sepet.bosalt();
        return siparis;
    }

    // Kod "KAPIDA", "KART:<kart no>" ya da "TEKSEFER:<son dort hane>" bicimindedir.
    public Odeme odemeOlustur(String kod, Musteri musteri) {
        if (kod.equals("KAPIDA")) return new KapidaOdeme();
        if (kod.startsWith("TEKSEFER:")) return new TekSeferlikKartOdeme(kod.substring(9));
        if (kod.startsWith("KART:")) return new KartlaOdeme(kartAra(kod.substring(5), musteri));
        throw new IllegalArgumentException("Ödeme yöntemi seç.");
    }

    private String simdi() {
        return LocalDateTime.now().format(DateTimeFormatter.ofPattern("dd.MM.yyyy HH:mm"));
    }

    // ---------- Kart ve para cekme ----------

    public Kart kartOlustur(Musteri musteri, String ad, String numara, String skt, String cvv, double bakiye) {
        Dogrulama.cvv(cvv); // sadece kontrol edilir, saklanmaz
        Kart kart = new Kart("K" + (kartlar.size() + 1), musteri, Dogrulama.metin(ad, "Kart adı"),
                Dogrulama.kartNumarasi(numara), Dogrulama.skt(skt), bakiye, false);
        kartlar.add(kart);
        return kart;
    }

    public Odeme tekSeferlikKart(String numara, String skt, String cvv) {
        String no = Dogrulama.kartNumarasi(numara);
        Dogrulama.skt(skt);
        Dogrulama.cvv(cvv);
        return new TekSeferlikKartOdeme(no.substring(12));
    }

    // Baskasinin karti bulunamaz sayilir.
    public Kart kartBul(String id, Musteri musteri) {
        Kart k = kartAra(id, musteri);
        if (k.silindiMi()) throw new IllegalArgumentException("Bu kart silinmiş.");
        return k;
    }

    // Silinen kartlari da bulur, eski siparisler yuklenirken gerekir.
    private Kart kartAra(String id, Musteri musteri) {
        for (Kart k : kartlar) {
            if (k.getId().equals(id) && k.getMusteri() == musteri) return k;
        }
        throw new IllegalArgumentException("Kart bulunamadı.");
    }

    public List<Kart> musterininKartlari(Musteri musteri) {
        List<Kart> sonuc = new ArrayList<>();
        for (Kart k : kartlar) {
            if (k.getMusteri() == musteri && !k.silindiMi()) sonuc.add(k);
        }
        return sonuc;
    }

    public void paraCek(Satici satici, double tutar) {
        satici.paraCek(tutar);
        paraCekmeler.add(new ParaCekme("P" + (paraCekmeler.size() + 1), satici, simdi(), tutar));
    }

    // En yeni islem en ustte.
    public List<ParaCekme> saticininCekimleri(Satici satici) {
        List<ParaCekme> sonuc = new ArrayList<>();
        for (ParaCekme c : paraCekmeler) {
            if (c.getSatici() == satici) sonuc.add(0, c);
        }
        return sonuc;
    }

    // En yeni siparis en ustte.
    public List<Siparis> musterininSiparisleri(Musteri musteri) {
        List<Siparis> sonuc = new ArrayList<>();
        for (Siparis s : siparisler) {
            if (s.getMusteri() == musteri) sonuc.add(0, s);
        }
        return sonuc;
    }

    public List<AltSiparis> saticininSiparisleri(Satici satici) {
        List<AltSiparis> sonuc = new ArrayList<>();
        for (Siparis s : siparisler) {
            for (AltSiparis a : s.getAltSiparisler()) {
                if (a.getSatici() == satici) sonuc.add(0, a);
            }
        }
        return sonuc;
    }

    // ---------- Favoriler ----------

    public boolean favoriMi(Musteri musteri, Urun urun) {
        return favorileri(musteri).contains(urun);
    }

    // Favoriyse cikarir, degilse ekler. Eklendiyse true doner.
    public boolean favoriDegistir(Musteri musteri, Urun urun) {
        if (favoriler.removeIf(f -> f.getMusteri() == musteri && f.getUrun() == urun)) return false;
        favoriler.add(new Favori(musteri, urun));
        return true;
    }

    // En son eklenen en ustte.
    public List<Urun> favorileri(Musteri musteri) {
        List<Urun> sonuc = new ArrayList<>();
        for (Favori f : favoriler) {
            if (f.getMusteri() == musteri) sonuc.add(0, f.getUrun());
        }
        return sonuc;
    }

    // Saticinin stogu azalan ilanlari, en az kalan en ustte.
    public List<Ilan> stokUyarilari(Satici satici) {
        List<Ilan> sonuc = new ArrayList<>();
        for (Ilan i : saticininIlanlari(satici)) {
            if (i.stokUyarisiVarMi()) sonuc.add(i);
        }
        sonuc.sort(Comparator.comparingInt(Ilan::getStok));
        return sonuc;
    }

    // ---------- Yonetici islemleri ----------

    public List<Ilan> ilanlariGetir(OnayDurumu durum) {
        List<Ilan> sonuc = new ArrayList<>();
        for (Ilan i : ilanlar) {
            if (i.getDurum() == durum) sonuc.add(i);
        }
        return sonuc;
    }

    public void ilanOnayla(Ilan ilan) {
        ilan.durumDegistir(OnayDurumu.YAYINDA, "");
    }

    public void ilanReddet(Ilan ilan, String neden) {
        ilan.durumDegistir(OnayDurumu.REDDEDILDI, Dogrulama.metin(neden, "Neden"));
    }

    // Satici, reddedilen ilanini duzeltip yeniden onaya yollar.
    public void tekrarOnayaGonder(Satici satici, Ilan ilan) {
        if (ilan.getSatici() != satici || ilan.getDurum() != OnayDurumu.REDDEDILDI) {
            throw new IllegalArgumentException("Bu ilan onaya gönderilemez.");
        }
        ilan.durumDegistir(OnayDurumu.BEKLIYOR, "");
    }

    // Yoneticinin kendisi listede yoktur, boylece kendini askiya alamaz.
    public List<Kullanici> yonetilenKullanicilar() {
        List<Kullanici> sonuc = new ArrayList<>();
        for (Kullanici k : kullanicilar) {
            if (!(k instanceof Admin)) sonuc.add(k);
        }
        return sonuc;
    }

    public Kullanici yonetilenKullaniciBul(String id) {
        for (Kullanici k : yonetilenKullanicilar()) {
            if (k.getId().equals(id)) return k;
        }
        throw new IllegalArgumentException("Kullanıcı bulunamadı.");
    }

    // En yeni siparis en ustte.
    public List<Siparis> getSiparisler() {
        List<Siparis> sonuc = new ArrayList<>(siparisler);
        Collections.reverse(sonuc);
        return sonuc;
    }

    // Teslim edilen siparislerden sitenin kazandigi komisyon.
    public double kazanilanKomisyon() {
        double toplam = 0;
        for (Siparis s : siparisler) {
            for (AltSiparis a : s.getAltSiparisler()) {
                if (a.getDurum().sonMu()) toplam += a.getKomisyon();
            }
        }
        return toplam;
    }

    public List<Yorum> getYorumlar() { return new ArrayList<>(yorumlar); }
    public List<Soru> getSorular() { return new ArrayList<>(sorular); }

    public void yorumSil(String id) {
        if (!yorumlar.removeIf(y -> y.getId().equals(id))) throw new IllegalArgumentException("Yorum bulunamadı.");
    }

    public void soruSil(String id) {
        if (!sorular.removeIf(s -> s.getId().equals(id))) throw new IllegalArgumentException("Soru bulunamadı.");
    }

    // Silinebilen kayitlarda numara, en buyuk numaranin bir fazlasidir; ayni numara iki kez cikmaz.
    private String yeniYorumNo() {
        int no = 0;
        for (Yorum y : yorumlar) no = Math.max(no, Integer.parseInt(y.getId().substring(1)));
        return "Y" + (no + 1);
    }

    private String yeniSoruNo() {
        int no = 0;
        for (Soru s : sorular) no = Math.max(no, Integer.parseInt(s.getId().substring(1)));
        return "Q" + (no + 1);
    }

    // ---------- Reklamlar ----------

    public List<Reklam> reklamlariGetir(OnayDurumu durum) {
        List<Reklam> sonuc = new ArrayList<>();
        for (Reklam r : reklamlar) {
            if (r.getDurum() == durum) sonuc.add(r);
        }
        return sonuc;
    }

    // Yoneticiyi bekleyen toplam is: ilanlar ve reklam talepleri.
    public int onayBekleyenSayisi() {
        return ilanlariGetir(OnayDurumu.BEKLIYOR).size() + reklamlariGetir(OnayDurumu.BEKLIYOR).size();
    }

    // En yeni talep en ustte.
    public List<Reklam> kullanicininReklamlari(Kullanici k) {
        List<Reklam> sonuc = new ArrayList<>();
        for (Reklam r : reklamlar) {
            if (r.getSahip() == k) sonuc.add(0, r);
        }
        return sonuc;
    }

    // Baskasinin reklami bulunamaz sayilir.
    public Reklam kendiReklaminiBul(Kullanici k, String id) {
        Reklam r = reklamBul(id);
        if (r.getSahip() != k) throw new IllegalArgumentException("Reklam bulunamadı.");
        return r;
    }

    public void reklamOnayla(Reklam r) { r.durumDegistir(OnayDurumu.YAYINDA, ""); }

    public void reklamReddet(Reklam r, String neden) {
        r.durumDegistir(OnayDurumu.REDDEDILDI, Dogrulama.metin(neden, "Neden"));
    }

    // Yayindaki reklamlardan en fazla "adet" tanesi. Fazlasi varsa her sayfada rastgele secilir.
    public List<Reklam> gosterilecekReklamlar(ReklamKonumu konum, int adet) {
        List<Reklam> sonuc = new ArrayList<>();
        for (Reklam r : reklamlar) {
            if (r.getKonum() == konum && r.gorunurMu()) sonuc.add(r);
        }
        if (sonuc.size() > adet) Collections.shuffle(sonuc);
        return sonuc.subList(0, Math.min(adet, sonuc.size()));
    }

    // sahip null ise reklami admin eklemistir ve onay beklemez.
    public void reklamEkle(Kullanici sahip, ReklamKonumu konum, String baslik, String metin, String link, byte[] resim)
            throws IOException {
        // Reklam silinebildigi icin numara, listenin boyundan degil en buyuk numaradan uretilir.
        int no = 0;
        for (Reklam r : reklamlar) no = Math.max(no, Integer.parseInt(r.getId().substring(1)));
        Reklam yeni = new Reklam("R" + (no + 1), konum, Dogrulama.metin(baslik, "Başlık", 60),
                Dogrulama.istegeBagli(metin, "Metin", 150), Dogrulama.link(link), "", true,
                sahip, sahip == null ? OnayDurumu.YAYINDA : OnayDurumu.BEKLIYOR);
        reklamResmiKaydet(yeni, resim);
        reklamlar.add(yeni);
    }

    public void reklamGuncelle(Reklam r, ReklamKonumu konum, String baslik, String metin, String link, byte[] resim)
            throws IOException {
        String yeniBaslik = Dogrulama.metin(baslik, "Başlık", 60);
        String yeniMetin = Dogrulama.istegeBagli(metin, "Metin", 150);
        String yeniLink = Dogrulama.link(link);
        reklamResmiKaydet(r, resim);
        r.guncelle(konum, yeniBaslik, yeniMetin, yeniLink);
    }

    // Gorsel secilmediyse eskisi kalir.
    private void reklamResmiKaydet(Reklam r, byte[] resim) throws IOException {
        if (resim.length == 0) return;
        String ad = r.getId() + "-" + System.currentTimeMillis() + "." + resimTuru(resim);
        dosya.resimYaz(ad, resim);
        r.setResim(ad);
    }

    public void reklamSil(Reklam r) { reklamlar.remove(r); }

    public Reklam reklamBul(String id) {
        for (Reklam r : reklamlar) {
            if (r.getId().equals(id)) return r;
        }
        throw new IllegalArgumentException("Reklam bulunamadı.");
    }

    // ---------- Yorum ve puan ----------

    // Sadece urunu teslim alan musteri, her ilan icin bir kez yorum yapabilir.
    public boolean yorumYapabilirMi(Musteri musteri, Ilan ilan) {
        for (Yorum y : yorumlar) {
            if (y.getMusteri() == musteri && y.getIlan() == ilan) return false;
        }
        for (Siparis s : musterininSiparisleri(musteri)) {
            for (AltSiparis a : s.getAltSiparisler()) {
                if (!a.getDurum().sonMu()) continue;
                for (SiparisKalemi k : a.getKalemler()) {
                    if (k.getIlan() == ilan) return true;
                }
            }
        }
        return false;
    }

    public void yorumYap(Musteri musteri, Ilan ilan, int urunPuani, int saticiPuani, String metin) {
        if (!yorumYapabilirMi(musteri, ilan)) {
            throw new IllegalArgumentException("Sadece teslim aldığın ürünü, bir kez değerlendirebilirsin.");
        }
        yorumlar.add(new Yorum(yeniYorumNo(), musteri, ilan, urunPuani, saticiPuani,
                simdi(), Dogrulama.istegeBagli(metin, "Yorum", 500)));
    }

    public List<Yorum> urununYorumlari(Urun urun) {
        List<Yorum> sonuc = new ArrayList<>();
        for (Yorum y : yorumlar) {
            if (y.getIlan().getUrun() == urun) sonuc.add(0, y);
        }
        return sonuc;
    }

    public PuanOzeti urunPuani(Urun urun) {
        PuanOzeti ozet = new PuanOzeti();
        for (Yorum y : urununYorumlari(urun)) ozet.ekle(y.getUrunPuani());
        return ozet;
    }

    public PuanOzeti saticiPuani(Satici satici) {
        PuanOzeti ozet = new PuanOzeti();
        for (Yorum y : yorumlar) {
            if (y.getIlan().getSatici() == satici) ozet.ekle(y.getSaticiPuani());
        }
        return ozet;
    }

    // ---------- Saticiya soru ----------

    public void soruSor(Musteri musteri, Ilan ilan, String metin) {
        sorular.add(new Soru(yeniSoruNo(), musteri, ilan, simdi(),
                Dogrulama.metin(metin, "Soru", 500), ""));
    }

    public void soruCevapla(Satici satici, String soruId, String cevap) {
        for (Soru s : saticininSorulari(satici)) {
            if (s.getId().equals(soruId)) {
                s.cevapla(Dogrulama.metin(cevap, "Cevap", 500));
                return;
            }
        }
        throw new IllegalArgumentException("Soru bulunamadı.");
    }

    public List<Soru> saticininSorulari(Satici satici) {
        List<Soru> sonuc = new ArrayList<>();
        for (Soru s : sorular) {
            if (s.getIlan().getSatici() == satici) sonuc.add(0, s);
        }
        return sonuc;
    }

    public List<Soru> musterininSorulari(Musteri musteri) {
        List<Soru> sonuc = new ArrayList<>();
        for (Soru s : sorular) {
            if (s.getMusteri() == musteri) sonuc.add(0, s);
        }
        return sonuc;
    }

    // Urun sayfasinda sadece cevaplanmis sorular gorunur.
    public List<Soru> urununCevapliSorulari(Urun urun) {
        List<Soru> sonuc = new ArrayList<>();
        for (Soru s : sorular) {
            if (s.getIlan().getUrun() == urun && s.cevaplandiMi()) sonuc.add(0, s);
        }
        return sonuc;
    }

    // ---------- Numaraya gore bulma ----------

    public Urun urunBul(String id) {
        for (Urun u : urunler) {
            if (u.getId().equals(id)) return u;
        }
        throw new IllegalArgumentException("Ürün bulunamadı.");
    }

    public Ilan ilanBul(String id) {
        for (Ilan i : ilanlar) {
            if (i.getId().equals(id)) return i;
        }
        throw new IllegalArgumentException("İlan bulunamadı.");
    }

    public AltSiparis altSiparisBul(String id) {
        for (Siparis s : siparisler) {
            for (AltSiparis a : s.getAltSiparisler()) {
                if (a.getId().equals(id)) return a;
            }
        }
        throw new IllegalArgumentException("Sipariş bulunamadı.");
    }

    private Siparis siparisBul(String id) {
        for (Siparis s : siparisler) {
            if (s.getId().equals(id)) return s;
        }
        throw new IllegalArgumentException("Sipariş bulunamadı.");
    }

    private Satici saticiBul(String id) {
        for (Kullanici k : kullanicilar) {
            if (k instanceof Satici && k.getId().equals(id)) return (Satici) k;
        }
        throw new IllegalArgumentException("Satıcı bulunamadı.");
    }

    private Musteri musteriBul(String id) {
        for (Kullanici k : kullanicilar) {
            if (k instanceof Musteri && k.getId().equals(id)) return (Musteri) k;
        }
        throw new IllegalArgumentException("Müşteri bulunamadı.");
    }

    private void adminVeOrnekReklamEkle() throws IOException {
        kullanicilar.add(new Admin("A1", "Proje YÖNETİCİSİ", "proje@sgm.com", SifreAraci.ozetle("1234")));
        if (reklamlar.isEmpty()) {
            reklamEkle(null, ReklamKonumu.SOL, "Yeni klavye zamanı", "Mekanik klavye satan mağazaları karşılaştır.",
                    "/urun?id=102", new byte[0]);
            reklamEkle(null, ReklamKonumu.SAG, "Kitap köşesi", "Kitap kategorisindeki ürünlere göz at.",
                    "/?kategori=Kitap", new byte[0]);
        }
    }

    private void ornekVeriEkle() {
        Satici tekno = saticiKaydet("Gökalp ATASEVER", "gokalp@sgm.com", "1234", "TeknoShop");
        Satici mouse = saticiKaydet("Ahmet AYGÜN", "ahmet@sgm.com", "1234", "MouseDünyası");
        Satici ev = saticiKaydet("Eray ÖZDEMİR", "eray@sgm.com", "1234", "Ev ve Yaşam");
        Musteri damla = musteriKaydet("Damla MENGÜŞ", "damla@sgm.com", "1234", "Moda Caddesi No 10, Kadıköy, İstanbul");
        kartOlustur(damla, "Günlük Kart", "1234 5678 9012 3456", "12/30", "123", 10000);

        Urun u = urunEkle("Kablosuz Mouse", "Pinta", "Elektronik",
                "2,4 GHz kablosuz bağlantılı, sessiz tıklamalı mouse. Tek pille çalışır.");
        ilanEkle(u, tekno, 349.90, 25);
        ilanEkle(u, mouse, 329.90, 8);
        u = urunEkle("Mekanik Klavye", "Pinta", "Elektronik",
                "Türkçe Q dizilimli, mavi aydınlatmalı mekanik klavye.");
        ilanEkle(u, tekno, 1299, 10);
        ilanEkle(u, mouse, 1349, 6);
        u = urunEkle("Kulaküstü Kulaklık", "Sesli", "Elektronik",
                "Katlanabilen, mikrofonlu kulaküstü kulaklık.");
        ilanEkle(u, tekno, 899, 14);
        u = urunEkle("Pamuklu Tişört", "Dokuma", "Giyim",
                "Yüzde yüz pamuk, bisiklet yaka, unisex tişört.");
        ilanEkle(u, ev, 249.90, 40);
        u = urunEkle("Kapüşonlu Sweatshirt", "Dokuma", "Giyim",
                "İçi yumuşak dokulu, kanguru cepli sweatshirt.");
        ilanEkle(u, ev, 649, 18);
        u = urunEkle("Seramik Kupa", "Kilden", "Ev",
                "330 ml, el yapımı görünümlü seramik kupa.");
        ilanEkle(u, ev, 129.90, 60);
        ilanEkle(u, tekno, 149.90, 12);
        u = urunEkle("Masa Lambası", "Işıltı", "Ev",
                "Boynu ayarlanabilen, LED ampulle uyumlu masa lambası.");
        ilanEkle(u, ev, 459, 9);
        ilanEkle(u, tekno, 439, 5);
        u = urunEkle("Java ile Programlama", "Kampüs Yayın", "Kitap",
                "Yeni başlayanlar için örneklerle nesne yönelimli programlama.");
        ilanEkle(u, ev, 280, 20);
        ilanEkle(u, tekno, 295, 7);
        for (Ilan i : ilanlar) ilanOnayla(i); // hazir ilanlar onay beklemez
    }
}
