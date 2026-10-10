package RajzKezeles;

import java.awt.Color;
import java.util.ArrayList;
import java.util.List;
import javax.swing.JOptionPane;

/**
 * Helyiség téglalap → mappa + saját fali-szerelés falak; plusz terület uniója külső élekkel.
 */
public final class HelyisegRajzService {

    public static final int ALLAPOT_SAROK1 = 93;
    public static final int ALLAPOT_SAROK2 = 94;

    private HelyisegRajzService() {
    }

    public static void inditTeglalapot(Tervezo alap) {
        if (alap == null || !alap.isAlaprajzMod()) {
            return;
        }
        if (!alap.vanBeallitottMeretarany()) {
            alap.jelezMeretaranyKell();
            return;
        }
        boolean elso = HelyisegMappa.elsoHelyisegLesz(
                alap.TervRajzLabel instanceof TervRajz t ? t : null);
        String javasolt = elso ? HelyisegMappa.HAZTARTASI_NEV : "";
        String uzenet = elso
                ? "Elsőnek a háztartási helyiséget rajzold, ide kerül a lakáselosztó.\nHelyiség neve:"
                : "Helyiség neve (a mappa és a kismegszakító is ezt kapja):";
        String nev = (String) JOptionPane.showInputDialog(alap, uzenet,
                elso ? "Háztartási helyiség" : "Új helyiség",
                JOptionPane.PLAIN_MESSAGE, null, null, javasolt);
        if (nev == null) {
            return;
        }
        nev = nev.trim();
        if (nev.isEmpty()) {
            nev = elso ? HelyisegMappa.HAZTARTASI_NEV : "Helyiség";
        }
        // Első (háztartási) helyiségnél kérjük a falmagasságot; későbbi szobáknál ez az alapértelmezés.
        if (elso || alap.Belmagassag <= 0.0) {
            if (!kerdezEsBeallitFalMagassagot(alap)) {
                return;
            }
        } else {
            szinkronBelmagassagBmbol(alap);
        }
        alap.helyisegRajzNev = nev;
        alap.helyisegElsoSzoba = elso;
        alap.helyisegKiegeszites = false;
        alap.allapot = ALLAPOT_SAROK1;
        alap.frissitAllapotUzenet((elso ? "Háztartási helyiség" : "Helyiség")
                + " „" + nev + "” (" + Math.round(alap.Belmagassag) + " cm): jelöld ki a téglalap első sarkát. "
                + "A falak a belső oldalról nézve állnak (B/J).");
    }

    /** Eszköztár Bm + projekt falmagasság szinkron; háztartási / első helyiségnél bekérő. */
    static boolean kerdezEsBeallitFalMagassagot(Tervezo alap) {
        if (alap == null) {
            return false;
        }
        double javasolt = alap.Belmagassag;
        if (javasolt <= 0.0 && alap.EszkozTarAblak != null && alap.EszkozTarAblak.Bm != null) {
            javasolt = FoSzal.Funkciok.SzovegDoublera(alap.EszkozTarAblak.Bm.getText());
        }
        if (javasolt <= 0.0) {
            javasolt = 300.0;
        }
        String input = (String) JOptionPane.showInputDialog(alap,
                "Fal magassága / belmagasság (cm):\n"
                        + "Ez lesz a háztartási helyiség falainak és a falnézetek alapértelmezése.",
                "Fal magasság", JOptionPane.PLAIN_MESSAGE, null, null,
                String.valueOf((int) Math.round(javasolt)));
        if (input == null) {
            return false;
        }
        double cm = FoSzal.Funkciok.SzovegDoublera(input.trim());
        if (cm <= 0.0) {
            JOptionPane.showMessageDialog(alap, "Érvényes magasságot adj meg (cm).",
                    "Fal magasság", JOptionPane.WARNING_MESSAGE);
            return false;
        }
        alap.Belmagassag = cm;
        alap.mentProjektAlapMagassagCm(cm);
        if (alap.EszkozTarAblak != null && alap.EszkozTarAblak.Bm != null) {
            alap.EszkozTarAblak.Bm.setText(String.valueOf((int) Math.round(cm)));
        }
        return true;
    }

