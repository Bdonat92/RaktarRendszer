package RajzKezeles;

import FoSzal.Funkciok;
import MunkaKezeles.RajzKoltsegvetesService;
import FoSzal.KezeloFelulet;
import FoSzal.MobileIconSync;
import java.util.logging.Logger;
import java.util.logging.Level;
import java.util.logging.FileHandler;
import java.util.logging.SimpleFormatter;
import java.io.IOException;

import java.awt.Component;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Image;
import java.beans.PropertyVetoException;
import java.io.File;
import java.nio.file.Files;
import java.nio.file.StandardCopyOption;
import javax.swing.JFileChooser;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import javax.swing.Icon;
import javax.swing.ImageIcon;
import javax.swing.DefaultCellEditor;
import javax.swing.JComboBox;
import javax.swing.JTable;
import javax.swing.UIManager;
import javax.swing.filechooser.FileNameExtensionFilter;
import javax.swing.border.Border;
import javax.swing.event.TableModelEvent;
import javax.swing.event.TableModelListener;
import javax.swing.plaf.basic.BasicInternalFrameUI;
import javax.swing.table.DefaultTableCellRenderer;
import javax.swing.table.DefaultTableModel;
import javax.swing.table.TableCellRenderer;
import javax.swing.table.TableColumn;
import javax.swing.tree.DefaultMutableTreeNode;
import javax.swing.tree.DefaultTreeModel;
import javax.swing.tree.TreePath;

public class UjEszkoz extends javax.swing.JInternalFrame {
    private static final Logger logger = Logger.getLogger(UjEszkoz.class.getName());
    static {
        try {
            FileHandler fh = new FileHandler("log/application.log", 5 * 1024 * 1024, 5, true);
            fh.setFormatter(new SimpleFormatter());
            logger.addHandler(fh);
        } catch (IOException e) {
            logger.log(Level.SEVERE, "Hiba történt a logger FileHandler inicializálása közben", e);
        }
    }


    KezeloFelulet FoAblak = null;
    int TablaValt = 0;
    String Feltetel = "";
    JTable tabla;
    Border EredetiBorder = null;
    List TermekLista = new ArrayList();;
    DefaultMutableTreeNode termekek;
    int frissit = 0;
    JComboBox<Ikon> comboBox;
    private String feltoltottIkonPath = null;
    private boolean szerkesztesMod = false;
    private String szerkesztettEszkozId = null;
    private String eredetiEszkozNev = null;
    private final Map<String, String> termekIdByNev = new HashMap<>();
    private final Map<String, String[]> egysegByTermekId = new HashMap<>();
    private static final String SZK_KATEGORIA = "Villanyszerelés / Elosztószekrény";
    private static final String TIPUS_SZEKRENY = "Szekrény";
    private javax.swing.JLabel modulSzelessegLabel;
    private javax.swing.JSpinner modulSzelessegMezo;
    private javax.swing.JButton ikonFeltoltesBtn;
    private javax.swing.JLabel ajanlatNevCimke;
    private javax.swing.JTextArea ajanlatNevMezo;
    private javax.swing.JScrollPane ajanlatNevGorgo;

    private static class AnyagFaElem {
        final String id;
        final String nev;
        final boolean termek;

        AnyagFaElem(String id, String nev, boolean termek) {
            this.id = id;
            this.nev = nev;
            this.termek = termek;
        }

        @Override
        public String toString() {
            return nev;
        }
    }
    
    public UjEszkoz(KezeloFelulet ablak)  {
        initComponents();
        setFrameIcon(new javax.swing.ImageIcon(getClass().getResource("/Kepek/Menu/add.png")));
        this.setLocation(10, 30);
        FoAblak = ablak;
        KategoriaLista();
        
        AnyagFaBetolt();
        IkonPanel.setLayout(new FlowLayout());
        IkonPanel.setPreferredSize(new Dimension(220, 50));
        IkonPanel.setMaximumSize(new Dimension(220, 50));
        IkonPanel.setMinimumSize(new Dimension(220, 50));
        IkonPanel.setVisible(false);

// Ikonok betöltése
List<Ikon> ikonLista = loadIconsFromFolder(getIkonMappaPath());

// Ha nincs ikon, adjunk hozzá egy üzenetet
if (ikonLista.isEmpty()) {
    ikonLista.add(new Ikon("Nincs ikon!", UIManager.getIcon("OptionPane.errorIcon")));
}

// JComboBox létrehozása
comboBox = new JComboBox<>(ikonLista.toArray(new Ikon[0]));
comboBox.setRenderer(new IconComboBoxRenderer());
comboBox.setPreferredSize(new Dimension(180, 30));

IkonPanel.add(comboBox);
ikonFeltoltesBtn = new javax.swing.JButton("Ikon feltöltése");
ikonFeltoltesBtn.addActionListener(e -> ikonFeltoltes());
IkonPanel.add(ikonFeltoltesBtn);

        modulSzelessegLabel = new javax.swing.JLabel("Férőhely / sor (modul):");
        modulSzelessegMezo = new javax.swing.JSpinner(new javax.swing.SpinnerNumberModel(12, 1, 48, 1));
        IkonPanel.add(modulSzelessegLabel);
        IkonPanel.add(modulSzelessegMezo);

        kategoriaLista.addActionListener(e -> frissitRajzEszkozPanel());
        frissitRajzEszkozPanel();
        ajanlatNevMezoFelvetel();

        KatFa1.addMouseListener(new java.awt.event.MouseAdapter() {
            public void mouseClicked(java.awt.event.MouseEvent evt) {
                if(evt.getClickCount() == 2) {
                    if(frissit == 1) {
                        frissit = 0;
                    }
                    else if(KatFa1.getSelectionPaths() != null) {
                        DefaultMutableTreeNode selectedNode = (DefaultMutableTreeNode) KatFa1.getLastSelectedPathComponent();
                        if (selectedNode == null) {
                            return;
                        }
                        Object obj = selectedNode.getUserObject();
                        if (!(obj instanceof AnyagFaElem)) {
                            return;
                        }
                        AnyagFaElem elem = (AnyagFaElem) obj;
                        if (!elem.termek) {
                            return;
                        }
                        String termekNev = elem.nev;
                        int szerepel = 0;
                        for(int a = 0; a < KellTermekek.getRowCount(); a++) {
                            if(KellTermekek.getValueAt(a, 0).equals(termekNev)) {
                                a = KellTermekek.getRowCount();
                                FoAblak.Informacio("Ez a termék már szerepel a táblázatban!");
                                szerepel = 1;
                            }
                        }
                        if (szerepel == 0) {
                            DefaultTableModel model = (DefaultTableModel) KellTermekek.getModel();
                            ImageIcon icon = new javax.swing.ImageIcon(getClass().getResource("/Kepek/torol.png"));
                            termekIdByNev.put(termekNev, elem.id);
                            model.addRow(new Object[]{termekNev, alapEgyseg(elem.id), "0", icon});
                        }
                    }
                }
            }
        });
        Beill();
    }

