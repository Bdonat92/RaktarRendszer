package RajzKezeles;

import java.awt.Polygon;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.PriorityQueue;

/**
 * Háromszintű, súlyozott routing: helyiséggráf → átjáró → derékszögű geometria.
 * A GUI csak {@link #tervez}-t hív; a szabályok a {@link NyomvonalRoutingProfil}-ban vannak.
 */
public final class NyomvonalRoutingEngine {

    /** Preferált távolság a faltól (cm) — szabadabb útvonal, nem falvonalon. */
    public static final double FAL_MELLETT_CM = 40.0;

    private NyomvonalRoutingEngine() {
    }

    public static NyomvonalUtEredmeny tervez(NyomvonalCsomopont a, NyomvonalCsomopont b, NyomvonalTerv terv) {
        return tervez(a, b, terv, null, null);
    }

    public static NyomvonalUtEredmeny tervez(NyomvonalCsomopont a, NyomvonalCsomopont b, NyomvonalTerv terv,
            NyomvonalCsoport csoport, NyomvonalEl el) {
        NyomvonalRoutingVilag v = terv.routingVilag != null
                ? terv.routingVilag
                : NyomvonalRoutingVilag.bolTerv(terv);
        NyomvonalSzabalyCsoport sc = terv.szabalyRendszer != null
                ? terv.szabalyRendszer.valassz(csoport, el)
                : null;
        NyomvonalRoutingProfil p = sc != null ? sc.profil() : (v.profil != null ? v.profil
                : NyomvonalRoutingProfil.csaladiHaz());
        v.profil = p;
        int ha = a.helyisegId;
        int hb = b.helyisegId;
        if (ha <= 0) {
            Helyiseg h = HelyisegFelismero.helyisegPontnal(v.helyisegek, a.logX, a.logY);
            ha = h != null ? h.id : 0;
        }
        if (hb <= 0) {
            Helyiseg h = HelyisegFelismero.helyisegPontnal(v.helyisegek, b.logX, b.logY);
            hb = h != null ? h.id : 0;
        }
        NyomvonalUtEredmeny fo = tervezFalrol(v, a, b, ha, hb, p);
        NyomvonalUtEredmeny r2 = tervezEgy(v, a.logX, a.logY, ha, b.logX, b.logY, hb,
                NyomvonalRoutingProfil.legrövidebb());
        r2.indoklas = "Legrövidebb: " + r2.rovidIndok();
        NyomvonalUtEredmeny r3 = tervezEgy(v, a.logX, a.logY, ha, b.logX, b.logY, hb,
                NyomvonalRoutingProfil.minAttores());
        r3.indoklas = "Legkevesebb áttörés: " + r3.rovidIndok();
        fo.alternativak.add(r2);
        fo.alternativak.add(r3);
        return fo;
    }

    /**
     * Egyszerű derékszögű útvonal: fal mellett ~40 cm, max 1–2 törés szobánként,
     * ajtónál egy pont (nincs falra tapadó zig-zag).
     */
    static NyomvonalUtEredmeny tervezFalrol(NyomvonalRoutingVilag v, NyomvonalCsomopont a, NyomvonalCsomopont b,
            int hid1, int hid2, NyomvonalRoutingProfil p) {
        if (p == null) {
            p = NyomvonalRoutingProfil.csaladiHaz();
        }
        int[] pa = falPont(v, a);
        int[] pb = falPont(v, b);
        List<Hop> hops = hid1 > 0 && hid2 > 0 && hid1 != hid2
                ? dijkstraHelyiseg(v, hid1, hid2, p) : List.of();
        List<int[]> geom = egyszeruOrthoUt(v, pa[0], pa[1], hid1 > 0 ? hid1 : a.helyisegId,
                pb[0], pb[1], hid2 > 0 ? hid2 : b.helyisegId, hops);
        NyomvonalUtEredmeny r = new NyomvonalUtEredmeny();
        r.falMenti = false;
        r.pontok.addAll(geom);
        kitoltMetrika(r, hops, geom, v, p);
        return r;
    }

    /**
     * Waypointok: beljebb húzott végpontok + ajtóközepek; közöttük egy-egy L;
     * utána a kis lépcsőzetes törések összevonása.
     */
    static List<int[]> egyszeruOrthoUt(NyomvonalRoutingVilag v,
            int x1, int y1, int hid1, int x2, int y2, int hid2, List<Hop> hops) {
        double oszto = v.graf != null ? v.graf.oszto : 1.0;
        double marany = v.graf != null ? v.graf.marany : 1.0;
        double off = falMellettLog(oszto, marany);
        double minJog = Math.max(off * 0.7, RajzCmSzamitas.cmToLogical(25, oszto, marany));
        if (minJog < 10) {
            minJog = 12;
        }

        Helyiseg h1 = HelyisegFelismero.byId(v.helyisegek, hid1);
        if (h1 == null) {
            h1 = HelyisegFelismero.helyisegPontnal(v.helyisegek, x1, y1);
        }
        Helyiseg h2 = HelyisegFelismero.byId(v.helyisegek, hid2);
        if (h2 == null) {
            h2 = HelyisegFelismero.helyisegPontnal(v.helyisegek, x2, y2);
        }

        List<int[]> wp = new ArrayList<>();
        int[] start = belsoPontOffset(h1, v.graf, x1, y1, off);
        int[] end = belsoPontOffset(h2, v.graf, x2, y2, off);
        wp.add(start);
        if (hops != null) {
            for (Hop hop : hops) {
                if (hop.ajto != null) {
                    int[] k = hop.ajto.kozep();
                    // Egyetlen ajtópont — nem két oldal a falra tapadva.
                    wp.add(new int[] {k[0], k[1]});
                } else if (hop.falId > 0) {
                    NyomvonalRoutingVilag.Fal fal = v.falById(hop.falId);
                    if (fal != null) {
                        wp.add(new int[] {(fal.x1 + fal.x2) / 2, (fal.y1 + fal.y2) / 2});
                    }
                }
            }
        }
        wp.add(end);

        List<int[]> geom = new ArrayList<>();
        for (int i = 1; i < wp.size(); i++) {
            int[] a = wp.get(i - 1);
            int[] b = wp.get(i);
            Helyiseg sz = (i == 1) ? h1 : (i == wp.size() - 1 ? h2 : null);
            List<int[]> darab = legjobbL(a[0], a[1], b[0], b[1], sz, v.graf);
            if (geom.isEmpty()) {
                geom.addAll(darab);
            } else {
                for (int k = 1; k < darab.size(); k++) {
                    geom.add(darab.get(k));
                }
            }
        }
        return osszevonKisToréseket(egyszerusit(geom), minJog);
    }

