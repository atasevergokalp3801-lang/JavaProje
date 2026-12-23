import java.text.Normalizer;
import java.time.YearMonth;
import java.util.Locale;

// Formlardan gelen metinleri kontrol eder ve duzeltir.
public class Dogrulama {
    private static final Locale TR = Locale.forLanguageTag("tr-TR");

    // Genel metin: bos olamaz, en az bir harf icermeli.
    // ";" ve satir sonu TXT duzenini bozacagi icin virgul ve bosluga cevrilir.
    public static String metin(String deger, String alan) {
        return metin(deger, alan, 150);
    }

    public static String metin(String deger, String alan, int enFazla) {
        String temiz = Normalizer.normalize(deger, Normalizer.Form.NFC)
                .replace(';', ',').replaceAll("[\\p{Cntrl}\\u0085\\u2028\\u2029]+", " ").trim();
        if (temiz.isEmpty()) throw new IllegalArgumentException(alan + " boş bırakılamaz.");
        if (temiz.length() > enFazla) {
            throw new IllegalArgumentException(alan + " en fazla " + enFazla + " karakter olabilir.");
        };
        if (!temiz.matches(".*\\p{L}.*")) {
            throw new IllegalArgumentException(alan + " sadece sayı veya işaretten oluşamaz.");
        }
        return temiz;
    }

    // Ad soyad: sadece harf. Sonuc her zaman "Ad SOYAD" bicimindedir.
    public static String adSoyad(String deger) {
        String temiz = metin(deger, "Ad soyad").replaceAll("\\s+", " ");
        if (!temiz.matches("\\p{L}+([ '-]\\p{L}+)*")) {
            throw new IllegalArgumentException("Ad soyad sadece harflerden oluşmalı.");
        }
        int sonBosluk = temiz.lastIndexOf(' ');
        if (sonBosluk < 2 || temiz.length() - sonBosluk < 3) {
            throw new IllegalArgumentException("Adını ve soyadını tam yaz. Örnek: Gökalp ATASEVER");
        }
        return basHarfleriBuyut(temiz.substring(0, sonBosluk))
                + temiz.substring(sonBosluk).toUpperCase(TR);
    }

    public static String eposta(String deger) {
        String temiz = deger.trim();
        if (!temiz.matches("[A-Za-z0-9._%+-]+@[A-Za-z0-9-]+(\\.[A-Za-z0-9-]+)*\\.[A-Za-z]{2,}")) {
            throw new IllegalArgumentException("Geçerli bir e-posta gir. Örnek: ad@sgm.com");
        }
        return temiz;
    }

    // Bos birakilabilen metin.
    public static String istegeBagli(String deger, String alan, int enFazla) {
        return deger.trim().isEmpty() ? "" : metin(deger, alan, enFazla);
    }

    // Reklam linki: site ici ("/urun?id=101") veya http(s) adresi.
    // Baska turler ("javascript:" gibi) sayfada kod calistirabilecegi icin reddedilir.
    public static String link(String deger) {
        String temiz = deger.trim();
        if (temiz.isEmpty()) return "";
        if (!temiz.matches("(https?://|/(?!/))[^\\s;]*") || temiz.length() > 300) {
            throw new IllegalArgumentException("Link https:// veya / ile başlamalı. Örnek: /urun?id=101");
        }
        return temiz;
    }

    public static String kartNumarasi(String deger) {
        String rakamlar = deger.replaceAll("[ -]", "");
        if (!rakamlar.matches("[0-9]{16}")) {
            throw new IllegalArgumentException("Kart numarası 16 haneli olmalı.");
        }
        return rakamlar;
    }

    // Son kullanma tarihi "AA/YY" biciminde ve gecmemis olmali.
    public static String skt(String deger) {
        String temiz = deger.trim();
        if (!temiz.matches("(0[1-9]|1[0-2])/[0-9]{2}")) {
            throw new IllegalArgumentException("Son kullanma tarihini AA/YY biçiminde yaz. Örnek: 08/29");
        }
        YearMonth son = YearMonth.of(2000 + Integer.parseInt(temiz.substring(3)),
                Integer.parseInt(temiz.substring(0, 2)));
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
