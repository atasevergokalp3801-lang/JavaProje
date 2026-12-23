// Siparisteki tek bir satir. Fiyat burada ayrica saklanir:
// satici sonradan zam yapsa bile eski siparis degismez.
public class SiparisKalemi implements Kaydedilebilir {
    private final String altSiparisId;
    private final Ilan ilan;
    private final int adet;
    private final double birimFiyat;

    public SiparisKalemi(String altSiparisId, Ilan ilan, int adet, double birimFiyat) {
        this.altSiparisId = altSiparisId;
        this.ilan = ilan;
        this.adet = adet;
        this.birimFiyat = birimFiyat;
    }

    public Ilan getIlan() { return ilan; }
    public int getAdet() { return adet; }
    public double getTutar() { return birimFiyat * adet; }

    @Override
    public String satiraCevir() {
        return String.join(";", altSiparisId, ilan.getId(),
                String.valueOf(adet), String.valueOf(birimFiyat));
    }
}
