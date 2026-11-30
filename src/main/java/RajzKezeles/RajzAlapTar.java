package RajzKezeles;

import FoSzal.Funkciok;
import FoSzal.KezeloFelulet;
import java.util.logging.Logger;
import java.util.logging.Level;
import java.util.logging.FileHandler;
import java.util.logging.SimpleFormatter;
import java.io.IOException;

import java.beans.PropertyVetoException;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.GridLayout;
import java.awt.Insets;
import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JSeparator;
import javax.swing.ScrollPaneConstants;
import javax.swing.JButton;
import javax.swing.SwingConstants;
import java.util.Vector;
import javax.swing.ImageIcon;
import javax.swing.border.Border;
import javax.swing.plaf.basic.BasicInternalFrameUI;

public class RajzAlapTar extends javax.swing.JInternalFrame {
    private static final Logger logger = Logger.getLogger(RajzAlapTar.class.getName());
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
    Tervezo AlAblak;
    Vector columnNames = new Vector();
    private final javax.swing.JSlider hatterEcsetMeretCsuszka = new javax.swing.JSlider(javax.swing.SwingConstants.VERTICAL, 1, 120, 18);
    private final javax.swing.JTextField hatterEcsetMeretErtek = new javax.swing.JTextField("18 px");
    private boolean hatterEcsetMeretUiFrissites = false;
    
    public RajzAlapTar(KezeloFelulet foAblak, Tervezo kisAblak) {
        FoAblak = foAblak;
        AlAblak = kisAblak;
        
        columnNames.add("Ssz");
        columnNames.add("Tétel megnevezés");
        columnNames.add("Mennyiség");
        columnNames.add("Szín");
        columnNames.add("Mutat");
        initComponents();
        Indito();
        
        this.setLocation(200, 100);
    }
    
    public void Beill() {
        EredetiBorder = KezeloFelulet.mdIFrameKeretEltuntetTabhoz(this);
        
        //Termekek.remove(titlePane); 
        //Termekek.setBorder(eredeti);
        //Termekek.add(titlePane);
        if(FoAblak.ValtoAblak.getTabCount() == 0) {
            FoAblak.ValtoAblak.show();
        }
        FoAblak.ValtoAblak.addTab(this.getTitle(), this);
        FoAblak.ValtoAblak.setSelectedIndex(FoAblak.ValtoAblak.getTabCount()-1);
        FoAblak.repaint();
    }
    
    public void Indito() {
        setFrameIcon(new javax.swing.ImageIcon(getClass().getResource("/Kepek/ajtok.png")));
        // Beill();
        // Kivalas();
        updateStatus("Kész. Válassz műveletet az eszköztárból.");
    }

