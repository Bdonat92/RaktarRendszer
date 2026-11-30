package MunkaKezeles;

import FoSzal.Funkciok;
import FoSzal.KezeloFelulet;
import RajzKezeles.RajzKivalaszt;
import RajzKezeles.SoroltCsoportService;
import RajzKezeles.TervRajz;
import MunkaKezeles.RajzKoltsegvetesService.AlaprajzCsoport;
import MunkaKezeles.RajzKoltsegvetesService.AnyagCache;
import MunkaKezeles.RajzKoltsegvetesService.EszkozTermekSor;
import MunkaKezeles.RajzKoltsegvetesService.ElemMennyiseg;
import MunkaKezeles.RajzKoltsegvetesService.TermekInfo;
import RajzKezeles.Tervezo;
import FoSzal.TorlesBelso;
import RakarKezeles.AnyagKiPDF;
import RakarKezeles.AnyagVisszaPDF;
import java.util.logging.FileHandler;
import java.util.logging.SimpleFormatter;

import MunkaKezeles.gipszarajanlat.GipszArajanlat;
import MunkaKezeles.gipszarajanlat.GipszArajanlatAblak;
import MunkaKezeles.gipszarajanlat.GipszTarolo;
import java.awt.BorderLayout;
import java.awt.Component;
import java.awt.Cursor;
import java.awt.Desktop;
import java.awt.FlowLayout;
import java.awt.image.BufferedImage;
import java.beans.PropertyVetoException;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileNotFoundException;
import java.io.IOException;
import java.sql.SQLException;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Calendar;
import java.util.Enumeration;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Map.Entry;
import java.util.Scanner;
import java.util.concurrent.ExecutionException;
import java.util.logging.Level;
import java.util.logging.Logger;
import javax.imageio.ImageIO;
import javax.swing.DefaultCellEditor;
import javax.swing.ImageIcon;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.ListSelectionModel;
import javax.swing.SwingWorker;
import javax.swing.border.Border;
import javax.swing.event.TableModelEvent;
import javax.swing.event.TableModelListener;
import javax.swing.plaf.basic.BasicInternalFrameUI;
import javax.swing.table.DefaultTableModel;
import javax.swing.table.TableCellEditor;
import javax.swing.table.TableColumn;
import javax.swing.table.TableColumnModel;
import javax.swing.tree.DefaultMutableTreeNode;
import javax.swing.tree.TreeNode;
import org.apache.pdfbox.Loader;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.rendering.ImageType;
import org.apache.pdfbox.rendering.PDFRenderer;
import org.jdesktop.swingx.JXTreeTable;
import org.jdesktop.swingx.treetable.AbstractTreeTableModel;
import ui.components.MunkaAdatlapNezetValaszto;
import ui.theme.AppTheme;

public class MunkaAdatlap extends javax.swing.JInternalFrame {
    private static final Logger logger = Logger.getLogger(MunkaAdatlap.class.getName());
    static {
        try {
            FileHandler fh = new FileHandler("log/application.log", 5 * 1024 * 1024, 5, true);
            fh.setFormatter(new SimpleFormatter());
            logger.addHandler(fh);
        } catch (IOException e) {
            logger.log(Level.SEVERE, "Hiba történt a logger FileHandler inicializálása közben", e);
        }
    }



    KezeloFelulet FoAblak;
    int SzabadsagokV = 0;
    int AllapotM = 0;
    Border EredetiBorder = null;
    String MunkaId = "";
    int fajlok_szama = 0;
    private final JPanel ajanlatPanel = new JPanel(new BorderLayout(0, 4));
    private final DefaultTableModel ajanlatModel = new DefaultTableModel(
            new Object[]{"Típus", "Név", "Dátum", "Megrendelő"}, 0) {
        @Override
        public boolean isCellEditable(int row, int column) {
            return false;
        }
    };
    private final List<GipszArajanlat> ajanlatSorok = new ArrayList<>();
    private JTable ajanlatTabla;
    
    public MunkaAdatlap(KezeloFelulet foAblak, String MunkaID) {
        FoAblak = foAblak;
        MunkaId = MunkaID;
        initComponents();
        ajanlatNezetEpites();
        TablazatTart.addItem("Ajánlatok");
        tablazatNezetValaszto.rebuild();
        AppTheme.styleFrameTree(this);
        TablakRejt();
        NapokScroll.setVisible(true);
        
        this.setSize(1003, 510);
        Parameterek.setRowHeight(25);
        TableColumnModel columnModel = Parameterek.getColumnModel();
        TableColumn oszlop = columnModel.getColumn(3); // Az oszlop indexe 2 (nulla-alapú)
        columnModel.removeColumn(oszlop);
        Parameterek.getModel().addTableModelListener(new TableModelListener() {
            @Override
            public void tableChanged(TableModelEvent e) {
                int sor = e.getFirstRow();
                int oszlop = e.getColumn();
                if (oszlop != TableModelEvent.ALL_COLUMNS) {
                    Object ujErtek = Parameterek.getModel().getValueAt(sor, oszlop);
                    FoAblak.mysql.AdatAtir("haz_parameterek", Parameterek.getModel().getValueAt(sor, 3)+"", Parameterek.getModel().getValueAt(sor, 1).toString().replaceAll(" ", ""), "WHERE munkaid='"+MunkaId+"'");
                    //logger.info("Sor: " + sor + ", Oszlop: " + oszlop + ", Új érték: " + ujErtek);
                }
            }
        });
        
        JComboBox<String> Fodem = new JComboBox<>(new String[]{"Ácsolt", "Szeglemezes", "Beton"});
        DefaultCellEditor FodemEditor = new DefaultCellEditor(Fodem);
        JComboBox<String> Teto = new JComboBox<>(new String[]{"Ácsolt", "Szeglemezes"});
        DefaultCellEditor TetoEditor = new DefaultCellEditor(Teto);
        JComboBox<String> Redony = new JComboBox<>(new String[]{"Nincs","Látszó - műanyag", "Látszó - alumínium", "Rejtett"});
        DefaultCellEditor RedonyEditor = new DefaultCellEditor(Redony);
        JComboBox<String> Riaszto = new JComboBox<>(new String[]{"Nem készül","Előkészítve", "Szerelvényezve"});
        DefaultCellEditor RiasztoEditor = new DefaultCellEditor(Riaszto);
        JComboBox<String> Nyilaszaro = new JComboBox<>(new String[]{"Fehér","Fehér-Színes", "Színes"});
        DefaultCellEditor NyilaszaroEditor = new DefaultCellEditor(Nyilaszaro);
        JComboBox<String> Kazan = new JComboBox<>(new String[]{"Átfolyós","Tárolós"});
        DefaultCellEditor KazanEditor = new DefaultCellEditor(Kazan);
        JComboBox<String> HoLeado = new JComboBox<>(new String[]{"Padlófűtés","Vegyes"});
        DefaultCellEditor HoLeadoEditor = new DefaultCellEditor(HoLeado);
        
        Parameterek.getColumnModel().getColumn(1).setCellEditor(new TableCellEditor() {
            private TableCellEditor defaultEditor = Parameterek.getDefaultEditor(String.class);

            @Override
            public Component getTableCellEditorComponent(JTable table, Object value, boolean isSelected, int row, int column) {
                if (row == 7 && column == 1) { // 15. sor (nullától indexelve), 2. oszlop
                    return FodemEditor.getTableCellEditorComponent(table, value, isSelected, row, column);
                }
                else if (row == 9 && column == 1) { // 15. sor (nullától indexelve), 2. oszlop
                    return TetoEditor.getTableCellEditorComponent(table, value, isSelected, row, column);
                }
                else if (row == 13 && column == 1) { // 15. sor (nullától indexelve), 2. oszlop
                    return RedonyEditor.getTableCellEditorComponent(table, value, isSelected, row, column);
                }
                else if (row == 17 && column == 1) { // 15. sor (nullától indexelve), 2. oszlop
                    return RiasztoEditor.getTableCellEditorComponent(table, value, isSelected, row, column);
                }
                else if (row == 18 && column == 1) { // 15. sor (nullától indexelve), 2. oszlop
                    return NyilaszaroEditor.getTableCellEditorComponent(table, value, isSelected, row, column);
                }
                else if (row == 21 && column == 1) { // 15. sor (nullától indexelve), 2. oszlop
                    return KazanEditor.getTableCellEditorComponent(table, value, isSelected, row, column);
                }
                else if (row == 22 && column == 1) { // 15. sor (nullától indexelve), 2. oszlop
                    return HoLeadoEditor.getTableCellEditorComponent(table, value, isSelected, row, column);
                }
                return defaultEditor.getTableCellEditorComponent(table, value, isSelected, row, column);
            }

            @Override
            public Object getCellEditorValue() {
                if (Parameterek.getSelectedRow() == 7 && Parameterek.getSelectedColumn() == 1) {
                    return FodemEditor.getCellEditorValue();
                }
                else if (Parameterek.getSelectedRow() == 9 && Parameterek.getSelectedColumn() == 1) {
                    return TetoEditor.getCellEditorValue();
                }
                else if (Parameterek.getSelectedRow() == 13 && Parameterek.getSelectedColumn() == 1) {
                    return RedonyEditor.getCellEditorValue();
                }
                else if (Parameterek.getSelectedRow() == 17 && Parameterek.getSelectedColumn() == 1) {
                    return RiasztoEditor.getCellEditorValue();
                }
                else if (Parameterek.getSelectedRow() == 18 && Parameterek.getSelectedColumn() == 1) {
                    return NyilaszaroEditor.getCellEditorValue();
                }
                else if (Parameterek.getSelectedRow() == 21 && Parameterek.getSelectedColumn() == 1) {
                    return KazanEditor.getCellEditorValue();
                }
                else if (Parameterek.getSelectedRow() == 22 && Parameterek.getSelectedColumn() == 1) {
                    return HoLeadoEditor.getCellEditorValue();
                }
                return defaultEditor.getCellEditorValue();
            }

            @Override
            public boolean isCellEditable(java.util.EventObject e) {
                if (Parameterek.getSelectedRow() == 7 && Parameterek.getSelectedColumn() == 1) {
                    return FodemEditor.isCellEditable(e);
                }
                else if (Parameterek.getSelectedRow() == 9 && Parameterek.getSelectedColumn() == 1) {
                    return TetoEditor.isCellEditable(e);
                }
                else if (Parameterek.getSelectedRow() == 13 && Parameterek.getSelectedColumn() == 1) {
                    return RedonyEditor.isCellEditable(e);
                }
                else if (Parameterek.getSelectedRow() == 17 && Parameterek.getSelectedColumn() == 1) {
                    return RiasztoEditor.isCellEditable(e);
                }
                else if (Parameterek.getSelectedRow() == 18 && Parameterek.getSelectedColumn() == 1) {
                    return NyilaszaroEditor.isCellEditable(e);
                }
                else if (Parameterek.getSelectedRow() == 21 && Parameterek.getSelectedColumn() == 1) {
                    return KazanEditor.isCellEditable(e);
                }
                else if (Parameterek.getSelectedRow() == 22 && Parameterek.getSelectedColumn() == 1) {
                    return HoLeadoEditor.isCellEditable(e);
                }
                return defaultEditor.isCellEditable(e);
            }

            @Override
            public boolean shouldSelectCell(java.util.EventObject e) {
                if (Parameterek.getSelectedRow() == 7 && Parameterek.getSelectedColumn() == 1) {
                    return FodemEditor.shouldSelectCell(e);
                }
                else if (Parameterek.getSelectedRow() == 9 && Parameterek.getSelectedColumn() == 1) {
                    return TetoEditor.shouldSelectCell(e);
                }
                else if (Parameterek.getSelectedRow() == 13 && Parameterek.getSelectedColumn() == 1) {
                    return RedonyEditor.shouldSelectCell(e);
                }
                else if (Parameterek.getSelectedRow() == 17 && Parameterek.getSelectedColumn() == 1) {
                    return RiasztoEditor.shouldSelectCell(e);
                }
                else if (Parameterek.getSelectedRow() == 18 && Parameterek.getSelectedColumn() == 1) {
                    return NyilaszaroEditor.shouldSelectCell(e);
                }
                else if (Parameterek.getSelectedRow() == 21 && Parameterek.getSelectedColumn() == 1) {
                    return KazanEditor.shouldSelectCell(e);
                }
                else if (Parameterek.getSelectedRow() == 22 && Parameterek.getSelectedColumn() == 1) {
                    return HoLeadoEditor.shouldSelectCell(e);
                }
                return defaultEditor.shouldSelectCell(e);
            }

            @Override
            public boolean stopCellEditing() {
                if (Parameterek.getSelectedRow() == 7 && Parameterek.getSelectedColumn() == 1) {
                    return FodemEditor.stopCellEditing();
                }
                else if (Parameterek.getSelectedRow() == 9 && Parameterek.getSelectedColumn() == 1) {
                    return TetoEditor.stopCellEditing();
                }
                else if (Parameterek.getSelectedRow() == 13 && Parameterek.getSelectedColumn() == 1) {
                    return RedonyEditor.stopCellEditing();
                }
                else if (Parameterek.getSelectedRow() == 17 && Parameterek.getSelectedColumn() == 1) {
                    return RiasztoEditor.stopCellEditing();
                }
                else if (Parameterek.getSelectedRow() == 18 && Parameterek.getSelectedColumn() == 1) {
                    return NyilaszaroEditor.stopCellEditing();
                }
                else if (Parameterek.getSelectedRow() == 21 && Parameterek.getSelectedColumn() == 1) {
                    return KazanEditor.stopCellEditing();
                }
                else if (Parameterek.getSelectedRow() == 22 && Parameterek.getSelectedColumn() == 1) {
                    return HoLeadoEditor.stopCellEditing();
                }
                return defaultEditor.stopCellEditing();
            }

            @Override
            public void cancelCellEditing() {
                if (Parameterek.getSelectedRow() == 7 && Parameterek.getSelectedColumn() == 1) {
                    FodemEditor.cancelCellEditing();
                } 
                else if (Parameterek.getSelectedRow() == 9 && Parameterek.getSelectedColumn() == 1) {
                    TetoEditor.cancelCellEditing();
                }
                else if (Parameterek.getSelectedRow() == 13 && Parameterek.getSelectedColumn() == 1) {
                    RedonyEditor.cancelCellEditing();
                }
                else if (Parameterek.getSelectedRow() == 17 && Parameterek.getSelectedColumn() == 1) {
                    RiasztoEditor.cancelCellEditing();
                }
                else if (Parameterek.getSelectedRow() == 18 && Parameterek.getSelectedColumn() == 1) {
                    NyilaszaroEditor.cancelCellEditing();
                }
                else if (Parameterek.getSelectedRow() == 21 && Parameterek.getSelectedColumn() == 1) {
                    KazanEditor.cancelCellEditing();
                }
                else if (Parameterek.getSelectedRow() == 22 && Parameterek.getSelectedColumn() == 1) {
                    HoLeadoEditor.cancelCellEditing();
                }
                else {
                    defaultEditor.cancelCellEditing();
                }
            }

            @Override
            public void addCellEditorListener(javax.swing.event.CellEditorListener l) {
                FodemEditor.addCellEditorListener(l);
                TetoEditor.addCellEditorListener(l);
                RedonyEditor.addCellEditorListener(l);
                RiasztoEditor.addCellEditorListener(l);
                NyilaszaroEditor.addCellEditorListener(l);
                KazanEditor.addCellEditorListener(l);
                HoLeadoEditor.addCellEditorListener(l);
                defaultEditor.addCellEditorListener(l);
            }

            @Override
            public void removeCellEditorListener(javax.swing.event.CellEditorListener l) {
                FodemEditor.removeCellEditorListener(l);
                TetoEditor.removeCellEditorListener(l);
                RedonyEditor.removeCellEditorListener(l);
                RiasztoEditor.removeCellEditorListener(l);
                NyilaszaroEditor.removeCellEditorListener(l);
                KazanEditor.removeCellEditorListener(l);
                HoLeadoEditor.removeCellEditorListener(l);
                defaultEditor.removeCellEditorListener(l);
            }
        });
    }
    
