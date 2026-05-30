package FoSzal;

import java.util.logging.Logger;
import java.util.logging.Level;
import java.util.logging.FileHandler;
import java.util.logging.SimpleFormatter;
import java.io.IOException;

import javax.swing.*;
import java.awt.*;
import java.awt.event.*;
import java.sql.*;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
//import org.flexdock.demos.util.DemoUtility;
import org.flexdock.docking.DockingManager;
import org.flexdock.perspective.PerspectiveManager;
import org.flexdock.perspective.actions.OpenPerspectiveAction;
import org.flexdock.util.SwingUtility;

public class KepernyoZar extends JPanel {
    private static final Logger logger = Logger.getLogger(KepernyoZar.class.getName());
    static {
        try {
            FileHandler fh = new FileHandler("log/application.log", 5 * 1024 * 1024, 5, true);
            fh.setFormatter(new SimpleFormatter());
            logger.addHandler(fh);
        } catch (IOException e) {
            logger.log(Level.SEVERE, "Hiba történt a logger FileHandler inicializálása közben", e);
        }
    }


    private final int SIZE = 3;
    private final List<Point> pattern = new ArrayList<>();
    private final List<Point> selectedCells = new ArrayList<>();
    private boolean drawing = false;
    private final int circleRadius = 15;  // kör sugara
    private final int threshold = 40;     // érzékelési távolság a középponthoz
    int Indito = 0;
    KezeloFelulet FoAblak = null;
    JFrame frame = new JFrame("Bejelentkező");
    String AlkId;
    private JCheckBox trustedDeviceCheck;

    public KepernyoZar(KezeloFelulet Foablak, int Inditas, String AlkID) {
        Image img = new ImageIcon(getClass().getResource("/Kepek/Database.png")).getImage();
        frame.setIconImage(img);
        AlkId = AlkID;
        Indito = Inditas;
        // Beállítjuk a frame-et teljes képernyős módba
        this.FoAblak = Foablak;
        frame.setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        frame.setUndecorated(true); // Ablakkeret eltávolítja
        frame.setExtendedState(JFrame.MAXIMIZED_BOTH); // Teljes képernyős mód
        
        frame.add(this);
        frame.setVisible(true);
        
        setLayout(null);
        trustedDeviceCheck = new JCheckBox("Eszkoz megjegyzese biztonsagos eszkozkent");
        trustedDeviceCheck.setOpaque(false);
        trustedDeviceCheck.setForeground(Color.DARK_GRAY);
        trustedDeviceCheck.setFont(new Font("Segoe UI", Font.BOLD, 16));
        trustedDeviceCheck.setBounds(40, Math.max(40, frame.getHeight() - 90), 420, 30);
        trustedDeviceCheck.setVisible(Indito == 1);
        add(trustedDeviceCheck);
        
        addMouseListener(new MouseAdapter() {
            @Override
            public void mousePressed(MouseEvent e) {
                selectedCells.clear();
                drawing = true;
                detectCell(e.getPoint());
                repaint();
            }
            
            @Override
            public void mouseReleased(MouseEvent e) {
                drawing = false;
                checkPattern();  // Itt ellenőrizzük a beírt jelkódot
                repaint();
            }
        });
        
        addMouseMotionListener(new MouseAdapter() {
            @Override
            public void mouseDragged(MouseEvent e) {
                if (drawing) {
                    detectCell(e.getPoint());
                    repaint();
                }
            }
        });
    }
    
    private void detectCell(Point p) {
        int cellWidth = getWidth() / SIZE;
        int cellHeight = getHeight() / SIZE;
        for (int i = 0; i < SIZE; i++) {
            for (int j = 0; j < SIZE; j++) {
                int centerX = cellWidth / 2 + i * cellWidth;
                int centerY = cellHeight / 2 + j * cellHeight;
                Point center = new Point(centerX, centerY);
                if (center.distance(p) < threshold) {
                    Point cell = new Point(i, j);
                    if (!selectedCells.contains(cell)) {
                        selectedCells.add(cell);
                    }
                }
            }
        }
    }
    
