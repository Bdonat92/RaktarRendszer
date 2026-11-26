package MunkaKezeles.gipszarajanlat;

/**
 * Gipszkarton árajánlat globális számítási paraméterei.
 * Az óradíj és az áfa a céges alap; az ajánlat felülírhatja az óradíjat, ha az nagyobb nullánál.
 */
public class GipszBeallitas {

    public int id;
    public double oradij = 7500;
    /** E magasságig nincs pótlék. */
    public double magassagViszonyitasM = 3;
    /** Pótlék méterenként a viszonyítás felett (0,08 = 8%). */
    public double magassagPotlek = 0.08;
    /** E fölött a szorzó nem nő tovább, a sor egyedi magasságú. */
    public double magassagPlafonM = 8;
    /** E hordási távolságig nincs pótlék. */
    public double tavolsagViszonyitasM = 15;
    /** Pótlék 10 méterenként a viszonyítás felett (0,05 = 5%). */
    public double tavolsagPotlek = 0.05;
    /** E fölött a távolságszorzó nem nő tovább, a sor egyedi. */
    public double tavolsagPlafonM = 80;
    public double utazasKmPerOra = 60;
    /** Napi munkaóra a munkanap és a kiszállások számához. */
    public double napiOra = 8;
    /** 27, ha a beallitasok tábla Afa kulcsa nem olvasható. */
    public double afaSzazalek = 27;
}
