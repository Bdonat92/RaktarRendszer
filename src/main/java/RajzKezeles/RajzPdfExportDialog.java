package RajzKezeles;

import FoSzal.KezeloFelulet;
import RajzKezeles.MegjelenitesTar.FaBejegyzes;
import RajzKezeles.RajzMegjelenitesService.EszkozTipusSor;
import java.awt.BorderLayout;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.GridLayout;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.io.File;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JCheckBox;
import javax.swing.JComboBox;
import javax.swing.JDialog;
import javax.swing.JFileChooser;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTextField;
import javax.swing.JTree;
import javax.swing.SwingUtilities;
import javax.swing.filechooser.FileNameExtensionFilter;
import javax.swing.tree.DefaultMutableTreeNode;
import javax.swing.tree.DefaultTreeCellRenderer;
import javax.swing.tree.DefaultTreeModel;
import javax.swing.tree.TreePath;

public final class RajzPdfExportDialog extends JDialog {

    private final JTextField txtFajl = new JTextField(36);
    private final JCheckBox chkVonalak = new JCheckBox("Falak / vonalak", true);
    private final JCheckBox chkFeluletek = new JCheckBox("Felületek", true);
    private final JCheckBox chkIkonok = new JCheckBox("Ikonok", true);
    private final JCheckBox chkJelolok = new JCheckBox("Infó / figyelmeztetés", true);
    private final JCheckBox chkSegedHatter = new JCheckBox("Segéd- és háttérrajz elemek", true);
    private final JCheckBox chkSzoveg = new JCheckBox("Szöveg", true);
    private final JCheckBox chkKapcsolatok = new JCheckBox("Kapcsolatok (íves segédek)", true);
    private final JCheckBox chkFalNezetOldalak = new JCheckBox("Falnézet oldalak hozzáadása", true);
    private final JCheckBox chkFalSzamozas = new JCheckBox("Falnézetek számozása az alaprajzon", true);
    private final JCheckBox chkFalIranyCimkek = new JCheckBox("Falirány feliratok (B/J)", true);
    private final JCheckBox chkCsakRajzonMegjelenitett = new JCheckBox(
            "Csak a rajzon megjelenített eszközök", false);

    private final JTree megjelenitesFa = new JTree();
    private JScrollPane megjelenitesGorgeto;
    private final DefaultMutableTreeNode megjelenitesGyoker = new DefaultMutableTreeNode("Rajzon lévő eszköztípusok");
    private final DefaultTreeModel megjelenitesModell = new DefaultTreeModel(megjelenitesGyoker);

    private final Tervezo source;
    private final String munkaId;
    private final JComboBox<String> cmbSablon = new JComboBox<>();

    private Optional<RajzPdfExporter.ExportOptions> result = Optional.empty();

