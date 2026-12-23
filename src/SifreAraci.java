import java.nio.charset.StandardCharsets;
import java.security.GeneralSecurityException;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.util.Base64;
import javax.crypto.SecretKeyFactory;
import javax.crypto.spec.PBEKeySpec;

// Sifreleri TXT dosyasina duz yazi olarak degil, geri cevrilemeyen ozet olarak yazar.
public class SifreAraci {
    private static final String ON_EK = "pbkdf2$";
    private static final int TEKRAR = 120000;

    public static String ozetle(String sifre) {
        byte[] tuz = new byte[16]; // ayni sifreler farkli gorunsun diye rastgele ek
        new SecureRandom().nextBytes(tuz);
        String tuzYazi = Base64.getEncoder().encodeToString(tuz);
        return ON_EK + tuzYazi + "$" + hesapla(sifre, tuz);
    }

    public static boolean ozetMi(String deger) {
        return deger.startsWith(ON_EK);
    }

    public static boolean dogruMu(String girilen, String ozet) {
        String[] p = ozet.split("\\$");
        String hesaplanan = hesapla(girilen, Base64.getDecoder().decode(p[1]));
        return MessageDigest.isEqual(hesaplanan.getBytes(StandardCharsets.UTF_8),
                p[2].getBytes(StandardCharsets.UTF_8));
    }

    private static String hesapla(String sifre, byte[] tuz) {
        try {
            PBEKeySpec ayar = new PBEKeySpec(sifre.toCharArray(), tuz, TEKRAR, 256);
            byte[] sonuc = SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256")
                    .generateSecret(ayar).getEncoded();
            return Base64.getEncoder().encodeToString(sonuc);
        } catch (GeneralSecurityException e) {
            throw new IllegalStateException("Şifre özeti hesaplanamadı", e);
        }
    }
}
