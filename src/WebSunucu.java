import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;
import java.io.IOException;
import java.io.OutputStream;
import java.net.BindException;
import java.net.InetAddress;
import java.net.InetSocketAddress;
import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

// Tarayicidan gelen istekleri karsilar, SGM sinifina isi yaptirir, sayfayi geri yollar.
public class WebSunucu {
    private static final Path WEB = Paths.get("web");
    private static final String CEREZ = "SGM_OTURUM";

    private final SGM sgm;
    private final Sayfalar sayfalar;
    private final AdminSayfalari adminSayfalari;
    private final Map<String, Oturum> oturumlar = new HashMap<>();

    public WebSunucu(SGM sgm) {
        this.sgm = sgm;
        this.sayfalar = new Sayfalar(sgm);
        this.adminSayfalari = new AdminSayfalari(sgm);
    }

    // Sunucuyu baslatir ve adresini dondurur. 8080 doluysa sonraki portlari dener.
    public String baslat() throws IOException {
        for (int port = 8080; port <= 8090; port++) {
            try {
                // Loopback: site sadece bu bilgisayardan acilir.
                HttpServer sunucu = HttpServer.create(
                        new InetSocketAddress(InetAddress.getLoopbackAddress(), port), 0);
                sunucu.createContext("/", this::karsila);
                sunucu.start();
                return "http://localhost:" + port;
            } catch (BindException e) {
                System.out.println("Port " + port + " dolu, sonraki deneniyor.");
            }
        }
        throw new IOException("8080-8090 arasinda bos port yok.");
    }

    private void karsila(HttpExchange b) throws IOException {
        Oturum o = oturumBul(b);
        boolean post = b.getRequestMethod().equals("POST");
        try {
            if (b.getRequestURI().getPath().equals("/stil.css")) {
                gonder(b, 200, "text/css", Files.readAllBytes(WEB.resolve("stil.css")));
                return;
            }
            if (b.getRequestURI().getPath().equals("/form.js")) {
                gonder(b, 200, "text/javascript", Files.readAllBytes(WEB.resolve("form.js")));
                return;
            }
            if (b.getRequestURI().getPath().startsWith("/resim/")) {
                String ad = b.getRequestURI().getPath().substring("/resim/".length());
                byte[] veri = sgm.resimOku(ad);
                b.getResponseHeaders().set("Cache-Control", "max-age=86400");
                gonder(b, 200, "image/" + sgm.resimTuru(veri).replace("jpg", "jpeg"), veri);
                return;
            }
            if (b.getRequestURI().getPath().equals("/favicon.ico")) { // tarayici kendiliginden ister
                b.sendResponseHeaders(404, -1);
                return;
            }
            Istek istek = new Istek(b);
            if (post) {
                String hedef = islemYap(istek, o, b);
                sgm.kaydet(); // her degisiklikten sonra TXT dosyalari guncellenir
                yonlendir(b, hedef);
            } else {
                sayfaGonder(b, 200, sayfaSec(istek, o));
            }
        } catch (IllegalArgumentException e) {
            if (post) { // formda hata varsa mesajla ayni sayfaya don
                o.mesajVer(e.getMessage(), true);
                yonlendir(b, oncekiSayfa(b));
            } else {
                sayfaGonder(b, 404, sayfalar.hataSayfasi(o, e.getMessage()));
            }
        } catch (Exception e) {
            e.printStackTrace();
            sayfaGonder(b, 500, sayfalar.hataSayfasi(o, "Beklenmeyen bir hata oluştu."));
        } finally {
            b.close();
        }
    }

