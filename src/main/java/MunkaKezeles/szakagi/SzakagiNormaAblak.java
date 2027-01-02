package MunkaKezeles.szakagi;

import FoSzal.KezeloFelulet;
import java.awt.BorderLayout;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.util.ArrayList;
import java.util.List;
import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JInternalFrame;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JSplitPane;
import javax.swing.JTable;
import javax.swing.JTextArea;
import javax.swing.JTextField;
import javax.swing.ListSelectionModel;
import javax.swing.border.EmptyBorder;
import javax.swing.table.AbstractTableModel;
import ui.theme.AppTheme;

/** Szakági normák: óra, hatókör, független anyaglista. */
public class SzakagiNormaAblak extends JInternalFrame {

    private final KezeloFelulet foAblak;
    private final SzakagiTarolo tarolo;
    private final NormaModell modell = new NormaModell();
    private final JTable tabla = new JTable(modell);
    private final JTextArea reszlet = new JTextArea();
    private List<SzakagiNorma> sorok = new ArrayList<>();

    public SzakagiNormaAblak(KezeloFelulet foAblak) {
        super("Szakági normák", true, true, true, true);
        this.foAblak = foAblak;
        this.tarolo = new SzakagiTarolo(foAblak.mysql);
        setName("SzakagiNormaAblak");
        setSize(1100, 680);
        setPreferredSize(new Dimension(1100, 680));
        setLocation(70, 36);
        felepit();
        betolt();
        AppTheme.styleFrameTree(this);
        beill();
    }

    private void felepit() {
        JPanel gyoker = new JPanel(new BorderLayout(8, 8));
        gyoker.setBorder(new EmptyBorder(8, 8, 8, 8));
        gyoker.add(new JLabel("<html>A munkadíj a kalkulációban mennyiség × óra/egység × óradíj. "
                + "Az anyag a független törzsből jön, nem a raktárból.</html>"), BorderLayout.NORTH);
        tabla.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        tabla.setRowHeight(24);
        tabla.getSelectionModel().addListSelectionListener(e -> {
            if (!e.getValueIsAdjusting()) {
                reszletFrissit();
            }
        });
        reszlet.setEditable(false);
        reszlet.setLineWrap(true);
        reszlet.setWrapStyleWord(true);
        JButton ment = new JButton("Óra mentése");
        ment.addActionListener(e -> oraMent());
        JPanel gomb = new JPanel(new FlowLayout(FlowLayout.LEFT));
        gomb.add(ment);
        JPanel bal = new JPanel(new BorderLayout());
        bal.add(new JScrollPane(tabla), BorderLayout.CENTER);
        bal.add(gomb, BorderLayout.SOUTH);
        JSplitPane oszt = new JSplitPane(JSplitPane.HORIZONTAL_SPLIT, bal, new JScrollPane(reszlet));
        oszt.setResizeWeight(0.58);
        gyoker.add(oszt, BorderLayout.CENTER);
        getContentPane().add(gyoker);
    }

    private void betolt() {
        try {
            sorok = tarolo.normak(false);
            modell.tolt(sorok);
            reszletFrissit();
        } catch (RuntimeException ex) {
            JOptionPane.showMessageDialog(this, ex.getMessage(), "Hiba", JOptionPane.ERROR_MESSAGE);
        }
    }

    private SzakagiNorma kijelolt() {
        int i = tabla.getSelectedRow();
        if (i < 0 || i >= sorok.size()) {
            return null;
        }
        return sorok.get(i);
    }

