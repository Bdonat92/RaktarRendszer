package RajzKezeles;

import FoSzal.Funkciok;
import FoSzal.Mysql;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Áramkör-visszakeresés a kábel nyomvonal alapján. A nyomvonal {@code tipus 2} (egyenes) szakaszok
 * lánca; a szakaszok végpontjai összeérnek (törésnél több szakasz), a falnézeti függőleges
 * szakasz a fal mentén csatlakozik az alaprajzhoz. A szerelvények (tipus 4) a nyomvonal
 * csomópontjainál vagy közös {@code mappa} alatt kapcsolódnak.
 */
public final class AramkorTraceService {

    /** Vonal-végpontok összevonása logikai koordinátában (töréspontok, kerekítés). */
    private static final double PONT_EPS = 14.0;

    /** Szerelvény ↔ nyomvonal csomópont max. távolság (logikai). */
    private static final double IKON_PONT_TOL = 55.0;

    /** Alaprajzi nyomvonal-végpont ↔ fal távolság (logikai). */
    private static final double FAL_KOZEL_TOL = 18.0;

    /** Fal menti „along” összevonás (cm). */
    private static final double FAL_ALONG_EPS_CM = 12.0;

    private AramkorTraceService() {
    }

    /**
     * Áramkör lekérdezés közvetlenül elem-azonosító alapján (pl. alaprajzon megjelenő falnézeti
     * szinkron-jelölőre).
     */
    public static String resolveLeirasByElemId(Mysql mysql, int alaprajzId, int elemId, String nev) {
        if (mysql == null || elemId <= 0) {
            return "Nincs azonosítható szerelvény.";
        }
        String cimNev = nev == null || nev.isBlank() ? ("#" + elemId) : nev;
        Map<Integer, String> cimkeByElem = cimkeByElem(mysql, alaprajzId);
        if (cimkeByElem.isEmpty()) {
            return uresKorUzenet();
        }
        Map<Integer, Integer> komp = szamitKomponensek(mysql, alaprajzId, null);
        Integer k = komp.get(elemId);
        if (k != null) {
            for (Map.Entry<Integer, String> en : cimkeByElem.entrySet()) {
                if (!en.getKey().equals(elemId) && k.equals(komp.get(en.getKey()))) {
                    return buildValasz(cimNev, en.getValue(), "kábel nyomvonalon / kötődobozon keresztül");
                }
            }
        }
        if (cimkeByElem.containsKey(elemId)) {
            return buildValasz(cimNev, cimkeByElem.get(elemId), "közvetlen hozzárendelés");
        }
        return "A(z) „" + cimNev + "” (falnézeti) szerelvény nincs áramkörhöz rendelve.\n\n"
                + "Aktív „Áramkörhöz rendelés” mellett az alaprajzon rákattintva hozzárendelheted.";
    }

    public static String resolveLeiras(Mysql mysql, int alaprajzId, TervRajz rajz, RajzElem clicked) {
        if (mysql == null || clicked == null || clicked.getId() <= 0) {
            return "Nincs kijelölt szerelvény.";
        }
        Map<Integer, String> cimkeByElem = cimkeByElem(mysql, alaprajzId);
        if (cimkeByElem.isEmpty()) {
            return uresKorUzenet();
        }
        if (cimkeByElem.containsKey(clicked.getId())) {
            return buildValasz(clicked, cimkeByElem.get(clicked.getId()), "közvetlen hozzárendelés");
        }
        Map<Integer, Integer> komp = szamitKomponensek(mysql, alaprajzId, rajz);
        Integer sajatKomp = komp.get(clicked.getId());
        if (sajatKomp != null) {
            for (Map.Entry<Integer, String> en : cimkeByElem.entrySet()) {
                if (en.getKey().equals(clicked.getId())) {
                    continue;
                }
                if (sajatKomp.equals(komp.get(en.getKey()))) {
                    return buildValasz(clicked, en.getValue(), "kábel nyomvonalon / kötődobozon keresztül");
                }
            }
        }
        return "A(z) „" + nevOf(clicked) + "” szerelvény nincs áramkörhöz rendelve.\n\n"
                + "Kösd össze kábel nyomvonallal a kötődobozzal, és a kötődobozt rendeld a "
                + "megfelelő kismegszakítóhoz a szekrényben.";
    }

