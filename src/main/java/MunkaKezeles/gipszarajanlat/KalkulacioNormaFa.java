package MunkaKezeles.gipszarajanlat;

import MunkaKezeles.szakagi.SzakagiAzon;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import javax.swing.tree.DefaultMutableTreeNode;

/**
 * Közös normafa: a szakágak egymás mellett állnak, mint a tétel hozzáadásánál.
 * A gipszkarton a raktári termékeket mutatja; a többi szakág a független anyagnevet.
 */
public final class KalkulacioNormaFa {

    public static final String GIPSZ_SZAKAG = GipszEszkozKapocs.GYOKER;

    private static final String[] GIPSZ_KATEGORIAK = {
        "50-es válaszfal", "75-ös válaszfal", "100-as válaszfal", "125-ös válaszfal", "150-es válaszfal",
        "Előtétfal",
        "Álmennyezet, szimpla váz, fafödém", "Álmennyezet, szimpla váz, stukatúr", "Álmennyezet, szimpla váz, beton",
        "Álmennyezet, dupla váz, fafödém", "Álmennyezet, dupla váz, stukatúr", "Álmennyezet, dupla váz, beton",
        "Álmennyezet, egyéb",
        "Dobozolás", "Felár", "Tetőtér", "Szigetelés", "Nyílás és élképzés", "Felületképzés", "Szerelvény",
        "Akna", "Íves", "Egyéb",
        "Rendszerminősített / Válaszfal", "Rendszerminősített / Álmennyezet", "Rendszerminősített / Előtétfal"
    };

    private KalkulacioNormaFa() {
    }

    /** A fa első szintje: gipszkarton, utána a többi szakág név szerint. */
    public static String szakagNev(GipszNorma n) {
        if (n != null && n.szakagi()) {
            if (n.szakag != null && !n.szakag.isBlank()) {
                return n.szakag.trim();
            }
            return SzakagiAzon.SZAKAG_GEPI_FOLDMUNKA;
        }
        return GIPSZ_SZAKAG;
    }

    /** Szakág / munkanem útvonal, például {@code Gépi földmunka / Munkagödör és alap}. */
    public static String faUtvonal(GipszNorma n) {
        String szakag = szakagNev(n);
        if (n != null && n.szakagi()) {
            String kat = n.kategoria == null || n.kategoria.isBlank() ? "Egyéb" : n.kategoria.trim();
            if (kat.regionMatches(true, 0, szakag + " / ", 0, szakag.length() + 3)) {
                kat = kat.substring(szakag.length() + 3).trim();
            }
            String csoportElotag = SzakagiAzon.CSOPORT_ACS_TETO_BADOG + " / ";
            if (kat.regionMatches(true, 0, csoportElotag, 0, csoportElotag.length())) {
                return kat;
            }
            return SzakagiAzon.normaFaUtvonal(szakag, kat);
        }
        String kat = "";
        if (n != null && n.eszkozKategoria != null && !n.eszkozKategoria.isBlank()) {
            kat = n.eszkozKategoria.trim();
        } else if (n != null && n.kategoria != null && !n.kategoria.isBlank()) {
            kat = n.kategoria.trim();
        }
        if (kat.isEmpty()) {
            return GIPSZ_SZAKAG + " / Egyéb";
        }
        if (kat.equalsIgnoreCase(GIPSZ_SZAKAG) || kat.regionMatches(true, 0, GIPSZ_SZAKAG + " / ", 0,
                GIPSZ_SZAKAG.length() + 3)) {
            return kat;
        }
        return GipszEszkozKapocs.kategoriaUtvonal(kat);
    }

    public static DefaultMutableTreeNode gyoker(List<GipszNorma> forras, String szuro) {
        DefaultMutableTreeNode gyoker = new DefaultMutableTreeNode("Tételek");
        Map<String, DefaultMutableTreeNode> mappak = new LinkedHashMap<>();
        String q = szuro == null ? "" : szuro.trim().toLowerCase(Locale.ROOT);
        List<GipszNorma> rendezett = rendez(forras);
        for (GipszNorma n : rendezett) {
            String utvonal = faUtvonal(n);
            String szoveg = (ures(n.kod) + " " + ures(n.nev) + " " + utvonal + " " + szakagNev(n))
                    .toLowerCase(Locale.ROOT);
            if (!q.isEmpty() && !szoveg.contains(q)) {
                continue;
            }
            mappa(gyoker, mappak, utvonal).add(new DefaultMutableTreeNode(n));
        }
        return gyoker;
    }