    @SuppressWarnings("unchecked")
    // <editor-fold defaultstate="collapsed" desc="Generated Code">//GEN-BEGIN:initComponents
    private void initComponents() {

        Gk = new javax.swing.ButtonGroup();
        Gk1 = new javax.swing.ButtonGroup();
        FajlKivalasztas = new javax.swing.JFileChooser();
        HosszMerBTN = new javax.swing.JButton();
        btnMeretvonal = new javax.swing.JButton();
        FeluletMerBTN = new javax.swing.JButton();
        KicsinyitesPanel = new javax.swing.JPanel();
        jButton1 = new javax.swing.JButton();
        nagyito = new javax.swing.JSlider();
        nagyitas_ertek = new javax.swing.JTextField();
        Minusz = new javax.swing.JButton();
        btnKijeloles = new javax.swing.JButton();
        btnEgyenes = new javax.swing.JButton();
        btnEgyenesMagassaggal = new javax.swing.JButton();
        btnInfoJel = new javax.swing.JButton();
        btnFigyelmeztetesJel = new javax.swing.JButton();
        btnSegedvonal = new javax.swing.JButton();
        btnKapcsolatVonal = new javax.swing.JButton();
        btnNyomvonalTerv = new javax.swing.JButton();
        btnHelyiseg = new javax.swing.JButton();
        btnHelyisegPlus = new javax.swing.JButton();
        btnElemMozgat = new javax.swing.JButton();
        btnFalTukroz = new javax.swing.JButton();
        btnFalVonalElrejt = new javax.swing.JButton();
        btnFit = new javax.swing.JButton();
        btnOneToOne = new javax.swing.JButton();
        btnVarazsTorles = new javax.swing.JButton();
        btnVisszavon = new javax.swing.JButton();
        btnPdfExport = new javax.swing.JButton();
        btnHatterKep = new javax.swing.JButton();
        btnHatterVonal = new javax.swing.JButton();
        btnHatterTeglalap = new javax.swing.JButton();
        btnHatterKor = new javax.swing.JButton();
        btnHatterSzoveg = new javax.swing.JButton();
        btnHatterTorles = new javax.swing.JButton();
        btnHatterEcset = new javax.swing.JButton();
        btnHatterRadir = new javax.swing.JButton();
        btnHatterMozgat = new javax.swing.JButton();
        gyorsMuveletPanel = new javax.swing.JPanel();
        nezetPanel = new javax.swing.JPanel();
        modPanel = new javax.swing.JPanel();
        pontossagPanel = new javax.swing.JPanel();
        chkRacs = new javax.swing.JCheckBox();
        chkSnapVegpont = new javax.swing.JCheckBox();

        FajlKivalasztas.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                FajlKivalasztasActionPerformed(evt);
            }
        });

        setClosable(true);
        setIconifiable(true);
        setMaximizable(true);
        setResizable(true);
        setTitle("Táblázat");
        setAlignmentX(100.0F);
        setAlignmentY(100.0F);
        setName("RajzAlapTar"); // NOI18N

        gyorsMuveletPanel.setLayout(new FlowLayout(FlowLayout.LEFT, 6, 6));

        jButton1.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                jButton1ActionPerformed(evt);
            }
        });

        Minusz.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                MinuszActionPerformed(evt);
            }
        });

        btnVarazsTorles.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                btnVarazsTorlesActionPerformed(evt);
            }
        });

        btnVisszavon.addActionListener(evt -> btnVisszavonActionPerformed(evt));

        btnHatterKep.addActionListener(evt -> btnHatterKepActionPerformed(evt));
        btnHatterVonal.addActionListener(evt -> btnHatterVonalActionPerformed(evt));
        btnHatterTeglalap.addActionListener(evt -> btnHatterTeglalapActionPerformed(evt));
        btnHatterKor.addActionListener(evt -> btnHatterKorActionPerformed(evt));
        btnHatterSzoveg.addActionListener(evt -> btnHatterSzovegActionPerformed(evt));
        btnHatterTorles.addActionListener(evt -> btnHatterTorlesActionPerformed(evt));
        btnHatterEcset.addActionListener(evt -> btnHatterEcsetActionPerformed(evt));
        btnHatterRadir.addActionListener(evt -> btnHatterRadirActionPerformed(evt));
        btnHatterMozgat.addActionListener(evt -> btnHatterMozgatActionPerformed(evt));

        nagyito.setMaximum(200);
        nagyito.setMinimum(10);
        nagyito.setValue(100);
        nagyito.addChangeListener(new javax.swing.event.ChangeListener() {
            public void stateChanged(javax.swing.event.ChangeEvent evt) {
                nagyitoStateChanged(evt);
            }
        });

        nagyitas_ertek.setText("100%");
        nagyitas_ertek.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                nagyitas_ertekActionPerformed(evt);
            }
        });

        btnFit.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                btnFitActionPerformed(evt);
            }
        });

        btnOneToOne.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                btnOneToOneActionPerformed(evt);
            }
        });

        KicsinyitesPanel.setLayout(new GridLayout(0, 1, 0, 4));

        HosszMerBTN.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                HosszMerBTNActionPerformed(evt);
            }
        });

        FeluletMerBTN.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                FeluletMerBTNActionPerformed(evt);
            }
        });

        btnKijeloles.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                btnKijelolesActionPerformed(evt);
            }
        });

        btnEgyenes.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                btnEgyenesActionPerformed(evt);
            }
        });

        btnEgyenesMagassaggal.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                btnEgyenesMagassaggalActionPerformed(evt);
            }
        });

        btnInfoJel.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                btnInfoJelActionPerformed(evt);
            }
        });

        btnFigyelmeztetesJel.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                btnFigyelmeztetesJelActionPerformed(evt);
            }
        });

        modPanel.setLayout(new GridLayout(0, 1, 0, 4));

        chkRacs.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                chkRacsActionPerformed(evt);
            }
        });
        chkSnapVegpont.setEnabled(false);
        chkSnapVegpont.setToolTipText("Végpont-illesztés (hamarosan)");

        epitBalSavFelulet();

        getAccessibleContext().setAccessibleName("RajzOlvasoTabla");

        pack();
    }// </editor-fold>//GEN-END:initComponents

    private static final int BAL_IKON_MAX_SZEL = 42;

    private static JLabel savCimke(String szoveg, Color szin) {
        JLabel l = new JLabel(szoveg);
        l.setForeground(szin);
        l.setFont(l.getFont().deriveFont(Font.BOLD, 10f));
        l.setAlignmentX(Component.CENTER_ALIGNMENT);
        return l;
    }

    private static void ikonEszkozGomb(javax.swing.JButton b, javax.swing.Icon ikon, String toolTip) {
        b.setIcon(ikon);
        b.setText("");
        b.setToolTipText(toolTip);
        b.setMargin(new Insets(4, 4, 4, 4));
        b.setHorizontalAlignment(SwingConstants.CENTER);
        b.setVerticalAlignment(SwingConstants.CENTER);
        b.setFocusPainted(false);
        Dimension d = new Dimension(BAL_IKON_MAX_SZEL, 34);
        b.setPreferredSize(d);
        b.setMaximumSize(new Dimension(BAL_IKON_MAX_SZEL + 4, 36));
        b.setMinimumSize(new Dimension(36, 30));
        b.setAlignmentX(Component.CENTER_ALIGNMENT);
    }

    /** Keskeny, függőleges Photoshop-szerű eszközsáv felépítése. */
    private void epitBalSavFelulet() {
        final Color hatter = new Color(0x2d2d2d);
        final Color cim = new Color(0xb0b0b0);

        ikonEszkozGomb(jButton1, RajzBalSavIkonFactory.meretarany(),
                "Méretarány beállítása / újraállítása — jelölj ki egy ismert hosszúságú szakaszt.");
        ikonEszkozGomb(Minusz, RajzBalSavIkonFactory.torles(),
                "Törlés — kattints a törölni kívánt rajzelemre.");
        ikonEszkozGomb(btnVarazsTorles, RajzBalSavIkonFactory.varazsPalca(),
                "Varázs törlés — egy kattintással eltávolítja az elemet megerősítés nélkül.");

        ikonEszkozGomb(btnKijeloles, RajzBalSavIkonFactory.kijeloles(),
                "Kijelölés — meglévő elem kiválasztása a rajzon.");
        ikonEszkozGomb(HosszMerBTN, RajzBalSavIkonFactory.hosszMer(),
                "Hossz mérés — szakasz hossza (kétlépéses).");
        btnMeretvonal.addActionListener(evt -> btnMeretvonalActionPerformed(evt));
        ikonEszkozGomb(btnMeretvonal, RajzBalSavIkonFactory.meretvonal(),
                "Méretvonal — jelöld ki a szakaszt, majd toldd oldalra; középen megjelenik a méret.");
        ikonEszkozGomb(FeluletMerBTN, RajzBalSavIkonFactory.feluletMer(),
                "Felület mérés — téglalap alakú nm; nem mentődik rajzelemként.");
        ikonEszkozGomb(btnEgyenes, RajzBalSavIkonFactory.egyenes(),
                "Egyenes szakasz rajzolása.");
        ikonEszkozGomb(btnEgyenesMagassaggal, RajzBalSavIkonFactory.egyenesMagassaggal(),
                "Egyenes magassággal — fal felület (eszköztár: beltéri magasság).");
        ikonEszkozGomb(btnInfoJel, RajzBalSavIkonFactory.infoJel(),
                "Infó jelölő — szöveges megjegyzés a rajzon.");
        ikonEszkozGomb(btnFigyelmeztetesJel, RajzBalSavIkonFactory.figyelmeztetesJel(),
                "Figyelmeztetés jelölő — kiemelt üzenet.");
        btnSegedvonal.addActionListener(evt -> btnSegedvonalActionPerformed(evt));
        ikonEszkozGomb(btnSegedvonal, RajzBalSavIkonFactory.segedvonal(),
                "Segédvonal — két kattintással szaggatott vonal (ikonok ehhez igazodhatnak).");
        btnKapcsolatVonal.addActionListener(evt -> btnKapcsolatVonalActionPerformed(evt));
        ikonEszkozGomb(btnKapcsolatVonal, RajzBalSavIkonFactory.kapcsolatVonal(),
                "Kapcsolat (szaggatott görbe): 1) kapcsoló pont, 2) lámpa pont, 3) görbület — kattintással mentés.");
        btnNyomvonalTerv.addActionListener(evt -> btnNyomvonalTervActionPerformed(evt));
        ikonEszkozGomb(btnNyomvonalTerv, RajzBalSavIkonFactory.nyomvonalTerv(),
                "Nyomvonal csoportok — összerakás, több kábel, előnézet, alkalmazás a rajzra.");
        btnHelyiseg.addActionListener(evt -> {
            if (AlAblak != null) {
                AlAblak.inditHelyisegRajzot();
            }
        });
        ikonEszkozGomb(btnHelyiseg, RajzBalSavIkonFactory.helyisegTeglalap(),
                "Helyiség — először háztartási + lakáselosztó, utána kötődoboz falra kattintva. Falak belső oldalról (B/J).");
        btnHelyisegPlus.addActionListener(evt -> {
            if (AlAblak != null) {
                AlAblak.inditHelyisegKiegeszitest();
            }
        });
        ikonEszkozGomb(btnHelyisegPlus, RajzBalSavIkonFactory.helyisegPlus(),
                "Helyiség plusz terület — a kijelölt szoba külső körvonala bővül.");
        btnElemMozgat.addActionListener(evt -> btnElemMozgatActionPerformed(evt));
        ikonEszkozGomb(btnElemMozgat, RajzBalSavIkonFactory.hatterMozgatIk(),
                "Elem mozgatás — ikon, jelölő, szöveg és háttér elem (alaprajz és falnézet).");
        btnFalTukroz.addActionListener(evt -> btnFalTukrozActionPerformed(evt));
        ikonEszkozGomb(btnFalTukroz, RajzBalSavIkonFactory.tukrozFal(),
                "Fal tükrözése — alaprajz és nyitott falnézet együtt (fa / rajz / falnézet).");
        btnFalVonalElrejt.addActionListener(evt -> btnFalVonalElrejtActionPerformed(evt));
        ikonEszkozGomb(btnFalVonalElrejt, RajzBalSavIkonFactory.falVonalElrejt(),
                "Falvonal elrejtése — kijelölt Egyenes vonal (ikonok maradnak).");

        ikonEszkozGomb(btnFit, RajzBalSavIkonFactory.kephezIgazit(),
                "Képhez igazítás — a teljes rajz látszódjon a nézetben.");
        ikonEszkozGomb(btnOneToOne, RajzBalSavIkonFactory.egyAzEgyben(),
                "1:1 nézet — 100% nagyítás.");

        nagyito.setOrientation(javax.swing.JSlider.VERTICAL);
        nagyito.setPaintTicks(false);
        nagyito.setPaintLabels(false);
        nagyito.setToolTipText("Nagyítás csúszka (%)");
        nagyito.setAlignmentX(Component.CENTER_ALIGNMENT);
        nagyito.setMaximumSize(new Dimension(36, 130));
        nagyito.setPreferredSize(new Dimension(32, 110));

        nagyitas_ertek.setMaximumSize(new Dimension(BAL_IKON_MAX_SZEL, 24));
        nagyitas_ertek.setPreferredSize(new Dimension(BAL_IKON_MAX_SZEL - 2, 22));
        nagyitas_ertek.setHorizontalAlignment(javax.swing.JTextField.CENTER);
        nagyitas_ertek.setToolTipText("Nagyítás százalék — gépelés után Enter");
        nagyitas_ertek.setAlignmentX(Component.CENTER_ALIGNMENT);

        hatterEcsetMeretCsuszka.setPaintTicks(false);
        hatterEcsetMeretCsuszka.setPaintLabels(false);
        hatterEcsetMeretCsuszka.setOpaque(false);
        hatterEcsetMeretCsuszka.setToolTipText("Ecset/radír méret (px)");
        hatterEcsetMeretCsuszka.setAlignmentX(Component.CENTER_ALIGNMENT);
        hatterEcsetMeretCsuszka.setMaximumSize(new Dimension(36, 84));
        hatterEcsetMeretCsuszka.setPreferredSize(new Dimension(32, 74));
        hatterEcsetMeretCsuszka.addChangeListener(evt -> hatterEcsetMeretStateChanged());

        hatterEcsetMeretErtek.setMaximumSize(new Dimension(BAL_IKON_MAX_SZEL, 24));
        hatterEcsetMeretErtek.setPreferredSize(new Dimension(BAL_IKON_MAX_SZEL - 2, 22));
        hatterEcsetMeretErtek.setHorizontalAlignment(javax.swing.JTextField.CENTER);
        hatterEcsetMeretErtek.setToolTipText("Ecset/radír méret pixelben — Enter");
        hatterEcsetMeretErtek.setAlignmentX(Component.CENTER_ALIGNMENT);
        hatterEcsetMeretErtek.addActionListener(evt -> hatterEcsetMeretErtekActionPerformed());
        frissitHatterEcsetMeretUi();

        chkRacs.setIcon(RajzBalSavIkonFactory.racs(false));
        chkRacs.setSelectedIcon(RajzBalSavIkonFactory.racs(true));
        chkRacs.setText("");
        chkRacs.setOpaque(false);
        chkRacs.setToolTipText("Rács megjelenítése");
        chkRacs.setAlignmentX(Component.CENTER_ALIGNMENT);

        chkSnapVegpont.setText("");
        chkSnapVegpont.setOpaque(false);
        chkSnapVegpont.setAlignmentX(Component.CENTER_ALIGNMENT);

        JPanel sav = new JPanel();
        sav.setLayout(new BoxLayout(sav, BoxLayout.Y_AXIS));
        sav.setBackground(hatter);
        sav.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(0, 0, 0, 1, new Color(0x1a1a1a)),
                BorderFactory.createEmptyBorder(6, 4, 6, 4)));

        sav.add(savCimke("Gyors", cim));
        sav.add(Box.createVerticalStrut(4));
        sav.add(jButton1);
        sav.add(Box.createVerticalStrut(4));
        JButton ajanlatGomb = new JButton("<html><center>Kalkuláció<br>a rajzból</center></html>");
        ajanlatGomb.setToolTipText("Kalkuláció a rajzból — a mappák helyiségek, az eszközök tételek.");
        ajanlatGomb.setMargin(new Insets(2, 2, 2, 2));
        ajanlatGomb.setFont(ajanlatGomb.getFont().deriveFont(Font.PLAIN, 9f));
        ajanlatGomb.setFocusPainted(false);
        ajanlatGomb.setAlignmentX(Component.CENTER_ALIGNMENT);
        Dimension ajanlatMeret = new Dimension(BAL_IKON_MAX_SZEL + 4, 48);
        ajanlatGomb.setPreferredSize(ajanlatMeret);
        ajanlatGomb.setMaximumSize(ajanlatMeret);
        ajanlatGomb.setMinimumSize(new Dimension(36, 40));
        ajanlatGomb.addActionListener(evt -> {
            if (AlAblak != null) {
                AlAblak.ajanlatARajzbol();
            }
        });
        sav.add(ajanlatGomb);
        sav.add(Box.createVerticalStrut(4));
        sav.add(Minusz);
        sav.add(Box.createVerticalStrut(4));
        sav.add(btnVarazsTorles);
        sav.add(Box.createVerticalStrut(4));
        ikonEszkozGomb(btnVisszavon, RajzBalSavIkonFactory.visszavonIk(),
                "Visszavonás (Ctrl+Z) — legfeljebb az utolsó 3 háttér lépés (ecset, radír, mozgatás)");
        sav.add(btnVisszavon);
        sav.add(Box.createVerticalStrut(4));
        btnPdfExport.addActionListener(evt -> btnPdfExportActionPerformed(evt));
        ikonEszkozGomb(btnPdfExport, RajzBalSavIkonFactory.pdfExport(),
                "PDF export — alaprajz és kapcsolt falnézet oldalak.");
        sav.add(btnPdfExport);
        sav.add(Box.createVerticalStrut(6));
        sav.add(new JSeparator());
        sav.add(Box.createVerticalStrut(6));

        sav.add(savCimke("Háttér", cim));
        sav.add(Box.createVerticalStrut(4));
        ikonEszkozGomb(btnHatterKep, RajzBalSavIkonFactory.hatterAlapKep(),
                "Háttérkép — a megnyitott rajzfájl képe; kattintásra újratölti a fájlból.");
        ikonEszkozGomb(btnHatterEcset, RajzBalSavIkonFactory.hatterEcsetIk(),
                "Háttér ecset — rajzolj a háttérképre (PNG átlátszóság megmarad); válaszd a fában: Háttérkép.");
        ikonEszkozGomb(btnHatterRadir, RajzBalSavIkonFactory.hatterRadirIk(),
                "Háttér radír — töröl / lyukasít a háttérképen (átlátszó részek); válaszd a fában: Háttérkép.");
        ikonEszkozGomb(btnHatterVonal, RajzBalSavIkonFactory.hatterVonalIk(),
                "Háttér vonal — két kattintás (előbb válaszd a fában: Háttérkép)");
        ikonEszkozGomb(btnHatterTeglalap, RajzBalSavIkonFactory.hatterTeglIk(),
                "Háttér téglalap — két sarok");
        ikonEszkozGomb(btnHatterKor, RajzBalSavIkonFactory.hatterKorIk(),
                "Háttér kör / ellipszis — befoglaló téglalap");
        ikonEszkozGomb(btnHatterSzoveg, RajzBalSavIkonFactory.hatterSzovegIk(),
                "Szöveg — kattintás + begépelés, majd azonnali pozicionálás");
        ikonEszkozGomb(btnHatterMozgat, RajzBalSavIkonFactory.hatterMozgatIk(),
                "Háttér elem mozgatás — húzd a vonalat, alakzatot vagy szöveget; válaszd a fában: Háttérkép.");
        ikonEszkozGomb(btnHatterTorles, RajzBalSavIkonFactory.hatterTorlesIk(),
                "Háttér törlés — egy háttér elemre kattintva");
        sav.add(btnHatterKep);
        sav.add(Box.createVerticalStrut(4));
        sav.add(btnHatterEcset);
        sav.add(Box.createVerticalStrut(4));
        sav.add(btnHatterRadir);
        sav.add(Box.createVerticalStrut(4));
        sav.add(savCimke("Ecset px", cim));
        sav.add(Box.createVerticalStrut(2));
        sav.add(hatterEcsetMeretCsuszka);
        sav.add(Box.createVerticalStrut(2));
        sav.add(hatterEcsetMeretErtek);
        sav.add(Box.createVerticalStrut(4));
        sav.add(btnHatterVonal);
        sav.add(Box.createVerticalStrut(4));
        sav.add(btnHatterTeglalap);
        sav.add(Box.createVerticalStrut(4));
        sav.add(btnHatterKor);
        sav.add(Box.createVerticalStrut(4));
        sav.add(btnHatterSzoveg);
        sav.add(Box.createVerticalStrut(4));
        sav.add(btnHatterMozgat);
        sav.add(Box.createVerticalStrut(4));
        sav.add(btnHatterTorles);
        sav.add(Box.createVerticalStrut(6));
        sav.add(new JSeparator());
        sav.add(Box.createVerticalStrut(6));

        sav.add(savCimke("Nézet", cim));
        sav.add(Box.createVerticalStrut(4));
        JLabel nagyMini = new JLabel(RajzBalSavIkonFactory.nagyitasCsuszka());
        nagyMini.setAlignmentX(Component.CENTER_ALIGNMENT);
        nagyMini.setToolTipText("Nagyítás");
        sav.add(nagyMini);
        sav.add(nagyito);
        sav.add(Box.createVerticalStrut(2));
        sav.add(nagyitas_ertek);
        sav.add(Box.createVerticalStrut(6));
        sav.add(btnFit);
        sav.add(Box.createVerticalStrut(4));
        sav.add(btnOneToOne);
        sav.add(Box.createVerticalStrut(6));
        sav.add(new JSeparator());
        sav.add(Box.createVerticalStrut(6));

        sav.add(savCimke("Módok", cim));
        sav.add(Box.createVerticalStrut(4));
        sav.add(btnKijeloles);
        sav.add(Box.createVerticalStrut(4));
        sav.add(HosszMerBTN);
        sav.add(Box.createVerticalStrut(4));
        sav.add(btnMeretvonal);
        sav.add(Box.createVerticalStrut(4));
        sav.add(FeluletMerBTN);
        sav.add(Box.createVerticalStrut(4));
        sav.add(btnEgyenes);
        sav.add(Box.createVerticalStrut(4));
        sav.add(btnEgyenesMagassaggal);
        sav.add(Box.createVerticalStrut(4));
        sav.add(btnInfoJel);
        sav.add(Box.createVerticalStrut(4));
        sav.add(btnFigyelmeztetesJel);
        sav.add(Box.createVerticalStrut(4));
        sav.add(btnSegedvonal);
        sav.add(Box.createVerticalStrut(4));
        sav.add(btnKapcsolatVonal);
        sav.add(Box.createVerticalStrut(4));
        sav.add(btnNyomvonalTerv);
        sav.add(Box.createVerticalStrut(4));
        sav.add(btnHelyiseg);
        sav.add(Box.createVerticalStrut(4));
        sav.add(btnHelyisegPlus);
        sav.add(Box.createVerticalStrut(4));
        sav.add(btnElemMozgat);
        sav.add(Box.createVerticalStrut(4));
        sav.add(btnFalTukroz);
        sav.add(Box.createVerticalStrut(4));
        sav.add(btnFalVonalElrejt);
        sav.add(Box.createVerticalStrut(6));
        sav.add(new JSeparator());
        sav.add(Box.createVerticalStrut(6));

        sav.add(savCimke("Pontosság", cim));
        sav.add(Box.createVerticalStrut(4));
        sav.add(chkRacs);
        sav.add(Box.createVerticalStrut(4));
        sav.add(chkSnapVegpont);

        sav.add(Box.createVerticalGlue());

        JScrollPane gorgeto = new JScrollPane(sav,
                ScrollPaneConstants.VERTICAL_SCROLLBAR_AS_NEEDED,
                ScrollPaneConstants.HORIZONTAL_SCROLLBAR_NEVER);
        gorgeto.setBorder(BorderFactory.createEmptyBorder());
        gorgeto.getViewport().setBackground(hatter);
        gorgeto.setPreferredSize(new Dimension(56, 420));
        gorgeto.setMinimumSize(new Dimension(52, 160));

        getContentPane().removeAll();
        getContentPane().setLayout(new BorderLayout());
        getContentPane().setBackground(hatter);
        getContentPane().add(gorgeto, BorderLayout.CENTER);
        frissitVisszavonGombAllapot();
    }

    
    private void FajlKivalasztasActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_FajlKivalasztasActionPerformed
        
    }//GEN-LAST:event_FajlKivalasztasActionPerformed

    private void jButton1ActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_jButton1ActionPerformed
        if (AlAblak != null && AlAblak.vanBeallitottMeretarany()) {
            int valasz = JOptionPane.showConfirmDialog(
                    this,
                    "Már van beállított méretarány.\nBiztosan átállítod?",
                    "Méretarány újraállítása",
                    JOptionPane.YES_NO_OPTION,
                    JOptionPane.WARNING_MESSAGE
            );
            if (valasz != JOptionPane.YES_OPTION) {
                return;
            }
        }
        setRajzMod(0, "Méretarány beállítás: jelölj ki egy ismert szakaszt.");
    }//GEN-LAST:event_jButton1ActionPerformed

    private void nagyitoStateChanged(javax.swing.event.ChangeEvent evt) {//GEN-FIRST:event_nagyitoStateChanged
        alkalmazNagyitas(nagyito.getValue(), true);
    }//GEN-LAST:event_nagyitoStateChanged

    public int getNagyitasSzazalek() {
        return nagyito.getValue();
    }

    public void leptetNagyitas(int deltaSzazalek) {
        int uj = Math.max(nagyito.getMinimum(), Math.min(nagyito.getValue() + deltaSzazalek, nagyito.getMaximum()));
        nagyito.setValue(uj);
    }

    private void alkalmazNagyitas(int szazalek, boolean mentAdatbazisba) {
        if (AlAblak == null) {
            return;
        }
        if (AlAblak.isFalNezetMod()) {
            AlAblak.meretezFalNezetKitoltesre();
            return;
        }
        int ervenyesSzazalek = Math.max(nagyito.getMinimum(), Math.min(szazalek, nagyito.getMaximum()));
        nagyitas_ertek.setText(ervenyesSzazalek + "%");
        double oszt = ervenyesSzazalek / 100.0;

        if (AlAblak.RajzId != null && !AlAblak.RajzId.isEmpty()) {
            double bazisNagyitas = Funkciok.SzovegDoublera(FoAblak.mysql.Leker("rajzok", "nagyitas", "WHERE id='" + AlAblak.RajzId + "'"));
            if (bazisNagyitas <= 0.0) {
                bazisNagyitas = 100.0;
            }
            AlAblak.marany = Funkciok.SzovegDoublera(FoAblak.mysql.Leker("rajzok", "marany", "WHERE id='" + AlAblak.RajzId + "'"))
                    * (bazisNagyitas / ervenyesSzazalek);
        }

        int ujW = (int) Math.round(AlAblak.EredetiW * oszt);
        int ujH = (int) Math.round(AlAblak.EredetiH * oszt);
        logger.info("Új méretek: " + ujW + " - " + ujH + "\r\n");
        if (ujW > 0 && ujH > 0 && AlAblak.EredetiIcon != null) {
            AlAblak.TervRajzLabel.setIcon(new ImageIcon(AlAblak.getScaledImage(AlAblak.EredetiIcon, ujW, ujH)));
            TervRajz rajz = (TervRajz) AlAblak.TervRajzLabel;
            rajz.Oszto = oszt;
            rajz.setMegjelenitettRajzMeret(ujW, ujH);
            rajz.invalidateIkonKirajzolasGyorsitotarak();
            java.awt.Dimension ujPref = new java.awt.Dimension(ujW, ujH);
            AlAblak.TervRajzLabel.setPreferredSize(ujPref);
            AlAblak.TervRajzLabel.setSize(ujPref);
            AlAblak.TervRajzLabel.revalidate();
            AlAblak.TervRajzLabel.repaint();
            AlAblak.Gorgeto.revalidate();
            AlAblak.Gorgeto.repaint();
            if (AlAblak.isAlaprajzMod()) {
                RajzElemKapcsolatService.refreshAlaprajzJelolok(FoAblak.mysql, AlAblak);
            }
        }
        if (mentAdatbazisba && AlAblak.RajzId != null && !AlAblak.RajzId.isEmpty()) {
            FoAblak.mysql.AdatAtir("rajzok", "beall_nagyitas", ervenyesSzazalek + "", "WHERE id='" + AlAblak.RajzId + "'");
        }
    }

    private void nagyitas_ertekActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_nagyitas_ertekActionPerformed
        String input = nagyitas_ertek.getText().replaceAll("[^0-9]", ""); // Csak számok megtartása
                if (!input.isEmpty()) {
                    try {
                        int ertek = Funkciok.SzovegSzamma(input);
                        // Érték korlátozása a JSlider határain belül
                        ertek = Math.max(nagyito.getMinimum(), Math.min(ertek, nagyito.getMaximum()));
                        nagyito.setValue(ertek);
                    } catch (NumberFormatException ex) {
                        //JOptionPane.showMessageDialog(frame, "Érvénytelen szám!", "Hiba", JOptionPane.ERROR_MESSAGE);
                        
                    }
                }
    }//GEN-LAST:event_nagyitas_ertekActionPerformed

    private void MinuszActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_MinuszActionPerformed
        setRajzMod(11, "Törlés: kattints a törölni kívánt szakaszra.");
    }//GEN-LAST:event_MinuszActionPerformed

    private void btnVarazsTorlesActionPerformed(java.awt.event.ActionEvent evt) {
        setRajzMod(18, "Varázs törlés: kattints a rajzon az eltávolítandó elemre.");
    }

    private void btnVisszavonActionPerformed(java.awt.event.ActionEvent evt) {
        AlAblak.visszavonUtolso();
    }

    /** A visszavonás gomb engedélyezése a verem alapján. */
    public void frissitVisszavonGombAllapot() {
        if (btnVisszavon != null && AlAblak != null) {
            btnVisszavon.setEnabled(AlAblak.vanRajzVisszavonas());
        }
    }

    private void btnHatterKepActionPerformed(java.awt.event.ActionEvent evt) {
        AlAblak.valasszHatterKepFajlt();
    }

    private void btnHatterVonalActionPerformed(java.awt.event.ActionEvent evt) {
        setRajzMod(40, "Háttér vonal: első pont → második pont.");
    }

    private void btnHatterTeglalapActionPerformed(java.awt.event.ActionEvent evt) {
        setRajzMod(42, "Háttér téglalap: első sarok → átlós sarok.");
    }

    private void btnHatterKorActionPerformed(java.awt.event.ActionEvent evt) {
        setRajzMod(44, "Háttér kör: befoglaló téglalap két sarka.");
    }

    private void btnHatterSzovegActionPerformed(java.awt.event.ActionEvent evt) {
        setRajzMod(46, "Szöveg: kattints a rajzra, írd be a szöveget, majd mozgasd a végleges helyére.");
    }

    private void btnHatterTorlesActionPerformed(java.awt.event.ActionEvent evt) {
        setRajzMod(47, "Háttér törlés: kattints a törlendő háttér elemre.");
    }

    private void frissitHatterEcsetMeretUi() {
        hatterEcsetMeretUiFrissites = true;
        int ertek = AlAblak != null ? AlAblak.getHatterEcsetMeretPx() : hatterEcsetMeretCsuszka.getValue();
        hatterEcsetMeretCsuszka.setValue(ertek);
        hatterEcsetMeretErtek.setText(ertek + " px");
        hatterEcsetMeretUiFrissites = false;
    }

    private void hatterEcsetMeretStateChanged() {
        if (hatterEcsetMeretUiFrissites || AlAblak == null) {
            return;
        }
        int ertek = hatterEcsetMeretCsuszka.getValue();
        AlAblak.setHatterEcsetMeretPx(ertek);
        hatterEcsetMeretErtek.setText(ertek + " px");
        if (AlAblak.allapot == 48) {
            updateStatus("Háttér ecset méret: " + ertek + " px.");
        } else if (AlAblak.allapot == 49) {
            updateStatus("Háttér radír méret: " + ertek + " px.");
        }
    }

    private void hatterEcsetMeretErtekActionPerformed() {
        String input = hatterEcsetMeretErtek.getText().replaceAll("[^0-9]", "");
        if (input.isEmpty()) {
            frissitHatterEcsetMeretUi();
            return;
        }
        int ertek = Funkciok.SzovegSzamma(input);
        ertek = Math.max(hatterEcsetMeretCsuszka.getMinimum(), Math.min(ertek, hatterEcsetMeretCsuszka.getMaximum()));
        hatterEcsetMeretCsuszka.setValue(ertek);
        hatterEcsetMeretStateChanged();
    }

    private void btnHatterEcsetActionPerformed(java.awt.event.ActionEvent evt) {
        AlAblak.frissitHatterAlapFromDb();
        if (!((TervRajz) AlAblak.TervRajzLabel).vanHatterAlapKep()) {
            setRajzMod(48, "A háttér a megnyitott rajz képe; ha nem látszik, nyisd meg újra (Háttér → kép: újratöltés). Ecset: bal gomb, felengedéskor mentés.");
            return;
        }
        setRajzMod(48, "Háttér ecset: tartsd nyomva a bal gombot és húzd a rajzon (" + AlAblak.getHatterEcsetMeretPx() + " px, felengedéskor mentés).");
    }

    private void btnHatterRadirActionPerformed(java.awt.event.ActionEvent evt) {
        AlAblak.frissitHatterAlapFromDb();
        if (!((TervRajz) AlAblak.TervRajzLabel).vanHatterAlapKep()) {
            setRajzMod(49, "A háttér a megnyitott rajz képe; ha nem látszik, nyisd meg újra (Háttér → kép: újratöltés). Radír: bal gomb, felengedéskor mentés.");
            return;
        }
        setRajzMod(49, "Háttér radír: tartsd nyomva a bal gombot és húzd (" + AlAblak.getHatterEcsetMeretPx() + " px, felengedéskor mentés).");
    }

    private void btnHatterMozgatActionPerformed(java.awt.event.ActionEvent evt) {
        setRajzMod(53, "Háttér mozgatás: kattints egy háttér elemre, majd húzd.");
    }

    private void HosszMerBTNActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_HosszMerBTNActionPerformed
        setRajzMod(3, "Hossz mérés: válaszd ki az első pontot.");
    }//GEN-LAST:event_HosszMerBTNActionPerformed

    private void btnMeretvonalActionPerformed(java.awt.event.ActionEvent evt) {
        setRajzMod(90, "Méretvonal: jelöld ki a mérendő szakasz első pontját.");
    }

    private void FeluletMerBTNActionPerformed(java.awt.event.ActionEvent evt) {
        setRajzMod(16, "Felület mérés: válaszd ki a téglalap egyik sarkát.");
    }

    private void btnKijelolesActionPerformed(java.awt.event.ActionEvent evt) {
        setRajzMod(-1, "Kijelölés mód: kattints egy meglévő elemre.");
    }

    private void btnEgyenesActionPerformed(java.awt.event.ActionEvent evt) {
        setRajzMod(12, "Egyenes: jelöld ki az első pontot.");
    }

    private void btnEgyenesMagassaggalActionPerformed(java.awt.event.ActionEvent evt) {
        setRajzMod(5, "Egyenes magassággal: jelöld ki az első pontot.");
    }

    private void btnInfoJelActionPerformed(java.awt.event.ActionEvent evt) {
        setRajzMod(14, "Infó jelölő: kattints a rajzra, majd írd be az üzenetet.");
    }

    private void btnFigyelmeztetesJelActionPerformed(java.awt.event.ActionEvent evt) {
        setRajzMod(15, "Figyelmeztetés jelölő: kattints a rajzra, majd írd be az üzenetet.");
    }

    private void btnSegedvonalActionPerformed(java.awt.event.ActionEvent evt) {
        setRajzMod(19, "Segédvonal: jelöld ki a kezdőpontot.");
    }

    private void btnKapcsolatVonalActionPerformed(java.awt.event.ActionEvent evt) {
        setRajzMod(80, "Kapcsolat: jelöld ki a kezdőpontot (pl. kapcsolót), majd a végpontot, végül állítsd be a görbét.");
    }

    private void btnNyomvonalTervActionPerformed(java.awt.event.ActionEvent evt) {
        if (AlAblak == null) {
            return;
        }
        AlAblak.inditNyomvonalTervezot();
    }

    private void btnElemMozgatActionPerformed(java.awt.event.ActionEvent evt) {
        setRajzMod(54, "Elem mozgatás: ikon, szöveg, háttér elem — kattints, majd húzd.");
    }

    private void btnFalTukrozActionPerformed(java.awt.event.ActionEvent evt) {
        AlAblak.tukrozAktualisFal();
    }

    private void btnFalVonalElrejtActionPerformed(java.awt.event.ActionEvent evt) {
        AlAblak.toggleFalVonalLathatosag();
    }

    private void btnPdfExportActionPerformed(java.awt.event.ActionEvent evt) {
        AlAblak.exportPdfAktualisRajz();
    }

    private void btnFitActionPerformed(java.awt.event.ActionEvent evt) {
        java.awt.Dimension nezetMeret = AlAblak.Gorgeto.getViewport().getExtentSize();
        if (AlAblak.EredetiW <= 0 || AlAblak.EredetiH <= 0 || nezetMeret.width <= 0 || nezetMeret.height <= 0) {
            updateStatus("A képhez igazítás most nem elérhető.");
            return;
        }
        double aranyX = (double) nezetMeret.width / (double) AlAblak.EredetiW;
        double aranyY = (double) nezetMeret.height / (double) AlAblak.EredetiH;
        int szazalek = (int) Math.floor(Math.min(aranyX, aranyY) * 100.0);
        int uj = Math.max(nagyito.getMinimum(), Math.min(szazalek, nagyito.getMaximum()));
        nagyito.setValue(uj);
        updateStatus("Nézet a képhez igazítva (" + uj + "%).");
    }

    private void btnOneToOneActionPerformed(java.awt.event.ActionEvent evt) {
        nagyito.setValue(100);
        updateStatus("1:1 nézet aktív.");
    }

    private void setRajzMod(int ujAllapot, String status) {
        if (ujAllapot != 0 && AlAblak != null && !AlAblak.vanBeallitottMeretarany()) {
            AlAblak.jelezMeretaranyKell();
            frissitAktivModGombok();
            frissitVisszavonGombAllapot();
            return;
        }
        if (ujAllapot == 0) {
            AlAblak.inditMeretarany();
            frissitAktivModGombok();
            frissitVisszavonGombAllapot();
            return;
        }
        AlAblak.allapot = ujAllapot;
        AlAblak.torolReferenciaMeres();
        AlAblak.megjegyezUtolsoRajzMod(ujAllapot, status);
        if (ujAllapot != 48 && ujAllapot != 49) {
            ((TervRajz) AlAblak.TervRajzLabel).clearHatterEcsetKurzor();
        }
        updateStatus(status);
        if (AlAblak.Tabla != null && AlAblak.Tabla.fa != null && AlAblak.Tabla.fa.tree != null) {
            AlAblak.setHatterSzerkesztesFromTree(AlAblak.Tabla.fa.tree.getSelectionPaths());
        }
        frissitAktivModGombok();
        frissitVisszavonGombAllapot();
    }

    public void frissitEszkozAllapotok() {
        frissitAktivModGombok();
        frissitVisszavonGombAllapot();
    }

    private void updateStatus(String status) {
        AlAblak.frissitAllapotUzenet(status);
    }

    private void chkRacsActionPerformed(java.awt.event.ActionEvent evt) {
        ((TervRajz) AlAblak.TervRajzLabel).racsLathato = chkRacs.isSelected();
        AlAblak.TervRajzLabel.repaint();
        updateStatus(chkRacs.isSelected() ? "Rács megjelenítve." : "Rács elrejtve.");
    }

    private void frissitAktivModGombok() {
        JButton[] gombok = new JButton[] {btnKijeloles, HosszMerBTN, btnMeretvonal, FeluletMerBTN, btnEgyenes, btnEgyenesMagassaggal, btnInfoJel, btnFigyelmeztetesJel, btnSegedvonal, btnKapcsolatVonal, btnNyomvonalTerv, btnElemMozgat, btnFalTukroz, btnFalVonalElrejt, Minusz, btnVarazsTorles,
                btnHatterEcset, btnHatterRadir, btnHatterVonal, btnHatterTeglalap, btnHatterKor, btnHatterSzoveg, btnHatterMozgat, btnHatterTorles};
        for (JButton gomb : gombok) {
            gomb.setEnabled(true);
        }
        switch (AlAblak.allapot) {
            case -1:
                btnKijeloles.setEnabled(false);
                break;
            case 3:
                HosszMerBTN.setEnabled(false);
                break;
            case 90:
            case 91:
            case 92:
                btnMeretvonal.setEnabled(false);
                break;
            case 16:
                FeluletMerBTN.setEnabled(false);
                break;
            case 12:
                btnEgyenes.setEnabled(false);
                break;
            case 19:
                btnSegedvonal.setEnabled(false);
                break;
            case 80:
            case 81:
            case 82:
                btnKapcsolatVonal.setEnabled(false);
                break;
            case 54:
                btnElemMozgat.setEnabled(false);
                break;
            case 5:
                btnEgyenesMagassaggal.setEnabled(false);
                break;
            case 11:
                Minusz.setEnabled(false);
                break;
            case 18:
                btnVarazsTorles.setEnabled(false);
                break;
            case 40:
            case 41:
                btnHatterVonal.setEnabled(false);
                break;
            case 42:
            case 43:
                btnHatterTeglalap.setEnabled(false);
                break;
            case 44:
            case 45:
                btnHatterKor.setEnabled(false);
                break;
            case 46:
                btnHatterSzoveg.setEnabled(false);
                break;
            case 47:
                btnHatterTorles.setEnabled(false);
                break;
            case 48:
                btnHatterEcset.setEnabled(false);
                break;
            case 49:
                btnHatterRadir.setEnabled(false);
                break;
            case 53:
                btnHatterMozgat.setEnabled(false);
                break;
            case 14:
                btnInfoJel.setEnabled(false);
                break;
            case 15:
                btnFigyelmeztetesJel.setEnabled(false);
                break;
            default:
                break;
        }
        if (AlAblak != null && AlAblak.isFalNezetMod()) {
            btnNyomvonalTerv.setEnabled(false);
        }
        if (AlAblak != null && !AlAblak.vanBeallitottMeretarany()) {
            for (JButton gomb : gombok) {
                gomb.setEnabled(false);
            }
            jButton1.setEnabled(true);
            btnVisszavon.setEnabled(false);
            updateStatus(AlAblak.meretaranyKotelezoUzenet());
        }
    }
    
    public void Kivalas() {
        FoAblak.mdIFrameLebegore(this, EredetiBorder, Integer.valueOf(0));
        if(FoAblak.ValtoAblak.getTabCount() == 0) {
            FoAblak.ValtoAblak.hide();
        }
        this.setSize(this.getPreferredSize().width, this.getPreferredSize().height);
        FoAblak.repaint();
    }
    
    // Variables declaration - do not modify//GEN-BEGIN:variables
    private javax.swing.JFileChooser FajlKivalasztas;
    private javax.swing.ButtonGroup Gk;
    private javax.swing.ButtonGroup Gk1;
    public javax.swing.JButton HosszMerBTN;
    public javax.swing.JButton btnMeretvonal;
    public javax.swing.JButton FeluletMerBTN;
    public javax.swing.JPanel KicsinyitesPanel;
    public javax.swing.JButton Minusz;
    public javax.swing.JButton btnEgyenes;
    public javax.swing.JButton btnEgyenesMagassaggal;
    public javax.swing.JButton btnFigyelmeztetesJel;
    public javax.swing.JButton btnSegedvonal;
    public javax.swing.JButton btnKapcsolatVonal;
    public javax.swing.JButton btnNyomvonalTerv;
    public javax.swing.JButton btnHelyiseg;
    public javax.swing.JButton btnHelyisegPlus;
    public javax.swing.JButton btnElemMozgat;
    public javax.swing.JButton btnFalTukroz;
    public javax.swing.JButton btnFalVonalElrejt;
    public javax.swing.JButton btnFit;
    public javax.swing.JButton btnInfoJel;
    public javax.swing.JButton btnKijeloles;
    public javax.swing.JButton btnOneToOne;
    public javax.swing.JButton btnVarazsTorles;
    public javax.swing.JButton btnVisszavon;
    public javax.swing.JButton btnPdfExport;
    public javax.swing.JButton btnHatterKep;
    public javax.swing.JButton btnHatterVonal;
    public javax.swing.JButton btnHatterTeglalap;
    public javax.swing.JButton btnHatterKor;
    public javax.swing.JButton btnHatterSzoveg;
    public javax.swing.JButton btnHatterTorles;
    public javax.swing.JButton btnHatterEcset;
    public javax.swing.JButton btnHatterRadir;
    public javax.swing.JButton btnHatterMozgat;
    public javax.swing.JCheckBox chkRacs;
    public javax.swing.JCheckBox chkSnapVegpont;
    public javax.swing.JPanel gyorsMuveletPanel;
    public javax.swing.JButton jButton1;
    public javax.swing.JPanel modPanel;
    public javax.swing.JTextField nagyitas_ertek;
    public javax.swing.JSlider nagyito;
    public javax.swing.JPanel nezetPanel;
    public javax.swing.JPanel pontossagPanel;
    // End of variables declaration//GEN-END:variables

}