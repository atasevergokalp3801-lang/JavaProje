package islem;

import static sayfa.Html.para;

import arac.Dogrulama;
import eposta.Fatura;
import eposta.Gonderen;
import model.AltSiparis;
import model.Iade;
import model.Ilan;
import model.Kart;
import model.Kupon;
import model.Musteri;
import model.Sepet;
import model.Siparis;
import model.Urun;
import odeme.KapidaOdeme;
import odeme.KartlaOdeme;
import odeme.Odeme;
import sayfa.MusteriSayfalari;
import servis.SGM;
import servis.SiparisServisi;
import web.BankaOnayi;
import web.GirisGerekliHatasi;
import web.Istek;
import web.KartOnayi;
import web.KodluOnay;
import web.Oturum;

public class MusteriIslemleri extends Islemler {

    private final MusteriSayfalari sayfalar;

    public MusteriIslemleri(SGM sgm) {
        super(sgm);
        this.sayfalar = new MusteriSayfalari(sgm);
    }

    @Override
    public String sayfaGoster(Istek istek, Oturum oturum) {
        switch (istek.getYol()) {
            case "/sepet":
                return sayfalar.sepetSayfasi(oturum);
            case "/odeme":
                return odemeGoster(oturum);
            case "/fatura":
                return faturaGoster(istek, oturum);
            case "/siparislerim":
                return sayfalar.siparislerim(oturum, musteri(oturum));
            case "/kartlarim":
                return sayfalar.kartlarim(oturum, musteri(oturum));
            case "/kuponlarim":
                return sayfalar.kuponlarim(oturum, musteri(oturum));
            case "/favorilerim":
                return sayfalar.favorilerim(oturum, musteri(oturum));
            case "/sorularim":
                return sayfalar.sorularim(oturum, musteri(oturum));
            default:
                return null;
        }
    }

    @Override
    public String islemYap(Istek istek, Oturum oturum) {
        switch (istek.getYol()) {
            case "/sepet/ekle":
                return sepeteEkle(istek, oturum);
            case "/sepet/cikar":
                return sepettenCikar(istek, oturum);
            case "/odeme":
                return odemeyiBaslat(istek, oturum);
            case "/odeme/kupon":
                return kuponUygula(istek, oturum);
            case "/siparis/iptal":
                return iptaliBaslat(istek, oturum);
            case "/siparis/iade":
                return iadeyiBaslat(istek, oturum);
            case "/kart/olustur":
                return kartOlustur(istek, oturum);
            case "/kart/bakiye":
                return kartBakiyesiDegistir(istek, oturum);
            case "/kart/sil":
                return kartSil(istek, oturum);
            case "/favori":
                return favoriDegistir(istek, oturum);
            case "/yorum":
                return yorumYap(istek, oturum);
            case "/soru":
                return soruSor(istek, oturum);
            default:
                return null;
        }
    }

    private String sepeteEkle(Istek istek, Oturum oturum) {
        if (!oturum.alisverisYapabilirMi()) {
            throw new GirisGerekliHatasi("Alışveriş için müşteri hesabıyla giriş yap.");
        }
        Ilan ilan = sgm.urunServisi().ilanBul(istek.al("ilan"));
        oturum.getSepet().ekle(ilan, istek.alTamSayi("adet"));
        oturum.mesajVer(ilan.getUrun().getAd() + " sepete eklendi.");
        return "/urun?id=" + ilan.getUrun().getId();
    }

    private String sepettenCikar(Istek istek, Oturum oturum) {
        oturum.getSepet().cikar(sgm.urunServisi().ilanBul(istek.al("ilan")));
        return "/sepet";
    }

    private String odemeGoster(Oturum oturum) {
        Musteri musteri = musteri(oturum);
        if (oturum.getSepet().bosMu()) return sayfalar.sepetSayfasi(oturum);
        return sayfalar.odemeSayfasi(oturum, musteri);
    }

    private String faturaGoster(Istek istek, Oturum oturum) {
        return Fatura.olustur(sgm.siparisServisi().faturaIcinBul(musteri(oturum), istek.al("no")));
    }

    private String kuponUygula(Istek istek, Oturum oturum) {
        Musteri musteri = musteri(oturum);
        String kod = istek.al("kupon");
        oturum.formuSakla("/odeme", istek.gizliOlmayanAlanlar());
        oturum.setKuponKodu("");
        if (kod.isEmpty()) return "/odeme";
        try {
            Kupon kupon = sgm.kuponServisi().kuponBul(kod, musteri);
            kupon.kontrolEt(oturum.getSepet().toplamTutar());
            oturum.setKuponKodu(kupon.getKod());
            oturum.mesajVer(kupon.getKod() + " kuponu uygulandı.");
        } catch (IllegalArgumentException hata) {
            oturum.hataVer(hata.getMessage());
        }
        return "/odeme";
    }