    private void reszletFrissit() {
        SzakagiNorma n = kijelolt();
        if (n == null) {
            reszlet.setText("Válasszon normát.");
            return;
        }
        StringBuilder sb = new StringBuilder();
        sb.append(n.kod).append("  ").append(n.nev).append('\n');
        sb.append("Ajánlati név: ").append(n.ajanlatNev).append('\n');
        sb.append("Szakág: ").append(n.szakag).append("  Kategória: ").append(n.kategoria).append('\n');
        sb.append("Egység: ").append(n.egyseg).append('\n');
        sb.append("Gép: ").append(n.gepTipus).append('\n');
        sb.append("Gépóra/egység: ").append(n.geporaPerEgyseg);
        sb.append("  Szakmunkásóra/egység: ").append(n.szakmunkasOraPerEgyseg);
        sb.append("  Óra/egység: ").append(n.oraPerEgyseg).append('\n');
        sb.append("Indoklás: ").append(n.oraIndoklas).append("\n\n");
        sb.append(n.megjegyzes).append("\n\nAnyagok:\n");
        if (n.anyagok == null || n.anyagok.isEmpty()) {
            sb.append("Nincs anyag: gép- és munkadíjas tétel.\n");
        } else {
            for (SzakagiNormaAnyag a : n.anyagok) {
                sb.append(" - ").append(a.szerep).append("  ").append(a.anyagNev);
                sb.append("  ").append(a.mennyisegPerEgyseg).append(" ").append(a.egyseg);
                sb.append("  veszteség ").append(a.veszteseg);
                if (a.arHianyzik) {
                    sb.append("  ÁRAZATLAN");
                } else {
                    sb.append("  ").append(a.nettoEgysegar).append(" Ft");
                    sb.append(a.keziAr ? " (kézi)" : "  ").append(a.arForras);
                }
                sb.append('\n');
            }
        }
        reszlet.setText(sb.toString());
        reszlet.setCaretPosition(0);
    }

    private void oraMent() {
        SzakagiNorma n = kijelolt();
        if (n == null) {
            JOptionPane.showMessageDialog(this, "Válasszon normát.");
            return;
        }
        JTextField gep = new JTextField(String.valueOf(n.geporaPerEgyseg));
        JTextField szak = new JTextField(String.valueOf(n.szakmunkasOraPerEgyseg));
        JPanel p = new JPanel(new FlowLayout());
        p.add(new JLabel("Gépóra"));
        p.add(gep);
        p.add(new JLabel("Szakmunkásóra"));
        p.add(szak);
        int ok = JOptionPane.showConfirmDialog(this, p, n.kod, JOptionPane.OK_CANCEL_OPTION);
        if (ok != JOptionPane.OK_OPTION) {
            return;
        }
        try {
            n.geporaPerEgyseg = Double.parseDouble(gep.getText().trim().replace(',', '.'));
            n.szakmunkasOraPerEgyseg = Double.parseDouble(szak.getText().trim().replace(',', '.'));
            n.oraPerEgyseg = n.geporaPerEgyseg + n.szakmunkasOraPerEgyseg;
            tarolo.mentesNorma(n, System.getProperty("user.name", "ismeretlen"));
            betolt();
        } catch (NumberFormatException ex) {
            JOptionPane.showMessageDialog(this, "Az óra nem szám.");
        }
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
        }
        setVisible(true);
    }

    private static final class NormaModell extends AbstractTableModel {
        private final String[] oszlop = {"Kód", "Név", "Kategória", "Egység", "Óra/egység", "Gép"};
        private List<SzakagiNorma> sorok = new ArrayList<>();

        void tolt(List<SzakagiNorma> lista) {
            this.sorok = lista == null ? new ArrayList<>() : lista;
            fireTableDataChanged();
        }

        @Override
        public int getRowCount() {
            return sorok.size();
        }

        @Override
        public int getColumnCount() {
            return oszlop.length;
        }

        @Override
        public String getColumnName(int column) {
            return oszlop[column];
        }

        @Override
        public Object getValueAt(int rowIndex, int columnIndex) {
            SzakagiNorma n = sorok.get(rowIndex);
            switch (columnIndex) {
                case 0:
                    return n.kod;
                case 1:
                    return n.nev;
                case 2:
                    return n.kategoria;
                case 3:
                    return n.egyseg;
                case 4:
                    return n.oraPerEgyseg;
                case 5:
                    return n.gepTipus;
                default:
                    return "";
            }
        }
    }
}
