package FoSzal;

import RajzKezeles.RajzElem;
import MunkaKezeles.MunkaAdatlap;
import MunkaKezeles.ArajanlatIras;
import java.util.logging.Logger;
import java.util.logging.Level;
import java.util.logging.FileHandler;
import java.util.logging.SimpleFormatter;
import java.io.IOException;
import java.math.BigDecimal;
import java.math.RoundingMode;

public class TorlesBelso extends javax.swing.JDialog {
    private static final Logger logger = Logger.getLogger(TorlesBelso.class.getName());
    static {
        try {
            FileHandler fh = new FileHandler("log/application.log", 5 * 1024 * 1024, 5, true);
            fh.setFormatter(new SimpleFormatter());
            logger.addHandler(fh);
        } catch (IOException e) {
            logger.log(Level.SEVERE, "Hiba történt a logger FileHandler inicializálása közben", e);
        }
    }


    KezeloFelulet FoAblak = null;
    int Tipus;
    String Nev;
    MunkaAdatlap Adatlap;
    ArajanlatIras Arajanlat;
    public int LetiltasID = 0;
    public Object Ablak = null;

    
    public TorlesBelso(KezeloFelulet Foablak, Object nev, int tipus) {
        initComponents();
        FoAblak = Foablak;
        Tipus = tipus;
        setLocation(200, 200);
        //FoAblak.TartalomTerulet.add(this);
        show();
        setName("Törles");
        setTitle("Törlés");
        Nev = nev.toString();
        Ablak = nev;
        torlesigenBtn1.setVisible(false);
        
        if(Tipus == 1) {
            TorlesLabel.setText("Biztos vagy benne, hogy a(z) '"+nev+ "' nevezetű kategóriát törlöd?" );
        }
        else if(Tipus == 2) {
            TorlesLabel.setText("<html>Biztos vagy benne, hogy a(z) '"+nev+ "' nevezetű terméket törlöd? <br>(leltár érték is törölve lesz)</html>" );
        }
        else if(Tipus == 3) {
            TorlesLabel.setText("Biztos vagy benne, hogy a(z) '"+nev+ "' nevezetű beszállitót törlöd?" );
        }
        else if(Tipus == 4) {
            TorlesLabel.setText("Biztos vagy benne, hogy a(z) '"+nev+ "' nevezetű gépjárműt törlöd?" );
        }
        else if(Tipus == 5) {
            TorlesLabel.setText("Biztos vagy benne, hogy a(z) '"+nev+ "' nevezetű munkát törlöd?" );
        }
        else if(Tipus == 8) {
            TorlesLabel.setText("<html>Véglegesen módosítod a(z)<br>'"+Nev.split("!;")[0] +"'(beszállító: "+Nev.split("!;")[1] +") nevű termék árát "+Nev.split("!;")[2] +" Ft-ra?</html>" );
            setTitle("Termék ár módosítás");
        }
        else if(Tipus == 9) {
            TorlesLabel.setText("<html>Biztosan archívba helyezed a(z)<br>'"+Nev.split("!;")[2] +"' nevű alkalmazottat?</html>" );
            setTitle("Alkalmazott felmondása");
        }
        else if(Tipus == 10) {
            TorlesLabel.setText("Biztos vagy benne, hogy a(z) '"+nev+ "' nevezetű generál kivitelezőt törlöd?" );
        }
        else if(Tipus == 11) {
            TorlesLabel.setText("Biztos vagy benne, hogy a(z) '"+nev+ "' nevezetű alkalmazottat törlöd?(az összes hozzá tartozó nap/adat is törlésre kerül)" );
        }
        else if(Tipus == 12) {
            Nev = Nev.split("_")[0];
            LetiltasID = Funkciok.SzovegSzamma(Nev.split("_")[1]);
            
            TorlesLabel.setText("Biztos vagy benne, hogy a(z) '"+Nev+ "' nevezetű alkalmazott letiltását törlöd?" );
        }
        else if(Tipus == 14) {
            this.setTitle("Sorolás");
            torlesigenBtn.setText("Mellé");
            TorlesLabel.setText("Sorolni kell a szerelvényeket? Ha igen hova rajzolja:" );
            torlesigenBtn1.setVisible(true);
        }
        else if(Tipus == 15) {
            this.setTitle("Törlés");
            TorlesLabel.setText("Biztos vagy benne, hogy törölni akarod a '" + Nev +"' nevű elemet és a hozzá tartozó elemeket?" );
        }
        else if(Tipus == 16 || Tipus == 17 || Tipus == 18 || Tipus == 21) {
            this.setTitle("Törlés");
            TorlesLabel.setText("Biztos vagy benne, hogy törölni akarod a '" + Nev +"' nevű archívot?" );
        }
        else if(Tipus == 19) {
            this.setTitle("Frissítés");
            TorlesLabel.setText("Új frissítés érhető el, telepíti?" );
        }
        else if(Tipus == 20) {
            this.setTitle("Frissítés");
            TorlesLabel.setText("Biztosan törlöd a kijelölt termékeket?" );
        }
    }
    
