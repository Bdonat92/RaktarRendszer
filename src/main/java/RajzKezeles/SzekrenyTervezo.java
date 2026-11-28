package RajzKezeles;

import FoSzal.Funkciok;
import FoSzal.KezeloFelulet;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.Image;
import java.awt.RenderingHints;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.DefaultListModel;
import javax.swing.ImageIcon;
import javax.swing.JButton;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JList;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JSplitPane;
import javax.swing.JToggleButton;
import javax.swing.ListSelectionModel;

/**
 * Villamos szekrény (lakáselosztó) szerkesztő. Önálló nézet (szemlelet_tipus = SZEKRENY):
 * sor × modul rács, amelyre az "Elosztószekrény" kategóriájú eszközök (kismegszakító, FI-relé,
 * főkapcsoló, stb.) rakhatók. A kismegszakítókhoz az alaprajzi szerelvények áramkörként
 * rendelhetők (kattintásos hozzárendelés – {@link AramkorService}).
 */
public class SzekrenyTervezo extends javax.swing.JInternalFrame {

    private final KezeloFelulet FoAblak;
    private final SzekrenyKontext kontext;
    private final int szekrenyRajzId;
    private final int alaprajzId;
    private final int szekrenyElemId;
    private final int sorDb;
    private final int modulPerSor;

    private final List<SzekrenyEszkoz> elemek = new ArrayList<>();
    private final List<KonyvtarEszkoz> konyvtar = new ArrayList<>();
    private final Map<String, ImageIcon> ikonCache = new HashMap<>();

    private SzekrenyEszkoz kivalasztott = null;
    private KonyvtarEszkoz lerakando = null;

    private Vaszon vaszon;
    private JList<KonyvtarEszkoz> palettaLista;
    private JLabel statusLabel;
    private JLabel korCimLabel;
    private JToggleButton hozzarendelGomb;
    private DefaultListModel<AramkorFaBejegyzes> korTagModel;
    private JList<AramkorFaBejegyzes> korTagLista;
    private JButton korTagTorolGomb;
    private javax.swing.JTextField korNevMezo;
    private javax.swing.JSpinner korSorszamMezo;
    private JButton korNevMentGomb;
    private javax.swing.JSpinner modulSzelessegMezo;
    private JButton modulSzelessegMentGomb;

    public SzekrenyTervezo(KezeloFelulet fo, SzekrenyKontext k) {
        this.FoAblak = fo;
        this.kontext = k;
        this.szekrenyRajzId = k.szekrenyRajzId();
        this.alaprajzId = k.alaprajzRajzId();
        this.szekrenyElemId = k.szekrenyElemId();
        this.sorDb = Math.max(1, k.sor());
        this.modulPerSor = Math.max(1, k.modulPerSor());
        if (fo != null && fo.mysql != null) {
            fo.mysql.ensureSzekrenyEszkozSeed();
        }
        epitUI();
        betoltKonyvtar();
        betoltElemek();
        beillTab();
    }

    public int getSzekrenyRajzId() {
        return szekrenyRajzId;
    }

    /** Külső beszúrás (pl. helyiség-varázsló kismegszakító) után újratölti a rácsot. */
    public void frissitElemekKulsoleg() {
        betoltElemek();
        setStatus("Elemek frissítve.");
    }

    public static void frissitNyitottHaVan(int szekrenyRajzId) {
        SzekrenyTervezo nyitott = SzekrenyService.keresNyitott(szekrenyRajzId);
        if (nyitott != null) {
            nyitott.frissitElemekKulsoleg();
        }
    }

    // ---------------------------------------------------------------- UI