    public void AdatlapModosit(Map<String, Object> Munkaadatok) {
        Calendar DatumK = Calendar.getInstance();
        SimpleDateFormat Atalait = new SimpleDateFormat("yyyy");
        String Ev = Atalait.format(DatumK.getTime());
        
        String nev = Munkaadatok.get("munkanev").toString();
        String cim = Munkaadatok.get("munkacime").toString();
        setTitle("\""+ nev + "\" munka adatlapja.");
        Nev.setText(nev);
        Cim.setText(cim);
        tavolsag.setText(Munkaadatok.get("munkatav").toString() + "km");
        AllapotM = 1;
        allapot.setSelectedIndex(Funkciok.SzovegSzamma(Munkaadatok.get("allapot").toString()));
        int NapokSzI = 0;
        double UzemanyagK = 0;
        int EmberekFiz = 0;
        int EmberekJar = 0;
        double AnyagKolt = 0;
        if (FoAblak.mysql.LekerSzam("haz_parameterek", "WHERE munkaid='" + MunkaId + "'") > 0) {
            DefaultTableModel model = (DefaultTableModel) Parameterek.getModel();
            for (int i = 0; i < model.getRowCount(); i++) {
                // Az aktuális cella értékének beállítása
                String value = FoAblak.mysql.Leker("haz_parameterek",model.getValueAt(i, 3)+"","WHERE munkaid='" + MunkaId + "'") +""; // Az oszlopok 1-től indexeltek
                        
                model.setValueAt(value, i, 1); // Beállítás a 2. oszlopban (0-tól indexelt)
            }
            
            /*try {
                FoAblak.mysql.resultSet2 = FoAblak.mysql.statement2.executeQuery("SELECT * FROM haz_parameterek WHERE munkaid='" + id + "'");
                if (FoAblak.mysql.resultSet2.next()) {
                    // Felteszem, hogy van egy JTable modellje
                    model = (DefaultTableModel) Parameterek.getModel();

                    for (int i = 0; i < 25; i++) {
                        // Az aktuális cella értékének beállítása
                        String value = FoAblak.mysql.resultSet2.getString(i + 3); // Az oszlopok 1-től indexeltek
                        
                        model.setValueAt(value, i, 1); // Beállítás a 2. oszlopban (0-tól indexelt)
                    }
                }
            } catch (SQLException ex) {
                Logger.getLogger(MunkaLista.class.getName()).log(Level.SEVERE, null, ex);
            }*/
        }
        // Lekérdezzük a napok adatait a megadott munkahelyszín (MunkaId) szerint,
        // rendezve dátum szerint növekvő sorrendben.
        List<Map<String, Object>> napokRecords = FoAblak.mysql.lekerAdatok(
            "napok",
            Arrays.asList("datum", "uzemanyag", "auto", "osszeg", "jarulek"),
            "WHERE helyszinid='" + MunkaId + "' ORDER BY datum ASC"
        );

        String lastDate = "";
        for (Map<String, Object> record : napokRecords) {
            String napDatum = record.get("datum").toString();

            // Csak akkor dolgozzuk fel, ha új dátum érkezett (csoportosítás dátum szerint)
            if (!lastDate.equals(napDatum)) {
                lastDate = napDatum;
                NapokSzI++;

                // Számoljuk ki a napi megtett km-t (pl. a textfield tartalma "120km" -> 120*2)
                int napiKm = Funkciok.SzovegSzamma(tavolsag.getText().replaceAll("km", "")) * 2;

                // Az adott nap első rekordjából vesszük az üzemanyag árát,
                // majd a gépjármű átlagfogyasztását kérjük le a mysql osztályból.
                int napiUzAr = Funkciok.SzovegSzamma(record.get("uzemanyag").toString());
                String autoId = record.get("auto").toString();
                int fogyasztas = Funkciok.SzovegSzamma(FoAblak.mysql.Leker("gepjarmu", "atlagfogy", "WHERE id='" + autoId + "'"));

                // Számoljuk ki a liter mennyiséget és akkumuláljuk az üzemanyag költséget.
                double liter = (napiKm * 0.01) * fogyasztas;
                UzemanyagK += liter * napiUzAr;
                logger.info("Üzemanyag: " + (napiKm / 100));

                // A napokhoz tartozó részadatokat (összeg, óra) lekérdezzük a napok táblából,
                // az adott dátum és helyszín alapján.
                List<Map<String, Object>> detailRecords = FoAblak.mysql.lekerAdatok(
                    "napok",
                    Arrays.asList("osszeg", "ora"),
                    "WHERE helyszinid='" + MunkaId + "' AND datum='" + napDatum + "'"
                );
                int osszFizu = 0;
                double ora = 0;
                for (Map<String, Object> detail : detailRecords) {
                    osszFizu += Funkciok.SzovegSzamma(detail.get("osszeg").toString());
                    ora += Funkciok.SzovegDoublera(detail.get("ora").toString());
                }

                // Számoljuk meg, hány nap van az adott dátumhoz tartozó rekordok között.
                int napokCount = FoAblak.mysql.LekerSzam("napok", "WHERE datum='" + napDatum + "' AND helyszinid='" + MunkaId + "'");

                // Lekérjük az autó típusát is a gépjármű táblából.
                String autoTipus = FoAblak.mysql.Leker("gepjarmu", "tipus", "WHERE id='" + autoId + "'");

                // Frissítjük a Napok táblázat modelljét.
                DefaultTableModel dm = (DefaultTableModel) NapokL.getModel();
                dm.addRow(new Object[]{napDatum, napokCount, ora, osszFizu + " Ft", autoTipus});
            }

            // Folyamatosan gyűjtjük az egyes napokból az összesített fizetést és járulékot.
            EmberekFiz += Funkciok.SzovegSzamma(record.get("osszeg").toString());
            EmberekJar += Funkciok.SzovegSzamma(record.get("jarulek").toString());
        }
    
    // Lekérdezzük a raktári történeteket a megadott munka (MunkaId) szerint,
    // ahol tipus 2 vagy 3 (például anyagfelhasználás és visszahozás),
    // csoportosítva a Tid szerint és dátum szerint rendezve.
    List<Map<String, Object>> raktarRecords = FoAblak.mysql.lekerAdatok(
        "raktar_tortenet",
        Arrays.asList("datum", "Tid", "tipus", "ossz_brutto"),
        "WHERE munka='" + MunkaId + "' AND (tipus='2' OR tipus='3') GROUP BY Tid ORDER BY datum DESC"
    );
    
    int c = 1;
    DefaultTableModel dmRaktar = (DefaultTableModel) AnyagTabla.getModel();
    for (Map<String, Object> raktarRec : raktarRecords) {
        int tipusL = Funkciok.SzovegSzamma(raktarRec.get("tipus").toString());
        double osszBrutto = Funkciok.SzovegDoublera(raktarRec.get("ossz_brutto").toString());
        if (tipusL == 2) {
            AnyagKolt += osszBrutto;
        } else {
            AnyagKolt -= osszBrutto;
        }
        String datum = raktarRec.get("datum").toString();
        String Tid = raktarRec.get("Tid").toString();
        String visszahoz = (tipusL == 3) ? " - Visszahozás /" + Tid + "/" : "";
        
        // Számoljuk meg, hány rekord tartozik az adott Tid-hez.
        int raktarCount = FoAblak.mysql.LekerSzam("raktar_tortenet", "WHERE Tid='" + Tid + "' AND tipus='"+raktarRec.get("tipus")+"'");
        dmRaktar.addRow(new Object[]{ c + visszahoz + " /" + Tid + "/", raktarCount, datum });
        c++;
    }
    
    // Amennyiben a munkák brutto értéke 0 (szorzóként kétszer 0), korrigáljuk az anyagköltséget.
    int munkakBrutto = Funkciok.SzovegSzamma(FoAblak.mysql.Leker("munkak", "brutto", "WHERE id='" + MunkaId + "'"));
    if ((munkakBrutto * 2) == 0) {
        AnyagKolt = AnyagKolt / 1.27;
    }

        int pluszKm = Funkciok.SzovegSzamma(Munkaadatok.get("pluszkm").toString());
        int atlagfogy = 0;
        if(FoAblak.mysql.LekerSzam("gepjarmu") > 0) {
            atlagfogy = Funkciok.SzovegSzamma(FoAblak.mysql.Leker("gepjarmu","atlagfogy","ORDER BY atlagfogy DESC"));
        }
        int uzemanyagAr = 0;
        if(FoAblak.mysql.LekerSzam("napok","WHERE helyszinid='"+MunkaId+"'") > 0) {
            uzemanyagAr = Funkciok.SzovegSzamma(FoAblak.mysql.Leker("napok","uzemanyag","WHERE helyszinid='"+MunkaId+"'"));
        }
        double liter = (pluszKm*0.01) * atlagfogy;
        UzemanyagK = UzemanyagK + (liter*uzemanyagAr);
        Bevetel.setText(FoAblak.SzamAtir(Funkciok.SzovegDoublera(Munkaadatok.get("bevetel").toString())) + " Ft");
        NapokSz.setText(NapokSzI + "");
        int SimaKm = ((Funkciok.SzovegSzamma(Munkaadatok.get("munkatav").toString())) * 2 * NapokSzI) + Funkciok.SzovegSzamma(Munkaadatok.get("pluszkm").toString());
        MegtettKm.setText(SimaKm + "km (ebből " + Munkaadatok.get("pluszkm").toString() + "km plusz)");
        if(Munkaadatok.get("elkezdve") == null) {
            Elkezdes.setText("Még nem lett elkezdve.");
        }
        else {
            Elkezdes.setText(Munkaadatok.get("elkezdve").toString());
        }
        if(Munkaadatok.get("befejezve") == null || FoAblak.mysql.Leker("munkak", "befejezve", "WHERE id='"+MunkaId+"'").equals("1970-01-01")) {
            Befejezes.setText("Még nem lett befejezve.");
        }
        else {
            if(Munkaadatok.get("munkanev").toString().equals("1970-01-01")) {
                Befejezes.setText("Még nem lett befejezve.");
            }
            else {
                Befejezes.setText(Munkaadatok.get("befejezeve").toString());
            }
        }
        if(Funkciok.SzovegSzamma(Munkaadatok.get("general").toString()) == 25) {
            TablazatTart.addItem("Ház paraméterei");
            tablazatNezetValaszto.rebuild();
        }
        Uzemanyag.setText(FoAblak.SzamAtir(FoAblak.tizedesjegyD(UzemanyagK)) + " Ft");
        Emberek.setText(FoAblak.SzamAtir((double)EmberekFiz) + " Ft");
        Jarulekok.setText(FoAblak.SzamAtir(FoAblak.tizedesjegyD(EmberekJar)) + " Ft");
        int Osszkolt = (int) Math.round(UzemanyagK + EmberekFiz + EmberekJar + AnyagKolt);
        OsszKolt.setText(FoAblak.SzamAtir((double) Osszkolt) + " Ft");
        int profit = (Funkciok.SzovegSzamma(Munkaadatok.get("bevetel").toString())) - Osszkolt;
        String elojel = "";
        if(profit < 0) {
            profit = profit * (-1);
            elojel = "-";
        }
        Profit.setText(elojel+FoAblak.SzamAtir((double) profit) + " Ft");
        Anyag.setText(FoAblak.SzamAtir((double)((int) Math.round(AnyagKolt))) + " Ft");
        /*HetiEloleg.setText(FoAblak.mysql.HetiElolegLeker(AlkID + "") + " Ft");
        KifetlenOsszeg.setText(FoAblak.mysql.KifizetetlenOsszegLeker(AlkID + "") + " Ft");
        KifetlenOrak.setText(FoAblak.mysql.KifizetetlenOrak(AlkID + "") + "");
        OsszEloleg.setText(FoAblak.mysql.OsszElolegLeker(AlkID + "") + " Ft");
        OsszOra.setText(FoAblak.mysql.OsszOrak(AlkID + "") + "");
        OsszKifOsszeg.setText(FoAblak.mysql.OsszKifizetLeker(AlkID + "") + " Ft");
        KeresettOsszeg.setText(FoAblak.mysql.KeresetLeker(AlkID + "") + " Ft");
        SzabadEv.setText(FoAblak.mysql.LekerSzam("szabadsag", "WHERE alkid='"+AlkID+"' AND datum>='"+Ev+"-01-01' AND datum <= '"+Ev+"-12-31'") + "");
        SzabadFizet.setText(FoAblak.mysql.LekerSzam("szabadsag", "WHERE alkid='"+AlkID+"' AND datum>'"+FoAblak.mysql.Leker("alkalmazottak", "utolsofizetes", "WHERE id='"+ AlkID +"'")+"' AND datum <= '"+Ev+"-12-31'") + "");
        SzabadOsszFizet.setText(FoAblak.mysql.SzabadOsszFizet(AlkID + "") + " Ft");
        
        for(int b = 0; b < FoAblak.mysql.LekerSzam("napok", "WHERE alkid='"+AlkID+"'"); b++) {
            String datum = FoAblak.mysql.Leker("napok", "datum", "WHERE alkid='"+AlkID+"' ORDER by datum DESC LIMIT "+b+",1");
            String orak = FoAblak.mysql.Leker("napok", "ora", "WHERE alkid='"+AlkID+"' ORDER by datum DESC LIMIT "+b+",1");
            String oraber = FoAblak.mysql.Leker("napok", "oraber", "WHERE alkid='"+AlkID+"' ORDER by datum DESC LIMIT "+b+",1") + " Ft";
            String Osszeg = (Funkciok.SzovegSzamma(orak.split(" Ft")[0])*Funkciok.SzovegSzamma(oraber.split(" Ft")[0])) + " Ft";
            String helyszin = FoAblak.mysql.Leker("napok", "helyszin", "WHERE alkid='"+AlkID+"' ORDER by datum DESC LIMIT "+b+",1");
            MunkaNapok.addRow(new Object[]{datum,orak,oraber,Osszeg,helyszin});
        }
        NapokL.setModel(MunkaNapok);*/
    }
    
    
    public void AllapotMent() {
        String id = FoAblak.mysql.Leker("munkak", "id", "WHERE munkanev='"+Nev.getText()+"' AND munkacime='"+Cim.getText()+"'");
        if (id == null || id.isEmpty()) {
            id = MunkaId;
        }
        int ujIndex = allapot.getSelectedIndex();
        int regi = Funkciok.SzovegSzamma(FoAblak.mysql.Leker("munkak", "allapot", "WHERE id='"+id+"'"));
        FoAblak.mysql.ensureMunkaArchivOszlop();
        if (ujIndex == Funkciok.MUNKA_ALLAPOT_ARCHIV && regi != Funkciok.MUNKA_ALLAPOT_ARCHIV) {
            FoAblak.mysql.AdatAtir("munkak", "fazis_archivalas_elott", Integer.toString(regi), "WHERE id='"+id+"'");
        } else if (ujIndex != Funkciok.MUNKA_ALLAPOT_ARCHIV && regi == Funkciok.MUNKA_ALLAPOT_ARCHIV) {
            FoAblak.mysql.AdatAtir("munkak", "fazis_archivalas_elott", null, "WHERE id='"+id+"'");
        }
        if(allapot.getSelectedIndex() == 3 && FoAblak.mysql.LekerSzam("napok", "WHERE helyszinid='"+FoAblak.mysql.Leker("munkak", "id", "WHERE munkanev='"+Nev.getText()+"' AND munkacime='"+Cim.getText()+"'") +"'") > 0) {
            FoAblak.mysql.AdatAtir("munkak", "befejezve", FoAblak.mysql.Leker("napok", "datum", "WHERE helyszinid='"+FoAblak.mysql.Leker("munkak", "id", "WHERE munkanev='"+Nev.getText()+"' AND munkacime='"+Cim.getText()+"'") +"' ORDER by datum DESC limit 0,1"), "WHERE id='"+id+"'");
            Befejezes.setText(FoAblak.mysql.Leker("munkak", "befejezve", "WHERE munkanev='"+Nev.getText()+"' AND munkacime='"+Cim.getText()+"'"));
        }
        else if(allapot.getSelectedIndex() == 3) {
            Calendar DatumK = Calendar.getInstance();
            SimpleDateFormat Atalait = new SimpleDateFormat("yyyy.MM.dd");
            String maiDatum = Atalait.format(DatumK.getTime());
            FoAblak.mysql.AdatAtir("munkak", "befejezve", maiDatum, "WHERE id='"+id+"'");
            Befejezes.setText(maiDatum);
        }
        else if(allapot.getSelectedIndex() == 4) {
            Calendar DatumK = Calendar.getInstance();
            SimpleDateFormat Atalait = new SimpleDateFormat("yyyy.MM.dd");
            String maiDatum = Atalait.format(DatumK.getTime());
            FoAblak.mysql.AdatAtir("munkak", "befejezve", maiDatum, "WHERE id='"+id+"'");
            Befejezes.setText(maiDatum);
            
            VegosszegBeker Beker = new VegosszegBeker(FoAblak,id,Funkciok.SzovegDoublera(OsszKolt.getText().replaceAll(" Ft", "").replaceAll(",", "")));
            Beker.show();
            FoAblak.TartalomTerulet.add(Beker, javax.swing.JLayeredPane.DEFAULT_LAYER);
            try {
                Beker.setSelected(true);
            } catch (PropertyVetoException ex) {
                logger.log(Level.SEVERE, "Hiba történt", ex);
            }
        }
        if(allapot.getSelectedIndex() < 3 && Funkciok.SzovegSzamma(FoAblak.mysql.Leker("munkak", "allapot", "WHERE munkanev='"+Nev.getText()+"' AND munkacime='"+Cim.getText()+"'")) >= 3) {
            FoAblak.mysql.AdatAtir("munkak", "befejezve", "1970-01-01", "WHERE id='"+id+"'");
            Befejezes.setText("Még nem lett befejezve.");
        }
        
        FoAblak.mysql.AdatAtir("munkak", "allapot", Integer.toString(allapot.getSelectedIndex()), "WHERE id='"+id+"'");
        FoAblak.AblakFrissit("RaktarUjAnyagKi",1);
        FoAblak.AblakFrissit("UjNapiBejegyzes",1);
        FoAblak.AblakFrissit("MunkaLista");
        FoAblak.AblakFrissit("GipszArajanlatAblak");
        FoAblak.AblakFrissit("MunkaKivalasztas", 2);
    }
    
    
    public void AblakFrissit(int Tipus) {
        if(Tipus == 1) {
            DefaultTableModel model = (DefaultTableModel) NapokL.getModel();
            for (int i = model.getRowCount() - 1; i >= 0; i--) {
                model.removeRow(i);
            }
            MunkaAdatlap Adatlap = this;
            Calendar DatumK = Calendar.getInstance();
            SimpleDateFormat Atalait = new SimpleDateFormat("yyyy");
            String Ev = Atalait.format(DatumK.getTime());

            String nev = Nev.getText();
            String cim = Cim.getText();
            String id = FoAblak.mysql.Leker("munkak", "id", "WHERE munkanev='"+ nev +"' AND munkacime='"+cim+"'");
            Adatlap.setTitle("\""+ nev + "\" munka adatlapja.");
            Adatlap.Nev.setText(nev);
            Adatlap.Cim.setText(cim);
            Adatlap.tavolsag.setText(FoAblak.mysql.Leker("munkak", "munkatav", "WHERE id='"+ id +"'") + "km");
            Adatlap.AllapotM = 1;
            Adatlap.allapot.setSelectedIndex(Funkciok.SzovegSzamma(FoAblak.mysql.Leker("munkak", "allapot", "WHERE id='"+ id +"'")));
            int NapokSz = 0;
            double UzemanyagK = 0;
            int EmberekFiz = 0;
            int EmberekJar = 0;
            double AnyagKolt = 0;
    // Lekérdezzük a "napok" táblából az adott helyszínhez (id) tartozó összes rekordot dátum szerint rendezve.
    List<Map<String, Object>> napRecords = FoAblak.mysql.lekerAdatok(
        "napok",
        Arrays.asList("datum", "uzemanyag", "auto", "osszeg", "jarulek"),
        "WHERE helyszinid='" + id + "' ORDER BY datum ASC"
    );
    
    String utolsoDatum = "";
    DefaultTableModel dm = (DefaultTableModel) Adatlap.NapokL.getModel();
    
    for (Map<String, Object> record : napRecords) {
        String napDatum = record.get("datum").toString();
        
        // Ha új napot találunk (azaz a dátum megváltozik)
        if (!utolsoDatum.equals(napDatum)) {
            utolsoDatum = napDatum;
            NapokSz++;
            
            // A munkák táblából lekérjük a "munkatav" értéket, majd kiszámoljuk a napi megtett km-t (szorozzuk 2-vel)
            int NapiKm = Funkciok.SzovegSzamma(FoAblak.mysql.Leker("munkak", "munkatav", "WHERE id='" + id + "'")) * 2;
            int NapiUzAr = Funkciok.SzovegSzamma(record.get("uzemanyag").toString());
            // A gépjármű átlagfogyasztását kérjük le az "gepjarmu" táblából, a recordban szereplő auto id alapján
            int fogyasztas = Funkciok.SzovegSzamma(FoAblak.mysql.Leker("gepjarmu", "atlagfogy", "WHERE id='" + record.get("auto").toString() + "'"));
            double liter = (NapiKm * 0.01) * fogyasztas;
            UzemanyagK += liter * NapiUzAr;
            logger.info("Üzemanyag: " + (NapiKm / 100) + "\r\n");
            
            // Lekérdezzük az adott naphoz tartozó részadatokat
            List<Map<String, Object>> detailRecords = FoAblak.mysql.lekerAdatok(
                "napok",
                Arrays.asList("osszeg", "ora"),
                "WHERE helyszinid='" + id + "' AND datum='" + napDatum + "'"
            );
            int osszFizu = 0;
            int ora = 0;
            for (Map<String, Object> detail : detailRecords) {
                osszFizu += Funkciok.SzovegSzamma(detail.get("osszeg").toString());
                ora += Funkciok.SzovegSzamma(detail.get("ora").toString());
            }
            
            // Megszámoljuk, hány rekord van az adott napból (ez a napok száma)
            int napCount = FoAblak.mysql.LekerSzam("napok", "WHERE helyszinid='" + id + "' AND datum='" + napDatum + "'");
            // Lekérjük a gépjármű típusát a "gepjarmu" táblából
            String autoTipus = FoAblak.mysql.Leker("gepjarmu", "tipus", "WHERE id='" + record.get("auto").toString() + "'");
            
            dm.addRow(new Object[]{ napDatum, napCount, ora, osszFizu + " Ft", autoTipus });
        }
        
        // Az egyes napokból folyamatosan összegyűjtjük az alkalmazottak fizetését és járulékát
        EmberekFiz += Funkciok.SzovegSzamma(record.get("osszeg").toString());
        EmberekJar += Funkciok.SzovegSzamma(record.get("jarulek").toString());
    }
    
    // Összegyűjtjük a raktári történetekből az anyagköltséget:
    // Tipus 2: hozzáadás, tipus 3: levonás
    List<Map<String, Object>> raktarTipus2 = FoAblak.mysql.lekerAdatok(
        "raktar_tortenet",
        Arrays.asList("ossz_brutto"),
        "WHERE munka='" + id + "' AND tipus='2'"
    );
    for (Map<String, Object> rec : raktarTipus2) {
        AnyagKolt += Funkciok.SzovegDoublera(rec.get("ossz_brutto").toString());
    }
    
    List<Map<String, Object>> raktarTipus3 = FoAblak.mysql.lekerAdatok(
        "raktar_tortenet",
        Arrays.asList("ossz_brutto"),
        "WHERE munka='" + id + "' AND tipus='3'"
    );
    for (Map<String, Object> rec : raktarTipus3) {
        AnyagKolt -= Funkciok.SzovegDoublera(rec.get("ossz_brutto").toString());
    }
    
    // Ha a munkák brutto értéke 0 (szorozva kettővel), korrigáljuk az anyagköltséget
    int munkakBrutto = Funkciok.SzovegSzamma(FoAblak.mysql.Leker("munkak", "brutto", "WHERE id='" + id + "'"));
    if (munkakBrutto * 2 == 0) {
        AnyagKolt = AnyagKolt / 1.27;
    }


            int pluszKm = Funkciok.SzovegSzamma(FoAblak.mysql.Leker("munkak", "pluszkm", "WHERE id='"+id+"'"));
            int atlagfogy = 0;
            if(FoAblak.mysql.LekerSzam("gepjarmu") > 0) {
                atlagfogy = Funkciok.SzovegSzamma(FoAblak.mysql.Leker("gepjarmu","atlagfogy","ORDER BY atlagfogy DESC"));
            }
            int uzemanyagAr = 0;
            if(FoAblak.mysql.LekerSzam("napok","WHERE helyszinid='"+id+"'") > 0) {
                uzemanyagAr = Funkciok.SzovegSzamma(FoAblak.mysql.Leker("napok","uzemanyag","WHERE helyszinid='"+id+"'"));
            }
            double liter = (pluszKm*0.01) * atlagfogy;
            UzemanyagK = UzemanyagK + (liter*uzemanyagAr);
            Adatlap.NapokSz.setText(NapokSz + "");
            int SimaKm = ((Funkciok.SzovegSzamma(FoAblak.mysql.Leker("munkak", "munkatav", "WHERE id='"+id+"'"))) * 2 * NapokSz) + Funkciok.SzovegSzamma(FoAblak.mysql.Leker("munkak", "pluszkm", "WHERE id='"+id+"'"));
            Adatlap.MegtettKm.setText(SimaKm + "km (ebből " + FoAblak.mysql.Leker("munkak", "pluszkm", "WHERE id='"+id+"'") + "km plusz)");
            if(FoAblak.mysql.Leker("munkak", "elkezdve", "WHERE id='"+id+"'") == null) {
                Adatlap.Elkezdes.setText("Még nem lett elkezdve.");
            }
            else {
                Adatlap.Elkezdes.setText(FoAblak.mysql.Leker("munkak", "elkezdve", "WHERE id='"+id+"'"));
            }
            if(FoAblak.mysql.Leker("munkak", "befejezve", "WHERE id='"+id+"'") == null) {
                Adatlap.Befejezes.setText("Még nem lett befejezve.");
            }
            else {
                Adatlap.Befejezes.setText(FoAblak.mysql.Leker("munkak", "befejezve", "WHERE id='"+id+"'"));
            }
            Adatlap.Uzemanyag.setText(FoAblak.SzamAtir(FoAblak.tizedesjegyD(UzemanyagK)) + " Ft");
            Adatlap.Emberek.setText(FoAblak.SzamAtir((double)EmberekFiz) + " Ft");
            Adatlap.Jarulekok.setText(FoAblak.SzamAtir(FoAblak.tizedesjegyD(EmberekJar)) + " Ft");
            int Osszkolt = (int) Math.round(UzemanyagK + EmberekFiz + EmberekJar + AnyagKolt);
            Adatlap.OsszKolt.setText(FoAblak.SzamAtir((double) Osszkolt) + " Ft");
            int profit = (Funkciok.SzovegSzamma(FoAblak.mysql.Leker("munkak", "bevetel", "WHERE id='"+id+"'"))) - Osszkolt;
            String elojel = "";
            if(profit < 0) {
                profit = profit * (-1);
                elojel = "-";
            }
            Adatlap.Profit.setText(elojel+FoAblak.SzamAtir((double) profit) + " Ft");
            Adatlap.Bevetel.setText(FoAblak.SzamAtir(Funkciok.SzovegDoublera(FoAblak.mysql.Leker("munkak", "bevetel", "WHERE id='"+id+"'"))) + " Ft");
            Adatlap.Anyag.setText(FoAblak.SzamAtir((double)((int) Math.round(AnyagKolt))) + " Ft");
        }
        else if(Tipus == 3) {
            //új anyag kivitel
            String id = MunkaId;
            DefaultTableModel model = (DefaultTableModel) AnyagTabla.getModel();
            for (int i = model.getRowCount() - 1; i >= 0; i--) {
                model.removeRow(i);
            }
            
            int c = 1;
            // Lekérdezzük a raktári történeteket, ahol tipus='2',
            // csoportosítva Tid alapján, dátum szerint csökkenő sorrendben.
            List<Map<String, Object>> raktarType2Records = FoAblak.mysql.lekerAdatok(
                "raktar_tortenet",
                Arrays.asList("datum", "Tid"),
                "WHERE munka='" + id + "' AND tipus='2' GROUP BY Tid ORDER by datum DESC"
            );

            DefaultTableModel dm = (DefaultTableModel) AnyagTabla.getModel();
            for (Map<String, Object> record : raktarType2Records) {
                String datum = record.get("datum").toString();
                String Tid = record.get("Tid").toString();
                // Az adott Tid-hez tartozó rekordok számát lekérjük a LekerSzam metódussal
                int recordCount = FoAblak.mysql.LekerSzam("raktar_tortenet", "WHERE Tid='" + Tid + "' AND tipus='2'");
                dm.addRow(new Object[]{ c + " /" + Tid + "/" , recordCount, datum });
                c++;
            }

            // Lekérdezzük a raktári történeteket, ahol tipus='3',
            // csoportosítva Tid alapján, dátum szerint csökkenő sorrendben.
            List<Map<String, Object>> raktarType3Records = FoAblak.mysql.lekerAdatok(
                "raktar_tortenet",
                Arrays.asList("datum", "Tid"),
                "WHERE munka='" + id + "' AND tipus='3' GROUP BY Tid ORDER by datum DESC"
            );

            for (Map<String, Object> record : raktarType3Records) {
                String datum = record.get("datum").toString();
                String Tid = record.get("Tid").toString();
                int recordCount = FoAblak.mysql.LekerSzam("raktar_tortenet", "WHERE Tid='" + Tid + "' AND tipus='3'");
                dm.addRow(new Object[]{ c + " - Visszahozás /" + Tid + "/" , recordCount, datum });
                c++;
            }

        }
        repaint();
        revalidate();
    }
    