    static double falMellettLog(double oszto, double marany) {
        double off = RajzCmSzamitas.cmToLogical(FAL_MELLETT_CM, oszto, marany);
        return off < 8 ? 14 : off;
    }

    /**
     * Szobán belüli szabadabb, derékszögű út: végpontok beljebb (~40 cm a faltól),
     * L / U törés, a poligonon belül maradva.
     */
    static List<int[]> szobaBeliOrthoUt(Helyiseg sz, FalMentiGraf graf, int x1, int y1, int x2, int y2) {
        double oszto = graf != null ? graf.oszto : 1.0;
        double marany = graf != null ? graf.marany : 1.0;
        double off = falMellettLog(oszto, marany);
        int[] a = belsoPontOffset(sz, graf, x1, y1, off);
        int[] b = belsoPontOffset(sz, graf, x2, y2, off);
        List<int[]> best = legjobbL(a[0], a[1], b[0], b[1], sz, graf);
        if (kimegyPoligonbol(best, sz)) {
            List<int[]> u = orthoUViaKozep(a, b, sz, off);
            if (!kimegyPoligonbol(u, sz) && u.size() >= 2) {
                best = u;
            }
        }
        double minJog = Math.max(off * 0.7, RajzCmSzamitas.cmToLogical(25, oszto, marany));
        return osszevonKisToréseket(egyszerusit(best), minJog < 10 ? 12 : minJog);
    }

    private static List<int[]> legjobbL(int x1, int y1, int x2, int y2, Helyiseg sz, FalMentiGraf graf) {
        List<int[]> hv = orthoL(x1, y1, x2, y2, true);
        List<int[]> vh = orthoL(x1, y1, x2, y2, false);
        return jobbOrtho(hv, vh, sz, graf);
    }

    /**
     * Lépcsőzetes apró zig-zag (H–V–H / V–H–V rövid középső) összevonása derékszög megtartásával.
     */
    static List<int[]> osszevonKisToréseket(List<int[]> p, double minJog) {
        if (p == null || p.size() < 3) {
            return p == null ? List.of() : new ArrayList<>(p);
        }
        List<int[]> ki = egyszerusit(p);
        boolean valtozott = true;
        int ved = 0;
        while (valtozott && ++ved < 40 && ki.size() >= 4) {
            valtozott = false;
            for (int i = 0; i + 3 < ki.size(); i++) {
                int[] a = ki.get(i);
                int[] b = ki.get(i + 1);
                int[] c = ki.get(i + 2);
                int[] d = ki.get(i + 3);
                // H–V–H lépcső, rövid V
                if (a[1] == b[1] && b[0] == c[0] && c[1] == d[1]
                        && Math.abs(c[1] - b[1]) < minJog) {
                    // Maradjon az a.y szint: a → (d.x, a.y) → d
                    ki.set(i + 1, new int[] {d[0], a[1]});
                    ki.remove(i + 2);
                    valtozott = true;
                    break;
                }
                // V–H–V lépcső, rövid H
                if (a[0] == b[0] && b[1] == c[1] && c[0] == d[0]
                        && Math.abs(c[0] - b[0]) < minJog) {
                    ki.set(i + 1, new int[] {a[0], d[1]});
                    ki.remove(i + 2);
                    valtozott = true;
                    break;
                }
            }
            if (valtozott) {
                ki = egyszerusit(ki);
            }
        }
        // 3 pontos rövid szár: ha a sarok egyik szára nagyon rövid, told össze.
        valtozott = true;
        ved = 0;
        while (valtozott && ++ved < 20 && ki.size() >= 3) {
            valtozott = false;
            for (int i = 1; i < ki.size() - 1; i++) {
                int[] a = ki.get(i - 1);
                int[] b = ki.get(i);
                int[] c = ki.get(i + 1);
                boolean sarok = (a[0] == b[0] && b[1] == c[1]) || (a[1] == b[1] && b[0] == c[0]);
                if (!sarok) {
                    continue;
                }
                double d1 = Math.hypot(b[0] - a[0], b[1] - a[1]);
                double d2 = Math.hypot(c[0] - b[0], c[1] - b[1]);
                if (d1 < minJog && d2 >= minJog) {
                    // Rövid A–B: sarok legyen C magasságán/szélességén A vonalából.
                    if (a[1] == b[1]) {
                        ki.set(i - 1, new int[] {a[0], c[1]});
                    } else {
                        ki.set(i - 1, new int[] {c[0], a[1]});
                    }
                    ki.remove(i);
                    valtozott = true;
                    break;
                }
                if (d2 < minJog && d1 >= minJog) {
                    if (b[1] == c[1]) {
                        ki.set(i + 1, new int[] {c[0], a[1]});
                    } else {
                        ki.set(i + 1, new int[] {a[0], c[1]});
                    }
                    ki.remove(i);
                    valtozott = true;
                    break;
                }
            }
            if (valtozott) {
                ki = egyszerusit(ki);
            }
        }
        return egyszerusit(ki);
    }

