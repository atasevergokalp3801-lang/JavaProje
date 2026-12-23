public enum SiparisDurumu {
    HAZIRLANIYOR("Hazırlanıyor"),
    KARGODA("Kargoda"),
    TESLIM_EDILDI("Teslim edildi");

    private final String metin;

    SiparisDurumu(String metin) { this.metin = metin; }

    public String getMetin() { return metin; }

    public boolean sonMu() { return this == TESLIM_EDILDI; }

    public SiparisDurumu sonraki() {
        return sonMu() ? this : values()[ordinal() + 1];
    }
}