    private static String uresKorUzenet() {
        return "Még nincs áramkör-hozzárendelés ezen az alaprajzon.\n\n"
                + "Tipp: a szekrényben jelölj ki egy kismegszakítót, add meg a nevét, majd "
                + "az „Áramkörhöz rendelés” után kattints a rajzon a kötődobozra/szerelvényre.";
    }

    private static Map<Integer, String> cimkeByElem(Mysql mysql, int alaprajzId) {
        Map<Integer, String> cimkeByElem = new HashMap<>();
        List<Map<String, Object>> korok = mysql.aramkorokAlaprajzhoz(alaprajzId);
        for (Map<String, Object> k : korok) {
            int korId = Funkciok.SzovegSzamma(String.valueOf(k.get("id")));
            String nev = k.get("nev") == null ? "" : String.valueOf(k.get("nev"));
            int sorszam = Funkciok.SzovegSzamma(String.valueOf(k.get("sorszam")));
            String cimke = (nev.isBlank() ? "Névtelen" : nev) + " " + (sorszam > 0 ? sorszam : 1) + ". kismegszakító";
            for (int elemId : mysql.aramkorElemek(korId)) {
                cimkeByElem.put(elemId, cimke);
            }
        }
        return cimkeByElem;
    }

    private static String buildValasz(RajzElem clicked, String cimke, String mod) {
        return buildValasz(nevOf(clicked), cimke, mod);
    }

    private static String buildValasz(String nev, String cimke, String mod) {
        return "„" + nev + "” a következő áramkörön van:\n\n      "
                + cimke + "\n\n(" + mod + ")";
    }

    private static String nevOf(RajzElem e) {
        return e.nev == null || e.nev.isBlank() ? ("#" + e.getId()) : e.nev;
    }

    // ------------------------------------------------------------------ hálózat

    private static final class ElemRec {
        final int id;
        final int tipus;
        final String nev;
        final String ertek;
        final int x1;
        final int y1;
        final int x2;
        final int y2;
        final int mappa;
        final int rajzId;
        /** &gt; 0 ha falnézeti {@code rajzok} sorhoz tartozik. */
        final int falElemId;

        ElemRec(int id, int tipus, String nev, String ertek, int x1, int y1, int x2, int y2,
                int mappa, int rajzId, int falElemId) {
            this.id = id;
            this.tipus = tipus;
            this.nev = nev;
            this.ertek = ertek;
            this.x1 = x1;
            this.y1 = y1;
            this.x2 = x2;
            this.y2 = y2;
            this.mappa = mappa;
            this.rajzId = rajzId;
            this.falElemId = falElemId;
        }
    }

    private static final class FalRajzMeta {
        final int falNezetRajzId;
        final int falElemId;
        final double falHosszCm;
        final double marany;
        final double vaszonWLog;

        FalRajzMeta(int falNezetRajzId, int falElemId, double falHosszCm, double marany) {
            this.falNezetRajzId = falNezetRajzId;
            this.falElemId = falElemId;
            this.falHosszCm = falHosszCm;
            this.marany = marany;
            this.vaszonWLog = falHosszCm > 0 && marany > 0
                    ? FalNezetKoordinata.vaszonLogSzelessegPx(falHosszCm, marany) : 0;
        }
    }