    private static List<int[]> orthoL(int x1, int y1, int x2, int y2, boolean eloszorVizszintes) {
        List<int[]> ki = new ArrayList<>();
        ki.add(new int[] {x1, y1});
        if (eloszorVizszintes) {
            if (x1 != x2) {
                ki.add(new int[] {x2, y1});
            }
            if (y1 != y2) {
                ki.add(new int[] {x2, y2});
            }
        } else {
            if (y1 != y2) {
                ki.add(new int[] {x1, y2});
            }
            if (x1 != x2) {
                ki.add(new int[] {x2, y2});
            }
        }
        if (ki.size() < 2) {
            ki.add(new int[] {x2, y2});
        }
        return ki;
    }

    private static List<int[]> orthoUViaKozep(int[] a, int[] b, Helyiseg sz, double off) {
        int[] k = sz.kozepLog();
        if (k == null) {
            return orthoL(a[0], a[1], b[0], b[1], true);
        }
        // Középen áthaladó derékszögű útvonal (2 L összekötve).
        List<int[]> p1 = orthoL(a[0], a[1], k[0], k[1], Math.abs(a[0] - k[0]) >= Math.abs(a[1] - k[1]));
        List<int[]> p2 = orthoL(k[0], k[1], b[0], b[1], Math.abs(k[0] - b[0]) >= Math.abs(k[1] - b[1]));
        List<int[]> ki = new ArrayList<>(p1);
        for (int i = 1; i < p2.size(); i++) {
            ki.add(p2.get(i));
        }
        return ki;
    }

    private static List<int[]> jobbOrtho(List<int[]> hv, List<int[]> vh, Helyiseg sz, FalMentiGraf graf) {
        double sh = orthoPontszam(hv, sz, graf);
        double sv = orthoPontszam(vh, sz, graf);
        if (sh <= sv) {
            return hv;
        }
        return vh;
    }

    private static double orthoPontszam(List<int[]> pts, Helyiseg sz, FalMentiGraf graf) {
        if (pts == null || pts.size() < 2) {
            return 1e12;
        }
        double s = hossz(pts);
        if (kimegyPoligonbol(pts, sz)) {
            s += 50_000;
        }
        if (graf != null) {
            for (int i = 1; i < pts.size(); i++) {
                int[] p = pts.get(i - 1);
                int[] q = pts.get(i);
                for (FalMentiGraf.FalEl f : graf.falak) {
                    if (szakaszMetsziBelsoFalat(p[0], p[1], q[0], q[1], f)) {
                        s += 8_000;
                    }
                }
            }
        }
        return s;
    }

    private static boolean kimegyPoligonbol(List<int[]> pts, Helyiseg sz) {
        if (sz == null || sz.poligon == null || pts == null) {
            return false;
        }
        for (int[] p : pts) {
            if (!sz.poligon.contains(p[0], p[1])) {
                // Sarokpontok a falon: engedi a határt (contains néha false a vonalon).
                if (!sz.poligon.contains(p[0] + 1, p[1] + 1)
                        && !sz.poligon.contains(p[0] - 1, p[1] - 1)
                        && !sz.poligon.contains(p[0] + 1, p[1] - 1)
                        && !sz.poligon.contains(p[0] - 1, p[1] + 1)) {
                    return true;
                }
            }
        }
        // Szakasz közepét is nézzük.
        for (int i = 1; i < pts.size(); i++) {
            int mx = (pts.get(i - 1)[0] + pts.get(i)[0]) / 2;
            int my = (pts.get(i - 1)[1] + pts.get(i)[1]) / 2;
            if (!sz.poligon.contains(mx, my)
                    && !sz.poligon.contains(mx + 1, my + 1)
                    && !sz.poligon.contains(mx - 1, my - 1)) {
                return true;
            }
        }
        return false;
    }

    private static int[] belsoPontOffset(Helyiseg sz, FalMentiGraf graf, int x, int y, double off) {
        int[] k = sz != null ? sz.kozepLog() : null;
        if (graf == null) {
            if (k == null) {
                return new int[] {x, y};
            }
            double dx = k[0] - x;
            double dy = k[1] - y;
            double len = Math.hypot(dx, dy);
            if (len < 1e-6) {
                return new int[] {x, y};
            }
            return new int[] {
                    (int) Math.round(x + dx / len * off),
                    (int) Math.round(y + dy / len * off)
            };
        }
        FalMentiGraf.FalEl fal = graf.nearestFal(x, y);
        if (fal == null) {
            return new int[] {x, y};
        }
        double[] n = PlanWallRules.wallNormal(fal.x1, fal.y1, fal.x2, fal.y2);
        double nx = n[0];
        double ny = n[1];
        if (k != null && nx * (k[0] - x) + ny * (k[1] - y) < 0) {
            nx = -nx;
            ny = -ny;
        }
        int[] p = new int[] {
                (int) Math.round(x + nx * off),
                (int) Math.round(y + ny * off)
        };
        if (sz != null && sz.poligon != null && !sz.poligon.contains(p[0], p[1])) {
            p = new int[] {
                    (int) Math.round(x - nx * off),
                    (int) Math.round(y - ny * off)
            };
        }
        return p;
    }

