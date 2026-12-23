import java.util.List;

// Yonetim panelinin sayfalari. Ortak cizim metotlarini Sayfalar sinifindan miras alir.
public class AdminSayfalari extends Sayfalar {
    private static final String[][] SEKMELER = {
            {"/admin", "Özet"}, {"/admin/ilanlar", "İlan onayı"}, {"/admin/kullanicilar", "Kullanıcılar"},
            {"/admin/siparisler", "Siparişler"}, {"/admin/yorumlar", "Yorum ve sorular"},
            {"/admin/reklamlar", "Reklamlar"}};

    public AdminSayfalari(SGM sgm) {
        super(sgm);
    }

    // Panelin butun sayfalarinda ustte ayni sekmeler vardir, kenar reklamlari yoktur.
    private String sayfa(String baslik, String adres, Oturum o, String icerik) {
        StringBuilder h = new StringBuilder("<h1>Yönetim paneli</h1><div class='kategoriler'>");
        for (String[] s : SEKMELER) {
            h.append("<a href='").append(s[0]).append(s[0].equals(adres) ? "' class='secili'>" : "'>")
                    .append(s[1]).append("</a>");
        }
        return cerceve(baslik, o, h.append("</div>").append(icerik).toString(), "", "");
    }

    public String ozet(Oturum o) {
        int musteri = 0;
        int satici = 0;
        for (Kullanici k : sgm.yonetilenKullanicilar()) {
            if (k instanceof Satici) satici++;
            else musteri++;
        }
        int bekleyen = sgm.ilanlariGetir(OnayDurumu.BEKLIYOR).size();
        return sayfa("Özet", "/admin", o, "<div class='ozet'>"
                + kutu("Onay bekleyen ilan", String.valueOf(bekleyen), "/admin/ilanlar")
                + kutu("Bekleyen reklam talebi", String.valueOf(sgm.reklamlariGetir(OnayDurumu.BEKLIYOR).size()), "/admin/reklamlar")
                + kutu("Yayındaki ilan", String.valueOf(sgm.ilanlariGetir(OnayDurumu.YAYINDA).size()), "/admin/ilanlar")
                + kutu("Satıcı", String.valueOf(satici), "/admin/kullanicilar")
                + kutu("Müşteri", String.valueOf(musteri), "/admin/kullanicilar")
                + kutu("Sipariş", String.valueOf(sgm.getSiparisler().size()), "/admin/siparisler")
                + kutu("Kazanılan komisyon", para(sgm.kazanilanKomisyon()), "/admin/siparisler") + "</div>");
    }

    private String kutu(String ad, String deger, String link) {
        return "<a class='kutu' href='" + link + "'>" + ad + "<br><span class='fiyat'>" + deger + "</span></a>";
    }

    // ---------- Ilanlar ----------

    public String ilanlar(Oturum o) {
        StringBuilder h = new StringBuilder();
        for (OnayDurumu d : OnayDurumu.values()) {
            List<Ilan> liste = sgm.ilanlariGetir(d);
            h.append("<section class='kutu'><h2>").append(d.getMetin()).append(" (").append(liste.size()).append(")</h2>");
            if (liste.isEmpty()) h.append("<p class='soluk'>Bu durumda ilan yok.</p>");
            h.append("<ul class='satirlar'>");
            for (Ilan i : liste) h.append(ilanSatiri(i));
            h.append("</ul></section>");
        }
        return sayfa("İlan onayı", "/admin/ilanlar", o, h.toString());
    }

