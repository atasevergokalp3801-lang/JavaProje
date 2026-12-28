package islem;

import java.io.IOException;
import model.Admin;
import model.Kullanici;
import model.OnayDurumu;
import model.Reklam;
import model.Urun;
import sayfa.GenelSayfalar;
import servis.SGM;
import web.GirisGerekliHatasi;
import web.Istek;
import web.Oturum;

public class GenelIslemler extends Islemler {

    private final GenelSayfalar sayfalar;

    public GenelIslemler(SGM sgm) {
        super(sgm);
        this.sayfalar = new GenelSayfalar(sgm);
    }

    @Override
    public String sayfaGoster(Istek istek, Oturum oturum) {
        switch (istek.getYol()) {
            case "/":
                return sayfalar.anaSayfa(oturum, istek.al("q"), istek.al("kategori"));
            case "/urun":
                return urunGoster(istek, oturum);
            case "/reklam-ver":
                return reklamVerGoster(oturum);
            default:
                return null;
        }
    }

    @Override
    public String islemYap(Istek istek, Oturum oturum) throws IOException {
        switch (istek.getYol()) {
            case "/reklam-ver":
                return reklamTalepEt(istek, oturum);
            case "/reklam-ver/guncelle":
                return reklamGuncelle(istek, oturum);
            case "/reklam-ver/sil":
                return reklamSil(istek, oturum);
            default:
                return null;
        }
    }

    private String reklamVerGoster(Oturum oturum) {
        if (oturum.getKullanici() instanceof Admin) {
            throw new IllegalArgumentException("Reklamları yönetim panelinden ekleyebilirsin.");
        }
        return sayfalar.reklamVer(oturum);
    }

    private String urunGoster(Istek istek, Oturum oturum) {
        Urun urun = sgm.urunServisi().urunBul(istek.al("id"));
        if (!sgm.urunServisi().urunYayindaMi(urun)) {
            throw new IllegalArgumentException("Bu ürün şu an satışta değil.");
        }
        return sayfalar.urunSayfasi(oturum, urun);
    }

    private String reklamTalepEt(Istek istek, Oturum oturum) throws IOException {
        sgm.reklamServisi().reklamEkle(
            reklamVeren(oturum),
            reklamKonumu(istek),
            istek.al("baslik"),
            istek.al("metin"),
            istek.al("link"),
            istek.alDosya("resim")
        );
        oturum.mesajVer("Talebin yöneticiye iletildi. Sonucunu bu sayfadan takip edebilirsin.");
        return "/reklam-ver";
    }

    private String reklamGuncelle(Istek istek, Oturum oturum) throws IOException {
        Reklam reklam = sgm.reklamServisi().kendiReklaminiBul(reklamVeren(oturum), istek.al("reklam"));
        sgm.reklamServisi().reklamGuncelle(
            reklam,
            reklamKonumu(istek),
            istek.al("baslik"),
            istek.al("metin"),
            istek.al("link"),
            istek.alDosya("resim")
        );
        reklam.durumDegistir(OnayDurumu.BEKLIYOR, "");
        oturum.mesajVer("Reklamın yeniden onaya gönderildi.");
        return "/reklam-ver";
    }

    private String reklamSil(Istek istek, Oturum oturum) {
        Reklam reklam = sgm.reklamServisi().kendiReklaminiBul(reklamVeren(oturum), istek.al("reklam"));
        sgm.reklamServisi().reklamSil(reklam);
        oturum.mesajVer("Reklam silindi.");
        return "/reklam-ver";
    }

    private Kullanici reklamVeren(Oturum oturum) {
        Kullanici kullanici = oturum.getKullanici();
        if (kullanici == null || kullanici instanceof Admin) {
            throw new GirisGerekliHatasi("Reklam vermek için müşteri veya satıcı hesabıyla giriş yap.");
        }
        return kullanici;
    }
}
