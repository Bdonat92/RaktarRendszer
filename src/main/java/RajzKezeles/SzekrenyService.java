package RajzKezeles;

import FoSzal.Funkciok;
import FoSzal.KezeloFelulet;
import FoSzal.Mysql;
import java.awt.Component;
import java.awt.GridLayout;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JSpinner;
import javax.swing.SpinnerNumberModel;

/**
 * Villamos szekrény (lakáselosztó) rajzok létrehozása / megnyitása. A szekrény egy alaprajzi
 * ikonhoz kötődik ({@code rajzok.szekreny_elem_id}); maga a szerkesztő a {@link SzekrenyTervezo}.
 */
public final class SzekrenyService {

    /** A szekrény-ikon {@code rajzelem.ertek} jelölője – ez alapján rajzol a vászon egyedi rajzjelet. */
    public static final String IKON_MARKER = "SZEKRENY_IKON";
    /** A szekrény-lerakó eszköz neve (seed). */
    public static final String ESZKOZ_NEV = "Villamos szekrény (lakáselosztó)";

    private SzekrenyService() {
    }

    /** Igaz, ha a tipus-4 rajzelem egy villamos szekrény ikonja (új jelölő vagy a régi eszköznév alapján). */
    public static boolean isSzekrenyIkon(String nev, String ertek) {
        if (ertek != null && ertek.trim().startsWith(IKON_MARKER)) {
            return true;
        }
        return nev != null && nev.trim().equalsIgnoreCase(ESZKOZ_NEV);
    }

    public static void ensureSchema(Mysql mysql) {
        if (mysql != null) {
            mysql.ensureRajzSzekrenySchema();
            mysql.ensureSzekrenyEszkozSeed();
        }
    }

    /** Az alaprajzi szekrény-ikonhoz tartozó szekrény-nézet rajz id-ja (0, ha még nincs). */
    public static int findSzekrenyRajzId(Mysql mysql, int szekrenyElemId) {
        if (mysql == null || szekrenyElemId <= 0) {
            return 0;
        }
        ensureSchema(mysql);
        String id = mysql.Leker("rajzok", "id",
                "WHERE szekreny_elem_id='" + szekrenyElemId + "' AND szemlelet_tipus='"
                        + RajzSzemleletTipus.SZEKRENY + "' LIMIT 1");
        return Funkciok.SzovegSzamma(id);
    }

    /**
     * Lerakás vagy újranyitás: ha még nincs szekrény-nézet az ikonhoz, megkérdezi a sor- és
     * modulszámot, létrehozza a rajzot, majd megnyitja a szerkesztőt.
     */
    public static void openSzekrenyFromIcon(KezeloFelulet fo, Tervezo alaprajzAblak,
            int szekrenyElemId, String eszkozNev) {
        if (fo == null || alaprajzAblak == null || szekrenyElemId <= 0) {
            return;
        }
        Mysql mysql = fo.mysql;
        ensureSchema(mysql);

        // Falnézeten lerakva az alaprajz id a falnézet kontextből jön, alaprajzon a rajz id-ból.
        int alaprajzId;
        if (alaprajzAblak.isFalNezetMod() && alaprajzAblak.getFalNezetKontext() != null) {
            alaprajzId = alaprajzAblak.getFalNezetKontext().alaprajzRajzId();
        } else {
            alaprajzId = Funkciok.SzovegSzamma(alaprajzAblak.RajzId);
        }
        if (alaprajzId <= 0) {
            JOptionPane.showMessageDialog(alaprajzAblak,
                    "A szekrényhez előbb mentsd el az alaprajzot.",
                    "Szekrény", JOptionPane.WARNING_MESSAGE);
            return;
        }

        int rajzId = findSzekrenyRajzId(mysql, szekrenyElemId);
        int sor;
        int modulPerSor;
        if (rajzId > 0) {
            sor = Math.max(1, Funkciok.SzovegSzamma(
                    mysql.Leker("rajzok", "szekreny_sor", "WHERE id='" + rajzId + "'")));
            modulPerSor = Math.max(1, Funkciok.SzovegSzamma(
                    mysql.Leker("rajzok", "szekreny_modul_per_sor", "WHERE id='" + rajzId + "'")));
        } else {
            int[] meret = kerdezMeret(alaprajzAblak);
            if (meret == null) {
                return;
            }
            sor = meret[0];
            modulPerSor = meret[1];
            rajzId = mysql.UjSzekrenyRajz(alaprajzId, szekrenyElemId, sor, modulPerSor);
            if (rajzId <= 0) {
                JOptionPane.showMessageDialog(alaprajzAblak,
                        "A szekrény-rajz létrehozása nem sikerült.",
                        "Szekrény", JOptionPane.ERROR_MESSAGE);
                return;
            }
        }

        SzekrenyTervezo nyitott = keresNyitott(rajzId);
        if (nyitott != null) {
            if (KezeloFelulet.ValtoAblak != null) {
                KezeloFelulet.ValtoAblak.setSelectedComponent(nyitott);
            }
            return;
        }

        String cimNev = (eszkozNev == null || eszkozNev.isBlank()) ? "Elosztószekrény" : eszkozNev;
        String cim = cimNev + " (" + sor + " sor × " + modulPerSor + " modul)";
        SzekrenyKontext ctx = new SzekrenyKontext(alaprajzId, szekrenyElemId, rajzId, cim, sor, modulPerSor);
        new SzekrenyTervezo(fo, ctx);
    }

    /** Sor × modul bekérő párbeszéd. {@code null}, ha megszakítva. */
    static int[] kerdezMeret(Component parent) {
        JSpinner sorSp = new JSpinner(new SpinnerNumberModel(2, 1, 12, 1));
        JSpinner modulSp = new JSpinner(new SpinnerNumberModel(12, 1, 48, 1));
        JPanel p = new JPanel(new GridLayout(2, 2, 6, 6));
        p.add(new JLabel("Sorok száma:"));
        p.add(sorSp);
        p.add(new JLabel("Férőhely / sor (modul):"));
        p.add(modulSp);
        int r = JOptionPane.showConfirmDialog(parent, p, "Szekrény mérete",
                JOptionPane.OK_CANCEL_OPTION, JOptionPane.QUESTION_MESSAGE);
        if (r != JOptionPane.OK_OPTION) {
            return null;
        }
        return new int[]{(Integer) sorSp.getValue(), (Integer) modulSp.getValue()};
    }

    static SzekrenyTervezo keresNyitott(int rajzId) {
        if (KezeloFelulet.ValtoAblak == null || rajzId <= 0) {
            return null;
        }
        for (int i = 0; i < KezeloFelulet.ValtoAblak.getTabCount(); i++) {
            Component c = KezeloFelulet.ValtoAblak.getComponentAt(i);
            if (c instanceof SzekrenyTervezo st && st.getSzekrenyRajzId() == rajzId) {
                return st;
            }
        }
        return null;
    }
}
