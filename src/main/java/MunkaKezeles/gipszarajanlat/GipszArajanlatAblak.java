package MunkaKezeles.gipszarajanlat;

import EpuletTervezo.EpuletAjanlatBeemel;
import EpuletTervezo.EpuletMennyiseg;
import EpuletTervezo.EpuletMennyisegSor;
import EpuletTervezo.EpuletModellTarolo;
import EpuletTervezo.EpuletTervezoKapu;
import FoSzal.Funkciok;
import FoSzal.KezeloFelulet;
import MunkaKezeles.szakagi.SzakagiAnyagAblak;
import MunkaKezeles.szakagi.SzakagiNormaAblak;
import RajzKezeles.Tervezo;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Container;
import java.awt.Dialog;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;
import java.awt.event.ActionEvent;
import java.awt.event.KeyEvent;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.beans.PropertyVetoException;
import java.io.File;
import java.math.RoundingMode;
import java.text.DecimalFormat;
import java.text.DecimalFormatSymbols;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.Enumeration;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.atomic.AtomicBoolean;
import javax.swing.AbstractAction;
import javax.swing.BorderFactory;
import javax.swing.DefaultCellEditor;
import javax.swing.KeyStroke;
import javax.swing.DefaultListCellRenderer;
import javax.swing.DefaultListModel;
import javax.swing.JButton;
import javax.swing.JCheckBox;
import javax.swing.JComboBox;
import javax.swing.JComponent;
import javax.swing.JDialog;
import javax.swing.JFileChooser;
import javax.swing.JInternalFrame;
import javax.swing.JLabel;
import javax.swing.JList;
import javax.swing.JMenuItem;
import javax.swing.JOptionPane;
import javax.swing.JPopupMenu;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JSplitPane;
import javax.swing.JTable;
import javax.swing.JTextArea;
import javax.swing.JTextField;
import javax.swing.JTree;
import javax.swing.ListSelectionModel;
import javax.swing.SwingConstants;
import javax.swing.SwingUtilities;
import javax.swing.SwingWorker;
import javax.swing.border.EmptyBorder;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import javax.swing.filechooser.FileNameExtensionFilter;
import javax.swing.table.AbstractTableModel;
import javax.swing.table.DefaultTableCellRenderer;
import javax.swing.table.DefaultTableModel;
import javax.swing.table.JTableHeader;
import javax.swing.table.TableColumn;
import javax.swing.table.TableColumnModel;
import javax.swing.tree.DefaultMutableTreeNode;
import javax.swing.tree.DefaultTreeCellRenderer;
import javax.swing.tree.DefaultTreeModel;
import javax.swing.tree.TreePath;
import ui.theme.AppTheme;

/**
 * Kalkulációkészítés szerkesztő. A számítás a {@link GipszSzamitas}, a mentés a {@link GipszTarolo}.
 */
public class GipszArajanlatAblak extends JInternalFrame {
    private static final int ERVENYESSEG_ALAP_NAP = 30;

    private static final Locale HU = new Locale("hu", "HU");
    static final String ALTALANOS = "Általános";
    private static final DecimalFormatSymbols HU_SZIMBOLUM = DecimalFormatSymbols.getInstance(HU);

    private static final int COL_NEV = 0;
    private static final int COL_RENDSZER = 1;
    private static final int COL_EGYSEG = 2;
    private static final int COL_HOSSZ = 3;
    private static final int COL_MAG = 4;
    private static final int COL_NETTO = 5;
    private static final int COL_MUNKA_EGYS = 6;
    private static final int COL_ANYAG_EGYS = 7;
    private static final int COL_MUNKA = 8;
    private static final int COL_HORD = 9;
    private static final int COL_ALAK = 10;
    private static final int COL_ORA = 11;
    private static final int COL_MUNKADIJ = 12;
    private static final int COL_ANYAG = 13;
    private static final int COL_OSSZ = 14;
    private static final int COL_HULL = 15;
    private static final int COL_HASZON = 16;
    /** A modell végén van; a nézetben az anyag egységár mellé kerül. */
    private static final int COL_KEDV_ANYAG = 17;
    /** A modell végén van; a nézetben a munkadíj egységár mellé kerül. */
    private static final int COL_KEDV_MUNKA = 18;
    /** A modell végén van; a nézetben a Megnevezés mellé kerül. A kiírás szerinti szöveg. */
    private static final int COL_KIIRAS = 19;

    private static final String[] OSZLOPOK = {
        "Megnevezés", "Rendszer", "Egység", "Méret 1 (m)", "Méret 2 (m)", "Nettó",
        "Munkadíj Ft/egység", "Anyag Ft/egység",
        "Munkamagasság", "Vízszintes m", "Alak", "Óra", "Munkadíj", "Anyag", "Összesen", "Hulladék %",
        "Haszonkulcs %", "Kedvezményes anyagár", "Kedvezményes munkadíj", "Kiírás"
    };

    private static final String[] KATEGORIA_SORREND = {
        "50-es válaszfal", "75-ös válaszfal", "100-as válaszfal", "125-ös válaszfal", "150-es válaszfal",
        "Előtétfal",
        "Álmennyezet, szimpla váz, fafödém", "Álmennyezet, szimpla váz, stukatúr", "Álmennyezet, szimpla váz, beton",
        "Álmennyezet, dupla váz, fafödém", "Álmennyezet, dupla váz, stukatúr", "Álmennyezet, dupla váz, beton",
        "Álmennyezet, egyéb",
        "Dobozolás", "Felár", "Tetőtér", "Szigetelés", "Nyílás és élképzés", "Felületképzés", "Szerelvény",
        "Akna", "Íves", "Egyéb",
        "Rendszerminősített / Válaszfal", "Rendszerminősített / Álmennyezet", "Rendszerminősített / Előtétfal"
    };

    private static final String SAJAT_GENERAL = "Saját generálkivitelezés";

    private static final String[] ALLAPOT_NEVEK = {
        "Árajánlatra vár",
        "Árajánlat elküldve",
        "Folyamatban",
        "Befejezve, kifizetetlen",
        "Befejezve, kifizetett"
    };

    private static final Color NARANCS = new Color(232, 106, 23);
    private static final Color NARANCS_VALASZT = new Color(232, 106, 23);
    private static final Color NARANCS_HALVANY = new Color(255, 236, 220);
    private static final Color SZURKE = new Color(45, 45, 45);
    private static final Color HALVANY_SZOVEG = new Color(90, 90, 90);
    private static final Color HATTER = new Color(250, 248, 245);
    private static final Color KARTYA = Color.WHITE;
    private static final Color SZEGELY = new Color(214, 208, 200);
    private static final Font BETU = new Font("Segoe UI", Font.PLAIN, 13);
    private static final Font BETU_VASTAG = new Font("Segoe UI", Font.BOLD, 13);

    private final KezeloFelulet foAblak;

    private GipszTarolo tarolo;
    private GipszBeallitas beallitas;
    private GipszArajanlat ajanlat;
    private GipszSzamitasEredmeny eredmeny;
    private List<GipszNorma> normak = new ArrayList<>();
    private List<GipszNorma> normakMind = new ArrayList<>();

    private int csend;
    private boolean munkaFaTolt;
    private String utolsoSzamitasHiba;

    private final JTree munkaFa = new JTree(new DefaultTreeModel(new DefaultMutableTreeNode("Munkák")));
    private final JTextField nevMezo = new JTextField(16);
    private final JTextField megrendeloMezo = new JTextField(16);
    private final JTextField helyszinMezo = new JTextField(16);
    private final JTextField datumMezo = new JTextField(12);
    private final JTextField ervenyesMezo = new JTextField(6);
    private final JTextField utazasMezo = new JTextField(6);
    private final JTextField vizszintesMezo = new JTextField(6);
    private final JTextField emeletMezo = new JTextField(4);
    private final JCheckBox liftKapcsolo = new JCheckBox("Lift");
    private final JTextField oradijMezo = new JTextField(8);
    private final JTextField anyagKedvezmenyMezo = new JTextField(6);
    private final JTextField munkadijKedvezmenyMezo = new JTextField(6);
    private final JTextField afaMezo = new JTextField(6);
    private final JTextField letszamMezo = new JTextField(4);
    private final JTextField napiOraMezo = new JTextField(4);
    private final JTextField haszonMezo = new JTextField(6);
    private final JCheckBox haszonAuto = new JCheckBox("Automatikus");
    private final JComboBox<String> tipusCombo = new JComboBox<>(new String[]{"Árajánlat", "Felmérési napló"});
    private final JCheckBox hulladekKapcsolo = new JCheckBox("Keletkezett hulladék elszállítása");
    private final JCheckBox euroKapcsolo = new JCheckBox("Euróban számolt kimenet");
    private final JTextField euroArfolyamMezo = new JTextField(8);
    private final JButton alapGomb = new JButton("Alapadatok elrejtése");
    private final JLabel munkaCimke = new JLabel(" ");
    private JPanel alapBelso;
    private boolean alapNyitva = true;
    private final JLabel idotartamCimke = new JLabel("Időtartam: —");
    private final JLabel koltsegvetesForrasCimke = new JLabel(" ");
    private final JLabel belsoInfo = new JLabel(" ");
    private final JTextField megjegyzesMezo = new JTextField(28);

    private final JTextField helyisegNev = new JTextField(14);
    private final JTextField belmagassagMezo = new JTextField(8);
    private final JTextField hordasMezo = new JTextField(8);
    private final JTextField helyisegOradijMezo = new JTextField(8);
    private final JLabel helyisegFejlecCimke = new JLabel(" ");
    private final DefaultListModel<GipszHelyiseg> helyisegModel = new DefaultListModel<>();
    private final JList<GipszHelyiseg> helyisegLista = new JList<>(helyisegModel);

    private final FeluletModell feluletModell = new FeluletModell();
    private final JTable feluletTabla = new JTable(feluletModell);
    /** A Kiírás oszlop nézetbeli példánya. Saját ajánlaton kikerül a táblából. */
    private TableColumn kiirasOszlop;
    /** Árak visszaírása: csak külső fájl megnyitása után látszik. */
    private JButton koltsegvetesVisszairasGomb;
    private JButton normakGomb;
    private final DefaultListModel<String> kategoriaModel = new DefaultListModel<>();
    private final JList<String> kategoriaLista = new JList<>(kategoriaModel);
    private final JTextField tetelKeres = new JTextField(16);
    private final TetelModell tetelModell = new TetelModell();
    private final JTable tetelTabla = new JTable(tetelModell);
    private JLabel katalogusAllapot;

    private final JTextArea keplet = new JTextArea(1, 40);
    private final JTextArea anyagLista = new JTextArea(4, 40);
    private final JLabel nyilasCimke = new JLabel("Nincs nyílás a kijelölt felületen.");
    private final JLabel meretSugo = new JLabel("Válasszon sort: a méret a tétel egységétől függ.");
    private final JLabel kiirasCimke = new JLabel(" ");
    private final JLabel anyagNettoErtek = ertekCimke();
    private final JLabel munkadijErtek = ertekCimke();
    private final JLabel kiszallasErtek = ertekCimke();
    private final JTextArea kiszallasKeplet = new JTextArea(2, 24);
    private final JLabel anyagKedvezmenyErtek = ertekCimke();
    private final JLabel munkadijKedvezmenyErtek = ertekCimke();
    private final JLabel nettoErtek = ertekCimke();
    private JPanel osszesitoSzamok;
    private JPanel anyagKedvezmenyKartya;
    private JPanel munkadijKedvezmenyKartya;
    private JLabel anyagKedvezmenyCim;
    private JLabel munkadijKedvezmenyCim;
    private boolean anyagKedvezmenyBent;
    private boolean munkadijKedvezmenyBent;
    private final JLabel afaErtek = ertekCimke();
    private final JLabel bruttoErtek = ertekCimke();
    private JLabel fulCim;
    /** Rajzból nyitott, még nem mentett ajánlat. Az üres új ajánlat helyett ez töltődik be. */
    private GipszArajanlat nyitoAjanlat;
    /** Utolsó Méret 1 / Méret 2 / Nettó oszlop a „Mérés rajzról” céljához. */
    private int utolsoMeretOszlop = COL_HOSSZ;
    private boolean meretOszlopVolt;

    public static void megnyitRajzbol(KezeloFelulet foAblak, String munkaId, String rajzId,
            double marany, double belmagassagCm) {
        if (foAblak == null) {
            return;
        }
        foAblak.MutatBetoltesUzenet("Kalkuláció készítése a rajzból...");
        new SwingWorker<Betoltott, Void>() {
            @Override
            protected Betoltott doInBackground() {
                GipszTarolo betoltott = new GipszTarolo(foAblak.mysql);
                betoltott.biztositTablakEsAlapadatok();
                GipszArajanlat kesz = GipszRajzAjanlat.keszit(
                        foAblak.mysql, betoltott.mindenNorma(), munkaId, rajzId, marany, belmagassagCm);
                if (kesz.oradij <= 0) {
                    GipszBeallitas beall = betoltott.beallitas();
                    kesz.oradij = beall == null ? 0 : beall.oradij;
                    kesz.afaSzazalek = beall == null ? 27 : beall.afaSzazalek;
                    kesz.napiOra = beall == null || beall.napiOra <= 0 ? 8 : beall.napiOra;
                }
                return new Betoltott(betoltott, betoltott.beallitas(), betoltott.mindenNormaKalkulaciohoz(), kesz);
            }

            @Override
            protected void done() {
                try {
                    GipszArajanlatAblak ablak = new GipszArajanlatAblak(foAblak, get());
                    ablak.beill();
                } catch (Exception ex) {
                    JOptionPane.showMessageDialog(foAblak,
                            "Nem sikerült árajánlatot készíteni a rajzból: " + ex.getMessage(),
                            "Hiba", JOptionPane.ERROR_MESSAGE);
                } finally {
                    foAblak.ElrejtBetoltesUzenet();
                }
            }
        }.execute();
    }

    /** Mentett árajánlat vagy felmérési napló megnyitása a kalkulációkészítőben. */
    public static void megnyitMentett(KezeloFelulet foAblak, int ajanlatId) {
        if (foAblak == null || ajanlatId <= 0) {
            return;
        }
        foAblak.MutatBetoltesUzenet("Ajánlat betöltése...");
        new SwingWorker<Betoltott, Void>() {
            @Override
            protected Betoltott doInBackground() {
                GipszTarolo betoltott = new GipszTarolo(foAblak.mysql);
                betoltott.biztositTablakEsAlapadatok();
                GipszArajanlat kesz = betoltott.betolt(ajanlatId);
                if (kesz == null) {
                    throw new IllegalStateException("Az ajánlat nem található.");
                }
                return new Betoltott(betoltott, betoltott.beallitas(), betoltott.mindenNormaKalkulaciohoz(), kesz);
            }

            @Override
            protected void done() {
                try {
                    GipszArajanlatAblak ablak = new GipszArajanlatAblak(foAblak, get());
                    ablak.beill();
                } catch (Exception ex) {
                    JOptionPane.showMessageDialog(foAblak,
                            "Nem sikerült megnyitni az ajánlatot: " + ex.getMessage(),
                            "Hiba", JOptionPane.ERROR_MESSAGE);
                } finally {
                    foAblak.ElrejtBetoltesUzenet();
                }
            }
        }.execute();
    }

    /** A törölt rekordot a nyitott kalkulációkészítőkben elengedi, hogy a mentés ne a régi azonosítóra írjon. */
    public static void jelolTorolt(KezeloFelulet foAblak, int id) {
        if (id <= 0) {
            return;
        }
        if (KezeloFelulet.ValtoAblak != null) {
            for (int i = 0; i < KezeloFelulet.ValtoAblak.getTabCount(); i++) {
                Component comp = KezeloFelulet.ValtoAblak.getComponentAt(i);
                if (comp instanceof GipszArajanlatAblak) {
                    ((GipszArajanlatAblak) comp).ajanlatTorolve(id);
                }
            }
        }
        if (foAblak != null && foAblak.TartalomTerulet != null) {
            for (JInternalFrame frame : foAblak.TartalomTerulet.getAllFrames()) {
                if (frame instanceof GipszArajanlatAblak) {
                    ((GipszArajanlatAblak) frame).ajanlatTorolve(id);
                }
            }
        }
    }

    public static void megnyit(KezeloFelulet foAblak) {
        megnyit(foAblak, null);
    }

    /**
     * A behúzott táblázat a Kalkulációkészítésben nyílik meg.
     * Ha már van nyitott ablak, azt hozza elő, és a felülvizsgáló dialógust indítja.
     */
    public static void megnyitKulsoFajllal(KezeloFelulet foAblak, File fajl) {
        if (foAblak == null || fajl == null) {
            return;
        }
        GipszArajanlatAblak meglevo = nyitottAblak(foAblak);
        if (meglevo != null) {
            meglevo.ajanlatElorehoz();
            SwingUtilities.invokeLater(() -> meglevo.kulsoFajlMegnyit(fajl));
            return;
        }
        megnyit(foAblak, fajl);
    }

    private static GipszArajanlatAblak nyitottAblak(KezeloFelulet foAblak) {
        if (KezeloFelulet.ValtoAblak != null) {
            Component kijelolt = KezeloFelulet.ValtoAblak.getSelectedComponent();
            if (kijelolt instanceof GipszArajanlatAblak) {
                return (GipszArajanlatAblak) kijelolt;
            }
            for (int i = 0; i < KezeloFelulet.ValtoAblak.getTabCount(); i++) {
                Component comp = KezeloFelulet.ValtoAblak.getComponentAt(i);
                if (comp instanceof GipszArajanlatAblak) {
                    return (GipszArajanlatAblak) comp;
                }
            }
        }
        if (foAblak != null && foAblak.TartalomTerulet != null) {
            JInternalFrame elol = foAblak.TartalomTerulet.getSelectedFrame();
            if (elol instanceof GipszArajanlatAblak) {
                return (GipszArajanlatAblak) elol;
            }
            for (JInternalFrame frame : foAblak.TartalomTerulet.getAllFrames()) {
                if (frame instanceof GipszArajanlatAblak) {
                    return (GipszArajanlatAblak) frame;
                }
            }
        }
        return null;
    }

    private static void megnyit(KezeloFelulet foAblak, File kulsoFajl) {
        if (foAblak == null) {
            return;
        }
        foAblak.MutatBetoltesUzenet("Kalkulációkészítés betöltése folyamatban...");
        new SwingWorker<Betoltott, Void>() {
            @Override
            protected Betoltott doInBackground() {
                GipszTarolo betoltott = new GipszTarolo(foAblak.mysql);
                betoltott.biztositTablakEsAlapadatok();
                return new Betoltott(betoltott, betoltott.beallitas(), betoltott.mindenNormaKalkulaciohoz());
            }

            @Override
            protected void done() {
                try {
                    GipszArajanlatAblak ablak = new GipszArajanlatAblak(foAblak, get());
                    ablak.beill();
                    foAblak.ElrejtBetoltesUzenet();
                    if (kulsoFajl != null) {
                        SwingUtilities.invokeLater(() -> ablak.kulsoFajlMegnyit(kulsoFajl));
                    }
                } catch (Exception ex) {
                    JOptionPane.showMessageDialog(foAblak,
                            "Nem sikerült megnyitni a kalkulációkészítést: " + ex.getMessage(),
                            "Hiba", JOptionPane.ERROR_MESSAGE);
                } finally {
                    foAblak.ElrejtBetoltesUzenet();
                }
            }
        }.execute();
    }

    private GipszArajanlatAblak(KezeloFelulet foAblak, Betoltott adat) {
        super("Kalkulációkészítés", true, true, true, true);
        this.foAblak = foAblak;
        setClosable(true);
        setIconifiable(true);
        setMaximizable(true);
        setResizable(true);
        setDefaultCloseOperation(DISPOSE_ON_CLOSE);
        setName("GipszArajanlatAblak");
        setSize(1280, 820);
        setPreferredSize(new Dimension(1280, 820));
        setMinimumSize(new Dimension(1040, 640));
        setLocation(36, 24);
        java.net.URL ikon = getClass().getResource("/Kepek/Menu/zone_money.png");
        if (ikon != null) {
            setFrameIcon(new javax.swing.ImageIcon(ikon));
        }
        felepit();
        AppTheme.styleFrameTree(this);
        disz();
        if (adat != null) {
            nyitoAjanlat = adat.elokeszitett;
            toltesKesz(adat.tarolo, adat.beallitas, adat.normak);
        }
    }

    private static final class Betoltott {
        final GipszTarolo tarolo;
        final GipszBeallitas beallitas;
        final List<GipszNorma> normak;

        final GipszArajanlat elokeszitett;

        Betoltott(GipszTarolo tarolo, GipszBeallitas beallitas, List<GipszNorma> normak) {
            this(tarolo, beallitas, normak, null);
        }

        Betoltott(GipszTarolo tarolo, GipszBeallitas beallitas, List<GipszNorma> normak, GipszArajanlat elokeszitett) {
            this.tarolo = tarolo;
            this.beallitas = beallitas;
            this.normak = normak;
            this.elokeszitett = elokeszitett;
        }
    }

    private void felepit() {
        JPanel gyoker = new JPanel(new BorderLayout(8, 8));
        gyoker.setBorder(new EmptyBorder(8, 8, 8, 8));
        gyoker.putClientProperty("borotaHatter", Boolean.TRUE);

        JPanel felso = new JPanel(new BorderLayout(0, 8));
        felso.setOpaque(false);
        felso.add(eszkozsav(), BorderLayout.NORTH);
        felso.add(fejlec(), BorderLayout.CENTER);
        gyoker.add(felso, BorderLayout.NORTH);

        JSplitPane kozep = new JSplitPane(JSplitPane.HORIZONTAL_SPLIT, helyisegPanel(), feluletPanel());
        kozep.setResizeWeight(0);
        JSplitPane fuggoleges = new JSplitPane(JSplitPane.VERTICAL_SPLIT, kozep, alsoSav());
        fuggoleges.setResizeWeight(1);
        gyoker.add(fuggoleges, BorderLayout.CENTER);
        SwingUtilities.invokeLater(() -> {
            kozep.setDividerLocation(220);
            int mag = fuggoleges.getHeight();
            int alsoMag = fuggoleges.getBottomComponent().getPreferredSize().height;
            fuggoleges.setDividerLocation(Math.max(240, mag - alsoMag - fuggoleges.getDividerSize()));
        });

        getContentPane().add(gyoker);
        fejFigyelo();
        helyisegFigyelo();
    }

    private JPanel eszkozsav() {
        JPanel sav = new JPanel(new FlowLayout(FlowLayout.LEFT, 6, 2));
        sav.putClientProperty("borotaEszkoz", Boolean.TRUE);
        sav.add(gomb("Új", this::ujAjanlatKerdes));
        sav.add(gomb("Megnyitás", this::megnyitas));
        sav.add(gomb("Törlés", this::torles));
        sav.add(gomb("Mentés", () -> mentes()));
        sav.add(gomb("Mentés másként", this::mentesMaskent));
        normakGomb = gomb("Normák", this::normakMegnyit);
        normakGomb.setToolTipText("Gipszkarton normák, szakági anyagok, szakági munkadíj normák");
        sav.add(normakGomb);
        sav.add(gomb("Beállítások", this::beallitasokMegnyit));
        sav.add(gomb("PDF", this::pdf));
        sav.add(gomb("Excel", this::excel));
        sav.add(gomb("Külső fájl megnyitás", this::arazatlanKoltsegvetes));
        koltsegvetesVisszairasGomb = gomb("Árak visszaírása a költségvetésbe", this::koltsegvetesArakVisszairasa);
        koltsegvetesVisszairasGomb.setVisible(false);
        sav.add(koltsegvetesVisszairasGomb);
        sav.add(gomb("Belső kalkuláció", this::belsoAblak));
        sav.add(gomb("Bezárás", this::bezar));
        return sav;
    }

    private JPanel fejlec() {
        munkaFa.setRootVisible(false);
        munkaFa.setShowsRootHandles(true);
        munkaFa.setRowHeight(24);
        munkaFa.setToggleClickCount(1);
        munkaFa.setCellRenderer(new MunkaFaRenderer());
        munkaFa.addTreeSelectionListener(e -> munkaKivalasztva());

        JScrollPane faGorgeto = gorgeto(munkaFa);
        faGorgeto.setPreferredSize(new Dimension(268, 148));

        JPanel faGomb = new JPanel(new FlowLayout(FlowLayout.LEFT, 4, 0));
        faGomb.setOpaque(false);
        faGomb.setBorder(new EmptyBorder(4, 4, 6, 4));
        faGomb.add(gomb("Új munka", this::ujMunkaDialog));
        faGomb.add(gomb("Leválaszt", this::munkaLevalaszt));

        JPanel faOszlop = new JPanel(new BorderLayout());
        faOszlop.setOpaque(false);
        faOszlop.add(faGorgeto, BorderLayout.CENTER);
        faOszlop.add(faGomb, BorderLayout.SOUTH);

        JPanel adatok = new JPanel(new GridBagLayout());
        adatok.setOpaque(false);
        adatok.setBorder(new EmptyBorder(4, 8, 2, 6));
        int y = 0;
        mezo(adatok, 0, y, "Munka neve", nevMezo);
        mezo(adatok, 2, y, "Megrendelő", megrendeloMezo);
        y++;
        mezo(adatok, 0, y, "Helyszín", helyszinMezo);
        mezo(adatok, 2, y, "Dátum", datumMezo);
        datumMezo.setToolTipText("éééé-hh-nn");
        y++;
        mezo(adatok, 0, y, "Érvényesség", ervenyesMezo);
        ervenyesMezo.setToolTipText("Nap");
        mezo(adatok, 2, y, "Utazás km", utazasMezo);
        utazasMezo.setToolTipText("Egy irány, kilométer");
        y++;
        mezo(adatok, 0, y, "Óradíj", oradijMezo);
        oradijMezo.setToolTipText("Ft/óra. 0 esetén a közös alap óradíj érvényes.");
        JPanel kedvezmenySor = new JPanel(new java.awt.GridLayout(2, 1, 0, 4));
        kedvezmenySor.setOpaque(false);
        kedvezmenySor.add(cimMezo("Anyag kedvezmény %", anyagKedvezmenyMezo));
        kedvezmenySor.add(cimMezo("Munkadíj kedvezmény %", munkadijKedvezmenyMezo));
        mezo(adatok, 2, y, "Kedvezmény", kedvezmenySor);
        anyagKedvezmenyMezo.setToolTipText("Százalék a vállalt anyag egységárból. A sorban kézzel átírt kedvezményes ár ezt a tételen felülírja.");
        munkadijKedvezmenyMezo.setToolTipText("Százalék a vállalt munkadíj egységárból. A régi egyetlen kedvezmény, amíg a két mező nincs külön mentve, mindkettőre érvényes.");
        y++;
        mezo(adatok, 0, y, "Áfa", afaMezo);
        afaMezo.setToolTipText("Százalék");
        mezo(adatok, 2, y, "Hányan végzik", letszamMezo);
        letszamMezo.setToolTipText("Létszám. Új ajánlatnál a közös beállítás, legalább 1.");
        y++;
        mezo(adatok, 0, y, "Napi óra", napiOraMezo);
        napiOraMezo.setToolTipText("Napi munkaóra. Előtöltve a közös beállításból.");
        JPanel haszonSor = new JPanel(new BorderLayout(6, 0));
        haszonSor.setOpaque(false);
        haszonSor.add(haszonAuto, BorderLayout.WEST);
        haszonSor.add(haszonMezo, BorderLayout.CENTER);
        mezo(adatok, 2, y, "Haszonkulcs %", haszonSor);
        haszonAuto.setToolTipText("Bekapcsolva a nem kézi tételek haszonkulcsa a görbéből jön, "
                + "az anyag egységár szerint (haszonkulcs előtt). A görbe a Beállításokban van.");
        haszonMezo.setToolTipText("Kézi haszonkulcs az egész ajánlatra. A tábla Haszonkulcs % oszlopa egy tételt felülír, "
                + "és azt a számítás nem írja vissza. Üres cella: újra automatikus.");
        haszonAuto.addActionListener(e -> {
            if (!hangos() || ajanlat == null) {
                return;
            }
            ajanlat.haszonKezi = !haszonAuto.isSelected();
            haszonMezo.setEnabled(ajanlat.haszonKezi);
            szamolEsFrissit();
        });
        y++;
        mezo(adatok, 0, y, "Vízszintes hordás (m)", vizszintesMezo);
        vizszintesMezo.setToolTipText("Ugyanazon a szinten, a lerakóhelytől a felületig. A helyiség felülírhatja.");
        JPanel emeletSor = new JPanel(new BorderLayout(8, 0));
        emeletSor.setOpaque(false);
        emeletSor.add(emeletMezo, BorderLayout.CENTER);
        liftKapcsolo.setOpaque(false);
        liftKapcsolo.setToolTipText("Bejelölve az emelet miatti időpótlék harmada. A földszinti alap marad.");
        liftKapcsolo.addActionListener(e -> {
            if (hangos()) {
                szamolEsFrissit();
            }
        });
        emeletSor.add(liftKapcsolo, BorderLayout.EAST);
        mezo(adatok, 2, y, "Emelet", emeletSor);
        emeletMezo.setToolTipText("0 = földszint. Szintenként nő a norma ideje. Nem a munkamagasság.");
        y++;
        mezo(adatok, 0, y, "Típus", tipusCombo);
        y++;
        euroKapcsolo.setOpaque(false);
        euroKapcsolo.setToolTipText("A táblázat forintban marad. A PDF, az Excel és a költségvetésbe visszaírt árak euróban készülnek.");
        euroArfolyamMezo.setToolTipText("1 euró hány forint. A kimenet: forint / árfolyam.");
        euroKapcsolo.addActionListener(e -> euroMezoAllapot());
        JPanel euroSor = new JPanel(new BorderLayout(8, 0));
        euroSor.setOpaque(false);
        euroSor.add(euroKapcsolo, BorderLayout.WEST);
        euroSor.add(euroArfolyamMezo, BorderLayout.CENTER);
        mezo(adatok, 0, y, "Árfolyam Ft/EUR", euroSor);
        y++;
        GridBagConstraints hull = grid(0, y);
        hull.gridwidth = 4;
        hull.weightx = 1;
        hull.fill = GridBagConstraints.HORIZONTAL;
        hulladekKapcsolo.setOpaque(false);
        hulladekKapcsolo.setToolTipText("Bontási és építési hulladék: konténer, pakolás, elszállítás.");
        hulladekKapcsolo.addActionListener(e -> {
            if (hangos()) {
                szamolEsFrissit();
            }
        });
        adatok.add(hulladekKapcsolo, hull);
        y++;
        GridBagConstraints ido = grid(2, y);
        ido.gridwidth = 2;
        ido.weightx = 1;
        ido.fill = GridBagConstraints.HORIZONTAL;
        idotartamCimke.setForeground(HALVANY_SZOVEG);
        adatok.add(idotartamCimke, ido);
        y++;
        GridBagConstraints forrasHely = grid(0, y);
        forrasHely.gridwidth = 4;
        forrasHely.weightx = 1;
        forrasHely.fill = GridBagConstraints.HORIZONTAL;
        koltsegvetesForrasCimke.setForeground(HALVANY_SZOVEG);
        adatok.add(koltsegvetesForrasCimke, forrasHely);
        y++;
        GridBagConstraints c = grid(0, y);
        c.weightx = 0;
        c.fill = GridBagConstraints.NONE;
        adatok.add(mezoCimke("Megjegyzés"), c);
        c = grid(1, y);
        c.gridwidth = 3;
        c.weightx = 1;
        c.fill = GridBagConstraints.HORIZONTAL;
        adatok.add(megjegyzesMezo, c);

        JPanel belso = new JPanel(new BorderLayout(0, 0));
        belso.setOpaque(false);
        belso.add(faOszlop, BorderLayout.WEST);
        belso.add(adatok, BorderLayout.CENTER);

        alapBelso = belso;
        alapGomb.addActionListener(e -> alapValt());
        munkaCimke.setFont(BETU_VASTAG);
        munkaCimke.setVisible(false);
        JPanel cimSav = new JPanel(new BorderLayout(8, 0));
        cimSav.setOpaque(false);
        cimSav.add(savCim("Ajánlat"), BorderLayout.WEST);
        cimSav.add(alapGomb, BorderLayout.EAST);
        JPanel kartya = kartyaKeret();
        kartya.add(cimSav, BorderLayout.NORTH);
        kartya.add(alapBelso, BorderLayout.CENTER);
        kartya.add(munkaCimke, BorderLayout.SOUTH);
        return kartya;
    }

