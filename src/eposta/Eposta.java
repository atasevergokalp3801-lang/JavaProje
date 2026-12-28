package eposta;

import arac.Zaman;

public class Eposta {

    public enum Durum {
        GONDERILIYOR,
        GONDERILDI,
        GONDERILEMEDI,
    }

    private final Gonderen gonderen;
    private final String alici;
    private final String konu;
    private final String html;
    private final String tarih = Zaman.simdi();
    private String ekAdi = "";
    private String ekIcerigi = "";
    private volatile String hata = "";
    private volatile Durum durum = Durum.GONDERILIYOR;

    public Eposta(Gonderen gonderen, String alici, String konu, String html) {
        this.gonderen = gonderen;
        this.alici = alici;
        this.konu = konu;
        this.html = html;
    }

    public void ekKoy(String ad, String icerik) {
        ekAdi = ad;
        ekIcerigi = icerik;
    }

    public boolean ekVarMi() {
        return !ekAdi.isEmpty();
    }

    public Gonderen getGonderen() {
        return gonderen;
    }

    public String getAlici() {
        return alici;
    }

    public String getKonu() {
        return konu;
    }

    public String getHtml() {
        return html;
    }

    public String getTarih() {
        return tarih;
    }

    public String getEkAdi() {
        return ekAdi;
    }

    public String getEkIcerigi() {
        return ekIcerigi;
    }

    public Durum getDurum() {
        return durum;
    }

    public String getHata() {
        return hata;
    }

    void hataVer(String hata) {
        this.hata = hata;
    }

    void setDurum(Durum durum) {
        this.durum = durum;
    }
}
