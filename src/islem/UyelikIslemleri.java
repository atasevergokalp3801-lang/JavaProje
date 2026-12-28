package islem;

import arac.Dogrulama;
import eposta.Gonderen;
import java.io.IOException;
import java.util.Locale;
import model.Admin;
import model.Kullanici;
import model.MagazaBasvurusu;
import model.Satici;
import sayfa.UyelikSayfalari;
import servis.KullaniciServisi;
import servis.SGM;
import web.GirisGerekliHatasi;
import web.Istek;
import web.KodluOnay;
import web.Oturum;
import web.OturumYoneticisi;

public class UyelikIslemleri extends Islemler {

    private static final String SIFREMI_UNUTTUM = "/sifremi-unuttum";
    private static final String YENI_SIFRE = "/yeni-sifre";

    private final UyelikSayfalari sayfalar;
    private final OturumYoneticisi oturumlar;

    public UyelikIslemleri(SGM sgm, OturumYoneticisi oturumlar) {
        super(sgm);
        this.sayfalar = new UyelikSayfalari(sgm);
        this.oturumlar = oturumlar;
    }

    @Override
    public String sayfaGoster(Istek istek, Oturum oturum) {
        switch (istek.getYol()) {
            case "/giris":
                return sayfalar.girisSayfasi(oturum);
            case "/kayit":
                return sayfalar.musteriKaydi(oturum);
            case "/satici-ol":
                return sayfalar.saticiKaydi(oturum);
            case AdminIslemleri.GIRIS:
                return sayfalar.yoneticiGirisSayfasi(oturum);
            case SIFREMI_UNUTTUM:
                return sayfalar.sifremiUnuttumSayfasi(oturum);
            case YENI_SIFRE:
                return sayfalar.yeniSifreSayfasi(oturum, sifresiYenilenecek(oturum));
            case "/hesabim":
                return sayfalar.hesapSayfasi(oturum, uye(oturum));
            default:
                return null;
        }
    }

    @Override
    public String islemYap(Istek istek, Oturum oturum) throws IOException {
        switch (istek.getYol()) {
            case "/giris":
                return girisYap(istek, oturum);
            case "/kayit":
                return musteriKaydiBaslat(istek, oturum);
            case "/satici-ol":
                return saticiKaydiBaslat(istek, oturum);
            case AdminIslemleri.GIRIS:
                return yoneticiGirisYap(istek, oturum);
            case SIFREMI_UNUTTUM:
                return sifreKoduIste(istek, oturum);
            case YENI_SIFRE:
                return sifreyiYenile(istek, oturum);
            case "/cikis":
                return cikisYap(oturum);
            case "/hesabim/sil":
                return hesapSilmeyiBaslat(istek, oturum);
            default:
                return null;
        }
    }

    private String girisYap(Istek istek, Oturum oturum) {
        Kullanici kullanici = sgm.kullaniciServisi().girisYap(istek.al("eposta"), istek.alHam("sifre"));
        return oturumAc(istek, oturum, kullanici);
    }

    private String yoneticiGirisYap(Istek istek, Oturum oturum) {
        Kullanici yonetici = sgm
            .kullaniciServisi()
            .yoneticiGirisi(istek.al("kullaniciAdi"), istek.alHam("sifre"));
        return oturumAc(istek, oturum, yonetici);
    }

    private String sifreKoduIste(Istek istek, Oturum oturum) {
        oturum.formuSakla(SIFREMI_UNUTTUM, istek.gizliOlmayanAlanlar());
        Kullanici kullanici = sgm.kullaniciServisi().sifresiniUnutaniBul(istek.al("eposta"));
        return kodIste(
            oturum,
            new KodluOnay(
                Gonderen.SGM,
                kullanici.getEposta(),
                "Şifre yenileme",
                "Yeni şifre belirlemek için mailine gelen kodu yaz.",
                SIFREMI_UNUTTUM,
                yeniIstek -> {
                    oturum.setSifresiYenilenecek(kullanici);
                    return YENI_SIFRE;
                }
            )
        );
    }

    private String sifreyiYenile(Istek istek, Oturum oturum) {
        Kullanici kullanici = sifresiYenilenecek(oturum);
        sgm.kullaniciServisi().sifreDegistir(kullanici, istek.alHam("sifre"), istek.alHam("sifreTekrar"));
        oturumlar.herYerdenCikar(kullanici);
        sgm.bildirimler().sifreDegisti(kullanici);
        oturum.mesajVer("Şifren değişti. Yeni şifrenle giriş yap.");
        return "/giris";
    }