    public void AllapotGombok() {
        if(allapot.getSelectedIndex() == Funkciok.MUNKA_ALLAPOT_FOLYAMATBAN) {
            gomb2.setVisible(true);
        }
        else {
            gomb2.setVisible(false);
        }
        if (aktivraVissza != null) {
            aktivraVissza.setVisible(allapot.getSelectedIndex() == Funkciok.MUNKA_ALLAPOT_ARCHIV);
        }
    }

    /** Az archív munkát a mentett korábbi fázisra, annak híján Folyamatban állapotra teszi vissza. */
    private void aktivraVisszaallit() {
        if (MunkaId == null || MunkaId.isEmpty()) {
            return;
        }
        int jelenlegi = Funkciok.SzovegSzamma(FoAblak.mysql.Leker("munkak", "allapot", "WHERE id='" + MunkaId + "'"));
        if (jelenlegi != Funkciok.MUNKA_ALLAPOT_ARCHIV) {
            return;
        }
        int cel = fazisArchivalasElott();
        FoAblak.mysql.ensureMunkaArchivOszlop();
        FoAblak.mysql.AdatAtir("munkak", "allapot", Integer.toString(cel), "WHERE id='" + MunkaId + "'");
        FoAblak.mysql.AdatAtir("munkak", "fazis_archivalas_elott", null, "WHERE id='" + MunkaId + "'");
        AllapotM = 1;
        allapot.setSelectedIndex(cel);
        AllapotGombok();
        FoAblak.AblakFrissit("RaktarUjAnyagKi", 1);
        FoAblak.AblakFrissit("UjNapiBejegyzes", 1);
        FoAblak.AblakFrissit("MunkaLista");
        FoAblak.AblakFrissit("GipszArajanlatAblak");
        FoAblak.AblakFrissit("MunkaKivalasztas", 2);
    }

