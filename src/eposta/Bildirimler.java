package eposta;

import static eposta.MailSablonu.bilgiTablosu;
import static eposta.MailSablonu.kalemTablosu;
import static eposta.MailSablonu.kod;
import static eposta.MailSablonu.paragraf;
import static sayfa.Html.guvenli;
import static sayfa.Html.kuponAciklamasi;
import static sayfa.Html.para;
import static sayfa.Html.ucretSatirlari;

import arac.Zaman;
import java.util.ArrayList;
import java.util.List;
import model.AltSiparis;
import model.Kullanici;
import model.Kupon;
import model.Satici;
import model.Siparis;

public class Bildirimler {

    private final EpostaServisi servis;

    public Bildirimler(EpostaServisi servis) {
        this.servis = servis;
    }

    public Eposta kodGonder(
        Gonderen gonderen,
        String alici,
        String baslik,
        String aciklama,
        String kod,
        int dakika
    ) {
        String icerik =
            paragraf(guvenli(aciklama)) +
            kod(kod) +
            paragraf(
                "Kod " +
                    dakika +
                    " dakika geçerli. Kimseyle paylaşma. Bu işlemi sen başlatmadıysan bu maili dikkate alma."
            );
        return yolla(gonderen, alici, baslik + " doğrulama kodu", baslik + " doğrulama kodun", icerik);
    }

    public void sifreDegisti(Kullanici kullanici) {
        yolla(
            Gonderen.SGM,
            kullanici.getEposta(),
            "SGM şifren değişti",
            "Şifren değişti",
            paragraf("Hesabının şifresi " + Zaman.simdi() + " tarihinde değiştirildi.") +
                paragraf(
                    "Bunu sen yapmadıysan giriş sayfasındaki Şifremi unuttum ile hemen yeni şifre belirle."
                )
        );
    }

    public void siparisAlindi(Siparis siparis) {
        StringBuilder icerik = new StringBuilder(
            paragraf(
                "Merhaba " +
                    guvenli(siparis.getMusteri().getAd()) +
                    ", siparişini aldık ve mağazalara ilettik. Faturan bu mailin ekinde."
            )
        );
        for (AltSiparis altSiparis : siparis.getAltSiparisler()) {
            icerik.append(kalemTablosu(altSiparis));
            magazayaHaberVer(altSiparis);
        }
        List<String[]> satirlar = new ArrayList<>(ucretSatirlari(siparis.getUcretler()));
        satirlar.add(new String[] {
            "<strong>Toplam</strong>",
            "<strong>" + para(siparis.getToplam()) + "</strong>",
        });
        satirlar.add(new String[] { "Ödeme", guvenli(siparis.getOdeme().getAd()) });
        satirlar.add(new String[] { "Teslimat adresi", guvenli(siparis.getAdres()) });
        icerik.append(bilgiTablosu(satirlar.toArray(new String[0][])));
        Eposta eposta = hazirla(
            Gonderen.SGM,
            siparis.getMusteri().getEposta(),
            "Siparişin alındı: " + siparis.getId(),
            "Sipariş özeti: " + siparis.getId(),
            icerik.toString()
        );
        eposta.ekKoy(Fatura.dosyaAdi(siparis), Fatura.olustur(siparis));
        servis.gonder(eposta);
    }

    private void magazayaHaberVer(AltSiparis altSiparis) {
        String icerik =
            paragraf(
                "Mağazanızdan yeni bir sipariş verildi. Hazırlayınca Mağazam sayfasından kargoya verin."
            ) +
            kalemTablosu(altSiparis) +
            bilgiTablosu(new String[][] {
                { "Alıcı", guvenli(altSiparis.getSiparis().getMusteri().getAd()) },
                { "Teslimat adresi", guvenli(altSiparis.getSiparis().getAdres()) },
                { "Komisyon sonrası size kalan", para(altSiparis.getSaticiyaKalan()) },
            });
        yolla(
            Gonderen.SGM,
            altSiparis.getSatici().getEposta(),
            "Hesabınızda yeni sipariş var: " + altSiparis.getId(),
            "Hesabınızda yeni sipariş var",
            icerik
        );
    }

