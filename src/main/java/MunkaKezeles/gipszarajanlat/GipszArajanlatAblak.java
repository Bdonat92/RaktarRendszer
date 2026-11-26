package MunkaKezeles.gipszarajanlat;

import FoSzal.KezeloFelulet;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Dialog;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.io.File;
import java.math.RoundingMode;
import java.text.DecimalFormat;
import java.text.DecimalFormatSymbols;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import javax.swing.AbstractCellEditor;
import javax.swing.BorderFactory;
import javax.swing.DefaultListCellRenderer;
import javax.swing.DefaultListModel;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JComponent;
import javax.swing.JDialog;
import javax.swing.JFileChooser;
import javax.swing.JInternalFrame;
import javax.swing.JLabel;
import javax.swing.JList;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JSplitPane;
import javax.swing.JTable;
import javax.swing.JTextArea;
import javax.swing.JTextField;
import javax.swing.ListSelectionModel;
import javax.swing.SwingConstants;
import javax.swing.SwingUtilities;
import javax.swing.border.EmptyBorder;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import javax.swing.filechooser.FileNameExtensionFilter;
import javax.swing.table.AbstractTableModel;
import javax.swing.table.DefaultTableCellRenderer;
import javax.swing.table.TableCellEditor;
import ui.theme.AppTheme;

/**
 * Gipszkarton árajánlat szerkesztő. A számítás a {@link GipszSzamitas}, a mentés a {@link GipszTarolo}.
 */
public class GipszArajanlatAblak extends JInternalFrame {

    private static final Locale HU = new Locale("hu", "HU");
    private static final DecimalFormatSymbols HU_SZIMBOLUM = DecimalFormatSymbols.getInstance(HU);

    private static final int COL_NEV = 0;
    private static final int COL_RENDSZER = 1;
    private static final int COL_EGYSEG = 2;
    private static final int COL_HOSSZ = 3;
    private static final int COL_MAG = 4;
    private static final int COL_NETTO = 5;
    private static final int COL_MUNKA = 6;
    private static final int COL_HORD = 7;
    private static final int COL_ALAK = 8;
    private static final int COL_ORA = 9;
    private static final int COL_MUNKADIJ = 10;
    private static final int COL_ANYAG = 11;
    private static final int COL_OSSZ = 12;

    private static final String[] OSZLOPOK = {
        "Megnevezés", "Rendszer", "Egység", "Hossz", "Magasság", "Nettó",
        "Munkamagasság", "Hordás m", "Alak", "Óra", "Munkadíj", "Anyag", "Összesen"
    };

    private static final String[] KATEGORIA_SORREND = {
        "Válaszfal", "Előtétfal", "Álmennyezet", "Tetőtér", "Akna",
        "Felületképzés", "Nyílás és élképzés", "Szerelvény", "Íves", "Egyéb"
    };

    private static final String MINDEN_KATEGORIA = "Minden kategória";
    private static final String NINCS_MUNKA = "— nincs kapcsolt munka —";

    private final KezeloFelulet foAblak;

    private GipszTarolo tarolo;
    private GipszBeallitas beallitas;
    private GipszArajanlat ajanlat;
    private GipszSzamitasEredmeny eredmeny;
    private List<GipszNorma> normak = new ArrayList<>();
    private List<GipszNorma> normakMind = new ArrayList<>();

    private int csend;
    private int szuroCsend;
    private boolean munkaComboTolt;
    private String utolsoSzamitasHiba;

    private final JComboBox<Object> munkaBox = new JComboBox<>();
    private final JTextField nevMezo = new JTextField(16);
    private final JTextField megrendeloMezo = new JTextField(16);
    private final JTextField helyszinMezo = new JTextField(16);
    private final JTextField datumMezo = new JTextField(12);
    private final JTextField ervenyesMezo = new JTextField(6);
    private final JTextField utazasMezo = new JTextField(6);
    private final JTextField oradijMezo = new JTextField(8);
    private final JTextField kedvezmenyMezo = new JTextField(6);
    private final JTextField afaMezo = new JTextField(6);
    private final JTextField megjegyzesMezo = new JTextField(28);

    private final JTextField helyisegNev = new JTextField(14);
    private final JTextField belmagassagMezo = new JTextField(8);
    private final JTextField hordasMezo = new JTextField(8);
    private final DefaultListModel<GipszHelyiseg> helyisegModel = new DefaultListModel<>();
    private final JList<GipszHelyiseg> helyisegLista = new JList<>(helyisegModel);

    private final FeluletModell feluletModell = new FeluletModell();
    private final JTable feluletTabla = new JTable(feluletModell);
    private JComboBox<String> kategoriaBox;
    private final JTextField rendszerKeres = new JTextField(16);
    private JComboBox<GipszNorma> rendszerBox;

    private final JTextArea keplet = new JTextArea(3, 40);
    private final JTextArea anyagLista = new JTextArea(4, 40);
    private final JLabel nyilasCimke = new JLabel("Nincs nyílás a kijelölt felületen.");
    private final JLabel anyagNettoErtek = ertekCimke();
    private final JLabel munkadijErtek = ertekCimke();
    private final JLabel kiszallasErtek = ertekCimke();
    private final JTextArea kiszallasKeplet = new JTextArea(2, 24);
    private final JLabel kedvezmenyErtek = ertekCimke();
    private final JLabel nettoErtek = ertekCimke();
    private final JLabel afaErtek = ertekCimke();
    private final JLabel bruttoErtek = ertekCimke();
    private JLabel fulCim;

    public GipszArajanlatAblak(KezeloFelulet foAblak) {
        super("Gipszkarton árajánlat", true, true, true, true);
        this.foAblak = foAblak;
        setName("GipszArajanlatAblak");
        setSize(1100, 700);
        setPreferredSize(new Dimension(1100, 700));
        setMinimumSize(new Dimension(920, 560));
        setLocation(36, 24);
        java.net.URL ikon = getClass().getResource("/Kepek/Menu/zone_money.png");
        if (ikon != null) {
            setFrameIcon(new javax.swing.ImageIcon(ikon));
        }
        felepit();
        indul();
        AppTheme.styleFrameTree(this);
        beill();
    }

    private void felepit() {
        JPanel gyoker = new JPanel(new BorderLayout(8, 8));
        gyoker.setBorder(new EmptyBorder(8, 8, 8, 8));

        JPanel felso = new JPanel(new BorderLayout(0, 6));
        felso.add(eszkozsav(), BorderLayout.NORTH);
        felso.add(fejlec(), BorderLayout.CENTER);
        gyoker.add(felso, BorderLayout.NORTH);

        JSplitPane kozep = new JSplitPane(JSplitPane.HORIZONTAL_SPLIT, helyisegPanel(), feluletPanel());
        kozep.setResizeWeight(0);
        JSplitPane fuggoleges = new JSplitPane(JSplitPane.VERTICAL_SPLIT, kozep, alsoSav());
        fuggoleges.setResizeWeight(0.62);
        gyoker.add(fuggoleges, BorderLayout.CENTER);
        SwingUtilities.invokeLater(() -> {
            kozep.setDividerLocation(280);
            fuggoleges.setDividerLocation(0.62);
        });

        getContentPane().add(gyoker);
        fejFigyelo();
        helyisegFigyelo();
    }

    private JPanel eszkozsav() {
        JPanel sav = new JPanel(new FlowLayout(FlowLayout.LEFT, 6, 0));
        sav.add(gomb("Új", this::ujAjanlatKerdes));
        sav.add(gomb("Megnyitás", this::megnyitas));
        sav.add(gomb("Mentés", this::mentes));
        sav.add(gomb("Normák", this::normakMegnyit));
        sav.add(gomb("PDF", this::pdf));
        sav.add(gomb("Excel", this::excel));
        return sav;
    }

    private JPanel fejlec() {
        JPanel panel = new JPanel(new GridBagLayout());
        panel.setBorder(BorderFactory.createTitledBorder("Ajánlat"));
        munkaBox.setPrototypeDisplayValue("000  Munka neve — helyszín címe, hosszabb utca");
        munkaBox.setRenderer(new DefaultListCellRenderer() {
            @Override
            public Component getListCellRendererComponent(JList<?> list, Object value, int index, boolean isSelected, boolean cellHasFocus) {
                super.getListCellRendererComponent(list, value, index, isSelected, cellHasFocus);
                if (value instanceof GipszTarolo.MunkaSor) {
                    setText(((GipszTarolo.MunkaSor) value).felirat());
                } else {
                    setText(value == null ? "" : String.valueOf(value));
                }
                return this;
            }
        });
        munkaBox.addActionListener(e -> munkaKivalasztva());
        JPanel munkaSor = new JPanel(new BorderLayout(6, 0));
        munkaSor.add(munkaBox, BorderLayout.CENTER);
        munkaSor.add(gomb("Új munka", this::ujMunkaDialog), BorderLayout.EAST);
        GridBagConstraints mc = grid(0, 0);
        mc.weightx = 0;
        mc.fill = GridBagConstraints.NONE;
        panel.add(new JLabel("Munka"), mc);
        mc = grid(1, 0);
        mc.gridwidth = 3;
        mc.weightx = 1;
        mc.fill = GridBagConstraints.HORIZONTAL;
        panel.add(munkaSor, mc);
        int y = 1;
        mezo(panel, 0, y, "Ajánlat neve", nevMezo);
        mezo(panel, 2, y, "Megrendelő", megrendeloMezo);
        y++;
        mezo(panel, 0, y, "Helyszín", helyszinMezo);
        mezo(panel, 2, y, "Dátum (éééé-hh-nn)", datumMezo);
        y++;
        mezo(panel, 0, y, "Érvényesség (nap)", ervenyesMezo);
        mezo(panel, 2, y, "Utazás, egy irány (km)", utazasMezo);
        y++;
        mezo(panel, 0, y, "Óradíj (Ft/óra)", oradijMezo);
        mezo(panel, 2, y, "Kedvezmény %", kedvezmenyMezo);
        y++;
        mezo(panel, 0, y, "ÁFA %", afaMezo);
        oradijMezo.setToolTipText("Az ajánlat saját óradíja. 0 esetén a közös alap óradíj érvényes.");
        y++;
        GridBagConstraints c = grid(0, y);
        c.gridwidth = 1;
        c.weightx = 0;
        panel.add(new JLabel("Megjegyzés"), c);
        c = grid(1, y);
        c.gridwidth = 3;
        c.weightx = 1;
        c.fill = GridBagConstraints.HORIZONTAL;
        panel.add(megjegyzesMezo, c);
        return panel;
    }

