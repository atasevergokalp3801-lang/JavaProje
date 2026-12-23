// Yonetici onayindan gecen her sey (ilan ve reklam) bu durumlari kullanir.
public enum OnayDurumu {
    BEKLIYOR("Onay bekliyor"),
    YAYINDA("Yayında"),
    REDDEDILDI("Reddedildi");

    private final String metin;

    OnayDurumu(String metin) { this.metin = metin; }

    public String getMetin() { return metin; }
}