    public void siparisTeslimEdildi(AltSiparis altSiparis) {
        String magaza = guvenli(altSiparis.getSatici().getMagazaAdi());
        musteriyeYaz(
            altSiparis,
            "Siparişin teslim edildi",
            paragraf(altSiparis.getId() + " numaralı " + magaza + " siparişin teslim edildi.") +
                kalemTablosu(altSiparis) +
                paragraf("Son iade günü: " + Zaman.gun(altSiparis.iadeSonTarihi())) +
                paragraf("Siparişlerim sayfasından ürüne ve mağazaya puan verebilirsin.")
        );
    }

    public void siparisIptalEdildi(AltSiparis altSiparis) {
        musteriyeSonuc(altSiparis, "Siparişin iptal edildi", "isteğin üzerine iptal edildi.");
        magazayaYaz(
            altSiparis,
            "Sipariş iptal edildi",
            paragraf(
                "Müşteri aşağıdaki siparişi iptal etti. Ürünleri kargoya verme, stokların geri eklendi."
            ) + kalemTablosu(altSiparis)
        );
        paraIadesiBildir(altSiparis);
    }

    public void iadeTalepEdildi(AltSiparis altSiparis) {
        String kargoKodu = "<strong>" + altSiparis.getIade().getKargoKodu() + "</strong>";
        String sebep = "İade sebebi: " + guvenli(altSiparis.getIade().getSebep());
        musteriyeYaz(
            altSiparis,
            "İade talebin alındı",
            paragraf("İade kargo kodun: " + kargoKodu) +
                paragraf("Ürünü paketle, kargo şubesine bu kodla ver. Kargo ücreti ödemezsin.") +
                kalemTablosu(altSiparis) +
                paragraf(sebep)
        );
        magazayaYaz(
            altSiparis,
            "Yeni iade talebi",
            paragraf(
                "Müşteri aşağıdaki siparişi iade etmek istiyor. Ürün gelince Mağazam sayfasından işaretle."
            ) +
                kalemTablosu(altSiparis) +
                paragraf(sebep) +
                paragraf("İade kargo kodu: " + kargoKodu)
        );
    }

    public void iadeUlasti(AltSiparis altSiparis) {
        musteriyeYaz(
            altSiparis,
            "İaden mağazaya ulaştı",
            paragraf("Mağaza ürünü teslim aldı ve inceliyor. Sonucu mail ile haber vereceğiz.") +
                kalemTablosu(altSiparis)
        );
    }

    public void iadeKabulEdildi(AltSiparis altSiparis) {
        musteriyeSonuc(altSiparis, "İaden kabul edildi", "için iaden kabul edildi.");
        magazayaYaz(
            altSiparis,
            "İadeyi kabul ettin",
            paragraf(
                para(altSiparis.getSaticiyaKalan()) + " bakiyenden düşüldü, ürünler stoğuna geri eklendi."
            ) + kalemTablosu(altSiparis)
        );
        paraIadesiBildir(altSiparis);
    }

    public void iadeReddedildi(AltSiparis altSiparis) {
        musteriyeYaz(
            altSiparis,
            "İaden reddedildi",
            paragraf("Mağaza iadeni kabul etmedi. Ürün sana geri gönderilecek.") +
                paragraf("Mağazanın açıklaması: " + guvenli(altSiparis.getIade().getRetNedeni())) +
                kalemTablosu(altSiparis)
        );
    }

    private void musteriyeYaz(AltSiparis altSiparis, String baslik, String icerik) {
        String alici = altSiparis.getSiparis().getMusteri().getEposta();
        yolla(Gonderen.SGM, alici, baslik + ": " + altSiparis.getId(), baslik, icerik);
    }

    private void magazayaYaz(AltSiparis altSiparis, String baslik, String icerik) {
        String alici = altSiparis.getSatici().getEposta();
        yolla(Gonderen.SGM, alici, baslik + ": " + altSiparis.getId(), baslik, icerik);
    }

    private void musteriyeSonuc(AltSiparis altSiparis, String baslik, String sonuc) {
        String magaza = guvenli(altSiparis.getSatici().getMagazaAdi());
        musteriyeYaz(
            altSiparis,
            baslik,
            paragraf(altSiparis.getId() + " numaralı " + magaza + " siparişin " + sonuc) +
                kalemTablosu(altSiparis) +
                paragraf(altSiparis.getIadeAciklamasi())
        );
    }

