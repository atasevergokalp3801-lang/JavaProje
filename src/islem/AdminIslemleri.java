package islem;

import arac.Dogrulama;
import java.io.IOException;
import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.List;
import model.Admin;
import model.AltSiparis;
import model.Ilan;
import model.Kullanici;
import model.Kupon;
import model.Musteri;
import model.Reklam;
import model.Satici;
import sayfa.AdminSayfalari;
import servis.SGM;
import web.GirisGerekliHatasi;
import web.Istek;
import web.Oturum;

public class AdminIslemleri extends Islemler {

    static final String GIRIS = "/yonetici";
    private static final String ILANLAR = "/admin/ilanlar";
    private static final String MAGAZALAR = "/admin/magazalar";
    private static final String KULLANICILAR = "/admin/kullanicilar";
    private static final String SIPARISLER = "/admin/siparisler";
    private static final String YORUMLAR = "/admin/yorumlar";
    private static final String REKLAMLAR = "/admin/reklamlar";

    private static final String KUPONLAR = "/admin/kuponlar";
    private static final String MAIL = "/admin/mail";

    private final AdminSayfalari sayfalar;

    public AdminIslemleri(SGM sgm) {
        super(sgm);
        this.sayfalar = new AdminSayfalari(sgm);
    }

    @Override
    public String sayfaGoster(Istek istek, Oturum oturum) {
        if (!istek.getYol().startsWith("/admin")) return null;
        adminKontrol(oturum);
        switch (istek.getYol()) {
            case "/admin":
                return sayfalar.ozet(oturum);
            case ILANLAR:
                return sayfalar.ilanlar(oturum);
            case MAGAZALAR:
                return sayfalar.magazalar(oturum);
            case KULLANICILAR:
                return sayfalar.kullanicilar(oturum);
            case SIPARISLER:
                return sayfalar.siparisler(oturum);
            case YORUMLAR:
                return sayfalar.yorumlar(oturum);
            case REKLAMLAR:
                return sayfalar.reklamlar(oturum);
            case KUPONLAR:
                return sayfalar.kuponlar(oturum);
            case MAIL:
                return sayfalar.mail(oturum);
            default:
                return null;
        }
    }

    @Override
    public String islemYap(Istek istek, Oturum oturum) throws IOException {
        if (!istek.getYol().startsWith("/admin")) return null;
        adminKontrol(oturum);
        switch (istek.getYol()) {
            case "/admin/ilan/onayla":
                return ilanOnayla(istek, oturum);
            case "/admin/ilan/reddet":
                return ilanReddet(istek, oturum);
            case "/admin/magaza/onayla":
                return magazaOnayla(istek, oturum);
            case "/admin/magaza/reddet":
                return magazaReddet(istek, oturum);
            case "/admin/kullanici/askida":
                return askiyaAlVeyaAc(istek, oturum);
            case "/admin/siparis/ilerlet":
                return siparisIlerlet(istek, oturum);
            case "/admin/yorum/sil":
                return yorumSil(istek, oturum);
            case "/admin/soru/sil":
                return soruSil(istek, oturum);
            case "/admin/reklam/ekle":
                return reklamEkle(istek, oturum);
            case "/admin/reklam/guncelle":
                return reklamGuncelle(istek, oturum);
            case "/admin/reklam/onayla":
                return reklamOnayla(istek, oturum);
            case "/admin/reklam/reddet":
                return reklamReddet(istek, oturum);
            case "/admin/reklam/yayin":
                return reklamYayiniDegistir(istek, oturum);
            case "/admin/reklam/sil":
                return reklamSil(istek, oturum);
            case "/admin/kupon/tanimla":
                return kuponTanimla(istek, oturum);
            case "/admin/kupon/sil":
                return kuponSil(istek, oturum);
            case "/admin/mail/bagla":
                return mailBagla(istek, oturum);
            case "/admin/mail/kaldir":
                return mailKaldir(oturum);
            default:
                return null;
        }
    }