    private JPanel helyisegPanel() {
        JPanel panel = new JPanel(new BorderLayout(0, 6));
        panel.setBorder(BorderFactory.createTitledBorder("Helyiségek"));
        JPanel gombok = new JPanel(new GridBagLayout());
        GridBagConstraints c = new GridBagConstraints();
        c.gridx = 0;
        c.gridy = 0;
        c.weightx = 1;
        c.fill = GridBagConstraints.HORIZONTAL;
        c.insets = new Insets(0, 0, 4, 0);
        gombok.add(gomb("Helyiség hozzáadása", this::helyisegHozzaad), c);
        c.gridy = 1;
        gombok.add(gomb("Törlés", this::helyisegTorol), c);
        panel.add(gombok, BorderLayout.NORTH);

        helyisegLista.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        helyisegLista.setVisibleRowCount(8);
        helyisegLista.setCellRenderer(new DefaultListCellRenderer() {
            @Override
            public Component getListCellRendererComponent(JList<?> list, Object value, int index, boolean isSelected, boolean cellHasFocus) {
                super.getListCellRendererComponent(list, value, index, isSelected, cellHasFocus);
                if (value instanceof GipszHelyiseg) {
                    String nev = ((GipszHelyiseg) value).nev;
                    setText(nev == null || nev.isBlank() ? "(névtelen helyiség)" : nev);
                }
                return this;
            }
        });
        helyisegLista.addListSelectionListener(e -> {
            if (!hangos() || e.getValueIsAdjusting()) {
                return;
            }
            helyisegMezoKitolt();
            feluletModell.fireTableDataChanged();
            kepletFrissit();
            nyilasCimkeFrissit();
        });
        panel.add(new JScrollPane(helyisegLista), BorderLayout.CENTER);

        JPanel adat = new JPanel(new GridBagLayout());
        adat.setBorder(new EmptyBorder(6, 4, 4, 4));
        mezoEgy(adat, 0, "Név", helyisegNev);
        mezoEgy(adat, 1, "Belmagasság (m)", belmagassagMezo);
        mezoEgy(adat, 2, "Hordási távolság (m)", hordasMezo);
        panel.add(adat, BorderLayout.SOUTH);
        return panel;
    }

    private JPanel feluletPanel() {
        JPanel panel = new JPanel(new BorderLayout(0, 6));
        panel.setBorder(BorderFactory.createTitledBorder("Felületek"));
        JPanel gombok = new JPanel(new FlowLayout(FlowLayout.LEFT, 6, 0));
        gombok.add(gomb("Felület a katalógusból", this::feluletKatalogusbol));
        gombok.add(gomb("Kapcsolódó tétel", this::kapcsolodoTetel));
        gombok.add(gomb("Felület törlése", this::feluletTorol));
        gombok.add(gomb("Nyílás hozzáadása", this::nyilasHozzaad));
        gombok.add(gomb("Nyílás törlése", this::nyilasTorol));
        kategoriaBox = new JComboBox<>();
        kategoriaBox.setPrototypeDisplayValue("Nyílás és élképzés");
        kategoriaBox.addActionListener(e -> szuroValtozott());
        rendszerKeres.setToolTipText("Üresen a kategória tételei látszanak. Kereséskor a kód és a név minden kategóriában.");
        rendszerKeres.getDocument().addDocumentListener(new UresDoc() {
            @Override
            void valtozott() {
                szuroValtozott();
            }
        });
        JPanel szuro = new JPanel(new FlowLayout(FlowLayout.LEFT, 6, 0));
        szuro.add(new JLabel("Kategória"));
        szuro.add(kategoriaBox);
        szuro.add(new JLabel("Keresés"));
        szuro.add(rendszerKeres);
        JPanel eszkoz = new JPanel(new BorderLayout(0, 4));
        eszkoz.add(gombok, BorderLayout.NORTH);
        eszkoz.add(szuro, BorderLayout.SOUTH);
        panel.add(eszkoz, BorderLayout.NORTH);

        feluletTabla.setRowHeight(26);
        feluletTabla.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        feluletTabla.setAutoResizeMode(JTable.AUTO_RESIZE_OFF);
        feluletTabla.putClientProperty("terminateEditOnFocusLost", Boolean.TRUE);
        feluletTabla.setToolTipText("m²: hossz × magasság, mínusz a nyílások. fm: a Hossz a folyóméter. db: a Hossz a darabszám. Üres munkamagasság és hordás a helyiség értéke. Alak 0 vagy üres: a norma szorzója.");
        feluletTabla.getSelectionModel().addListSelectionListener(e -> {
            if (!hangos() || e.getValueIsAdjusting()) {
                return;
            }
            kepletFrissit();
            nyilasCimkeFrissit();
        });
        int[] szel = {150, 220, 56, 72, 78, 72, 110, 78, 56, 64, 96, 96, 100};
        for (int i = 0; i < szel.length && i < feluletTabla.getColumnCount(); i++) {
            feluletTabla.getColumnModel().getColumn(i).setPreferredWidth(szel[i]);
        }
        DefaultTableCellRenderer jobb = new DefaultTableCellRenderer();
        jobb.setHorizontalAlignment(SwingConstants.RIGHT);
        for (int col : new int[]{COL_HOSSZ, COL_MAG, COL_NETTO, COL_MUNKA, COL_HORD, COL_ALAK, COL_ORA, COL_MUNKADIJ, COL_ANYAG, COL_OSSZ}) {
            feluletTabla.getColumnModel().getColumn(col).setCellRenderer(jobb);
        }
        feluletTabla.getColumnModel().getColumn(COL_RENDSZER).setCellRenderer(new DefaultTableCellRenderer() {
            @Override
            public Component getTableCellRendererComponent(JTable table, Object value, boolean isSelected, boolean hasFocus, int row, int column) {
                super.getTableCellRendererComponent(table, value, isSelected, hasFocus, row, column);
                setText(value instanceof GipszNorma ? normaFelirat((GipszNorma) value) : "");
                return this;
            }
        });
        rendszerBox = new JComboBox<>();
        rendszerBox.setMaximumRowCount(14);
        rendszerBox.setRenderer(new DefaultListCellRenderer() {
            @Override
            public Component getListCellRendererComponent(JList<?> list, Object value, int index, boolean isSelected, boolean cellHasFocus) {
                super.getListCellRendererComponent(list, value, index, isSelected, cellHasFocus);
                setText(value instanceof GipszNorma ? rendszerFelirat((GipszNorma) value) : "");
                return this;
            }
        });
        feluletTabla.getColumnModel().getColumn(COL_RENDSZER).setCellEditor(new RendszerSzerkeszto());

        JPanel kozep = new JPanel(new BorderLayout(0, 4));
        kozep.add(new JScrollPane(feluletTabla), BorderLayout.CENTER);
        nyilasCimke.setBorder(new EmptyBorder(2, 4, 0, 4));
        kozep.add(nyilasCimke, BorderLayout.SOUTH);
        panel.add(kozep, BorderLayout.CENTER);
        return panel;
    }

    private JPanel alsoSav() {
        keplet.setLineWrap(true);
        keplet.setWrapStyleWord(true);
        keplet.setEditable(false);
        keplet.setFont(new Font("Segoe UI", Font.PLAIN, 16));
        keplet.setBackground(new Color(255, 252, 245));
        anyagLista.setLineWrap(true);
        anyagLista.setWrapStyleWord(true);
        anyagLista.setEditable(false);
        anyagLista.setFont(new Font("Segoe UI", Font.PLAIN, 13));
        kiszallasKeplet.setLineWrap(true);
        kiszallasKeplet.setWrapStyleWord(true);
        kiszallasKeplet.setEditable(false);
        kiszallasKeplet.setFont(new Font("Segoe UI", Font.PLAIN, 12));
        bruttoErtek.setFont(new Font("Segoe UI", Font.BOLD, 16));

        JScrollPane kepletGorgeto = new JScrollPane(keplet);
        kepletGorgeto.setBorder(BorderFactory.createTitledBorder("Képlet"));
        kepletGorgeto.setPreferredSize(new Dimension(420, 140));
        JScrollPane anyagGorgeto = new JScrollPane(anyagLista);
        anyagGorgeto.setBorder(BorderFactory.createTitledBorder("Anyagok a kijelölt soron"));

        JPanel bal = new JPanel(new BorderLayout(0, 6));
        bal.add(kepletGorgeto, BorderLayout.NORTH);
        bal.add(anyagGorgeto, BorderLayout.CENTER);

        JPanel osszesito = new JPanel(new GridBagLayout());
        osszesito.setBorder(BorderFactory.createTitledBorder("Ajánlat összesen"));
        osszesito.setPreferredSize(new Dimension(340, 180));
        int y = 0;
        osszesitoSor(osszesito, y++, "Anyag nettó", anyagNettoErtek);
        osszesitoSor(osszesito, y++, "Munkadíj", munkadijErtek);
        osszesitoSor(osszesito, y++, "Kiszállás", kiszallasErtek);
        GridBagConstraints c = grid(0, y++);
        c.gridwidth = 2;
        c.weightx = 1;
        c.fill = GridBagConstraints.HORIZONTAL;
        osszesito.add(kiszallasKeplet, c);
        osszesitoSor(osszesito, y++, "Kedvezmény", kedvezmenyErtek);
        osszesitoSor(osszesito, y++, "Nettó", nettoErtek);
        osszesitoSor(osszesito, y++, "ÁFA", afaErtek);
        osszesitoSor(osszesito, y, "Bruttó", bruttoErtek);

        JPanel also = new JPanel(new BorderLayout(8, 0));
        also.add(bal, BorderLayout.CENTER);
        also.add(osszesito, BorderLayout.EAST);
        return also;
    }