    private void epitUI() {
        setClosable(true);
        setMaximizable(true);
        setResizable(true);
        setIconifiable(true);
        setTitle(kontext.cim() == null || kontext.cim().isBlank()
                ? ("Szekrény – " + sorDb + " sor × " + modulPerSor + " modul")
                : kontext.cim());
        setSize(1000, 620);

        getContentPane().setLayout(new BorderLayout());

        // Bal: paletta
        palettaLista = new JList<>();
        palettaLista.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        palettaLista.addListSelectionListener(e -> {
            if (!e.getValueIsAdjusting()) {
                lerakando = palettaLista.getSelectedValue();
                if (lerakando != null) {
                    setStatus("Lerakás: " + lerakando.nev + " (" + lerakando.modulSzelesseg
                            + " TE). Kattints a rácsra. Kijelöléshez: 'Kijelölő mód'.");
                }
            }
        });
        JButton kijelolGomb = new JButton("Kijelölő mód");
        kijelolGomb.addActionListener(e -> {
            palettaLista.clearSelection();
            lerakando = null;
            setStatus("Kijelölő mód: kattints egy eszközre a rácson.");
        });
        JPanel balPanel = new JPanel(new BorderLayout());
        balPanel.setBorder(BorderFactory.createTitledBorder("Szekrény eszközök"));
        balPanel.add(new JScrollPane(palettaLista), BorderLayout.CENTER);
        balPanel.add(kijelolGomb, BorderLayout.SOUTH);
        balPanel.setPreferredSize(new Dimension(230, 100));

        // Közép: rács vászon
        vaszon = new Vaszon();
        JScrollPane vaszonScroll = new JScrollPane(vaszon);

        // Jobb: áramkör panel
        JPanel jobbPanel = epitAramkorPanel();

        JSplitPane jobbSplit = new JSplitPane(JSplitPane.HORIZONTAL_SPLIT, vaszonScroll, jobbPanel);
        jobbSplit.setResizeWeight(0.72);
        JSplitPane balSplit = new JSplitPane(JSplitPane.HORIZONTAL_SPLIT, balPanel, jobbSplit);
        balSplit.setResizeWeight(0.0);
        getContentPane().add(balSplit, BorderLayout.CENTER);

        // Alsó: státusz + eszköztár
        statusLabel = new JLabel("Válassz egy eszközt balról és kattints a rácsra a lerakáshoz.");
        statusLabel.setBorder(BorderFactory.createEmptyBorder(4, 8, 4, 8));
        JButton torolGomb = new JButton("Kijelölt törlése");
        torolGomb.addActionListener(e -> torolKivalasztott());
        JButton bezarGomb = new JButton("Bezár");
        bezarGomb.addActionListener(e -> bezar());
        JPanel also = new JPanel(new BorderLayout());
        JPanel gombok = new JPanel();
        gombok.add(torolGomb);
        gombok.add(bezarGomb);
        also.add(statusLabel, BorderLayout.CENTER);
        also.add(gombok, BorderLayout.EAST);
        getContentPane().add(also, BorderLayout.SOUTH);
    }

    private JPanel epitAramkorPanel() {
        JPanel p = new JPanel();
        p.setLayout(new BoxLayout(p, BoxLayout.Y_AXIS));
        p.setBorder(BorderFactory.createTitledBorder("Áramkör"));
        p.setPreferredSize(new Dimension(250, 100));

        korCimLabel = new JLabel("Nincs kijelölt eszköz.");
        korCimLabel.setAlignmentX(JComponent.LEFT_ALIGNMENT);

        JPanel modulPanel = new JPanel(new java.awt.BorderLayout(4, 0));
        modulPanel.setAlignmentX(JComponent.LEFT_ALIGNMENT);
        modulPanel.setBorder(BorderFactory.createTitledBorder("Modulfoglalás (TE)"));
        modulSzelessegMezo = new javax.swing.JSpinner(
                new javax.swing.SpinnerNumberModel(1, 1, modulPerSor, 1));
        modulSzelessegMezo.setToolTipText("Hány modulhelyet (TE) foglal a kijelölt eszköz a szekrényben");
        modulSzelessegMentGomb = new JButton("Mentés");
        modulSzelessegMentGomb.setEnabled(false);
        modulSzelessegMentGomb.addActionListener(e -> mentModulSzelesseg());
        modulPanel.add(modulSzelessegMezo, java.awt.BorderLayout.CENTER);
        modulPanel.add(modulSzelessegMentGomb, java.awt.BorderLayout.EAST);

        // Áramkör neve + sorszám (pl. "Szoba" / 3 → "Szoba 3. kismegszakító")
        korNevMezo = new javax.swing.JTextField();
        korNevMezo.setToolTipText("Áramkör / kismegszakító neve (pl. Szoba, Konyha, Vizesblokk)");
        korSorszamMezo = new javax.swing.JSpinner(new javax.swing.SpinnerNumberModel(1, 1, 99, 1));
        korNevMentGomb = new JButton("Név mentése");
        korNevMentGomb.addActionListener(e -> mentKorNev());
        JPanel nevPanel = new JPanel(new java.awt.BorderLayout(4, 0));
        nevPanel.setAlignmentX(JComponent.LEFT_ALIGNMENT);
        nevPanel.setBorder(BorderFactory.createTitledBorder("Áramkör neve / sorszáma"));
        nevPanel.add(korNevMezo, BorderLayout.CENTER);
        nevPanel.add(korSorszamMezo, BorderLayout.EAST);
        JPanel nevSor = new JPanel(new BorderLayout());
        nevSor.setAlignmentX(JComponent.LEFT_ALIGNMENT);
        nevSor.add(nevPanel, BorderLayout.CENTER);
        nevSor.add(korNevMentGomb, BorderLayout.SOUTH);

        hozzarendelGomb = new JToggleButton("Áramkörhöz rendelés");
        hozzarendelGomb.setAlignmentX(JComponent.LEFT_ALIGNMENT);
        hozzarendelGomb.setEnabled(false);
        hozzarendelGomb.addActionListener(e -> valtHozzarendeles());

        korTagModel = new DefaultListModel<>();
        korTagLista = new JList<>(korTagModel);
        korTagLista.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        JScrollPane tagScroll = new JScrollPane(korTagLista);
        tagScroll.setAlignmentX(JComponent.LEFT_ALIGNMENT);
        tagScroll.setBorder(BorderFactory.createTitledBorder("Tápált szerelvények"));

        korTagTorolGomb = new JButton("Kijelölt tag eltávolítása");
        korTagTorolGomb.setAlignmentX(JComponent.LEFT_ALIGNMENT);
        korTagTorolGomb.setEnabled(false);
        korTagTorolGomb.addActionListener(e -> tagEltavolit());

        JLabel sugo = new JLabel("<html><i>Kattints az 'Áramkörhöz rendelés' gombra, majd "
                + "az alaprajzon a szerelvényekre. Újra kattintva leveszed.</i></html>");
        sugo.setAlignmentX(JComponent.LEFT_ALIGNMENT);

        p.add(korCimLabel);
        p.add(Box.createVerticalStrut(6));
        p.add(modulPanel);
        p.add(Box.createVerticalStrut(6));
        p.add(nevSor);
        p.add(Box.createVerticalStrut(6));
        p.add(hozzarendelGomb);
        p.add(Box.createVerticalStrut(6));
        p.add(tagScroll);
        p.add(Box.createVerticalStrut(4));
        p.add(korTagTorolGomb);
        p.add(Box.createVerticalStrut(6));
        p.add(sugo);
        return p;
    }

