package islem;

import arac.Dogrulama;
import java.io.IOException;
import model.AltSiparis;
import model.MagazaBasvurusu;
import model.Musteri;
import model.ReklamKonumu;
import model.Satici;
import servis.SGM;
import web.GirisGerekliHatasi;
import web.Istek;
import web.KodluOnay;
import web.Oturum;

public abstract class Islemler {

    protected final SGM sgm;

    protected Islemler(SGM sgm) {
        this.sgm = sgm;
    }

    public abstract String sayfaGoster(Istek istek, Oturum oturum);

    public abstract String islemYap(Istek istek, Oturum oturum) throws IOException;

    protected String kodIste(Oturum oturum, KodluOnay onay) {
        kodGonder(onay);
        oturum.setOnay(onay);
        return onay.getSayfaAdresi();
    }

    protected void kodGonder(KodluOnay onay) {
        if (!sgm.epostaServisi().bagliMi()) {
            throw new IllegalArgumentException(
                "Site şu anda doğrulama maili gönderemiyor. Yöneticinin Gmail hesabını bağlaması gerekiyor."
            );
        }
        String kod = onay.yeniKodUret();
        onay.setGonderilenMail(
            sgm
                .bildirimler()
                .kodGonder(
                    onay.getGonderen(),
                    onay.getEposta(),
                    onay.getBaslik(),
                    onay.getAciklama(),
                    kod,
                    KodluOnay.GECERLILIK_DAKIKASI
                )
        );
    }

    protected void durumIlerlet(AltSiparis altSiparis) {
        altSiparis.durumIlerlet();
        if (altSiparis.teslimEdildiMi()) sgm.bildirimler().siparisTeslimEdildi(altSiparis);
    }

    protected Musteri musteri(Oturum oturum) {
        if (oturum.getKullanici() instanceof Musteri) return (Musteri) oturum.getKullanici();
        throw new GirisGerekliHatasi("Bu işlem için müşteri hesabıyla giriş yap.");
    }

    protected Satici satici(Oturum oturum) {
        Satici satici = magazaSahibi(oturum);
        if (satici.onayliMi()) return satici;
        throw new IllegalArgumentException(
            "Bu işlem için mağazanın yönetici tarafından onaylanması gerekiyor."
        );
    }

    protected MagazaBasvurusu magazaBasvurusu(Istek istek) {
        String telefon = Dogrulama.telefon(istek.al("telefon"));
        return MagazaBasvurusu.yeni(telefon, Dogrulama.tcKimlik(istek.al("tcKimlik")));
    }

    protected Satici magazaSahibi(Oturum oturum) {
        if (oturum.getKullanici() instanceof Satici) return (Satici) oturum.getKullanici();
        throw new GirisGerekliHatasi("Bu işlem için satıcı hesabıyla giriş yap.");
    }

    protected ReklamKonumu reklamKonumu(Istek istek) {
        for (ReklamKonumu konum : ReklamKonumu.values()) {
            if (konum.name().equals(istek.al("konum"))) return konum;
        }
        throw new IllegalArgumentException("Reklamın yerini seç.");
    }
}