    private void fejFigyelo() {
        DocumentListener figyelo = new UresDoc() {
            @Override
            void valtozott() {
                if (hangos()) {
                    szamolEsFrissit();
                }
            }
        };
        for (JTextField mezo : new JTextField[]{
            nevMezo, megrendeloMezo, helyszinMezo, datumMezo, ervenyesMezo,
            utazasMezo, oradijMezo, kedvezmenyMezo, afaMezo, megjegyzesMezo
        }) {
            mezo.getDocument().addDocumentListener(figyelo);
        }
    }

    private void helyisegFigyelo() {
        DocumentListener figyelo = new UresDoc() {
            @Override
            void valtozott() {
                if (hangos()) {
                    helyisegMezoMent();
                }
            }
        };
        helyisegNev.getDocument().addDocumentListener(figyelo);
        belmagassagMezo.getDocument().addDocumentListener(figyelo);
        hordasMezo.getDocument().addDocumentListener(figyelo);
    }

    private void beill() {
        AppTheme.makeInternalFrameFrameless(this);
        setBorder(BorderFactory.createEmptyBorder());
        if (foAblak != null && KezeloFelulet.ValtoAblak != null) {
            if (KezeloFelulet.ValtoAblak.getTabCount() == 0) {
                KezeloFelulet.ValtoAblak.setVisible(true);
            }
            KezeloFelulet.ValtoAblak.addTab(getTitle(), this);
            int idx = KezeloFelulet.ValtoAblak.getTabCount() - 1;
            KezeloFelulet.ValtoAblak.setSelectedIndex(idx);
            telepitBezaroFul(idx);
            foAblak.repaint();
        }
        setVisible(true);
    }

    private void telepitBezaroFul(int idx) {
        JPanel ful = new JPanel(new FlowLayout(FlowLayout.LEFT, 4, 0));
        ful.setOpaque(false);
        fulCim = new JLabel(getTitle());
        JButton x = new JButton("✕");
        x.setMargin(new Insets(0, 4, 0, 4));
        x.setFocusable(false);
        x.setToolTipText("Ablak bezárása");
        x.addActionListener(e -> bezar());
        ful.add(fulCim);
        ful.add(x);
        KezeloFelulet.ValtoAblak.setTabComponentAt(idx, ful);
    }

    private void bezar() {
        if (KezeloFelulet.ValtoAblak != null) {
            int idx = KezeloFelulet.ValtoAblak.indexOfComponent(this);
            if (idx >= 0) {
                KezeloFelulet.ValtoAblak.removeTabAt(idx);
            }
            if (KezeloFelulet.ValtoAblak.getTabCount() == 0) {
                KezeloFelulet.ValtoAblak.setVisible(false);
            }
        }
        try {
            setClosed(true);
        } catch (Exception ex) {
            dispose();
        }
        if (foAblak != null) {
            foAblak.repaint();
        }
    }

    private void indul() {
        try {
            tarolo = new GipszTarolo(foAblak.mysql);
            tarolo.biztositTablakEsAlapadatok();
            beallitas = tarolo.beallitas();
            normakBetolt();
        } catch (Exception ex) {
            hiba(ex);
        }
        if (beallitas == null) {
            beallitas = new GipszBeallitas();
        }
        if (normak == null) {
            normak = new ArrayList<>();
        }
        if (normakMind == null) {
            normakMind = new ArrayList<>(normak);
        }
        ujAjanlat();
    }

    private void ujAjanlatKerdes() {
        if (vanTartalom() && !igenNem("Az aktuális ajánlat a képernyőn elvész, ha nincs mentve. Új ajánlatot nyit?")) {
            return;
        }
        ujAjanlat();
    }

    private void ujAjanlat() {
        szerkesztesLezar();
        ajanlat = new GipszArajanlat();
        ajanlat.helyisegek = new ArrayList<>();
        ajanlat.nev = "";
        ajanlat.megrendelo = "";
        ajanlat.helyszin = "";
        ajanlat.megjegyzes = "";
        ajanlat.datum = java.sql.Date.valueOf(LocalDate.now());
        ajanlat.ervenyesNap = 0;
        ajanlat.utazasKm = 0;
        ajanlat.kedvezmenySzazalek = 0;
        ajanlat.oradij = beallitas == null ? 0 : beallitas.oradij;
        ajanlat.afaSzazalek = beallitas == null ? 27 : beallitas.afaSzazalek;
        helyisegHozzaadCsendben("Helyiség 1", 2.75, 15);
        urlapToltes();
    }

    private void helyisegHozzaadCsendben(String nev, double belmagassag, double hordas) {
        GipszHelyiseg h = new GipszHelyiseg();
        h.nev = nev;
        h.belmagassagM = belmagassag;
        h.hordasiTavolsagM = hordas;
        h.sorrend = ajanlat.helyisegek.size();
        h.feluletek = new ArrayList<>();
        ajanlat.helyisegek.add(h);
    }

    private void megnyitas() {
        if (tarolo == null) {
            hiba("Az adattár nem elérhető.");
            return;
        }
        if (vanTartalom() && !igenNem("A képernyőn lévő ajánlat helyére egy mentett ajánlat kerül. Folytatja?")) {
            return;
        }
        List<GipszArajanlat> fejek;
        try {
            fejek = tarolo.fejek();
        } catch (Exception ex) {
            hiba(ex);
            return;
        }
        if (fejek == null || fejek.isEmpty()) {
            info("Még nincs mentett gipszkarton árajánlat.");
            return;
        }
        Integer id = fejValasztas(fejek);
        if (id == null) {
            return;
        }
        try {
            GipszArajanlat betoltott = tarolo.betolt(id);
            if (betoltott == null) {
                hiba("Az ajánlat nem tölthető be.");
                return;
            }
            ajanlat = betoltott;
            faPotlas(ajanlat);
            urlapToltes();
        } catch (Exception ex) {
            hiba(ex);
        }
    }

    private Integer fejValasztas(List<GipszArajanlat> fejek) {
        DefaultListModel<GipszArajanlat> model = new DefaultListModel<>();
        for (GipszArajanlat fej : fejek) {
            if (fej != null) {
                model.addElement(fej);
            }
        }
        JList<GipszArajanlat> lista = new JList<>(model);
        lista.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        lista.setVisibleRowCount(12);
        lista.setCellRenderer(new DefaultListCellRenderer() {
            @Override
            public Component getListCellRendererComponent(JList<?> list, Object value, int index, boolean isSelected, boolean cellHasFocus) {
                super.getListCellRendererComponent(list, value, index, isSelected, cellHasFocus);
                if (value instanceof GipszArajanlat) {
                    setText(fejFelirat((GipszArajanlat) value));
                }
                return this;
            }
        });
        final Integer[] valasztott = new Integer[1];
        JDialog dialog = new JDialog(SwingUtilities.getWindowAncestor(this), "Mentett árajánlat", Dialog.ModalityType.APPLICATION_MODAL);
        JButton ok = new JButton("Megnyitás");
        ok.addActionListener(e -> {
            GipszArajanlat fej = lista.getSelectedValue();
            if (fej == null) {
                return;
            }
            valasztott[0] = fej.id;
            dialog.dispose();
        });
        lista.addMouseListener(new MouseAdapter() {
            @Override
            public void mouseClicked(MouseEvent e) {
                if (e.getClickCount() == 2) {
                    ok.doClick();
                }
            }
        });
        JButton megse = new JButton("Mégse");
        megse.addActionListener(e -> dialog.dispose());
        JPanel gombok = new JPanel(new FlowLayout(FlowLayout.RIGHT));
        gombok.add(megse);
        gombok.add(ok);
        dialog.getContentPane().add(new JScrollPane(lista), BorderLayout.CENTER);
        dialog.getContentPane().add(gombok, BorderLayout.SOUTH);
        dialog.setSize(520, 360);
        dialog.setLocationRelativeTo(SwingUtilities.getWindowAncestor(this));
        dialog.setVisible(true);
        return valasztott[0];
    }

    private void mentes() {
        if (tarolo == null) {
            hiba("Az adattár nem elérhető.");
            return;
        }
        szerkesztesLezar();
        if (!datumMezoRendben()) {
            hiba("A dátum éééé-hh-nn formátumú legyen.");
            return;
        }
        fejOlvas();
        try {
            int id = tarolo.mentesArajanlat(ajanlat);
            ajanlat.id = id;
            GipszArajanlat betoltott = tarolo.betolt(id);
            if (betoltott != null) {
                ajanlat = betoltott;
                faPotlas(ajanlat);
                urlapToltes();
            }
            info("Ajánlat mentve. Azonosító: " + id);
        } catch (Exception ex) {
            hiba(ex);
        }
    }

    private void pdf() {
        export("pdf");
    }

    private void excel() {
        export("xlsx");
    }

    private void export(String kit) {
        szerkesztesLezar();
        if (!datumMezoRendben()) {
            hiba("A dátum éééé-hh-nn formátumú legyen.");
            return;
        }
        szamolEsFrissit();
        if (ajanlat == null || eredmeny == null || beallitas == null) {
            hiba("Az export előtt a számítás nem készült el.");
            return;
        }
        JFileChooser valaszto = new JFileChooser();
        boolean pdf = "pdf".equals(kit);
        valaszto.setDialogTitle(pdf ? "Árajánlat PDF" : "Árajánlat Excel");
        valaszto.setSelectedFile(new File(fajlNev() + "." + kit));
        valaszto.setFileFilter(new FileNameExtensionFilter(pdf ? "PDF" : "Excel", kit));
        if (valaszto.showSaveDialog(this) != JFileChooser.APPROVE_OPTION) {
            return;
        }
        File file = kiterjesztes(valaszto.getSelectedFile(), "." + kit);
        try {
            if (pdf) {
                GipszPdf.ment(ajanlat, eredmeny, beallitas, file);
            } else {
                GipszExcel.ment(ajanlat, eredmeny, beallitas, file);
            }
            info((pdf ? "PDF" : "Excel") + " mentve:\n" + file.getAbsolutePath());
        } catch (Exception ex) {
            hiba(ex);
        }
    }