    private void checkPattern() {
        // Csak akkor ellenőrizzük, ha legalább két pont van összekötve
        StringBuilder sb = new StringBuilder();
        for (Point p : selectedCells) {
            sb.append(p.x).append(",").append(p.y).append(";");
        }
        String JelkodString = sb.toString();
        
        if (selectedCells.size() >= 2) {
            if (FoAblak.mysql.LekerSzam("alkalmazottak", "WHERE jelkod='"+JelkodString+"'") > 0) {
                if(Indito == 1) {
                    //logger.info("Belépett: " + FoAblak.mysql.Leker("alkalmazottak", "nev", "WHERE jelkod='"+JelkodString+"'"));
                    // Ha a jelkód megtalálható az adatbázisban, akkor sikeres a belépés.
                    FoAblak.setVisible(false);
                    FoAblak.dispose();
                    FoAblak.setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
                    FoAblak.setUndecorated(true);
                    FoAblak.setExtendedState(JFrame.MAXIMIZED_BOTH);
                    FoAblak.setVisible(true);
                    String nev = FoAblak.mysql.Leker("alkalmazottak", "Nev", "WHERE jelkod='"+JelkodString+"'");
                    FoAblak.AlkalmazFelhasznaloBeallitasok(nev);
                    if (trustedDeviceCheck != null && trustedDeviceCheck.isSelected()) {
                        TrustedDeviceService.saveTrustedDevice(nev);
                        if (FoAblak.inaktivKileptetes != null) {
                            FoAblak.inaktivKileptetes.stop();
                            FoAblak.inaktivKileptetes = null;
                        }
                    }
                    FoAblak.TeljesKepernyo.setSelected(true);
                    frame.dispose();
                }
                else if(Indito == 2) {
                    int egyezo = 0;
                    if(FoAblak.ValtoAblak.getName().equals(FoAblak.mysql.Leker("alkalmazottak", "Nev", "WHERE jelkod='"+JelkodString+"'"))) {
                        FoAblak.setVisible(true);
                        frame.dispose();
                        logger.info("Bejelentkezés ugyanabba a fiókba: " + FoAblak.ValtoAblak.getName());
                    }
                    else {
                        // ...
                        for (JTabbedPane kf : FoAblak.ablakok) {
                        if (kf.getName().equals(FoAblak.mysql.Leker("alkalmazottak", "Nev", "WHERE jelkod='" + JelkodString + "'"))) {
                            Container szulo = FoAblak.ValtoAblak.getParent();
                            if (szulo == null) continue;
                            // Ellenőrizd, hogy a kf nem egyezik a szülővel (elkerülve "adding container's parent to itself" hibát)
                            if (kf == szulo) {
                                logger.warning("A kf komponens megegyezik a szülővel, ezért nem adható hozzá újra.");
                                continue;
                            }
                            int index = Arrays.asList(szulo.getComponents()).indexOf(FoAblak.ValtoAblak);
                            if (index >= 0) {
                                szulo.remove(FoAblak.ValtoAblak);
                                Container existingParent = kf.getParent();
                                // Csak akkor távolítsd el, ha az existingParent nem egyezik a kívánt "szulo"-val
                                if (existingParent != null && existingParent != szulo) {
                                    existingParent.remove(kf);
                                }
                                // Ha a kf még nincs a szulo gyermekei között, add hozzá
                                if (kf.getParent() != szulo) {
                                    szulo.add(kf);
                                }
                                FoAblak.ValtoAblak = kf;
                                if (FoAblak.mainView != null) {
                                    FoAblak.mainView.setContentPane(kf);
                                }
                                szulo.revalidate();
                                szulo.repaint();
                            }
                            //PerspectiveManager.getInstance().loadPerspective("p4");
                            FoAblak.viewport.setBounds(0, 0, FoAblak.viewport.getBounds().width + 40, FoAblak.viewport.getBounds().height);
                            FoAblak.JelenlegiPerspektiva = "p4";
                            FoAblak.repaint();
                            FoAblak.revalidate();
                            FoAblak.setVisible(true);
                            frame.dispose();
                            egyezo = 1;
                        }
                    }
                        String nev = FoAblak.mysql.Leker("alkalmazottak", "Nev", "WHERE jelkod='"+JelkodString+"'");
                        logger.info("Átjelentkezés történt: " + nev);
                        if(nev.equals("Borota György")) {
                            FoAblak.Teljes();
                            FoAblak.BorotaGyorgy();
                        }
                        else if(nev.equals("Szalai Norbert")) {
                            FoAblak.Teljes();
                            FoAblak.BorotaGyorgy();
                            FoAblak.SzalaiNorbert();
                        }
                        else {
                            FoAblak.Teljes();
                        }
                        if (egyezo == 0) {
                            // Lemásolod a ValtoAblak tulajdonságait, de tartalom nélkül
                            JTabbedPane ujValtoAblak = copyTabbedPaneProperties(FoAblak.ValtoAblak);
                            // Frissítsd a referenciát
                            ujValtoAblak.setOpaque(false);
                            ujValtoAblak.setBackground(new Color(0,0,0,0)); // átlátszó háttér
                            ujValtoAblak.setName(FoAblak.mysql.Leker("alkalmazottak", "Nev", "WHERE jelkod='" + JelkodString + "'"));

                            Container szulo = FoAblak.ValtoAblak.getParent();
                            // Távolítsd el a régi ValtoAblakot
                            szulo.remove(FoAblak.ValtoAblak);
                            // Állítsd be az új ablak méretét a régivel egyezően
                            for (int i = 0; i < ujValtoAblak.getTabCount(); i++) {
                                Component tab = ujValtoAblak.getComponentAt(i);
                                if (tab instanceof JComponent) {
                                    ((JComponent) tab).setOpaque(false);
                                    tab.setBackground(new Color(0, 0, 0, 0));
                                }
                            }

                            ujValtoAblak.setBounds(FoAblak.ValtoAblak.getBounds());
                            // Add hozzá az új példányt ugyanoda, ahol az eredeti volt
                            szulo.add(ujValtoAblak);
                            ujValtoAblak.addChangeListener(new javax.swing.event.ChangeListener() {
                                public void stateChanged(javax.swing.event.ChangeEvent evt) {
                                    if (FoAblak.mainView != null) {
                                        FoAblak.mainView.setContentPane(FoAblak.ValtoAblak);
                                    }
                                    FoAblak.ValtozottValtoAblak();
                                }
                            });
                            AtlatszoHatter(FoAblak.ValtoAblak);
                            
                            FoAblak.ValtoAblak = ujValtoAblak;

                            // NE loadPerspective("p4"): mentett p4 üres lehet — eltünteti a fő nézetet. Logikai állapot + méret elég.
                            PerspectiveManager.getInstance().setCurrentPerspective("p4", false);
                            if (FoAblak.isFlexDockUiActive()) {
                                FoAblak.viewport.setBounds(0, 0, FoAblak.viewport.getBounds().width + 40, FoAblak.viewport.getBounds().height);
                            }
                            FoAblak.JelenlegiPerspektiva = "p4";
                            //logger.info("MAIN_VIEW tartalma: " + FoAblak.mainView.getContentPane()+"\r\n");
                            FoAblak.ablakok.add(ujValtoAblak);
                            AtlatszoHatter(ujValtoAblak);

                            FoAblak.setVisible(true);
                            frame.dispose();
                            FoAblak.revalidate();
                            FoAblak.repaint();
                        }
                    }
                    
                }
                else {
                    JOptionPane.showMessageDialog(this, "Már létezik ilyen jelkód.");
                }
            } else {
                // Ha nincs ilyen jelkód, hibás belépés
                if(Indito == 0) {
                    FoAblak.mysql.AdatAtir("alkalmazottak", "jelkod", JelkodString, "WHERE id='"+AlkId+"'");
                    FoAblak.setVisible(true);
                    frame.dispose();
                }
                else {
                    JOptionPane.showMessageDialog(this, "Hibás belépés! A jelkód nem található.");
                }
            }
            selectedCells.clear();
        } else if(selectedCells.size() >= 0) {
            JOptionPane.showMessageDialog(this, "Nem választott ki elegendő pontot!");
            selectedCells.clear();
        }
    }
    