    /**
     * Összefüggőségi komponens minden {@code rajzelem.id}-hez (alaprajz + falnézet), amely
     * nyomvonalon, mappán vagy fal-hídon össze van kötve.
     */
    private static Map<Integer, Integer> szamitKomponensek(Mysql mysql, int alaprajzId, TervRajz rajzHint) {
        Map<Integer, Integer> komponensByElem = new HashMap<>();
        if (mysql == null || alaprajzId <= 0) {
            return komponensByElem;
        }
        List<ElemRec> elems = betoltOsszesElem(mysql, alaprajzId);
        if (elems.isEmpty()) {
            return komponensByElem;
        }

        double marany = Funkciok.SzovegDoublera(mysql.Leker("rajzok", "marany", "WHERE id='" + alaprajzId + "'"));
        double oszto = rajzHint != null && rajzHint.Oszto > 0 ? rajzHint.Oszto : 1.0;

        Map<Integer, ElemRec> byId = new HashMap<>();
        Map<Integer, ElemRec> falok = new HashMap<>();
        Map<Integer, FalRajzMeta> falRajzMeta = betoltFalRajzMeta(mysql, alaprajzId, marany);
        for (ElemRec e : elems) {
            byId.put(e.id, e);
            if (isFalVonalRec(e)) {
                falok.put(e.id, e);
            }
        }

        List<double[]> pontok = new ArrayList<>();
        UnionFind pontUF = new UnionFind();
        Map<Long, Integer> falAnchor = new HashMap<>();

        // 1) Nyomvonal + kapcsolat-vonal végpontjai
        for (ElemRec e : elems) {
            if (e.tipus == 2 || e.tipus == RajzKapcsolatVonal.TIPUS) {
                int a = pontIndex(pontok, pontUF, e.x1, e.y1);
                int b = pontIndex(pontok, pontUF, e.x2, e.y2);
                pontUF.union(a, b);
            }
        }

        // 2) Mappa-lánc: gyerek szakasz (pl. gégecső + kábel ugyanazon a nyomvonalon) ↔ szülő szakasz
        for (ElemRec e : elems) {
            if (e.mappa <= 0 || !byId.containsKey(e.mappa)) {
                continue;
            }
            ElemRec parent = byId.get(e.mappa);
            if (e.tipus == 2 || e.tipus == RajzKapcsolatVonal.TIPUS) {
                int a1 = pontIndex(pontok, pontUF, e.x1, e.y1);
                int a2 = pontIndex(pontok, pontUF, e.x2, e.y2);
                int b1 = pontIndex(pontok, pontUF, parent.x1, parent.y1);
                int b2 = pontIndex(pontok, pontUF, parent.x2, parent.y2);
                pontUF.union(a1, b1);
                pontUF.union(a1, b2);
                pontUF.union(a2, b1);
                pontUF.union(a2, b2);
            }
        }
        // Ugyanahhoz a szülő mappához tartozó gyerek-szakaszok összekötése (több eszköz egy nyomvonalon).
        Map<Integer, List<ElemRec>> mappaGyerekek = new HashMap<>();
        for (ElemRec e : elems) {
            if (e.mappa > 0) {
                mappaGyerekek.computeIfAbsent(e.mappa, k -> new ArrayList<>()).add(e);
            }
        }
        for (List<ElemRec> csoport : mappaGyerekek.values()) {
            int elsoPont = -1;
            for (ElemRec e : csoport) {
                if (e.tipus != 2 && e.tipus != RajzKapcsolatVonal.TIPUS) {
                    continue;
                }
                int p = pontIndex(pontok, pontUF, e.x1, e.y1);
                if (elsoPont < 0) {
                    elsoPont = p;
                } else {
                    pontUF.union(elsoPont, p);
                }
                pontUF.union(p, pontIndex(pontok, pontUF, e.x2, e.y2));
            }
        }

        // 3) Fal-híd: alaprajzi nyomvonal végpont ↔ falnézeti nyomvonal (ugyanazon a falon)
        for (ElemRec e : elems) {
            if (e.tipus != 2) {
                continue;
            }
            if (e.falElemId > 0 && falRajzMeta.containsKey(e.rajzId)) {
                FalRajzMeta meta = falRajzMeta.get(e.rajzId);
                if (meta != null && meta.vaszonWLog > 0) {
                    double along1 = alongCmFalNezet(e.x1, meta);
                    double along2 = alongCmFalNezet(e.x2, meta);
                    int p1 = pontIndex(pontok, pontUF, e.x1, e.y1);
                    int p2 = pontIndex(pontok, pontUF, e.x2, e.y2);
                    kotWallAnchor(falAnchor, pontUF, meta.falElemId, along1, p1);
                    kotWallAnchor(falAnchor, pontUF, meta.falElemId, along2, p2);
                }
            } else {
                for (Map.Entry<Integer, ElemRec> falEn : falok.entrySet()) {
                    ElemRec fal = falEn.getValue();
                    double falHosszCm = falHosszCmRec(fal, marany > 0 ? marany : 1.0, oszto);
                    if (falHosszCm <= 0) {
                        continue;
                    }
                    kotresVegpontFalhoz(pontok, pontUF, falAnchor, fal, falHosszCm, marany, oszto, e.x1, e.y1);
                    kotresVegpontFalhoz(pontok, pontUF, falAnchor, fal, falHosszCm, marany, oszto, e.x2, e.y2);
                }
            }
        }

        // 4) Szerelvények (tipus 4) ↔ nyomvonal + mappa
        UnionFind ikonUF = new UnionFind();
        Map<Integer, Integer> ikonIdToUf = new HashMap<>();
        for (ElemRec e : elems) {
            if (e.tipus == 4 && e.id > 0) {
                ikonIdToUf.put(e.id, ikonUF.makeSet());
            }
        }
        Map<Integer, Integer> pontKompToIkonUf = new HashMap<>();
        for (ElemRec ik : elems) {
            if (ik.tipus != 4 || ik.id <= 0) {
                continue;
            }
            double cx = ik.x1 + ik.x2 / 2.0;
            double cy = ik.y1 + ik.y2 / 2.0;
            int kozeli = legkozelebbiPont(pontok, cx, cy, IKON_PONT_TOL);
            if (kozeli >= 0) {
                int pontKomp = pontUF.find(kozeli);
                Integer mar = pontKompToIkonUf.get(pontKomp);
                int ufId = ikonIdToUf.get(ik.id);
                if (mar != null) {
                    ikonUF.union(mar, ufId);
                } else {
                    pontKompToIkonUf.put(pontKomp, ufId);
                }
            }
        }
        Map<Integer, Integer> mappaToIkonUf = new HashMap<>();
        for (ElemRec ik : elems) {
            if (ik.tipus != 4 || ik.id <= 0) {
                continue;
            }
            int ufId = ikonIdToUf.get(ik.id);
            if (ik.mappa > 0 && byId.containsKey(ik.mappa)) {
                Integer mar = mappaToIkonUf.get(ik.mappa);
                if (mar != null) {
                    ikonUF.union(mar, ufId);
                } else {
                    mappaToIkonUf.put(ik.mappa, ufId);
                }
            }
            // Gyerek-kábel mappa alatt lévő ikon is kösse a szülő vonalhoz kötött csoportot
            if (ik.mappa > 0 && byId.containsKey(ik.mappa)) {
                ElemRec parent = byId.get(ik.mappa);
                if (parent.tipus == 2) {
                    int kozeli = legkozelebbiPont(pontok,
                            ik.x1 + ik.x2 / 2.0, ik.y1 + ik.y2 / 2.0, IKON_PONT_TOL);
                    if (kozeli >= 0) {
                        int pontKomp = pontUF.find(kozeli);
                        Integer mar = pontKompToIkonUf.get(pontKomp);
                        if (mar != null) {
                            ikonUF.union(mar, ufId);
                        } else {
                            pontKompToIkonUf.put(pontKomp, ufId);
                        }
                    }
                }
            }
        }
        for (Map.Entry<Integer, Integer> en : ikonIdToUf.entrySet()) {
            komponensByElem.put(en.getKey(), ikonUF.find(en.getValue()));
        }
        return komponensByElem;
    }

