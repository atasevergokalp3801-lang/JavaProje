public class Satici extends Kullanici {
    private final String magazaAdi;
    private double bakiye;

    public Satici(String id, String ad, String eposta, String sifre,
                  String magazaAdi, double bakiye) {
        super(id, ad, eposta, sifre);
        this.magazaAdi = magazaAdi;
        this.bakiye = bakiye;
    }

    public String getMagazaAdi() { return magazaAdi; }
    public double getBakiye() { return bakiye; }

    // Bakiye dogrudan degistirilemez, sadece bu metotla artar (kapsulleme).
    public void bakiyeEkle(double tutar) {
        if (tutar <= 0) {
            throw new IllegalArgumentException("Tutar sifirdan buyuk olmali.");
        }
        bakiye = Math.round((bakiye + tutar) * 100) / 100.0; // kurusa yuvarla
    }

    public void paraCek(double tutar) {
        if (!(tutar > 0) || tutar > bakiye) {
            throw new IllegalArgumentException("Çekilecek tutar sıfırdan büyük olmalı ve bakiyeni aşmamalı.");
        }
        bakiye = Math.round((bakiye - tutar) * 100) / 100.0;
    }

    @Override
    public String getRol() { return "SATICI"; }

    @Override
    public String satiraCevir() {
        return super.satiraCevir() + ";;" + magazaAdi + ";" + bakiye + ";" + askidaSutunu();
    }
}
