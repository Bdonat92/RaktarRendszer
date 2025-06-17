package RajzKezeles;

import FoSzal.Funkciok;
import FoSzal.KezeloFelulet;
import FoSzal.TorlesBelso;
import java.util.logging.FileHandler;
import java.util.logging.SimpleFormatter;

import java.awt.Color;
import java.awt.Cursor;
import java.awt.Graphics2D;
import java.awt.GraphicsConfiguration;
import java.awt.GraphicsDevice;
import java.awt.GraphicsEnvironment;
import java.awt.Image;
import java.awt.MouseInfo;
import java.awt.Point;
import java.awt.PointerInfo;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.beans.PropertyVetoException;
import java.io.IOException;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.text.SimpleDateFormat;
import java.util.Arrays;
import java.util.Calendar;
import java.util.List;
import java.util.Map;
import java.util.logging.Level;
import java.util.logging.Logger;
import javax.swing.Icon;
import javax.swing.ImageIcon;
import javax.swing.InputMap;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JScrollBar;
import javax.swing.KeyStroke;
import javax.swing.SwingUtilities;
import javax.swing.UIManager;
import javax.swing.border.Border;
import javax.swing.plaf.basic.BasicInternalFrameUI;
import javax.swing.tree.DefaultMutableTreeNode;
import javax.swing.tree.DefaultTreeModel;
import org.flexdock.demos.util.DemoUtility;
import org.flexdock.docking.DockingManager;
import org.flexdock.docking.state.PersistenceException;
import org.flexdock.perspective.PerspectiveManager;
import org.flexdock.perspective.persist.FilePersistenceHandler;
import org.flexdock.perspective.persist.PersistenceHandler;
import org.flexdock.util.SwingUtility;

public class Tervezo extends javax.swing.JInternalFrame {
    public static final Logger logger = Logger.getLogger(Tervezo.class.getName());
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
    Border EredetiBorder = null;
    BasicInternalFrameUI EredetiUI = null;
    int EredetiH = 0;
    int EredetiW = 0;
    Image EredetiIcon;
    JLabel kep = new JLabel();
    public static final String PERSPECTIVE_FILE = "PerspectiveRaktar.data";
    ImageIcon Eicon;
    int allapot = -1;
    int x1 = 0;
    int y1 = 0;
    int x2 = 0;
    int y2 = 0;
    double marany = 0.0;
    double Belmagassag = 0.0;
    RajzOlvasoTabla Tabla;
    EszkozTar EszkozTarAblak;
    RajzAlapTar RajzAlapTarAblak;
    int DolgozoTetel = 0;
    public int OlvasTipus;
    Color DolgozoSzin;
    String DolgozoSzinN;
    String MunkaId = "";
    String RajzId = "";
    String EszkozNev = "";
    DefaultTreeModel model = null;
    DefaultMutableTreeNode gyoker = null;
    
