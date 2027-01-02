package MunkaKezeles.gipszarajanlat;

import java.util.ArrayList;
import java.util.List;

public class GipszHelyiseg {

    public int id;
    public String nev = "";
    public double belmagassagM;
    public double hordasiTavolsagM;
    /** 0 = az ajánlat vagy a gipsz beállítás óradíja. */
    public double oradij;
    public int sorrend;
    public List<GipszFelulet> feluletek = new ArrayList<>();
}
