package RajzKezeles;

import FoSzal.Funkciok;
import FoSzal.KezeloFelulet;
import FoSzal.Mysql;
import java.awt.Color;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import javax.swing.JOptionPane;

/**
 * Lakáselosztóba kismegszakító a helyiség nevén, áramkör + kötődoboz hozzárendelés.
 */
public final class HelyisegAramkorService {

    private HelyisegAramkorService() {
    }

    public static int biztositsKismegszakito(Tervezo alap, int helyisegMappaId, int kotodobozElemId) {
        if (alap == null || helyisegMappaId <= 0) {
            return 0;
        }
        Mysql mysql = alap.FoAblak.mysql;
        mysql.ensureSzekrenyEszkozSeed();
        mysql.ensureAramkorSchema();
        RajzElem mappa = HelyisegMappa.keres((TervRajz) alap.TervRajzLabel, helyisegMappaId);
        String szoba = mappa != null && mappa.nev != null && !mappa.nev.isBlank() ? mappa.nev.trim() : "Helyiség";

        int szekrenyElemId = keresElosztoElemId(alap);
        if (szekrenyElemId <= 0) {
            JOptionPane.showMessageDialog(alap,
                    "Nincs lakáselosztó a rajzon (falnézeti ikon / alaprajzi jelölő). "
                            + "Tedd le előbb a villamos szekrényt a háztartási helyiség falára.",
                    "Kismegszakító", JOptionPane.WARNING_MESSAGE);
            return 0;
        }
        int alaprajzId = Funkciok.SzovegSzamma(alap.RajzId);
        if (alap.isFalNezetMod() && alap.getFalNezetKontext() != null) {
            alaprajzId = alap.getFalNezetKontext().alaprajzRajzId();
        }
        // Ha a lakáselosztó pozíciónál még nem volt méret, itt kérdez (ne csendes 2×12).
        int szekrenyRajzId = SzekrenyService.biztositsSzekrenyRajz(
                mysql, alaprajzId, szekrenyElemId, SzekrenyService.ESZKOZ_NEV, alap);
        if (szekrenyRajzId <= 0) {
            JOptionPane.showMessageDialog(alap,
                    "A lakáselosztó mérete nincs megadva, vagy a belső rajz nem jött létre.\n"
                            + "Add meg a sor × modul számot, vagy nyisd meg a szekrényt dupla kattintással.",
                    "Kismegszakító", JOptionPane.WARNING_MESSAGE);
            return 0;
        }

        List<String> tipusok = kismegTipusok(mysql);
        if (tipusok.isEmpty()) {
            tipusok.add("Kismegszakító 1P (B16)");
        }
        Object valaszt = JOptionPane.showInputDialog(alap,
                "Milyen kismegszakító kerüljön a lakáselosztóba a(z) „" + szoba + "” helyiséghez?",
                "Kismegszakító", JOptionPane.QUESTION_MESSAGE, null,
                tipusok.toArray(), tipusok.get(0));
        if (valaszt == null) {
            return 0;
        }
        String tipusNev = valaszt.toString();
        int modul = Math.max(1, Funkciok.SzovegSzamma(
                mysql.Leker("eszkozok", "modul_szelesseg", "WHERE nev='" + tipusNev.replace("'", "''") + "'")));
        if (modul <= 0) {
            modul = 1;
        }
        String ikon = mysql.Leker("eszkozok", "ikon", "WHERE nev='" + tipusNev.replace("'", "''") + "'");
        if (ikon == null || "null".equalsIgnoreCase(ikon)) {
            ikon = "";
        }

        int[] hely = elsoSzabadHely(mysql, szekrenyRajzId, modul);
        if (hely == null) {
            JOptionPane.showMessageDialog(alap,
                    "A lakáselosztóban nincs szabad hely a kismegszakítónak (" + modul + " TE).",
                    "Kismegszakító", JOptionPane.WARNING_MESSAGE);
            return 0;
        }
        // x1=modulKezdo, y1=sorIndex, x2=modulSzelesseg TE, y2=1 (sor magasság jelölő)
        int eszkozId = mysql.UjAlaprajzElem(String.valueOf(szekrenyRajzId), "4",
                tipusNev, ikon, String.valueOf(hely[1]), String.valueOf(hely[0]),
                String.valueOf(modul), "1", "0", 0.0, "0,0,0");
        if (eszkozId <= 0) {
            JOptionPane.showMessageDialog(alap,
                    "A kismegszakító mentése a lakáselosztóba sikertelen volt.",
                    "Kismegszakító", JOptionPane.ERROR_MESSAGE);
            return 0;
        }
        Color szin = Color.getHSBColor((Math.abs(eszkozId) % 12) / 12f, 0.75f, 0.85f);
        String szinHex = String.format("%02X%02X%02X", szin.getRed(), szin.getGreen(), szin.getBlue());
        int korId = mysql.aramkorFindOrCreate(alaprajzId, szekrenyRajzId, eszkozId,
                szoba, 1, szinHex);
        mysql.aramkorAtnevez(korId, szoba, szinHex);
        if (kotodobozElemId > 0) {
            mysql.aramkorElemHozzaad(korId, kotodobozElemId);
        }
        SzekrenyTervezo.frissitNyitottHaVan(szekrenyRajzId);
        // Ha még nincs nyitva a szekrény-nézet, nyissuk meg, hogy látszódjon a kismegszakító.
        if (SzekrenyService.keresNyitott(szekrenyRajzId) == null) {
            SzekrenyService.openSzekrenyFromIcon(alap.FoAblak, alap, szekrenyElemId, SzekrenyService.ESZKOZ_NEV);
            SzekrenyTervezo.frissitNyitottHaVan(szekrenyRajzId);
        }
        alap.frissitAllapotUzenet("Kismegszakító a lakáselosztóban: „" + szoba + "” (" + tipusNev + ").");
        return korId;
    }

