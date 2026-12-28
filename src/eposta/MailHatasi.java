package eposta;

import java.io.IOException;
import java.net.SocketException;
import java.net.SocketTimeoutException;
import java.net.UnknownHostException;
import javax.net.ssl.SSLException;

class MailHatasi extends IOException {

    MailHatasi(String mesaj) {
        super(mesaj);
    }

    static String acikla(Exception hata) {
        if (hata instanceof MailHatasi) return hata.getMessage();
        if (
            hata instanceof UnknownHostException
        ) return "Mail sunucusu bulunamadı. İnternet bağlantını kontrol et.";
        if (hata instanceof SSLException) {
            return "Şifreli bağlantı kurulamadı. Antivirüsün mail taraması veya bağlı olduğun ağ araya giriyor olabilir.";
        }
        if (hata instanceof SocketException || hata instanceof SocketTimeoutException) {
            return "Mail sunucusuna ulaşılamadı. Bağlı olduğun ağ mail göndermeyi engelliyor olabilir, telefonunun internetiyle dene.";
        }
        return "Beklenmeyen bir sorun: " + hata.getMessage();
    }
}
