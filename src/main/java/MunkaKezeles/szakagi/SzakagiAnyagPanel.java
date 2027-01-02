package MunkaKezeles.szakagi;

import java.awt.BorderLayout;
import java.awt.FlowLayout;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import javax.swing.DefaultComboBoxModel;
import javax.swing.JButton;
import javax.swing.JComboBox;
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
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import javax.swing.table.AbstractTableModel;

/**
 * Független szakági anyaglista: keresés, módosítás, árak.
 * A normaablak ugyanezt a panelt mutatja; a raktári termékek közé nem ír.
 */
public class SzakagiAnyagPanel extends JPanel {

    private final SzakagiTarolo tarolo;
    private final Runnable valtozott;
    private final AnyagModell modell = new AnyagModell();
    private final JTable tabla = new JTable(modell);
    private final JTextField keres = new JTextField();
    private final JComboBox<String> szakagCombo = new JComboBox<>();
    private final JComboBox<String> kategoriaCombo = new JComboBox<>();
    private final JTextArea reszlet = new JTextArea();
    private List<SzakagiAnyag> sorok = new ArrayList<>();
    private boolean comboTolt;

    public SzakagiAnyagPanel(SzakagiTarolo tarolo, Runnable valtozott) {
        super(new BorderLayout(8, 8));
        if (tarolo == null) {
            throw new IllegalArgumentException("A szakági tár hiányzik.");
        }
        this.tarolo = tarolo;
        this.valtozott = valtozott;
        setBorder(new EmptyBorder(8, 8, 8, 8));
        felepit();
        betolt();
    }

    public void ujratolt() {
        betolt();
    }

    public void anyagKijelol(Integer anyagId) {
        if (anyagId == null || anyagId <= 0) {
            return;
        }
        for (int i = 0; i < sorok.size(); i++) {
            if (sorok.get(i) != null && sorok.get(i).id == anyagId) {
                tabla.setRowSelectionInterval(i, i);
                tabla.scrollRectToVisible(tabla.getCellRect(i, 0, true));
                return;
            }
        }
    }

    private void felepit() {
        add(new JLabel("<html>Független gyártói / beszállítói anyagtörzs. "
                + "Ezek a tételek nem kerülnek a raktári termékek közé. "
                + SzakagiArValaszto.SZABALY + "</html>"), BorderLayout.NORTH);

        JPanel szuro = new JPanel(new FlowLayout(FlowLayout.LEFT, 6, 4));
        szuro.add(new JLabel("Keresés"));
        keres.setColumns(18);
        keres.getDocument().addDocumentListener(new DocumentListener() {
            @Override
            public void insertUpdate(DocumentEvent e) {
                betolt();
            }

            @Override
            public void removeUpdate(DocumentEvent e) {
                betolt();
            }

            @Override
            public void changedUpdate(DocumentEvent e) {
                betolt();
            }
        });
        szuro.add(keres);
        szuro.add(new JLabel("Szakág"));
        szakagCombo.addActionListener(e -> {
            if (!comboTolt) {
                betolt();
            }
        });
        szuro.add(szakagCombo);
        szuro.add(new JLabel("Kategória"));
        kategoriaCombo.addActionListener(e -> {
            if (!comboTolt) {
                betolt();
            }
        });
        szuro.add(kategoriaCombo);
        JButton uj = new JButton("Új anyag");
        uj.addActionListener(e -> szerkeszt(null));
        JButton mod = new JButton("Módosítás");
        mod.addActionListener(e -> szerkeszt(kijelolt()));
        JButton ar = new JButton("Kézi ár");
        ar.addActionListener(e -> keziAr());
        JButton net = new JButton("Ár internetről");
        net.addActionListener(e -> internetAr());
        JButton mind = new JButton("Összes ár frissítése");
        mind.addActionListener(e -> internetMind());
        szuro.add(uj);
        szuro.add(mod);
        szuro.add(ar);
        szuro.add(net);
        szuro.add(mind);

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

        JPanel bal = new JPanel(new BorderLayout(4, 4));
        bal.add(szuro, BorderLayout.NORTH);
        bal.add(new JScrollPane(tabla), BorderLayout.CENTER);
        JSplitPane oszt = new JSplitPane(JSplitPane.HORIZONTAL_SPLIT, bal, new JScrollPane(reszlet));
        oszt.setResizeWeight(0.62);
        add(oszt, BorderLayout.CENTER);
    }

