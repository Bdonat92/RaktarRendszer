package RakarKezeles;
import ui.theme.AppTheme;

import FoSzal.KezeloFelulet;
import FoSzal.MunkaValasztoDialog;
import java.awt.BorderLayout;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import javax.swing.BorderFactory;
import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JComponent;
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
import javax.swing.UIManager;
import javax.swing.plaf.basic.BasicInternalFrameUI;
import javax.swing.table.DefaultTableModel;

public class AiBemondasLista extends JInternalFrame {
    private final KezeloFelulet foAblak;
    private final JTable table;
    private final DefaultTableModel model;
    private final List<Map<String, Object>> currentRows = new ArrayList<>();
    private final JTextArea rawTextArea = new JTextArea(5, 24);
    private final JTextField batchIdField = ujReadOnlyField();
    private final JTextField sourceModeField = ujReadOnlyField();
    private final JTextField sourceSequenceField = ujReadOnlyField();
    private final JTextField projectHintField = ujReadOnlyField();
    private final JTextField extractedProductField = ujReadOnlyField();
    private final JTextField extractedProjectField = ujReadOnlyField();
    private final JTextField matchedProductField = ujReadOnlyField();
    private final JTextField matchedProjectField = ujReadOnlyField();
    private final JTextField aiSourceField = ujReadOnlyField();
    private final JTextField reviewProductField = ujReadOnlyField();
    private final JTextField reviewProjectField = ujReadOnlyField();
    private final JTextField reviewQtyField = new JTextField();
    private final JTextField reviewUnitField = new JTextField();
    private final JButton saveReviewBtn = new JButton("Review mentese");
    private final JButton chooseProductBtn = new JButton("Termek valasztas");
    private final JButton chooseProjectBtn = new JButton("Munka valasztas");
    private final JButton approveBtn = new JButton("Elfogad");
    private final JButton rejectBtn = new JButton("Kijeloltek torlese");
    private BasicInternalFrameUI eredetiUI = null;
    private Integer reviewTermekId = null;
    private Integer reviewMunkaId = null;

    public AiBemondasLista(KezeloFelulet foAblak) {
        super("AI bemondott tetelek", true, true, true, true);
        this.foAblak = foAblak;
        setSize(1220, 620);
        setLocation(180, 120);
        setFrameIcon(new javax.swing.ImageIcon(getClass().getResource("/Kepek/16.png")));

        model = new DefaultTableModel(new Object[][]{}, new Object[]{
            "ID", "Batch", "Seq", "Mod", "Ido", "Mozgas", "Mennyiseg", "Egyseg", "Javasolt termek", "Javasolt munka", "T conf", "M conf", "Forras"
        }) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };
        table = new JTable(model);
        table.setSelectionMode(ListSelectionModel.MULTIPLE_INTERVAL_SELECTION);
        table.setRowHeight(24);
        table.getSelectionModel().addListSelectionListener(e -> {
            if (!e.getValueIsAdjusting()) {
                aktivSorBetolt();
            }
        });

        JButton frissitBtn = new JButton("Frissites");
        frissitBtn.addActionListener(e -> betolt());
        saveReviewBtn.addActionListener(e -> mentesAktivReview());
        chooseProductBtn.addActionListener(e -> termekValasztas());
        chooseProjectBtn.addActionListener(e -> munkaValasztas());
        approveBtn.addActionListener(e -> elfogadAktiv());
        rejectBtn.addActionListener(e -> elutasitAktiv());

        JPanel topButtons = new JPanel(new FlowLayout(FlowLayout.LEFT));
        topButtons.add(frissitBtn);
        topButtons.add(saveReviewBtn);
        topButtons.add(chooseProductBtn);
        topButtons.add(chooseProjectBtn);
        topButtons.add(approveBtn);
        topButtons.add(rejectBtn);

        JSplitPane splitPane = new JSplitPane(
                JSplitPane.HORIZONTAL_SPLIT,
                new JScrollPane(table),
                new JScrollPane(editorPanel()));
        splitPane.setResizeWeight(0.58);

        setLayout(new BorderLayout());
        add(topButtons, BorderLayout.NORTH);
        add(splitPane, BorderLayout.CENTER);