    private void alapValt() {
        alapNyitva = !alapNyitva;
        if (alapBelso != null) {
            alapBelso.setVisible(alapNyitva);
        }
        alapGomb.setText(alapNyitva ? "Alapadatok elrejtése" : "Alapadatok mutatása");
        munkaCimkeFrissit();
        munkaCimke.setVisible(!alapNyitva);
        revalidate();
        repaint();
    }

    private void munkaCimkeFrissit() {
        String nev = nevMezo.getText() == null ? "" : nevMezo.getText().trim();
        munkaCimke.setText(nev.isEmpty() ? "  Nincs kiválasztott munka" : "  " + nev);
    }

    private JPanel helyisegPanel() {
        JPanel gombok = new JPanel(new GridBagLayout());
        gombok.setOpaque(false);
        GridBagConstraints c = new GridBagConstraints();
        c.gridx = 0;
        c.gridy = 0;
        c.weightx = 1;
        c.fill = GridBagConstraints.HORIZONTAL;
        c.insets = new Insets(6, 6, 4, 6);
        gombok.add(gomb("Helyiség hozzáadása", this::helyisegHozzaad), c);
        c.gridy = 1;
        c.insets = new Insets(0, 6, 6, 6);
        gombok.add(gomb("Törlés", this::helyisegTorol), c);

        helyisegLista.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        helyisegLista.setFixedCellHeight(30);
        helyisegLista.setCellRenderer(new HelyisegRenderer());
        helyisegLista.addListSelectionListener(e -> {
            if (!hangos() || e.getValueIsAdjusting()) {
                return;
            }
            helyisegMezoKitolt();
            feluletModell.fireTableDataChanged();
            kepletFrissit();
            nyilasCimkeFrissit();
        });

        JPanel adat = new JPanel(new GridBagLayout());
        adat.setOpaque(false);
        adat.setBorder(new EmptyBorder(4, 4, 6, 4));
        mezoEgy(adat, 0, "Név", helyisegNev);
        mezoEgy(adat, 1, "Belmagasság", belmagassagMezo);
        belmagassagMezo.setToolTipText("Méret méterben");
        mezoEgy(adat, 2, "Vízszintes hordás (m)", hordasMezo);
        hordasMezo.setToolTipText("Üres vagy 0: az ajánlat vízszintes hordása. Méter, ugyanazon a szinten.");
        mezoEgy(adat, 3, "Óradíj (Ft/óra)", helyisegOradijMezo);
        helyisegOradijMezo.setToolTipText("A helyiség munkadíjának óradíja. Üres vagy 0: az Alapadatok óradíja, vagy a közös alap óradíj. A szakágat a helyiségbe tett tételek adják.");

        JPanel panel = kartyaKeret();
        JPanel eszkoz = new JPanel(new BorderLayout());
        eszkoz.setOpaque(false);
        eszkoz.add(savCim("Helyiségek"), BorderLayout.NORTH);
        eszkoz.add(gombok, BorderLayout.CENTER);
        panel.add(eszkoz, BorderLayout.NORTH);
        panel.add(gorgeto(helyisegLista), BorderLayout.CENTER);
        panel.add(adat, BorderLayout.SOUTH);
        panel.setPreferredSize(new Dimension(230, 320));
        return panel;
    }

    private JPanel feluletPanel() {
        JPanel gombok = new JPanel(new FlowLayout(FlowLayout.LEFT, 6, 4));
        gombok.setOpaque(false);
        gombok.add(gomb("Tétel hozzáadása", this::tetelHozzaad));
        gombok.add(gomb("Egyedi tétel", this::egyediTetel));
        gombok.add(gomb("Egyedi szerkesztése", this::egyediTetelSzerkeszt));
        gombok.add(gomb("Norma módosítása", this::normaModosit));
        gombok.add(gomb("Képlet szerint", this::kepletSzerint));
        gombok.add(gomb("Felület törlése", this::feluletTorol));
        JButton athelyezes = new JButton("Áthelyezés");
        athelyezes.addActionListener(e -> feluletAthelyez(athelyezes));
        gombok.add(athelyezes);
        gombok.add(gomb("Nyílás hozzáadása", this::nyilasHozzaad));
        gombok.add(gomb("Nyílás törlése", this::nyilasTorol));
        gombok.add(gomb("Mérés rajzról", this::meresRajzrol));
        gombok.add(gomb("Mennyiség a tervezőből", this::mennyisegATervezobol));

        feluletTabla.setRowHeight(32);
        feluletTabla.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        feluletTabla.setAutoResizeMode(JTable.AUTO_RESIZE_OFF);
        feluletTabla.putClientProperty("terminateEditOnFocusLost", Boolean.TRUE);
        feluletTabla.setToolTipText("Kézi Nettó törli a Méret 1–2-t; Méret beírása törli a kézi Nettót. Üres Nettó: m² mindkét méret → szorzat (− nyílás), csak Méret 1 → az; fm/db → Méret 1. Üres munkamagasság és vízszintes hordás a helyiség értéke. Alak 0 vagy üres: a norma szorzója. A Kiírás oszlop a költségvetés eredeti megnevezése. A Rendszer oszlopon dupla kattintás módosítja a normát.");
        feluletTabla.getSelectionModel().addListSelectionListener(e -> {
            if (!hangos() || e.getValueIsAdjusting()) {
                return;
            }
            kepletFrissit();
            nyilasCimkeFrissit();
        });
        feluletTabla.getColumnModel().getSelectionModel().addListSelectionListener(e -> {
            if (e.getValueIsAdjusting()) {
                return;
            }
            jegyezMeretOszlop(modellOszlop(feluletTabla.getSelectedColumn()));
        });
        feluletTabla.addMouseListener(new MouseAdapter() {
            @Override
            public void mousePressed(MouseEvent e) {
                int col = feluletTabla.columnAtPoint(e.getPoint());
                jegyezMeretOszlop(modellOszlop(col));
            }

            @Override
            public void mouseClicked(MouseEvent e) {
                if (!SwingUtilities.isLeftMouseButton(e) || e.getClickCount() != 2) {
                    return;
                }
                int sor = feluletTabla.rowAtPoint(e.getPoint());
                int col = modellOszlop(feluletTabla.columnAtPoint(e.getPoint()));
                GipszFelulet f = felulet(sor);
                if (f == null) {
                    return;
                }
                if (col == COL_RENDSZER) {
                    feluletTabla.setRowSelectionInterval(sor, sor);
                    normaModosit();
                    return;
                }
                if (f.egyedi && f.normaId <= 0) {
                    egyediTetelDialogus(f);
                }
            }
        });
        feluletTabla.addPropertyChangeListener("tableCellEditor", e -> {
            if (feluletTabla.isEditing()) {
                jegyezMeretOszlop(modellOszlop(feluletTabla.getEditingColumn()));
            }
        });
        feluletTabla.getInputMap(JComponent.WHEN_FOCUSED).put(KeyStroke.getKeyStroke(KeyEvent.VK_DELETE, 0), "feluletSorTorol");
        feluletTabla.getActionMap().put("feluletSorTorol", new AbstractAction() {
            @Override
            public void actionPerformed(ActionEvent e) {
                if (feluletTabla.isEditing() || feluletTabla.getSelectedRow() < 0) {
                    return;
                }
                feluletTorol();
            }
        });
        int[] szel = {150, 220, 56, 96, 100, 72, 130, 120, 110, 78, 56, 64, 96, 96, 100, 80, 100, 150, 160};
        for (int i = 0; i < szel.length && i < feluletTabla.getColumnCount(); i++) {
            feluletTabla.getColumnModel().getColumn(i).setPreferredWidth(szel[i]);
        }
        DefaultTableCellRenderer jobb = new DefaultTableCellRenderer();
        jobb.setHorizontalAlignment(SwingConstants.RIGHT);
        for (int col : new int[]{COL_HOSSZ, COL_MAG, COL_NETTO, COL_MUNKA_EGYS, COL_MUNKA, COL_HORD, COL_ALAK, COL_ORA, COL_MUNKADIJ, COL_ANYAG, COL_OSSZ, COL_HULL, COL_HASZON, COL_KEDV_ANYAG, COL_KEDV_MUNKA}) {
            feluletTabla.getColumnModel().getColumn(col).setCellRenderer(jobb);
        }
        feluletTabla.getColumnModel().getColumn(COL_ANYAG_EGYS).setCellRenderer(new DefaultTableCellRenderer() {
            @Override
            public Component getTableCellRendererComponent(JTable table, Object value, boolean isSelected, boolean hasFocus, int row, int column) {
                GipszFelulet sorFelulet = felulet(row);
                GipszSorEredmeny sor = sorEredmeny(row);
                String szoveg;
                if (sorFelulet != null && sorFelulet.anyagEgysegVegleges && sorFelulet.anyagEgysegKezi != null) {
                    szoveg = szam(sorFelulet.anyagEgysegKezi);
                } else if (sor == null || sor.mennyiseg == 0) {
                    szoveg = szam(0);
                } else {
                    szoveg = szam(sor.anyag / sor.mennyiseg);
                }
                super.getTableCellRendererComponent(table, szoveg, isSelected, hasFocus, row, column);
                setHorizontalAlignment(SwingConstants.RIGHT);
                setToolTipText("A vállalt anyag egységár. Ha átírod, ez a végleges ár: a haszonkulcs nem kerül rá.");
                return this;
            }
        });
        kedvezmenyesOszlopElokeszit();
        int rendszerNezet = feluletTabla.convertColumnIndexToView(COL_RENDSZER);
        feluletTabla.getColumnModel().getColumn(rendszerNezet < 0 ? COL_RENDSZER : rendszerNezet).setCellRenderer(new DefaultTableCellRenderer() {
            @Override
            public Component getTableCellRendererComponent(JTable table, Object value, boolean isSelected, boolean hasFocus, int row, int column) {
                super.getTableCellRendererComponent(table, value, isSelected, hasFocus, row, column);
                GipszFelulet sorFelulet = felulet(row);
                if (sorFelulet != null && sorFelulet.egyedi && sorFelulet.normaId <= 0) {
                    setText("Egyedi");
                } else {
                    setText(value instanceof GipszNorma ? normaFelirat((GipszNorma) value) : "");
                }
                setToolTipText("Dupla kattintás: a norma módosítása. A mennyiség és a kiírás szerinti megnevezés megmarad.");
                return this;
            }
        });
        tablaFejlec(feluletTabla);

        JPanel eszkoz = new JPanel(new BorderLayout());
        eszkoz.setOpaque(false);
        JPanel fej = new JPanel(new BorderLayout());
        fej.setOpaque(false);
        fej.add(savCim("Felületek"), BorderLayout.NORTH);
        helyisegFejlecCimke.setBorder(new EmptyBorder(4, 10, 2, 10));
        helyisegFejlecCimke.setForeground(SZURKE);
        helyisegFejlecCimke.setFont(BETU_VASTAG);
        fej.add(helyisegFejlecCimke, BorderLayout.SOUTH);
        eszkoz.add(fej, BorderLayout.NORTH);
        eszkoz.add(gombok, BorderLayout.SOUTH);

        nyilasCimke.setBorder(new EmptyBorder(0, 8, 4, 8));
        nyilasCimke.setForeground(HALVANY_SZOVEG);
        meretSugo.setBorder(new EmptyBorder(4, 8, 0, 8));
        meretSugo.setForeground(HALVANY_SZOVEG);
        kiirasCimke.setBorder(new EmptyBorder(2, 8, 2, 8));
        kiirasCimke.setForeground(HALVANY_SZOVEG);

        JPanel lab = new JPanel(new BorderLayout());
        lab.setOpaque(false);
        JPanel labFelso = new JPanel(new BorderLayout());
        labFelso.setOpaque(false);
        labFelso.add(kiirasCimke, BorderLayout.NORTH);
        labFelso.add(meretSugo, BorderLayout.SOUTH);
        lab.add(labFelso, BorderLayout.NORTH);
        lab.add(nyilasCimke, BorderLayout.SOUTH);

        JPanel panel = kartyaKeret();
        panel.add(eszkoz, BorderLayout.NORTH);
        panel.add(gorgeto(feluletTabla), BorderLayout.CENTER);
        panel.add(lab, BorderLayout.SOUTH);
        return panel;
    }

    private JPanel katalogusPanel() {
        kategoriaLista.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        kategoriaLista.setFixedCellHeight(30);
        kategoriaLista.setCellRenderer(new KategoriaRenderer());
        kategoriaLista.addListSelectionListener(e -> {
            if (e.getValueIsAdjusting()) {
                return;
            }
            tetelModell.fireTableDataChanged();
        });

        tetelKeres.setToolTipText("A kijelölt munkanemen belül szűr. Üresen a kategória minden tétele látszik.");
        tetelKeres.getDocument().addDocumentListener(new UresDoc() {
            @Override
            void valtozott() {
                tetelModell.fireTableDataChanged();
            }
        });

        tetelTabla.setRowHeight(28);
        tetelTabla.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        tetelTabla.setAutoResizeMode(JTable.AUTO_RESIZE_SUBSEQUENT_COLUMNS);
        tetelTabla.setToolTipText("Kattintás felveszi a tételt a kijelölt helyiségbe.");
        int[] szel = {72, 180, 48, 72};
        for (int i = 0; i < szel.length && i < tetelTabla.getColumnCount(); i++) {
            tetelTabla.getColumnModel().getColumn(i).setPreferredWidth(szel[i]);
        }
        DefaultTableCellRenderer jobb = new DefaultTableCellRenderer();
        jobb.setHorizontalAlignment(SwingConstants.RIGHT);
        tetelTabla.getColumnModel().getColumn(3).setCellRenderer(jobb);
        tablaFejlec(tetelTabla);
        tetelTabla.addMouseListener(new MouseAdapter() {
            @Override
            public void mouseClicked(MouseEvent e) {
                if (!SwingUtilities.isLeftMouseButton(e) || e.getClickCount() != 1) {
                    return;
                }
                int sor = tetelTabla.rowAtPoint(e.getPoint());
                if (sor < 0) {
                    return;
                }
                GipszNorma n = tetelModell.norma(sor);
                if (n != null) {
                    tetelFelvesz(n);
                }
            }
        });

        katalogusAllapot = new JLabel("Kattintás: a tétel a helyiség végére kerül.");
        katalogusAllapot.setForeground(HALVANY_SZOVEG);
        katalogusAllapot.setBorder(new EmptyBorder(0, 8, 4, 8));

        JPanel keresSor = new JPanel(new BorderLayout(6, 0));
        keresSor.setOpaque(false);
        keresSor.setBorder(new EmptyBorder(6, 6, 4, 6));
        keresSor.add(mezoCimke("Keresés"), BorderLayout.WEST);
        keresSor.add(tetelKeres, BorderLayout.CENTER);

        JPanel tetelEszkoz = new JPanel(new BorderLayout());
        tetelEszkoz.setOpaque(false);
        tetelEszkoz.add(savCim("Tételek"), BorderLayout.NORTH);
        tetelEszkoz.add(keresSor, BorderLayout.CENTER);
        tetelEszkoz.add(katalogusAllapot, BorderLayout.SOUTH);

        JPanel katOszlop = kartyaKeret();
        katOszlop.setPreferredSize(new Dimension(210, 200));
        katOszlop.add(savCim("Munkanem"), BorderLayout.NORTH);
        katOszlop.add(gorgeto(kategoriaLista), BorderLayout.CENTER);

        JPanel tetelGomb = new JPanel(new FlowLayout(FlowLayout.LEFT, 6, 4));
        tetelGomb.setOpaque(false);
        tetelGomb.add(gomb("Új tétel", this::ujTetel));
        tetelGomb.add(gomb("Tétel szerkesztése", this::tetelSzerkeszt));

        JPanel tetelOszlop = kartyaKeret();
        tetelOszlop.add(tetelEszkoz, BorderLayout.NORTH);
        tetelOszlop.add(gorgeto(tetelTabla), BorderLayout.CENTER);
        tetelOszlop.add(tetelGomb, BorderLayout.SOUTH);

        JSplitPane osztas = new JSplitPane(JSplitPane.HORIZONTAL_SPLIT, katOszlop, tetelOszlop);
        osztas.setResizeWeight(0);
        SwingUtilities.invokeLater(() -> osztas.setDividerLocation(200));

        JPanel panel = new JPanel(new BorderLayout());
        panel.setOpaque(false);
        panel.add(osztas, BorderLayout.CENTER);
        panel.setPreferredSize(new Dimension(420, 280));
        return panel;
    }

    private JPanel alsoSav() {
        keplet.setLineWrap(false);
        keplet.setEditable(false);
        keplet.setFont(new Font("Segoe UI", Font.PLAIN, 15));
        keplet.setBackground(new Color(255, 250, 244));
        keplet.setBorder(new EmptyBorder(4, 8, 4, 8));
        anyagLista.setEditable(false);
        anyagLista.setLineWrap(false);
        kiszallasKeplet.setEditable(false);
        bruttoErtek.putClientProperty("borotaBrutto", Boolean.TRUE);

        JScrollPane kepletGorgeto = new JScrollPane(keplet, JScrollPane.VERTICAL_SCROLLBAR_NEVER, JScrollPane.HORIZONTAL_SCROLLBAR_AS_NEEDED);
        kepletGorgeto.setPreferredSize(new Dimension(200, 34));
        kepletGorgeto.putClientProperty("borotaSzegely", Boolean.TRUE);

        JPanel kepletSor = new JPanel(new BorderLayout(8, 0));
        kepletSor.setOpaque(false);
        kepletSor.setBorder(new EmptyBorder(6, 8, 6, 8));
        JLabel kepletCim = mezoCimke("Képlet");
        kepletCim.setFont(BETU_VASTAG);
        kepletSor.add(kepletCim, BorderLayout.WEST);
        kepletSor.add(kepletGorgeto, BorderLayout.CENTER);

        JPanel szamok = new JPanel(new java.awt.GridLayout(1, 0, 8, 0));
        szamok.setOpaque(false);
        szamok.setBorder(new EmptyBorder(0, 8, 8, 8));
        szamok.add(ertekKartya("Anyag", anyagNettoErtek, false));
        szamok.add(ertekKartya("Munkadíj", munkadijErtek, false));
        szamok.add(ertekKartya("Beépített kiszállás", kiszallasErtek, false));
        szamok.add(ertekKartya("Nettó", nettoErtek, false));
        szamok.add(ertekKartya("Áfa", afaErtek, false));
        szamok.add(ertekKartya("Bruttó", bruttoErtek, true));
        osszesitoSzamok = szamok;
        anyagKedvezmenyKartya = ertekKartya("Anyag kedvezmény", anyagKedvezmenyErtek, false);
        munkadijKedvezmenyKartya = ertekKartya("Munkadíj kedvezmény", munkadijKedvezmenyErtek, false);
        if (anyagKedvezmenyKartya.getComponentCount() > 0 && anyagKedvezmenyKartya.getComponent(0) instanceof JLabel) {
            anyagKedvezmenyCim = (JLabel) anyagKedvezmenyKartya.getComponent(0);
        }
        if (munkadijKedvezmenyKartya.getComponentCount() > 0 && munkadijKedvezmenyKartya.getComponent(0) instanceof JLabel) {
            munkadijKedvezmenyCim = (JLabel) munkadijKedvezmenyKartya.getComponent(0);
        }

        belsoInfo.setForeground(HALVANY_SZOVEG);
        belsoInfo.setBorder(new EmptyBorder(0, 8, 4, 8));
        JPanel szamDoboz = new JPanel(new BorderLayout());
        szamDoboz.setOpaque(false);
        szamDoboz.add(belsoInfo, BorderLayout.NORTH);
        szamDoboz.add(szamok, BorderLayout.CENTER);

        JPanel also = kartyaKeret();
        also.add(kepletSor, BorderLayout.NORTH);
        also.add(szamDoboz, BorderLayout.CENTER);
        return also;
    }

    private void fejFigyelo() {
        DocumentListener figyelo = new UresDoc() {
            @Override
            void valtozott() {
                if (hangos()) {
                    szamolEsFrissit();
                }
            }
        };
        for (JTextField mezo : new JTextField[]{
            nevMezo, megrendeloMezo, helyszinMezo, datumMezo, ervenyesMezo,
            utazasMezo, oradijMezo, anyagKedvezmenyMezo, munkadijKedvezmenyMezo, afaMezo, letszamMezo, napiOraMezo,
            haszonMezo, vizszintesMezo, emeletMezo, megjegyzesMezo
        }) {
            mezo.getDocument().addDocumentListener(figyelo);
        }
    }

