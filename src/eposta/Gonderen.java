package eposta;

public enum Gonderen {
    SGM("SGM", "#0b79bf"),
    MARMARA_BANK("MarmaraBank (demo)", "#003d72");

    private final String ad;
    private final String renk;

    Gonderen(String ad, String renk) {
        this.ad = ad;
        this.renk = renk;
    }

    public String getAd() {
        return ad;
    }

    public String getRenk() {
        return renk;
    }
}
