package FoSzal;

import java.awt.BorderLayout;
import java.awt.FlowLayout;
import java.awt.Frame;
import java.awt.event.ActionEvent;
import java.awt.event.ActionListener;
import java.io.BufferedReader;
import java.io.File;
import java.io.FileFilter;
import java.io.FileOutputStream;
import java.io.FileReader;
import java.io.IOException;
import java.text.ParseException;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.Collections;
import java.util.Comparator;
import java.util.Date;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.TreeSet;
import java.util.logging.FileHandler;
import java.util.logging.Handler;
import java.util.logging.Level;
import java.util.logging.Logger;
import java.util.logging.SimpleFormatter;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JDialog;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.JTextField;
import javax.swing.RowSorter;
import javax.swing.SwingUtilities;
import javax.swing.table.DefaultTableModel;
import javax.swing.table.TableRowSorter;
import javax.swing.SortOrder;

public class LogMegnezo extends JDialog {

    private JTable naploTabla;
    private DefaultTableModel tablaModell;
    private TableRowSorter<DefaultTableModel> sorter;
    private JTextField kezdoDatumField;
    private JTextField vegDatumField;
    private JComboBox<String> osztalyComboBox;
    private List<NaploBejegyzes> osszesBejegyzes;
    // A log sorok parsingjához a magyar rövidített hónapokat is felismerő formátum (pl. "márc. 06, 2025 8:20:49")
    private SimpleDateFormat datumFormatum = new SimpleDateFormat("MMM dd, yyyy H:mm:ss", new Locale("hu", "HU"));

    public LogMegnezo(Frame tulajdonos) {
        super(tulajdonos, "Log megtekintő", true);
        initComponents();
        // Alapértelmezetten betölti a "log" mappában lévő logfájlokat, majd a mai napra szűri
        loadNaplok();
    }

    private void initComponents() {
        setLayout(new BorderLayout());

        // Fájl betöltés panel
        JPanel filePanel = new JPanel(new FlowLayout(FlowLayout.LEFT));
        JButton frissitesGomb = new JButton("Frissítés");
        frissitesGomb.addActionListener(new ActionListener() {
            public void actionPerformed(ActionEvent e) {
                loadNaplok();
            }
        });
        filePanel.add(frissitesGomb);

        add(filePanel, BorderLayout.NORTH);

        // Szűrő panel
        JPanel szuroPanel = new JPanel(new FlowLayout());
        szuroPanel.add(new JLabel("Kezdő dátum (yyyy-MM-dd HH:mm:ss):"));
        kezdoDatumField = new JTextField(16);
        szuroPanel.add(kezdoDatumField);

        szuroPanel.add(new JLabel("Végdátum (yyyy-MM-dd HH:mm:ss):"));
        vegDatumField = new JTextField(16);
        szuroPanel.add(vegDatumField);

        szuroPanel.add(new JLabel("Osztály:"));
        osztalyComboBox = new JComboBox<>();
        osztalyComboBox.addItem("Összes");
        szuroPanel.add(osztalyComboBox);

        JButton szuroGomb = new JButton("Szűrés");
        szuroGomb.addActionListener(new ActionListener() {
            public void actionPerformed(ActionEvent e) {
                alkalmazSzurot();
            }
        });
        szuroPanel.add(szuroGomb);
        add(szuroPanel, BorderLayout.SOUTH);

        // Táblázat panel
        tablaModell = new DefaultTableModel(new Object[]{"Időpont", "Szint", "Osztály", "Üzenet"}, 0);
        naploTabla = new JTable(tablaModell);
        // Létrehozzuk a row sortert, így a táblázat oszlopainak rendezése lehetséges lesz
        sorter = new TableRowSorter<>(tablaModell);
        naploTabla.setRowSorter(sorter);
        // Alapértelmezetten a dátum (első oszlop) szerint rendezünk növekvő sorrendbe
        ArrayList<RowSorter.SortKey> sortKeys = new ArrayList<>();
        sortKeys.add(new RowSorter.SortKey(0, SortOrder.ASCENDING));
        sorter.setSortKeys(sortKeys);
        sorter.sort();
        
        JScrollPane scrollPane = new JScrollPane(naploTabla);
        add(scrollPane, BorderLayout.CENTER);

        setSize(1300, 900);
        setLocationRelativeTo(null);
    }

