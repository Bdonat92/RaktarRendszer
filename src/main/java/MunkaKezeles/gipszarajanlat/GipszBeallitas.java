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
    /** Új árajánlat alap haszonkulcsa, százalék. */
    public double haszonSzazalek = 0;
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
}