    private static List<int[]> ortogonalizalPontok(List<int[]> pontok) {
        List<int[]> ki = new ArrayList<>();
        if (pontok == null || pontok.isEmpty()) {
            return ki;
        }
        ki.add(pontok.get(0).clone());
        for (int i = 1; i < pontok.size(); i++) {
            int[] p = ki.get(ki.size() - 1);
            int[] q = pontok.get(i);
            if (p[0] == q[0] && p[1] == q[1]) {
                continue;
            }
            if (p[0] == q[0] || p[1] == q[1]) {
                ki.add(q.clone());
                continue;
            }
            if (Math.abs(q[0] - p[0]) >= Math.abs(q[1] - p[1])) {
                ki.add(new int[] {q[0], p[1]});
            } else {
                ki.add(new int[] {p[0], q[1]});
            }
            ki.add(q.clone());
        }
        return ki;
    }

    private static boolean szakaszMetsziBelsoFalat(int x1, int y1, int x2, int y2, FalMentiGraf.FalEl f) {
        if (!szakaszokMetszik(x1, y1, x2, y2, f.x1, f.y1, f.x2, f.y2)) {
            return false;
        }
        int[] m = metszespont(x1, y1, x2, y2, f.x1, f.y1, f.x2, f.y2);
        if (m == null) {
            return true;
        }
        double d1 = Math.hypot(m[0] - x1, m[1] - y1);
        double d2 = Math.hypot(m[0] - x2, m[1] - y2);
        return d1 > 6 && d2 > 6;
    }

    public static NyomvonalUtEredmeny tervezEgy(NyomvonalRoutingVilag v,
            int x1, int y1, int hid1, int x2, int y2, int hid2, NyomvonalRoutingProfil p) {
        NyomvonalUtEredmeny r = new NyomvonalUtEredmeny();
        if (p == null) {
            p = NyomvonalRoutingProfil.csaladiHaz();
        }
        List<Hop> hops = hid1 > 0 && hid2 > 0 && hid1 != hid2
                ? dijkstraHelyiseg(v, hid1, hid2, p)
                : List.of();
        List<int[]> geom = egyszeruOrthoUt(v, x1, y1, hid1, x2, y2, hid2, hops);
        r.falMenti = false;
        r.pontok.addAll(geom);
        kitoltMetrika(r, hops, geom, v, p);
        return r;
    }

    private static void kitoltMetrika(NyomvonalUtEredmeny r, List<Hop> hops, List<int[]> geom,
            NyomvonalRoutingVilag v, NyomvonalRoutingProfil p) {
        int ajtoDb = 0;
        int attoresHelyiseg = 0;
        boolean folyoso = false;
        for (Hop hop : hops) {
            Helyiseg next = HelyisegFelismero.byId(v.helyisegek, hop.to);
            if (next != null && next.folyosoE()) {
                folyoso = true;
            }
            if (hop.ajto != null) {
                ajtoDb++;
            } else if (hop.falId > 0) {
                attoresHelyiseg++;
            }
        }
        r.ajtoDb = ajtoDb;
        r.helyisegValtas = hops.size();
        r.folyoson = folyoso;
        r.falAttores = falAttoresDb(geom, v) + attoresHelyiseg;
        r.hosszLog = hossz(geom);
        r.tores = toresDb(geom);
        r.koltseg = p.hosszSuly * r.hosszLog
                + p.falAttoresSuly * r.falAttores
                + p.helyisegValtasSuly * r.helyisegValtas
                + p.torésSuly * r.tores
                - (folyoso && p.preferFolyoso ? p.folyosoBonusz : 0)
                - (p.preferAjto ? p.ajtoBonusz * ajtoDb : 0);
        if (r.falAttores > p.maxFalAttores) {
            r.allapot = NyomvonalKotesAllapot.REVIEW;
        }
        if (r.pontok.size() < 2) {
            r.allapot = NyomvonalKotesAllapot.INVALID;
        }
        r.indoklas = epitIndok(r, p);
    }

    private static int[] falPont(NyomvonalRoutingVilag v, NyomvonalCsomopont c) {
        if (v != null && v.graf != null && c.falElemId > 0) {
            FalMentiGraf.FalEl f = v.graf.falById(c.falElemId);
            if (f != null) {
                return f.pontAlongLog(c.alongCm);
            }
        }
        return new int[] {c.logX, c.logY};
    }

    /** Rövidebb út a helyiség kerületén A-tól B-ig (fal mentén, nem a szoba közepén át). */
    static List<int[]> keruletUt(Polygon p, int x1, int y1, int x2, int y2) {
        if (p == null || p.npoints < 3) {
            return List.of(new int[] {x1, y1}, new int[] {x2, y2});
        }
        KeruletHit a = vetitKeruletre(p, x1, y1);
        KeruletHit b = vetitKeruletre(p, x2, y2);
        if (a == null || b == null) {
            return List.of(new int[] {x1, y1}, new int[] {x2, y2});
        }
        double total = keruletHossz(p);
        if (total < 1) {
            return List.of(new int[] {a.x, a.y}, new int[] {b.x, b.y});
        }
        double dCw = (b.along - a.along + total) % total;
        if (dCw < 1) {
            return List.of(new int[] {a.x, a.y}, new int[] {b.x, b.y});
        }
        boolean cw = dCw <= total / 2.0;
        return jarKerulet(p, a, b, cw);
    }