    private Kullanici sifresiYenilenecek(Oturum oturum) {
        Kullanici kullanici = oturum.getSifresiYenilenecek();
        if (kullanici == null || !kullanici.aktifMi()) {
            throw new IllegalArgumentException("Önce Şifremi unuttum sayfasından kod iste.");
        }
        return kullanici;
    }

    private String musteriKaydiBaslat(Istek istek, Oturum oturum) {
        String ad = istek.al("ad") + " " + istek.al("soyad");
        String eposta = istek.al("eposta").toLowerCase(Locale.ROOT);
        String sifre = istek.alHam("sifre");
        String adres = istek.al("adres");
        KullaniciServisi kullanicilar = sgm.kullaniciServisi();
        kullanicilar.uyelikKontrolu(ad, eposta, sifre, istek.alHam("sifreTekrar"));
        Dogrulama.metin(adres, "Adres");
        oturum.formuSakla("/kayit", istek.gizliOlmayanAlanlar());
        return uyelikKoduIste(oturum, eposta, "/kayit", yeniIstek ->
            oturumAc(yeniIstek, oturum, kullanicilar.musteriKaydet(ad, eposta, sifre, adres))
        );
    }

    private String saticiKaydiBaslat(Istek istek, Oturum oturum) {
        String ad = istek.al("ad") + " " + istek.al("soyad");
        String eposta = istek.al("eposta").toLowerCase(Locale.ROOT);
        String sifre = istek.alHam("sifre");
        String magaza = istek.al("magaza");
        KullaniciServisi kullanicilar = sgm.kullaniciServisi();
        kullanicilar.uyelikKontrolu(ad, eposta, sifre, istek.alHam("sifreTekrar"));
        kullanicilar.magazaAdiKontrolu(magaza, null);
        MagazaBasvurusu basvuru = magazaBasvurusu(istek);
        oturum.formuSakla("/satici-ol", istek.gizliOlmayanAlanlar());
        return uyelikKoduIste(oturum, eposta, "/satici-ol", yeniIstek -> {
            Satici satici = kullanicilar.saticiKaydet(ad, eposta, sifre, magaza, basvuru);
            sgm.bildirimler().magazaBasvurusuYapildi(satici);
            return oturumAc(yeniIstek, oturum, satici);
        });
    }

    private String uyelikKoduIste(Oturum oturum, String eposta, String geriAdresi, KodluOnay.Eylem eylem) {
        return kodIste(
            oturum,
            new KodluOnay(
                Gonderen.SGM,
                eposta,
                "Üyelik",
                "Üyeliğini tamamlamak için mailine gelen kodu yaz.",
                geriAdresi,
                eylem
            )
        );
    }

    private String oturumAc(Istek istek, Oturum oturum, Kullanici kullanici) {
        oturumlar.numarayiYenile(istek, oturum);
        oturum.girisYap(kullanici);
        oturum.mesajVer("Hoş geldin, " + kullanici.getAd() + ".");
        if (kullanici instanceof Admin) return "/admin";
        if (kullanici instanceof Satici) return "/satici";
        return oturum.getSepet().bosMu() ? "/" : "/sepet";
    }

    private String cikisYap(Oturum oturum) {
        oturum.cikisYap();
        return "/";
    }

    private String hesapSilmeyiBaslat(Istek istek, Oturum oturum) {
        Kullanici kullanici = uye(oturum);
        sgm.hesapSilme().kontrolEt(kullanici, istek.alHam("sifre"));
        return kodIste(
            oturum,
            new KodluOnay(
                Gonderen.SGM,
                kullanici.getEposta(),
                "Hesap silme",
                "Hesabını kalıcı olarak silmek üzeresin. Onaylıyorsan mailine gelen kodu yaz.",
                "/hesabim",
                yeniIstek -> {
                    sgm.hesapSilme().sil(kullanici);
                    oturum.cikisYap();
                    oturum.mesajVer("Hesabın silindi.");
                    return "/";
                }
            )
        );
    }

    private Kullanici uye(Oturum oturum) {
        Kullanici kullanici = oturum.getKullanici();
        if (kullanici == null || kullanici instanceof Admin) {
            throw new GirisGerekliHatasi("Hesap ayarları için müşteri veya satıcı hesabıyla giriş yap.");
        }
        return kullanici;
    }
}