    private int fazisArchivalasElott() {
        String nyers = FoAblak.mysql.Leker("munkak", "fazis_archivalas_elott", "WHERE id='" + MunkaId + "'");
        if (nyers == null) {
            return Funkciok.MUNKA_ALLAPOT_FOLYAMATBAN;
        }
        String szoveg = nyers.trim();
        if (szoveg.isEmpty() || "null".equalsIgnoreCase(szoveg)) {
            return Funkciok.MUNKA_ALLAPOT_FOLYAMATBAN;
        }
        try {
            int szam = Integer.parseInt(szoveg);
            if (szam >= 0 && szam < Funkciok.MUNKA_ALLAPOT_ARCHIV) {
                return szam;
            }
        } catch (NumberFormatException ex) {
            logger.log(Level.FINE, "fazis_archivalas_elott nem szám", ex);
        }
        return Funkciok.MUNKA_ALLAPOT_FOLYAMATBAN;
    }

    public double HosszSzamolo(int x1, int x2, int y1, int y2) {
        int xnegyzet = (x2-x1)*(x2-x1);
        int ynegyzet = (y2-y1)*(y2-y1);
        double gyokalatt = Math.sqrt((xnegyzet+ynegyzet));
        return gyokalatt;
    }
    
    public void Koltsegvetes() {
        FoAblak.mysql.ensureSzerelvenyKeretSeed();
        FoAblak.mysql.ensureSzekrenyEszkozSeed();
        AnyagCache anyagCache = RajzKoltsegvetesService.betoltAnyagCache(FoAblak.mysql);
        List<AlaprajzCsoport> csoportok = RajzKoltsegvetesService.betoltAlaprajzCsoportok(FoAblak.mysql, MunkaId);

        DefaultMutableTreeNode root = new DefaultMutableTreeNode(new Sor("Alap", "", "", "", ""));

        for (AlaprajzCsoport csoport : csoportok) {
            DefaultMutableTreeNode rajz = new DefaultMutableTreeNode(
                    new Sor("\"" + csoport.fajlNev + "\" nevű rajz", "", "", "", ""));
            root.add(rajz);

            Map<Integer, Map<String, Object>> elemById = RajzKoltsegvetesService.elemIndex(csoport.elemek);
            if (osszefuzes.isSelected()) {
                koltsegvetesOsszefuzve(rajz, csoport, anyagCache, elemById);
            } else {
                koltsegvetesKulonTetelek(rajz, csoport, anyagCache, elemById);
            }

            Map<Integer, Integer> keretek = RajzKoltsegvetesService.szamolKeretDarabok(csoport.elemek, anyagCache);
            for (Entry<Integer, Integer> keret : keretek.entrySet()) {
                if (keret.getValue() != null && keret.getValue() > 0) {
                    koltsegvetesKeretHozzaad(rajz, anyagCache, keret.getKey(), keret.getValue());
                }
            }
        }

        CustomTreeTableModel treeTableModel = new CustomTreeTableModel(root);
        JXTreeTable treeTable = new JXTreeTable(treeTableModel);

        treeTable.getColumnModel().getColumn(0).setPreferredWidth(300);
        treeTable.getColumnModel().getColumn(1).setPreferredWidth(100);
        treeTable.getColumnModel().getColumn(2).setPreferredWidth(100);
        treeTable.getColumnModel().getColumn(3).setPreferredWidth(100);
        treeTable.getColumnModel().getColumn(4).setPreferredWidth(100);

        KoltsegvetesScroll.setViewportView(treeTable);
    }

    /** Azonos típusú tételek összefűzése: eszköztár-beli név szerint, mennyiség map-ben összesítve. */
    private void koltsegvetesOsszefuzve(DefaultMutableTreeNode rajz, AlaprajzCsoport csoport,
            AnyagCache anyagCache, Map<Integer, Map<String, Object>> elemById) {
        Map<String, Sor> sorByKulcs = new LinkedHashMap<>();
        Map<String, DefaultMutableTreeNode> nodeByKulcs = new LinkedHashMap<>();

        for (Map<String, Object> elem : csoport.elemek) {
            if (!RajzKoltsegvetesService.koltsegvetesEszkozElem(elem)) {
                continue;
            }
            if (RajzKoltsegvetesService.osszevontNyomvonalGyerek(elem, elemById)) {
                continue;
            }

            String kulcs = RajzKoltsegvetesService.koltsegvetesOsszefuzesKulcs(elem, anyagCache);
            if (kulcs.isEmpty()) {
                continue;
            }
            ElemMennyiseg mm = RajzKoltsegvetesService.szamolMennyiseg(elem, csoport.marany);

            Sor sor = sorByKulcs.get(kulcs);
            if (sor == null) {
                sor = new Sor(kulcs, mm.egyseg, String.valueOf(mm.mennyiseg), "", "");
                DefaultMutableTreeNode tetel = new DefaultMutableTreeNode(sor);
                rajz.add(tetel);
                sorByKulcs.put(kulcs, sor);
                nodeByKulcs.put(kulcs, tetel);
            } else {
                sor.Ertek2 = String.valueOf(Funkciok.SzovegDoublera(sor.Ertek2) + mm.mennyiseg);
            }

            koltsegvetesAnyagHozzaadOsszesitve(nodeByKulcs.get(kulcs), anyagCache, kulcs, mm.mennyiseg);
        }
    }

    /** Külön tételek: rajz szerinti elnevezés, összevont nyomvonal gyerekek mappa alatt. */
    private void koltsegvetesKulonTetelek(DefaultMutableTreeNode rajz, AlaprajzCsoport csoport,
            AnyagCache anyagCache, Map<Integer, Map<String, Object>> elemById) {
        List<Map<String, Object>> eszkozok = new ArrayList<>();
        for (Map<String, Object> elem : csoport.elemek) {
            if (RajzKoltsegvetesService.koltsegvetesEszkozElem(elem)) {
                eszkozok.add(elem);
            }
        }
        Map<Integer, List<Map<String, Object>>> gyerekek =
                RajzKoltsegvetesService.gyerekEszkozMap(eszkozok, elemById);

        for (Map<String, Object> elem : eszkozok) {
            if (RajzKoltsegvetesService.gyerekEszkozElem(elem, elemById)) {
                continue;
            }
            koltsegvetesElemSor(rajz, elem, csoport.marany, anyagCache, gyerekek, elemById);
        }
    }