    private String odemeyiBaslat(Istek istek, Oturum oturum) {
        Musteri musteri = musteri(oturum);
        Sepet sepet = oturum.getSepet();
        SiparisServisi siparisler = sgm.siparisServisi();
        siparisler.sepetiKontrolEt(sepet);
        String adres = Dogrulama.metin(istek.al("adres"), "Adres");
        Odeme odeme = odemeSec(istek, musteri);
        String kod = istek.al("kupon");
        Kupon kupon = kod.isEmpty() ? null : sgm.kuponServisi().kuponBul(kod, musteri);
        oturum.setKuponKodu(kupon == null ? "" : kupon.getKod());
        double tutar = siparisler.ucretHesapla(musteri, sepet, odeme, kupon).toplam(sepet.toplamTutar());
        odeme.kontrolEt(tutar);

        KodluOnay.Eylem siparisiVer = yeniIstek -> {
            Siparis siparis = siparisiTamamla(oturum, musteri, odeme, adres, kupon, tutar);
            return odeme.pesinMi() ? BankaOnayi.ODEME_SONUCU + "?no=" + siparis.getId() : "/siparislerim";
        };
        if (odeme.pesinMi()) {
            kodIste(oturum, new KartOnayi(musteri.getEposta(), tutar, odeme.getAd(), "/odeme", siparisiVer));
            return BankaOnayi.YONLENDIRME;
        }
        return kodIste(
            oturum,
            new KodluOnay(
                Gonderen.SGM,
                musteri.getEposta(),
                "Kapıda ödeme",
                "Kapıda ödeme siparişin için onay kodu gönderildi. Teslimatta " +
                    para(tutar) +
                    " ödeyeceksin.",
                "/odeme",
                siparisiVer
            )
        );
    }

    private Siparis siparisiTamamla(
        Oturum oturum,
        Musteri musteri,
        Odeme odeme,
        String adres,
        Kupon kupon,
        double onaylananTutar
    ) {
        SiparisServisi siparisler = sgm.siparisServisi();
        Sepet sepet = oturum.getSepet();
        double tutar = siparisler.ucretHesapla(musteri, sepet, odeme, kupon).toplam(sepet.toplamTutar());
        if (tutar != onaylananTutar) {
            throw new IllegalArgumentException("Sepetin veya fiyatlar değişti. Ödemeyi yeniden başlat.");
        }
        Siparis siparis = siparisler.siparisVer(musteri, sepet, odeme, adres, kupon);
        oturum.setKuponKodu("");
        sgm.bildirimler().siparisAlindi(siparis);
        oturum.mesajVer(
            "Siparişin alındı ve " +
                siparis.getAltSiparisler().size() +
                " mağazaya iletildi. Özet ve fatura mailine gönderildi."
        );
        return siparis;
    }

    private String iptaliBaslat(Istek istek, Oturum oturum) {
        Musteri musteri = musteri(oturum);
        AltSiparis altSiparis = sgm.siparisServisi().kendiSiparisiniBul(musteri, istek.al("alt"));
        altSiparis.iptalKontrolu();
        Odeme odeme = altSiparis.getSiparis().getOdeme();
        String tutar = para(altSiparis.getIadeTutari());
        return kodIste(
            oturum,
            new KodluOnay(
                Gonderen.SGM,
                musteri.getEposta(),
                "Sipariş iptali",
                altSiparis.getId() +
                    " numaralı siparişini iptal etmek üzeresin." +
                    (odeme.pesinMi() ? " Kartına " + tutar + " iade edilecek." : " Senden para alınmadı."),
                "/siparislerim",
                yeniIstek -> {
                    altSiparis.iptalEt();
                    sgm.kuponServisi().iptalEdileninKuponunuGeriVer(altSiparis.getSiparis());
                    sgm.bildirimler().siparisIptalEdildi(altSiparis);
                    oturum.mesajVer("Siparişin iptal edildi. " + altSiparis.getIadeAciklamasi());
                    return "/siparislerim";
                }
            )
        );
    }