    /** Alaprajzi tipus-4 ikon, vagy falnézeti szekrény (jelölő / nyitott falnézet). */
    static RajzElem keresEloszto(Tervezo alap) {
        int id = keresElosztoElemId(alap);
        if (id <= 0 || alap == null) {
            return null;
        }
        if (alap.TervRajzLabel instanceof TervRajz rajz) {
            RajzElem e = HelyisegMappa.keres(rajz, id);
            if (e != null) {
                return e;
            }
        }
        if (alap.FoAblak != null && KezeloFelulet.ValtoAblak != null) {
            for (int i = 0; i < KezeloFelulet.ValtoAblak.getTabCount(); i++) {
                java.awt.Component c = KezeloFelulet.ValtoAblak.getComponentAt(i);
                if (c instanceof Tervezo t && t.isFalNezetMod() && t.TervRajzLabel instanceof TervRajz fr) {
                    RajzElem e = HelyisegMappa.keres(fr, id);
                    if (e != null) {
                        return e;
                    }
                }
            }
        }
        return null;
    }

    static int keresElosztoElemId(Tervezo alap) {
        if (alap == null) {
            return 0;
        }
        int alaprajzId = Funkciok.SzovegSzamma(alap.RajzId);
        if (alap.isFalNezetMod() && alap.getFalNezetKontext() != null) {
            alaprajzId = alap.getFalNezetKontext().alaprajzRajzId();
        }
        Tervezo alapAblak = alap.isAlaprajzMod() ? alap
                : (alaprajzId > 0 ? alap.findNyitottTervezoRajzId(alaprajzId) : null);
        TervRajz alapRajz = alapAblak != null && alapAblak.TervRajzLabel instanceof TervRajz t ? t : null;
        if (alapRajz == null && alap.TervRajzLabel instanceof TervRajz t && alap.isAlaprajzMod()) {
            alapRajz = t;
        }
        if (alapRajz != null) {
            for (RajzElem e : alapRajz.Elemek) {
                if (e != null && e.Tipus == 4 && e.Megjelenit
                        && (SzekrenyService.isSzekrenyIkon(e.nev, e.Tipus_nev)
                        || SzerelvenyTaxonomia.osztalyoz(e) == SzerelvenyOsztaly.ELÓSZTÓ)) {
                    return e.getId();
                }
            }
            // Csak élő falhoz kötött jelölő számít — törölt helyiség/fal után ne legyen „árva” elosztó.
            for (FalSzinkronJelolo jel : alapRajz.falSzinkronJelolok) {
                if (jel == null || jel.falNezetElemId <= 0 || !jel.megjelenit) {
                    continue;
                }
                if (HelyisegMappa.keres(alapRajz, jel.falElemId) == null) {
                    continue;
                }
                if (SzekrenyService.isSzekrenyIkon(jel.cimke, jel.iconRef)
                        || SzerelvenyTaxonomia.osztalyoz(jel) == SzerelvenyOsztaly.ELÓSZTÓ) {
                    return jel.falNezetElemId;
                }
            }
        }
        if (alap.FoAblak != null && KezeloFelulet.ValtoAblak != null && alaprajzId > 0) {
            for (int i = 0; i < KezeloFelulet.ValtoAblak.getTabCount(); i++) {
                java.awt.Component c = KezeloFelulet.ValtoAblak.getComponentAt(i);
                if (!(c instanceof Tervezo t) || !t.isFalNezetMod()
                        || t.getFalNezetKontext() == null
                        || t.getFalNezetKontext().alaprajzRajzId() != alaprajzId
                        || !(t.TervRajzLabel instanceof TervRajz fr)) {
                    continue;
                }
                // Ha a falnézet fala már nincs az alaprajzon, ez törölt helyiség maradéka.
                if (alapRajz != null
                        && HelyisegMappa.keres(alapRajz, t.getFalNezetKontext().falElemId()) == null) {
                    continue;
                }
                for (RajzElem e : fr.Elemek) {
                    if (e != null && e.Tipus == 4 && e.Megjelenit
                            && (SzekrenyService.isSzekrenyIkon(e.nev, e.Tipus_nev)
                            || SzerelvenyTaxonomia.osztalyoz(e) == SzerelvenyOsztaly.ELÓSZTÓ)) {
                        return e.getId();
                    }
                }
            }
        }
        return 0;
    }

