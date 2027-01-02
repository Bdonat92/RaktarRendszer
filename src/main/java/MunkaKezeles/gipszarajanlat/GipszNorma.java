package MunkaKezeles.gipszarajanlat;

import java.util.ArrayList;
import java.util.List;

/** Beépítési norma. A q2Benne csak jelzés, a számítás nem ad hozzá külön Q2 tételt. */
public class GipszNorma {

    public int id;
    public String kategoria = "";
    public String kod = "";
    public String nev = "";
    /**
     * Marketinges megnevezés az ajánlat PDF/Excel vevői táblájához ({@code eszkozok.ajanlat_nev}).
     * Üresen a rövid {@link #nev} marad a vevőnél is.
     */
    public String ajanlatNev = "";
    /** Kapcsolt sor az eszkozok táblában. A név, a kategória és a termékek onnan jönnek. */
    public Integer eszkozId;
    /** Az eszköz kategóriaútvonala, csak megjelenítésre. A gipsz_norma.kategoria marad a számításnak. */
    public String eszkozKategoria = "";
    /** A termék név, egység, beszállító és ár már be van olvasva. A katalógusfa enélkül is épül. */
    public boolean anyagFeloldva;
    /** m2, fm vagy db. */
    public String egyseg = "m2";
    public double oraPerEgyseg;
    /** 0,05 = 5%. Ha hulladekSajat hamis, a közös alap hulladék érvényes. */
    public double hulladek = 0.05;
    /** Igaz, ha ezt a százalékot a normánál írták felül, nem a közös alapot követi. */
    public boolean hulladekSajat;
    public double alakSzorzo = 1;
    public boolean q2Benne;
    public int sorrend;
    public boolean aktiv = true;
    /** 0, ha nincs vázkiosztás. */
    public double oszlopKiosztasM;
    /** Hány oldalra kerül lap. 0, ha nincs. A doboz 2, 3 vagy 4 is lehet. */
    public int lapOldal;
    /** Réteg oldalanként. */
    public int lapReteg;
    public List<GipszNormaAnyag> anyagok = new ArrayList<>();
    /** Igaz, ha a tétel a független szakági törzsből jön, nem a gipszkarton eszközlistából. */
    public boolean szakagi;
    /** Például Gépi földmunka. Üres a gipszkartonnál. */
    public String szakag = "";
    public double geporaPerEgyseg;
    public double szakmunkasOraPerEgyseg;
    public String gepTipus = "";
    public String megjegyzes = "";

    public boolean szakagi() {
        return szakagi;
    }
}
