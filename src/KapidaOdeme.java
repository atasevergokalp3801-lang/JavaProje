public class KapidaOdeme implements Odeme {
    @Override
    public String getKod() { return "KAPIDA"; }

    @Override
    public String getAd() { return "Kapıda ödeme"; }

    // Kapida odemede sabit hizmet bedeli alinir.
    @Override
    public double getEkUcret() { return 20; }

    // Parayi teslimatta kurye alir, siparis aninda yapilacak bir sey yok.
    @Override
    public void tahsilEt(double tutar) { }
}
