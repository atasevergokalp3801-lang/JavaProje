// Sayfanin sol veya sag kenarinda gosterilen reklam.
public class Reklam implements Kaydedilebilir {
    private final String id;
    private ReklamKonumu konum;
    private String baslik;
    private String metin; // bos olabilir
    private String link;  // bos olabilir
    private String resim; // veri/resimler icindeki dosyanin adi, yoksa bos
    private boolean yayinda;
    private final Kullanici sahip; // talebi veren kisi, admin eklediyse null
    private OnayDurumu durum;
    private String redNedeni = "";

    public Reklam(String id, ReklamKonumu konum, String baslik, String metin, String link,
                  String resim, boolean yayinda, Kullanici sahip, OnayDurumu durum) {
        this.id = id;
        this.resim = resim;
        this.yayinda = yayinda;
        this.sahip = sahip;
        this.durum = durum;
        guncelle(konum, baslik, metin, link);
    }

    public final void guncelle(ReklamKonumu konum, String baslik, String metin, String link) {
        this.konum = konum;
        this.baslik = baslik;
        this.metin = metin;
        this.link = link;
    }

    public String getId() { return id; }
    public ReklamKonumu getKonum() { return konum; }
    public String getBaslik() { return baslik; }
    public String getMetin() { return metin; }
    public String getLink() { return link; }
    public String getResim() { return resim; }
    public void setResim(String resim) { this.resim = resim; }
    public boolean yayindaMi() { return yayinda; }
    public void yayinDegistir() { yayinda = !yayinda; }

    public Kullanici getSahip() { return sahip; }
    public OnayDurumu getDurum() { return durum; }
    public String getRedNedeni() { return redNedeni; }

    public void durumDegistir(OnayDurumu durum, String redNedeni) {
        this.durum = durum;
        this.redNedeni = redNedeni;
    }

    // Onaylanmis, yayini acik ve sahibi askida degilse sitede gorunur.
    public boolean gorunurMu() {
        return durum == OnayDurumu.YAYINDA && yayinda && (sahip == null || !sahip.askidaMi());
    }

    @Override
    public String satiraCevir() {
        return String.join(";", id, konum.name(), baslik, metin, link, resim, yayinda ? "EVET" : "HAYIR",
                sahip == null ? "" : sahip.getId(), durum.name(), redNedeni);
    }
}
