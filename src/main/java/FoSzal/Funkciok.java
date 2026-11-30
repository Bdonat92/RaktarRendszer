package FoSzal;

import TermekKezeles.TermekAdatlap;
import TermekKezeles.TermekSzerk;
import java.awt.Color;
import java.awt.Component;
import java.awt.Font;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.event.MouseListener;
import java.util.logging.Logger;
import java.util.logging.Level;
import java.util.logging.FileHandler;
import java.util.logging.SimpleFormatter;
import java.io.File;
import java.io.IOException;
import java.math.BigDecimal;
import java.math.RoundingMode;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;
import javax.swing.DefaultCellEditor;
import javax.swing.DefaultComboBoxModel;
import javax.swing.Icon;
import javax.swing.ImageIcon;
import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JList;
import javax.swing.JTable;
import javax.swing.JTextField;
import javax.swing.JTree;
import javax.swing.ListSelectionModel;
import javax.swing.plaf.basic.BasicComboBoxRenderer;
import javax.swing.table.DefaultTableCellRenderer;
import javax.swing.table.DefaultTableModel;
import javax.swing.table.TableCellRenderer;
import javax.swing.table.TableColumn;
import javax.swing.tree.DefaultMutableTreeNode;
import javax.swing.tree.DefaultTreeModel;
import javax.swing.tree.TreePath;

public class Funkciok {
    private static final Logger logger = Logger.getLogger(Funkciok.class.getName());
    private static Map<Integer, String[]> rowComboItems = new HashMap<>();
    private static final ImageIcon icon1 = new ImageIcon(Funkciok.class.getResource("/Kepek/szerk.png"));
    private static final ImageIcon icon2 = new ImageIcon(Funkciok.class.getResource("/Kepek/torol.png"));
    static {
        try {
            FileHandler fh = new FileHandler("log/application.log", 5 * 1024 * 1024, 5, true);
            fh.setFormatter(new SimpleFormatter());
            logger.addHandler(fh);
        } catch (IOException e) {
            logger.log(Level.SEVERE, "Hiba történt a logger FileHandler inicializálása közben", e);
        }
    }


    
    public static void Beszallitok(KezeloFelulet FoAblak, JComboBox beszallito, String feltetel) {
        // Csak a "Nev" oszlopra van szükségünk, ezért listába tesszük
        List<String> oszlopok = Arrays.asList("Nev");
        // Nincs extra feltétel, így üres feltétel string
        // Lekérjük a beszállítókat a "beszallitok" táblából
        List<Map<String, Object>> beszallitokData = FoAblak.mysql.lekerAdatok("beszallitok", oszlopok, feltetel);

        // Az eredményeket bejárva hozzáadjuk az egyes beszállítókat a combobox-hoz
        for (Map<String, Object> row : beszallitokData) {
            String nev = String.valueOf(row.get("Nev"));
            beszallito.addItem(nev);
        }

    }
    
   // Új, bővített metódus, amely a filterEladasi paramétert is várja
    public static void TermekKategoriaListaLeker(KezeloFelulet FoAblak, JTree KatFa, boolean filterEladasi) {
        // Gyökér csomópont létrehozása
        DefaultMutableTreeNode root = new DefaultMutableTreeNode(new Category(0, "Termékek", 0));

        // Két Map: egy a kategóriák csoportosításához, egy pedig a csomópontok tárolásához
        Map<Integer, List<Category>> categoryMap = new HashMap<>();
        Map<Integer, DefaultMutableTreeNode> nodeMap = new HashMap<>();

        // Ha a szűrés be van kapcsolva, először lekérdezzük, mely kategóriákhoz tartozik termék, melynek eladasi értéke 1
        Set<Integer> validCategoryIds = new HashSet<>();
        if (filterEladasi) {
            List<String> termekOszlopok = Arrays.asList("DISTINCT kategoria AS kategoria");
            String termekFeltetel = "WHERE eladasi = 1";
            List<Map<String, Object>> termekekData = FoAblak.mysql.lekerAdatok("termekek", termekOszlopok, termekFeltetel);
            for (Map<String, Object> row : termekekData) {
                int katId = Funkciok.SzovegSzamma(String.valueOf(row.get("kategoria")));
                validCategoryIds.add(katId);
            }
        }

        // Lekérdezzük a kategóriákat
        List<String> kategoriakOszlopok = Arrays.asList("id", "nev", "fomappa", "pozicio");
        String kategoriakFeltetel = "ORDER BY pozicio ASC";
        List<Map<String, Object>> kategoriakData = FoAblak.mysql.lekerAdatok("kategoriak", kategoriakOszlopok, kategoriakFeltetel);

        // Építünk egy mappinget, hogy minden kategória azonosítóhoz elérjük a szülőjét,
        // valamint egy listát is, hogy később végigiterálhassunk az összes kategórián
        Map<Integer, Integer> parentMapping = new HashMap<>();
        List<Category> allCategories = new ArrayList<>();
        for (Map<String, Object> row : kategoriakData) {
            int id = Funkciok.SzovegSzamma(String.valueOf(row.get("id")));
            String nev = String.valueOf(row.get("nev"));
            int fomappa = Funkciok.SzovegSzamma(String.valueOf(row.get("fomappa")));
            parentMapping.put(id, fomappa);
            Category category = new Category(id, nev, fomappa);
            allCategories.add(category);
        }

        // Ha a szűrés be van kapcsolva, propagáljuk felfelé a valid kategóriaazonosítókat,
        // hogy a szülők is megjelenjenek, ha valamelyik almappa megfelel a feltételnek.
        if (filterEladasi) {
            Set<Integer> extendedValidCategoryIds = new HashSet<>();
            for (Integer id : validCategoryIds) {
                int current = id;
                extendedValidCategoryIds.add(current);
                // Addig megyünk felfelé, amíg van szülő (és az nem 0, ami a gyökér)
                while (parentMapping.containsKey(current) && parentMapping.get(current) != 0) {
                    current = parentMapping.get(current);
                    extendedValidCategoryIds.add(current);
                }
            }
            validCategoryIds = extendedValidCategoryIds;
        }

        // A kategóriák szűrése és csoportosítása
        for (Category cat : allCategories) {
            if (filterEladasi && !validCategoryIds.contains(cat.getId())) {
                continue;
            }
            categoryMap.computeIfAbsent(cat.getFomappa(), k -> new ArrayList<>()).add(cat);
        }

        // Rekurzív faépítés a kategóriákból, a gyökér (parentId = 0) kezdőpontjával
        buildCategoryTree(root, categoryMap, nodeMap, 0);

        // UI frissítés: A JTree modelljének beállítása
        DefaultTreeModel defaultTreeModel = new DefaultTreeModel(root);
        Font currentFont = KatFa.getFont();
        KatFa.setModel(defaultTreeModel);
        if (currentFont != null) {
            KatFa.setFont(currentFont);
        }
    }