    private void normakMegnyit() {
        szerkesztesLezar();
        GipszNormaAblak ablak = new GipszNormaAblak(foAblak, this::normakUjratolt);
        ablak.setVisible(true);
    }

    private void normakUjratolt() {
        if (tarolo == null) {
            return;
        }
        try {
            beallitas = tarolo.beallitas();
            normakBetolt();
            if (beallitas == null) {
                beallitas = new GipszBeallitas();
            }
            rendszerListaFrissit();
            szamolEsFrissit();
        } catch (Exception ex) {
            hiba(ex);
        }
    }

    private void helyisegHozzaad() {
        if (ajanlat == null) {
            return;
        }
        if (ajanlat.helyisegek == null) {
            ajanlat.helyisegek = new ArrayList<>();
        }
        int sorszam = ajanlat.helyisegek.size() + 1;
        helyisegHozzaadCsendben("Helyiség " + sorszam, 2.75, 15);
        helyisegModel.addElement(ajanlat.helyisegek.get(ajanlat.helyisegek.size() - 1));
        helyisegLista.setSelectedIndex(helyisegModel.getSize() - 1);
        szamolEsFrissit();
    }

    private void helyisegTorol() {
        GipszHelyiseg h = kijeloltHelyiseg();
        int idx = helyisegLista.getSelectedIndex();
        if (h == null || idx < 0) {
            info("Válasszon helyiséget.");
            return;
        }
        if (!igenNem("Törli a kijelölt helyiséget?")) {
            return;
        }
        ajanlat.helyisegek.remove(h);
        helyisegModel.remove(idx);
        sorrendHelyisegek();
        if (helyisegModel.getSize() > 0) {
            helyisegLista.setSelectedIndex(Math.min(idx, helyisegModel.getSize() - 1));
        } else {
            helyisegMezoKitolt();
            feluletModell.fireTableDataChanged();
        }
        szamolEsFrissit();
    }

    private void feluletKatalogusbol() {
        GipszHelyiseg h = kijeloltHelyiseg();
        if (h == null) {
            info("Előbb válasszon helyiséget.");
            return;
        }
        List<GipszNorma> aktiv = rendezettNormak(true);
        if (aktiv.isEmpty()) {
            info("Nincs aktív norma a katalógusban.");
            return;
        }
        GipszNorma valasztott = katalogusDialog(aktiv, "Felület a katalógusból");
        if (valasztott == null) {
            return;
        }
        feluletBeszur(h, valasztott, h.feluletek == null ? 0 : h.feluletek.size(), false, null);
    }

    private void kapcsolodoTetel() {
        GipszHelyiseg h = kijeloltHelyiseg();
        GipszFelulet forras = kijeloltFelulet();
        if (h == null || forras == null) {
            info("Válasszon felületet a kapcsolódó tételhez.");
            return;
        }
        List<GipszNorma> kiegeszitok = new ArrayList<>();
        for (GipszNorma n : rendezettNormak(true)) {
            if (n != null && kiegeszitoKategoria(kategoriaNev(n))) {
                kiegeszitok.add(n);
            }
        }
        if (kiegeszitok.isEmpty()) {
            info("Nincs kiegészítő tétel a katalógusban.");
            return;
        }
        GipszNorma valasztott = katalogusDialog(kiegeszitok, "Kapcsolódó tétel");
        if (valasztott == null) {
            return;
        }
        String forrasEgyseg = egyseg(forras);
        String celEgyseg = egysegNorma(valasztott);
        Double orokolt = null;
        boolean uresMennyiseg = !m2(celEgyseg);
        if (m2(forrasEgyseg) && m2(celEgyseg)) {
            orokolt = feluletNetto(forras);
            uresMennyiseg = false;
        }
        int index = feluletTabla.getSelectedRow() + 1;
        feluletBeszur(h, valasztott, index, uresMennyiseg, orokolt);
    }

    private void feluletBeszur(GipszHelyiseg h, GipszNorma valasztott, int index, boolean uresMennyiseg, Double mennyisegKezi) {
        if (h.feluletek == null) {
            h.feluletek = new ArrayList<>();
        }
        GipszFelulet f = new GipszFelulet();
        f.normaId = valasztott.id;
        f.nev = valasztott.nev == null ? "" : valasztott.nev;
        String egyseg = egysegNorma(valasztott);
        if (uresMennyiseg) {
            f.hosszM = 0;
            f.magassagM = 0;
            f.mennyisegKezi = db(egyseg) ? Double.valueOf(0) : null;
        } else if (mennyisegKezi != null) {
            f.hosszM = 0;
            f.magassagM = 0;
            f.mennyisegKezi = mennyisegKezi;
        } else {
            f.hosszM = 0;
            f.magassagM = m2(egyseg) ? h.belmagassagM : 0;
            f.mennyisegKezi = db(egyseg) ? Double.valueOf(1) : null;
        }
        f.munkamagassagM = null;
        f.hordasiTavolsagM = null;
        f.alakSzorzo = 0;
        f.nyilasok = new ArrayList<>();
        if (index < 0 || index > h.feluletek.size()) {
            index = h.feluletek.size();
        }
        h.feluletek.add(index, f);
        sorrendFeluletek(h);
        feluletModell.fireTableDataChanged();
        feluletTabla.setRowSelectionInterval(index, index);
        szamolEsFrissit();
    }

    private double feluletNetto(GipszFelulet f) {
        if (f == null) {
            return 0;
        }
        if (f.mennyisegKezi != null) {
            return f.mennyisegKezi;
        }
        int row = feluletTabla.getSelectedRow();
        GipszSorEredmeny sor = sorEredmeny(row);
        if (sor != null) {
            return sor.mennyiseg;
        }
        double netto = f.hosszM * f.magassagM;
        if (f.nyilasok != null) {
            for (GipszNyilas ny : f.nyilasok) {
                if (ny != null) {
                    netto -= ny.terulet();
                }
            }
        }
        return netto < 0 ? 0 : netto;
    }

    private GipszNorma katalogusDialog(List<GipszNorma> aktiv, String cim) {
        JComboBox<String> katBox = new JComboBox<>();
        katBox.addItem(MINDEN_KATEGORIA);
        for (String kat : kategoriak(aktiv)) {
            katBox.addItem(kat);
        }
        if (katBox.getItemCount() > 1) {
            katBox.setSelectedIndex(1);
        }
        JTextField keres = new JTextField(18);
        keres.setToolTipText("Kód vagy név. Kitöltve minden kategóriában keres.");
        DefaultListModel<GipszNorma> model = new DefaultListModel<>();
        JList<GipszNorma> lista = new JList<>(model);
        lista.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        lista.setVisibleRowCount(16);
        lista.setCellRenderer(new DefaultListCellRenderer() {
            @Override
            public Component getListCellRendererComponent(JList<?> list, Object value, int index, boolean isSelected, boolean cellHasFocus) {
                super.getListCellRendererComponent(list, value, index, isSelected, cellHasFocus);
                if (value instanceof GipszNorma) {
                    boolean kategoriaIs = MINDEN_KATEGORIA.equals(String.valueOf(katBox.getSelectedItem()))
                            || (keres.getText() != null && !keres.getText().isBlank());
                    setText(tetelFelirat((GipszNorma) value, kategoriaIs));
                }
                return this;
            }
        });
        Runnable toltes = () -> {
            String szoveg = keres.getText();
            boolean vanKeres = szoveg != null && !szoveg.isBlank();
            String kat = katBox.getSelectedItem() == null ? MINDEN_KATEGORIA : String.valueOf(katBox.getSelectedItem());
            model.clear();
            for (GipszNorma n : aktiv) {
                if (n == null) {
                    continue;
                }
                if (!vanKeres && !MINDEN_KATEGORIA.equals(kat) && !kategoriaNev(n).equals(kat)) {
                    continue;
                }
                if (vanKeres && !illeszkedik(n, szoveg)) {
                    continue;
                }
                model.addElement(n);
            }
            if (!model.isEmpty()) {
                lista.setSelectedIndex(0);
            }
        };
        katBox.addActionListener(e -> toltes.run());
        keres.getDocument().addDocumentListener(new UresDoc() {
            @Override
            void valtozott() {
                toltes.run();
            }
        });
        toltes.run();
        final GipszNorma[] valasztott = new GipszNorma[1];
        JDialog dialog = new JDialog(SwingUtilities.getWindowAncestor(this), cim, Dialog.ModalityType.APPLICATION_MODAL);
        JButton ok = new JButton("Felvesz");
        ok.addActionListener(e -> {
            if (lista.getSelectedValue() == null) {
                info("Válasszon tételt.");
                return;
            }
            valasztott[0] = lista.getSelectedValue();
            dialog.dispose();
        });
        lista.addMouseListener(new MouseAdapter() {
            @Override
            public void mouseClicked(MouseEvent e) {
                if (e.getClickCount() == 2 && lista.getSelectedValue() != null) {
                    ok.doClick();
                }
            }
        });
        JButton megse = new JButton("Mégse");
        megse.addActionListener(e -> dialog.dispose());
        JPanel szuro = new JPanel(new FlowLayout(FlowLayout.LEFT, 6, 4));
        szuro.add(new JLabel("Kategória"));
        szuro.add(katBox);
        szuro.add(new JLabel("Keresés"));
        szuro.add(keres);
        JPanel gombok = new JPanel(new FlowLayout(FlowLayout.RIGHT));
        gombok.add(megse);
        gombok.add(ok);
        dialog.getContentPane().add(szuro, BorderLayout.NORTH);
        dialog.getContentPane().add(new JScrollPane(lista), BorderLayout.CENTER);
        dialog.getContentPane().add(gombok, BorderLayout.SOUTH);
        dialog.setSize(640, 460);
        dialog.setLocationRelativeTo(SwingUtilities.getWindowAncestor(this));
        dialog.setVisible(true);
        return valasztott[0];
    }