    private static List<ElemRec> betoltOsszesElem(Mysql mysql, int alaprajzId) {
        List<ElemRec> out = new ArrayList<>();
        List<String> cols = Arrays.asList("id", "tipus", "nev", "ertek", "x1", "y1", "x2", "y2", "mappa");
        for (Map<String, Object> r : mysql.lekerAdatok("rajzelem", cols,
                "WHERE rajzid='" + alaprajzId + "' AND megjelenit=1")) {
            out.add(sorToElem(r, alaprajzId, 0));
        }
        List<Map<String, Object>> falRajzok = mysql.lekerAdatok("rajzok",
                Arrays.asList("id", "fal_elem_id", "fal_hossz_cm", "marany"),
                "WHERE alaprajz_id='" + alaprajzId + "' AND szemlelet_tipus='" + RajzSzemleletTipus.FALNEZET + "'");
        for (Map<String, Object> fr : falRajzok) {
            int fnRajzId = Funkciok.SzovegSzamma(String.valueOf(fr.get("id")));
            int falElemId = Funkciok.SzovegSzamma(String.valueOf(fr.get("fal_elem_id")));
            if (fnRajzId <= 0) {
                continue;
            }
            for (Map<String, Object> r : mysql.lekerAdatok("rajzelem", cols,
                    "WHERE rajzid='" + fnRajzId + "' AND megjelenit=1")) {
                out.add(sorToElem(r, fnRajzId, falElemId));
            }
        }
        return out;
    }

