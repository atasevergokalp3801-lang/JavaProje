package model;

public class Admin extends Kullanici {

    public Admin(String id, String ad, String eposta, String sifre) {
        super(id, ad, eposta, sifre);
    }

    @Override
    public String getRol() {
        return "ADMIN";
    }

    @Override
    public String satiraCevir() {
        return super.satiraCevir() + ";;;;" + durumSutunlari();
    }
}
