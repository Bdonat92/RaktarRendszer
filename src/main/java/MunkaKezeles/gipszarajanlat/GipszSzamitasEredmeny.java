package MunkaKezeles.gipszarajanlat;

import java.util.ArrayList;
import java.util.List;

/** Teljes árajánlat-számítás. A kedvezmény és az áfa az összesítésen van, nem a sorokon. */
public class GipszSzamitasEredmeny {

    public List<GipszSorEredmeny> sorok = new ArrayList<>();
    public double anyagNetto;
    /** Csak a felületek munkadíja, kiszállás nélkül. */
    public double munkadijNetto;
    /** Oda-vissza kilométer. */
    public double utazasKm;
    public double utazasOra;
    public double utazasDij;
    public double kedvezmeny;
    public double netto;
    public double afa;
    public double brutto;
    public double oradij;
    public String utazasKeplet = "";
}
