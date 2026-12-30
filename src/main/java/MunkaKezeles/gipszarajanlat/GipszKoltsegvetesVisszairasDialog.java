package MunkaKezeles.gipszarajanlat;

import java.awt.BorderLayout;
import java.awt.Component;
import java.awt.Dialog;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.io.File;
import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JCheckBox;
import javax.swing.JDialog;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.ListSelectionModel;
import javax.swing.SwingUtilities;
import javax.swing.border.EmptyBorder;
import javax.swing.table.AbstractTableModel;

/**
 * Visszaírás előtti összesítő: forrás, lap, oszlopok, célfájl, írandó és kihagyott sorok.
 */
public final class GipszKoltsegvetesVisszairasDialog {

    private static final Font BETU = new Font("Segoe UI", Font.PLAIN, 13);

    private GipszKoltsegvetesVisszairasDialog() {
    }

    public static final class Dontes {
        public final boolean eredetiFelulir;
        public final File celFajl;

        Dontes(boolean eredetiFelulir, File celFajl) {
            this.eredetiFelulir = eredetiFelulir;
            this.celFajl = celFajl;
        }
    }

    /** null, ha a felhasználó megszakította. */
    public static Dontes mutat(Component szulo, GipszKoltsegvetesVisszairo.Terv terv) {
        if (terv == null) {
            return null;
        }
        JDialog dialog = new JDialog(SwingUtilities.getWindowAncestor(szulo),
                "Árak visszaírása a költségvetésbe", Dialog.ModalityType.APPLICATION_MODAL);
        JLabel fej = new JLabel(fejSzoveg(terv));
        fej.setFont(BETU);
        fej.setBorder(new EmptyBorder(10, 12, 8, 12));

        JTable irando = new JTable(new SorModell(terv.irando, false));
        irando.setFont(BETU);
        irando.setRowHeight(24);
        irando.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        JScrollPane irandoGorgeto = new JScrollPane(irando);
        irandoGorgeto.setBorder(BorderFactory.createTitledBorder("Visszaírandó sorok"));
        irandoGorgeto.setPreferredSize(new Dimension(760, 220));

        JTable kihagyott = new JTable(new SorModell(terv.kihagyott, true));
        kihagyott.setFont(BETU);
        kihagyott.setRowHeight(24);
        JScrollPane kihagyottGorgeto = new JScrollPane(kihagyott);
        kihagyottGorgeto.setBorder(BorderFactory.createTitledBorder("Kihagyott sorok (hiányzó ár)"));
        kihagyottGorgeto.setPreferredSize(new Dimension(760, 110));

        boolean eredetiVan = terv.eredetiFajl != null && terv.eredetiFajl.isFile();
        JCheckBox felulir = new JCheckBox("Az eredeti fájl felülírása (külön megerősítés kell)");
        felulir.setFont(BETU);
        felulir.setEnabled(eredetiVan);
        felulir.setBorder(new EmptyBorder(4, 12, 4, 12));

        JButton rendben = new JButton("Visszaírás");
        rendben.setFont(BETU);
        JButton megse = new JButton("Mégse");
        megse.setFont(BETU);
        final Dontes[] eredmeny = {null};
        rendben.addActionListener(e -> {
            boolean overwrite = felulir.isSelected() && eredetiVan;
            File cel = overwrite ? terv.eredetiFajl : terv.masolatCel;
            eredmeny[0] = new Dontes(overwrite, cel);
            dialog.dispose();
        });
        megse.addActionListener(e -> dialog.dispose());

        JPanel gombok = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 8));
        gombok.add(rendben);
        gombok.add(megse);

        JPanel kozep = new JPanel(new BorderLayout(0, 8));
        kozep.setBorder(new EmptyBorder(0, 12, 0, 12));
        kozep.add(irandoGorgeto, BorderLayout.CENTER);
        kozep.add(kihagyottGorgeto, BorderLayout.SOUTH);

        JPanel del = new JPanel(new BorderLayout());
        del.add(felulir, BorderLayout.NORTH);
        del.add(gombok, BorderLayout.SOUTH);

        dialog.getContentPane().setLayout(new BorderLayout());
        dialog.getContentPane().add(fej, BorderLayout.NORTH);
        dialog.getContentPane().add(kozep, BorderLayout.CENTER);
        dialog.getContentPane().add(del, BorderLayout.SOUTH);
        dialog.pack();
        dialog.setLocationRelativeTo(szulo);
        dialog.setVisible(true);
        return eredmeny[0];
    }

    private static String fejSzoveg(GipszKoltsegvetesVisszairo.Terv terv) {
        String forras = terv.eredetiFajl != null
                ? terv.eredetiFajl.getAbsolutePath()
                : (terv.olvasandoFajl == null ? "" : terv.olvasandoFajl.getAbsolutePath());
        String olvasott = terv.olvasandoFajl == null ? "" : terv.olvasandoFajl.getAbsolutePath();
        String masolat = terv.masolatCel == null ? "" : terv.masolatCel.getAbsolutePath();
        StringBuilder sb = new StringBuilder("<html>");
        sb.append("Forrás: ").append(escape(forras)).append("<br>");
        if (!olvasott.equals(forras)) {
            sb.append("Olvasott munkamásolat: ").append(escape(olvasott)).append("<br>");
        }
        sb.append("Munkalap: ").append(escape(terv.lapNev.isBlank()
                ? String.valueOf(terv.lapIndex + 1) : terv.lapNev)).append("<br>");
        sb.append("Ár oszlopok: ").append(escape(terv.oszlopFelirat)).append("<br>");
        sb.append("Alapértelmezett másolat: ").append(escape(masolat)).append("<br>");
        sb.append(terv.kedvezmenyesArak
                ? "Kedvezmény van: a kedvezményes egységárak kerülnek a fájlba."
                : "Nincs kedvezmény: a vállalt egységárak kerülnek a fájlba.");
        sb.append("</html>");
        return sb.toString();
    }

    private static String escape(String szoveg) {
        if (szoveg == null) {
            return "";
        }
        return szoveg.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;");
    }

    private static final class SorModell extends AbstractTableModel {
        private final java.util.List<GipszKoltsegvetesVisszairo.SorTetel> sorok;
        private final boolean kihagyott;

        SorModell(java.util.List<GipszKoltsegvetesVisszairo.SorTetel> sorok, boolean kihagyott) {
            this.sorok = sorok == null ? java.util.List.of() : sorok;
            this.kihagyott = kihagyott;
        }

        @Override
        public int getRowCount() {
            return sorok.size();
        }

        @Override
        public int getColumnCount() {
            return kihagyott ? 4 : 6;
        }

        @Override
        public String getColumnName(int column) {
            if (kihagyott) {
                switch (column) {
                    case 0:
                        return "Forrássor";
                    case 1:
                        return "Eredeti szöveg";
                    case 2:
                        return "Mennyiség";
                    default:
                        return "Ok";
                }
            }
            switch (column) {
                case 0:
                    return "Forrássor";
                case 1:
                    return "Eredeti szöveg";
                case 2:
                    return "Mennyiség";
                case 3:
                    return "Anyag egységár";
                case 4:
                    return "Díj egységár";
                default:
                    return "Egységár";
            }
        }

        @Override
        public Object getValueAt(int rowIndex, int columnIndex) {
            GipszKoltsegvetesVisszairo.SorTetel sor = sorok.get(rowIndex);
            if (kihagyott) {
                switch (columnIndex) {
                    case 0:
                        return sor.felirat;
                    case 1:
                        return sor.eredetiSzoveg;
                    case 2:
                        return sor.mennyiseg;
                    default:
                        return sor.kihagyasOk;
                }
            }
            switch (columnIndex) {
                case 0:
                    return sor.felirat;
                case 1:
                    return sor.eredetiSzoveg;
                case 2:
                    return GipszArajanlatAblak.szam(sor.mennyiseg);
                case 3:
                    return sor.anyagEgysegar == null ? "" : GipszArajanlatAblak.szam(sor.anyagEgysegar);
                case 4:
                    return sor.dijEgysegar == null ? "" : GipszArajanlatAblak.szam(sor.dijEgysegar);
                default:
                    return sor.egysegar == null ? "" : GipszArajanlatAblak.szam(sor.egysegar);
            }
        }
    }
}
