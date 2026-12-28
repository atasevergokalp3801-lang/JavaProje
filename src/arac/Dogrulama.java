package arac;

import java.text.Normalizer;
import java.time.YearMonth;
import java.util.Locale;

public class Dogrulama {

    private static final String[] IZINLI_UZANTILAR = {
        "@gmail.com",
        "@hotmail.com",
        "@outlook.com",
        "@marmara.edu.tr",
        "@marun.edu.tr",
        "@microsoft.com",
        "@icloud.com",
        "@yahoo.com",
    };
    private static final Locale TR = Locale.forLanguageTag("tr-TR");

    public static String metin(String deger, String alan) {
        return metin(deger, alan, 150);
    }

    public static String metin(String deger, String alan, int enFazla) {
        String temiz = Normalizer.normalize(deger, Normalizer.Form.NFC)
            .replace(';', ',')
            .replaceAll("[\\p{Cntrl}\\u0085\\u2028\\u2029]+", " ")
            .trim();
        if (temiz.isEmpty()) throw new IllegalArgumentException(alan + " boş bırakılamaz.");
        if (temiz.length() > enFazla) {
            throw new IllegalArgumentException(alan + " en fazla " + enFazla + " karakter olabilir.");
        }
        if (!temiz.matches(".*\\p{L}.*")) {
            throw new IllegalArgumentException(alan + " sadece sayı veya işaretten oluşamaz.");
        }
        return temiz;
    }

    public static String adSoyad(String deger) {
        String temiz = metin(deger, "Ad soyad").replaceAll("\\s+", " ");
        if (!temiz.matches("\\p{L}+([ '-]\\p{L}+)*")) {
            throw new IllegalArgumentException("Ad soyad sadece harflerden oluşmalı.");
        }
        int sonBosluk = temiz.lastIndexOf(' ');
        if (sonBosluk < 2 || temiz.length() - sonBosluk < 3) {
            throw new IllegalArgumentException("Adını ve soyadını tam yaz. Örnek: Gökalp ATASEVER");
        }
        return basHarfleriBuyut(temiz.substring(0, sonBosluk)) + temiz.substring(sonBosluk).toUpperCase(TR);
    }

    public static String eposta(String deger) {
        String temiz = deger.trim();
        if (!temiz.matches("[A-Za-z0-9._%+-]+@[A-Za-z0-9-]+(\\.[A-Za-z0-9-]+)*\\.[A-Za-z]{2,}")) {
            throw new IllegalArgumentException("Geçerli bir e-posta gir. Örnek: ad@gmail.com");
        }
        return temiz;
    }

    public static String istegeBagli(String deger, String alan, int enFazla) {
        return deger.trim().isEmpty() ? "" : metin(deger, alan, enFazla);
    }

    public static String link(String deger) {
        String temiz = deger.trim();
        if (temiz.isEmpty()) return "";
        if (!temiz.matches("(https?://|/(?!/))[^\\s;]*") || temiz.length() > 300) {
            throw new IllegalArgumentException("Link https:// veya / ile başlamalı. Örnek: /urun?id=101");
        }
        return temiz;
    }

    public static String uyelikEpostasi(String deger) {
        String temiz = eposta(deger).toLowerCase(Locale.ROOT);
        for (String uzanti : IZINLI_UZANTILAR) {
            if (temiz.endsWith(uzanti)) return temiz;
        }
        throw new IllegalArgumentException(
            "Bu mail adresiyle üye olunamıyor. Gmail, Hotmail veya Marmara Üniversitesi gibi bilinen bir adres kullan."
        );
    }

    public static String telefon(String deger) {
        String rakamlar = deger.replaceAll("[^0-9]", "").replaceFirst("^(90|0)(?=5)", "");
        if (!rakamlar.matches("5[0-9]{9}")) {
            throw new IllegalArgumentException("Cep telefonunu tam yaz. Örnek: 0532 123 45 67");
        }
        return "0" + rakamlar.replaceFirst("(...)(...)(..)(..)", "$1 $2 $3 $4");
    }

    public static String tcKimlik(String deger) {
        String temiz = deger.trim();
        if (!temiz.matches("[1-9][0-9]{10}") || !tcKontrolHaneleriDogruMu(temiz)) {
            throw new IllegalArgumentException("Geçerli bir T.C. kimlik numarası yaz.");
        }
        return temiz;
    }

    private static boolean tcKontrolHaneleriDogruMu(String tc) {
        int tekler = 0;
        int ciftler = 0;
        for (int i = 0; i < 9; i++) {
            int rakam = tc.charAt(i) - '0';
            if (i % 2 == 0) tekler += rakam;
            else ciftler += rakam;
        }
        int onuncu = Math.floorMod(tekler * 7 - ciftler, 10);
        int onBirinci = (tekler + ciftler + onuncu) % 10;
        return tc.endsWith("" + onuncu + onBirinci);
    }

    public static String kartNumarasi(String deger) {
        String rakamlar = deger.replaceAll("[ -]", "");
        if (!rakamlar.matches("[0-9]{16}")) {
            throw new IllegalArgumentException("Kart numarası 16 haneli olmalı.");
        }
        return rakamlar;
    }

    public static String skt(String deger) {
        String temiz = deger.trim();
        if (!temiz.matches("(0[1-9]|1[0-2])/[0-9]{2}")) {
            throw new IllegalArgumentException("Son kullanma tarihini AA/YY biçiminde yaz. Örnek: 08/29");
        }
        YearMonth son = YearMonth.of(
            2000 + Integer.parseInt(temiz.substring(3)),
            Integer.parseInt(temiz.substring(0, 2))
        );
        if (son.isBefore(YearMonth.now())) {
            throw new IllegalArgumentException("Kartın son kullanma tarihi geçmiş.");
        }
        return temiz;
    }

    public static void cvv(String deger) {
        if (!deger.trim().matches("[0-9]{3}")) {
            throw new IllegalArgumentException("CVV 3 haneli olmalı.");
        }
    }

    private static String basHarfleriBuyut(String s) {
        StringBuilder sonuc = new StringBuilder();
        boolean kelimeBasi = true;
        for (String harf : s.split("")) {
            sonuc.append(kelimeBasi ? harf.toUpperCase(TR) : harf.toLowerCase(TR));
            kelimeBasi = !harf.matches("\\p{L}");
        }
        return sonuc.toString();
    }
}
