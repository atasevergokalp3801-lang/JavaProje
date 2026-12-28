package islem;

import static sayfa.Html.para;

import arac.Dogrulama;
import java.io.IOException;
import model.AltSiparis;
import model.Ilan;
import model.Satici;
import model.Urun;
import sayfa.SaticiSayfalari;
import servis.SGM;
import web.BankaOnayi;
import web.Istek;
import web.Oturum;
import web.ParaCekmeOnayi;

public class SaticiIslemleri extends Islemler {

    private static final String PARA_CEKME = "/satici/para-cek";

    private final SaticiSayfalari sayfalar;

    public SaticiIslemleri(SGM sgm) {
        super(sgm);
        this.sayfalar = new SaticiSayfalari(sgm);
    }

    @Override
    public String sayfaGoster(Istek istek, Oturum oturum) {
        switch (istek.getYol()) {
            case "/satici":
                Satici satici = magazaSahibi(oturum);
                return satici.onayliMi()
                    ? sayfalar.saticiPaneli(oturum, satici)
                    : sayfalar.basvuruSayfasi(oturum, satici);
            case PARA_CEKME:
                return sayfalar.paraCekmeSayfasi(oturum, satici(oturum));
            default:
                return null;
        }
    }

    @Override
    public String islemYap(Istek istek, Oturum oturum) throws IOException {
        switch (istek.getYol()) {
            case "/satici/basvuru":
                basvuruyuYenile(istek, oturum);
                break;
            case "/satici/urun":
                yeniUrunEkle(istek, oturum);
                break;
            case "/satici/ilan":
                ilanEkle(istek, oturum);
                break;
            case "/satici/guncelle":
                ilanGuncelle(istek, oturum);
                break;
            case "/satici/onaya-gonder":
                tekrarOnayaGonder(istek, oturum);
                break;
            case "/satici/resim":
                resimEkle(istek, oturum);
                break;
            case "/satici/aciklama":
                aciklamaDegistir(istek, oturum);
                break;
            case "/satici/durum":
                siparisIlerlet(istek, oturum);
                break;
            case "/satici/iade/ulasti":
                iadeUlasti(istek, oturum);
                break;
            case "/satici/iade/kabul":
                iadeKabulEt(istek, oturum);
                break;
            case "/satici/iade/ret":
                iadeReddet(istek, oturum);
                break;
            case "/satici/cevap":
                soruCevapla(istek, oturum);
                break;
            case PARA_CEKME:
                return paraCekmeyiBaslat(istek, oturum);
            default:
                return null;
        }
        return "/satici";
    }

    private void basvuruyuYenile(Istek istek, Oturum oturum) {
        Satici satici = magazaSahibi(oturum);
        sgm.kullaniciServisi().basvuruyuYenile(satici, istek.al("magaza"), magazaBasvurusu(istek));
        sgm.bildirimler().magazaBasvurusuYapildi(satici);
        oturum.mesajVer("Başvurun yeniden yöneticiye iletildi.");
    }

    private void yeniUrunEkle(Istek istek, Oturum oturum) throws IOException {
        Satici satici = satici(oturum);
        double fiyat = istek.alFiyat("fiyat");
        int stok = istek.alTamSayi("stok");
        byte[] resim = istek.alDosya("resim");
        if (fiyat <= 0 || stok < 0) {
            throw new IllegalArgumentException("Fiyat sıfırdan büyük olmalı, stok negatif olamaz.");
        }
        if (resim.length > 0) sgm.resimServisi().resimTuru(resim);

        Urun urun = sgm
            .urunServisi()
            .urunEkle(istek.al("ad"), istek.al("marka"), istek.al("kategori"), istek.al("aciklama"));
        sgm.urunServisi().ilanEkle(urun, satici, fiyat, stok);
        if (resim.length > 0) sgm.urunServisi().resimEkle(satici, urun, resim);
        oturum.mesajVer("Ürünün onaya gönderildi. Yönetici onaylayınca satışa çıkacak.");
    }

    private void ilanEkle(Istek istek, Oturum oturum) {
        Urun urun = sgm.urunServisi().urunBul(istek.al("urun"));
        sgm.urunServisi().ilanEkle(urun, satici(oturum), istek.alFiyat("fiyat"), istek.alTamSayi("stok"));
        oturum.mesajVer("İlanın onaya gönderildi. Yönetici onaylayınca satışa çıkacak.");
    }