    private static final class KeruletHit {
        int edge;
        double t;
        double along;
        int x;
        int y;
    }

    private static KeruletHit vetitKeruletre(Polygon p, int x, int y) {
        KeruletHit best = null;
        double bestD = Double.POSITIVE_INFINITY;
        double along = 0;
        int n = p.npoints;
        for (int i = 0; i < n; i++) {
            int x1 = p.xpoints[i];
            int y1 = p.ypoints[i];
            int x2 = p.xpoints[(i + 1) % n];
            int y2 = p.ypoints[(i + 1) % n];
            double dx = x2 - x1;
            double dy = y2 - y1;
            double len2 = dx * dx + dy * dy;
            double t = len2 < 1e-6 ? 0 : ((x - x1) * dx + (y - y1) * dy) / len2;
            t = Math.max(0, Math.min(1, t));
            int px = (int) Math.round(x1 + t * dx);
            int py = (int) Math.round(y1 + t * dy);
            double d = Math.hypot(x - px, y - py);
            double elen = Math.hypot(dx, dy);
            if (d < bestD) {
                bestD = d;
                best = new KeruletHit();
                best.edge = i;
                best.t = t;
                best.along = along + t * elen;
                best.x = px;
                best.y = py;
            }
            along += elen;
        }
        return best;
    }

    private static double keruletHossz(Polygon p) {
        double s = 0;
        int n = p.npoints;
        for (int i = 0; i < n; i++) {
            s += Math.hypot(p.xpoints[(i + 1) % n] - p.xpoints[i], p.ypoints[(i + 1) % n] - p.ypoints[i]);
        }
        return s;
    }

    private static List<int[]> jarKerulet(Polygon p, KeruletHit a, KeruletHit b, boolean cw) {
        List<int[]> ki = new ArrayList<>();
        ki.add(new int[] {a.x, a.y});
        int n = p.npoints;
        if (a.edge == b.edge && ((cw && a.t <= b.t + 1e-9) || (!cw && a.t >= b.t - 1e-9))) {
            ki.add(new int[] {b.x, b.y});
            return ki;
        }
        if (cw) {
            int i = (a.edge + 1) % n;
            ki.add(new int[] {p.xpoints[i], p.ypoints[i]});
            while (i != b.edge) {
                i = (i + 1) % n;
                ki.add(new int[] {p.xpoints[i], p.ypoints[i]});
            }
            if (b.t > 0.001) {
                ki.add(new int[] {b.x, b.y});
            }
        } else {
            int i = a.edge;
            ki.add(new int[] {p.xpoints[i], p.ypoints[i]});
            int stop = (b.edge + 1) % n;
            while (i != stop) {
                i = (i - 1 + n) % n;
                ki.add(new int[] {p.xpoints[i], p.ypoints[i]});
            }
            if (b.t < 0.999) {
                ki.add(new int[] {b.x, b.y});
            }
        }
        if (ki.size() < 2) {
            ki.add(new int[] {b.x, b.y});
        }
        return ki;
    }

    static List<int[]> belsoEltolas(List<int[]> pts, Helyiseg h, double d) {
        if (pts == null || pts.size() < 2 || h == null) {
            return pts == null ? List.of() : pts;
        }
        int[] c = h.kozepLog();
        if (c == null) {
            return pts;
        }
        List<int[]> ki = new ArrayList<>();
        for (int i = 0; i < pts.size(); i++) {
            int[] p = pts.get(i);
            double nx = 0;
            double ny = 0;
            if (i > 0) {
                double[] n1 = belsoNormal(pts.get(i - 1), p, c);
                nx += n1[0];
                ny += n1[1];
            }
            if (i < pts.size() - 1) {
                double[] n2 = belsoNormal(p, pts.get(i + 1), c);
                nx += n2[0];
                ny += n2[1];
            }
            double len = Math.hypot(nx, ny);
            if (len < 1e-6) {
                ki.add(p.clone());
                continue;
            }
            nx /= len;
            ny /= len;
            ki.add(new int[] {
                    (int) Math.round(p[0] + nx * d),
                    (int) Math.round(p[1] + ny * d)
            });
        }
        return ki;
    }

    private static double[] belsoNormal(int[] from, int[] to, int[] kozep) {
        double dx = to[0] - from[0];
        double dy = to[1] - from[1];
        double len = Math.hypot(dx, dy);
        if (len < 1e-6) {
            return new double[] {0, 0};
        }
        double nx = -dy / len;
        double ny = dx / len;
        double mx = (from[0] + to[0]) / 2.0;
        double my = (from[1] + to[1]) / 2.0;
        if (nx * (kozep[0] - mx) + ny * (kozep[1] - my) < 0) {
            nx = -nx;
            ny = -ny;
        }
        return new double[] {nx, ny};
    }

