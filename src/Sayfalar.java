import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

// Tarayiciya gonderilecek HTML sayfalarini hazirlar. Is kurali icermez, sadece gosterir.
public class Sayfalar {
    protected static final Locale TR = Locale.forLanguageTag("tr-TR");
    protected final SGM sgm;

    public Sayfalar(SGM sgm) {
        this.sgm = sgm;
    }

    // ---------- Butun sayfalarin ortak iskeleti ----------

    protected String iskelet(String baslik, Oturum o, String icerik) {
        String sol = reklamAlani(ReklamKonumu.SOL);
        String sag = reklamAlani(ReklamKonumu.SAG);
        if (sol.isEmpty() && sag.isEmpty()) return cerceve(baslik, o, icerik, "", "");
        return cerceve(baslik, o, icerik, "<div class='reklamli'>" + sol, sag + "</div>");
    }

    protected String reklamAlani(ReklamKonumu konum) {
        List<Reklam> reklamlar = sgm.gosterilecekReklamlar(konum, 2);
        if (reklamlar.isEmpty()) return "";
        StringBuilder h = new StringBuilder("<aside class='kenar " + konum.name().toLowerCase(Locale.ROOT)
                + "' aria-label='Reklamlar'>");
        for (Reklam r : reklamlar) h.append(reklamKutusu(r));
        return h.append("</aside>").toString();
    }

    protected String reklamKutusu(Reklam r) {
        String ic = "<small>Reklam</small>"
                + (r.getResim().isEmpty() ? "" : "<img src='/resim/" + guvenli(r.getResim()) + "' alt=''>")
                + "<strong>" + guvenli(r.getBaslik()) + "</strong>"
                + (r.getMetin().isEmpty() ? "" : "<span>" + guvenli(r.getMetin()) + "</span>");
        if (r.getLink().isEmpty()) return "<div class='reklam'>" + ic + "</div>";
        String yeniSekme = r.getLink().startsWith("/") ? "" : " target='_blank' rel='noopener sponsored'";
        return "<a class='reklam' href='" + guvenli(r.getLink()) + "'" + yeniSekme + ">" + ic + "</a>";
    }

    protected String cerceve(String baslik, Oturum o, String icerik, String once, String sonra) {
        Kullanici k = o.getKullanici();
        StringBuilder menu = new StringBuilder();
        if (o.alisverisYapabilirMi()) {
            menu.append("<a href='/sepet'>Sepetim <b class='sayac'>")
                    .append(o.getSepet().toplamAdet()).append("</b></a>");
        }
        if (k == null) {
            menu.append("<a href='/giris'>Giriş yap</a><a href='/kayit'>Kayıt ol</a>");
        } else if (k instanceof Admin) {
            int bekleyen = sgm.onayBekleyenSayisi();
            menu.append("<a href='/admin'>Yönetim paneli")
                    .append(bekleyen == 0 ? "" : " <b class='sayac uyari' title='Onay bekleyen ilan ve reklam'>" + bekleyen + "</b>")
                    .append("</a><form method='post' action='/cikis'><button class='duz'>Çıkış yap</button></form>");
        } else {
            menu.append("<details class='hesap'><summary>").append(k instanceof Satici ? "Mağazam" + uyariSayaci((Satici) k) : "Hesabım")
                    .append("</summary><div>").append(k instanceof Satici
                            ? "<a href='/satici#siparisler'>Gelen siparişler</a><a href='/satici#sorular'>Sorular</a>"
                                + "<a href='/satici#urunler'>Ürünlerim</a><a href='/satici#param'>Param</a>"
                                + "<a href='/reklam-ver'>Reklam ver</a>"
                            : "<a href='/siparislerim'>Siparişlerim</a><a href='/favorilerim'>Favorilerim</a><a href='/kartlarim'>Kartlarım</a>"
                                + "<a href='/sorularim'>Sorularım</a><a href='/reklam-ver'>Reklam ver</a>")
                    .append("<form method='post' action='/cikis'><button class='duz'>Çıkış yap</button></form></div></details>");
        }
        String mesaj = o.mesajiAl();
        String kutu = mesaj == null ? "" : "<p role='status' class='mesaj" + (o.isHata() ? " hata" : "")
                + "'>" + guvenli(mesaj) + "</p>";
        return "<!DOCTYPE html><html lang='tr'><head><meta charset='utf-8'>"
                + "<meta name='viewport' content='width=device-width, initial-scale=1'>"
                + "<title>" + guvenli(baslik) + " | SGM</title><link rel='stylesheet' href='/stil.css'>"
                + "<script src='/form.js' defer></script></head><body>"
                + "<header><div class='orta ust'><a class='logo' href='/'>SGM</a>"
                + "<form class='arama' action='/'><input name='q' aria-label='Ürün ara' "
                + "placeholder='Ürün veya marka ara'><button>Ara</button></form>"
                + "<nav>" + menu + "</nav></div></header>" + once + "<main class='orta'>" + kutu + icerik + "</main>" + sonra
                + (k instanceof Admin ? "" : "<footer><a href='/reklam-ver'>SGM’de reklam ver</a></footer>") + "</body></html>";
    }

    // ---------- Herkese acik sayfalar ----------

    public String anaSayfa(Oturum o, String q, String kategori) {
        StringBuilder h = new StringBuilder("<h1>");
        h.append(q.isEmpty() ? "Mağazaları karşılaştır, uygun olanı seç" : "“" + guvenli(q) + "” için sonuçlar");
        h.append("</h1><div class='kategoriler'>").append(kategoriLinki("Tümü", "", kategori));
        for (String kat : sgm.getKategoriler()) h.append(kategoriLinki(kat, kat, kategori));
        h.append("</div>");

        List<Urun> urunler = sgm.urunAra(q, kategori);
        if (urunler.isEmpty()) {
            h.append("<p class='bos'>Ürün bulunamadı. <a href='/'>Bütün ürünlere bak</a></p>");
        }
        h.append("<div class='izgara'>");
        for (Urun u : urunler) h.append(urunKarti(o, u));
        return iskelet("Ürünler", o, h.append("</div>").toString());
    }