    // GET istekleri: sadece sayfa gosterir.
    private String sayfaSec(Istek i, Oturum o) {
        if (i.getAdres().startsWith("GET /admin")) return adminSayfasi(i, o);
        switch (i.getAdres()) {
            case "GET /": return sayfalar.anaSayfa(o, i.al("q"), i.al("kategori"));
            case "GET /urun": {
                Urun u = sgm.urunBul(i.al("id"));
                if (!sgm.urunYayindaMi(u)) throw new IllegalArgumentException("Bu ürün şu an satışta değil.");
                return sayfalar.urunSayfasi(o, u);
            }
            case "GET /sepet": return sayfalar.sepetSayfasi(o);
            case "GET /giris": return sayfalar.girisSayfasi(o);
            case "GET /kayit": return sayfalar.kayitSayfasi(o);
            case "GET /siparislerim":
                return o.getKullanici() instanceof Musteri
                        ? sayfalar.siparislerim(o, (Musteri) o.getKullanici()) : sayfalar.girisSayfasi(o);
            case "GET /kartlarim":
                return o.getKullanici() instanceof Musteri
                        ? sayfalar.kartlarim(o, (Musteri) o.getKullanici()) : sayfalar.girisSayfasi(o);
            case "GET /reklam-ver":
                if (o.getKullanici() instanceof Admin) return adminSayfalari.reklamlar(o);
                return sayfalar.reklamVer(o);
            case "GET /favorilerim":
                return o.getKullanici() instanceof Musteri
                        ? sayfalar.favorilerim(o, (Musteri) o.getKullanici()) : sayfalar.girisSayfasi(o);
            case "GET /sorularim":
                return o.getKullanici() instanceof Musteri
                        ? sayfalar.sorularim(o, (Musteri) o.getKullanici()) : sayfalar.girisSayfasi(o);
            case "GET /satici":
                return o.getKullanici() instanceof Satici
                        ? sayfalar.saticiPaneli(o, (Satici) o.getKullanici()) : sayfalar.girisSayfasi(o);
            default: throw new IllegalArgumentException("Sayfa bulunamadı");
        }
    }

