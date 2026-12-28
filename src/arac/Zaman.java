package arac;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.time.temporal.TemporalAccessor;

public class Zaman {

    private static final DateTimeFormatter BICIM = DateTimeFormatter.ofPattern("dd.MM.yyyy HH:mm");
    private static final DateTimeFormatter GUN_BICIMI = DateTimeFormatter.ofPattern("dd.MM.yyyy");

    private Zaman() {}

    public static String simdi() {
        return LocalDateTime.now().format(BICIM);
    }

    public static LocalDateTime oku(String tarih) {
        return LocalDateTime.parse(tarih, BICIM);
    }

    public static String gun(TemporalAccessor zaman) {
        return GUN_BICIMI.format(zaman);
    }
}