    private void beillTab() {
        try {
            KezeloFelulet.mdIFrameKeretEltuntetTabhoz(this);
        } catch (Throwable ignore) {
        }
        if (FoAblak != null && KezeloFelulet.ValtoAblak != null) {
            if (KezeloFelulet.ValtoAblak.getTabCount() == 0) {
                KezeloFelulet.ValtoAblak.setVisible(true);
            }
            KezeloFelulet.ValtoAblak.addTab(getTitle(), this);
            int idx = KezeloFelulet.ValtoAblak.getTabCount() - 1;
            KezeloFelulet.ValtoAblak.setSelectedIndex(idx);
            telepitBezaroFul(idx);
            FoAblak.repaint();
        }
        setVisible(true);
    }

    /** Tab fül cím + bezáró (✕) gombbal, hogy a szekrény ablak a megszokott módon zárható legyen. */
    private void telepitBezaroFul(int idx) {
        try {
            JPanel ful = new JPanel(new java.awt.FlowLayout(java.awt.FlowLayout.LEFT, 4, 0));
            ful.setOpaque(false);
            JLabel cim = new JLabel(getTitle());
            JButton x = new JButton("✕");
            x.setMargin(new java.awt.Insets(0, 4, 0, 4));
            x.setFocusable(false);
            x.setToolTipText("Szekrény ablak bezárása");
            x.addActionListener(e -> bezar());
            ful.add(cim);
            ful.add(x);
            KezeloFelulet.ValtoAblak.setTabComponentAt(idx, ful);
        } catch (Exception ignore) {
        }
    }

    private void bezar() {
        if (AramkorService.isHozzarendelesAktiv()) {
            AramkorService.leallit();
        }
        if (KezeloFelulet.ValtoAblak != null) {
            int idx = KezeloFelulet.ValtoAblak.indexOfComponent(this);
            if (idx >= 0) {
                KezeloFelulet.ValtoAblak.removeTabAt(idx);
            }
        }
        try {
            setClosed(true);
        } catch (Exception ignore) {
        }
        dispose();
    }

    private void setStatus(String s) {
        if (statusLabel != null) {
            statusLabel.setText(s);
        }
    }

    // ---------------------------------------------------------------- adat

