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
    /**
     * Vevői PDF/Excel megjelenő szöveg (mint {@code ajanlat_nev}). Üres: a rövid {@link #nev}.
     */
    public String ajanlatNev = "";
    /**
     * Egyszeri anyagkalkuláció sorai (csak az ajánlaton). Üres lista = nincs bontás.
     * Összegük az {@link #egyediAnyagAr} / {@link #anyagEgysegKezi} forrása lehet.
     */
    public List<GipszEgyediAnyagTetel> egyediAnyagTetelek = new ArrayList<>();
    /** null = a norma egysége szerint számított mennyiség. */
    public Double mennyisegKezi;
    /**
     * A táblában látható munkamagasság. Új tételen a helyiség belmagassága, ha az meg van adva.
     * null csak helyiség nélkül, vagy ha a belmagasság üres és nem írták kézzel.
     */
    public Double munkamagassagM;
    /** Igaz, ha a munkamagasságot a felület táblájában írták át. A belmagasság változása ezt nem írja felül. */
    public boolean munkamagassagKezi;
    /** null = a helyiség hordási távolsága. */
    public Double hordasiTavolsagM;
    /** 0 = a norma alakszorzója, ha az is 0, akkor 1. */
    public double alakSzorzo;
    /** null = a képlet munkadíja. Beírt szám: végleges Ft/egység, órából nem számolódik újra. */
    public Double munkadijEgysegKezi;
    /**
     * null = a termékárból számolt anyag.
     * Ha {@link #anyagEgysegVegleges}: a beírt szám a végleges anyag Ft/egység, haszonkulcs nélkül.
     * Ha nem végleges: a korábbi jelentés, haszonkulcs előtti alap (már mentett ajánlat).
     */
    public Double anyagEgysegKezi;
    /** Igaz, ha az anyag egységárat a sorban végleges árként írták be. A görbe ilyenkor nem kerül rá. */
    public boolean anyagEgysegVegleges;
    /** null = az anyag kedvezmény százalékából. Beírt szám: a sor kedvezményes anyag egységára. */
    public Double kedvezmenyesAnyagKezi;
    /** null = a munkadíj kedvezmény százalékából. Beírt szám: a sor kedvezményes munkadíj egységára. */
    public Double kedvezmenyesMunkadijKezi;
    /** null = automatikus haszonkulcs. Beírt szám: kézi százalék, a számítás nem írja felül. */
    public Double haszonSzazalekKezi;
    /** A sor hulladéka. 0,05 = 5%. A mennyiségbe egyszer kerül be. */
    public double hulladek = 0.05;
    public int sorrend;
    public List<GipszNyilas> nyilasok = new ArrayList<>();
    /**
     * A külső költségvetés forrásmunkalapja. null, ha a sor nem importból jött,
     * vagy régi ajánlat.
     */
    public String forrasLapNev;
    /** 0-alapú munkalap index. null, ha nincs forrás. */
    public Integer forrasLapIndex;
    /**
     * 0-alapú Excel/CSV sor a forráslapon. A megjelenő Forrássor ettől 1-gyel nagyobb.
     * Törlés és átrendezés ezt nem írja át.
     */
    public Integer forrasSor;
    public String tetelszam;
    /**
     * A költségvetés eredeti megnevezése. A {@link #nev} normaillesztéskor a norma
     * neve lehet; ez a mező akkor is megmarad. TEXT, nem VARCHAR(255).
     */
    public String eredetiSzoveg;
    public String eredetiEgyseg;
}