    private void koltsegvetesElemSor(DefaultMutableTreeNode parentNode, Map<String, Object> elem, double marany,
            AnyagCache anyagCache, Map<Integer, List<Map<String, Object>>> gyerekek,
            Map<Integer, Map<String, Object>> elemById) {
        String rajzNev = RajzKoltsegvetesService.koltsegvetesRajzElemNev(elem);
        int elemId = Funkciok.SzovegSzamma(String.valueOf(elem.get("id")));
        ElemMennyiseg mm = RajzKoltsegvetesService.szamolMennyiseg(elem, marany);

        Sor sor = new Sor(rajzNev, mm.egyseg, String.valueOf(mm.mennyiseg), "", "");
        DefaultMutableTreeNode tetel = new DefaultMutableTreeNode(sor);
        parentNode.add(tetel);

        String eszkozNevKeres = RajzKoltsegvetesService.koltsegvetesEszkozKeresNev(elem, anyagCache);
        koltsegvetesAnyagHozzaad(tetel, anyagCache, eszkozNevKeres, mm.mennyiseg);

        List<Map<String, Object>> alElemek = gyerekek.get(elemId);
        if (alElemek != null) {
            for (Map<String, Object> gyerek : alElemek) {
                koltsegvetesElemSor(tetel, gyerek, marany, anyagCache, gyerekek, elemById);
            }
        }
    }

    private void koltsegvetesAnyagHozzaadOsszesitve(DefaultMutableTreeNode tetel, AnyagCache cache,
            String eszkozNev, double elemMennyiseg) {
        String eszkozId = cache.eszkozId(eszkozNev);
        if (eszkozId == null || eszkozId.isEmpty()) {
            return;
        }
        for (EszkozTermekSor termekRec : cache.eszkozTermekek(eszkozId)) {
            TermekInfo termek = cache.termek(termekRec.termekId);
            if (termek == null) {
                continue;
            }
            double tmennyiseg = termekRec.mennyiseg;
            double ar = termek.arValasztottEgysegben(termekRec.egyseg);
            String egyseg = termek.megjelenitoEgyseg(termekRec.egyseg);
            double osszesen = tmennyiseg * ar * elemMennyiseg;

            boolean found = false;
            for (Enumeration<TreeNode> children = tetel.children(); children.hasMoreElements();) {
                DefaultMutableTreeNode childNode = (DefaultMutableTreeNode) children.nextElement();
                Sor childSor = (Sor) childNode.getUserObject();
                if (childSor.NevLeker().equals(termek.nev)) {
                    double ujMennyiseg = Funkciok.SzovegDoublera(childSor.Ertek2) + tmennyiseg * elemMennyiseg;
                    double ujOsszesen = Funkciok.SzovegDoublera(childSor.Ertek4.replace(" Ft", "")) + osszesen;
                    childSor.Ertek2 = String.valueOf(ujMennyiseg);
                    childSor.Ertek4 = String.valueOf(ujOsszesen) + " Ft";
                    found = true;
                    break;
                }
            }
            if (!found) {
                tetel.add(new DefaultMutableTreeNode(new Sor(
                        termek.nev, egyseg,
                        String.valueOf(tmennyiseg * elemMennyiseg),
                        ar + " Ft", osszesen + " Ft")));
            }
        }
    }

    private void koltsegvetesAnyagHozzaad(DefaultMutableTreeNode tetel, AnyagCache cache,
            String eszkozNev, double elemMennyiseg) {
        String eszkozId = cache.eszkozId(eszkozNev);
        if (eszkozId == null || eszkozId.isEmpty()) {
            return;
        }
        for (EszkozTermekSor termekRec : cache.eszkozTermekek(eszkozId)) {
            TermekInfo termek = cache.termek(termekRec.termekId);
            if (termek == null) {
                continue;
            }
            double tmennyiseg = termekRec.mennyiseg;
            double ar = termek.arValasztottEgysegben(termekRec.egyseg);
            double osszesen = tmennyiseg * ar * elemMennyiseg;
            tetel.add(new DefaultMutableTreeNode(new Sor(
                    termek.nev, termek.megjelenitoEgyseg(termekRec.egyseg),
                    String.valueOf(tmennyiseg * elemMennyiseg),
                    ar + " Ft", osszesen + " Ft")));
        }
    }

    private void koltsegvetesKeretHozzaad(DefaultMutableTreeNode rajz, AnyagCache cache, int meret, int darab) {
        String keretNev = SoroltCsoportService.keretEszkozNev(meret);
        Sor sor = new Sor(keretNev, "db", String.valueOf(darab), "", "");
        DefaultMutableTreeNode tetel = new DefaultMutableTreeNode(sor);
        rajz.add(tetel);

        String eszkozId = cache.eszkozId(keretNev);
        if (eszkozId == null || eszkozId.isEmpty()) {
            return;
        }
        for (EszkozTermekSor termekRec : cache.eszkozTermekek(eszkozId)) {
            TermekInfo termek = cache.termek(termekRec.termekId);
            if (termek == null) {
                continue;
            }
            double menny = termekRec.mennyiseg * darab;
            double ar = termek.arValasztottEgysegben(termekRec.egyseg);
            double osszesen = menny * ar;
            tetel.add(new DefaultMutableTreeNode(new Sor(
                    termek.nev, termek.megjelenitoEgyseg(termekRec.egyseg),
                    String.valueOf(menny),
                    ar + " Ft", osszesen + " Ft")));
        }
    }
    
    private String oneDriveAlapUtvonal() {
        if (FoAblak == null || FoAblak.one_drive == null) {
            return "";
        }
        String base = FoAblak.one_drive.trim();
        if (base.isEmpty() || "Nincs".equalsIgnoreCase(base)) {
            return "";
        }
        if (!base.endsWith("\\") && !base.endsWith("/")) {
            base = base + "/";
        }
        return base;
    }

    private java.util.List<File> munkaDokJeloltMappak(String almappa) {
        java.util.List<File> jeloltek = new java.util.ArrayList<>();
        String base = oneDriveAlapUtvonal();
        if (base.isEmpty() || MunkaId == null || MunkaId.isEmpty()) {
            return jeloltek;
        }
        String escMunkaId = MunkaId.replace("'", "''");
        String munkaMappa = FoAblak.mysql.Leker("munkak", "mappa_nev", "WHERE id='" + escMunkaId + "'");
        String generalId = FoAblak.mysql.Leker("munkak", "general", "WHERE id='" + escMunkaId + "'");
        String generalNev = FoAblak.mysql.Leker("general_kivitelezok", "nev", "WHERE id='" + generalId + "'");
        String generalMappa = FoAblak.mysql.Leker("general_kivitelezok", "mappa_nev", "WHERE id='" + generalId + "'");
        if (munkaMappa == null || munkaMappa.isEmpty()) {
            return jeloltek;
        }

        String rel = almappa == null ? "" : almappa;
        if (generalNev != null && generalNev.equalsIgnoreCase("Generál kivitelezés")) {
            if (generalMappa != null && !generalMappa.isEmpty()) {
                jeloltek.add(new File(base + generalMappa + "/Generál_kivitelezés/" + munkaMappa + "/" + rel));
                jeloltek.add(new File(base + generalMappa + "/Generál kivitelezés/" + munkaMappa + "/" + rel));
                jeloltek.add(new File(base + generalMappa + "/Generál_kivitelezés/" + rel));
                jeloltek.add(new File(base + generalMappa + "/Generál kivitelezés/" + rel));
            }
            jeloltek.add(new File(base + "Generál_kivitelezés/" + munkaMappa + "/" + rel));
            jeloltek.add(new File(base + "Generál kivitelezés/" + munkaMappa + "/" + rel));
        }
        if (generalMappa != null && !generalMappa.isEmpty()) {
            jeloltek.add(new File(base + "Munkák/" + generalMappa + "/" + munkaMappa + "/" + rel));
        }
        return jeloltek;
    }

    private File keresDokMappa(String almappa) {
        java.util.List<File> jeloltek = munkaDokJeloltMappak(almappa);
        for (File jelolt : jeloltek) {
            if (jelolt != null && jelolt.exists() && jelolt.isDirectory()) {
                return jelolt;
            }
        }
        return null;
    }

    private String keresDokFajlUtvonal(String relativFajlNev) {
        java.util.List<File> jeloltek = munkaDokJeloltMappak("");
        for (File jelolt : jeloltek) {
            if (jelolt == null) {
                continue;
            }
            File fajl = new File(jelolt, relativFajlNev);
            if (fajl.exists() && fajl.isFile()) {
                return fajl.getAbsolutePath();
            }
        }
        return null;
    }

    public void DokBetolt(String almappa) {
        DefaultTableModel dm = (DefaultTableModel) DokTabla.getModel();
        File mappa = keresDokMappa(almappa);
        if (mappa == null) {
            logger.log(Level.WARNING, "Nem található dokumentum mappa a munkához: " + MunkaId + " / " + almappa);
            return;
        }
        try {
            File[] files = mappa.listFiles();
            if (files == null) {
                logger.log(Level.WARNING, "A könyvtár fájl listája null: " + mappa.getAbsolutePath());
                return;
            }
            for (File file : files) {
                if (file == null) {
                    continue;
                }
                if ("desktop.ini".equalsIgnoreCase(file.getName())) {
                    continue;
                }
                if (file.isDirectory()) {
                    DokBetolt(almappa + file.getName() + "/");
                } else {
                    dm.addRow(new Object[]{fajlok_szama, almappa + file.getName(), file.getAbsolutePath(), ""});
                }
                fajlok_szama++;
            }
        } catch (Exception e) {
            logger.log(Level.SEVERE, "Hiba történt", e);
        }
    }

    /** Hány dokumentumon volt már munkavégzés (a lista elejére rendezett, kiemelt sorok száma). */
    private int dokMunkavegzesDb = 0;
    private boolean dokRendererKesz = false;

    /**
     * A dokumentum-táblát úgy rendezi át, hogy a már bedolgozott rajzok (amelyeken legalább a
     * méretarány be van állítva) a lista tetejére kerüljenek, és halvány zöld háttérrel kiemelődjenek.
     */
    private void DokRendezMunkavegzesAlapjan() {
        DefaultTableModel dm = (DefaultTableModel) DokTabla.getModel();
        int rows = dm.getRowCount();
        if (rows == 0) {
            dokMunkavegzesDb = 0;
            return;
        }
        java.util.Set<String> bedolgozott = new java.util.HashSet<>();
        try {
            List<Map<String, Object>> sorok = FoAblak.mysql.lekerAdatokCustom(
                    "SELECT fajl_nev, marany FROM rajzok WHERE munkaid='" + MunkaId + "'");
            for (Map<String, Object> sor : sorok) {
                Object fn = sor.get("fajl_nev");
                if (fn == null) {
                    continue;
                }
                double m = Funkciok.SzovegDoublera(String.valueOf(sor.get("marany")));
                if (m > 0.0) {
                    bedolgozott.add(String.valueOf(fn));
                }
            }
        } catch (Exception ex) {
            logger.log(Level.WARNING, "Dokumentum rendezés hiba", ex);
        }

        int cols = dm.getColumnCount();
        List<Object[]> munkasok = new ArrayList<>();
        List<Object[]> tobbiek = new ArrayList<>();
        for (int r = 0; r < rows; r++) {
            Object[] sor = new Object[cols];
            for (int c = 0; c < cols; c++) {
                sor[c] = dm.getValueAt(r, c);
            }
            String fajlNev = cols > 1 && sor[1] != null ? String.valueOf(sor[1]) : "";
            if (bedolgozott.contains(fajlNev)) {
                munkasok.add(sor);
            } else {
                tobbiek.add(sor);
            }
        }
        dokMunkavegzesDb = munkasok.size();

        for (int r = rows - 1; r >= 0; r--) {
            dm.removeRow(r);
        }
        int ssz = 1;
        for (Object[] sor : munkasok) {
            if (cols > 0) {
                sor[0] = ssz++;
            }
            dm.addRow(sor);
        }
        for (Object[] sor : tobbiek) {
            if (cols > 0) {
                sor[0] = ssz++;
            }
            dm.addRow(sor);
        }
        telepitDokRenderer();
    }

    /** A bedolgozott dokumentumokat halvány zöld háttérrel kiemelő renderer (egyszer települ). */
    private void telepitDokRenderer() {
        if (dokRendererKesz) {
            return;
        }
        dokRendererKesz = true;
        final java.awt.Color kiemeles = new java.awt.Color(213, 245, 220);
        javax.swing.table.DefaultTableCellRenderer rend = new javax.swing.table.DefaultTableCellRenderer() {
            @Override
            public Component getTableCellRendererComponent(JTable table, Object value,
                    boolean isSelected, boolean hasFocus, int row, int column) {
                Component c = super.getTableCellRendererComponent(table, value, isSelected, hasFocus, row, column);
                if (!isSelected) {
                    c.setBackground(row < dokMunkavegzesDb ? kiemeles : table.getBackground());
                }
                return c;
            }
        };
        for (int c = 0; c < DokTabla.getColumnCount(); c++) {
            DokTabla.getColumnModel().getColumn(c).setCellRenderer(rend);
        }
    }