    private void feluletTorol() {
        szerkesztesLezar();
        GipszHelyiseg h = kijeloltHelyiseg();
        int row = feluletTabla.getSelectedRow();
        if (h == null || h.feluletek == null || row < 0 || row >= h.feluletek.size()) {
            info("Válasszon felületet.");
            return;
        }
        if (!igenNem("Törli a kijelölt felületet?")) {
            return;
        }
        h.feluletek.remove(row);
        sorrendFeluletek(h);
        feluletModell.fireTableDataChanged();
        if (!h.feluletek.isEmpty()) {
            int uj = Math.min(row, h.feluletek.size() - 1);
            feluletTabla.setRowSelectionInterval(uj, uj);
        }
        szamolEsFrissit();
    }

    private void nyilasHozzaad() {
        GipszFelulet f = kijeloltFelulet();
        if (f == null) {
            info("Válasszon felületet.");
            return;
        }
        JTextField nev = new JTextField("Nyílás");
        JTextField szel = new JTextField();
        JTextField mag = new JTextField();
        JPanel panel = new JPanel(new GridBagLayout());
        mezoEgy(panel, 0, "Név", nev);
        mezoEgy(panel, 1, "Szélesség (m)", szel);
        mezoEgy(panel, 2, "Magasság (m)", mag);
        int valasz = JOptionPane.showConfirmDialog(this, panel, "Nyílás hozzáadása", JOptionPane.OK_CANCEL_OPTION, JOptionPane.PLAIN_MESSAGE);
        if (valasz != JOptionPane.OK_OPTION) {
            return;
        }
        Double sz = olvas(szel.getText());
        Double m = olvas(mag.getText());
        if (sz == null || m == null || sz <= 0 || m <= 0) {
            hiba("A nyílás szélessége és magassága pozitív szám legyen.");
            return;
        }
        if (f.nyilasok == null) {
            f.nyilasok = new ArrayList<>();
        }
        GipszNyilas ny = new GipszNyilas();
        ny.nev = nev.getText().trim();
        ny.szelessegM = sz;
        ny.magassagM = m;
        f.nyilasok.add(ny);
        nyilasCimkeFrissit();
        szamolEsFrissit();
    }

    private void nyilasTorol() {
        GipszFelulet f = kijeloltFelulet();
        if (f == null || f.nyilasok == null || f.nyilasok.isEmpty()) {
            info("A kijelölt felületen nincs nyílás.");
            return;
        }
        GipszNyilas torlendo;
        if (f.nyilasok.size() == 1) {
            torlendo = f.nyilasok.get(0);
        } else {
            JList<GipszNyilas> lista = new JList<>(f.nyilasok.toArray(new GipszNyilas[0]));
            lista.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
            lista.setCellRenderer(new DefaultListCellRenderer() {
                @Override
                public Component getListCellRendererComponent(JList<?> list, Object value, int index, boolean isSelected, boolean cellHasFocus) {
                    super.getListCellRendererComponent(list, value, index, isSelected, cellHasFocus);
                    if (value instanceof GipszNyilas) {
                        GipszNyilas ny = (GipszNyilas) value;
                        setText(nyilasFelirat(ny));
                    }
                    return this;
                }
            });
            int valasz = JOptionPane.showConfirmDialog(this, new JScrollPane(lista), "Nyílás törlése", JOptionPane.OK_CANCEL_OPTION, JOptionPane.PLAIN_MESSAGE);
            if (valasz != JOptionPane.OK_OPTION || lista.getSelectedValue() == null) {
                return;
            }
            torlendo = lista.getSelectedValue();
        }
        f.nyilasok.remove(torlendo);
        nyilasCimkeFrissit();
        szamolEsFrissit();
    }

    private void urlapToltes() {
        if (ajanlat == null) {
            return;
        }
        faPotlas(ajanlat);
        csendben(() -> {
            nevMezo.setText(ures(ajanlat.nev));
            megrendeloMezo.setText(ures(ajanlat.megrendelo));
            helyszinMezo.setText(ures(ajanlat.helyszin));
            datumMezo.setText(datumSzoveg(ajanlat));
            ervenyesMezo.setText(Integer.toString(ajanlat.ervenyesNap));
            utazasMezo.setText(szam(ajanlat.utazasKm));
            oradijMezo.setText(szam(ajanlat.oradij));
            kedvezmenyMezo.setText(szam(ajanlat.kedvezmenySzazalek));
            afaMezo.setText(szam(ajanlat.afaSzazalek));
            megjegyzesMezo.setText(ures(ajanlat.megjegyzes));
            helyisegModel.clear();
            for (GipszHelyiseg h : ajanlat.helyisegek) {
                helyisegModel.addElement(h);
            }
            if (helyisegModel.getSize() > 0) {
                helyisegLista.setSelectedIndex(0);
            }
            helyisegMezoKitolt();
            rendszerListaFrissit();
            munkaComboToltes();
            feluletModell.fireTableDataChanged();
        });
        szamolEsFrissit();
    }

    private void helyisegMezoKitolt() {
        csendben(() -> {
            GipszHelyiseg h = kijeloltHelyiseg();
            if (h == null) {
                helyisegNev.setText("");
                belmagassagMezo.setText("");
                hordasMezo.setText("");
                return;
            }
            helyisegNev.setText(ures(h.nev));
            belmagassagMezo.setText(szam(h.belmagassagM));
            hordasMezo.setText(szam(h.hordasiTavolsagM));
        });
    }

    private void helyisegMezoMent() {
        GipszHelyiseg h = kijeloltHelyiseg();
        if (h == null) {
            return;
        }
        h.nev = helyisegNev.getText();
        Double bel = olvas(belmagassagMezo.getText());
        if (bel != null) {
            h.belmagassagM = bel;
        } else if (belmagassagMezo.getText().trim().isEmpty()) {
            h.belmagassagM = 0;
        }
        Double hor = olvas(hordasMezo.getText());
        if (hor != null) {
            h.hordasiTavolsagM = hor;
        } else if (hordasMezo.getText().trim().isEmpty()) {
            h.hordasiTavolsagM = 0;
        }
        helyisegLista.repaint();
        szamolEsFrissit();
    }

    private void fejOlvas() {
        if (ajanlat == null) {
            return;
        }
        ajanlat.nev = nevMezo.getText().trim();
        ajanlat.megrendelo = megrendeloMezo.getText().trim();
        ajanlat.helyszin = helyszinMezo.getText().trim();
        datumTarol(datumMezo.getText().trim());
        ajanlat.megjegyzes = megjegyzesMezo.getText().trim();
        if (ervenyesMezo.getText().trim().isEmpty()) {
            ajanlat.ervenyesNap = 0;
        } else {
            Integer nap = egesz(ervenyesMezo.getText());
            if (nap != null) {
                ajanlat.ervenyesNap = nap;
            }
        }
        szamMezo(utazasMezo, ertek -> ajanlat.utazasKm = ertek);
        szamMezo(oradijMezo, ertek -> ajanlat.oradij = ertek);
        szamMezo(kedvezmenyMezo, ertek -> ajanlat.kedvezmenySzazalek = ertek);
        szamMezo(afaMezo, ertek -> ajanlat.afaSzazalek = ertek);
    }

    private void szamMezo(JTextField mezo, java.util.function.DoubleConsumer cel) {
        if (mezo.getText().trim().isEmpty()) {
            cel.accept(0);
            return;
        }
        Double v = olvas(mezo.getText());
        if (v != null) {
            cel.accept(v);
        }
    }

    private void szamolEsFrissit() {
        if (!hangos() || ajanlat == null) {
            return;
        }
        fejOlvas();
        try {
            eredmeny = beallitas == null ? null : GipszSzamitas.szamol(ajanlat, beallitas);
            utolsoSzamitasHiba = null;
        } catch (Exception ex) {
            hibaEgyszer(ex);
            return;
        }
        SwingUtilities.invokeLater(this::nezetFrissit);
    }

    private void nezetFrissit() {
        if (!hangos()) {
            return;
        }
        int sor = feluletTabla.getSelectedRow();
        if (!feluletTabla.isEditing() && feluletModell.getRowCount() > 0) {
            feluletModell.fireTableRowsUpdated(0, feluletModell.getRowCount() - 1);
        }
        if (sor >= 0 && sor < feluletTabla.getRowCount() && feluletTabla.getSelectedRow() != sor) {
            feluletTabla.setRowSelectionInterval(sor, sor);
        }
        osszesitoFrissit();
        kepletFrissit();
        nyilasCimkeFrissit();
    }

    private void osszesitoFrissit() {
        if (eredmeny == null) {
            for (JLabel cimke : new JLabel[]{anyagNettoErtek, munkadijErtek, kiszallasErtek, kedvezmenyErtek, nettoErtek, afaErtek, bruttoErtek}) {
                cimke.setText("—");
            }
            kiszallasKeplet.setText("");
            return;
        }
        anyagNettoErtek.setText(ft(eredmeny.anyagNetto));
        munkadijErtek.setText(ft(eredmeny.munkadijNetto));
        kiszallasErtek.setText(ft(eredmeny.utazasDij));
        kiszallasKeplet.setText(eredmeny.utazasKeplet == null ? "" : eredmeny.utazasKeplet);
        kedvezmenyErtek.setText(ft(eredmeny.kedvezmeny));
        nettoErtek.setText(ft(eredmeny.netto));
        afaErtek.setText(ft(eredmeny.afa));
        bruttoErtek.setText(ft(eredmeny.brutto));
    }

    private void kepletFrissit() {
        GipszSorEredmeny sor = sorEredmeny(feluletTabla.getSelectedRow());
        if (kijeloltFelulet() == null) {
            keplet.setText("Válasszon egy felületet.");
            anyagLista.setText("");
            return;
        }
        if (sor == null) {
            keplet.setText("Ehhez a sorhoz még nincs számítás.");
            anyagLista.setText("");
            return;
        }
        keplet.setText(sor.keplet == null ? "" : sor.keplet);
        anyagLista.setText(anyagSzoveg(sor));
        keplet.setCaretPosition(0);
        anyagLista.setCaretPosition(0);
    }