    private void betolt() {
        try {
            tarolo.biztosit();
            String szakagCimke = (String) szakagCombo.getSelectedItem();
            String kat = (String) kategoriaCombo.getSelectedItem();
            if ("(mind)".equals(kat)) {
                kat = null;
            }
            sorok = anyagokSzurovel(szakagCimke, kat, keres.getText());
            modell.tolt(sorok, tarolo.valasztottArak(sorok));
            comboFrissit();
            reszletFrissit();
        } catch (RuntimeException ex) {
            JOptionPane.showMessageDialog(this, ex.getMessage(), "Hiba", JOptionPane.ERROR_MESSAGE);
        }
    }

    private void comboFrissit() {
        comboTolt = true;
        try {
            comboFrissitBelul();
        } finally {
            comboTolt = false;
        }
    }

    private void comboFrissitBelul() {
        Object szak = szakagCombo.getSelectedItem();
        Object kat = kategoriaCombo.getSelectedItem();
        DefaultComboBoxModel<String> szakModel = new DefaultComboBoxModel<>();
        szakModel.addElement("(mind)");
        boolean tetoCsoportKell = false;
        for (String s : tarolo.szakagak()) {
            if (SzakagiAzon.tetoCsoportSzakag(s)) {
                tetoCsoportKell = true;
                continue;
            }
            szakModel.addElement(s);
        }
        if (tetoCsoportKell) {
            szakModel.addElement(SzakagiAzon.CSOPORT_ACS_TETO_BADOG);
            szakModel.addElement(SzakagiAzon.anyagSzuroCimke(SzakagiAzon.SZAKAG_ACS));
            szakModel.addElement(SzakagiAzon.anyagSzuroCimke(SzakagiAzon.SZAKAG_TETOFEDES));
            szakModel.addElement(SzakagiAzon.anyagSzuroCimke(SzakagiAzon.SZAKAG_BADOGOZAS));
        }
        szakagCombo.setModel(szakModel);
        if (szak != null) {
            szakagCombo.setSelectedItem(szak);
        }
        DefaultComboBoxModel<String> katModel = new DefaultComboBoxModel<>();
        katModel.addElement("(mind)");
        String szakCimke = szakagCombo.getSelectedItem() instanceof String
                ? (String) szakagCombo.getSelectedItem() : null;
        for (String s : kategoriakSzurovel(szakCimke)) {
            katModel.addElement(s);
        }
        kategoriaCombo.setModel(katModel);
        if (kat != null) {
            kategoriaCombo.setSelectedItem(kat);
        }
    }

    private SzakagiAnyag kijelolt() {
        int i = tabla.getSelectedRow();
        if (i < 0 || i >= sorok.size()) {
            return null;
        }
        return sorok.get(i);
    }

