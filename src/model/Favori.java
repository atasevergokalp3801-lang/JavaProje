package model;

public class Favori implements Kaydedilebilir {

    private final Musteri musteri;
    private final Urun urun;

    public Favori(Musteri musteri, Urun urun) {
        this.musteri = musteri;
        this.urun = urun;
    }

    public Musteri getMusteri() {
        return musteri;
    }

    public Urun getUrun() {
        return urun;
    }

    @Override
    public String satiraCevir() {
        return musteri.getId() + ";" + urun.getId();
    }
}
