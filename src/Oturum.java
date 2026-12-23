// Siteyi acan bir ziyaretcinin bilgileri: kim oldugu ve sepeti.
public class Oturum {
    private Kullanici kullanici; // giris yapilmadiysa null
    private final Sepet sepet = new Sepet();
    private String mesaj;
    private boolean hata;

    public Kullanici getKullanici() { return kullanici; }
    public void setKullanici(Kullanici kullanici) { this.kullanici = kullanici; }

    // Ziyaretci ve musteri sepet kullanir, satici ve admin kullanmaz.
    public boolean alisverisYapabilirMi() {
        return kullanici == null || kullanici instanceof Musteri;
    }

    public Sepet getSepet() { return sepet; }

    public void mesajVer(String mesaj, boolean hata) {
        this.mesaj = mesaj;
        this.hata = hata;
    }

    public boolean isHata() { return hata; }

    // Mesaj bir kez gosterilir, sonra silinir.
    public String mesajiAl() {
        String m = mesaj;
        mesaj = null;
        return m;
    }
}
