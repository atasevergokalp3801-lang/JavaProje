// Her TXT dosyasinin adi ve ilk satirindaki sutun basliklari.
// Kayit formatinin tamami tek yerde burada gorulur.
public enum Tablo {
    KULLANICILAR("kullanicilar.txt", "rol;id;ad;eposta;sifre;adres;magaza;bakiye;askida"),
    URUNLER("urunler.txt", "id;ad;marka;kategori;resim;aciklama"),
    ILANLAR("ilanlar.txt", "id;urunId;saticiId;fiyat;stok;indirim;durum;redNedeni"),
    KARTLAR("kartlar.txt", "id;musteriId;ad;numara;bakiye;skt;silindi"),
    SIPARISLER("siparisler.txt", "id;musteriId;tarih;odeme;adres"),
    ALT_SIPARISLER("altsiparisler.txt", "id;siparisId;saticiId;durum"),
    SIPARIS_KALEMLERI("siparis_kalemleri.txt", "altSiparisId;ilanId;adet;birimFiyat"),
    PARA_CEKMELER("para_cekmeler.txt", "id;saticiId;tarih;tutar"),
    YORUMLAR("yorumlar.txt", "id;musteriId;ilanId;urunPuani;saticiPuani;tarih;yorum"),
    SORULAR("sorular.txt", "id;musteriId;ilanId;tarih;soru;cevap"),
    FAVORILER("favoriler.txt", "musteriId;urunId"),
    REKLAMLAR("reklamlar.txt", "id;konum;baslik;metin;link;resim;yayinda;sahipId;durum;redNedeni");

    private final String dosyaAdi;
    private final String baslik;

    Tablo(String dosyaAdi, String baslik) {
        this.dosyaAdi = dosyaAdi;
        this.baslik = baslik;
    }

    public String getDosyaAdi() { return dosyaAdi; }
    public String getBaslik() { return baslik; }
}
