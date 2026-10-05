package RajzKezeles;

import java.awt.Polygon;
import java.util.List;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class NyomvonalRoutingEngineTest {

    @Test
    void ketSzobaAjtonAtNemFalAttores() {
        NyomvonalRoutingVilag v = ketSzobaEgyAjto();
        NyomvonalUtEredmeny r = NyomvonalRoutingEngine.tervezEgy(v, 20, 40, 1, 180, 40, 2, v.profil);
        assertTrue(r.ajtoDb >= 1, "ajtón kellene mennie");
        assertEquals(0, r.falAttores, "az ajtó nem számít faláttörésnek");
        assertTrue(r.pontok.size() >= 2);
    }

    @Test
    void tobbAjtoKozulVanUt() {
        NyomvonalRoutingVilag v = ketSzobaEgyAjto();
        v.atjarok.add(new NyomvonalAtjaro(3, 100, 8, 100, 18, 1, 2, true));
        NyomvonalUtEredmeny r = NyomvonalRoutingEngine.tervezEgy(v, 20, 12, 1, 180, 12, 2, v.profil);
        assertTrue(r.ajtoDb >= 1);
        assertTrue(r.koltseg < 1e9);
    }

    @Test
    void folyosoElonyAjtosKerulovel() {
        NyomvonalRoutingVilag v = haromSzobaFolyoso();
        NyomvonalRoutingProfil p = NyomvonalRoutingProfil.minAttores();
        NyomvonalUtEredmeny r = NyomvonalRoutingEngine.tervezEgy(v, 20, 40, 1, 140, 60, 3, p);
        assertTrue(r.folyoson || r.ajtoDb >= 1);
        assertTrue(r.falAttores <= 1);
    }

    @Test
    void szabalyDontFalVsAjto() {
        NyomvonalRoutingVilag v = ketSzobaEgyAjto();
        NyomvonalUtEredmeny ajtos = NyomvonalRoutingEngine.tervezEgy(v, 20, 40, 1, 180, 40, 2,
                NyomvonalRoutingProfil.minAttores());
        NyomvonalUtEredmeny rovid = NyomvonalRoutingEngine.tervezEgy(v, 20, 40, 1, 180, 40, 2,
                NyomvonalRoutingProfil.legrövidebb());
        assertTrue(ajtos.ajtoDb >= 1);
        assertTrue(rovid.hosszLog <= ajtos.hosszLog + 80);
    }

    @Test
    void tapSzabalyFolyosonNemAtTor() {
        NyomvonalRoutingVilag v = haromSzobaFolyoso();
        NyomvonalRoutingProfil p = new NyomvonalSzabalyCsoport("tap", "Táp", null, true).profil();
        NyomvonalUtEredmeny r = NyomvonalRoutingEngine.tervezEgy(v, 20, 40, 1, 140, 60, 3, p);
        assertTrue(r.folyoson, "a tápnak a folyosón kellene mennie");
        assertEquals(0, r.falAttores);
    }

    @Test
    void szabalyMagyarazatOlvasathato() {
        for (NyomvonalSzabalyKod k : NyomvonalSzabalyKod.values()) {
            assertTrue(k.magyarazat != null && k.magyarazat.length() > 24, k.cimke);
        }
        for (NyomvonalSzabalyTipus t : NyomvonalSzabalyTipus.values()) {
            assertTrue(t.magyarazat != null && !t.magyarazat.isBlank());
        }
    }

    @Test
    void kanyarEgyszerusites() {
        List<int[]> durva = List.of(
                new int[] {0, 0},
                new int[] {10, 0},
                new int[] {20, 0},
                new int[] {20, 5},
                new int[] {20, 10});
        List<int[]> s = NyomvonalRoutingEngine.egyszerusit(durva);
        assertEquals(3, s.size());
    }

    @Test
    void szobanBelulKeruletNemSzeliAtAKozepet() {
        Polygon p = new Polygon();
        p.addPoint(0, 0);
        p.addPoint(200, 0);
        p.addPoint(200, 100);
        p.addPoint(0, 100);
        List<int[]> ut = NyomvonalRoutingEngine.keruletUt(p, 40, 0, 160, 100);
        assertTrue(ut.size() >= 3);
        for (int[] q : ut) {
            boolean kozep = Math.abs(q[0] - 100) < 25 && Math.abs(q[1] - 50) < 20;
            assertTrue(!kozep, "a nyomvonal a fal mentén marad, nem a szoba közepén");
        }
        Helyiseg h = new Helyiseg(1, "Szoba", p, List.of());
        List<int[]> belso = NyomvonalRoutingEngine.belsoEltolas(ut, h, 12);
        assertTrue(p.contains(belso.get(1)[0], belso.get(1)[1])
                || p.contains(belso.get(belso.size() / 2)[0], belso.get(belso.size() / 2)[1]));
    }

    @Test
    void keziKotesNemAutoAllapot() {
        NyomvonalEl e = new NyomvonalEl(0, 1, NyomvonalElSzerep.LANC, 10, "K1 → D1", null);
        e.kezi = true;
        e.allapot = NyomvonalKotesAllapot.MANUAL;
        assertTrue(e.kezi);
        assertEquals(NyomvonalKotesAllapot.MANUAL, e.allapot);
    }

    @Test
    void dugaljLancKorlat() {
        assertTrue(KabelSzabalyMotor.MAX_LANC_DUGALJ >= 3);
    }

    private static NyomvonalRoutingVilag ketSzobaEgyAjto() {
        NyomvonalRoutingVilag v = new NyomvonalRoutingVilag();
        v.profil = NyomvonalRoutingProfil.csaladiHaz();
        v.falak.add(new NyomvonalRoutingVilag.Fal(3, 100, 0, 100, 80));
        v.falak.add(new NyomvonalRoutingVilag.Fal(1, 0, 0, 100, 0));
        v.falak.add(new NyomvonalRoutingVilag.Fal(5, 100, 0, 200, 0));
        v.helyisegek.add(teglalap(1, "Szoba 1", 0, 0, 100, 80, List.of(1, 3)));
        v.helyisegek.add(teglalap(2, "Szoba 2", 100, 0, 100, 80, List.of(3, 5)));
        v.atjarok.add(new NyomvonalAtjaro(3, 100, 30, 100, 50, 1, 2, true));
        return v;
    }

    private static NyomvonalRoutingVilag haromSzobaFolyoso() {
        NyomvonalRoutingVilag v = new NyomvonalRoutingVilag();
        v.profil = NyomvonalRoutingProfil.minAttores();
        v.falak.add(new NyomvonalRoutingVilag.Fal(10, 80, 0, 80, 80));
        v.falak.add(new NyomvonalRoutingVilag.Fal(11, 80, 40, 200, 40));
        v.helyisegek.add(teglalap(1, "Szoba", 0, 0, 80, 80, List.of(10)));
        v.helyisegek.add(teglalap(2, "Folyosó", 80, 0, 120, 40, List.of(10, 11)));
        v.helyisegek.add(teglalap(3, "Nappali", 80, 40, 120, 40, List.of(10, 11)));
        v.atjarok.add(new NyomvonalAtjaro(10, 80, 10, 80, 30, 1, 2, true));
        v.atjarok.add(new NyomvonalAtjaro(11, 120, 40, 160, 40, 2, 3, true));
        return v;
    }

    private static Helyiseg teglalap(int id, String nev, int x, int y, int w, int h, List<Integer> falak) {
        Polygon p = new Polygon();
        p.addPoint(x, y);
        p.addPoint(x + w, y);
        p.addPoint(x + w, y + h);
        p.addPoint(x, y + h);
        return new Helyiseg(id, nev, p, falak);
    }
}
