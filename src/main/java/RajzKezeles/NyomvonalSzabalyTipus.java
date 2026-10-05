package RajzKezeles;

public enum NyomvonalSzabalyTipus {
    HARD("Kötelező korlát",
            "A program nem lépheti túl. Például max. faláttörés = 0 azt jelenti: tilos átmenni a tömör falon."),
    SOFT("Költség",
            "Minél nagyobb a szám, annál inkább elkerüli ezt (hosszabb kábel, több törés, faláttörés)."),
    PREFERENCE("Előny",
            "Minél nagyobb, annál inkább ezt az utat választja (ajtó, folyosó). 0 = nincs előny.");

    public final String cimke;
    public final String magyarazat;

    NyomvonalSzabalyTipus(String cimke, String magyarazat) {
        this.cimke = cimke;
        this.magyarazat = magyarazat;
    }

    @Override
    public String toString() {
        return cimke;
    }
}
