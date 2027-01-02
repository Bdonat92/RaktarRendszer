package MunkaKezeles.gipszarajanlat;

/**
 * Kapcsolat egy normaszerep és a termekek tábla között.
 * Az ár a termek_arak legutóbbi netto_ar mezője, nem a régi egysegar oszlop.
 */
public class GipszNormaAnyag {

    public int id;
    public int normaId;
    /** LAP, OSZLOP, VEZETO, GYAPOT, GLETT, ELVEDO, CSAVAR, KAZETTA, FOTARTO, KERESZTTARTO, PARAZARO, AKUSZTIKUS. */
    public String szerep = "";
    /** A párosított termék. Null, ha a törzsben nincs találat. */
    public Integer termekId;
    /** Null: a termék alap beszállítója, illetve a legutóbbi pozitív ár. */
    public Integer beszallitoId;
    public String nev = "";
    /** Futásidőben a termék neve. Üres párosításnál nem áforrás. */
    public String termekNev = "";
    public String beszallitoNev = "";
    public String egyseg = "";
    /** A felhasználó által választott ár-egység. Üres: a mennyiséghez illő kisebb egység. */
    public String arEgyseg = "";
    /** A termék nagy egysége, például Tábla vagy Doboz. */
    public String egysegFo = "";
    /** A termék kisebb egysége, például m² vagy Darab. */
    public String egysegMasodik = "";
    /** Kisebb egység a nagy egységben. */
    public double atvalto;
    /** Nagy egység nettó ára. */
    public double nettoAr;
    /** Kisebb egység nettó ára. A számítás ezt használja m2-re és darabra. */
    public double nettoAr2;
    public double mennyisegPerEgyseg;
    /** 0 hulladék: a számítás a felület hulladékát használja. */
    public double hulladek;
    /** Ár a számítás egységére (m2, fm, db), nem a táblára vagy a dobozra. */
    public double egysegar;
    /** Igaz, ha az anyag a független szakági törzsből jön, nem a raktári termekek táblából. */
    public boolean fuggetlen;
    public Integer szakagiAnyagId;
    /** Igaz, ha nincs megbízható nettó ár. A sor ilyenkor árazatlan. */
    public boolean arHianyzik;

    public String megjelenitoEgyseg() {
        if (arEgyseg != null && !arEgyseg.isBlank()) {
            return arEgyseg;
        }
        if (egysegMasodik != null && !egysegMasodik.isBlank()) {
            return egysegMasodik;
        }
        return egyseg == null ? "" : egyseg;
    }

    public boolean nagyEgyseg() {
        return egysegFo != null && !egysegFo.isBlank()
                && egysegFo.equalsIgnoreCase(megjelenitoEgyseg())
                && (egysegMasodik == null || !egysegFo.equalsIgnoreCase(egysegMasodik));
    }

    public double megjelenitoAr() {
        if (nagyEgyseg() && nettoAr > 0) {
            return nettoAr;
        }
        if (nettoAr2 > 0) {
            return nettoAr2;
        }
        return egysegar;
    }

    /** A calc egységben megadott mennyiség forintértéke a választott egységgel is ugyanaz. */
    public double sorFt(double calcMennyiseg) {
        if (nagyEgyseg() && atvalto > 0 && nettoAr > 0) {
            return calcMennyiseg / atvalto * nettoAr;
        }
        double ar = egysegar > 0 ? egysegar : megjelenitoAr();
        return calcMennyiseg * ar;
    }
}