    // POST istekleri: veriyi degistirir ve gidilecek sayfayi dondurur.
    private String islemYap(Istek i, Oturum o, HttpExchange b) throws IOException {
        if (i.getAdres().startsWith("POST /admin")) return adminIslemi(i, o);
        switch (i.getAdres()) {
            case "POST /giris":
                return girisTamamla(sgm.girisYap(i.al("eposta"), i.alHam("sifre")), o, b);
            case "POST /kayit":
                return girisTamamla(i.al("rol").equals("SATICI")
                        ? sgm.saticiKaydet(i.al("ad"), i.al("eposta"), i.alHam("sifre"), i.al("magaza"))
                        : sgm.musteriKaydet(i.al("ad"), i.al("eposta"), i.alHam("sifre"), i.al("adres")), o, b);
            case "POST /cikis":
                o.setKullanici(null);
                o.getSepet().bosalt();
                return "/";
            case "POST /sepet/ekle": {
                if (!o.alisverisYapabilirMi()) {
                    throw new IllegalArgumentException("Alışveriş için müşteri hesabıyla giriş yap.");
                }
                Ilan ilan = sgm.ilanBul(i.al("ilan"));
                o.getSepet().ekle(ilan, i.alTamSayi("adet"));
                o.mesajVer(ilan.getUrun().getAd() + " sepete eklendi.", false);
                return "/urun?id=" + ilan.getUrun().getId();
            }
            case "POST /sepet/cikar":
                o.getSepet().cikar(sgm.ilanBul(i.al("ilan")));
                return "/sepet";
            case "POST /siparis": {
                if (!(o.getKullanici() instanceof Musteri)) {
                    throw new IllegalArgumentException("Sipariş için müşteri hesabıyla giriş yap.");
                }
                Siparis s = sgm.siparisVer((Musteri) o.getKullanici(), o.getSepet(),
                        odemeSec(i, (Musteri) o.getKullanici()), i.al("adres"));
                o.mesajVer("Siparişin alındı ve " + s.getAltSiparisler().size() + " mağazaya iletildi.", false);
                return "/siparislerim";
            }
            case "POST /kart/olustur": {
                Kart kart = sgm.kartOlustur(musteri(o), i.al("ad"),
                        i.al("numara"), i.al("skt"), i.al("cvv"), i.alFiyat("bakiye"));
                o.mesajVer(kart.getAd() + " oluşturuldu.", false);
                return "/kartlarim";
            }
            case "POST /kart/sil": {
                Kart kart = sgm.kartBul(i.al("kart"), musteri(o));
                kart.sil();
                o.mesajVer(kart.getAd() + " silindi.", false);
                return "/kartlarim";
            }
            case "POST /reklam-ver":
                sgm.reklamEkle(reklamVeren(o), konum(i), i.al("baslik"), i.al("metin"), i.al("link"), i.alDosya("resim"));
                o.mesajVer("Talebin yöneticiye iletildi. Sonucunu bu sayfadan takip edebilirsin.", false);
                return "/reklam-ver";
            case "POST /reklam-ver/guncelle": {
                Reklam r = sgm.kendiReklaminiBul(reklamVeren(o), i.al("reklam"));
                sgm.reklamGuncelle(r, konum(i), i.al("baslik"), i.al("metin"), i.al("link"), i.alDosya("resim"));
                r.durumDegistir(OnayDurumu.BEKLIYOR, ""); // degisen reklam yeniden onay bekler
                o.mesajVer("Reklamın yeniden onaya gönderildi.", false);
                return "/reklam-ver";
            }
            case "POST /reklam-ver/sil":
                sgm.reklamSil(sgm.kendiReklaminiBul(reklamVeren(o), i.al("reklam")));
                o.mesajVer("Reklam silindi.", false);
                return "/reklam-ver";
            case "POST /favori": {
                Urun urun = sgm.urunBul(i.al("urun"));
                boolean eklendi = sgm.favoriDegistir(musteri(o), urun);
                o.mesajVer(urun.getAd() + (eklendi ? " favorilere eklendi." : " favorilerden çıkarıldı."), false);
                return oncekiSayfa(b);
            }
            case "POST /kart/bakiye": {
                Kart kart = sgm.kartBul(i.al("kart"), musteri(o));
                kart.setBakiye(i.alFiyat("bakiye"));
                o.mesajVer(kart.getAd() + " bakiyesi güncellendi.", false);
                return "/kartlarim";
            }
            case "POST /yorum": {
                Ilan ilan = sgm.ilanBul(i.al("ilan"));
                sgm.yorumYap(musteri(o), ilan, i.alTamSayi("urunPuani"), i.alTamSayi("saticiPuani"), i.al("yorum"));
                o.mesajVer("Değerlendirmen kaydedildi, teşekkürler.", false);
                return "/siparislerim";
            }
            case "POST /soru": {
                Ilan ilan = sgm.ilanBul(i.al("ilan"));
                sgm.soruSor(musteri(o), ilan, i.al("soru"));
                o.mesajVer("Sorun " + ilan.getSatici().getMagazaAdi() + " mağazasına iletildi.", false);
                return "/sorularim";
            }
            case "POST /satici/cevap":
                sgm.soruCevapla(satici(o), i.al("soru"), i.al("cevap"));
                o.mesajVer("Cevabın yayınlandı.", false);
                return "/satici";
            case "POST /satici/aciklama":
                sgm.aciklamaDegistir(satici(o), sgm.urunBul(i.al("urun")), i.al("aciklama"));
                o.mesajVer("Açıklama kaydedildi.", false);
                return "/satici";
            case "POST /satici/cek":
                sgm.paraCek(satici(o), i.alFiyat("tutar"));
                o.mesajVer("Para hesabına aktarıldı.", false);
                return "/satici";
            case "POST /satici/ilan":
                sgm.ilanEkle(sgm.urunBul(i.al("urun")), satici(o), i.alFiyat("fiyat"), i.alTamSayi("stok"));
                o.mesajVer("İlanın onaya gönderildi. Yönetici onaylayınca satışa çıkacak.", false);
                return "/satici";
            case "POST /satici/urun": {
                Satici s = satici(o);
                double fiyat = i.alFiyat("fiyat");
                int stok = i.alTamSayi("stok");
                if (fiyat <= 0 || stok < 0) {
                    throw new IllegalArgumentException("Fiyat sıfırdan büyük olmalı, stok negatif olamaz.");
                }
                byte[] resim = i.alDosya("resim");
                if (resim.length > 0) sgm.resimTuru(resim); // gecersizse urun hic eklenmeden dur
                Urun yeni = sgm.urunEkle(i.al("ad"), i.al("marka"), i.al("kategori"), i.al("aciklama"));
                sgm.ilanEkle(yeni, s, fiyat, stok);
                if (resim.length > 0) sgm.resimEkle(s, yeni, resim);
                o.mesajVer("Ürünün onaya gönderildi. Yönetici onaylayınca satışa çıkacak.", false);
                return "/satici";
            }
            case "POST /satici/resim": {
                Urun urun = sgm.urunBul(i.al("urun"));
                sgm.resimEkle(satici(o), urun, i.alDosya("resim"));
                o.mesajVer(urun.getAd() + " fotoğrafı kaydedildi.", false);
                return "/satici";
            }
            case "POST /satici/guncelle": {
                Ilan ilan = sgm.ilanBul(i.al("ilan"));
                if (ilan.getSatici() != satici(o)) throw new IllegalArgumentException("Bu ilan sana ait değil.");
                ilan.guncelle(i.alFiyat("fiyat"), i.alTamSayi("stok"), i.alTamSayi("indirim"));
                o.mesajVer(ilan.getUrun().getAd() + " güncellendi.", false);
                return "/satici";
            }
            case "POST /satici/onaya-gonder":
                sgm.tekrarOnayaGonder(satici(o), sgm.ilanBul(i.al("ilan")));
                o.mesajVer("İlan yeniden onaya gönderildi.", false);
                return "/satici";
            case "POST /satici/durum": {
                AltSiparis alt = sgm.altSiparisBul(i.al("alt"));
                if (alt.getSatici() != satici(o)) throw new IllegalArgumentException("Bu sipariş sana ait değil.");
                alt.durumIlerlet();
                o.mesajVer("Sipariş durumu: " + alt.getDurum().getMetin(), false);
                return "/satici";
            }
            default: throw new IllegalArgumentException("Sayfa bulunamadı");
        }
    }