    private RajzPdfExportDialog(Component parent, File alapFajl, Tervezo source) {
        super(SwingUtilities.getWindowAncestor(parent), "Rajz PDF export", ModalityType.APPLICATION_MODAL);
        this.source = source;
        this.munkaId = RajzPdfExportSablonTar.projektAzonosito(source);
        setLayout(new BorderLayout(10, 10));
        setDefaultCloseOperation(DISPOSE_ON_CLOSE);

        if (alapFajl != null) {
            txtFajl.setText(alapFajl.getAbsolutePath());
        }

        JPanel fajlSor = new JPanel(new BorderLayout(6, 0));
        JButton btnTalloz = new JButton("Tallózás...");
        btnTalloz.addActionListener(e -> talloz(parent));
        fajlSor.add(new JLabel("Kimeneti PDF:"), BorderLayout.WEST);
        fajlSor.add(txtFajl, BorderLayout.CENTER);
        fajlSor.add(btnTalloz, BorderLayout.EAST);

        JPanel sablonSor = new JPanel(new BorderLayout(6, 0));
        cmbSablon.setEditable(false);
        JButton btnSablonBetolt = new JButton("Sablon betöltése");
        JButton btnSablonMent = new JButton("Sablon mentése...");
        JButton btnSablonTorol = new JButton("Sablon törlése");
        btnSablonBetolt.addActionListener(e -> sablonBetolt());
        btnSablonMent.addActionListener(e -> sablonMent(parent));
        btnSablonTorol.addActionListener(e -> sablonTorol(parent));
        boolean vanProjekt = munkaId != null && !munkaId.isBlank();
        btnSablonBetolt.setEnabled(vanProjekt);
        btnSablonMent.setEnabled(vanProjekt);
        btnSablonTorol.setEnabled(vanProjekt);
        cmbSablon.setEnabled(vanProjekt);
        JPanel sablonGombok = new JPanel(new FlowLayout(FlowLayout.RIGHT, 6, 0));
        sablonGombok.add(btnSablonBetolt);
        sablonGombok.add(btnSablonMent);
        sablonGombok.add(btnSablonTorol);
        sablonSor.add(new JLabel("Sablon (projekt):"), BorderLayout.WEST);
        sablonSor.add(cmbSablon, BorderLayout.CENTER);
        sablonSor.add(sablonGombok, BorderLayout.EAST);
        if (!vanProjekt) {
            cmbSablon.addItem("(nincs projekt – sablon nem elérhető)");
        } else {
            frissitSablonLista();
        }

        JPanel felsőSorok = new JPanel(new BorderLayout(6, 6));
        felsőSorok.add(fajlSor, BorderLayout.NORTH);
        felsőSorok.add(sablonSor, BorderLayout.CENTER);

        JPanel tipusPanel = new JPanel(new GridLayout(0, 1, 4, 4));
        tipusPanel.setBorder(BorderFactory.createTitledBorder("Exportált eszközcsoportok"));
        tipusPanel.add(chkVonalak);
        tipusPanel.add(chkFeluletek);
        tipusPanel.add(chkIkonok);
        tipusPanel.add(chkJelolok);
        tipusPanel.add(chkSegedHatter);
        tipusPanel.add(chkSzoveg);
        tipusPanel.add(chkKapcsolatok);

        JPanel opcioPanel = new JPanel(new GridLayout(0, 1, 4, 4));
        opcioPanel.setBorder(BorderFactory.createTitledBorder("Falnézet"));
        opcioPanel.add(chkFalNezetOldalak);
        opcioPanel.add(chkFalSzamozas);
        opcioPanel.add(chkFalIranyCimkek);

        JPanel lathatosagPanel = new JPanel(new GridLayout(0, 1, 4, 4));
        lathatosagPanel.setBorder(BorderFactory.createTitledBorder("Láthatóság"));
        lathatosagPanel.add(chkCsakRajzonMegjelenitett);
        chkCsakRajzonMegjelenitett.addActionListener(e -> {
            if (chkCsakRajzonMegjelenitett.isSelected()) {
                toltMegjelenitesFaAzEloRajzbol(source);
            } else {
                toltMegjelenitesFa(source, true);
            }
            frissitMegjelenitesFaEngedelyezes();
        });

        JPanel balOldal = new JPanel(new BorderLayout(8, 8));
        balOldal.add(tipusPanel, BorderLayout.CENTER);
        JPanel alsoBal = new JPanel(new BorderLayout(4, 4));
        alsoBal.add(lathatosagPanel, BorderLayout.NORTH);
        alsoBal.add(opcioPanel, BorderLayout.SOUTH);
        balOldal.add(alsoBal, BorderLayout.SOUTH);

        JPanel megjelenitesPanel = buildMegjelenitesPanel(parent, source);

        JPanel center = new JPanel(new BorderLayout(10, 8));
        center.add(balOldal, BorderLayout.WEST);
        center.add(megjelenitesPanel, BorderLayout.CENTER);

        JPanel gombok = new JPanel(new FlowLayout(FlowLayout.RIGHT));
        JButton btnMegse = new JButton("Mégse");
        JButton btnExport = new JButton("Export");
        btnMegse.addActionListener(e -> dispose());
        btnExport.addActionListener(e -> elfogad(parent));
        gombok.add(btnMegse);
        gombok.add(btnExport);

        JPanel root = new JPanel(new BorderLayout(8, 8));
        root.setBorder(BorderFactory.createEmptyBorder(10, 10, 10, 10));
        root.add(felsőSorok, BorderLayout.NORTH);
        root.add(center, BorderLayout.CENTER);
        root.add(gombok, BorderLayout.SOUTH);
        add(root, BorderLayout.CENTER);
        frissitMegjelenitesFaEngedelyezes();
        pack();
        setLocationRelativeTo(parent);
    }