    protected String urunKarti(Oturum o, Urun u) {
        StringBuilder h = new StringBuilder("<div class='kart-kutu'>");
        List<Ilan> ilanlar = sgm.urununIlanlari(u);
        h.append("<a class='kart' href='/urun?id=").append(u.getId()).append("'>").append(resim(u))
                .append("<span class='marka'>").append(guvenli(u.getKategori())).append("</span><strong>")
                .append(guvenli(u.getAd())).append("</strong>").append(yildizlar(sgm.urunPuani(u)));
        if (!ilanlar.isEmpty()) {
            Ilan enUygun = ilanlar.get(0);
            h.append("<span class='alt'>").append(fiyat(enUygun));
            if (!enUygun.indirimdeMi() && indirimliVarMi(ilanlar)) h.append(" <span class='indirim'>İndirimde</span>");
            if (enUygun.azKaldiMi() || enUygun.getStok() == 0) h.append(" ").append(stok(enUygun));
            h.append("</span><span class='soluk'>").append(ilanlar.size()).append(" mağazada</span>");
        } else {
            h.append("<span class='alt soluk'>Şu an satışta değil</span>");
        }
        h.append("</a>");
        return h.append(favoriDugmesi(o, u)).append("</div>").toString();
    }

    // Kalp dugmesi sadece musteriye gorunur.
    protected String favoriDugmesi(Oturum o, Urun u) {
        if (!(o.getKullanici() instanceof Musteri)) return "";
        boolean favori = sgm.favoriMi((Musteri) o.getKullanici(), u);
        String yazi = favori ? "Favorilerden çıkar" : "Favorilere ekle";
        return "<form class='favori' method='post' action='/favori'>" + gizli("urun", u.getId())
                + "<button title='" + yazi + "' aria-label='" + guvenli(u.getAd()) + ": " + yazi + "'"
                + (favori ? " class='dolu'" : "") + "><svg viewBox='0 0 24 24' aria-hidden='true'>"
                + "<path d='M12 20.5C5 15.5 2.5 12 2.5 8.5a5 5 0 0 1 9.5-2.2 5 5 0 0 1 9.5 2.2c0 3.5-2.5 7-9.5 12z'/>"
                + "</svg></button></form>";
    }

    public String favorilerim(Oturum o, Musteri m) {
        StringBuilder h = new StringBuilder("<h1>Favorilerim</h1>");
        List<Urun> favoriler = sgm.favorileri(m);
        if (favoriler.isEmpty()) {
            h.append("<p class='bos'>Henüz favorin yok. Üründeki kalbe basarak ekleyebilirsin. <a href='/'>Ürünlere bak</a></p>");
        }
        h.append("<div class='izgara'>");
        for (Urun u : favoriler) h.append(urunKarti(o, u));
        return iskelet("Favorilerim", o, h.append("</div>").toString());
    }

    protected String kategoriLinki(String ad, String deger, String secili) {
        return "<a" + (deger.equals(secili) ? " class='secili'" : "") + " href='/?kategori="
                + Istek.urlKodla(deger) + "'>" + guvenli(ad) + "</a>";
    }

    public String urunSayfasi(Oturum o, Urun u) {
        boolean musteri = o.getKullanici() instanceof Musteri;
        StringBuilder h = new StringBuilder("<div class='urun'><div class='kart-kutu'>").append(resim(u))
                .append(favoriDugmesi(o, u)).append("</div><div><span class='marka'>")
                .append(guvenli(u.getKategori())).append("</span><h1>").append(guvenli(u.getAd())).append("</h1>")
                .append(yildizlar(sgm.urunPuani(u)));
        if (!u.getAciklama().isEmpty()) h.append("<p>").append(guvenli(u.getAciklama())).append("</p>");
        h.append("<p class='soluk'>Marka: ").append(guvenli(u.getMarka()))
                .append("</p><h2>Bu ürünü satan mağazalar</h2><ul class='saticilar'>");
        boolean ilk = true;
        for (Ilan i : sgm.urununIlanlari(u)) {
            h.append("<li><div><strong>").append(guvenli(i.getSatici().getMagazaAdi())).append("</strong>");
            if (i.getStok() > 0 && ilk) {
                h.append(" <span class='etiket'>En uygun</span>");
                ilk = false;
            }
            h.append("<br>").append(yildizlar(sgm.saticiPuani(i.getSatici()))).append(stok(i)).append("</div>").append(fiyat(i));
            if (i.getStok() > 0 && o.alisverisYapabilirMi()) {
                h.append("<form method='post' action='/sepet/ekle'>").append(gizli("ilan", i.getId()))
                        .append("<label class='yan'>Adet <input type='number' name='adet' value='1' min='1' max='")
                        .append(i.getStok()).append("'></label><button>Sepete ekle</button></form>");
            }
            if (musteri) {
                h.append("<details class='soru'><summary>Satıcıya soru sor</summary><form method='post' action='/soru'>")
                        .append(gizli("ilan", i.getId())).append(uzunAlan("Sorun", "soru", "", true))
                        .append("<button>Soruyu gönder</button></form></details>");
            }
            h.append("</li>");
        }
        h.append("</ul>");
        if (o.getKullanici() == null) {
            h.append("<p class='soluk'>Satıcıya soru sormak için <a href='/giris'>giriş yap</a>.</p>");
        }
        h.append("</div></div><div class='iki'><section class='kutu'><h2>Yorumlar</h2>");
        List<Yorum> yorumlar = sgm.urununYorumlari(u);
        if (yorumlar.isEmpty()) h.append("<p class='soluk'>Henüz yorum yok. Ürünü teslim alan müşteriler yorum yapabilir.</p>");
        for (Yorum y : yorumlar) {
            h.append("<div class='parca'><div class='baslik'><strong>").append(kisaAd(y.getMusteri())).append("</strong>")
                    .append(yildiz(y.getUrunPuani())).append("</div>");
            if (!y.getMetin().isEmpty()) h.append("<p>").append(guvenli(y.getMetin())).append("</p>");
            h.append("<span class='soluk'>").append(y.getTarih()).append(", satıcı: ")
                    .append(guvenli(y.getIlan().getSatici().getMagazaAdi())).append("</span></div>");
        }
        h.append("</section><section class='kutu'><h2>Sorular ve cevaplar</h2>");
        List<Soru> sorular = sgm.urununCevapliSorulari(u);
        if (sorular.isEmpty()) h.append("<p class='soluk'>Henüz cevaplanmış soru yok.</p>");
        for (Soru s : sorular) h.append(soruKutusu(s, kisaAd(s.getMusteri())));
        return iskelet(u.getAd(), o, h.append("</section></div>").toString());
    }

