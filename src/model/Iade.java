package model;

import java.security.SecureRandom;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;

public class Iade {

    public static final List<String> SEBEPLER = Collections.unmodifiableList(
        Arrays.asList(
            "Ürün hasarlı veya bozuk",
            "Yanlış ürün geldi",
            "Ürün açıklamadaki gibi değil",
            "Beden veya ölçü uymadı",
            "Fikrimi değiştirdim",
            "Diğer"
        )
    );
    public static final Iade YOK = new Iade("", "", "");

    private final String sebep;
    private final String kargoKodu;
    private final String retNedeni;

    public Iade(String sebep, String kargoKodu, String retNedeni) {
        this.sebep = sebep;
        this.kargoKodu = kargoKodu;
        this.retNedeni = retNedeni;
    }

    static Iade baslat(String sebep) {
        return new Iade(sebep, String.format("SGM%09d", new SecureRandom().nextInt(1000000000)), "");
    }

    Iade reddet(String neden) {
        return new Iade(sebep, kargoKodu, neden);
    }

    public boolean varMi() {
        return !sebep.isEmpty();
    }

    public String getSebep() {
        return sebep;
    }

    public String getKargoKodu() {
        return kargoKodu;
    }

    public String getRetNedeni() {
        return retNedeni;
    }

    String satiraCevir() {
        return String.join(";", sebep, kargoKodu, retNedeni);
    }
}
