package dosya;

import java.io.IOException;
import java.nio.channels.FileChannel;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;
import java.nio.file.StandardOpenOption;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import model.Kaydedilebilir;

public class DosyaYoneticisi {

    private static final int EN_FAZLA_DENEME = 5;

    private final Path klasor;
    private FileChannel kilit;

    public DosyaYoneticisi(String klasorAdi) {
        this.klasor = Paths.get(klasorAdi);
    }

    public boolean kilitle() throws IOException {
        Files.createDirectories(klasor);
        kilit = FileChannel.open(
            klasor.resolve("kilit"),
            StandardOpenOption.CREATE,
            StandardOpenOption.WRITE
        );
        return kilit.tryLock() != null;
    }

    public void yedekle(String yedekKlasoru) throws IOException {
        Path hedef = Paths.get(yedekKlasoru, LocalDate.now().toString());
        for (Tablo tablo : Tablo.values()) {
            String ad = tablo.getDosyaAdi();
            Path kaynak = klasor.resolve(ad);
            if (Files.exists(kaynak) && !Files.exists(hedef.resolve(ad))) {
                Files.createDirectories(hedef);
                Files.copy(kaynak, hedef.resolve(ad));
            }
        }
    }

    public void resimYaz(String ad, byte[] veri) throws IOException {
        Path resimler = klasor.resolve("resimler");
        Files.createDirectories(resimler);
        Files.write(resimler.resolve(ad), veri, StandardOpenOption.CREATE_NEW);
    }

    public byte[] resimOku(String ad) throws IOException {
        Path resim = klasor.resolve("resimler").resolve(ad);

        if (!ad.matches("R?\\d+-\\d+\\.(jpg|png|webp)") || !Files.exists(resim)) {
            throw new IllegalArgumentException("Fotoğraf bulunamadı.");
        }
        return Files.readAllBytes(resim);
    }

    public void yaz(Tablo tablo, List<? extends Kaydedilebilir> liste) throws IOException {
        List<String> satirlar = new ArrayList<>();
        satirlar.add(tablo.getBaslik());
        for (Kaydedilebilir nesne : liste) {
            satirlar.add(nesne.satiraCevir());
        }
        Path gecici = klasor.resolve(tablo.getDosyaAdi() + ".gecici");
        Files.createDirectories(klasor);
        Files.write(gecici, satirlar, StandardCharsets.UTF_8);
        yerineKoy(gecici, klasor.resolve(tablo.getDosyaAdi()));
    }

    private void yerineKoy(Path gecici, Path asil) throws IOException {
        for (int deneme = 1; ; deneme++) {
            try {
                Files.move(gecici, asil, StandardCopyOption.REPLACE_EXISTING);
                return;
            } catch (IOException hata) {
                if (deneme == EN_FAZLA_DENEME) throw hata;
                bekle();
            }
        }
    }

    private void bekle() {
        try {
            Thread.sleep(100);
        } catch (InterruptedException hata) {
            Thread.currentThread().interrupt();
        }
    }

    public List<Kayit> oku(Tablo tablo) throws IOException {
        List<Kayit> kayitlar = new ArrayList<>();
        Path dosya = klasor.resolve(tablo.getDosyaAdi());
        if (!Files.exists(dosya)) return kayitlar;

        List<String> satirlar = Files.readAllLines(dosya, StandardCharsets.UTF_8);
        String[] sutunlar = sutunlariBul(tablo, satirlar);
        for (int i = 1; i < satirlar.size(); i++) {
            if (satirlar.get(i).trim().isEmpty()) continue;
            String[] degerler = satirlar.get(i).split(";", -1);
            if (degerler.length != sutunlar.length) {
                throw new IOException(
                    tablo.getDosyaAdi() +
                        " dosyasinin " +
                        (i + 1) +
                        ". satirinda " +
                        sutunlar.length +
                        " alan olmali, " +
                        degerler.length +
                        " var."
                );
            }
            kayitlar.add(kayitOlustur(sutunlar, degerler));
        }
        return kayitlar;
    }

    private String[] sutunlariBul(Tablo tablo, List<String> satirlar) throws IOException {
        String baslik = satirlar.isEmpty() ? "" : satirlar.get(0).replace("\uFEFF", "").trim();
        String[] sutunlar = baslik.split(";");
        List<String> beklenen = Arrays.asList(tablo.getBaslik().split(";"));
        if (!beklenen.containsAll(Arrays.asList(sutunlar))) {
            throw new IOException(
                tablo.getDosyaAdi() + " dosyasinin ilk satiri su olmali: " + tablo.getBaslik()
            );
        }
        return sutunlar;
    }

    private Kayit kayitOlustur(String[] sutunlar, String[] degerler) {
        Map<String, String> alanlar = new HashMap<>();
        for (int i = 0; i < sutunlar.length; i++) {
            alanlar.put(sutunlar[i], degerler[i]);
        }
        return new Kayit(alanlar);
    }
}