    public static void AtlatszoHatter(JComponent component) {
        if (component == null) return;

        Container parent = component.getParent(); // Szülő elem lekérdezése
        while (parent != null) {
            if (parent instanceof JComponent) {
                ((JComponent) parent).setOpaque(false); // Az átlátszóság engedélyezése
                parent.setBackground(new Color(0, 0, 0, 0)); // Háttér szín átlátszóra állítása
            }
            parent = parent.getParent(); // Következő szülő elem
        }
    }
    
    public JTabbedPane copyTabbedPaneProperties(JTabbedPane original) {
        JTabbedPane copy = new JTabbedPane();

        // Átviszi az alapvető tulajdonságokat
        copy.setTabPlacement(original.getTabPlacement());
        copy.setTabLayoutPolicy(original.getTabLayoutPolicy());
        copy.setBackground(original.getBackground());
        copy.setForeground(original.getForeground());
        copy.setFont(original.getFont());
        copy.setOpaque(original.isOpaque());
        copy.setVisible(original.isVisible());
        copy.setEnabled(original.isEnabled());

        // Ha van egyedi UI beállítás, azt is átmásolhatod
        //copy.setUI(original.getUI());

        return copy;
    }

    
    @Override
    protected void paintComponent(Graphics g) {
        super.paintComponent(g);
        if (trustedDeviceCheck != null) {
            trustedDeviceCheck.setBounds(40, getHeight() - 70, 460, 30);
        }
        int cellWidth = getWidth() / SIZE;
        int cellHeight = getHeight() / SIZE;
        Graphics2D g2 = (Graphics2D) g;
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        
        // Körök rajzolása minden cella középpontjában
        g2.setColor(Color.BLACK);
        for (int i = 0; i < SIZE; i++) {
            for (int j = 0; j < SIZE; j++) {
                int centerX = cellWidth / 2 + i * cellWidth;
                int centerY = cellHeight / 2 + j * cellHeight;
                g2.fillOval(centerX - circleRadius, centerY - circleRadius, circleRadius * 2, circleRadius * 2);
            }
        }
        
        // Vonalak rajzolása a kiválasztott cellák között
        g2.setStroke(new BasicStroke(circleRadius * 2));
        if (!selectedCells.isEmpty()) {
            for (int i = 0; i < selectedCells.size() - 1; i++) {
                Point from = selectedCells.get(i);
                Point to = selectedCells.get(i + 1);
                int fromX = cellWidth / 2 + from.x * cellWidth;
                int fromY = cellHeight / 2 + from.y * cellHeight;
                int toX = cellWidth / 2 + to.x * cellWidth;
                int toY = cellHeight / 2 + to.y * cellHeight;
                g2.drawLine(fromX, fromY, toX, toY);
            }
            // Húzás közbeni vonal az utolsó cella és az aktuális egérpozíció között
            if (drawing) {
                Point last = selectedCells.get(selectedCells.size() - 1);
                int lastX = cellWidth / 2 + last.x * cellWidth;
                int lastY = cellHeight / 2 + last.y * cellHeight;
                PointerInfo pointerInfo = MouseInfo.getPointerInfo();
                if (pointerInfo != null) {
                    Point current = pointerInfo.getLocation();
                    SwingUtilities.convertPointFromScreen(current, this);
                    g2.drawLine(lastX, lastY, current.x, current.y);
                }
            }
        }
    }
}