    protected String soruKutusu(Soru s, String soran) {
        return "<div class='parca'><strong>" + guvenli(s.getSoru()) + "</strong><br><span class='soluk'>" + soran + ", "
                + s.getTarih() + "</span>" + (s.cevaplandiMi() ? "<p class='cevap'><b>"
                + guvenli(s.getIlan().getSatici().getMagazaAdi()) + ":</b> " + guvenli(s.getCevap()) + "</p>" : "") + "</div>";
    }

    public String girisSayfasi(Oturum o) {
        return iskelet("Giriş yap", o, "<div class='kutu dar'><h1>Giriş yap</h1><form method='post' action='/giris'>"
                + alan("E-posta", "eposta", "email", "") + alan("Şifre", "sifre", "password", "")
                + "<button>Giriş yap</button></form><p>Hesabın yok mu? <a href='/kayit'>Kayıt ol</a></p></div>");
    }

    public String kayitSayfasi(Oturum o) {
        String ortak = "<label>Ad soyad <input name='ad' required maxlength='60' "
                + "pattern=' *\\p{L}+([ &#39;\\-]+\\p{L}+)+ *' title='Ad ve soyad, sadece harf. Örnek: Gökalp ATASEVER'></label>"
                + alan("E-posta", "eposta", "email", "")
                + alan("Şifre (en az 4 karakter)", "sifre", "password", "");
        return iskelet("Kayıt ol", o, "<h1>Kayıt ol</h1><div class='iki'>"
                + "<form class='kutu' method='post' action='/kayit'><h2>Müşteri hesabı</h2>" + gizli("rol", "MUSTERI")
                + ortak + alan("Teslimat adresi", "adres", "text", "") + "<button>Müşteri olarak kayıt ol</button></form>"
                + "<form class='kutu' method='post' action='/kayit'><h2>Satıcı hesabı</h2>" + gizli("rol", "SATICI")
                + ortak + alan("Mağaza adı", "magaza", "text", "") + "<button>Mağaza aç</button></form></div>");
    }

    // ---------- Musteri sayfalari ----------

    public String sepetSayfasi(Oturum o) {
        Sepet sepet = o.getSepet();
        if (sepet.bosMu()) {
            return iskelet("Sepetim", o, "<h1>Sepetim</h1><p class='bos'>Sepetin boş. <a href='/'>Ürünlere bak</a></p>");
        }
        // Ayni magazanin urunlerini bir arada goster.
        Map<Satici, StringBuilder> gruplar = new LinkedHashMap<>();
        for (Map.Entry<Ilan, Integer> k : sepet.getKalemler().entrySet()) {
            Ilan i = k.getKey();
            if (!gruplar.containsKey(i.getSatici())) gruplar.put(i.getSatici(), new StringBuilder());
            gruplar.get(i.getSatici()).append("<li><span>").append(guvenli(i.getUrun().getAd())).append(" × ")
                    .append(k.getValue()).append("</span><span>").append(para(i.getFiyat() * k.getValue()))
                    .append("</span><form method='post' action='/sepet/cikar'>").append(gizli("ilan", i.getId()))
                    .append("<button class='duz'>Çıkar</button></form></li>");
        }
        StringBuilder h = new StringBuilder("<h1>Sepetim</h1><div class='iki genis'><div>");
        for (Map.Entry<Satici, StringBuilder> g : gruplar.entrySet()) {
            h.append("<section class='kutu'><h2>").append(guvenli(g.getKey().getMagazaAdi()))
                    .append("</h2><ul class='satirlar'>").append(g.getValue()).append("</ul></section>");
        }
        h.append("</div><section class='kutu'><h2>Sipariş özeti</h2><p class='fiyat'>")
                .append(para(sepet.toplamTutar())).append("</p><p class='soluk'>")
                .append(gruplar.size()).append(" mağazadan gönderilecek</p>");
        if (o.getKullanici() instanceof Musteri) {
            Musteri m = (Musteri) o.getKullanici();
            h.append("<form method='post' action='/siparis'>")
                    .append(alan("Teslimat adresi", "adres", "text", m.getAdres()))
                    .append("<fieldset><legend>Ödeme yöntemi</legend>")
                    .append(odemeSecenekleri(m, sepet.toplamTutar()))
                    .append("</fieldset><button>Siparişi ver</button></form>");
        } else {
            h.append("<a class='dugme' href='/giris'>Sipariş vermek için giriş yap</a>");
        }
        return iskelet("Sepetim", o, h.append("</section></div>").toString());
    }

