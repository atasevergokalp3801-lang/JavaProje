// Bir urunun ya da saticinin puan ortalamasini hesaplar.
public class PuanOzeti {
    private int toplam;
    private int adet;

    public void ekle(int puan) {
        toplam += puan;
        adet++;
    }

    public int getAdet() { return adet; }

    public double getOrtalama() {
        return adet == 0 ? 0 : (double) toplam / adet;
    }
}
