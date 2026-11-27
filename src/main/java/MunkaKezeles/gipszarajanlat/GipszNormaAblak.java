package MunkaKezeles.gipszarajanlat;

import FoSzal.KezeloFelulet;
import java.awt.BorderLayout;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;
import java.util.ArrayList;
import java.util.List;
import javax.swing.BorderFactory;
import javax.swing.DefaultCellEditor;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JComponent;
import javax.swing.JInternalFrame;
import javax.swing.DefaultListModel;
import javax.swing.JLabel;
import javax.swing.JList;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JSplitPane;
import javax.swing.JTable;
import javax.swing.JTextField;
import javax.swing.JTree;
import javax.swing.tree.DefaultMutableTreeNode;
import javax.swing.tree.DefaultTreeModel;
import javax.swing.ListSelectionModel;
import javax.swing.SwingConstants;
import javax.swing.SwingUtilities;
import javax.swing.border.EmptyBorder;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import javax.swing.table.AbstractTableModel;
import javax.swing.table.DefaultTableCellRenderer;
import ui.theme.AppTheme;

/**
 * Gipszkarton normák, anyagárak és a közös óradíj-beállítás.
 * A mentés a {@link GipszTarolo} metódusain megy.
 */
public class GipszNormaAblak extends JInternalFrame {

    private static final String MAGYARAZAT =
            "Óra = mennyiség × norma × magasság-szorzó × távolság-szorzó × alak-szorzó. "
                    + "A kiszállás külön óra: oda-vissza km / sebesség × óradíj.";

    private static final String[] NORMA_OSZLOP = {
        "Aktív", "Kategória", "Kód", "Név", "Egység", "Óra/egység", "Hulladék %",
        "Alak szorzó", "Oszlopkiosztás m", "Lap oldal", "Lap réteg"
    };
    private static final String[] ANYAG_OSZLOP = {
        "Termék", "Egység", "Mennyiség", "Beszállító", "Egységár", "Összesen"
    };

    private boolean beallitasCsend;
    private boolean beallitasNyitva = true;
    private JSplitPane jobbOszlop;
    private JComponent beallitasTartalom;
    private final JButton beallitasGomb = new JButton("Beállítás elrejtése");
    private final KezeloFelulet foAblak;
    private final Runnable mentve;

    private GipszTarolo tarolo;
    private GipszBeallitas beallitas;
    private final List<GipszNorma> normak = new ArrayList<>();
    private final List<GipszNorma> modositott = new ArrayList<>();

    private final NormaModell normaModell = new NormaModell();
    private final AnyagModell anyagModell = new AnyagModell();
    private final JTable normaTabla = new JTable(normaModell);
    private final JTable anyagTabla = new JTable(anyagModell);

    private final JTextField oradijMezo = new JTextField(10);
    private final JTextField magViszonyMezo = new JTextField(8);
    private final JTextField magPotlekMezo = new JTextField(8);
    private final JTextField magPlafonMezo = new JTextField(8);
    private final JTextField tavViszonyMezo = new JTextField(8);
    private final JTextField tavPotlekMezo = new JTextField(8);
    private final JTextField tavPlafonMezo = new JTextField(8);
    private final JTextField emeletPotlekMezo = new JTextField(8);
    private final JTextField sebessegMezo = new JTextField(8);
    private final JTextField ingyenesUtazasMezo = new JTextField(8);
    private final JTextField napiOraMezo = new JTextField(8);
    private final JTextField hulladekMezo = new JTextField(8);
    private final JTextField kontenerM3Mezo = new JTextField(8);
    private final JTextField kontenerFtMezo = new JTextField(8);
    private final JTextField pakolasMezo = new JTextField(8);
    private final JTextField elszallitasMezo = new JTextField(8);
    private final JTextField afaMezo = new JTextField(8);
    private final List<GipszTermekParosito.Beszallito> beszallitok = new ArrayList<>();
    private final JComboBox<String> beszallitoCombo = new JComboBox<>();
    private final JLabel anyagOsszeg = new JLabel("Anyagár összesen: 0 Ft / egység");

    public GipszNormaAblak(KezeloFelulet foAblak, Runnable mentve) {
        super("Gipszkarton normák és óradíj", true, true, true, true);
        this.foAblak = foAblak;
        this.mentve = mentve;
        setName("GipszNormaAblak");
        setSize(1080, 680);
        setPreferredSize(new Dimension(1080, 680));
        setMinimumSize(new Dimension(860, 520));
        setLocation(70, 36);
        java.net.URL ikon = getClass().getResource("/Kepek/Menu/calculator.png");
        if (ikon != null) {
            setFrameIcon(new javax.swing.ImageIcon(ikon));
        }
        felepit();
        betolt();
        AppTheme.styleFrameTree(this);
        beill();
    }

