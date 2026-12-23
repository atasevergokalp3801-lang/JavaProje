public enum ReklamKonumu {
    SOL("Sol kenar"),
    SAG("Sağ kenar");

    private final String metin;

    ReklamKonumu(String metin) { this.metin = metin; }

    public String getMetin() { return metin; }
}