    // Once yontem secilir, "Kart" secilince altinda kartlar acilir (stil.css icindeki .kart-secimi).
    protected String odemeSecenekleri(Musteri m, double tutar) {
        Odeme kapida = new KapidaOdeme();
        StringBuilder h = new StringBuilder("<div id='odeme'>")
                .append(secenek("yontem", "KART", "Kartla ödeme", "Kayıtlı kartın veya başka bir kart", true))
                .append("<div class='kart-secimi'>");
        for (Kart k : sgm.musterininKartlari(m)) {
            boolean yeterli = k.yeterliMi(tutar);
            h.append(secenek("kart", k.getId(), new KartlaOdeme(k).getAd(),
                    "Bakiye: " + para(k.getBakiye()) + (yeterli ? "" : ", yetersiz"), yeterli));
        }
        return h.append(secenek("kart", "YENI", "Kayıtlı olmayan kart", "Simülasyon, kart kaydedilmez", true))
                .append("<div class='yeni-kart'>").append(kartAlanlari(false)).append("</div>")
                .append("<p><a href='/kartlarim'>Kart ekle veya bakiye değiştir</a></p></div>")
                .append(secenek("yontem", kapida.getKod(), kapida.getAd(),
                        "+" + para(kapida.getEkUcret()) + " hizmet bedeli", true))
                .append("</div>").toString();
    }

    protected String secenek(String ad, String deger, String baslik, String aciklama, boolean acik) {
        return "<label class='secenek'><input type='radio' name='" + ad + "' value='" + deger + "'"
                + (ad.equals("yontem") ? " required" : "") + (acik ? "" : " disabled") + "><span>" + guvenli(baslik)
                + "<br><span class='soluk'>" + aciklama + "</span></span></label>";
    }

    // autocomplete kapali: tarayici gercek kartini onermesin.
    protected String kartAlanlari(boolean zorunlu) {
        String son = (zorunlu ? " required" : "") + " autocomplete='off' inputmode='numeric'></label>";
        return "<p class='soluk'>Bu bir demo. Gerçek kartını yazma, 16 haneli bir numara uydur.</p>"
                + "<label>Kart numarası <input name='numara' maxlength='19' placeholder='0000 0000 0000 0000' "
                + "pattern='[0-9]{4} ?[0-9]{4} ?[0-9]{4} ?[0-9]{4}' title='16 haneli numara'" + son
                + "<div class='iki dar-ara'><label>SKT <input name='skt' maxlength='5' placeholder='AA/YY' "
                + "pattern='(0[1-9]|1[0-2])/[0-9]{2}' title='AA/YY, örnek: 08/29'" + son
                + "<label>CVV <input name='cvv' maxlength='3' placeholder='000' pattern='[0-9]{3}' title='3 haneli kod'"
                + son + "</div>";
    }

    public String kartlarim(Oturum o, Musteri m) {
        StringBuilder h = new StringBuilder("<h1>Kartlarım</h1><p class='soluk'>Bunlar demo kartlardır. Numarayı ve bütçeyi sen belirlersin. "
                + "Numaranın sadece son dört hanesi saklanır, CVV hiç saklanmaz.</p><div class='kartlar'>");
        for (Kart k : sgm.musterininKartlari(m)) {
            h.append("<section class='kutu'><div class='banka'><strong>").append(guvenli(k.getAd()))
                    .append("</strong><span class='numara'>").append(k.getNumara().replace('*', '•'))
                    .append("</span><span class='baslik'><span>").append(guvenli(m.getAd())).append("</span><span>SKT ")
                    .append(k.getSkt()).append("</span></span></div><p>Bakiye: <span class='fiyat'>")
                    .append(para(k.getBakiye())).append("</span></p><form method='post' action='/kart/bakiye'>")
                    .append(gizli("kart", k.getId())).append(tutarAlani("Yeni bakiye (TL)", "bakiye", k.getBakiye()))
                    .append("<button>Bakiyeyi güncelle</button></form><form method='post' action='/kart/sil' data-onay='")
                    .append(guvenli(k.getAd())).append(" silinsin mi? Bu işlem geri alınamaz.'>").append(gizli("kart", k.getId()))
                    .append("<button class='duz tehlike'>Kartı sil</button></form></section>");
        }
        h.append("<form class='kutu' method='post' action='/kart/olustur'><h2>Yeni kart ekle</h2>")
                .append(alan("Kart adı", "ad", "text", "")).append(kartAlanlari(true)).append(alan("Bütçe (TL)", "bakiye", "text", ""))
                .append("<button>Kartı ekle</button></form></div>");
        return iskelet("Kartlarım", o, h.toString());
    }