    private void adminKontrol(Oturum oturum) {
        if (!(oturum.getKullanici() instanceof Admin)) {
            throw new GirisGerekliHatasi("Bu sayfa için yönetici girişi yap.", GIRIS);
        }
    }

    private String ilanOnayla(Istek istek, Oturum oturum) {
        Ilan ilan = sgm.urunServisi().ilanBul(istek.al("ilan"));
        sgm.urunServisi().ilanOnayla(ilan);
        oturum.mesajVer(ilan.getUrun().getAd() + " yayına alındı.");
        return ILANLAR;
    }

    private String ilanReddet(Istek istek, Oturum oturum) {
        Ilan ilan = sgm.urunServisi().ilanBul(istek.al("ilan"));
        sgm.urunServisi().ilanReddet(ilan, istek.al("neden"));
        oturum.mesajVer(ilan.getUrun().getAd() + " reddedildi, satıcı nedenini görecek.");
        return ILANLAR;
    }

    private String magazaOnayla(Istek istek, Oturum oturum) {
        Satici satici = sgm.kullaniciServisi().basvuranBul(istek.al("satici"));
        satici.basvuruyuOnayla();
        sgm.bildirimler().magazaOnaylandi(satici);
        oturum.mesajVer(satici.getMagazaAdi() + " onaylandı, satıcıya mail gönderildi.");
        return MAGAZALAR;
    }

    private String magazaReddet(Istek istek, Oturum oturum) {
        Satici satici = sgm.kullaniciServisi().basvuranBul(istek.al("satici"));
        satici.basvuruyuReddet(Dogrulama.metin(istek.al("neden"), "Ret nedeni"));
        sgm.bildirimler().magazaReddedildi(satici);
        oturum.mesajVer(satici.getMagazaAdi() + " reddedildi, nedeni satıcıya mail ile gitti.");
        return MAGAZALAR;
    }

    private String askiyaAlVeyaAc(Istek istek, Oturum oturum) {
        Kullanici kullanici = sgm.kullaniciServisi().yonetilenKullaniciBul(istek.al("kullanici"));
        kullanici.setAskida(!kullanici.askidaMi());
        oturum.mesajVer(kullanici.getAd() + (kullanici.askidaMi() ? " askıya alındı." : " yeniden açıldı."));
        return KULLANICILAR;
    }

    private String siparisIlerlet(Istek istek, Oturum oturum) {
        AltSiparis altSiparis = sgm.siparisServisi().altSiparisBul(istek.al("alt"));
        durumIlerlet(altSiparis);
        oturum.mesajVer("Sipariş " + altSiparis.getId() + ": " + altSiparis.getDurum().getMetin());
        return SIPARISLER;
    }

    private String yorumSil(Istek istek, Oturum oturum) {
        sgm.yorumServisi().yorumSil(istek.al("yorum"));
        oturum.mesajVer("Yorum silindi.");
        return YORUMLAR;
    }

    private String soruSil(Istek istek, Oturum oturum) {
        sgm.soruServisi().soruSil(istek.al("soru"));
        oturum.mesajVer("Soru silindi.");
        return YORUMLAR;
    }

    private String kuponTanimla(Istek istek, Oturum oturum) {
        List<Kupon> yeniler = sgm
            .kuponServisi()
            .kuponTanimla(
                kuponMusterileri(istek.al("musteri")),
                istek.al("kuponKodu"),
                istek.al("tur").equals("TUTAR") ? Kupon.Tur.TUTAR : Kupon.Tur.YUZDE,
                istek.alFiyat("deger"),
                istek.al("enAzTutar").isEmpty() ? 0 : istek.alFiyat("enAzTutar"),
                sonGun(istek.al("sonGun"))
            );
        for (Kupon kupon : yeniler) sgm.bildirimler().kuponTanimlandi(kupon);
        oturum.mesajVer(yeniler.get(0).getKod() + " kuponu " + yeniler.size() + " hesaba tanımlandı.");
        return KUPONLAR;
    }