    public Tervezo(KezeloFelulet foAblak, ImageIcon icon, String Munkaid, String Rajzid) {
        EredetiIcon = iconToImage(icon);
        MunkaId = Munkaid;
        RajzId = Rajzid;
        Eicon = icon;
        initComponents();
        //balpanel.setVisible(false);
        //kep.setText("próba");
        kep.setLocation(10, 10);
        //kep.setVisible(true);
        kep.setSize(25,25);
        kep.setVisible(false);
        Gorgeto.add(kep,0);
        Gorgeto.repaint();
        setFrameIcon(new javax.swing.ImageIcon(getClass().getResource("/Kepek/03.png")));
        FoAblak = foAblak;
        this.setLocation(100, 100);
        Beill();
        MeretBeallitas();
        RajzElem data = new RajzElem(0, "Ház elemek" , (TervRajz) TervRajzLabel, 0);
                gyoker = new DefaultMutableTreeNode(data);
                if (FoAblak.mysql.LekerSzam("rajzelem", "WHERE rajzid='" + RajzId + "'") > 0) {
                    RajzElemek("0", gyoker);
                }
                model = new DefaultTreeModel(gyoker);
        EredetiH = TervRajzLabel.getIcon().getIconHeight();
        EredetiW = TervRajzLabel.getIcon().getIconWidth();
        logger.info("Erdeti méretek: " + EredetiH + " - " + EredetiW + "\r\n");
        EredetiIcon = iconToImage(TervRajzLabel.getIcon());
        MeretArany.setVisible(false);
        //EszkozTar.setVisible(false);
        int Ikon_m = Funkciok.SzovegSzamma(FoAblak.mysql.Leker("rajzok", "ikon_meret", "WHERE id='"+RajzId+"'"));
        ((TervRajz) TervRajzLabel).hosszusag = Ikon_m;
        ((TervRajz) TervRajzLabel).szelesseg = Ikon_m;
        String maranyS = FoAblak.mysql.Leker("rajzok", "marany", "WHERE id='"+RajzId+"'");
        RajzAlapTarAblak = new RajzAlapTar(FoAblak, this);
        if(!maranyS.equals("0")) {
            RajzAlapTarAblak.jButton1.setVisible(false);
            //marany = Funkciok.SzovegDoublera(maranyS);
            double kulonbseg = Funkciok.SzovegDoublera(FoAblak.mysql.Leker("rajzok", "nagyitas", "WHERE id='"+RajzId+"'")) / RajzAlapTarAblak.nagyito.getValue();
            marany = Funkciok.SzovegDoublera(maranyS) * kulonbseg;
            allapot = -1;
        }
        RajzAlapTarAblak.nagyito.setValue(Funkciok.SzovegSzamma(FoAblak.mysql.Leker("rajzok", "beall_nagyitas", "WHERE id='"+RajzId+"'")));
        JScrollBar vertical = Gorgeto.getVerticalScrollBar();
        InputMap im = vertical.getInputMap(JComponent.WHEN_IN_FOCUSED_WINDOW);
        im.put(KeyStroke.getKeyStroke("DOWN"), "positiveUnitIncrement");
        im.put(KeyStroke.getKeyStroke("UP"), "negativeUnitIncrement");
        im.put(KeyStroke.getKeyStroke("PAGE_DOWN"), "positiveBlockIncrement");
        im.put(KeyStroke.getKeyStroke("PAGE_UP"), "negativeBlockIncrement");
        JScrollBar horizont = Gorgeto.getHorizontalScrollBar();
        InputMap ho = horizont.getInputMap(JComponent.WHEN_IN_FOCUSED_WINDOW);
        ho.put(KeyStroke.getKeyStroke("RIGHT"), "positiveUnitIncrement");
        ho.put(KeyStroke.getKeyStroke("LEFT"), "negativeUnitIncrement");
                // load any previously persisted layouts
        PersistenceHandler persister = FilePersistenceHandler.createDefault(PERSPECTIVE_FILE);
        PerspectiveManager.setPersistenceHandler(persister);
        
        
        //if(FoAblak.mysql.LekerSzam("rajzelem", "WHERE rajzid='"+Rajzid+"'") > 0) {
                Tabla = new RajzOlvasoTabla(FoAblak, this);
                FoAblak.AtadoPanel = Tabla.getContentPane();
                Tabla.show();
                
                EszkozTarAblak = new EszkozTar(FoAblak, this);
                FoAblak.AtadoPanel2 = EszkozTarAblak.getContentPane();
                EszkozTarAblak.show();
                
                
                FoAblak.AtadoPanel3 = RajzAlapTarAblak.getContentPane();
                RajzAlapTarAblak.show();
                
                /*PerspectiveManager.getInstance().loadPerspective("p5");
                FoAblak.JelenlegiPerspektiva = "p5";*/
                
                Tabla.fa.tree.setModel(model);
            //}
                   /* SwingUtility.centerOnScreen(this);
        DemoUtility.setCloseOperation(FoAblak);*/
        // load the current layout state into the application frame
        
        // now show the frame
        //setContentPane(FoAblak.createContentPane());
        //setContentPane(backgroundPanel);
                // remember to store on shutdown
                try {
            DockingManager.loadLayoutModel();
        } catch(IOException e) {
            logger.log(Level.SEVERE, "Hiba történt", e);
        } catch (PersistenceException e) {
            logger.log(Level.SEVERE, "Hiba történt", e);
        }
        DockingManager.setAutoPersist(true);
        PerspectiveManager mgr = PerspectiveManager.getInstance();
        mgr.setCurrentPerspective("p5", true);
        PerspectiveManager.getInstance().loadPerspective("p5");
        DockingManager.restoreLayout();
        //SwingUtility.setPlaf(UIManager.getSystemLookAndFeelClassName());
        EszkozTarAblak.magassagpanel.setVisible(false);
        FoAblak.viewport.setBounds(0, 0, FoAblak.viewport.getBounds().width,FoAblak.viewport.getBounds().height);
        /**/
        
    }
    