    static List<String> kismegTipusok(Mysql mysql) {
        List<String> ki = new ArrayList<>();
        List<Map<String, Object>> sorok = mysql.lekerAdatok("eszkozok",
                java.util.Arrays.asList("nev"),
                "WHERE kategoria='Villanyszerelés / Elosztószekrény' AND LOWER(nev) LIKE '%kismeg%' ORDER BY nev");
        for (Map<String, Object> r : sorok) {
            String n = r.get("nev") == null ? "" : String.valueOf(r.get("nev"));
            if (!n.isBlank()) {
                ki.add(n);
            }
        }
        return ki;
    }

    static int[] elsoSzabadHely(Mysql mysql, int szekrenyRajzId, int modulSzelesseg) {
        int sor = Math.max(1, Funkciok.SzovegSzamma(
                mysql.Leker("rajzok", "szekreny_sor", "WHERE id='" + szekrenyRajzId + "'")));
        int modulPerSor = Math.max(1, Funkciok.SzovegSzamma(
                mysql.Leker("rajzok", "szekreny_modul_per_sor", "WHERE id='" + szekrenyRajzId + "'")));
        List<int[]> foglalt = new ArrayList<>();
        List<Map<String, Object>> elemek = mysql.lekerAdatok("rajzelem",
                java.util.Arrays.asList("x1", "y1", "x2"),
                "WHERE rajzid='" + szekrenyRajzId + "' AND tipus='4'");
        for (Map<String, Object> r : elemek) {
            int mk = Funkciok.SzovegSzamma(String.valueOf(r.get("x1")));
            int si = Funkciok.SzovegSzamma(String.valueOf(r.get("y1")));
            int w = Math.max(1, Funkciok.SzovegSzamma(String.valueOf(r.get("x2"))));
            foglalt.add(new int[] {si, mk, mk + w});
        }
        int w = Math.max(1, modulSzelesseg);
        for (int s = 0; s < sor; s++) {
            for (int m = 0; m + w <= modulPerSor; m++) {
                if (!atfed(foglalt, s, m, w)) {
                    return new int[] {s, m};
                }
            }
        }
        return null;
    }

    private static boolean atfed(List<int[]> foglalt, int sor, int modul, int w) {
        int veg = modul + w;
        for (int[] f : foglalt) {
            if (f[0] != sor) {
                continue;
            }
            if (modul < f[2] && f[1] < veg) {
                return true;
            }
        }
        return false;
    }
}
