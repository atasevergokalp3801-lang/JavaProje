// Bir saticinin bir urunu kaca ve kac stokla sattigini tutar.
// Coklu satici yapisini saglayan sinif budur.
public class Ilan implements Kaydedilebilir {
    private final String id;
    private final Urun urun;
    private final Satici satici;
    private double fiyat;
    private int stok;
    private OnayDurumu durum = OnayDurumu.BEKLIYOR; // yeni ilan once onay bekler
    private String redNedeni = "";
    private int indirim; // yuzde, indirim yoksa 0

    public Ilan(String id, Urun urun, Satici satici, double fiyat, int stok, int indirim) {
        this.id = id;
        this.urun = urun;
        this.satici = satici;
        setFiyat(fiyat);
        if (stok < 0) {
            throw new IllegalArgumentException("Stok negatif olamaz.");
        }
        this.stok = stok;
        this.indirim = indirim;
    }

    public String getId() { return id; }
    public Urun getUrun() { return urun; }
    public Satici getSatici() { return satici; }
    public OnayDurumu getDurum() { return durum; }
    public String getRedNedeni() { return redNedeni; }

    public void durumDegistir(OnayDurumu durum, String redNedeni) {
        this.durum = durum;
        this.redNedeni = redNedeni;
    }

    // Musteri bu ilani gorebilir ve satin alabilir mi?
    public boolean yayindaMi() {
        return durum == OnayDurumu.YAYINDA && !satici.askidaMi();
    }

    public double getListeFiyati() { return fiyat; }
    public int getIndirim() { return indirim; }
    public boolean indirimdeMi() { return indirim > 0; }

    // Musterinin odeyecegi fiyat: indirim varsa dusulmus hali.
    public double getFiyat() {
        double net = Math.round(fiyat * (100 - indirim)) / 100.0;
        return Math.max(net, 0.01);
    }

    public String getStokYazisi() {
        if (stok == 0) return "Tükendi";
        if (stok == 1) return "Son ürün";
        if (stok <= 5) return "Son " + stok + " ürün";
        return "Stok: " + stok;
    }

    // Saticiya uyari: 5 veya daha az kaldi (tukenenler dahil).
    public boolean stokUyarisiVarMi() { return stok <= 5; }

    public boolean azKaldiMi() { return stok > 0 && stok <= 5; }

    public int getStok() { return stok; }

    public void setFiyat(double fiyat) {
        // "!(fiyat > 0)" NaN degerini de yakalar.
        if (!(fiyat > 0) || Double.isInfinite(fiyat)) {
            throw new IllegalArgumentException("Fiyat sıfırdan büyük olmalı.");
        }
        this.fiyat = fiyat;
    }

    // Butun degerler gecerliyse degistirir, biri hataliysa hepsi eski kalir.
    public void guncelle(double yeniFiyat, int yeniStok, int yeniIndirim) {
        if (yeniIndirim < 0 || yeniIndirim > 90) {
            throw new IllegalArgumentException("İndirim yüzde 0 ile 90 arasında olmalı.");
        }
        if (yeniStok < 0) {
            throw new IllegalArgumentException("Stok negatif olamaz.");
        }
        setFiyat(yeniFiyat);
        this.stok = yeniStok;
        this.indirim = yeniIndirim;
    }

    public void stokDus(int adet) {
        if (adet <= 0 || adet > stok) {
            throw new IllegalArgumentException("Geçersiz adet. Mevcut stok: " + stok);
        }
        stok -= adet;
    }

    // Nesnelerin tamamini degil, sadece numaralarini yazariz.
    @Override
    public String satiraCevir() {
        return String.join(";", id, urun.getId(), satici.getId(),
                String.valueOf(fiyat), String.valueOf(stok), String.valueOf(indirim),
                durum.name(), redNedeni);
    }
}