    private void felepit() {
        JPanel gyoker = new JPanel(new BorderLayout(8, 8));
        gyoker.setBorder(new EmptyBorder(8, 8, 8, 8));

        JLabel magyarazat = new JLabel("<html>" + MAGYARAZAT + "</html>");
        magyarazat.setFont(new Font("Segoe UI", Font.PLAIN, 13));
        magyarazat.setBorder(new EmptyBorder(2, 4, 6, 4));
        gyoker.add(magyarazat, BorderLayout.NORTH);

        normaTabla.setRowHeight(24);
        normaTabla.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        normaTabla.setAutoResizeMode(JTable.AUTO_RESIZE_OFF);
        normaTabla.putClientProperty("terminateEditOnFocusLost", Boolean.TRUE);
        int[] szel = {52, 120, 90, 220, 64, 90, 90, 90, 120, 80, 80};
        for (int i = 0; i < szel.length; i++) {
            normaTabla.getColumnModel().getColumn(i).setPreferredWidth(szel[i]);
        }
        DefaultTableCellRenderer jobb = new DefaultTableCellRenderer();
        jobb.setHorizontalAlignment(SwingConstants.RIGHT);
        for (int i = 5; i <= 10; i++) {
            normaTabla.getColumnModel().getColumn(i).setCellRenderer(jobb);
        }
        JComboBox<String> egyseg = new JComboBox<>(new String[]{"m2", "fm", "db"});
        normaTabla.getColumnModel().getColumn(4).setCellEditor(new DefaultCellEditor(egyseg));
        normaTabla.getSelectionModel().addListSelectionListener(e -> {
            if (e.getValueIsAdjusting()) {
                return;
            }
            anyagFrissit();
        });

        anyagTabla.setRowHeight(24);
        anyagTabla.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        anyagTabla.putClientProperty("terminateEditOnFocusLost", Boolean.TRUE);
        anyagTabla.setAutoResizeMode(JTable.AUTO_RESIZE_SUBSEQUENT_COLUMNS);
        DefaultTableCellRenderer anyagJobb = new DefaultTableCellRenderer();
        anyagJobb.setHorizontalAlignment(SwingConstants.RIGHT);
        anyagTabla.getColumnModel().getColumn(2).setCellRenderer(anyagJobb);
        anyagTabla.getColumnModel().getColumn(4).setCellRenderer(anyagJobb);
        anyagTabla.getColumnModel().getColumn(5).setCellRenderer(anyagJobb);
        beszallitoCombo.addItem("Alapértelmezett");
        anyagTabla.getColumnModel().getColumn(3).setCellEditor(new DefaultCellEditor(beszallitoCombo));
        JComboBox<String> anyagEgysegCombo = new JComboBox<>();
        anyagTabla.getColumnModel().getColumn(1).setCellEditor(new DefaultCellEditor(anyagEgysegCombo) {
            @Override
            public Component getTableCellEditorComponent(JTable table, Object value, boolean isSelected, int row, int column) {
                anyagEgysegCombo.removeAllItems();
                if (row >= 0 && row < anyagModell.anyagok().size()) {
                    GipszNormaAnyag a = anyagModell.anyagok().get(row);
                    hozzaEgyseg(anyagEgysegCombo, a.egysegMasodik);
                    hozzaEgyseg(anyagEgysegCombo, a.egysegFo);
                    if (anyagEgysegCombo.getItemCount() == 0) {
                        hozzaEgyseg(anyagEgysegCombo, a.megjelenitoEgyseg());
                    }
                }
                return super.getTableCellEditorComponent(table, value, isSelected, row, column);
            }
        });

        JScrollPane normaGorgeto = new JScrollPane(normaTabla);
        normaGorgeto.setBorder(BorderFactory.createTitledBorder("Normák"));

        JPanel anyagPanel = new JPanel(new BorderLayout(0, 6));
        anyagPanel.setBorder(BorderFactory.createTitledBorder("A kijelölt norma anyagai"));
        JPanel anyagGomb = new JPanel(new FlowLayout(FlowLayout.LEFT, 6, 0));
        anyagGomb.add(gomb("Anyag a listából", this::anyagListabol));
        anyagGomb.add(gomb("Kapcsolat törlése", this::kapcsolatTorol));
        JPanel anyagEszkoz = new JPanel(new BorderLayout());
        anyagEszkoz.add(anyagGomb, BorderLayout.NORTH);
        JLabel anyagSegitseg = new JLabel("A termék a törzsből jön. Az ár a beszállító legutóbbi nettó ára.");
        anyagSegitseg.setBorder(new EmptyBorder(0, 6, 4, 6));
        anyagEszkoz.add(anyagSegitseg, BorderLayout.SOUTH);
        anyagOsszeg.setBorder(new EmptyBorder(4, 6, 4, 6));
        anyagPanel.add(anyagEszkoz, BorderLayout.NORTH);
        anyagPanel.add(new JScrollPane(anyagTabla), BorderLayout.CENTER);
        anyagPanel.add(anyagOsszeg, BorderLayout.SOUTH);

        jobbOszlop = new JSplitPane(JSplitPane.VERTICAL_SPLIT, anyagPanel, beallitasPanel());
        jobbOszlop.setResizeWeight(0.45);
        JSplitPane fo = new JSplitPane(JSplitPane.HORIZONTAL_SPLIT, normaGorgeto, jobbOszlop);
        fo.setResizeWeight(0.58);
        gyoker.add(fo, BorderLayout.CENTER);

        JPanel also = new JPanel(new FlowLayout(FlowLayout.LEFT, 6, 0));
        also.add(gomb("Új norma", this::ujNorma));
        also.add(gomb("Mentés", this::mentes));
        gyoker.add(also, BorderLayout.SOUTH);

        getContentPane().add(gyoker);
        SwingUtilities.invokeLater(() -> {
            fo.setDividerLocation(0.58);
            jobbOszlop.setDividerLocation(0.42);
        });
    }