    private void betoltKonyvtar() {
        konyvtar.clear();
        if (FoAblak == null || FoAblak.mysql == null) {
            return;
        }
        List<Map<String, Object>> sorok = FoAblak.mysql.lekerAdatok("eszkozok",
                java.util.Arrays.asList("id", "nev", "modul_szelesseg", "ikon"),
                "WHERE kategoria='Villanyszerelés / Elosztószekrény' ORDER BY modul_szelesseg DESC, nev");
        for (Map<String, Object> r : sorok) {
            int id = Funkciok.SzovegSzamma(String.valueOf(r.get("id")));
            String nev = r.get("nev") == null ? "" : String.valueOf(r.get("nev"));
            int mod = Funkciok.SzovegSzamma(String.valueOf(r.get("modul_szelesseg")));
            String ikon = r.get("ikon") == null ? "" : String.valueOf(r.get("ikon"));
            if (mod <= 0) {
                continue; // a "doboz" maga nem rakható a rácsra
            }
            konyvtar.add(new KonyvtarEszkoz(id, nev, mod, ikon));
        }
        DefaultListModel<KonyvtarEszkoz> model = new DefaultListModel<>();
        for (KonyvtarEszkoz ke : konyvtar) {
            model.addElement(ke);
        }
        palettaLista.setModel(model);
    }

    private void betoltElemek() {
        elemek.clear();
        if (FoAblak == null || FoAblak.mysql == null || szekrenyRajzId <= 0) {
            return;
        }
        List<Map<String, Object>> sorok = FoAblak.mysql.lekerAdatok("rajzelem",
                java.util.Arrays.asList("id", "nev", "ertek", "x1", "y1", "x2", "y2"),
                "WHERE rajzid='" + szekrenyRajzId + "' AND tipus='4'");
        for (Map<String, Object> r : sorok) {
            SzekrenyEszkoz e = new SzekrenyEszkoz();
            e.id = Funkciok.SzovegSzamma(String.valueOf(r.get("id")));
            e.nev = r.get("nev") == null ? "" : String.valueOf(r.get("nev"));
            e.ikon = r.get("ertek") == null ? "" : String.valueOf(r.get("ertek"));
            e.modulKezdo = Funkciok.SzovegSzamma(String.valueOf(r.get("x1")));
            e.sorIndex = Funkciok.SzovegSzamma(String.valueOf(r.get("y1")));
            e.modulSzelesseg = Math.max(1, Funkciok.SzovegSzamma(String.valueOf(r.get("x2"))));
            elemek.add(e);
        }
        if (vaszon != null) {
            vaszon.repaint();
        }
    }

    private boolean atfedes(int sorIndex, int modulKezdo, int modulSzelesseg, int kivetelId) {
        int vegA = modulKezdo + modulSzelesseg;
        for (SzekrenyEszkoz e : elemek) {
            if (e.id == kivetelId || e.sorIndex != sorIndex) {
                continue;
            }
            int vegB = e.modulKezdo + e.modulSzelesseg;
            if (modulKezdo < vegB && e.modulKezdo < vegA) {
                return true;
            }
        }
        return false;
    }

    private void lerak(int screenX, int screenY) {
        if (lerakando == null) {
            return;
        }
        int w = Math.max(1, lerakando.modulSzelesseg);
        int modul = SzekrenyKoordinata.screenToModul(screenX, modulPerSor);
        int sorIdx = SzekrenyKoordinata.screenToSor(screenY, sorDb);
        if (modul + w > modulPerSor) {
            modul = modulPerSor - w;
        }
        if (modul < 0 || !SzekrenyKoordinata.racsonBelul(sorIdx, modul, w, sorDb, modulPerSor)) {
            setStatus("Nem fér el: " + lerakando.nev + " (" + w + " TE) ezen a helyen.");
            return;
        }
        if (atfedes(sorIdx, modul, w, -1)) {
            setStatus("A férőhely foglalt – válassz másik pozíciót.");
            return;
        }
        int id = FoAblak.mysql.UjAlaprajzElem(String.valueOf(szekrenyRajzId), "4",
                lerakando.nev, lerakando.ikon, String.valueOf(modul), String.valueOf(sorIdx),
                String.valueOf(w), "1", "0", 0.0, "0,0,0");
        if (id <= 0) {
            setStatus("A lerakás mentése nem sikerült.");
            return;
        }
        SzekrenyEszkoz e = new SzekrenyEszkoz();
        e.id = id;
        e.nev = lerakando.nev;
        e.ikon = lerakando.ikon;
        e.modulKezdo = modul;
        e.sorIndex = sorIdx;
        e.modulSzelesseg = w;
        elemek.add(e);
        setStatus("Lerakva: " + e.nev + " (" + (sorIdx + 1) + ". sor, " + (modul + 1) + ". modul).");
        vaszon.repaint();
    }

    private void kivalaszt(int screenX, int screenY) {
        SzekrenyEszkoz talalt = null;
        for (SzekrenyEszkoz e : elemek) {
            int x = SzekrenyKoordinata.modulToScreenX(e.modulKezdo);
            int y = SzekrenyKoordinata.sorToScreenY(e.sorIndex);
            int w = e.modulSzelesseg * SzekrenyKoordinata.MODUL_SZELESSEG_PX;
            int h = SzekrenyKoordinata.SOR_MAGASSAG_PX;
            if (screenX >= x && screenX <= x + w && screenY >= y && screenY <= y + h) {
                talalt = e;
                break;
            }
        }
        kivalasztott = talalt;
        frissitAramkorPanel();
        vaszon.repaint();
    }