    public TorlesBelso(KezeloFelulet Foablak, ArajanlatIras ablak) {
        initComponents();
        FoAblak = Foablak;
        setLocation(200, 200);
        Arajanlat = ablak;
        //FoAblak.TartalomTerulet.add(this);
        show();
        setName("Törles");
        setTitle("Árajánlat írás");
        TorlesLabel.setText("Elküdjük e-mailben az elkészített árajánlatot?" );
        Tipus = 13;
    }
    
    public TorlesBelso(KezeloFelulet Foablak, String nev, int tipus, MunkaAdatlap adatlap) {
        initComponents();
        FoAblak = Foablak;
        //FoAblak.TartalomTerulet.add(this);
        setLocation(200, 200);
        show();
        Tipus = tipus;
        setName("Törles");
        setTitle("Törlés");
        Nev = nev;
        if(Tipus == 7) {
            TorlesLabel.setText("Biztos vagy benne, hogy módosítod a '"+nev+"' munkához tartozó állapotot?" );
            Adatlap = adatlap;
            setTitle("Állapot módosítás");
        }   
    }
    
    // <editor-fold defaultstate="collapsed" desc="Generated Code">//GEN-BEGIN:initComponents
    private void initComponents() {

        TorlesLabel = new javax.swing.JLabel();
        torlesigenBtn = new javax.swing.JButton();
        torlesnemBtn = new javax.swing.JButton();
        torlesigenBtn1 = new javax.swing.JButton();

        setDefaultCloseOperation(javax.swing.WindowConstants.DISPOSE_ON_CLOSE);
        setAlwaysOnTop(true);

        TorlesLabel.setFont(new java.awt.Font("Tahoma", 2, 12)); // NOI18N
        TorlesLabel.setText("text");

        torlesigenBtn.setText("Igen");
        torlesigenBtn.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                torlesigenBtnActionPerformed(evt);
            }
        });

        torlesnemBtn.setText("Nem!");
        torlesnemBtn.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                torlesnemBtnActionPerformed(evt);
            }
        });

        torlesigenBtn1.setText("Alá");
        torlesigenBtn1.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                torlesigenBtn1ActionPerformed(evt);
            }
        });

        javax.swing.GroupLayout layout = new javax.swing.GroupLayout(getContentPane());
        getContentPane().setLayout(layout);
        layout.setHorizontalGroup(
            layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(layout.createSequentialGroup()
                .addComponent(torlesigenBtn)
                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                .addComponent(torlesigenBtn1)
                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                .addComponent(torlesnemBtn)
                .addContainerGap(352, javax.swing.GroupLayout.PREFERRED_SIZE))
            .addComponent(TorlesLabel, javax.swing.GroupLayout.DEFAULT_SIZE, 734, Short.MAX_VALUE)
        );
        layout.setVerticalGroup(
            layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(layout.createSequentialGroup()
                .addContainerGap()
                .addComponent(TorlesLabel)
                .addGap(18, 18, 18)
                .addGroup(layout.createParallelGroup(javax.swing.GroupLayout.Alignment.BASELINE)
                    .addComponent(torlesigenBtn)
                    .addComponent(torlesnemBtn)
                    .addComponent(torlesigenBtn1))
                .addContainerGap(33, Short.MAX_VALUE))
        );

        pack();
    }// </editor-fold>//GEN-END:initComponents

    private void torlesigenBtnActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_torlesigenBtnActionPerformed
        if(Tipus == 1) {
            FoAblak.mysql.AdatTorol("kategoriak", "WHERE nev='"+Nev+"'");
            FoAblak.InfoPanel("Sikeres - kategória törölve az adatbázisból!");
            FoAblak.AblakFrissit("TermekKategoria");
            FoAblak.AblakFrissit("UjTermek",1);
            FoAblak.AblakFrissit("RaktarUjAnyag",2);
            FoAblak.AblakFrissit("RaktarUjAnyagKi",2);
            FoAblak.AblakFrissit("RaktarLeltar",2);
        }
        else if(Tipus == 2) {
            FoAblak.mysql.AdatTorol("termekek", "WHERE nev='"+Nev+"'");
            FoAblak.mysql.AdatTorol("termek_arak", "WHERE termekid='"+FoAblak.mysql.Leker("termekek", "id", "WHERE nev='"+Nev+"'")+"'");
            FoAblak.mysql.AdatTorol("leltar", "WHERE termek_nev='"+Nev+"'");
            FoAblak.mysql.AdatTorol("raktar_tortenet", "WHERE termekNev='"+Nev+"'");
            FoAblak.InfoPanel("Sikeres - termék törölve az adatbázisból!");
            FoAblak.AblakFrissit("RaktarUjAnyag",2);
            FoAblak.AblakFrissit("TermekLista",2);
            FoAblak.AblakFrissit("TermekKategoria");
            FoAblak.AblakFrissit("RaktarUjAnyagKi",2);
            FoAblak.AblakFrissit("RaktarLeltar",2);
        }
        else if(Tipus == 3) {
            FoAblak.mysql.AdatTorol("beszallitok", "WHERE Nev='"+Nev+"'");
            String besz_id = FoAblak.mysql.Leker("beszallitok", "id", "WHERE Nev='"+Nev+"'");
            FoAblak.mysql.AdatTorol("termekek", "WHERE besz_id='"+besz_id +"'");
            FoAblak.mysql.AdatTorol("termek_arak", "WHERE besz_id='"+besz_id+"'");
            FoAblak.mysql.AdatTorol("leltar", "WHERE beszallito='"+besz_id+"'");
            FoAblak.InfoPanel("Sikeres - beszállitó törölve az adatbázisból!");
            FoAblak.AblakFrissit("BeszalittokLista");
            FoAblak.AblakFrissit("RaktarUjAnyag",1);
            FoAblak.AblakFrissit("TermekLista",1);
            FoAblak.AblakFrissit("TermekLista",2);
            FoAblak.AblakFrissit("UjTermek",4,Nev,"");
        }
        else if(Tipus == 4) {
            FoAblak.mysql.AdatTorol("gepjarmu", "WHERE tipus='"+Nev+"'");
            FoAblak.InfoPanel("Sikeres - gépjármű törölve az adatbázisból!");
            FoAblak.AblakFrissit("GepjarmuLista");
            FoAblak.AblakFrissit("UjNapiBejegyzes",2);
        }
        else if(Tipus == 5) {
            FoAblak.mysql.AdatTorol("munkak", "WHERE munkanev='"+Nev.split("/")[0] +"' AND munkacime='"+Nev.split("/")[1] +"'");
            FoAblak.InfoPanel("Sikeres - munka törölve az adatbázisból!");
            FoAblak.AblakFrissit("MunkaLista");
            FoAblak.AblakFrissit("UjNapiBejegyzes",1);
            //FoAblak.AblakFrissit("RaktarUjAnyagKi",1);
            FoAblak.AblakFrissit("MunkaKivalasztas",2);
        }
        else if(Tipus == 7) {
            Adatlap.AllapotMent();

        }
        else if(Tipus == 8) {
            // Feltételezzük, hogy "Nev" már megfelelően tartalmazza a szükséges adatokat !;-vel elválasztva
            String[] adatok = Nev.split("!;");
            if (adatok.length < 4) {
                // Ha nincs elegendő adat, kilépünk
                return;
            }

            String termekNev = adatok[0];
            String beszallitoNev = adatok[1];
            String nettArStr = adatok[2];
            String kivEgyseg = adatok[3];

            // Lekérjük a termék id-t és a beszállító id-t
            String termekId = FoAblak.mysql.Leker("termekek", "id", "WHERE nev='" + termekNev + "'");
            if(beszallitoNev.equals("Borota KFT")) {
                FoAblak.mysql.AdatAtir("termekek", "eladasi", "1",
                            "WHERE id='" + termekId + "'");
            }
            String besz_id = FoAblak.mysql.Leker("beszallitok", "id", "WHERE nev='" + beszallitoNev + "'");

            // Ellenőrizzük, hogy létezik-e rekord a termek_arak táblában erre a párosra
            String araId = FoAblak.mysql.Leker("termek_arak", "id", "WHERE termekid='" + termekId + "' AND besz_id='" + besz_id + "'");

            // BigDecimal érték létrehozása és két tizedesjegyre kerekítése
            BigDecimal netArBD = new BigDecimal(nettArStr).setScale(2, RoundingMode.HALF_UP);

            // Vat (AFA) értékének lekérése BigDecimal formában
            BigDecimal vat;
            try {
                vat = new BigDecimal(FoAblak.mysql.Leker("beallitasok", "ertek", "WHERE megnevezes='Afa'"));
            } catch (NumberFormatException ex) {
                vat = BigDecimal.ZERO;
            }
            vat = vat.setScale(2, RoundingMode.HALF_UP);
            // Szorzó: 1 + (vat / 100)
            BigDecimal factor = BigDecimal.ONE.add(vat.divide(new BigDecimal("100"), 10, RoundingMode.HALF_UP))
                                            .setScale(2, RoundingMode.HALF_UP);

            if (araId != null && !araId.isEmpty()) {
                // UPDATE ág: frissítjük a rekordot
                String termekEgyseg = FoAblak.mysql.Leker("termekek", "egyseg", "WHERE nev='" + termekNev + "'");
                if (termekEgyseg.equals(kivEgyseg)) {
                    // Alapértelmezett egység esetén
                    FoAblak.mysql.AdatAtir("termek_arak", "netto_ar", netArBD.toString(),
                            "WHERE termekid='" + termekId + "' AND besz_id='" + besz_id + "'");
                    // Brutto ár: netto * factor, majd kerekítés két tizedesjegyre
                    BigDecimal bruttoArBD = netArBD.multiply(factor).setScale(2, RoundingMode.HALF_UP);
                    FoAblak.mysql.AdatAtir("termek_arak", "brutto_ar", bruttoArBD.toString(),
                            "WHERE termekid='" + termekId + "' AND besz_id='" + besz_id + "'");

                    // Ellenőrizzük az "atvalto" értéket
                    String atvaltoStr = FoAblak.mysql.Leker("termekek", "atvalto", "WHERE nev='" + termekNev + "'");
                    try {
                        BigDecimal atvaltoBD = new BigDecimal(atvaltoStr);
                        if (atvaltoBD.compareTo(BigDecimal.ZERO) > 0) {
                            BigDecimal nettoAr2 = netArBD.divide(atvaltoBD, 10, RoundingMode.HALF_UP)
                                                          .setScale(2, RoundingMode.HALF_UP);
                            BigDecimal bruttoAr2 = bruttoArBD.divide(atvaltoBD, 10, RoundingMode.HALF_UP)
                                                             .setScale(2, RoundingMode.HALF_UP);
                            FoAblak.mysql.AdatAtir("termek_arak", "netto_ar2", nettoAr2.toString(),
                                    "WHERE termekid='" + termekId + "' AND besz_id='" + besz_id + "'");
                            FoAblak.mysql.AdatAtir("termek_arak", "brutto_ar2", bruttoAr2.toString(),
                                    "WHERE termekid='" + termekId + "' AND besz_id='" + besz_id + "'");
                        }
                    } catch (NumberFormatException ex) {
                        // Hibakezelés, ha az "atvalto" konvertálása nem sikerül
                    }
                } else {
                    // Ha a kiválasztott egység nem az alapértelmezett
                    FoAblak.mysql.AdatAtir("termek_arak", "netto_ar2", netArBD.toString(),
                            "WHERE termekid='" + termekId + "' AND besz_id='" + besz_id + "'");
                    BigDecimal bruttoArBD = netArBD.multiply(factor).setScale(2, RoundingMode.HALF_UP);
                    FoAblak.mysql.AdatAtir("termek_arak", "brutto_ar2", bruttoArBD.toString(),
                            "WHERE termekid='" + termekId + "' AND besz_id='" + besz_id + "'");

                    String atvaltoStr = FoAblak.mysql.Leker("termekek", "atvalto", "WHERE nev='" + termekNev + "'");
                    try {
                        BigDecimal atvaltoBD = new BigDecimal(atvaltoStr);
                        if (atvaltoBD.compareTo(BigDecimal.ZERO) > 0) {
                            BigDecimal nettoAr = netArBD.multiply(atvaltoBD).setScale(2, RoundingMode.HALF_UP);
                            BigDecimal bruttoAr = bruttoArBD.multiply(atvaltoBD).setScale(2, RoundingMode.HALF_UP);
                            FoAblak.mysql.AdatAtir("termek_arak", "netto_ar", nettoAr.toString(),
                                    "WHERE termekid='" + termekId + "' AND besz_id='" + besz_id + "'");
                            FoAblak.mysql.AdatAtir("termek_arak", "brutto_ar", bruttoAr.toString(),
                                    "WHERE termekid='" + termekId + "' AND besz_id='" + besz_id + "'");
                        }
                    } catch (NumberFormatException ex) {
                        logger.log(Level.WARNING,"Hiba az árváltoztatás során.");
                        // Hibakezelés
                    }
                }
            } else {
                // INSERT ág: nincs még rekord, beszúrjuk az újat
                String termekEgyseg = FoAblak.mysql.Leker("termekek", "egyseg", "WHERE nev='" + termekNev + "'");
                if (termekEgyseg.equals(kivEgyseg)) {
                    // Alapértelmezett egység esetén:
                    BigDecimal bruttoArBD = netArBD.multiply(factor).setScale(2, RoundingMode.HALF_UP);
                    String netto_ar = netArBD.toString();
                    String brutto_ar = bruttoArBD.toString();
                    BigDecimal atvaltoBD = BigDecimal.ZERO;
                    try {
                        String atvaltoStr = FoAblak.mysql.Leker("termekek", "atvalto", "WHERE nev='" + termekNev + "'");
                        atvaltoBD = new BigDecimal(atvaltoStr);
                    } catch (NumberFormatException ex) {
                        atvaltoBD = BigDecimal.ZERO;
                    }
                    String netto_ar2, brutto_ar2;
                    if (atvaltoBD.compareTo(BigDecimal.ZERO) > 0) {
                        BigDecimal nettoAr2 = netArBD.divide(atvaltoBD, 10, RoundingMode.HALF_UP)
                                                      .setScale(2, RoundingMode.HALF_UP);
                        BigDecimal bruttoAr2 = bruttoArBD.divide(atvaltoBD, 10, RoundingMode.HALF_UP)
                                                         .setScale(2, RoundingMode.HALF_UP);
                        netto_ar2 = nettoAr2.toString();
                        brutto_ar2 = bruttoAr2.toString();
                    } else {
                        netto_ar2 = netto_ar;
                        brutto_ar2 = brutto_ar;
                    }
                    FoAblak.mysql.UjTermekAr(termekId, besz_id, netto_ar, brutto_ar, netto_ar2, brutto_ar2);
                } else {
                    // Ha a kiválasztott egység NEM az alapértelmezett
                    BigDecimal bruttoArBD = netArBD.multiply(factor).setScale(2, RoundingMode.HALF_UP);
                    String netto_ar2 = netArBD.toString();
                    String brutto_ar2 = bruttoArBD.toString();
                    BigDecimal atvaltoBD = BigDecimal.ZERO;
                    try {
                        String atvaltoStr = FoAblak.mysql.Leker("termekek", "atvalto", "WHERE nev='" + termekNev + "'");
                        atvaltoBD = new BigDecimal(atvaltoStr);
                    } catch (NumberFormatException ex) {
                        atvaltoBD = BigDecimal.ZERO;
                    }
                    String netto_ar, brutto_ar;
                    if (atvaltoBD.compareTo(BigDecimal.ZERO) > 0) {
                        BigDecimal nettoAr = netArBD.multiply(atvaltoBD).setScale(2, RoundingMode.HALF_UP);
                        BigDecimal bruttoAr = bruttoArBD.multiply(atvaltoBD).setScale(2, RoundingMode.HALF_UP);
                        netto_ar = nettoAr.toString();
                        brutto_ar = bruttoAr.toString();
                    } else {
                        netto_ar = netto_ar2;
                        brutto_ar = brutto_ar2;
                    }
                    FoAblak.mysql.UjTermekAr(termekId, besz_id, netto_ar, brutto_ar, netto_ar2, brutto_ar2);
                }
            }



        }
        else if(Tipus == 9) {
            FoAblak.mysql.AdatAtir("alkalmazottak", "aktiv", "0", "WHERE id='"+Nev.split("!;")[1] +"'");
            FoAblak.mysql.AdatAtir("alkalmazottak", "atmentve", "0", "WHERE id='"+Nev.split("!;")[1] +"'");
            //FoAblak.AlkalmazottEll();
            FoAblak.AblakFrissit("AlkalmazottLista",1);
        }
        else if(Tipus == 10) {
            FoAblak.mysql.AdatTorol("general_kivitelezok", "WHERE nev='"+Nev+"'");
            FoAblak.InfoPanel("Sikeres - Generál törölve az adatbázisból!");
            FoAblak.AblakFrissit("GeneralLista");
        }
        else if(Tipus == 11) {
            String id = FoAblak.mysql.Leker("alkalmazottak", "id", "WHERE Nev='"+Nev+"'");
            FoAblak.mysql.AdatTorol("alkalmazottak", "WHERE id='"+id+"'");
            FoAblak.mysql.AdatTorol("eloleg", "WHERE alkid='"+id+"'");
            FoAblak.mysql.AdatTorol("kifizetesek", "WHERE alkalmazott='"+id+"'");
            FoAblak.mysql.AdatTorol("napok", "WHERE alkid='"+id+"'");
            FoAblak.mysql.AdatTorol("szabadsag", "WHERE alkid='"+id+"'");
            FoAblak.InfoPanel("Sikeres - Alkalmazott törölve az adatbázisból!");
            FoAblak.AblakFrissit("AlkalmazottLista",1);
        }
        else if(Tipus == 12) {
            FoAblak.mysql.AdatTorol("letiltas", "WHERE id='"+LetiltasID+"'");
            FoAblak.InfoPanel("Sikeres - Letiltás törölve az adatbázisból!");
            FoAblak.AblakFrissit("LetiltasokKezeles",1);
        }
        else if(Tipus == 13) {
            //ArajanlatKuldes ArajanlatKuld = new ArajanlatKuldes(FoAblak,Arajanlat);
            //ArajanlatKuldes.show();
        }
        else if(Tipus == 14) {

        }
        else if(Tipus == 15) {
            String nevRajzelem = FoAblak.mysql.Leker("rajzelem", "nev", "WHERE id='"+LetiltasID+"'");
            if ("Háttérkép".equals(nevRajzelem)) {
                FoAblak.Informacio("A „Háttérkép” mappa nem törölhető — ez a megnyitott rajz háttérképe.");
                dispose();
                return;
            }

            RajzElem elem = (RajzElem) Ablak;
            java.util.Set<Integer> ids = new java.util.HashSet<>();
            java.util.ArrayDeque<Integer> sor = new java.util.ArrayDeque<>();
            if (LetiltasID > 0) {
                ids.add(LetiltasID);
                sor.add(LetiltasID);
            }
            if (elem.FoAblak != null) {
                while (!sor.isEmpty()) {
                    int aktualis = sor.removeFirst();
                    for (RajzElem e : elem.FoAblak.Elemek) {
                        if (e == null || e.getId() <= 0 || e.mappa != aktualis) {
                            continue;
                        }
                        if (ids.add(e.getId())) {
                            sor.addLast(e.getId());
                        }
                    }
                }
            }
            elem.Torles(elem.FoAblak,LetiltasID,FoAblak);
            FoAblak.syncSoroltCsoportokForRajz(elem.FoAblak);

            final boolean falMod = elem.FoAblak != null && elem.FoAblak.falNezetMod;
            final java.util.List<Integer> torlendo = new java.util.ArrayList<>(ids);
            new javax.swing.SwingWorker<Void, Void>() {
                @Override
                protected Void doInBackground() {
                    for (Integer tid : torlendo) {
                        if (tid == null || tid <= 0) {
                            continue;
                        }
                        FoAblak.mysql.AdatTorol("rajzelem", "WHERE id='" + tid + "'");
                        if (falMod) {
                            RajzKezeles.RajzElemKapcsolatService.deleteByFalNezetElem(FoAblak.mysql, tid);
                        }
                    }
                    return null;
                }

                @Override
                protected void done() {
                    // A rajz már lokálisan frissült; a teljes ablakfrissítés itt feleslegesen blokkolná az EDT-t.
                }
            }.execute();
        }
        else if(Tipus == 16) {
            FoAblak.mysql.AdatTorol("archivBe", "WHERE nev='"+Nev+"'");
            FoAblak.Informacio("Sikeres - Archív törölve az adatbázisból!");
            FoAblak.AblakFrissit("AcrhivKivalasztoBe");
            FoAblak.AblakFrissit("RaktarUjAnyag",3);
        }
        else if(Tipus == 17) {
            FoAblak.mysql.AdatTorol("archivKi", "WHERE nev='"+Nev+"'");
            FoAblak.Informacio("Sikeres - Archív törölve az adatbázisból!");
            FoAblak.AblakFrissit("AcrhivKivalasztoKi");
            FoAblak.AblakFrissit("MunkaKivalasztas",1);
        }
        else if(Tipus == 18) {
            FoAblak.mysql.AdatTorol("archivVissza", "WHERE nev='"+Nev+"'");
            FoAblak.Informacio("Sikeres - Archív törölve az adatbázisból!");
            FoAblak.AblakFrissit("AcrhivKivalasztoVissza");
            FoAblak.AblakFrissit("MunkaKivalasztas",2);
        }
        else if(Tipus == 21) {
            FoAblak.mysql.AdatTorol("archivEladas", "WHERE nev='"+Nev+"'");
            FoAblak.Informacio("Sikeres - Archív törölve az adatbázisból!");
            FoAblak.AblakFrissit("AcrhivKivalasztoElad");
            FoAblak.AblakFrissit("MunkaKivalasztas",2);
        }
        else if(Tipus == 19) {
            // Frissítés szükséges
            if (RuntimeSupport.startUpdaterAndWaitForHealthyStart("Frissito.jar", logger)) {
                System.exit(0);
            } else {
                logger.log(Level.WARNING, "A frissitesi folyamat nem fut, a program folytatodik.");
            }
        }
        hide();
    }//GEN-LAST:event_torlesigenBtnActionPerformed

    private void torlesnemBtnActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_torlesnemBtnActionPerformed
        if(Tipus == 7) {
            //Adatlap.AllapotM = 1;
            String id = FoAblak.mysql.Leker("munkak", "id", "WHERE munkanev='"+Nev.split(" /")[0] +"' AND munkacime='"+Nev.split(" /")[1].split("/")[0] +"'");
            Adatlap.allapot.setSelectedIndex(Funkciok.SzovegSzamma(FoAblak.mysql.Leker("munkak", "allapot", "WHERE id='"+ id +"'")));
        }
        hide();
    }//GEN-LAST:event_torlesnemBtnActionPerformed

    private void torlesigenBtn1ActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_torlesigenBtn1ActionPerformed
        // TODO add your handling code here:
    }//GEN-LAST:event_torlesigenBtn1ActionPerformed

    // Variables declaration - do not modify//GEN-BEGIN:variables
    private javax.swing.JLabel TorlesLabel;
    private javax.swing.JButton torlesigenBtn;
    private javax.swing.JButton torlesigenBtn1;
    private javax.swing.JButton torlesnemBtn;
    // End of variables declaration//GEN-END:variables
}
