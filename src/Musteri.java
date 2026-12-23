public class Musteri extends Kullanici {
    private final String adres;

    public Musteri(String id, String ad, String eposta, String sifre, String adres) {
        super(id, ad, eposta, sifre);
        this.adres = adres;
    }

    public String getAdres() { return adres; }

    @Override
    public String getRol() { return "MUSTERI"; }

    // Ortak alanlari ust sinif yazar. Magaza ve bakiye sutunlari musteride bos kalir.
    @Override
    public String satiraCevir() {
        return super.satiraCevir() + ";" + adres + ";;;" + askidaSutunu();
    }
}
