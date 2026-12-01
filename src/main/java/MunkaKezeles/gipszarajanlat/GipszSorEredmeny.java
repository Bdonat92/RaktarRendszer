package MunkaKezeles.gipszarajanlat;

import java.util.ArrayList;
import java.util.List;

/** Egy felület kiszámolt sora. Az összegek forintra kerekítettek. */
public class GipszSorEredmeny {

    public String helyiseg = "";
    /** Rövid / belső név (szerkesztő tábla, kalkuláció). */
    public String megnevezes = "";
    /**
     * Vevői PDF/Excel megnevezés: eszköz {@code ajanlat_nev}, ha van; különben {@link #megnevezes}.
     */
    public String vevoiMegnevezes = "";
    public String egyseg = "";
    public double mennyiseg;
    /** Igaz, ha a mennyiség nem a méretekből, hanem kézi nettóból jön. */
    public boolean keziMennyiseg;
    public double oraPerEgyseg;
    /** A pótlékhoz használt munkamagasság, plafon fölött is a tényleges érték. */
    public double magassagM;
    public double magassagSzorzo = 1;
    public boolean magassagEgyedi;
    /** A pótlékhoz használt hordási távolság. */
    public double tavolsagM;
    public double tavolsagSzorzo = 1;
    public boolean tavolsagEgyedi;
    /** Ingyenes vízszintes hordás, méter. */
    public double tavolsagIngyenesM;
    /** A szorzóba beszámított többlet méter az ingyenes szakasz felett. */
    public double tavolsagTobbM;
    /** 0 = földszint. */
    public int emelet;
    public double emeletSzorzo = 1;
    public double alakSzorzo = 1;
    public double ora;
    public double oradij;
    /** A felület kézi munkadíj-egységára, ha a felhasználó felülírta. */
    public Double munkadijEgysegKezi;
    /** A felület kézi anyag-egységára, ha a felhasználó felülírta. */
    public Double anyagEgysegKezi;
    /** Anyag egységár, haszonkulcs előtt. A görbe X tengelye; a munkadíj nem része. */
    public double koltsegEgyseg;
    /** A sorra alkalmazott haszonkulcs, százalék. */
    public double haszonSzazalek;
    /** Kézi felülírás. null = a görbe vagy az ajánlat kézi százaléka. */
    public Double haszonSzazalekKezi;
    /** A felület hulladéka, 0,05 = 5%. */
    public double hulladekArany = 0.05;
    /** Igaz, ha a számolt anyagmennyiség már tartalmazza a hulladékot. */
    public boolean hulladekAMennyisegben;
    public double munkadij;
    public double anyag;
    /** osszesen / mennyiseg, ha a mennyiség pozitív. */
    public double egysegar;
    public double osszesen;
    public String keplet = "";
    public List<GipszAnyagSor> anyagSorok = new ArrayList<>();
}
