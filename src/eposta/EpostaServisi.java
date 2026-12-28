package eposta;

import java.io.IOException;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class EpostaServisi {

    private static final String ORNEK_UZANTISI = "@sgm.com";

    private volatile EpostaAyari ayar;
    private final ExecutorService postaci;

    public EpostaServisi(EpostaAyari ayar) {
        this.ayar = ayar;
        this.postaci = Executors.newSingleThreadExecutor(is -> {
            Thread parcacik = new Thread(is, "postaci");
            parcacik.setDaemon(true);
            return parcacik;
        });
    }

    public void gonder(Eposta eposta) {
        if (eposta.getAlici().isEmpty()) return;
        postaci.submit(() -> postala(eposta));
    }

    private void postala(Eposta eposta) {
        try {
            if (!bagliMi()) throw new MailHatasi("Gmail bağlı değil.");
            new SmtpIstemcisi(ayar).gonder(eposta, hedefBul(eposta.getAlici()));
            eposta.setDurum(Eposta.Durum.GONDERILDI);
        } catch (IOException | RuntimeException hata) {
            eposta.hataVer(MailHatasi.acikla(hata));
            eposta.setDurum(Eposta.Durum.GONDERILEMEDI);
            System.out.println("Mail gonderilemedi: " + eposta.getHata());
        }
    }

    public static boolean ornekAdresMi(String adres) {
        return adres.endsWith(ORNEK_UZANTISI);
    }

    private String hedefBul(String alici) {
        return ornekAdresMi(alici) ? ayar.getGonderen() : alici;
    }

    public void hesapBagla(String gonderen, String sifre) throws IOException {
        EpostaAyari yeni = ayar.hesapDegistir(gonderen, sifre);
        try {
            new SmtpIstemcisi(yeni).gonder(denemeMaili(yeni.getGonderen()), yeni.getGonderen());
        } catch (IOException hata) {
            throw new IllegalArgumentException("Bağlanamadı. " + MailHatasi.acikla(hata));
        }
        yeni.kaydet();
        ayar = yeni;
    }

    private Eposta denemeMaili(String alici) {
        String icerik = MailSablonu.paragraf("Bu maili görüyorsan SGM mail göndermeye hazır.");
        return new Eposta(
            Gonderen.SGM,
            alici,
            "SGM deneme maili",
            MailSablonu.olustur(Gonderen.SGM, "Gmail bağlandı", icerik)
        );
    }

    public void hesabiKaldir() throws IOException {
        EpostaAyari bos = ayar.hesapsiz();
        bos.kaydet();
        ayar = bos;
    }

    public boolean bagliMi() {
        return ayar.acikMi();
    }

    public String bagliHesap() {
        return ayar.getGonderen();
    }
}