    public void RajzElemek(String MappaId, DefaultMutableTreeNode mappa) {
        List<Map<String, Object>> records = FoAblak.mysql.lekerAdatok(
            "rajzelem",
            Arrays.asList("tipus", "id", "nev", "ertek", "x1", "y1", "x2", "y2", "mappa", "belmagassag", "szin", "megjelenit"),
            "WHERE rajzid='" + RajzId + "' AND mappa='" + MappaId + "'"
        );

        for (Map<String, Object> rec : records) {
            int tipus = Funkciok.SzovegSzamma(rec.get("tipus").toString());
            int id = Funkciok.SzovegSzamma(rec.get("id").toString());
            String nev = rec.get("nev").toString();
            String tipus_nev = rec.get("ertek").toString();
            int x1 = Funkciok.SzovegSzamma(rec.get("x1").toString());
            int y1 = Funkciok.SzovegSzamma(rec.get("y1").toString());
            int x2 = Funkciok.SzovegSzamma(rec.get("x2").toString());
            int y2 = Funkciok.SzovegSzamma(rec.get("y2").toString());
            int Mappa = Funkciok.SzovegSzamma(rec.get("mappa").toString());
            double belm = Funkciok.SzovegDoublera(rec.get("belmagassag").toString());
            String szin = rec.get("szin").toString();
            int megjelenit = Funkciok.SzovegSzamma(rec.get("megjelenit").toString());
            boolean latszo = (megjelenit != 0);

            String[] szinTomb = szin.split(",");
            int[] szine = new int[3];
            for (int i = 0; i < 3; i++) {
                szine[i] = Funkciok.SzovegSzamma(szinTomb[i].trim());
            }

            RajzElem elem;
            if (tipus == 1 || tipus == 2 || tipus == 3 || tipus == 4) {
                elem = new RajzElem(id, nev, tipus, x1, x2, y1, y2,
                                    new Color(szine[0], szine[1], szine[2]), "Szín",
                                    belm, (TervRajz) TervRajzLabel, Mappa, tipus_nev, latszo);
            } else {
                elem = new RajzElem(id, nev, (TervRajz) TervRajzLabel, Mappa);
            }

            DefaultMutableTreeNode hozza = new DefaultMutableTreeNode(elem);
            mappa.add(hozza);

            // Rekurzív hívás, ha vannak gyermek elemek
            if (FoAblak.mysql.LekerSzam("rajzelem", "WHERE rajzid='" + RajzId + "' AND mappa='" + id + "'") > 0) {
                RajzElemek(id + "", hozza);
            }
        }

    }
    
    public void AblakFrissit() {
        
    }
    public void AblakFrissit(int Tipus) {
        if(Tipus == 2) {
            EszkozTarAblak.AblakFrissit();
            logger.info("lefut");
        }
    }
    
