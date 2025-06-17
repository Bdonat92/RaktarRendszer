package MunkaKezeles;

import FoSzal.Funkciok;
import FoSzal.KezeloFelulet;
import java.util.logging.Logger;
import java.util.logging.Level;
import java.util.logging.FileHandler;
import java.util.logging.SimpleFormatter;
import java.io.IOException;


import javax.swing.table.DefaultTableModel;

public class kazettasMennyezet extends javax.swing.JPanel {
    private static final Logger logger = Logger.getLogger(kazettasMennyezet.class.getName());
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
    double MennyezetHosszusag;
    double MennyezetSzelesseg;
    double MennyezetNegyzet;
    double fuggesztesMelyseg;
    double tablaszam;
    double tablanegyzet;
    double hulladekSzazaleka;
    double fotarto;
    double fotartoSzal;
    double oszto120;
    double oszto60;
    double falszegely;
    double falszegelyM;
    double rugosF;
    double valasztottPalca;
    double palca;
    double beutoek;
    
    public kazettasMennyezet(KezeloFelulet ablak) {
        FoAblak = ablak;
        initComponents();
        mennyezetPanel.setVisible(false);
    }

    @SuppressWarnings("unchecked")
    // <editor-fold defaultstate="collapsed" desc="Generated Code">//GEN-BEGIN:initComponents
    private void initComponents() {

        jLabel2 = new javax.swing.JLabel();
        jLabel1 = new javax.swing.JLabel();
        MSzelesseg = new javax.swing.JTextField();
        jLabel3 = new javax.swing.JLabel();
        MHosszusag = new javax.swing.JTextField();
        Mnegyzet = new javax.swing.JTextField();
        jLabel5 = new javax.swing.JLabel();
        Mfuggesztes = new javax.swing.JTextField();
        jLabel8 = new javax.swing.JLabel();
        magassagkep = new javax.swing.JLabel();
        hosszusagkep = new javax.swing.JLabel();
        falNegyzet = new javax.swing.JLabel();
        suritettborda2 = new javax.swing.JLabel();
        jLabel4 = new javax.swing.JLabel();
        MszamitasBTN = new javax.swing.JButton();
        mennyezetPanel = new javax.swing.JPanel();
        jScrollPane1 = new javax.swing.JScrollPane();
        MennyezetTablazat = new javax.swing.JTable();

        jLabel2.setFont(new java.awt.Font("Arial", 1, 12)); // NOI18N
        jLabel2.setForeground(new java.awt.Color(0, 102, 153));
        jLabel2.setText("A mennyezet adatai:");

        jLabel1.setFont(new java.awt.Font("Arial", 1, 12)); // NOI18N
        jLabel1.setForeground(new java.awt.Color(51, 51, 51));
        jLabel1.setText("Mennyezet szélesség:");

        MSzelesseg.addKeyListener(new java.awt.event.KeyAdapter() {
            public void keyReleased(java.awt.event.KeyEvent evt) {
                MSzelessegKeyReleased(evt);
            }
        });

        jLabel3.setFont(new java.awt.Font("Arial", 1, 12)); // NOI18N
        jLabel3.setForeground(new java.awt.Color(51, 51, 51));
        jLabel3.setText("Mennyezet hosszúság:");

        MHosszusag.addKeyListener(new java.awt.event.KeyAdapter() {
            public void keyReleased(java.awt.event.KeyEvent evt) {
                MHosszusagKeyReleased(evt);
            }
        });

        Mnegyzet.addKeyListener(new java.awt.event.KeyAdapter() {
            public void keyReleased(java.awt.event.KeyEvent evt) {
                MnegyzetKeyReleased(evt);
            }
        });

        jLabel5.setFont(new java.awt.Font("Arial", 1, 12)); // NOI18N
        jLabel5.setForeground(new java.awt.Color(51, 51, 51));
        jLabel5.setText("Függesztési mélység:");

        jLabel8.setText("(cm)");

        magassagkep.setIcon(new javax.swing.ImageIcon(getClass().getResource("/Kepek/magasssag.png"))); // NOI18N

        hosszusagkep.setIcon(new javax.swing.ImageIcon(getClass().getResource("/Kepek/szelesseg.png"))); // NOI18N

        falNegyzet.setFont(new java.awt.Font("Arial", 1, 12)); // NOI18N
        falNegyzet.setForeground(new java.awt.Color(0, 102, 153));
        falNegyzet.setText("<html><u>Mennyezet teljes  m</u><sup>2</sup>:</html>");

        suritettborda2.setIcon(new javax.swing.ImageIcon(getClass().getResource("/Kepek/text_horizontalrule.png"))); // NOI18N

        jLabel4.setFont(new java.awt.Font("Arial", 1, 12)); // NOI18N
        jLabel4.setForeground(new java.awt.Color(0, 102, 153));
        jLabel4.setText("A mennyezet adatai:");

        MszamitasBTN.setText("Számítás");
        MszamitasBTN.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                MszamitasBTNActionPerformed(evt);
            }
        });

        MennyezetTablazat.setModel(new javax.swing.table.DefaultTableModel(
            new Object [][] {

            },
            new String [] {
                "Anyag", "Anyag szükséglet I", "Anyag szükséglet II"
            }
        ) {
            boolean[] canEdit = new boolean [] {
                false, false, false
            };

            public boolean isCellEditable(int rowIndex, int columnIndex) {
                return canEdit [columnIndex];
            }
        });
        jScrollPane1.setViewportView(MennyezetTablazat);

        javax.swing.GroupLayout mennyezetPanelLayout = new javax.swing.GroupLayout(mennyezetPanel);
        mennyezetPanel.setLayout(mennyezetPanelLayout);
        mennyezetPanelLayout.setHorizontalGroup(
            mennyezetPanelLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(mennyezetPanelLayout.createSequentialGroup()
                .addComponent(jScrollPane1, javax.swing.GroupLayout.PREFERRED_SIZE, 885, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addGap(0, 33, Short.MAX_VALUE))
        );
        mennyezetPanelLayout.setVerticalGroup(
            mennyezetPanelLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(mennyezetPanelLayout.createSequentialGroup()
                .addComponent(jScrollPane1, javax.swing.GroupLayout.PREFERRED_SIZE, 190, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addGap(0, 92, Short.MAX_VALUE))
        );

        javax.swing.GroupLayout layout = new javax.swing.GroupLayout(this);
        this.setLayout(layout);
        layout.setHorizontalGroup(
            layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(layout.createSequentialGroup()
                .addComponent(magassagkep)
                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                .addComponent(jLabel1)
                .addGap(2, 2, 2)
                .addComponent(MSzelesseg, javax.swing.GroupLayout.PREFERRED_SIZE, 95, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                .addComponent(hosszusagkep)
                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED, 46, Short.MAX_VALUE)
                .addComponent(jLabel3)
                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                .addComponent(MHosszusag, javax.swing.GroupLayout.PREFERRED_SIZE, 95, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                .addComponent(falNegyzet, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                .addComponent(Mnegyzet, javax.swing.GroupLayout.PREFERRED_SIZE, 95, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addGap(186, 186, 186))
            .addGroup(layout.createSequentialGroup()
                .addComponent(jLabel2)
                .addContainerGap(javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE))
            .addGroup(layout.createSequentialGroup()
                .addGroup(layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                    .addComponent(jLabel4)
                    .addGroup(layout.createSequentialGroup()
                        .addComponent(suritettborda2, javax.swing.GroupLayout.PREFERRED_SIZE, 16, javax.swing.GroupLayout.PREFERRED_SIZE)
                        .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                        .addComponent(jLabel5)
                        .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                        .addComponent(Mfuggesztes, javax.swing.GroupLayout.PREFERRED_SIZE, 94, javax.swing.GroupLayout.PREFERRED_SIZE)
                        .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                        .addComponent(jLabel8))
                    .addComponent(MszamitasBTN)
                    .addComponent(mennyezetPanel, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE))
                .addGap(0, 0, Short.MAX_VALUE))
        );
        layout.setVerticalGroup(
            layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(layout.createSequentialGroup()
                .addComponent(jLabel2)
                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                .addGroup(layout.createParallelGroup(javax.swing.GroupLayout.Alignment.TRAILING)
                    .addGroup(layout.createParallelGroup(javax.swing.GroupLayout.Alignment.BASELINE)
                        .addComponent(jLabel3)
                        .addComponent(MHosszusag, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE)
                        .addComponent(falNegyzet, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE)
                        .addComponent(Mnegyzet, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE))
                    .addGroup(layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                        .addComponent(hosszusagkep)
                        .addComponent(magassagkep)
                        .addGroup(layout.createParallelGroup(javax.swing.GroupLayout.Alignment.BASELINE)
                            .addComponent(jLabel1)
                            .addComponent(MSzelesseg, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE))))
                .addGap(18, 18, 18)
                .addComponent(jLabel4)
                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                .addGroup(layout.createParallelGroup(javax.swing.GroupLayout.Alignment.TRAILING)
                    .addGroup(layout.createParallelGroup(javax.swing.GroupLayout.Alignment.BASELINE)
                        .addComponent(jLabel5)
                        .addComponent(Mfuggesztes, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE)
                        .addComponent(jLabel8))
                    .addComponent(suritettborda2))
                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.UNRELATED)
                .addComponent(MszamitasBTN)
                .addGap(33, 33, 33)
                .addComponent(mennyezetPanel, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addContainerGap(73, Short.MAX_VALUE))
        );
    }// </editor-fold>//GEN-END:initComponents

    private void MSzelessegKeyReleased(java.awt.event.KeyEvent evt) {//GEN-FIRST:event_MSzelessegKeyReleased
         //Ha hosszusag mezőbene van adat:
        if(!MHosszusag.getText().equals(""))
        {
            //Módosítjuk a négyzetméter mezőt
            Mnegyzet.setText(String.valueOf(tizedesjegy(Funkciok.SzovegDoublera(MSzelesseg.getText().toString().replaceAll(",", ".")) * Funkciok.SzovegDoublera(MHosszusag.getText().toString().replaceAll(",", ".")))));
        }
        else if(!Mnegyzet.getText().equals(""))
        {
            //Módosítjuk a hosszúság mezőt
            MHosszusag.setText(String.valueOf(Funkciok.SzovegDoublera(Mnegyzet.getText().toString().replaceAll(",", ".")) / Funkciok.SzovegDoublera(MSzelesseg.getText().toString().replaceAll(",", "."))));
        }
    }//GEN-LAST:event_MSzelessegKeyReleased

    private void MszamitasBTNActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_MszamitasBTNActionPerformed
        if(MSzelesseg.getText().equals("") || MHosszusag.getText().equals("") || Mnegyzet.getText().equals(""))
        {
            FoAblak.InfoPanel("Négyzetméter számításhoz adatok kellenek!");
        }
        else if(Mfuggesztes.getText().equals(""))
        {
            FoAblak.InfoPanel("Meg kell adni a függesztési mélységet!");
        }
        else
        {
            MennyezetSzelesseg = Funkciok.SzovegDoublera(MSzelesseg.getText().toString().replaceAll(",", ".")); //mennyezet szélesség
            MennyezetHosszusag = Funkciok.SzovegDoublera(MHosszusag.getText().toString().replaceAll(",", ".")); //mennyezet hosszúság

            if(MszamitasBTN.getText().equals("Számítás")) {

                mennyezetPanel.setVisible(true);
                MennyezetNegyzet = 0.0;
                tablaszam = 0;
                tablanegyzet = 0;
                hulladekSzazaleka = 0;

                TablaMegjelenitt();
                //A tábla nem szerkeszthető
                Blokkolas();
                //Módosítjuk a gombot: Szerkesztés
                MszamitasBTN.setText("Szerkesztés");
            
            }
            //A megnyomott gomb: Szerkesztés
            else
            {
                MennyezetNegyzet = 0.0;
                tablaszam = 0;
                tablanegyzet = 0;
                hulladekSzazaleka = 0;

                //Eltüntetjük a mennyezet Táblázatot
                mennyezetPanel.setVisible(false);

                //Engedélyezzük a mezőket
                Engedelyezes();

                //Visszaírjuk a gombot: Számítás
                MszamitasBTN.setText("Számítás");
            }
        }
    }//GEN-LAST:event_MszamitasBTNActionPerformed

    public void TablaMegjelenitt() 
    {
        //Létrehozzuk a táblázatot
        DefaultTableModel model = (DefaultTableModel) MennyezetTablazat.getModel();
        
        MennyezetNegyzet = Funkciok.SzovegDoublera(Mnegyzet.getText());
        
        fotarto = MennyezetNegyzet * 0.84;
        fotartoSzal = fotarto / 3.6;
        
        oszto120 = (MennyezetNegyzet * 1.67) / 1.2;
        
        oszto60 = (MennyezetNegyzet * 0.84) / 0.6;
        
        falszegely = MennyezetNegyzet * 0.6;
        falszegelyM = falszegely / 3;
        
        rugosF = MennyezetNegyzet * 0.67;
        
        palca = MennyezetNegyzet * 0.67;
        
        beutoek = MennyezetNegyzet * 0.67;
        
        //Üritjük a tábla tartalmát
        for (int i = model.getRowCount() - 1; i >= 0; i--)
        {
            model.removeRow(i);
        }
        
        fuggeszto();
        
         //Megjelenítjük a kész táblázatot
        model.addRow(new Object[]{"Főtartó - 3,6M", tizedesjegy(fotartoSzal) + " szál", tizedesjegy(fotarto) +  " m"});
        model.addRow(new Object[]{"Osztó - 120 CM", tizedesjegy(oszto120) + " db"});
        model.addRow(new Object[]{"Osztó - 60 CM", tizedesjegy(oszto60) + " db"});
        model.addRow(new Object[]{"Falszegély - 3 M", tizedesjegy(falszegelyM) + " szál", tizedesjegy(falszegely) +  " m"});
        model.addRow(new Object[]{"RugósFüggesztő T", tizedesjegy(rugosF) + " db"});
        model.addRow(new Object[]{"Pálca " + valasztottPalca, tizedesjegy(palca) + " db"});
        model.addRow(new Object[]{"Beütőék", tizedesjegy(beutoek) + " db"});
         
        this.repaint();
        this.revalidate();
    }
    
    public void Blokkolas()
    {
        MSzelesseg.setEnabled(false);
        MHosszusag.setEnabled(false);
        Mnegyzet.setEnabled(false);
        Mfuggesztes.setEnabled(false);

    }
    public void Engedelyezes()
    {
        MSzelesseg.setEnabled(true);
        MHosszusag.setEnabled(true);
        Mnegyzet.setEnabled(true);
        Mfuggesztes.setEnabled(true);
    }
    
    private void MHosszusagKeyReleased(java.awt.event.KeyEvent evt) {//GEN-FIRST:event_MHosszusagKeyReleased
        //Ha szélesség mezőbene van adat:
        if(!MSzelesseg.getText().equals(""))
        {
            //Módosítjuk a négyzetméter mezőt
            Mnegyzet.setText(String.valueOf(tizedesjegy(Funkciok.SzovegDoublera(MSzelesseg.getText().toString().replaceAll(",", ".")) * Funkciok.SzovegDoublera(MHosszusag.getText().toString().replaceAll(",", ".")))));
        }
    }//GEN-LAST:event_MHosszusagKeyReleased

    private void MnegyzetKeyReleased(java.awt.event.KeyEvent evt) {//GEN-FIRST:event_MnegyzetKeyReleased
        //Ha magasság mezőbene van adat:
        if(!MSzelesseg.getText().equals(""))
        {
            //Módosítjuk a hosszúság mezőt
            MHosszusag.setText(String.valueOf(tizedesjegy(Funkciok.SzovegDoublera(Mnegyzet.getText().toString().replaceAll(",", ".")) / Funkciok.SzovegDoublera(MSzelesseg.getText().toString().replaceAll(",", ".")))));
        }
    }//GEN-LAST:event_MnegyzetKeyReleased

    public double tizedesjegy(double szam)
    {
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
    
        public void fuggeszto()
    {
        fuggesztesMelyseg = Funkciok.SzovegDoublera(Mfuggesztes.getText());
        if(fuggesztesMelyseg <= 11.75)
        {
            FoAblak.InfoPanel("A kazettás mennyezet nem készíthető el!");
        }
        else if(fuggesztesMelyseg <= 14)
        {
            valasztottPalca = 12.5; //12,5 cm-es pálca
        }
        else if(fuggesztesMelyseg <= 27)
        {
            valasztottPalca = 25; //25cm-es pálca
        }
        else if(fuggesztesMelyseg <= 39)
        {
            valasztottPalca = 37.5; //37.5cm-es pálca
        }
        else if(fuggesztesMelyseg <= 52)
        {
            valasztottPalca = 50; //50cm-es pálca
        }
        else if(fuggesztesMelyseg <= 77)
        {
            valasztottPalca = 75; //75cm-es pálca
        }
        else if(fuggesztesMelyseg <= 102)
        {
            valasztottPalca = 100; //100cm-es pálca
        }
        else if(fuggesztesMelyseg <= 152)
        {
            valasztottPalca = 150; //100cm-es pálca
        }
        else if(fuggesztesMelyseg <= 202)
        {
            valasztottPalca = 200; //200cm-es pálca
        }
    }
        
    // Variables declaration - do not modify//GEN-BEGIN:variables
    private javax.swing.JTextField MHosszusag;
    private javax.swing.JTextField MSzelesseg;
    private javax.swing.JTable MennyezetTablazat;
    private javax.swing.JTextField Mfuggesztes;
    private javax.swing.JTextField Mnegyzet;
    private javax.swing.JButton MszamitasBTN;
    private javax.swing.JLabel falNegyzet;
    private javax.swing.JLabel hosszusagkep;
    private javax.swing.JLabel jLabel1;
    private javax.swing.JLabel jLabel2;
    private javax.swing.JLabel jLabel3;
    private javax.swing.JLabel jLabel4;
    private javax.swing.JLabel jLabel5;
    private javax.swing.JLabel jLabel8;
    private javax.swing.JScrollPane jScrollPane1;
    private javax.swing.JLabel magassagkep;
    private javax.swing.JPanel mennyezetPanel;
    private javax.swing.JLabel suritettborda2;
    // End of variables declaration//GEN-END:variables
}
