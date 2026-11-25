package MunkaKezeles.gipszarajanlat;

import java.util.ArrayList;
import java.util.List;

/** Egy helyiség egy felülete vagy darabos/fm tétele. */
public class GipszFelulet {

    public int id;
    public int normaId;
    public String nev = "";
    public double hosszM;
    public double magassagM;
    /** null = a norma egysége szerint számított mennyiség. */
    public Double mennyisegKezi;
    /** null = a helyiség belmagassága. */
    public Double munkamagassagM;
    /** null = a helyiség hordási távolsága. */
    public Double hordasiTavolsagM;
    /** 0 = a norma alakszorzója, ha az is 0, akkor 1. */
    public double alakSzorzo;
    public int sorrend;
    public List<GipszNyilas> nyilasok = new ArrayList<>();
}
