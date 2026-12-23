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
import java.util.List;

// TXT okuma ve yazma isini yapan tek sinif.
public class DosyaYoneticisi {
    private final Path klasor;
    private FileChannel kilit; // program acik kaldikca tutulur

    public DosyaYoneticisi(String klasorAdi) {
        this.klasor = Paths.get(klasorAdi);
    }

    // Program iki kez acilirsa kopyalar birbirinin verisini ezer, kilit bunu onler.
    public boolean kilitle() throws IOException {
        Files.createDirectories(klasor);
        kilit = FileChannel.open(klasor.resolve("kilit"),
                StandardOpenOption.CREATE, StandardOpenOption.WRITE);
        return kilit.tryLock() != null;
    }

    // Gunun ilk acilisinda TXT dosyalarini yedek/<tarih> klasorune kopyalar.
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

    // Fotografin kendisi ayri dosyadir, TXT icinde sadece adi yazar.
    public void resimYaz(String ad, byte[] veri) throws IOException {
        Path resimler = klasor.resolve("resimler");
        Files.createDirectories(resimler);
        Files.write(resimler.resolve(ad), veri, StandardOpenOption.CREATE_NEW);
    }

    public byte[] resimOku(String ad) throws IOException {
        Path resim = klasor.resolve("resimler").resolve(ad);
        // Ad kontrolu, adrese "../" yazip baska dosyalari okumayi engeller.
        if (!ad.matches("R?\\d+-\\d+\\.(jpg|png|webp)") || !Files.exists(resim)) {
            throw new IllegalArgumentException("Fotoğraf bulunamadı.");
        }
        return Files.readAllBytes(resim);
    }

    // Listedeki nesnenin turu onemli degil, Kaydedilebilir olmasi yeterli.
    public void yaz(Tablo tablo, List<? extends Kaydedilebilir> liste) throws IOException {
        Files.createDirectories(klasor);
        List<String> satirlar = new ArrayList<>();
        satirlar.add(tablo.getBaslik()); // ilk satir sutun adlari
        for (Kaydedilebilir nesne : liste) {
            satirlar.add(nesne.satiraCevir());
        }
        // Once gecici dosyaya yaz, bitince asil dosyanin yerine koy.
        // Program yazarken kapansa bile eski dosya bozulmaz.
        Path gecici = klasor.resolve(tablo.getDosyaAdi() + ".gecici");
        Files.write(gecici, satirlar, StandardCharsets.UTF_8);
        Files.move(gecici, klasor.resolve(tablo.getDosyaAdi()), StandardCopyOption.REPLACE_EXISTING);
    }

    // Ilk satirdaki basligi kontrol eder, sonraki her satiri ";" isaretinden bolup dondurur.
    public List<String[]> oku(Tablo tablo) throws IOException {
        List<String[]> kayitlar = new ArrayList<>();
        String ad = tablo.getDosyaAdi();
        Path dosya = klasor.resolve(ad);
        if (!Files.exists(dosya)) {
            return kayitlar; // ilk calistirmada dosya henuz yoktur
        }
        List<String> satirlar = Files.readAllLines(dosya, StandardCharsets.UTF_8);
        // Not Defteri dosya basina gorunmez bir isaret (BOM) ekleyebilir, onu at.
        String ilk = satirlar.isEmpty() ? "" : satirlar.get(0).replace("\uFEFF", "").trim();
        // Sutunlar adlariyla eslesir: eski dosyada olmayan yeni sutunlar bos gelir, veri kaybolmaz.
        List<String> dosyadaki = Arrays.asList(ilk.split(";"));
        String[] beklenen = tablo.getBaslik().split(";");
        if (!Arrays.asList(beklenen).containsAll(dosyadaki)) {
            throw new IOException(ad + " dosyasinin ilk satiri su olmali: " + tablo.getBaslik()
                    + "\nBu veri eski surumdense veri klasorunu baska yere tasi ve tekrar calistir.");
        }
        for (int i = 1; i < satirlar.size(); i++) {
            if (satirlar.get(i).trim().isEmpty()) continue;
            String[] p = satirlar.get(i).split(";", -1);
            if (p.length != dosyadaki.size()) {
                throw new IOException(ad + " dosyasinin " + (i + 1) + ". satirinda "
                        + dosyadaki.size() + " alan olmali, " + p.length + " var.");
            }
            String[] kayit = new String[beklenen.length];
            for (int s = 0; s < beklenen.length; s++) {
                int yer = dosyadaki.indexOf(beklenen[s]);
                kayit[s] = yer < 0 ? "" : p[yer];
            }
            kayitlar.add(kayit);
        }
        return kayitlar;
    }
}