    public UjEszkoz(KezeloFelulet ablak, String eszkozId) {
        this(ablak);
        szerkesztesMod = true;
        szerkesztettEszkozId = eszkozId;
        setTitle("Eszköz szerkesztése");
        frissitTabCim();
        MentesBtn.setText("Módosítás mentése");
        betoltSzerkeszteshez();
    }

    private void betoltSzerkeszteshez() {
        if (szerkesztettEszkozId == null || szerkesztettEszkozId.trim().isEmpty()) {
            FoAblak.InfoPanel("Sikertelen - Nem található a szerkesztendő eszköz.");
            return;
        }
        FoAblak.mysql.ensureEszkozAjanlatNev();
        List<Map<String, Object>> eszkozAdatok = FoAblak.mysql.lekerAdatok(
                "eszkozok",
                Arrays.asList("id", "nev", "kategoria", "tipus", "ikon", "ajanlat_nev"),
                "WHERE id='" + szerkesztettEszkozId + "' LIMIT 1"
        );
        if (eszkozAdatok.isEmpty()) {
            FoAblak.InfoPanel("Sikertelen - Nem található a szerkesztendő eszköz.");
            return;
        }

        Map<String, Object> row = eszkozAdatok.get(0);
        String eszkozNev = ertek(row, "nev");
        String kategoria = ertek(row, "kategoria");
        String tipus = ertek(row, "tipus");
        String ikon = ertek(row, "ikon");

        eredetiEszkozNev = eszkozNev;
        nev.setText(eszkozNev);
        if (ajanlatNevMezo != null) {
            ajanlatNevMezo.setText(ertek(row, "ajanlat_nev"));
        }
        setTitle("Eszköz szerkesztése - " + eszkozNev);
        frissitTabCim();
        if (!kategoriaComboTartalmaz(kategoria)) {
            kategoriaLista.addItem(kategoria);
        }
        kategoriaLista.setSelectedItem(kategoria);
        eszkoz.setSelectedItem(tipus);
        if ("Ikon".equals(tipus)) {
            ikonKivalaszt(ikon);
        }
        FoAblak.mysql.ensureEszkozModulSzelesseg();
        String modTe = FoAblak.mysql.Leker("eszkozok", "modul_szelesseg",
                "WHERE id='" + szerkesztettEszkozId + "'");
        int te = Funkciok.SzovegSzamma(modTe);
        if (TIPUS_SZEKRENY.equals(tipus) && te <= 0) {
            te = 12;
        }
        try {
            int max = TIPUS_SZEKRENY.equals(tipus) ? 48 : 12;
            modulSzelessegMezo.setValue(Math.max(1, Math.min(max, te > 0 ? te : 1)));
        } catch (Exception ignore) {
        }
        frissitRajzEszkozPanel();
        FoAblak.mysql.ensureEszkozTermekEgyseg();

        DefaultTableModel model = (DefaultTableModel) KellTermekek.getModel();
        model.setRowCount(0);
        termekIdByNev.clear();
        List<Map<String, Object>> anyagok = FoAblak.mysql.lekerAdatok(
                "eszkoz_termekek",
                Arrays.asList("termek_id", "mennyiseg", "egyseg"),
                "WHERE eszkoz_id='" + szerkesztettEszkozId + "'"
        );
        ImageIcon torlesIkon = new javax.swing.ImageIcon(getClass().getResource("/Kepek/torol.png"));
        for (Map<String, Object> anyag : anyagok) {
            String termekId = ertek(anyag, "termek_id");
            String termekNev = FoAblak.mysql.Leker("termekek", "nev", "WHERE id='" + termekId + "'");
            String mentett = ertek(anyag, "egyseg").trim();
            String egyseg = mentett.isEmpty() || "null".equalsIgnoreCase(mentett) ? alapEgyseg(termekId) : mentett;
            String mennyiseg = ertek(anyag, "mennyiseg");
            termekIdByNev.put(termekNev, termekId);
            model.addRow(new Object[]{termekNev, egyseg, mennyiseg, torlesIkon});
        }
    }

    private String termekIdASorbol(int row) {
        if (row < 0 || row >= KellTermekek.getRowCount()) {
            return "";
        }
        Object nev = KellTermekek.getValueAt(row, 0);
        if (nev == null) {
            return "";
        }
        String id = termekIdByNev.get(nev.toString());
        return id == null ? "" : id;
    }

    /** [0] alap egység, [1] második egység, ha van. */
    private String[] termekEgysegek(String termekId) {
        if (termekId == null || termekId.isBlank()) {
            return new String[]{"", ""};
        }
        String[] meglevo = egysegByTermekId.get(termekId);
        if (meglevo != null) {
            return meglevo;
        }
        String feltetel = "WHERE id='" + sqlEscape(termekId) + "'";
        String alap = tisztitEgyseg(FoAblak.mysql.Leker("termekek", "egyseg", feltetel));
        String masodik = tisztitEgyseg(FoAblak.mysql.Leker("termekek", "egyseg2", feltetel));
        String[] par = new String[]{alap, masodik};
        egysegByTermekId.put(termekId, par);
        return par;
    }

    private String alapEgyseg(String termekId) {
        java.util.List<String> lista = valaszthatoEgysegek(termekId);
        return lista.isEmpty() ? "" : lista.get(0);
    }

    private java.util.List<String> valaszthatoEgysegek(String termekId) {
        String[] par = termekEgysegek(termekId);
        java.util.List<String> lista = new ArrayList<>();
        if (!par[0].isBlank()) {
            lista.add(par[0]);
        }
        if (!par[1].isBlank() && !par[1].equalsIgnoreCase(par[0])) {
            lista.add(par[1]);
        }
        return lista;
    }

    private static String tisztitEgyseg(String szoveg) {
        if (szoveg == null || szoveg.isBlank()) {
            return "";
        }
        return szoveg.replaceAll("(?i)<[^>]+>", "").replace("&nbsp;", " ").trim();
    }

    private String ertek(Map<String, Object> row, String kulcs) {
        Object value = row.get(kulcs);
        return value == null ? "" : String.valueOf(value);
    }

