package eposta;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.net.InetSocketAddress;
import java.net.Socket;
import java.nio.charset.StandardCharsets;
import java.time.ZonedDateTime;
import java.time.format.DateTimeFormatter;
import java.util.Base64;
import java.util.UUID;
import javax.net.ssl.SSLParameters;
import javax.net.ssl.SSLSocket;
import javax.net.ssl.SSLSocketFactory;

class SmtpIstemcisi {

    private static final int BEKLEME_SURESI = 15000;
    private static final int KONU_PARCASI = 20;
    private static final String SATIR_SONU = "\r\n";

    private final EpostaAyari ayar;

    SmtpIstemcisi(EpostaAyari ayar) {
        this.ayar = ayar;
    }

    void gonder(Eposta eposta, String hedef) throws IOException {
        try (SSLSocket soket = baglan()) {
            Konusma konusma = new Konusma(soket);
            konusma.bekle(220);
            konusma.yaz("EHLO localhost", 250);
            konusma.yaz("AUTH PLAIN " + base64("\0" + ayar.getGonderen() + "\0" + ayar.getSifre()), 235);
            konusma.yaz("MAIL FROM:<" + ayar.getGonderen() + ">", 250);
            konusma.yaz("RCPT TO:<" + hedef + ">", 250);
            konusma.yaz("DATA", 354);
            konusma.yaz(icerik(eposta, hedef) + SATIR_SONU + ".", 250);
            konusma.yaz("QUIT", 221);
        }
    }

    private SSLSocket baglan() throws IOException {
        Socket hat = new Socket();
        try {
            hat.connect(new InetSocketAddress(ayar.getSunucu(), ayar.getPort()), BEKLEME_SURESI);
            hat.setSoTimeout(BEKLEME_SURESI);
            SSLSocketFactory fabrika = (SSLSocketFactory) SSLSocketFactory.getDefault();
            SSLSocket soket = (SSLSocket) fabrika.createSocket(hat, ayar.getSunucu(), ayar.getPort(), true);
            SSLParameters kurallar = soket.getSSLParameters();
            kurallar.setEndpointIdentificationAlgorithm("HTTPS");
            soket.setSSLParameters(kurallar);
            soket.startHandshake();
            return soket;
        } catch (IOException hata) {
            hat.close();
            throw hata;
        }
    }

    private String icerik(Eposta eposta, String hedef) {
        String sinir = "sgm-" + UUID.randomUUID();
        StringBuilder metin = new StringBuilder();
        satir(metin, "From: " + baslikKodla(eposta.getGonderen().getAd()) + " <" + ayar.getGonderen() + ">");
        satir(metin, "To: <" + hedef + ">");
        String konu = eposta.getKonu();
        if (!hedef.equals(eposta.getAlici())) konu += " (" + eposta.getAlici() + ")";
        satir(metin, "Subject: " + baslikKodla(konu));
        satir(metin, "Date: " + ZonedDateTime.now().format(DateTimeFormatter.RFC_1123_DATE_TIME));
        satir(
            metin,
            "Message-ID: <" +
                UUID.randomUUID() +
                ayar.getGonderen().substring(ayar.getGonderen().indexOf('@')) +
                ">"
        );
        satir(metin, "MIME-Version: 1.0");
        satir(metin, "Content-Type: multipart/mixed; boundary=\"" + sinir + "\"");
        satir(metin, "");
        parcaEkle(metin, sinir, "", eposta.getHtml());
        if (eposta.ekVarMi()) parcaEkle(metin, sinir, eposta.getEkAdi(), eposta.getEkIcerigi());
        return metin.append("--").append(sinir).append("--").toString();
    }

    private void parcaEkle(StringBuilder metin, String sinir, String dosyaAdi, String html) {
        satir(metin, "--" + sinir);
        satir(metin, "Content-Type: text/html; charset=UTF-8");
        satir(metin, "Content-Transfer-Encoding: base64");
        if (!dosyaAdi.isEmpty()) {
            satir(metin, "Content-Disposition: attachment; filename=\"" + dosyaAdi + "\"");
        }
        satir(metin, "");
        satir(metin, Base64.getMimeEncoder().encodeToString(html.getBytes(StandardCharsets.UTF_8)));
    }

    private void satir(StringBuilder metin, String satir) {
        metin.append(satir).append(SATIR_SONU);
    }

    private String baslikKodla(String metin) {
        StringBuilder sonuc = new StringBuilder();
        for (int i = 0; i < metin.length(); i += KONU_PARCASI) {
            String parca = metin.substring(i, Math.min(i + KONU_PARCASI, metin.length()));
            if (i > 0) sonuc.append(SATIR_SONU).append(" ");
            sonuc.append("=?UTF-8?B?").append(base64(parca)).append("?=");
        }
        return sonuc.toString();
    }

    private static String base64(String metin) {
        return Base64.getEncoder().encodeToString(metin.getBytes(StandardCharsets.UTF_8));
    }

    private static class Konusma {

        private final BufferedReader gelen;
        private final OutputStream giden;

        Konusma(Socket soket) throws IOException {
            gelen = new BufferedReader(new InputStreamReader(soket.getInputStream(), StandardCharsets.UTF_8));
            giden = soket.getOutputStream();
        }

        void yaz(String komut, int beklenenKod) throws IOException {
            giden.write((komut + SATIR_SONU).getBytes(StandardCharsets.UTF_8));
            giden.flush();
            bekle(beklenenKod);
        }

        void bekle(int beklenenKod) throws IOException {
            String satir = gelen.readLine();
            while (satir != null && satir.length() > 3 && satir.charAt(3) == '-') {
                satir = gelen.readLine();
            }
            if (satir == null) throw new MailHatasi(
                "Mail sunucusu bağlantıyı kapattı. Biraz sonra tekrar dene."
            );
            if (satir.startsWith("535") || satir.startsWith("534")) {
                throw new MailHatasi(
                    "Google girişi kabul etmedi. Gmail adresini ve uygulama şifresini kontrol et, gerekirse yeni bir uygulama şifresi oluştur."
                );
            }
            if (!satir.startsWith(String.valueOf(beklenenKod))) {
                throw new MailHatasi("Mail sunucusu maili kabul etmedi: " + satir);
            }
        }
    }
}