    @SuppressWarnings("unchecked")
    // <editor-fold defaultstate="collapsed" desc="Generated Code">//GEN-BEGIN:initComponents
    private void initComponents() {

        jSeparator1 = new javax.swing.JSeparator();
        NapokScroll = new javax.swing.JScrollPane();
        NapokL = new javax.swing.JTable();
        jPanel1 = new javax.swing.JPanel();
        jLabel1 = new javax.swing.JLabel();
        jLabel2 = new javax.swing.JLabel();
        Nev = new javax.swing.JLabel();
        Cim = new javax.swing.JLabel();
        jLabel11 = new javax.swing.JLabel();
        tavolsag = new javax.swing.JLabel();
        jLabel14 = new javax.swing.JLabel();
        allapot = new javax.swing.JComboBox();
        jLabel15 = new javax.swing.JLabel();
        jLabel16 = new javax.swing.JLabel();
        jLabel17 = new javax.swing.JLabel();
        jLabel18 = new javax.swing.JLabel();
        jLabel19 = new javax.swing.JLabel();
        jLabel20 = new javax.swing.JLabel();
        jLabel21 = new javax.swing.JLabel();
        jLabel22 = new javax.swing.JLabel();
        jLabel23 = new javax.swing.JLabel();
        NapokSz = new javax.swing.JLabel();
        MegtettKm = new javax.swing.JLabel();
        Elkezdes = new javax.swing.JLabel();
        Befejezes = new javax.swing.JLabel();
        Uzemanyag = new javax.swing.JLabel();
        Emberek = new javax.swing.JLabel();
        Jarulekok = new javax.swing.JLabel();
        Anyag = new javax.swing.JLabel();
        OsszKolt = new javax.swing.JLabel();
        jLabel3 = new javax.swing.JLabel();
        jLabel4 = new javax.swing.JLabel();
        Bevetel = new javax.swing.JLabel();
        Profit = new javax.swing.JLabel();
        TablazatTart = new javax.swing.JComboBox();
        gomb2 = new javax.swing.JButton();
        aktivraVissza = new javax.swing.JButton();
        DokScroll = new javax.swing.JScrollPane();
        DokTabla = new javax.swing.JTable();
        AnyagScroll = new javax.swing.JScrollPane();
        AnyagTabla = new javax.swing.JTable();
        KivalasBtn = new javax.swing.JLabel();
        BezarBtn = new javax.swing.JLabel();
        Alaprajz = new javax.swing.JButton();
        ParameterekScroll = new javax.swing.JScrollPane();
        Parameterek = new javax.swing.JTable();
        KoltsegvetesScroll = new javax.swing.JScrollPane();
        osszefuzes = new javax.swing.JCheckBox();

        setClosable(true);
        setIconifiable(true);
        setMaximizable(true);
        setResizable(true);
        setName("MunkaAdatlap"); // NOI18N
        addMouseListener(new java.awt.event.MouseAdapter() {
            public void mouseClicked(java.awt.event.MouseEvent evt) {
                formMouseClicked(evt);
            }
        });

        NapokL.setModel(new javax.swing.table.DefaultTableModel(
            new Object [][] {

            },
            new String [] {
                "Dátum", "Emberek száma", "Órák száma", "Emberek fiz.", "Használt autó"
            }
        ) {
            boolean[] canEdit = new boolean [] {
                false, false, false, false, false
            };

            public boolean isCellEditable(int rowIndex, int columnIndex) {
                return canEdit [columnIndex];
            }
        });
        NapokL.setRowHeight(25);
        NapokScroll.setViewportView(NapokL);

        jLabel1.setText("Név:");

        jLabel2.setText("Cím:");

        Nev.setText("jLabel10");

        Cim.setText("jLabel10");

        jLabel11.setText("Távolság:");

        tavolsag.setText("jLabel13");

        jLabel14.setText("Munka fázisa:");

        allapot.setModel(new javax.swing.DefaultComboBoxModel(new String[] { "Árajánlatra vár", "Árajánlat elküldve", "Folyamatban", "Befejezve, kifizetetlen", "Befejezve, kifizetett", "Archív" }));
        allapot.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                allapotActionPerformed(evt);
            }
        });

        jLabel15.setText("Itt dolgozott napok száma:");

        jLabel16.setText("Munka elkezdése:");

        jLabel17.setText("Munka befejezése:");

        jLabel18.setText("Összes megtett km:");

        jLabel19.setText("Üzemanyag költség:");

        jLabel20.setText("Emberek fizetése:");

        jLabel21.setText("Anyag költség:");

        jLabel22.setText("Költség összesen:");

        jLabel23.setText("Járulékos költség:");

        NapokSz.setText("jLabel3");

        MegtettKm.setText("jLabel4");

        Elkezdes.setText("jLabel5");

        Befejezes.setText("jLabel6");

        Uzemanyag.setText("jLabel3");

        Emberek.setText("jLabel4");

        Jarulekok.setText("jLabel5");

        Anyag.setText("jLabel6");

        OsszKolt.setText("jLabel7");

        jLabel3.setFont(new java.awt.Font("Tahoma", 1, 11)); // NOI18N
        jLabel3.setText("Bevétel:");

        jLabel4.setFont(new java.awt.Font("Tahoma", 1, 11)); // NOI18N
        jLabel4.setText("Profit:");

        Bevetel.setText("jLabel5");

        Profit.setText("jLabel5");

        javax.swing.GroupLayout jPanel1Layout = new javax.swing.GroupLayout(jPanel1);
        jPanel1.setLayout(jPanel1Layout);
        jPanel1Layout.setHorizontalGroup(
            jPanel1Layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(jPanel1Layout.createSequentialGroup()
                .addContainerGap()
                .addGroup(jPanel1Layout.createParallelGroup(javax.swing.GroupLayout.Alignment.TRAILING)
                    .addComponent(jLabel14)
                    .addComponent(jLabel11)
                    .addComponent(jLabel2)
                    .addComponent(jLabel1))
                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.UNRELATED)
                .addGroup(jPanel1Layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                    .addComponent(tavolsag)
                    .addGroup(jPanel1Layout.createSequentialGroup()
                        .addComponent(allapot, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE)
                        .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                        .addComponent(aktivraVissza))
                    .addComponent(Nev)
                    .addComponent(Cim))
                .addGap(18, 18, 18)
                .addGroup(jPanel1Layout.createParallelGroup(javax.swing.GroupLayout.Alignment.TRAILING)
                    .addComponent(jLabel15)
                    .addComponent(jLabel16)
                    .addComponent(jLabel17)
                    .addComponent(jLabel18))
                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                .addGroup(jPanel1Layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                    .addComponent(NapokSz)
                    .addComponent(MegtettKm)
                    .addComponent(Elkezdes)
                    .addComponent(Befejezes))
                .addGap(18, 18, 18)
                .addGroup(jPanel1Layout.createParallelGroup(javax.swing.GroupLayout.Alignment.TRAILING)
                    .addComponent(jLabel19)
                    .addComponent(jLabel20)
                    .addComponent(jLabel21)
                    .addComponent(jLabel23))
                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                .addGroup(jPanel1Layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                    .addGroup(jPanel1Layout.createSequentialGroup()
                        .addComponent(Uzemanyag)
                        .addGap(18, 18, 18)
                        .addComponent(jLabel22)
                        .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                        .addComponent(OsszKolt))
                    .addComponent(Anyag)
                    .addGroup(jPanel1Layout.createSequentialGroup()
                        .addGroup(jPanel1Layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                            .addComponent(Emberek)
                            .addComponent(Jarulekok))
                        .addGap(63, 63, 63)
                        .addGroup(jPanel1Layout.createParallelGroup(javax.swing.GroupLayout.Alignment.TRAILING)
                            .addComponent(jLabel3)
                            .addComponent(jLabel4))
                        .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                        .addGroup(jPanel1Layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                            .addComponent(Profit)
                            .addComponent(Bevetel))))
                .addContainerGap(156, Short.MAX_VALUE))
        );
        jPanel1Layout.setVerticalGroup(
            jPanel1Layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(jPanel1Layout.createSequentialGroup()
                .addContainerGap()
                .addGroup(jPanel1Layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                    .addGroup(jPanel1Layout.createSequentialGroup()
                        .addGroup(jPanel1Layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                            .addGroup(jPanel1Layout.createSequentialGroup()
                                .addGroup(jPanel1Layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                                    .addGroup(jPanel1Layout.createParallelGroup(javax.swing.GroupLayout.Alignment.BASELINE)
                                        .addComponent(jLabel22, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE)
                                        .addComponent(OsszKolt))
                                    .addGroup(jPanel1Layout.createParallelGroup(javax.swing.GroupLayout.Alignment.BASELINE)
                                        .addComponent(jLabel19)
                                        .addComponent(Uzemanyag)))
                                .addGap(8, 8, 8)
                                .addGroup(jPanel1Layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                                    .addGroup(jPanel1Layout.createSequentialGroup()
                                        .addGroup(jPanel1Layout.createParallelGroup(javax.swing.GroupLayout.Alignment.BASELINE)
                                            .addComponent(jLabel20)
                                            .addComponent(Emberek))
                                        .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                                        .addGroup(jPanel1Layout.createParallelGroup(javax.swing.GroupLayout.Alignment.BASELINE)
                                            .addComponent(jLabel23)
                                            .addComponent(Jarulekok)))
                                    .addGroup(jPanel1Layout.createSequentialGroup()
                                        .addGroup(jPanel1Layout.createParallelGroup(javax.swing.GroupLayout.Alignment.BASELINE)
                                            .addComponent(jLabel3)
                                            .addComponent(Bevetel))
                                        .addGap(8, 8, 8)
                                        .addGroup(jPanel1Layout.createParallelGroup(javax.swing.GroupLayout.Alignment.BASELINE)
                                            .addComponent(jLabel4)
                                            .addComponent(Profit))))
                                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                                .addGroup(jPanel1Layout.createParallelGroup(javax.swing.GroupLayout.Alignment.BASELINE)
                                    .addComponent(jLabel21)
                                    .addComponent(Anyag)))
                            .addGroup(jPanel1Layout.createSequentialGroup()
                                .addGroup(jPanel1Layout.createParallelGroup(javax.swing.GroupLayout.Alignment.BASELINE)
                                    .addComponent(jLabel15)
                                    .addComponent(NapokSz))
                                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                                .addGroup(jPanel1Layout.createParallelGroup(javax.swing.GroupLayout.Alignment.BASELINE)
                                    .addComponent(jLabel18)
                                    .addComponent(MegtettKm))
                                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                                .addGroup(jPanel1Layout.createParallelGroup(javax.swing.GroupLayout.Alignment.BASELINE)
                                    .addComponent(jLabel16)
                                    .addComponent(Elkezdes))
                                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                                .addGroup(jPanel1Layout.createParallelGroup(javax.swing.GroupLayout.Alignment.BASELINE)
                                    .addComponent(jLabel17)
                                    .addComponent(Befejezes))))
                        .addContainerGap(javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE))
                    .addGroup(jPanel1Layout.createSequentialGroup()
                        .addGroup(jPanel1Layout.createParallelGroup(javax.swing.GroupLayout.Alignment.BASELINE)
                            .addComponent(Nev)
                            .addComponent(jLabel1))
                        .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                        .addGroup(jPanel1Layout.createParallelGroup(javax.swing.GroupLayout.Alignment.BASELINE)
                            .addComponent(Cim)
                            .addComponent(jLabel2))
                        .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                        .addGroup(jPanel1Layout.createParallelGroup(javax.swing.GroupLayout.Alignment.BASELINE)
                            .addComponent(jLabel11)
                            .addComponent(tavolsag))
                        .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                        .addGroup(jPanel1Layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING, false)
                            .addComponent(allapot)
                            .addComponent(aktivraVissza)
                            .addComponent(jLabel14, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE))
                        .addContainerGap(23, Short.MAX_VALUE))))
        );

        TablazatTart.setModel(new javax.swing.DefaultComboBoxModel(new String[] { "Itt dolgozott napok", "Dokumentumok", "Anyag szállítás", "Munka történet", "Anyag/költségvetés kalk." }));
        TablazatTart.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                TablazatTartActionPerformed(evt);
            }
        });
        tablazatNezetValaszto = new MunkaAdatlapNezetValaszto(TablazatTart);
        TablazatTart.setVisible(false);

        aktivraVissza.setText("Aktívra visszaállítás");
        aktivraVissza.setVisible(false);
        aktivraVissza.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                aktivraVisszaallit();
            }
        });

        gomb2.setIcon(new javax.swing.ImageIcon(getClass().getResource("/Kepek/03.png"))); // NOI18N
        gomb2.setText("Új nap");
        gomb2.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                gomb2ActionPerformed(evt);
            }
        });

        DokTabla.setModel(new javax.swing.table.DefaultTableModel(
            new Object [][] {

            },
            new String [] {
                "Ssz.", "Fájl neve", "Mappa elérhetőség", "Dok. típus"
            }
        ) {
            boolean[] canEdit = new boolean [] {
                false, false, false, true
            };

            public boolean isCellEditable(int rowIndex, int columnIndex) {
                return canEdit [columnIndex];
            }
        });
        DokTabla.setRowHeight(25);
        DokTabla.addMouseListener(new java.awt.event.MouseAdapter() {
            public void mouseClicked(java.awt.event.MouseEvent evt) {
                DokTablaMouseClicked(evt);
            }
        });
        DokScroll.setViewportView(DokTabla);

        AnyagTabla.setModel(new javax.swing.table.DefaultTableModel(
            new Object [][] {

            },
            new String [] {
                "Ssz.", "Termékek száma", "Hozzáadott dátum"
            }
        ) {
            boolean[] canEdit = new boolean [] {
                false, false, false
            };

            public boolean isCellEditable(int rowIndex, int columnIndex) {
                return canEdit [columnIndex];
            }
        });
        AnyagTabla.setRowHeight(25);
        AnyagTabla.addMouseListener(new java.awt.event.MouseAdapter() {
            public void mouseClicked(java.awt.event.MouseEvent evt) {
                AnyagTablaMouseClicked(evt);
            }
        });
        AnyagScroll.setViewportView(AnyagTabla);

        KivalasBtn.setIcon(new javax.swing.ImageIcon(getClass().getResource("/Kepek/kival.png"))); // NOI18N
        KivalasBtn.setName("Kiválás"); // NOI18N
        KivalasBtn.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        KivalasBtn.addMouseListener(new java.awt.event.MouseAdapter() {
            public void mouseClicked(java.awt.event.MouseEvent evt) {
                KivalasBtnMouseClicked(evt);
            }
        });

        BezarBtn.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        BezarBtn.setIcon(new javax.swing.ImageIcon(getClass().getResource("/Kepek/bezaro.png"))); // NOI18N
        BezarBtn.addMouseListener(new java.awt.event.MouseAdapter() {
            public void mouseClicked(java.awt.event.MouseEvent evt) {
                BezarBtnMouseClicked(evt);
            }
        });

        Alaprajz.setIcon(new javax.swing.ImageIcon(getClass().getResource("/Kepek/szerk.png"))); // NOI18N
        Alaprajz.setText("Alaprajz");
        Alaprajz.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                AlaprajzActionPerformed(evt);
            }
        });

        Parameterek.setModel(new javax.swing.table.DefaultTableModel(
            new Object [][] {
                {"Alapterület(nettó)", null, "nm", "alapterulet"},
                {"Alaptest szélessége", null, "cm", "alaptest_szelesseg"},
                {"Alaptest mélysége", null, "cm", "alaptest_melyseg"},
                {"Alaptest - fővas mérete", null, "mm", "alaptest_fovas_meret"},
                {"Alaptest - kengyel vas mérete", null, "mm", "alaptest_kengyel_meret"},
                {"Alaptest - kengyel távolság", null, "cm", "alaptest_kengyel_tav"},
                {"Zsalukő sormagasság", null, "sor", "zsaluko_magassag"},
                {"Födém anyaga", null, "", "fodem_anyag"},
                {"Födém magassága (beton esetén)", null, "cm", "fodem_magassag"},
                {"Tetőszerkezet", null, "", "teto_szerkezet"},
                {"Koszorú - fővas mérete", null, "mm", "koszoru_fovas_meret"},
                {"Koszorú - kengyel vas mérete", null, "mm", "koszoru_kengyel_meret"},
                {"Koszorú - kengyel távolsága", null, "cm", "koszoru_kengyel_tav"},
                {"Redőny típusa", null, null, "redony"},
                {"Lépésálló szigetelés mérete", null, "cm", "lepesallo_meret"},
                {"Villany közmű a háztól", null, "m", "villany_kozmu"},
                {"Víz + csatorna közmű a háztól", null, "m", "viz_csatorna_kozmu"},
                {"Riasztó", null, null, "riaszto"},
                {"Nyílászárók típusa", null, null, "nyilaszarok"},
                {"Homlokzati szigetelés mérete", null, "cm", "homlokzati_szigeteles"},
                {"Lábazati szigetelés mérete", null, "cm", "labazati_szigeteles"},
                {"Gázkazán típusa", null, "", "kazan"},
                {"Hőleadó típusa", null, null, "holeado"},
                {"Födém szigetelés mérete", null, "cm", "fodem_szigeteles"},
                {"Klíma száma", null, "db", "klima"}
            },
            new String [] {
                "Paraméter", "Mennyiség", "Egység", "Mysql oszlop neve"
            }
        ) {
            boolean[] canEdit = new boolean [] {
                false, true, false, true
            };

            public boolean isCellEditable(int rowIndex, int columnIndex) {
                return canEdit [columnIndex];
            }
        });
        Parameterek.setRowHeight(25);
        Parameterek.addMouseListener(new java.awt.event.MouseAdapter() {
            public void mouseClicked(java.awt.event.MouseEvent evt) {
                ParameterekMouseClicked(evt);
            }
        });
        ParameterekScroll.setViewportView(Parameterek);

        osszefuzes.setSelected(true);
        osszefuzes.setText("Azonos típusú tételek összefűzése");
        osszefuzes.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                osszefuzesActionPerformed(evt);
            }
        });

        javax.swing.GroupLayout layout = new javax.swing.GroupLayout(getContentPane());
        getContentPane().setLayout(layout);
        layout.setHorizontalGroup(
            layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(layout.createSequentialGroup()
                .addContainerGap()
                .addGroup(layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                    .addComponent(KoltsegvetesScroll)
                    .addGroup(layout.createSequentialGroup()
                        .addGroup(layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                            .addComponent(jSeparator1)
                            .addGroup(layout.createSequentialGroup()
                                .addComponent(jPanel1, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE)
                                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                                .addComponent(BezarBtn)
                                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                                .addComponent(KivalasBtn))
                            .addGroup(layout.createSequentialGroup()
                                    .addGroup(layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                                    .addGroup(layout.createSequentialGroup()
                                        .addComponent(gomb2)
                                        .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                                        .addComponent(Alaprajz))
                                    .addGroup(layout.createSequentialGroup()
                                        .addComponent(tablazatNezetValaszto, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE)
                                        .addGap(18, 18, 18)
                                        .addComponent(osszefuzes)))
                                .addGap(0, 0, Short.MAX_VALUE)))
                        .addContainerGap())
                    .addComponent(ParameterekScroll, javax.swing.GroupLayout.Alignment.TRAILING)
                    .addComponent(AnyagScroll)
                    .addComponent(DokScroll)
                    .addComponent(ajanlatPanel)
                    .addComponent(NapokScroll)))
        );
        layout.setVerticalGroup(
            layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(layout.createSequentialGroup()
                .addGroup(layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                    .addComponent(jPanel1, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE)
                    .addGroup(layout.createSequentialGroup()
                        .addContainerGap()
                        .addGroup(layout.createParallelGroup(javax.swing.GroupLayout.Alignment.BASELINE)
                            .addComponent(KivalasBtn)
                            .addComponent(BezarBtn))))
                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                .addGroup(layout.createParallelGroup(javax.swing.GroupLayout.Alignment.BASELINE)
                    .addComponent(gomb2)
                    .addComponent(Alaprajz))
                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                .addComponent(jSeparator1, javax.swing.GroupLayout.PREFERRED_SIZE, 10, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                .addGroup(layout.createParallelGroup(javax.swing.GroupLayout.Alignment.BASELINE)
                    .addComponent(tablazatNezetValaszto, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE)
                    .addComponent(osszefuzes))
                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                .addComponent(NapokScroll, javax.swing.GroupLayout.PREFERRED_SIZE, 235, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                .addComponent(ajanlatPanel, javax.swing.GroupLayout.PREFERRED_SIZE, 235, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                .addComponent(DokScroll, javax.swing.GroupLayout.DEFAULT_SIZE, 229, Short.MAX_VALUE)
                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                .addComponent(AnyagScroll, javax.swing.GroupLayout.PREFERRED_SIZE, 594, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                .addComponent(ParameterekScroll, javax.swing.GroupLayout.DEFAULT_SIZE, 20, Short.MAX_VALUE)
                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                .addComponent(KoltsegvetesScroll, javax.swing.GroupLayout.PREFERRED_SIZE, 383, javax.swing.GroupLayout.PREFERRED_SIZE))
        );

        pack();
    }// </editor-fold>//GEN-END:initComponents

    private void allapotActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_allapotActionPerformed
        if(AllapotM == 0) {
            TorlesBelso Kerdes = new TorlesBelso(FoAblak, Nev.getText() + " /" + Cim.getText() + "/", 7, this);
            Kerdes.show();
        }
        else {
            AllapotM = 0;
        }
        AllapotGombok();
    }//GEN-LAST:event_allapotActionPerformed

    private void gomb2ActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_gomb2ActionPerformed
        UjNapiBejegyzes UjNapiBejegyzes = new UjNapiBejegyzes(FoAblak,MunkaId);
        UjNapiBejegyzes.show();
    }//GEN-LAST:event_gomb2ActionPerformed

    private void TablazatTartActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_TablazatTartActionPerformed
        Object valasztott = TablazatTart.getSelectedItem();
        if (valasztott != null && "Ajánlatok".equals(valasztott.toString())) {
            TablakRejt();
            ajanlatPanel.setVisible(true);
            ajanlatListaFrissit();
            repaint();
            revalidate();
            return;
        }
        if(TablazatTart.getSelectedIndex() == 0) {
            TablakRejt();
            NapokScroll.setVisible(true);
        }
        else if(TablazatTart.getSelectedIndex() == 1) {
            if(FoAblak.one_drive.equals("Nincs")) {
                FoAblak.Informacio("Nincs hozzárendelt google drive a programhoz, ez a funkció így nem érhető el!");
            }
            else {
                TablakRejt();
                DokScroll.setVisible(true);
                //MappaEll();
                DefaultTableModel dm = (DefaultTableModel) DokTabla.getModel();
                for (int i = dm.getRowCount() - 1; i >= 0; i--) {
                    dm.removeRow(i);
                }
                DokBetolt("");
                fajlok_szama = 0;
                DokRendezMunkavegzesAlapjan();
            }
        }
        else if(TablazatTart.getSelectedIndex() == 2) {
            TablakRejt();
            AnyagScroll.setVisible(true);
        }
        else if(TablazatTart.getSelectedIndex() == 4) {
            TablakRejt();
            Koltsegvetes();
            KoltsegvetesScroll.setVisible(true);
            osszefuzes.setVisible(true);
        }
        else if(valasztott != null && "Ház paraméterei".equals(valasztott.toString())) {
            TablakRejt();
            ParameterekScroll.setVisible(true);
        }
        repaint();
        revalidate();
    }//GEN-LAST:event_TablazatTartActionPerformed

    private void DokTablaMouseClicked(java.awt.event.MouseEvent evt) {//GEN-FIRST:event_DokTablaMouseClicked
        if(evt.getClickCount() == 2) {
            try {
                String eleres = DokTabla.getValueAt(DokTabla.getSelectedRow(), 2).toString();
                File fajl = new File(eleres);
                String fajlNev = fajl.getName(); // Fájl neve elérési út nélkül

                // Ellenőrizzük, hogy van-e kiterjesztés
                String kiterjesztes = "";
                int utolsoPont = fajlNev.lastIndexOf('.');
                if (utolsoPont > 0 && utolsoPont < fajlNev.length() - 1) {
                    kiterjesztes = fajlNev.substring(utolsoPont + 1); // A pont utáni rész
                }
                if (kiterjesztes.toLowerCase().equals("pdf") || kiterjesztes.toLowerCase().equals("png")) {
                    if(FoAblak.mysql.LekerSzam("rajzok", "WHERE munkaid='"+MunkaId+"' AND fajl_nev='"+DokTabla.getValueAt(DokTabla.getSelectedRow(), 1) +"'") == 0) {
                        FoAblak.mysql.UjAlaprajz(MunkaId, "alaprajz", DokTabla.getValueAt(DokTabla.getSelectedRow(), 1).toString());
                    }
                    String Rajzid = FoAblak.mysql.Leker("rajzok", "id", "WHERE munkaid='"+MunkaId+"' AND fajl_nev='"+DokTabla.getValueAt(DokTabla.getSelectedRow(), 1) +"'"); //Itt kell szűkíteni a típusra később
                    MegnyitRajzotBetoltesJelzessel(eleres, Rajzid);
                    
                }
                else {
                    Desktop.getDesktop().open(fajl);
                }
            } catch (IOException ex) {
                Logger.getLogger(MunkaAdatlap.class.getName()).log(Level.SEVERE, null, ex);
            }
        }
    }//GEN-LAST:event_DokTablaMouseClicked

    private void MegnyitRajzotBetoltesJelzessel(String eleres, String rajzid) {
        FoAblak.MutatBetoltesUzenet("Tervrajz betöltése folyamatban...");
        final String[] megnyitottKepUtvonal = new String[1];
        new SwingWorker<ImageIcon, Void>() {
            @Override
            protected ImageIcon doInBackground() {
                String veglegesEleres = eleres;
                logger.info(veglegesEleres);
                if (getExtension(veglegesEleres).toLowerCase().equals("pdf")) {
                    veglegesEleres = PDFKeppe(veglegesEleres);
                }
                megnyitottKepUtvonal[0] = veglegesEleres != null ? veglegesEleres : "";
                try {
                    BufferedImage image = ImageIO.read(new File(veglegesEleres));
                    if (image == null) {
                        throw new IOException("A kép beolvasása null eredményt adott: " + veglegesEleres);
                    }
                    return new ImageIcon(image);
                } catch (IOException ex) {
                    logger.log(Level.SEVERE, "A rajzkép betöltése sikertelen: " + veglegesEleres, ex);
                    return null;
                }
            }

            @Override
            protected void done() {
                try {
                    ImageIcon icon = get();
                    if (icon == null) {
                        return;
                    }
                    Tervezo RajzOlvaso = new Tervezo(FoAblak, icon, MunkaId, rajzid, megnyitottKepUtvonal[0]);
                    ((TervRajz) RajzOlvaso.TervRajzLabel).hosszusag = Funkciok.SzovegSzamma(FoAblak.mysql.Leker("rajzok", "ikon_meret", "WHERE id='"+rajzid+"'"));
                    ((TervRajz) RajzOlvaso.TervRajzLabel).szelesseg = Funkciok.SzovegSzamma(FoAblak.mysql.Leker("rajzok", "ikon_meret", "WHERE id='"+rajzid+"'"));
                    RajzOlvaso.show();
                    RajzOlvaso.OlvasTipus = 0;
                } catch (InterruptedException | ExecutionException ex) {
                    Logger.getLogger(MunkaAdatlap.class.getName()).log(Level.SEVERE, null, ex);
                } finally {
                    FoAblak.ElrejtBetoltesUzenet();
                }
            }
        }.execute();
    }

    private void AnyagTablaMouseClicked(java.awt.event.MouseEvent evt) {//GEN-FIRST:event_AnyagTablaMouseClicked
        if(evt.getClickCount() == 2) {
            if(AnyagTabla.getValueAt(AnyagTabla.getSelectedRow(), 0).toString().split("Visszahozás").length > 1) {
                new AnyagVisszaPDF(FoAblak,AnyagTabla.getValueAt(AnyagTabla.getSelectedRow(), 0).toString().split("/")[1]);
            }
            else {
                new AnyagKiPDF(FoAblak,AnyagTabla.getValueAt(AnyagTabla.getSelectedRow(), 0).toString().split("/")[1]);
            }
        }
    }//GEN-LAST:event_AnyagTablaMouseClicked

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

    private void formMouseClicked(java.awt.event.MouseEvent evt) {//GEN-FIRST:event_formMouseClicked
        // TODO add your handling code here:
    }//GEN-LAST:event_formMouseClicked

    public static String getExtension(String filename) {
        if (filename == null) {
            return null;
        }
        int extensionPos = filename.lastIndexOf('.');
        int lastUnixPos = filename.lastIndexOf('/');
        int lastWindowsPos = filename.lastIndexOf('\\');
        int lastSeparator = Math.max(lastUnixPos, lastWindowsPos);

        int index = lastSeparator > extensionPos ? -1 : extensionPos;
        if (index == -1) {
            return "";
        } else {
            return filename.substring(index + 1);
        }
    }
    
     public String PDFKeppe(String eleres) {
    String sourceDir = eleres; // Pdf fájl elérési útvonala
    String destinationDir = FoAblak.one_drive + "Temp\\PDFKeppe\\"; // A képek célmappája
    String fileName = null;

    File sourceFile = new File(sourceDir);
    File destinationFile = new File(destinationDir);
    if (!destinationFile.exists()) {
        destinationFile.mkdir(); // Célmappa létrehozása, ha nem létezik
        logger.info("Folder Created -> " + destinationFile.getAbsolutePath());
    }

    if (sourceFile.exists()) {
        try {
            logger.info("Images copied to Folder: " + destinationFile.getName());
            String baseName = sourceFile.getName().replaceAll("[^a-zA-Z0-9._-]", "_");
            long unique = System.nanoTime();

            // PDF betöltése
            PDDocument document = Loader.loadPDF(sourceFile);

            // PDF oldalak renderelése képként
            PDFRenderer pdfRenderer = new PDFRenderer(document);
            for (int page = 0; page < document.getNumberOfPages(); page++) {
                BufferedImage bim = pdfRenderer.renderImageWithDPI(page, 250, ImageType.ARGB); // 300 DPI minőség

                // Kép mentése
                fileName = destinationDir + baseName + "_" + unique + "_page_" + (page + 1) + ".png";
                ImageIO.write(bim, "png", new File(fileName));
                logger.info("Image Created -> " + fileName);
            }

            document.close(); // Dokumentum bezárása
        } catch (IOException e) {
            System.err.println("Error occurred: " + e.getMessage());
        }
    } else {
        System.err.println("File not found -> " + sourceFile.getAbsolutePath());
    }

    return fileName; // Visszaadja a képek mappáját
}
    
    private void AlaprajzActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_AlaprajzActionPerformed
        try {
            if(FoAblak.mysql.LekerSzam("rajzok", "WHERE munkaid='"+MunkaId+"'") == 0) {
                RajzKivalaszt RajzKivalasztas = new RajzKivalaszt(FoAblak,2,MunkaId);  
                RajzKivalasztas.setSelected(true);
                RajzKivalasztas.show();
            }
            else {
                String alaprajzRelativ = FoAblak.mysql.Leker("rajzok", "alaprajz", "WHERE munkaid='"+MunkaId+"'");
                String eleres = keresDokFajlUtvonal(alaprajzRelativ);
                if (eleres == null || eleres.isEmpty()) {
                    eleres = oneDriveAlapUtvonal() + alaprajzRelativ;
                }
                String Rajzid = FoAblak.mysql.Leker("rajzok", "id", "WHERE munkaid='"+MunkaId+"'"); //Itt kell szűkíteni a típusra később
                MegnyitRajzotBetoltesJelzessel(eleres, Rajzid);
            }
            
            
        } catch (PropertyVetoException ex) {
            Logger.getLogger(RajzKivalaszt.class.getName()).log(Level.SEVERE, null, ex);
        }
        
    }//GEN-LAST:event_AlaprajzActionPerformed

    private void ParameterekMouseClicked(java.awt.event.MouseEvent evt) {//GEN-FIRST:event_ParameterekMouseClicked
        // TODO add your handling code here:
    }//GEN-LAST:event_ParameterekMouseClicked

    private void osszefuzesActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_osszefuzesActionPerformed
        Koltsegvetes();
    }//GEN-LAST:event_osszefuzesActionPerformed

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
    private javax.swing.JButton Alaprajz;
    public javax.swing.JLabel Anyag;
    private javax.swing.JScrollPane AnyagScroll;
    public javax.swing.JTable AnyagTabla;
    public javax.swing.JLabel Befejezes;
    public javax.swing.JLabel Bevetel;
    private javax.swing.JLabel BezarBtn;
    public javax.swing.JLabel Cim;
    private javax.swing.JScrollPane DokScroll;
    public javax.swing.JTable DokTabla;
    public javax.swing.JLabel Elkezdes;
    public javax.swing.JLabel Emberek;
    public javax.swing.JLabel Jarulekok;
    private javax.swing.JLabel KivalasBtn;
    private javax.swing.JScrollPane KoltsegvetesScroll;
    public javax.swing.JLabel MegtettKm;
    public javax.swing.JTable NapokL;
    private javax.swing.JScrollPane NapokScroll;
    public javax.swing.JLabel NapokSz;
    public javax.swing.JLabel Nev;
    public javax.swing.JLabel OsszKolt;
    public javax.swing.JTable Parameterek;
    private javax.swing.JScrollPane ParameterekScroll;
    public javax.swing.JLabel Profit;
    private javax.swing.JComboBox TablazatTart;
    private MunkaAdatlapNezetValaszto tablazatNezetValaszto;
    public javax.swing.JLabel Uzemanyag;
    public javax.swing.JComboBox allapot;
    private javax.swing.JButton aktivraVissza;
    private javax.swing.JButton gomb2;
    private javax.swing.JLabel jLabel1;
    private javax.swing.JLabel jLabel11;
    private javax.swing.JLabel jLabel14;
    private javax.swing.JLabel jLabel15;
    private javax.swing.JLabel jLabel16;
    private javax.swing.JLabel jLabel17;
    private javax.swing.JLabel jLabel18;
    private javax.swing.JLabel jLabel19;
    private javax.swing.JLabel jLabel2;
    private javax.swing.JLabel jLabel20;
    private javax.swing.JLabel jLabel21;
    private javax.swing.JLabel jLabel22;
    private javax.swing.JLabel jLabel23;
    private javax.swing.JLabel jLabel3;
    private javax.swing.JLabel jLabel4;
    private javax.swing.JPanel jPanel1;
    private javax.swing.JSeparator jSeparator1;
    private javax.swing.JCheckBox osszefuzes;
    public javax.swing.JLabel tavolsag;
    // End of variables declaration//GEN-END:variables

    private void TablakRejt() {
        DokScroll.setVisible(false);
        NapokScroll.setVisible(false);
        AnyagScroll.setVisible(false);
        ParameterekScroll.setVisible(false);
        KoltsegvetesScroll.setVisible(false);
        ajanlatPanel.setVisible(false);
        osszefuzes.setVisible(false);
    }

    private void ajanlatNezetEpites() {
        ajanlatTabla = new JTable(ajanlatModel);
        ajanlatTabla.setRowHeight(25);
        ajanlatTabla.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        ajanlatTabla.setAutoCreateRowSorter(false);
        ajanlatTabla.addMouseListener(new java.awt.event.MouseAdapter() {
            @Override
            public void mouseClicked(java.awt.event.MouseEvent evt) {
                if (evt.getClickCount() == 2) {
                    ajanlatMegnyit();
                }
            }
        });
        JButton megnyit = new JButton("Megnyitás");
        megnyit.addActionListener(e -> ajanlatMegnyit());
        JButton torol = new JButton("Törlés");
        torol.addActionListener(e -> ajanlatTorol());
        JPanel gombok = new JPanel(new FlowLayout(FlowLayout.LEFT, 6, 4));
        gombok.setOpaque(false);
        gombok.add(megnyit);
        gombok.add(torol);
        ajanlatPanel.setOpaque(false);
        ajanlatPanel.add(new JScrollPane(ajanlatTabla), BorderLayout.CENTER);
        ajanlatPanel.add(gombok, BorderLayout.SOUTH);
    }

    /** Másik ablak törlése után a munka ajánlatlistája újraolvasódik. */
    public void AblakFrissit() {
        if (ajanlatPanel.isVisible()) {
            ajanlatListaFrissit();
        }
    }

    private void ajanlatListaFrissit() {
        ajanlatSorok.clear();
        ajanlatModel.setRowCount(0);
        int munkaId;
        try {
            munkaId = Integer.parseInt(MunkaId.trim());
        } catch (NumberFormatException ex) {
            return;
        }
        if (munkaId <= 0 || FoAblak == null || FoAblak.mysql == null) {
            return;
        }
        try {
            List<GipszArajanlat> lista = new GipszTarolo(FoAblak.mysql).fejekMunkahoz(munkaId);
            for (GipszArajanlat fej : lista) {
                if (fej == null) {
                    continue;
                }
                ajanlatSorok.add(fej);
                ajanlatModel.addRow(new Object[]{
                    fej.dokumentumCim(),
                    fej.nev == null ? "" : fej.nev,
                    fej.datum == null ? "" : fej.datum.toString(),
                    fej.megrendelo == null ? "" : fej.megrendelo
                });
            }
        } catch (RuntimeException ex) {
            JOptionPane.showMessageDialog(this, "Az ajánlatok betöltése sikertelen: " + ex.getMessage(),
                    "Ajánlatok", JOptionPane.ERROR_MESSAGE);
        }
    }

    private GipszArajanlat kivalasztottAjanlat() {
        if (ajanlatTabla == null) {
            return null;
        }
        int sor = ajanlatTabla.getSelectedRow();
        if (sor < 0) {
            JOptionPane.showMessageDialog(this, "Válasszon egy ajánlatot.", "Ajánlatok", JOptionPane.INFORMATION_MESSAGE);
            return null;
        }
        int modell = ajanlatTabla.convertRowIndexToModel(sor);
        if (modell < 0 || modell >= ajanlatSorok.size()) {
            return null;
        }
        return ajanlatSorok.get(modell);
    }

    private void ajanlatMegnyit() {
        GipszArajanlat fej = kivalasztottAjanlat();
        if (fej == null || fej.id <= 0) {
            return;
        }
        GipszArajanlatAblak.megnyitMentett(FoAblak, fej.id);
    }

    private void ajanlatTorol() {
        GipszArajanlat fej = kivalasztottAjanlat();
        if (fej == null || fej.id <= 0) {
            return;
        }
        String nev = fej.nev == null || fej.nev.isBlank() ? fej.dokumentumCim() : fej.nev.trim();
        int valasz = JOptionPane.showOptionDialog(this, "Törli ezt az ajánlatot?\n" + nev, "Törlés",
                JOptionPane.YES_NO_OPTION, JOptionPane.QUESTION_MESSAGE, null,
                new Object[]{"Igen", "Nem"}, "Nem");
        if (valasz != JOptionPane.YES_OPTION) {
            return;
        }
        try {
            new GipszTarolo(FoAblak.mysql).torolArajanlat(fej.id);
        } catch (RuntimeException ex) {
            JOptionPane.showMessageDialog(this, "A törlés sikertelen: " + ex.getMessage(),
                    "Törlés", JOptionPane.ERROR_MESSAGE);
            return;
        }
        GipszArajanlatAblak.jelolTorolt(FoAblak, fej.id);
        ajanlatListaFrissit();
        if (FoAblak != null) {
            FoAblak.AblakFrissit("GipszArajanlatAblak");
        }
    }
}
class CustomTreeTableModel extends AbstractTreeTableModel {