    private void paraIadesiBildir(AltSiparis altSiparis) {
        Siparis siparis = altSiparis.getSiparis();
        if (!siparis.getOdeme().pesinMi()) return;
        yolla(
            Gonderen.MARMARA_BANK,
            siparis.getMusteri().getEposta(),
            "Paranız iade edildi: " + para(altSiparis.getIadeTutari()),
            "Paranız iade edildi",
            bilgiTablosu(new String[][] {
                { "İş yeri", "SGM" },
                { "Sipariş", altSiparis.getId() },
                { "Kart", guvenli(siparis.getOdeme().getAd()) },
                {
                    "<strong>İade tutarı</strong>",
                    "<strong>" + para(altSiparis.getIadeTutari()) + "</strong>",
                },
            })
        );
    }

    public void magazaBasvurusuYapildi(Satici satici) {
        String magaza = guvenli(satici.getMagazaAdi());
        yolla(
            Gonderen.SGM,
            satici.getEposta(),
            "Mağaza başvurun alındı",
            "Mağaza başvurun alındı",
            paragraf(magaza + " için başvurun yöneticiye iletildi. Sonucu mail ile haber vereceğiz.")
        );
        yolla(
            Gonderen.SGM,
            servis.bagliHesap(),
            "Yeni mağaza başvurusu: " + satici.getMagazaAdi(),
            "Onay bekleyen mağaza başvurusu",
            bilgiTablosu(new String[][] {
                { "Mağaza", magaza },
                { "Yetkili kişi", guvenli(satici.getAd()) },
                { "E-posta", guvenli(satici.getEposta()) },
                { "Telefon", satici.getBasvuru().getTelefon() },
                { "T.C. kimlik no", satici.getBasvuru().getGizliTcKimlik() },
            }) + paragraf("Yönetim panelindeki Mağaza başvuruları sekmesinden onayla veya reddet.")
        );
    }

    public void magazaOnaylandi(Satici satici) {
        yolla(
            Gonderen.SGM,
            satici.getEposta(),
            "Mağazan onaylandı",
            "Mağazan onaylandı",
            paragraf(
                guvenli(satici.getMagazaAdi()) + " açıldı. Mağazam sayfasından ilk ürününü ekleyebilirsin."
            )
        );
    }

    public void magazaReddedildi(Satici satici) {
        yolla(
            Gonderen.SGM,
            satici.getEposta(),
            "Mağaza başvurun reddedildi",
            "Mağaza başvurun reddedildi",
            paragraf("Yöneticinin açıklaması: " + guvenli(satici.getBasvuru().getRedNedeni())) +
                paragraf("Mağazam sayfasından bilgilerini düzeltip yeniden başvurabilirsin.")
        );
    }

    public void paraCekildi(Satici satici, double tutar) {
        yolla(
            Gonderen.MARMARA_BANK,
            satici.getEposta(),
            "Paranız çekildi: " + para(tutar),
            "Paranız hesabınıza geçti",
            bilgiTablosu(new String[][] {
                { "Hesap sahibi", guvenli(satici.getAd()) },
                { "Gönderen", "SGM, " + guvenli(satici.getMagazaAdi()) },
                { "<strong>Tutar</strong>", "<strong>" + para(tutar) + "</strong>" },
                { "SGM’de kalan bakiye", para(satici.getBakiye()) },
            })
        );
    }

    public void kuponTanimlandi(Kupon kupon) {
        yolla(
            Gonderen.SGM,
            kupon.getMusteri().getEposta(),
            "Yeni kuponun var: " + kupon.getKod(),
            "Hesabına kupon tanımlandı",
            paragraf(kuponAciklamasi(kupon)) +
                paragraf("Kupon kodun: <strong>" + kupon.getKod() + "</strong>") +
                paragraf("Kodu ödeme ekranındaki kupon kutusuna yazıp Uygula’ya bas.")
        );
    }

    public void hesapSilindi(Kullanici kullanici) {
        yolla(
            Gonderen.SGM,
            kullanici.getEposta(),
            "SGM hesabın silindi",
            "Hesabın silindi",
            paragraf(
                "Adın, e-posta adresin ve adresin hesabından kaldırıldı. Aynı mail adresiyle istediğin zaman yeniden üye olabilirsin."
            )
        );
    }

    private Eposta yolla(Gonderen gonderen, String alici, String konu, String baslik, String icerik) {
        Eposta eposta = hazirla(gonderen, alici, konu, baslik, icerik);
        servis.gonder(eposta);
        return eposta;
    }

    private Eposta hazirla(Gonderen gonderen, String alici, String konu, String baslik, String icerik) {
        return new Eposta(gonderen, alici, konu, MailSablonu.olustur(gonderen, baslik, icerik));
    }
}