    private void reszletFrissit() {
        SzakagiAnyag a = kijelolt();
        if (a == null) {
            reszlet.setText("Válasszon anyagot.");
            return;
        }
        StringBuilder sb = new StringBuilder();
        sb.append(a.nev).append('\n');
        sb.append("Gyártó: ").append(a.gyarto).append("  Cikkszám: ").append(a.cikkszam).append('\n');
        sb.append("Szakág: ").append(a.szakag).append("  Kategória: ").append(a.kategoria).append('\n');
        sb.append("Egység: ").append(a.egyseg).append("  Kiszerelés: ").append(a.kiszereles).append('\n');
        sb.append("Adatlap: ").append(a.adatlapUrl).append('\n');
        sb.append("Forrás: ").append(a.keresoUrl).append('\n');
        sb.append(a.megjegyzes).append("\n\nÁrak:\n");
        List<SzakagiAnyagAr> arLista = tarolo.arak(a.id);
        SzakagiAnyagAr valasztott = SzakagiArValaszto.valaszt(arLista, a.egyseg);
        if (valasztott == null) {
            sb.append("Árazatlan — nincs megbízható nettó ár.\n");
        } else {
            sb.append("Érvényes: ").append(valasztott.nettoEgysegar).append(" Ft/").append(valasztott.egyseg);
            sb.append(valasztott.kezi ? " (kézi)\n" : " (internetes)\n");
        }
        for (SzakagiAnyagAr ar : arLista) {
            sb.append(" - ").append(ar.nettoEgysegar).append(" ").append(ar.penznem);
            sb.append(" / ").append(ar.egyseg);
            sb.append(ar.kezi ? " kézi" : " internet");
            sb.append(ar.aktiv ? "" : " (inaktív)");
            sb.append("  ").append(ar.lekeresIdeje == null ? "" : ar.lekeresIdeje);
            sb.append("  ").append(ar.forrasUrl).append('\n');
        }
        sb.append("\nKapcsolt normák:\n");
        for (SzakagiNorma n : tarolo.normakAnyaghoz(a.id)) {
            sb.append(" - ").append(n.kod).append("  ").append(n.nev).append('\n');
        }
        sb.append("\nNapló:\n");
        int db = 0;
        for (SzakagiAnyagNaplo n : tarolo.naplok(a.id)) {
            if (db++ >= 12) {
                break;
            }
            sb.append(n.mikor).append("  ").append(n.irta).append("  ").append(n.mezo);
            sb.append(": ").append(n.regiErtek).append(" → ").append(n.ujErtek).append('\n');
        }
        reszlet.setText(sb.toString());
        reszlet.setCaretPosition(0);
    }

    private void szerkeszt(SzakagiAnyag meglevo) {
        SzakagiAnyag a = meglevo == null ? new SzakagiAnyag() : masol(meglevo);
        if (meglevo == null && (a.szakag == null || a.szakag.isBlank())) {
            String szuro = (String) szakagCombo.getSelectedItem();
            String szak = SzakagiAzon.szakagSzurobol(szuro);
            if (szak != null && !szak.isBlank()) {
                a.szakag = szak;
            }
        }
        JComboBox<String> szakag = new JComboBox<>();
        szakag.setEditable(true);
        szakag.addItem("");
        szakag.addItem(SzakagiAzon.SZAKAG_GEPI_FOLDMUNKA);
        szakag.addItem(SzakagiAzon.SZAKAG_KOMUVES);
        szakag.addItem(SzakagiAzon.SZAKAG_NYILASZARO);
        szakag.addItem(SzakagiAzon.SZAKAG_ACS);
        szakag.addItem(SzakagiAzon.SZAKAG_TETOFEDES);
        szakag.addItem(SzakagiAzon.SZAKAG_BADOGOZAS);
        szakag.addItem(SzakagiAzon.SZAKAG_SZIGETELES);
        szakag.addItem(SzakagiAzon.SZAKAG_EPULETGEPESZET);
        for (String s : tarolo.szakagak()) {
            if (s != null && !s.isBlank() && ((DefaultComboBoxModel<String>) szakag.getModel()).getIndexOf(s) < 0) {
                szakag.addItem(s);
            }
        }
        szakag.setSelectedItem(a.szakag == null ? "" : a.szakag);
        JTextField gyarto = new JTextField(a.gyarto);
        JTextField cikkszam = new JTextField(a.cikkszam);
        JTextField nev = new JTextField(a.nev);
        JTextField kategoria = new JTextField(a.kategoria);
        JTextField egyseg = new JTextField(a.egyseg);
        JTextField kiszereles = new JTextField(a.kiszereles);
        JTextField adatlap = new JTextField(a.adatlapUrl);
        JTextField kereso = new JTextField(a.keresoUrl);
        JTextArea megj = new JTextArea(a.megjegyzes, 4, 28);
        JPanel p = new JPanel(new GridBagLayout());
        GridBagConstraints c = new GridBagConstraints();
        c.insets = new Insets(3, 3, 3, 3);
        c.fill = GridBagConstraints.HORIZONTAL;
        c.weightx = 1;
        c.gridx = 0;
        c.gridy = 0;
        c.weightx = 0;
        p.add(new JLabel("Szakág"), c);
        c.gridx = 1;
        c.weightx = 1;
        p.add(szakag, c);
        addSor(p, c, 1, "Gyártó", gyarto);
        addSor(p, c, 2, "Cikkszám", cikkszam);
        addSor(p, c, 3, "Név", nev);
        addSor(p, c, 4, "Kategória", kategoria);
        addSor(p, c, 5, "Egység", egyseg);
        addSor(p, c, 6, "Kiszerelés", kiszereles);
        addSor(p, c, 7, "Adatlap URL", adatlap);
        addSor(p, c, 8, "Árforrás URL", kereso);
        c.gridx = 0;
        c.gridy = 9;
        p.add(new JLabel("Megjegyzés"), c);
        c.gridx = 1;
        p.add(new JScrollPane(megj), c);
        int ok = JOptionPane.showConfirmDialog(this, p, meglevo == null ? "Új szakági anyag" : "Anyag módosítása",
                JOptionPane.OK_CANCEL_OPTION, JOptionPane.PLAIN_MESSAGE);
        if (ok != JOptionPane.OK_OPTION) {
            return;
        }
        Object szakValaszt = szakag.isEditable() ? szakag.getEditor().getItem() : szakag.getSelectedItem();
        a.szakag = szakValaszt == null ? "" : szakValaszt.toString().trim();
        a.gyarto = gyarto.getText().trim();
        a.cikkszam = cikkszam.getText().trim();
        a.nev = nev.getText().trim();
        a.kategoria = kategoria.getText().trim();
        a.egyseg = egyseg.getText().trim();
        a.kiszereles = kiszereles.getText().trim();
        a.adatlapUrl = adatlap.getText().trim();
        a.keresoUrl = kereso.getText().trim();
        a.megjegyzes = megj.getText().trim();
        if (a.nev.isEmpty()) {
            JOptionPane.showMessageDialog(this, "A név kötelező.");
            return;
        }
        tarolo.mentesAnyag(a, System.getProperty("user.name", "ismeretlen"));
        betolt();
        jelez();
    }