    public String siparislerim(Oturum o, Musteri m) {
        StringBuilder h = new StringBuilder("<h1>Siparişlerim</h1>");
        List<Siparis> siparisler = sgm.musterininSiparisleri(m);
        if (siparisler.isEmpty()) h.append("<p class='bos'>Henüz siparişin yok. <a href='/'>Ürünlere bak</a></p>");
        for (Siparis s : siparisler) {
            h.append("<section class='kutu'><div class='baslik'><h2>Sipariş ").append(s.getId())
                    .append("</h2><span class='fiyat'>").append(para(s.getToplam())).append("</span></div><p class='soluk'>")
                    .append(s.getTarih()).append(", ").append(s.getOdeme().getAd()).append("<br>")
                    .append(guvenli(s.getAdres())).append("</p>");
            for (AltSiparis a : s.getAltSiparisler()) {
                h.append("<div class='parca'><div class='baslik'><strong>")
                        .append(guvenli(a.getSatici().getMagazaAdi())).append("</strong>").append(durum(a))
                        .append("</div>").append(kalemListesi(a));
                for (SiparisKalemi k : a.getKalemler()) {
                    if (a.getDurum().sonMu() && sgm.yorumYapabilirMi(m, k.getIlan())) h.append(yorumFormu(k.getIlan()));
                }
                h.append("</div>");
            }
            h.append("</section>");
        }
        return iskelet("Siparişlerim", o, h.toString());
    }

    protected String yorumFormu(Ilan i) {
        return "<details><summary>" + guvenli(i.getUrun().getAd()) + " için puan ve yorum ver</summary>"
                + "<form class='yorum' method='post' action='/yorum'>" + gizli("ilan", i.getId())
                + yildizSecici("Ürün puanı", "urunPuani")
                + yildizSecici(guvenli(i.getSatici().getMagazaAdi()) + " puanı", "saticiPuani")
                + uzunAlan("Yorumun (isteğe bağlı)", "yorum", "", false) + "<button>Değerlendirmeyi gönder</button></form></details>";
    }

    protected String yildizSecici(String etiket, String ad) {
        StringBuilder h = new StringBuilder("<fieldset class='yildiz-sec'><legend>").append(etiket).append("</legend>");
        for (int p = 1; p <= 5; p++) {
            h.append("<label title='").append(p).append(" yıldız'><input type='radio' name='").append(ad).append("' value='")
                    .append(p).append("' aria-label='").append(p).append(" yıldız' required>★</label>");
        }
        return h.append("</fieldset>").toString();
    }

    public String sorularim(Oturum o, Musteri m) {
        StringBuilder h = new StringBuilder("<h1>Sorularım</h1>");
        List<Soru> sorular = sgm.musterininSorulari(m);
        if (sorular.isEmpty()) {
            h.append("<p class='bos'>Henüz soru sormadın. Ürün sayfasında mağazanın altındaki “Satıcıya soru sor” ile sorabilirsin.</p>");
        }
        for (Soru s : sorular) {
            h.append("<section class='kutu'><div class='baslik'><a href='/urun?id=").append(s.getIlan().getUrun().getId())
                    .append("'>").append(guvenli(s.getIlan().getUrun().getAd())).append("</a><span class='soluk'>")
                    .append(guvenli(s.getIlan().getSatici().getMagazaAdi())).append(s.cevaplandiMi() ? "" : ", cevap bekleniyor")
                    .append("</span></div>").append(soruKutusu(s, "Sen")).append("</section>");
        }
        return iskelet("Sorularım", o, h.toString());
    }

    // ---------- Satici paneli ----------

    // Yayindaki ilanda bir sey yazmaz, digerlerinde durumu ve ret nedenini gosterir.
    protected String onayBilgisi(Ilan i) {
        if (i.getDurum() == OnayDurumu.YAYINDA) return "";
        if (i.getDurum() == OnayDurumu.BEKLIYOR) return "<br><span class='durum d0'>Onay bekliyor</span>";
        return "<br><span class='az'>Reddedildi: " + guvenli(i.getRedNedeni()) + "</span>";
    }

    // Ust menude her sayfada gorunen kucuk sayi.
    protected String uyariSayaci(Satici satici) {
        int sayi = sgm.stokUyarilari(satici).size();
        return sayi == 0 ? "" : " <b class='sayac uyari' title='Stoğu azalan ürün'>" + sayi + "</b>";
    }

    protected String stokUyarisi(Satici satici) {
        List<Ilan> azalanlar = sgm.stokUyarilari(satici);
        if (azalanlar.isEmpty()) return "";
        StringBuilder h = new StringBuilder("<section class='kutu stok-uyari' role='status'><h2>Stok uyarısı: ")
                .append(azalanlar.size()).append(" üründe stok 5 veya daha az</h2><ul class='satirlar'>");
        for (Ilan i : azalanlar) {
            h.append("<li><span>").append(guvenli(i.getUrun().getAd())).append("</span><span class='az'>")
                    .append(i.getStokYazisi()).append("</span></li>");
        }
        return h.append("</ul><a href='#urunler'>Stokları güncelle</a></section>").toString();
    }

    protected String paraBolumu(Satici satici) {
        List<ParaCekme> cekimler = sgm.saticininCekimleri(satici);
        double hesapta = 0;
        StringBuilder gecmis = new StringBuilder();
        for (ParaCekme c : cekimler) {
            hesapta += c.getTutar();
            gecmis.append("<li><span>").append(c.getTarih()).append("</span><span>")
                    .append(para(c.getTutar())).append("</span></li>");
        }
        StringBuilder h = new StringBuilder("<section class='kutu' id='param'><h2>Param</h2><div class='iki'><div><p>SGM bakiyesi<br><span class='fiyat'>")
                .append(para(satici.getBakiye())).append("</span></p><p>Kendi hesabım (demo)<br><span class='fiyat'>")
                .append(para(hesapta)).append("</span></p></div><div>");
        if (satici.getBakiye() > 0) {
            h.append("<form method='post' action='/satici/cek'>")
                    .append(tutarAlani("Çekilecek tutar (TL)", "tutar", satici.getBakiye()))
                    .append("<button>Hesabıma çek</button></form>");
        } else {
            h.append("<p class='soluk'>Çekilecek para yok. Siparişler teslim edildikçe bakiyen artar.</p>");
        }
        h.append("</div></div>");
        if (!cekimler.isEmpty()) {
            h.append("<details><summary>Para çekme geçmişi (").append(cekimler.size())
                    .append(")</summary><ul class='satirlar'>").append(gecmis).append("</ul></details>");
        }
        return h.append("</section>").toString();
    }