    private static List<int[]> falMentiPontok(NyomvonalRoutingVilag v, NyomvonalCsomopont a, NyomvonalCsomopont b,
            int hid1, List<Hop> hops) {
        List<int[]> ki = new ArrayList<>();
        int currFal = a.falElemId;
        double currAlong = a.alongCm;
        int currRoom = hid1;
        FalMentiGraf.FalEl startF = v.graf.falById(currFal);
        if (startF != null) {
            ki.add(startF.pontAlongLog(currAlong));
        } else {
            ki.add(new int[] {a.logX, a.logY});
        }
        for (Hop hop : hops) {
            int dfal = hop.ajto != null ? hop.ajto.falElemId : hop.falId;
            FalMentiGraf.FalEl fe = v.graf.falById(dfal);
            if (fe == null) {
                currRoom = hop.to;
                continue;
            }
            int[] k = hop.ajto != null ? hop.ajto.kozep() : new int[] {(fe.x1 + fe.x2) / 2, (fe.y1 + fe.y2) / 2};
            double dalong = v.graf.alongCmAPonton(fe, k[0], k[1]);
            Helyiseg h = HelyisegFelismero.byId(v.helyisegek, currRoom);
            java.util.Set<Integer> enged = h != null ? new java.util.HashSet<>(h.falElemIdk)
                    : new java.util.HashSet<>();
            List<int[]> szak = v.graf.utLogSzobaban(currFal, currAlong, dfal, dalong, enged);
            hozzafuz(ki, szak);
            currFal = dfal;
            currAlong = dalong;
            currRoom = hop.to;
        }
        FalMentiGraf.FalEl veg = v.graf.falById(b.falElemId);
        if (veg != null) {
            Helyiseg h = HelyisegFelismero.byId(v.helyisegek, currRoom);
            java.util.Set<Integer> enged = h != null ? new java.util.HashSet<>(h.falElemIdk)
                    : new java.util.HashSet<>();
            List<int[]> szak = v.graf.utLogSzobaban(currFal, currAlong, b.falElemId, b.alongCm, enged);
            hozzafuz(ki, szak);
        } else {
            ki.add(new int[] {b.logX, b.logY});
        }
        return ki.size() >= 2 ? ki : List.of(new int[] {a.logX, a.logY}, new int[] {b.logX, b.logY});
    }

    private static void hozzafuz(List<int[]> ki, List<int[]> szak) {
        if (szak == null || szak.isEmpty()) {
            return;
        }
        int from = ki.isEmpty() ? 0 : 1;
        for (int i = from; i < szak.size(); i++) {
            ki.add(szak.get(i));
        }
        if (ki.isEmpty()) {
            ki.addAll(szak);
        }
    }

    private static int hopFalId(List<Hop> hops, int wpIndex) {
        return 0;
    }

    private static String epitIndok(NyomvonalUtEredmeny r, NyomvonalRoutingProfil p) {
        StringBuilder sb = new StringBuilder();
        sb.append(String.format("+ %.0f hossz  ", r.hosszLog));
        if (r.falAttores > 0) {
            sb.append("- ").append(r.falAttores).append(" faláttörés  ");
        } else {
            sb.append("+ nincs faláttörés  ");
        }
        if (r.ajtoDb > 0) {
            sb.append("+ ").append(r.ajtoDb).append(" ajtó  ");
        }
        if (r.folyoson) {
            sb.append("+ folyosón  ");
        }
        sb.append(String.format("  (költség %.0f)", r.koltseg));
        return sb.toString().trim();
    }

    private static List<Hop> dijkstraHelyiseg(NyomvonalRoutingVilag v, int start, int cel,
            NyomvonalRoutingProfil p) {
        Map<Integer, List<Hop>> adj = epitHelyisegGraf(v, p);
        Map<Integer, Double> dist = new HashMap<>();
        Map<Integer, Hop> prevHop = new HashMap<>();
        Map<Integer, Integer> prev = new HashMap<>();
        PriorityQueue<int[]> pq = new PriorityQueue<>(Comparator.comparingDouble(a -> dist.getOrDefault(a[0],
                Double.POSITIVE_INFINITY)));
        dist.put(start, 0.0);
        pq.add(new int[] {start});
        while (!pq.isEmpty()) {
            int u = pq.poll()[0];
            if (u == cel) {
                break;
            }
            List<Hop> ki = adj.get(u);
            if (ki == null) {
                continue;
            }
            for (Hop e : ki) {
                double nd = dist.get(u) + e.cost;
                if (nd < dist.getOrDefault(e.to, Double.POSITIVE_INFINITY)) {
                    dist.put(e.to, nd);
                    prevHop.put(e.to, e);
                    prev.put(e.to, u);
                    pq.add(new int[] {e.to});
                }
            }
        }
        if (!prev.containsKey(cel) && start != cel) {
            return List.of();
        }
        List<Hop> rev = new ArrayList<>();
        int c = cel;
        while (c != start) {
            Hop h = prevHop.get(c);
            if (h == null) {
                break;
            }
            rev.add(h);
            Integer vissza = prev.get(c);
            if (vissza == null) {
                break;
            }
            c = vissza;
        }
        java.util.Collections.reverse(rev);
        return rev;
    }

