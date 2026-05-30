package RajzKezeles;

import java.awt.BorderLayout;
import java.awt.Component;
import java.awt.FlowLayout;
import java.awt.GridLayout;
import java.io.File;
import java.util.LinkedHashSet;
import java.util.Optional;
import java.util.Set;
import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JCheckBox;
import javax.swing.JDialog;
import javax.swing.JFileChooser;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JTextField;
import javax.swing.SwingUtilities;
import javax.swing.filechooser.FileNameExtensionFilter;

public final class RajzPdfExportDialog extends JDialog {

    private final JTextField txtFajl = new JTextField(36);
    private final JCheckBox chkVonalak = new JCheckBox("Falak / vonalak", true);
    private final JCheckBox chkFeluletek = new JCheckBox("Felületek", true);
    private final JCheckBox chkIkonok = new JCheckBox("Ikonok", true);
    private final JCheckBox chkJelolok = new JCheckBox("Infó / figyelmeztetés", true);
    private final JCheckBox chkSegedHatter = new JCheckBox("Segéd- és háttérrajz elemek", true);
    private final JCheckBox chkKapcsolatok = new JCheckBox("Kapcsolatok (íves segédek)", true);
    private final JCheckBox chkFalNezetOldalak = new JCheckBox("Falnézet oldalak hozzáadása", true);
    private final JCheckBox chkFalSzamozas = new JCheckBox("Falnézetek számozása az alaprajzon", true);
    private final JCheckBox chkFalIranyCimkek = new JCheckBox("Falirány feliratok (B/J)", true);
    private Optional<RajzPdfExporter.ExportOptions> result = Optional.empty();

    private RajzPdfExportDialog(Component parent, File alapFajl) {
        super(SwingUtilities.getWindowAncestor(parent), "Rajz PDF export", ModalityType.APPLICATION_MODAL);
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

        JPanel tipusPanel = new JPanel(new GridLayout(0, 1, 4, 4));
        tipusPanel.setBorder(BorderFactory.createTitledBorder("Exportált eszközök"));
        tipusPanel.add(chkVonalak);
        tipusPanel.add(chkFeluletek);
        tipusPanel.add(chkIkonok);
        tipusPanel.add(chkJelolok);
        tipusPanel.add(chkSegedHatter);
        tipusPanel.add(chkKapcsolatok);

        JPanel opcioPanel = new JPanel(new GridLayout(0, 1, 4, 4));
        opcioPanel.setBorder(BorderFactory.createTitledBorder("Falnézet"));
        opcioPanel.add(chkFalNezetOldalak);
        opcioPanel.add(chkFalSzamozas);
        opcioPanel.add(chkFalIranyCimkek);

        JPanel center = new JPanel(new BorderLayout(8, 8));
        center.add(tipusPanel, BorderLayout.CENTER);
        center.add(opcioPanel, BorderLayout.SOUTH);

        JPanel gombok = new JPanel(new FlowLayout(FlowLayout.RIGHT));
        JButton btnMegse = new JButton("Mégse");
        JButton btnExport = new JButton("Export");
        btnMegse.addActionListener(e -> dispose());
        btnExport.addActionListener(e -> elfogad(parent));
        gombok.add(btnMegse);
        gombok.add(btnExport);

        JPanel root = new JPanel(new BorderLayout(8, 8));
        root.setBorder(BorderFactory.createEmptyBorder(10, 10, 10, 10));
        root.add(fajlSor, BorderLayout.NORTH);
        root.add(center, BorderLayout.CENTER);
        root.add(gombok, BorderLayout.SOUTH);
        add(root, BorderLayout.CENTER);
        pack();
        setLocationRelativeTo(parent);
    }

    public static Optional<RajzPdfExporter.ExportOptions> showDialog(Component parent, File alapFajl) {
        RajzPdfExportDialog dialog = new RajzPdfExportDialog(parent, alapFajl);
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
        result = Optional.of(new RajzPdfExporter.ExportOptions(
                cel, tipusok, chkFalNezetOldalak.isSelected(), chkFalSzamozas.isSelected(),
                chkFalIranyCimkek.isSelected()));
        dispose();
    }

    private static File pdfKiterjesztessel(File f) {
        String p = f.getAbsolutePath();
        return p.toLowerCase().endsWith(".pdf") ? f : new File(p + ".pdf");
    }
}
