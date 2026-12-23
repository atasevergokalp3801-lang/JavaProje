// Soyut sinif: "new Kullanici()" yazilamaz, sadece alt siniflari olusturulur.
public abstract class Kullanici implements Kaydedilebilir {
    private final String id;
    private final String ad;
    private final String eposta;
    private final String sifre; // sifrenin ozeti, disaridan okunamaz, getSifre() bilerek yok

    private boolean askida; // yonetici durdurduysa true

    protected Kullanici(String id, String ad, String eposta, String sifre) {
        this.id = id;
        this.ad = ad;
        this.eposta = eposta;
        this.sifre = sifre;
    }

    // Her alt sinif kendi rolunu soyler (cok bicimlilik).
    public abstract String getRol();

    public boolean sifreDogruMu(String girilen) {
        return SifreAraci.dogruMu(girilen, sifre);
    }

    public boolean askidaMi() { return askida; }
    public void setAskida(boolean askida) { this.askida = askida; }

    // TXT satirinin sonuna yazilan "askida" sutunu.
    protected String askidaSutunu() { return askida ? "EVET" : "HAYIR"; }

    public String getId() { return id; }
    public String getAd() { return ad; }
    public String getEposta() { return eposta; }

    @Override
    public String satiraCevir() {
        return String.join(";", getRol(), id, ad, eposta, sifre);
    }
}
