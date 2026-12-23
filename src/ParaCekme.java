// Saticinin SGM bakiyesinden kendi hesabina yaptigi tek bir aktarim (demo).
public class ParaCekme implements Kaydedilebilir {
    private final String id;
    private final Satici satici;
    private final String tarih;
    private final double tutar;

    public ParaCekme(String id, Satici satici, String tarih, double tutar) {
        this.id = id;
        this.satici = satici;
        this.tarih = tarih;
        this.tutar = tutar;
    }

    public Satici getSatici() { return satici; }
    public String getTarih() { return tarih; }
    public double getTutar() { return tutar; }

    @Override
    public String satiraCevir() {
        return String.join(";", id, satici.getId(), tarih, String.valueOf(tutar));
    }
}
