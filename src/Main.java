import dosya.DosyaYoneticisi;
import eposta.EpostaAyari;
import eposta.EpostaServisi;
import java.awt.Desktop;
import java.io.IOException;
import java.net.URI;
import java.nio.file.Files;
import java.nio.file.Paths;
import servis.SGM;
import web.WebSunucu;

public class Main {

    public static void main(String[] args) throws IOException {
        if (!Files.exists(Paths.get("web", "stil.css")) || !Files.exists(Paths.get("web", "form.js"))) {
            System.out.println(
                "web klasorundeki stil.css veya form.js bulunamadi. Programi SGM klasorunun icinden calistir."
            );
            return;
        }
        DosyaYoneticisi dosya = new DosyaYoneticisi("veri");
        if (!dosya.kilitle()) {
            System.out.println("SGM zaten acik. Once calisan programi durdur.");
            return;
        }
        SGM sgm;
        EpostaAyari ayar;
        try {
            ayar = EpostaAyari.oku();
            sgm = new SGM(dosya, new EpostaServisi(ayar));
            sgm.yukle();
        } catch (IOException | RuntimeException e) {
            System.out.println("Veriler okunamadi: " + e.getMessage());
            return;
        }

        String adres = new WebSunucu(sgm).baslat();
        System.out.println("SGM calisiyor: " + adres);
        System.out.println(
            ayar.acikMi()
                ? "Mailler gonderiliyor: " + ayar.getGonderen()
                : "Gmail bagli degil. Yonetim panelindeki Mail sekmesinden bagla."
        );
        System.out.println("Kapatmak icin programi durdur (terminalde Ctrl+C).");
        tarayicidaAc(adres);
    }

    private static void tarayicidaAc(String adres) {
        try {
            if (Desktop.isDesktopSupported()) Desktop.getDesktop().browse(URI.create(adres));
        } catch (Exception e) {
            System.out.println("Tarayici acilamadi, adresi elle yaz.");
        }
    }
}