    @SuppressWarnings("unchecked")
    // <editor-fold defaultstate="collapsed" desc="Generated Code">//GEN-BEGIN:initComponents
    private void initComponents() {

        BezarBtn = new javax.swing.JLabel();
        KivalasBtn = new javax.swing.JLabel();
        Txt = new javax.swing.JLabel();
        MeretArany = new javax.swing.JPanel();
        maranyhossz = new javax.swing.JTextField();
        jButton2 = new javax.swing.JButton();
        jLabel1 = new javax.swing.JLabel();
        Gorgeto = new javax.swing.JScrollPane();
        TervRajzLabel = new TervRajz();

        setClosable(true);
        setIconifiable(true);
        setMaximizable(true);
        setResizable(true);
        setTitle("Rajz olvasó");
        setName("Tervezo"); // NOI18N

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

        Txt.setText("Tájékoztató label");

        jButton2.setText("Mentés");
        jButton2.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                jButton2ActionPerformed(evt);
            }
        });

        jLabel1.setText("cm");

        javax.swing.GroupLayout MeretAranyLayout = new javax.swing.GroupLayout(MeretArany);
        MeretArany.setLayout(MeretAranyLayout);
        MeretAranyLayout.setHorizontalGroup(
            MeretAranyLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(MeretAranyLayout.createSequentialGroup()
                .addContainerGap()
                .addComponent(maranyhossz, javax.swing.GroupLayout.PREFERRED_SIZE, 76, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                .addComponent(jLabel1)
                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED, 10, Short.MAX_VALUE)
                .addComponent(jButton2)
                .addContainerGap())
        );
        MeretAranyLayout.setVerticalGroup(
            MeretAranyLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(javax.swing.GroupLayout.Alignment.TRAILING, MeretAranyLayout.createSequentialGroup()
                .addGap(0, 0, Short.MAX_VALUE)
                .addGroup(MeretAranyLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.BASELINE)
                    .addComponent(maranyhossz, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE)
                    .addComponent(jButton2)
                    .addComponent(jLabel1)))
        );

        Gorgeto.addMouseMotionListener(new java.awt.event.MouseMotionAdapter() {
            public void mouseMoved(java.awt.event.MouseEvent evt) {
                GorgetoMouseMoved(evt);
            }
        });
        Gorgeto.addMouseWheelListener(new java.awt.event.MouseWheelListener() {
            public void mouseWheelMoved(java.awt.event.MouseWheelEvent evt) {
                GorgetoMouseWheelMoved(evt);
            }
        });
        Gorgeto.addMouseListener(new java.awt.event.MouseAdapter() {
            public void mouseClicked(java.awt.event.MouseEvent evt) {
                GorgetoMouseClicked(evt);
            }
        });
        Gorgeto.addKeyListener(new java.awt.event.KeyAdapter() {
            public void keyPressed(java.awt.event.KeyEvent evt) {
                GorgetoKeyPressed(evt);
            }
        });

        TervRajzLabel.setHorizontalAlignment(javax.swing.SwingConstants.LEFT);
        TervRajzLabel.setIcon(Eicon);
        TervRajzLabel.setVerticalAlignment(javax.swing.SwingConstants.TOP);
        TervRajzLabel.addMouseMotionListener(new java.awt.event.MouseMotionAdapter() {
            public void mouseMoved(java.awt.event.MouseEvent evt) {
                TervRajzLabelMouseMoved(evt);
            }
        });
        TervRajzLabel.addMouseWheelListener(new java.awt.event.MouseWheelListener() {
            public void mouseWheelMoved(java.awt.event.MouseWheelEvent evt) {
                TervRajzLabelMouseWheelMoved(evt);
            }
        });
        TervRajzLabel.addMouseListener(new java.awt.event.MouseAdapter() {
            public void mouseClicked(java.awt.event.MouseEvent evt) {
                TervRajzLabelMouseClicked(evt);
            }
        });
        Gorgeto.setViewportView(TervRajzLabel);

        javax.swing.GroupLayout layout = new javax.swing.GroupLayout(getContentPane());
        getContentPane().setLayout(layout);
        layout.setHorizontalGroup(
            layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(layout.createSequentialGroup()
                .addContainerGap()
                .addComponent(Txt)
                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                .addComponent(MeretArany, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED, 670, Short.MAX_VALUE)
                .addComponent(BezarBtn)
                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                .addComponent(KivalasBtn)
                .addContainerGap())
            .addComponent(Gorgeto)
        );
        layout.setVerticalGroup(
            layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(layout.createSequentialGroup()
                .addGroup(layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                    .addGroup(layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING, false)
                        .addComponent(BezarBtn, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE)
                        .addComponent(KivalasBtn, javax.swing.GroupLayout.PREFERRED_SIZE, 29, javax.swing.GroupLayout.PREFERRED_SIZE))
                    .addGroup(layout.createSequentialGroup()
                        .addContainerGap()
                        .addGroup(layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                            .addComponent(MeretArany, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE)
                            .addComponent(Txt))
                        .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                        .addComponent(Gorgeto, javax.swing.GroupLayout.DEFAULT_SIZE, 723, Short.MAX_VALUE)))
                .addContainerGap())
        );

        getAccessibleContext().setAccessibleName("Tervezo");

        pack();
    }// </editor-fold>//GEN-END:initComponents

    public void MeretBeallitas() {
          Txt.setText("Kérlek állítsd be a kívánt nagyítás mértékét.");      
    }
    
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

    private void GorgetoMouseClicked(java.awt.event.MouseEvent evt) {//GEN-FIRST:event_GorgetoMouseClicked
        
    }//GEN-LAST:event_GorgetoMouseClicked

    private void jButton2ActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_jButton2ActionPerformed
        
        if(((x1 - x2) > 10) || ((x1 - x2) < -10) || ((y1 - y2) > 10) || ((y1 - y2) < -10)) {
            double kulonbseg = SzakaszSzamolo();
            logger.info("A kül: " + kulonbseg + "\r\n");
            double beirt = Funkciok.SzovegDoublera(maranyhossz.getText());
            marany = (beirt / kulonbseg);
            Txt.setText("Méretarány sikeressen beállítva.");
            MeretArany.setVisible(false);
            logger.info("A méretarány: " + marany + "\r\n");
            FoAblak.mysql.AdatAtir("rajzok", "marany", marany+"", "WHERE id='"+RajzId+"'");
            FoAblak.mysql.AdatAtir("rajzok", "nagyitas", RajzAlapTarAblak.nagyito.getValue()+"", "WHERE id='"+RajzId+"'");
        }
        else {
            Txt.setText("Hiba a méretarány beállításakor, próbáld újra.");
            allapot = 0;
        }
    }//GEN-LAST:event_jButton2ActionPerformed

    private void TervRajzLabelMouseClicked(java.awt.event.MouseEvent evt) {//GEN-FIRST:event_TervRajzLabelMouseClicked
        if(!EszkozTarAblak.Bm.getText().isEmpty()) {
            Belmagassag = Funkciok.SzovegDoublera(EszkozTarAblak.Bm.getText());
        }
                 DefaultMutableTreeNode selectedNode = (DefaultMutableTreeNode) Tabla.fa.tree.getLastSelectedPathComponent();
            String kiv_id = "";
            String szin = "0,0,0";
            if(selectedNode == null) {
                kiv_id = "0";
            }
            else {
                RajzElem kivalasztott = (RajzElem) selectedNode.getUserObject();
                kiv_id = kivalasztott.getId() +"";
                if(Funkciok.SzovegSzamma(kiv_id) != 0) {
                    szin = FoAblak.mysql.Leker("rajzelem", "szin", "WHERE id='"+kiv_id+"'");
                }
            }
        /*
        1+2-es állapot méretarány beállítás
        3+4-es állapot szakasz hossz mérés
        5+8-as állapot egyenes eszköz magasággal
        6+9-es állapot terület eszköz
        7-es állapot ikon eszköz
        11-es Törlő eszköz
        12-13-as állapot: egyenes eszköz
        */
        
        if(allapot == 0) {//Méretarány beállítása
            allapot = 1;
            x1 = evt.getX();
            logger.info("X1: " + x1 + "\r\n");
            y1 = evt.getY();
            Txt.setText("Kérlek add meg a szakasz befejező pontját is.");
        }
        else if (allapot == 1) //Méretarány beállítása
        {
            x2 = evt.getX();
            logger.info("X2: " + x2 + "\r\n");
            y2 = evt.getY();
            Txt.setText("Kérlek add meg a szakasz hosszát cm-ben, majd kattints a mentés gombra.");
            allapot = -1;
        }
        else if (allapot == 3 || allapot == 5 || allapot == 6 || allapot == 12) 
        {
            switch (allapot) {
                case 3 -> {
                    allapot = 4;
                    ((TervRajz) TervRajzLabel).folyamatos = 1;
                }
                case 5 -> {
                    allapot = 8;
                    ((TervRajz) TervRajzLabel).folyamatos = 1;
                }
                case 12 -> {
                    allapot = 13;
                    ((TervRajz) TervRajzLabel).folyamatos = 1;
                }
                case 6 -> {
                    allapot = 9;
                    ((TervRajz) TervRajzLabel).folyamatos = 2;
                }
                default -> {
                }
            }
            x1 = evt.getX();
            y1 = evt.getY();
            Txt.setText("Kérlek add meg a befejező pontot is.");
        }
        else if (allapot == 4) 
        {
            x2 = evt.getX();
            y2 = evt.getY();

            Txt.setText("A szakasz hossza: " + Math.round(SzakaszSzamolo() * marany) + " cm");
            
            ((TervRajz) TervRajzLabel).folyamatos = 0;
            TervRajzLabel.repaint();
            allapot = -1;
        }
        else if (allapot == 8 || allapot == 13) //egyenes eszköz magasággal vagy nélküle
        {
            x2 = evt.getX();
            y2 = evt.getY();
            double hossza = (double)((SzakaszSzamolo() * marany)/100);
            double nm = (double)((double)((SzakaszSzamolo() * marany)/100)*(double)(Belmagassag/100));
            int tipus = 1;
            if(allapot == 8) {
                Txt.setText("A felület: " + nm + " nm");
            }
            else {
                tipus = 2;
                Txt.setText("A hossza: " + hossza + " cm");
                Belmagassag = 0.0;
            }
            ((TervRajz) TervRajzLabel).folyamatos = 0;
            /*Double MErtek = (double) ((y1-y2) / (x1-x2));
            Double CErtek = (double) (y1 - (x1 * MErtek));*/
            int UjX1 = (int) Math.round(x1/((TervRajz) TervRajzLabel).Oszto);
            int UjX2 = (int) Math.round(x2/((TervRajz) TervRajzLabel).Oszto);
            int UjY1 = (int) Math.round(y1/((TervRajz) TervRajzLabel).Oszto);
            int UjY2 = (int) Math.round(y2/((TervRajz) TervRajzLabel).Oszto);
            
            

            
            EszkozTarAblak.magassagpanel.setVisible(false);
            
            int id = FoAblak.mysql.UjAlaprajzElem(RajzId, tipus+"", EszkozNev, EszkozNev, UjX1+"", UjY1+"", UjX2+"", UjY2+"", kiv_id, Belmagassag,szin);
            RajzElem elem = new RajzElem(id,EszkozNev,tipus,UjX1,UjX2,UjY1,UjY2,DolgozoSzin,DolgozoSzinN,Belmagassag,(TervRajz) TervRajzLabel,Funkciok.SzovegSzamma(kiv_id),EszkozNev, true);
            Tabla.fa.ListaFrissit();
            TervRajzLabel.repaint();
            allapot = -1;
        }
        else if (allapot == 9) //terület eszköz
        {
            x2 = evt.getX();
            y2 = evt.getY();
            int hossz1 = x1 - x2;
            if (hossz1 < 0) {
                hossz1 = hossz1 * (-1);
            }
            double oldal1 = hossz1 * marany;
            oldal1 = oldal1 / 100;

            int hossz2 = y1 - y2;
            if (hossz2 < 0) {
                hossz2 = hossz2 * (-1);
            }
            double oldal2 = hossz2 * marany;
            oldal2 = oldal2 / 100;
            double nm = (double)(oldal1)*(double)(oldal2);
            Txt.setText("A felület: " + nm + " nm");
            ((TervRajz) TervRajzLabel).folyamatos = 0;
            /*Double MErtek = (double) ((y1-y2) / (x1-x2));
            Double CErtek = (double) (y1 - (x1 * MErtek));*/
            int UjX1 = (int) Math.round(x1/((TervRajz) TervRajzLabel).Oszto);
            int UjX2 = (int) Math.round(x2/((TervRajz) TervRajzLabel).Oszto);
            int UjY1 = (int) Math.round(y1/((TervRajz) TervRajzLabel).Oszto);
            int UjY2 = (int) Math.round(y2/((TervRajz) TervRajzLabel).Oszto);
            int id = FoAblak.mysql.UjAlaprajzElem(RajzId, "3", EszkozNev, EszkozNev, UjX1+"", UjY1+"", UjX2+"", UjY2+"", kiv_id, 0.0,szin);
            RajzElem elem = new RajzElem(id,EszkozNev,3,UjX1,UjX2,UjY1,UjY2,DolgozoSzin,DolgozoSzinN,0.0,(TervRajz) TervRajzLabel,Funkciok.SzovegSzamma(kiv_id),EszkozNev, true);
            
            if(OlvasTipus == 0) {
                //double ujErtek = Funkciok.SzovegDoublera(Tabla.Tabla.getModel().getValueAt(DolgozoTetel, 2).toString()) + nm;
                //Tabla.Tabla.getModel().setValueAt(ujErtek, DolgozoTetel, 2);
            }
            Tabla.fa.ListaFrissit();
            TervRajzLabel.repaint();
            allapot = -1;
        }
        else if (allapot == 7) //ikon eszköz
        {
            x2 = evt.getX();
            y2 = evt.getY();
            TervRajzLabel.setCursor(Cursor.getPredefinedCursor(Cursor.DEFAULT_CURSOR));
            Gorgeto.setCursor(Cursor.getPredefinedCursor(Cursor.DEFAULT_CURSOR));
            int UjX1 = (int) Math.round(x2/((TervRajz) TervRajzLabel).Oszto);
            int UjY1 = (int) Math.round(y2/((TervRajz) TervRajzLabel).Oszto);
            int szelesseg = (int) Math.round(((TervRajz) TervRajzLabel).szelesseg/((TervRajz) TervRajzLabel).Oszto);
            int hosszusag = (int) Math.round(((TervRajz) TervRajzLabel).hosszusag/((TervRajz) TervRajzLabel).Oszto);
            /*Double MErtek = (double) ((y1-y2) / (x1-x2));
            Double CErtek = (double) (y1 - (x1 * MErtek));*/
            ((TervRajz) TervRajzLabel).folyamatos = 0;
            int id = FoAblak.mysql.UjAlaprajzElem(RajzId, "4", EszkozNev, EszkozNev, UjX1+"", UjY1+"", szelesseg+"", hosszusag+"", kiv_id, 0.0,szin);
            RajzElem elem = new RajzElem(id,EszkozNev,4,UjX1,szelesseg,UjY1,hosszusag,DolgozoSzin,DolgozoSzinN,0.0,(TervRajz) TervRajzLabel,Funkciok.SzovegSzamma(kiv_id),EszkozNev, true);
            
            //jLayeredPane1.setCursor(Cursor.getPredefinedCursor(Cursor.DEFAULT_CURSOR));
            /*if(((TervRajz) TervRajzLabel).LekerElem(evt.getX(),evt.getY(),3) != null) {
                /*RajzElem elem = new RajzElem(3, evt.getX(), evt.getY(), DolgozoSzin, (TervRajz) TervRajzLabel);
                new TorlesBelso(FoAblak,elem,14).setVisible(true);*/
            /*}
            else {
                //RajzElem elem = new RajzElem(3, evt.getX(), evt.getY(), DolgozoSzin, (TervRajz) TervRajzLabel);
            }*/
            Tabla.fa.ListaFrissit();
            TervRajzLabel.repaint();
            kep.setVisible(false);

            allapot = -1;
        }
        else if (allapot == 11) 
        {
            RajzElem elem = ((TervRajz) TervRajzLabel).LekerElem(evt.getX(),evt.getY());
            if(elem != null) {
                /*FoAblak.mysql.AdatTorol("rajzelem", "WHERE id='"+elem.getId()+"'");
                ((TervRajz) TervRajzLabel).Elemek.remove(elem);
                Txt.setText("Törölve.");
                van = 1;*/
                TorlesBelso torles = new TorlesBelso(FoAblak,elem.getName(),15);
                DockingManager.registerDockable(torles);
                //DockingManager.display((Dockable) torles);
                torles.Ablak = elem;
                torles.LetiltasID = elem.getId();
                torles.show();
            }
            else {
                Txt.setText("Nincs találat, próbáld újra.");
            }
            
            TervRajzLabel.repaint();
        }
    }//GEN-LAST:event_TervRajzLabelMouseClicked

    public double SzakaszSzamolo() {
        int xnegyzet = (x2-x1)*(x2-x1);
        int ynegyzet = (y2-y1)*(y2-y1);
        double gyokalatt = Math.sqrt((xnegyzet+ynegyzet));
        return gyokalatt;
    }
    
    public double HosszSzamolo(int x1, int x2, int y1, int y2) {
        int xnegyzet = (x2-x1)*(x2-x1);
        int ynegyzet = (y2-y1)*(y2-y1);
        double gyokalatt = Math.sqrt((xnegyzet+ynegyzet));
        return gyokalatt;
    }
    
    private void TervRajzLabelMouseMoved(java.awt.event.MouseEvent evt) {//GEN-FIRST:event_TervRajzLabelMouseMoved
        if(allapot == 4) {
            x2 = evt.getX();
            y2 = evt.getY();
            ((TervRajz) TervRajzLabel).X1 = x1;
            ((TervRajz) TervRajzLabel).Y1 = y1;
            ((TervRajz) TervRajzLabel).X2 = evt.getX();
            ((TervRajz) TervRajzLabel).Y2 = evt.getY();
            TervRajzLabel.repaint();
            

            Txt.setText("A szakasz hossza: " + Math.round(SzakaszSzamolo() * marany) + " cm");
        }
        else if (allapot == 8 || allapot == 13) 
        {
            x2 = evt.getX();
            y2 = evt.getY();
            ((TervRajz) TervRajzLabel).X1 = x1;
            ((TervRajz) TervRajzLabel).Y1 = y1;
            ((TervRajz) TervRajzLabel).X2 = evt.getX();
            ((TervRajz) TervRajzLabel).Y2 = evt.getY();
            TervRajzLabel.repaint();
            if(allapot == 8) {
                Txt.setText("A felület: " + (double)((double)((SzakaszSzamolo() * marany)/100)*(double)(Belmagassag/100)) + " nm");
            }
            else {
                Txt.setText("A hossza: " + (double)((double)((SzakaszSzamolo() * marany)/100)) + " cm");
            }
        }
        else if (allapot == 7) 
        {
            ((TervRajz) TervRajzLabel).X1 = evt.getX();
            ((TervRajz) TervRajzLabel).Y1 = evt.getY();
            TervRajzLabel.repaint();
            /*if(allapot == 8) {
                Txt.setText("A felület: " + (double)((double)((SzakaszSzamolo() * marany)/100)*(double)(Belmagassag/100)) + " nm");
            }
            else {
                Txt.setText("A hossza: " + (double)((double)((SzakaszSzamolo() * marany)/100)) + " cm");
            }*/
        }
        else if (allapot == 9) 
        {
            x2 = evt.getX();
            y2 = evt.getY();
            ((TervRajz) TervRajzLabel).X1 = x1;
            ((TervRajz) TervRajzLabel).Y1 = y1;
            ((TervRajz) TervRajzLabel).X2 = evt.getX();
            ((TervRajz) TervRajzLabel).Y2 = evt.getY();
            TervRajzLabel.repaint();
            int hossz1 = x1 - x2;
            if (hossz1 < 0) {
                hossz1 = hossz1 * (-1);
            }
            double oldal1 = hossz1 * marany;
            oldal1 = oldal1 / 100;

            int hossz2 = y1 - y2;
            if (hossz2 < 0) {
                hossz2 = hossz2 * (-1);
            }
            double oldal2 = hossz2 * marany;
            oldal2 = oldal2 / 100;
            
            Txt.setText("A felület: " + (double)(oldal1)*(double)(oldal2) + " nm");
        }
        /*else if(allapot == 12) {
             Gorgeto.setLayout(null);
             
             PointerInfo a = MouseInfo.getPointerInfo();
            Point b = a.getLocation();
            SwingUtilities.convertPointFromScreen(b, Gorgeto);
            kep.setLocation(b.x, b.y);
             //TervRajzLabel.setIcon(null);
        }*/
    }//GEN-LAST:event_TervRajzLabelMouseMoved

    private void GorgetoKeyPressed(java.awt.event.KeyEvent evt) {//GEN-FIRST:event_GorgetoKeyPressed
       
    }//GEN-LAST:event_GorgetoKeyPressed

    private void GorgetoMouseMoved(java.awt.event.MouseEvent evt) {//GEN-FIRST:event_GorgetoMouseMoved
        if(kep.isVisible()) {
           
        }
    }//GEN-LAST:event_GorgetoMouseMoved

    private void GorgetoMouseWheelMoved(java.awt.event.MouseWheelEvent evt) {//GEN-FIRST:event_GorgetoMouseWheelMoved

    }//GEN-LAST:event_GorgetoMouseWheelMoved

    private void TervRajzLabelMouseWheelMoved(java.awt.event.MouseWheelEvent evt) {//GEN-FIRST:event_TervRajzLabelMouseWheelMoved
                if(((TervRajz) TervRajzLabel).folyamatos == 3) {
            evt.consume();
            int rotation = evt.getWheelRotation();
                
                if (rotation > 0) {
                    //Lefelé görgetsz!
                    int ujErtek = ((TervRajz) TervRajzLabel).szelesseg-5;
                    if (ujErtek < 5) {
                        ujErtek = 5;
                    }
                    ((TervRajz) TervRajzLabel).szelesseg = ujErtek;
                    ((TervRajz) TervRajzLabel).hosszusag = ujErtek;
                } else if (rotation < 0) {
                    //Felfelé görgetsz!
                    ((TervRajz) TervRajzLabel).szelesseg = ((TervRajz) TervRajzLabel).szelesseg+5;
                    ((TervRajz) TervRajzLabel).hosszusag = ((TervRajz) TervRajzLabel).hosszusag+5;
                }
        }
        else {
            JScrollBar verticalBar = Gorgeto.getVerticalScrollBar();
                    int újPozíció = verticalBar.getValue() + (evt.getWheelRotation() * (verticalBar.getUnitIncrement(1)+10));
                    verticalBar.setValue(újPozíció);
        }
    }//GEN-LAST:event_TervRajzLabelMouseWheelMoved

    static Image iconToImage(Icon icon) {
   if (icon instanceof ImageIcon) {
      return ((ImageIcon)icon).getImage();
   } 
   else {
      int w = icon.getIconWidth();
      int h = icon.getIconHeight();
      GraphicsEnvironment ge = 
        GraphicsEnvironment.getLocalGraphicsEnvironment();
      GraphicsDevice gd = ge.getDefaultScreenDevice();
      GraphicsConfiguration gc = gd.getDefaultConfiguration();
      BufferedImage image = gc.createCompatibleImage(w, h);
      Graphics2D g = image.createGraphics();
      icon.paintIcon(null, g, 0, 0);
      g.dispose();
      return image;
   }
 }

    public Image getScaledImage(Image srcImg, int w, int h){
        BufferedImage resizedImg = new BufferedImage(w, h, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g2 = resizedImg.createGraphics();

        g2.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);
        g2.drawImage(srcImg, 0, 0, w, h, null);
        g2.dispose();

        return resizedImg;
}
    
    public void Kivalas() {
        KivalasBtn.setName("Beillesztés");
        KivalasBtn.setIcon(new javax.swing.ImageIcon(getClass().getResource("/Kepek/beill.png")));
        //Ablak vizsgálat
        FoAblak.TartalomTerulet.add(this, javax.swing.JLayeredPane.DEFAULT_LAYER);
        try {
            setSelected(true);
        } catch (PropertyVetoException ex) {
            logger.log(Level.SEVERE, "Hiba történt", ex);
        }
        this.setBorder(EredetiBorder);
        this.setUI(EredetiUI);
        if(FoAblak.ValtoAblak.getTabCount() == 0) {
            FoAblak.ValtoAblak.hide();
        }
        this.setSize(this.getPreferredSize().width, this.getPreferredSize().height);
        FoAblak.repaint();
    }
    
    public void Beill() {
        EredetiUI =  (BasicInternalFrameUI) this.getUI(); 
        KivalasBtn.setIcon(new javax.swing.ImageIcon(getClass().getResource("/Kepek/kival.png")));
        ((BasicInternalFrameUI) this.getUI()).setNorthPane(null);
        //((BasicInternalFrameUI) Termekek.getUI()).setNorthPane(null);  
        EredetiBorder = this.getBorder();
        
        //Termekek.remove(titlePane); 
        this.setBorder(null);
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
    public javax.swing.JScrollPane Gorgeto;
    private javax.swing.JLabel KivalasBtn;
    public javax.swing.JPanel MeretArany;
    public javax.swing.JLabel TervRajzLabel;
    public javax.swing.JLabel Txt;
    private javax.swing.JButton jButton2;
    private javax.swing.JLabel jLabel1;
    private javax.swing.JTextField maranyhossz;
    // End of variables declaration//GEN-END:variables
}