    public String saticiPaneli(Oturum o, Satici satici) {
        StringBuilder h = new StringBuilder("<div class='baslik'><h1>").append(guvenli(satici.getMagazaAdi()))
                .append("</h1><p>").append(yildizlar(sgm.saticiPuani(satici))).append("</p></div>")
                .append(stokUyarisi(satici)).append(paraBolumu(satici));

        h.append("<section class='kutu' id='siparisler'><h2>Gelen siparişler</h2>");
        List<AltSiparis> gelenler = sgm.saticininSiparisleri(satici);
        if (gelenler.isEmpty()) h.append("<p class='soluk'>Henüz sipariş gelmedi.</p>");
        for (AltSiparis a : gelenler) {
            h.append("<div class='parca'><div class='baslik'><strong>Sipariş ").append(a.getId()).append("</strong>")
                    .append(durum(a)).append("</div><p class='soluk'>")
                    .append(guvenli(a.getSiparis().getMusteri().getAd())).append(", ")
                    .append(guvenli(a.getSiparis().getAdres())).append("</p>").append(kalemListesi(a))
                    .append("<div class='baslik'><span>Komisyon: ").append(para(a.getKomisyon()))
                    .append(", sana kalan: <strong>").append(para(a.getSaticiyaKalan())).append("</strong></span>");
            if (!a.getDurum().sonMu()) {
                h.append("<form method='post' action='/satici/durum'>").append(gizli("alt", a.getId()))
                        .append("<button>").append(a.getDurum() == SiparisDurumu.HAZIRLANIYOR
                                ? "Kargoya ver" : "Teslim edildi yap").append("</button></form>");
            }
            h.append("</div></div>");
        }

        h.append("</section><section class='kutu' id='sorular'><h2>Müşteri soruları</h2>");
        List<Soru> sorular = sgm.saticininSorulari(satici);
        if (sorular.isEmpty()) h.append("<p class='soluk'>Henüz soru gelmedi.</p>");
        for (Soru s : sorular) {
            h.append("<div class='parca'><a href='/urun?id=").append(s.getIlan().getUrun().getId()).append("'>")
                    .append(guvenli(s.getIlan().getUrun().getAd())).append("</a>").append(soruKutusu(s, kisaAd(s.getMusteri())));
            if (!s.cevaplandiMi()) {
                h.append("<form method='post' action='/satici/cevap'>").append(gizli("soru", s.getId()))
                        .append(uzunAlan("Cevabın", "cevap", "", true)).append("<button>Cevapla</button></form>");
            }
            h.append("</div>");
        }

        h.append("</section><section class='kutu' id='urunler'><h2>Ürünlerim</h2>");
        List<Ilan> ilanlar = sgm.saticininIlanlari(satici);
        if (ilanlar.isEmpty()) h.append("<p class='soluk'>Aşağıdan ilk ürününü ekle.</p>");
        h.append("<ul class='satirlar'>");
        StringBuilder secenekler = new StringBuilder();
        for (Ilan i : ilanlar) {
            h.append("<li>").append(resim(i.getUrun())).append("<span class='ad'>").append(guvenli(i.getUrun().getAd()))
                    .append(i.indirimdeMi() ? " <span class='indirim'>%" + i.getIndirim() + " indirimde</span>" : "")
                    .append(i.stokUyarisiVarMi() ? " <span class='az'>" + i.getStokYazisi() + "</span>" : "")
                    .append(onayBilgisi(i)).append("</span><form class='satirici' method='post' action='/satici/guncelle'>")
                    .append(gizli("ilan", i.getId()))
                    .append("<label>Fiyat <input name='fiyat' inputmode='decimal' value='")
                    .append(String.format(TR, "%.2f", i.getListeFiyati()))
                    .append("'></label><label>Stok <input type='number' min='0' name='stok' value='").append(i.getStok())
                    .append("'></label><label>İndirim % <input class='kisa' type='number' min='0' max='90' name='indirim' value='")
                    .append(i.getIndirim()).append("'></label><button>Güncelle</button></form>");
            if (i.getDurum() == OnayDurumu.REDDEDILDI) {
                h.append("<form method='post' action='/satici/onaya-gonder'>").append(gizli("ilan", i.getId()))
                        .append("<button class='ikincil'>Tekrar onaya gönder</button></form>");
            }
            boolean sahibi = sgm.urunSahibiMi(satici, i.getUrun());
            boolean resimAcik = sgm.resimDegistirebilirMi(satici, i.getUrun());
            if (resimAcik) h.append("<details class='foto'><summary>").append(sahibi ? "Fotoğraf ve açıklama" : "Fotoğraf").append("</summary>");
            if (resimAcik) {
                h.append("<form class='satirici' method='post' enctype='multipart/form-data' action='/satici/resim'>")
                        .append(gizli("urun", i.getUrun().getId())).append(dosyaSecici(true))
                        .append("<button class='ikincil'>")
                        .append(i.getUrun().resimVarMi() ? "Fotoğrafı değiştir" : "Fotoğraf ekle").append("</button></form>");
                if (sahibi) {
                    h.append("<form method='post' action='/satici/aciklama'>").append(gizli("urun", i.getUrun().getId()))
                            .append(uzunAlan("Açıklama", "aciklama", i.getUrun().getAciklama(), false))
                            .append("<button class='ikincil'>Açıklamayı kaydet</button></form>");
                }
                h.append("</details>");
            }
            h.append("</li>");
        }
        for (Urun u : sgm.urunAra("", "")) {
            boolean satiyor = false;
            for (Ilan i : ilanlar) if (i.getUrun() == u) satiyor = true;
            if (!satiyor) {
                secenekler.append("<option value='").append(u.getId()).append("'>").append(guvenli(u.getAd()))
                        .append(" (").append(guvenli(u.getKategori())).append(")</option>");
            }
        }
        String fiyatStok = alan("Fiyat (TL)", "fiyat", "text", "") + alan("Stok", "stok", "number", "");
        h.append("</ul></section><div class='iki'>");
        if (secenekler.length() > 0) {
            h.append("<form class='kutu' method='post' action='/satici/ilan'><h2>Sitedeki bir ürünü sat</h2>")
                    .append("<label>Ürün <select name='urun'>").append(secenekler).append("</select></label>")
                    .append(fiyatStok).append("<button>Onaya gönder</button></form>");
        }
        h.append("<form class='kutu' method='post' enctype='multipart/form-data' action='/satici/urun'><h2>Yeni ürün ekle</h2>")
                .append(alan("Ürün adı", "ad", "text", "")).append(alan("Marka", "marka", "text", ""))
                .append("<label>Kategori <select name='kategori'><option>Elektronik<option>Giyim<option>Ev<option>Kitap")
                .append("<option>Diğer</select></label>").append(uzunAlan("Açıklama (isteğe bağlı)", "aciklama", "", false)).append(fiyatStok)
                .append("<label>Fotoğraf (isteğe bağlı) ").append(dosyaSecici(false)).append("</label><button>Onaya gönder</button></form></div>");
        return iskelet("Mağazam", o, h.toString());
    }