    private void torolKivalasztott() {
        if (kivalasztott == null) {
            setStatus("Nincs kijelölt eszköz a törléshez.");
            return;
        }
        int id = kivalasztott.id;
        FoAblak.mysql.aramkorTorolByEszkozElem(id);
        FoAblak.mysql.AdatTorol("rajzelem", "WHERE id='" + id + "'");
        elemek.remove(kivalasztott);
        if (AramkorService.isHozzarendelesAktiv() && AramkorService.aktivAramkorId() > 0) {
            AramkorService.leallit();
        }
        kivalasztott = null;
        frissitAramkorPanel();
        setStatus("Eszköz törölve.");
        vaszon.repaint();
    }

    // ---------------------------------------------------------------- áramkör

    /** A kijelölt eszközhöz tartozó áramkör színe (id alapján stabil). */
    private Color korSzin(int eszkozElemId) {
        float h = (Math.abs(eszkozElemId) % 12) / 12f;
        return Color.getHSBColor(h, 0.75f, 0.85f);
    }

    private void valtHozzarendeles() {
        if (kivalasztott == null) {
            hozzarendelGomb.setSelected(false);
            return;
        }
        if (hozzarendelGomb.isSelected()) {
            Color szin = korSzin(kivalasztott.id);
            String szinHex = String.format("%02X%02X%02X", szin.getRed(), szin.getGreen(), szin.getBlue());
            int sorszam = elemek.indexOf(kivalasztott) + 1;
            int korId = FoAblak.mysql.aramkorFindOrCreate(alaprajzId, szekrenyRajzId, kivalasztott.id,
                    kivalasztott.nev, sorszam, szinHex);
            if (korId <= 0) {
                setStatus("Az áramkör létrehozása nem sikerült.");
                hozzarendelGomb.setSelected(false);
                return;
            }
            AramkorService.inditHozzarendeles(FoAblak.mysql, korId, alaprajzId,
                    kivalasztott.nev, szin, this);
            setStatus("Áramkörhöz rendelés AKTÍV: kattints az alaprajzon a szerelvényekre. "
                    + "Befejezés: ez a gomb, vagy az alaprajzon jobb klikk / ESC.");
            frissitHozzarendelGombKinezet();
            frissitAlaprajzKiemeles();
        } else {
            AramkorService.leallit();
            setStatus("Áramkörhöz rendelés kikapcsolva.");
            frissitHozzarendelGombKinezet();
            frissitAlaprajzKiemeles();
        }
    }

    /** A toggle gomb felirata/színe az aktív állapotot tükrözze (egyértelmű befejezés). */
    private void frissitHozzarendelGombKinezet() {
        if (hozzarendelGomb == null) {
            return;
        }
        boolean aktiv = hozzarendelGomb.isSelected();
        hozzarendelGomb.setText(aktiv ? "■ Hozzárendelés BEFEJEZÉSE" : "Áramkörhöz rendelés");
        hozzarendelGomb.setBackground(aktiv ? new Color(231, 76, 60) : null);
        hozzarendelGomb.setForeground(aktiv ? Color.WHITE : null);
        hozzarendelGomb.setOpaque(aktiv);
    }

    private void tagEltavolit() {
        AramkorFaBejegyzes tag = korTagLista.getSelectedValue();
        if (tag == null || kivalasztott == null) {
            return;
        }
        int korId = FoAblak.mysql.aramkorIdByEszkozElem(kivalasztott.id);
        if (korId > 0) {
            FoAblak.mysql.aramkorElemTorol(korId, tag.elemId);
            if (AramkorService.isHozzarendelesAktiv() && AramkorService.aktivAramkorId() == korId) {
                AramkorService.inditHozzarendeles(FoAblak.mysql, korId, alaprajzId,
                        kivalasztott.nev, korSzin(kivalasztott.id), this);
            }
            frissitAramkorPanel();
            frissitAlaprajzKiemeles();
        }
    }