    private List<Musteri> kuponMusterileri(String secim) {
        List<Musteri> sonuc = new ArrayList<>();
        for (Kullanici kullanici : sgm.kullaniciServisi().yonetilenKullanicilar()) {
            boolean secildi = secim.equals("HEPSI") || kullanici.getId().equals(secim);
            if (secildi && kullanici instanceof Musteri) sonuc.add((Musteri) kullanici);
        }
        if (sonuc.isEmpty()) throw new IllegalArgumentException("Kuponun tanımlanacağı müşteriyi seç.");
        return sonuc;
    }

    private LocalDate sonGun(String deger) {
        try {
            return LocalDate.parse(deger);
        } catch (DateTimeParseException hata) {
            throw new IllegalArgumentException("Son kullanma gününü seç.");
        }
    }

    private String kuponSil(Istek istek, Oturum oturum) {
        Kupon kupon = sgm.kuponServisi().kuponSil(istek.al("kupon"));
        oturum.mesajVer(kupon.getKod() + " kuponu " + kupon.getMusteri().getAd() + " hesabından silindi.");
        return KUPONLAR;
    }

    private String mailBagla(Istek istek, Oturum oturum) throws IOException {
        sgm.epostaServisi().hesapBagla(istek.al("gmail"), istek.alHam("sifre"));
        oturum.mesajVer("Gmail bağlandı. Kendine bir deneme maili gönderdik, gelen kutunu kontrol et.");
        return MAIL;
    }

    private String mailKaldir(Oturum oturum) throws IOException {
        sgm.epostaServisi().hesabiKaldir();
        oturum.mesajVer("Gmail bağlantısı kaldırıldı, şifre dosyadan silindi.");
        return MAIL;
    }

    private Reklam reklam(Istek istek) {
        return sgm.reklamServisi().reklamBul(istek.al("reklam"));
    }

    private String reklamEkle(Istek istek, Oturum oturum) throws IOException {
        sgm.reklamServisi().reklamEkle(
            null,
            reklamKonumu(istek),
            istek.al("baslik"),
            istek.al("metin"),
            istek.al("link"),
            istek.alDosya("resim")
        );
        oturum.mesajVer("Reklam yayına alındı.");
        return REKLAMLAR;
    }

    private String reklamGuncelle(Istek istek, Oturum oturum) throws IOException {
        sgm.reklamServisi().reklamGuncelle(
            reklam(istek),
            reklamKonumu(istek),
            istek.al("baslik"),
            istek.al("metin"),
            istek.al("link"),
            istek.alDosya("resim")
        );
        oturum.mesajVer("Reklam güncellendi.");
        return REKLAMLAR;
    }

    private String reklamOnayla(Istek istek, Oturum oturum) {
        Reklam reklam = reklam(istek);
        sgm.reklamServisi().reklamOnayla(reklam);
        oturum.mesajVer(reklam.getBaslik() + " onaylandı.");
        return REKLAMLAR;
    }

    private String reklamReddet(Istek istek, Oturum oturum) {
        Reklam reklam = reklam(istek);
        sgm.reklamServisi().reklamReddet(reklam, istek.al("neden"));
        oturum.mesajVer(reklam.getBaslik() + " reddedildi, sahibi nedenini görecek.");
        return REKLAMLAR;
    }

    private String reklamYayiniDegistir(Istek istek, Oturum oturum) {
        Reklam reklam = reklam(istek);
        reklam.yayinDegistir();
        oturum.mesajVer(reklam.getBaslik() + (reklam.yayindaMi() ? " yayında." : " yayından kaldırıldı."));
        return REKLAMLAR;
    }

    private String reklamSil(Istek istek, Oturum oturum) {
        sgm.reklamServisi().reklamSil(reklam(istek));
        oturum.mesajVer("Reklam silindi.");
        return REKLAMLAR;
    }
}
