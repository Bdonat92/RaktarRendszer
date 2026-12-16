package MunkaKezeles.gipszarajanlat;

import java.util.ArrayList;
import java.util.List;

/** Teljes árajánlat-számítás. Az áfa az összesítésen van. A kedvezmény soronként és összesítve is. */
public class GipszSzamitasEredmeny {

    public List<GipszSorEredmeny> sorok = new ArrayList<>();
    /**
     * Belső kalkuláció: a vevői tételek, és minden felület nyílása saját sorként.
     * A vevői összesítőt és a vevői exportot nem módosítja.
     */
    public List<GipszSorEredmeny> belsoSorok = new ArrayList<>();
    public double anyagNetto;
    /** A tételek munkadíja, a beépített kiszállással együtt. */
    public double munkadijNetto;
    /** A tételek órája, kiszállás nélkül. */
    public double osszOra;
    public int letszam = 2;
    public double napiOra = 8;
    public int munkanap;
    public int kiszallasokSzama;
    /** Egy oda-vissza út órában, egy főre. */
    public double egyForduloOra;
    /** Oda-vissza kilométer. */
    public double utazasKm;
    /** A brigád összes fizetett utazási órája. */
    public double utazasOra;
    /** A munkadíjba beépített kiszállási díj. A végösszeghez külön nem adódik. */
    public double utazasDij;
    public double bontasM3;
    public double epitesM3;
    public double hulladekM3;
    public boolean hulladekElszallitas;
    public int kontenerDb;
    public double kontenerDij;
    public double pakolasDij;
    public double elszallitasDij;
    /** Anyag kedvezmény forintja (vállalt anyag − kedvezményes anyag). */
    public double anyagKedvezmeny;
    /** Munkadíj kedvezmény forintja (vállalt munkadíj − kedvezményes munkadíj). */
    public double munkadijKedvezmeny;
    /** A két kedvezmény forintja együtt. */
    public double kedvezmeny;
    public double netto;
    public double afa;
    public double brutto;
    public double oradij;
    public int emelet;
    public double emeletSzorzo = 1;
    /** Igaz, ha az emeleti pótlék a lift miatt harmad. */
    public boolean lift;
    public String utazasKeplet = "";
}