    // r null ise bos form (yeni reklam), degilse dolu form (duzenleme).
    protected String reklamAlanlari(Reklam r) {
        StringBuilder h = new StringBuilder("<label>Yer <select name='konum'>");
        for (ReklamKonumu k : ReklamKonumu.values()) {
            h.append("<option value='").append(k.name()).append(r != null && r.getKonum() == k ? "' selected>" : "'>")
                    .append(k.getMetin()).append("</option>");
        }
        return h.append("</select></label><label>Başlık <input name='baslik' maxlength='60' required value='")
                .append(r == null ? "" : guvenli(r.getBaslik()))
                .append("'></label><label>Metin (isteğe bağlı) <textarea name='metin' rows='2' maxlength='150'>")
                .append(r == null ? "" : guvenli(r.getMetin()))
                .append("</textarea></label><label>Link (isteğe bağlı) <input name='link' maxlength='300' "
                        + "placeholder='/urun?id=101 veya https://...' value='")
                .append(r == null ? "" : guvenli(r.getLink())).append("'></label><label>")
                .append(r == null || r.getResim().isEmpty() ? "Görsel (isteğe bağlı) " : "Yeni görsel (seçmezsen eskisi kalır) ")
                .append(dosyaSecici(false)).append("</label>").toString();
    }

    protected String talepDurumu(Reklam r) {
        if (r.getDurum() == OnayDurumu.REDDEDILDI) {
            return "<span class='az'>Reddedildi: " + guvenli(r.getRedNedeni()) + "</span>";
        }
        if (r.getDurum() == OnayDurumu.YAYINDA && !r.yayindaMi()) return "<span class='durum d0'>Yayını durduruldu</span>";
        return "<span class='durum " + (r.gorunurMu() ? "d2" : "d0") + "'>" + r.getDurum().getMetin() + "</span>";
    }

    // ---------- Reklam verme ----------

    public String reklamVer(Oturum o) {
        StringBuilder h = new StringBuilder("<h1>SGM’de reklam ver</h1><p>Reklamın sayfanın kenarında görünür. "
                + "Formu doldur, yönetici onaylayınca reklamın yayına girer.</p>");
        Kullanici k = o.getKullanici();
        if (k == null) {
            return iskelet("Reklam ver", o, h.append("<p class='bos'>Talep oluşturmak ve sonucunu görebilmek için "
                    + "<a href='/giris'>giriş yap</a> veya <a href='/kayit'>kayıt ol</a>.</p>").toString());
        }
        h.append("<div class='iki genis'><section class='kutu'><h2>Taleplerim</h2>");
        List<Reklam> talepler = sgm.kullanicininReklamlari(k);
        if (talepler.isEmpty()) h.append("<p class='soluk'>Henüz talebin yok.</p>");
        for (Reklam r : talepler) {
            h.append("<div class='parca reklam-satiri'>").append(reklamKutusu(r)).append("<div><p>").append(r.getKonum().getMetin())
                    .append(" ").append(talepDurumu(r)).append("</p><form method='post' action='/reklam-ver/sil' data-onay='")
                    .append(guvenli(r.getBaslik())).append(" silinsin mi? Bu işlem geri alınamaz.'>").append(gizli("reklam", r.getId()))
                    .append("<button class='duz tehlike'>Sil</button></form><details><summary>Düzenle</summary>")
                    .append("<p class='soluk'>Kaydedince reklam yeniden onaya gider.</p>")
                    .append("<form method='post' enctype='multipart/form-data' action='/reklam-ver/guncelle'>")
                    .append(gizli("reklam", r.getId())).append(reklamAlanlari(r))
                    .append("<button>Onaya gönder</button></form></details></div></div>");
        }
        return iskelet("Reklam ver", o, h.append("</section><form class='kutu' method='post' enctype='multipart/form-data' ")
                .append("action='/reklam-ver'><h2>Yeni talep</h2>").append(reklamAlanlari(null))
                .append("<button>Talebi gönder</button></form></div>").toString());
    }