    private void nyilasCimkeFrissit() {
        GipszFelulet f = kijeloltFelulet();
        if (f == null || f.nyilasok == null || f.nyilasok.isEmpty()) {
            nyilasCimke.setText("Nincs nyílás a kijelölt felületen.");
            return;
        }
        StringBuilder sb = new StringBuilder("Nyílások: ");
        for (int i = 0; i < f.nyilasok.size(); i++) {
            if (i > 0) {
                sb.append("; ");
            }
            sb.append(nyilasFelirat(f.nyilasok.get(i)));
        }
        nyilasCimke.setText(sb.toString());
    }

    private String anyagSzoveg(GipszSorEredmeny sor) {
        if (sor.anyagSorok == null || sor.anyagSorok.isEmpty()) {
            return "Nincs anyag sor.";
        }
        StringBuilder sb = new StringBuilder();
        for (GipszAnyagSor a : sor.anyagSorok) {
            if (a == null) {
                continue;
            }
            if (sb.length() > 0) {
                sb.append('\n');
            }
            String nev = a.nev == null || a.nev.isBlank() ? "Anyag" : a.nev;
            sb.append(nev).append("    ").append(szam(a.mennyiseg)).append(' ').append(ures(a.egyseg))
                    .append("    × ").append(ft(a.egysegar)).append("    = ").append(ft(a.osszesen));
        }
        return sb.length() == 0 ? "Nincs anyag sor." : sb.toString();
    }

    private GipszSorEredmeny sorEredmeny(int feluletSor) {
        if (eredmeny == null || eredmeny.sorok == null || ajanlat == null || ajanlat.helyisegek == null || feluletSor < 0) {
            return null;
        }
        GipszHelyiseg aktualis = kijeloltHelyiseg();
        if (aktualis == null) {
            return null;
        }
        int idx = 0;
        for (GipszHelyiseg h : ajanlat.helyisegek) {
            int db = h.feluletek == null ? 0 : h.feluletek.size();
            if (h == aktualis) {
                int global = idx + feluletSor;
                if (global >= 0 && global < eredmeny.sorok.size()) {
                    return eredmeny.sorok.get(global);
                }
                return null;
            }
            idx += db;
        }
        return null;
    }

    private void normakBetolt() {
        normakMind = tarolo.mindenNorma();
        if (normakMind == null) {
            normakMind = new ArrayList<>();
        }
        normak = new ArrayList<>();
        for (GipszNorma n : normakMind) {
            if (n != null && n.aktiv) {
                normak.add(n);
            }
        }
    }

    private void rendszerListaFrissit() {
        if (rendszerBox == null) {
            return;
        }
        kategoriaBoxFrissit();
        Object kijelolt = rendszerBox.getSelectedItem();
        rendszerBox.removeAllItems();
        for (GipszNorma n : szurtNormak()) {
            rendszerBox.addItem(n);
        }
        if (kijelolt instanceof GipszNorma) {
            rendszerBox.setSelectedItem(kijelolt);
        }
    }

    private void kategoriaBoxFrissit() {
        if (kategoriaBox == null) {
            return;
        }
        Object elozo = kategoriaBox.getSelectedItem();
        szuroCsend++;
        try {
            kategoriaBox.removeAllItems();
            kategoriaBox.addItem(MINDEN_KATEGORIA);
            for (String kat : kategoriak(rendezettNormak(false))) {
                kategoriaBox.addItem(kat);
            }
            if (elozo != null) {
                kategoriaBox.setSelectedItem(elozo);
            }
            if (elozo == null && kategoriaBox.getItemCount() > 1) {
                kategoriaBox.setSelectedIndex(1);
            } else if (kategoriaBox.getSelectedIndex() < 0 && kategoriaBox.getItemCount() > 0) {
                kategoriaBox.setSelectedIndex(kategoriaBox.getItemCount() > 1 ? 1 : 0);
            }
        } finally {
            szuroCsend--;
        }
    }

    private void szuroValtozott() {
        if (szuroCsend > 0) {
            return;
        }
        szerkesztesLezar();
        rendszerListaFrissit();
    }

    private List<GipszNorma> szurtNormak() {
        String keres = rendszerKeres.getText();
        boolean vanKeres = keres != null && !keres.isBlank();
        List<GipszNorma> lista = new ArrayList<>();
        for (GipszNorma n : rendezettNormak(false)) {
            if (n == null) {
                continue;
            }
            if (!vanKeres && !kategoriaIllik(n)) {
                continue;
            }
            if (vanKeres && !illeszkedik(n, keres)) {
                continue;
            }
            lista.add(n);
        }
        return lista;
    }

    private boolean kategoriaIllik(GipszNorma n) {
        if (kategoriaBox == null || kategoriaBox.getSelectedItem() == null) {
            return true;
        }
        String kat = String.valueOf(kategoriaBox.getSelectedItem());
        return MINDEN_KATEGORIA.equals(kat) || kategoriaNev(n).equals(kat);
    }

    private List<GipszNorma> rendezettNormak(boolean csakAktiv) {
        LinkedHashMap<Integer, GipszNorma> map = new LinkedHashMap<>();
        if (normak != null) {
            for (GipszNorma n : normak) {
                if (n != null && n.aktiv) {
                    map.put(n.id, n);
                }
            }
        }
        if (!csakAktiv && ajanlat != null && ajanlat.helyisegek != null) {
            for (GipszHelyiseg h : ajanlat.helyisegek) {
                if (h.feluletek == null) {
                    continue;
                }
                for (GipszFelulet f : h.feluletek) {
                    GipszNorma n = normaKeres(f.normaId);
                    if (n != null && !map.containsKey(n.id)) {
                        map.put(n.id, n);
                    }
                }
            }
        }
        List<GipszNorma> lista = new ArrayList<>(map.values());
        lista.sort(Comparator
                .comparingInt((GipszNorma n) -> kategoriaSorrend(kategoriaNev(n)))
                .thenComparingInt(n -> n.sorrend)
                .thenComparing(n -> n.kod == null ? "" : n.kod, String.CASE_INSENSITIVE_ORDER));
        return lista;
    }

    private GipszNorma normaKeres(int id) {
        if (normak != null) {
            for (GipszNorma n : normak) {
                if (n != null && n.id == id) {
                    return n;
                }
            }
        }
        if (normakMind != null) {
            for (GipszNorma n : normakMind) {
                if (n != null && n.id == id) {
                    return n;
                }
            }
        }
        return null;
    }

    private String rendszerFelirat(GipszNorma n) {
        boolean minden = kategoriaBox != null && MINDEN_KATEGORIA.equals(String.valueOf(kategoriaBox.getSelectedItem()));
        boolean keres = rendszerKeres.getText() != null && !rendszerKeres.getText().isBlank();
        return tetelFelirat(n, minden || keres);
    }

    private static String tetelFelirat(GipszNorma n, boolean kategoriaIs) {
        String kod = n.kod == null ? "" : n.kod.trim();
        String nev = n.nev == null ? "" : n.nev.trim();
        String egyseg = egysegNorma(n);
        String szoveg = (kod + "  " + nev).trim();
        if (!egyseg.isEmpty()) {
            szoveg = szoveg + "  (" + egyseg + ")";
        }
        if (!n.aktiv) {
            szoveg = szoveg + " (inaktív)";
        }
        if (kategoriaIs) {
            szoveg = kategoriaNev(n) + " — " + szoveg;
        }
        return szoveg;
    }

    private static String kategoriaNev(GipszNorma n) {
        if (n == null || n.kategoria == null || n.kategoria.isBlank()) {
            return "Egyéb";
        }
        return n.kategoria.trim();
    }

    private static int kategoriaSorrend(String kat) {
        for (int i = 0; i < KATEGORIA_SORREND.length; i++) {
            if (KATEGORIA_SORREND[i].equalsIgnoreCase(kat)) {
                return i;
            }
        }
        return KATEGORIA_SORREND.length;
    }

    private static List<String> kategoriak(List<GipszNorma> forras) {
        List<String> talalt = new ArrayList<>();
        if (forras != null) {
            for (GipszNorma n : forras) {
                String kat = kategoriaNev(n);
                if (!talalt.contains(kat)) {
                    talalt.add(kat);
                }
            }
        }
        List<String> rendezett = new ArrayList<>();
        for (String fix : KATEGORIA_SORREND) {
            if (talalt.contains(fix)) {
                rendezett.add(fix);
            }
        }
        for (String kat : talalt) {
            if (!rendezett.contains(kat)) {
                rendezett.add(kat);
            }
        }
        return rendezett;
    }

    private static boolean illeszkedik(GipszNorma n, String keres) {
        if (keres == null || keres.isBlank()) {
            return true;
        }
        String q = keres.trim().toLowerCase(HU);
        String szoveg = ((n.kod == null ? "" : n.kod) + " " + (n.nev == null ? "" : n.nev) + " " + kategoriaNev(n)).toLowerCase(HU);
        return szoveg.contains(q);
    }

    private static boolean kiegeszitoKategoria(String kat) {
        return "Felületképzés".equals(kat)
                || "Nyílás és élképzés".equals(kat)
                || "Szerelvény".equals(kat)
                || "Egyéb".equals(kat);
    }

    private void munkaKivalasztva() {
        if (munkaComboTolt || !hangos() || ajanlat == null) {
            return;
        }
        Object v = munkaBox.getSelectedItem();
        if (v instanceof GipszTarolo.MunkaSor) {
            GipszTarolo.MunkaSor sor = (GipszTarolo.MunkaSor) v;
            ajanlat.munkaid = sor.id;
            nevMezo.setText(sor.nev);
            helyszinMezo.setText(sor.cim);
        } else if (NINCS_MUNKA.equals(v)) {
            ajanlat.munkaid = null;
        }
    }

