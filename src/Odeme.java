// Odeme yontemlerinin ortak arayuzu. Yeni yontem eklemek icin yeni sinif yazmak yeter.
public interface Odeme {
    String getKod();
    String getAd();
    double getEkUcret();
    void tahsilEt(double tutar); // para alinamazsa hata firlatir, siparis olusmaz
}
