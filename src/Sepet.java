import java.util.LinkedHashMap;
import java.util.Map;

// Hangi ilandan kac adet alinacagini tutar. Farkli saticilarin ilanlari ayni sepette olabilir.
public class Sepet {
    private final Map<Ilan, Integer> kalemler = new LinkedHashMap<>();

    public void ekle(Ilan ilan, int adet) {
        if (!ilan.yayindaMi()) throw new IllegalArgumentException("Bu ilan şu an satışta değil.");
        int mevcut = kalemler.containsKey(ilan) ? kalemler.get(ilan) : 0;
        if (adet <= 0 || adet > ilan.getStok() - mevcut) {
            throw new IllegalArgumentException("Bu adet eklenemez. Mağazadaki stok: " + ilan.getStok());
        }
        kalemler.put(ilan, mevcut + adet);
    }

    public void cikar(Ilan ilan) { kalemler.remove(ilan); }

    public void bosalt() { kalemler.clear(); }

    public boolean bosMu() { return kalemler.isEmpty(); }

    public Map<Ilan, Integer> getKalemler() { return new LinkedHashMap<>(kalemler); }

    public int toplamAdet() {
        int toplam = 0;
        for (int adet : kalemler.values()) toplam += adet;
        return toplam;
    }

    public double toplamTutar() {
        double toplam = 0;
        for (Map.Entry<Ilan, Integer> k : kalemler.entrySet()) {
            toplam += k.getKey().getFiyat() * k.getValue();
        }
        return toplam;
    }
}
