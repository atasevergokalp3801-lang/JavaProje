import com.sun.net.httpserver.HttpExchange;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.UnsupportedEncodingException;
import java.net.URLDecoder;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

// Tarayicidan gelen tek bir istek: adres ve form alanlari.
public class Istek {
    private static final int EN_BUYUK_FORM = 11 * 1024 * 1024; // 10 MB fotograf + diger alanlar

    private final HttpExchange baglanti;
    private final Map<String, String> alanlar = new HashMap<>();
    private final Map<String, byte[]> dosyalar = new HashMap<>();

    public Istek(HttpExchange baglanti) throws IOException {
        this.baglanti = baglanti;
        ayikla(baglanti.getRequestURI().getRawQuery());
        if (baglanti.getRequestMethod().equals("POST")) {
            byte[] govde = govdeyiOku();
            String tur = baglanti.getRequestHeaders().getFirst("Content-Type");
            if (tur != null && tur.startsWith("multipart/form-data") && tur.contains("boundary=")) {
                parcalariAyikla(govde, tur.substring(tur.indexOf("boundary=") + 9).replace("\"", ""));
            } else {
                ayikla(new String(govde, StandardCharsets.UTF_8));
            }
        }
    }

    // Ornek: "GET /urun" veya "POST /sepet/ekle"
    public String getAdres() {
        return baglanti.getRequestMethod() + " " + baglanti.getRequestURI().getPath();
    }

    public String al(String ad) {
        String deger = alanlar.get(ad);
        return deger == null ? "" : deger.trim();
    }

    // Yuklenen dosya. Secilmediyse bos dizi doner.
    public byte[] alDosya(String ad) {
        return dosyalar.containsKey(ad) ? dosyalar.get(ad) : new byte[0];
    }

    // Sifrede bosluk da gecerli karakterdir, o yuzden kirpilmaz.
    public String alHam(String ad) {
        String deger = alanlar.get(ad);
        return deger == null ? "" : deger;
    }

    public int alTamSayi(String ad) {
        try {
            return Integer.parseInt(al(ad));
        } catch (NumberFormatException e) {
            throw new IllegalArgumentException("Geçerli bir tam sayı gir.");
        }
    }

    // "1299,50", "1.299,50" ve "1299.50" yazimlarini kabul eder.
    public double alFiyat(String ad) {
        String s = al(ad);
        if (s.contains(",")) s = s.replace(".", "").replace(',', '.');
        if (!s.matches("\\d{1,9}(\\.\\d{1,2})?")) {
            throw new IllegalArgumentException("Geçerli bir tutar gir. Örnek: 1299,50");
        }
        return Double.parseDouble(s);
    }

    private byte[] govdeyiOku() throws IOException {
        InputStream giris = baglanti.getRequestBody();
        ByteArrayOutputStream veri = new ByteArrayOutputStream();
        byte[] parca = new byte[4096];
        int n;
        boolean buyuk = false;
        while ((n = giris.read(parca)) != -1) {
            // Sinir asilsa da okumaya devam et, yoksa tarayici hata mesajini goremez.
            if (veri.size() + n > EN_BUYUK_FORM) buyuk = true;
            if (!buyuk) veri.write(parca, 0, n);
        }
        if (buyuk) throw new IllegalArgumentException("Fotoğraf en fazla 10 MB olabilir.");
        return veri.toByteArray();
    }

    // Dosya iceren formlarda her alan, sinir yazisiyla ayrilmis bir parcadir.
    // ISO_8859_1 her bayti tek karaktere cevirir, fotograf verisi bozulmaz.
    private void parcalariAyikla(byte[] govde, String sinir) {
        String metin = "\r\n" + new String(govde, StandardCharsets.ISO_8859_1);
        for (String parca : metin.split(Pattern.quote("\r\n--" + sinir))) {
            int bosSatir = parca.indexOf("\r\n\r\n");
            if (bosSatir < 0) continue;
            String baslik = parca.substring(0, bosSatir);
            byte[] icerik = parca.substring(bosSatir + 4).getBytes(StandardCharsets.ISO_8859_1);
            Matcher ad = Pattern.compile("[; ]name=\"([^\"]*)\"").matcher(baslik);
            if (!ad.find()) continue;
            if (baslik.contains("filename=")) {
                dosyalar.put(ad.group(1), icerik);
            } else {
                alanlar.put(ad.group(1), new String(icerik, StandardCharsets.UTF_8));
            }
        }
    }

    private void ayikla(String metin) throws UnsupportedEncodingException {
        if (metin == null) return;
        for (String cift : metin.split("&")) {
            String[] p = cift.split("=", 2);
            if (p.length == 2) {
                alanlar.put(URLDecoder.decode(p[0], "UTF-8"), URLDecoder.decode(p[1], "UTF-8"));
            }
        }
    }

    public static String urlKodla(String s) {
        try {
            return URLEncoder.encode(s, "UTF-8");
        } catch (UnsupportedEncodingException e) {
            throw new IllegalStateException(e);
        }
    }
}