    private boolean kategoriaComboTartalmaz(String kategoria) {
        for (int i = 0; i < kategoriaLista.getItemCount(); i++) {
            Object item = kategoriaLista.getItemAt(i);
            if (item != null && item.toString().equals(kategoria)) {
                return true;
            }
        }
        return false;
    }

    private void ikonKivalaszt(String ikonNev) {
        if (ikonNev == null || ikonNev.trim().isEmpty() || comboBox == null) {
            return;
        }
        for (int i = 0; i < comboBox.getItemCount(); i++) {
            if (ikonNev.equals(comboBox.getItemAt(i).toString())) {
                comboBox.setSelectedIndex(i);
                return;
            }
        }
        Ikon ikonElem = new Ikon(ikonNev, UIManager.getIcon("OptionPane.informationIcon"));
        comboBox.addItem(ikonElem);
        comboBox.setSelectedItem(ikonElem);
    }

    private String sqlEscape(String ertek) {
        return ertek == null ? "" : ertek.replace("'", "''");
    }

    private void frissitTabCim() {
        if (FoAblak == null || FoAblak.ValtoAblak == null) {
            return;
        }
        int tabIndex = FoAblak.ValtoAblak.indexOfComponent(this);
        if (tabIndex >= 0) {
            FoAblak.ValtoAblak.setTitleAt(tabIndex, getTitle());
        }
    }
    private static List<Ikon> loadIconsFromFolder(String folderPath) {
        List<Ikon> ikonLista = new ArrayList<>();
        File folder = new File(folderPath);

        if (folder.exists() && folder.isDirectory()) {
            File[] files = folder.listFiles((dir, name) -> name.toLowerCase().endsWith(".png") || name.toLowerCase().endsWith(".jpg"));

            if (files != null) {
                for (File file : files) {
                    ImageIcon icon = new ImageIcon(file.getAbsolutePath());

                    // Kép méretezése, hogy megfelelően jelenjen meg a JComboBox-ban
                    Image img = icon.getImage().getScaledInstance(24, 24, Image.SCALE_SMOOTH);
                    icon = new ImageIcon(img);

                    String name = file.getName().replaceFirst("[.][^.]+$", ""); // Fájlnévből levágjuk a kiterjesztést
                    ikonLista.add(new Ikon(name, icon));
                }
            }
        } else {
            System.err.println("Az ikonok mappa nem található!");
        }

        return ikonLista;
    }

    private String getIkonMappaPath() {
        String base = FoAblak.one_drive == null ? "" : FoAblak.one_drive.trim();
        if (base.isEmpty() || "Nincs".equalsIgnoreCase(base)) {
            return "";
        }
        if (!base.isEmpty() && !base.endsWith("\\") && !base.endsWith("/")) {
            base = base + "\\";
        }
        return base + "Kepek\\Villamos_icon";
    }

    /** Ikon másolása a Villamos_icon mappába + feltöltés a mobil API-ra; visszaadja a DB-ben tárolt kulcsot. */
    private String normalizeAndPublishIcon(String ikonNev) {
        if (ikonNev == null || ikonNev.trim().isEmpty()) {
            return "";
        }
        try {
            File source;
            String key;
            if (ikonNev.regionMatches(true, 0, "file:", 0, 5)) {
                source = new File(ikonNev.substring(5));
                key = MobileIconSync.sanitizeKey(source.getName());
                if (key.isEmpty()) {
                    key = MobileIconSync.sanitizeKey(nev.getText());
                }
            } else {
                key = MobileIconSync.sanitizeKey(ikonNev);
                String folder = getIkonMappaPath();
                if (folder.isEmpty()) {
                    source = null;
                } else {
                    source = new File(folder, key + ".png");
                }
            }
            if (key.isEmpty()) {
                return ikonNev;
            }
            String folder = getIkonMappaPath();
            if (ikonNev.regionMatches(true, 0, "file:", 0, 5) && source != null && source.isFile() && !folder.isEmpty()) {
                File destDir = new File(folder);
                destDir.mkdirs();
                File dest = new File(destDir, key + ".png");
                Files.copy(source.toPath(), dest.toPath(), StandardCopyOption.REPLACE_EXISTING);
                source = dest;
            }
            if (source != null && source.isFile()) {
                MobileIconSync.uploadPng(source, key);
            }
            return key;
        } catch (Exception ex) {
            logger.log(Level.WARNING, "Ikon publikálás mobilra", ex);
            return ikonNev.startsWith("file:") ? MobileIconSync.sanitizeKey(ikonNev) : ikonNev;
        }
    }

    private void ikonFeltoltes() {
        JFileChooser chooser = new JFileChooser();
        chooser.setDialogTitle("Ikon kép kiválasztása");
        chooser.setAcceptAllFileFilterUsed(false);
        chooser.setFileFilter(new FileNameExtensionFilter("Kép fájlok", "png", "jpg", "jpeg", "gif", "webp"));
        int result = chooser.showOpenDialog(this);
        if (result != JFileChooser.APPROVE_OPTION) {
            return;
        }
        File file = chooser.getSelectedFile();
        if (file == null || !file.exists()) {
            return;
        }
        ImageIcon rawIcon = new ImageIcon(file.getAbsolutePath());
        Image img = rawIcon.getImage().getScaledInstance(24, 24, Image.SCALE_SMOOTH);
        Ikon uj = new Ikon("[Feltöltött] " + file.getName(), new ImageIcon(img));
        comboBox.addItem(uj);
        comboBox.setSelectedItem(uj);
        feltoltottIkonPath = file.getAbsolutePath();
    }
   
    public void AblakFrissit(int Tipus) {
        if(Tipus == 1) {
            Object kivalasztott = kategoriaLista.getSelectedItem();
            if (szerkesztesMod && szerkesztettEszkozId != null) {
                String aktualis = FoAblak.mysql.Leker("eszkozok", "kategoria", "WHERE id='" + szerkesztettEszkozId + "'");
                if (aktualis != null && !aktualis.isEmpty()) {
                    kivalasztott = aktualis;
                }
            }
            kategoriaLista.removeAllItems();
            KategoriaLista();
            if (kivalasztott != null) {
                String kategoria = kivalasztott.toString();
                if (!kategoriaComboTartalmaz(kategoria)) {
                    kategoriaLista.addItem(kategoria);
                }
                kategoriaLista.setSelectedItem(kategoria);
            }
            AnyagFaBetolt();
        }
        else if(Tipus == 2) {
            Feltetel = "";
            if(KellTermekek.getRowCount() > 0) {
                Feltetel += " WHERE Nev != '"+KellTermekek.getValueAt(0, 0) +"'";
                for(int b = 1; b < KellTermekek.getRowCount(); b++) {
                    Feltetel += " AND Nev != '"+KellTermekek.getValueAt(b, 0) +"'";
                }
            }
        }
    }
    