    // ---------- Yonetim paneli ----------

    private String adminSayfasi(Istek i, Oturum o) {
        if (!(o.getKullanici() instanceof Admin)) return sayfalar.girisSayfasi(o);
        switch (i.getAdres()) {
            case "GET /admin": return adminSayfalari.ozet(o);
            case "GET /admin/ilanlar": return adminSayfalari.ilanlar(o);
            case "GET /admin/kullanicilar": return adminSayfalari.kullanicilar(o);
            case "GET /admin/siparisler": return adminSayfalari.siparisler(o);
            case "GET /admin/yorumlar": return adminSayfalari.yorumlar(o);
            case "GET /admin/reklamlar": return adminSayfalari.reklamlar(o);
            default: throw new IllegalArgumentException("Sayfa bulunamadı");
        }
    }

    // Yetki tek yerde, en basta kontrol edilir: hicbir admin islemi bunu atlayamaz.
    private String adminIslemi(Istek i, Oturum o) throws IOException {
        adminKontrol(o);
        switch (i.getAdres()) {
            case "POST /admin/ilan/onayla": {
                Ilan ilan = sgm.ilanBul(i.al("ilan"));
                sgm.ilanOnayla(ilan);
                o.mesajVer(ilan.getUrun().getAd() + " yayına alındı.", false);
                return "/admin/ilanlar";
            }
            case "POST /admin/ilan/reddet": {
                Ilan ilan = sgm.ilanBul(i.al("ilan"));
                sgm.ilanReddet(ilan, i.al("neden"));
                o.mesajVer(ilan.getUrun().getAd() + " reddedildi, satıcı nedenini görecek.", false);
                return "/admin/ilanlar";
            }
            case "POST /admin/kullanici/askida": {
                Kullanici k = sgm.yonetilenKullaniciBul(i.al("kullanici"));
                k.setAskida(!k.askidaMi());
                o.mesajVer(k.getAd() + (k.askidaMi() ? " askıya alındı." : " yeniden açıldı."), false);
                return "/admin/kullanicilar";
            }
            case "POST /admin/siparis/ilerlet": {
                AltSiparis alt = sgm.altSiparisBul(i.al("alt"));
                alt.durumIlerlet();
                o.mesajVer("Sipariş " + alt.getId() + ": " + alt.getDurum().getMetin(), false);
                return "/admin/siparisler";
            }
            case "POST /admin/yorum/sil":
                sgm.yorumSil(i.al("yorum"));
                o.mesajVer("Yorum silindi.", false);
                return "/admin/yorumlar";
            case "POST /admin/soru/sil":
                sgm.soruSil(i.al("soru"));
                o.mesajVer("Soru silindi.", false);
                return "/admin/yorumlar";
            case "POST /admin/reklam/onayla": {
                Reklam r = sgm.reklamBul(i.al("reklam"));
                sgm.reklamOnayla(r);
                o.mesajVer(r.getBaslik() + " onaylandı.", false);
                return "/admin/reklamlar";
            }
            case "POST /admin/reklam/reddet": {
                Reklam r = sgm.reklamBul(i.al("reklam"));
                sgm.reklamReddet(r, i.al("neden"));
                o.mesajVer(r.getBaslik() + " reddedildi, sahibi nedenini görecek.", false);
                return "/admin/reklamlar";
            }
            case "POST /admin/reklam/ekle":
                sgm.reklamEkle(null, konum(i), i.al("baslik"), i.al("metin"), i.al("link"), i.alDosya("resim"));
                o.mesajVer("Reklam yayına alındı.", false);
                return "/admin/reklamlar";
            case "POST /admin/reklam/guncelle":
                sgm.reklamGuncelle(sgm.reklamBul(i.al("reklam")), konum(i), i.al("baslik"), i.al("metin"),
                        i.al("link"), i.alDosya("resim"));
                o.mesajVer("Reklam güncellendi.", false);
                return "/admin/reklamlar";
            case "POST /admin/reklam/yayin": {
                Reklam r = sgm.reklamBul(i.al("reklam"));
                r.yayinDegistir();
                o.mesajVer(r.getBaslik() + (r.yayindaMi() ? " yayında." : " yayından kaldırıldı."), false);
                return "/admin/reklamlar";
            }
            case "POST /admin/reklam/sil":
                sgm.reklamSil(sgm.reklamBul(i.al("reklam")));
                o.mesajVer("Reklam silindi.", false);
                return "/admin/reklamlar";
            default: throw new IllegalArgumentException("Sayfa bulunamadı");
        }
    }