    private final String[] columnNames = {"Termék/szolg. neve", "M. egység", "Mennyiség", "Egységár (nettó)", "Összesen (nettó)"};

    public CustomTreeTableModel(TreeNode root) {
        super(root);
    }

    @Override
    public int getColumnCount() {
        return columnNames.length;
    }

    @Override
    public String getColumnName(int column) {
        return columnNames[column];
    }

    @Override
    public Object getValueAt(Object node, int column) {
        DefaultMutableTreeNode treeNode = (DefaultMutableTreeNode) node;
        Sor Adatok = (Sor) treeNode.getUserObject();
        switch (column) {
            case 0:
                return Adatok.NevLeker(); // Feladat neve
            case 1:
                return Adatok.Ertek(); // Készültség (random érték)
            case 2:
                return Adatok.Ertek2(); // Határidő (példa)
            case 3:
                return Adatok.Ertek3(); // Határidő (példa)
            case 4:
                return Adatok.Ertek4(); // Határidő (példa)
            default:
                return null;
        }
    }

    @Override
    public Object getChild(Object parent, int index) {
        return ((DefaultMutableTreeNode) parent).getChildAt(index);
    }

    @Override
    public int getChildCount(Object parent) {
        return ((DefaultMutableTreeNode) parent).getChildCount();
    }

    @Override
    public int getIndexOfChild(Object parent, Object child) {
        return ((DefaultMutableTreeNode) parent).getIndex((TreeNode) child);
    }

    @Override
    public boolean isLeaf(Object node) {
        return ((DefaultMutableTreeNode) node).isLeaf();
    }
}

class Sor {
    String Nev = "";
    String Ertek = "";
    String Ertek2 = "";
    String Ertek3 = "";
    String Ertek4 = "";
    public Sor(String nev, String ertek, String ertek2, String ertek3, String ertek4) {
        Nev = nev;
        Ertek = ertek;
        Ertek2 = ertek2;
        Ertek3 = ertek3;
        Ertek4 = ertek4;
    }
    public String NevLeker() {
        //logger.info("Visszatérek a névvel: " + Nev + "\r\n");
        return Nev;
        
    }
    public String Ertek() {
        return Ertek;
    }
    public String Ertek2() {
        return Ertek2;
    }
    public String Ertek3() {
        return Ertek3;
    }
    public String Ertek4() {
        return Ertek4;
    }
    @Override
    public String toString() {
        return Nev; // Így mindig a név jelenik meg az első oszlopban.
    }
}