    private void frissitMegjelenitesFaEngedelyezes() {
        boolean rajzMod = chkCsakRajzonMegjelenitett.isSelected();
        if (megjelenitesGorgeto != null) {
            megjelenitesGorgeto.setEnabled(!rajzMod);
        }
        megjelenitesFa.setEnabled(!rajzMod);
    }

    private JPanel buildMegjelenitesPanel(Component parent, Tervezo source) {
        JPanel panel = new JPanel(new BorderLayout(4, 4));
        panel.setBorder(BorderFactory.createTitledBorder("Megjelenítés – eszköztípusok az exportban"));
        JLabel info = new JLabel("<html>Kattintás: típus ki / be az exportban.<br>"
                + "„Csak a rajzon megjelenített” bekapcsolva: a rajz aktuális állapota érvényes "
                + "(Megjelenítés panel + rejtett elemek).</html>");
        info.setBorder(BorderFactory.createEmptyBorder(0, 0, 4, 0));
        panel.add(info, BorderLayout.NORTH);

        megjelenitesFa.setModel(megjelenitesModell);
        megjelenitesFa.setRootVisible(false);
        megjelenitesFa.setShowsRootHandles(true);
        megjelenitesFa.setRowHeight(22);
        megjelenitesFa.setCellRenderer(new MegjelenitesCellRenderer());
        megjelenitesFa.addMouseListener(new MouseAdapter() {
            @Override
            public void mousePressed(MouseEvent e) {
                faKattintas(e);
            }
        });
        toltMegjelenitesFa(source, true);

        megjelenitesGorgeto = new JScrollPane(megjelenitesFa);
        megjelenitesGorgeto.setPreferredSize(new Dimension(280, 300));
        panel.add(megjelenitesGorgeto, BorderLayout.CENTER);
        return panel;
    }

    /** A rajz aktuális láthatósága (Megjelenítés panel / fa) – csak megjelenítéshez a fában. */
    private void toltMegjelenitesFaAzEloRajzbol(Tervezo source) {
        toltMegjelenitesFa(source, false);
    }

    /**
     * @param mindenLathatoExportra {@code true}: minden típus exportra jelölve (párbeszéd alap);
     *        {@code false}: a rajzon ténylegesen látható/rejtett állapot.
     */
    private void toltMegjelenitesFa(Tervezo source, boolean mindenLathatoExportra) {
        megjelenitesGyoker.removeAllChildren();
        KezeloFelulet fo = source != null ? source.FoAblak : null;
        if (source == null || fo == null || fo.mysql == null) {
            megjelenitesModell.reload();
            return;
        }
        Map<String, List<EszkozTipusSor>> kategoriak = RajzMegjelenitesService.osszesit(source, fo.mysql);
        for (Map.Entry<String, List<EszkozTipusSor>> bej : kategoriak.entrySet()) {
            List<EszkozTipusSor> sorok = bej.getValue();
            if (sorok == null || sorok.isEmpty()) {
                continue;
            }
            FaBejegyzes katBej = FaBejegyzes.kategoria(bej.getKey(), sorok);
            if (mindenLathatoExportra) {
                katBej.allitsLathatosag(true);
            }
            DefaultMutableTreeNode katNode = new DefaultMutableTreeNode(katBej);
            megjelenitesGyoker.add(katNode);
            for (EszkozTipusSor sor : sorok) {
                FaBejegyzes eszkBej = FaBejegyzes.eszkoz(sor);
                if (mindenLathatoExportra) {
                    eszkBej.allitsLathatosag(true);
                } else {
                    eszkBej.allitsLathatosag(sor.lathatoDb > 0);
                }
                katNode.add(new DefaultMutableTreeNode(eszkBej));
            }
            if (!mindenLathatoExportra && katNode.getUserObject() instanceof FaBejegyzes kat) {
                int lath = 0;
                for (int i = 0; i < katNode.getChildCount(); i++) {
                    Object gy = ((DefaultMutableTreeNode) katNode.getChildAt(i)).getUserObject();
                    if (gy instanceof FaBejegyzes gyBej) {
                        lath += gyBej.lathatoDb;
                    }
                }
                kat.lathatoDb = lath;
            }
        }
        megjelenitesModell.reload();
        for (int i = 0; i < megjelenitesFa.getRowCount(); i++) {
            megjelenitesFa.expandRow(i);
        }
    }

