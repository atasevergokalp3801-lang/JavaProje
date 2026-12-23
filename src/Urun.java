// Urunun kendisi. Fiyat ve stok burada degil, Ilan sinifindadir.
public class Urun implements Kaydedilebilir {
    private final String id;
    private final String ad;
    private final String marka;
    private final String kategori;
    private String aciklama;
    private String resim; // veri/resimler icindeki dosyanin adi, fotograf yoksa bos

    public Urun(String id, String ad, String marka, String kategori, String resim, String aciklama) {
        this.id = id;
        this.ad = ad;
        this.marka = marka;
        this.kategori = kategori;
        this.resim = resim;
        this.aciklama = aciklama;
    }

    public String getId() { return id; }
    public String getAd() { return ad; }
    public String getMarka() { return marka; }
    public String getKategori() { return kategori; }
    public String getAciklama() { return aciklama; }
    public void setAciklama(String aciklama) { this.aciklama = aciklama; }
    public String getResim() { return resim; }
    public void setResim(String resim) { this.resim = resim; }
    public boolean resimVarMi() { return !resim.isEmpty(); }

    @Override
    public String satiraCevir() {
        return String.join(";", id, ad, marka, kategori, resim, aciklama);
    }
}