    public static List<GipszNorma> rendez(List<GipszNorma> forras) {
        List<GipszNorma> lista = new ArrayList<>();
        if (forras != null) {
            for (GipszNorma n : forras) {
                if (n != null) {
                    lista.add(n);
                }
            }
        }
        lista.sort((a, b) -> {
            int szak = Integer.compare(szakagSorrend(szakagNev(a)), szakagSorrend(szakagNev(b)));
            if (szak != 0) {
                return szak;
            }
            int gyoker = SzakagiAzon.faGyokerNev(szakagNev(a))
                    .compareToIgnoreCase(SzakagiAzon.faGyokerNev(szakagNev(b)));
            if (gyoker != 0) {
                return gyoker;
            }
            int teto = Integer.compare(SzakagiAzon.tetoSzakagSorrend(szakagNev(a)),
                    SzakagiAzon.tetoSzakagSorrend(szakagNev(b)));
            if (teto != 0) {
                return teto;
            }
            int nev = szakagNev(a).compareToIgnoreCase(szakagNev(b));
            if (nev != 0) {
                return nev;
            }
            if (!a.szakagi() && !b.szakagi()) {
                int kat = Integer.compare(gipszKatSorrend(faUtvonal(a)), gipszKatSorrend(faUtvonal(b)));
                if (kat != 0) {
                    return kat;
                }
            } else {
                int kat = faUtvonal(a).compareToIgnoreCase(faUtvonal(b));
                if (kat != 0) {
                    return kat;
                }
            }
            int sorrend = Integer.compare(a.sorrend, b.sorrend);
            if (sorrend != 0) {
                return sorrend;
            }
            return ures(a.kod).compareToIgnoreCase(ures(b.kod));
        });
        return lista;
    }

    /** Gyári / törzs szerinti anyagszükséglet 1 normaegységre. */
    public static List<AnyagSzukseglet> anyagSzukseglet(GipszNorma n) {
        List<AnyagSzukseglet> lista = new ArrayList<>();
        if (n == null || n.anyagok == null) {
            return lista;
        }
        boolean szakagi = n.szakagi();
        for (GipszNormaAnyag a : n.anyagok) {
            if (a == null) {
                continue;
            }
            AnyagSzukseglet sor = new AnyagSzukseglet();
            sor.nev = anyagNev(a, szakagi);
            sor.egyseg = egyseg(a);
            sor.mennyisegPerEgyseg = a.mennyisegPerEgyseg;
            sor.veszteseg = a.hulladek;
            sor.fuggetlen = szakagi || a.fuggetlen;
            sor.szakagiAnyagId = a.szakagiAnyagId;
            sor.termekId = sor.fuggetlen ? null : a.termekId;
            sor.egysegar = a.egysegar;
            sor.arHianyzik = a.arHianyzik || (sor.fuggetlen && a.egysegar <= 0);
            sor.arForras = a.beszallitoNev == null ? "" : a.beszallitoNev;
            lista.add(sor);
        }
        return lista;
    }

    /**
     * Árazatlan, ha nincs megbízható nettó ár. Szakági anyagnál a törzs jelzése vagy a hiányzó
     * egységár; gipszkartonnál csak feloldott anyagnál a hiányzó raktári ár. Árat nem talál ki.
     */
    public static boolean arazatlanAnyag(GipszNormaAnyag a, GipszNorma n) {
        if (a == null) {
            return false;
        }
        if (a.arHianyzik) {
            return true;
        }
        boolean szakagi = (n != null && n.szakagi()) || a.fuggetlen;
        if (szakagi) {
            return a.egysegar <= 0;
        }
        if (n != null && !n.anyagFeloldva) {
            return false;
        }
        if (a.termekId == null || a.termekId <= 0) {
            return true;
        }
        return a.egysegar <= 0 && a.nettoAr <= 0 && a.nettoAr2 <= 0;
    }

    /** Igaz, ha a norma legalább egy anyaga árazatlan. Anyag nélküli tétel nem árazatlan. */
    public static boolean arazatlanNorma(GipszNorma n) {
        if (n == null || n.anyagok == null) {
            return false;
        }
        for (GipszNormaAnyag a : n.anyagok) {
            if (arazatlanAnyag(a, n)) {
                return true;
            }
        }
        return false;
    }

    /**
     * A fa csomópontja árazatlan, ha a tétel, vagy bármely leszármazott tétel árazatlan anyagot
     * tartalmaz. A szülő munkanem és szakág így nyitás nélkül is látszik.
     */
    public static boolean arazatlanCsomopont(DefaultMutableTreeNode csomop) {
        if (csomop == null) {
            return false;
        }
        Object adat = csomop.getUserObject();
        if (adat instanceof GipszNorma) {
            return arazatlanNorma((GipszNorma) adat);
        }
        for (int i = 0; i < csomop.getChildCount(); i++) {
            if (arazatlanCsomopont((DefaultMutableTreeNode) csomop.getChildAt(i))) {
                return true;
            }
        }
        return false;
    }

    /** Az árazatlan anyagok megjelenő nevei, a figyelmeztetéshez. */
    public static List<String> arazatlanAnyagnevek(GipszNorma n) {
        List<String> nevek = new ArrayList<>();
        if (n == null || n.anyagok == null) {
            return nevek;
        }
        boolean szakagi = n.szakagi();
        for (GipszNormaAnyag a : n.anyagok) {
            if (arazatlanAnyag(a, n)) {
                nevek.add(anyagNev(a, szakagi));
            }
        }
        return nevek;
    }