    private void munkaComboToltes() {
        if (tarolo == null) {
            return;
        }
        Integer id = ajanlat == null ? null : ajanlat.munkaid;
        List<GipszTarolo.MunkaSor> munkak;
        try {
            munkak = tarolo.listazMunkak();
        } catch (Exception ex) {
            munkak = new ArrayList<>();
        }
        munkaComboTolt = true;
        try {
            munkaBox.removeAllItems();
            munkaBox.addItem(NINCS_MUNKA);
            GipszTarolo.MunkaSor talalat = null;
            for (GipszTarolo.MunkaSor sor : munkak) {
                munkaBox.addItem(sor);
                if (id != null && sor.id == id) {
                    talalat = sor;
                }
            }
            if (talalat != null) {
                munkaBox.setSelectedItem(talalat);
            } else if (munkaBox.getItemCount() > 0) {
                munkaBox.setSelectedIndex(0);
            }
        } finally {
            munkaComboTolt = false;
        }
    }

    private void ujMunkaDialog() {
        if (tarolo == null || ajanlat == null) {
            hiba("Az adattár nem elérhető.");
            return;
        }
        JTextField nev = new JTextField(24);
        JTextField cim = new JTextField(24);
        JPanel panel = new JPanel(new GridBagLayout());
        mezoEgy(panel, 0, "Munka neve", nev);
        mezoEgy(panel, 1, "Cím", cim);
        int valasz = JOptionPane.showConfirmDialog(this, panel, "Új munka", JOptionPane.OK_CANCEL_OPTION, JOptionPane.PLAIN_MESSAGE);
        if (valasz != JOptionPane.OK_OPTION) {
            return;
        }
        try {
            int id = tarolo.ujMunka(nev.getText(), cim.getText());
            ajanlat.munkaid = id;
            munkaComboToltes();
            nevMezo.setText(nev.getText().trim());
            helyszinMezo.setText(cim.getText().trim());
        } catch (Exception ex) {
            String uzenet = ex.getMessage();
            if (uzenet == null || uzenet.isBlank()) {
                hiba(ex);
            } else {
                hiba(uzenet);
            }
        }
    }

    private String normaFelirat(GipszNorma n) {
        String kat = n.kategoria == null ? "" : n.kategoria.trim();
        String kod = n.kod == null ? "" : n.kod.trim();
        String nev = n.nev == null ? "" : n.nev.trim();
        String jobb = (kod + " " + nev).trim();
        String szoveg;
        if (kat.isEmpty()) {
            szoveg = jobb;
        } else if (jobb.isEmpty()) {
            szoveg = kat;
        } else {
            szoveg = kat + " — " + jobb;
        }
        if (!n.aktiv) {
            szoveg = szoveg + " (inaktív)";
        }
        return szoveg;
    }

    private GipszHelyiseg kijeloltHelyiseg() {
        return helyisegLista.getSelectedValue();
    }

    private GipszFelulet kijeloltFelulet() {
        return felulet(feluletTabla.getSelectedRow());
    }

    private GipszFelulet felulet(int row) {
        GipszHelyiseg h = kijeloltHelyiseg();
        if (h == null || h.feluletek == null || row < 0 || row >= h.feluletek.size()) {
            return null;
        }
        return h.feluletek.get(row);
    }

    private String egyseg(GipszFelulet f) {
        if (f == null) {
            return "";
        }
        return egysegNorma(normaKeres(f.normaId));
    }

    private static String egysegNorma(GipszNorma n) {
        if (n == null || n.egyseg == null) {
            return "";
        }
        return n.egyseg.trim().toLowerCase(HU);
    }

    private static boolean m2(String egyseg) {
        return "m2".equals(egyseg) || "m²".equals(egyseg);
    }

    private static boolean db(String egyseg) {
        return "db".equals(egyseg);
    }

    private void szerkesztesLezar() {
        if (feluletTabla.isEditing() && feluletTabla.getCellEditor() != null) {
            feluletTabla.getCellEditor().stopCellEditing();
        }
    }

    private void faPotlas(GipszArajanlat a) {
        if (a.helyisegek == null) {
            a.helyisegek = new ArrayList<>();
        }
        int hs = 0;
        for (GipszHelyiseg h : a.helyisegek) {
            if (h == null) {
                continue;
            }
            h.sorrend = hs++;
            if (h.feluletek == null) {
                h.feluletek = new ArrayList<>();
            }
            int fs = 0;
            for (GipszFelulet f : h.feluletek) {
                if (f == null) {
                    continue;
                }
                f.sorrend = fs++;
                if (f.nyilasok == null) {
                    f.nyilasok = new ArrayList<>();
                }
            }
        }
    }

    private void sorrendHelyisegek() {
        if (ajanlat == null || ajanlat.helyisegek == null) {
            return;
        }
        for (int i = 0; i < ajanlat.helyisegek.size(); i++) {
            ajanlat.helyisegek.get(i).sorrend = i;
        }
    }

    private void sorrendFeluletek(GipszHelyiseg h) {
        if (h == null || h.feluletek == null) {
            return;
        }
        for (int i = 0; i < h.feluletek.size(); i++) {
            h.feluletek.get(i).sorrend = i;
        }
    }

    private boolean vanTartalom() {
        if (ajanlat == null) {
            return false;
        }
        if (ajanlat.id > 0) {
            return true;
        }
        if (ajanlat.nev != null && !ajanlat.nev.isBlank()) {
            return true;
        }
        if (ajanlat.helyisegek == null) {
            return false;
        }
        for (GipszHelyiseg h : ajanlat.helyisegek) {
            if (h != null && h.feluletek != null && !h.feluletek.isEmpty()) {
                return true;
            }
        }
        return false;
    }

    private String fejFelirat(GipszArajanlat a) {
        StringBuilder sb = new StringBuilder();
        sb.append(a.id).append(" — ");
        sb.append(a.nev == null || a.nev.isBlank() ? "(névtelen)" : a.nev.trim());
        String datum = a.datum == null ? "" : String.valueOf(a.datum);
        if (!datum.isBlank()) {
            sb.append(" — ").append(datum);
        }
        if (a.megrendelo != null && !a.megrendelo.isBlank()) {
            sb.append(" — ").append(a.megrendelo.trim());
        }
        return sb.toString();
    }

    private String datumSzoveg(GipszArajanlat a) {
        return a.datum == null ? "" : String.valueOf(a.datum);
    }

    private void datumTarol(String szoveg) {
        if (szoveg == null || szoveg.isBlank()) {
            ajanlat.datum = null;
            return;
        }
        try {
            ajanlat.datum = java.sql.Date.valueOf(szoveg.trim());
        } catch (IllegalArgumentException ex) {
            // Részleges gépelésnél a mező még nem yyyy-MM-dd. A kész dátumig a korábbi érték marad.
        }
    }

    private boolean datumMezoRendben() {
        String szoveg = datumMezo.getText().trim();
        if (szoveg.isEmpty()) {
            return true;
        }
        try {
            java.sql.Date.valueOf(szoveg);
            return true;
        } catch (IllegalArgumentException ex) {
            return false;
        }
    }

    private String fajlNev() {
        String nev = ajanlat == null || ajanlat.nev == null ? "" : ajanlat.nev.trim();
        if (nev.isEmpty()) {
            nev = "gipszkarton-arajanlat";
        }
        return nev.replaceAll("[\\\\/:*?\"<>|]", "_");
    }

    private static File kiterjesztes(File file, String kit) {
        if (file == null) {
            return new File("gipszkarton-arajanlat" + kit);
        }
        String nev = file.getName();
        if (nev.toLowerCase(HU).endsWith(kit)) {
            return file;
        }
        return new File(file.getParentFile(), nev + kit);
    }

    private static String nyilasFelirat(GipszNyilas ny) {
        String nev = ny.nev == null || ny.nev.isBlank() ? "Nyílás" : ny.nev.trim();
        return nev + " " + szam(ny.szelessegM) + "×" + szam(ny.magassagM) + " m";
    }

    private void hibaEgyszer(Exception ex) {
        String uzenet = hibaSzoveg(ex);
        if (uzenet.equals(utolsoSzamitasHiba)) {
            return;
        }
        utolsoSzamitasHiba = uzenet;
        hiba(uzenet);
    }

    private void hiba(Exception ex) {
        hiba(hibaSzoveg(ex));
    }

    private void hiba(String uzenet) {
        Component szulo = isShowing() ? this : foAblak;
        JOptionPane.showMessageDialog(szulo, uzenet, "Hiba", JOptionPane.ERROR_MESSAGE);
    }

    private void info(String uzenet) {
        Component szulo = isShowing() ? this : foAblak;
        JOptionPane.showMessageDialog(szulo, uzenet, "Gipszkarton árajánlat", JOptionPane.INFORMATION_MESSAGE);
    }

    private boolean igenNem(String kerdes) {
        return JOptionPane.showConfirmDialog(this, kerdes, "Gipszkarton árajánlat", JOptionPane.OK_CANCEL_OPTION) == JOptionPane.OK_OPTION;
    }

    private static String hibaSzoveg(Throwable ex) {
        StringBuilder sb = new StringBuilder();
        sb.append(ex.getClass().getSimpleName());
        if (ex.getMessage() != null && !ex.getMessage().isBlank()) {
            sb.append(": ").append(ex.getMessage());
        }
        Throwable ok = ex.getCause();
        if (ok != null && ok.getMessage() != null && !ok.getMessage().isBlank()) {
            sb.append("\n").append(ok.getMessage());
        }
        return sb.toString();
    }

    private boolean hangos() {
        return csend == 0;
    }

    private void csendben(Runnable tevekenyseg) {
        csend++;
        try {
            tevekenyseg.run();
        } finally {
            csend--;
        }
    }

    private static JButton gomb(String szoveg, Runnable tevekenyseg) {
        JButton gomb = new JButton(szoveg);
        gomb.addActionListener(e -> tevekenyseg.run());
        return gomb;
    }

    private static JLabel ertekCimke() {
        JLabel cimke = new JLabel("—");
        cimke.setHorizontalAlignment(SwingConstants.RIGHT);
        return cimke;
    }