    private static Map<Integer, FalRajzMeta> betoltFalRajzMeta(Mysql mysql, int alaprajzId, double maranyHint) {
        Map<Integer, FalRajzMeta> map = new HashMap<>();
        List<Map<String, Object>> falRajzok = mysql.lekerAdatok("rajzok",
                Arrays.asList("id", "fal_elem_id", "fal_hossz_cm", "marany"),
                "WHERE alaprajz_id='" + alaprajzId + "' AND szemlelet_tipus='" + RajzSzemleletTipus.FALNEZET + "'");
        for (Map<String, Object> fr : falRajzok) {
            int fnRajzId = Funkciok.SzovegSzamma(String.valueOf(fr.get("id")));
            int falElemId = Funkciok.SzovegSzamma(String.valueOf(fr.get("fal_elem_id")));
            double fh = Funkciok.SzovegDoublera(String.valueOf(fr.get("fal_hossz_cm")));
            double ma = Funkciok.SzovegDoublera(String.valueOf(fr.get("marany")));
            if (ma <= 0) {
                ma = maranyHint;
            }
            if (fnRajzId > 0 && falElemId > 0) {
                map.put(fnRajzId, new FalRajzMeta(fnRajzId, falElemId, fh, ma));
            }
        }
        return map;
    }

    private static ElemRec sorToElem(Map<String, Object> r, int rajzId, int falElemId) {
        return new ElemRec(
                Funkciok.SzovegSzamma(String.valueOf(r.get("id"))),
                Funkciok.SzovegSzamma(String.valueOf(r.get("tipus"))),
                r.get("nev") == null ? "" : String.valueOf(r.get("nev")),
                r.get("ertek") == null ? "" : String.valueOf(r.get("ertek")),
                Funkciok.SzovegSzamma(String.valueOf(r.get("x1"))),
                Funkciok.SzovegSzamma(String.valueOf(r.get("y1"))),
                Funkciok.SzovegSzamma(String.valueOf(r.get("x2"))),
                Funkciok.SzovegSzamma(String.valueOf(r.get("y2"))),
                Funkciok.SzovegSzamma(String.valueOf(r.get("mappa"))),
                rajzId,
                falElemId);
    }

    private static boolean isFalVonalRec(ElemRec e) {
        if (e == null || (e.tipus != 1 && e.tipus != 2)) {
            return false;
        }
        return PlanWallRules.isFaliSzerelésNev(e.nev) || PlanWallRules.isFaliSzerelésNev(e.ertek);
    }

    private static double falHosszCmRec(ElemRec fal, double marany, double oszto) {
        if (fal == null || marany <= 0.0) {
            return 0.0;
        }
        return RajzCmSzamitas.logicalHosszCm(
                fal.x1, fal.y1, fal.x2, fal.y2, oszto > 0 ? oszto : 1.0, marany);
    }

    private static double alongCmFalNezet(int xLog, FalRajzMeta meta) {
        if (meta.vaszonWLog <= 0 || meta.falHosszCm <= 0) {
            return 0.0;
        }
        return Math.max(0, Math.min(meta.falHosszCm, xLog / meta.vaszonWLog * meta.falHosszCm));
    }

