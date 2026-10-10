package RajzKezeles;

import FoSzal.Funkciok;
import FoSzal.KezeloFelulet;
import FoSzal.Mysql;
import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Component;
import java.awt.Graphics2D;
import java.awt.GridLayout;
import java.awt.RenderingHints;
import java.awt.Stroke;
import java.awt.image.BufferedImage;
import javax.swing.ImageIcon;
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

    /** Falnézet előnézet-ikon: DB ikon, ha van; különben rajzolt panel-szimbólum. */
    public static ImageIcon elonezetIkon(KezeloFelulet fo) {
        if (fo != null && fo.mysql != null) {
            ensureSchema(fo.mysql);
            String ikonAdat = fo.mysql.Leker("eszkozok", "ikon",
                    "WHERE nev='" + ESZKOZ_NEV.replace("'", "''") + "'");
            if (ikonAdat != null && !ikonAdat.isBlank() && !"null".equalsIgnoreCase(ikonAdat)) {
                String ikonPath = ikonAdat;
                if (ikonAdat.startsWith("file:")) {
                    ikonPath = ikonAdat.substring(5);
                } else if (!(ikonAdat.contains("\\") || ikonAdat.contains("/"))) {
                    String base = fo.one_drive == null ? "" : fo.one_drive.trim();
                    if ("Nincs".equalsIgnoreCase(base)) {
                        base = "";
                    }
                    if (!base.isEmpty() && !base.endsWith("\\") && !base.endsWith("/")) {
                        base = base + "\\";
                    }
                    ikonPath = base + "Kepek\\Villamos_icon\\" + ikonAdat + ".png";
                }
                ImageIcon ic = new ImageIcon(ikonPath);
                if (ic.getIconWidth() > 0) {
                    return ic;
                }
            }
        }
        BufferedImage img = new BufferedImage(48, 56, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = img.createGraphics();
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        rajzolSzinkronJelolo(g, 24, 28, 40, new Color(40, 46, 58));
        g.dispose();
        return new ImageIcon(img);
    }

    public static void ensureSchema(Mysql mysql) {
        if (mysql != null) {
            mysql.ensureRajzSzekrenySchema();
            mysql.ensureSzekrenyEszkozSeed();
        }
    }

    /**
     * Ha még nincs szekrény-rajz az ikonhoz, létrehozza.
     * {@code parent != null}: sor × modul párbeszéd (lakáselosztó beállítás).
     * {@code parent == null}: csendes alap (2×12) — kerülendő a varázslóban.
     * @return szekrény {@code rajzok.id}, vagy 0 hiba / megszakítás esetén
     */
    public static int biztositsSzekrenyRajz(Mysql mysql, int alaprajzId, int szekrenyElemId, String eszkozNev) {
        return biztositsSzekrenyRajz(mysql, alaprajzId, szekrenyElemId, eszkozNev, null);
    }

    public static int biztositsSzekrenyRajz(Mysql mysql, int alaprajzId, int szekrenyElemId,
            String eszkozNev, Component parent) {
        if (mysql == null || alaprajzId <= 0 || szekrenyElemId <= 0) {
            return 0;
        }
        ensureSchema(mysql);
        int rajzId = findSzekrenyRajzId(mysql, szekrenyElemId);
        if (rajzId > 0) {
            return rajzId;
        }
        int modulAlap = alapModulPerSorEszkozbol(mysql, eszkozNev);
        int sor;
        int modulPerSor;
        if (parent != null) {
            int[] meret = kerdezMeret(parent, modulAlap);
            if (meret == null) {
                return 0;
            }
            sor = meret[0];
            modulPerSor = meret[1];
        } else {
            sor = 2;
            modulPerSor = Math.max(12, modulAlap);
        }
        return mysql.UjSzekrenyRajz(alaprajzId, szekrenyElemId, sor, modulPerSor);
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
            int alapModul = alapModulPerSorEszkozbol(mysql, eszkozNev);
            int[] meret = kerdezMeret(alaprajzAblak, alapModul);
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

    private static int alapModulPerSorEszkozbol(Mysql mysql, String eszkozNev) {
        if (mysql == null || eszkozNev == null || eszkozNev.isBlank()) {
            return 12;
        }
        mysql.ensureEszkozModulSzelesseg();
        String mod = mysql.Leker("eszkozok", "modul_szelesseg",
                "WHERE nev='" + eszkozNev.replace("'", "''") + "'");
        int m = Funkciok.SzovegSzamma(mod);
        return m > 0 ? m : 12;
    }

    /** Sor × modul bekérő párbeszéd. {@code null}, ha megszakítva. */
    static int[] kerdezMeret(Component parent) {
        return kerdezMeret(parent, 12);
    }

    static int[] kerdezMeret(Component parent, int alapModulPerSor) {
        int modulAlap = Math.max(1, Math.min(48, alapModulPerSor));
        JSpinner sorSp = new JSpinner(new SpinnerNumberModel(2, 1, 12, 1));
        JSpinner modulSp = new JSpinner(new SpinnerNumberModel(modulAlap, 1, 48, 1));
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

    /** Alaprajzi falnézet-szinkron jelölő: villamos szekrény rajzjel (központ + méret px). */
    public static void rajzolSzinkronJelolo(Graphics2D g2d, int kozepX, int kozepY, int meretPx, Color ker) {
        if (g2d == null || meretPx < 8) {
            return;
        }
        Color szin = ker != null ? ker : new Color(40, 46, 58);
        int sw = meretPx;
        int sh = Math.max(meretPx, (int) Math.round(meretPx * 1.15));
        int sx = kozepX - sw / 2;
        int sy = kozepY - sh / 2;
        Stroke ps = g2d.getStroke();
        Color pc = g2d.getColor();
        g2d.setColor(new Color(238, 240, 245));
        g2d.fillRoundRect(sx, sy, sw, sh, 7, 7);
        g2d.setColor(szin);
        g2d.setStroke(new BasicStroke(Math.max(1.6f, sw / 40f)));
        g2d.drawRoundRect(sx, sy, sw, sh, 7, 7);
        int fej = Math.max(6, sh / 5);
        g2d.fillRect(sx, sy, sw, fej);
        int margo = Math.max(2, sw / 12);
        int innerTop = sy + fej + Math.max(2, sh / 12);
        int innerBot = sy + sh - Math.max(2, sh / 12);
        int rows = 2;
        int rowGap = Math.max(4, (innerBot - innerTop) / rows);
        g2d.setStroke(new BasicStroke(1f));
        for (int rI = 0; rI < rows; rI++) {
            int ry = innerTop + rI * rowGap + rowGap / 2;
            g2d.drawLine(sx + margo, ry, sx + sw - margo, ry);
            int teeth = Math.max(3, sw / 12);
            int span = Math.max(1, sw - 2 * margo);
            for (int t = 0; t < teeth; t++) {
                int tx = sx + margo + (teeth <= 1 ? 0 : t * span / (teeth - 1));
                int th = Math.max(3, rowGap / 2);
                g2d.fillRect(Math.max(sx, tx - 1), ry - th / 2, 2, th);
            }
        }
        g2d.setStroke(ps);
        g2d.setColor(pc);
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