    private JPanel beallitasPanel() {
        JPanel panel = new JPanel(new GridBagLayout());
        int y = 0;
        y = sor(panel, y, "Alap óradíj (Ft/óra)", oradijMezo);
        y = sor(panel, y, "Munkamagasság viszonyítás (m)", magViszonyMezo);
        y = sor(panel, y, "Munkamagasság pótlék (% / m)", magPotlekMezo);
        y = sor(panel, y, "Munkamagasság plafon (m)", magPlafonMezo);
        y = sor(panel, y, "Ingyenes vízszintes hordás (m)", tavViszonyMezo);
        y = sor(panel, y, "Vízszintes hordás pótlék (% / 10 m)", tavPotlekMezo);
        y = sor(panel, y, "Vízszintes hordás plafon (m)", tavPlafonMezo);
        y = sor(panel, y, "Emeletenkénti időpótlék (%)", emeletPotlekMezo);
        y = sor(panel, y, "Ingyenes utazás (km)", ingyenesUtazasMezo);
        y = sor(panel, y, "Utazási sebesség (km/h)", sebessegMezo);
        y = sor(panel, y, "Napi munkaóra", napiOraMezo);
        y = sor(panel, y, "Alap hulladék %", hulladekMezo);
        hulladekMezo.getDocument().addDocumentListener(new DocumentListener() {
            private void friss() {
                if (beallitasCsend) {
                    return;
                }
                Double szazalek = GipszArajanlatAblak.olvas(hulladekMezo.getText());
                if (szazalek != null && beallitas != null) {
                    beallitas.hulladek = Math.max(0, szazalek / 100d);
                }
                if (!normaTabla.isEditing()) {
                    normaModell.fireTableDataChanged();
                }
                anyagFrissit();
            }

            @Override
            public void insertUpdate(DocumentEvent e) {
                friss();
            }

            @Override
            public void removeUpdate(DocumentEvent e) {
                friss();
            }

            @Override
            public void changedUpdate(DocumentEvent e) {
                friss();
            }
        });
        y = sor(panel, y, "Konténer m3", kontenerM3Mezo);
        y = sor(panel, y, "Konténer Ft/db", kontenerFtMezo);
        y = sor(panel, y, "Pakolás óra/m3", pakolasMezo);
        y = sor(panel, y, "Elszállítás Ft/m3", elszallitasMezo);
        sor(panel, y, "Alap ÁFA %", afaMezo);
        JPanel belso = new JPanel(new BorderLayout());
        belso.add(panel, BorderLayout.NORTH);
        JScrollPane gorgeto = new JScrollPane(belso);
        gorgeto.setBorder(BorderFactory.createEmptyBorder());
        gorgeto.getVerticalScrollBar().setUnitIncrement(16);
        beallitasTartalom = gorgeto;
        beallitasGomb.addActionListener(e -> beallitasValt());
        JPanel tart = new JPanel(new BorderLayout());
        tart.setBorder(BorderFactory.createTitledBorder("Közös beállítás"));
        tart.add(beallitasGomb, BorderLayout.NORTH);
        tart.add(gorgeto, BorderLayout.CENTER);
        return tart;
    }

    private void beallitasValt() {
        beallitasNyitva = !beallitasNyitva;
        if (beallitasTartalom != null) {
            beallitasTartalom.setVisible(beallitasNyitva);
        }
        beallitasGomb.setText(beallitasNyitva ? "Beállítás elrejtése" : "Beállítás mutatása");
        if (jobbOszlop == null) {
            return;
        }
        if (beallitasNyitva) {
            jobbOszlop.setDividerLocation(0.42);
        } else {
            int mag = jobbOszlop.getHeight();
            int gomb = beallitasGomb.getPreferredSize().height + 28;
            jobbOszlop.setDividerLocation(Math.max(80, mag - gomb));
        }
        jobbOszlop.revalidate();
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
            JPanel ful = new JPanel(new FlowLayout(FlowLayout.LEFT, 4, 0));
            ful.setOpaque(false);
            JButton x = new JButton("✕");
            x.setMargin(new Insets(0, 4, 0, 4));
            x.setFocusable(false);
            x.setToolTipText("Ablak bezárása");
            x.addActionListener(e -> bezar());
            ful.add(new JLabel(getTitle()));
            ful.add(x);
            KezeloFelulet.ValtoAblak.setTabComponentAt(idx, ful);
            foAblak.repaint();
        }
        setVisible(true);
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

    private void betolt() {
        try {
            tarolo = new GipszTarolo(foAblak.mysql);
            tarolo.biztositTablakEsAlapadatok();
            beallitas = tarolo.beallitas();
            beszallitok.clear();
            beszallitok.addAll(tarolo.beszallitok());
            beszallitoCombo.removeAllItems();
            beszallitoCombo.addItem("Alapértelmezett");
            for (GipszTermekParosito.Beszallito beszallito : beszallitok) {
                if (beszallito.nev != null && !beszallito.nev.isBlank()) {
                    beszallitoCombo.addItem(beszallito.nev);
                }
            }
            List<GipszNorma> mind = tarolo.mindenNorma();
            normak.clear();
            if (mind != null) {
                for (GipszNorma n : mind) {
                    if (n != null) {
                        if (n.anyagok == null) {
                            n.anyagok = new ArrayList<>();
                        }
                        normak.add(n);
                    }
                }
            }
        } catch (Exception ex) {
            hiba(ex);
        }
        if (beallitas == null) {
            beallitas = new GipszBeallitas();
        }
        beallitasMezo();
        normaModell.fireTableDataChanged();
        if (!normak.isEmpty()) {
            normaTabla.setRowSelectionInterval(0, 0);
        }
        anyagFrissit();
    }

    private void beallitasMezo() {
        beallitasCsend = true;
        try {
            beallitasMezoKitolt();
        } finally {
            beallitasCsend = false;
        }
    }

    private void beallitasMezoKitolt() {
        oradijMezo.setText(GipszArajanlatAblak.szam(beallitas.oradij));
        magViszonyMezo.setText(GipszArajanlatAblak.szam(beallitas.magassagViszonyitasM));
        magPotlekMezo.setText(GipszArajanlatAblak.szam(beallitas.magassagPotlek * 100d));
        magPlafonMezo.setText(GipszArajanlatAblak.szam(beallitas.magassagPlafonM));
        tavViszonyMezo.setText(GipszArajanlatAblak.szam(beallitas.tavolsagViszonyitasM));
        tavPotlekMezo.setText(GipszArajanlatAblak.szam(beallitas.tavolsagPotlek * 100d));
        tavPlafonMezo.setText(GipszArajanlatAblak.szam(beallitas.tavolsagPlafonM));
        emeletPotlekMezo.setText(GipszArajanlatAblak.szam(beallitas.emeletPotlek * 100d));
        sebessegMezo.setText(GipszArajanlatAblak.szam(beallitas.utazasKmPerOra));
        ingyenesUtazasMezo.setText(GipszArajanlatAblak.szam(beallitas.ingyenesUtazasKm));
        napiOraMezo.setText(GipszArajanlatAblak.szam(beallitas.napiOra > 0 ? beallitas.napiOra : 8));
        hulladekMezo.setText(GipszArajanlatAblak.szam(beallitas.hulladek * 100d));
        kontenerM3Mezo.setText(GipszArajanlatAblak.szam(beallitas.kontenerM3));
        kontenerFtMezo.setText(GipszArajanlatAblak.szam(beallitas.kontenerFt));
        pakolasMezo.setText(GipszArajanlatAblak.szam(beallitas.pakolasOraPerM3));
        elszallitasMezo.setText(GipszArajanlatAblak.szam(beallitas.elszallitasFtPerM3));
        afaMezo.setText(GipszArajanlatAblak.szam(beallitas.afaSzazalek));
    }

