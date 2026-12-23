public class KartlaOdeme implements Odeme {
    private final Kart kart;

    public KartlaOdeme(Kart kart) {
        this.kart = kart;
    }

    @Override
    public String getKod() { return "KART:" + kart.getId(); }

    @Override
    public String getAd() { return kart.getAd() + " (•••• " + kart.getSonDort() + ")"; }

    @Override
    public double getEkUcret() { return 0; }

    @Override
    public void tahsilEt(double tutar) { kart.harca(tutar); }
}
