package MunkaKezeles.gipszarajanlat;

import java.awt.BasicStroke;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.FontMetrics;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.Insets;
import java.awt.RenderingHints;
import java.awt.event.ActionEvent;
import java.awt.event.KeyEvent;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import javax.swing.AbstractAction;
import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.KeyStroke;
import javax.swing.border.EmptyBorder;

/**
 * A haszonkulcs görbe saját rajza, chart-könyvtár nélkül.
 * A pontok húzhatók; dupla kattintás üres területen pontot ad, a ponton töröl.
 */
public class GipszHaszonGorbePanel extends JPanel {

    private static final Color RACSVONAL = new Color(226, 226, 226);
    private static final Color TENGELY = new Color(90, 90, 90);
    private static final Color GORBE = new Color(36, 86, 140);
    private static final Color PONT = new Color(196, 112, 42);
    private static final Color KIJELTES = new Color(20, 60, 110);
    private static final int TALALAT = 12;

    private final List<GipszBeallitas.GorbePont> pontok = new ArrayList<>();
    private int kijelolt = -1;
    private int huzott = -1;
    private double xTengely = 10000;
    private double yTengely = 160;

    public GipszHaszonGorbePanel() {
        setOpaque(true);
        setBackground(Color.WHITE);
        setPreferredSize(new Dimension(460, 480));
        setMinimumSize(new Dimension(340, 300));
        setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createTitledBorder("Haszonkulcs görbe"),
                new EmptyBorder(4, 6, 6, 6)));
        setToolTipText("Húzd a pontot. Dupla kattintás üres területen: új pont. Dupla kattintás a ponton: törlés.");
        setFocusable(true);
        beallit(null);
        eger();
        billentyu();
    }

    /** A diagram és alatta a hozzáadó / törlő gombok. */
    public JComponent keret() {
        JPanel keret = new JPanel(new BorderLayout(0, 6));
        keret.setOpaque(false);
        keret.setBorder(new EmptyBorder(0, 8, 0, 0));
        keret.add(this, BorderLayout.CENTER);

        JLabel hint = new JLabel("Húzd a pontot. Dupla katt üresen: új pont. Dupla katt a ponton: törlés.");
        hint.setFont(hint.getFont().deriveFont(11f));

        JPanel gombok = new JPanel(new FlowLayout(FlowLayout.LEFT, 6, 0));
        gombok.setOpaque(false);
        JButton hozzaad = new JButton("Pont hozzáadása");
        hozzaad.addActionListener(e -> pontHozzaad());
        JButton torol = new JButton("Pont törlése");
        torol.addActionListener(e -> pontTorol());
        gombok.add(hozzaad);
        gombok.add(torol);

        JPanel lent = new JPanel(new BorderLayout(0, 4));
        lent.setOpaque(false);
        lent.add(hint, BorderLayout.NORTH);
        lent.add(gombok, BorderLayout.CENTER);
        keret.add(lent, BorderLayout.SOUTH);
        return keret;
    }

    /** Mentett szöveg, vagy az alap pontok, ha a mező üres. */
    public void beallit(String szoveg) {
        pontok.clear();
        for (GipszBeallitas.GorbePont pont : GipszBeallitas.ertelmezGorbe(szoveg)) {
            pontok.add(new GipszBeallitas.GorbePont(pont.ft, pont.szazalek));
        }
        kijelolt = -1;
        huzott = -1;
        tengelyIgazit();
        repaint();
    }

    /** A Mentés gomb ezt írja a gipsz_beallitas.haszon_gorbe mezőbe. */
    public String szoveg() {
        return GipszBeallitas.gorbeSzoveg(pontok);
    }

    public void pontHozzaad() {
        if (pontok.isEmpty()) {
            pontok.add(new GipszBeallitas.GorbePont(0, 110));
        } else if (kijelolt >= 0 && kijelolt < pontok.size() - 1) {
            GipszBeallitas.GorbePont a = pontok.get(kijelolt);
            GipszBeallitas.GorbePont b = pontok.get(kijelolt + 1);
            double ft = Math.round((a.ft + b.ft) / 20d) * 10d;
            double szazalek = Math.round((a.szazalek + b.szazalek) / 2d);
            if (ft <= a.ft) {
                ft = a.ft + 10;
            }
            pontok.add(new GipszBeallitas.GorbePont(ft, szazalek));
        } else {
            GipszBeallitas.GorbePont utolso = pontok.get(pontok.size() - 1);
            pontok.add(new GipszBeallitas.GorbePont(utolso.ft + 1000, utolso.szazalek));
        }
        GipszBeallitas.GorbePont uj = pontok.get(pontok.size() - 1);
        rendez(uj);
        kijelolt = pontok.indexOf(uj);
        tengelyIgazit();
        repaint();
        requestFocusInWindow();
    }

    public void pontTorol() {
        if (pontok.size() <= 1) {
            return;
        }
        if (kijelolt < 0 || kijelolt >= pontok.size()) {
            kijelolt = pontok.size() - 1;
        }
        pontok.remove(kijelolt);
        if (kijelolt >= pontok.size()) {
            kijelolt = pontok.size() - 1;
        }
        tengelyIgazit();
        repaint();
        requestFocusInWindow();
    }

    private void eger() {
        MouseAdapter eger = new MouseAdapter() {
            @Override
            public void mousePressed(MouseEvent e) {
                requestFocusInWindow();
                if (e.getButton() != MouseEvent.BUTTON1) {
                    return;
                }
                int talalat = pontTalalat(e.getX(), e.getY());
                kijelolt = talalat;
                huzott = talalat;
                repaint();
            }

            @Override
            public void mouseDragged(MouseEvent e) {
                if (huzott < 0 || huzott >= pontok.size()) {
                    return;
                }
                mozgat(pontok.get(huzott), e.getX(), e.getY());
                setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
            }

            @Override
            public void mouseReleased(MouseEvent e) {
                if (huzott >= 0) {
                    huzott = -1;
                    tengelyIgazit();
                    repaint();
                }
                kurzor(e.getX(), e.getY());
            }

            @Override
            public void mouseClicked(MouseEvent e) {
                if (e.getButton() != MouseEvent.BUTTON1 || e.getClickCount() != 2) {
                    return;
                }
                int talalat = pontTalalat(e.getX(), e.getY());
                if (talalat >= 0) {
                    kijelolt = talalat;
                    pontTorol();
                    return;
                }
                if (plotonBelul(e.getX(), e.getY())) {
                    pontIde(e.getX(), e.getY());
                }
            }

            @Override
            public void mouseMoved(MouseEvent e) {
                kurzor(e.getX(), e.getY());
            }
        };
        addMouseListener(eger);
        addMouseMotionListener(eger);
    }

    private void billentyu() {
        getInputMap(WHEN_FOCUSED).put(KeyStroke.getKeyStroke(KeyEvent.VK_DELETE, 0), "pontTorol");
        getInputMap(WHEN_FOCUSED).put(KeyStroke.getKeyStroke(KeyEvent.VK_BACK_SPACE, 0), "pontTorol");
        getActionMap().put("pontTorol", new AbstractAction() {
            @Override
            public void actionPerformed(ActionEvent e) {
                pontTorol();
            }
        });
    }

    private void pontIde(int mx, int my) {
        double ft = Math.max(0, Math.round(xAdat(mx) / 10d) * 10d);
        double szazalek = Math.max(0, Math.min(yTengely, Math.round(yAdat(my))));
        GipszBeallitas.GorbePont uj = new GipszBeallitas.GorbePont(ft, szazalek);
        pontok.add(uj);
        rendez(uj);
        kijelolt = pontok.indexOf(uj);
        tengelyIgazit();
        repaint();
    }

    private void mozgat(GipszBeallitas.GorbePont pont, int mx, int my) {
        double ft = Math.round(xAdat(mx) / 10d) * 10d;
        double szazalek = Math.round(yAdat(my));
        if (ft < 0) {
            ft = 0;
        }
        if (ft > xTengely) {
            ft = Math.round(xTengely / 10d) * 10d;
        }
        if (szazalek < 0) {
            szazalek = 0;
        }
        if (szazalek > yTengely) {
            szazalek = Math.round(yTengely);
        }
        pont.ft = ft;
        pont.szazalek = szazalek;
        rendez(pont);
        huzott = pontok.indexOf(pont);
        kijelolt = huzott;
        repaint();
    }

    /** X szerint rendez, és a húzott pontot 10 Ft-tal eltolja, ha egy másikra esik. */
    private void rendez(GipszBeallitas.GorbePont mozgatott) {
        for (int k = 0; k < pontok.size(); k++) {
            pontok.sort(Comparator.comparingDouble(pont -> pont.ft));
            boolean utkozott = false;
            for (int i = 1; i < pontok.size(); i++) {
                GipszBeallitas.GorbePont bal = pontok.get(i - 1);
                GipszBeallitas.GorbePont jobb = pontok.get(i);
                if (jobb.ft > bal.ft) {
                    continue;
                }
                GipszBeallitas.GorbePont tolando = mozgatott == bal ? bal : jobb;
                tolando.ft = (mozgatott == bal ? jobb.ft : bal.ft) + (mozgatott == bal ? -10 : 10);
                if (tolando.ft < 0) {
                    tolando.ft = (mozgatott == bal ? jobb.ft : bal.ft) + 10;
                }
                utkozott = true;
            }
            if (!utkozott) {
                return;
            }
        }
    }

    private void tengelyIgazit() {
        double xmax = 10000;
        double ymax = 160;
        for (GipszBeallitas.GorbePont pont : pontok) {
            xmax = Math.max(xmax, pont.ft * 1.12);
            ymax = Math.max(ymax, pont.szazalek * 1.2);
        }
        xTengely = xmax;
        yTengely = ymax;
    }

    private void kurzor(int x, int y) {
        if (pontTalalat(x, y) >= 0) {
            setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        } else {
            setCursor(Cursor.getDefaultCursor());
        }
    }

    @Override
    protected void paintComponent(Graphics g) {
        super.paintComponent(g);
        Graphics2D g2 = (Graphics2D) g.create();
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
        int bal = plotBal();
        int jobb = plotJobb();
        int felso = plotFelso();
        int also = plotAlso();
        if (jobb - bal < 20 || also - felso < 20) {
            g2.dispose();
            return;
        }

        g2.setColor(new Color(250, 251, 252));
        g2.fillRect(bal, felso, jobb - bal, also - felso);

        g2.setColor(RACSVONAL);
        g2.setStroke(new BasicStroke(1f));
        double xLepes = lepes(xTengely);
        for (double x = 0; x <= xTengely + xLepes * 0.01; x += xLepes) {
            int px = xPixel(x);
            if (px < bal || px > jobb) {
                continue;
            }
            g2.drawLine(px, felso, px, also);
        }
        double yLepes = lepes(yTengely);
        for (double y = 0; y <= yTengely + yLepes * 0.01; y += yLepes) {
            int py = yPixel(y);
            if (py < felso || py > also) {
                continue;
            }
            g2.drawLine(bal, py, jobb, py);
        }

        g2.setColor(TENGELY);
        g2.drawRect(bal, felso, jobb - bal, also - felso);
        g2.setFont(getFont().deriveFont(11f));
        FontMetrics fm = g2.getFontMetrics();
        for (double x = 0; x <= xTengely + xLepes * 0.01; x += xLepes) {
            int px = xPixel(x);
            if (px < bal || px > jobb) {
                continue;
            }
            String szoveg = GipszArajanlatAblak.szam(x);
            int w = fm.stringWidth(szoveg);
            int cx = Math.max(bal, Math.min(jobb - w, px - w / 2));
            g2.drawString(szoveg, cx, also + fm.getAscent() + 2);
        }
        for (double y = 0; y <= yTengely + yLepes * 0.01; y += yLepes) {
            int py = yPixel(y);
            if (py < felso || py > also) {
                continue;
            }
            String szoveg = GipszArajanlatAblak.szam(y);
            int w = fm.stringWidth(szoveg);
            g2.drawString(szoveg, bal - w - 6, py + fm.getAscent() / 2 - 1);
        }
        String xCim = "Anyag egységár (Ft)";
        int cimX = bal + Math.max(0, (jobb - bal - fm.stringWidth(xCim)) / 2);
        g2.drawString(xCim, cimX, Math.min(getHeight() - 4, also + fm.getAscent() * 2 + 6));

        if (!pontok.isEmpty()) {
            g2.setColor(GORBE);
            g2.setStroke(new BasicStroke(2.2f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
            int elsoX = xPixel(pontok.get(0).ft);
            int elsoY = yPixel(pontok.get(0).szazalek);
            g2.drawLine(bal, elsoY, elsoX, elsoY);
            for (int i = 0; i < pontok.size() - 1; i++) {
                GipszBeallitas.GorbePont a = pontok.get(i);
                GipszBeallitas.GorbePont b = pontok.get(i + 1);
                g2.drawLine(xPixel(a.ft), yPixel(a.szazalek), xPixel(b.ft), yPixel(b.szazalek));
            }
            GipszBeallitas.GorbePont utolso = pontok.get(pontok.size() - 1);
            g2.drawLine(xPixel(utolso.ft), yPixel(utolso.szazalek), jobb, yPixel(utolso.szazalek));
        }

        for (int i = 0; i < pontok.size(); i++) {
            GipszBeallitas.GorbePont pont = pontok.get(i);
            int px = xPixel(pont.ft);
            int py = yPixel(pont.szazalek);
            int r = i == kijelolt ? 7 : 5;
            g2.setColor(Color.WHITE);
            g2.fillOval(px - r - 1, py - r - 1, (r + 1) * 2, (r + 1) * 2);
            g2.setColor(i == kijelolt ? KIJELTES : PONT);
            g2.fillOval(px - r, py - r, r * 2, r * 2);
            String cimke = GipszArajanlatAblak.szam(pont.szazalek) + "%";
            int w = fm.stringWidth(cimke);
            int cx = Math.max(bal, Math.min(jobb - w, px - w / 2));
            int cy = py - r - 4;
            if (cy - fm.getAscent() < felso) {
                cy = py + r + fm.getAscent() + 2;
            }
            g2.setColor(TENGELY);
            g2.drawString(cimke, cx, cy);
        }

        g2.setColor(KIJELTES);
        g2.drawString(allapotSzoveg(), bal, Math.max(fm.getAscent(), getInsets().top + fm.getAscent() - 2));
        g2.dispose();
    }

    private String allapotSzoveg() {
        if (kijelolt >= 0 && kijelolt < pontok.size()) {
            GipszBeallitas.GorbePont pont = pontok.get(kijelolt);
            return GipszArajanlatAblak.szam(pont.ft) + " Ft → " + GipszArajanlatAblak.szam(pont.szazalek) + "%";
        }
        if (pontok.isEmpty()) {
            return "";
        }
        GipszBeallitas.GorbePont elso = pontok.get(0);
        GipszBeallitas.GorbePont utolso = pontok.get(pontok.size() - 1);
        return "Elején " + GipszArajanlatAblak.szam(elso.szazalek) + "%, "
                + GipszArajanlatAblak.szam(utolso.ft) + " Ft fölött "
                + GipszArajanlatAblak.szam(utolso.szazalek) + "%";
    }

    private int pontTalalat(int mx, int my) {
        int talalat = -1;
        int legjobb = TALALAT * TALALAT;
        for (int i = 0; i < pontok.size(); i++) {
            int dx = mx - xPixel(pontok.get(i).ft);
            int dy = my - yPixel(pontok.get(i).szazalek);
            int tav = dx * dx + dy * dy;
            if (tav <= legjobb) {
                legjobb = tav;
                talalat = i;
            }
        }
        return talalat;
    }

    private boolean plotonBelul(int x, int y) {
        return x >= plotBal() && x <= plotJobb() && y >= plotFelso() && y <= plotAlso();
    }

    private int plotBal() {
        return belso().left + 46;
    }

    private int plotJobb() {
        return getWidth() - belso().right - 12;
    }

    private int plotFelso() {
        return belso().top + 16;
    }

    private int plotAlso() {
        return getHeight() - belso().bottom - 34;
    }

    private Insets belso() {
        Insets in = getInsets();
        return in == null ? new Insets(0, 0, 0, 0) : in;
    }

    private int xPixel(double ft) {
        double w = Math.max(1, plotJobb() - plotBal());
        double arany = xTengely <= 0d ? 0d : ft / xTengely;
        return plotBal() + (int) Math.round(arany * w);
    }

    private int yPixel(double szazalek) {
        double h = Math.max(1, plotAlso() - plotFelso());
        double arany = yTengely <= 0d ? 0d : szazalek / yTengely;
        return plotAlso() - (int) Math.round(arany * h);
    }

    private double xAdat(int px) {
        double w = Math.max(1, plotJobb() - plotBal());
        return (px - plotBal()) / w * xTengely;
    }

    private double yAdat(int py) {
        double h = Math.max(1, plotAlso() - plotFelso());
        return (plotAlso() - py) / h * yTengely;
    }

    private static double lepes(double max) {
        if (!(max > 0d) || Double.isNaN(max) || Double.isInfinite(max)) {
            return 1d;
        }
        double nyers = max / 5d;
        double alap = Math.pow(10, Math.floor(Math.log10(nyers)));
        if (!(alap > 0d) || Double.isInfinite(alap)) {
            return 1d;
        }
        double szorzo = nyers / alap;
        double szep;
        if (szorzo <= 1d) {
            szep = 1d;
        } else if (szorzo <= 2d) {
            szep = 2d;
        } else if (szorzo <= 5d) {
            szep = 5d;
        } else {
            szep = 10d;
        }
        return szep * alap;
    }
}