    private void faKattintas(MouseEvent e) {
        if (chkCsakRajzonMegjelenitett.isSelected()) {
            return;
        }
        TreePath path = megjelenitesFa.getPathForLocation(e.getX(), e.getY());
        if (path == null || !(path.getLastPathComponent() instanceof DefaultMutableTreeNode node)) {
            return;
        }
        if (!(node.getUserObject() instanceof FaBejegyzes bej) || bej.darab <= 0) {
            return;
        }
        boolean uj = !bej.teljesenLathato();
        if (bej.tipus == FaBejegyzes.Tipus.KATEGORIA) {
            bej.allitsLathatosag(uj);
            for (int i = 0; i < node.getChildCount(); i++) {
                DefaultMutableTreeNode gyNode = (DefaultMutableTreeNode) node.getChildAt(i);
                if (gyNode.getUserObject() instanceof FaBejegyzes gyBej) {
                    gyBej.allitsLathatosag(uj);
                    megjelenitesModell.nodeChanged(gyNode);
                }
            }
        } else {
            bej.allitsLathatosag(uj);
            DefaultMutableTreeNode szulo = (DefaultMutableTreeNode) node.getParent();
            if (szulo != null && szulo.getUserObject() instanceof FaBejegyzes katBej) {
                int lath = 0;
                for (int i = 0; i < szulo.getChildCount(); i++) {
                    Object gy = ((DefaultMutableTreeNode) szulo.getChildAt(i)).getUserObject();
                    if (gy instanceof FaBejegyzes gyBej) {
                        lath += gyBej.lathatoDb;
                    }
                }
                katBej.lathatoDb = lath;
                megjelenitesModell.nodeChanged(szulo);
            }
        }
        megjelenitesModell.nodeChanged(node);
    }

    /** A kikapcsolt eszköztípusok elem-id-jainak összegyűjtése (ezeket nem exportáljuk). */
    private Set<Integer> gyujtKizartElemIds() {
        Set<Integer> kizart = new LinkedHashSet<>();
        for (int k = 0; k < megjelenitesGyoker.getChildCount(); k++) {
            DefaultMutableTreeNode katNode = (DefaultMutableTreeNode) megjelenitesGyoker.getChildAt(k);
            for (int i = 0; i < katNode.getChildCount(); i++) {
                DefaultMutableTreeNode eszkNode = (DefaultMutableTreeNode) katNode.getChildAt(i);
                if (eszkNode.getUserObject() instanceof FaBejegyzes bej
                        && bej.teljesenRejtett() && bej.elemIds != null) {
                    kizart.addAll(bej.elemIds);
                }
            }
        }
        return kizart;
    }

    public static Optional<RajzPdfExporter.ExportOptions> showDialog(Component parent, File alapFajl, Tervezo source) {
        RajzPdfExportDialog dialog = new RajzPdfExportDialog(parent, alapFajl, source);
        dialog.setVisible(true);
        return dialog.result;
    }

    private void talloz(Component parent) {
        JFileChooser chooser = new JFileChooser();
        chooser.setFileFilter(new FileNameExtensionFilter("PDF fájl", "pdf"));
        if (!txtFajl.getText().trim().isEmpty()) {
            chooser.setSelectedFile(new File(txtFajl.getText().trim()));
        }
        if (chooser.showSaveDialog(parent) == JFileChooser.APPROVE_OPTION) {
            txtFajl.setText(pdfKiterjesztessel(chooser.getSelectedFile()).getAbsolutePath());
        }
    }