    // Betölti a "log" mappában lévő application.log és forgatott logfájlokat, majd alapértelmezetten a mai napra szűri
    private void loadNaplok() {
        osszesBejegyzes = new ArrayList<>();
        File mappa = new File("log");
        if (!mappa.exists()) {
            JOptionPane.showMessageDialog(this, "A 'log' mappa nem található!", "Hiba", JOptionPane.ERROR_MESSAGE);
            return;
        }
        // Szűrjük azokat a fájlokat, amelyek neve "application.log" vagy "application.log.*"
        File[] logFajlok = mappa.listFiles(file -> {
            String name = file.getName();
            // Minden "application.log..." kezdetű fájl, de ne legyen .lck a végén
            return name.startsWith("application.log") && !name.endsWith(".lck");
        });


        if (logFajlok != null) {
            // Rendezés fájlnév szerint (pl. application.log, application.log.1, application.log.2, …)
            List<File> fajlLista = new ArrayList<>();
            Collections.addAll(fajlLista, logFajlok);

            Collections.sort(fajlLista, new Comparator<File>() {
                @Override
                public int compare(File f1, File f2) {
                    // Ha a név nem tartalmaz számot, tekintsük 0-nak, különben az értéke alapján hasonlítsuk össze.
                    int n1 = extractNumber(f1.getName());
                    int n2 = extractNumber(f2.getName());
                    return Integer.compare(n1, n2);
                }
            });


            // Minden fájlban olvassuk be a bejegyzéseket két soros logokként
            for (File logFajl : fajlLista) {
                try (BufferedReader br = new BufferedReader(new FileReader(logFajl))) {
                    String sor1;
                    while ((sor1 = br.readLine()) != null) {
                        // Üres sorok átugrása
                        if (sor1.trim().isEmpty()) {
                            continue;
                        }
                        String sor2 = br.readLine();
                        if (sor2 == null) {
                            break;
                        }
                        // Ha a sor2 is üres, lehet, hogy még egyet kell olvasni, stb.
                        if (sor2.trim().isEmpty()) {
                            // Olvasd a következőt, hogy tényleg a "második sor" legyen
                            sor2 = br.readLine();
                            if (sor2 == null) {
                                break;
                            }
                        }

                        NaploBejegyzes bejegyzes = parseNaploSor(sor1, sor2);
                        if (bejegyzes != null) {
                            osszesBejegyzes.add(bejegyzes);
                        }
                    }

                } catch (IOException ex) {
                    JOptionPane.showMessageDialog(this, "Hiba történt a log fájl (" + logFajlok[0].getName() + ") betöltésekor:\n" + ex.getMessage(),
                            "Hiba", JOptionPane.ERROR_MESSAGE);
                }
                Collections.sort(osszesBejegyzes, (b1, b2) -> b2.getIdopont().compareTo(b1.getIdopont()));

                // 5) Frissítjük a táblát a rendezett listával
                updateTabla(osszesBejegyzes);
            }
        }
        
        // Töltsük fel az osztálynevek listáját
        Set<String> osztalyNevek = new TreeSet<>();
        for (NaploBejegyzes bejegyzes : osszesBejegyzes) {
            osztalyNevek.add(bejegyzes.getOsztaly());
        }
        osztalyComboBox.removeAllItems();
        osztalyComboBox.addItem("Összes");
        for (String osztaly : osztalyNevek) {
            osztalyComboBox.addItem(osztaly);
        }
        
        // Alapértelmezetten csak a mai napra szűrünk
        SimpleDateFormat filterFormat = new SimpleDateFormat("yyyy-MM-dd HH:mm:ss");
        Calendar cal = Calendar.getInstance();
        cal.set(Calendar.HOUR_OF_DAY, 0);
        cal.set(Calendar.MINUTE, 0);
        cal.set(Calendar.SECOND, 0);
        cal.set(Calendar.MILLISECOND, 0);
        Date startOfDay = cal.getTime();
        cal.set(Calendar.HOUR_OF_DAY, 23);
        cal.set(Calendar.MINUTE, 59);
        cal.set(Calendar.SECOND, 59);
        cal.set(Calendar.MILLISECOND, 999);
        Date endOfDay = cal.getTime();
        kezdoDatumField.setText(filterFormat.format(startOfDay));
        vegDatumField.setText(filterFormat.format(endOfDay));
        
        // Szűrés alkalmazása a beállított dátumok alapján
        alkalmazSzurot();
    }
    
    /**
     * A parseNaploSor két paramétert vár: az első sorban a dátum és a forrásinformáció,
     * a második sorban a log szint és az üzenet.
     * Például:
     *   sor1: "márc. 06, 2025 8:20:49 DE. KezeloFelulet ValtozottValtoAblak"
     *   sor2: "INFO: Aktuális fül: Szerver üzenetek"
     */
    
            private int extractNumber(String filename) {
                Pattern p = Pattern.compile("application\\.log(?:\\.(\\d+))?");
                Matcher m = p.matcher(filename);
                if (m.matches() && m.group(1) != null) {
                    return Integer.parseInt(m.group(1));
                }
                return 0;
            }
    