    private String ilanSatiri(Ilan i) {
        Urun u = i.getUrun();
        OnayDurumu d = i.getDurum();
        StringBuilder h = new StringBuilder("<li>").append(resim(u)).append("<span class='ad'><strong>")
                .append(guvenli(u.getAd())).append("</strong><br><span class='soluk'>").append(guvenli(u.getKategori()))
                .append(", marka: ").append(guvenli(u.getMarka())).append("<br>Mağaza: ")
                .append(guvenli(i.getSatici().getMagazaAdi())).append(i.getSatici().askidaMi() ? " (askıda)" : "")
                .append(", ").append(i.getStokYazisi()).append("</span>");
        if (d == OnayDurumu.BEKLIYOR) {
            h.append("<br>").append(u.getAciklama().isEmpty() ? "Açıklama yazılmamış." : guvenli(u.getAciklama()));
        }
        if (d == OnayDurumu.REDDEDILDI) h.append("<br><span class='az'>Neden: ").append(guvenli(i.getRedNedeni())).append("</span>");
        h.append("</span>").append(fiyat(i));
        if (d != OnayDurumu.YAYINDA) {
            h.append(dugme("/admin/ilan/onayla", "ilan", i.getId(), d == OnayDurumu.BEKLIYOR ? "Onayla" : "Yayına al", ""));
        }
        if (d != OnayDurumu.REDDEDILDI) {
            String yazi = d == OnayDurumu.BEKLIYOR ? "Reddet" : "Yayından kaldır";
            h.append("<details><summary>").append(yazi).append("</summary><form class='satirici' method='post' action='/admin/ilan/reddet'>")
                    .append(gizli("ilan", i.getId()))
                    .append("<input class='genis-alan' name='neden' required maxlength='150' placeholder='Nedenini yaz, satıcı görecek' aria-label='Neden'>")
                    .append("<button class='ikincil'>").append(yazi).append("</button></form></details>");
        }
        return h.append("</li>").toString();
    }

    // ---------- Kullanicilar ----------

    public String kullanicilar(Oturum o) {
        StringBuilder satici = new StringBuilder();
        StringBuilder musteri = new StringBuilder();
        for (Kullanici k : sgm.yonetilenKullanicilar()) {
            StringBuilder h = k instanceof Satici ? satici : musteri;
            h.append("<li><span><strong>").append(guvenli(k.getAd())).append("</strong> <span class='soluk'>")
                    .append(guvenli(k.getEposta())).append("</span>");
            if (k instanceof Satici) {
                Satici s = (Satici) k;
                h.append("<br>").append(guvenli(s.getMagazaAdi())).append(", ").append(sgm.saticininIlanlari(s).size())
                        .append(" ilan, bakiye ").append(para(s.getBakiye())).append(yildizlar(sgm.saticiPuani(s)));
            } else {
                h.append("<br><span class='soluk'>").append(sgm.musterininSiparisleri((Musteri) k).size()).append(" sipariş</span>");
            }
            h.append("</span>").append(k.askidaMi() ? "<span class='az'>Askıda</span>" : "<span class='durum d0'>Aktif</span>")
                    .append(k.askidaMi() ? dugme("/admin/kullanici/askida", "kullanici", k.getId(), "Yeniden aç", "")
                            : dugme("/admin/kullanici/askida", "kullanici", k.getId(), "Askıya al", k.getAd() + " askıya alınsın mı?"))
                    .append("</li>");
        }
        return sayfa("Kullanıcılar", "/admin/kullanicilar", o, "<p class='soluk'>Askıya alınan kullanıcı giriş yapamaz. "
                + "Satıcıysa ilanları da siteden gizlenir.</p><section class='kutu'><h2>Satıcılar</h2><ul class='satirlar'>"
                + satici + "</ul></section><section class='kutu'><h2>Müşteriler</h2><ul class='satirlar'>" + musteri + "</ul></section>");
    }

    // ---------- Siparisler ----------

