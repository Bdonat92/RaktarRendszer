package MunkaKezeles;

import FoSzal.Funkciok;
import FoSzal.KezeloFelulet;
import java.util.logging.Logger;
import java.util.logging.Level;
import java.util.logging.FileHandler;
import java.util.logging.SimpleFormatter;
import java.io.IOException;


import javax.swing.table.DefaultTableModel;

public class GipszkartonFal extends javax.swing.JPanel {
    private static final Logger logger = Logger.getLogger(GipszkartonFal.class.getName());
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
    double tabla; //A kijelölt tábla méretét jelöli
    double tablaszam; //Tábla száma a gipszkarton falhoz
    double tablanegyzet; //Szükséges tábla négyzetméterben
    double falMagassag; //A fal megadott magassága
    double falHosszusag; //A fal megadott hosszúsága
    double negyzetmeter; //A fal négyzetméterben
    double ajtoSzelesseg; //Kiválasztott ajtó szélessége
    double ajtoMagassag; //Kiválasztott ajtó magassága
    double ajtoNegyzetmeter; //Kiválasztott ajtó négyzetméterben
    double AjtoFul; //Ajtó feletti UW profilhoz tartozó 20cm-es fül
    double UWprofilHossz; //Falhoz szükséges UW profil méterben
    double UwprofilSzal; //Falhoz szükséges UW profil szálban
    double hulladekSzazaleka; //A kijelölt hulladék százalékos értéke
    double plusUW; //Ez a profilhossz az ajtó melettit jelöli
    double plusCW; //Ez a profilhossz az ajtó melettit jelöli
    double UAprofilHossz; //Az ajtó meletti UA borda méterben
    double UAprofilSzal; //Az ajtó melette UA borda szállban
    double valasztottCW; //A fal magassághoz megfelelő CW profil.
    double valasztottUA; //A fal magassághoz megfelelő UA profil.
    double CWprofilMeter; //A falhoz szükséges CW profil méterben
    double CWprofilSzalban; //A falhoz szükséges CW profil szálban
    double plusCWprofilMeter; //Ajtó meletti plusz cw profil
    double ajtokSzelessege; //Az összes kiválasztott ajtó szélessége
    double ajtokMagassaga; //Az összes kiválasztott ajtó magassága
    double kartonCsikNM; //A kiválasztott szabadnyílás körbe kartonozása : szükséges tábla négyzetméterben
    double kartonCsikTabla; //A kiválasztott szabadnyílás körbe kartonozása : szükséges tábla száma
    double elvedoMeter; //Szükséges élvédő méterben
    double elvedoSzal; //Szükséges élvédő szállban
    double szivaccsikMeter; //Szivaccsík méterben
    double szivaccsikTekercs; //Szivaccsík tekercsben
    double Csavar25; //Tárolja a 25ös csavart
    double Csavar35; //Tárolja a 35ös csavart
    double UWdubel; //6/40es dübel
    double szigetelo;
    double Q1; //Szükséges gipsz a Q1-hez
    double Q2; //Szükséges gipsz a Q2-hez
    double Q3; //Szükséges gipsz a Q3-hoz
    double Szallag; //Hézegerősítő háló
    
    int UA; //Az ajtó melleti UA profilt tárolja
    int UWCW; //Az ajtó melleti UW + CW profilt tárolja
    int CW; //Az ajtó melleti CW profilt tárolja
    int retegekSzama; //A fal rétegei
    int UAprofilfül; //Ajtóhoz szükséges UA fül darabban
    int opelcsavar; //Ajtókhoz szükséges Opel csavarok száma
    int Szelvedo; //Szabadnyiláson élvédő
    int ajtokartonstatus;
    int beutoek;
    public GipszkartonFal(KezeloFelulet ablak) {
        initComponents();
        FoAblak = ablak;
        //kartonPanel.setVisible(false); //Összegző Panel
        GipszkartonAnyag.setVisible(false); //Gipszkarton anyagok Panel
        AjtoTorlesBTn.setVisible(false); //Ajtó törlés gomb
        ajtoHozzaad.setVisible(false); //Ajtó hozzáadás gombot elrejtjük
        rigips.setVisible(false); //Label a tábla felett
        ajtoszelessege.setVisible(false);//Egyedi ajtó méret mezők
        ajtohosszusaga.setVisible(false);
        AjtoSzelessegF.setVisible(false);
        ajtoHosszusagF.setVisible(false);
        hosszusagkep1.setVisible(false);
        magassagkep1.setVisible(false);
        
        if(ajtoMeretek.getSelectedItem().equals("Válassz ajtó méretet")){
            ajtokPanel.setVisible(false);
        }
        this.setVisible(true);
    }