    static void szinkronBelmagassagBmbol(Tervezo alap) {
        if (alap == null) {
            return;
        }
        if (alap.EszkozTarAblak != null && alap.EszkozTarAblak.Bm != null
                && !alap.EszkozTarAblak.Bm.getText().isBlank()) {
            double cm = FoSzal.Funkciok.SzovegDoublera(alap.EszkozTarAblak.Bm.getText());
            if (cm > 0.0) {
                alap.Belmagassag = cm;
            }
        }
        if (alap.Belmagassag <= 0.0) {
            alap.Belmagassag = 300.0;
        }
    }

    public static void inditKiegeszitest(Tervezo alap) {
        if (alap == null || !alap.isAlaprajzMod()) {
            return;
        }
        int mappa = HelyisegMappa.celMappaId(alap);
        if (mappa <= 0) {
            JOptionPane.showMessageDialog(alap,
                    "Előbb rajzolj vagy jelölj ki egy helyiség-mappát.",
                    "Plusz terület", JOptionPane.INFORMATION_MESSAGE);
            return;
        }
        alap.aktivHelyisegMappaId = mappa;
        alap.helyisegKiegeszites = true;
        alap.allapot = ALLAPOT_SAROK1;
        alap.frissitAllapotUzenet("Plusz terület: jelöld ki a kiegészítő téglalap két sarkát. A belső élek kiesnek.");
    }

    public static void lezarTeglalapot(Tervezo alap, int sx1, int sy1, int sx2, int sy2) {
        TervRajz rajz = (TervRajz) alap.TervRajzLabel;
        int xMin = Math.min(sx1, sx2);
        int xMax = Math.max(sx1, sx2);
        int yMin = Math.min(sy1, sy2);
        int yMax = Math.max(sy1, sy2);
        if (xMax - xMin < 8 || yMax - yMin < 8) {
            alap.frissitAllapotUzenet("A kijelölt terület túl kicsi.");
            rajz.folyamatos = 0;
            alap.allapot = -1;
            return;
        }
        double os = rajz.Oszto > 0 ? rajz.Oszto : 1.0;
        int lx1 = (int) Math.round(xMin / os);
        int ly1 = (int) Math.round(yMin / os);
        int lx2 = (int) Math.round(xMax / os);
        int ly2 = (int) Math.round(yMax / os);
        rajz.folyamatos = 0;
        if (alap.helyisegKiegeszites && alap.aktivHelyisegMappaId > 0) {
            hozzaadTeglalapot(alap, alap.aktivHelyisegMappaId, lx1, ly1, lx2, ly2);
            alap.allapot = -1;
            HelyisegVarazslo.kerdezTovabb(alap, alap.aktivHelyisegMappaId);
            return;
        }
        int mappa = letrehozHelyiseget(alap, alap.helyisegRajzNev, lx1, ly1, lx2, ly2);
        alap.allapot = -1;
        if (mappa > 0) {
            HelyisegVarazslo.kerdezTovabb(alap, mappa);
        }
    }

    public static int letrehozHelyiseget(Tervezo alap, String nev, int x1, int y1, int x2, int y2) {
        TervRajz rajz = (TervRajz) alap.TervRajzLabel;
        szinkronBelmagassagBmbol(alap);
        String[] cel = alap.helyisegSzinKod();
        String szin = cel[1];
        Color szinObj = alap.DolgozoSzin != null ? alap.DolgozoSzin : Color.DARK_GRAY;
        int mappaId = alap.FoAblak.mysql.UjAlaprajzElem(alap.RajzId, "0", nev, HelyisegMappa.ERTEK,
                "0", "0", "0", "0", "0", alap.Belmagassag, szin);
        if (mappaId <= 0) {
            alap.frissitAllapotUzenet("A helyiség-mappa mentése sikertelen.");
            return 0;
        }
        RajzElem mappa = new RajzElem(mappaId, nev, rajz, 0);
        mappa.Tipus = 0;
        mappa.Tipus_nev = HelyisegMappa.ERTEK;
        mappa.Szin = szinObj;
        mappa.SzinN = szin;
        alap.aktivHelyisegMappaId = mappaId;
        List<int[]> rects = new ArrayList<>();
        rects.add(new int[] {x1, y1, x2, y2});
        alap.helyisegTeglalapok.put(mappaId, rects);
        epitFalakat(alap, mappaId, rects, szin, szinObj);
        if (alap.Tabla != null && alap.Tabla.fa != null) {
            alap.Tabla.fa.ListaFrissit();
            alap.Tabla.fa.selectNodeById(String.valueOf(mappaId));
        }
        alap.frissitAllapotUzenet("Helyiség „" + nev + "” létrehozva, saját falakkal.");
        return mappaId;
    }