        rawTextArea.setLineWrap(true);
        rawTextArea.setWrapStyleWord(true);
        rawTextArea.setEditable(false);
        rawTextArea.setBackground(UIManager.getColor("TextField.inactiveBackground"));

        beill();
        betolt();
    }

    private JTextField ujReadOnlyField() {
        JTextField field = new JTextField();
        field.setEditable(false);
        return field;
    }

    private JPanel editorPanel() {
        JPanel panel = new JPanel();
        panel.setLayout(new BoxLayout(panel, BoxLayout.Y_AXIS));
        panel.setBorder(BorderFactory.createEmptyBorder(10, 10, 10, 10));

        addMezo(panel, "Nyers bemondas", new JScrollPane(rawTextArea));
        addMezo(panel, "Batch azonosito", batchIdField);
        addMezo(panel, "Forras mod", sourceModeField);
        addMezo(panel, "Forras sorrend", sourceSequenceField);
        addMezo(panel, "Projekt hint", projectHintField);
        addMezo(panel, "AI termek kifejezes", extractedProductField);
        addMezo(panel, "AI projekt kifejezes", extractedProjectField);
        addMezo(panel, "Javasolt termek", matchedProductField);
        addMezo(panel, "Javasolt munka", matchedProjectField);
        addMezo(panel, "AI forras", aiSourceField);
        addMezo(panel, "Review termek", reviewProductField);
        addMezo(panel, "Review munka", reviewProjectField);
        addMezo(panel, "Review mennyiseg", reviewQtyField);
        addMezo(panel, "Review egyseg", reviewUnitField);

        JPanel help = new JPanel(new BorderLayout());
        help.setBorder(BorderFactory.createEmptyBorder(8, 0, 0, 0));
        help.add(new JLabel("<html>A jovahagyashoz valos termek es munka legyen kivalasztva.<br/>"
                + "A review mezo a konyveles alapja, nem csak a javaslat.</html>"), BorderLayout.CENTER);
        panel.add(help);
        return panel;
    }

    private void addMezo(JPanel panel, String cim, JComponent component) {
        JPanel sor = new JPanel(new BorderLayout(6, 4));
        sor.setBorder(BorderFactory.createEmptyBorder(0, 0, 8, 0));
        sor.add(new JLabel(cim), BorderLayout.NORTH);
        if (component instanceof JScrollPane) {
            ((JScrollPane) component).setPreferredSize(new Dimension(320, 100));
        }
        sor.add(component, BorderLayout.CENTER);
        panel.add(sor);
    }

    private void beill() {
        AppTheme.makeInternalFrameFrameless(this);
        this.setBorder(BorderFactory.createEmptyBorder());
        if (KezeloFelulet.ValtoAblak.getTabCount() == 0) {
            KezeloFelulet.ValtoAblak.setVisible(true);
        }
        KezeloFelulet.ValtoAblak.addTab(this.getTitle(), this);
        KezeloFelulet.ValtoAblak.setSelectedIndex(KezeloFelulet.ValtoAblak.getTabCount() - 1);
        foAblak.repaint();
    }

    private String text(Object value) {
        return value == null ? "" : String.valueOf(value);
    }

    private Double doubleValue(Object value) {
        if (value == null) {
            return null;
        }
        try {
            return Double.valueOf(String.valueOf(value).replace(",", "."));
        } catch (Exception ex) {
            return null;
        }
    }

    private Integer intValue(Object value) {
        if (value == null) {
            return null;
        }
        try {
            return Integer.valueOf(String.valueOf(value));
        } catch (Exception ex) {
            return null;
        }
    }

    private String firstNonBlank(String... values) {
        for (String value : values) {
            if (value != null && !value.trim().isEmpty() && !"null".equalsIgnoreCase(value.trim())) {
                return value.trim();
            }
        }
        return "";
    }

    private Integer aktivId() {
        int row = table.getSelectedRow();
        if (row < 0) {
            return null;
        }
        Object idObj = model.getValueAt(table.convertRowIndexToModel(row), 0);
        return intValue(idObj);
    }

    private Map<String, Object> aktivSor() {
        int viewRow = table.getSelectedRow();
        if (viewRow < 0) {
            return null;
        }
        int modelRow = table.convertRowIndexToModel(viewRow);
        if (modelRow < 0 || modelRow >= currentRows.size()) {
            return null;
        }
        return currentRows.get(modelRow);
    }

    private List<Integer> kijeloltIdk() {
        List<Integer> ids = new ArrayList<>();
        int[] selectedRows = table.getSelectedRows();
        for (int viewRow : selectedRows) {
            int modelRow = table.convertRowIndexToModel(viewRow);
            if (modelRow < 0 || modelRow >= model.getRowCount()) {
                continue;
            }
            Integer id = intValue(model.getValueAt(modelRow, 0));
            if (id != null) {
                ids.add(id);
            }
        }
        return ids;
    }

    private void betolt() {
        Integer selectedId = aktivId();
        currentRows.clear();
        model.setRowCount(0);
        List<Map<String, Object>> rows = foAblak.mysql.aiPendingLista();
        for (Map<String, Object> row : rows) {
            currentRows.add(row);
            model.addRow(new Object[]{
                row.get("id"),
                row.get("batch_id"),
                row.get("source_sequence"),
                row.get("source_mode"),
                row.get("created_at"),
                row.get("movement_type"),
                row.get("qty"),
                row.get("unit"),
                row.get("matched_termek_nev"),
                row.get("matched_munkanev"),
                row.get("product_confidence"),
                row.get("project_confidence"),
                row.get("ai_source")
            });
        }
        if (selectedId != null) {
            kijelolSor(selectedId);
        } else if (model.getRowCount() > 0) {
            table.setRowSelectionInterval(0, 0);
        } else {
            editorTorol();
        }
        frissitGombok();
    }

    private void kijelolSor(int id) {
        for (int i = 0; i < model.getRowCount(); i++) {
            Integer rowId = intValue(model.getValueAt(i, 0));
            if (rowId != null && rowId == id) {
                table.setRowSelectionInterval(i, i);
                return;
            }
        }
    }

    private void aktivSorBetolt() {
        if (table.getSelectedRowCount() > 1) {
            editorTorol();
            rawTextArea.setText("Tobb tetel van kijelolve. A torles egyszerre tobb sorra is mukodik.");
            frissitGombok();
            return;
        }
        Map<String, Object> row = aktivSor();
        if (row == null) {
            editorTorol();
            frissitGombok();
            return;
        }
        rawTextArea.setText(text(row.get("raw_text")));
        batchIdField.setText(text(row.get("batch_id")));
        sourceModeField.setText(text(row.get("source_mode")));
        sourceSequenceField.setText(text(row.get("source_sequence")));
        projectHintField.setText(text(row.get("project_hint")));
        extractedProductField.setText(text(row.get("extracted_product_phrase")));
        extractedProjectField.setText(text(row.get("extracted_project_phrase")));
        matchedProductField.setText(text(row.get("matched_termek_nev")));
        matchedProjectField.setText(text(row.get("matched_munkanev")));
        aiSourceField.setText(firstNonBlank(text(row.get("ai_source")), "fallback"));

        reviewTermekId = intValue(row.get("review_termek_id"));
        if (reviewTermekId == null) {
            reviewTermekId = intValue(row.get("matched_termek_id"));
        }
        reviewMunkaId = intValue(row.get("review_munka_id"));
        if (reviewMunkaId == null) {
            reviewMunkaId = intValue(row.get("matched_munka_id"));
        }

        reviewProductField.setText(firstNonBlank(text(row.get("review_termek_nev")), text(row.get("matched_termek_nev"))));
        reviewProjectField.setText(firstNonBlank(text(row.get("review_munkanev")), text(row.get("matched_munkanev"))));
        Double qty = doubleValue(row.get("review_qty"));
        if (qty == null) {
            qty = doubleValue(row.get("qty"));
        }
        reviewQtyField.setText(qty == null ? "" : String.valueOf(qty));
        reviewUnitField.setText(firstNonBlank(text(row.get("review_unit")), text(row.get("unit")), "db"));
        frissitGombok();
    }

    private void editorTorol() {
        rawTextArea.setText("");
        batchIdField.setText("");
        sourceModeField.setText("");
        sourceSequenceField.setText("");
        projectHintField.setText("");
        extractedProductField.setText("");
        extractedProjectField.setText("");
        matchedProductField.setText("");
        matchedProjectField.setText("");
        aiSourceField.setText("");
        reviewProductField.setText("");
        reviewProjectField.setText("");
        reviewQtyField.setText("");
        reviewUnitField.setText("");
        reviewTermekId = null;
        reviewMunkaId = null;
    }

    private void frissitGombok() {
        boolean vanKijeloles = table.getSelectedRowCount() > 0;
        boolean egySor = table.getSelectedRowCount() == 1 && aktivSor() != null;
        saveReviewBtn.setEnabled(egySor);
        chooseProductBtn.setEnabled(egySor);
        chooseProjectBtn.setEnabled(egySor);
        rejectBtn.setEnabled(vanKijeloles);
        approveBtn.setEnabled(egySor && reviewTermekId != null && reviewMunkaId != null);
    }

    private Double reviewQty() {
        try {
            return Double.valueOf(reviewQtyField.getText().trim().replace(",", "."));
        } catch (Exception ex) {
            return null;
        }
    }

    private void mentesAktivReview() {
        Integer id = aktivId();
        if (id == null) {
            JOptionPane.showMessageDialog(this, "Eloszor valassz ki egy sort.");
            return;
        }
        Double qty = reviewQty();
        if (qty == null || qty <= 0) {
            JOptionPane.showMessageDialog(this, "Adj meg ervenyes review mennyiseget.");
            return;
        }
        String unit = reviewUnitField.getText().trim();
        if (unit.isEmpty()) {
            JOptionPane.showMessageDialog(this, "Adj meg review egyseget.");
            return;
        }
        boolean ok = foAblak.mysql.aiVoiceItemReviewMentes(id, reviewTermekId, reviewMunkaId, qty, unit);
        if (ok) {
            foAblak.InfoPanel("AI review mentve.");
            betolt();
            kijelolSor(id);
        } else {
            JOptionPane.showMessageDialog(this, "Nem sikerult elmenteni a review adatokat.");
        }
    }

    private void termekValasztas() {
        Map<String, Object> row = aktivSor();
        if (row == null) {
            return;
        }
        String keres = firstNonBlank(
                extractedProductField.getText(),
                matchedProductField.getText(),
                rawTextArea.getText());
        List<Map<String, Object>> jeloltek = foAblak.mysql.aiTermekJeloltek(keres, 15);
        if (jeloltek.isEmpty()) {
            String masik = JOptionPane.showInputDialog(this, "Nincs javaslat. Adj meg keresett termeket:", keres);
            if (masik == null || masik.trim().isEmpty()) {
                return;
            }
            jeloltek = foAblak.mysql.aiTermekJeloltek(masik, 15);
        }
        if (jeloltek.isEmpty()) {
            JOptionPane.showMessageDialog(this, "Nem talaltam termekjeloltet ehhez a kifejezeshez.");
            return;
        }

        String[] options = new String[jeloltek.size()];
        for (int i = 0; i < jeloltek.size(); i++) {
            Map<String, Object> jelolt = jeloltek.get(i);
            options[i] = text(jelolt.get("nev")) + " (" + text(jelolt.get("confidence")) + ")";
        }
        Object selected = JOptionPane.showInputDialog(
                this,
                "Valaszd ki a review termeket:",
                "Termek valasztas",
                JOptionPane.PLAIN_MESSAGE,
                null,
                options,
                options[0]);
        if (selected == null) {
            return;
        }
        for (int i = 0; i < options.length; i++) {
            if (options[i].equals(selected)) {
                Map<String, Object> jelolt = jeloltek.get(i);
                reviewTermekId = intValue(jelolt.get("id"));
                reviewProductField.setText(text(jelolt.get("nev")));
                if (reviewUnitField.getText().trim().isEmpty()) {
                    reviewUnitField.setText(firstNonBlank(text(jelolt.get("egyseg")), "db"));
                }
                frissitGombok();
                return;
            }
        }
    }

    private void munkaValasztas() {
        Map<String, Object> row = aktivSor();
        if (row == null) {
            return;
        }
        String keres = firstNonBlank(
                extractedProjectField.getText(),
                matchedProjectField.getText(),
                projectHintField.getText());
        List<Map<String, Object>> jeloltek = foAblak.mysql.aiMunkaJeloltek(keres, 10);
        if (!jeloltek.isEmpty()) {
            String[] options = new String[jeloltek.size() + 1];
            for (int i = 0; i < jeloltek.size(); i++) {
                Map<String, Object> jelolt = jeloltek.get(i);
                options[i] = text(jelolt.get("munkanev")) + " - " + text(jelolt.get("munkacime"));
            }
            options[jeloltek.size()] = "Teljes aktiv munka lista...";
            Object selected = JOptionPane.showInputDialog(
                    this,
                    "Valaszd ki a review munkat:",
                    "Munka valasztas",
                    JOptionPane.PLAIN_MESSAGE,
                    null,
                    options,
                    options[0]);
            if (selected == null) {
                return;
            }
            for (int i = 0; i < jeloltek.size(); i++) {
                if (options[i].equals(selected)) {
                    Map<String, Object> jelolt = jeloltek.get(i);
                    reviewMunkaId = intValue(jelolt.get("id"));
                    reviewProjectField.setText(text(jelolt.get("munkanev")));
                    frissitGombok();
                    return;
                }
            }
        }

        String munkaId = MunkaValasztoDialog.showDialog(
                javax.swing.SwingUtilities.getWindowAncestor(this),
                foAblak,
                "allapot='2'",
                "AI review munka valasztas");
        if (munkaId == null || munkaId.isEmpty()) {
            return;
        }
        reviewMunkaId = intValue(munkaId);
        reviewProjectField.setText(foAblak.mysql.Leker("munkak", "munkanev", "WHERE id='" + munkaId + "'"));
        frissitGombok();
    }

    private void elfogadAktiv() {
        Integer id = aktivId();
        if (id == null) {
            JOptionPane.showMessageDialog(this, "Eloszor valassz ki egy sort.");
            return;
        }
        Double qty = reviewQty();
        if (reviewTermekId == null || reviewMunkaId == null) {
            JOptionPane.showMessageDialog(this, "A jovahagyashoz konkret review termek es munka kell.");
            return;
        }
        if (qty == null || qty <= 0) {
            JOptionPane.showMessageDialog(this, "Adj meg ervenyes review mennyiseget.");
            return;
        }
        String unit = reviewUnitField.getText().trim();
        if (unit.isEmpty()) {
            JOptionPane.showMessageDialog(this, "Adj meg review egyseget.");
            return;
        }
        String note = JOptionPane.showInputDialog(this, "Megjegyzes (opcionalis):", "Elfogadas", JOptionPane.PLAIN_MESSAGE);
        if (note == null) {
            return;
        }
        boolean ok = foAblak.mysql.aiApprove(id, "desktop", note, reviewTermekId, reviewMunkaId, qty, unit);
        if (ok) {
            foAblak.InfoPanel("AI tetel elfogadva es konyvelve.");
            betolt();
        } else {
            JOptionPane.showMessageDialog(this, "Nem sikerult elfogadni a tetelt.");
        }
    }

    private void elutasitAktiv() {
        List<Integer> ids = kijeloltIdk();
        if (ids.isEmpty()) {
            JOptionPane.showMessageDialog(this, "Eloszor valassz ki egy vagy tobb sort.");
            return;
        }
        String cim = ids.size() == 1 ? "Tetel torlese" : "Tetelek torlese";
        int confirm = JOptionPane.showConfirmDialog(
                this,
                ids.size() == 1
                        ? "Torolni szeretned a kijelolt tetelt a pending listabol?"
                        : "Torolni szeretned a kijelolt " + ids.size() + " tetelt a pending listabol?",
                cim,
                JOptionPane.YES_NO_OPTION,
                JOptionPane.WARNING_MESSAGE);
        if (confirm != JOptionPane.YES_OPTION) {
            return;
        }
        String note = JOptionPane.showInputDialog(
                this,
                "Torles oka (opcionalis):",
                cim,
                JOptionPane.PLAIN_MESSAGE);
        if (note == null) {
            return;
        }
        int sikeres = 0;
        for (Integer id : ids) {
            foAblak.mysql.aiReject(id, "desktop", note);
            sikeres++;
        }
        foAblak.InfoPanel(sikeres + " AI tetel torolve a listabol.");
        betolt();
    }
}