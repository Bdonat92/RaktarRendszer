package RajzKezeles;

/** Katalógus: új szabály = új kód, a motor a súlyt olvassa. */
public enum NyomvonalSzabalyKod {
    HOSSZ("Vezetékhossz", NyomvonalSzabalyTipus.SOFT, 1),
    FAL_ATTORES("Faláttörés kerülése", NyomvonalSzabalyTipus.SOFT, 800),
    MAX_ATTORES("Max. faláttörés (darab)", NyomvonalSzabalyTipus.HARD, 0),
    AJTO("Ajtó / nyílás előny", NyomvonalSzabalyTipus.PREFERENCE, 50),
    FOLYOSO("Folyosó / közlekedő előny", NyomvonalSzabalyTipus.PREFERENCE, 70),
    HELYISEG_VALTAS("Helyiségváltás", NyomvonalSzabalyTipus.SOFT, 12),
    TORES("Derékszögű törés", NyomvonalSzabalyTipus.SOFT, 2),
    FALON_VEZETES("Falra fordulás, fal menti vezetés", NyomvonalSzabalyTipus.HARD, 1);

    public final String cimke;
    public final NyomvonalSzabalyTipus alapTipus;
    public final double alapSuly;

    NyomvonalSzabalyKod(String cimke, NyomvonalSzabalyTipus alapTipus, double alapSuly) {
        this.cimke = cimke;
        this.alapTipus = alapTipus;
        this.alapSuly = alapSuly;
    }

    @Override
    public String toString() {
        return cimke;
    }
}