    public void AblakFrissit(int Tipus, String Adat, String Adat1) {
        if(Tipus == 3) {
            for(int b = 0; b < KellTermekek.getRowCount(); b++) {
                if(KellTermekek.getValueAt(b, 0).equals(Adat)) {
                    TablaValt = 1;
                    KellTermekek.setValueAt(Adat1, b, 0);
                }
            }
        }
        else if(Tipus == 4) {
            DefaultTableModel dm = (DefaultTableModel) KellTermekek.getModel();
            for(int b = 0; b < KellTermekek.getRowCount(); b++) {
                if(KellTermekek.getValueAt(b, 0).equals(Adat)) {
                    TablaValt = 1;
                    dm.removeRow(b);
                }
            }
        }
    }
    

    private void KategoriaLista() {
        List<Map<String, Object>> records = FoAblak.mysql.lekerAdatok(
            "eszkozkategoriak",
            Arrays.asList("nev"),
            ""
        );
        for (Map<String, Object> rec : records) {
            String kategoria = rec.get("nev").toString();
            kategoriaLista.addItem(kategoria);
        }

    }

    private void AnyagFaBetolt() {
        DefaultMutableTreeNode root = new DefaultMutableTreeNode(new AnyagFaElem("0", "Anyagok", false));
        List<Map<String, Object>> kategoriak = FoAblak.mysql.lekerAdatok(
                "kategoriak",
                Arrays.asList("id", "nev", "fomappa"),
                "ORDER BY pozicio ASC, nev ASC"
        );
        Map<String, DefaultMutableTreeNode> katNodeMap = new HashMap<>();
        katNodeMap.put("0", root);

        // Több körös építés, hogy a szülő-gyerek kategóriák biztosan felépüljenek.
        int biztonsagiKor = 0;
        boolean valtozott = true;
        while (valtozott && biztonsagiKor < 10) {
            biztonsagiKor++;
            valtozott = false;
            for (Map<String, Object> kat : kategoriak) {
                String id = String.valueOf(kat.get("id"));
                String nev = String.valueOf(kat.get("nev"));
                String fomappa = String.valueOf(kat.get("fomappa"));
                if (katNodeMap.containsKey(id)) {
                    continue;
                }
                DefaultMutableTreeNode parent = katNodeMap.get(fomappa);
                if (parent != null) {
                    DefaultMutableTreeNode node = new DefaultMutableTreeNode(new AnyagFaElem(id, nev, false));
                    parent.add(node);
                    katNodeMap.put(id, node);
                    valtozott = true;
                }
            }
        }

        List<Map<String, Object>> termekek = FoAblak.mysql.lekerAdatok(
                "termekek",
                Arrays.asList("id", "nev", "kategoria"),
                "ORDER BY nev ASC"
        );
        for (Map<String, Object> termek : termekek) {
            String termekId = String.valueOf(termek.get("id"));
            String termekNev = String.valueOf(termek.get("nev"));
            String katId = String.valueOf(termek.get("kategoria"));
            DefaultMutableTreeNode katNode = katNodeMap.get(katId);
            if (katNode != null) {
                katNode.add(new DefaultMutableTreeNode(new AnyagFaElem(termekId, termekNev, true)));
            } else {
                root.add(new DefaultMutableTreeNode(new AnyagFaElem(termekId, termekNev, true)));
            }
        }
        KatFa1.setModel(new DefaultTreeModel(root));
        for (int i = KatFa1.getRowCount() - 1; i >= 1; i--) {
            KatFa1.collapseRow(i);
        }
        KatFa1.expandRow(0);
    }
    
