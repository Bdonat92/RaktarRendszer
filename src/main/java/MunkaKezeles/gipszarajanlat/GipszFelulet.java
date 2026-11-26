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
    /** Katalóguson kívüli sor. A normaId ilyenkor 0. */
    public boolean egyedi;
    /** m2, fm vagy db, ha a sor egyedi. */
    public String egyediEgyseg = "";
    public double egyediOra;
    public double egyediAnyagAr;
    /** null = a norma egysége szerint számított mennyiség. */
    public Double mennyisegKezi;
    /** null = a helyiség belmagassága. */
    public Double munkamagassagM;
    /** null = a helyiség hordási távolsága. */
    public Double hordasiTavolsagM;
    /** 0 = a norma alakszorzója, ha az is 0, akkor 1. */
    public double alakSzorzo;
    /** null = a képlet munkadíja. Beírt szám: végleges Ft/egység, kiszállás nélkül. */
    public Double munkadijEgysegKezi;
    /** null = a termékárból számolt anyag. Beírt szám: haszonkulcs előtti anyag Ft/egység. */
    public Double anyagEgysegKezi;
    /** A sor hulladéka. 0,05 = 5%. A mennyiségbe egyszer kerül be. */
    public double hulladek = 0.05;
    public int sorrend;
    public List<GipszNyilas> nyilasok = new ArrayList<>();
}