    public static void hozzaadTeglalapot(Tervezo alap, int mappaId, int x1, int y1, int x2, int y2) {
        List<int[]> rects = alap.helyisegTeglalapok.computeIfAbsent(mappaId, k -> new ArrayList<>());
        if (rects.isEmpty()) {
            for (RajzElem f : HelyisegMappa.falak((TervRajz) alap.TervRajzLabel, mappaId)) {
                int minX = Math.min(f.EgyenesX1, f.EgyenesX2);
                int maxX = Math.max(f.EgyenesX1, f.EgyenesX2);
                int minY = Math.min(f.EgyenesY1, f.EgyenesY2);
                int maxY = Math.max(f.EgyenesY1, f.EgyenesY2);
                if (maxX > minX && maxY > minY) {
                    rects.add(new int[] {minX, minY, maxX, maxY});
                }
            }
            if (rects.isEmpty()) {
                rects.add(bboxFalak(alap, mappaId));
            }
        }
        rects.add(new int[] {x1, y1, x2, y2});
        String[] cel = alap.helyisegSzinKod();
        Color szinObj = alap.DolgozoSzin != null ? alap.DolgozoSzin : Color.DARK_GRAY;
        epitFalakat(alap, mappaId, rects, cel[1], szinObj);
        alap.frissitHelyiFaKonnyitve();
        alap.TervRajzLabel.repaint();
        alap.frissitAllapotUzenet("Plusz terület hozzáadva; a belső élek törölve.");
    }

    private static int[] bboxFalak(Tervezo alap, int mappaId) {
        int minX = Integer.MAX_VALUE;
        int minY = Integer.MAX_VALUE;
        int maxX = Integer.MIN_VALUE;
        int maxY = Integer.MIN_VALUE;
        for (RajzElem f : HelyisegMappa.falak((TervRajz) alap.TervRajzLabel, mappaId)) {
            minX = Math.min(minX, Math.min(f.EgyenesX1, f.EgyenesX2));
            maxX = Math.max(maxX, Math.max(f.EgyenesX1, f.EgyenesX2));
            minY = Math.min(minY, Math.min(f.EgyenesY1, f.EgyenesY2));
            maxY = Math.max(maxY, Math.max(f.EgyenesY1, f.EgyenesY2));
        }
        if (minX == Integer.MAX_VALUE) {
            return new int[] {0, 0, 10, 10};
        }
        return new int[] {minX, minY, maxX, maxY};
    }

    static void epitFalakat(Tervezo alap, int mappaId, List<int[]> rects, String szin, Color szinObj) {
        TervRajz rajz = (TervRajz) alap.TervRajzLabel;
        List<RajzElem> regi = new ArrayList<>(HelyisegMappa.falak(rajz, mappaId));
        for (RajzElem f : regi) {
            rajz.Elemek.remove(f);
            if (f.getId() > 0) {
                alap.FoAblak.mysql.AdatTorol("rajzelem", "WHERE id='" + f.getId() + "'");
            }
        }
        String falNev = falEszkozNev(alap);
        String ertek = PlanWallRules.formatFalMeta(new PlanWallRules.FalOldalMeta());
        for (int[] nyers : kulsoElek(rects)) {
            int[] el = iranyBelsoJobb(nyers, rects);
            int id = alap.FoAblak.mysql.UjAlaprajzElem(alap.RajzId, "2", falNev, ertek,
                    el[0] + "", el[1] + "", el[2] + "", el[3] + "",
                    String.valueOf(mappaId), alap.Belmagassag, szin);
            if (id <= 0) {
                continue;
            }
            new RajzElem(id, falNev, 2, el[0], el[2], el[1], el[3],
                    szinObj, szin, alap.Belmagassag, rajz, mappaId, ertek, true);
        }
        rajz.repaint();
    }

    public static String falEszkozNev(Tervezo alap) {
        String n = alap.FoAblak.mysql.Leker("eszkozok", "nev",
                "WHERE LOWER(nev) LIKE '%fali%szerel%' LIMIT 1");
        if (n != null && !n.isBlank() && !"null".equalsIgnoreCase(n)) {
            return n.trim();
        }
        return "Fali szerelés";
    }