    // Rekurzív faépítő függvény
    private static void buildCategoryTree(DefaultMutableTreeNode parentNode,
                                          Map<Integer, List<Category>> categoryMap,
                                          Map<Integer, DefaultMutableTreeNode> nodeMap,
                                          int parentId) {
        List<Category> children = categoryMap.get(parentId);
        if (children != null) {
            for (Category category : children) {
                DefaultMutableTreeNode childNode = new DefaultMutableTreeNode(category);
                parentNode.add(childNode);
                nodeMap.put(category.getId(), childNode);

                // Rekurzív hívás a következő szintre
                buildCategoryTree(childNode, categoryMap, nodeMap, category.getId());
            }
        }
    }

    
    
    // Tegyük fel, hogy ez egy statikus Map, amit a sorok hozzáadása során feltöltesz:
    private static final Map<Integer, String> rowProductIds = new HashMap<>();

    public static void TermekListaLeker(KezeloFelulet FoAblak, JTable KatFa, String KatIdFeltet, int Tipus, JLabel OsszNetto) {
        int eladasi = -1;
        if(Tipus == 4) {
            eladasi = 0;
        }
        //logger.info("meghívva " + KatIdFeltet + "\r\n");
        // Táblamodel létrehozása
        
        DefaultTableModel model = new DefaultTableModel() {
            @Override
            public boolean isCellEditable(int row, int column) {
                return ((column == 0 && Tipus == 1) || column == 2);
            }
            @Override
            public Class<?> getColumnClass(int columnIndex) {
                if ((columnIndex == 5 || columnIndex == 6) && Tipus == 1) {
                    return Icon.class;
                }
                return super.getColumnClass(columnIndex);
            }
        };

        model.addColumn("Termék neve");
        if (Tipus != 0 && Tipus != 4) { // Ha a funkció a terméklistából történt, több adat van
            model.addColumn("Beszállító");
            model.addColumn("Egység");
            if (Tipus != 3) {
                model.addColumn("Nettó ár");
                model.addColumn("Bruttó ár");
            }
            if (Tipus == 2 || Tipus == 3)
                model.addColumn("Mennyiség");
            if (Tipus == 2) {
                model.addColumn("Össz nettó");
                model.addColumn("Össz bruttó");
            } else if (Tipus < 2) {
                model.addColumn(" ");
                model.addColumn(" ");
            }

            KatFa.setModel(model);
            KatFa.getColumnModel().getColumn(0).setPreferredWidth(230);

            // 0. oszlop szerkesztője, ha Tipus==1
            if (Tipus == 1) {
                TableColumn tc0 = KatFa.getColumnModel().getColumn(0);
                tc0.setCellEditor(new DefaultCellEditor(new JTextField()) {
                    private Object eredetiNev;
                    private int editingRow = -1;
                    @Override
                    public Component getTableCellEditorComponent(JTable table, Object value, boolean isSelected, int row, int column) {
                        editingRow = row;
                        eredetiNev = value;
                        return super.getTableCellEditorComponent(table, value, isSelected, row, column);
                    }
                    @Override
                    public boolean stopCellEditing() {
                        Object ujNev = getCellEditorValue();
                        if ((eredetiNev == null && ujNev == null) ||
                            (eredetiNev != null && eredetiNev.equals(ujNev))) {
                            cancelCellEditing();
                            return false;
                        }
                        boolean stopped = super.stopCellEditing();
                        System.out.println("Termék név módosult: régi=" + eredetiNev + ", új=" + ujNev);
                        FoAblak.mysql.AdatAtir("termekek", "nev", ujNev.toString(), "WHERE nev='" + eredetiNev + "'");
                        return stopped;
                    }
                });
            }

            // 2. oszlop szerkesztője: ComboBox
            DefaultComboBoxModel dcbmLegordulo = new DefaultComboBoxModel();
            JComboBox cbLegordulo = new JComboBox(dcbmLegordulo);
            cbLegordulo.setRenderer(new LegorduloMyComboBoxRenderer());
            TableColumn tc1 = KatFa.getColumnModel().getColumn(2);
             tc1.setCellEditor(new DefaultCellEditor(cbLegordulo) {
            private Object eredetiErtek;
            private int editingRow = -1;

            @Override
                public Component getTableCellEditorComponent(JTable table, Object value, boolean isSelected, int row, int column) {
                    editingRow = row;
                    eredetiErtek = value;
                    // Frissítjük az editorCombo tartalmát az aktuális sorhoz
                    String[] items = rowComboItems.get(row);
                    cbLegordulo.removeAllItems();
                    if (items != null) {
                        for (String item : items) {
                            cbLegordulo.addItem(item);
                        }
                    }
                    cbLegordulo.setSelectedItem(value);
                    return cbLegordulo;
                }

                @Override
                public boolean stopCellEditing() {
                    Object ujErtek = getCellEditorValue();
                    if ((eredetiErtek == null && ujErtek == null) ||
                        (eredetiErtek != null && eredetiErtek.equals(ujErtek))) {
                        cancelCellEditing();
                        return false;
                    }
                    boolean stopped = super.stopCellEditing();
                    System.out.println("Egység módosult a táblázatban");
                    if (editingRow >= 0) {
                        // Feltételezzük, hogy a termék nevét a 0. oszlop tartalmazza
                        String termekNev = KatFa.getValueAt(editingRow, 0).toString();
                        String termekId = FoAblak.mysql.Leker("termekek", "id", "WHERE nev='" + termekNev + "'");
                        if (termekId != null) {
                            List<String> arOszlopok;
                            int ar = 0;
                            // Ha az új egység megegyezik az első egységgel, akkor az első árakat kérjük le
                            if (FoAblak.mysql.Leker("termekek", "egyseg", "WHERE id='" + termekId + "'").equals(KatFa.getValueAt(editingRow, 2).toString())) {
                                arOszlopok = Arrays.asList("netto_ar", "brutto_ar");
                                ar = 1;
                               if (Tipus == 2 || Tipus == 3) {
                                    int oszlop = (Tipus == 3) ? 3 : 5;
                                    System.out.print("Megváltoztattam a " + oszlop + " oszlopot egység1\r\n");
                                    if (Tipus == 3) {
                                        // Tipus==3: beszállítótól függetlenül összeadjuk az összes mennyiséget
                                        KatFa.setValueAt(
                                            FoAblak.mysql.Leker("leltar", "SUM(mennyiseg)", 
                                                "WHERE termek_nev='" + KatFa.getValueAt(editingRow, 0) + "'"),
                                            editingRow, oszlop);
                                    } else {
                                        // Tipus==2: az eredeti lekérdezés beszállítónként
                                        KatFa.setValueAt(
                                            FoAblak.mysql.Leker("leltar", "mennyiseg", 
                                                "WHERE termek_nev='" + KatFa.getValueAt(editingRow, 0) + "' AND beszallito='" +
                                                FoAblak.mysql.Leker("beszallitok", "id", "WHERE Nev='" + KatFa.getValueAt(editingRow, 1) + "'") + "'"),
                                            editingRow, oszlop);
                                    }
                                }

                            } else {
                                arOszlopok = Arrays.asList("netto_ar2", "brutto_ar2");
                                ar = 2;
                                if (Tipus == 2 || Tipus == 3) {
                                int oszlop = (Tipus == 3) ? 3 : 5;
                                System.out.print("Megváltoztattam a " + oszlop + " oszlopot egység2\r\n");
                                String leltar;
                                if (Tipus == 3) {
                                    // Tipus==3: összegyűjtjük a termék összes mennyiségét beszállító függetlenül
                                    leltar = FoAblak.mysql.Leker("leltar", "SUM(mennyiseg)", 
                                            "WHERE termek_nev='" + KatFa.getValueAt(editingRow, 0) + "'");
                                } else {
                                    // Tipus==2: eredeti logika, ahol a beszállító alapján szűrünk
                                    leltar = FoAblak.mysql.Leker("leltar", "mennyiseg", 
                                            "WHERE termek_nev='" + KatFa.getValueAt(editingRow, 0) + "' AND beszallito='" +
                                            FoAblak.mysql.Leker("beszallitok", "id", "WHERE Nev='" + KatFa.getValueAt(editingRow, 1) + "'") + "'");
                                }
                                String atvalto = FoAblak.mysql.Leker("termekek", "atvalto", "WHERE id='" + termekId + "'");
                                try {
                                    BigDecimal leltarBD = new BigDecimal(leltar).setScale(2, RoundingMode.HALF_UP);
                                    BigDecimal atvaltoBD = new BigDecimal(atvalto).setScale(2, RoundingMode.HALF_UP);
                                    BigDecimal ujertek = leltarBD.multiply(atvaltoBD).setScale(2, RoundingMode.HALF_UP);
                                    KatFa.setValueAt(ujertek.toString(), editingRow, oszlop);
                                } catch (NumberFormatException e) {
                                    // Hibakezelés, ha a számok konvertálása nem sikerül
                                }
                            }

                            }
                            String feltetel = "WHERE termekid = '" + termekId + "' AND besz_id='" + FoAblak.mysql.Leker("beszallitok", "id", "WHERE Nev='" + KatFa.getValueAt(editingRow, 1) + "'") + "'";
                            System.out.println("Frissítés: " + feltetel);
                            List<Map<String, Object>> arAdatok = FoAblak.mysql.lekerAdatok("termek_arak", arOszlopok, feltetel);
                            if (!arAdatok.isEmpty() && Tipus != 3) {
                                Map<String, Object> arSor = arAdatok.get(0);
                                String newNetto = "";
                                String newBrutto = "";
                                if (ar == 1) {
                                    newNetto = String.valueOf(arSor.get("netto_ar"));
                                    newBrutto = String.valueOf(arSor.get("brutto_ar"));
                                } else if (ar == 2) {
                                    newNetto = String.valueOf(arSor.get("netto_ar2"));
                                    newBrutto = String.valueOf(arSor.get("brutto_ar2"));
                                }
                                try {
                                    BigDecimal formattedNetto = new BigDecimal(newNetto).setScale(2, RoundingMode.HALF_UP);
                                    BigDecimal formattedBrutto = new BigDecimal(newBrutto).setScale(2, RoundingMode.HALF_UP);
                                    KatFa.setValueAt(formattedNetto.toString(), editingRow, 3);
                                    KatFa.setValueAt(formattedBrutto.toString(), editingRow, 4);
                                    System.out.println("Új árak: " + formattedNetto.toString());
                                } catch (Exception ex) {
                                    logger.log(Level.WARNING, "Hiba a változtatás közben");
                                    // Hibakezelés
                                }
                            }
                        }
                    }
                    return stopped;
                }
            });

            // Egér események dupla kattintásra
            if (KatFa.getClientProperty("customMouseListenerAdded") == null) {
                KatFa.putClientProperty("customMouseListenerAdded", Boolean.TRUE);
                KatFa.addMouseListener(new MouseAdapter() {
                    @Override
                    public void mouseClicked(MouseEvent evt) {
                        if (evt.getClickCount() == 2) {
                            int row = KatFa.rowAtPoint(evt.getPoint());
                            int column = KatFa.columnAtPoint(evt.getPoint());
                            if (row >= 0 && column >= 0) {
                                String termekNev = KatFa.getValueAt(row, 0).toString();
                                if (column == 5 && Tipus == 1) {
                                    TermekSzerk ts = new TermekSzerk(FoAblak, termekNev);
                                    ts.show();
                                } else if (column == 6 && Tipus == 1) {
                                    new TorlesBelso(FoAblak, termekNev, 2).setVisible(true);
                                } else {
                                    TermekAdatlap ta = new TermekAdatlap(FoAblak, termekNev);
                                    ta.show();
                                    ta.Beill();
                                    FoAblak.ValtoAblak.setSelectedIndex(FoAblak.ValtoAblak.getTabCount() - 1);
                                }
                            }
                        }
                    }
                });
            }
        }

        // SQL lekérdezés összeállítása
        boolean fetchAll = "0".equals(KatIdFeltet);
        String sql = "";
        if (fetchAll) {
            if (Tipus == 0) {
                sql = "SELECT nev FROM termekek ORDER BY nev ASC";
            } else if (Tipus == 2) {
                sql = "SELECT DISTINCT t.id, t.nev, t.egyseg, t.egyseg2, " +
                        "       ta.netto_ar, ta.brutto_ar, " +
                        "       b.Nev AS beszNev, l.mennyiseg " +
                        "FROM termekek t " +
                        "LEFT JOIN termek_arak ta ON t.id = ta.termekid " +
                        "LEFT JOIN beszallitok b ON b.id = ta.besz_id " +
                        "LEFT JOIN leltar l ON l.termek_nev = t.nev AND l.beszallito = b.id " +
                        "UNION " +
                        "SELECT DISTINCT t.id, t.nev, t.egyseg, t.egyseg2, " +
                        "       ta.netto_ar, ta.brutto_ar, " +
                        "       b.Nev AS beszNev, l.mennyiseg " +
                        "FROM termekek t " +
                        "LEFT JOIN leltar l ON l.termek_nev = t.nev " +
                        "LEFT JOIN beszallitok b ON b.id = l.beszallito " +
                        "LEFT JOIN termek_arak ta ON t.id = ta.termekid AND ta.besz_id = b.id " +
                        "WHERE ta.termekid IS NULL " +
                        "ORDER BY nev ASC";
            } else if (Tipus == 3) {
                sql = "SELECT DISTINCT t.id, t.nev, t.egyseg, t.egyseg2, " +
                        "       ta.netto_ar, ta.brutto_ar, " +
                        "       b.Nev AS beszNev, l.mennyiseg " +
                        "FROM termekek t " +
                        "LEFT JOIN termek_arak ta ON t.id = ta.termekid " +
                        "LEFT JOIN beszallitok b ON b.id = ta.besz_id " +
                        "LEFT JOIN leltar l ON l.termek_nev = t.nev AND l.beszallito = b.id " +
                        "UNION " +
                        "SELECT DISTINCT t.id, t.nev, t.egyseg, t.egyseg2, " +
                        "       ta.netto_ar, ta.brutto_ar, " +
                        "       b.Nev AS beszNev, l.mennyiseg " +
                        "FROM termekek t " +
                        "LEFT JOIN leltar l ON l.termek_nev = t.nev " +
                        "LEFT JOIN beszallitok b ON b.id = l.beszallito " +
                        "LEFT JOIN termek_arak ta ON t.id = ta.termekid AND ta.besz_id = b.id " +
                        "WHERE ta.termekid IS NULL " +
                        "ORDER BY nev ASC";
            } 
            else if(Tipus == 4) {
                sql = "SELECT t.id, t.nev, t.egyseg, t.egyseg2, ta.netto_ar, ta.brutto_ar, b.Nev AS beszNev " +
                        "FROM termekek t " +
                        "LEFT JOIN termek_arak ta ON t.id = ta.termekid " +
                        "LEFT JOIN beszallitok b ON ta.besz_id = b.id WHERE eladasi > ? AND b.Nev='Borota KFT' " +
                        "ORDER BY t.nev ASC";
            }
            else {
                sql = "SELECT t.id, t.nev, t.egyseg, t.egyseg2, ta.netto_ar, ta.brutto_ar, b.Nev AS beszNev " +
                        "FROM termekek t " +
                        "LEFT JOIN termek_arak ta ON t.id = ta.termekid " +
                        "LEFT JOIN beszallitok b ON ta.besz_id = b.id " +
                        "ORDER BY t.nev ASC";
            }
        } else {
            if (Tipus == 0) {
                sql = "WITH RECURSIVE subcategories AS ( " +
                        "  SELECT id FROM kategoriak WHERE id = ? " +
                        "  UNION ALL " +
                        "  SELECT k.id FROM kategoriak k INNER JOIN subcategories s ON k.fomappa = s.id " +
                        ") " +
                        "SELECT nev FROM termekek " +
                        "WHERE kategoria IN (SELECT id FROM subcategories) " +
                        "ORDER BY nev ASC";
            } else if (Tipus == 2 || Tipus == 3) {
                sql = "WITH RECURSIVE subcategories AS ( " +
                        "  SELECT id FROM kategoriak WHERE id = ? " +
                        "  UNION ALL " +
                        "  SELECT k.id FROM kategoriak k INNER JOIN subcategories s ON k.fomappa = s.id " +
                        ") " +
                        "SELECT DISTINCT t.id, t.nev, t.egyseg, t.egyseg2, " +
                        "       ta.netto_ar, ta.brutto_ar, " +
                        "       b.Nev AS beszNev, l.mennyiseg " +
                        "FROM termekek t " +
                        "LEFT JOIN termek_arak ta ON t.id = ta.termekid " +
                        "LEFT JOIN beszallitok b ON b.id = ta.besz_id " +
                        "LEFT JOIN leltar l ON l.termek_nev = t.nev AND l.beszallito = b.id " +
                        "WHERE t.kategoria IN (SELECT id FROM subcategories) " +
                        "UNION " +
                        "SELECT DISTINCT t.id, t.nev, t.egyseg, t.egyseg2, " +
                        "       ta.netto_ar, ta.brutto_ar, " +
                        "       b.Nev AS beszNev, l.mennyiseg " +
                        "FROM termekek t " +
                        "LEFT JOIN leltar l ON l.termek_nev = t.nev " +
                        "LEFT JOIN beszallitok b ON b.id = l.beszallito " +
                        "LEFT JOIN termek_arak ta ON t.id = ta.termekid AND ta.besz_id = b.id " +
                        "WHERE t.kategoria IN (SELECT id FROM subcategories) AND ta.termekid IS NULL " +
                        "ORDER BY nev ASC";
            } 
            else if(Tipus == 4) {
                sql = "WITH RECURSIVE subcategories AS ( " +
                        "  SELECT id FROM kategoriak WHERE id = ? " +
                        "  UNION ALL " +
                        "  SELECT k.id FROM kategoriak k INNER JOIN subcategories s ON k.fomappa = s.id " +
                        ") " +
                        "SELECT t.id, t.nev, t.egyseg, t.egyseg2, ta.netto_ar, ta.brutto_ar, b.Nev AS beszNev " +
                        "FROM termekek t " +
                        "LEFT JOIN termek_arak ta ON t.id = ta.termekid " +
                        "LEFT JOIN beszallitok b ON ta.besz_id = b.id " +
                        "WHERE t.kategoria IN (SELECT id FROM subcategories) AND eladasi > ? AND b.Nev='Borota KFT' " +
                        "ORDER BY t.nev ASC";
            }
            else {
                sql = "WITH RECURSIVE subcategories AS ( " +
                        "  SELECT id FROM kategoriak WHERE id = ? " +
                        "  UNION ALL " +
                        "  SELECT k.id FROM kategoriak k INNER JOIN subcategories s ON k.fomappa = s.id " +
                        ") " +
                        "SELECT t.id, t.nev, t.egyseg, t.egyseg2, ta.netto_ar, ta.brutto_ar, b.Nev AS beszNev " +
                        "FROM termekek t " +
                        "LEFT JOIN termek_arak ta ON t.id = ta.termekid " +
                        "LEFT JOIN beszallitok b ON ta.besz_id = b.id " +
                        "WHERE t.kategoria IN (SELECT id FROM subcategories) " +
                        "ORDER BY t.nev ASC";
            }
        }
        BigDecimal LeltarErtek = new BigDecimal("0.0");
        //System.out.print("SQL: " + sql + "\r\n");
        // Adatbázis lekérdezés és a model feltöltése
        try (Connection conn = FoAblak.mysql.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {

            if (!fetchAll) {
                stmt.setString(1, KatIdFeltet);
                if(Tipus == 4) {
                    stmt.setInt(2, eladasi);
                }
            }
            else {
                if(Tipus == 4) {
                    stmt.setInt(1, eladasi);
                }
            }

            try (ResultSet rs = stmt.executeQuery()) {
                if (Tipus == 2) {
                    int rowIndex = 0;
                    while (rs.next()) {
                        String termekNev = rs.getString("nev");
                        String termekId = rs.getString("id");
                        String egyseg   = rs.getString("egyseg");
                        String egyseg2  = rs.getString("egyseg2");
                        String nettoAr  = rs.getString("netto_ar");
                        String bruttoAr = rs.getString("brutto_ar");
                        String beszNev  = rs.getString("beszNev");

                        BigDecimal mennyisegBD = BigDecimal.ZERO;
                        Object mennyisegObj = rs.getObject("mennyiseg");
                        if (mennyisegObj != null) {
                            try {
                                mennyisegBD = new BigDecimal(mennyisegObj.toString()).setScale(2, RoundingMode.HALF_UP);
                            } catch (NumberFormatException ex) {
                                mennyisegBD = BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP);
                            }
                        }
                        BigDecimal nettoBD = BigDecimal.ZERO;
                        BigDecimal bruttoBD = BigDecimal.ZERO;
                        try {
                            nettoBD = new BigDecimal(nettoAr).setScale(2, RoundingMode.HALF_UP);
                        } catch (Exception e) {
                            nettoBD = BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP);
                        }
                        try {
                            bruttoBD = new BigDecimal(bruttoAr).setScale(2, RoundingMode.HALF_UP);
                        } catch (Exception e) {
                            bruttoBD = BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP);
                        }
                        BigDecimal osszNetto = nettoBD.multiply(mennyisegBD).setScale(2, RoundingMode.HALF_UP);
                        BigDecimal osszBrutto = bruttoBD.multiply(mennyisegBD).setScale(2, RoundingMode.HALF_UP);
                        LeltarErtek = LeltarErtek.add(osszNetto);
                        rowProductIds.put(rowIndex, termekId);
                        List<String> comboList = new ArrayList<>();
                        if (egyseg != null && !egyseg.isEmpty()) {
                            comboList.add(egyseg);
                        }
                        if (egyseg2 != null && !egyseg2.isEmpty()) {
                            comboList.add(egyseg2);
                        }
                        String[] comboItems = comboList.toArray(new String[0]);
                        rowComboItems.put(rowIndex, comboItems);

                        model.addRow(new Object[]{
                            termekNev,
                            beszNev,
                            egyseg,
                            nettoBD.toString(),
                            bruttoBD.toString(),
                            mennyisegBD.toString(),
                            osszNetto.toString(),
                            osszBrutto.toString()
                        });
                        rowIndex++;
                    }
                } else if (Tipus == 3) {
                        // Aggregálás: termékazonosító alapján összeadjuk a különböző beszállítók mennyiségeit
                        class AggregatedData {
                            String termekNev;
                            String termekId;
                            String egyseg;
                            String egyseg2;
                            Set<String> beszNevSet; // beszállító neveket tartalmazó halmaz
                            BigDecimal mennyiseg;
                            AggregatedData(String termekNev, String termekId, String egyseg, String egyseg2, String beszNev, BigDecimal mennyiseg) {
                                this.termekNev = termekNev;
                                this.termekId = termekId;
                                this.egyseg = egyseg;
                                this.egyseg2 = egyseg2;
                                this.beszNevSet = new HashSet<>();
                                this.beszNevSet.add(beszNev);
                                this.mennyiseg = mennyiseg;
                            }
                        }
                        Map<String, AggregatedData> aggregatedMap = new LinkedHashMap<>();
                        while (rs.next()) {
                            String termekId = rs.getString("id");
                            String termekNev = rs.getString("nev");
                            String egyseg = rs.getString("egyseg");
                            String egyseg2 = rs.getString("egyseg2");
                            String beszNev = rs.getString("beszNev"); // beszállító neve
                            BigDecimal mennyisegBD = BigDecimal.ZERO;
                            Object mennyisegObj = rs.getObject("mennyiseg");
                            if (mennyisegObj != null) {
                                try {
                                    mennyisegBD = new BigDecimal(mennyisegObj.toString()).setScale(2, RoundingMode.HALF_UP);
                                } catch (NumberFormatException ex) {
                                    mennyisegBD = BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP);
                                }
                            }
                            if (aggregatedMap.containsKey(termekId)) {
                                AggregatedData existing = aggregatedMap.get(termekId);
                                existing.mennyiseg = existing.mennyiseg.add(mennyisegBD);
                                existing.beszNevSet.add(beszNev);
                            } else {
                                aggregatedMap.put(termekId, new AggregatedData(termekNev, termekId, egyseg, egyseg2, beszNev, mennyisegBD));
                            }
                        }
                        int rowIndex = 0;
                        // Az aggregált adatokból egy-egy sort készítünk a modelhez
                        for (AggregatedData ad : aggregatedMap.values()) {
                            rowProductIds.put(rowIndex, ad.termekId);
                            List<String> comboList = new ArrayList<>();
                            if (ad.egyseg != null && !ad.egyseg.isEmpty()) {
                                comboList.add(ad.egyseg);
                            }
                            if (ad.egyseg2 != null && !ad.egyseg2.isEmpty()) {
                                comboList.add(ad.egyseg2);
                            }
                            String[] comboItems = comboList.toArray(new String[0]);
                            rowComboItems.put(rowIndex, comboItems);
                            // Ha több beszállító van, "Összesített", ha csak egy, akkor annak a nevét írjuk ki
                            String supplierDisplay = (ad.beszNevSet.size() == 1) ? ad.beszNevSet.iterator().next() : "Összesített";
                            model.addRow(new Object[]{
                                ad.termekNev,
                                supplierDisplay,
                                ad.egyseg,
                                ad.mennyiseg.toString()
                            });
                            rowIndex++;
                        }
                    }
                    else {
                    int rowIndex = 0;
                    while (rs.next()) {
                        String termekNev = rs.getString("nev");
                        if (Tipus == 0) {
                            model.addRow(new Object[]{ termekNev });
                        } else {
                            String termekId = rs.getString("id");
                            String egyseg   = rs.getString("egyseg");
                            String egyseg2  = rs.getString("egyseg2");
                            String nettoAr  = rs.getString("netto_ar");
                            String bruttoAr = rs.getString("brutto_ar");
                            String beszNev  = rs.getString("beszNev");
                            rowProductIds.put(rowIndex, termekId);
                            List<String> comboList = new ArrayList<>();
                            if (egyseg != null && !egyseg.isEmpty()) {
                                comboList.add(egyseg);
                            }
                            if (egyseg2 != null && !egyseg2.isEmpty()) {
                                comboList.add(egyseg2);
                            }
                            String[] comboItems = comboList.toArray(new String[0]);
                            rowComboItems.put(rowIndex, comboItems);
                            String formattedNettoAr = (nettoAr != null) ? 
                                new BigDecimal(nettoAr).setScale(2, RoundingMode.HALF_UP).toString() : "0.00";
                            String formattedBruttoAr = (bruttoAr != null) ? 
                                new BigDecimal(bruttoAr).setScale(2, RoundingMode.HALF_UP).toString() : "0.00";
                            model.addRow(new Object[]{ termekNev, beszNev, egyseg, formattedNettoAr, formattedBruttoAr, icon1, icon2 });
                        }
                        rowIndex++;
                    }
                }
            }
        } catch (SQLException e) {
            logger.log(Level.SEVERE, "Hiba történt", e);
        }
        if(OsszNetto != null) {
            OsszNetto.setText(LeltarErtek + " Ft");
        }
        KatFa.setModel(model);
    }




    public static int SzovegSzamma(String szoveg) {
        int szam = 0;
        Object mennyisegObj = szoveg;
        if (mennyisegObj != null) {
            try {
                szam = Integer.parseInt(mennyisegObj.toString());
            } catch (NumberFormatException ex) {
                szam = 0;
            }
        }
        return szam;
    }
    
    public static double SzovegDoublera(String szoveg) {
        double szam = 0;
        if (szoveg != null) {
            try {
                szam = Double.parseDouble(szoveg);
            } catch (NumberFormatException ex) {
                szam = 0;
            }
        }
        // 2 tizedesjegyre kerekítés:
        return Math.round(szam * 100.0) / 100.0;
    }


        static class LegorduloMyComboBoxRenderer extends BasicComboBoxRenderer {
        public Component getListCellRendererComponent(JList list, Object value, int index, boolean isSelected, boolean cellHasFocus) {
            if (isSelected) {
                setBackground(list.getSelectionBackground());
                setForeground(list.getSelectionForeground());
                
            } else {
                setBackground(list.getBackground());
                setForeground(list.getForeground());
            }
            
            setFont(list.getFont());
            setText((String) value);
            return this;
        }
    }
    
    
   /* // Rekurzív kategória építés: az adott parentId-hoz tartozó kategóriák beillesztése a fa struktúrába
    static private void buildCategoryTree(DefaultMutableTreeNode parent, Map<Integer, List<Category>> categoryMap,
                                   Map<Integer, DefaultMutableTreeNode> nodeMap, int parentId) {
        if (categoryMap.containsKey(parentId)) {
            for (Category category : categoryMap.get(parentId)) {
                DefaultMutableTreeNode childNode = new DefaultMutableTreeNode(category.nev);
                parent.add(childNode);
                nodeMap.put(category.id, childNode);
                // Rekurzió az almappákhoz
                buildCategoryTree(childNode, categoryMap, nodeMap, category.id);
            }
        }
    }*/

    public static class Category {
        private int id;
        private String nev;
        private int fomappa;

        public Category(int id, String nev, int fomappa) {
            this.id = id;
            this.nev = nev;
            this.fomappa = fomappa;
        }

        public int getId() {
            return id;
        }

        public String getNev() {
            return nev;
        }

        public int getFomappa() {
            return fomappa;
        }

        @Override
        public String toString() {
            return nev;  // Így jelenik meg a JTree-ben
        }
    }
    
    static public void VevoListaLeker(KezeloFelulet FoAblak, JTree KatFa) {
        // Fa alapcsomópontok létrehozása
        DefaultMutableTreeNode rootNode = new DefaultMutableTreeNode("Vevők");
        List<String> Vevok = Arrays.asList("id", "nev");
        // Lekérjük az adatokat a "munkak" táblából a lekerAdatok metódussal
        List<Map<String, Object>> VevokData = FoAblak.mysql.lekerAdatok("vevok", Vevok, "");

        // Nyomon követjük az utoljára hozzáadott munkanevet, hogy elkerüljük a duplikációkat
        Map<String, String> lastJobByGeneral = new HashMap<>();

        for (Map<String, Object> row : VevokData) {
            String nev = String.valueOf(row.get("nev"));
            
            rootNode.add(new DefaultMutableTreeNode(nev));
        }


        KatFa.setModel(new DefaultTreeModel(rootNode));
    }

    
    static public void MunkaListaLeker(KezeloFelulet FoAblak, JTree KatFa, String feltetel) {
        // A raktári és egyéb választók nem listáznak archív munkát. Az archív csak a munka lista „Archív” szűrőjében jelenik meg.
        if (feltetel == null || !feltetel.contains("'" + MUNKA_ALLAPOT_ARCHIV + "'")) {
            String rejtett = munkaNemArchivFeltetel();
            feltetel = (feltetel == null || feltetel.isBlank()) ? rejtett : "(" + feltetel + ") AND " + rejtett;
        }
        // Fa alapcsomópontok létrehozása
        DefaultMutableTreeNode rootNode = new DefaultMutableTreeNode("Munkák");
        DefaultMutableTreeNode generalGroup = new DefaultMutableTreeNode("Generál kivitelezők");
        DefaultMutableTreeNode egyeniGroup = new DefaultMutableTreeNode("Egyéni megrendelők");
        rootNode.add(generalGroup);
        rootNode.add(egyeniGroup);

        // Map a generál kivitelezők csomópontjainak tárolására
        Map<String, DefaultMutableTreeNode> generalMap = new HashMap<>();
        // Lista a valid general azonosítókról (mindkét típusra)
        List<String> validGeneralIds = new ArrayList<>();
        String nemGeneralId = null;
        // Külön változó a "Generál kivitelezés" csomóponthoz
        String generalKivitelezesId = null;
        DefaultMutableTreeNode generalKivitelezesNode = null;

        // Lekérdezzük a general_kivitelezok táblát
        List<String> generalCols = Arrays.asList("id", "nev");
        String generalFeltetel = "ORDER BY nev ASC";
        List<Map<String, Object>> generalData = FoAblak.mysql.lekerAdatok("general_kivitelezok", generalCols, generalFeltetel);

        for (Map<String, Object> row : generalData) {
            String id = String.valueOf(row.get("id"));
            String nev = String.valueOf(row.get("nev"));

            if ("Nem generál munka".equals(nev)) {
                nemGeneralId = id;
            } else if ("Generál kivitelezés".equals(nev)) {
                // Ezt a csomópontot közvetlenül a gyökér alá tesszük
                DefaultMutableTreeNode contractorNode = new DefaultMutableTreeNode(nev);
                rootNode.add(contractorNode);
                generalMap.put(id, contractorNode);
                generalKivitelezesId = id;
                generalKivitelezesNode = contractorNode;
            } else {
                DefaultMutableTreeNode contractorNode = new DefaultMutableTreeNode(nev);
                generalGroup.add(contractorNode);
                generalMap.put(id, contractorNode);
            }

            validGeneralIds.add(id);
        }


        if (validGeneralIds.isEmpty()) {
            Font currentFont = KatFa.getFont();
            DefaultTreeModel newModel = new DefaultTreeModel(rootNode);
            KatFa.setModel(newModel);
            // Ha van elmentett font, visszaállítjuk azt
            if (currentFont != null) {
                KatFa.setFont(currentFont);
            }
            return;
        }

        // Összeállítjuk az IN feltételhez szükséges azonosítók listáját
        String idList = validGeneralIds.stream()
                                       .map(id -> "'" + id + "'")
                                       .collect(Collectors.joining(","));

        // Állítsuk össze a lekérdezéshez szükséges oszlopok listáját
        List<String> munkakCols = Arrays.asList("general", "munkanev");

        // Feltétel: itt feltételezzük, hogy a 'feltetel' és az 'idList' már megfelelően elő van készítve.
        // Például: feltetel = "allapot='2'" vagy hasonló, idList = "1,2,3"
        String munkakFeltetel = "WHERE " + feltetel + " AND general IN (" + idList + ") ORDER BY general, hozzaDatum DESC";

        // Lekérjük az adatokat a "munkak" táblából a lekerAdatok metódussal
        List<Map<String, Object>> munkakData = FoAblak.mysql.lekerAdatok("munkak", munkakCols, munkakFeltetel);

        // Nyomon követjük az utoljára hozzáadott munkanevet, hogy elkerüljük a duplikációkat
        Map<String, String> lastJobByGeneral = new HashMap<>();

        for (Map<String, Object> row : munkakData) {
            String generalId = String.valueOf(row.get("general"));
            String munkanev = String.valueOf(row.get("munkanev"));
            String lastJob = lastJobByGeneral.get(generalId);

            if (!munkanev.equals(lastJob)) {
                if (generalId.equals(nemGeneralId)) {
                    egyeniGroup.add(new DefaultMutableTreeNode(munkanev));
                } else {
                    DefaultMutableTreeNode contractorNode = generalMap.get(generalId);
                    if (contractorNode != null) {
                        contractorNode.add(new DefaultMutableTreeNode(munkanev));
                    }
                }
                lastJobByGeneral.put(generalId, munkanev);
            }
        }


        // Csak azokat a generálokat tartjuk meg, amelyek alá került legalább egy munka.
        // Az üres csomópontokat a "Generál kivitelezők" csoportból eltávolítjuk.
        for (int i = generalGroup.getChildCount() - 1; i >= 0; i--) {
            DefaultMutableTreeNode node = (DefaultMutableTreeNode) generalGroup.getChildAt(i);
            if (node.getChildCount() == 0) {
                generalGroup.remove(i);
            }
        }
        // A "Generál kivitelezés" csomópontot is eltávolítjuk, ha üres
        if (generalKivitelezesNode != null && generalKivitelezesNode.getChildCount() == 0) {
            rootNode.remove(generalKivitelezesNode);
        }

        KatFa.setModel(new DefaultTreeModel(rootNode));
    }

    /** Árajánlatra vár. A combo és a munkak.allapot oszlop ugyanezt a sorszámot használja. */
    public static final int MUNKA_ALLAPOT_ARAJANLATRA_VAR = 0;
    /** Folyamatban: ide áll vissza az archív munka, ha nincs elmentett korábbi fázis. */
    public static final int MUNKA_ALLAPOT_FOLYAMATBAN = 2;
    /** Archív. Csak a munka lista „Archív” fázisszűrőjében látszik. */
    public static final int MUNKA_ALLAPOT_ARCHIV = 5;

    /** Állapotnevek, ugyanabban a sorrendben, mint a munkak.allapot szám. */
    public static final String[] MUNKA_ALLAPOT_NEVEK = {
        "Árajánlatra vár",
        "Árajánlat elküldve",
        "Folyamatban",
        "Befejezve, kifizetetlen",
        "Befejezve, kifizetett",
        "Archív"
    };

    public static String munkaAllapotNev(int allapot) {
        if (allapot >= 0 && allapot < MUNKA_ALLAPOT_NEVEK.length) {
            return MUNKA_ALLAPOT_NEVEK[allapot];
        }
        return MUNKA_ALLAPOT_NEVEK[MUNKA_ALLAPOT_ARAJANLATRA_VAR];
    }

    /** SQL-részlet: minden lista elrejti az archív munkát, kivéve ha a hívó kifejezetten az 5-ös fázist kéri. */
    public static String munkaNemArchivFeltetel() {
        return "IFNULL(allapot,'') <> '" + MUNKA_ALLAPOT_ARCHIV + "'";
    }
    private static final String SAJAT_GENERAL_CSOPORT = "Saját generálkivitelezés";

    /**
     * Levél vagy mappa a munkák listája fájában. A {@code munkaId} csak a konkrét munkánál van kitöltve.
     */
    public static final class MunkaFaElem {
        public final String cim;
        public final String munkaId;

        public MunkaFaElem(String cim, String munkaId) {
            this.cim = cim == null ? "" : cim;
            this.munkaId = (munkaId == null || munkaId.isEmpty()) ? null : munkaId;
        }

        @Override
        public String toString() {
            return cim;
        }
    }

    private static final class MunkaFaSor {
        final String id;
        final String nev;
        final String cim;
        final String csoport;

        MunkaFaSor(String id, String nev, String cim, String csoport) {
            this.id = id;
            this.nev = nev;
            this.cim = cim;
            this.csoport = csoport;
        }
    }

    /**
     * Munkák listája: ugyanaz a fa, mint az árajánlatadáskor.
     * Munkák → állapot → kivitelező → munka. Üres állapotmappa nem jelenik meg.
     * A raktári választó továbbra is a {@link #MunkaListaLeker} régi fáját használja.
     */
    static public void MunkaListaLekerAllapotSzerint(KezeloFelulet FoAblak, JTree KatFa, String feltetel) {
        Map<String, String> generalNevek = new HashMap<>();
        List<Map<String, Object>> generalData = FoAblak.mysql.lekerAdatok(
                "general_kivitelezok", Arrays.asList("id", "nev"), "");
        for (Map<String, Object> row : generalData) {
            generalNevek.put(faSzoveg(row.get("id")), faSzoveg(row.get("nev")));
        }

        String munkakFeltetel = "WHERE " + feltetel + " ORDER BY munkanev ASC, id ASC";
        List<Map<String, Object>> munkakData = FoAblak.mysql.lekerAdatok(
                "munkak", Arrays.asList("id", "general", "munkanev", "munkacime", "allapot"), munkakFeltetel);

        Map<Integer, List<MunkaFaSor>> allapotok = new LinkedHashMap<>();
        for (int allapot = 0; allapot < MUNKA_ALLAPOT_NEVEK.length; allapot++) {
            allapotok.put(allapot, new ArrayList<>());
        }
        List<MunkaFaSor> egyeb = new ArrayList<>();
        for (Map<String, Object> row : munkakData) {
            String id = faSzoveg(row.get("id"));
            String generalId = faSzoveg(row.get("general"));
            MunkaFaSor sor = new MunkaFaSor(
                    id,
                    faSzoveg(row.get("munkanev")),
                    faSzoveg(row.get("munkacime")),
                    kivitelezoCsoport(generalId, generalNevek.get(generalId)));
            int allapot = faAllapotSzam(row.get("allapot"));
            if (allapot >= 0 && allapot < MUNKA_ALLAPOT_NEVEK.length) {
                allapotok.get(allapot).add(sor);
            } else {
                egyeb.add(sor);
            }
        }

        DefaultMutableTreeNode gyoker = new DefaultMutableTreeNode(new MunkaFaElem("Munkák", null));
        for (Map.Entry<Integer, List<MunkaFaSor>> bejegyzes : allapotok.entrySet()) {
            allapotCsomo(gyoker, MUNKA_ALLAPOT_NEVEK[bejegyzes.getKey()], bejegyzes.getValue());
        }
        allapotCsomo(gyoker, "Egyéb állapot", egyeb);
        KatFa.setModel(new DefaultTreeModel(gyoker));
    }

    private static void allapotCsomo(DefaultMutableTreeNode gyoker, String cim, List<MunkaFaSor> lista) {
        if (lista == null || lista.isEmpty()) {
            return;
        }
        Map<String, List<MunkaFaSor>> szerint = new LinkedHashMap<>();
        for (MunkaFaSor sor : lista) {
            szerint.computeIfAbsent(sor.csoport, kulcs -> new ArrayList<>()).add(sor);
        }
        List<String> nevek = new ArrayList<>(szerint.keySet());
        nevek.sort((a, b) -> {
            if (SAJAT_GENERAL_CSOPORT.equals(a)) {
                return SAJAT_GENERAL_CSOPORT.equals(b) ? 0 : -1;
            }
            if (SAJAT_GENERAL_CSOPORT.equals(b)) {
                return 1;
            }
            return a.compareToIgnoreCase(b);
        });
        DefaultMutableTreeNode allapot = new DefaultMutableTreeNode(new MunkaFaElem(cim, null));
        for (String nev : nevek) {
            List<MunkaFaSor> munkak = szerint.get(nev);
            if (munkak == null || munkak.isEmpty()) {
                continue;
            }
            munkak.sort(Comparator
                    .comparing((MunkaFaSor s) -> s.nev == null ? "" : s.nev, String.CASE_INSENSITIVE_ORDER)
                    .thenComparing(s -> s.id == null ? "" : s.id));
            DefaultMutableTreeNode kivitelezo = new DefaultMutableTreeNode(new MunkaFaElem(nev, null));
            for (MunkaFaSor sor : munkak) {
                kivitelezo.add(new DefaultMutableTreeNode(new MunkaFaElem(munkaFaFelirat(sor), sor.id)));
            }
            if (kivitelezo.getChildCount() > 0) {
                allapot.add(kivitelezo);
            }
        }
        if (allapot.getChildCount() > 0) {
            gyoker.add(allapot);
        }
    }

    /** Ugyanaz a kivitelező-mappa, mint az árajánlatadás munka-fájában. */
    private static String kivitelezoCsoport(String generalId, String generalNev) {
        String id = generalId == null ? "" : generalId.trim();
        String nev = generalNev == null ? "" : generalNev.trim();
        if (id.isEmpty() || "0".equals(id) || "Generál kivitelezés".equalsIgnoreCase(nev)) {
            return SAJAT_GENERAL_CSOPORT;
        }
        return nev.isEmpty() ? "Névtelen kivitelező" : nev;
    }

    private static String munkaFaFelirat(MunkaFaSor sor) {
        String nev = sor.nev == null ? "" : sor.nev.trim();
        String cim = sor.cim == null ? "" : sor.cim.trim();
        if (nev.isEmpty()) {
            return "#" + sor.id + (cim.isEmpty() ? "" : "  " + cim);
        }
        if (cim.isEmpty()) {
            return nev;
        }
        return nev + " — " + cim;
    }

    private static String faSzoveg(Object ertek) {
        if (ertek == null) {
            return "";
        }
        String szoveg = String.valueOf(ertek).trim();
        return "null".equalsIgnoreCase(szoveg) ? "" : szoveg;
    }

    private static int faAllapotSzam(Object ertek) {
        String szoveg = faSzoveg(ertek);
        if (szoveg.isEmpty()) {
            return 0;
        }
        try {
            return Integer.parseInt(szoveg);
        } catch (NumberFormatException ex) {
            return -1;
        }
    }

    /**
     * A munkák listája ablakban használt fa szerkezet alapján kiolvassa a kijelölt munka azonosítóját.
     * @see MunkaKezeles.MunkaLista — ugyanaz a TreePath logika
     */
    public static String munkaIdFaKivalasztasbol(KezeloFelulet FoAblak, TreePath path) {
        if (path == null || FoAblak == null) {
            return null;
        }
        String raw = path.toString();
        if (raw.length() < 2) {
            return null;
        }
        String[] SzetBont = raw.substring(1, raw.length() - 1).split(", ");
        try {
            if (SzetBont.length == 3 && "Egyéni megrendelők".equals(SzetBont[1])) {
                String nev = SzetBont[2].replace("'", "''");
                return FoAblak.mysql.Leker("munkak", "id", "WHERE munkanev='" + nev + "' AND general='2'");
            }
            if (SzetBont.length == 3 && "Generál kivitelezés".equals(SzetBont[1])) {
                String gid = FoAblak.mysql.Leker("general_kivitelezok", "id", "WHERE nev='Generál kivitelezés'");
                String nev = SzetBont[2].replace("'", "''");
                return FoAblak.mysql.Leker("munkak", "id", "WHERE munkanev='" + nev + "' AND general='" + gid + "'");
            }
            if (SzetBont.length == 4) {
                String gnev = SzetBont[2].replace("'", "''");
                String mnev = SzetBont[3].replace("'", "''");
                String generalId = FoAblak.mysql.Leker("general_kivitelezok", "id", "WHERE nev='" + gnev + "'");
                return FoAblak.mysql.Leker("munkak", "id", "WHERE munkanev='" + mnev + "' AND general='" + generalId + "'");
            }
        } catch (Exception ex) {
            logger.log(Level.WARNING, "munkaIdFaKivalasztasbol", ex);
        }
        return null;
    }

    /** Munka gyökérmappa (one_drive/Munkák/general/munka/), vagy null ha nincs drive / adat. */
    public static String munkaGyokerMappa(KezeloFelulet foAblak, String munkaId) {
        if (munkaId == null || munkaId.isEmpty() || foAblak == null) {
            return null;
        }
        if ("Nincs".equals(foAblak.one_drive) || foAblak.one_drive == null || foAblak.one_drive.isEmpty()) {
            return null;
        }
        try {
            String escId = munkaId.replace("'", "''");
            String munkaMappa = foAblak.mysql.Leker("munkak", "mappa_nev", "WHERE id='" + escId + "'");
            String generalId = foAblak.mysql.Leker("munkak", "general", "WHERE id='" + escId + "'");
            String generalMappa = foAblak.mysql.Leker("general_kivitelezok", "mappa_nev", "WHERE id='" + generalId.replace("'", "''") + "'");
            if (munkaMappa == null || munkaMappa.isEmpty() || generalMappa == null || generalMappa.isEmpty()) {
                return null;
            }
            String base = foAblak.one_drive;
            if (!base.endsWith("\\") && !base.endsWith("/")) {
                base = base + "/";
            }
            return base + "Munkák/" + generalMappa + "/" + munkaMappa + "/";
        } catch (Exception ex) {
            logger.log(Level.WARNING, "munkaGyokerMappa", ex);
            return null;
        }
    }

    /** Aláírás képek mappája a Drive gyökér alatt ({@code one_drive/Aláírások}). */
    public static String alairasokMappa(KezeloFelulet fo) {
        if (fo == null || fo.one_drive == null || fo.one_drive.isEmpty() || "Nincs".equals(fo.one_drive)) {
            return null;
        }
        String base = fo.one_drive;
        if (!base.endsWith("\\") && !base.endsWith("/")) {
            base = base + "/";
        }
        return base + "Aláírások";
    }

    /**
     * Lehetséges aláírás-mappák: {@code one_drive/Aláírások}, és ha a Drive út a projekt almappája
     * (pl. …/RaktarRendszerMaven), akkor a szülő könyvtár {@code …/Borota KFT/Aláírások} is.
     */
    public static List<File> alairasokMappaKeres(KezeloFelulet fo) {
        LinkedHashSet<File> dirs = new LinkedHashSet<>();
        String primary = alairasokMappa(fo);
        if (primary != null) {
            dirs.add(new File(primary));
        }
        if (fo != null && fo.one_drive != null && !fo.one_drive.trim().isEmpty() && !"Nincs".equals(fo.one_drive)) {
            File od = new File(fo.one_drive.trim());
            File parent = od.getParentFile();
            if (parent != null) {
                dirs.add(new File(parent, "Aláírások"));
            }
        }
        return new ArrayList<>(dirs);
    }


    public static class EgyediTablaSor extends DefaultTableCellRenderer {
     private Set<Integer> coloredRows;
     private TableCellRenderer delegate;

     public EgyediTablaSor(Set<Integer> coloredRows, TableCellRenderer delegate) {
         this.coloredRows = coloredRows;
         this.delegate = delegate;
     }

     @Override
     public Component getTableCellRendererComponent(JTable table, Object value,
             boolean isSelected, boolean hasFocus, int row, int column) {
         Component comp = delegate.getTableCellRendererComponent(table, value, isSelected, hasFocus, row, column);
         if (coloredRows.contains(row)) {
             comp.setBackground(new Color(144, 238, 144));
         } else {
             comp.setBackground(isSelected ? table.getSelectionBackground() : table.getBackground());
         }
         return comp;
     }
 }



}