    private void elfogad(Component parent) {
        String path = txtFajl.getText().trim();
        if (path.isEmpty()) {
            JOptionPane.showMessageDialog(this, "Adj meg kimeneti PDF fájlt.", "PDF export", JOptionPane.WARNING_MESSAGE);
            return;
        }
        File cel = pdfKiterjesztessel(new File(path));
        Set<Integer> tipusok = new LinkedHashSet<>();
        if (chkVonalak.isSelected()) {
            tipusok.add(1);
            tipusok.add(2);
        }
        if (chkFeluletek.isSelected()) {
            tipusok.add(3);
        }
        if (chkIkonok.isSelected()) {
            tipusok.add(4);
        }
        if (chkJelolok.isSelected()) {
            tipusok.add(5);
            tipusok.add(6);
        }
        if (chkSegedHatter.isSelected()) {
            tipusok.add(RajzSegedvonal.TIPUS);
            tipusok.add(TervRajz.TIPUS_HATTER_TEGLALAP);
            tipusok.add(TervRajz.TIPUS_HATTER_KOR);
        }
        if (chkSzoveg.isSelected()) {
            tipusok.add(TervRajz.TIPUS_HATTER_SZOVEG);
        }
        if (chkKapcsolatok.isSelected()) {
            tipusok.add(RajzKapcsolatVonal.TIPUS);
        }
        if (tipusok.isEmpty()) {
            JOptionPane.showMessageDialog(parent, "Legalább egy eszközcsoportot válassz ki.", "PDF export",
                    JOptionPane.WARNING_MESSAGE);
            return;
        }
        boolean csakRajzon = chkCsakRajzonMegjelenitett.isSelected();
        result = Optional.of(new RajzPdfExporter.ExportOptions(
                cel, tipusok, chkFalNezetOldalak.isSelected(), chkFalSzamozas.isSelected(),
                chkFalIranyCimkek.isSelected(),
                csakRajzon ? java.util.Set.of() : gyujtKizartElemIds(),
                csakRajzon ? java.util.Set.of() : gyujtRejtettEszkozKulcsok(),
                csakRajzon));
        dispose();
    }

    /** Kikapcsolt eszköztípusok kulcsai (falnézet export – nem alaprajzi elem-id). */
    private Set<String> gyujtRejtettEszkozKulcsok() {
        Set<String> rejtett = new LinkedHashSet<>();
        for (int k = 0; k < megjelenitesGyoker.getChildCount(); k++) {
            DefaultMutableTreeNode katNode = (DefaultMutableTreeNode) megjelenitesGyoker.getChildAt(k);
            for (int i = 0; i < katNode.getChildCount(); i++) {
                DefaultMutableTreeNode eszkNode = (DefaultMutableTreeNode) katNode.getChildAt(i);
                if (eszkNode.getUserObject() instanceof FaBejegyzes bej
                        && bej.teljesenRejtett() && bej.eszkozNev != null) {
                    rejtett.add(RajzPdfExportSablonTar.eszkozKulcs(bej.kategoria, bej.eszkozNev));
                }
            }
        }
        return rejtett;
    }

    private void frissitSablonLista() {
        cmbSablon.removeAllItems();
        if (munkaId == null || munkaId.isBlank()) {
            return;
        }
        List<RajzPdfExportSablonTar.Sablon> lista = RajzPdfExportSablonTar.listaz(munkaId);
        if (lista.isEmpty()) {
            cmbSablon.addItem("(nincs mentett sablon)");
        } else {
            for (RajzPdfExportSablonTar.Sablon s : lista) {
                cmbSablon.addItem(s.nev);
            }
        }
    }

    private void sablonBetolt() {
        if (munkaId == null || munkaId.isBlank()) {
            return;
        }
        String nev = kivalasztottSablonNev();
        if (nev == null) {
            JOptionPane.showMessageDialog(this, "Válassz sablont a listából.", "PDF export sablon",
                    JOptionPane.INFORMATION_MESSAGE);
            return;
        }
        RajzPdfExportSablonTar.keres(munkaId, nev).ifPresentOrElse(this::alkalmazSablon,
                () -> JOptionPane.showMessageDialog(this, "A sablon nem található: " + nev, "PDF export sablon",
                        JOptionPane.WARNING_MESSAGE));
    }

