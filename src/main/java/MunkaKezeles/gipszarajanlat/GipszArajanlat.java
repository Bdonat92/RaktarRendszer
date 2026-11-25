package MunkaKezeles.gipszarajanlat;

import java.sql.Date;
import java.util.ArrayList;
import java.util.List;

public class GipszArajanlat {

    public int id;
    /** Kapcsolt munka, ha van. A számítás nem használja. */
    public Integer munkaid;
    public String nev = "";
    public String megrendelo = "";
    public String helyszin = "";
    public Date datum;
    public int ervenyesNap;
    /** Egy irány, kilométer. A számítás oda-vissza számol. */
    public double utazasKm;
    /** 0 = a gipsz beállítás óradíja. */
    public double oradij;
    /** A számítás ezt használja, nem esik vissza a beállításra. */
    public double afaSzazalek;
    public double kedvezmenySzazalek;
    public String megjegyzes = "";
    public List<GipszHelyiseg> helyisegek = new ArrayList<>();
}