    public String siparisler(Oturum o) {
        StringBuilder h = new StringBuilder();
        if (sgm.getSiparisler().isEmpty()) h.append("<p class='bos'>Henüz sipariş yok.</p>");
        for (Siparis s : sgm.getSiparisler()) {
            h.append("<section class='kutu'><div class='baslik'><h2>Sipariş ").append(s.getId()).append("</h2><span class='fiyat'>")
                    .append(para(s.getToplam())).append("</span></div><p class='soluk'>").append(guvenli(s.getMusteri().getAd()))
                    .append(", ").append(s.getTarih()).append(", ").append(guvenli(s.getOdeme().getAd())).append("</p>");
            for (AltSiparis a : s.getAltSiparisler()) {
                h.append("<div class='parca'><div class='baslik'><strong>").append(guvenli(a.getSatici().getMagazaAdi()))
                        .append("</strong>").append(durum(a)).append("</div>").append(kalemListesi(a))
                        .append("<div class='baslik'><span>Komisyon: ").append(para(a.getKomisyon())).append("</span>");
                if (!a.getDurum().sonMu()) {
                    h.append(dugme("/admin/siparis/ilerlet", "alt", a.getId(), 
                            a.getDurum() == SiparisDurumu.HAZIRLANIYOR ? "Kargoya ver" : "Teslim edildi yap", ""));
                }
                h.append("</div></div>");
            }
            h.append("</section>");
        }
        return sayfa("Siparişler", "/admin/siparisler", o, h.toString());
    }

    // ---------- Yorum ve sorular ----------

    public String yorumlar(Oturum o) {
        StringBuilder h = new StringBuilder("<div class='iki'><section class='kutu'><h2>Yorumlar</h2>");
        if (sgm.getYorumlar().isEmpty()) h.append("<p class='soluk'>Henüz yorum yok.</p>");
        for (Yorum y : sgm.getYorumlar()) {
            h.append("<div class='parca'><div class='baslik'><strong>").append(guvenli(y.getIlan().getUrun().getAd()))
                    .append("</strong>").append(yildiz(y.getUrunPuani())).append("</div><p>")
                    .append(y.getMetin().isEmpty() ? "Sadece puan verilmiş." : guvenli(y.getMetin())).append("</p><p class='soluk'>")
                    .append(guvenli(y.getMusteri().getAd())).append(", satıcı: ")
                    .append(guvenli(y.getIlan().getSatici().getMagazaAdi())).append(" (").append(y.getSaticiPuani())
                    .append(" yıldız)</p>").append(dugme("/admin/yorum/sil", "yorum", y.getId(), "Yorumu sil", "Yorum ve puanı silinsin mi?"))
                    .append("</div>");
        }
        h.append("</section><section class='kutu'><h2>Sorular</h2>");
        if (sgm.getSorular().isEmpty()) h.append("<p class='soluk'>Henüz soru yok.</p>");
        for (Soru s : sgm.getSorular()) {
            h.append("<div class='parca'>").append(guvenli(s.getIlan().getUrun().getAd()))
                    .append(soruKutusu(s, guvenli(s.getMusteri().getAd())))
                    .append(dugme("/admin/soru/sil", "soru", s.getId(), "Soruyu sil", "Soru ve cevabı silinsin mi?")).append("</div>");
        }
        return sayfa("Yorum ve sorular", "/admin/yorumlar", o, h.append("</section></div>").toString());
    }

    // Tek dugmelik form. "onay" bos degilse once sorulur.
    private String dugme(String adres, String ad, String deger, String yazi, String onay) {
        return "<form method='post' action='" + adres + "'" + (onay.isEmpty() ? "" : " data-onay='" + guvenli(onay) + "'") + ">"
                + gizli(ad, deger) + "<button" + (onay.isEmpty() ? "" : " class='duz tehlike'") + ">" + yazi + "</button></form>";
    }

    // ---------- Reklamlar ----------