    /**
     * Tengelymenti téglalapok uniójának külső élei (belső, közös élek nélkül).
     */
    static List<int[]> kulsoElek(List<int[]> rects) {
        List<int[]> elek = new ArrayList<>();
        if (rects == null || rects.isEmpty()) {
            return elek;
        }
        int[] xs = egyediKoord(rects, true);
        int[] ys = egyediKoord(rects, false);
        int nx = xs.length - 1;
        int ny = ys.length - 1;
        if (nx < 1 || ny < 1) {
            return elek;
        }
        boolean[][] foglalt = new boolean[nx][ny];
        for (int i = 0; i < nx; i++) {
            int cx = (xs[i] + xs[i + 1]) / 2;
            for (int j = 0; j < ny; j++) {
                int cy = (ys[j] + ys[j + 1]) / 2;
                foglalt[i][j] = belul(rects, cx, cy);
            }
        }
        for (int j = 0; j <= ny; j++) {
            int i = 0;
            while (i < nx) {
                boolean alatt = j > 0 && foglalt[i][j - 1];
                boolean felett = j < ny && foglalt[i][j];
                if (alatt ^ felett) {
                    int kezdo = i;
                    i++;
                    while (i < nx) {
                        alatt = j > 0 && foglalt[i][j - 1];
                        felett = j < ny && foglalt[i][j];
                        if (!(alatt ^ felett)) {
                            break;
                        }
                        i++;
                    }
                    // Belső oldalról nézve: a fal bal→jobb (óra járása), JOBB = belső.
                    if (alatt) {
                        elek.add(new int[] {xs[kezdo], ys[j], xs[i], ys[j]});
                    } else {
                        elek.add(new int[] {xs[i], ys[j], xs[kezdo], ys[j]});
                    }
                } else {
                    i++;
                }
            }
        }
        for (int i = 0; i <= nx; i++) {
            int j = 0;
            while (j < ny) {
                boolean bal = i > 0 && foglalt[i - 1][j];
                boolean jobb = i < nx && foglalt[i][j];
                if (bal ^ jobb) {
                    int kezdo = j;
                    j++;
                    while (j < ny) {
                        bal = i > 0 && foglalt[i - 1][j];
                        jobb = i < nx && foglalt[i][j];
                        if (!(bal ^ jobb)) {
                            break;
                        }
                        j++;
                    }
                    if (bal) {
                        elek.add(new int[] {xs[i], ys[kezdo], xs[i], ys[j]});
                    } else {
                        elek.add(new int[] {xs[i], ys[j], xs[i], ys[kezdo]});
                    }
                } else {
                    j++;
                }
            }
        }
        return elek;
    }

    /**
     * (x1,y1)→(x2,y2): a vándor jobbja a szoba belseje (falnézet a belső oldalról, B bal / J jobb).
     */
    static int[] iranyBelsoJobb(int[] el, List<int[]> rects) {
        double dx = el[2] - el[0];
        double dy = el[3] - el[1];
        double len = Math.hypot(dx, dy);
        if (len < 1e-6) {
            return el;
        }
        double mx = (el[0] + el[2]) / 2.0;
        double my = (el[1] + el[3]) / 2.0;
        int px = (int) Math.round(mx + (-dy / len) * 8);
        int py = (int) Math.round(my + (dx / len) * 8);
        if (belul(rects, px, py)) {
            return el;
        }
        return new int[] {el[2], el[3], el[0], el[1]};
    }

    private static boolean belul(List<int[]> rects, int x, int y) {
        for (int[] r : rects) {
            int x1 = Math.min(r[0], r[2]);
            int x2 = Math.max(r[0], r[2]);
            int y1 = Math.min(r[1], r[3]);
            int y2 = Math.max(r[1], r[3]);
            if (x >= x1 && x <= x2 && y >= y1 && y <= y2) {
                return true;
            }
        }
        return false;
    }

    private static int[] egyediKoord(List<int[]> rects, boolean x) {
        java.util.TreeSet<Integer> s = new java.util.TreeSet<>();
        for (int[] r : rects) {
            s.add(x ? Math.min(r[0], r[2]) : Math.min(r[1], r[3]));
            s.add(x ? Math.max(r[0], r[2]) : Math.max(r[1], r[3]));
        }
        int[] a = new int[s.size()];
        int i = 0;
        for (int v : s) {
            a[i++] = v;
        }
        return a;
    }
}