    private String iadeyiBaslat(Istek istek, Oturum oturum) {
        Musteri musteri = musteri(oturum);
        AltSiparis altSiparis = sgm.siparisServisi().kendiSiparisiniBul(musteri, istek.al("alt"));
        altSiparis.iadeKontrolu();
        String sebep = iadeSebebi(istek);
        return kodIste(
            oturum,
            new KodluOnay(
                Gonderen.SGM,
                musteri.getEposta(),
                "Sipariş iadesi",
                altSiparis.getId() +
                    " numaralı siparişin için iade talebi açacaksın. Mağaza ürünü teslim alıp onaylayınca " +
                    para(altSiparis.getIadeTutari()) +
                    " iade edilir.",
                "/siparislerim",
                yeniIstek -> {
                    altSiparis.iadeTalepEt(sebep);
                    sgm.bildirimler().iadeTalepEdildi(altSiparis);
                    oturum.mesajVer(
                        "İade talebin açıldı. Kargo kodun: " + altSiparis.getIade().getKargoKodu()
                    );
                    return "/siparislerim";
                }
            )
        );
    }

    private String iadeSebebi(Istek istek) {
        String sebep = istek.al("sebep");
        String aciklama = Dogrulama.istegeBagli(istek.al("aciklama"), "Açıklama", 200);
        if (!Iade.SEBEPLER.contains(sebep)) throw new IllegalArgumentException("İade sebebini seç.");
        if (aciklama.isEmpty() && sebep.equals("Diğer")) {
            throw new IllegalArgumentException("Diğer’i seçtiysen iade sebebini kısaca yaz.");
        }
        return aciklama.isEmpty() ? sebep : sebep + ". " + aciklama;
    }

    private Odeme odemeSec(Istek istek, Musteri musteri) {
        String yontem = istek.al("yontem");
        String kart = istek.al("kart");
        if (yontem.equals("KAPIDA")) return new KapidaOdeme();
        if (!yontem.equals("KART")) throw new IllegalArgumentException("Ödeme yöntemi seç.");
        if (kart.isEmpty()) throw new IllegalArgumentException("Ödeme yapacağın kartı seç.");
        if (kart.equals("YENI")) {
            return sgm.kartServisi().tekSeferlikKart(istek.al("numara"), istek.al("skt"), istek.al("cvv"));
        }
        return new KartlaOdeme(sgm.kartServisi().kartBul(kart, musteri));
    }

    private String kartOlustur(Istek istek, Oturum oturum) {
        Kart kart = sgm
            .kartServisi()
            .kartOlustur(
                musteri(oturum),
                istek.al("ad"),
                istek.al("numara"),
                istek.al("skt"),
                istek.al("cvv"),
                istek.alFiyat("bakiye")
            );
        oturum.mesajVer(kart.getAd() + " oluşturuldu.");
        return "/kartlarim";
    }

    private String kartBakiyesiDegistir(Istek istek, Oturum oturum) {
        Kart kart = sgm.kartServisi().kartBul(istek.al("kart"), musteri(oturum));
        kart.setBakiye(istek.alFiyat("bakiye"));
        oturum.mesajVer(kart.getAd() + " bakiyesi güncellendi.");
        return "/kartlarim";
    }

    private String kartSil(Istek istek, Oturum oturum) {
        Kart kart = sgm.kartServisi().kartBul(istek.al("kart"), musteri(oturum));
        kart.sil();
        oturum.mesajVer(kart.getAd() + " silindi.");
        return "/kartlarim";
    }

    private String favoriDegistir(Istek istek, Oturum oturum) {
        Urun urun = sgm.urunServisi().urunBul(istek.al("urun"));
        boolean eklendi = sgm.favoriServisi().favoriDegistir(musteri(oturum), urun);
        oturum.mesajVer(urun.getAd() + (eklendi ? " favorilere eklendi." : " favorilerden çıkarıldı."));
        return istek.oncekiSayfa();
    }

    private String yorumYap(Istek istek, Oturum oturum) {
        Ilan ilan = sgm.urunServisi().ilanBul(istek.al("ilan"));
        sgm.yorumServisi().yorumYap(
            musteri(oturum),
            ilan,
            istek.alTamSayi("urunPuani"),
            istek.alTamSayi("saticiPuani"),
            istek.al("yorum")
        );
        oturum.mesajVer("Değerlendirmen kaydedildi, teşekkürler.");
        return "/siparislerim";
    }

    private String soruSor(Istek istek, Oturum oturum) {
        Ilan ilan = sgm.urunServisi().ilanBul(istek.al("ilan"));
        sgm.soruServisi().soruSor(musteri(oturum), ilan, istek.al("soru"));
        oturum.mesajVer("Sorun " + ilan.getSatici().getMagazaAdi() + " mağazasına iletildi.");
        return "/sorularim";
    }
}