    private void ilanGuncelle(Istek istek, Oturum oturum) {
        Ilan ilan = sgm.urunServisi().ilanBul(istek.al("ilan"));
        if (ilan.getSatici() != satici(oturum)) {
            throw new IllegalArgumentException("Bu ilan sana ait değil.");
        }
        ilan.guncelle(istek.alFiyat("fiyat"), istek.alTamSayi("stok"), istek.alTamSayi("indirim"));
        oturum.mesajVer(ilan.getUrun().getAd() + " güncellendi.");
    }

    private void tekrarOnayaGonder(Istek istek, Oturum oturum) {
        sgm.urunServisi().tekrarOnayaGonder(satici(oturum), sgm.urunServisi().ilanBul(istek.al("ilan")));
        oturum.mesajVer("İlan yeniden onaya gönderildi.");
    }

    private void resimEkle(Istek istek, Oturum oturum) throws IOException {
        Urun urun = sgm.urunServisi().urunBul(istek.al("urun"));
        sgm.urunServisi().resimEkle(satici(oturum), urun, istek.alDosya("resim"));
        oturum.mesajVer(urun.getAd() + " fotoğrafı kaydedildi.");
    }

    private void aciklamaDegistir(Istek istek, Oturum oturum) {
        Urun urun = sgm.urunServisi().urunBul(istek.al("urun"));
        sgm.urunServisi().aciklamaDegistir(satici(oturum), urun, istek.al("aciklama"));
        oturum.mesajVer("Açıklama kaydedildi.");
    }

    private AltSiparis magazaninSiparisi(Istek istek, Oturum oturum) {
        return sgm.siparisServisi().magazaninSiparisiniBul(satici(oturum), istek.al("alt"));
    }

    private void siparisIlerlet(Istek istek, Oturum oturum) {
        AltSiparis altSiparis = magazaninSiparisi(istek, oturum);
        durumIlerlet(altSiparis);
        oturum.mesajVer("Sipariş durumu: " + altSiparis.getDurum().getMetin());
    }

    private void iadeUlasti(Istek istek, Oturum oturum) {
        AltSiparis altSiparis = magazaninSiparisi(istek, oturum);
        altSiparis.iadeUlasti();
        sgm.bildirimler().iadeUlasti(altSiparis);
        oturum.mesajVer("İade eline ulaştı olarak işaretlendi. Ürünü inceleyip kabul et veya reddet.");
    }

    private void iadeKabulEt(Istek istek, Oturum oturum) {
        AltSiparis altSiparis = magazaninSiparisi(istek, oturum);
        altSiparis.iadeKabulEt();
        sgm.bildirimler().iadeKabulEdildi(altSiparis);
        oturum.mesajVer("İade kabul edildi. " + para(altSiparis.getSaticiyaKalan()) + " bakiyenden düşüldü.");
    }

    private void iadeReddet(Istek istek, Oturum oturum) {
        AltSiparis altSiparis = magazaninSiparisi(istek, oturum);
        altSiparis.iadeReddet(Dogrulama.metin(istek.al("neden"), "Ret nedeni"));
        sgm.bildirimler().iadeReddedildi(altSiparis);
        oturum.mesajVer("İade reddedildi. Müşteriye nedenini mail attık, ürünü geri gönder.");
    }

    private void soruCevapla(Istek istek, Oturum oturum) {
        sgm.soruServisi().soruCevapla(satici(oturum), istek.al("soru"), istek.al("cevap"));
        oturum.mesajVer("Cevabın yayınlandı.");
    }

    private String paraCekmeyiBaslat(Istek istek, Oturum oturum) {
        Satici satici = satici(oturum);
        double tutar = istek.alFiyat("tutar");
        satici.cekmeKontrolu(tutar);
        kodIste(
            oturum,
            new ParaCekmeOnayi(satici, tutar, PARA_CEKME, yeniIstek -> {
                sgm.kartServisi().paraCek(satici, tutar);
                sgm.bildirimler().paraCekildi(satici, tutar);
                oturum.mesajVer(para(tutar) + " MarmaraBank hesabına aktarıldı.");
                return BankaOnayi.AKTARIM_SONUCU;
            })
        );
        return BankaOnayi.YONLENDIRME;
    }
}
