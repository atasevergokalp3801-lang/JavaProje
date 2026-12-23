// Musterinin kaydettigi demo kart. Numaranin sadece son dort hanesi saklanir,
// CVV ise hic saklanmaz (gercek sitelerde de kural budur).
public class Kart implements Kaydedilebilir {
    private final String id;
    private final Musteri musteri;
    private final String ad;
    private final String numara; // "**** **** **** 1234"
    private final String skt;    // "AA/YY"
    private double bakiye;
    private boolean silindi;

    public Kart(String id, Musteri musteri, String ad, String numara, String skt, double bakiye, boolean silindi) {
        this.id = id;
        this.musteri = musteri;
        this.ad = ad;
        this.numara = "**** **** **** " + numara.substring(numara.length() - 4);
        this.skt = skt;
        this.bakiye = bakiye;
        this.silindi = silindi;
    }

    public String getId() { return id; }
    public Musteri getMusteri() { return musteri; }
    public String getAd() { return ad; }
    public String getNumara() { return numara; }
    public String getSonDort() { return numara.substring(numara.length() - 4); }
    public String getSkt() { return skt; }
    public double getBakiye() { return bakiye; }

    public boolean silindiMi() { return silindi; }

    // Kayit dosyadan cikmaz, sadece isaretlenir: eski siparisler bu karti gostermeye devam eder.
    public void sil() { silindi = true; }

    // Demo oldugu icin musteri butcesini kendisi belirler.
    public void setBakiye(double bakiye) {
        if (!(bakiye >= 0)) {
            throw new IllegalArgumentException("Bakiye negatif olamaz.");
        }
        this.bakiye = bakiye;
    }

    public boolean yeterliMi(double tutar) { return tutar <= bakiye; }

    public void harca(double tutar) {
        Dogrulama.skt(skt); // suresi dolmus kart kullanilamaz
        if (!yeterliMi(tutar)) {
            throw new IllegalArgumentException("Kart bakiyesi yetersiz. Başka kart seç veya bakiyeni artır.");
        }
        bakiye = Math.round((bakiye - tutar) * 100) / 100.0; // kurusa yuvarla
    }

    @Override
    public String satiraCevir() {
        return String.join(";", id, musteri.getId(), ad, numara, String.valueOf(bakiye), skt,
                silindi ? "EVET" : "HAYIR");
    }
}