    private void ujNorma() {
        szerkesztesLezar();
        GipszNorma n = new GipszNorma();
        n.kategoria = "";
        n.kod = "";
        n.nev = "";
        n.egyseg = "m2";
        n.oraPerEgyseg = 0;
        n.hulladek = 0;
        n.alakSzorzo = 1;
        n.q2Benne = false;
        n.aktiv = true;
        n.oszlopKiosztasM = 0;
        n.lapOldal = 0;
        n.lapReteg = 0;
        n.sorrend = normak.size() + 1;
        n.anyagok = new ArrayList<>();
        normak.add(n);
        jelol(n);
        int sor = normak.size() - 1;
        normaModell.fireTableRowsInserted(sor, sor);
        normaTabla.setRowSelectionInterval(sor, sor);
        normaTabla.scrollRectToVisible(normaTabla.getCellRect(sor, 0, true));
    }

    private void anyagHozzaad() {
        szerkesztesLezar();
        GipszNorma n = kijeloltNorma();
        if (n == null) {
            info("Válasszon normát.");
            return;
        }
        if (n.anyagok == null) {
            n.anyagok = new ArrayList<>();
        }
        GipszNormaAnyag a = new GipszNormaAnyag();
        a.normaId = n.id;
        a.nev = "";
        a.egyseg = "db";
        a.mennyisegPerEgyseg = 0;
        a.egysegar = 0;
        a.hulladek = 0;
        n.anyagok.add(a);
        jelol(n);
        anyagModell.fireTableRowsInserted(n.anyagok.size() - 1, n.anyagok.size() - 1);
    }

    private void anyagTorol() {
        szerkesztesLezar();
        GipszNorma n = kijeloltNorma();
        int row = anyagTabla.getSelectedRow();
        if (n == null || n.anyagok == null || row < 0 || row >= n.anyagok.size()) {
            info("Válasszon anyag sort.");
            return;
        }
        n.anyagok.remove(row);
        jelol(n);
        anyagModell.fireTableDataChanged();
    }

    private void mentes() {
        if (tarolo == null) {
            hiba("Az adattár nem elérhető.");
            return;
        }
        szerkesztesLezar();
        try {
            beallitasOlvas();
            tarolo.mentesBeallitas(beallitas);
            List<GipszNorma> masolat = new ArrayList<>(modositott);
            for (GipszNorma n : masolat) {
                if (n.anyagok == null) {
                    n.anyagok = new ArrayList<>();
                }
                int sorrend = -1;
                for (int i = 0; i < normak.size(); i++) {
                    if (normak.get(i) == n) {
                        sorrend = i;
                        break;
                    }
                }
                if (sorrend >= 0) {
                    n.sorrend = sorrend + 1;
                }
                tarolo.mentesNorma(n);
            }
            modositott.clear();
            List<GipszNorma> mind = tarolo.mindenNorma();
            normak.clear();
            if (mind != null) {
                for (GipszNorma n : mind) {
                    if (n != null) {
                        if (n.anyagok == null) {
                            n.anyagok = new ArrayList<>();
                        }
                        normak.add(n);
                    }
                }
            }
            normaModell.fireTableDataChanged();
            if (!normak.isEmpty()) {
                normaTabla.setRowSelectionInterval(0, 0);
            }
            anyagFrissit();
            info("Beállítások és a módosított normák mentve.");
            if (mentve != null) {
                mentve.run();
            }
        } catch (Exception ex) {
            hiba(ex);
        }
    }

    private void beallitasOlvas() {
        beallitas.oradij = kotelezo(oradijMezo, "Alap óradíj");
        beallitas.magassagViszonyitasM = kotelezo(magViszonyMezo, "Munkamagasság viszonyítás");
        beallitas.magassagPotlek = kotelezo(magPotlekMezo, "Munkamagasság pótlék") / 100d;
        beallitas.magassagPlafonM = kotelezo(magPlafonMezo, "Munkamagasság plafon");
        beallitas.tavolsagViszonyitasM = kotelezo(tavViszonyMezo, "Ingyenes vízszintes hordás");
        beallitas.tavolsagPotlek = kotelezo(tavPotlekMezo, "Vízszintes hordás pótlék") / 100d;
        beallitas.tavolsagPlafonM = kotelezo(tavPlafonMezo, "Vízszintes hordás plafon");
        beallitas.emeletPotlek = kotelezo(emeletPotlekMezo, "Emeletenkénti időpótlék") / 100d;
        beallitas.ingyenesUtazasKm = kotelezo(ingyenesUtazasMezo, "Ingyenes utazás");
        beallitas.utazasKmPerOra = kotelezo(sebessegMezo, "Utazási sebesség");
        beallitas.napiOra = kotelezo(napiOraMezo, "Napi munkaóra");
        beallitas.hulladek = kotelezo(hulladekMezo, "Alap hulladék") / 100d;
        beallitas.kontenerM3 = kotelezo(kontenerM3Mezo, "Konténer m3");
        beallitas.kontenerFt = kotelezo(kontenerFtMezo, "Konténer Ft/db");
        beallitas.pakolasOraPerM3 = kotelezo(pakolasMezo, "Pakolás óra/m3");
        beallitas.elszallitasFtPerM3 = kotelezo(elszallitasMezo, "Elszállítás Ft/m3");
        beallitas.afaSzazalek = kotelezo(afaMezo, "Alap ÁFA");
    }

    private double kotelezo(JTextField mezo, String cim) {
        Double v = GipszArajanlatAblak.olvas(mezo.getText());
        if (v == null) {
            throw new IllegalArgumentException("Hiányzó vagy hibás szám: " + cim);
        }
        return v;
    }