    // Musteri de satici da reklam verebilir.
    private Kullanici reklamVeren(Oturum o) {
        Kullanici k = o.getKullanici();
        if (k == null || k instanceof Admin) {
            throw new IllegalArgumentException("Reklam vermek için müşteri veya satıcı hesabıyla giriş yap.");
        }
        return k;
    }

    private void adminKontrol(Oturum o) {
        if (!(o.getKullanici() instanceof Admin)) {
            throw new IllegalArgumentException("Bu işlem için admin hesabıyla giriş yap.");
        }
    }

    private ReklamKonumu konum(Istek i) {
        for (ReklamKonumu k : ReklamKonumu.values()) {
            if (k.name().equals(i.al("konum"))) return k;
        }
        throw new IllegalArgumentException("Reklamın yerini seç.");
    }

    // Formdaki secime gore dogru odeme nesnesini olusturur.
    private Odeme odemeSec(Istek i, Musteri m) {
        if (i.al("yontem").equals("KAPIDA")) return new KapidaOdeme();
        if (!i.al("yontem").equals("KART")) throw new IllegalArgumentException("Ödeme yöntemi seç.");
        if (i.al("kart").isEmpty()) throw new IllegalArgumentException("Ödeme yapacağın kartı seç.");
        if (i.al("kart").equals("YENI")) {
            return sgm.tekSeferlikKart(i.al("numara"), i.al("skt"), i.al("cvv"));
        }
        return new KartlaOdeme(sgm.kartBul(i.al("kart"), m));
    }

