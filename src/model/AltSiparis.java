package model;

import arac.Zaman;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

public class AltSiparis implements Kaydedilebilir {

    public static final double KOMISYON_ORANI = 0.10;
    public static final int IADE_SURESI_GUN = 14;

    private final String id;
    private final Siparis siparis;
    private final Satici satici;
    private SiparisDurumu durum;
    private String teslimTarihi;
    private Iade iade;
    private final List<SiparisKalemi> kalemler = new ArrayList<>();

    public AltSiparis(
        String id,
        Siparis siparis,
        Satici satici,
        SiparisDurumu durum,
        String teslimTarihi,
        Iade iade
    ) {
        this.id = id;
        this.siparis = siparis;
        this.satici = satici;
        this.durum = durum;
        this.teslimTarihi = teslimTarihi;
        this.iade = iade;
    }

    public void kalemEkle(SiparisKalemi kalem) {
        kalemler.add(kalem);
    }

    public double getToplam() {
        double toplam = 0;
        for (SiparisKalemi kalem : kalemler) toplam += kalem.getTutar();
        return toplam;
    }

    public double getIadeTutari() {
        return siparis.iadeTutari(this);
    }

    public double getKuponPayi() {
        return siparis.indirimPayi(this);
    }

    public boolean kapandiMi() {
        return durum.kapandiMi();
    }

    public double getKomisyon() {
        return Math.round(getToplam() * KOMISYON_ORANI * 100) / 100.0;
    }

    public double getSaticiyaKalan() {
        return getToplam() - getKomisyon();
    }

    public void durumIlerlet() {
        if (!durum.ilerleyebilirMi()) {
            throw new IllegalArgumentException("Bu siparişin durumu değiştirilemez: " + durum.getMetin());
        }
        durum = durum.sonraki();
        if (teslimEdildiMi()) {
            teslimTarihi = Zaman.simdi();
            satici.bakiyeEkle(getSaticiyaKalan());
        }
    }

    public boolean teslimEdildiMi() {
        return durum == SiparisDurumu.TESLIM_EDILDI;
    }

    public void iptalKontrolu() {
        switch (durum) {
            case HAZIRLANIYOR:
                return;
            case KARGODA:
                throw new IllegalArgumentException(
                    "Kargodaki sipariş iptal edilemez. Teslim aldıktan sonra " +
                        IADE_SURESI_GUN +
                        " gün içinde iade edebilirsin."
                );
            case TESLIM_EDILDI:
                throw new IllegalArgumentException("Teslim edilen sipariş iptal edilemez, iade edilebilir.");
            default:
                throw new IllegalArgumentException("Bu sipariş zaten kapanmış: " + durum.getMetin());
        }
    }

    public void iptalEt() {
        iptalKontrolu();
        durum = SiparisDurumu.IPTAL_EDILDI;
        urunleriVeParayiGeriVer();
    }

    public boolean iadeEdilebilirMi() {
        return teslimEdildiMi() && !LocalDateTime.now().isAfter(iadeSonTarihi());
    }

    public LocalDateTime iadeSonTarihi() {
        String baslangic = teslimTarihi.isEmpty() ? siparis.getTarih() : teslimTarihi;
        return Zaman.oku(baslangic).plusDays(IADE_SURESI_GUN);
    }

    public void iadeKontrolu() {
        if (!teslimEdildiMi()) {
            throw new IllegalArgumentException("Sadece teslim edilen sipariş iade edilebilir.");
        }
        if (!iadeEdilebilirMi()) {
            throw new IllegalArgumentException(IADE_SURESI_GUN + " günlük iade süresi doldu.");
        }
    }

    public void iadeTalepEt(String sebep) {
        iadeKontrolu();
        iade = Iade.baslat(sebep);
        durum = SiparisDurumu.IADE_BEKLENIYOR;
    }

    public void iadeUlasti() {
        durumBekle(SiparisDurumu.IADE_BEKLENIYOR);
        durum = SiparisDurumu.IADE_INCELENIYOR;
    }

    public void iadeKabulEt() {
        durumBekle(SiparisDurumu.IADE_INCELENIYOR);
        durum = SiparisDurumu.IADE_EDILDI;
        satici.iadeKes(getSaticiyaKalan());
        urunleriVeParayiGeriVer();
    }

    public void iadeReddet(String neden) {
        durumBekle(SiparisDurumu.IADE_INCELENIYOR);
        iade = iade.reddet(neden);
        durum = SiparisDurumu.IADE_REDDEDILDI;
    }

    private void durumBekle(SiparisDurumu beklenen) {
        if (durum != beklenen) {
            throw new IllegalArgumentException("Bu işlem yapılamaz. Siparişin durumu: " + durum.getMetin());
        }
    }

    private void urunleriVeParayiGeriVer() {
        for (SiparisKalemi kalem : kalemler) kalem.getIlan().stokArtir(kalem.getAdet());
        siparis.getOdeme().iadeEt(getIadeTutari());
    }

    public String getIadeAciklamasi() {
        if (siparis.getOdeme().pesinMi()) return "Ödemen kartına iade edildi.";
        if (
            durum == SiparisDurumu.IADE_EDILDI
        ) return "Kapıda ödediğin tutar, kuryeyle sana nakit gönderilecek.";
        return "Kapıda ödeme seçtiğin için senden para alınmadı.";
    }

    public String getId() {
        return id;
    }

    public Iade getIade() {
        return iade;
    }

    public Siparis getSiparis() {
        return siparis;
    }

    public Satici getSatici() {
        return satici;
    }

    public SiparisDurumu getDurum() {
        return durum;
    }

    public List<SiparisKalemi> getKalemler() {
        return new ArrayList<>(kalemler);
    }

    @Override
    public String satiraCevir() {
        return String.join(
            ";",
            id,
            siparis.getId(),
            satici.getId(),
            durum.name(),
            teslimTarihi,
            iade.satiraCevir()
        );
    }
}