    private static void mezo(JPanel panel, int x, int y, String cim, JComponent comp) {
        GridBagConstraints c = grid(x, y);
        c.weightx = 0;
        c.fill = GridBagConstraints.NONE;
        panel.add(new JLabel(cim), c);
        c = grid(x + 1, y);
        c.weightx = 1;
        c.fill = GridBagConstraints.HORIZONTAL;
        panel.add(comp, c);
    }

    private static void mezoEgy(JPanel panel, int y, String cim, JComponent comp) {
        GridBagConstraints c = grid(0, y);
        c.weightx = 0;
        c.fill = GridBagConstraints.NONE;
        panel.add(new JLabel(cim), c);
        c = grid(1, y);
        c.weightx = 1;
        c.fill = GridBagConstraints.HORIZONTAL;
        panel.add(comp, c);
    }

    private static void osszesitoSor(JPanel panel, int y, String cim, JLabel ertek) {
        GridBagConstraints c = grid(0, y);
        c.weightx = 0;
        c.fill = GridBagConstraints.NONE;
        panel.add(new JLabel(cim), c);
        c = grid(1, y);
        c.weightx = 1;
        c.fill = GridBagConstraints.HORIZONTAL;
        panel.add(ertek, c);
    }

    private static GridBagConstraints grid(int x, int y) {
        GridBagConstraints c = new GridBagConstraints();
        c.gridx = x;
        c.gridy = y;
        c.insets = new Insets(3, 6, 3, 6);
        c.anchor = GridBagConstraints.WEST;
        return c;
    }

    static String szam(double ertek) {
        DecimalFormat df = new DecimalFormat("#,##0.##", HU_SZIMBOLUM);
        df.setRoundingMode(RoundingMode.HALF_UP);
        return df.format(ertek);
    }

    static String ft(double ertek) {
        DecimalFormat df = new DecimalFormat("#,##0", HU_SZIMBOLUM);
        df.setRoundingMode(RoundingMode.HALF_UP);
        return df.format(ertek) + " Ft";
    }

    static Double olvas(String szoveg) {
        if (szoveg == null) {
            return null;
        }
        String t = szoveg.trim().replace("\u00a0", "").replace(" ", "").replace("Ft", "").replace("%", "").replace(",", ".");
        if (t.isEmpty() || "-".equals(t) || ".".equals(t)) {
            return null;
        }
        try {
            double v = Double.parseDouble(t);
            if (Double.isNaN(v) || Double.isInfinite(v)) {
                return null;
            }
            return v;
        } catch (NumberFormatException ex) {
            return null;
        }
    }

    static Integer egesz(String szoveg) {
        Double v = olvas(szoveg);
        if (v == null) {
            return null;
        }
        return (int) Math.round(v);
    }

    private static String ures(String s) {
        return s == null ? "" : s;
    }

    private final class FeluletModell extends AbstractTableModel {
        @Override
        public int getRowCount() {
            GipszHelyiseg h = kijeloltHelyiseg();
            return h == null || h.feluletek == null ? 0 : h.feluletek.size();
        }

        @Override
        public int getColumnCount() {
            return OSZLOPOK.length;
        }

        @Override
        public String getColumnName(int column) {
            return OSZLOPOK[column];
        }

        @Override
        public boolean isCellEditable(int rowIndex, int columnIndex) {
            if (felulet(rowIndex) == null) {
                return false;
            }
            if (columnIndex == COL_NEV || columnIndex == COL_RENDSZER || columnIndex == COL_HOSSZ
                    || columnIndex == COL_MUNKA || columnIndex == COL_HORD || columnIndex == COL_ALAK) {
                return true;
            }
            return columnIndex == COL_MAG && m2(egyseg(felulet(rowIndex)));
        }

        @Override
        public Object getValueAt(int rowIndex, int columnIndex) {
            GipszFelulet f = felulet(rowIndex);
            if (f == null) {
                return "";
            }
            String e = egyseg(f);
            GipszSorEredmeny sor = sorEredmeny(rowIndex);
            switch (columnIndex) {
                case COL_NEV:
                    return ures(f.nev);
                case COL_RENDSZER:
                    return normaKeres(f.normaId);
                case COL_EGYSEG:
                    return e;
                case COL_HOSSZ:
                    if (db(e)) {
                        return f.mennyisegKezi == null ? "" : szam(f.mennyisegKezi);
                    }
                    return szam(f.hosszM);
                case COL_MAG:
                    return m2(e) ? szam(f.magassagM) : "";
                case COL_NETTO:
                    return sor == null ? "" : szam(sor.mennyiseg);
                case COL_MUNKA:
                    return f.munkamagassagM == null ? "" : szam(f.munkamagassagM);
                case COL_HORD:
                    return f.hordasiTavolsagM == null ? "" : szam(f.hordasiTavolsagM);
                case COL_ALAK:
                    return f.alakSzorzo == 0 ? "" : szam(f.alakSzorzo);
                case COL_ORA:
                    return sor == null ? "" : szam(sor.ora);
                case COL_MUNKADIJ:
                    return sor == null ? "" : ft(sor.munkadij);
                case COL_ANYAG:
                    return sor == null ? "" : ft(sor.anyag);
                case COL_OSSZ:
                    return sor == null ? "" : ft(sor.osszesen);
                default:
                    return "";
            }
        }

        @Override
        public void setValueAt(Object aValue, int rowIndex, int columnIndex) {
            GipszFelulet f = felulet(rowIndex);
            if (f == null) {
                return;
            }
            String szoveg = aValue == null ? "" : String.valueOf(aValue).trim();
            Double v = olvas(szoveg);
            switch (columnIndex) {
                case COL_NEV:
                    f.nev = szoveg;
                    break;
                case COL_RENDSZER:
                    if (aValue instanceof GipszNorma) {
                        GipszNorma n = (GipszNorma) aValue;
                        f.normaId = n.id;
                        if (f.nev == null || f.nev.isBlank()) {
                            f.nev = n.nev;
                        }
                        if (db(egysegNorma(n))) {
                            if (f.mennyisegKezi == null) {
                                f.mennyisegKezi = 1.0;
                            }
                        } else {
                            f.mennyisegKezi = null;
                        }
                    }
                    break;
                case COL_HOSSZ:
                    if (db(egyseg(f))) {
                        if (szoveg.isEmpty()) {
                            f.mennyisegKezi = null;
                        } else if (v != null) {
                            f.mennyisegKezi = v;
                        }
                    } else if (v != null) {
                        f.hosszM = v;
                        f.mennyisegKezi = null;
                    } else if (szoveg.isEmpty()) {
                        f.hosszM = 0;
                        f.mennyisegKezi = null;
                    }
                    break;
                case COL_MAG:
                    if (v != null) {
                        f.magassagM = v;
                    } else if (szoveg.isEmpty()) {
                        f.magassagM = 0;
                    }
                    break;
                case COL_MUNKA:
                    if (szoveg.isEmpty()) {
                        f.munkamagassagM = null;
                    } else if (v != null) {
                        f.munkamagassagM = v;
                    }
                    break;
                case COL_HORD:
                    if (szoveg.isEmpty()) {
                        f.hordasiTavolsagM = null;
                    } else if (v != null) {
                        f.hordasiTavolsagM = v;
                    }
                    break;
                case COL_ALAK:
                    if (szoveg.isEmpty() || (v != null && v == 0d)) {
                        f.alakSzorzo = 0;
                    } else if (v != null) {
                        f.alakSzorzo = v;
                    }
                    break;
                default:
                    return;
            }
            szamolEsFrissit();
        }
    }

    private final class RendszerSzerkeszto extends AbstractCellEditor implements TableCellEditor {
        private boolean szerkeszt;

        private RendszerSzerkeszto() {
            rendszerBox.addActionListener(e -> {
                if (szerkeszt) {
                    stopCellEditing();
                }
            });
        }

        @Override
        public Component getTableCellEditorComponent(JTable table, Object value, boolean isSelected, int row, int column) {
            szerkeszt = false;
            if (value instanceof GipszNorma) {
                GipszNorma n = (GipszNorma) value;
                boolean latszik = false;
                for (GipszNorma jelolt : szurtNormak()) {
                    if (jelolt.id == n.id) {
                        latszik = true;
                        break;
                    }
                }
                if (!latszik && rendszerKeres.getText() != null && !rendszerKeres.getText().isBlank()) {
                    szuroCsend++;
                    try {
                        rendszerKeres.setText("");
                    } finally {
                        szuroCsend--;
                    }
                }
                kategoriaIgazit(n);
            } else {
                rendszerListaFrissit();
            }
            rendszerBox.setSelectedItem(value);
            szerkeszt = true;
            return rendszerBox;
        }

        @Override
        public Object getCellEditorValue() {
            return rendszerBox.getSelectedItem();
        }

        @Override
        public boolean stopCellEditing() {
            szerkeszt = false;
            return super.stopCellEditing();
        }
    }

    private void kategoriaIgazit(GipszNorma n) {
        if (kategoriaBox == null || n == null) {
            rendszerListaFrissit();
            return;
        }
        String kat = kategoriaNev(n);
        szuroCsend++;
        try {
            kategoriaBox.setSelectedItem(kat);
            if (!kat.equals(String.valueOf(kategoriaBox.getSelectedItem()))) {
                kategoriaBox.addItem(kat);
                kategoriaBox.setSelectedItem(kat);
            }
        } finally {
            szuroCsend--;
        }
        rendszerListaFrissit();
        boolean bent = false;
        for (int i = 0; i < rendszerBox.getItemCount(); i++) {
            GipszNorma jelolt = rendszerBox.getItemAt(i);
            if (jelolt != null && jelolt.id == n.id) {
                bent = true;
                break;
            }
        }
        if (!bent) {
            rendszerBox.addItem(n);
        }
    }

    private abstract static class UresDoc implements DocumentListener {
        abstract void valtozott();

        @Override
        public void insertUpdate(DocumentEvent e) {
            valtozott();
        }

        @Override
        public void removeUpdate(DocumentEvent e) {
            valtozott();
        }

        @Override
        public void changedUpdate(DocumentEvent e) {
            valtozott();
        }
    }
}