    private Musteri musteri(Oturum o) {
        if (o.getKullanici() instanceof Musteri) return (Musteri) o.getKullanici();
        throw new IllegalArgumentException("Bu işlem için müşteri hesabıyla giriş yap.");
    }

    private Satici satici(Oturum o) {
        if (o.getKullanici() instanceof Satici) return (Satici) o.getKullanici();
        throw new IllegalArgumentException("Bu işlem için satıcı hesabıyla giriş yap.");
    }

    private String girisTamamla(Kullanici k, Oturum o, HttpExchange b) {
        // Giriste oturum numarasi degisir, eski numara gecersiz olur.
        oturumlar.values().remove(o);
        cerezYaz(b, o);
        o.setKullanici(k);
        o.mesajVer("Hoş geldin, " + k.getAd() + ".", false);
        if (!(k instanceof Musteri)) {
            o.getSepet().bosalt();
            return k instanceof Admin ? "/admin" : "/satici";
        }
        return o.getSepet().bosMu() ? "/" : "/sepet";
    }

    // ---------- Oturum ve cerez ----------

    private Oturum oturumBul(HttpExchange b) {
        String cerezler = b.getRequestHeaders().getFirst("Cookie");
        if (cerezler != null) {
            for (String c : cerezler.split(";")) {
                String[] p = c.trim().split("=", 2);
                if (p.length == 2 && p[0].equals(CEREZ) && oturumlar.containsKey(p[1])) {
                    Oturum o = oturumlar.get(p[1]);
                    // Acik oturumu varken askiya alinan kullanici hemen cikarilir.
                    if (o.getKullanici() != null && o.getKullanici().askidaMi()) {
                        o.setKullanici(null);
                        o.getSepet().bosalt();
                    }
                    return o;
                }
            }
        }
        Oturum yeni = new Oturum();
        cerezYaz(b, yeni);
        return yeni;
    }

    private void cerezYaz(HttpExchange b, Oturum o) {
        String no = UUID.randomUUID().toString();
        oturumlar.put(no, o);
        b.getResponseHeaders().set("Set-Cookie", CEREZ + "=" + no + "; Path=/; HttpOnly; SameSite=Strict");
    }

    // ---------- Cevap gonderme ----------

    private String oncekiSayfa(HttpExchange b) {
        try {
            URI u = URI.create(b.getRequestHeaders().getFirst("Referer"));
            String yol = u.getRawPath().replaceAll("^/+", "/");
            return u.getRawQuery() == null ? yol : yol + "?" + u.getRawQuery();
        } catch (RuntimeException e) {
            return "/";
        }
    }

    private void yonlendir(HttpExchange b, String adres) throws IOException {
        b.getResponseHeaders().set("Location", adres);
        b.sendResponseHeaders(303, -1);
    }

    private void sayfaGonder(HttpExchange b, int kod, String html) throws IOException {
        b.getResponseHeaders().set("Cache-Control", "no-store");
        gonder(b, kod, "text/html", html.getBytes(StandardCharsets.UTF_8));
    }

    private void gonder(HttpExchange b, int kod, String tur, byte[] veri) throws IOException {
        b.getResponseHeaders().set("Content-Type", tur.startsWith("text/") ? tur + "; charset=utf-8" : tur);
        b.getResponseHeaders().set("X-Content-Type-Options", "nosniff");
        b.sendResponseHeaders(kod, veri.length);
        try (OutputStream cikis = b.getResponseBody()) {
            cikis.write(veri);
        }
    }
}