    private void helyisegFigyelo() {
        DocumentListener figyelo = new UresDoc() {
            @Override
            void valtozott() {
                if (hangos()) {
                    helyisegMezoMent();
                }
            }
        };
        helyisegNev.getDocument().addDocumentListener(figyelo);
        belmagassagMezo.getDocument().addDocumentListener(figyelo);
        hordasMezo.getDocument().addDocumentListener(figyelo);
        helyisegOradijMezo.getDocument().addDocumentListener(figyelo);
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
            telepitBezaroFul(idx);
            foAblak.repaint();
        }
        setVisible(true);
        programKinagyit();
    }

    /** A fő ablakot nagyítja ki. A startlap füle és a fejléc marad, a már maximális állapotot nem kapcsolja vissza. */
    private void programKinagyit() {
        if (foAblak == null) {
            return;
        }
        int allapot = foAblak.getExtendedState();
        if ((allapot & java.awt.Frame.MAXIMIZED_BOTH) != java.awt.Frame.MAXIMIZED_BOTH) {
            foAblak.setExtendedState(allapot | java.awt.Frame.MAXIMIZED_BOTH);
        }
        SwingUtilities.invokeLater(() -> {
            if (getDesktopPane() != null && !isMaximum()) {
                try {
                    setMaximum(true);
                } catch (java.beans.PropertyVetoException ex) {
                    // A fül nézet a lap tartalmát tölti ki, a fülsort nem takarja.
                }
            }
            Container szulo = getParent();
            if (szulo != null) {
                szulo.revalidate();
            }
            revalidate();
        });
    }

    private void telepitBezaroFul(int idx) {
        JPanel ful = new JPanel(new FlowLayout(FlowLayout.LEFT, 4, 0));
        ful.setOpaque(false);
        fulCim = new JLabel(getTitle());
        JButton x = new JButton("✕");
        x.setMargin(new Insets(0, 4, 0, 4));
        x.setFocusable(false);
        x.setToolTipText("Ablak bezárása");
        x.addActionListener(e -> bezar());
        ful.add(fulCim);
        ful.add(x);
        KezeloFelulet.ValtoAblak.setTabComponentAt(idx, ful);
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
            // dispose alább
        }
        dispose();
        if (foAblak != null) {
            foAblak.repaint();
        }
    }

    private void hatterToltes() {
        setTitle("Kalkulációkészítés — betöltés");
        if (fulCim != null) {
            fulCim.setText(getTitle());
        }
        Thread szal = new Thread(() -> {
            try {
                GipszTarolo betoltott = new GipszTarolo(foAblak.mysql);
                betoltott.biztositTablakEsAlapadatok();
                GipszBeallitas beall = betoltott.beallitas();
                List<GipszNorma> mind = betoltott.mindenNormaKalkulaciohoz();
                SwingUtilities.invokeLater(() -> toltesKesz(betoltott, beall, mind));
            } catch (RuntimeException ex) {
                SwingUtilities.invokeLater(() -> hiba(ex));
            }
        }, "gipsz-arajanlat-toltes");
        szal.setDaemon(true);
        szal.start();
    }

    private void toltesKesz(GipszTarolo betoltott, GipszBeallitas beall, List<GipszNorma> mind) {
        tarolo = betoltott;
        beallitas = beall == null ? new GipszBeallitas() : beall;
        normakMind = mind == null ? new ArrayList<>() : mind;
        normak = new ArrayList<>();
        for (GipszNorma n : normakMind) {
            if (n != null && n.aktiv) {
                normak.add(n);
            }
        }
        setTitle("Kalkulációkészítés");
        if (fulCim != null) {
            fulCim.setText(getTitle());
        }
        if (nyitoAjanlat != null) {
            GipszArajanlat kesz = nyitoAjanlat;
            nyitoAjanlat = null;
            if (kesz.id > 0) {
                ajanlat = kesz;
                faPotlas(ajanlat);
                urlapToltes();
            } else {
                elokeszitettAjanlat(kesz);
            }
        } else {
            ujAjanlat();
        }
    }

    private void elokeszitettAjanlat(GipszArajanlat kesz) {
        szerkesztesLezar();
        kesz.id = 0;
        if (kesz.datum == null) {
            kesz.datum = java.sql.Date.valueOf(LocalDate.now());
        }
        if (kesz.ervenyesNap <= 0) {
            kesz.ervenyesNap = ERVENYESSEG_ALAP_NAP;
        }
        if (kesz.oradij <= 0 && beallitas != null) {
            kesz.oradij = beallitas.oradij;
        }
        if (kesz.afaSzazalek <= 0 && beallitas != null) {
            kesz.afaSzazalek = beallitas.afaSzazalek;
        }
        if (kesz.napiOra <= 0) {
            kesz.napiOra = beallitas == null || beallitas.napiOra <= 0 ? 8 : beallitas.napiOra;
        }
        if (kesz.letszam < 1) {
            kesz.letszam = beallitas == null || beallitas.letszam < 1 ? 2 : beallitas.letszam;
        }
        if (kesz.haszonSzazalek == 0 && beallitas != null) {
            kesz.haszonSzazalek = beallitas.haszonSzazalek;
        }
        if (kesz.helyisegek == null) {
            kesz.helyisegek = new ArrayList<>();
        }
        ajanlat = kesz;
        urlapToltes();
        String cim = kesz.nev == null || kesz.nev.isBlank() ? "Kalkulációkészítés" : "Kalkulációkészítés — " + kesz.nev;
        setTitle(cim);
        if (fulCim != null) {
            fulCim.setText(getTitle());
        }
    }

    private void ujAjanlatKerdes() {
        if (vanTartalom() && !igenNem("Az aktuális ajánlat a képernyőn elvész, ha nincs mentve. Új ajánlatot nyit?")) {
            return;
        }
        ujAjanlat();
    }

    private void ujAjanlat() {
        szerkesztesLezar();
        ajanlat = new GipszArajanlat();
        ajanlat.helyisegek = new ArrayList<>();
        ajanlat.nev = "";
        ajanlat.megrendelo = "";
        ajanlat.helyszin = "";
        ajanlat.megjegyzes = "";
        ajanlat.datum = java.sql.Date.valueOf(LocalDate.now());
        ajanlat.ervenyesNap = ERVENYESSEG_ALAP_NAP;
        ajanlat.utazasKm = 0;
        ajanlat.kedvezmenySzazalek = 0;
        ajanlat.oradij = beallitas == null ? 0 : beallitas.oradij;
        ajanlat.afaSzazalek = beallitas == null ? 27 : beallitas.afaSzazalek;
        ajanlat.letszam = beallitas == null || beallitas.letszam < 1 ? 2 : beallitas.letszam;
        ajanlat.haszonSzazalek = beallitas == null ? 0 : beallitas.haszonSzazalek;
        ajanlat.napiOra = beallitas == null || beallitas.napiOra <= 0 ? 8 : beallitas.napiOra;
        ajanlat.tipus = "Árajánlat";
        urlapToltes();
    }

    private void helyisegHozzaadCsendben(String nev, double belmagassag, double hordas) {
        GipszHelyiseg h = new GipszHelyiseg();
        h.nev = nev;
        h.belmagassagM = belmagassag;
        h.hordasiTavolsagM = hordas;
        h.sorrend = ajanlat.helyisegek.size();
        h.feluletek = new ArrayList<>();
        ajanlat.helyisegek.add(h);
    }

    private void megnyitas() {
        if (tarolo == null) {
            hiba("Az adattár nem elérhető.");
            return;
        }
        if (vanTartalom() && !igenNem("A képernyőn lévő ajánlat helyére egy mentett ajánlat kerül. Folytatja?")) {
            return;
        }
        List<GipszTarolo.MunkaSor> munkak;
        List<GipszArajanlat> fejek;
        try {
            munkak = tarolo.listazMunkak();
            fejek = tarolo.fejek();
        } catch (Exception ex) {
            hiba(ex);
            return;
        }
        if (!vanMentettAjanlat(munkak, fejek)) {
            info("Még nincs mentett ajánlat.");
            return;
        }
        Integer id = fejValasztas(munkak, fejek);
        if (id == null) {
            return;
        }
        try {
            GipszArajanlat betoltott = tarolo.betolt(id);
            if (betoltott == null) {
                hiba("Az ajánlat nem tölthető be.");
                return;
            }
            ajanlat = betoltott;
            faPotlas(ajanlat);
            urlapToltes();
        } catch (Exception ex) {
            hiba(ex);
        }
    }

    private Integer fejValasztas(List<GipszTarolo.MunkaSor> munkak, List<GipszArajanlat> fejek) {
        JTree fa = new JTree(new DefaultTreeModel(ajanlatFa(munkak, fejek, "")));
        fa.setRootVisible(false);
        fa.setShowsRootHandles(true);
        fa.setRowHeight(22);
        fa.setCellRenderer(new DefaultTreeCellRenderer() {
            @Override
            public Component getTreeCellRendererComponent(JTree tree, Object value, boolean selected, boolean expanded,
                    boolean leaf, int row, boolean hasFocus) {
                super.getTreeCellRendererComponent(tree, value, selected, expanded, leaf, row, hasFocus);
                if (value instanceof DefaultMutableTreeNode) {
                    Object adat = ((DefaultMutableTreeNode) value).getUserObject();
                    if (adat instanceof GipszArajanlat) {
                        setText(fejFelirat((GipszArajanlat) adat));
                    } else if (adat instanceof GipszTarolo.MunkaSor) {
                        setText(munkaFelirat((GipszTarolo.MunkaSor) adat));
                    } else if (adat != null) {
                        setText(String.valueOf(adat));
                    }
                }
                return this;
            }
        });
        final Integer[] valasztott = new Integer[1];
        JDialog dialog = new JDialog(SwingUtilities.getWindowAncestor(this), "Mentett ajánlat", Dialog.ModalityType.APPLICATION_MODAL);
        JButton ok = new JButton("Megnyitás");
        ok.addActionListener(e -> {
            Integer id = faAjanlatId(fa);
            if (id == null) {
                JOptionPane.showMessageDialog(dialog, "Válasszon egy mentett ajánlatot.",
                        "Mentett ajánlat", JOptionPane.INFORMATION_MESSAGE);
                return;
            }
            valasztott[0] = id;
            dialog.dispose();
        });
        fa.addMouseListener(new MouseAdapter() {
            @Override
            public void mouseClicked(MouseEvent e) {
                if (e.getClickCount() == 2 && faAjanlatId(fa) != null) {
                    ok.doClick();
                }
            }
        });
        JTextField keres = new JTextField();
        keres.getDocument().addDocumentListener(new DocumentListener() {
            private void szur() {
                String q = keres.getText() == null ? "" : keres.getText().trim().toLowerCase(HU);
                ((DefaultTreeModel) fa.getModel()).setRoot(ajanlatFa(munkak, fejek, q));
                if (q.isEmpty()) {
                    return;
                }
                Object gyoker = fa.getModel().getRoot();
                if (gyoker instanceof DefaultMutableTreeNode) {
                    agatNyit((DefaultMutableTreeNode) gyoker, fa);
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
        JButton torol = new JButton("Törlés");
        torol.addActionListener(e -> ajanlatTorlesListabol(dialog, fa, keres, munkak, fejek));
        JButton megse = new JButton("Mégse");
        megse.addActionListener(e -> dialog.dispose());
        JPanel gombok = new JPanel(new FlowLayout(FlowLayout.RIGHT));
        gombok.add(torol);
        gombok.add(megse);
        gombok.add(ok);
        JPanel kozep = new JPanel(new BorderLayout(0, 6));
        kozep.setBorder(new EmptyBorder(8, 8, 8, 8));
        kozep.add(keres, BorderLayout.NORTH);
        kozep.add(new JScrollPane(fa), BorderLayout.CENTER);
        dialog.getContentPane().add(kozep, BorderLayout.CENTER);
        dialog.getContentPane().add(gombok, BorderLayout.SOUTH);
        dialog.setSize(560, 480);
        dialog.setLocationRelativeTo(SwingUtilities.getWindowAncestor(this));
        dialog.setVisible(true);
        return valasztott[0];
    }

    private void ajanlatTorlesListabol(JDialog dialog, JTree fa, JTextField keres,
            List<GipszTarolo.MunkaSor> munkak, List<GipszArajanlat> fejek) {
        GipszArajanlat fej = faAjanlat(fa);
        if (fej == null || fej.id <= 0) {
            JOptionPane.showMessageDialog(dialog, "Válasszon egy mentett ajánlatot.",
                    "Törlés", JOptionPane.INFORMATION_MESSAGE);
            return;
        }
        if (!torlesKerdes(dialog, "Törli ezt az ajánlatot?\n" + fejFelirat(fej))) {
            return;
        }
        try {
            tarolo.torolArajanlat(fej.id);
        } catch (Exception ex) {
            hiba(ex);
            return;
        }
        int torolt = fej.id;
        if (fejek != null) {
            fejek.removeIf(a -> a != null && a.id == torolt);
        }
        jelolTorolt(foAblak, torolt);
        String q = keres.getText() == null ? "" : keres.getText().trim().toLowerCase(HU);
        ((DefaultTreeModel) fa.getModel()).setRoot(ajanlatFa(munkak, fejek, q));
        if (!q.isEmpty()) {
            Object gyoker = fa.getModel().getRoot();
            if (gyoker instanceof DefaultMutableTreeNode) {
                agatNyit((DefaultMutableTreeNode) gyoker, fa);
            }
        }
        if (foAblak != null) {
            foAblak.AblakFrissit("MunkaAdatlap");
        }
    }

    private void torles() {
        if (tarolo == null) {
            hiba("Az adattár nem elérhető.");
            return;
        }
        if (ajanlat == null || ajanlat.id <= 0) {
            info("Ez az ajánlat még nincs elmentve.");
            return;
        }
        if (!torlesKerdes(this, "Törli ezt az ajánlatot?\n" + fejFelirat(ajanlat))) {
            return;
        }
        try {
            int id = ajanlat.id;
            tarolo.torolArajanlat(id);
            jelolTorolt(foAblak, id);
            info("Az ajánlat törölve. A képernyőn lévő adat nincs elmentve.");
            if (foAblak != null) {
                foAblak.AblakFrissit("MunkaAdatlap");
            }
        } catch (Exception ex) {
            hiba(ex);
        }
    }

    /** Ha a törölt rekord éppen meg van nyitva, a következő mentés új ajánlatot hoz létre. */
    public void ajanlatTorolve(int id) {
        if (ajanlat != null && ajanlat.id == id) {
            ajanlat.id = 0;
        }
    }

    private boolean torlesKerdes(Component szulo, String kerdes) {
        int valasz = JOptionPane.showOptionDialog(szulo, kerdes, "Törlés",
                JOptionPane.YES_NO_OPTION, JOptionPane.QUESTION_MESSAGE, null,
                new Object[]{"Igen", "Nem"}, "Nem");
        return valasz == JOptionPane.YES_OPTION;
    }

    private static GipszArajanlat faAjanlat(JTree fa) {
        Object utolso = fa.getLastSelectedPathComponent();
        if (!(utolso instanceof DefaultMutableTreeNode)) {
            return null;
        }
        Object adat = ((DefaultMutableTreeNode) utolso).getUserObject();
        if (adat instanceof GipszArajanlat && ((GipszArajanlat) adat).id > 0) {
            return (GipszArajanlat) adat;
        }
        return null;
    }

    private static Integer faAjanlatId(JTree fa) {
        GipszArajanlat fej = faAjanlat(fa);
        return fej == null ? null : fej.id;
    }

    private static void agatNyit(DefaultMutableTreeNode csomo, JTree fa) {
        for (int i = 0; i < csomo.getChildCount(); i++) {
            DefaultMutableTreeNode ag = (DefaultMutableTreeNode) csomo.getChildAt(i);
            if (ag.getChildCount() > 0) {
                fa.expandPath(new TreePath(ag.getPath()));
                agatNyit(ag, fa);
            }
        }
    }

    private DefaultMutableTreeNode ajanlatFa(List<GipszTarolo.MunkaSor> munkak, List<GipszArajanlat> fejek, String szuro) {
        Map<Integer, List<GipszArajanlat>> szerint = new LinkedHashMap<>();
        List<GipszArajanlat> nincsMunka = new ArrayList<>();
        if (fejek != null) {
            for (GipszArajanlat fej : fejek) {
                if (fej == null) {
                    continue;
                }
                if (fej.munkaid == null || fej.munkaid <= 0) {
                    nincsMunka.add(fej);
                } else {
                    szerint.computeIfAbsent(fej.munkaid, id -> new ArrayList<>()).add(fej);
                }
            }
        }
        String q = szuro == null ? "" : szuro;
        Map<Integer, List<GipszTarolo.MunkaSor>> allapotok = new LinkedHashMap<>();
        for (int allapot = 0; allapot < ALLAPOT_NEVEK.length; allapot++) {
            allapotok.put(allapot, new ArrayList<>());
        }
        List<GipszTarolo.MunkaSor> egyeb = new ArrayList<>();
        List<GipszArajanlat> archivAjanlatok = new ArrayList<>();
        if (munkak != null) {
            for (GipszTarolo.MunkaSor sor : munkak) {
                if (sor == null) {
                    continue;
                }
                if (sor.allapot == Funkciok.MUNKA_ALLAPOT_ARCHIV) {
                    List<GipszArajanlat> ajanlatok = szerint.get(sor.id);
                    if (ajanlatok != null) {
                        for (GipszArajanlat fej : ajanlatok) {
                            if (q.isEmpty() || fejIllik(fej, sor, q)) {
                                archivAjanlatok.add(fej);
                            }
                        }
                    }
                    continue;
                }
                if (!munkaLatszik(sor, szerint.get(sor.id), q)) {
                    continue;
                }
                if (sor.allapot >= 0 && sor.allapot < ALLAPOT_NEVEK.length) {
                    allapotok.get(sor.allapot).add(sor);
                } else {
                    egyeb.add(sor);
                }
            }
        }
        Comparator<GipszTarolo.MunkaSor> rendezo = Comparator
                .comparing((GipszTarolo.MunkaSor s) -> s.nev == null ? "" : s.nev, String.CASE_INSENSITIVE_ORDER)
                .thenComparingInt(s -> s.id);
        DefaultMutableTreeNode gyoker = new DefaultMutableTreeNode("Munkák");
        nincsMunkaCsoport(gyoker, "Munkához nem rendelt", nincsMunka, q);
        nincsMunkaCsoport(gyoker, "Ajánlatok archív munkán", archivAjanlatok, "");
        for (Map.Entry<Integer, List<GipszTarolo.MunkaSor>> bejegyzes : allapotok.entrySet()) {
            ajanlatAllapot(gyoker, ALLAPOT_NEVEK[bejegyzes.getKey()], bejegyzes.getValue(), rendezo, szerint, q);
        }
        ajanlatAllapot(gyoker, "Egyéb állapot", egyeb, rendezo, szerint, q);
        return gyoker;
    }

    private void ajanlatAllapot(DefaultMutableTreeNode gyoker, String cim, List<GipszTarolo.MunkaSor> lista,
            Comparator<GipszTarolo.MunkaSor> rendezo, Map<Integer, List<GipszArajanlat>> szerint, String q) {
        if (lista == null || lista.isEmpty()) {
            return;
        }
        Map<String, List<GipszTarolo.MunkaSor>> csoport = new LinkedHashMap<>();
        for (GipszTarolo.MunkaSor sor : lista) {
            csoport.computeIfAbsent(kivitelezoCsoport(sor), kulcs -> new ArrayList<>()).add(sor);
        }
        List<String> nevek = new ArrayList<>(csoport.keySet());
        nevek.sort((a, b) -> {
            if (SAJAT_GENERAL.equals(a)) {
                return SAJAT_GENERAL.equals(b) ? 0 : -1;
            }
            if (SAJAT_GENERAL.equals(b)) {
                return 1;
            }
            return a.compareToIgnoreCase(b);
        });
        DefaultMutableTreeNode allapot = new DefaultMutableTreeNode(cim);
        for (String nev : nevek) {
            List<GipszTarolo.MunkaSor> munkak = csoport.get(nev);
            if (munkak == null || munkak.isEmpty()) {
                continue;
            }
            munkak.sort(rendezo);
            DefaultMutableTreeNode kivitelezo = new DefaultMutableTreeNode(nev);
            for (GipszTarolo.MunkaSor sor : munkak) {
                DefaultMutableTreeNode munka = new DefaultMutableTreeNode(sor);
                List<GipszArajanlat> ajanlatok = szerint.get(sor.id);
                boolean munkaTalalat = q.isEmpty()
                        || munkaFelirat(sor).toLowerCase(HU).contains(q)
                        || nev.toLowerCase(HU).contains(q);
                if (ajanlatok != null) {
                    for (GipszArajanlat fej : ajanlatok) {
                        if (munkaTalalat || fejIllik(fej, sor, q)) {
                            munka.add(new DefaultMutableTreeNode(fej));
                        }
                    }
                }
                if (munka.getChildCount() > 0) {
                    kivitelezo.add(munka);
                }
            }
            if (kivitelezo.getChildCount() > 0) {
                allapot.add(kivitelezo);
            }
        }
        if (allapot.getChildCount() > 0) {
            gyoker.add(allapot);
        }
    }

    private void nincsMunkaCsoport(DefaultMutableTreeNode gyoker, String cim, List<GipszArajanlat> lista, String q) {
        if (lista == null || lista.isEmpty()) {
            return;
        }
        DefaultMutableTreeNode csoport = new DefaultMutableTreeNode(cim);
        String szuro = q == null ? "" : q;
        for (GipszArajanlat fej : lista) {
            if (szuro.isEmpty() || fejFelirat(fej).toLowerCase(HU).contains(szuro)) {
                csoport.add(new DefaultMutableTreeNode(fej));
            }
        }
        if (csoport.getChildCount() > 0) {
            gyoker.add(csoport);
        }
    }

    private boolean munkaLatszik(GipszTarolo.MunkaSor sor, List<GipszArajanlat> ajanlatok, String q) {
        if (ajanlatok == null || ajanlatok.isEmpty()) {
            return false;
        }
        if (q == null || q.isEmpty()) {
            return true;
        }
        if (munkaFelirat(sor).toLowerCase(HU).contains(q) || kivitelezoCsoport(sor).toLowerCase(HU).contains(q)) {
            return true;
        }
        for (GipszArajanlat fej : ajanlatok) {
            if (fejIllik(fej, sor, q)) {
                return true;
            }
        }
        return false;
    }

    private boolean vanMentettAjanlat(List<GipszTarolo.MunkaSor> munkak, List<GipszArajanlat> fejek) {
        if (fejek != null) {
            for (GipszArajanlat fej : fejek) {
                if (fej != null && (fej.munkaid == null || fej.munkaid <= 0)) {
                    return true;
                }
            }
        }
        if (munkak == null || fejek == null) {
            return false;
        }
        for (GipszTarolo.MunkaSor sor : munkak) {
            if (sor == null) {
                continue;
            }
            for (GipszArajanlat fej : fejek) {
                if (fej != null && fej.munkaid != null && fej.munkaid == sor.id) {
                    return true;
                }
            }
        }
        return false;
    }

    private boolean fejIllik(GipszArajanlat fej, GipszTarolo.MunkaSor sor, String q) {
        String szoveg = (fejFelirat(fej) + " " + (sor == null ? "" : munkaFelirat(sor))).toLowerCase(HU);
        return szoveg.contains(q);
    }

    private boolean mentes() {
        if (tarolo == null) {
            hiba("Az adattár nem elérhető.");
            return false;
        }
        szerkesztesLezar();
        if (!datumMezoRendben()) {
            hiba("A dátum éééé-hh-nn formátumú legyen.");
            return false;
        }
        if (ajanlat == null) {
            info("Nincs megnyitott árajánlat.");
            return false;
        }
        fejOlvas();
        if (!nevBiztos("Ajánlat neve", ajanlat.id <= 0)) {
            return false;
        }
        try {
            int id = tarolo.mentesArajanlat(ajanlat);
            mentettBetolt(id, "Ajánlat mentve. Azonosító: " + id);
            return true;
        } catch (Exception ex) {
            hiba(ex);
            return false;
        }
    }

    private void mentesMaskent() {
        if (tarolo == null) {
            hiba("Az adattár nem elérhető.");
            return;
        }
        if (ajanlat == null) {
            info("Nincs megnyitott árajánlat.");
            return;
        }
        szerkesztesLezar();
        if (!datumMezoRendben()) {
            hiba("A dátum éééé-hh-nn formátumú legyen.");
            return;
        }
        fejOlvas();
        String alap = ajanlat.nev == null ? "" : ajanlat.nev.trim();
        String kert = nevKerdes("Új ajánlat neve", alap.isEmpty() ? "másolat" : alap + " másolat");
        if (kert == null || kert.isBlank()) {
            return;
        }
        ajanlat.nev = kert.trim();
        nevMezo.setText(ajanlat.nev);
        try {
            int id = tarolo.mentesMaskent(ajanlat);
            mentettBetolt(id, "Új ajánlat mentve. Azonosító: " + id);
        } catch (Exception ex) {
            hiba(ex);
        }
    }

    /** Üres névvel nem ment. Új rekordnál csak akkor kérdez, ha a mező üres. */
    private boolean nevBiztos(String cim, boolean kerdezHaUres) {
        String nev = ajanlat.nev == null ? "" : ajanlat.nev.trim();
        if (!nev.isEmpty()) {
            ajanlat.nev = nev;
            return true;
        }
        if (!kerdezHaUres) {
            info("Az ajánlat neve nem lehet üres.");
            return false;
        }
        String kert = nevKerdes(cim, "");
        if (kert == null || kert.isBlank()) {
            return false;
        }
        ajanlat.nev = kert.trim();
        nevMezo.setText(ajanlat.nev);
        return true;
    }

    private String nevKerdes(String cim, String alap) {
        Object valasz = JOptionPane.showInputDialog(this, cim, cim, JOptionPane.PLAIN_MESSAGE, null, null, alap);
        if (valasz == null) {
            return null;
        }
        return String.valueOf(valasz).trim();
    }

    private void mentettBetolt(int id, String uzenet) {
        ajanlat.id = id;
        GipszArajanlat betoltott = tarolo.betolt(id);
        if (betoltott != null) {
            ajanlat = betoltott;
            faPotlas(ajanlat);
            urlapToltes();
        }
        info(uzenet);
    }

    private boolean mentesKerdes(String cim) {
        int valasz = JOptionPane.showOptionDialog(this, "Mentsük az ajánlatot?", cim,
                JOptionPane.YES_NO_CANCEL_OPTION, JOptionPane.QUESTION_MESSAGE, null,
                new Object[]{"Igen", "Nem", "Mégse"}, "Igen");
        if (valasz == JOptionPane.YES_OPTION) {
            return mentes();
        }
        return valasz == JOptionPane.NO_OPTION;
    }

    private void belsoAblak() {
        if (ajanlat == null) {
            info("Nincs megnyitott árajánlat.");
            return;
        }
        szamolEsFrissit();
        JTextArea szoveg = new JTextArea(belsoSzoveg());
        szoveg.setEditable(false);
        szoveg.setLineWrap(true);
        szoveg.setWrapStyleWord(true);
        szoveg.setFont(BETU);
        szoveg.setCaretPosition(0);
        JDialog dialog = new JDialog(SwingUtilities.getWindowAncestor(this), "Belső kalkuláció",
                Dialog.ModalityType.APPLICATION_MODAL);
        JButton pdf = new JButton("PDF");
        pdf.addActionListener(e -> belsoPdf());
        JButton bezar = new JButton("Bezárás");
        bezar.addActionListener(e -> dialog.dispose());
        JPanel gombok = new JPanel(new FlowLayout(FlowLayout.RIGHT));
        gombok.add(pdf);
        gombok.add(bezar);
        JPanel tartalom = new JPanel(new BorderLayout(0, 6));
        tartalom.setBorder(new EmptyBorder(8, 8, 8, 8));
        tartalom.add(new JScrollPane(szoveg), BorderLayout.CENTER);
        tartalom.add(gombok, BorderLayout.SOUTH);
        dialog.setContentPane(tartalom);
        dialog.setSize(760, 640);
        dialog.setLocationRelativeTo(SwingUtilities.getWindowAncestor(this));
        dialog.setVisible(true);
    }

    private String belsoSzoveg() {
        if (eredmeny == null) {
            return "Nincs számítás.";
        }
        StringBuilder szoveg = new StringBuilder();
        szoveg.append("Létszám: ").append(eredmeny.letszam).append(" fő\n");
        szoveg.append("Napi óra: ").append(szam(eredmeny.napiOra)).append("\n");
        szoveg.append("Összes óra: ").append(szam(eredmeny.osszOra)).append("\n");
        szoveg.append("Munkanap: ").append(eredmeny.munkanap).append("\n");
        szoveg.append("Emelet: ").append(emeletFelirat(eredmeny)).append(", szorzó ").append(szam(eredmeny.emeletSzorzo)).append("\n");
        szoveg.append("Kiszállás: ").append(eredmeny.utazasKeplet == null ? "" : eredmeny.utazasKeplet).append("\n\n");
        List<GipszSorEredmeny> belsoSorok = eredmeny.belsoSorok != null && !eredmeny.belsoSorok.isEmpty()
                ? eredmeny.belsoSorok : eredmeny.sorok;
        if (belsoSorok != null) {
            for (GipszSorEredmeny sor : belsoSorok) {
                if (sor == null) {
                    continue;
                }
                String hely = sor.helyiseg == null ? "" : sor.helyiseg.trim();
                szoveg.append(hely.isEmpty() ? "" : hely + " – ");
                szoveg.append(sor.megnevezes == null ? "" : sor.megnevezes).append("\n");
                szoveg.append("Mennyiség: ").append(szam(sor.mennyiseg)).append(' ')
                        .append(sor.egyseg == null ? "" : sor.egyseg);
                szoveg.append("    óra: ").append(szam(sor.ora));
                szoveg.append("    magasság: ").append(szam(sor.magassagM)).append(" m × ").append(szam(sor.magassagSzorzo));
                szoveg.append("    vízszintes hordás: ").append(szam(sor.tavolsagM)).append(" m × ").append(szam(sor.tavolsagSzorzo));
                szoveg.append("    emelet: ").append(szam(sor.emeletSzorzo));
                szoveg.append("    alak: ").append(szam(sor.alakSzorzo)).append("\n");
                szoveg.append(sor.keplet == null ? "" : sor.keplet).append("\n\n");
            }
        }
        szoveg.append("Hulladék: ").append(m3(eredmeny.hulladekM3)).append(" m3");
        szoveg.append(" (bontásból ").append(m3(eredmeny.bontasM3));
        szoveg.append(", építésből ").append(m3(eredmeny.epitesM3)).append(")\n");
        szoveg.append("Konténer: ").append(eredmeny.kontenerDb).append(" db, ").append(ft(eredmeny.kontenerDij)).append("\n");
        szoveg.append("Pakolás: ").append(ft(eredmeny.pakolasDij)).append("\n");
        szoveg.append("Elszállítás: ").append(ft(eredmeny.elszallitasDij)).append("\n");
        if (!eredmeny.hulladekElszallitas) {
            szoveg.append("A kapcsoló ki van, a vevői ajánlaton nincs hulladéksor.\n");
        }
        return szoveg.toString();
    }

    private void pdf() {
        if (!mentesKerdes("PDF")) {
            return;
        }
        export("pdf");
    }

    private void belsoPdf() {
        if (!mentesKerdes("Belső kalkuláció")) {
            return;
        }
        szerkesztesLezar();
        if (!datumMezoRendben()) {
            hiba("A dátum éééé-hh-nn formátumú legyen.");
            return;
        }
        szamolEsFrissit();
        if (ajanlat == null || eredmeny == null || beallitas == null) {
            hiba("Az export előtt a számítás nem készült el.");
            return;
        }
        if (!euroKimenetRendben()) {
            return;
        }
        JFileChooser valaszto = new JFileChooser();
        valaszto.setDialogTitle("Belső kalkuláció PDF");
        File javasolt = belsoFajl();
        if (javasolt.getParentFile() != null) {
            valaszto.setCurrentDirectory(javasolt.getParentFile());
        }
        valaszto.setSelectedFile(javasolt);
        valaszto.setFileFilter(new FileNameExtensionFilter("PDF", "pdf"));
        if (valaszto.showSaveDialog(this) != JFileChooser.APPROVE_OPTION) {
            return;
        }
        File file = kiterjesztes(valaszto.getSelectedFile(), ".pdf");
        try {
            GipszPdf.mentBelso(ajanlat, eredmeny, beallitas, file);
            info("Belső kalkuláció mentve:\n" + file.getAbsolutePath());
        } catch (Exception ex) {
            hiba(ex);
        }
    }

    private void excel() {
        if (!mentesKerdes("Excel")) {
            return;
        }
        export("xlsx");
    }

    private void export(String kit) {
        szerkesztesLezar();
        if (!datumMezoRendben()) {
            hiba("A dátum éééé-hh-nn formátumú legyen.");
            return;
        }
        szamolEsFrissit();
        if (ajanlat == null || eredmeny == null || beallitas == null) {
            hiba("Az export előtt a számítás nem készült el.");
            return;
        }
        if (!euroKimenetRendben()) {
            return;
        }
        JFileChooser valaszto = new JFileChooser();
        boolean pdf = "pdf".equals(kit);
        valaszto.setDialogTitle(ajanlat.dokumentumCim() + (pdf ? " PDF" : " Excel"));
        File javasolt = exportFajl(kit);
        if (javasolt.getParentFile() != null) {
            valaszto.setCurrentDirectory(javasolt.getParentFile());
        }
        valaszto.setSelectedFile(javasolt);
        valaszto.setFileFilter(new FileNameExtensionFilter(pdf ? "PDF" : "Excel", kit));
        if (valaszto.showSaveDialog(this) != JFileChooser.APPROVE_OPTION) {
            return;
        }
        File file = kiterjesztes(valaszto.getSelectedFile(), "." + kit);
        try {
            if (pdf) {
                GipszPdf.ment(ajanlat, eredmeny, beallitas, file);
            } else {
                GipszExcel.ment(ajanlat, eredmeny, beallitas, file);
            }
            info((pdf ? "PDF" : "Excel") + " mentve:\n" + file.getAbsolutePath());
        } catch (Exception ex) {
            hiba(ex);
        }
    }

    private void normakMegnyit() {
        szerkesztesLezar();
        JPopupMenu menu = new JPopupMenu();
        JMenuItem gipsz = new JMenuItem("Gipszkarton normák");
        gipsz.addActionListener(e -> gipszNormakMegnyit());
        menu.add(gipsz);
        JMenuItem anyag = new JMenuItem("Szakági anyagok");
        anyag.addActionListener(e -> szakagiAnyagokMegnyit());
        menu.add(anyag);
        JMenuItem munka = new JMenuItem("Szakági munkadíj normák");
        munka.addActionListener(e -> szakagiMunkadijNormakMegnyit());
        menu.add(munka);
        JComponent forras = normakGomb != null ? normakGomb : this;
        menu.show(forras, 0, forras.getHeight());
    }

    private void gipszNormakMegnyit() {
        try {
            GipszNormaAblak ablak = new GipszNormaAblak(foAblak, this::normakUjratolt);
            ablak.setVisible(true);
        } catch (Exception ex) {
            hiba(ex);
        }
    }

    private void szakagiAnyagokMegnyit() {
        try {
            new SzakagiAnyagAblak(foAblak);
        } catch (Exception ex) {
            hiba(ex);
        }
    }

    private void szakagiMunkadijNormakMegnyit() {
        try {
            new SzakagiNormaAblak(foAblak);
        } catch (Exception ex) {
            hiba(ex);
        }
    }

    private void beallitasokMegnyit() {
        szerkesztesLezar();
        GipszBeallitasAblak.megnyit(this, foAblak, this::beallitasUjratolt);
    }

    private void beallitasUjratolt() {
        if (tarolo == null) {
            return;
        }
        try {
            beallitas = tarolo.beallitas();
            if (beallitas == null) {
                beallitas = new GipszBeallitas();
            }
            szamolEsFrissit();
        } catch (Exception ex) {
            hiba(ex);
        }
    }

    private void normakUjratolt() {
        if (tarolo == null) {
            return;
        }
        try {
            beallitas = tarolo.beallitas();
            normakBetolt();
            if (beallitas == null) {
                beallitas = new GipszBeallitas();
            }
            katalogusFrissit();
            szamolEsFrissit();
        } catch (Exception ex) {
            hiba(ex);
        }
    }

    private void helyisegHozzaad() {
        if (ajanlat == null) {
            return;
        }
        if (ajanlat.helyisegek == null) {
            ajanlat.helyisegek = new ArrayList<>();
        }
        int sorszam = 1;
        for (GipszHelyiseg meglevo : ajanlat.helyisegek) {
            if (meglevo != null && !altalanos(meglevo)) {
                sorszam++;
            }
        }
        helyisegHozzaadCsendben("Helyiség " + sorszam, 2.75, 15);
        helyisegModel.addElement(ajanlat.helyisegek.get(ajanlat.helyisegek.size() - 1));
        helyisegLista.setSelectedIndex(helyisegModel.getSize() - 1);
        szamolEsFrissit();
    }

    private void helyisegTorol() {
        GipszHelyiseg h = kijeloltHelyiseg();
        int idx = helyisegLista.getSelectedIndex();
        if (h == null || idx < 0) {
            info("Válasszon helyiséget.");
            return;
        }
        if (altalanos(h)) {
            info("Az Általános helyiség nem törölhető. A tételei itt maradnak.");
            biztositAltalanos();
            urlapToltes();
            return;
        }
        if (!igenNem("Törli a kijelölt helyiséget?")) {
            return;
        }
        ajanlat.helyisegek.remove(h);
        helyisegModel.remove(idx);
        sorrendHelyisegek();
        if (helyisegModel.getSize() > 0) {
            helyisegLista.setSelectedIndex(Math.min(idx, helyisegModel.getSize() - 1));
        } else {
            helyisegMezoKitolt();
            feluletModell.fireTableDataChanged();
        }
        szamolEsFrissit();
    }

    private void tetelHozzaad() {
        tetelFaDialog();
    }

    private void tetelFaDialog() {
        List<GipszNorma> forras = rendezettNormak(true);
        JTree fa = new JTree(new DefaultTreeModel(faGyoker(forras, "")));
        fa.setRootVisible(false);
        fa.setShowsRootHandles(true);
        fa.setRowHeight(22);
        fa.setCellRenderer(new DefaultTreeCellRenderer() {
            @Override
            public Component getTreeCellRendererComponent(JTree tree, Object value, boolean selected, boolean expanded,
                    boolean leaf, int row, boolean hasFocus) {
                super.getTreeCellRendererComponent(tree, value, selected, expanded, leaf, row, hasFocus);
                if (value instanceof DefaultMutableTreeNode) {
                    Object adat = ((DefaultMutableTreeNode) value).getUserObject();
                    if (adat instanceof GipszNorma) {
                        GipszNorma n = (GipszNorma) adat;
                        setText(ures(n.kod) + "  " + ures(n.nev) + "  " + ures(n.egyseg) + "  " + szam(n.oraPerEgyseg) + " óra");
                    }
                }
                return this;
            }
        });
        fa.addMouseListener(new MouseAdapter() {
            @Override
            public void mouseClicked(MouseEvent e) {
                if (e.getClickCount() == 2) {
                    normaHozzaad(fa);
                }
            }
        });
        JTextField keres = new JTextField();
        keres.getDocument().addDocumentListener(new DocumentListener() {
            private void szur() {
                String q = keres.getText() == null ? "" : keres.getText().trim().toLowerCase(HU);
                ((DefaultTreeModel) fa.getModel()).setRoot(faGyoker(forras, q));
                if (q.isEmpty()) {
                    return;
                }
                Object gyoker = fa.getModel().getRoot();
                if (!(gyoker instanceof DefaultMutableTreeNode)) {
                    return;
                }
                DefaultMutableTreeNode csomo = (DefaultMutableTreeNode) gyoker;
                for (int i = 0; i < csomo.getChildCount(); i++) {
                    DefaultMutableTreeNode ag = (DefaultMutableTreeNode) csomo.getChildAt(i);
                    if (ag.getChildCount() > 0) {
                        fa.expandPath(new TreePath(ag.getPath()));
                    }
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
        JDialog dialog = new JDialog(SwingUtilities.getWindowAncestor(this),
                "Tétel hozzáadása", Dialog.ModalityType.APPLICATION_MODAL);
        JButton hozzaad = new JButton("Hozzáad");
        hozzaad.addActionListener(e -> normaHozzaad(fa));
        JButton bezar = new JButton("Bezárás");
        bezar.addActionListener(e -> dialog.dispose());
        JPanel gombok = new JPanel(new FlowLayout(FlowLayout.RIGHT));
        gombok.add(hozzaad);
        gombok.add(bezar);
        JPanel tartalom = new JPanel(new BorderLayout(0, 6));
        tartalom.setBorder(new EmptyBorder(8, 8, 8, 8));
        tartalom.add(keres, BorderLayout.NORTH);
        tartalom.add(new JScrollPane(fa), BorderLayout.CENTER);
        tartalom.add(gombok, BorderLayout.SOUTH);
        dialog.setContentPane(tartalom);
        dialog.setSize(560, 640);
        dialog.setLocationRelativeTo(SwingUtilities.getWindowAncestor(this));
        dialog.setVisible(true);
    }

    private void normaHozzaad(JTree fa) {
        Object utolso = fa.getLastSelectedPathComponent();
        if (!(utolso instanceof DefaultMutableTreeNode)) {
            return;
        }
        Object adat = ((DefaultMutableTreeNode) utolso).getUserObject();
        if (adat instanceof GipszNorma) {
            tetelFelvesz((GipszNorma) adat);
        }
    }

    static DefaultMutableTreeNode faGyoker(List<GipszNorma> forras, String szuro) {
        DefaultMutableTreeNode gyoker = new DefaultMutableTreeNode("Tételek");
        Map<String, DefaultMutableTreeNode> mappak = new LinkedHashMap<>();
        String q = szuro == null ? "" : szuro;
        if (forras == null) {
            return gyoker;
        }
        for (GipszNorma n : forras) {
            if (n == null) {
                continue;
            }
            String szoveg = (ures(n.kod) + " " + ures(n.nev) + " " + kategoriaNev(n)).toLowerCase(HU);
            if (!q.isEmpty() && !szoveg.contains(q)) {
                continue;
            }
            mappa(gyoker, mappak, kategoriaNev(n)).add(new DefaultMutableTreeNode(n));
        }
        return gyoker;
    }

    private static DefaultMutableTreeNode mappa(DefaultMutableTreeNode gyoker,
            Map<String, DefaultMutableTreeNode> mappak, String utvonal) {
        String[] reszek = (utvonal == null || utvonal.isBlank() ? "Egyéb" : utvonal).split(" / ");
        StringBuilder ut = new StringBuilder();
        DefaultMutableTreeNode szulo = gyoker;
        for (String resz : reszek) {
            String cim = resz == null ? "" : resz.trim();
            if (cim.isEmpty()) {
                continue;
            }
            if (ut.length() > 0) {
                ut.append(" / ");
            }
            ut.append(cim);
            String kulcs = ut.toString();
            DefaultMutableTreeNode node = mappak.get(kulcs);
            if (node == null) {
                node = new DefaultMutableTreeNode(cim);
                szulo.add(node);
                mappak.put(kulcs, node);
            }
            szulo = node;
        }
        return szulo;
    }

    private void egyediTetel() {
        egyediTetelDialogus(null);
    }

    private void egyediTetelSzerkeszt() {
        GipszFelulet f = kijeloltFelulet();
        if (f == null || !(f.egyedi && f.normaId <= 0)) {
            info("Válasszon egyedi tételt a felületlistából.");
            return;
        }
        egyediTetelDialogus(f);
    }

    /** Beemelés után is cserélhető a sor normája. A mennyiség és a kiírás megmarad. */
    private void normaModosit() {
        GipszFelulet f = kijeloltFelulet();
        if (f == null) {
            info("Válasszon tételt a felületlistából.");
            return;
        }
        List<GipszNorma> forras = normakMind == null || normakMind.isEmpty() ? normak : normakMind;
        Integer ujId = GipszKoltsegvetesDialog.normaValaszt(this, forras, f.normaId);
        if (ujId == null) {
            return;
        }
        GipszNorma regi = normaKeres(f.normaId);
        boolean valtozott;
        GipszNorma uj = null;
        if (ujId <= 0) {
            valtozott = GipszNormaCsere.egyedire(f, regi);
        } else {
            uj = normaKeres(ujId);
            if (uj == null) {
                hiba("A kiválasztott norma nem található.");
                return;
            }
            valtozott = GipszNormaCsere.normara(f, regi, uj, alapHulladek());
        }
        if (!valtozott) {
            return;
        }
        if (uj != null && f.eredetiSzoveg != null && !f.eredetiSzoveg.isBlank() && tarolo != null) {
            String fraze = GipszKoltsegvetesIlleszto.normalizaltFraze(f.eredetiSzoveg);
            int eszkoz = uj.eszkozId == null ? 0 : uj.eszkozId;
            try {
                tarolo.koltsegvetesSzotarMent(fraze, eszkoz, uj.id);
            } catch (Exception ex) {
                hiba("A norma módosult, de a szótár mentése nem sikerült.");
            }
        }
        int kijelolt = feluletTabla.getSelectedRow();
        feluletModell.fireTableDataChanged();
        if (kijelolt >= 0 && kijelolt < feluletTabla.getRowCount()) {
            feluletTabla.setRowSelectionInterval(kijelolt, kijelolt);
        }
        szamolEsFrissit();
        if (uj != null && f.eredetiEgyseg != null && !f.eredetiEgyseg.isBlank()) {
            GipszKoltsegvetesSor ellenor = new GipszKoltsegvetesSor();
            ellenor.fajlEgyseg = f.eredetiEgyseg;
            String figyelmeztetes = GipszKoltsegvetesIlleszto.egysegFigyelmeztetes(ellenor, uj);
            if (figyelmeztetes != null && !figyelmeztetes.isBlank()) {
                info(figyelmeztetes);
            }
        }
    }

    /**
     * Egyedi tétel létrehozása / szerkesztése: megjelenítendő szöveg, munkadíj egységár,
     * egyszeri anyagkalkuláció (üres tábla vagy eszköz-sablon).
     */
    private void egyediTetelDialogus(GipszFelulet szerkesztett) {
        GipszHelyiseg h = szerkesztett == null ? celHelyiseg() : szerkesztettHelyiseg();
        if (h == null) {
            hiba("Nincs helyiség a tételhez.");
            return;
        }
        boolean uj = szerkesztett == null;
        GipszFelulet forras = szerkesztett;

        JTextField nev = new JTextField(uj ? "Egyedi tétel" : ures(forras.nev));
        JTextArea megjelenes = new JTextArea(3, 28);
        megjelenes.setLineWrap(true);
        megjelenes.setWrapStyleWord(true);
        megjelenes.setText(uj ? "" : ures(forras.ajanlatNev));
        JScrollPane megjelenesGorgo = new JScrollPane(megjelenes);
        megjelenesGorgo.setPreferredSize(new Dimension(320, 64));
        JComboBox<String> egyseg = egysegCombo(uj ? "m2" : egyseg(forras));
        JTextField menny = new JTextField();
        if (!uj) {
            if (forras.mennyisegKezi != null) {
                menny.setText(szam(forras.mennyisegKezi));
            } else if ("fm".equals(egyseg(forras)) && forras.hosszM != 0) {
                menny.setText(szam(forras.hosszM));
            }
        }
        JTextField ora = new JTextField(uj ? "0" : szam(forras.egyediOra));
        JTextField munkadijEgyseg = new JTextField();
        if (!uj && forras.munkadijEgysegKezi != null) {
            munkadijEgyseg.setText(szam(forras.munkadijEgysegKezi));
        }
        munkadijEgyseg.setToolTipText("Kézi munkadíj Ft/egység. Ha ki van töltve, a számítás ezt használja (nem óra×óradíj).");
        JTextField anyagEgyseg = new JTextField(uj ? "0" : szam(
                forras.anyagEgysegKezi != null ? forras.anyagEgysegKezi : forras.egyediAnyagAr));
        anyagEgyseg.setToolTipText("Anyag egységár Ft. Az anyagkalkuláció tábla összegzi és ide írja.");

        DefaultTableModel anyagModell = new DefaultTableModel(
                new String[]{"Megnevezés", "Egység", "Mennyiség/egység", "Egységár Ft"}, 0) {
            @Override
            public Class<?> getColumnClass(int columnIndex) {
                return columnIndex >= 2 ? String.class : String.class;
            }
        };
        final List<EgyediAnyagForras> anyagForras = new ArrayList<>();
        if (!uj && forras.egyediAnyagTetelek != null) {
            for (GipszEgyediAnyagTetel tetel : forras.egyediAnyagTetelek) {
                if (tetel == null) {
                    continue;
                }
                anyagModell.addRow(new Object[]{
                    ures(tetel.megnevezes),
                    ures(tetel.egyseg),
                    szam(tetel.mennyisegPerEgyseg),
                    szam(tetel.egysegar)
                });
                anyagForras.add(egyediAnyagForras(tetel));
            }
        }
        JTable anyagTabla = new JTable(anyagModell);
        anyagTabla.setRowHeight(24);
        anyagTabla.putClientProperty("terminateEditOnFocusLost", Boolean.TRUE);
        anyagTabla.getColumnModel().getColumn(3).setCellEditor(egyediAnyagArSzerkeszto(anyagTabla, anyagForras));
        anyagTabla.setPreferredScrollableViewportSize(new Dimension(480, 140));
        JLabel anyagOsszegCimke = new JLabel("Kalkulált anyag egységár: 0 Ft");
        Runnable osszegFrissit = () -> {
            double osszeg = egyediAnyagTablaOsszeg(anyagModell);
            anyagOsszegCimke.setText("Kalkulált anyag egységár: " + ft(osszeg) + " Ft");
            if (anyagModell.getRowCount() > 0) {
                anyagEgyseg.setText(szam(osszeg));
            }
        };
        anyagModell.addTableModelListener(e -> osszegFrissit.run());
        osszegFrissit.run();

        JButton sorHozzaad = new JButton("Sor hozzáadása");
        sorHozzaad.addActionListener(e -> {
            anyagModell.addRow(new Object[]{"", "db", "0", "0"});
            anyagForras.add(new EgyediAnyagForras());
            int utolso = anyagModell.getRowCount() - 1;
            anyagTabla.setRowSelectionInterval(utolso, utolso);
            anyagTabla.editCellAt(utolso, 0);
        });
        JButton sorTorol = new JButton("Sor törlése");
        sorTorol.addActionListener(e -> {
            int sor = anyagTabla.getSelectedRow();
            if (sor < 0) {
                return;
            }
            if (anyagTabla.isEditing() && anyagTabla.getCellEditor() != null) {
                anyagTabla.getCellEditor().stopCellEditing();
            }
            if (sor >= anyagModell.getRowCount()) {
                return;
            }
            anyagModell.removeRow(sor);
            if (sor < anyagForras.size()) {
                anyagForras.remove(sor);
            }
        });
        JButton uritGomb = new JButton("Tábla ürítése");
        uritGomb.addActionListener(e -> {
            if (anyagTabla.isEditing() && anyagTabla.getCellEditor() != null) {
                anyagTabla.getCellEditor().stopCellEditing();
            }
            anyagModell.setRowCount(0);
            anyagForras.clear();
            osszegFrissit.run();
        });

        JPanel anyagGombok = new JPanel(new FlowLayout(FlowLayout.LEFT, 6, 0));
        anyagGombok.add(sorHozzaad);
        anyagGombok.add(sorTorol);
        anyagGombok.add(uritGomb);

        JPanel anyagPanel = new JPanel(new BorderLayout(4, 4));
        anyagPanel.setBorder(BorderFactory.createTitledBorder(
                "Anyagkalkuláció (az egyedi tételre; a törzsár csak rákérdezés után változik)"));
        anyagPanel.add(anyagGombok, BorderLayout.NORTH);
        anyagPanel.add(new JScrollPane(anyagTabla), BorderLayout.CENTER);
        anyagPanel.add(anyagOsszegCimke, BorderLayout.SOUTH);

        JButton sablonGomb = new JButton("Sablon az eszközből…");
        sablonGomb.setToolTipText("Fa listából választ: szöveg, egység, óra, munkadíj és anyag másolata. "
                + "Az anyaglista mennyisége nem változik; az egységár véglegesítése rákérdez.");
        sablonGomb.addActionListener(e -> egyediAnyagSablonBetolt(
                anyagModell, anyagForras, osszegFrissit, nev, megjelenes, egyseg, ora, munkadijEgyseg));
        JPanel sablonSor = new JPanel(new FlowLayout(FlowLayout.LEFT, 0, 0));
        sablonSor.add(sablonGomb);
        JLabel sablonSugo = new JLabel("  Opcionális: eszköz alapján kitölti a mezőket, utána szerkeszthető.");
        sablonSugo.setForeground(Color.DARK_GRAY);
        sablonSor.add(sablonSugo);

        JPanel felso = new JPanel(new GridBagLayout());
        mezoEgy(felso, 0, "Sablon", sablonSor);
        mezoEgy(felso, 1, "Rövid megnevezés", nev);
        mezoEgy(felso, 2, "Megjelenítendő szöveg", megjelenesGorgo);
        mezoEgy(felso, 3, "Egység", egyseg);
        mezoEgy(felso, 4, "Mennyiség", menny);
        mezoEgy(felso, 5, "Óra/egység", ora);
        mezoEgy(felso, 6, "Munkadíj egységár", munkadijEgyseg);
        mezoEgy(felso, 7, "Anyag egységár", anyagEgyseg);

        JPanel tartalom = new JPanel(new BorderLayout(8, 8));
        tartalom.setBorder(new EmptyBorder(8, 8, 8, 8));
        tartalom.add(felso, BorderLayout.NORTH);
        tartalom.add(anyagPanel, BorderLayout.CENTER);

        JDialog dialog = new JDialog(SwingUtilities.getWindowAncestor(this),
                uj ? "Egyedi tétel" : "Egyedi tétel szerkesztése",
                Dialog.ModalityType.APPLICATION_MODAL);
        dialog.setDefaultCloseOperation(JDialog.DISPOSE_ON_CLOSE);
        JPanel gombSor = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 8));
        JButton ok = new JButton("OK");
        JButton megse = new JButton("Mégse");
        gombSor.add(ok);
        gombSor.add(megse);
        dialog.getContentPane().setLayout(new BorderLayout());
        dialog.getContentPane().add(tartalom, BorderLayout.CENTER);
        dialog.getContentPane().add(gombSor, BorderLayout.SOUTH);

        final boolean[] elfogadva = {false};
        ok.addActionListener(e -> {
            if (anyagTabla.isEditing() && anyagTabla.getCellEditor() != null) {
                anyagTabla.getCellEditor().stopCellEditing();
            }
            elfogadva[0] = true;
            dialog.dispose();
        });
        megse.addActionListener(e -> dialog.dispose());
        dialog.setMinimumSize(new Dimension(640, 600));
        dialog.setPreferredSize(new Dimension(700, 680));
        dialog.setSize(700, 680);
        dialog.setLocationRelativeTo(this);
        dialog.setVisible(true);
        if (!elfogadva[0]) {
            return;
        }

        String e = egysegSzoveg(egyseg);
        Double mennyiseg = olvas(menny.getText());
        double oraErtek = szamVagyNulla(ora.getText());
        Double munkaKezi = olvas(munkadijEgyseg.getText());
        if (munkadijEgyseg.getText() != null && !munkadijEgyseg.getText().trim().isEmpty() && munkaKezi == null) {
            hiba("A munkadíj egységár szám legyen.");
            return;
        }
        List<GipszEgyediAnyagTetel> tetelek = egyediAnyagTablaOlvas(anyagModell, anyagForras);
        double kalkulalt = 0;
        for (GipszEgyediAnyagTetel tetel : tetelek) {
            kalkulalt += tetel.sorOsszeg();
        }
        Double anyagKezi = olvas(anyagEgyseg.getText());
        if (anyagEgyseg.getText() != null && !anyagEgyseg.getText().trim().isEmpty() && anyagKezi == null) {
            hiba("Az anyag egységár szám legyen.");
            return;
        }
        double arErtek;
        if (!tetelek.isEmpty()) {
            arErtek = kalkulalt;
            anyagKezi = kalkulalt;
        } else if (anyagKezi != null) {
            arErtek = anyagKezi;
        } else {
            arErtek = 0;
            anyagKezi = null;
        }

        GipszFelulet f = uj ? new GipszFelulet() : forras;
        if (uj) {
            f.egyedi = true;
            f.normaId = 0;
            f.alakSzorzo = 0;
            f.hulladek = alapHulladek();
            f.nyilasok = new ArrayList<>();
            munkamagassagAlap(h, f);
        }
        f.nev = nev.getText() == null ? "" : nev.getText().trim();
        f.ajanlatNev = megjelenes.getText() == null ? "" : megjelenes.getText().trim();
        f.egyediEgyseg = e;
        f.egyediOra = oraErtek;
        boolean anyagMarVegleges = f.anyagEgysegVegleges && f.anyagEgysegKezi != null
                && anyagKezi != null && Math.abs(f.anyagEgysegKezi - anyagKezi) < 0.005d;
        f.egyediAnyagAr = arErtek;
        f.munkadijEgysegKezi = munkaKezi;
        f.anyagEgysegKezi = anyagKezi;
        f.anyagEgysegVegleges = anyagMarVegleges && tetelek.isEmpty();
        f.egyediAnyagTetelek = tetelek;
        if ("fm".equals(e)) {
            f.hosszM = mennyiseg == null ? 0 : mennyiseg;
            f.magassagM = 0;
            f.mennyisegKezi = null;
        } else if (db(e)) {
            f.mennyisegKezi = mennyiseg == null ? Double.valueOf(0) : mennyiseg;
            f.hosszM = 0;
            f.magassagM = 0;
        } else {
            f.mennyisegKezi = mennyiseg;
            f.hosszM = 0;
            f.magassagM = 0;
        }
        if (uj) {
            if (h.feluletek == null) {
                h.feluletek = new ArrayList<>();
            }
            int index = h.feluletek.size();
            h.feluletek.add(f);
            sorrendFeluletek(h);
            feluletModell.fireTableDataChanged();
            if (index < feluletTabla.getRowCount()) {
                feluletTabla.setRowSelectionInterval(index, index);
            }
        } else {
            feluletModell.fireTableDataChanged();
        }
        szamolEsFrissit();
    }

    private static double egyediAnyagTablaOsszeg(DefaultTableModel modell) {
        double osszeg = 0;
        for (int i = 0; i < modell.getRowCount(); i++) {
            Double menny = olvas(String.valueOf(modell.getValueAt(i, 2) == null ? "" : modell.getValueAt(i, 2)));
            Double ar = olvas(String.valueOf(modell.getValueAt(i, 3) == null ? "" : modell.getValueAt(i, 3)));
            if (menny != null && ar != null) {
                osszeg += menny * ar;
            }
        }
        return osszeg;
    }

    private static List<GipszEgyediAnyagTetel> egyediAnyagTablaOlvas(DefaultTableModel modell,
            List<EgyediAnyagForras> forrasok) {
        List<GipszEgyediAnyagTetel> lista = new ArrayList<>();
        for (int i = 0; i < modell.getRowCount(); i++) {
            String megnevezes = String.valueOf(modell.getValueAt(i, 0) == null ? "" : modell.getValueAt(i, 0)).trim();
            String egyseg = String.valueOf(modell.getValueAt(i, 1) == null ? "" : modell.getValueAt(i, 1)).trim();
            Double menny = olvas(String.valueOf(modell.getValueAt(i, 2) == null ? "" : modell.getValueAt(i, 2)));
            Double ar = olvas(String.valueOf(modell.getValueAt(i, 3) == null ? "" : modell.getValueAt(i, 3)));
            if (megnevezes.isEmpty() && (menny == null || menny == 0) && (ar == null || ar == 0)) {
                continue;
            }
            GipszEgyediAnyagTetel tetel = new GipszEgyediAnyagTetel();
            tetel.megnevezes = megnevezes;
            tetel.egyseg = egyseg.isEmpty() ? "db" : egyseg;
            tetel.mennyisegPerEgyseg = menny == null ? 0 : menny;
            tetel.egysegar = ar == null ? 0 : ar;
            EgyediAnyagForras forras = forrasok != null && i < forrasok.size() ? forrasok.get(i) : null;
            if (forras != null && forras.termekId != null && forras.termekId > 0) {
                tetel.termekId = forras.termekId;
                if (forras.beszallitoId != null && forras.beszallitoId > 0) {
                    tetel.beszallitoId = forras.beszallitoId;
                }
            }
            lista.add(tetel);
        }
        return lista;
    }

    private static EgyediAnyagForras egyediAnyagForras(GipszEgyediAnyagTetel tetel) {
        EgyediAnyagForras f = new EgyediAnyagForras();
        if (tetel != null && tetel.termekId != null && tetel.termekId > 0) {
            f.termekId = tetel.termekId;
            if (tetel.beszallitoId != null && tetel.beszallitoId > 0) {
                f.beszallitoId = tetel.beszallitoId;
            }
        }
        return f;
    }

    /** Enter vagy fókuszvesztés: csak akkor kérdez, ha a beírt ár eltér a katalógustól. */
    private DefaultCellEditor egyediAnyagArSzerkeszto(JTable tabla, List<EgyediAnyagForras> forrasok) {
        final boolean[] belul = {false};
        final int[] szerkesztettSor = {-1};
        final String[] eredeti = {""};
        return new DefaultCellEditor(new JTextField()) {
            @Override
            public Component getTableCellEditorComponent(JTable table, Object value, boolean isSelected, int row, int column) {
                szerkesztettSor[0] = row;
                eredeti[0] = value == null ? "" : String.valueOf(value);
                return super.getTableCellEditorComponent(table, value, isSelected, row, column);
            }

            @Override
            public boolean stopCellEditing() {
                if (belul[0]) {
                    return super.stopCellEditing();
                }
                int sor = szerkesztettSor[0];
                String regi = eredeti[0];
                Object szerkesztett = getCellEditorValue();
                String uj = szerkesztett == null ? "" : String.valueOf(szerkesztett);
                belul[0] = true;
                try {
                    boolean ok = super.stopCellEditing();
                    if (ok && sor >= 0) {
                        egyediAnyagArKerdes(tabla, forrasok, sor, regi, uj);
                    }
                    return ok;
                } finally {
                    belul[0] = false;
                }
            }
        };
    }

    /**
     * Sablonból jövő, termékhez kötött sor egységárának véglegesítésekor kérdez.
     * Nem: az új ár csak ezen az egyedi tételen marad. Igen: a termék törzsára is frissül.
     */
    private void egyediAnyagArKerdes(JTable tabla, List<EgyediAnyagForras> forrasok, int sor,
            String regiSzoveg, String ujSzoveg) {
        if (tabla == null || forrasok == null || sor < 0 || sor >= forrasok.size() || tarolo == null) {
            return;
        }
        EgyediAnyagForras forras = forrasok.get(sor);
        if (forras == null || forras.termekId == null || forras.termekId <= 0) {
            return;
        }
        Double uj = olvas(ujSzoveg);
        if (uj == null) {
            return;
        }
        Double regi = olvas(regiSzoveg);
        if (regi != null && !arElter(regi, uj)) {
            return;
        }
        if (sor >= tabla.getRowCount()) {
            return;
        }
        Object egysegErtek = tabla.getValueAt(sor, 1);
        String egyseg = egysegErtek == null ? "" : String.valueOf(egysegErtek).trim();
        GipszTarolo.TermekNettoAr katalogus = tarolo.lekerTermekNettoAr(forras.termekId, forras.beszallitoId);
        if (katalogus == null || !arElter(katalogus.megjelenito(egyseg), uj)) {
            return;
        }
        Object nevErtek = tabla.getValueAt(sor, 0);
        String nev = nevErtek == null ? "" : String.valueOf(nevErtek).trim();
        if (nev.isEmpty()) {
            nev = "anyag";
        }
        Component szulo = SwingUtilities.getWindowAncestor(tabla);
        if (szulo == null || !szulo.isDisplayable()) {
            szulo = this;
        }
        int valasz = JOptionPane.showOptionDialog(szulo,
                "Véglegesen módosítja a(z) „" + nev + "” anyag egységárát?\n"
                        + "Az új nettó egységár: " + szam(uj) + " Ft.",
                "Anyag egységár",
                JOptionPane.YES_NO_OPTION,
                JOptionPane.QUESTION_MESSAGE,
                null,
                new Object[]{"Igen", "Nem"},
                "Nem");
        if (valasz != 0) {
            return;
        }
        boolean mentve = tarolo.mentesTermekNettoAr(forras.termekId, forras.beszallitoId, egyseg, uj);
        if (!mentve) {
            hiba("Az anyag egységárát nem sikerült véglegesen módosítani. Az egyedi tételen az új ár megmarad.");
            return;
        }
        anyagArMemoriaFrissit(forras.termekId);
    }

    /** A már feloldott normák egységárát újraolvassa, mennyiség nélkül. */
    private void anyagArMemoriaFrissit(int termekId) {
        if (termekId <= 0 || tarolo == null || normakMind == null) {
            return;
        }
        List<GipszNorma> erintett = new ArrayList<>();
        for (GipszNorma norma : normakMind) {
            if (norma == null || norma.anyagok == null) {
                continue;
            }
            for (GipszNormaAnyag anyag : norma.anyagok) {
                if (anyag != null && anyag.termekId != null && anyag.termekId == termekId) {
                    norma.anyagFeloldva = false;
                    erintett.add(norma);
                    break;
                }
            }
        }
        if (!erintett.isEmpty()) {
            tarolo.feloldNormak(erintett);
        }
    }

    private static boolean arElter(double a, double b) {
        return Math.abs(a - b) >= 0.005d;
    }

    /** Sablonból másolt anyag sorának termék-kötése. Kézi sornál üres. */
    private static final class EgyediAnyagForras {
        Integer termekId;
        Integer beszallitoId;
    }

    /**
     * Eszköz-sablon fa listából (kategóriaútvonal, mint a tétel hozzáadása).
     * Másolat: megjelenő szöveg, rövid név, egység, óra/egység, munkadíj (óra×óradíj), anyaglista.
     * A forrás eszköz mennyisége nem módosul. A termék törzsára csak akkor, ha az ügyintéző
     * az egységár véglegesítésénél igent mond.
     */
    private void egyediAnyagSablonBetolt(DefaultTableModel modell, List<EgyediAnyagForras> forrasok,
            Runnable osszegFrissit, JTextField nevMezo, JTextArea megjelenes, JComboBox<String> egysegCombo,
            JTextField oraMezo, JTextField munkadijMezo) {
        List<GipszNorma> forras = rendezettNormak(true);
        if (forras == null || forras.isEmpty()) {
            info("Nincs betöltött eszköz/tétel a sablonhoz.");
            return;
        }
        JTree fa = new JTree(new DefaultTreeModel(faGyoker(forras, "")));
        fa.setRootVisible(false);
        fa.setShowsRootHandles(true);
        fa.setRowHeight(22);
        fa.setCellRenderer(new DefaultTreeCellRenderer() {
            @Override
            public Component getTreeCellRendererComponent(JTree tree, Object value, boolean selected, boolean expanded,
                    boolean leaf, int row, boolean hasFocus) {
                super.getTreeCellRendererComponent(tree, value, selected, expanded, leaf, row, hasFocus);
                if (value instanceof DefaultMutableTreeNode) {
                    Object adat = ((DefaultMutableTreeNode) value).getUserObject();
                    if (adat instanceof GipszNorma) {
                        GipszNorma n = (GipszNorma) adat;
                        setText(ures(n.kod) + "  " + ures(n.nev) + "  " + ures(n.egyseg));
                    }
                }
                return this;
            }
        });
        JTextField keres = new JTextField();
        keres.getDocument().addDocumentListener(new DocumentListener() {
            private void szur() {
                String q = keres.getText() == null ? "" : keres.getText().trim().toLowerCase(HU);
                ((DefaultTreeModel) fa.getModel()).setRoot(faGyoker(forras, q));
                if (q.isEmpty()) {
                    return;
                }
                Object gyoker = fa.getModel().getRoot();
                if (!(gyoker instanceof DefaultMutableTreeNode)) {
                    return;
                }
                DefaultMutableTreeNode csomo = (DefaultMutableTreeNode) gyoker;
                for (int i = 0; i < csomo.getChildCount(); i++) {
                    DefaultMutableTreeNode ag = (DefaultMutableTreeNode) csomo.getChildAt(i);
                    if (ag.getChildCount() > 0) {
                        fa.expandPath(new TreePath(ag.getPath()));
                    }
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

        Component horgony = megjelenes != null ? megjelenes : (nevMezo != null ? nevMezo : this);
        java.awt.Window szulo = SwingUtilities.getWindowAncestor(horgony);
        JDialog dialog = new JDialog(szulo, "Sablon az eszközből", Dialog.ModalityType.APPLICATION_MODAL);
        dialog.setDefaultCloseOperation(JDialog.DISPOSE_ON_CLOSE);
        final GipszNorma[] valasztott = {null};
        Runnable kivalaszt = () -> {
            Object utolso = fa.getLastSelectedPathComponent();
            if (!(utolso instanceof DefaultMutableTreeNode)) {
                info("Válasszon eszközt a fából.");
                return;
            }
            Object adat = ((DefaultMutableTreeNode) utolso).getUserObject();
            if (!(adat instanceof GipszNorma)) {
                info("Válasszon eszközt a fából (ne mappát).");
                return;
            }
            valasztott[0] = (GipszNorma) adat;
            dialog.dispose();
        };
        fa.addMouseListener(new MouseAdapter() {
            @Override
            public void mouseClicked(MouseEvent e) {
                if (e.getClickCount() == 2) {
                    kivalaszt.run();
                }
            }
        });
        JButton kivalasztGomb = new JButton("Kiválaszt");
        kivalasztGomb.addActionListener(e -> kivalaszt.run());
        JButton megse = new JButton("Mégse");
        megse.addActionListener(e -> dialog.dispose());
        JPanel gombok = new JPanel(new FlowLayout(FlowLayout.RIGHT));
        gombok.add(kivalasztGomb);
        gombok.add(megse);
        JPanel tartalom = new JPanel(new BorderLayout(0, 6));
        tartalom.setBorder(new EmptyBorder(8, 8, 8, 8));
        tartalom.add(keres, BorderLayout.NORTH);
        tartalom.add(new JScrollPane(fa), BorderLayout.CENTER);
        tartalom.add(gombok, BorderLayout.SOUTH);
        dialog.setContentPane(tartalom);
        dialog.setSize(560, 640);
        dialog.setLocationRelativeTo(szulo != null ? szulo : this);
        dialog.setVisible(true);

        GipszNorma norma = valasztott[0];
        if (norma == null) {
            return;
        }
        if (tarolo != null) {
            List<GipszNorma> egy = new ArrayList<>();
            egy.add(norma);
            tarolo.feloldNormak(egy);
        }

        String rovidNev = ures(norma.nev);
        if (nevMezo != null && !rovidNev.isEmpty()) {
            nevMezo.setText(rovidNev);
        }
        if (megjelenes != null) {
            String ajanlatSzoveg = ures(norma.ajanlatNev);
            if (ajanlatSzoveg.isEmpty()) {
                ajanlatSzoveg = rovidNev;
            }
            megjelenes.setText(ajanlatSzoveg);
        }
        if (egysegCombo != null) {
            String e = egysegNorma(norma);
            if ("m²".equals(e)) {
                e = "m2";
            }
            if ("m2".equals(e) || "fm".equals(e) || "db".equals(e)) {
                egysegCombo.setSelectedItem(e);
            }
        }
        if (oraMezo != null) {
            oraMezo.setText(szam(norma.oraPerEgyseg));
        }
        if (munkadijMezo != null) {
            double oradij = aktualisOradij();
            if (oradij > 0 && norma.oraPerEgyseg > 0) {
                munkadijMezo.setText(szam(norma.oraPerEgyseg * oradij));
            } else {
                munkadijMezo.setText("");
            }
        }

        modell.setRowCount(0);
        if (forrasok != null) {
            forrasok.clear();
        }
        if (norma.anyagok != null) {
            for (GipszNormaAnyag anyag : norma.anyagok) {
                if (anyag == null) {
                    continue;
                }
                String anyagNev = anyag.termekNev != null && !anyag.termekNev.isBlank()
                        ? anyag.termekNev.trim()
                        : (anyag.nev == null ? "" : anyag.nev.trim());
                if (anyagNev.isEmpty()) {
                    continue;
                }
                String anyagEgyseg = anyag.megjelenitoEgyseg();
                if (anyagEgyseg == null || anyagEgyseg.isBlank()) {
                    anyagEgyseg = anyag.egyseg == null || anyag.egyseg.isBlank() ? "db" : anyag.egyseg.trim();
                }
                double megjelenito = anyag.megjelenitoAr() > 0 ? anyag.megjelenitoAr() : anyag.egysegar;
                modell.addRow(new Object[]{
                    anyagNev,
                    anyagEgyseg,
                    szam(anyag.mennyisegPerEgyseg),
                    szam(megjelenito)
                });
                if (forrasok != null) {
                    EgyediAnyagForras sorForras = new EgyediAnyagForras();
                    if (anyag.termekId != null && anyag.termekId > 0) {
                        sorForras.termekId = anyag.termekId;
                        if (anyag.beszallitoId != null && anyag.beszallitoId > 0) {
                            sorForras.beszallitoId = anyag.beszallitoId;
                        }
                    }
                    forrasok.add(sorForras);
                }
            }
        }
        if (modell.getRowCount() == 0) {
            info("Az eszköz anyaglistája üres — üres táblával folytathat.");
        }
        if (osszegFrissit != null) {
            osszegFrissit.run();
        }
    }

    /** Ajánlat óradíja, vagy a Beállítások közös óradíja. */
    private double ajanlatOradij() {
        if (ajanlat != null && ajanlat.oradij > 0) {
            return ajanlat.oradij;
        }
        if (beallitas != null && beallitas.oradij > 0) {
            return beallitas.oradij;
        }
        return 0;
    }

    /** A kijelölt helyiség óradíja, ha meg van adva; különben az ajánlat / alap óradíj. */
    private double aktualisOradij() {
        return GipszSzamitas.helyisegOradij(kijeloltHelyiseg(), ajanlatOradij());
    }

    private void ujTetel() {
        if (tarolo == null) {
            hiba("Az adattár nem elérhető.");
            return;
        }
        String kat = kategoriaLista.getSelectedValue();
        if (kat == null || kat.isBlank()) {
            info("Válasszon munkanemet.");
            return;
        }
        JTextField nev = new JTextField();
        JComboBox<String> egyseg = egysegCombo("m2");
        JTextField ora = new JTextField("0");
        JTextField hull = new JTextField(szam(0.08));
        JTextField alak = new JTextField("1");
        hull.setToolTipText("0,08 = 8%");
        JPanel panel = new JPanel(new GridBagLayout());
        mezoEgy(panel, 0, "Munkanem", new JLabel(kat));
        mezoEgy(panel, 1, "Név", nev);
        mezoEgy(panel, 2, "Egység", egyseg);
        mezoEgy(panel, 3, "Óra/egység", ora);
        mezoEgy(panel, 4, "Hulladék", hull);
        mezoEgy(panel, 5, "Alakszorzó", alak);
        int valasz = JOptionPane.showConfirmDialog(this, panel, "Új tétel",
                JOptionPane.OK_CANCEL_OPTION, JOptionPane.PLAIN_MESSAGE);
        if (valasz != JOptionPane.OK_OPTION) {
            return;
        }
        String nevSz = nev.getText() == null ? "" : nev.getText().trim();
        if (nevSz.isEmpty()) {
            hiba("A tétel neve kötelező.");
            return;
        }
        Double oraV = olvas(ora.getText());
        Double hullV = olvas(hull.getText());
        Double alakV = olvas(alak.getText());
        if (oraV == null || hullV == null || alakV == null) {
            hiba("Az óra, a hulladék és az alakszorzó szám legyen.");
            return;
        }
        GipszNorma n = new GipszNorma();
        n.kategoria = kat;
        n.nev = nevSz;
        n.egyseg = egysegSzoveg(egyseg);
        n.oraPerEgyseg = oraV;
        n.hulladek = hullV;
        n.alakSzorzo = alakV;
        n.aktiv = true;
        n.sorrend = kovetkezoTetelSorrend(kat);
        n.anyagok = new ArrayList<>();
        try {
            tarolo.mentesNorma(n);
        } catch (Exception ex) {
            hiba(ex);
            return;
        }
        normakBetolt();
        katalogusFrissit();
        tetelKijelol(n.id);
        szamolEsFrissit();
    }

    private void tetelSzerkeszt() {
        if (tarolo == null) {
            hiba("Az adattár nem elérhető.");
            return;
        }
        int sor = tetelTabla.getSelectedRow();
        GipszNorma n = tetelModell.norma(sor);
        if (n == null) {
            info("Válasszon tételt a listából.");
            return;
        }
        JTextField nev = new JTextField(n.nev == null ? "" : n.nev);
        JComboBox<String> egyseg = egysegCombo(egysegNorma(n));
        JTextField ora = new JTextField(szam(n.oraPerEgyseg));
        JTextField hull = new JTextField(szam(n.hulladek));
        hull.setToolTipText("0,08 = 8%");
        JPanel panel = new JPanel(new GridBagLayout());
        mezoEgy(panel, 0, "Név", nev);
        mezoEgy(panel, 1, "Egység", egyseg);
        mezoEgy(panel, 2, "Óra/egység", ora);
        mezoEgy(panel, 3, "Hulladék", hull);
        int valasz = JOptionPane.showConfirmDialog(this, panel, "Tétel szerkesztése",
                JOptionPane.OK_CANCEL_OPTION, JOptionPane.PLAIN_MESSAGE);
        if (valasz != JOptionPane.OK_OPTION) {
            return;
        }
        String nevSz = nev.getText() == null ? "" : nev.getText().trim();
        if (nevSz.isEmpty()) {
            hiba("A tétel neve kötelező.");
            return;
        }
        Double oraV = olvas(ora.getText());
        Double hullV = olvas(hull.getText());
        if (oraV == null || hullV == null) {
            hiba("Az óra és a hulladék szám legyen.");
            return;
        }
        n.nev = nevSz;
        n.egyseg = egysegSzoveg(egyseg);
        n.oraPerEgyseg = oraV;
        n.hulladek = hullV;
        if (n.anyagok == null) {
            n.anyagok = new ArrayList<>();
        }
        try {
            // Csak fej mezők: az eszköz anyaglistáját ne írja felül elavult cache-ből.
            tarolo.mentesNorma(n, false);
        } catch (Exception ex) {
            hiba(ex);
            return;
        }
        int id = n.id;
        normakBetolt();
        katalogusFrissit();
        tetelKijelol(id);
        szamolEsFrissit();
    }

    private int kovetkezoTetelSorrend(String kat) {
        int sorrend = 0;
        if (normak != null) {
            for (GipszNorma n : normak) {
                if (n != null && kat.equals(kategoriaNev(n)) && n.sorrend > sorrend) {
                    sorrend = n.sorrend;
                }
            }
        }
        return sorrend + 1;
    }

    private void tetelKijelol(int id) {
        if (id <= 0) {
            return;
        }
        List<GipszNorma> lista = lathatoTetelek();
        for (int i = 0; i < lista.size(); i++) {
            GipszNorma n = lista.get(i);
            if (n != null && n.id == id) {
                tetelTabla.setRowSelectionInterval(i, i);
                tetelTabla.scrollRectToVisible(tetelTabla.getCellRect(i, 0, true));
                return;
            }
        }
    }

    private static JComboBox<String> egysegCombo(String alap) {
        JComboBox<String> combo = new JComboBox<>(new String[]{"m2", "fm", "db"});
        String kulcs = alap == null ? "m2" : alap.trim().toLowerCase(HU);
        if ("m²".equals(kulcs)) {
            kulcs = "m2";
        }
        if (!"m2".equals(kulcs) && !"fm".equals(kulcs) && !"db".equals(kulcs)) {
            kulcs = "m2";
        }
        combo.setSelectedItem(kulcs);
        return combo;
    }

    private static String egysegSzoveg(JComboBox<String> combo) {
        Object ertek = combo.getSelectedItem();
        return ertek == null ? "m2" : String.valueOf(ertek);
    }

    private static double szamVagyNulla(String szoveg) {
        Double ertek = olvas(szoveg);
        return ertek == null ? 0 : ertek;
    }

    private void tetelFelvesz(GipszNorma valasztott) {
        if (valasztott == null) {
            return;
        }
        GipszHelyiseg h = celHelyiseg();
        feluletBeszur(h, valasztott, h.feluletek == null ? 0 : h.feluletek.size(), false, null);
    }

    private void feluletBeszur(GipszHelyiseg h, GipszNorma valasztott, int index, boolean uresMennyiseg, Double mennyisegKezi) {
        if (h.feluletek == null) {
            h.feluletek = new ArrayList<>();
        }
        GipszFelulet f = new GipszFelulet();
        f.normaId = valasztott.id;
        f.nev = valasztott.nev == null ? "" : valasztott.nev;
        String egyseg = egysegNorma(valasztott);
        if (uresMennyiseg) {
            f.hosszM = 0;
            f.magassagM = 0;
            f.mennyisegKezi = db(egyseg) ? Double.valueOf(0) : null;
        } else if (mennyisegKezi != null) {
            f.hosszM = 0;
            f.magassagM = 0;
            f.mennyisegKezi = mennyisegKezi;
        } else {
            f.hosszM = 0;
            f.magassagM = m2(egyseg) ? h.belmagassagM : 0;
            f.mennyisegKezi = db(egyseg) ? Double.valueOf(1) : null;
        }
        munkamagassagAlap(h, f);
        f.hordasiTavolsagM = null;
        f.alakSzorzo = 0;
        f.hulladek = valasztott != null && valasztott.hulladekSajat
                ? Math.max(0, valasztott.hulladek) : alapHulladek();
        f.nyilasok = new ArrayList<>();
        if (index < 0 || index > h.feluletek.size()) {
            index = h.feluletek.size();
        }
        h.feluletek.add(index, f);
        sorrendFeluletek(h);
        feluletModell.fireTableDataChanged();
        feluletTabla.setRowSelectionInterval(index, index);
        szamolEsFrissit();
    }

    private double feluletNetto(GipszFelulet f) {
        if (f == null) {
            return 0;
        }
        if (f.mennyisegKezi != null) {
            return f.mennyisegKezi;
        }
        int row = feluletTabla.getSelectedRow();
        GipszSorEredmeny sor = sorEredmeny(row);
        if (sor != null) {
            return sor.mennyiseg;
        }
        String e = egyseg(f);
        if (fm(e) || db(e) || egyDimenzio(e)) {
            return f.hosszM != 0 ? f.hosszM : (db(e) ? 1 : 0);
        }
        double netto;
        if (f.hosszM != 0 && f.magassagM != 0) {
            netto = f.hosszM * f.magassagM;
            if (f.nyilasok != null) {
                for (GipszNyilas ny : f.nyilasok) {
                    if (ny != null) {
                        netto -= ny.terulet();
                    }
                }
            }
        } else if (f.hosszM != 0) {
            netto = f.hosszM;
        } else {
            netto = 0;
        }
        return netto < 0 ? 0 : netto;
    }


    private void kepletSzerint() {
        szerkesztesLezar();
        GipszFelulet f = kijeloltFelulet();
        if (f == null) {
            info("Válasszon felületet.");
            return;
        }
        f.munkadijEgysegKezi = null;
        f.anyagEgysegKezi = null;
        f.anyagEgysegVegleges = false;
        f.kedvezmenyesAnyagKezi = null;
        f.kedvezmenyesMunkadijKezi = null;
        szamolEsFrissit();
    }

    private void feluletTorol() {
        szerkesztesLezar();
        GipszHelyiseg h = szerkesztettHelyiseg();
        int row = feluletTabla.getSelectedRow();
        if (h == null || h.feluletek == null || row < 0 || row >= h.feluletek.size()) {
            info("Válasszon felületet.");
            return;
        }
        if (!igenNem("Törli a kijelölt felületet?")) {
            return;
        }
        h.feluletek.remove(row);
        sorrendFeluletek(h);
        feluletModell.fireTableDataChanged();
        if (!h.feluletek.isEmpty()) {
            int uj = Math.min(row, h.feluletek.size() - 1);
            feluletTabla.setRowSelectionInterval(uj, uj);
        }
        szamolEsFrissit();
    }

    private void nyilasHozzaad() {
        GipszFelulet f = kijeloltFelulet();
        if (f == null) {
            info("Válasszon felületet.");
            return;
        }
        JTextField nev = new JTextField("Nyílás");
        JTextField szel = new JTextField();
        JTextField mag = new JTextField();
        JPanel panel = new JPanel(new GridBagLayout());
        mezoEgy(panel, 0, "Név", nev);
        mezoEgy(panel, 1, "Szélesség (m)", szel);
        mezoEgy(panel, 2, "Magasság (m)", mag);
        int valasz = JOptionPane.showConfirmDialog(this, panel, "Nyílás hozzáadása", JOptionPane.OK_CANCEL_OPTION, JOptionPane.PLAIN_MESSAGE);
        if (valasz != JOptionPane.OK_OPTION) {
            return;
        }
        Double sz = olvas(szel.getText());
        Double m = olvas(mag.getText());
        if (sz == null || m == null || sz <= 0 || m <= 0) {
            hiba("A nyílás szélessége és magassága pozitív szám legyen.");
            return;
        }
        if (f.nyilasok == null) {
            f.nyilasok = new ArrayList<>();
        }
        GipszNyilas ny = new GipszNyilas();
        ny.nev = nev.getText().trim();
        ny.szelessegM = sz;
        ny.magassagM = m;
        f.nyilasok.add(ny);
        nyilasCimkeFrissit();
        szamolEsFrissit();
    }

    private void nyilasTorol() {
        GipszFelulet f = kijeloltFelulet();
        if (f == null || f.nyilasok == null || f.nyilasok.isEmpty()) {
            info("A kijelölt felületen nincs nyílás.");
            return;
        }
        GipszNyilas torlendo;
        if (f.nyilasok.size() == 1) {
            torlendo = f.nyilasok.get(0);
        } else {
            JList<GipszNyilas> lista = new JList<>(f.nyilasok.toArray(new GipszNyilas[0]));
            lista.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
            lista.setCellRenderer(new DefaultListCellRenderer() {
                @Override
                public Component getListCellRendererComponent(JList<?> list, Object value, int index, boolean isSelected, boolean cellHasFocus) {
                    super.getListCellRendererComponent(list, value, index, isSelected, cellHasFocus);
                    if (value instanceof GipszNyilas) {
                        GipszNyilas ny = (GipszNyilas) value;
                        setText(nyilasFelirat(ny));
                    }
                    return this;
                }
            });
            int valasz = JOptionPane.showConfirmDialog(this, new JScrollPane(lista), "Nyílás törlése", JOptionPane.OK_CANCEL_OPTION, JOptionPane.PLAIN_MESSAGE);
            if (valasz != JOptionPane.OK_OPTION || lista.getSelectedValue() == null) {
                return;
            }
            torlendo = lista.getSelectedValue();
        }
        f.nyilasok.remove(torlendo);
        nyilasCimkeFrissit();
        szamolEsFrissit();
    }

    private void urlapToltes() {
        if (ajanlat == null) {
            return;
        }
        if (ajanlat.ervenyesNap <= 0) {
            ajanlat.ervenyesNap = ERVENYESSEG_ALAP_NAP;
        }
        faPotlas(ajanlat);
        biztositAltalanos();
        csendben(() -> {
            nevMezo.setText(ures(ajanlat.nev));
            megrendeloMezo.setText(ures(ajanlat.megrendelo));
            helyszinMezo.setText(ures(ajanlat.helyszin));
            datumMezo.setText(datumSzoveg(ajanlat));
            ervenyesMezo.setText(Integer.toString(ajanlat.ervenyesNap));
            utazasMezo.setText(szam(ajanlat.utazasKm));
            oradijMezo.setText(szam(ajanlat.oradij));
            anyagKedvezmenyMezo.setText(szam(GipszSzamitas.anyagKedvezmenySzazalek(ajanlat)));
            munkadijKedvezmenyMezo.setText(szam(GipszSzamitas.munkadijKedvezmenySzazalek(ajanlat)));
            afaMezo.setText(szam(ajanlat.afaSzazalek));
            letszamMezo.setText(Integer.toString(ajanlat.letszam < 1 ? 2 : ajanlat.letszam));
            napiOraMezo.setText(szam(ajanlat.napiOra > 0 ? ajanlat.napiOra : 8));
            haszonAuto.setSelected(!ajanlat.haszonKezi);
            haszonMezo.setEnabled(ajanlat.haszonKezi);
            haszonMezo.setText(szam(ajanlat.haszonSzazalek));
            vizszintesMezo.setText(szam(ajanlat.vizszintesHordasM));
            emeletMezo.setText(Integer.toString(Math.max(0, ajanlat.emelet)));
            liftKapcsolo.setSelected(ajanlat.lift);
            hulladekKapcsolo.setSelected(ajanlat.hulladekElszallitas);
            euroKapcsolo.setSelected(ajanlat.euroKimenet);
            euroArfolyamMezo.setText(ajanlat.euroArfolyam > 0d ? szam(ajanlat.euroArfolyam) : "");
            euroMezoAllapot();
            megjegyzesMezo.setText(ures(ajanlat.megjegyzes));
            koltsegvetesForrasCimkeFrissit();
            munkaCimkeFrissit();
            tipusCombo.setSelectedItem(ajanlat.dokumentumCim());
            helyisegModel.clear();
            for (GipszHelyiseg h : ajanlat.helyisegek) {
                if (h != null) {
                    helyisegModel.addElement(h);
                }
            }
            if (helyisegModel.getSize() > 0) {
                helyisegLista.setSelectedIndex(0);
            }
            helyisegMezoKitolt();
            katalogusFrissit();
            munkaFaToltes();
            feluletModell.fireTableDataChanged();
        });
        szamolEsFrissit();
    }

    private void helyisegMezoKitolt() {
        csendben(() -> {
            GipszHelyiseg h = kijeloltHelyiseg();
            if (h == null) {
                helyisegNev.setText("");
                belmagassagMezo.setText("");
                hordasMezo.setText("");
                helyisegOradijMezo.setText("");
                helyisegFejlecFrissit();
                return;
            }
            helyisegNev.setText(ures(h.nev));
            belmagassagMezo.setText(szam(h.belmagassagM));
            hordasMezo.setText(szam(h.hordasiTavolsagM));
            helyisegOradijMezo.setText(h.oradij > 0 ? szam(h.oradij) : "");
            helyisegFejlecFrissit();
        });
    }

    private void helyisegMezoMent() {
        GipszHelyiseg h = kijeloltHelyiseg();
        if (h == null) {
            return;
        }
        h.nev = helyisegNev.getText();
        Double bel = olvas(belmagassagMezo.getText());
        if (bel != null) {
            h.belmagassagM = bel;
        } else if (belmagassagMezo.getText().trim().isEmpty()) {
            h.belmagassagM = 0;
        }
        belmagassagKovet(h);
        Double hor = olvas(hordasMezo.getText());
        if (hor != null) {
            h.hordasiTavolsagM = hor;
        } else if (hordasMezo.getText().trim().isEmpty()) {
            h.hordasiTavolsagM = 0;
        }
        Double dij = olvas(helyisegOradijMezo.getText());
        if (dij != null) {
            h.oradij = Math.max(0d, dij);
        } else if (helyisegOradijMezo.getText().trim().isEmpty()) {
            h.oradij = 0;
        }
        helyisegLista.repaint();
        helyisegFejlecFrissit();
        szamolEsFrissit();
    }

    private void helyisegFejlecFrissit() {
        GipszHelyiseg h = kijeloltHelyiseg();
        if (h == null) {
            helyisegFejlecCimke.setText(" ");
            return;
        }
        String nev = h.nev == null || h.nev.isBlank() ? "(névtelen helyiség)" : h.nev.trim();
        double dij = GipszSzamitas.helyisegOradij(h, ajanlatOradij());
        if (h.oradij > 0) {
            helyisegFejlecCimke.setText(nev + "  ·  óradíj: " + ft(dij) + " Ft/óra");
        } else if (dij > 0) {
            helyisegFejlecCimke.setText(nev + "  ·  óradíj: ajánlat " + ft(dij) + " Ft/óra");
        } else {
            helyisegFejlecCimke.setText(nev + "  ·  óradíj: nincs megadva");
        }
    }

    /** Új tétel: a helyiség belmagassága, kézi jelölés nélkül. Általános tételen üres marad. */
    private static void munkamagassagAlap(GipszHelyiseg h, GipszFelulet f) {
        if (f == null) {
            return;
        }
        f.munkamagassagKezi = false;
        if (h != null && !altalanos(h) && h.belmagassagM > 0) {
            f.munkamagassagM = h.belmagassagM;
        } else {
            f.munkamagassagM = null;
        }
    }

    /** A nem kézi sorok követik a belmagasságot. A táblában átírt érték marad. */
    private void belmagassagKovet(GipszHelyiseg h) {
        if (h == null || h.feluletek == null) {
            return;
        }
        for (GipszFelulet f : h.feluletek) {
            if (f == null || f.munkamagassagKezi) {
                continue;
            }
            if (!altalanos(h) && h.belmagassagM > 0) {
                f.munkamagassagM = h.belmagassagM;
            } else {
                f.munkamagassagM = null;
            }
        }
        feluletModell.fireTableDataChanged();
    }

    private void euroMezoAllapot() {
        euroArfolyamMezo.setEnabled(euroKapcsolo.isSelected());
    }

    /** A képernyő forint marad. Euró csak a kimeneti fájlhoz kell, érvényes árfolyammal. */
    private boolean euroKimenetRendben() {
        fejOlvas();
        String hiba = GipszEuroKimenet.ellenorzes(ajanlat);
        if (hiba == null || hiba.isBlank()) {
            return true;
        }
        hiba(hiba);
        return false;
    }

    private void fejOlvas() {
        if (ajanlat == null) {
            return;
        }
        ajanlat.nev = nevMezo.getText().trim();
        Object tipus = tipusCombo.getSelectedItem();
        ajanlat.tipus = tipus == null ? "Árajánlat" : tipus.toString();
        ajanlat.megrendelo = megrendeloMezo.getText().trim();
        ajanlat.helyszin = helyszinMezo.getText().trim();
        datumTarol(datumMezo.getText().trim());
        ajanlat.megjegyzes = megjegyzesMezo.getText().trim();
        if (ervenyesMezo.getText().trim().isEmpty()) {
            ajanlat.ervenyesNap = ERVENYESSEG_ALAP_NAP;
        } else {
            Integer nap = egesz(ervenyesMezo.getText());
            if (nap != null) {
                ajanlat.ervenyesNap = nap > 0 ? nap : ERVENYESSEG_ALAP_NAP;
            }
        }
        szamMezo(utazasMezo, ertek -> ajanlat.utazasKm = ertek);
        szamMezo(oradijMezo, ertek -> ajanlat.oradij = ertek);
        kedvezmenyOlvas();
        ajanlat.haszonKezi = !haszonAuto.isSelected();
        haszonMezo.setEnabled(ajanlat.haszonKezi);
        if (ajanlat.haszonKezi) {
            szamMezo(haszonMezo, ertek -> ajanlat.haszonSzazalek = ertek);
        }
        szamMezo(vizszintesMezo, ertek -> ajanlat.vizszintesHordasM = ertek < 0 ? 0 : ertek);
        if (emeletMezo.getText().trim().isEmpty()) {
            ajanlat.emelet = 0;
        } else {
            Integer emelet = egesz(emeletMezo.getText());
            if (emelet != null) {
                ajanlat.emelet = Math.max(0, emelet);
            }
        }
        ajanlat.lift = liftKapcsolo.isSelected();
        ajanlat.hulladekElszallitas = hulladekKapcsolo.isSelected();
        ajanlat.euroKimenet = euroKapcsolo.isSelected();
        if (euroArfolyamMezo.getText() == null || euroArfolyamMezo.getText().trim().isEmpty()) {
            ajanlat.euroArfolyam = 0d;
        } else {
            Double arfolyam = olvas(euroArfolyamMezo.getText());
            ajanlat.euroArfolyam = arfolyam == null || arfolyam < 0d ? 0d : arfolyam;
        }
        euroMezoAllapot();
        szamMezo(afaMezo, ertek -> ajanlat.afaSzazalek = ertek);
        if (letszamMezo.getText().trim().isEmpty()) {
            ajanlat.letszam = 2;
        } else {
            Integer fo = egesz(letszamMezo.getText());
            if (fo != null) {
                ajanlat.letszam = fo < 1 ? 1 : fo;
            }
        }
        if (napiOraMezo.getText().trim().isEmpty()) {
            ajanlat.napiOra = beallitas == null || beallitas.napiOra <= 0 ? 8 : beallitas.napiOra;
        } else {
            szamMezo(napiOraMezo, ertek -> ajanlat.napiOra = ertek);
        }
    }

    /**
     * A két mező üres bontásnál a régi közös százalékot mutatja, és azt nem írja felül.
     * Amint eltérnek tőle, a bontott százalékok érvényesek (az üres mező 0).
     */
    private void kedvezmenyOlvas() {
        if (ajanlat == null) {
            return;
        }
        double anyag = uresSzazalek(anyagKedvezmenyMezo);
        double munka = uresSzazalek(munkadijKedvezmenyMezo);
        boolean megUres = ajanlat.anyagKedvezmenySzazalek == null && ajanlat.munkadijKedvezmenySzazalek == null;
        if (megUres && Math.abs(anyag - ajanlat.kedvezmenySzazalek) < 0.0005d
                && Math.abs(munka - ajanlat.kedvezmenySzazalek) < 0.0005d) {
            return;
        }
        ajanlat.anyagKedvezmenySzazalek = anyag;
        ajanlat.munkadijKedvezmenySzazalek = munka;
    }

    /**
     * @return hamis, ha a szöveg nem szám: a cella változatlan marad
     */
    private boolean kedvezmenyesArIras(GipszFelulet f, String szoveg, Double v, boolean anyag, int rowIndex) {
        if (szoveg.isEmpty()) {
            if (anyag) {
                f.kedvezmenyesAnyagKezi = null;
            } else {
                f.kedvezmenyesMunkadijKezi = null;
            }
            return true;
        }
        if (v == null) {
            return false;
        }
        GipszSorEredmeny sor = sorEredmeny(rowIndex);
        double vallalt = sor == null ? 0 : (anyag ? sor.vallaltAnyagEgyseg : sor.vallaltMunkaEgyseg);
        double szazalek = anyag
                ? GipszSzamitas.anyagKedvezmenySzazalek(ajanlat)
                : GipszSzamitas.munkadijKedvezmenySzazalek(ajanlat);
        double keplet = GipszSzamitas.kedvezmenyesEgysegar(vallalt, szazalek);
        if (Math.abs(v - keplet) < 0.05d) {
            if (anyag) {
                f.kedvezmenyesAnyagKezi = null;
            } else {
                f.kedvezmenyesMunkadijKezi = null;
            }
            return true;
        }
        if (anyag) {
            f.kedvezmenyesAnyagKezi = v;
        } else {
            f.kedvezmenyesMunkadijKezi = v;
        }
        return true;
    }

    private static double uresSzazalek(JTextField mezo) {
        if (mezo.getText().trim().isEmpty()) {
            return 0;
        }
        Double ertek = olvas(mezo.getText());
        return ertek == null ? 0 : ertek;
    }

    private void szamMezo(JTextField mezo, java.util.function.DoubleConsumer cel) {
        if (mezo.getText().trim().isEmpty()) {
            cel.accept(0);
            return;
        }
        Double v = olvas(mezo.getText());
        if (v != null) {
            cel.accept(v);
        }
    }

    private void szamolEsFrissit() {
        if (!hangos() || ajanlat == null) {
            return;
        }
        fejOlvas();
        helyisegFejlecFrissit();
        try {
            // A kétparaméteres szamol a legutóbb betöltött statikus katalógust használja.
            // Azt a normaablak cseréli le, és csak a kijelölt tételre ír egységárat.
            // Itt a kalkuláció saját listáját oldjuk fel, és ugyanezt adjuk a számításnak.
            List<GipszNorma> katalogus = tarolo == null ? null : tarolo.mindenNormaKalkulaciohoz();
            if (tarolo != null) {
                tarolo.feloldAjanlat(ajanlat, katalogus);
            }
            eredmeny = beallitas == null ? null : GipszSzamitas.szamol(ajanlat, beallitas, katalogus);
            utolsoSzamitasHiba = null;
        } catch (Exception ex) {
            hibaEgyszer(ex);
            return;
        }
        if (feluletTabla.isEditing()) {
            SwingUtilities.invokeLater(this::nezetFrissit);
        } else {
            nezetFrissit();
        }
    }

    private void nezetFrissit() {
        if (!hangos()) {
            return;
        }
        int sor = feluletTabla.getSelectedRow();
        if (!feluletTabla.isEditing() && feluletModell.getRowCount() > 0) {
            if (feluletTabla.getRowCount() != feluletModell.getRowCount()) {
                feluletModell.fireTableDataChanged();
            } else {
                feluletModell.fireTableRowsUpdated(0, feluletModell.getRowCount() - 1);
            }
        }
        if (sor >= 0 && sor < feluletTabla.getRowCount() && feluletTabla.getSelectedRow() != sor) {
            feluletTabla.setRowSelectionInterval(sor, sor);
        }
        osszesitoFrissit();
        kepletFrissit();
        nyilasCimkeFrissit();
    }

    private void osszesitoFrissit() {
        if (eredmeny == null) {
            for (JLabel cimke : new JLabel[]{anyagNettoErtek, munkadijErtek, kiszallasErtek, anyagKedvezmenyErtek, munkadijKedvezmenyErtek, nettoErtek, afaErtek, bruttoErtek}) {
                cimke.setText("—");
            }
            kiszallasKeplet.setText("");
            kiszallasErtek.setToolTipText(null);
            idotartamCimke.setText("Időtartam: —");
            belsoInfo.setText(" ");
            nettoErtek.setToolTipText(null);
            kedvezmenySorokFrissit(false, "Anyag kedvezmény", false, "Munkadíj kedvezmény");
            return;
        }
        anyagNettoErtek.setText(ft(eredmeny.anyagNetto));
        munkadijErtek.setText(ft(eredmeny.munkadijNetto));
        kiszallasErtek.setText(ft(eredmeny.utazasDij));
        kiszallasKeplet.setText(eredmeny.utazasKeplet == null ? "" : eredmeny.utazasKeplet);
        anyagKedvezmenyErtek.setText(ft(eredmeny.anyagKedvezmeny));
        munkadijKedvezmenyErtek.setText(ft(eredmeny.munkadijKedvezmeny));
        nettoErtek.setText(ft(eredmeny.netto));
        afaErtek.setText(ft(eredmeny.afa));
        bruttoErtek.setText(ft(eredmeny.brutto));
        String belso = eredmeny.utazasKeplet == null ? "" : eredmeny.utazasKeplet;
        belso = belso + "  Emelet: " + emeletFelirat(eredmeny) + ", szorzó " + szam(eredmeny.emeletSzorzo) + ".";
        if (eredmeny.hulladekElszallitas) {
            belso = belso + "  Hulladék: " + m3(eredmeny.hulladekM3) + " m3 (bontásból "
                    + m3(eredmeny.bontasM3) + ", építésből " + m3(eredmeny.epitesM3) + "). Konténer "
                    + eredmeny.kontenerDb + " db " + ft(eredmeny.kontenerDij) + ", pakolás "
                    + ft(eredmeny.pakolasDij) + ", elszállítás " + ft(eredmeny.elszallitasDij) + ".";
        }
        kiszallasKeplet.setText(belso);
        kiszallasErtek.setToolTipText("Már benne van a munkadíjban. " + (eredmeny.utazasKeplet == null ? "" : eredmeny.utazasKeplet));
        belsoInfo.setText(belso.isEmpty() ? " " : belso);
        idotartamCimke.setText("Időtartam: " + eredmeny.munkanap + " munkanap ("
                + szam(eredmeny.osszOra) + " óra, " + eredmeny.letszam + " fő, "
                + szam(eredmeny.napiOra) + " óra/nap)");
        boolean anyagSor = GipszSzamitas.kedvezmenyFtLatszik(eredmeny.anyagKedvezmeny);
        boolean munkaSor = GipszSzamitas.kedvezmenyFtLatszik(eredmeny.munkadijKedvezmeny);
        kedvezmenySorokFrissit(anyagSor, kedvezmenyFelirat("Anyag kedvezmény", GipszSzamitas.anyagKedvezmenySzazalek(ajanlat)),
                munkaSor, kedvezmenyFelirat("Munkadíj kedvezmény", GipszSzamitas.munkadijKedvezmenySzazalek(ajanlat)));
        if (anyagSor || munkaSor) {
            nettoErtek.setToolTipText("Anyag kedvezmény: " + anyagKedvezmenyErtek.getText()
                    + ", munkadíj kedvezmény: " + munkadijKedvezmenyErtek.getText());
        } else {
            nettoErtek.setToolTipText(null);
        }
    }

    private static String emeletFelirat(GipszSzamitasEredmeny eredmeny) {
        String emelet = eredmeny.emelet <= 0 ? "földszint" : eredmeny.emelet + ". emelet";
        if (eredmeny.lift) {
            emelet = emelet + ", lift";
        }
        return emelet;
    }

    private static String kedvezmenyFelirat(String nev, double szazalek) {
        if (!GipszSzamitas.vanKedvezmeny(szazalek)) {
            return nev;
        }
        return nev + " (" + szam(szazalek) + "%)";
    }

    /** A 0 Ft-os oldal nem kerül az összesítőbe. A két kártya a nettó elé kerül. */
    private void kedvezmenySorokFrissit(boolean anyagLatszik, String anyagCimke, boolean munkaLatszik, String munkaCimke) {
        if (osszesitoSzamok == null || anyagKedvezmenyKartya == null || munkadijKedvezmenyKartya == null) {
            return;
        }
        if (anyagKedvezmenyCim != null && anyagCimke != null) {
            anyagKedvezmenyCim.setText(anyagCimke);
        }
        if (munkadijKedvezmenyCim != null && munkaCimke != null) {
            munkadijKedvezmenyCim.setText(munkaCimke);
        }
        if (anyagKedvezmenyBent) {
            osszesitoSzamok.remove(anyagKedvezmenyKartya);
            anyagKedvezmenyBent = false;
        }
        if (munkadijKedvezmenyBent) {
            osszesitoSzamok.remove(munkadijKedvezmenyKartya);
            munkadijKedvezmenyBent = false;
        }
        int index = Math.min(3, osszesitoSzamok.getComponentCount());
        if (anyagLatszik) {
            osszesitoSzamok.add(anyagKedvezmenyKartya, index);
            anyagKedvezmenyBent = true;
            index++;
        }
        if (munkaLatszik) {
            osszesitoSzamok.add(munkadijKedvezmenyKartya, Math.min(index, osszesitoSzamok.getComponentCount()));
            munkadijKedvezmenyBent = true;
        }
        osszesitoSzamok.revalidate();
        osszesitoSzamok.repaint();
    }

    /**
     * A két kedvezményes oszlop mindig látszik a szerkesztőben, a vállalt egységárak mellett.
     * Az egyező ár elrejtése csak a kész ajánlaton van.
     */
    private void kedvezmenyesOszlopElokeszit() {
        kedvezmenyOszlopTipp(COL_KEDV_ANYAG, "Kedvezményes anyagár. Üres cella: a százalék. Beírt szám csak erre a sorra vonatkozik.");
        kedvezmenyOszlopTipp(COL_KEDV_MUNKA, "Kedvezményes munkadíj. Üres cella: a százalék. Beírt szám csak erre a sorra vonatkozik.");
        oszlopMelle(COL_KEDV_MUNKA, COL_MUNKA_EGYS);
        oszlopMelle(COL_KEDV_ANYAG, COL_ANYAG_EGYS);
        oszlopMelle(COL_KIIRAS, COL_NEV);
        int kiirasNezet = feluletTabla.convertColumnIndexToView(COL_KIIRAS);
        if (kiirasNezet >= 0) {
            kiirasOszlop = feluletTabla.getColumnModel().getColumn(kiirasNezet);
            kiirasOszlop.setPreferredWidth(220);
            kiirasOszlop.setCellRenderer(new DefaultTableCellRenderer() {
                @Override
                public Component getTableCellRendererComponent(JTable table, Object value, boolean isSelected,
                        boolean hasFocus, int row, int column) {
                    super.getTableCellRendererComponent(table, value, isSelected, hasFocus, row, column);
                    String szoveg = value == null ? "" : String.valueOf(value);
                    setToolTipText(szoveg.isBlank() ? "Ehhez a sorhoz nincs kiírás szerinti megnevezés." : szoveg);
                    return this;
                }
            });
        }
        kiirasOszlopFrissit();
    }

    /** A Kiírás oszlop csak külső fájl megnyitása után látszik. Saját ajánlaton rejtve marad. */
    private void kiirasOszlopFrissit() {
        if (kiirasOszlop == null) {
            return;
        }
        boolean kell = GipszKoltsegvetesAzonossag.kulsoFajlMegnyitva(ajanlat);
        int nezet = feluletTabla.convertColumnIndexToView(COL_KIIRAS);
        if (kell && nezet < 0) {
            feluletTabla.addColumn(kiirasOszlop);
            oszlopMelle(COL_KIIRAS, COL_NEV);
        } else if (!kell && nezet >= 0) {
            kiirasOszlop = feluletTabla.getColumnModel().getColumn(nezet);
            feluletTabla.removeColumn(kiirasOszlop);
        }
    }

    private void kedvezmenyOszlopTipp(int oszlop, String tipp) {
        int view = feluletTabla.convertColumnIndexToView(oszlop);
        if (view < 0) {
            return;
        }
        feluletTabla.getColumnModel().getColumn(view).setCellRenderer(new DefaultTableCellRenderer() {
            @Override
            public Component getTableCellRendererComponent(JTable table, Object value, boolean isSelected,
                    boolean hasFocus, int row, int column) {
                super.getTableCellRendererComponent(table, value, isSelected, hasFocus, row, column);
                setHorizontalAlignment(SwingConstants.RIGHT);
                setToolTipText(tipp);
                return this;
            }
        });
    }

    /** A modellvégi oszlopot a megadott oszlop mögé teszi. Egyszer, induláskor. */
    private void oszlopMelle(int model, int modelUtan) {
        int innen = feluletTabla.convertColumnIndexToView(model);
        int utan = feluletTabla.convertColumnIndexToView(modelUtan);
        if (innen < 0 || utan < 0) {
            return;
        }
        int cel = utan + 1;
        if (innen < cel) {
            cel--;
        }
        if (innen != cel && cel >= 0) {
            feluletTabla.moveColumn(innen, cel);
        }
    }

    private void kepletFrissit() {
        GipszSorEredmeny sor = sorEredmeny(feluletTabla.getSelectedRow());
        if (kijeloltFelulet() == null) {
            keplet.setText("Válasszon egy felületet.");
            anyagLista.setText("");
            keplet.setToolTipText(null);
            return;
        }
        if (sor == null) {
            keplet.setText("Ehhez a sorhoz még nincs számítás.");
            anyagLista.setText("");
            keplet.setToolTipText(null);
            return;
        }
        keplet.setText(sor.keplet == null ? "" : sor.keplet);
        anyagLista.setText(anyagSzoveg(sor));
        keplet.setToolTipText(anyagLista.getText());
        keplet.setCaretPosition(0);
    }

    private void nyilasCimkeFrissit() {
        meretSugoFrissit();
        kiirasCimkeFrissit();
        GipszFelulet f = kijeloltFelulet();
        if (f == null || f.nyilasok == null || f.nyilasok.isEmpty()) {
            nyilasCimke.setText("Nincs nyílás a kijelölt felületen.");
            return;
        }
        StringBuilder sb = new StringBuilder("Nyílások: ");
        for (int i = 0; i < f.nyilasok.size(); i++) {
            if (i > 0) {
                sb.append("; ");
            }
            sb.append(nyilasFelirat(f.nyilasok.get(i)));
        }
        nyilasCimke.setText(sb.toString());
    }

    private void meretSugoFrissit() {
        meretSugo.setText(meretSugoSzoveg(kijeloltFelulet()));
    }

    private void kiirasCimkeFrissit() {
        if (!GipszKoltsegvetesAzonossag.kulsoFajlMegnyitva(ajanlat)) {
            kiirasCimke.setText(" ");
            kiirasCimke.setToolTipText(null);
            return;
        }
        GipszFelulet f = kijeloltFelulet();
        String kiiras = GipszKoltsegvetesAzonossag.kiirasFelirat(f);
        if (kiiras.isEmpty()) {
            kiirasCimke.setText(" ");
            kiirasCimke.setToolTipText(null);
            return;
        }
        kiirasCimke.setText("Kiírás: " + kiiras);
        kiirasCimke.setToolTipText(kiiras);
    }

    private int modellOszlop(int nezetOszlop) {
        if (nezetOszlop < 0) {
            return -1;
        }
        return feluletTabla.convertColumnIndexToModel(nezetOszlop);
    }

    private int nezetOszlop(int modellOszlop) {
        if (modellOszlop < 0) {
            return -1;
        }
        return feluletTabla.convertColumnIndexToView(modellOszlop);
    }

    private String meretSugoSzoveg(GipszFelulet f) {
        if (f == null) {
            return "Válasszon sort: a méret a tétel egységétől függ.";
        }
        String e = egyseg(f);
        if (fm(e)) {
            return "Méret 1 = hossz, Méret 2 nem számít.";
        }
        if (db(e)) {
            return "Méret 1 = darab, Méret 2 nem számít.";
        }
        if (egyDimenzio(e)) {
            return "Méret 1 = a tétel mennyisége (" + e + "), Méret 2 nem számít.";
        }
        if (m2(e)) {
            String kat = "";
            if (!(f.egyedi && f.normaId <= 0)) {
                kat = kategoriaNev(normaKeres(f.normaId)).toLowerCase(HU);
            }
            if (kat.contains("álmennyezet") || kat.contains("almennyezet")) {
                return "Méret 1 = hossz, Méret 2 = szélesség.";
            }
            if (kat.contains("fal") || kat.contains("tető") || kat.contains("teto") || kat.contains("akna")) {
                return "Méret 1 = hossz, Méret 2 = magasság.";
            }
            return "Méret 1 és Méret 2 szorzata a terület.";
        }
        return "Méret 1 és Méret 2 a tétel egységétől függ.";
    }

    private String anyagSzoveg(GipszSorEredmeny sor) {
        if (sor.anyagSorok == null || sor.anyagSorok.isEmpty()) {
            return "Nincs anyag sor.";
        }
        StringBuilder sb = new StringBuilder();
        for (GipszAnyagSor a : sor.anyagSorok) {
            if (a == null) {
                continue;
            }
            if (sb.length() > 0) {
                sb.append('\n');
            }
            String nev = a.nev == null || a.nev.isBlank() ? "Anyag" : a.nev;
            sb.append(nev).append("    ").append(szam(a.mennyiseg)).append(' ').append(ures(a.egyseg))
                    .append("    × ").append(ft(a.egysegar)).append("    = ").append(ft(a.osszesen));
        }
        return sb.length() == 0 ? "Nincs anyag sor." : sb.toString();
    }

    private GipszSorEredmeny sorEredmeny(int feluletSor) {
        if (eredmeny == null || eredmeny.sorok == null || ajanlat == null || ajanlat.helyisegek == null || feluletSor < 0) {
            return null;
        }
        GipszHelyiseg aktualis = szerkesztettHelyiseg();
        if (aktualis == null) {
            return null;
        }
        int idx = 0;
        for (GipszHelyiseg h : ajanlat.helyisegek) {
            int db = h.feluletek == null ? 0 : h.feluletek.size();
            if (h == aktualis) {
                int global = idx + feluletSor;
                if (global >= 0 && global < eredmeny.sorok.size()) {
                    return eredmeny.sorok.get(global);
                }
                return null;
            }
            idx += db;
        }
        return null;
    }

    private void normakBetolt() {
        normakMind = tarolo.mindenNormaKalkulaciohoz();
        if (normakMind == null) {
            normakMind = new ArrayList<>();
        }
        normak = new ArrayList<>();
        for (GipszNorma n : normakMind) {
            if (n != null && n.aktiv) {
                normak.add(n);
            }
        }
    }

    private void katalogusFrissit() {
        String elozo = kategoriaLista.getSelectedValue();
        List<GipszNorma> forras = rendezettNormak(true);
        kategoriaModel.clear();
        for (String kat : kategoriak(forras)) {
            kategoriaModel.addElement(kat);
        }
        if (kategoriaModel.isEmpty()) {
            tetelModell.fireTableDataChanged();
            return;
        }
        int idx = 0;
        if (elozo != null) {
            int talalt = kategoriaModel.indexOf(elozo);
            if (talalt >= 0) {
                idx = talalt;
            }
        }
        kategoriaLista.setSelectedIndex(idx);
        tetelModell.fireTableDataChanged();
    }

    private List<GipszNorma> lathatoTetelek() {
        String kat = kategoriaLista.getSelectedValue();
        if (kat == null) {
            return new ArrayList<>();
        }
        String keres = tetelKeres.getText();
        List<GipszNorma> forras = rendezettNormak(true);
        List<GipszNorma> lista = new ArrayList<>();
        for (GipszNorma n : forras) {
            if (n == null || !kat.equals(kategoriaNev(n))) {
                continue;
            }
            if (!illeszkedikTetel(n, keres)) {
                continue;
            }
            lista.add(n);
        }
        return lista;
    }

    private static boolean illeszkedikTetel(GipszNorma n, String keres) {
        if (keres == null || keres.isBlank()) {
            return true;
        }
        String q = keres.trim().toLowerCase(HU);
        String szoveg = ((n.kod == null ? "" : n.kod) + " " + (n.nev == null ? "" : n.nev)).toLowerCase(HU);
        return szoveg.contains(q);
    }

    private List<GipszNorma> rendezettNormak(boolean csakAktiv) {
        LinkedHashMap<Integer, GipszNorma> map = new LinkedHashMap<>();
        if (normak != null) {
            for (GipszNorma n : normak) {
                if (n != null && n.aktiv) {
                    map.put(n.id, n);
                }
            }
        }
        if (!csakAktiv && ajanlat != null && ajanlat.helyisegek != null) {
            for (GipszHelyiseg h : ajanlat.helyisegek) {
                if (h.feluletek == null) {
                    continue;
                }
                for (GipszFelulet f : h.feluletek) {
                    GipszNorma n = normaKeres(f.normaId);
                    if (n != null && !map.containsKey(n.id)) {
                        map.put(n.id, n);
                    }
                }
            }
        }
        List<GipszNorma> lista = new ArrayList<>(map.values());
        lista.sort(Comparator
                .comparingInt((GipszNorma n) -> kategoriaSorrend(kategoriaNev(n)))
                .thenComparingInt(n -> n.sorrend)
                .thenComparing(n -> n.kod == null ? "" : n.kod, String.CASE_INSENSITIVE_ORDER));
        return lista;
    }

    private GipszNorma normaKeres(int id) {
        if (normak != null) {
            for (GipszNorma n : normak) {
                if (n != null && n.id == id) {
                    return n;
                }
            }
        }
        if (normakMind != null) {
            for (GipszNorma n : normakMind) {
                if (n != null && n.id == id) {
                    return n;
                }
            }
        }
        return null;
    }


    private static String kategoriaNev(GipszNorma n) {
        if (n != null && n.eszkozKategoria != null && !n.eszkozKategoria.isBlank()) {
            return n.eszkozKategoria.trim();
        }
        if (n == null || n.kategoria == null || n.kategoria.isBlank()) {
            return "Egyéb";
        }
        return n.kategoria.trim();
    }

    private static int kategoriaSorrend(String kat) {
        String kulcs = GipszEszkozKapocs.sorrendKulcs(kat);
        for (int i = 0; i < KATEGORIA_SORREND.length; i++) {
            if (KATEGORIA_SORREND[i].equalsIgnoreCase(kulcs)) {
                return i;
            }
        }
        return KATEGORIA_SORREND.length;
    }

    private static List<String> kategoriak(List<GipszNorma> forras) {
        List<String> talalt = new ArrayList<>();
        if (forras != null) {
            for (GipszNorma n : forras) {
                String kat = kategoriaNev(n);
                if (!talalt.contains(kat)) {
                    talalt.add(kat);
                }
            }
        }
        List<String> rendezett = new ArrayList<>();
        for (String fix : KATEGORIA_SORREND) {
            if (talalt.contains(fix)) {
                rendezett.add(fix);
            }
        }
        for (String kat : talalt) {
            if (!rendezett.contains(kat)) {
                rendezett.add(kat);
            }
        }
        return rendezett;
    }

    private void munkaKivalasztva() {
        if (munkaFaTolt || !hangos() || ajanlat == null) {
            return;
        }
        Object utolso = munkaFa.getLastSelectedPathComponent();
        if (!(utolso instanceof DefaultMutableTreeNode)) {
            return;
        }
        Object adat = ((DefaultMutableTreeNode) utolso).getUserObject();
        if (!(adat instanceof FaElem)) {
            return;
        }
        GipszTarolo.MunkaSor sor = ((FaElem) adat).munka;
        if (sor == null) {
            return;
        }
        ajanlat.munkaid = sor.id;
        nevMezo.setText(sor.nev);
        helyszinMezo.setText(sor.cim);
        generalMegrendeloKitolt(sor);
    }

    private void munkaLevalaszt() {
        if (ajanlat == null) {
            return;
        }
        munkaFaTolt = true;
        try {
            munkaFa.clearSelection();
        } finally {
            munkaFaTolt = false;
        }
        ajanlat.munkaid = null;
    }

    /**
     * A főablak {@code AblakFrissit("GipszArajanlatAblak")} hívja, ha máshol új munka
     * jött létre, vagy változott a munka fázisa. Az archív munkák rejtve maradnak.
     */
    public void AblakFrissit() {
        if (SwingUtilities.isEventDispatchThread()) {
            munkaFaToltes();
        } else {
            SwingUtilities.invokeLater(this::munkaFaToltes);
        }
    }

    private void munkaFaToltes() {
        if (tarolo == null) {
            return;
        }
        Integer id = ajanlat == null ? null : ajanlat.munkaid;
        List<GipszTarolo.MunkaSor> munkak;
        try {
            munkak = tarolo.listazMunkak();
        } catch (Exception ex) {
            munkak = new ArrayList<>();
        }
        GipszTarolo.MunkaSor kapcsoltMunka = null;
        Map<Integer, List<GipszTarolo.MunkaSor>> csoportok = new LinkedHashMap<>();
        for (int allapot = 0; allapot < ALLAPOT_NEVEK.length; allapot++) {
            csoportok.put(allapot, new ArrayList<>());
        }
        List<GipszTarolo.MunkaSor> egyeb = new ArrayList<>();
        List<GipszTarolo.MunkaSor> kapcsoltArchiv = new ArrayList<>();
        for (GipszTarolo.MunkaSor sor : munkak) {
            if (sor == null) {
                continue;
            }
            if (id != null && sor.id == id) {
                kapcsoltMunka = sor;
            }
            if (sor.allapot == Funkciok.MUNKA_ALLAPOT_ARCHIV) {
                if (id != null && sor.id == id) {
                    kapcsoltArchiv.add(sor);
                }
                continue;
            }
            if (sor.allapot >= 0 && sor.allapot < ALLAPOT_NEVEK.length) {
                csoportok.get(sor.allapot).add(sor);
            } else {
                egyeb.add(sor);
            }
        }
        Comparator<GipszTarolo.MunkaSor> rendezo = Comparator
                .comparing((GipszTarolo.MunkaSor s) -> s.nev == null ? "" : s.nev, String.CASE_INSENSITIVE_ORDER)
                .thenComparingInt(s -> s.id);
        DefaultMutableTreeNode gyoker = new DefaultMutableTreeNode(new FaElem("Munkák", null));
        for (Map.Entry<Integer, List<GipszTarolo.MunkaSor>> bejegyzes : csoportok.entrySet()) {
            munkaCsoport(gyoker, ALLAPOT_NEVEK[bejegyzes.getKey()], bejegyzes.getValue(), rendezo);
        }
        munkaCsoport(gyoker, "Archív", kapcsoltArchiv, rendezo);
        munkaCsoport(gyoker, "Egyéb állapot", egyeb, rendezo);
        List<List<String>> nyitva = faNyitottCimkek();
        munkaFaTolt = true;
        try {
            munkaFa.setModel(new DefaultTreeModel(gyoker));
            faNyitottVissza(nyitva);
            if (id != null) {
                kivalasztMunkat(gyoker, id);
            } else {
                munkaFa.clearSelection();
            }
        } finally {
            munkaFaTolt = false;
        }
        generalMegrendeloKitolt(kapcsoltMunka);
    }

    /** A már kinyitott fázis- és kivitelezőágak, hogy a frissítés ne csukja össze a fát. */
    private List<List<String>> faNyitottCimkek() {
        List<List<String>> lista = new ArrayList<>();
        Object gyoker = munkaFa.getModel() == null ? null : munkaFa.getModel().getRoot();
        if (!(gyoker instanceof DefaultMutableTreeNode)) {
            return lista;
        }
        Enumeration<TreePath> nyitott = munkaFa.getExpandedDescendants(new TreePath(gyoker));
        if (nyitott == null) {
            return lista;
        }
        while (nyitott.hasMoreElements()) {
            List<String> cimkek = new ArrayList<>();
            for (Object elem : nyitott.nextElement().getPath()) {
                if (elem instanceof DefaultMutableTreeNode) {
                    Object adat = ((DefaultMutableTreeNode) elem).getUserObject();
                    cimkek.add(adat == null ? "" : adat.toString());
                }
            }
            if (!cimkek.isEmpty()) {
                lista.add(cimkek);
            }
        }
        return lista;
    }

    private void faNyitottVissza(List<List<String>> nyitva) {
        if (nyitva == null || nyitva.isEmpty()) {
            return;
        }
        Object gyoker = munkaFa.getModel() == null ? null : munkaFa.getModel().getRoot();
        if (!(gyoker instanceof DefaultMutableTreeNode)) {
            return;
        }
        for (List<String> cimkek : nyitva) {
            DefaultMutableTreeNode node = (DefaultMutableTreeNode) gyoker;
            int kezdet = 0;
            Object rootAdat = node.getUserObject();
            String rootCim = rootAdat == null ? "" : rootAdat.toString();
            if (!cimkek.isEmpty() && rootCim.equals(cimkek.get(0))) {
                kezdet = 1;
            }
            boolean ok = true;
            for (int i = kezdet; i < cimkek.size(); i++) {
                DefaultMutableTreeNode kov = gyerekCim(node, cimkek.get(i));
                if (kov == null) {
                    ok = false;
                    break;
                }
                node = kov;
            }
            if (ok) {
                munkaFa.expandPath(new TreePath(node.getPath()));
            }
        }
    }

    private static DefaultMutableTreeNode gyerekCim(DefaultMutableTreeNode szulo, String cim) {
        for (int i = 0; i < szulo.getChildCount(); i++) {
            DefaultMutableTreeNode gyerek = (DefaultMutableTreeNode) szulo.getChildAt(i);
            Object adat = gyerek.getUserObject();
            String szoveg = adat == null ? "" : adat.toString();
            if (szoveg.equals(cim)) {
                return gyerek;
            }
        }
        return null;
    }

    private void generalMegrendeloKitolt(GipszTarolo.MunkaSor sor) {
        if (sor == null || !megrendeloMezo.getText().trim().isEmpty()) {
            return;
        }
        String kivitelezoNev = sor.generalNev == null ? "" : sor.generalNev.trim();
        if (kivitelezoNev.isEmpty() || "Nem generál munka".equalsIgnoreCase(kivitelezoNev)) {
            return;
        }
        megrendeloMezo.setText(kivitelezoNev);
        if (ajanlat != null) {
            ajanlat.megrendelo = kivitelezoNev;
        }
    }

    private static void munkaCsoport(DefaultMutableTreeNode gyoker, String cim, List<GipszTarolo.MunkaSor> lista,
            Comparator<GipszTarolo.MunkaSor> rendezo) {
        if (lista == null || lista.isEmpty()) {
            return;
        }
        Map<String, List<GipszTarolo.MunkaSor>> szerint = new LinkedHashMap<>();
        for (GipszTarolo.MunkaSor sor : lista) {
            if (sor == null) {
                continue;
            }
            szerint.computeIfAbsent(kivitelezoCsoport(sor), kulcs -> new ArrayList<>()).add(sor);
        }
        List<String> nevek = new ArrayList<>();
        for (Map.Entry<String, List<GipszTarolo.MunkaSor>> bejegyzes : szerint.entrySet()) {
            if (bejegyzes.getValue() != null && !bejegyzes.getValue().isEmpty()) {
                nevek.add(bejegyzes.getKey());
            }
        }
        if (nevek.isEmpty()) {
            return;
        }
        nevek.sort((a, b) -> {
            if (SAJAT_GENERAL.equals(a)) {
                return SAJAT_GENERAL.equals(b) ? 0 : -1;
            }
            if (SAJAT_GENERAL.equals(b)) {
                return 1;
            }
            return a.compareToIgnoreCase(b);
        });
        DefaultMutableTreeNode allapot = new DefaultMutableTreeNode(new FaElem(cim, null));
        for (String nev : nevek) {
            List<GipszTarolo.MunkaSor> munkak = szerint.get(nev);
            if (munkak == null || munkak.isEmpty()) {
                continue;
            }
            munkak.sort(rendezo);
            DefaultMutableTreeNode kivitelezo = new DefaultMutableTreeNode(new FaElem(nev, null));
            for (GipszTarolo.MunkaSor sor : munkak) {
                kivitelezo.add(new DefaultMutableTreeNode(new FaElem(munkaFelirat(sor), sor)));
            }
            allapot.add(kivitelezo);
        }
        if (allapot.getChildCount() > 0) {
            gyoker.add(allapot);
        }
    }

    private static String kivitelezoCsoport(GipszTarolo.MunkaSor sor) {
        if (sajatGeneral(sor)) {
            return SAJAT_GENERAL;
        }
        String nev = sor.generalNev == null ? "" : sor.generalNev.trim();
        return nev.isEmpty() ? "Névtelen kivitelező" : nev;
    }

    private static boolean sajatGeneral(GipszTarolo.MunkaSor sor) {
        String id = sor.generalId == null ? "" : sor.generalId.trim();
        if (id.isEmpty() || "0".equals(id)) {
            return true;
        }
        String nev = sor.generalNev == null ? "" : sor.generalNev.trim();
        return "Generál kivitelezés".equalsIgnoreCase(nev);
    }

    private void kivalasztMunkat(DefaultMutableTreeNode gyoker, int id) {
        List<Object> ut = new ArrayList<>();
        if (!kivalasztMunkatBenne(gyoker, id, ut)) {
            munkaFa.clearSelection();
        }
    }

    private boolean kivalasztMunkatBenne(DefaultMutableTreeNode node, int id, List<Object> ut) {
        ut.add(node);
        Object adat = node.getUserObject();
        if (adat instanceof FaElem) {
            GipszTarolo.MunkaSor munka = ((FaElem) adat).munka;
            if (munka != null && munka.id == id) {
                munkaFa.setSelectionPath(new TreePath(ut.toArray()));
                return true;
            }
        }
        for (int i = 0; i < node.getChildCount(); i++) {
            if (kivalasztMunkatBenne((DefaultMutableTreeNode) node.getChildAt(i), id, ut)) {
                return true;
            }
        }
        ut.remove(ut.size() - 1);
        return false;
    }

    private static String munkaFelirat(GipszTarolo.MunkaSor sor) {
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

    private void ujMunkaDialog() {
        if (tarolo == null || ajanlat == null) {
            hiba("Az adattár nem elérhető.");
            return;
        }
        JTextField nev = new JTextField(24);
        JTextField cim = new JTextField(24);
        JComboBox<String> kivitelezo = new JComboBox<>();
        String alapKivitelezo = null;
        try {
            for (String taroltNev : tarolo.kivitelezok()) {
                String felirat = "Generál kivitelezés".equalsIgnoreCase(taroltNev)
                        ? "Saját generálkivitelezés" : taroltNev;
                kivitelezo.addItem(felirat);
                if ("Nem generál munka".equalsIgnoreCase(taroltNev)) {
                    alapKivitelezo = felirat;
                }
            }
        } catch (Exception ex) {
            hiba(ex);
        }
        if (alapKivitelezo != null) {
            kivitelezo.setSelectedItem(alapKivitelezo);
        }
        JPanel panel = new JPanel(new GridBagLayout());
        mezoEgy(panel, 0, "Munka neve", nev);
        mezoEgy(panel, 1, "Cím", cim);
        mezoEgy(panel, 2, "Kivitelező", kivitelezo);
        int valasz = JOptionPane.showConfirmDialog(this, panel, "Új munka", JOptionPane.OK_CANCEL_OPTION, JOptionPane.PLAIN_MESSAGE);
        if (valasz != JOptionPane.OK_OPTION) {
            return;
        }
        String felirat = kivitelezo.getSelectedItem() == null ? "Nem generál munka" : String.valueOf(kivitelezo.getSelectedItem());
        String tarolt = "Saját generálkivitelezés".equalsIgnoreCase(felirat) ? "Generál kivitelezés" : felirat;
        try {
            int id = tarolo.ujMunka(nev.getText(), cim.getText(), tarolt);
            ajanlat.munkaid = id;
            if (foAblak != null) {
                foAblak.AblakFrissit("GipszArajanlatAblak");
                foAblak.AblakFrissit("MunkaLista");
            } else {
                munkaFaToltes();
            }
            nevMezo.setText(nev.getText().trim());
            helyszinMezo.setText(cim.getText().trim());
        } catch (Exception ex) {
            String uzenet = ex.getMessage();
            if (uzenet == null || uzenet.isBlank()) {
                hiba(ex);
            } else {
                hiba(uzenet);
            }
        }
    }

    private String normaFelirat(GipszNorma n) {
        String kat = n.kategoria == null ? "" : n.kategoria.trim();
        String kod = n.kod == null ? "" : n.kod.trim();
        String nev = n.nev == null ? "" : n.nev.trim();
        String jobb = (kod + " " + nev).trim();
        String szoveg;
        if (kat.isEmpty()) {
            szoveg = jobb;
        } else if (jobb.isEmpty()) {
            szoveg = kat;
        } else {
            szoveg = kat + " — " + jobb;
        }
        if (!n.aktiv) {
            szoveg = szoveg + " (inaktív)";
        }
        return szoveg;
    }

    private File belsoFajl() {
        if (ajanlat == null || ajanlat.munkaid == null || ajanlat.munkaid <= 0) {
            return new File(fajlNev() + " belső kalkuláció.pdf");
        }
        String munkaNev = tarolo == null ? "" : tarolo.munkaNev(ajanlat.munkaid);
        String alap = munkaNev.isEmpty() ? fajlNev() : tisztaFajlNev(munkaNev);
        String fajl = alap + " belső kalkuláció.pdf";
        String drive = foAblak == null ? "" : foAblak.one_drive;
        File mappa = tarolo == null ? null : tarolo.letezoMunkaMappa(ajanlat.munkaid, drive);
        if (mappa == null) {
            return new File(fajl);
        }
        return new File(mappa, fajl);
    }

    private GipszHelyiseg kijeloltHelyiseg() {
        return helyisegLista.getSelectedValue();
    }

    private static boolean altalanos(GipszHelyiseg h) {
        if (h == null || h.nev == null || h.nev.trim().isEmpty()) {
            return h != null;
        }
        return ALTALANOS.equalsIgnoreCase(h.nev.trim());
    }

    /** A névtelen és az Általános sorok egy helyiséggé állnak össze, a lista elején. */
    private void biztositAltalanos() {
        if (ajanlat == null) {
            return;
        }
        if (ajanlat.helyisegek == null) {
            ajanlat.helyisegek = new ArrayList<>();
        }
        GipszHelyiseg cel = null;
        for (GipszHelyiseg h : ajanlat.helyisegek) {
            if (h != null && h.nev != null && ALTALANOS.equalsIgnoreCase(h.nev.trim())) {
                cel = h;
                break;
            }
        }
        if (cel == null) {
            for (GipszHelyiseg h : ajanlat.helyisegek) {
                if (h != null && (h.nev == null || h.nev.trim().isEmpty())) {
                    cel = h;
                    break;
                }
            }
        }
        if (cel == null) {
            cel = new GipszHelyiseg();
            cel.belmagassagM = 2.75;
            cel.hordasiTavolsagM = 0;
            cel.feluletek = new ArrayList<>();
            ajanlat.helyisegek.add(cel);
        }
        cel.nev = ALTALANOS;
        if (cel.feluletek == null) {
            cel.feluletek = new ArrayList<>();
        }
        List<GipszHelyiseg> torlendo = new ArrayList<>();
        for (GipszHelyiseg h : ajanlat.helyisegek) {
            if (h == null || h == cel || !altalanos(h)) {
                continue;
            }
            if (h.feluletek != null) {
                for (GipszFelulet f : h.feluletek) {
                    if (f != null && !cel.feluletek.contains(f)) {
                        cel.feluletek.add(f);
                    }
                }
            }
            torlendo.add(h);
        }
        ajanlat.helyisegek.removeAll(torlendo);
        ajanlat.helyisegek.remove(cel);
        ajanlat.helyisegek.add(0, cel);
        sorrendHelyisegek();
        sorrendFeluletek(cel);
    }

    private void feluletAthelyez(JButton gomb) {
        biztositAltalanos();
        GipszFelulet f = kijeloltFelulet();
        GipszHelyiseg innen = szerkesztettHelyiseg();
        if (f == null || innen == null) {
            info("Válasszon tételt.");
            return;
        }
        JPopupMenu menu = new JPopupMenu();
        for (GipszHelyiseg cel : ajanlat.helyisegek) {
            if (cel == null || cel == innen) {
                continue;
            }
            String nev = cel.nev == null || cel.nev.isBlank() ? ALTALANOS : cel.nev.trim();
            JMenuItem pont = new JMenuItem(nev);
            pont.addActionListener(e -> athelyezFelulet(innen, cel, f));
            menu.add(pont);
        }
        if (menu.getComponentCount() == 0) {
            info("Nincs másik helyiség.");
            return;
        }
        menu.show(gomb, 0, gomb.getHeight());
    }

    private void athelyezFelulet(GipszHelyiseg innen, GipszHelyiseg cel, GipszFelulet f) {
        if (innen == null || cel == null || f == null || innen.feluletek == null) {
            return;
        }
        if (!innen.feluletek.remove(f)) {
            return;
        }
        if (cel.feluletek == null) {
            cel.feluletek = new ArrayList<>();
        }
        cel.feluletek.add(f);
        if (!altalanos(cel)) {
            munkamagassagAlap(cel, f);
        } else {
            f.munkamagassagKezi = false;
            f.munkamagassagM = null;
        }
        sorrendFeluletek(innen);
        sorrendFeluletek(cel);
        helyisegLista.setSelectedValue(cel, true);
        feluletModell.fireTableDataChanged();
        int sor = cel.feluletek.indexOf(f);
        if (sor >= 0) {
            feluletTabla.setRowSelectionInterval(sor, sor);
        }
        szamolEsFrissit();
    }

    private GipszHelyiseg meglevoAltalanos() {
        if (ajanlat == null || ajanlat.helyisegek == null) {
            return null;
        }
        for (GipszHelyiseg h : ajanlat.helyisegek) {
            if (altalanos(h)) {
                return h;
            }
        }
        return null;
    }

    private GipszHelyiseg szerkesztettHelyiseg() {
        GipszHelyiseg h = kijeloltHelyiseg();
        return h != null ? h : meglevoAltalanos();
    }

    private GipszHelyiseg celHelyiseg() {
        GipszHelyiseg h = kijeloltHelyiseg();
        if (h != null) {
            return h;
        }
        biztositAltalanos();
        h = meglevoAltalanos();
        return h;
    }

    private GipszFelulet kijeloltFelulet() {
        return felulet(feluletTabla.getSelectedRow());
    }

    private GipszFelulet felulet(int row) {
        GipszHelyiseg h = szerkesztettHelyiseg();
        if (h == null || h.feluletek == null || row < 0 || row >= h.feluletek.size()) {
            return null;
        }
        return h.feluletek.get(row);
    }

    private String egyseg(GipszFelulet f) {
        if (f == null) {
            return "";
        }
        if (f.egyedi && f.normaId <= 0) {
            String kulcs = f.egyediEgyseg == null ? "" : f.egyediEgyseg.trim().toLowerCase(HU);
            return "m²".equals(kulcs) ? "m2" : kulcs;
        }
        return egysegNorma(normaKeres(f.normaId));
    }

    private static String egysegNorma(GipszNorma n) {
        if (n == null || n.egyseg == null) {
            return "";
        }
        return n.egyseg.trim().toLowerCase(HU);
    }

    private static boolean m2(String egyseg) {
        return "m2".equals(egyseg) || "m²".equals(egyseg);
    }

    private static boolean fm(String egyseg) {
        return "fm".equals(egyseg);
    }

    private static boolean db(String egyseg) {
        return "db".equals(egyseg);
    }

    private static boolean egyDimenzio(String egyseg) {
        return "m3".equals(egyseg) || "m³".equals(egyseg)
                || "ora".equals(egyseg) || "óra".equals(egyseg)
                || "tetel".equals(egyseg) || "tétel".equals(egyseg);
    }

    private void szerkesztesLezar() {
        if (feluletTabla.isEditing() && feluletTabla.getCellEditor() != null) {
            feluletTabla.getCellEditor().stopCellEditing();
        }
    }

    private void jegyezMeretOszlop(int oszlop) {
        if (oszlop == COL_HOSSZ || oszlop == COL_MAG || oszlop == COL_NETTO) {
            utolsoMeretOszlop = oszlop;
            meretOszlopVolt = true;
        }
    }

    /**
     * Cél oszlop: szerkesztett / kijelölt / utoljára kattintott Méret 1–2 / Nettó.
     * Ha egyik sem egyértelmű: Méret 1; {@code alapertelmezettKi[0]=true} jelzi a szabály-üzenetet.
     */
    private int celMeretOszlop(boolean[] alapertelmezettKi) {
        if (feluletTabla.isEditing()) {
            int editing = modellOszlop(feluletTabla.getEditingColumn());
            if (editing == COL_HOSSZ || editing == COL_MAG || editing == COL_NETTO) {
                if (alapertelmezettKi != null && alapertelmezettKi.length > 0) {
                    alapertelmezettKi[0] = false;
                }
                return editing;
            }
        }
        int selected = modellOszlop(feluletTabla.getSelectedColumn());
        if (selected == COL_HOSSZ || selected == COL_MAG || selected == COL_NETTO) {
            if (alapertelmezettKi != null && alapertelmezettKi.length > 0) {
                alapertelmezettKi[0] = false;
            }
            return selected;
        }
        if (meretOszlopVolt) {
            if (alapertelmezettKi != null && alapertelmezettKi.length > 0) {
                alapertelmezettKi[0] = false;
            }
            return utolsoMeretOszlop;
        }
        if (alapertelmezettKi != null && alapertelmezettKi.length > 0) {
            alapertelmezettKi[0] = true;
        }
        return COL_HOSSZ;
    }

    private static String meretOszlopNev(int oszlop) {
        if (oszlop == COL_MAG) {
            return "Méret 2";
        }
        if (oszlop == COL_NETTO) {
            return "Nettó";
        }
        return "Méret 1";
    }

    private void mennyisegATervezobol() {
        if (ajanlat == null) {
            return;
        }
        Integer rajz = ajanlat.forrasRajzId;
        if (rajz == null || rajz <= 0) {
            int nyitott = EpuletTervezoKapu.nyitottRajzId();
            rajz = nyitott > 0 ? nyitott : null;
        }
        if (rajz == null || rajz <= 0) {
            info(EpuletTervezoKapu.RAJZ_KELL);
            return;
        }
        ajanlat.forrasRajzId = rajz;
        String json = null;
        try {
            if (foAblak != null && foAblak.mysql != null) {
                json = new EpuletModellTarolo(foAblak.mysql).betolt(rajz);
            }
        } catch (RuntimeException ex) {
            hiba(ex.getMessage());
            return;
        }
        if (json == null || json.isBlank()) {
            json = EpuletTervezoKapu.memoriaHa(rajz);
        }
        if (json == null || json.isBlank()) {
            info(EpuletTervezoKapu.NINCS_MODELL);
            return;
        }
        List<EpuletMennyisegSor> sorok;
        try {
            sorok = EpuletMennyiseg.importSorok(json);
        } catch (RuntimeException ex) {
            hiba(ex.getMessage() == null ? "A modell mennyisége nem olvasható." : ex.getMessage());
            return;
        }
        EpuletAjanlatBeemel.Osszegzes osszeg = EpuletAjanlatBeemel.beemel(
                ajanlat, sorok, normakMind, alapHulladek());
        sorrendHelyisegek();
        if (ajanlat.helyisegek != null) {
            for (GipszHelyiseg hely : ajanlat.helyisegek) {
                sorrendFeluletek(hely);
            }
        }
        String keresettNev = null;
        for (EpuletMennyisegSor sor : sorok) {
            if (sor != null && sor.label != null && !sor.label.isBlank()) {
                keresettNev = sor.label.trim();
                break;
            }
        }
        helyisegModel.clear();
        int kijeloles = 0;
        if (ajanlat.helyisegek != null) {
            for (GipszHelyiseg hely : ajanlat.helyisegek) {
                if (hely == null) {
                    continue;
                }
                helyisegModel.addElement(hely);
                if (keresettNev != null && hely.feluletek != null) {
                    for (GipszFelulet felulet : hely.feluletek) {
                        if (felulet != null && felulet.nev != null && felulet.nev.trim().equalsIgnoreCase(keresettNev)) {
                            kijeloles = helyisegModel.getSize() - 1;
                        }
                    }
                }
            }
        }
        if (helyisegModel.getSize() > 0) {
            helyisegLista.setSelectedIndex(Math.min(kijeloles, helyisegModel.getSize() - 1));
        }
        feluletModell.fireTableDataChanged();
        szamolEsFrissit();
        info(osszeg.szoveg());
    }

    private void meresRajzrol() {
        GipszFelulet f = kijeloltFelulet();
        if (f == null) {
            JOptionPane.showMessageDialog(this,
                    "Válasszon ki egy felületsort, majd mérjen a rajzról.",
                    "Mérés rajzról", JOptionPane.INFORMATION_MESSAGE);
            return;
        }
        boolean[] alap = {false};
        int celOszlop = celMeretOszlop(alap);
        szerkesztesLezar();

        List<Tervezo> rajzok = Tervezo.nyitottTervezok(foAblak);
        if (rajzok.isEmpty()) {
            JOptionPane.showMessageDialog(this,
                    "Nincs megnyitott rajz. Nyisson meg egy rajzot a munka adatlapjáról.",
                    "Mérés rajzról", JOptionPane.INFORMATION_MESSAGE);
            return;
        }
        Tervezo celRajz;
        if (rajzok.size() == 1) {
            celRajz = rajzok.get(0);
        } else {
            String[] nevek = new String[rajzok.size()];
            for (int i = 0; i < rajzok.size(); i++) {
                nevek[i] = rajzok.get(i).rajzMegjelenitoNev();
            }
            JList<String> lista = new JList<>(nevek);
            lista.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
            lista.setSelectedIndex(0);
            lista.setVisibleRowCount(Math.min(8, nevek.length));
            int valasz = JOptionPane.showConfirmDialog(this,
                    new JScrollPane(lista),
                    "Melyik rajzon mérünk?",
                    JOptionPane.OK_CANCEL_OPTION,
                    JOptionPane.PLAIN_MESSAGE);
            if (valasz != JOptionPane.OK_OPTION || lista.getSelectedIndex() < 0) {
                return;
            }
            celRajz = rajzok.get(lista.getSelectedIndex());
        }

        final int irandoOszlop = celOszlop;
        final boolean jelezAlapertelmezett = alap[0];
        if (!celRajz.vanBeallitottMeretarany()) {
            JOptionPane.showMessageDialog(this,
                    "A kiválasztott rajzon nincs beállított méretarány. Állítsa be a rajzon, majd próbálja újra.",
                    "Mérés rajzról", JOptionPane.INFORMATION_MESSAGE);
            return;
        }
        celRajz.elorehozAblak();
        boolean indult = celRajz.inditAjanlatHosszMeres(
                meter -> SwingUtilities.invokeLater(() -> mertHosszBeir(meter, irandoOszlop, jelezAlapertelmezett)),
                () -> SwingUtilities.invokeLater(this::ajanlatElorehoz));
        if (!indult) {
            JOptionPane.showMessageDialog(this,
                    "A kiválasztott rajzon nincs beállított méretarány. Állítsa be a rajzon, majd próbálja újra.",
                    "Mérés rajzról", JOptionPane.INFORMATION_MESSAGE);
            ajanlatElorehoz();
        }
    }

    private void mertHosszBeir(double meter, int oszlop, boolean alapertelmezett) {
        szerkesztesLezar();
        GipszFelulet f = kijeloltFelulet();
        if (f == null) {
            ajanlatElorehoz();
            JOptionPane.showMessageDialog(this,
                    "A kijelölt felületsor már nem elérhető.",
                    "Mérés rajzról", JOptionPane.INFORMATION_MESSAGE);
            return;
        }
        int cel = oszlop;
        if (cel == COL_MAG && !m2(egyseg(f))) {
            cel = COL_HOSSZ;
        }
        if (cel == COL_NETTO) {
            f.mennyisegKezi = meter;
            f.hosszM = 0;
            f.magassagM = 0;
        } else if (cel == COL_MAG) {
            f.magassagM = meter;
            f.mennyisegKezi = null;
        } else {
            f.hosszM = meter;
            f.mennyisegKezi = null;
            cel = COL_HOSSZ;
        }
        utolsoMeretOszlop = cel;
        szamolEsFrissit();
        ajanlatElorehoz();
        int row = feluletTabla.getSelectedRow();
        int nezetCel = nezetOszlop(cel);
        if (row >= 0 && nezetCel >= 0) {
            feluletTabla.setColumnSelectionInterval(nezetCel, nezetCel);
            feluletTabla.editCellAt(row, nezetCel);
            Component editor = feluletTabla.getEditorComponent();
            if (editor != null) {
                editor.requestFocusInWindow();
            }
        }
        String mezo = meretOszlopNev(cel);
        String uzenet = "A mért hossz (" + szam(meter) + " m) a " + mezo + " mezőbe került.";
        if (alapertelmezett) {
            uzenet += "\n\nSzabály: a gomb a fókuszban lévő / kijelölt Méret 1, Méret 2 vagy Nettó mezőbe ír;"
                    + " ha egyik sem egyértelmű, a Méret 1-be.";
        }
        JOptionPane.showMessageDialog(this, uzenet, "Mérés rajzról", JOptionPane.INFORMATION_MESSAGE);
    }

    private void ajanlatElorehoz() {
        if (foAblak != null && KezeloFelulet.ValtoAblak != null) {
            for (int i = 0; i < KezeloFelulet.ValtoAblak.getTabCount(); i++) {
                if (KezeloFelulet.ValtoAblak.getComponentAt(i) == this) {
                    foAblak.kihagyAdatfrissitestKovetkezoTabValtaskor = true;
                    KezeloFelulet.ValtoAblak.setSelectedIndex(i);
                    foAblak.kihagyAdatfrissitestKovetkezoTabValtaskor = false;
                    foAblak.ValtozottValtoAblakGyors();
                    requestFocusInWindow();
                    return;
                }
            }
        }
        try {
            setSelected(true);
        } catch (PropertyVetoException ignored) {
        }
        toFront();
        requestFocusInWindow();
    }

    private void faPotlas(GipszArajanlat a) {
        if (a.helyisegek == null) {
            a.helyisegek = new ArrayList<>();
        }
        int hs = 0;
        for (GipszHelyiseg h : a.helyisegek) {
            if (h == null) {
                continue;
            }
            h.sorrend = hs++;
            if (h.feluletek == null) {
                h.feluletek = new ArrayList<>();
            }
            int fs = 0;
            for (GipszFelulet f : h.feluletek) {
                if (f == null) {
                    continue;
                }
                f.sorrend = fs++;
                if (f.nyilasok == null) {
                    f.nyilasok = new ArrayList<>();
                }
            }
        }
    }

    private void sorrendHelyisegek() {
        if (ajanlat == null || ajanlat.helyisegek == null) {
            return;
        }
        for (int i = 0; i < ajanlat.helyisegek.size(); i++) {
            ajanlat.helyisegek.get(i).sorrend = i;
        }
    }

    private void sorrendFeluletek(GipszHelyiseg h) {
        if (h == null || h.feluletek == null) {
            return;
        }
        for (int i = 0; i < h.feluletek.size(); i++) {
            h.feluletek.get(i).sorrend = i;
        }
    }

    private boolean vanTartalom() {
        if (ajanlat == null) {
            return false;
        }
        if (ajanlat.id > 0) {
            return true;
        }
        if (ajanlat.nev != null && !ajanlat.nev.isBlank()) {
            return true;
        }
        if (ajanlat.helyisegek == null) {
            return false;
        }
        for (GipszHelyiseg h : ajanlat.helyisegek) {
            if (h != null && h.feluletek != null && !h.feluletek.isEmpty()) {
                return true;
            }
        }
        return false;
    }

    private String fejFelirat(GipszArajanlat a) {
        String nev = a.nev == null ? "" : a.nev.trim();
        if (!nev.isEmpty()) {
            return nev;
        }
        String datum = a.datum == null ? "" : String.valueOf(a.datum);
        String tipus = a.dokumentumCim();
        if (datum.isEmpty()) {
            return tipus;
        }
        return datum + " " + tipus;
    }

    private String datumSzoveg(GipszArajanlat a) {
        return a.datum == null ? "" : String.valueOf(a.datum);
    }

    private void datumTarol(String szoveg) {
        if (szoveg == null || szoveg.isBlank()) {
            ajanlat.datum = null;
            return;
        }
        try {
            ajanlat.datum = java.sql.Date.valueOf(szoveg.trim());
        } catch (IllegalArgumentException ex) {
            // Részleges gépelésnél a mező még nem yyyy-MM-dd. A kész dátumig a korábbi érték marad.
        }
    }

    private boolean datumMezoRendben() {
        String szoveg = datumMezo.getText().trim();
        if (szoveg.isEmpty()) {
            return true;
        }
        try {
            java.sql.Date.valueOf(szoveg);
            return true;
        } catch (IllegalArgumentException ex) {
            return false;
        }
    }

    private String fajlNev() {
        String nev = ajanlat == null || ajanlat.nev == null ? "" : ajanlat.nev.trim();
        if (nev.isEmpty()) {
            nev = "gipszkarton-arajanlat";
        }
        return nev.replaceAll("[\\\\/:*?\"<>|]", "_");
    }

    private File exportFajl(String kit) {
        if (ajanlat == null || ajanlat.munkaid == null || ajanlat.munkaid <= 0) {
            info("Nincs munka hozzárendelve, a fájl a szokásos helyre menthető.");
            return new File(fajlNev() + "." + kit);
        }
        String munkaNev = tarolo == null ? "" : tarolo.munkaNev(ajanlat.munkaid);
        String alap = munkaNev.isEmpty() ? fajlNev() : tisztaFajlNev(munkaNev);
        String fajl = alap + " " + ajanlat.dokumentumCim().toLowerCase(HU) + "." + kit;
        String drive = foAblak == null ? "" : foAblak.one_drive;
        File mappa = tarolo == null ? null : tarolo.letezoMunkaMappa(ajanlat.munkaid, drive);
        if (mappa == null) {
            info("A munka mappája nem található, a fájl a szokásos helyre menthető.");
            return new File(fajl);
        }
        return new File(mappa, fajl);
    }

    private static String tisztaFajlNev(String nev) {
        String tiszta = nev == null ? "" : nev.replaceAll("[\\\\/:*?\"<>|]", "").replaceAll("\\s+", " ").trim();
        if (tiszta.isEmpty()) {
            return "gipszkarton-arajanlat";
        }
        return tiszta;
    }

    private static File kiterjesztes(File file, String kit) {
        if (file == null) {
            return new File("gipszkarton-arajanlat" + kit);
        }
        String nev = file.getName();
        if (nev.toLowerCase(HU).endsWith(kit)) {
            return file;
        }
        return new File(file.getParentFile(), nev + kit);
    }

    private static String nyilasFelirat(GipszNyilas ny) {
        String nev = ny.nev == null || ny.nev.isBlank() ? "Nyílás" : ny.nev.trim();
        return nev + " " + szam(ny.szelessegM) + "×" + szam(ny.magassagM) + " m";
    }

    private void hibaEgyszer(Exception ex) {
        String uzenet = hibaSzoveg(ex);
        if (uzenet.equals(utolsoSzamitasHiba)) {
            return;
        }
        utolsoSzamitasHiba = uzenet;
        hiba(uzenet);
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
        JOptionPane.showMessageDialog(szulo, uzenet, "Kalkulációkészítés", JOptionPane.INFORMATION_MESSAGE);
    }

    private boolean igenNem(String kerdes) {
        return JOptionPane.showConfirmDialog(this, kerdes, "Kalkulációkészítés", JOptionPane.OK_CANCEL_OPTION) == JOptionPane.OK_OPTION;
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

    private boolean hangos() {
        return csend == 0;
    }

    private void csendben(Runnable tevekenyseg) {
        csend++;
        try {
            tevekenyseg.run();
        } finally {
            csend--;
        }
    }

    private void arazatlanKoltsegvetes() {
        if (tarolo == null || ajanlat == null) {
            hiba("A kalkuláció még nem tölthető.");
            return;
        }
        JFileChooser valaszto = new JFileChooser();
        valaszto.setDialogTitle("Külső fájl megnyitás");
        valaszto.setAcceptAllFileFilterUsed(true);
        valaszto.setFileFilter(new FileNameExtensionFilter("Excel vagy CSV (xlsx, xls, csv)", "xlsx", "xls", "csv"));
        if (valaszto.showOpenDialog(this) != JFileChooser.APPROVE_OPTION || valaszto.getSelectedFile() == null) {
            return;
        }
        kulsoFajlMegnyit(valaszto.getSelectedFile());
    }

    /** A kiválasztott xlsx, xls vagy csv a meglévő felülvizsgálón keresztül kerül a kalkulációba. */
    void kulsoFajlMegnyit(File fajl) {
        if (fajl == null) {
            return;
        }
        if (tarolo == null || ajanlat == null) {
            hiba("A kalkuláció még nem tölthető.");
            return;
        }
        List<GipszNorma> katalogus = new ArrayList<>();
        for (GipszNorma norma : rendezettNormak(true)) {
            if (norma != null && norma.aktiv && !norma.szakagi()) {
                katalogus.add(norma);
            }
        }

        final int lapIndex;
        try {
            lapIndex = koltsegvetesLapValaszt(fajl);
        } catch (Exception ex) {
            hiba(ex);
            return;
        }
        if (lapIndex < 0) {
            return;
        }

        final GipszKoltsegvetesOlvaso.Eredmeny[] olvasottTar = {null};
        final GipszKoltsegvetesOlvaso.OszlopKep[] kepTar = {null};
        final String[] olvasasHiba = {null};
        try {
            koltsegvetesHatterben("Beolvasás…", "Külső fájl megnyitás", () -> {
                olvasottTar[0] = GipszKoltsegvetesOlvaso.beolvas(fajl, lapIndex);
                kepTar[0] = GipszKoltsegvetesOlvaso.oszlopKep(fajl, lapIndex);
                return Boolean.TRUE;
            });
        } catch (Exception ex) {
            String uzenet = ex.getMessage();
            olvasasHiba[0] = uzenet == null || uzenet.isBlank() ? "A fájl nem olvasható." : uzenet;
        }
        if (olvasasHiba[0] != null) {
            hiba(olvasasHiba[0]);
            return;
        }
        GipszKoltsegvetesOlvaso.Eredmeny olvasott = olvasottTar[0];
        GipszKoltsegvetesOlvaso.OszlopKep kep = kepTar[0];
        if (olvasott == null || olvasott.sorok == null || olvasott.sorok.isEmpty()) {
            info(olvasott == null || olvasott.uresUzenet() == null || olvasott.uresUzenet().isBlank()
                    ? "A fájlban nincs mennyiséggel rendelkező tétel."
                    : olvasott.uresUzenet());
            return;
        }
        if (olvasott.megjegyzes != null && !olvasott.megjegyzes.isBlank()) {
            info(olvasott.megjegyzes);
        }
        GipszKoltsegvetesOszlop javasolt = GipszKoltsegvetesOszlop.talal(kep == null ? List.of() : kep.fejlecCimkek);
        if (kep != null) {
            javasolt.lapNev = kep.lapNev;
            javasolt.lapIndex = kep.lapIndex;
            javasolt.fejlecSor = kep.fejlecSor;
            javasolt.fejlecSorok = kep.fejlecSorok;
        }
        GipszKoltsegvetesOszlop mapping = GipszKoltsegvetesOszlopDialog.mutat(this, kep, javasolt);
        if (mapping == null) {
            return;
        }
        ajanlat.koltsegvetesOszlop = mapping;

        final GipszKoltsegvetesOlvaso.Eredmeny[] mappingOlvasott = {olvasott};
        final GipszKoltsegvetesOlvaso.ValasztasiLap[] valasztasiTar = {null};
        try {
            koltsegvetesHatterben("Tételek előkészítése…", "Külső fájl megnyitás", () -> {
                mappingOlvasott[0] = GipszKoltsegvetesOlvaso.beolvas(fajl, lapIndex, mapping);
                valasztasiTar[0] = GipszKoltsegvetesOlvaso.valasztasiLap(fajl, lapIndex, mapping);
                return Boolean.TRUE;
            });
        } catch (Exception ex) {
            hiba(ex);
            return;
        }
        if (mappingOlvasott[0] != null) {
            olvasott = mappingOlvasott[0];
        }
        GipszKoltsegvetesOlvaso.ValasztasiLap valasztasiLap = valasztasiTar[0];
        if (valasztasiLap == null || valasztasiLap.sorok == null || valasztasiLap.sorok.isEmpty()) {
            info("A munkalapon nincs megjeleníthető sor.");
            return;
        }
        List<GipszKoltsegvetesSor> kivalasztott = GipszKoltsegvetesValasztoDialog.mutat(this, valasztasiLap);
        if (kivalasztott == null) {
            return;
        }
        if (kivalasztott.isEmpty()) {
            info("Nincs kijelölt tétel.");
            return;
        }
        File masolat = GipszKoltsegvetesAzonossag.munkamasolat(fajl);
        GipszKoltsegvetesAzonossag.masolAjanlatra(ajanlat, fajl, masolat,
                olvasott.lapNev, olvasott.lapIndex);
        koltsegvetesForrasCimkeFrissit();

        JDialog varakozo = new JDialog(SwingUtilities.getWindowAncestor(this),
                "Külső fájl megnyitás", Dialog.ModalityType.APPLICATION_MODAL);
        JLabel allapot = new JLabel("Illesztés…");
        allapot.setBorder(new EmptyBorder(16, 20, 8, 20));
        AtomicBoolean megall = new AtomicBoolean(false);
        JButton megse = new JButton("Mégse");
        megse.addActionListener(e -> {
            megall.set(true);
            megse.setEnabled(false);
            allapot.setText("Megszakítás, a kész sorok megmaradnak…");
        });
        JPanel also = new JPanel(new FlowLayout(FlowLayout.RIGHT));
        also.add(megse);
        JPanel doboz = new JPanel(new BorderLayout());
        doboz.add(allapot, BorderLayout.CENTER);
        doboz.add(also, BorderLayout.SOUTH);
        varakozo.setContentPane(doboz);
        varakozo.setSize(480, 140);
        varakozo.setLocationRelativeTo(this);
        varakozo.setDefaultCloseOperation(JDialog.DO_NOTHING_ON_CLOSE);

        final String[] hibaSzoveg = new String[1];
        final List<GipszKoltsegvetesSor> nyersSorok = kivalasztott;
        SwingWorker<List<GipszKoltsegvetesSor>, String> munka = new SwingWorker<>() {
            @Override
            protected List<GipszKoltsegvetesSor> doInBackground() {
                try {
                    List<GipszKoltsegvetesSor> sorok = nyersSorok;
                    publish("Szótár és szabályok…");
                    Map<String, int[]> nyers;
                    try {
                        nyers = tarolo.koltsegvetesSzotar();
                    } catch (Exception ex) {
                        nyers = Map.of();
                        publish("A szótár nem olvasható, a szabályok futnak.");
                    }
                    Map<String, GipszKoltsegvetesIlleszto.SzotarTalalat> szotar = new LinkedHashMap<>();
                    for (Map.Entry<String, int[]> bejegyzes : nyers.entrySet()) {
                        int[] ertek = bejegyzes.getValue();
                        if (ertek == null || ertek.length < 2) {
                            continue;
                        }
                        szotar.put(bejegyzes.getKey(), new GipszKoltsegvetesIlleszto.SzotarTalalat(ertek[0], ertek[1]));
                    }
                    GipszKoltsegvetesIlleszto.illesztSzotarEsSzabaly(sorok, katalogus, szotar);
                    int bizonytalan = 0;
                    for (GipszKoltsegvetesSor sor : sorok) {
                        if (sor != null && !sor.biztos) {
                            bizonytalan++;
                        }
                    }
                    GipszKoltsegvetesGemini gemini = GipszKoltsegvetesGemini.letrehoz(tarolo);
                    if (gemini == null || bizonytalan == 0) {
                        if (gemini == null && bizonytalan > 0) {
                            publish("Nincs Gemini kulcs, a bizonytalan sorok szabály szerint maradnak.");
                        } else {
                            publish("Illesztés kész.");
                        }
                    } else {
                        int sorszam = 0;
                        for (GipszKoltsegvetesSor sor : sorok) {
                            if (sor == null || sor.biztos) {
                                continue;
                            }
                            sorszam++;
                            if (megall.get()) {
                                publish("Megszakítva.");
                                break;
                            }
                            publish("Bizonytalan tételek: " + sorszam + " / " + bizonytalan);
                            List<GipszNorma> jeloltek = GipszKoltsegvetesIlleszto.jeloltek(sor, katalogus);
                            if (jeloltek.isEmpty()) {
                                continue;
                            }
                            int id = gemini.valaszt(sor.eredeti, sor.egyseg, jeloltek);
                            if (id >= 0) {
                                GipszKoltsegvetesIlleszto.geminiEredmeny(sor, id, katalogus);
                            }
                        }
                    }
                    GipszKoltsegvetesIlleszto.lezar(sorok, katalogus);
                    return sorok;
                } catch (Exception ex) {
                    String uzenet = ex.getMessage();
                    hibaSzoveg[0] = uzenet == null || uzenet.isBlank() ? "A fájl nem olvasható." : uzenet;
                    return List.of();
                }
            }

            @Override
            protected void process(List<String> darabok) {
                if (!darabok.isEmpty()) {
                    allapot.setText(darabok.get(darabok.size() - 1));
                }
            }

            @Override
            protected void done() {
                varakozo.dispose();
            }
        };
        munka.execute();
        varakozo.setVisible(true);
        if (hibaSzoveg[0] != null) {
            hiba(hibaSzoveg[0]);
            return;
        }
        List<GipszKoltsegvetesSor> sorok;
        try {
            sorok = munka.get();
        } catch (Exception ex) {
            hiba(ex);
            return;
        }
        if (sorok == null || sorok.isEmpty()) {
            info("A fájlban nincs mennyiséggel rendelkező tétel.");
            return;
        }
        if (!GipszKoltsegvetesDialog.mutat(this, sorok, katalogus)) {
            return;
        }
        koltsegvetesBeemel(sorok);
    }

    /**
     * Egy használható, látható lapnál automatikus. Több lapnál választó.
     * Rejtett lap csak választás után. -1, ha a felhasználó megszakította.
     * A lapok listázása háttérszálon fut, a választó az EDT-n jelenik meg.
     */
    private int koltsegvetesLapValaszt(File fajl) throws Exception {
        List<GipszKoltsegvetesOlvaso.LapJelolt> jeloltek = koltsegvetesHatterben(
                "Munkalapok vizsgálata…", "Külső fájl megnyitás",
                () -> GipszKoltsegvetesOlvaso.lapJelolttek(fajl));
        List<GipszKoltsegvetesOlvaso.LapJelolt> alap = GipszKoltsegvetesOlvaso.valaszthatoLapok(jeloltek);
        if (alap.isEmpty()) {
            throw new IllegalStateException(koltsegvetesLapDiagnosztika(jeloltek));
        }
        List<GipszKoltsegvetesOlvaso.LapJelolt> lista = new ArrayList<>(alap);
        boolean kellValaszto = lista.size() > 1 || lista.get(0).rejtett;
        if (kellValaszto) {
            for (GipszKoltsegvetesOlvaso.LapJelolt jelolt : jeloltek) {
                if (jelolt != null && jelolt.rejtett && jelolt.hasznalhato() && !lista.contains(jelolt)) {
                    lista.add(jelolt);
                }
            }
        } else {
            return lista.get(0).index;
        }
        String[] cimkek = new String[lista.size()];
        int ajanlott = 0;
        for (int i = 0; i < lista.size(); i++) {
            GipszKoltsegvetesOlvaso.LapJelolt jelolt = lista.get(i);
            String cimke = jelolt.nev + " (" + jelolt.tetelDb + " tétel)";
            if (jelolt.rejtett) {
                cimke += " [rejtett]";
            }
            cimkek[i] = cimke;
            if (jelolt.tetelDb > 0 && lista.get(ajanlott).tetelDb <= 0) {
                ajanlott = i;
            }
        }
        Object valasz = JOptionPane.showInputDialog(this,
                "Több munkalap is használható. Válassza ki a költségvetést:",
                "Munkalap választása", JOptionPane.QUESTION_MESSAGE, null, cimkek, cimkek[ajanlott]);
        if (valasz == null) {
            return -1;
        }
        String kivalasztott = String.valueOf(valasz);
        for (int i = 0; i < cimkek.length; i++) {
            if (cimkek[i].equals(kivalasztott)) {
                return lista.get(i).index;
            }
        }
        return lista.get(0).index;
    }

    /** Háttérmunka várakozó ablakkal. A hívó az EDT-n marad, a munka nem. */
    private <T> T koltsegvetesHatterben(String allapotSzoveg, String cim, java.util.concurrent.Callable<T> munka)
            throws Exception {
        JDialog varakozo = new JDialog(SwingUtilities.getWindowAncestor(this),
                cim, Dialog.ModalityType.APPLICATION_MODAL);
        JLabel allapot = new JLabel(allapotSzoveg);
        allapot.setBorder(new EmptyBorder(16, 20, 16, 20));
        varakozo.setContentPane(allapot);
        varakozo.setSize(420, 120);
        varakozo.setLocationRelativeTo(this);
        varakozo.setDefaultCloseOperation(JDialog.DO_NOTHING_ON_CLOSE);
        final Exception[] hibaTar = {null};
        SwingWorker<T, Void> worker = new SwingWorker<>() {
            @Override
            protected T doInBackground() {
                try {
                    return munka.call();
                } catch (Exception ex) {
                    hibaTar[0] = ex;
                    return null;
                }
            }

            @Override
            protected void done() {
                varakozo.dispose();
            }
        };
        worker.execute();
        varakozo.setVisible(true);
        if (hibaTar[0] != null) {
            throw hibaTar[0];
        }
        return worker.get();
    }

    private static String koltsegvetesLapDiagnosztika(List<GipszKoltsegvetesOlvaso.LapJelolt> jeloltek) {
        if (jeloltek == null || jeloltek.isEmpty()) {
            return "A fájlban nem találtam fejlécet (megnevezés, mennyiség vagy egység).";
        }
        StringBuilder sb = new StringBuilder("Egyik munkalapon sem találtam beolvasható költségvetést.");
        for (GipszKoltsegvetesOlvaso.LapJelolt jelolt : jeloltek) {
            if (jelolt == null) {
                continue;
            }
            sb.append(' ').append(jelolt.nev);
            if (jelolt.rejtett) {
                sb.append(" [rejtett]");
            }
            sb.append(": ");
            if (jelolt.hasznalhato()) {
                sb.append(jelolt.tetelDb).append(" tétel.");
            } else if (jelolt.hiba != null && !jelolt.hiba.isBlank()) {
                sb.append(jelolt.hiba);
            } else {
                sb.append("nincs fejléc.");
            }
        }
        return sb.toString();
    }

    private void koltsegvetesBeemel(List<GipszKoltsegvetesSor> sorok) {
        boolean vanFejezet = false;
        int bejelolt = 0;
        for (GipszKoltsegvetesSor sor : sorok) {
            if (sor != null && sor.elfogadva) {
                bejelolt++;
                if (sor.fejezet != null && !sor.fejezet.isBlank()) {
                    vanFejezet = true;
                }
            }
        }
        if (bejelolt == 0) {
            info("Nincs bejelölt sor.");
            return;
        }
        if (ajanlat.helyisegek == null) {
            ajanlat.helyisegek = new ArrayList<>();
        }
        int normaDb = 0;
        int egyediDb = 0;
        int tanult = 0;
        int tanulasHiba = 0;
        int helyDb = 0;
        GipszHelyiseg elso = null;
        java.util.IdentityHashMap<GipszHelyiseg, Boolean> erintett = new java.util.IdentityHashMap<>();
        for (GipszKoltsegvetesSor sor : sorok) {
            if (sor == null || !sor.elfogadva) {
                continue;
            }
            String helyNev = "Költségvetés";
            if (vanFejezet) {
                helyNev = sor.fejezet == null || sor.fejezet.isBlank() ? "Költségvetés" : sor.fejezet.trim();
            }
            if (helyNev.length() > 255) {
                helyNev = helyNev.substring(0, 255).trim();
            }
            GipszHelyiseg hely = helyisegNevSzerint(helyNev);
            if (elso == null) {
                elso = hely;
            }
            if (hely.feluletek == null) {
                hely.feluletek = new ArrayList<>();
            }
            GipszNorma norma = sor.javasoltNormaId > 0 ? normaKeres(sor.javasoltNormaId) : null;
            if (norma != null) {
                GipszFelulet felulet = feluletNormabol(hely, norma, sor.mennyiseg);
                GipszKoltsegvetesAzonossag.masolFeluletre(sor, felulet);
                hely.feluletek.add(felulet);
                if (erintett.put(hely, Boolean.TRUE) == null) {
                    helyDb++;
                }
                normaDb++;
                if (sor.javasoltNormaId != sor.eredetiJavaslatId) {
                    String fraze = GipszKoltsegvetesIlleszto.normalizaltFraze(sor.eredeti);
                    int eszkoz = norma.eszkozId == null ? 0 : norma.eszkozId;
                    try {
                        tarolo.koltsegvetesSzotarMent(fraze, eszkoz, norma.id);
                        tanult++;
                    } catch (Exception ex) {
                        tanulasHiba++;
                    }
                }
            } else {
                String nev = sor.eredeti == null ? "" : sor.eredeti.trim();
                if (nev.isEmpty()) {
                    continue;
                }
                String egyseg = sor.fajlEgyseg == null || sor.fajlEgyseg.isBlank() ? sor.egyseg : sor.fajlEgyseg;
                GipszFelulet felulet = feluletEgyedibol(hely, nev, egyseg, sor.mennyiseg);
                GipszKoltsegvetesAzonossag.masolFeluletre(sor, felulet);
                hely.feluletek.add(felulet);
                if (erintett.put(hely, Boolean.TRUE) == null) {
                    helyDb++;
                }
                egyediDb++;
            }
        }
        sorrendHelyisegek();
        for (GipszHelyiseg hely : ajanlat.helyisegek) {
            sorrendFeluletek(hely);
        }
        if (elso != null) {
            helyisegLista.setSelectedValue(elso, true);
        }
        feluletModell.fireTableDataChanged();
        if (elso != null && elso.feluletek != null && !elso.feluletek.isEmpty()) {
            int utolso = elso.feluletek.size() - 1;
            if (utolso < feluletTabla.getRowCount()) {
                feluletTabla.setRowSelectionInterval(utolso, utolso);
            }
        }
        szamolEsFrissit();
        koltsegvetesForrasCimkeFrissit();
        String uzenet = (normaDb + egyediDb) + " tétel beemelve (" + normaDb + " norma, " + egyediDb + " egyedi).";
        if (helyDb > 1) {
            uzenet += " A tételek " + helyDb + " helyiségbe kerültek. A Felületek lista a kijelölt helyiség tételeit mutatja.";
        }
        if (tanult > 0) {
            uzenet += " " + tanult + " megfeleltetés bekerült a szótárba.";
        }
        if (tanulasHiba > 0) {
            uzenet += " A szótár mentése " + tanulasHiba + " sornál nem sikerült.";
        }
        info(uzenet);
    }

    private void koltsegvetesForrasCimkeFrissit() {
        String szoveg = GipszKoltsegvetesAzonossag.forrasCimke(ajanlat);
        koltsegvetesForrasCimke.setText(szoveg == null || szoveg.isBlank() ? " " : szoveg);
        kiirasOszlopFrissit();
        kiirasCimkeFrissit();
        visszairasGombFrissit();
    }

    /** A visszaírás gomb csak külső fájl megnyitása után látszik. Saját ajánlaton rejtve marad. */
    private void visszairasGombFrissit() {
        if (koltsegvetesVisszairasGomb == null) {
            return;
        }
        boolean kell = GipszKoltsegvetesAzonossag.kulsoFajlMegnyitva(ajanlat);
        if (koltsegvetesVisszairasGomb.isVisible() != kell) {
            koltsegvetesVisszairasGomb.setVisible(kell);
            Container szulo = koltsegvetesVisszairasGomb.getParent();
            if (szulo != null) {
                szulo.revalidate();
                szulo.repaint();
            }
        }
    }

    /**
     * A már kiszámolt ajánlati egységárakat írja a költségvetés másolatába.
     * Az eredeti fájl csak külön megerősítés után változik.
     */
    private void koltsegvetesArakVisszairasa() {
        szerkesztesLezar();
        if (!datumMezoRendben()) {
            hiba("A dátum éééé-hh-nn formátumú legyen.");
            return;
        }
        szamolEsFrissit();
        if (ajanlat == null || eredmeny == null) {
            hiba("A visszaírás előtt a számítás nem készült el.");
            return;
        }
        if (!euroKimenetRendben()) {
            return;
        }
        final GipszKoltsegvetesVisszairo.Terv terv;
        try {
            terv = GipszKoltsegvetesVisszairo.terv(ajanlat, eredmeny);
        } catch (Exception ex) {
            hiba(ex);
            return;
        }
        GipszKoltsegvetesVisszairasDialog.Dontes dontes = GipszKoltsegvetesVisszairasDialog.mutat(this, terv);
        if (dontes == null || dontes.celFajl == null) {
            return;
        }
        if (dontes.eredetiFelulir) {
            if (!igenNem("Az eredeti költségvetés felülíródik:\n" + dontes.celFajl.getAbsolutePath()
                    + "\nFolytatja?")) {
                return;
            }
        }
        boolean kitoltottFelulir = true;
        if (terv.vanKitoltottAr) {
            Object[] opciok = {"Kitöltött árak felülírása", "Kitöltöttek kihagyása", "Mégse"};
            int valasz = JOptionPane.showOptionDialog(this,
                    "A költségvetésben már van kitöltött ár. Egyszer kérdezzük meg, mi legyen ezekkel.",
                    "Árak visszaírása a költségvetésbe",
                    JOptionPane.YES_NO_CANCEL_OPTION, JOptionPane.QUESTION_MESSAGE,
                    null, opciok, opciok[1]);
            if (valasz == 2 || valasz == JOptionPane.CLOSED_OPTION) {
                return;
            }
            kitoltottFelulir = valasz == 0;
        }
        File cel = dontes.celFajl;
        while (true) {
            try {
                GipszKoltsegvetesVisszairo.Eredmeny ki = GipszKoltsegvetesVisszairo.ir(terv, cel, kitoltottFelulir);
                info("Az árak visszaírva:\n" + ki.celFajl.getAbsolutePath()
                        + "\nÍrt sorok: " + ki.irtSor
                        + (ki.kihagyottCella > 0 ? "\nKihagyott kitöltött cellák: " + ki.kihagyottCella : ""));
                return;
            } catch (GipszKoltsegvetesVisszairo.VisszairasHiba ex) {
                if (!ex.zarolt) {
                    hiba(ex);
                    return;
                }
                hiba(ex.getMessage());
                JFileChooser valaszto = new JFileChooser();
                valaszto.setDialogTitle("Árazott költségvetés mentése más néven");
                File javasolt = terv.masolatCel != null ? terv.masolatCel : cel;
                if (javasolt.getParentFile() != null) {
                    valaszto.setCurrentDirectory(javasolt.getParentFile());
                }
                valaszto.setSelectedFile(javasolt);
                if (valaszto.showSaveDialog(this) != JFileChooser.APPROVE_OPTION
                        || valaszto.getSelectedFile() == null) {
                    return;
                }
                cel = valaszto.getSelectedFile();
            } catch (Exception ex) {
                hiba(ex);
                return;
            }
        }
    }

    private GipszHelyiseg helyisegNevSzerint(String nev) {
        if (ajanlat.helyisegek == null) {
            ajanlat.helyisegek = new ArrayList<>();
        }
        for (GipszHelyiseg hely : ajanlat.helyisegek) {
            if (hely != null && hely.nev != null && hely.nev.trim().equalsIgnoreCase(nev)) {
                return hely;
            }
        }
        helyisegHozzaadCsendben(nev, 2.75, 15);
        GipszHelyiseg hely = ajanlat.helyisegek.get(ajanlat.helyisegek.size() - 1);
        helyisegModel.addElement(hely);
        return hely;
    }

    /** Meglévő normaút: anyag az eszközből, munkadíj a normából, a mennyiség kézi. */
    private GipszFelulet feluletNormabol(GipszHelyiseg hely, GipszNorma valasztott, double mennyiseg) {
        GipszFelulet felulet = new GipszFelulet();
        felulet.normaId = valasztott.id;
        felulet.nev = valasztott.nev == null ? "" : valasztott.nev;
        felulet.hosszM = 0;
        felulet.magassagM = 0;
        felulet.mennyisegKezi = mennyiseg;
        munkamagassagAlap(hely, felulet);
        felulet.hordasiTavolsagM = null;
        felulet.alakSzorzo = 0;
        felulet.hulladek = valasztott.hulladekSajat ? Math.max(0, valasztott.hulladek) : alapHulladek();
        felulet.nyilasok = new ArrayList<>();
        return felulet;
    }

    /** Meglévő egyedi út, az eredeti szöveggel, ár nélkül. */
    private GipszFelulet feluletEgyedibol(GipszHelyiseg hely, String nev, String egyseg, double mennyiseg) {
        GipszFelulet felulet = new GipszFelulet();
        felulet.egyedi = true;
        felulet.normaId = 0;
        felulet.nev = nev == null ? "" : nev.trim();
        String kod = GipszKoltsegvetesIlleszto.egysegKod(egyseg);
        if (!kod.isEmpty()) {
            felulet.egyediEgyseg = kod;
        } else if (egyseg != null && !egyseg.isBlank()) {
            felulet.egyediEgyseg = egyseg.trim();
        } else {
            felulet.egyediEgyseg = "";
        }
        felulet.egyediOra = 0;
        felulet.egyediAnyagAr = 0;
        felulet.munkadijEgysegKezi = null;
        felulet.anyagEgysegKezi = null;
        felulet.mennyisegKezi = mennyiseg;
        felulet.hosszM = 0;
        felulet.magassagM = 0;
        felulet.alakSzorzo = 0;
        felulet.hulladek = alapHulladek();
        felulet.nyilasok = new ArrayList<>();
        munkamagassagAlap(hely, felulet);
        return felulet;
    }

    private static JButton gomb(String szoveg, Runnable tevekenyseg) {
        JButton gomb = new JButton(szoveg);
        gomb.addActionListener(e -> tevekenyseg.run());
        return gomb;
    }

    private static JLabel ertekCimke() {
        JLabel cimke = new JLabel("—");
        cimke.setHorizontalAlignment(SwingConstants.RIGHT);
        return cimke;
    }

    private static void mezo(JPanel panel, int x, int y, String cim, JComponent comp) {
        GridBagConstraints c = grid(x, y);
        c.weightx = 0;
        c.fill = GridBagConstraints.NONE;
        panel.add(new JLabel(cim), c);
        c = grid(x + 1, y);
        c.weightx = 1;
        c.fill = GridBagConstraints.HORIZONTAL;
        panel.add(comp, c);
    }

    private static JPanel cimMezo(String cim, JComponent comp) {
        JPanel sor = new JPanel(new BorderLayout(6, 0));
        sor.setOpaque(false);
        sor.add(new JLabel(cim), BorderLayout.WEST);
        sor.add(comp, BorderLayout.CENTER);
        return sor;
    }

    private static void mezoEgy(JPanel panel, int y, String cim, JComponent comp) {
        GridBagConstraints c = grid(0, y);
        c.weightx = 0;
        c.fill = GridBagConstraints.NONE;
        panel.add(new JLabel(cim), c);
        c = grid(1, y);
        c.weightx = 1;
        c.fill = GridBagConstraints.HORIZONTAL;
        panel.add(comp, c);
    }

    private static void osszesitoSor(JPanel panel, int y, String cim, JLabel ertek) {
        GridBagConstraints c = grid(0, y);
        c.weightx = 0;
        c.fill = GridBagConstraints.NONE;
        panel.add(new JLabel(cim), c);
        c = grid(1, y);
        c.weightx = 1;
        c.fill = GridBagConstraints.HORIZONTAL;
        panel.add(ertek, c);
    }

    private static GridBagConstraints grid(int x, int y) {
        GridBagConstraints c = new GridBagConstraints();
        c.gridx = x;
        c.gridy = y;
        c.insets = new Insets(3, 6, 3, 6);
        c.anchor = GridBagConstraints.WEST;
        return c;
    }

    private double alapHulladek() {
        if (beallitas == null) {
            return 0.05;
        }
        return beallitas.hulladek < 0 ? 0 : beallitas.hulladek;
    }

    static String m3(double ertek) {
        DecimalFormat df = new DecimalFormat("#,##0.####", HU_SZIMBOLUM);
        df.setRoundingMode(RoundingMode.HALF_UP);
        return df.format(ertek);
    }

    static String szam(double ertek) {
        DecimalFormat df = new DecimalFormat("#,##0.##", HU_SZIMBOLUM);
        df.setRoundingMode(RoundingMode.HALF_UP);
        return df.format(ertek);
    }

    static String ft(double ertek) {
        DecimalFormat df = new DecimalFormat("#,##0", HU_SZIMBOLUM);
        df.setRoundingMode(RoundingMode.HALF_UP);
        return df.format(ertek) + " Ft";
    }

    static Double olvas(String szoveg) {
        if (szoveg == null) {
            return null;
        }
        String t = szoveg.trim().replace("\u00a0", "").replace(" ", "").replace("Ft", "").replace("%", "").replace(",", ".");
        if (t.isEmpty() || "-".equals(t) || ".".equals(t)) {
            return null;
        }
        try {
            double v = Double.parseDouble(t);
            if (Double.isNaN(v) || Double.isInfinite(v)) {
                return null;
            }
            return v;
        } catch (NumberFormatException ex) {
            return null;
        }
    }

    static Integer egesz(String szoveg) {
        Double v = olvas(szoveg);
        if (v == null) {
            return null;
        }
        return (int) Math.round(v);
    }

    private static String ures(String s) {
        return s == null ? "" : s;
    }

    private final class FeluletModell extends AbstractTableModel {
        @Override
        public int getRowCount() {
            GipszHelyiseg h = szerkesztettHelyiseg();
            return h == null || h.feluletek == null ? 0 : h.feluletek.size();
        }

        @Override
        public int getColumnCount() {
            return OSZLOPOK.length;
        }

        @Override
        public String getColumnName(int column) {
            return OSZLOPOK[column];
        }

        @Override
        public boolean isCellEditable(int rowIndex, int columnIndex) {
            if (felulet(rowIndex) == null) {
                return false;
            }
            if (columnIndex == COL_NEV || columnIndex == COL_HOSSZ || columnIndex == COL_NETTO
                    || columnIndex == COL_MUNKA_EGYS || columnIndex == COL_ANYAG_EGYS
                    || columnIndex == COL_KEDV_ANYAG || columnIndex == COL_KEDV_MUNKA
                    || columnIndex == COL_MUNKA || columnIndex == COL_HORD || columnIndex == COL_ALAK
                    || columnIndex == COL_HULL || columnIndex == COL_HASZON) {
                return true;
            }
            return columnIndex == COL_MAG && m2(egyseg(felulet(rowIndex)));
        }

        @Override
        public Object getValueAt(int rowIndex, int columnIndex) {
            GipszFelulet f = felulet(rowIndex);
            if (f == null) {
                return "";
            }
            String e = egyseg(f);
            GipszSorEredmeny sor = sorEredmeny(rowIndex);
            switch (columnIndex) {
                case COL_NEV:
                    if ((f.nev == null || f.nev.isBlank()) && f.egyedi && f.normaId <= 0) {
                        return "Egyedi tétel";
                    }
                    return ures(f.nev);
                case COL_KIIRAS:
                    return GipszKoltsegvetesAzonossag.kiirasFelirat(f);
                case COL_RENDSZER:
                    return normaKeres(f.normaId);
                case COL_EGYSEG:
                    return e;
                case COL_HOSSZ:
                    return f.hosszM == 0 ? "" : szam(f.hosszM);
                case COL_MAG:
                    return m2(e) && f.magassagM != 0 ? szam(f.magassagM) : "";
                case COL_NETTO:
                    return sor == null ? "" : szam(sor.mennyiseg);
                case COL_MUNKA_EGYS:
                    if (f.munkadijEgysegKezi != null) {
                        return szam(f.munkadijEgysegKezi);
                    }
                    if (sor == null || sor.mennyiseg == 0) {
                        return szam(0);
                    }
                    return szam(sor.munkadij / sor.mennyiseg);
                case COL_ANYAG_EGYS:
                    if (f.anyagEgysegVegleges && f.anyagEgysegKezi != null) {
                        return szam(f.anyagEgysegKezi);
                    }
                    if (sor == null || sor.mennyiseg == 0) {
                        return szam(0);
                    }
                    return szam(sor.anyag / sor.mennyiseg);
                case COL_KEDV_ANYAG:
                    return sor == null ? "" : szam(sor.kedvezmenyesAnyagEgyseg);
                case COL_KEDV_MUNKA:
                    return sor == null ? "" : szam(sor.kedvezmenyesMunkaEgyseg);
                case COL_MUNKA:
                    return f.munkamagassagM == null ? "" : szam(f.munkamagassagM);
                case COL_HORD:
                    return f.hordasiTavolsagM == null ? "" : szam(f.hordasiTavolsagM);
                case COL_ALAK:
                    return f.alakSzorzo == 0 ? "" : szam(f.alakSzorzo);
                case COL_ORA:
                    return sor == null ? "" : szam(sor.ora);
                case COL_MUNKADIJ:
                    return sor == null ? "" : ft(sor.munkadij);
                case COL_ANYAG:
                    return sor == null ? "" : ft(sor.anyag);
                case COL_OSSZ:
                    return sor == null ? "" : ft(sor.osszesen);
                case COL_HULL:
                    return szam(f.hulladek * 100d);
                case COL_HASZON:
                    if (f.haszonSzazalekKezi != null) {
                        return szam(f.haszonSzazalekKezi);
                    }
                    return sor == null ? "" : szam(sor.haszonSzazalek);
                default:
                    return "";
            }
        }

        @Override
        public void setValueAt(Object aValue, int rowIndex, int columnIndex) {
            GipszFelulet f = felulet(rowIndex);
            if (f == null) {
                return;
            }
            String szoveg = aValue == null ? "" : String.valueOf(aValue).trim();
            Double v = olvas(szoveg);
            switch (columnIndex) {
                case COL_NEV:
                    f.nev = szoveg;
                    break;
                case COL_RENDSZER:
                    if (aValue instanceof GipszNorma) {
                        GipszNorma n = (GipszNorma) aValue;
                        GipszNormaCsere.normara(f, normaKeres(f.normaId), n, alapHulladek());
                    }
                    break;
                case COL_HOSSZ:
                    if (v != null) {
                        f.hosszM = v;
                        f.mennyisegKezi = null;
                    } else if (szoveg.isEmpty()) {
                        f.hosszM = 0;
                        f.mennyisegKezi = null;
                    } else {
                        return;
                    }
                    break;
                case COL_NETTO:
                    if (szoveg.isEmpty()) {
                        f.mennyisegKezi = null;
                    } else if (v != null) {
                        f.mennyisegKezi = v;
                        f.hosszM = 0;
                        f.magassagM = 0;
                    } else {
                        return;
                    }
                    break;
                case COL_MAG:
                    if (v != null) {
                        f.magassagM = v;
                        f.mennyisegKezi = null;
                    } else if (szoveg.isEmpty()) {
                        f.magassagM = 0;
                        f.mennyisegKezi = null;
                    } else {
                        return;
                    }
                    break;
                case COL_MUNKA:
                    if (szoveg.isEmpty()) {
                        f.munkamagassagKezi = false;
                        munkamagassagAlap(szerkesztettHelyiseg(), f);
                    } else if (v != null) {
                        f.munkamagassagM = v;
                        f.munkamagassagKezi = true;
                    }
                    break;
                case COL_HORD:
                    if (szoveg.isEmpty()) {
                        f.hordasiTavolsagM = null;
                    } else if (v != null) {
                        f.hordasiTavolsagM = v;
                    }
                    break;
                case COL_ALAK:
                    if (szoveg.isEmpty() || (v != null && v == 0d)) {
                        f.alakSzorzo = 0;
                    } else if (v != null) {
                        f.alakSzorzo = v;
                    }
                    break;
                case COL_MUNKA_EGYS:
                    f.munkadijEgysegKezi = szoveg.isEmpty() ? null : v;
                    if (!szoveg.isEmpty() && v == null) {
                        return;
                    }
                    break;
                case COL_ANYAG_EGYS:
                    if (szoveg.isEmpty()) {
                        f.anyagEgysegKezi = null;
                        f.anyagEgysegVegleges = false;
                        break;
                    }
                    if (v == null) {
                        return;
                    }
                    Double jelenlegiAr = olvas(String.valueOf(getValueAt(rowIndex, columnIndex)));
                    if (jelenlegiAr != null && Math.abs(jelenlegiAr - v) < 0.005d) {
                        break;
                    }
                    f.anyagEgysegKezi = v;
                    f.anyagEgysegVegleges = true;
                    break;
                case COL_KEDV_ANYAG:
                    if (!kedvezmenyesArIras(f, szoveg, v, true, rowIndex)) {
                        return;
                    }
                    break;
                case COL_KEDV_MUNKA:
                    if (!kedvezmenyesArIras(f, szoveg, v, false, rowIndex)) {
                        return;
                    }
                    break;
                case COL_HULL:
                    if (v == null) {
                        return;
                    }
                    f.hulladek = Math.max(0, v / 100d);
                    break;
                case COL_HASZON:
                    if (szoveg.isEmpty()) {
                        f.haszonSzazalekKezi = null;
                        break;
                    }
                    if (v == null) {
                        return;
                    }
                    if (f.haszonSzazalekKezi == null) {
                        GipszSorEredmeny jelenlegiSor = sorEredmeny(rowIndex);
                        if (jelenlegiSor != null && Math.abs(jelenlegiSor.haszonSzazalek - v) < 0.0001d) {
                            break;
                        }
                    }
                    f.haszonSzazalekKezi = v;
                    break;
                default:
                    return;
            }
            szamolEsFrissit();
        }
    }


    private void disz() {
        szinez(getContentPane());
        tablaFejlec(feluletTabla);
        tablaFejlec(tetelTabla);
        feluletTabla.setRowHeight(32);
        feluletTabla.setSelectionBackground(NARANCS_HALVANY);
        feluletTabla.setSelectionForeground(SZURKE);
        feluletTabla.setGridColor(SZEGELY);
        feluletTabla.setIntercellSpacing(new Dimension(6, 2));
        tetelTabla.setRowHeight(28);
        tetelTabla.setSelectionBackground(NARANCS_HALVANY);
        tetelTabla.setSelectionForeground(SZURKE);
        tetelTabla.setGridColor(SZEGELY);
        munkaFa.setRowHeight(26);
        munkaFa.setBackground(KARTYA);
    }

    private void szinez(Component komponens) {
        if (komponens instanceof JComponent) {
            JComponent jc = (JComponent) komponens;
            if (Boolean.TRUE.equals(jc.getClientProperty("borotaSav"))) {
                jc.setOpaque(true);
                jc.setBackground(NARANCS);
                jc.setForeground(Color.WHITE);
                jc.setFont(BETU_VASTAG);
            }
            if (Boolean.TRUE.equals(jc.getClientProperty("borotaKartya"))) {
                jc.setOpaque(true);
                jc.setBackground(KARTYA);
                jc.setBorder(BorderFactory.createLineBorder(SZEGELY));
            }
            if (Boolean.TRUE.equals(jc.getClientProperty("borotaHatter"))) {
                jc.setOpaque(true);
                jc.setBackground(HATTER);
            }
            if (Boolean.TRUE.equals(jc.getClientProperty("borotaEszkoz"))) {
                jc.setOpaque(true);
                jc.setBackground(HATTER);
                jc.setBorder(BorderFactory.createMatteBorder(0, 0, 2, 0, NARANCS));
            }
            if (Boolean.TRUE.equals(jc.getClientProperty("borotaSzegely"))) {
                jc.setBorder(BorderFactory.createLineBorder(SZEGELY));
            }
            if (Boolean.TRUE.equals(jc.getClientProperty("borotaErtekKartya"))) {
                boolean brutto = Boolean.TRUE.equals(jc.getClientProperty("borotaBruttoKartya"));
                jc.setOpaque(true);
                jc.setBackground(brutto ? NARANCS_HALVANY : KARTYA);
                jc.setBorder(BorderFactory.createCompoundBorder(
                        BorderFactory.createLineBorder(brutto ? NARANCS : SZEGELY),
                        new EmptyBorder(6, 8, 6, 8)));
            }
            if (Boolean.TRUE.equals(jc.getClientProperty("borotaErtek"))) {
                jc.setFont(BETU_VASTAG);
                jc.setForeground(SZURKE);
            }
            if (Boolean.TRUE.equals(jc.getClientProperty("borotaBrutto"))) {
                jc.setFont(new Font("Segoe UI", Font.BOLD, 16));
                jc.setForeground(NARANCS);
            }
        }
        if (komponens instanceof Container) {
            for (Component gyerek : ((Container) komponens).getComponents()) {
                szinez(gyerek);
            }
        }
    }

    private JPanel kartyaKeret() {
        JPanel panel = new JPanel(new BorderLayout());
        panel.putClientProperty("borotaKartya", Boolean.TRUE);
        panel.setBackground(KARTYA);
        panel.setBorder(BorderFactory.createLineBorder(SZEGELY));
        return panel;
    }

    private JLabel savCim(String szoveg) {
        JLabel cim = new JLabel(szoveg);
        cim.putClientProperty("borotaSav", Boolean.TRUE);
        cim.setOpaque(true);
        cim.setBackground(NARANCS);
        cim.setForeground(Color.WHITE);
        cim.setFont(BETU_VASTAG);
        cim.setBorder(new EmptyBorder(5, 10, 5, 10));
        return cim;
    }

    private JScrollPane gorgeto(JComponent belso) {
        JScrollPane lap = new JScrollPane(belso);
        lap.putClientProperty("borotaSzegely", Boolean.TRUE);
        lap.setBorder(BorderFactory.createLineBorder(SZEGELY));
        lap.getViewport().setBackground(KARTYA);
        return lap;
    }

    private static JLabel mezoCimke(String szoveg) {
        JLabel cimke = new JLabel(szoveg);
        cimke.setForeground(SZURKE);
        return cimke;
    }

    private JPanel ertekKartya(String cim, JLabel ertek, boolean brutto) {
        JPanel kartya = new JPanel(new BorderLayout(0, 2));
        kartya.putClientProperty("borotaErtekKartya", Boolean.TRUE);
        if (brutto) {
            kartya.putClientProperty("borotaBruttoKartya", Boolean.TRUE);
        }
        kartya.setOpaque(true);
        kartya.setBackground(brutto ? NARANCS_HALVANY : KARTYA);
        kartya.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(brutto ? NARANCS : SZEGELY),
                new EmptyBorder(6, 8, 6, 8)));
        JLabel fej = new JLabel(cim);
        fej.setFont(BETU);
        fej.setForeground(HALVANY_SZOVEG);
        ertek.setHorizontalAlignment(SwingConstants.LEFT);
        ertek.putClientProperty(brutto ? "borotaBrutto" : "borotaErtek", Boolean.TRUE);
        ertek.setFont(brutto ? new Font("Segoe UI", Font.BOLD, 16) : BETU_VASTAG);
        ertek.setForeground(brutto ? NARANCS : SZURKE);
        kartya.add(fej, BorderLayout.NORTH);
        kartya.add(ertek, BorderLayout.CENTER);
        return kartya;
    }

    private void tablaFejlec(JTable tabla) {
        JTableHeader fej = tabla.getTableHeader();
        if (fej == null) {
            return;
        }
        fej.setBackground(NARANCS_HALVANY);
        fej.setForeground(SZURKE);
        fej.setFont(BETU_VASTAG);
        fej.setPreferredSize(new Dimension(Math.max(10, fej.getPreferredSize().width), 34));
        fej.setReorderingAllowed(false);
    }

    private abstract static class UresDoc implements DocumentListener {
        abstract void valtozott();

        @Override
        public void insertUpdate(DocumentEvent e) {
            valtozott();
        }

        @Override
        public void removeUpdate(DocumentEvent e) {
            valtozott();
        }

        @Override
        public void changedUpdate(DocumentEvent e) {
            valtozott();
        }
    }

    private static final class FaElem {
        final String cim;
        final GipszTarolo.MunkaSor munka;

        FaElem(String cim, GipszTarolo.MunkaSor munka) {
            this.cim = cim == null ? "" : cim;
            this.munka = munka;
        }

        @Override
        public String toString() {
            return cim;
        }
    }

    private final class TetelModell extends AbstractTableModel {
        private final String[] oszlopok = {"Kód", "Név", "Egység", "Óra/egység"};

        GipszNorma norma(int row) {
            List<GipszNorma> lista = lathatoTetelek();
            if (row < 0 || row >= lista.size()) {
                return null;
            }
            return lista.get(row);
        }

        @Override
        public int getRowCount() {
            return lathatoTetelek().size();
        }

        @Override
        public int getColumnCount() {
            return oszlopok.length;
        }

        @Override
        public String getColumnName(int column) {
            return oszlopok[column];
        }

        @Override
        public boolean isCellEditable(int rowIndex, int columnIndex) {
            return false;
        }

        @Override
        public Object getValueAt(int rowIndex, int columnIndex) {
            GipszNorma n = norma(rowIndex);
            if (n == null) {
                return "";
            }
            switch (columnIndex) {
                case 0:
                    return n.kod == null ? "" : n.kod;
                case 1:
                    return n.nev == null ? "" : n.nev;
                case 2:
                    return egysegNorma(n);
                case 3:
                    return szam(n.oraPerEgyseg);
                default:
                    return "";
            }
        }
    }

    private final class MunkaFaRenderer extends DefaultTreeCellRenderer {
        @Override
        public Component getTreeCellRendererComponent(JTree tree, Object value, boolean sel, boolean expanded,
                boolean leaf, int row, boolean hasFocus) {
            super.getTreeCellRendererComponent(tree, value, sel, expanded, leaf, row, hasFocus);
            boolean csoport = false;
            if (value instanceof DefaultMutableTreeNode) {
                DefaultMutableTreeNode node = (DefaultMutableTreeNode) value;
                Object adat = node.getUserObject();
                csoport = adat instanceof FaElem && ((FaElem) adat).munka == null && !node.isRoot();
            }
            setFont(csoport ? BETU_VASTAG : BETU);
            setOpaque(true);
            setBorder(new EmptyBorder(2, 6, 2, 6));
            if (sel) {
                setBackground(NARANCS);
                setForeground(Color.WHITE);
            } else if (csoport) {
                setBackground(NARANCS_HALVANY);
                setForeground(SZURKE);
            } else {
                setBackground(KARTYA);
                setForeground(SZURKE);
            }
            return this;
        }
    }

    private final class KategoriaRenderer extends DefaultListCellRenderer {
        @Override
        public Component getListCellRendererComponent(JList<?> list, Object value, int index, boolean isSelected, boolean cellHasFocus) {
            super.getListCellRendererComponent(list, value, index, isSelected, cellHasFocus);
            setFont(BETU_VASTAG);
            setOpaque(true);
            setBorder(new EmptyBorder(2, 8, 2, 8));
            if (isSelected) {
                setBackground(NARANCS);
                setForeground(Color.WHITE);
            } else {
                setBackground(NARANCS_HALVANY);
                setForeground(SZURKE);
            }
            return this;
        }
    }

    private final class HelyisegRenderer extends DefaultListCellRenderer {
        @Override
        public Component getListCellRendererComponent(JList<?> list, Object value, int index, boolean isSelected, boolean cellHasFocus) {
            super.getListCellRendererComponent(list, value, index, isSelected, cellHasFocus);
            if (value instanceof GipszHelyiseg) {
                GipszHelyiseg h = (GipszHelyiseg) value;
                String nev = h.nev == null || h.nev.isBlank() ? "(névtelen helyiség)" : h.nev;
                if (h.oradij > 0) {
                    setText(nev + "  ·  " + ft(h.oradij) + " Ft/ó");
                } else {
                    setText(nev);
                }
            }
            setFont(BETU);
            setOpaque(true);
            setBorder(new EmptyBorder(2, 8, 2, 8));
            if (isSelected) {
                setBackground(NARANCS);
                setForeground(Color.WHITE);
            } else {
                setBackground(KARTYA);
                setForeground(SZURKE);
            }
            return this;
        }
    }
}