    private void anyagFrissit() {
        if (anyagTabla.isEditing() && anyagTabla.getCellEditor() != null) {
            anyagTabla.getCellEditor().stopCellEditing();
        }
        anyagModell.fireTableDataChanged();
        anyagOsszegFrissit();
    }

    private GipszNorma kijeloltNorma() {
        int row = normaTabla.getSelectedRow();
        if (row < 0 || row >= normak.size()) {
            return null;
        }
        return normak.get(normaTabla.convertRowIndexToModel(row));
    }

    private void jelol(GipszNorma n) {
        if (n == null) {
            return;
        }
        for (GipszNorma x : modositott) {
            if (x == n) {
                return;
            }
        }
        modositott.add(n);
    }

    private void szerkesztesLezar() {
        if (normaTabla.isEditing() && normaTabla.getCellEditor() != null) {
            normaTabla.getCellEditor().stopCellEditing();
        }
        if (anyagTabla.isEditing() && anyagTabla.getCellEditor() != null) {
            anyagTabla.getCellEditor().stopCellEditing();
        }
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
        JOptionPane.showMessageDialog(szulo, uzenet, "Gipszkarton normák", JOptionPane.INFORMATION_MESSAGE);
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

    private static int sor(JPanel panel, int y, String cim, JComponent mezo) {
        GridBagConstraints c = new GridBagConstraints();
        c.gridx = 0;
        c.gridy = y;
        c.anchor = GridBagConstraints.WEST;
        c.insets = new Insets(3, 8, 3, 8);
        c.weightx = 0;
        panel.add(new JLabel(cim), c);
        c.gridx = 1;
        c.weightx = 1;
        c.fill = GridBagConstraints.HORIZONTAL;
        panel.add(mezo, c);
        return y + 1;
    }

    private static JButton gomb(String szoveg, Runnable tevekenyseg) {
        JButton gomb = new JButton(szoveg);
        gomb.addActionListener(e -> tevekenyseg.run());
        return gomb;
    }

    private final class NormaModell extends AbstractTableModel {
        @Override
        public int getRowCount() {
            return normak.size();
        }

        @Override
        public int getColumnCount() {
            return NORMA_OSZLOP.length;
        }

        @Override
        public String getColumnName(int column) {
            return NORMA_OSZLOP[column];
        }

        @Override
        public Class<?> getColumnClass(int columnIndex) {
            return columnIndex == 0 ? Boolean.class : String.class;
        }

        @Override
        public boolean isCellEditable(int rowIndex, int columnIndex) {
            return rowIndex >= 0 && rowIndex < normak.size();
        }

        @Override
        public Object getValueAt(int rowIndex, int columnIndex) {
            GipszNorma n = normak.get(rowIndex);
            switch (columnIndex) {
                case 0:
                    return n.aktiv;
                case 1:
                    return n.kategoria == null ? "" : n.kategoria;
                case 2:
                    return n.kod == null ? "" : n.kod;
                case 3:
                    return n.nev == null ? "" : n.nev;
                case 4:
                    return n.egyseg == null ? "" : n.egyseg;
                case 5:
                    return GipszArajanlatAblak.szam(n.oraPerEgyseg);
                case 6:
                    return GipszArajanlatAblak.szam(effektivHulladek(n) * 100d);
                case 7:
                    return GipszArajanlatAblak.szam(n.alakSzorzo);
                case 8:
                    return GipszArajanlatAblak.szam(n.oszlopKiosztasM);
                case 9:
                    return Integer.toString(n.lapOldal);
                case 10:
                    return Integer.toString(n.lapReteg);
                default:
                    return "";
            }
        }

        @Override
        public void setValueAt(Object aValue, int rowIndex, int columnIndex) {
            if (rowIndex < 0 || rowIndex >= normak.size()) {
                return;
            }
            GipszNorma n = normak.get(rowIndex);
            String szoveg = aValue == null ? "" : String.valueOf(aValue).trim();
            switch (columnIndex) {
                case 0:
                    n.aktiv = aValue instanceof Boolean ? (Boolean) aValue : Boolean.parseBoolean(szoveg);
                    break;
                case 1:
                    n.kategoria = szoveg;
                    break;
                case 2:
                    n.kod = szoveg;
                    break;
                case 3:
                    n.nev = szoveg;
                    break;
                case 4:
                    n.egyseg = szoveg;
                    break;
                case 5:
                    Double ora = GipszArajanlatAblak.olvas(szoveg);
                    if (ora != null) {
                        n.oraPerEgyseg = ora;
                    }
                    break;
                case 6:
                    Double hull = GipszArajanlatAblak.olvas(szoveg);
                    if (hull != null) {
                        double alap = alapHulladekMost() * 100d;
                        if (!n.hulladekSajat && Math.abs(hull - alap) < 0.05d) {
                            n.hulladek = alapHulladekMost();
                        } else {
                            n.hulladekSajat = true;
                            n.hulladek = Math.max(0, hull / 100d);
                        }
                    }
                    break;
                case 7:
                    Double alak = GipszArajanlatAblak.olvas(szoveg);
                    if (alak != null) {
                        n.alakSzorzo = alak;
                    }
                    break;
                case 8:
                    Double kioszt = GipszArajanlatAblak.olvas(szoveg);
                    if (kioszt != null) {
                        n.oszlopKiosztasM = kioszt;
                    }
                    break;
                case 9:
                    Integer oldal = GipszArajanlatAblak.egesz(szoveg);
                    if (oldal != null) {
                        n.lapOldal = oldal;
                    }
                    break;
                case 10:
                    Integer reteg = GipszArajanlatAblak.egesz(szoveg);
                    if (reteg != null) {
                        n.lapReteg = reteg;
                    }
                    break;
                default:
                    return;
            }
            jelol(n);
            if (columnIndex == 6 || columnIndex == 9 || columnIndex == 10) {
                anyagFrissit();
            }
        }
    }

    private double effektivHulladek(GipszNorma n) {
        if (n != null && n.hulladekSajat) {
            return Math.max(0, n.hulladek);
        }
        return alapHulladekMost();
    }

    private double alapHulladekMost() {
        Double szazalek = GipszArajanlatAblak.olvas(hulladekMezo.getText());
        if (szazalek == null) {
            return beallitas == null || beallitas.hulladek < 0 ? 0.05 : beallitas.hulladek;
        }
        return Math.max(0, szazalek / 100d);
    }

    private final class AnyagModell extends AbstractTableModel {
        private List<GipszNormaAnyag> anyagok() {
            GipszNorma n = kijeloltNorma();
            if (n == null || n.anyagok == null) {
                return java.util.Collections.emptyList();
            }
            return n.anyagok;
        }

        @Override
        public int getRowCount() {
            return anyagok().size();
        }

        @Override
        public int getColumnCount() {
            return ANYAG_OSZLOP.length;
        }

        @Override
        public String getColumnName(int column) {
            return ANYAG_OSZLOP[column];
        }

        @Override
        public boolean isCellEditable(int rowIndex, int columnIndex) {
            return (columnIndex == 1 || columnIndex == 3) && rowIndex >= 0 && rowIndex < anyagok().size();
        }

        @Override
        public Object getValueAt(int rowIndex, int columnIndex) {
            GipszNormaAnyag a = anyagok().get(rowIndex);
            GipszNorma n = kijeloltNorma();
            switch (columnIndex) {
                case 0:
                    if (a.termekId != null && a.termekNev != null && !a.termekNev.isBlank()) {
                        return a.termekNev;
                    }
                    return "nincs párosított termék";
                case 1:
                    return a.megjelenitoEgyseg();
                case 2:
                    return mennyisegSzoveg(n, a);
                case 3:
                    if (a.beszallitoId == null) {
                        return "Alapértelmezett";
                    }
                    return a.beszallitoNev == null || a.beszallitoNev.isBlank()
                            ? "Alapértelmezett" : a.beszallitoNev;
                case 4:
                    return GipszArajanlatAblak.szam(a.megjelenitoAr());
                case 5:
                    Double menny = fixMennyiseg(n, a);
                    if (menny == null) {
                        return "mérettől függ";
                    }
                    return GipszArajanlatAblak.ft(a.sorFt(menny));
                default:
                    return "";
            }
        }

        @Override
        public void setValueAt(Object aValue, int rowIndex, int columnIndex) {
            List<GipszNormaAnyag> lista = anyagok();
            if (rowIndex < 0 || rowIndex >= lista.size()) {
                return;
            }
            GipszNormaAnyag a = lista.get(rowIndex);
            String szoveg = aValue == null ? "" : String.valueOf(aValue).trim();
            if (columnIndex == 1) {
                if (!szoveg.isEmpty()) {
                    a.arEgyseg = szoveg;
                    jelol(kijeloltNorma());
                    fireTableRowsUpdated(rowIndex, rowIndex);
                }
                return;
            }
            if (columnIndex != 3) {
                return;
            }
            if (szoveg.isEmpty() || "Alapértelmezett".equals(szoveg)) {
                a.beszallitoId = null;
                a.beszallitoNev = "";
            } else {
                a.beszallitoId = null;
                a.beszallitoNev = "";
                for (GipszTermekParosito.Beszallito beszallito : beszallitok) {
                    if (szoveg.equals(beszallito.nev)) {
                        a.beszallitoId = beszallito.id;
                        a.beszallitoNev = beszallito.nev;
                        break;
                    }
                }
            }
            jelol(kijeloltNorma());
        }
    }

    private String mennyisegSzoveg(GipszNorma n, GipszNormaAnyag a) {
        String szerep = szerep(a);
        if ("TIPLI".equals(szerep)) {
            return GipszArajanlatAblak.szam(a.mennyisegPerEgyseg) + " / fm vezető";
        }
        Double menny = fixMennyiseg(n, a);
        if (menny == null) {
            return "kiosztás szerint";
        }
        double megjelenitett = menny;
        if (a.nagyEgyseg() && a.atvalto > 0) {
            megjelenitett = menny / a.atvalto;
        }
        return GipszArajanlatAblak.szam(megjelenitett);
    }

    private Double fixMennyiseg(GipszNorma n, GipszNormaAnyag a) {
        String szerep = szerep(a);
        if (n != null && n.oszlopKiosztasM > 0 && ("OSZLOP".equals(szerep) || "VEZETO".equals(szerep))) {
            return null;
        }
        if ("TIPLI".equals(szerep)) {
            return null;
        }
        boolean koteselem = szerep.startsWith("CSAVAR") || "LEMEZCSAVAR".equals(szerep) || "FUGESZTO".equals(szerep);
        double szorzo = koteselem ? 1d : 1d + effektivHulladek(n);
        if (n != null && "LAP".equals(szerep) && n.lapOldal > 0 && n.lapReteg > 0) {
            return n.lapOldal * (double) n.lapReteg * szorzo;
        }
        return a.mennyisegPerEgyseg * szorzo;
    }

    private static String szerep(GipszNormaAnyag a) {
        return a.szerep == null ? "" : a.szerep.trim().toUpperCase(java.util.Locale.ROOT);
    }

    private void anyagOsszegFrissit() {
        GipszNorma n = kijeloltNorma();
        double osszeg = 0;
        if (n != null && n.anyagok != null) {
            for (GipszNormaAnyag a : n.anyagok) {
                if (a == null) {
                    continue;
                }
                Double menny = fixMennyiseg(n, a);
                if (menny != null) {
                    osszeg += a.sorFt(menny);
                }
            }
        }
        anyagOsszeg.setText("Anyagár összesen: " + GipszArajanlatAblak.ft(osszeg) + " / egység");
    }

    private void anyagListabol() {
        GipszNorma n = kijeloltNorma();
        if (n == null || tarolo == null) {
            info("Válasszon normát.");
            return;
        }
        List<GipszTarolo.TermekSor> termekek;
        List<GipszTarolo.KategoriaSor> kategoriak;
        try {
            termekek = tarolo.termekSorok();
            kategoriak = tarolo.kategoriak();
        } catch (RuntimeException ex) {
            hiba(ex);
            return;
        }
        JTree fa = new JTree(new DefaultTreeModel(termekFa(kategoriak, termekek, "")));
        fa.setRootVisible(false);
        fa.setShowsRootHandles(true);
        JTextField keres = new JTextField();
        keres.getDocument().addDocumentListener(new DocumentListener() {
            private void szur() {
                String q = keres.getText() == null ? "" : keres.getText().trim().toLowerCase(java.util.Locale.ROOT);
                ((DefaultTreeModel) fa.getModel()).setRoot(termekFa(kategoriak, termekek, q));
                for (int i = 0; i < fa.getRowCount(); i++) {
                    fa.expandRow(i);
                }
            }

            @Override
            public void insertUpdate(DocumentEvent e) {
                szur();
            }

            @Override
            public void removeUpdate(DocumentEvent e) {
                szur();
            }

            @Override
            public void changedUpdate(DocumentEvent e) {
                szur();
            }
        });
        JTextField menny = new JTextField("1");
        JComboBox<String> egysegValaszto = new JComboBox<>();
        JComboBox<String> besz = new JComboBox<>();
        besz.addItem("Alapértelmezett");
        for (GipszTermekParosito.Beszallito b : beszallitok) {
            if (b.nev != null && !b.nev.isBlank()) {
                besz.addItem(b.nev);
            }
        }
        fa.addTreeSelectionListener(e -> {
            egysegValaszto.removeAllItems();
            Object utolso = fa.getLastSelectedPathComponent();
            if (!(utolso instanceof DefaultMutableTreeNode)) {
                return;
            }
            Object adat = ((DefaultMutableTreeNode) utolso).getUserObject();
            if (adat instanceof GipszTarolo.TermekSor) {
                GipszTarolo.TermekSor termek = (GipszTarolo.TermekSor) adat;
                hozzaEgyseg(egysegValaszto, termek.egyseg2);
                hozzaEgyseg(egysegValaszto, termek.egyseg);
            }
        });
        JPanel panel = new JPanel(new BorderLayout(0, 6));
        panel.add(keres, BorderLayout.NORTH);
        panel.add(new JScrollPane(fa), BorderLayout.CENTER);
        JPanel also = new JPanel(new GridBagLayout());
        GridBagConstraints c = new GridBagConstraints();
        c.gridx = 0;
        c.gridy = 0;
        c.anchor = GridBagConstraints.WEST;
        c.insets = new Insets(4, 4, 4, 4);
        also.add(new JLabel("Mennyiség / egység"), c);
        c.gridx = 1;
        c.fill = GridBagConstraints.HORIZONTAL;
        c.weightx = 1;
        also.add(menny, c);
        c.gridx = 0;
        c.gridy = 1;
        c.weightx = 0;
        c.fill = GridBagConstraints.NONE;
        also.add(new JLabel("Egység"), c);
        c.gridx = 1;
        c.fill = GridBagConstraints.HORIZONTAL;
        c.weightx = 1;
        also.add(egysegValaszto, c);
        c.gridx = 0;
        c.gridy = 2;
        c.weightx = 0;
        c.fill = GridBagConstraints.NONE;
        also.add(new JLabel("Beszállító"), c);
        c.gridx = 1;
        c.fill = GridBagConstraints.HORIZONTAL;
        c.weightx = 1;
        also.add(besz, c);
        panel.add(also, BorderLayout.SOUTH);
        panel.setPreferredSize(new Dimension(560, 460));
        int valasz = JOptionPane.showConfirmDialog(this, panel, "Anyag a listából",
                JOptionPane.OK_CANCEL_OPTION, JOptionPane.PLAIN_MESSAGE);
        Object kijelolt = fa.getLastSelectedPathComponent();
        GipszTarolo.TermekSor termek = null;
        if (kijelolt instanceof DefaultMutableTreeNode
                && ((DefaultMutableTreeNode) kijelolt).getUserObject() instanceof GipszTarolo.TermekSor) {
            termek = (GipszTarolo.TermekSor) ((DefaultMutableTreeNode) kijelolt).getUserObject();
        }
        if (valasz != JOptionPane.OK_OPTION || termek == null) {
            return;
        }
        Double mennyiseg = GipszArajanlatAblak.olvas(menny.getText());
        if (mennyiseg == null) {
            hiba("A mennyiség szám legyen.");
            return;
        }
        GipszNormaAnyag anyag = new GipszNormaAnyag();
        anyag.normaId = n.id;
        anyag.termekId = termek.id;
        anyag.termekNev = termek.nev;
        String kis = tisztitEgyseg(termek.egyseg2);
        if (kis.isBlank()) {
            kis = tisztitEgyseg(termek.egyseg);
        }
        anyag.egyseg = kis;
        anyag.egysegFo = tisztitEgyseg(termek.egyseg);
        anyag.egysegMasodik = tisztitEgyseg(termek.egyseg2);
        anyag.atvalto = termek.atvalto;
        Object valasztottEgyseg = egysegValaszto.getSelectedItem();
        anyag.arEgyseg = valasztottEgyseg == null || String.valueOf(valasztottEgyseg).isBlank()
                ? kis : tisztitEgyseg(String.valueOf(valasztottEgyseg));
        anyag.mennyisegPerEgyseg = mennyiseg;
        anyag.szerep = szerepTermekbol(termek.nev);
        String beszNev = besz.getSelectedItem() == null ? "" : String.valueOf(besz.getSelectedItem());
        if (!"Alapértelmezett".equals(beszNev)) {
            for (GipszTermekParosito.Beszallito b : beszallitok) {
                if (beszNev.equals(b.nev)) {
                    anyag.beszallitoId = b.id;
                    anyag.beszallitoNev = b.nev;
                    break;
                }
            }
        }
        if (n.anyagok == null) {
            n.anyagok = new ArrayList<>();
        }
        n.anyagok.add(anyag);
        jelol(n);
        try {
            tarolo.mentesNorma(n);
        } catch (RuntimeException ex) {
            hiba(ex);
            return;
        }
        if (mentve != null) {
            mentve.run();
        }
        frissNorma(n.id);
    }

    private static void hozzaEgyseg(JComboBox<String> combo, String egyseg) {
        String tiszta = tisztitEgyseg(egyseg);
        if (tiszta.isBlank()) {
            return;
        }
        for (int i = 0; i < combo.getItemCount(); i++) {
            if (tiszta.equalsIgnoreCase(combo.getItemAt(i))) {
                return;
            }
        }
        combo.addItem(tiszta);
    }

    private static String tisztitEgyseg(String szoveg) {
        if (szoveg == null || szoveg.isBlank()) {
            return "";
        }
        String csupasz = szoveg.replaceAll("(?i)<[^>]+>", "").replace("&nbsp;", " ").trim();
        if (csupasz.equalsIgnoreCase("m2") || csupasz.equalsIgnoreCase("m²")) {
            return "m²";
        }
        return csupasz;
    }

    private DefaultMutableTreeNode termekFa(List<GipszTarolo.KategoriaSor> kategoriak,
            List<GipszTarolo.TermekSor> termekek, String szuro) {
        DefaultMutableTreeNode gyoker = new DefaultMutableTreeNode("Termékek");
        java.util.Map<Integer, DefaultMutableTreeNode> csomopok = new java.util.LinkedHashMap<>();
        java.util.Map<Integer, GipszTarolo.KategoriaSor> szerintId = new java.util.HashMap<>();
        if (kategoriak != null) {
            for (GipszTarolo.KategoriaSor kat : kategoriak) {
                if (kat == null) {
                    continue;
                }
                szerintId.put(kat.id, kat);
                csomopok.put(kat.id, new DefaultMutableTreeNode(kat));
            }
            for (GipszTarolo.KategoriaSor kat : kategoriak) {
                if (kat == null) {
                    continue;
                }
                DefaultMutableTreeNode csomop = csomopok.get(kat.id);
                DefaultMutableTreeNode szulo = csomopok.get(kat.fomappa);
                if (szulo == null || kat.fomappa == kat.id) {
                    gyoker.add(csomop);
                } else {
                    szulo.add(csomop);
                }
            }
        }
        String q = szuro == null ? "" : szuro;
        if (termekek != null) {
            for (GipszTarolo.TermekSor termek : termekek) {
                if (termek == null) {
                    continue;
                }
                if (!q.isEmpty() && !termek.nev.toLowerCase(java.util.Locale.ROOT).contains(q)) {
                    continue;
                }
                DefaultMutableTreeNode szulo = csomopok.get(termek.kategoria);
                if (szulo == null) {
                    szulo = gyoker;
                }
                szulo.add(new DefaultMutableTreeNode(termek));
            }
        }
        if (!q.isEmpty()) {
            metsziUres(gyoker);
        }
        return gyoker;
    }

    private static void metsziUres(DefaultMutableTreeNode csomop) {
        for (int i = csomop.getChildCount() - 1; i >= 0; i--) {
            DefaultMutableTreeNode gyerek = (DefaultMutableTreeNode) csomop.getChildAt(i);
            metsziUres(gyerek);
            Object adat = gyerek.getUserObject();
            if (!(adat instanceof GipszTarolo.TermekSor) && gyerek.getChildCount() == 0) {
                csomop.remove(i);
            }
        }
    }

    private void kapcsolatTorol() {
        GipszNorma n = kijeloltNorma();
        int row = anyagTabla.getSelectedRow();
        if (n == null || n.anyagok == null || row < 0 || row >= n.anyagok.size()) {
            info("Válasszon anyagkapcsolatot.");
            return;
        }
        n.anyagok.remove(row);
        jelol(n);
        try {
            tarolo.mentesNorma(n);
        } catch (RuntimeException ex) {
            hiba(ex);
            return;
        }
        if (mentve != null) {
            mentve.run();
        }
        frissNorma(n.id);
    }

    private void frissNorma(int id) {
        int kivalasztott = -1;
        List<GipszNorma> mind = tarolo.mindenNorma();
        for (int i = 0; i < normak.size(); i++) {
            if (normak.get(i).id == id) {
                for (GipszNorma uj : mind) {
                    if (uj != null && uj.id == id) {
                        normak.set(i, uj);
                        break;
                    }
                }
                kivalasztott = i;
                break;
            }
        }
        if (kivalasztott >= 0) {
            normaTabla.setRowSelectionInterval(kivalasztott, kivalasztott);
        }
        anyagFrissit();
    }

    private static String szerepTermekbol(String nev) {
        String kulcs = nev == null ? "" : nev.toLowerCase(java.util.Locale.ROOT);
        if (kulcs.contains("3,5 x 25") || kulcs.contains("3,5x25")) {
            return "CSAVAR25";
        }
        if (kulcs.contains("3,5 x 35") || kulcs.contains("3,5x35")) {
            return "CSAVAR35";
        }
        if (kulcs.contains("3,5 x 45") || kulcs.contains("3,5x45") || kulcs.contains("3,5 x 55")) {
            return "CSAVAR45";
        }
        if (kulcs.contains("4,2 x 13") || kulcs.contains("opel")) {
            return "LEMEZCSAVAR";
        }
        if (kulcs.contains("beüt") || kulcs.contains("tipli")) {
            return "TIPLI";
        }
        if (kulcs.contains("függeszt") || kulcs.contains("fugesz")) {
            return "FUGESZTO";
        }
        if (kulcs.contains("rb ") || kulcs.contains("gipszkarton") || kulcs.contains("karton")) {
            return "LAP";
        }
        if (kulcs.contains("cw ") || kulcs.startsWith("cd ")) {
            return "OSZLOP";
        }
        if (kulcs.contains("uw ") || kulcs.startsWith("ud ")) {
            return "VEZETO";
        }
        if (kulcs.contains("ursa") || kulcs.contains("rockwool") || kulcs.contains("gyapot")) {
            return "GYAPOT";
        }
        if (kulcs.contains("glett") || kulcs.contains("hézag")) {
            return "GLETT";
        }
        if (kulcs.contains("élvéd")) {
            return "ELVEDO";
        }
        return "EGYEB";
    }
}