    public String hataSayfasi(Oturum o, String mesaj) {
        return iskelet("Hata", o, "<h1>" + guvenli(mesaj) + "</h1><p><a href='/'>Ana sayfaya dön</a></p>");
    }

    // ---------- Kucuk yardimcilar ----------

    protected String kalemListesi(AltSiparis a) {
        StringBuilder h = new StringBuilder("<ul class='satirlar'>");
        for (SiparisKalemi k : a.getKalemler()) {
            h.append("<li><span>").append(guvenli(k.getIlan().getUrun().getAd())).append(" × ").append(k.getAdet())
                    .append("</span><span>").append(para(k.getTutar())).append("</span></li>");
        }
        return h.append("</ul>").toString();
    }

    protected String durum(AltSiparis a) {
        return "<span class='durum d" + a.getDurum().ordinal() + "'>" + a.getDurum().getMetin() + "</span>";
    }

    protected String alan(String etiket, String ad, String tur, String deger) {
        return "<label>" + etiket + " <input type='" + tur + "' name='" + ad + "' value='" + guvenli(deger)
                + "' required" + (tur.equals("number") ? " min='0'" : "") + "></label>";
    }

    protected String dosyaSecici(boolean zorunlu) {
        return "<input type='file' name='resim' aria-label='Fotoğraf' accept='image/jpeg,image/png,image/webp'"
                + (zorunlu ? " required" : "") + ">";
    }

    protected String tutarAlani(String etiket, String ad, double tutar) {
        return alan(etiket, ad, "text", String.format(TR, "%.2f", tutar));
    }

    protected String uzunAlan(String etiket, String ad, String deger, boolean zorunlu) {
        return "<label>" + etiket + " <textarea name='" + ad + "' rows='3' maxlength='500'" + (zorunlu ? " required" : "")
                + ">" + guvenli(deger) + "</textarea></label>";
    }

    // Indirim varsa eski fiyat ustu cizili gorunur.
    protected String fiyat(Ilan i) {
        String net = "<span class='fiyat'>" + para(i.getFiyat()) + "</span>";
        if (!i.indirimdeMi()) return net;
        return "<span class='fiyatlar'><span class='indirim'>%" + i.getIndirim() + " indirimde</span> <s class='soluk'>"
                + para(i.getListeFiyati()) + "</s> " + net + "</span>";
    }

    private boolean indirimliVarMi(List<Ilan> ilanlar) {
        for (Ilan i : ilanlar) {
            if (i.indirimdeMi() && i.getStok() > 0) return true;
        }
        return false;
    }

    protected String stok(Ilan i) {
        return "<span class='" + (i.azKaldiMi() ? "az" : "soluk") + "'>" + i.getStokYazisi() + "</span>";
    }

    protected String yildizlar(PuanOzeti p) {
        if (p.getAdet() == 0) return "<span class='puan soluk'>Henüz puan yok</span>";
        return "<span class='puan'>" + yildiz((int) Math.round(p.getOrtalama()))
                + String.format(TR, " %.1f", p.getOrtalama()) + " <span class='soluk'>(" + p.getAdet() + ")</span></span>";
    }

    protected String yildiz(int puan) {
        StringBuilder h = new StringBuilder("<span class='yildiz' role='img' aria-label='5 üzerinden " + puan + "'>");
        for (int n = 1; n <= 5; n++) h.append(n <= puan ? "★" : "<i>★</i>");
        return h.append("</span>").toString();
    }

    // Herkese acik yerlerde soyadin sadece ilk harfi gorunur: "Damla M."
    protected String kisaAd(Kullanici k) {
        int bosluk = k.getAd().lastIndexOf(' ');
        return guvenli(bosluk < 0 ? k.getAd() : k.getAd().substring(0, bosluk + 2) + ".");
    }

    protected String gizli(String ad, String deger) {
        return "<input type='hidden' name='" + ad + "' value='" + guvenli(deger) + "'>";
    }

    protected String para(double tutar) {
        return String.format(TR, "%,.2f TL", tutar);
    }

    // Fotograf varsa onu, yoksa kategoriye gore basit bir cizim gosterir.
    protected String resim(Urun u) {
        if (u.resimVarMi()) {
            return "<span class='resim'><img src='/resim/" + guvenli(u.getResim()) + "' alt=''></span>";
        }
        String cizim;
        switch (u.getKategori()) {
            case "Elektronik":
                cizim = "<rect x='14' y='18' width='52' height='34' rx='3'/><path d='M8 60h64M34 52v8M46 52v8'/>";
                break;
            case "Giyim":
                cizim = "<path d='M30 14 12 24l6 14 8-4v32h28V34l8 4 6-14-18-10c-3 8-17 8-20 0z'/>";
                break;
            case "Ev":
                cizim = "<path d='M12 38 40 14l28 24M20 32v34h40V32M34 66V48h12v18'/>";
                break;
            case "Kitap":
                cizim = "<path d='M40 22c-8-6-18-6-28-4v42c10-2 20-2 28 4 8-6 18-6 28-4V18c-10-2-20-2-28 4zv42'/>";
                break;
            default:
                cizim = "<path d='M14 26 40 14l26 12v28L40 66 14 54zM14 26l26 12 26-12M40 38v28'/>";
        }
        return "<span class='resim'><svg viewBox='0 0 80 80' aria-hidden='true'>" + cizim + "</svg></span>";
    }

    // Kullanicinin yazdigi metin HTML kodu olarak calismasin.
    protected static String guvenli(String s) {
        return s.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;")
                .replace("\"", "&quot;").replace("'", "&#39;");
    }
}
