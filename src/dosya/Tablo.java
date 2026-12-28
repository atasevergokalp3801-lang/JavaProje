package dosya;

public enum Tablo {
    KULLANICILAR(
        "kullanicilar.txt",
        "rol;id;ad;eposta;sifre;adres;magaza;bakiye;askida;silindi;telefon;tcSonDort;magazaDurumu;magazaRetNedeni"
    ),
    URUNLER("urunler.txt", "id;ad;marka;kategori;resim;aciklama"),
    ILANLAR("ilanlar.txt", "id;urunId;saticiId;fiyat;stok;indirim;durum;redNedeni"),
    KARTLAR("kartlar.txt", "id;musteriId;ad;numara;bakiye;skt;silindi"),
    SIPARISLER("siparisler.txt", "id;musteriId;tarih;odeme;adres;kargo;hizmetBedeli;indirim;kuponKodu"),
    ALT_SIPARISLER(
        "altsiparisler.txt",
        "id;siparisId;saticiId;durum;teslimTarihi;iadeSebebi;iadeKargoKodu;iadeRetNedeni"
    ),
    SIPARIS_KALEMLERI("siparis_kalemleri.txt", "altSiparisId;ilanId;adet;birimFiyat"),
    PARA_CEKMELER("para_cekmeler.txt", "id;saticiId;tarih;tutar"),
    YORUMLAR("yorumlar.txt", "id;musteriId;ilanId;urunPuani;saticiPuani;tarih;yorum"),
    SORULAR("sorular.txt", "id;musteriId;ilanId;tarih;soru;cevap"),
    KUPONLAR("kuponlar.txt", "id;kod;musteriId;tur;deger;enAzTutar;sonGun;siparisId"),
    FAVORILER("favoriler.txt", "musteriId;urunId"),
    REKLAMLAR("reklamlar.txt", "id;konum;baslik;metin;link;resim;yayinda;sahipId;durum;redNedeni");

    private final String dosyaAdi;
    private final String baslik;

    Tablo(String dosyaAdi, String baslik) {
        this.dosyaAdi = dosyaAdi;
        this.baslik = baslik;
    }

    public String getDosyaAdi() {
        return dosyaAdi;
    }

    public String getBaslik() {
        return baslik;
    }
}