    @SuppressWarnings("unchecked")
    // <editor-fold defaultstate="collapsed" desc="Generated Code">//GEN-BEGIN:initComponents
    private void initComponents() {

        falMF = new javax.swing.JTextField();
        falHF = new javax.swing.JTextField();
        suritett = new javax.swing.JComboBox();
        falNegyzet = new javax.swing.JLabel();
        suritettB = new javax.swing.JLabel();
        falH = new javax.swing.JLabel();
        falNegyzetF = new javax.swing.JTextField();
        falM = new javax.swing.JLabel();
        jSeparator2 = new javax.swing.JSeparator();
        jLabel1 = new javax.swing.JLabel();
        jLabel5 = new javax.swing.JLabel();
        jLabel2 = new javax.swing.JLabel();
        szamitasBtn = new javax.swing.JButton();
        GKM = new javax.swing.JLabel();
        GKMF = new javax.swing.JComboBox();
        ajtokPanel = new javax.swing.JPanel();
        jScrollPane2 = new javax.swing.JScrollPane();
        ajtokTablazat = new javax.swing.JTable();
        jLabel4 = new javax.swing.JLabel();
        ajtoMeretek = new javax.swing.JComboBox();
        rtgSzam = new javax.swing.JLabel();
        ajtoHozzaad = new javax.swing.JButton();
        valaszto2 = new javax.swing.JComboBox();
        jSeparator3 = new javax.swing.JSeparator();
        GipszkartonAnyag = new javax.swing.JPanel();
        jScrollPane1 = new javax.swing.JScrollPane();
        ValaszfalTablazat = new javax.swing.JTable();
        hulladekSzazalek = new javax.swing.JComboBox();
        rigips = new javax.swing.JLabel();
        AjtoTorlesBTn = new javax.swing.JButton();
        ajtoszelessege = new javax.swing.JLabel();
        ajtohosszusaga = new javax.swing.JLabel();
        AjtoSzelessegF = new javax.swing.JTextField();
        ajtoHosszusagF = new javax.swing.JTextField();
        hosszusagkep = new javax.swing.JLabel();
        magassagkep = new javax.swing.JLabel();
        jLabel3 = new javax.swing.JLabel();
        jSeparator4 = new javax.swing.JSeparator();
        suritettborda = new javax.swing.JLabel();
        jLabel6 = new javax.swing.JLabel();
        jLabel7 = new javax.swing.JLabel();
        retegek = new javax.swing.JLabel();
        jLabel8 = new javax.swing.JLabel();
        jSeparator5 = new javax.swing.JSeparator();
        jLabel9 = new javax.swing.JLabel();
        hosszusagkep1 = new javax.swing.JLabel();
        magassagkep1 = new javax.swing.JLabel();

        setPreferredSize(new java.awt.Dimension(1080, 1000));

        falMF.addKeyListener(new java.awt.event.KeyAdapter() {
            public void keyReleased(java.awt.event.KeyEvent evt) {
                falMFKeyReleased(evt);
            }
        });

        falHF.addKeyListener(new java.awt.event.KeyAdapter() {
            public void keyReleased(java.awt.event.KeyEvent evt) {
                falHFKeyReleased(evt);
            }
        });

        suritett.setModel(new javax.swing.DefaultComboBoxModel(new String[] { "Nem", "Igen" }));

        falNegyzet.setFont(new java.awt.Font("Arial", 1, 12)); // NOI18N
        falNegyzet.setForeground(new java.awt.Color(0, 102, 153));
        falNegyzet.setText("<html><u>Fal teljes  m</u><sup>2</sup>:</html>");

        suritettB.setFont(new java.awt.Font("Arial", 1, 12)); // NOI18N
        suritettB.setForeground(new java.awt.Color(51, 51, 51));
        suritettB.setText("Sűrített bordázat?:");

        falH.setFont(new java.awt.Font("Arial", 1, 12)); // NOI18N
        falH.setForeground(new java.awt.Color(51, 51, 51));
        falH.setText("Fal hosszúság:");

        falNegyzetF.addKeyListener(new java.awt.event.KeyAdapter() {
            public void keyReleased(java.awt.event.KeyEvent evt) {
                falNegyzetFKeyReleased(evt);
            }
        });

        falM.setFont(new java.awt.Font("Arial", 1, 12)); // NOI18N
        falM.setForeground(new java.awt.Color(51, 51, 51));
        falM.setText("Fal magasság:");

        jSeparator2.setForeground(new java.awt.Color(204, 204, 204));

        jLabel1.setFont(new java.awt.Font("Arial", 1, 12)); // NOI18N
        jLabel1.setForeground(new java.awt.Color(0, 102, 153));
        jLabel1.setText("A fal méretei");

        jLabel5.setFont(new java.awt.Font("Arial", 1, 12)); // NOI18N
        jLabel5.setForeground(new java.awt.Color(51, 51, 51));
        jLabel5.setText("Hulladék rászámítása:");

        jLabel2.setFont(new java.awt.Font("Arial", 1, 12)); // NOI18N
        jLabel2.setForeground(new java.awt.Color(0, 102, 153));
        jLabel2.setText("Gipszkarton adatai");

        szamitasBtn.setText("Számítás");
        szamitasBtn.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                szamitasBtnActionPerformed(evt);
            }
        });

        GKM.setFont(new java.awt.Font("Arial", 1, 12)); // NOI18N
        GKM.setForeground(new java.awt.Color(51, 51, 51));
        GKM.setText("Gipszkarton mérete:");

        GKMF.setModel(new javax.swing.DefaultComboBoxModel(new String[] { "1,20M * 2M", "1,25M * 2M" }));

        ajtokTablazat.setModel(new javax.swing.table.DefaultTableModel(
            new Object [][] {

            },
            new String [] {
                "Szélesség", "Magasság", "Ajtó m2", "UA", "UW + CW", "CW", "Sz. kartonozni", "Sz. élvédőzni"
            }
        ) {
            Class[] types = new Class [] {
                java.lang.Object.class, java.lang.Object.class, java.lang.Object.class, java.lang.Boolean.class, java.lang.Boolean.class, java.lang.Boolean.class, java.lang.Boolean.class, java.lang.Boolean.class
            };
            boolean[] canEdit = new boolean [] {
                false, false, false, true, true, true, true, true
            };

            public Class getColumnClass(int columnIndex) {
                return types [columnIndex];
            }

            public boolean isCellEditable(int rowIndex, int columnIndex) {
                return canEdit [columnIndex];
            }
        });
        ajtokTablazat.addMouseListener(new java.awt.event.MouseAdapter() {
            public void mouseClicked(java.awt.event.MouseEvent evt) {
                ajtokTablazatMouseClicked(evt);
            }
            public void mouseReleased(java.awt.event.MouseEvent evt) {
                ajtokTablazatMouseReleased(evt);
            }
        });
        jScrollPane2.setViewportView(ajtokTablazat);

        javax.swing.GroupLayout ajtokPanelLayout = new javax.swing.GroupLayout(ajtokPanel);
        ajtokPanel.setLayout(ajtokPanelLayout);
        ajtokPanelLayout.setHorizontalGroup(
            ajtokPanelLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(ajtokPanelLayout.createSequentialGroup()
                .addContainerGap()
                .addComponent(jScrollPane2, javax.swing.GroupLayout.PREFERRED_SIZE, 859, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addContainerGap(javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE))
        );
        ajtokPanelLayout.setVerticalGroup(
            ajtokPanelLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(ajtokPanelLayout.createSequentialGroup()
                .addContainerGap()
                .addComponent(jScrollPane2, javax.swing.GroupLayout.DEFAULT_SIZE, 116, Short.MAX_VALUE)
                .addContainerGap())
        );

        jLabel4.setFont(new java.awt.Font("Arial", 1, 12)); // NOI18N
        jLabel4.setForeground(new java.awt.Color(51, 51, 51));
        jLabel4.setText("Ajtók:");

        ajtoMeretek.setModel(new javax.swing.DefaultComboBoxModel(new String[] { "Válassz ajtó méretet", "62,5 * 2,1", "75 * 2,1", "90 * 2,1", "100 * 2,1", "115 * 2,1", "125 * 2,1", "150 * 2,1", "175 * 2,1", "200 * 2,1", "Egyedi méret" }));
        ajtoMeretek.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                ajtoMeretekActionPerformed(evt);
            }
        });

        rtgSzam.setFont(new java.awt.Font("Arial", 1, 12)); // NOI18N
        rtgSzam.setForeground(new java.awt.Color(51, 51, 51));
        rtgSzam.setText("Rétegek száma 1 oldalon:");

        ajtoHozzaad.setText("+");
        ajtoHozzaad.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                ajtoHozzaadActionPerformed(evt);
            }
        });

        valaszto2.setModel(new javax.swing.DefaultComboBoxModel(new String[] { "1", "2" }));

        jSeparator3.setForeground(new java.awt.Color(204, 204, 204));

        ValaszfalTablazat.setFont(new java.awt.Font("Tahoma", 0, 12)); // NOI18N
        ValaszfalTablazat.setModel(new javax.swing.table.DefaultTableModel(
            new Object [][] {

            },
            new String [] {
                "Anyag", "Teljes anyag szükséglet I", "Teljes anyag szükséglet II"
            }
        ) {
            boolean[] canEdit = new boolean [] {
                false, false, false
            };

            public boolean isCellEditable(int rowIndex, int columnIndex) {
                return canEdit [columnIndex];
            }
        });
        ValaszfalTablazat.setEnabled(false);
        jScrollPane1.setViewportView(ValaszfalTablazat);

        javax.swing.GroupLayout GipszkartonAnyagLayout = new javax.swing.GroupLayout(GipszkartonAnyag);
        GipszkartonAnyag.setLayout(GipszkartonAnyagLayout);
        GipszkartonAnyagLayout.setHorizontalGroup(
            GipszkartonAnyagLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(GipszkartonAnyagLayout.createSequentialGroup()
                .addContainerGap()
                .addComponent(jScrollPane1, javax.swing.GroupLayout.PREFERRED_SIZE, 790, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addContainerGap(44, Short.MAX_VALUE))
        );
        GipszkartonAnyagLayout.setVerticalGroup(
            GipszkartonAnyagLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(GipszkartonAnyagLayout.createSequentialGroup()
                .addContainerGap()
                .addComponent(jScrollPane1, javax.swing.GroupLayout.PREFERRED_SIZE, 153, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addContainerGap(121, Short.MAX_VALUE))
        );

        hulladekSzazalek.setModel(new javax.swing.DefaultComboBoxModel(new String[] { "Nincs", "1", "2", "3", "4", "5", "6", "7", "8", "9", "10" }));

        rigips.setFont(new java.awt.Font("Tahoma", 3, 11)); // NOI18N
        rigips.setForeground(new java.awt.Color(0, 102, 204));
        rigips.setText("jLabel6");

        AjtoTorlesBTn.setText("Ajtó törlése");
        AjtoTorlesBTn.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                AjtoTorlesBTnActionPerformed(evt);
            }
        });

        ajtoszelessege.setText("Ajtó szélesség (cm):");

        ajtohosszusaga.setText("Ajtó hosszúság (cm):");

        hosszusagkep.setIcon(new javax.swing.ImageIcon(getClass().getResource("/Kepek/szelesseg.png"))); // NOI18N

        magassagkep.setIcon(new javax.swing.ImageIcon(getClass().getResource("/Kepek/magasssag.png"))); // NOI18N

        jLabel3.setFont(new java.awt.Font("Arial", 1, 12)); // NOI18N
        jLabel3.setForeground(new java.awt.Color(0, 102, 153));
        jLabel3.setText("A fal adatai");

        jSeparator4.setForeground(new java.awt.Color(204, 204, 204));

        suritettborda.setIcon(new javax.swing.ImageIcon(getClass().getResource("/Kepek/suritettborda.png"))); // NOI18N

        jLabel6.setIcon(new javax.swing.ImageIcon(getClass().getResource("/Kepek/hulladek.png"))); // NOI18N

        jLabel7.setIcon(new javax.swing.ImageIcon(getClass().getResource("/Kepek/gipszmerete.png"))); // NOI18N

        retegek.setIcon(new javax.swing.ImageIcon(getClass().getResource("/Kepek/retegekszama.png"))); // NOI18N

        jLabel8.setFont(new java.awt.Font("Arial", 1, 12)); // NOI18N
        jLabel8.setForeground(new java.awt.Color(0, 102, 153));
        jLabel8.setText("Ajtók beállítása");

        jSeparator5.setForeground(new java.awt.Color(204, 204, 204));

        jLabel9.setIcon(new javax.swing.ImageIcon(getClass().getResource("/Kepek/ajtok.png"))); // NOI18N

        hosszusagkep1.setIcon(new javax.swing.ImageIcon(getClass().getResource("/Kepek/szelesseg.png"))); // NOI18N

        magassagkep1.setIcon(new javax.swing.ImageIcon(getClass().getResource("/Kepek/magasssag.png"))); // NOI18N

        javax.swing.GroupLayout layout = new javax.swing.GroupLayout(this);
        this.setLayout(layout);
        layout.setHorizontalGroup(
            layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(layout.createSequentialGroup()
                .addGroup(layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                    .addGroup(javax.swing.GroupLayout.Alignment.TRAILING, layout.createSequentialGroup()
                        .addGap(2, 2, 2)
                        .addGroup(layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                            .addGroup(javax.swing.GroupLayout.Alignment.TRAILING, layout.createSequentialGroup()
                                .addComponent(rigips)
                                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE)
                                .addComponent(szamitasBtn)
                                .addGap(18, 18, 18)
                                .addComponent(AjtoTorlesBTn)
                                .addGap(81, 81, 81))
                            .addGroup(javax.swing.GroupLayout.Alignment.TRAILING, layout.createSequentialGroup()
                                .addGap(0, 108, Short.MAX_VALUE)
                                .addComponent(ajtokPanel, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE))
                            .addGroup(layout.createSequentialGroup()
                                .addGroup(layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                                    .addGroup(layout.createSequentialGroup()
                                        .addGroup(layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                                            .addGroup(layout.createSequentialGroup()
                                                .addComponent(hosszusagkep1)
                                                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                                                .addComponent(ajtoszelessege))
                                            .addGroup(javax.swing.GroupLayout.Alignment.TRAILING, layout.createSequentialGroup()
                                                .addComponent(magassagkep1)
                                                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                                                .addComponent(ajtohosszusaga)))
                                        .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                                        .addGroup(layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING, false)
                                            .addComponent(AjtoSzelessegF, javax.swing.GroupLayout.Alignment.TRAILING, javax.swing.GroupLayout.DEFAULT_SIZE, 105, Short.MAX_VALUE)
                                            .addComponent(ajtoHosszusagF)))
                                    .addComponent(GipszkartonAnyag, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE)
                                    .addGroup(layout.createSequentialGroup()
                                        .addComponent(jLabel9)
                                        .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                                        .addComponent(jLabel4)
                                        .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                                        .addComponent(ajtoMeretek, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE)
                                        .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                                        .addComponent(ajtoHozzaad)))
                                .addGap(0, 0, Short.MAX_VALUE)))
                        .addGap(81, 81, 81))
                    .addGroup(javax.swing.GroupLayout.Alignment.TRAILING, layout.createSequentialGroup()
                        .addComponent(jLabel1)
                        .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                        .addComponent(jSeparator2))
                    .addGroup(layout.createSequentialGroup()
                        .addComponent(jLabel3)
                        .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                        .addComponent(jSeparator4))
                    .addGroup(layout.createSequentialGroup()
                        .addComponent(jLabel2)
                        .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                        .addComponent(jSeparator3))
                    .addGroup(layout.createSequentialGroup()
                        .addGroup(layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                            .addGroup(layout.createSequentialGroup()
                                .addComponent(magassagkep)
                                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                                .addComponent(falM)
                                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                                .addComponent(falMF, javax.swing.GroupLayout.PREFERRED_SIZE, 122, javax.swing.GroupLayout.PREFERRED_SIZE)
                                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.UNRELATED)
                                .addComponent(hosszusagkep)
                                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                                .addComponent(falH)
                                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                                .addComponent(falHF, javax.swing.GroupLayout.PREFERRED_SIZE, 122, javax.swing.GroupLayout.PREFERRED_SIZE)
                                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.UNRELATED)
                                .addComponent(falNegyzet, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE)
                                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                                .addComponent(falNegyzetF, javax.swing.GroupLayout.PREFERRED_SIZE, 122, javax.swing.GroupLayout.PREFERRED_SIZE))
                            .addGroup(layout.createSequentialGroup()
                                .addGroup(layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                                    .addGroup(layout.createSequentialGroup()
                                        .addComponent(suritettborda)
                                        .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                                        .addComponent(suritettB))
                                    .addGroup(layout.createSequentialGroup()
                                        .addComponent(jLabel6)
                                        .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                                        .addComponent(jLabel5)))
                                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                                .addGroup(layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING, false)
                                    .addComponent(hulladekSzazalek, 0, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE)
                                    .addComponent(suritett, 0, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE)))
                            .addGroup(layout.createParallelGroup(javax.swing.GroupLayout.Alignment.TRAILING, false)
                                .addGroup(layout.createSequentialGroup()
                                    .addComponent(retegek)
                                    .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                                    .addComponent(rtgSzam)
                                    .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                                    .addComponent(valaszto2, 0, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE))
                                .addGroup(layout.createSequentialGroup()
                                    .addComponent(jLabel7)
                                    .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                                    .addComponent(GKM)
                                    .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.UNRELATED)
                                    .addComponent(GKMF, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE))))
                        .addGap(0, 0, Short.MAX_VALUE))
                    .addGroup(layout.createSequentialGroup()
                        .addComponent(jLabel8)
                        .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                        .addComponent(jSeparator5)))
                .addContainerGap())
        );
        layout.setVerticalGroup(
            layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(layout.createSequentialGroup()
                .addGap(4, 4, 4)
                .addGroup(layout.createParallelGroup(javax.swing.GroupLayout.Alignment.TRAILING)
                    .addComponent(jLabel1)
                    .addComponent(jSeparator2, javax.swing.GroupLayout.PREFERRED_SIZE, 10, javax.swing.GroupLayout.PREFERRED_SIZE))
                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                .addGroup(layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                    .addGroup(javax.swing.GroupLayout.Alignment.TRAILING, layout.createParallelGroup(javax.swing.GroupLayout.Alignment.BASELINE)
                        .addComponent(falNegyzet, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE)
                        .addComponent(falNegyzetF, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE))
                    .addGroup(javax.swing.GroupLayout.Alignment.TRAILING, layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                        .addComponent(hosszusagkep)
                        .addComponent(magassagkep)
                        .addGroup(layout.createParallelGroup(javax.swing.GroupLayout.Alignment.BASELINE)
                            .addComponent(falM)
                            .addComponent(falMF, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE))
                        .addGroup(layout.createParallelGroup(javax.swing.GroupLayout.Alignment.BASELINE)
                            .addComponent(falHF, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE)
                            .addComponent(falH))))
                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                .addGroup(layout.createParallelGroup(javax.swing.GroupLayout.Alignment.TRAILING)
                    .addComponent(jLabel3)
                    .addComponent(jSeparator4, javax.swing.GroupLayout.PREFERRED_SIZE, 10, javax.swing.GroupLayout.PREFERRED_SIZE))
                .addGap(9, 9, 9)
                .addGroup(layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                    .addComponent(suritettborda)
                    .addGroup(layout.createParallelGroup(javax.swing.GroupLayout.Alignment.BASELINE)
                        .addComponent(suritettB)
                        .addComponent(suritett, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE)))
                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                .addGroup(layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                    .addComponent(jLabel6)
                    .addGroup(layout.createParallelGroup(javax.swing.GroupLayout.Alignment.BASELINE)
                        .addComponent(jLabel5)
                        .addComponent(hulladekSzazalek, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE)))
                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                .addGroup(layout.createParallelGroup(javax.swing.GroupLayout.Alignment.TRAILING)
                    .addComponent(jLabel2)
                    .addComponent(jSeparator3, javax.swing.GroupLayout.PREFERRED_SIZE, 10, javax.swing.GroupLayout.PREFERRED_SIZE))
                .addGap(8, 8, 8)
                .addGroup(layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                    .addComponent(jLabel7)
                    .addGroup(layout.createParallelGroup(javax.swing.GroupLayout.Alignment.BASELINE)
                        .addComponent(GKM)
                        .addComponent(GKMF, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE)))
                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                .addGroup(layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                    .addComponent(retegek)
                    .addGroup(layout.createParallelGroup(javax.swing.GroupLayout.Alignment.BASELINE)
                        .addComponent(rtgSzam)
                        .addComponent(valaszto2, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE)))
                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                .addGroup(layout.createParallelGroup(javax.swing.GroupLayout.Alignment.TRAILING)
                    .addComponent(jLabel8)
                    .addComponent(jSeparator5, javax.swing.GroupLayout.PREFERRED_SIZE, 10, javax.swing.GroupLayout.PREFERRED_SIZE))
                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                .addGroup(layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                    .addComponent(jLabel9)
                    .addGroup(layout.createParallelGroup(javax.swing.GroupLayout.Alignment.BASELINE)
                        .addComponent(jLabel4)
                        .addComponent(ajtoMeretek, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE)
                        .addComponent(ajtoHozzaad)))
                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                .addGroup(layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                    .addComponent(hosszusagkep1)
                    .addGroup(layout.createParallelGroup(javax.swing.GroupLayout.Alignment.BASELINE)
                        .addComponent(ajtoszelessege)
                        .addComponent(AjtoSzelessegF, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE)))
                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                .addGroup(layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                    .addGroup(layout.createParallelGroup(javax.swing.GroupLayout.Alignment.BASELINE)
                        .addComponent(ajtohosszusaga)
                        .addComponent(ajtoHosszusagF, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE))
                    .addComponent(magassagkep1))
                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                .addComponent(ajtokPanel, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addGap(18, 18, 18)
                .addGroup(layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                    .addGroup(layout.createSequentialGroup()
                        .addGroup(layout.createParallelGroup(javax.swing.GroupLayout.Alignment.BASELINE)
                            .addComponent(AjtoTorlesBTn)
                            .addComponent(szamitasBtn))
                        .addGap(27, 27, 27))
                    .addGroup(javax.swing.GroupLayout.Alignment.TRAILING, layout.createSequentialGroup()
                        .addComponent(rigips)
                        .addGap(18, 18, 18)))
                .addComponent(GipszkartonAnyag, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addContainerGap(202, Short.MAX_VALUE))
        );
    }// </editor-fold>//GEN-END:initComponents

    private void falMFKeyReleased(java.awt.event.KeyEvent evt) {//GEN-FIRST:event_falMFKeyReleased
        //Ha hosszúság mezőbene van adat:
        if(!falHF.getText().equals(""))
        {
            //Módosítjuk a négyzetméter mezőt
            falNegyzetF.setText(String.valueOf(tizedesjegy(Funkciok.SzovegDoublera(falMF.getText().toString().replaceAll(",", ".")) * Funkciok.SzovegDoublera(falHF.getText().toString().replaceAll(",", ".")))));
        }
        else if(!falNegyzetF.getText().equals(""))
        {
            //Módosítjuk a hosszúság mezőt
            falHF.setText(String.valueOf(Funkciok.SzovegDoublera(falNegyzetF.getText().toString().replaceAll(",", ".")) / Funkciok.SzovegDoublera(falMF.getText().toString().replaceAll(",", "."))));
        }
    }//GEN-LAST:event_falMFKeyReleased

    private void falHFKeyReleased(java.awt.event.KeyEvent evt) {//GEN-FIRST:event_falHFKeyReleased
        //Ha magasság mezőbene van adat:
        if(!falMF.getText().equals(""))
        {
            //Módosítjuk a négyzetméter mezőt
            falNegyzetF.setText(String.valueOf(tizedesjegy(Funkciok.SzovegDoublera(falMF.getText().toString().replaceAll(",", ".")) * Funkciok.SzovegDoublera(falHF.getText().toString().replaceAll(",", ".")))));
        }
    }//GEN-LAST:event_falHFKeyReleased

    private void falNegyzetFKeyReleased(java.awt.event.KeyEvent evt) {//GEN-FIRST:event_falNegyzetFKeyReleased
        //Ha magasság mezőbene van adat:
        if(!falMF.getText().equals(""))
        {
            //Módosítjuk a hosszúság mezőt
            falHF.setText(String.valueOf(tizedesjegy(Funkciok.SzovegDoublera(falNegyzetF.getText().toString().replaceAll(",", ".")) / Funkciok.SzovegDoublera(falMF.getText().toString().replaceAll(",", ".")))));
        }
    }//GEN-LAST:event_falNegyzetFKeyReleased

    private void szamitasBtnActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_szamitasBtnActionPerformed

        //ha nincs fal magasság
        if(falMF.getText().equals("") || falNegyzetF.getText().equals("") || falHF.getText().equals("")) {
            FoAblak.InfoPanel("Négyzetméter számításhoz adatok kellenek!");
        }

        else
        {
            falHosszusag = Funkciok.SzovegDoublera(falHF.getText().toString().replaceAll(",", ".")); //fal hosszúság
            falMagassag = Funkciok.SzovegDoublera(falMF.getText().toString().replaceAll(",", ".")); //fal magasság

            rigips.setVisible(true);
            rigips.setText("Válaszfalak – mindkét oldalon "+valaszto2.getSelectedItem()+" réteg Rigips lap burkolat esetén");

            //A megnyomott gomb: Számítás
            if(szamitasBtn.getText().equals("Számítás")) {

                UAprofilHossz = 0;
                UA = 0;
                UWCW = 0;
                CW = 0;
                UAprofilfül = 0;
                beutoek = 0;
                opelcsavar = 0;
                ajtokSzelessege = 0;
                ajtokMagassaga = 0;
                elvedoMeter = 0;
                elvedoSzal = 0;
                Szelvedo = 0;
                kartonCsikNM = 0;
                kartonCsikTabla = 0;
                szivaccsikTekercs = 0;
                szivaccsikMeter = 0;
                Q1 = 0;
                Q2 = 0;
                Q3 = 0;
                Szallag = 0;
                szigetelo = Funkciok.SzovegDoublera(falNegyzetF.getText());
                hulladekVizsgalata(); //megvizsgáljuk a hulladék rászámolást
                TablaMegjelenitt();

                //A tábla nem szerkeszthető
                Blokkolas();
                //Módosítjuk a gombot: Szerkesztés
                szamitasBtn.setText("Szerkesztés");
            }
            //A megnyomott gomb: Szerkesztés
            else
            {
                //Eltüntetjük a válaszfal Táblázatot
                GipszkartonAnyag.setVisible(false);

                //Engedélyezzük a mezőket
                Engedelyezes();

                //Visszaírjuk a gombot: Számítás
                szamitasBtn.setText("Számítás");
            }
        }
    }//GEN-LAST:event_szamitasBtnActionPerformed

    private void ajtokTablazatMouseClicked(java.awt.event.MouseEvent evt) {//GEN-FIRST:event_ajtokTablazatMouseClicked
        //Törlés gomb az ajtókhoz
        AjtoTorlesBTn.setVisible(true);

        //Megvizsgáljuk a kattintást
        ajtokVizsgalata();
    }//GEN-LAST:event_ajtokTablazatMouseClicked

    private void ajtokTablazatMouseReleased(java.awt.event.MouseEvent evt) {//GEN-FIRST:event_ajtokTablazatMouseReleased
        ajtokVizsgalata();
    }//GEN-LAST:event_ajtokTablazatMouseReleased

    private void ajtoMeretekActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_ajtoMeretekActionPerformed

        //Megjelenitjük a hozzáadás gombot, ha van ajtó kiválasztva
        if(!ajtoMeretek.getSelectedItem().equals("Válassz ajtó méretet"))
        {
            if(ajtoMeretek.getSelectedItem().equals("Egyedi méret"))
            {
                ajtoszelessege.setVisible(true);//Egyedi ajtó méret mezők
                ajtohosszusaga.setVisible(true);
                AjtoSzelessegF.setVisible(true);
                ajtoHosszusagF.setVisible(true);
                hosszusagkep1.setVisible(true);
                magassagkep1.setVisible(true);
            }
            else
            {
                ajtoszelessege.setVisible(false);//Egyedi ajtó méret mezők
                ajtohosszusaga.setVisible(false);
                AjtoSzelessegF.setVisible(false);
                ajtoHosszusagF.setVisible(false);
            }
            ajtoHozzaad.setVisible(true);
        }
        else
        {
            ajtoHozzaad.setVisible(false);
        }
    }//GEN-LAST:event_ajtoMeretekActionPerformed

    private void ajtoHozzaadActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_ajtoHozzaadActionPerformed
        //Megjelenítjük az ajtók táblázatát
        ajtokPanel.setVisible(true);

        //Hozzáadjuk a kiválasztott ajtót a táblához
        ajtokhozzaad(ajtoMeretek.getSelectedIndex());
    }//GEN-LAST:event_ajtoHozzaadActionPerformed

    private void AjtoTorlesBTnActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_AjtoTorlesBTnActionPerformed

        //Töröljük a táblázatból az ajtót, az ajtó adatait is töröljük
        DefaultTableModel model2 = (DefaultTableModel) ajtokTablazat.getModel();
        ajtokSzelessege = ajtokSzelessege - Funkciok.SzovegDoublera(ajtokTablazat.getValueAt(ajtokTablazat.getSelectedRow(),0).toString());
        ajtokMagassaga = ajtokMagassaga - Funkciok.SzovegDoublera(ajtokTablazat.getValueAt(ajtokTablazat.getSelectedRow(),1).toString());
        ajtoNegyzetmeter = ajtoNegyzetmeter - Funkciok.SzovegDoublera(ajtokTablazat.getValueAt(ajtokTablazat.getSelectedRow(),2).toString());
        elvedoMeter = elvedoMeter - (Funkciok.SzovegDoublera(ajtokTablazat.getValueAt(ajtokTablazat.getSelectedRow(),1).toString()) * 2);
        elvedoSzal = elvedoMeter / 3;

        plusUW = plusUW - (2 * falMagassag);
        plusCW = plusCW - (2 * falMagassag);
        model2.removeRow(ajtokTablazat.getSelectedRow());

        if(ajtokTablazat.getRowCount() == 0)
        {
            AjtoTorlesBTn.setVisible(false);
            ajtokPanel.setVisible(false);
            ajtoNegyzetmeter = 0;
            AjtoFul = 0;
            beutoek = 0;
            UA = 0;
            UWCW = 0;
            CW = 0;
            plusCWprofilMeter = 0;
            ajtokSzelessege = 0;
            ajtokMagassaga = 0;
            elvedoMeter = 0;
            elvedoSzal = 0;
            Szelvedo = 0;
            kartonCsikNM = 0;
            kartonCsikTabla = 0;
        }
    }//GEN-LAST:event_AjtoTorlesBTnActionPerformed

    public void ajtokhozzaad(int ajtoszam) {
        DefaultTableModel model2 = (DefaultTableModel) ajtokTablazat.getModel();
        switch (ajtoszam)
        {
            case 0:
                break;
                
            case 1:
                ajtoSzelesseg = 0.625;
                ajtoMagassag = 2.1;
                ajtoNegyzetmeter += ajtoSzelesseg * ajtoMagassag;
                model2.addRow(new Object[]{"62.5", "210", tizedesjegy(ajtoSzelesseg * ajtoMagassag), false, true, false, false, false});
                break;
                
            case 2:
                ajtoSzelesseg = 0.75;
                ajtoMagassag = 2.1;
                ajtoNegyzetmeter += ajtoSzelesseg * ajtoMagassag;
                model2.addRow(new Object[]{"75", "210", tizedesjegy(ajtoSzelesseg * ajtoMagassag), false, true, false, false, false});
                break;
                
            case 3:
                ajtoSzelesseg = 0.90;
                ajtoMagassag = 2.1;
                ajtoNegyzetmeter += ajtoSzelesseg * ajtoMagassag;
                model2.addRow(new Object[]{"90", "210", tizedesjegy(ajtoSzelesseg * ajtoMagassag), false, true, false, false, false});
                break;
                
            case 4:
                ajtoSzelesseg = 1;
                ajtoMagassag = 2.1;
                ajtoNegyzetmeter += ajtoSzelesseg * ajtoMagassag;
                model2.addRow(new Object[]{"100", "210", tizedesjegy(ajtoSzelesseg * ajtoMagassag), false, true, false, false, false});
                break;
                
            case 5:
                ajtoSzelesseg = 1.15;
                ajtoMagassag = 2.1;
                ajtoNegyzetmeter += ajtoSzelesseg * ajtoMagassag;
                model2.addRow(new Object[]{"115", "210", tizedesjegy(ajtoSzelesseg * ajtoMagassag), false, true, false, false, false});
                break;
                
            case 6:
                ajtoSzelesseg = 1.25;
                ajtoMagassag = 2.1;
                ajtoNegyzetmeter += ajtoSzelesseg * ajtoMagassag;
                model2.addRow(new Object[]{"125", "210", tizedesjegy(ajtoSzelesseg * ajtoMagassag), false, true, false, false, false});
                break;
                
            case 7:
                ajtoSzelesseg = 1.5;
                ajtoMagassag = 2.1;
                ajtoNegyzetmeter += ajtoSzelesseg * ajtoMagassag;
                model2.addRow(new Object[]{"150", "210", tizedesjegy(ajtoSzelesseg * ajtoMagassag), false, true, false, false, false});
                break;
                
            case 8:
                ajtoSzelesseg = 1.75;
                ajtoMagassag = 2.1;
                ajtoNegyzetmeter += ajtoSzelesseg * ajtoMagassag;
                model2.addRow(new Object[]{"175", "210", tizedesjegy(ajtoSzelesseg * ajtoMagassag), false, true, false, false, false});
                break;
                
            case 9:
                ajtoSzelesseg = 2;
                ajtoMagassag = 2.1;
                ajtoNegyzetmeter += ajtoSzelesseg * ajtoMagassag;
                model2.addRow(new Object[]{"200", "210", tizedesjegy(ajtoSzelesseg * ajtoMagassag), false, true, false, false, false});
                break;   
           case 10:
                ajtoSzelesseg = Funkciok.SzovegDoublera(AjtoSzelessegF.getText().toString()) / 100;
                ajtoMagassag = Funkciok.SzovegDoublera(ajtoHosszusagF.getText().toString()) / 100;
                ajtoNegyzetmeter += ajtoSzelesseg * ajtoMagassag;
                model2.addRow(new Object[]{Funkciok.SzovegDoublera(AjtoSzelessegF.getText().toString()), Funkciok.SzovegDoublera(ajtoHosszusagF.getText().toString()), tizedesjegy(ajtoSzelesseg * ajtoMagassag), false, true, false, false, false});
                break;  
        }
    }
    
    public void TablaMegjelenitt() {       
        //Megjelenítjük a szükséges panelt
        GipszkartonAnyag.setVisible(true);
        
        //Létrehozzuk a táblázatot
        DefaultTableModel model = (DefaultTableModel) ValaszfalTablazat.getModel();
        
        //Üritjük a tábla tartalmát
        for (int i = model.getRowCount() - 1; i >= 0; i--)
        {
            model.removeRow(i);
        }

        ajtovalSzamolas();
        GkTablaSzamitas(); //Kiszámoljuk a táblák számát
        UWprofil(); //Vízszintes UW profil számítás
        CWprofil(); //Függőleges CW profil számítás
        csavarSzamitas();
        gipszSzamitas();
        
        szivaccsikMeter = szivaccsikMeter + (falHosszusag + falMagassag) * 2;
        szivaccsikTekercs = szivaccsikMeter / 90;
        
        Szallag = (Funkciok.SzovegDoublera(falNegyzetF.getText()) * 2) * 3.2;
        
        //Megjelenítjük a kész táblázatot
        model.addRow(new Object[]{"Gipszkarton lap", tizedesjegy(tablaszam) + " tábla", tizedesjegy(tablanegyzet) +  " m2"});
        model.addRow(new Object[]{"Vízszintes UW profil 4M", Math.ceil(tizedesjegy(UwprofilSzal)) + " szál", tizedesjegy(UWprofilHossz) + " m"});
        model.addRow(new Object[]{"Függôleges CW profil " + valasztottCW + " M", Math.floor(CWprofilSzalban) + " szál", CWprofilMeter + " m"});
        
        // Új sorokat adunk hozzá, ha az ajtó mellé UA borda kerül.
        if(UA == 1) {
            model.addRow(new Object[]{"Függôleges UA profil " + valasztottUA + " M", tizedesjegy(UAprofilSzal) + " szál", tizedesjegy(UAprofilHossz) + " m"});
            model.addRow(new Object[]{"UA profil fül", UAprofilfül + " db", "-"});
            model.addRow(new Object[]{"Opel csavar", opelcsavar + " db", "-"});
            model.addRow(new Object[]{"Beütőék", beutoek + " db", "-"});
            
            //Felszámoljuk az élvédőt, ha szabadnyílás van
            if(Szelvedo == 1) {
                model.addRow(new Object[]{"Élvédő 3M", tizedesjegy(elvedoSzal) + " szál", tizedesjegy(elvedoMeter) + " m"});
            }
        }
        
        // Új sorokat adunk hozzá, ha az ajtó mellé UW + CW profil kerül.
        else if(UWCW == 1) {
            model.addRow(new Object[]{"Opel csavar", opelcsavar + " db", "-"});
            
            //Felszámoljuk az élvédőt, ha szabadnyílás van
            if(Szelvedo == 1) {
                model.addRow(new Object[]{"Élvédő 3M", tizedesjegy(elvedoSzal) + " szál", tizedesjegy(elvedoMeter) + " m"});
            }
        }
        
        // Új sorokat adunk hozzá, ha az ajtó mellé CW profil kerül.
        else if(CW == 1) {
            model.addRow(new Object[]{"Opel csavar", opelcsavar + " db", "-"});
            
            //Felszámoljuk az élvédőt, ha szabadnyílás van
            if(Szelvedo == 1)
            {
                model.addRow(new Object[]{"Élvédő 3M", tizedesjegy(elvedoSzal) + " szál", tizedesjegy(elvedoMeter) + " m"});
            }
        }
        
        model.addRow(new Object[]{"Csatlakozó szivacscsík", tizedesjegy(szivaccsikTekercs) + " tekercs", tizedesjegy(szivaccsikMeter) + " m"});
        model.addRow(new Object[]{"25 mm-es gyorsépítô csavar", Math.floor(Csavar25) + " db", tizedesjegy(Csavar25 / 1000) + " doboz"});
        if(Csavar35 != 0) {
            model.addRow(new Object[]{"35 mm-es gyorsépítô csavar", Math.floor(Csavar35) + " db", tizedesjegy(Csavar35 / 1000) + " doboz"});
        }
        model.addRow(new Object[]{"6/40 dübel", tizedesjegy(UWdubel) + " db", tizedesjegy(UWdubel / 100) + " doboz"});
        model.addRow(new Object[]{"Szigetelő", szigetelo + " m2", "-"});
        model.addRow(new Object[]{"Hézegerősítő szallag", tizedesjegy(Szallag) + " m", "-"});
        model.addRow(new Object[]{"Q1 Gipsz", tizedesjegy(Q1) + " kg", "-"});
        model.addRow(new Object[]{"Q2 Gipsz", tizedesjegy(Q2) + " kg", "-"});
        model.addRow(new Object[]{"Q3 Gipsz", tizedesjegy(Q3) + " kg", "-"});
        this.repaint();
        this.revalidate();
    }
    
    public void Blokkolas() {
        falMF.setEnabled(false); //Fal magasság mező
        falHF.setEnabled(false); //Fal hosszúság mező
        falNegyzetF.setEnabled(false); //Fal négyzetmétere
        suritett.setEnabled(false); //Süritett bordázat
        hulladekSzazalek.setEnabled(false); //Hulladék rászámítás
        GKMF.setEnabled(false); //Gipszkarton mérete
        valaszto2.setEnabled(false); //Rétegek száma
        ajtoMeretek.setEnabled(false); //Ajtó méretek
        ajtoHozzaad.setEnabled(false); //Ajtó plusszolás
        ajtokPanel.setVisible(false); //Ajtók Panel
        AjtoTorlesBTn.setVisible(false); //Ajtó törlése
        ajtoszelessege.setVisible(false);//Egyedi ajtó méret mezők
        ajtohosszusaga.setVisible(false);
        AjtoSzelessegF.setVisible(false);
        ajtoHosszusagF.setVisible(false);
    }
    
    public void Engedelyezes() {
        falMF.setEnabled(true); //Fal magasság mező 
        falHF.setEnabled(true); //Fal hosszúság mező
        falNegyzetF.setEnabled(true); //Fal négyzetmétere
        suritett.setEnabled(true); //Süritett bordázat
        hulladekSzazalek.setEnabled(true); //Hulladék rászámítás
        GKMF.setEnabled(true); //Gipszkarton mérete
        valaszto2.setEnabled(true); //Rétegek száma
        ajtoMeretek.setEnabled(true); //Ajtó méretek
        ajtoHozzaad.setEnabled(true); //Ajtó plusszolás
        rigips.setVisible(false); //Felirat
        
        if(ajtokTablazat.getRowCount() != 0)
        {
            ajtokPanel.setVisible(true);
        }
    }
    
    public void GkTablaSzamitas() {
        if(GKMF.getSelectedIndex() == 0) {
            
            //1,2 * 2m-es táblák esetén
            tabla = 1.2 * 2;
            retegekSzama = Funkciok.SzovegSzamma(valaszto2.getSelectedItem().toString());
            
            //Kiszámoljuk, hány db tábla kell két oldali falhoz
            tablaszam = ((Funkciok.SzovegDoublera(falNegyzetF.getText()) * retegekSzama) / tabla * 2) + kartonCsikTabla;//(2 oldalra számítjuk ki)
            hulladekVizsgalata();
        }
        else {
            //1,25 * 2m-es táblák esetén
            tabla = 1.25 * 2;
            retegekSzama = Funkciok.SzovegSzamma(valaszto2.getSelectedItem().toString());
             
            //Kiszámoljuk, hány db tábla kell két oldali falhoz
            tablaszam = ((Funkciok.SzovegDoublera(falNegyzetF.getText()) * retegekSzama) / tabla * 2) + kartonCsikTabla;//(2 oldalra számítjuk ki)
            hulladekVizsgalata();
        }
        
        //Négyzetméterben számoljuk ki, hány m2 gipszkarton kell két oldalra
        tablanegyzet = ((Funkciok.SzovegDoublera(falNegyzetF.getText()) * retegekSzama * 2) + kartonCsikNM)  * hulladekSzazaleka;
        
        //Kivonjuk az ajtókat a gipszkarton falból
        double ajtoMinusz = (ajtoNegyzetmeter * retegekSzama * 2) / tabla; // Gipszkarton táblában adjuk meg az ajtót
        double ajtoMinuszN = ajtoNegyzetmeter * retegekSzama * 2; // Négyzetméterben számolunk az ajtóval
        
        tablaszam = tablaszam - ajtoMinusz; //Tábla anyagszámból kivonjuk az ajtót
        tablanegyzet = tablanegyzet - ajtoMinuszN; //Tábla négyzetméterből kivonjuk az ajtót
    }
    
    public void UWprofil() {
        //Van kiválasztott ajtó
        if(ajtokTablazat.getRowCount() != 0) {
            
            AjtoFul = 0;
            //Végigmegyünk a tábla sorain, és az ajtók füleit hozzáadjuk az UW hosszhoz
            for(int b = 0; b < ajtokTablazat.getRowCount(); b++)
            {
                AjtoFul += 0.2; //végeredmény: Méterben       
            }
            //Méterben:
            UWprofilHossz = ((falHosszusag * 2 ) + (falMagassag * 2) + AjtoFul + plusUW);
            
            //Szálban
            UwprofilSzal = UWprofilHossz / 4;
        }
        else { //Ha nincs kiválasztott ajtó kiírjuk a fal szélességet méterben és szálban
            //Méterben:
            UWprofilHossz = ((falHosszusag * 2 ) + (falMagassag * 2));
            
            //Szálban
            UwprofilSzal = UWprofilHossz / 4;   
        }
        
        //Kiszámojluk a dübelt
        UWdubel = (((falHosszusag * 2) + (falMagassag * 2)) / 0.5) + 8;
    }
    
    public void CWprofil() {
        double kartonSzelesseg = 0;
        
        //Kiválasztjuk a megfelelő profilt
        if(falMagassag <= 2.75 )
        {
            valasztottCW = 2.75;
        }
        else if(falMagassag <= 3.00)
        {
            valasztottCW = 3;
        }
        else if(falMagassag <= 3.50)
        {
            valasztottCW = 3.5;
        }
        else if(falMagassag <= 3.75)
        {
            valasztottCW = 3.75;
        }
        else if(falMagassag <= 4)
        {
            valasztottCW = 4;
        }
        else if(falMagassag <= 4.50)
        {
            valasztottCW = 4.5;
        }
        else if(falMagassag <= 5)
        {
            valasztottCW = 5;
        }
        else if(falMagassag <= 5.25)
        {
            valasztottCW = 5.25;
        }
       
        if(GKMF.getSelectedIndex() == 0)
        {
            //Vizsgáljuk, hogy sűritett vázról van-e szó.
            if(suritett.getSelectedItem().equals("Igen"))
            {
                kartonSzelesseg = 0.4; // sűritésnél 40-el számolunk
            }
            else
            {
                kartonSzelesseg = 0.6; //60al számolunk
            }
        }
        else
        {
            //Vizsgáljuk, hogy sűritett vázról van-e szó.
            if(suritett.getSelectedItem().equals("Igen"))
            {
                kartonSzelesseg = 0.3125; // sűritésnél 31,25-el számolunk
            }
            else
            {
                kartonSzelesseg = 0.625; //62,5el számolunk
            }
        }
        
        double profildb = tizedesjegy(falHosszusag / kartonSzelesseg);
        
        if(ajtokTablazat.getRowCount() != 0) {
            CWprofilMeter = (Math.floor(profildb) + plusCW) * valasztottCW;
            CWprofilSzalban = CWprofilMeter / valasztottCW;
        }
        else {
            
            //logger.info(suritett.getSelectedItem().toString());
            
            CWprofilMeter = Math.floor(profildb) * valasztottCW;
            CWprofilSzalban = CWprofilMeter / valasztottCW;
        }
        
        if(profildb == Math.floor(profildb)) {
            CWprofilSzalban = CWprofilSzalban - 1;
            CWprofilMeter = CWprofilMeter - valasztottCW;
        }
    }
    
    public void UAprofil() {
        //Kiválasztjuk a megfelelő UA bordát
        if(falMagassag <= 3.00)
        {
            valasztottUA = 3; //Ajánlott profilméret: 3;
        }
        else if(falMagassag <= 3.50)
        {
            valasztottUA = 3.5; //Ajánlott profilméret: 3,5;
        }
        else if(falMagassag <= 4)
        {
            valasztottUA = 4; //Ajánlott profilméret: 4;
        }
        else if(falMagassag <= 4.50)
        {
            valasztottUA = 4.5; //Ajánlott profilméret: 4,5;
        }
        else if(falMagassag <= 5)
        {
            valasztottUA = 5; //Ajánlott profilméret: 5;
        }
    }
    
    public void hulladekVizsgalata() {
        //A kiválasztott %-os értékkel számolunk
        if(!hulladekSzazalek.getSelectedItem().equals("Nincs"))
        {
            hulladekSzazaleka = (1 + Funkciok.SzovegDoublera(hulladekSzazalek.getSelectedItem().toString()) / 100);
            //hulladék esetén hozzáadjuk a tábla számához
            tablaszam = tablaszam * hulladekSzazaleka;
        }
        else
        {
            hulladekSzazaleka = 1;
        }
    }

    public void ajtokVizsgalata() {
        if(ajtoNegyzetmeter != 0 && ajtokTablazat.getRowCount() > ajtokTablazat.getSelectedRow()) {
            if(ajtokTablazat.getSelectedColumn() == 3 || ajtokTablazat.getSelectedColumn() == 4 || ajtokTablazat.getSelectedColumn() == 5) {
                ajtokTablazat.getModel().setValueAt(false, ajtokTablazat.getSelectedRow(), 3);
                ajtokTablazat.getModel().setValueAt(false, ajtokTablazat.getSelectedRow(), 4);
                ajtokTablazat.getModel().setValueAt(false, ajtokTablazat.getSelectedRow(), 5);
                ajtokTablazat.getModel().setValueAt(true, ajtokTablazat.getSelectedRow(), ajtokTablazat.getSelectedColumn());
            }
        } 
        
        if(ajtokTablazat.getSelectedColumn() == 7)
        {
            boolean oszlop = Boolean.parseBoolean(ajtokTablazat.getModel().getValueAt(ajtokTablazat.getSelectedRow(), 6).toString());
            if(oszlop == false)
            {
                FoAblak.InfoPanel("Élvédőzéshez körbe kell kartonozni a szabadnyílást!");
                ajtokTablazat.getModel().setValueAt(false, ajtokTablazat.getSelectedRow(), 7);
            }
        }
    }
    
    public void ajtovalSzamolas() {
        plusUW = 0;
        plusCW = 0;
        for(int b = 0; b < ajtokTablazat.getRowCount(); b++)
        {
            boolean ajtoUA = Boolean.valueOf(ajtokTablazat.getValueAt(b, 3).toString());
            boolean ajtoUplusC = Boolean.valueOf(ajtokTablazat.getValueAt(b, 4).toString());
            boolean ajtoCW = Boolean.valueOf(ajtokTablazat.getValueAt(b, 5).toString());
            boolean szabadNyilas = Boolean.valueOf(ajtokTablazat.getValueAt(b, 6).toString());
            boolean elvedo =  Boolean.valueOf(ajtokTablazat.getValueAt(b, 7).toString());

            if(ajtoUplusC == true) {
                //Az ajtó mellé UW + CW profil kerül, az UW hosszát hozzáadjuk , UW hosszhoz és szorozzuk 2 ( oldallal )
                //Az ajtó mellé CW profil is kerül, A CW hosszát hozzáadjuk , CW hosszhoz és szorozzuk 2 ( oldalallal )
                //A profilokba szigetelő anyag is kerül, amit hozzáadunk a szigetelőhöz.
                plusUW = plusUW + (falMagassag * 2);
                plusCW = plusCW + 2;
                opelcsavar = opelcsavar + 32; //Opel: alja, teteje , összecsavarozni * 2 * 2
                UWCW = 1;
                szigetelo = szigetelo + (falMagassag * 2 * 0.075);
            }
            else if(ajtoUA == true) {
                //Az ajtó mellé UA borda kerül , sorokat adunk a főtábla soraihoz
                //Kiválasztjuk a megfelelő UA borda magasságot
                UAprofil();
                  
                //Méterben:
                UAprofilHossz = UAprofilHossz + (falMagassag * 2);
            
                //Szálban
                UAprofilSzal = UAprofilHossz / valasztottUA;
                
                //UA profil fül + opelcsavar
                UAprofilfül = UAprofilfül + 4;
                opelcsavar = opelcsavar + 22;
                
                //UA profilhoz beütőék
                beutoek = beutoek + 8;
                UA = 1;
            }
            
            else if(ajtoCW == true) {
                //Az ajtó mellé CW profil kerül, A CW hosszát hozzáadjuk , CW hosszhoz és szorozzuk 2 ( oldalallal )r
                plusCW = plusCW + 2;
                opelcsavar = opelcsavar + 18;
                CW = 1;
            }
            if(szabadNyilas == true)
            {
                //Szabadnyílás körbe kartonozása
                ajtokSzelessege = ajtokSzelessege + Funkciok.SzovegDoublera(ajtokTablazat.getValueAt(b, 0).toString());
                ajtokMagassaga = ajtokMagassaga + Funkciok.SzovegDoublera(ajtokTablazat.getValueAt(b, 1).toString());
            
                kartonCsikNM = (((ajtokSzelessege + (ajtokMagassaga * 2)) / 100 ) * 0.15) * hulladekSzazaleka;
            
                if(GKMF.getSelectedIndex() == 0)
                {
                    kartonCsikTabla = kartonCsikNM / 2.4;
                }
                else
                {
                    kartonCsikTabla = kartonCsikNM / 2.5;
                }     
            }
            if(elvedo == true)
            { 
                elvedoMeter = elvedoMeter + ((ajtokMagassaga * 4)+ ajtokSzelessege) / 100;
                elvedoSzal = elvedoMeter / 3;
                Szelvedo = 1;
            }
        }
        
    }
    
    public double tizedesjegy(double szam) {
        
        double visszater = szam;
        String szamAlakitt = String.valueOf(szam);
        if(szamAlakitt.indexOf(".") != -1)
        {
            int utolsoKarakter = 0;
            if((szamAlakitt.length() - szamAlakitt.indexOf(".")) > 4) {
                utolsoKarakter = szamAlakitt.indexOf(".")+4;
            }
            else
            {
                utolsoKarakter = szamAlakitt.length();
            }
            szamAlakitt = szamAlakitt.substring(0,szamAlakitt.indexOf(".")) + szamAlakitt.substring(szamAlakitt.indexOf("."),utolsoKarakter);
            visszater = Funkciok.SzovegDoublera(szamAlakitt);
            
        }
        return visszater;
    }
    
    public void csavarSzamitas() {
        
        if(retegekSzama == 1)
        {
            Csavar25 = tablaszam * 27 * hulladekSzazaleka; //kiszámoljuk a táblaához szükséges 25ös csavart
            Csavar35 = 0;
        }
        else
        {
            Csavar25 = tablaszam * 13 * hulladekSzazaleka; //kiszámoljuk a táblaához szükséges 25ös csavart
            Csavar35 = tablaszam * 27 * hulladekSzazaleka; //kiszámoljuk a táblaához szükséges 25ös csavart
        }
    }
    
    public void gipszSzamitas()
    {
        Q1 = tablanegyzet * 0.6; //Falra szükséges gipsz KG-ban
        Q2 = tablanegyzet * 0.2; //Falra szükséges gipsz KG-ban
        Q3 = tablanegyzet * 0.2; //Falra szükséges gipsz KG-ban
    }
    // Variables declaration - do not modify//GEN-BEGIN:variables
    private javax.swing.JTextField AjtoSzelessegF;
    private javax.swing.JButton AjtoTorlesBTn;
    private javax.swing.JLabel GKM;
    private javax.swing.JComboBox GKMF;
    private javax.swing.JPanel GipszkartonAnyag;
    private javax.swing.JTable ValaszfalTablazat;
    private javax.swing.JTextField ajtoHosszusagF;
    private javax.swing.JButton ajtoHozzaad;
    private javax.swing.JComboBox ajtoMeretek;
    private javax.swing.JLabel ajtohosszusaga;
    private javax.swing.JPanel ajtokPanel;
    private javax.swing.JTable ajtokTablazat;
    private javax.swing.JLabel ajtoszelessege;
    private javax.swing.JLabel falH;
    public javax.swing.JTextField falHF;
    private javax.swing.JLabel falM;
    private javax.swing.JTextField falMF;
    private javax.swing.JLabel falNegyzet;
    private javax.swing.JTextField falNegyzetF;
    private javax.swing.JLabel hosszusagkep;
    private javax.swing.JLabel hosszusagkep1;
    private javax.swing.JComboBox hulladekSzazalek;
    private javax.swing.JLabel jLabel1;
    private javax.swing.JLabel jLabel2;
    private javax.swing.JLabel jLabel3;
    private javax.swing.JLabel jLabel4;
    private javax.swing.JLabel jLabel5;
    private javax.swing.JLabel jLabel6;
    private javax.swing.JLabel jLabel7;
    private javax.swing.JLabel jLabel8;
    private javax.swing.JLabel jLabel9;
    private javax.swing.JScrollPane jScrollPane1;
    private javax.swing.JScrollPane jScrollPane2;
    private javax.swing.JSeparator jSeparator2;
    private javax.swing.JSeparator jSeparator3;
    private javax.swing.JSeparator jSeparator4;
    private javax.swing.JSeparator jSeparator5;
    private javax.swing.JLabel magassagkep;
    private javax.swing.JLabel magassagkep1;
    private javax.swing.JLabel retegek;
    private javax.swing.JLabel rigips;
    private javax.swing.JLabel rtgSzam;
    private javax.swing.JComboBox suritett;
    private javax.swing.JLabel suritettB;
    private javax.swing.JLabel suritettborda;
    private javax.swing.JButton szamitasBtn;
    private javax.swing.JComboBox valaszto2;
    // End of variables declaration//GEN-END:variables
}