    private void sablonMent(Component parent) {
        if (munkaId == null || munkaId.isBlank()) {
            JOptionPane.showMessageDialog(parent,
                    "A sablon csak projekthez (munkához) kötött rajznál menthető.\n"
                            + "Nyisd meg a rajzot egy munkából, vagy ellenőrizd a munka hozzárendelést.",
                    "PDF export sablon", JOptionPane.WARNING_MESSAGE);
            return;
        }
        String javasoltNev = kivalasztottSablonNev();
        String nev = (String) JOptionPane.showInputDialog(parent, "Sablon neve (ebben a projektben):",
                "PDF export sablon mentése", JOptionPane.QUESTION_MESSAGE, null, null, javasoltNev);
        if (nev == null) {
            return;
        }
        nev = nev.trim();
        if (nev.isEmpty()) {
            JOptionPane.showMessageDialog(parent, "A sablon neve nem lehet üres.", "PDF export sablon",
                    JOptionPane.WARNING_MESSAGE);
            return;
        }
        try {
            RajzPdfExportSablonTar.ment(munkaId, gyujtSablonAllapot(nev));
            frissitSablonLista();
            cmbSablon.setSelectedItem(nev);
            JOptionPane.showMessageDialog(parent, "Sablon elmentve: " + nev, "PDF export sablon",
                    JOptionPane.INFORMATION_MESSAGE);
        } catch (Exception ex) {
            JOptionPane.showMessageDialog(parent, "Sablon mentése sikertelen:\n" + ex.getMessage(),
                    "PDF export sablon", JOptionPane.ERROR_MESSAGE);
        }
    }

    private void sablonTorol(Component parent) {
        if (munkaId == null || munkaId.isBlank()) {
            return;
        }
        String nev = kivalasztottSablonNev();
        if (nev == null) {
            JOptionPane.showMessageDialog(parent, "Válassz törlendő sablont.", "PDF export sablon",
                    JOptionPane.INFORMATION_MESSAGE);
            return;
        }
        int valasz = JOptionPane.showConfirmDialog(parent, "Töröljük a „" + nev + "” sablont ebből a projektből?",
                "PDF export sablon törlése", JOptionPane.YES_NO_OPTION, JOptionPane.WARNING_MESSAGE);
        if (valasz != JOptionPane.YES_OPTION) {
            return;
        }
        try {
            if (RajzPdfExportSablonTar.torol(munkaId, nev)) {
                frissitSablonLista();
                JOptionPane.showMessageDialog(parent, "Sablon törölve.", "PDF export sablon",
                        JOptionPane.INFORMATION_MESSAGE);
            }
        } catch (Exception ex) {
            JOptionPane.showMessageDialog(parent, "Sablon törlése sikertelen:\n" + ex.getMessage(),
                    "PDF export sablon", JOptionPane.ERROR_MESSAGE);
        }
    }

    private String kivalasztottSablonNev() {
        Object sel = cmbSablon.getSelectedItem();
        if (sel == null) {
            return null;
        }
        String nev = String.valueOf(sel).trim();
        if (nev.isEmpty() || nev.startsWith("(")) {
            return null;
        }
        return nev;
    }

    private RajzPdfExportSablonTar.Sablon gyujtSablonAllapot(String nev) {
        RajzPdfExportSablonTar.Sablon s = new RajzPdfExportSablonTar.Sablon();
        s.nev = nev;
        s.kimenetiFajl = txtFajl.getText().trim();
        s.vonalak = chkVonalak.isSelected();
        s.feluletek = chkFeluletek.isSelected();
        s.ikonok = chkIkonok.isSelected();
        s.jelolok = chkJelolok.isSelected();
        s.segedHatter = chkSegedHatter.isSelected();
        s.szoveg = chkSzoveg.isSelected();
        s.kapcsolatok = chkKapcsolatok.isSelected();
        s.falNezetOldalak = chkFalNezetOldalak.isSelected();
        s.falSzamozas = chkFalSzamozas.isSelected();
        s.falIranyCimkek = chkFalIranyCimkek.isSelected();
        s.csakRajzonMegjelenitett = chkCsakRajzonMegjelenitett.isSelected();
        java.util.Set<String> rejtett = new LinkedHashSet<>();
        for (int k = 0; k < megjelenitesGyoker.getChildCount(); k++) {
            DefaultMutableTreeNode katNode = (DefaultMutableTreeNode) megjelenitesGyoker.getChildAt(k);
            for (int i = 0; i < katNode.getChildCount(); i++) {
                DefaultMutableTreeNode eszkNode = (DefaultMutableTreeNode) katNode.getChildAt(i);
                if (eszkNode.getUserObject() instanceof FaBejegyzes bej
                        && bej.teljesenRejtett() && bej.eszkozNev != null) {
                    rejtett.add(RajzPdfExportSablonTar.eszkozKulcs(bej.kategoria, bej.eszkozNev));
                }
            }
        }
        s.rejtettEszkozok = new java.util.ArrayList<>(rejtett);
        return s;
    }