    @SuppressWarnings("unchecked")
    // <editor-fold defaultstate="collapsed" desc="Generated Code">//GEN-BEGIN:initComponents
    private void initComponents() {

        jLabel2 = new javax.swing.JLabel();
        jLabel3 = new javax.swing.JLabel();
        jLabel4 = new javax.swing.JLabel();
        eszkoz = new javax.swing.JComboBox();
        kategoriaLista = new javax.swing.JComboBox();
        nev = new javax.swing.JTextField();
        jScrollPane1 = new javax.swing.JScrollPane();
        KellTermekek = new javax.swing.JTable();
        UjkategBtn = new javax.swing.JButton();
        MentesBtn = new javax.swing.JButton();
        BezarBtn = new javax.swing.JLabel();
        KivalasBtn = new javax.swing.JLabel();
        Text2 = new javax.swing.JLabel();
        jSeparator1 = new javax.swing.JSeparator();
        Text3 = new javax.swing.JLabel();
        jScrollPane2 = new javax.swing.JScrollPane();
        KatFa1 = new javax.swing.JTree();
        IkonPanel = new javax.swing.JPanel();

        setClosable(true);
        setIconifiable(true);
        setMaximizable(true);
        setResizable(true);
        setTitle("Új eszköz felvétele");
        setName("UjEszkoz"); // NOI18N
        setPreferredSize(new java.awt.Dimension(552, 510));

        jLabel2.setFont(new java.awt.Font("Arial", 1, 12)); // NOI18N
        jLabel2.setForeground(new java.awt.Color(51, 51, 51));
        jLabel2.setText("Eszköz megnevezése:");

        jLabel3.setFont(new java.awt.Font("Arial", 1, 12)); // NOI18N
        jLabel3.setForeground(new java.awt.Color(51, 51, 51));
        jLabel3.setText("Eszköz kategóriája:");

        jLabel4.setFont(new java.awt.Font("Arial", 1, 12)); // NOI18N
        jLabel4.setForeground(new java.awt.Color(51, 51, 51));
        jLabel4.setText("Rajz eszköz");

        eszkoz.setFont(new java.awt.Font("Arial", 0, 12)); // NOI18N
        eszkoz.setModel(new javax.swing.DefaultComboBoxModel(new String[] { "Egyenes - Magassággal", "Egyenes", "Téglalap", "Ikon", "Szekrény" }));
        eszkoz.setMinimumSize(new java.awt.Dimension(28, 20));
        eszkoz.setPreferredSize(new java.awt.Dimension(28, 20));
        eszkoz.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                eszkozActionPerformed(evt);
            }
        });

        kategoriaLista.setFont(new java.awt.Font("Arial", 0, 12)); // NOI18N

        nev.setFont(new java.awt.Font("Arial", 0, 12)); // NOI18N
        nev.setMinimumSize(new java.awt.Dimension(6, 22));
        nev.setPreferredSize(new java.awt.Dimension(6, 22));

        KellTermekek.setModel(new javax.swing.table.DefaultTableModel(
            new Object [][] {

            },
            new String [] {
                "Termék név", "Egység", "Mennyiség", " "
            }
        ) {
            Class[] types = new Class [] {
                java.lang.Object.class, java.lang.Object.class, java.lang.Object.class, Icon.class
            };
            boolean[] canEdit = new boolean [] {
                false, true, true, false
            };

            public Class getColumnClass(int columnIndex) {
                return types [columnIndex];
            }

            public boolean isCellEditable(int rowIndex, int columnIndex) {
                if (columnIndex == 1) {
                    return valaszthatoEgysegek(termekIdASorbol(rowIndex)).size() > 1;
                }
                return canEdit [columnIndex];
            }
        });
        JComboBox<String> egysegValaszto = new JComboBox<>();
        KellTermekek.getColumnModel().getColumn(1).setCellEditor(new DefaultCellEditor(egysegValaszto) {
            @Override
            public Component getTableCellEditorComponent(JTable table, Object value, boolean isSelected, int row, int column) {
                egysegValaszto.removeAllItems();
                for (String egyseg : valaszthatoEgysegek(termekIdASorbol(row))) {
                    egysegValaszto.addItem(egyseg);
                }
                if (value != null) {
                    egysegValaszto.setSelectedItem(String.valueOf(value));
                }
                return egysegValaszto;
            }
        });
        KellTermekek.addMouseListener(new java.awt.event.MouseAdapter() {
            public void mouseClicked(java.awt.event.MouseEvent evt) {
                KellTermekekMouseClicked(evt);
            }
        });
        jScrollPane1.setViewportView(KellTermekek);

        UjkategBtn.setIcon(new javax.swing.ImageIcon(getClass().getResource("/Kepek/03.png"))); // NOI18N
        UjkategBtn.setText("Új kategória");
        UjkategBtn.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                UjkategBtnActionPerformed(evt);
            }
        });

        MentesBtn.setIcon(new javax.swing.ImageIcon(getClass().getResource("/Kepek/Save.png"))); // NOI18N
        MentesBtn.setText("Mentés");
        MentesBtn.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                MentesBtnActionPerformed(evt);
            }
        });

        BezarBtn.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        BezarBtn.setIcon(new javax.swing.ImageIcon(getClass().getResource("/Kepek/bezaro.png"))); // NOI18N
        BezarBtn.addMouseListener(new java.awt.event.MouseAdapter() {
            public void mouseClicked(java.awt.event.MouseEvent evt) {
                BezarBtnMouseClicked(evt);
            }
        });

        KivalasBtn.setIcon(new javax.swing.ImageIcon(getClass().getResource("/Kepek/kival.png"))); // NOI18N
        KivalasBtn.setName("Kiválás"); // NOI18N
        KivalasBtn.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        KivalasBtn.addMouseListener(new java.awt.event.MouseAdapter() {
            public void mouseClicked(java.awt.event.MouseEvent evt) {
                KivalasBtnMouseClicked(evt);
            }
        });

        Text2.setFont(new java.awt.Font("Arial", 1, 12)); // NOI18N
        Text2.setForeground(new java.awt.Color(51, 51, 51));
        Text2.setIcon(new javax.swing.ImageIcon(getClass().getResource("/Kepek/16.png"))); // NOI18N
        Text2.setText("Általános adatok");

        Text3.setFont(new java.awt.Font("Arial", 1, 12)); // NOI18N
        Text3.setForeground(new java.awt.Color(51, 51, 51));
        Text3.setIcon(new javax.swing.ImageIcon(getClass().getResource("/Kepek/Menu/layout.png"))); // NOI18N
        Text3.setText("Szükséges anyagok/szolgáltatások");

        jScrollPane2.setViewportView(KatFa1);

        javax.swing.GroupLayout IkonPanelLayout = new javax.swing.GroupLayout(IkonPanel);
        IkonPanel.setLayout(IkonPanelLayout);
        IkonPanelLayout.setHorizontalGroup(
            IkonPanelLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGap(0, 323, Short.MAX_VALUE)
        );
        IkonPanelLayout.setVerticalGroup(
            IkonPanelLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGap(0, 31, Short.MAX_VALUE)
        );

        javax.swing.GroupLayout layout = new javax.swing.GroupLayout(getContentPane());
        getContentPane().setLayout(layout);
        layout.setHorizontalGroup(
            layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(layout.createSequentialGroup()
                .addContainerGap()
                .addGroup(layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                    .addGroup(layout.createSequentialGroup()
                        .addComponent(Text2)
                        .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                        .addComponent(jSeparator1))
                    .addGroup(layout.createSequentialGroup()
                        .addGap(35, 35, 35)
                        .addGroup(layout.createParallelGroup(javax.swing.GroupLayout.Alignment.TRAILING)
                            .addComponent(jLabel2)
                            .addComponent(jLabel4))
                        .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                        .addGroup(layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING, false)
                            .addComponent(nev, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE)
                            .addComponent(eszkoz, 0, 194, Short.MAX_VALUE))
                        .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                        .addGroup(layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                            .addGroup(layout.createSequentialGroup()
                                .addComponent(jLabel3, javax.swing.GroupLayout.PREFERRED_SIZE, 134, javax.swing.GroupLayout.PREFERRED_SIZE)
                                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                                .addComponent(kategoriaLista, javax.swing.GroupLayout.PREFERRED_SIZE, 208, javax.swing.GroupLayout.PREFERRED_SIZE))
                            .addComponent(IkonPanel, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE))
                        .addGap(0, 0, Short.MAX_VALUE))
                    .addGroup(layout.createSequentialGroup()
                        .addComponent(Text3)
                        .addContainerGap(javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE))
                    .addGroup(layout.createSequentialGroup()
                        .addGap(0, 0, Short.MAX_VALUE)
                        .addComponent(MentesBtn)
                        .addGap(10, 10, 10))
                    .addGroup(layout.createSequentialGroup()
                        .addComponent(UjkategBtn)
                        .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE)
                        .addComponent(BezarBtn)
                        .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                        .addComponent(KivalasBtn)
                        .addContainerGap())
                    .addGroup(javax.swing.GroupLayout.Alignment.TRAILING, layout.createSequentialGroup()
                        .addGroup(layout.createParallelGroup(javax.swing.GroupLayout.Alignment.TRAILING)
                            .addComponent(jScrollPane2, javax.swing.GroupLayout.Alignment.LEADING)
                            .addComponent(jScrollPane1))
                        .addContainerGap())))
        );
        layout.setVerticalGroup(
            layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(javax.swing.GroupLayout.Alignment.TRAILING, layout.createSequentialGroup()
                .addContainerGap()
                .addGroup(layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                    .addComponent(BezarBtn)
                    .addComponent(KivalasBtn)
                    .addComponent(UjkategBtn))
                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                .addGroup(layout.createParallelGroup(javax.swing.GroupLayout.Alignment.TRAILING)
                    .addComponent(Text2)
                    .addComponent(jSeparator1, javax.swing.GroupLayout.PREFERRED_SIZE, 10, javax.swing.GroupLayout.PREFERRED_SIZE))
                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                .addGroup(layout.createParallelGroup(javax.swing.GroupLayout.Alignment.BASELINE)
                    .addComponent(jLabel2)
                    .addComponent(nev, javax.swing.GroupLayout.PREFERRED_SIZE, 26, javax.swing.GroupLayout.PREFERRED_SIZE)
                    .addComponent(jLabel3)
                    .addComponent(kategoriaLista, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE))
                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                .addGroup(layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                    .addComponent(IkonPanel, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE)
                    .addComponent(jLabel4, javax.swing.GroupLayout.PREFERRED_SIZE, 23, javax.swing.GroupLayout.PREFERRED_SIZE)
                    .addComponent(eszkoz, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE))
                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.UNRELATED)
                .addComponent(jScrollPane2, javax.swing.GroupLayout.PREFERRED_SIZE, 221, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                .addComponent(Text3)
                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                .addComponent(jScrollPane1, javax.swing.GroupLayout.DEFAULT_SIZE, 58, Short.MAX_VALUE)
                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                .addComponent(MentesBtn)
                .addContainerGap())
        );

        getAccessibleContext().setAccessibleName("UjEszkoz");

        pack();
    }// </editor-fold>//GEN-END:initComponents

    private void UjkategBtnActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_UjkategBtnActionPerformed
        UjEszkozKategoria UjEszkozKategoria = new UjEszkozKategoria(FoAblak);
        UjEszkozKategoria.show();
    }//GEN-LAST:event_UjkategBtnActionPerformed

    private void MentesBtnActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_MentesBtnActionPerformed
        if (KellTermekek.isEditing()) {
            KellTermekek.getCellEditor().stopCellEditing();
        }
        String eszkozNev = nev.getText().trim().replaceAll("ő", "ö");
        if(eszkozNev.equals("")) {
            FoAblak.InfoPanel("Sikertelen - Nem adtad meg a termék nevét!");
        }
        else if(eszkozNev.length() > 255) {
            FoAblak.InfoPanel("Sikertelen - Túl hosszú az elnevezés, max 255 karakter!");
        }
        else if(letezoEszkozNev(eszkozNev)) {
            FoAblak.InfoPanel("Sikertelen - Már létezik ilyen elnevezésű termék!");
        }
        else if(kategoriaLista.getSelectedItem() == null) {
            FoAblak.InfoPanel("Sikertelen - Nincs hozzárendelve kategória!");
        }
        else {
            String ikon_nev = aktualisIkonNev();
            if (szerkesztesMod) {
                eszkozModosit(eszkozNev, ikon_nev);
                mentModulSzelessegHaKell(szerkesztettEszkozId);
                mentAjanlatNev(szerkesztettEszkozId);
            } else {
                long Eszkozid = FoAblak.mysql.UjEszkoz(eszkozNev,kategoriaLista.getSelectedItem().toString(),eszkoz.getSelectedItem().toString(),ikon_nev);
                eszkozAnyagokMentese(Eszkozid+"");
                mentModulSzelessegHaKell(String.valueOf(Eszkozid));
                mentAjanlatNev(String.valueOf(Eszkozid));
                FoAblak.InfoPanel("Siker - Termék sikeresen hozzáadva!");
                nev.setText("");
                if (ajanlatNevMezo != null) {
                    ajanlatNevMezo.setText("");
                }
            }

            FoAblak.AblakFrissit("Rajz olvasó",2);
            FoAblak.AblakFrissit("Tervezo",2);
            FoAblak.AblakFrissit("EszkozLista",1);
            FoAblak.AblakFrissit("EszkozTar");
            
        }
    }//GEN-LAST:event_MentesBtnActionPerformed

    private boolean letezoEszkozNev(String eszkozNev) {
        String feltetel = "WHERE nev='" + sqlEscape(eszkozNev) + "'";
        if (szerkesztesMod && szerkesztettEszkozId != null) {
            feltetel += " AND id!='" + szerkesztettEszkozId + "'";
        }
        return FoAblak.mysql.LekerSzam("eszkozok", feltetel) > 0;
    }

    /** Ikon választó vs. szekrény modul/sor beállítás (Elosztószekrény + Szekrény típus). */
    private void frissitRajzEszkozPanel() {
        if (IkonPanel == null) {
            return;
        }
        String kat = kategoriaLista.getSelectedItem() != null
                ? String.valueOf(kategoriaLista.getSelectedItem()) : "";
        String tip = eszkoz.getSelectedItem() != null
                ? String.valueOf(eszkoz.getSelectedItem()) : "";
        boolean elosztoKat = SZK_KATEGORIA.equals(kat);
        boolean ikonMod = "Ikon".equals(tip);
        boolean szekrenyMod = elosztoKat && TIPUS_SZEKRENY.equals(tip);

        IkonPanel.setVisible(ikonMod || szekrenyMod);
        if (comboBox != null) {
            comboBox.setVisible(ikonMod);
        }
        if (ikonFeltoltesBtn != null) {
            ikonFeltoltesBtn.setVisible(ikonMod);
        }
        if (modulSzelessegLabel != null) {
            modulSzelessegLabel.setVisible(szekrenyMod);
        }
        if (modulSzelessegMezo != null) {
            modulSzelessegMezo.setVisible(szekrenyMod);
            if (szekrenyMod) {
                try {
                    javax.swing.SpinnerNumberModel m = (javax.swing.SpinnerNumberModel) modulSzelessegMezo.getModel();
                    m.setMaximum(48);
                    m.setMinimum(1);
                } catch (Exception ignore) {
                }
            }
        }
        IkonPanel.revalidate();
        IkonPanel.repaint();
    }

    private void mentModulSzelessegHaKell(String eszkozId) {
        if (eszkozId == null || eszkozId.isBlank() || !szekrenyEszkozModulMezoAktiv()) {
            return;
        }
        FoAblak.mysql.ensureEszkozModulSzelesseg();
        int modul = Math.max(1, (Integer) modulSzelessegMezo.getValue());
        FoAblak.mysql.AdatAtir("eszkozok", "modul_szelesseg", String.valueOf(modul),
                "WHERE id='" + eszkozId + "'");
        EszkozTar.invalidateKatalogus();
    }

    private void ajanlatNevMezoFelvetel() {
        ajanlatNevCimke = new javax.swing.JLabel("Ajánlati megnevezés:");
        ajanlatNevCimke.setFont(new java.awt.Font("Arial", 1, 12));
        ajanlatNevCimke.setForeground(new java.awt.Color(51, 51, 51));
        ajanlatNevMezo = new javax.swing.JTextArea(3, 40);
        ajanlatNevMezo.setFont(new java.awt.Font("Arial", 0, 12));
        ajanlatNevMezo.setLineWrap(true);
        ajanlatNevMezo.setWrapStyleWord(true);
        ajanlatNevGorgo = new javax.swing.JScrollPane(ajanlatNevMezo);
        ajanlatNevGorgo.setPreferredSize(new Dimension(520, 58));

        javax.swing.GroupLayout layout = (javax.swing.GroupLayout) getContentPane().getLayout();
        layout.setHorizontalGroup(
            layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(layout.createSequentialGroup()
                .addContainerGap()
                .addGroup(layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                    .addGroup(layout.createSequentialGroup()
                        .addComponent(Text2)
                        .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                        .addComponent(jSeparator1))
                    .addGroup(layout.createSequentialGroup()
                        .addGap(35, 35, 35)
                        .addGroup(layout.createParallelGroup(javax.swing.GroupLayout.Alignment.TRAILING)
                            .addComponent(jLabel2)
                            .addComponent(jLabel4)
                            .addComponent(ajanlatNevCimke))
                        .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                        .addGroup(layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                            .addGroup(layout.createSequentialGroup()
                                .addGroup(layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING, false)
                                    .addComponent(nev, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE)
                                    .addComponent(eszkoz, 0, 194, Short.MAX_VALUE))
                                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                                .addGroup(layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                                    .addGroup(layout.createSequentialGroup()
                                        .addComponent(jLabel3, javax.swing.GroupLayout.PREFERRED_SIZE, 134, javax.swing.GroupLayout.PREFERRED_SIZE)
                                        .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                                        .addComponent(kategoriaLista, javax.swing.GroupLayout.PREFERRED_SIZE, 208, javax.swing.GroupLayout.PREFERRED_SIZE))
                                    .addComponent(IkonPanel, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE)))
                            .addComponent(ajanlatNevGorgo))
                        .addGap(0, 0, Short.MAX_VALUE))
                    .addGroup(layout.createSequentialGroup()
                        .addComponent(Text3)
                        .addContainerGap(javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE))
                    .addGroup(layout.createSequentialGroup()
                        .addGap(0, 0, Short.MAX_VALUE)
                        .addComponent(MentesBtn)
                        .addGap(10, 10, 10))
                    .addGroup(layout.createSequentialGroup()
                        .addComponent(UjkategBtn)
                        .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE)
                        .addComponent(BezarBtn)
                        .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                        .addComponent(KivalasBtn)
                        .addContainerGap())
                    .addGroup(javax.swing.GroupLayout.Alignment.TRAILING, layout.createSequentialGroup()
                        .addGroup(layout.createParallelGroup(javax.swing.GroupLayout.Alignment.TRAILING)
                            .addComponent(jScrollPane2, javax.swing.GroupLayout.Alignment.LEADING)
                            .addComponent(jScrollPane1))
                        .addContainerGap())))
        );
        layout.setVerticalGroup(
            layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(javax.swing.GroupLayout.Alignment.TRAILING, layout.createSequentialGroup()
                .addContainerGap()
                .addGroup(layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                    .addComponent(BezarBtn)
                    .addComponent(KivalasBtn)
                    .addComponent(UjkategBtn))
                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                .addGroup(layout.createParallelGroup(javax.swing.GroupLayout.Alignment.TRAILING)
                    .addComponent(Text2)
                    .addComponent(jSeparator1, javax.swing.GroupLayout.PREFERRED_SIZE, 10, javax.swing.GroupLayout.PREFERRED_SIZE))
                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                .addGroup(layout.createParallelGroup(javax.swing.GroupLayout.Alignment.BASELINE)
                    .addComponent(jLabel2)
                    .addComponent(nev, javax.swing.GroupLayout.PREFERRED_SIZE, 26, javax.swing.GroupLayout.PREFERRED_SIZE)
                    .addComponent(jLabel3)
                    .addComponent(kategoriaLista, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE))
                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                .addGroup(layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                    .addComponent(ajanlatNevCimke)
                    .addComponent(ajanlatNevGorgo, javax.swing.GroupLayout.PREFERRED_SIZE, 58, javax.swing.GroupLayout.PREFERRED_SIZE))
                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                .addGroup(layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                    .addComponent(IkonPanel, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE)
                    .addComponent(jLabel4, javax.swing.GroupLayout.PREFERRED_SIZE, 23, javax.swing.GroupLayout.PREFERRED_SIZE)
                    .addComponent(eszkoz, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE))
                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.UNRELATED)
                .addComponent(jScrollPane2, javax.swing.GroupLayout.PREFERRED_SIZE, 180, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                .addComponent(Text3)
                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                .addComponent(jScrollPane1, javax.swing.GroupLayout.DEFAULT_SIZE, 58, Short.MAX_VALUE)
                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                .addComponent(MentesBtn)
                .addContainerGap())
        );
        setPreferredSize(new java.awt.Dimension(560, 580));
    }

    private void mentAjanlatNev(String eszkozId) {
        if (eszkozId == null || eszkozId.isBlank() || ajanlatNevMezo == null) {
            return;
        }
        FoAblak.mysql.ensureEszkozAjanlatNev();
        String szoveg = ajanlatNevMezo.getText() == null ? "" : ajanlatNevMezo.getText().trim();
        FoAblak.mysql.AdatAtir("eszkozok", "ajanlat_nev", szoveg.isEmpty() ? null : szoveg,
                "WHERE id='" + eszkozId + "'");
    }

    private boolean szekrenyEszkozModulMezoAktiv() {
        return modulSzelessegMezo != null && modulSzelessegMezo.isVisible();
    }

    private String aktualisIkonNev() {
        String ikon_nev = "";
        if(eszkoz.getSelectedItem().equals("Ikon")) {
            if (comboBox.getSelectedItem() != null && comboBox.getSelectedItem().toString().startsWith("[Feltöltött] ")
                    && feltoltottIkonPath != null) {
                ikon_nev = "file:" + feltoltottIkonPath;
            } else if (comboBox.getSelectedItem() != null) {
                ikon_nev = comboBox.getSelectedItem().toString();
            }
            ikon_nev = normalizeAndPublishIcon(ikon_nev);
        }
        return ikon_nev;
    }

    private void eszkozModosit(String eszkozNev, String ikonNev) {
        boolean sikeres = FoAblak.mysql.EszkozModosit(
                szerkesztettEszkozId,
                eszkozNev,
                kategoriaLista.getSelectedItem().toString(),
                eszkoz.getSelectedItem().toString(),
                ikonNev,
                eszkozAnyagokAdatok(),
                eredetiEszkozNev
        );
        if (!sikeres) {
            FoAblak.InfoPanel("Sikertelen - Az eszköz módosítása nem sikerült!");
            return;
        }
        RajzKoltsegvetesService.invalidateAnyagCache();
        eredetiEszkozNev = eszkozNev;
        nev.setText(eszkozNev);
        setTitle("Eszköz szerkesztése - " + eszkozNev);
        frissitTabCim();
        FoAblak.InfoPanel("Siker - Eszköz módosítva!");
    }

    private void eszkozAnyagokMentese(String eszkozId) {
        for (String[] anyag : eszkozAnyagokAdatok()) {
            FoAblak.mysql.UjEszkozTermek(eszkozId, anyag[0], anyag[1], anyag.length > 2 ? anyag[2] : null);
        }
        RajzKoltsegvetesService.invalidateAnyagCache();
    }

    private List<String[]> eszkozAnyagokAdatok() {
        if (KellTermekek.isEditing()) {
            KellTermekek.getCellEditor().stopCellEditing();
        }
        List<String[]> anyagok = new ArrayList<>();
        for(int a = 0; a < KellTermekek.getRowCount(); a++) {
            Object termekNev = KellTermekek.getValueAt(a, 0);
            Object mennyiseg = KellTermekek.getValueAt(a, 2);
            Object egyseg = KellTermekek.getValueAt(a, 1);
            if (termekNev == null || mennyiseg == null) {
                continue;
            }
            String termekId = termekIdByNev.get(termekNev.toString());
            if (termekId == null || termekId.isEmpty()) {
                termekId = FoAblak.mysql.Leker("termekek", "id", "WHERE nev='"+sqlEscape(termekNev.toString())+"'");
            }
            if (!termekId.isEmpty()) {
                String mentettEgyseg = egyseg == null ? "" : egyseg.toString().trim();
                anyagok.add(new String[]{termekId, mennyiseg.toString(), mentettEgyseg});
            }
        }
        return anyagok;
    }

    private void eszkozActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_eszkozActionPerformed
        frissitRajzEszkozPanel();
    }//GEN-LAST:event_eszkozActionPerformed

    private void BezarBtnMouseClicked(java.awt.event.MouseEvent evt) {//GEN-FIRST:event_BezarBtnMouseClicked
        FoAblak.ValtoAblak.remove(FoAblak.ValtoAblak.getSelectedIndex());
        if(FoAblak.ValtoAblak.getTabCount() == 0) {
            FoAblak.ValtoAblak.hide();
            FoAblak.repaint();
        }
    }//GEN-LAST:event_BezarBtnMouseClicked

    private void KivalasBtnMouseClicked(java.awt.event.MouseEvent evt) {//GEN-FIRST:event_KivalasBtnMouseClicked
        if(KivalasBtn.getName().equals("Kiválás")) {
            Kivalas();
            BezarBtn.hide();
        }
        else {
            KivalasBtn.setName("Kiválás");
            Beill();
            BezarBtn.show();
        }
    }//GEN-LAST:event_KivalasBtnMouseClicked

    private void KellTermekekMouseClicked(java.awt.event.MouseEvent evt) {//GEN-FIRST:event_KellTermekekMouseClicked
        if(evt.getClickCount() == 2 && KellTermekek.getSelectedColumn() == 3) {
            DefaultTableModel dm = (DefaultTableModel) KellTermekek.getModel();
            dm.removeRow(KellTermekek.getSelectedRow());
        }
    }//GEN-LAST:event_KellTermekekMouseClicked

    public void Kivalas() {
        KivalasBtn.setName("Beillesztés");
        KivalasBtn.setIcon(new javax.swing.ImageIcon(getClass().getResource("/Kepek/beill.png")));
        //Ablak vizsgálat
        FoAblak.mdIFrameLebegore(this, EredetiBorder);
        if(FoAblak.ValtoAblak.getTabCount() == 0) {
            FoAblak.ValtoAblak.hide();
        }
        this.setSize(this.getPreferredSize().width, this.getPreferredSize().height);
        FoAblak.repaint();
    }
    
    public void Beill() {
        KivalasBtn.setIcon(new javax.swing.ImageIcon(getClass().getResource("/Kepek/kival.png")));
        EredetiBorder = KezeloFelulet.mdIFrameKeretEltuntetTabhoz(this);
        //Termekek.setBorder(eredeti);
        //Termekek.add(titlePane);
        if(FoAblak.ValtoAblak.getTabCount() == 0) {
            FoAblak.ValtoAblak.show();
        }
        FoAblak.ValtoAblak.addTab(this.getTitle(), this);
        FoAblak.ValtoAblak.setSelectedIndex(FoAblak.ValtoAblak.getTabCount()-1);
        FoAblak.repaint();
    }
    
    // Variables declaration - do not modify//GEN-BEGIN:variables
    private javax.swing.JLabel BezarBtn;
    private javax.swing.JPanel IkonPanel;
    private javax.swing.JTree KatFa1;
    private javax.swing.JTable KellTermekek;
    private javax.swing.JLabel KivalasBtn;
    private javax.swing.JButton MentesBtn;
    private javax.swing.JLabel Text2;
    private javax.swing.JLabel Text3;
    private javax.swing.JButton UjkategBtn;
    private javax.swing.JComboBox eszkoz;
    private javax.swing.JLabel jLabel2;
    private javax.swing.JLabel jLabel3;
    private javax.swing.JLabel jLabel4;
    private javax.swing.JScrollPane jScrollPane1;
    public javax.swing.JScrollPane jScrollPane2;
    private javax.swing.JSeparator jSeparator1;
    public javax.swing.JComboBox kategoriaLista;
    private javax.swing.JTextField nev;
    // End of variables declaration//GEN-END:variables
}