    /** Publikus: a {@link AramkorService} hívja minden hozzárendelés-változás után. */
    public void frissitAramkorPanel() {
        korTagModel.clear();
        if (kivalasztott == null) {
            korCimLabel.setText("Nincs kijelölt eszköz.");
            hozzarendelGomb.setEnabled(false);
            hozzarendelGomb.setSelected(false);
            frissitHozzarendelGombKinezet();
            korTagTorolGomb.setEnabled(false);
            korNevMezo.setEnabled(false);
            korSorszamMezo.setEnabled(false);
            korNevMentGomb.setEnabled(false);
            korNevMezo.setText("");
            if (modulSzelessegMezo != null) {
                modulSzelessegMezo.setEnabled(false);
            }
            if (modulSzelessegMentGomb != null) {
                modulSzelessegMentGomb.setEnabled(false);
            }
            return;
        }
        if (modulSzelessegMezo != null) {
            modulSzelessegMezo.setEnabled(true);
            try {
                javax.swing.SpinnerNumberModel m = (javax.swing.SpinnerNumberModel) modulSzelessegMezo.getModel();
                m.setMaximum(modulPerSor);
                m.setMinimum(1);
                m.setValue(Math.max(1, Math.min(modulPerSor, kivalasztott.modulSzelesseg)));
            } catch (Exception ignore) {
                modulSzelessegMezo.setValue(Math.max(1, kivalasztott.modulSzelesseg));
            }
        }
        if (modulSzelessegMentGomb != null) {
            modulSzelessegMentGomb.setEnabled(true);
        }
        hozzarendelGomb.setEnabled(true);
        korTagTorolGomb.setEnabled(true);
        korNevMezo.setEnabled(true);
        korSorszamMezo.setEnabled(true);
        korNevMentGomb.setEnabled(true);
        int korId = FoAblak.mysql.aramkorIdByEszkozElem(kivalasztott.id);
        String korNev = "";
        int sorszam = elemek.indexOf(kivalasztott) + 1;
        if (korId > 0) {
            korNev = FoAblak.mysql.Leker("aramkor", "nev", "WHERE id='" + korId + "'");
            int dbSor = Funkciok.SzovegSzamma(FoAblak.mysql.Leker("aramkor", "sorszam", "WHERE id='" + korId + "'"));
            if (dbSor > 0) {
                sorszam = dbSor;
            }
        }
        if (korNev == null) {
            korNev = "";
        }
        korNevMezo.setText(korNev);
        try {
            korSorszamMezo.setValue(Math.max(1, Math.min(99, sorszam)));
        } catch (Exception ignore) {
        }
        String megnevezes = korNev.isBlank()
                ? (kivalasztott.nev + " (" + sorszam + ". kismegszakító)")
                : (korNev + " " + sorszam + ". kismegszakító");
        korCimLabel.setText("<html><b>" + megnevezes + "</b></html>");
        hozzarendelGomb.setSelected(AramkorService.isHozzarendelesAktiv()
                && AramkorService.aktivAramkorId() == korId && korId > 0);
        frissitHozzarendelGombKinezet();
        if (korId > 0) {
            List<Integer> tagok = FoAblak.mysql.aramkorElemek(korId);
            for (int elemId : tagok) {
                String nev = FoAblak.mysql.Leker("rajzelem", "nev", "WHERE id='" + elemId + "'");
                int tip = Funkciok.SzovegSzamma(FoAblak.mysql.Leker("rajzelem", "tipus", "WHERE id='" + elemId + "'"));
                korTagModel.addElement(new AramkorFaBejegyzes(elemId, nev, tip));
            }
        }
    }

    private void mentModulSzelesseg() {
        if (kivalasztott == null || modulSzelessegMezo == null) {
            return;
        }
        int w = Math.max(1, (Integer) modulSzelessegMezo.getValue());
        if (w > modulPerSor) {
            setStatus("A modulszélesség legfeljebb " + modulPerSor + " TE lehet (soronkénti kapacitás).");
            return;
        }
        if (!SzekrenyKoordinata.racsonBelul(kivalasztott.sorIndex, kivalasztott.modulKezdo, w, sorDb, modulPerSor)) {
            setStatus("A szélesség nem fér el: a " + (kivalasztott.modulKezdo + 1) + ". modultól csak "
                    + (modulPerSor - kivalasztott.modulKezdo) + " TE áll rendelkezésre.");
            return;
        }
        if (atfedes(kivalasztott.sorIndex, kivalasztott.modulKezdo, w, kivalasztott.id)) {
            setStatus("A szélesség ütközik egy másik eszközzel – válassz kisebb értéket vagy mozgasd az elemet.");
            return;
        }
        FoAblak.mysql.AdatAtir("rajzelem", "x2", String.valueOf(w), "WHERE id='" + kivalasztott.id + "'");
        kivalasztott.modulSzelesseg = w;
        setStatus(kivalasztott.nev + " modulfoglalása mentve: " + w + " TE.");
        vaszon.repaint();
    }

