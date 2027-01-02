package MunkaKezeles.szakagi;

import java.util.ArrayList;
import java.util.List;

/** Szakági norma. A munkadíj órából és a kalkuláció óradíjából áll össze. */
public class SzakagiNorma {

    public int id;
    public String szakag = SzakagiAzon.SZAKAG_GEPI_FOLDMUNKA;
    public String kategoria = "";
    public String kod = "";
    public String nev = "";
    public String ajanlatNev = "";
    public String egyseg = "m3";
    public double geporaPerEgyseg;
    public double szakmunkasOraPerEgyseg;
    public double oraPerEgyseg;
    public String gepTipus = "";
    public double hulladek;
    public String megjegyzes = "";
    public String oraIndoklas = "";
    public int sorrend;
    public boolean aktiv = true;
    public List<SzakagiNormaAnyag> anyagok = new ArrayList<>();
}
