package MunkaKezeles.gipszarajanlat;

/**
 * Gipszkarton árajánlat globális számítási paraméterei.
 * Az óradíj és az áfa a céges alap; az ajánlat felülírhatja az óradíjat, ha az nagyobb nullánál.
 */
public class GipszBeallitas {

    public int id;
    public double oradij = 7000;
    /** E magasságig nincs pótlék. */
    public double magassagViszonyitasM = 3;
    /** Pótlék méterenként a viszonyítás felett (0,08 = 8%). */
    public double magassagPotlek = 0.08;
    /** E fölött a szorzó nem nő tovább, a sor egyedi magasságú. */
    public double magassagPlafonM = 8;
    /** Ingyenes vízszintes hordás. E távolságig a szorzó 1, csak a felette lévő méter emel. */
    public double tavolsagViszonyitasM = 30;
    /** Pótlék 10 méterenként a viszonyítás felett (0,05 = 5%). */
    public double tavolsagPotlek = 0.05;
    /** E fölött a távolságszorzó nem nő tovább, a sor egyedi. */
    public double tavolsagPlafonM = 80;
    /** Emeletenkénti időpótlék. 0,10 = szintenként +10% munkaóra. */
    public double emeletPotlek = 0.10;
    public double utazasKmPerOra = 60;
    /** Ingyenes utazás egy irányban. Csak az e feletti kilométer kerül az órába. */
    public double ingyenesUtazasKm = 30;
    /** Napi munkaóra a munkanap és a kiszállások számához. */
    public double napiOra = 8;
    /** Új árajánlat alap létszáma („hányan végzik”). Legalább 1. */
    public int letszam = 2;
    /** Új árajánlat kézi haszonkulcsa, ha az automatikus görbe ki van kapcsolva. */
    public double haszonSzazalek = 0;
    /**
     * Alacsony egységár haszonkulcsa (a felületen „min”). c = 0-nál ez az érték.
     * A görbe: also + (felso − also) / (1 + (c / C0)^p), ahol felso ez a mező.
     */
    public double haszonAlacsony = 130;
    /** Magas egységár haszonkulcsa (a felületen „max”). A görbe ehhez tart, ide szorítva. */
    public double haszonMagas = 35;
    /** Középköltség: ennél az egységárnál a haszonkulcs a két határ közepe. Ft. */
    public double haszonC0 = 6000;
    /** Meredekség. 1 = folytonos fordított arány. */
    public double haszonP = 1;
    /** 27, ha a beallitasok tábla Afa kulcsa nem olvasható. */
    public double afaSzazalek = 27;
    /** Új felület és a norma alap hulladéka. 0,05 = 5%. */
    public double hulladek = 0.05;
    /** Konténer térfogata m3. */
    public double kontenerM3 = 4;
    /** Egy konténer normaára, Ft/db. */
    public double kontenerFt = 45000;
    /** Pakolás óraigénye, óra/m3. */
    public double pakolasOraPerM3 = 0.40;
    /** Elszállítás normaára, Ft/m3. */
    public double elszallitasFtPerM3 = 8000;

    /**
     * Egységnyi bekerülési árhoz tartozó haszonkulcs, százalék.
     * {@code c} az anyag egységár + munkadíj egységár, haszonkulcs előtt.
     * c = 0 → alacsony egységár kulcsa. A középköltségnél a két határ közepe.
     * A két határ közé szorítja, akkor is, ha a mezők fel vannak cserélve.
     */
    public double egysegHaszonSzazalek(double egysegKoltseg) {
        double felso = haszonAlacsony;
        double also = haszonMagas;
        double c = egysegKoltseg;
        if (Double.isNaN(c) || Double.isInfinite(c) || c < 0d) {
            c = 0d;
        }
        double ertek;
        if (c == 0d || !(haszonC0 > 0d) || Double.isNaN(haszonP) || Double.isInfinite(haszonP)) {
            ertek = c > 0d && !(haszonC0 > 0d) ? also : felso;
        } else {
            double hatvany = Math.pow(c / haszonC0, haszonP);
            if (Double.isNaN(hatvany) || Double.isInfinite(hatvany)) {
                ertek = also;
            } else {
                ertek = also + (felso - also) / (1d + hatvany);
            }
        }
        double lent = Math.min(also, felso);
        double fent = Math.max(also, felso);
        if (Double.isNaN(ertek) || ertek > fent) {
            return fent;
        }
        if (ertek < lent) {
            return lent;
        }
        return ertek;
    }
}
