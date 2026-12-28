package islem;

import java.io.IOException;
import model.Siparis;
import sayfa.BankaSayfalari;
import sayfa.UyelikSayfalari;
import servis.SGM;
import web.BankaOnayi;
import web.Istek;
import web.KodluOnay;
import web.Oturum;

public class OnayIslemleri extends Islemler {

    private final UyelikSayfalari sayfalar;
    private final BankaSayfalari bankaSayfalari;

    public OnayIslemleri(SGM sgm) {
        super(sgm);
        this.sayfalar = new UyelikSayfalari(sgm);
        this.bankaSayfalari = new BankaSayfalari(sgm);
    }

    @Override
    public String sayfaGoster(Istek istek, Oturum oturum) {
        switch (istek.getYol()) {
            case "/dogrula":
                bekleyenOnay(oturum);
                return sayfalar.kodSayfasi(oturum);
            case BankaOnayi.YONLENDIRME:
                return bankaSayfalari.yonlendirme(bankaOnayi(oturum));
            case BankaOnayi.ONAY_SAYFASI:
                return bankaSayfalari.onay(oturum, bankaOnayi(oturum));
            case BankaOnayi.ODEME_SONUCU:
                return odemeSonucu(istek, oturum);
            case BankaOnayi.AKTARIM_SONUCU:
                return bankaSayfalari.aktarimSonucu(satici(oturum));
            default:
                return null;
        }
    }

    @Override
    public String islemYap(Istek istek, Oturum oturum) throws IOException {
        switch (istek.getYol()) {
            case "/dogrula":
                return kodKontrolEt(istek, oturum);
            case "/dogrula/tekrar":
                return tekrarGonder(oturum);
            case "/dogrula/vazgec":
                return vazgec(oturum);
            default:
                return null;
        }
    }

    private BankaOnayi bankaOnayi(Oturum oturum) {
        KodluOnay onay = bekleyenOnay(oturum);
        if (onay instanceof BankaOnayi) return (BankaOnayi) onay;
        throw new IllegalArgumentException("Onay bekleyen bir banka işlemin yok.");
    }

    private String odemeSonucu(Istek istek, Oturum oturum) {
        Siparis siparis = sgm.siparisServisi().faturaIcinBul(musteri(oturum), istek.al("no"));
        return bankaSayfalari.odemeSonucu(siparis);
    }

    private String tekrarGonder(Oturum oturum) {
        KodluOnay onay = bekleyenOnay(oturum);
        kodGonder(onay);
        oturum.mesajVer("Yeni kod gönderildi. Eski kod artık geçmez.");
        return onay.getSayfaAdresi();
    }

    private String kodKontrolEt(Istek istek, Oturum oturum) throws IOException {
        KodluOnay onay = bekleyenOnay(oturum);
        onay.kontrolEt(istek.al("kod"));
        oturum.setOnay(null);
        try {
            return onay.tamamla(istek);
        } catch (IllegalArgumentException hata) {
            oturum.hataVer(hata.getMessage());
            return onay.getGeriAdresi();
        }
    }

    private String vazgec(Oturum oturum) {
        KodluOnay onay = bekleyenOnay(oturum);
        oturum.setOnay(null);
        oturum.hataVer(onay.getVazgecmeMesaji());
        return onay.getGeriAdresi();
    }

    private KodluOnay bekleyenOnay(Oturum oturum) {
        if (oturum.getOnay() == null) {
            throw new IllegalArgumentException("Onay bekleyen bir işlemin yok.");
        }
        return oturum.getOnay();
    }
}