    /**
     * Figyelmeztető szöveg tétel hozzáadáskor. Null, ha a norma minden anyaga árazott.
     * A tétel ettől még hozzáadható.
     */
    public static String arazatlanFigyelmeztetes(GipszNorma n) {
        List<String> nevek = arazatlanAnyagnevek(n);
        if (nevek.isEmpty()) {
            return null;
        }
        String tetel = ures(n == null ? null : n.kod);
        if (n != null && n.nev != null && !n.nev.isBlank()) {
            tetel = tetel.isEmpty() ? n.nev.trim() : tetel + "  " + n.nev.trim();
        }
        String anyagok = String.join(", ", nevek);
        if (tetel.isEmpty()) {
            return "A tétel árazatlan anyagot tartalmaz: " + anyagok + ".";
        }
        return "A(z) " + tetel + " tétel árazatlan anyagot tartalmaz: " + anyagok + ".";
    }

    public static DefaultMutableTreeNode keresUt(DefaultMutableTreeNode gyoker, String... cimek) {
        DefaultMutableTreeNode aktualis = gyoker;
        if (aktualis == null || cimek == null) {
            return aktualis;
        }
        for (String cim : cimek) {
            aktualis = gyerekCimmel(aktualis, cim);
            if (aktualis == null) {
                return null;
            }
        }
        return aktualis;
    }

    public static List<String> gyerekCimek(DefaultMutableTreeNode csomop) {
        List<String> lista = new ArrayList<>();
        if (csomop == null) {
            return lista;
        }
        for (int i = 0; i < csomop.getChildCount(); i++) {
            DefaultMutableTreeNode gyerek = (DefaultMutableTreeNode) csomop.getChildAt(i);
            Object adat = gyerek.getUserObject();
            if (adat instanceof GipszNorma) {
                GipszNorma n = (GipszNorma) adat;
                lista.add(ures(n.kod));
            } else {
                lista.add(adat == null ? "" : String.valueOf(adat));
            }
        }
        return lista;
    }

    private static DefaultMutableTreeNode gyerekCimmel(DefaultMutableTreeNode szulo, String cim) {
        if (szulo == null || cim == null) {
            return null;
        }
        for (int i = 0; i < szulo.getChildCount(); i++) {
            DefaultMutableTreeNode gyerek = (DefaultMutableTreeNode) szulo.getChildAt(i);
            Object adat = gyerek.getUserObject();
            if (adat instanceof GipszNorma) {
                GipszNorma n = (GipszNorma) adat;
                if (cim.equalsIgnoreCase(ures(n.kod)) || cim.equalsIgnoreCase(ures(n.nev))) {
                    return gyerek;
                }
            } else if (cim.equals(String.valueOf(adat))) {
                return gyerek;
            }
        }
        return null;
    }

    private static DefaultMutableTreeNode mappa(DefaultMutableTreeNode gyoker,
            Map<String, DefaultMutableTreeNode> mappak, String utvonal) {
        String[] reszek = (utvonal == null || utvonal.isBlank() ? "Egyéb" : utvonal).split(" / ");
        StringBuilder ut = new StringBuilder();
        DefaultMutableTreeNode szulo = gyoker;
        for (String resz : reszek) {
            String cim = resz == null ? "" : resz.trim();
            if (cim.isEmpty()) {
                continue;
            }
            if (ut.length() > 0) {
                ut.append(" / ");
            }
            ut.append(cim);
            String kulcs = ut.toString();
            DefaultMutableTreeNode node = mappak.get(kulcs);
            if (node == null) {
                node = new DefaultMutableTreeNode(cim);
                szulo.add(node);
                mappak.put(kulcs, node);
            }
            szulo = node;
        }
        return szulo;
    }

    private static int szakagSorrend(String szakag) {
        return GIPSZ_SZAKAG.equalsIgnoreCase(szakag) ? 0 : 1;
    }

    private static int gipszKatSorrend(String utvonal) {
        String kulcs = GipszEszkozKapocs.sorrendKulcs(utvonal);
        for (int i = 0; i < GIPSZ_KATEGORIAK.length; i++) {
            if (GIPSZ_KATEGORIAK[i].equalsIgnoreCase(kulcs)) {
                return i;
            }
        }
        return GIPSZ_KATEGORIAK.length;
    }

    private static String anyagNev(GipszNormaAnyag a, boolean szakagi) {
        if (a.termekNev != null && !a.termekNev.isBlank()) {
            return a.termekNev.trim();
        }
        if (a.nev != null && !a.nev.isBlank()) {
            return a.nev.trim();
        }
        return szakagi ? "névtelen szakági anyag" : "nincs párosított termék";
    }

    private static String egyseg(GipszNormaAnyag a) {
        if (a.egyseg != null && !a.egyseg.isBlank()) {
            return a.egyseg.trim();
        }
        return a.megjelenitoEgyseg();
    }

    private static String ures(String szoveg) {
        return szoveg == null ? "" : szoveg.trim();
    }

    /** Egy norma anyagsora a fa jobb oldalán. */
    public static final class AnyagSzukseglet {
        public String nev = "";
        public String egyseg = "";
        public double mennyisegPerEgyseg;
        public double veszteseg;
        public boolean fuggetlen;
        public Integer szakagiAnyagId;
        public Integer termekId;
        public double egysegar;
        public boolean arHianyzik;
        public String arForras = "";
    }
}