    private void mentKorNev() {
        if (kivalasztott == null) {
            return;
        }
        int sorszam = (Integer) korSorszamMezo.getValue();
        Color szin = korSzin(kivalasztott.id);
        String szinHex = String.format("%02X%02X%02X", szin.getRed(), szin.getGreen(), szin.getBlue());
        String nev = korNevMezo.getText() == null ? "" : korNevMezo.getText().trim();
        int korId = FoAblak.mysql.aramkorFindOrCreate(alaprajzId, szekrenyRajzId, kivalasztott.id,
                nev, sorszam, szinHex);
        if (korId > 0) {
            FoAblak.mysql.aramkorAtnevez(korId, nev, szinHex);
            FoAblak.mysql.AdatAtir("aramkor", "sorszam", String.valueOf(sorszam), "WHERE id='" + korId + "'");
            setStatus("Áramkör neve mentve: " + (nev.isBlank() ? kivalasztott.nev : nev)
                    + " (" + sorszam + ". kismegszakító).");
            frissitAramkorPanel();
        }
    }

    /** Az alaprajz ablak újrarajzolása, hogy a kiemelés frissüljön. */
    private void frissitAlaprajzKiemeles() {
        if (KezeloFelulet.ValtoAblak == null) {
            return;
        }
        for (int i = 0; i < KezeloFelulet.ValtoAblak.getTabCount(); i++) {
            java.awt.Component c = KezeloFelulet.ValtoAblak.getComponentAt(i);
            if (c instanceof Tervezo t && t.TervRajzLabel != null) {
                t.TervRajzLabel.repaint();
            }
        }
    }

    // ---------------------------------------------------------------- ikon

    private ImageIcon betoltIkon(String ikonAdat) {
        if (ikonAdat == null || ikonAdat.isBlank()) {
            return null;
        }
        if (ikonCache.containsKey(ikonAdat)) {
            return ikonCache.get(ikonAdat);
        }
        String path = ikonAdat;
        if (ikonAdat.startsWith("file:")) {
            path = ikonAdat.substring(5);
        } else if (!(ikonAdat.contains("\\") || ikonAdat.contains("/"))) {
            String base = FoAblak.one_drive == null ? "" : FoAblak.one_drive.trim();
            if ("Nincs".equalsIgnoreCase(base)) {
                base = "";
            }
            if (!base.isEmpty() && !base.endsWith("\\") && !base.endsWith("/")) {
                base = base + "\\";
            }
            path = base + "Kepek\\Villamos_icon\\" + ikonAdat + ".png";
        }
        ImageIcon ic = null;
        try {
            ImageIcon raw = new ImageIcon(path);
            if (raw.getIconWidth() > 0) {
                ic = raw;
            }
        } catch (Exception ignore) {
        }
        ikonCache.put(ikonAdat, ic);
        return ic;
    }

    // ---------------------------------------------------------------- belső típusok

    public static final class KonyvtarEszkoz {
        final int id;
        final String nev;
        final int modulSzelesseg;
        final String ikon;

        KonyvtarEszkoz(int id, String nev, int modulSzelesseg, String ikon) {
            this.id = id;
            this.nev = nev;
            this.modulSzelesseg = modulSzelesseg;
            this.ikon = ikon;
        }

        @Override
        public String toString() {
            return nev + "  (" + modulSzelesseg + " TE)";
        }
    }

    public static final class SzekrenyEszkoz {
        int id;
        String nev;
        String ikon;
        int modulKezdo;
        int sorIndex;
        int modulSzelesseg;
    }

    // ---------------------------------------------------------------- vászon

    private final class Vaszon extends JPanel {

        Vaszon() {
            setBackground(new Color(245, 246, 250));
            setPreferredSize(new Dimension(
                    SzekrenyKoordinata.teljesSzelessegPx(modulPerSor),
                    SzekrenyKoordinata.teljesMagassagPx(sorDb)));
            addMouseListener(new MouseAdapter() {
                @Override
                public void mousePressed(MouseEvent e) {
                    if (lerakando != null) {
                        lerak(e.getX(), e.getY());
                    } else {
                        kivalaszt(e.getX(), e.getY());
                    }
                }
            });
        }

        @Override
        protected void paintComponent(Graphics g0) {
            super.paintComponent(g0);
            Graphics2D g = (Graphics2D) g0;
            g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);

            int bal = SzekrenyKoordinata.belsoBal();
            int felso = SzekrenyKoordinata.belsoFelso();
            int racsW = SzekrenyKoordinata.racsSzelessegPx(modulPerSor);
            int racsH = SzekrenyKoordinata.racsMagassagPx(sorDb);

