package MunkaKezeles;

import FoSzal.Funkciok;
import FoSzal.KezeloFelulet;
import java.util.logging.Logger;
import java.util.logging.Level;
import java.util.logging.FileHandler;
import java.util.logging.SimpleFormatter;
import java.io.IOException;


import javax.swing.table.DefaultTableModel;

/**
 *
 * @author Edgar
 */
public class Szarazvakolat extends javax.swing.JPanel {
    private static final Logger logger = Logger.getLogger(Szarazvakolat.class.getName());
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
    double ragaszto;
    double hezagolo;
    double szallag;
    /**
     * Creates new form Szarazvakolat
     */
    public Szarazvakolat(KezeloFelulet ablak) {
        initComponents();
        FoAblak = ablak;
        GipszkartonAnyag.setVisible(false); //Gipszkarton anyagok Panel
    }


    @SuppressWarnings("unchecked")
    // <editor-fold defaultstate="collapsed" desc="Generated Code">//GEN-BEGIN:initComponents
    private void initComponents() {

        jLabel1 = new javax.swing.JLabel();
        falM = new javax.swing.JLabel();
        jSeparator2 = new javax.swing.JSeparator();
        falH = new javax.swing.JLabel();
        falNegyzetF = new javax.swing.JTextField();
        falNegyzet = new javax.swing.JLabel();
        magassagkep = new javax.swing.JLabel();
        hosszusagkep = new javax.swing.JLabel();
        falHF = new javax.swing.JTextField();
        falMF = new javax.swing.JTextField();
        GipszkartonAnyag = new javax.swing.JPanel();
        jScrollPane1 = new javax.swing.JScrollPane();
        ValaszfalTablazat = new javax.swing.JTable();
        szamitasBtn = new javax.swing.JButton();

        jLabel1.setFont(new java.awt.Font("Arial", 1, 12)); // NOI18N
        jLabel1.setForeground(new java.awt.Color(0, 102, 153));
        jLabel1.setText("A fal méretei");

        falM.setFont(new java.awt.Font("Arial", 1, 12)); // NOI18N
        falM.setForeground(new java.awt.Color(51, 51, 51));
        falM.setText("Fal magasság:");

        jSeparator2.setForeground(new java.awt.Color(204, 204, 204));

        falH.setFont(new java.awt.Font("Arial", 1, 12)); // NOI18N
        falH.setForeground(new java.awt.Color(51, 51, 51));
        falH.setText("Fal hosszúság:");

        falNegyzetF.addKeyListener(new java.awt.event.KeyAdapter() {
            public void keyReleased(java.awt.event.KeyEvent evt) {
                falNegyzetFKeyReleased(evt);
            }
        });

        falNegyzet.setFont(new java.awt.Font("Arial", 1, 12)); // NOI18N
        falNegyzet.setForeground(new java.awt.Color(0, 102, 153));
        falNegyzet.setText("<html><u>Fal teljes  m</u><sup>2</sup>:</html>");

        magassagkep.setIcon(new javax.swing.ImageIcon(getClass().getResource("/Kepek/magasssag.png"))); // NOI18N

        hosszusagkep.setIcon(new javax.swing.ImageIcon(getClass().getResource("/Kepek/szelesseg.png"))); // NOI18N

        falHF.addKeyListener(new java.awt.event.KeyAdapter() {
            public void keyReleased(java.awt.event.KeyEvent evt) {
                falHFKeyReleased(evt);
            }
        });

        falMF.addKeyListener(new java.awt.event.KeyAdapter() {
            public void keyReleased(java.awt.event.KeyEvent evt) {
                falMFKeyReleased(evt);
            }
        });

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
                .addContainerGap(javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE))
        );

        szamitasBtn.setText("Számítás");
        szamitasBtn.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                szamitasBtnActionPerformed(evt);
            }
        });

        javax.swing.GroupLayout layout = new javax.swing.GroupLayout(this);
        this.setLayout(layout);
        layout.setHorizontalGroup(
            layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(javax.swing.GroupLayout.Alignment.TRAILING, layout.createSequentialGroup()
                .addComponent(jLabel1)
                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                .addComponent(jSeparator2, javax.swing.GroupLayout.DEFAULT_SIZE, 788, Short.MAX_VALUE))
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
                        .addComponent(falNegyzetF, javax.swing.GroupLayout.PREFERRED_SIZE, 122, javax.swing.GroupLayout.PREFERRED_SIZE)
                        .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                        .addComponent(szamitasBtn))
                    .addComponent(GipszkartonAnyag, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE))
                .addGap(0, 0, Short.MAX_VALUE))
        );
        layout.setVerticalGroup(
            layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(layout.createSequentialGroup()
                .addGroup(layout.createParallelGroup(javax.swing.GroupLayout.Alignment.TRAILING)
                    .addComponent(jLabel1)
                    .addComponent(jSeparator2, javax.swing.GroupLayout.PREFERRED_SIZE, 10, javax.swing.GroupLayout.PREFERRED_SIZE))
                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                .addGroup(layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                    .addGroup(javax.swing.GroupLayout.Alignment.TRAILING, layout.createParallelGroup(javax.swing.GroupLayout.Alignment.BASELINE)
                        .addComponent(falNegyzet, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE)
                        .addComponent(falNegyzetF, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE)
                        .addComponent(szamitasBtn))
                    .addGroup(javax.swing.GroupLayout.Alignment.TRAILING, layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                        .addComponent(hosszusagkep)
                        .addComponent(magassagkep)
                        .addGroup(layout.createParallelGroup(javax.swing.GroupLayout.Alignment.BASELINE)
                            .addComponent(falM)
                            .addComponent(falMF, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE))
                        .addGroup(layout.createParallelGroup(javax.swing.GroupLayout.Alignment.BASELINE)
                            .addComponent(falHF, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE)
                            .addComponent(falH))))
                .addGap(18, 18, 18)
                .addComponent(GipszkartonAnyag, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addGap(0, 264, Short.MAX_VALUE))
        );
    }// </editor-fold>//GEN-END:initComponents

    private void falNegyzetFKeyReleased(java.awt.event.KeyEvent evt) {//GEN-FIRST:event_falNegyzetFKeyReleased
        //Ha magasság mezőbene van adat:
        if(!falMF.getText().equals(""))
        {
            //Módosítjuk a hosszúság mezőt
            falHF.setText(String.valueOf(tizedesjegy(Funkciok.SzovegDoublera(falNegyzetF.getText().toString().replaceAll(",", ".")) / Funkciok.SzovegDoublera(falMF.getText().toString().replaceAll(",", ".")))));
        }
    }//GEN-LAST:event_falNegyzetFKeyReleased

    private void falHFKeyReleased(java.awt.event.KeyEvent evt) {//GEN-FIRST:event_falHFKeyReleased
        //Ha magasság mezőbene van adat:
        if(!falMF.getText().equals(""))
        {
            //Módosítjuk a négyzetméter mezőt
            falNegyzetF.setText(String.valueOf(tizedesjegy(Funkciok.SzovegDoublera(falMF.getText().toString().replaceAll(",", ".")) * Funkciok.SzovegDoublera(falHF.getText().toString().replaceAll(",", ".")))));
        }
    }//GEN-LAST:event_falHFKeyReleased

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

    private void szamitasBtnActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_szamitasBtnActionPerformed

        //ha nincs fal magasság
        if(falMF.getText().equals("") || falNegyzetF.getText().equals("") || falHF.getText().equals("")) {
            FoAblak.InfoPanel("Négyzetméter számításhoz adatok kellenek!");
        }

        else
        {
            falHosszusag = Funkciok.SzovegDoublera(falHF.getText().toString().replaceAll(",", ".")); //fal hosszúság
            falMagassag = Funkciok.SzovegDoublera(falMF.getText().toString().replaceAll(",", ".")); //fal magasság

            //A megnyomott gomb: Számítás
            if(szamitasBtn.getText().equals("Számítás")) {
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
        
        GkTablaSzamitas(); //Kiszámoljuk a táblák számát
        
        //Megjelenítjük a kész táblázatot
        model.addRow(new Object[]{"Gipszkarton lap", tizedesjegy(tablaszam) + " tábla", tizedesjegy(tablanegyzet) +  " m2"});
        model.addRow(new Object[]{"Ragasztó", tizedesjegy(ragaszto) + " kg"});
        model.addRow(new Object[]{"Q1 gipszelés", tizedesjegy(hezagolo) + " kg"});
        model.addRow(new Object[]{"Hézagerőstő szallag", tizedesjegy(szallag) + " m"});
    }
    
    public void Blokkolas() {
        falMF.setEnabled(false); //Fal magasság mező
        falHF.setEnabled(false); //Fal hosszúság mező
        falNegyzetF.setEnabled(false); //Fal négyzetmétere
    }
    
    public void Engedelyezes() {
        falMF.setEnabled(true); //Fal magasság mező 
        falHF.setEnabled(true); //Fal hosszúság mező
        falNegyzetF.setEnabled(true); //Fal négyzetmétere
        
    }
    
    public void GkTablaSzamitas() {
     
            //1,2 * 2m-es táblák esetén
            tabla = 1.2 * 2;
            
            //Kiszámoljuk, hány db tábla kell két oldali falhoz
            tablaszam = ((Funkciok.SzovegDoublera(falNegyzetF.getText())) / tabla);//(1 oldalra számítjuk ki)
            tablanegyzet = Funkciok.SzovegDoublera(falNegyzetF.getText());
            
            ragaszto = Funkciok.SzovegDoublera(falNegyzetF.getText()) * 4;
            
            hezagolo = Funkciok.SzovegDoublera(falNegyzetF.getText()) * 0.3;
            
            szallag = Funkciok.SzovegDoublera(falNegyzetF.getText()) * 1.5;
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
    // Variables declaration - do not modify//GEN-BEGIN:variables
    private javax.swing.JPanel GipszkartonAnyag;
    private javax.swing.JTable ValaszfalTablazat;
    private javax.swing.JLabel falH;
    public javax.swing.JTextField falHF;
    private javax.swing.JLabel falM;
    private javax.swing.JTextField falMF;
    private javax.swing.JLabel falNegyzet;
    private javax.swing.JTextField falNegyzetF;
    private javax.swing.JLabel hosszusagkep;
    private javax.swing.JLabel jLabel1;
    private javax.swing.JScrollPane jScrollPane1;
    private javax.swing.JSeparator jSeparator2;
    private javax.swing.JLabel magassagkep;
    private javax.swing.JButton szamitasBtn;
    // End of variables declaration//GEN-END:variables
}
