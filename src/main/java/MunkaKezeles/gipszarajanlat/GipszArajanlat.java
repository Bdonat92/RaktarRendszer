package MunkaKezeles.gipszarajanlat;

import java.sql.Date;
import java.util.ArrayList;
import java.util.List;

public class GipszArajanlat {

    public int id;
    /** Kapcsolt munka, ha van. A számítás nem használja. */
    public Integer munkaid;
    /**
     * A rajz ({@code rajzok.id}), amelyből az ajánlat nyílt, vagy amelynek
     * épületmodelljéből a mennyiség bekerült. A {@code gipsz_arajanlat.forras_rajz_id}
     * oszlopban él, hogy a mentett ajánlat újra megtalálja az {@code epulet_modell} sort.
     */
    public Integer forrasRajzId;
    public String nev = "";
    /** Árajánlat vagy Felmérési napló. Új dokumentumnál Árajánlat. */
    public String tipus = "Árajánlat";
    public String megrendelo = "";
    public String helyszin = "";
    public Date datum;
    public int ervenyesNap;
    /** Egy irány, kilométer. A számítás oda-vissza számol. */
    public double utazasKm;
    /** Vízszintes anyaghordás méterben, ugyanazon a szinten. A helyiség felülírhatja. */
    public double vizszintesHordasM;
    /** Hányadik emeletre kell felvinni az anyagot. 0 = földszint. */
    public int emelet;
    /**
     * Lift van az emeletre. Igaz: az emelet miatti időpótlék harmada, a földszinti alap marad.
     * Régi ajánlaton hamis.
     */
    public boolean lift;
    /** 0 = a gipsz beállítás óradíja. */
    public double oradij;
    /** Hányan végzik a munkát. Alap 2, a számításban legalább 1. */
    public int letszam = 2;
    /** Napi munkaóra. 0 esetén a beállítás, az is 0 esetén 8. */
    public double napiOra;
    /** A számítás ezt használja, nem esik vissza a beállításra. */
    public double afaSzazalek;
    /**
     * Régi, egyetlen kedvezmény százalék. Ha {@link #anyagKedvezmenySzazalek} és
     * {@link #munkadijKedvezmenySzazalek} is null, ez vonatkozik anyagra és munkadíjra is.
     */
    public double kedvezmenySzazalek;
    /**
     * Anyag kedvezmény százaléka. null = nincs külön megadva.
     * Ha mindkét bontott mező null, a régi {@link #kedvezmenySzazalek} érvényes.
     */
    public Double anyagKedvezmenySzazalek;
    /** Munkadíj kedvezmény százaléka. null = nincs külön megadva. */
    public Double munkadijKedvezmenySzazalek;
    /** Anyagár haszonkulcsa, százalék, ha {@link #haszonKezi}. A hulladékot nem szorozza még egyszer. */
    public double haszonSzazalek;
    /**
     * Igaz, ha ezt a százalékot kézzel adták meg az egész ajánlatra.
     * Hamis: a soronként nem felülírt tételek haszonkulcsa az anyag egységár görbéjéből jön.
     */
    public boolean haszonKezi;
    /** Bekapcsolva a keletkezett hulladék elszállítása külön díj. */
    public boolean hulladekElszallitas;
    public String megjegyzes = "";
    /**
     * A külső költségvetés oszlopszerepei. null, ha régi ajánlat, vagy még nem volt
     * oszlopazonosítás. A kalkuláció árazását nem változtatja.
     */
    public GipszKoltsegvetesOszlop koltsegvetesOszlop;
    /** A megnyitott költségvetés eredeti útvonala. null régi ajánlaton. */
    public String koltsegvetesForrasUt;
    /**
     * Az alkalmazás adatainál tartott munkamásolat. A későbbi visszaírás ezt használhatja.
     * null, ha nem készült másolat.
     */
    public String koltsegvetesMasolatUt;
    public String koltsegvetesLapNev;
    /** 0-alapú munkalap. null, ha nincs forrás. */
    public Integer koltsegvetesLapIndex;
    /**
     * Bekapcsolva a PDF, az Excel és a költségvetés-visszaírás euróban készül.
     * A képernyő táblája és a számítás forint marad.
     */
    public boolean euroKimenet;
    /** 1 euró hány forint. Csak a kimeneti fájl váltásakor számít. */
    public double euroArfolyam;
    public List<GipszHelyiseg> helyisegek = new ArrayList<>();

    public String dokumentumCim() {
        return "Felmérési napló".equals(tipus) ? "Felmérési napló" : "Árajánlat";
    }
}
