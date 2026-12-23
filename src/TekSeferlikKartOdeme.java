// Kayitli olmayan kartla odeme simulasyonu. Bakiye tutulmadigi icin her odeme onaylanir.
// Kartin sadece son dort hanesi saklanir.
public class TekSeferlikKartOdeme implements Odeme {
    private final String sonDort;

    public TekSeferlikKartOdeme(String sonDort) {
        this.sonDort = sonDort;
    }

    @Override
    public String getKod() { return "TEKSEFER:" + sonDort; }

    @Override
    public String getAd() { return "Kayıtlı olmayan kart (•••• " + sonDort + ")"; }

    @Override
    public double getEkUcret() { return 0; }

    @Override
    public void tahsilEt(double tutar) { }
}