    private static Map<Integer, List<Hop>> epitHelyisegGraf(NyomvonalRoutingVilag v, NyomvonalRoutingProfil p) {
        Map<Integer, List<Hop>> adj = new HashMap<>();
        for (NyomvonalAtjaro a : v.atjarok) {
            if (a.helyisegA <= 0 || a.helyisegB <= 0 || a.helyisegA == a.helyisegB) {
                continue;
            }
            double c = p.helyisegValtasSuly - (p.preferAjto ? p.ajtoBonusz : 0);
            c -= folyosoBonusz(v, a.helyisegB, p);
            adj.computeIfAbsent(a.helyisegA, k -> new ArrayList<>())
                    .add(new Hop(a.helyisegB, Math.max(1, c), a, 0));
            double c2 = p.helyisegValtasSuly - (p.preferAjto ? p.ajtoBonusz : 0);
            c2 -= folyosoBonusz(v, a.helyisegA, p);
            adj.computeIfAbsent(a.helyisegB, k -> new ArrayList<>())
                    .add(new Hop(a.helyisegA, Math.max(1, c2), a, 0));
        }
        for (int i = 0; i < v.helyisegek.size(); i++) {
            Helyiseg a = v.helyisegek.get(i);
            for (int j = i + 1; j < v.helyisegek.size(); j++) {
                Helyiseg b = v.helyisegek.get(j);
                int falId = kozosFalId(a, b);
                if (falId <= 0) {
                    continue;
                }
                if (vanAjto(v, a.id, b.id)) {
                    continue;
                }
                boolean foly = a.folyosoE() || b.folyosoE();
                if (foly) {
                    NyomvonalRoutingVilag.Fal fal = v.falById(falId);
                    int mx = fal != null ? (fal.x1 + fal.x2) / 2 : 0;
                    int my = fal != null ? (fal.y1 + fal.y2) / 2 : 0;
                    NyomvonalAtjaro szint = new NyomvonalAtjaro(falId, mx - 8, my - 8, mx + 8, my + 8,
                            a.id, b.id, true);
                    double c = p.helyisegValtasSuly - (p.preferAjto ? p.ajtoBonusz : 0)
                            - folyosoBonusz(v, b.id, p);
                    adj.computeIfAbsent(a.id, k -> new ArrayList<>())
                            .add(new Hop(b.id, Math.max(1, c), szint, 0));
                    double c2 = p.helyisegValtasSuly - (p.preferAjto ? p.ajtoBonusz : 0)
                            - folyosoBonusz(v, a.id, p);
                    adj.computeIfAbsent(b.id, k -> new ArrayList<>())
                            .add(new Hop(a.id, Math.max(1, c2), szint, 0));
                    continue;
                }
                if (p.maxFalAttores <= 0) {
                    continue;
                }
                double c = p.helyisegValtasSuly + p.falAttoresSuly * 8;
                adj.computeIfAbsent(a.id, k -> new ArrayList<>()).add(new Hop(b.id, c, null, falId));
                adj.computeIfAbsent(b.id, k -> new ArrayList<>()).add(new Hop(a.id, c, null, falId));
            }
        }
        return adj;
    }

    private static boolean vanAjto(NyomvonalRoutingVilag v, int a, int b) {
        for (NyomvonalAtjaro t : v.atjarok) {
            if ((t.helyisegA == a && t.helyisegB == b) || (t.helyisegA == b && t.helyisegB == a)) {
                return true;
            }
        }
        return false;
    }

    private static int kozosFalId(Helyiseg a, Helyiseg b) {
        for (int id : a.falElemIdk) {
            if (b.falElemIdk.contains(id)) {
                return id;
            }
        }
        return 0;
    }

    private static double folyosoBonusz(NyomvonalRoutingVilag v, int hid, NyomvonalRoutingProfil p) {
        if (!p.preferFolyoso) {
            return 0;
        }
        Helyiseg h = HelyisegFelismero.byId(v.helyisegek, hid);
        return h != null && h.folyosoE() ? p.folyosoBonusz : 0;
    }

    private static int[][] ketOldalt(NyomvonalRoutingVilag.Fal fal, int mx, int my, int fromId, int toId,
            NyomvonalRoutingVilag v) {
        Helyiseg from = HelyisegFelismero.byId(v.helyisegek, fromId);
        double[] n = PlanWallRules.wallNormal(fal.x1, fal.y1, fal.x2, fal.y2);
        double nx = n[0];
        double ny = n[1];
        if (from != null) {
            int[] k = from.kozepLog();
            if (k != null && nx * (k[0] - mx) + ny * (k[1] - my) < 0) {
                nx = -nx;
                ny = -ny;
            }
        }
        double d = 14;
        return new int[][] {
                {(int) Math.round(mx + nx * d), (int) Math.round(my + ny * d)},
                {(int) Math.round(mx - nx * d), (int) Math.round(my - ny * d)}
        };
    }

    static List<int[]> orthoMinKoltseg(int x1, int y1, int x2, int y2, NyomvonalRoutingVilag v,
            NyomvonalRoutingProfil p, int ignoreFal) {
        List<int[]> hv = lUt(x1, y1, x2, y2, true);
        List<int[]> vh = lUt(x1, y1, x2, y2, false);
        double ch = p.hosszSuly * hossz(hv) + p.falAttoresSuly * falAttoresDb(hv, v)
                + p.torésSuly * toresDb(hv);
        double cv = p.hosszSuly * hossz(vh) + p.falAttoresSuly * falAttoresDb(vh, v)
                + p.torésSuly * toresDb(vh);
        return ch <= cv ? hv : vh;
    }

    static List<int[]> lUt(int x1, int y1, int x2, int y2, boolean elobbVizszintes) {
        List<int[]> ki = new ArrayList<>();
        ki.add(new int[] {x1, y1});
        if (elobbVizszintes) {
            if (x1 != x2) {
                ki.add(new int[] {x2, y1});
            }
            if (y1 != y2) {
                ki.add(new int[] {x2, y2});
            }
        } else {
            if (y1 != y2) {
                ki.add(new int[] {x1, y2});
            }
            if (x1 != x2) {
                ki.add(new int[] {x2, y2});
            }
        }
        if (ki.size() < 2) {
            ki.add(new int[] {x2, y2});
        }
        return ki;
    }

