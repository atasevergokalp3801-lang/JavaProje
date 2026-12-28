package eposta;

import java.io.IOException;
import java.io.StringReader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.Arrays;
import java.util.Locale;
import java.util.Properties;

public class EpostaAyari {

    private static final Path DOSYA = Paths.get("ayarlar", "eposta.txt");

    private final String sunucu;
    private final int port;
    private final String gonderen;
    private final String sifre;

    private EpostaAyari(Properties ayarlar) {
        sunucu = ayarlar.getProperty("sunucu", "smtp.gmail.com").trim();
        port = Integer.parseInt(ayarlar.getProperty("port", "465").trim());
        gonderen = ayarlar.getProperty("gonderen", "").trim();
        sifre = bosluklariSil(ayarlar.getProperty("uygulamaSifresi", ""));
    }

    private EpostaAyari(EpostaAyari eski, String gonderen, String sifre) {
        this.sunucu = eski.sunucu;
        this.port = eski.port;
        this.gonderen = gonderen;
        this.sifre = sifre;
    }

    public static EpostaAyari oku() throws IOException {
        Properties ayarlar = new Properties();
        if (Files.exists(DOSYA)) {
            String metin = new String(Files.readAllBytes(DOSYA), StandardCharsets.UTF_8);
            ayarlar.load(new StringReader(metin.replace("\uFEFF", "")));
        }
        return new EpostaAyari(ayarlar);
    }

    EpostaAyari hesapDegistir(String yeniGonderen, String yeniSifre) {
        String adres = yeniGonderen.trim();
        String temizSifre = bosluklariSil(yeniSifre);
        if (!adres.toLowerCase(Locale.ROOT).matches("[a-z0-9.+_-]+@gmail\\.com")) {
            throw new IllegalArgumentException("Gmail adresini tam yaz. Örnek: ad@gmail.com");
        }
        if (!temizSifre.matches("[A-Za-z]{16}")) {
            throw new IllegalArgumentException(
                "Bu bir uygulama şifresi değil. Uygulama şifresi 16 harftir, Gmail şifren burada çalışmaz."
            );
        }
        return new EpostaAyari(this, adres, temizSifre);
    }

    EpostaAyari hesapsiz() {
        return new EpostaAyari(this, "", "");
    }

    void kaydet() throws IOException {
        Files.createDirectories(DOSYA.getParent());
        Files.write(
            DOSYA,
            Arrays.asList(
                "# Yonetim panelindeki Mail sekmesinden doldurulur. Bos ise site mail gonderemez.",
                "gonderen=" + gonderen,
                "uygulamaSifresi=" + sifre,
                "",
                "sunucu=" + sunucu,
                "port=" + port
            ),
            StandardCharsets.UTF_8
        );
    }

    private static String bosluklariSil(String metin) {
        return metin.replaceAll("[\\s\\p{Z}]+", "");
    }

    public boolean acikMi() {
        return !gonderen.isEmpty() && !sifre.isEmpty();
    }

    public String getSunucu() {
        return sunucu;
    }

    public int getPort() {
        return port;
    }

    public String getGonderen() {
        return gonderen;
    }

    String getSifre() {
        return sifre;
    }
}
