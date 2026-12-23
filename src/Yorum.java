// Musterinin teslim aldigi bir urun icin degerlendirmesi.
// Ilan hem urunu hem saticiyi bildigi icin ikisine ayri puan verilir.
public class Yorum implements Kaydedilebilir {
    private final String id;
    private final Musteri musteri;
    private final Ilan ilan;
    private final int urunPuani;
    private final int saticiPuani;
    private final String tarih;
    private final String metin; // bos olabilir

    public Yorum(String id, Musteri musteri, Ilan ilan, int urunPuani, int saticiPuani,
                 String tarih, String metin) {
        if (urunPuani < 1 || urunPuani > 5 || saticiPuani < 1 || saticiPuani > 5) {
            throw new IllegalArgumentException("Puan 1 ile 5 yıldız arasında olmalı.");
        }
        this.id = id;
        this.musteri = musteri;
        this.ilan = ilan;
        this.urunPuani = urunPuani;
        this.saticiPuani = saticiPuani;
        this.tarih = tarih;
        this.metin = metin;
    }

    public String getId() { return id; }
    public Musteri getMusteri() { return musteri; }
    public Ilan getIlan() { return ilan; }
    public int getUrunPuani() { return urunPuani; }
    public int getSaticiPuani() { return saticiPuani; }
    public String getTarih() { return tarih; }
    public String getMetin() { return metin; }

    @Override
    public String satiraCevir() {
        return String.join(";", id, musteri.getId(), ilan.getId(), String.valueOf(urunPuani),
                String.valueOf(saticiPuani), tarih, metin);
    }
}
