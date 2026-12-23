import java.util.ArrayList;
import java.util.List;

// Musterinin verdigi siparis. Icinde her satici icin bir AltSiparis bulunur.
public class Siparis implements Kaydedilebilir {
    private final String id;
    private final Musteri musteri;
    private final String tarih;
    private final Odeme odeme;
    private final String adres;
    private final List<AltSiparis> altSiparisler = new ArrayList<>();

    public Siparis(String id, Musteri musteri, String tarih, Odeme odeme, String adres) {
        this.id = id;
        this.musteri = musteri;
        this.tarih = tarih;
        this.odeme = odeme;
        this.adres = adres;
    }

    public void altSiparisEkle(AltSiparis alt) { altSiparisler.add(alt); }

    public double getToplam() {
        double toplam = odeme.getEkUcret(); // hangi odeme sinifiysa onun ucreti gelir
        for (AltSiparis a : altSiparisler) toplam += a.getToplam();
        return toplam;
    }

    public String getId() { return id; }
    public Musteri getMusteri() { return musteri; }
    public String getTarih() { return tarih; }
    public Odeme getOdeme() { return odeme; }
    public String getAdres() { return adres; }
    public List<AltSiparis> getAltSiparisler() { return new ArrayList<>(altSiparisler); }

    @Override
    public String satiraCevir() {
        return String.join(";", id, musteri.getId(), tarih, odeme.getKod(), adres);
    }
}