   public static void clearLogFile(String logFilePath) throws IOException {
        File logFile = new File(logFilePath);
        // Ellenőrizzük, hogy a log mappa létezik-e
        File parent = logFile.getParentFile();
        if (!parent.exists()) {
            if (!parent.mkdirs()) {
                throw new IOException("Nem sikerült létrehozni a log mappát: " + parent.getAbsolutePath());
            }
        }
        
        // Lezárjuk a root logger összes FileHandler–ét, hogy a fájl ne legyen zárolva
        Logger rootLogger = Logger.getLogger("");
        for (Handler handler : rootLogger.getHandlers()) {
            if (handler instanceof FileHandler) {
                handler.close();
            }
        }
        
        // Ha a log fájl létezik és nem egy mappa, töröljük a tartalmát
        if (logFile.exists()) {
            if (logFile.isFile()) {
                new FileOutputStream(logFilePath, false).close();
            } else {
                throw new IOException("A megadott elérési út egy mappa: " + logFilePath);
            }
        } else {
            // Ha nem létezik, létrehozzuk
            if (!logFile.createNewFile()) {
                throw new IOException("Nem sikerült létrehozni a log fájlt: " + logFilePath);
            }
        }
        
        // Új FileHandler létrehozása az üres log fájlhoz, hogy a logger újra tudjon írni
        FileHandler fh = new FileHandler(logFilePath, true);
        fh.setFormatter(new SimpleFormatter());
        rootLogger.addHandler(fh);
    }
    
    
    private NaploBejegyzes parseNaploSor(String sor1, String sor2) {
        // Első sor regex: az első rész a dátum, a második rész a forrásinformáció
        Pattern p1 = Pattern.compile("^(\\S+\\s+\\d{2},\\s+\\d{4}\\s+\\d{1,2}:\\d{2}:\\d{2})\\s+(.+)$");
        Matcher m1 = p1.matcher(sor1);
        if (!m1.find()) {
            return null;
        }
        String datumStr = m1.group(1);  // pl. "márc. 06, 2025 8:20:49"
        String forrasInfo = m1.group(2); // pl. "DE. KezeloFelulet ValtozottValtoAblak"
        
        Date idopont = null;
        try {
            idopont = datumFormatum.parse(datumStr);
        } catch (ParseException ex) {
            return null;
        }
        
        // A forrásinformációból feltételezzük, hogy a log osztálya a második szó
        String[] tokens = forrasInfo.split("\\s+");
        String osztaly;
        if (tokens.length >= 2) {
            osztaly = tokens[1];
        } else {
            osztaly = forrasInfo;
        }
        
        // Második sor regex: az első token a log szint, utána a kettőspont és az üzenet
        Pattern p2 = Pattern.compile("^(\\S+):\\s+(.*)$");
        Matcher m2 = p2.matcher(sor2);
        if (!m2.find()) {
            return null;
        }
        String szint = m2.group(1); // pl. "INFO"
        String uzenet = m2.group(2); // pl. "Aktuális fül: Szerver üzenetek"
        
        return new NaploBejegyzes(idopont, szint, osztaly, uzenet);
    }
    
    // A táblázat frissítése a megadott log bejegyzésekkel
    private void updateTabla(List<NaploBejegyzes> bejegyzesek) {
        tablaModell.setRowCount(0);
        for (NaploBejegyzes b : bejegyzesek) {
            tablaModell.addRow(new Object[]{
                b.getIdopont() != null ? new SimpleDateFormat("yyyy-MM-dd HH:mm:ss").format(b.getIdopont()) : "",
                b.getSzint(),
                b.getOsztaly(),
                b.getUzenet()
            });
        }
    }
    
    // Szűrés az időintervallum és az osztály alapján
    private void alkalmazSzurot() {
        Date kezdo = null, veg = null;
        try {
            if (!kezdoDatumField.getText().trim().isEmpty()) {
                kezdo = new SimpleDateFormat("yyyy-MM-dd HH:mm:ss").parse(kezdoDatumField.getText().trim());
            }
            if (!vegDatumField.getText().trim().isEmpty()) {
                veg = new SimpleDateFormat("yyyy-MM-dd HH:mm:ss").parse(vegDatumField.getText().trim());
            }
        } catch (ParseException ex) {
            JOptionPane.showMessageDialog(this, "Érvénytelen dátumformátum! Használd: yyyy-MM-dd HH:mm:ss", "Hiba", JOptionPane.ERROR_MESSAGE);
            return;
        }
        
        String kivalasztottOsztaly = (String) osztalyComboBox.getSelectedItem();
        List<NaploBejegyzes> szurt = new ArrayList<>();
        for (NaploBejegyzes b : osszesBejegyzes) {
            boolean idopontOk = true;
            if (kezdo != null && b.getIdopont().before(kezdo)) {
                idopontOk = false;
            }
            if (veg != null && b.getIdopont().after(veg)) {
                idopontOk = false;
            }
            boolean osztalyOk = "Összes".equals(kivalasztottOsztaly) || b.getOsztaly().equals(kivalasztottOsztaly);
            if (idopontOk && osztalyOk) {
                szurt.add(b);
            }
        }
        updateTabla(szurt);
    }

    // Belső osztály a log bejegyzések reprezentálására
    public static class NaploBejegyzes {
        private Date idopont;
        private String szint;
        private String osztaly;
        private String uzenet;
        
        public NaploBejegyzes(Date idopont, String szint, String osztaly, String uzenet) {
            this.idopont = idopont;
            this.szint = szint;
            this.osztaly = osztaly;
            this.uzenet = uzenet;
        }
        
        public Date getIdopont() { return idopont; }
        public String getSzint() { return szint; }
        public String getOsztaly() { return osztaly; }
        public String getUzenet() { return uzenet; }
    }
}