    private void keziAr() {
        SzakagiAnyag a = kijelolt();
        if (a == null) {
            JOptionPane.showMessageDialog(this, "Válasszon anyagot.");
            return;
        }
        String be = JOptionPane.showInputDialog(this,
                "Kézi nettó egységár (Ft/" + a.egyseg + "). A kézi ár felülírja az interneteset, és megmarad.",
                "");
        if (be == null || be.isBlank()) {
            return;
        }
        try {
            double ar = Double.parseDouble(be.trim().replace(" ", "").replace(',', '.'));
            tarolo.mentesKeziAr(a.id, ar, a.egyseg, "kézi felülírás", System.getProperty("user.name", "ismeretlen"));
            betolt();
            jelez();
        } catch (NumberFormatException ex) {
            JOptionPane.showMessageDialog(this, "Az ár nem szám.");
        }
    }

    private void internetAr() {
        SzakagiAnyag a = kijelolt();
        if (a == null) {
            JOptionPane.showMessageDialog(this, "Válasszon anyagot.");
            return;
        }
        if (!SzakagiArValaszto.internetesFrissitesIrhat(tarolo.arak(a.id))) {
            JOptionPane.showMessageDialog(this, "Kézi ár van érvényben. Az internetes frissítés nem írja felül.");
            return;
        }
        SzakagiArFrissito.Eredmeny e = SzakagiArFrissito.leker(a);
        if (!e.siker) {
            JOptionPane.showMessageDialog(this, "Árazatlan marad: " + e.uzenet);
            reszletFrissit();
            return;
        }
        tarolo.mentesInternetesAr(a.id, e.netto, e.egyseg, e.url, a.gyarto, e.afaJelleg,
                System.getProperty("user.name", "ismeretlen"));
        betolt();
        jelez();
    }

    private void internetMind() {
        List<String> jelentes = SzakagiArFrissito.frissitMind(tarolo, System.getProperty("user.name", "ismeretlen"));
        JTextArea area = new JTextArea(String.join("\n", jelentes), 18, 60);
        area.setEditable(false);
        JOptionPane.showMessageDialog(this, new JScrollPane(area), "Árfrissítés", JOptionPane.INFORMATION_MESSAGE);
        betolt();
        jelez();
    }