            // Szekrény keret
            g.setColor(new Color(225, 228, 235));
            g.fillRect(bal - 6, felso - 6, racsW + 12, racsH + 12);
            g.setColor(new Color(120, 128, 140));
            g.drawRect(bal - 6, felso - 6, racsW + 12, racsH + 12);

            // Modul-skála fent
            g.setColor(new Color(110, 116, 128));
            g.setFont(getFont().deriveFont(Font.PLAIN, 9f));
            for (int m = 0; m <= modulPerSor; m++) {
                int x = bal + m * SzekrenyKoordinata.MODUL_SZELESSEG_PX;
                g.drawLine(x, felso - 4, x, felso);
                if (m < modulPerSor) {
                    g.drawString(String.valueOf(m + 1),
                            x + SzekrenyKoordinata.MODUL_SZELESSEG_PX / 2 - 4, felso - 8);
                }
            }

            // Sorok (DIN-sín)
            for (int s = 0; s < sorDb; s++) {
                int y = SzekrenyKoordinata.sorToScreenY(s);
                g.setColor(new Color(236, 238, 243));
                g.fillRect(bal, y, racsW, SzekrenyKoordinata.SOR_MAGASSAG_PX);
                // DIN sín csík a sor közepén
                g.setColor(new Color(205, 208, 216));
                int sinY = y + SzekrenyKoordinata.SOR_MAGASSAG_PX / 2 - 6;
                g.fillRect(bal, sinY, racsW, 12);
                g.setColor(new Color(150, 156, 168));
                g.drawRect(bal, y, racsW, SzekrenyKoordinata.SOR_MAGASSAG_PX);
                // modul rácsvonalak
                g.setColor(new Color(214, 217, 224));
                for (int m = 1; m < modulPerSor; m++) {
                    int x = bal + m * SzekrenyKoordinata.MODUL_SZELESSEG_PX;
                    g.drawLine(x, y, x, y + SzekrenyKoordinata.SOR_MAGASSAG_PX);
                }
                // sor felirat
                g.setColor(new Color(90, 96, 108));
                g.setFont(getFont().deriveFont(Font.BOLD, 11f));
                g.drawString((s + 1) + ".", SzekrenyKoordinata.MARGO_PX, y + SzekrenyKoordinata.SOR_MAGASSAG_PX / 2);
            }

            // Lerakott eszközök
            for (SzekrenyEszkoz e : elemek) {
                rajzolEszkoz(g, e);
            }
        }

        private void rajzolEszkoz(Graphics2D g, SzekrenyEszkoz e) {
            int x = SzekrenyKoordinata.modulToScreenX(e.modulKezdo);
            int y = SzekrenyKoordinata.sorToScreenY(e.sorIndex);
            int w = e.modulSzelesseg * SzekrenyKoordinata.MODUL_SZELESSEG_PX;
            int h = SzekrenyKoordinata.SOR_MAGASSAG_PX;

            g.setColor(new Color(250, 250, 252));
            g.fillRoundRect(x + 2, y + 3, w - 4, h - 6, 6, 6);

            boolean kijelolt = (e == kivalasztott);
            g.setColor(kijelolt ? new Color(0, 120, 215) : new Color(70, 80, 95));
            g.setStroke(new java.awt.BasicStroke(kijelolt ? 2.5f : 1.2f));
            g.drawRoundRect(x + 2, y + 3, w - 4, h - 6, 6, 6);
            g.setStroke(new java.awt.BasicStroke(1f));

            ImageIcon ic = betoltIkon(e.ikon);
            if (ic != null && ic.getIconWidth() > 0) {
                int iw = Math.min(w - 8, ic.getIconWidth());
                int ih = Math.min(h - 22, ic.getIconHeight());
                int scale = Math.min(iw, ih);
                if (scale > 4) {
                    Image img = ic.getImage().getScaledInstance(scale, scale, Image.SCALE_SMOOTH);
                    g.drawImage(img, x + (w - scale) / 2, y + 6, this);
                }
            } else {
                // szimbólum: kis kapcsoló-piktogram
                g.setColor(new Color(120, 128, 140));
                g.drawLine(x + w / 2, y + 12, x + w / 2, y + h / 2);
            }

            // felirat
            g.setColor(new Color(40, 46, 58));
            g.setFont(getFont().deriveFont(Font.PLAIN, 9f));
            String cimke = rovidit(e.nev, Math.max(4, w / 6));
            int sw = g.getFontMetrics().stringWidth(cimke);
            g.drawString(cimke, x + Math.max(3, (w - sw) / 2), y + h - 6);
        }

        private String rovidit(String s, int max) {
            if (s == null) {
                return "";
            }
            if (s.length() <= max) {
                return s;
            }
            return s.substring(0, Math.max(1, max - 1)) + "…";
        }
    }
}
