package dosya;

import java.util.Map;

public class Kayit {

    private final Map<String, String> alanlar;

    public Kayit(Map<String, String> alanlar) {
        this.alanlar = alanlar;
    }

    public String al(String sutun) {
        return al(sutun, "");
    }

    public String al(String sutun, String varsayilan) {
        String deger = alanlar.get(sutun);
        return deger == null || deger.isEmpty() ? varsayilan : deger;
    }

    public int sayi(String sutun) {
        return Integer.parseInt(al(sutun, "0"));
    }

    public double ondalik(String sutun) {
        return Double.parseDouble(al(sutun, "0"));
    }

    public double ondalik(String sutun, double varsayilan) {
        return al(sutun).isEmpty() ? varsayilan : ondalik(sutun);
    }

    public boolean evetMi(String sutun) {
        return al(sutun).equals("EVET");
    }
}
