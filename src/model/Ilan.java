package model;

public class Ilan implements Kaydedilebilir {

    public static final int AZ_STOK_SINIRI = 5;
    public static final int EN_YUKSEK_INDIRIM = 90;

    private final String id;
    private final Urun urun;
    private final Satici satici;
    private double fiyat;
    private int stok;
    private OnayDurumu durum = OnayDurumu.BEKLIYOR;
    private String redNedeni = "";
    private int indirim;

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

    public String getId() {
        return id;
    }

    public Urun getUrun() {
        return urun;
    }

    public Satici getSatici() {
        return satici;
    }

    public OnayDurumu getDurum() {
        return durum;
    }

    public String getRedNedeni() {
        return redNedeni;
    }

    public void durumDegistir(OnayDurumu durum, String redNedeni) {
        this.durum = durum;
        this.redNedeni = redNedeni;
    }

    public boolean yayindaMi() {
        return durum == OnayDurumu.YAYINDA && satici.aktifMi();
    }

    public double getListeFiyati() {
        return fiyat;
    }

    public int getIndirim() {
        return indirim;
    }

    public boolean indirimdeMi() {
        return indirim > 0;
    }

    public double getFiyat() {
        double net = Math.round(fiyat * (100 - indirim)) / 100.0;
        return Math.max(net, 0.01);
    }

    public String getStokYazisi() {
        if (stok == 0) return "Tükendi";
        if (stok == 1) return "Son ürün";
        if (stok <= AZ_STOK_SINIRI) return "Son " + stok + " ürün";
        return "Stok: " + stok;
    }

    public boolean stokUyarisiVarMi() {
        return stok <= AZ_STOK_SINIRI;
    }

    public boolean azKaldiMi() {
        return stok > 0 && stok <= AZ_STOK_SINIRI;
    }

    public int getStok() {
        return stok;
    }

    public void setFiyat(double fiyat) {
        if (!(fiyat > 0) || Double.isInfinite(fiyat)) {
            throw new IllegalArgumentException("Fiyat sıfırdan büyük olmalı.");
        }
        this.fiyat = fiyat;
    }

    public void guncelle(double yeniFiyat, int yeniStok, int yeniIndirim) {
        if (yeniIndirim < 0 || yeniIndirim > EN_YUKSEK_INDIRIM) {
            throw new IllegalArgumentException(
                "İndirim yüzde 0 ile " + EN_YUKSEK_INDIRIM + " arasında olmalı."
            );
        }
        if (yeniStok < 0) {
            throw new IllegalArgumentException("Stok negatif olamaz.");
        }
        setFiyat(yeniFiyat);
        this.stok = yeniStok;
        this.indirim = yeniIndirim;
    }

    public void stokArtir(int adet) {
        stok += adet;
    }

    public void stokDus(int adet) {
        if (adet <= 0 || adet > stok) {
            throw new IllegalArgumentException("Geçersiz adet. Mevcut stok: " + stok);
        }
        stok -= adet;
    }

    @Override
    public String satiraCevir() {
        return String.join(
            ";",
            id,
            urun.getId(),
            satici.getId(),
            String.valueOf(fiyat),
            String.valueOf(stok),
            String.valueOf(indirim),
            durum.name(),
            redNedeni
        );
    }
}
