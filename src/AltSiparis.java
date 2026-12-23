import java.util.ArrayList;
import java.util.List;

// Bir siparisin tek bir saticiya ait parcasi.
public class AltSiparis implements Kaydedilebilir {
    public static final double KOMISYON_ORANI = 0.10;

    private final String id;
    private final Siparis siparis;
    private final Satici satici;
    private SiparisDurumu durum;
    private final List<SiparisKalemi> kalemler = new ArrayList<>();

    public AltSiparis(String id, Siparis siparis, Satici satici, SiparisDurumu durum) {
        this.id = id;
        this.siparis = siparis;
        this.satici = satici;
        this.durum = durum;
    }

    public void kalemEkle(SiparisKalemi kalem) { kalemler.add(kalem); }

    public double getToplam() {
        double toplam = 0;
        for (SiparisKalemi k : kalemler) toplam += k.getTutar();
        return toplam;
    }

    public double getKomisyon() {
        return Math.round(getToplam() * KOMISYON_ORANI * 100) / 100.0; // kurusa yuvarla
    }

    public double getSaticiyaKalan() { return getToplam() - getKomisyon(); }

    // Teslim edilince satici parasini komisyon dusulmus olarak alir.
    public void durumIlerlet() {
        if (durum.sonMu()) {
            throw new IllegalArgumentException("Bu sipariş zaten teslim edildi.");
        }
        durum = durum.sonraki();
        if (durum.sonMu()) {
            satici.bakiyeEkle(getSaticiyaKalan());
        }
    }

    public String getId() { return id; }
    public Siparis getSiparis() { return siparis; }
    public Satici getSatici() { return satici; }
    public SiparisDurumu getDurum() { return durum; }
    public List<SiparisKalemi> getKalemler() { return new ArrayList<>(kalemler); }

    @Override
    public String satiraCevir() {
        return String.join(";", id, siparis.getId(), satici.getId(), durum.name());
    }
}