    private static void kotWallAnchor(Map<Long, Integer> falAnchor, UnionFind pontUF,
            int falElemId, double alongCm, int pontIdx) {
        long key = falAnchorKey(falElemId, alongCm);
        Integer regi = falAnchor.get(key);
        if (regi != null) {
            pontUF.union(regi, pontIdx);
        } else {
            falAnchor.put(key, pontIdx);
        }
    }

    private static long falAnchorKey(int falElemId, double alongCm) {
        int bucket = (int) Math.round(alongCm / FAL_ALONG_EPS_CM);
        return ((long) falElemId << 32) ^ (bucket & 0xffffffffL);
    }

    private static void kotresVegpontFalhoz(List<double[]> pontok, UnionFind pontUF,
            Map<Long, Integer> falAnchor, ElemRec fal, double falHosszCm, double marany, double oszto,
            int px, int py) {
        double dist = tavolsagPonttolSzakaszig(px, py,
                fal.x1, fal.y1, fal.x2, fal.y2);
        if (dist > FAL_KOZEL_TOL) {
            return;
        }
        double alongCm = projectAlongCm(fal, px, py, falHosszCm, marany, oszto);
        int pi = pontIndex(pontok, pontUF, px, py);
        kotWallAnchor(falAnchor, pontUF, fal.id, alongCm, pi);
    }

    private static double projectAlongCm(ElemRec fal, int px, int py, double falHosszCm,
            double marany, double oszto) {
        double sx1 = fal.x1 * oszto;
        double sy1 = fal.y1 * oszto;
        double sx2 = fal.x2 * oszto;
        double sy2 = fal.y2 * oszto;
        double dx = sx2 - sx1;
        double dy = sy2 - sy1;
        double len2 = dx * dx + dy * dy;
        if (len2 < 1e-6 || falHosszCm <= 0) {
            return 0.0;
        }
        double t = ((px * oszto - sx1) * dx + (py * oszto - sy1) * dy) / len2;
        t = Math.max(0.0, Math.min(1.0, t));
        return t * falHosszCm;
    }

    private static double tavolsagPonttolSzakaszig(double px, double py, double x1, double y1, double x2, double y2) {
        double dx = x2 - x1;
        double dy = y2 - y1;
        double len2 = dx * dx + dy * dy;
        if (len2 < 1e-6) {
            return Math.hypot(px - x1, py - y1);
        }
        double t = ((px - x1) * dx + (py - y1) * dy) / len2;
        t = Math.max(0.0, Math.min(1.0, t));
        double qx = x1 + t * dx;
        double qy = y1 + t * dy;
        return Math.hypot(px - qx, py - qy);
    }

    private static int pontIndex(List<double[]> pontok, UnionFind uf, double x, double y) {
        for (int i = 0; i < pontok.size(); i++) {
            double[] p = pontok.get(i);
            if (Math.hypot(p[0] - x, p[1] - y) <= PONT_EPS) {
                return i;
            }
        }
        pontok.add(new double[]{x, y});
        return uf.makeSet();
    }

    private static int legkozelebbiPont(List<double[]> pontok, double x, double y, double tol) {
        int best = -1;
        double bestD = Double.MAX_VALUE;
        for (int i = 0; i < pontok.size(); i++) {
            double[] p = pontok.get(i);
            double d = Math.hypot(p[0] - x, p[1] - y);
            if (d < bestD && d <= tol) {
                bestD = d;
                best = i;
            }
        }
        return best;
    }

    private static final class UnionFind {
        private final List<Integer> parent = new ArrayList<>();

        int makeSet() {
            int id = parent.size();
            parent.add(id);
            return id;
        }

        int find(int x) {
            int root = x;
            while (parent.get(root) != root) {
                root = parent.get(root);
            }
            while (parent.get(x) != root) {
                int next = parent.get(x);
                parent.set(x, root);
                x = next;
            }
            return root;
        }

        void union(int a, int b) {
            int ra = find(a);
            int rb = find(b);
            if (ra != rb) {
                parent.set(ra, rb);
            }
        }
    }
}