    static List<int[]> egyszerusit(List<int[]> p) {
        if (p == null || p.size() < 3) {
            return p == null ? List.of() : new ArrayList<>(p);
        }
        List<int[]> ki = new ArrayList<>();
        ki.add(p.get(0).clone());
        for (int i = 1; i < p.size(); i++) {
            int[] q = p.get(i);
            int[] last = ki.get(ki.size() - 1);
            if (last[0] == q[0] && last[1] == q[1]) {
                continue;
            }
            if (ki.size() >= 2) {
                int[] a = ki.get(ki.size() - 2);
                if (egyenesen(a, last, q)) {
                    ki.set(ki.size() - 1, q.clone());
                    continue;
                }
            }
            ki.add(q.clone());
        }
        return ki;
    }

    private static boolean egyenesen(int[] a, int[] b, int[] c) {
        return (a[0] == b[0] && b[0] == c[0]) || (a[1] == b[1] && b[1] == c[1]);
    }

    static int falAttoresDb(List<int[]> pontok, NyomvonalRoutingVilag v) {
        int db = 0;
        for (int i = 1; i < pontok.size(); i++) {
            int[] p = pontok.get(i - 1);
            int[] q = pontok.get(i);
            for (NyomvonalRoutingVilag.Fal f : v.falak) {
                if (metsziFalat(p[0], p[1], q[0], q[1], f) && !atjaronMegy(p, q, f, v)) {
                    db++;
                }
            }
        }
        return db;
    }

    private static boolean atjaronMegy(int[] p, int[] q, NyomvonalRoutingVilag.Fal f, NyomvonalRoutingVilag v) {
        for (NyomvonalAtjaro a : v.atjarok) {
            if (a.falElemId != f.id) {
                continue;
            }
            int[] m = metszespont(p[0], p[1], q[0], q[1], f.x1, f.y1, f.x2, f.y2);
            if (m == null) {
                continue;
            }
            double d = tavPontSzakasztol(m[0], m[1], a.x1, a.y1, a.x2, a.y2);
            if (d < 22) {
                return true;
            }
        }
        return false;
    }

    private static boolean metsziFalat(int x1, int y1, int x2, int y2, NyomvonalRoutingVilag.Fal f) {
        if (!szakaszokMetszik(x1, y1, x2, y2, f.x1, f.y1, f.x2, f.y2)) {
            return false;
        }
        int[] m = metszespont(x1, y1, x2, y2, f.x1, f.y1, f.x2, f.y2);
        if (m == null) {
            return true;
        }
        return Math.hypot(m[0] - x1, m[1] - y1) > 6 && Math.hypot(m[0] - x2, m[1] - y2) > 6;
    }

    private static boolean szakaszokMetszik(int ax, int ay, int bx, int by, int cx, int cy, int dx, int dy) {
        long d1 = irany(cx, cy, dx, dy, ax, ay);
        long d2 = irany(cx, cy, dx, dy, bx, by);
        long d3 = irany(ax, ay, bx, by, cx, cy);
        long d4 = irany(ax, ay, bx, by, dx, dy);
        return ((d1 > 0 && d2 < 0) || (d1 < 0 && d2 > 0)) && ((d3 > 0 && d4 < 0) || (d3 < 0 && d4 > 0));
    }

    private static long irany(int ax, int ay, int bx, int by, int px, int py) {
        return (long) (px - ax) * (by - ay) - (long) (py - ay) * (bx - ax);
    }

    private static int[] metszespont(int x1, int y1, int x2, int y2, int x3, int y3, int x4, int y4) {
        double den = (double) (x1 - x2) * (y3 - y4) - (double) (y1 - y2) * (x3 - x4);
        if (Math.abs(den) < 1e-6) {
            return null;
        }
        double t = ((x1 - x3) * (y3 - y4) - (y1 - y3) * (x3 - x4)) / den;
        return new int[] {(int) Math.round(x1 + t * (x2 - x1)), (int) Math.round(y1 + t * (y2 - y1))};
    }

    private static double tavPontSzakasztol(int px, int py, int x1, int y1, int x2, int y2) {
        double dx = x2 - x1;
        double dy = y2 - y1;
        double len2 = dx * dx + dy * dy;
        if (len2 < 1) {
            return Math.hypot(px - x1, py - y1);
        }
        double t = Math.max(0, Math.min(1, ((px - x1) * dx + (py - y1) * dy) / len2));
        return Math.hypot(px - (x1 + t * dx), py - (y1 + t * dy));
    }

    static double hossz(List<int[]> p) {
        double s = 0;
        for (int i = 1; i < p.size(); i++) {
            s += Math.hypot(p.get(i)[0] - p.get(i - 1)[0], p.get(i)[1] - p.get(i - 1)[1]);
        }
        return s;
    }

    static int toresDb(List<int[]> p) {
        int n = 0;
        for (int i = 1; i < p.size() - 1; i++) {
            int[] a = p.get(i - 1);
            int[] b = p.get(i);
            int[] c = p.get(i + 1);
            int dx1 = b[0] - a[0];
            int dy1 = b[1] - a[1];
            int dx2 = c[0] - b[0];
            int dy2 = c[1] - b[1];
            if (dx1 * dx2 + dy1 * dy2 == 0 && (dx1 != 0 || dy1 != 0)) {
                n++;
            }
        }
        return n;
    }

    private static final class Hop {
        final int to;
        final double cost;
        final NyomvonalAtjaro ajto;
        final int falId;

        Hop(int to, double cost, NyomvonalAtjaro ajto, int falId) {
            this.to = to;
            this.cost = cost;
            this.ajto = ajto;
            this.falId = falId;
        }
    }
}