    private void alkalmazSablon(RajzPdfExportSablonTar.Sablon s) {
        if (s.kimenetiFajl != null && !s.kimenetiFajl.isBlank()) {
            txtFajl.setText(s.kimenetiFajl.trim());
        }
        chkVonalak.setSelected(s.vonalak);
        chkFeluletek.setSelected(s.feluletek);
        chkIkonok.setSelected(s.ikonok);
        chkJelolok.setSelected(s.jelolok);
        chkSegedHatter.setSelected(s.segedHatter);
        chkSzoveg.setSelected(s.szoveg);
        chkKapcsolatok.setSelected(s.kapcsolatok);
        chkFalNezetOldalak.setSelected(s.falNezetOldalak);
        chkFalSzamozas.setSelected(s.falSzamozas);
        chkFalIranyCimkek.setSelected(s.falIranyCimkek);
        chkCsakRajzonMegjelenitett.setSelected(s.csakRajzonMegjelenitett);
        if (s.csakRajzonMegjelenitett) {
            toltMegjelenitesFaAzEloRajzbol(source);
        } else {
            toltMegjelenitesFa(source, true);
            java.util.Set<String> rejtett = s.rejtettEszkozok != null
                    ? new LinkedHashSet<>(s.rejtettEszkozok) : java.util.Set.of();
            alkalmazMegjelenitesSablon(rejtett);
        }
        frissitMegjelenitesFaEngedelyezes();
    }

    private void alkalmazMegjelenitesSablon(java.util.Set<String> rejtettEszkozok) {
        if (rejtettEszkozok == null || rejtettEszkozok.isEmpty()) {
            return;
        }
        for (int k = 0; k < megjelenitesGyoker.getChildCount(); k++) {
            DefaultMutableTreeNode katNode = (DefaultMutableTreeNode) megjelenitesGyoker.getChildAt(k);
            for (int i = 0; i < katNode.getChildCount(); i++) {
                DefaultMutableTreeNode eszkNode = (DefaultMutableTreeNode) katNode.getChildAt(i);
                if (!(eszkNode.getUserObject() instanceof FaBejegyzes bej) || bej.eszkozNev == null) {
                    continue;
                }
                String kulcs = RajzPdfExportSablonTar.eszkozKulcs(bej.kategoria, bej.eszkozNev);
                if (rejtettEszkozok.contains(kulcs)) {
                    bej.allitsLathatosag(false);
                    megjelenitesModell.nodeChanged(eszkNode);
                }
            }
            if (katNode.getUserObject() instanceof FaBejegyzes katBej) {
                int lath = 0;
                for (int i = 0; i < katNode.getChildCount(); i++) {
                    Object gy = ((DefaultMutableTreeNode) katNode.getChildAt(i)).getUserObject();
                    if (gy instanceof FaBejegyzes gyBej) {
                        lath += gyBej.lathatoDb;
                    }
                }
                katBej.lathatoDb = lath;
                megjelenitesModell.nodeChanged(katNode);
            }
        }
        megjelenitesFa.repaint();
    }

    private static File pdfKiterjesztessel(File f) {
        String p = f.getAbsolutePath();
        return p.toLowerCase().endsWith(".pdf") ? f : new File(p + ".pdf");
    }

    private static final class MegjelenitesCellRenderer extends DefaultTreeCellRenderer {
        private final JCheckBox jelolo = new JCheckBox();

        @Override
        public Component getTreeCellRendererComponent(JTree tree, Object value, boolean sel, boolean expanded,
                boolean leaf, int row, boolean hasFocus) {
            if (value instanceof DefaultMutableTreeNode dm && dm.getUserObject() instanceof FaBejegyzes bej) {
                jelolo.setText(bej.cimke);
                jelolo.setEnabled(bej.darab > 0);
                if (bej.darab <= 0) {
                    jelolo.setSelected(false);
                } else if (bej.teljesenLathato()) {
                    jelolo.setSelected(true);
                } else if (bej.teljesenRejtett()) {
                    jelolo.setSelected(false);
                } else {
                    jelolo.setSelected(true);
                    jelolo.setText(bej.cimke + " · vegyes");
                }
                return jelolo;
            }
            return super.getTreeCellRendererComponent(tree, value, sel, expanded, leaf, row, hasFocus);
        }
    }
}