    private void jelez() {
        if (valtozott != null) {
            valtozott.run();
        }
    }

    private List<SzakagiAnyag> anyagokSzurovel(String cimke, String kategoria, String keres) {
        if (SzakagiAzon.tetoCsoportSzuro(cimke)) {
            List<SzakagiAnyag> lista = new ArrayList<>();
            lista.addAll(tarolo.anyagok(SzakagiAzon.SZAKAG_ACS, kategoria, keres));
            lista.addAll(tarolo.anyagok(SzakagiAzon.SZAKAG_TETOFEDES, kategoria, keres));
            lista.addAll(tarolo.anyagok(SzakagiAzon.SZAKAG_BADOGOZAS, kategoria, keres));
            return lista;
        }
        String szakag = SzakagiAzon.szakagSzurobol(cimke);
        if (szakag == null || szakag.isBlank()) {
            szakag = null;
        }
        return tarolo.anyagok(szakag, kategoria, keres);
    }

    private List<String> kategoriakSzurovel(String cimke) {
        if (cimke == null || cimke.isBlank() || "(mind)".equals(cimke)) {
            return tarolo.kategoriak(null);
        }
        if (SzakagiAzon.tetoCsoportSzuro(cimke)) {
            Set<String> egyedi = new LinkedHashSet<>();
            egyedi.addAll(tarolo.kategoriak(SzakagiAzon.SZAKAG_ACS));
            egyedi.addAll(tarolo.kategoriak(SzakagiAzon.SZAKAG_TETOFEDES));
            egyedi.addAll(tarolo.kategoriak(SzakagiAzon.SZAKAG_BADOGOZAS));
            return new ArrayList<>(egyedi);
        }
        String szakag = SzakagiAzon.szakagSzurobol(cimke);
        return tarolo.kategoriak(szakag == null || szakag.isBlank() ? null : szakag);
    }

    private static void addSor(JPanel p, GridBagConstraints c, int y, String cim, JTextField mezo) {
        c.gridx = 0;
        c.gridy = y;
        c.weightx = 0;
        p.add(new JLabel(cim), c);
        c.gridx = 1;
        c.weightx = 1;
        p.add(mezo, c);
    }

    private static SzakagiAnyag masol(SzakagiAnyag f) {
        SzakagiAnyag a = new SzakagiAnyag();
        a.id = f.id;
        a.szakag = f.szakag;
        a.gyarto = f.gyarto;
        a.cikkszam = f.cikkszam;
        a.nev = f.nev;
        a.kategoria = f.kategoria;
        a.egyseg = f.egyseg;
        a.kiszereles = f.kiszereles;
        a.adatlapUrl = f.adatlapUrl;
        a.keresoUrl = f.keresoUrl;
        a.megjegyzes = f.megjegyzes;
        a.aktiv = f.aktiv;
        return a;
    }

    private static final class AnyagModell extends AbstractTableModel {
        private final String[] oszlop = {
            "Név", "Cikkszám", "Szakág", "Kategória", "Egység", "Nettó ár", "Állapot"
        };
        private List<SzakagiAnyag> sorok = new ArrayList<>();
        private Map<Integer, SzakagiAnyagAr> arak = new HashMap<>();

        void tolt(List<SzakagiAnyag> lista, Map<Integer, SzakagiAnyagAr> arak) {
            this.sorok = lista == null ? new ArrayList<>() : lista;
            this.arak = arak == null ? new HashMap<>() : arak;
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
            SzakagiAnyag a = sorok.get(rowIndex);
            SzakagiAnyagAr ar = arak.get(a.id);
            switch (columnIndex) {
                case 0:
                    return a.nev;
                case 1:
                    return a.cikkszam;
                case 2:
                    return a.szakag;
                case 3:
                    return a.kategoria;
                case 4:
                    return a.egyseg;
                case 5:
                    return ar == null || ar.nettoEgysegar == null ? "" : ar.nettoEgysegar;
                case 6:
                    if (ar == null) {
                        return "árazatlan";
                    }
                    return ar.kezi ? "kézi ár" : "internetes";
                default:
                    return "";
            }
        }
    }
}
