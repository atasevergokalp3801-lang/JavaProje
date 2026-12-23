// Musterinin bir ilan hakkinda saticiya sordugu soru ve saticinin cevabi.
public class Soru implements Kaydedilebilir {
    private final String id;
    private final Musteri musteri;
    private final Ilan ilan;
    private final String tarih;
    private final String soru;
    private String cevap; // cevaplanmadiysa bos

    public Soru(String id, Musteri musteri, Ilan ilan, String tarih, String soru, String cevap) {
        this.id = id;
        this.musteri = musteri;
        this.ilan = ilan;
        this.tarih = tarih;
        this.soru = soru;
        this.cevap = cevap;
    }

    public String getId() { return id; }
    public Musteri getMusteri() { return musteri; }
    public Ilan getIlan() { return ilan; }
    public String getTarih() { return tarih; }
    public String getSoru() { return soru; }
    public String getCevap() { return cevap; }
    public boolean cevaplandiMi() { return !cevap.isEmpty(); }

    public void cevapla(String cevap) { this.cevap = cevap; }

    @Override
    public String satiraCevir() {
        return String.join(";", id, musteri.getId(), ilan.getId(), tarih, soru, cevap);
    }
}