    // Onay bekleyen ve reddedilen reklam talepleri.
    private String talepler() {
        List<Reklam> liste = sgm.reklamlariGetir(OnayDurumu.BEKLIYOR);
        int bekleyen = liste.size();
        liste.addAll(sgm.reklamlariGetir(OnayDurumu.REDDEDILDI));
        StringBuilder h = new StringBuilder("<section class='kutu'><h2>Reklam talepleri (").append(bekleyen).append(" bekliyor)</h2>");
        if (liste.isEmpty()) h.append("<p class='soluk'>Henüz reklam talebi yok.</p>");
        for (Reklam r : liste) {
            boolean bekliyor = r.getDurum() == OnayDurumu.BEKLIYOR;
            h.append("<div class='parca reklam-satiri'>").append(reklamKutusu(r)).append("<div><p>").append(r.getKonum().getMetin())
                    .append(" ").append(talepDurumu(r)).append(sahipBilgisi(r)).append("<br><span class='soluk'>Link: ")
                    .append(r.getLink().isEmpty() ? "yok" : guvenli(r.getLink())).append("</span></p><div class='satirici'>")
                    .append(dugme("/admin/reklam/onayla", "reklam", r.getId(), bekliyor ? "Onayla" : "Yine de yayınla", ""));
            if (bekliyor) {
                h.append("<form class='satirici' method='post' action='/admin/reklam/reddet'>").append(gizli("reklam", r.getId()))
                        .append("<input class='genis-alan' name='neden' required maxlength='150' placeholder='Ret nedeni' aria-label='Ret nedeni'>")
                        .append("<button class='ikincil'>Reddet</button></form>");
            }
            h.append("</div></div></div>");
        }
        return h.append("</section>").toString();
    }

    private String sahipBilgisi(Reklam r) {
        if (r.getSahip() == null) return "";
        return "<br>Talep eden: " + guvenli(r.getSahip().getAd()) + (r.getSahip().askidaMi() ? " (askıda, reklamı gizli)" : "");
    }

    // Panelde kenar reklamlari gosterilmez, listede zaten onizlemeleri var.
    public String reklamlar(Oturum o) {
        StringBuilder h = new StringBuilder("<p class='soluk'>Reklamlar geniş ekranda sayfanın iki "
                + "kenarında, dar ekranda sayfanın altında görünür. Bir kenarda ikiden fazla reklam varsa her sayfada "
                + "rastgele ikisi seçilir.</p>").append(talepler()).append("<div class='iki genis'><section class='kutu'><h2>Reklamlar</h2>");
        List<Reklam> reklamlar = sgm.reklamlariGetir(OnayDurumu.YAYINDA);
        if (reklamlar.isEmpty()) h.append("<p class='soluk'>Henüz reklam yok. Yandaki formdan ekleyebilirsin.</p>");
        for (Reklam r : reklamlar) {
            String no = gizli("reklam", r.getId());
            h.append("<div class='parca reklam-satiri'>").append(reklamKutusu(r)).append("<div><p>")
                    .append(r.getKonum().getMetin()).append(" <span class='durum ").append(r.yayindaMi() ? "d2'>Yayında" : "d0'>Yayında değil")
                    .append("</span>").append(sahipBilgisi(r)).append("</p><div class='satirici'><form method='post' action='/admin/reklam/yayin'>").append(no)
                    .append("<button class='ikincil'>").append(r.yayindaMi() ? "Yayından kaldır" : "Yayına al")
                    .append("</button></form><form method='post' action='/admin/reklam/sil' data-onay='")
                    .append(guvenli(r.getBaslik())).append(" silinsin mi? Bu işlem geri alınamaz.'>").append(no)
                    .append("<button class='duz tehlike'>Sil</button></form></div><details><summary>Düzenle</summary>")
                    .append("<form method='post' enctype='multipart/form-data' action='/admin/reklam/guncelle'>").append(no)
                    .append(reklamAlanlari(r)).append("<button>Kaydet</button></form></details></div></div>");
        }
        h.append("</section><form class='kutu' method='post' enctype='multipart/form-data' action='/admin/reklam/ekle'>")
                .append("<h2>Yeni reklam</h2>").append(reklamAlanlari(null)).append("<button>Yayına al</button></form></div>");
        return sayfa("Reklamlar", "/admin/reklamlar", o, h.toString());
    }
}
