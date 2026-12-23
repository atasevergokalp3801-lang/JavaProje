// Site yoneticisi. Alisveris veya satis yapmaz; ilanlari, kullanicilari,
// siparisleri, yorumlari ve reklamlari yonetir.
public class Admin extends Kullanici {
    public Admin(String id, String ad, String eposta, String sifre) {
        super(id, ad, eposta, sifre);
    }

    @Override
    public String getRol() { return "ADMIN"; }

    // Adres, magaza ve bakiye sutunlari adminde bos kalir.
    @Override
    public String satiraCevir() {
        return super.satiraCevir() + ";;;;" + askidaSutunu();
    }
}
