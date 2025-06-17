package RajzKezeles;

import java.util.logging.FileHandler;
import java.util.logging.SimpleFormatter;

import java.awt.AlphaComposite;
import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.Image;
import java.awt.RenderingHints;
import java.awt.Stroke;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.util.ArrayList;
import java.util.logging.Level;
import java.util.logging.Logger;
import javax.imageio.ImageIO;
import javax.swing.ImageIcon;
import javax.swing.JLabel;

public class TervRajz extends JLabel {
    private static final Logger logger = Logger.getLogger(TervRajz.class.getName());
    static {
        try {
            FileHandler fh = new FileHandler("log/application.log", 5 * 1024 * 1024, 5, true);
            fh.setFormatter(new SimpleFormatter());
            logger.addHandler(fh);
        } catch (IOException e) {
            logger.log(Level.SEVERE, "Hiba történt a logger FileHandler inicializálása közben", e);
        }
    }


        int width;
        //public int megjelenit = 1;
        public int folyamatos = 0;
        ImageIcon icon;
        public int X1 = 0;
        public int X2 = 0;
        public int Y1 = 0;
        public int Y2 = 0;
        public int szelesseg = 25;
        public int hosszusag = 25;
        public double Oszto = 1.0;
        //Gyári szín lista
        public ArrayList<Color> Szinek = new ArrayList<Color>();
        public ArrayList<String> SzinekN = new ArrayList<String>();
        
        //Lista az elemekről
        public ArrayList<RajzElem> Elemek = new ArrayList<RajzElem>();
        
        public TervRajz(int width) {
            this.width = width;
        }
        public TervRajz() {
            Color Szin = new Color(128, 0, 0);
            Szinek.add(Szin);
            SzinekN.add("Gesztenyebarna");
            
            Szin = new Color(0, 128, 0);
            Szinek.add(Szin);
            SzinekN.add("Zöld");
            
            Szin = new Color(128, 128, 0);
            Szinek.add(Szin);
            SzinekN.add("Olajzöld");
            
            Szin = new Color(0, 0, 128);
            Szinek.add(Szin);
            SzinekN.add("Sötétkék");
            
            Szin = new Color(128, 0, 128);
            Szinek.add(Szin);
            SzinekN.add("Püspöklila");
            
            Szin = new Color(0, 128, 128);
            Szinek.add(Szin);
            SzinekN.add("Pávakék");
            
            Szin = new Color(128, 128, 128);
            Szinek.add(Szin);
            SzinekN.add("Szürke");
            
            Szin = new Color(192, 192, 192);
            Szinek.add(Szin);
            SzinekN.add("Ezüst");
            
            Szin = new Color(255, 0, 0);
            Szinek.add(Szin);
            SzinekN.add("Piros");
            
            Szin = new Color(0, 255, 0);
            Szinek.add(Szin);
            SzinekN.add("Világoszöld");
            
            Szin = new Color(255, 255, 0);
            Szinek.add(Szin);
            SzinekN.add("Sárga");
            
            Szin = new Color(0, 0, 255);
            Szinek.add(Szin);
            SzinekN.add("Kék");
            
            Szin = new Color(255, 0, 255);
            Szinek.add(Szin);
            SzinekN.add("Világoslila");
            
            Szin = new Color(0, 255, 255);
            Szinek.add(Szin);
            SzinekN.add("Akvamarinkék");
            
            Szin = new Color(255, 165, 0);
            Szinek.add(Szin);
            SzinekN.add("Narancssárga");
        }

        private BufferedImage atmeretez(BufferedImage eredeti, int ujSzelesseg, int ujMagassag) {
            BufferedImage ujKep = new BufferedImage(ujSzelesseg, ujMagassag, BufferedImage.TYPE_INT_ARGB);
            Graphics2D g2d = ujKep.createGraphics();

            g2d.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BICUBIC);
            g2d.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2d.setRenderingHint(RenderingHints.KEY_RENDERING, RenderingHints.VALUE_RENDER_QUALITY);

            g2d.drawImage(eredeti, 0, 0, ujSzelesseg, ujMagassag, null);
            g2d.dispose();
            return ujKep;
        }

        
      public RajzElem LekerElem(int x, int y) {
            RajzElem vissza = null;
            double tolerancia = 5.0; // Ekkora távolságon belül elfogadjuk a kattintást

            for (RajzElem elem : this.Elemek) {
                double X1 = elem.EgyenesX1 * Oszto;
                double Y1 = elem.EgyenesY1 * Oszto;
                double X2 = elem.EgyenesX2 * Oszto;
                double Y2 = elem.EgyenesY2 * Oszto;

                if (pontKozelebbVanEgyeneshez(x, y, X1, Y1, X2, Y2, tolerancia)) {
                    vissza = elem; // Ha több elem is van, az utolsót adja vissza
                }
            }
            return vissza;
        }

        /**
         * Ellenőrzi, hogy a (x, y) pont az (X1, Y1) - (X2, Y2) egyeneshez elég közel van-e
         */
        private boolean pontKozelebbVanEgyeneshez(int x, int y, double X1, double Y1, double X2, double Y2, double tolerancia) {
            double ABx = X2 - X1;
            double ABy = Y2 - Y1;
            double APx = x - X1;
            double APy = y - Y1;

            // Kiszámítjuk a vetületet az egyenesre
            double AB_AP_dot = (ABx * APx + ABy * APy) / (ABx * ABx + ABy * ABy);

            // Ha a vetület az egyenes szakaszon kívül esik, nem jó
            if (AB_AP_dot < 0 || AB_AP_dot > 1) {
                return false;
            }

            // Vetített pont koordinátái
            double vetitettX = X1 + AB_AP_dot * ABx;
            double vetitettY = Y1 + AB_AP_dot * ABy;

            // Távolság a kattintási pont és a vetített pont között
            double tavolsag = Math.sqrt((x - vetitettX) * (x - vetitettX) + (y - vetitettY) * (y - vetitettY));

            // Ha a távolság kisebb, mint a tolerancia, akkor az egyenesre kattintottunk
            return tavolsag <= tolerancia;
        }

        
        @Override
        protected void paintComponent(Graphics g) {
            super.paintComponent(g);
            g.setColor(Color.RED);
            Graphics2D g2d = (Graphics2D) g;
            // Anti-aliasing bekapcsolása a simább megjelenésért
            g2d.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);

                for(int a = 0; a < Elemek.size(); a++) {
                    if(Elemek.get(a).Megjelenit) {
                        if((Elemek.get(a).Tipus == 1 || Elemek.get(a).Tipus == 2) && Elemek.get(a).Megjelenit) {
                            // Az eredeti háttérképről származó koordináták
                            int eredetiX1 = Elemek.get(a).EgyenesX1;
                            int eredetiY1 = Elemek.get(a).EgyenesY1;
                            int eredetiX2 = Elemek.get(a).EgyenesX2;
                            int eredetiY2 = Elemek.get(a).EgyenesY2;

                            // Új koordináták kiszámítása az aktuális nagyítás szerint
                            int ujX1 = (int) Math.round(eredetiX1 * Oszto);
                            int ujY1 = (int) Math.round(eredetiY1 * Oszto);
                            int ujX2 = (int) Math.round(eredetiX2 * Oszto);
                            int ujY2 = (int) Math.round(eredetiY2 * Oszto);

                            // Vonalkirajzolás az új koordinátákkal
                            
                            
                            g2d.setStroke(new BasicStroke(3));
                            g2d.setColor(Elemek.get(a).Szin);
                            g2d.drawLine(ujX1, ujY1, ujX2, ujY2);
                            
                            if(Elemek.get(a).Kivalasztott == 1) {
                                // Feltételezzük, hogy ujX1, ujY1, ujX2, ujY2 a vonal végpontjai.
                                int dx = ujX2 - ujX1;
                                int dy = ujY2 - ujY1;
                                double length = Math.sqrt(dx * dx + dy * dy);
                                double offset = 10; // 10 pixel távolság

                                // Normálvektor (a vonalra merőleges) kiszámítása, majd normalizálás és megszorozás 10-zel:
                                double nx = -dy / length * offset;
                                double ny = dx / length * offset;

                                // A téglalap csúcsainak kiszámítása:
                                double x1p = ujX1 + nx;
                                double y1p = ujY1 + ny;
                                double x2p = ujX2 + nx;
                                double y2p = ujY2 + ny;
                                double x3p = ujX2 - nx;
                                double y3p = ujY2 - ny;
                                double x4p = ujX1 - nx;
                                double y4p = ujY1 - ny;

                                // Kerekítjük az értékeket (vagy int típusúvá alakítjuk)
                                int[] xPoints = {
                                    (int)Math.round(x1p),
                                    (int)Math.round(x2p),
                                    (int)Math.round(x3p),
                                    (int)Math.round(x4p)
                                };
                                int[] yPoints = {
                                    (int)Math.round(y1p),
                                    (int)Math.round(y2p),
                                    (int)Math.round(y3p),
                                    (int)Math.round(y4p)
                                };

                                // Beállítjuk a szaggatott vonalstílust:
                                float[] dashPattern = {5.0f, 5.0f}; // 5 pixel szaggatott, 5 pixel hézag
                                BasicStroke dashed = new BasicStroke(
                                        1.0f,                         // vonalvastagság (1 pixel)
                                        BasicStroke.CAP_BUTT,
                                        BasicStroke.JOIN_MITER,
                                        10.0f,
                                        dashPattern,
                                        0.0f
                                );

                                Stroke originalStroke = g2d.getStroke(); // Eredeti stroke elmentése
                                g2d.setStroke(dashed);
                                g2d.setColor(Color.BLACK); // a téglalap színe
                                g2d.drawPolygon(xPoints, yPoints, 4);
                                g2d.setStroke(originalStroke); // visszaállítjuk az eredeti stroke-ot
                            }

                        }
                        else if(Elemek.get(a).Tipus == 3) {
                            int eredetiX1 = Elemek.get(a).EgyenesX1;
                            int eredetiY1 = Elemek.get(a).EgyenesY1;
                            int eredetiX2 = Elemek.get(a).EgyenesX2;
                            int eredetiY2 = Elemek.get(a).EgyenesY2;

                            // Új koordináták kiszámítása az aktuális nagyítás szerint
                            int ujX1 = (int) Math.round(eredetiX1 * Oszto);
                            int ujY1 = (int) Math.round(eredetiY1 * Oszto);
                            int ujX2 = (int) Math.round(eredetiX2 * Oszto);
                            int ujY2 = (int) Math.round(eredetiY2 * Oszto);

                            // Vonalkirajzolás az új koordinátákkal
                            
                            
                            g2d.setStroke(new BasicStroke(3));
                            g.setColor(Elemek.get(a).Szin);
                            int hossz1 = ujX1 -ujX2;
                            if (hossz1 < 0) {
                                hossz1 = hossz1 * (-1);
                            }

                            int hossz2 = ujY1 - ujY2;
                            if (hossz2 < 0) {
                                hossz2 = hossz2 * (-1);
                            }
                            g2d.drawRect(ujX1, ujY1, hossz1, hossz2);
                            if(Elemek.get(a).Kivalasztott == 1) {
                                g2d.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, 0.5f));
                                g2d.fillRect(ujX1, ujY1, hossz1, hossz2);
                                g2d.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, 1f));
                            }
                            
                        }
                        else if(Elemek.get(a).Tipus == 4) {//Ikon elem
                            int eredetiX1 = Elemek.get(a).EgyenesX1;
                            int eredetiY1 = Elemek.get(a).EgyenesY1;
                            int eredetiX2 = Elemek.get(a).EgyenesX2;
                            int eredetiY2 = Elemek.get(a).EgyenesY2;

                            // Új koordináták kiszámítása az aktuális nagyítás szerint
                            int ujX1 = (int) Math.round(eredetiX1 * Oszto);
                            int ujY1 = (int) Math.round(eredetiY1 * Oszto);
                            int szelessegI = (int) Math.round(eredetiX2 * Oszto);
                            int hosszusagI = (int) Math.round(eredetiY2 * Oszto);
                            
                            if (Elemek.get(a).Kivalasztott == 1) {
                                // Az ikon határai
                                int borderPadding = 5; // Extra térköz a kijelöléshez
                                int rectX = ujX1 - borderPadding;
                                int rectY = ujY1 - borderPadding;
                                int rectWidth = szelessegI + 2 * borderPadding;
                                int rectHeight = hosszusagI + 2 * borderPadding;

                                // Szaggatott vonal beállítása
                                float[] dashPattern = {5.0f, 5.0f}; // 5 pixel vonal, 5 pixel hézag
                                BasicStroke dashed = new BasicStroke(
                                        2.0f,                         // vonalvastagság
                                        BasicStroke.CAP_BUTT,
                                        BasicStroke.JOIN_MITER,
                                        10.0f,
                                        dashPattern,
                                        0.0f
                                );

                                Stroke originalStroke = g2d.getStroke(); // Elmentjük az eredeti stroke-ot
                                g2d.setStroke(dashed);
                                g2d.setColor(Color.BLACK); // Kijelölő keret színe

                                // Téglalap kirajzolása az ikon köré
                                g2d.drawRect(rectX, rectY, rectWidth, rectHeight);

                                g2d.setStroke(originalStroke); // Visszaállítjuk az eredeti stroke-ot
                            }
                            //g.setColor(Elemek.get(a).Szin);
                            
                            //logger.info(icon.getImage()+"\r\n");
                            BufferedImage img = null;
                            try {
                                img = ImageIO.read(getClass().getResource("/Kepek/Villamos_icon/101.png"));
                                BufferedImage nagyobbKep = atmeretez(img, szelessegI, hosszusagI);
                                BufferedImage szinezettKep = this.arnyaltAtszinez(nagyobbKep, Elemek.get(a).Szin);
                                g2d.drawImage(szinezettKep, ujX1, ujY1, null);
                            } catch (IOException ex) {
                                Logger.getLogger(TervRajz.class.getName()).log(Level.SEVERE, null, ex);
                            }


                            g2d.drawImage(this.atmeretez(img, szelessegI, hosszusagI), ujX1, ujY1, null);
                            logger.info("lefut rajz\r\n");
                        }
                        
                        /*
                        else if(Elemek.get(a).Tipus == 3) {
                            g.setColor(Elemek.get(a).Szin);
                            BufferedImage img = null;
                            try {
                                img = ImageIO.read(getClass().getResource("/Kepek/Villamos_icon/101.png"));
                            } catch (IOException ex) {
                                Logger.getLogger(TervRajz.class.getName()).log(Level.SEVERE, null, ex);
                            }

                            /*BufferedImage uj = new BufferedImage(img.getWidth(), img.getHeight(),
                            BufferedImage.TRANSLUCENT);
                            Graphics2D graphics = img.createGraphics(); 
                            Color newColor =  Elemek.get(a).Szin;
                            graphics.setXORMode(newColor);
                            graphics.drawImage(img, null, 0, 0);
                            graphics.dispose();*//*
                            String data = "1";

                            g.drawString(data, (int) Math.round(Elemek.get(a).EgyenesX1*Oszto), (int) Math.round(Elemek.get(a).EgyenesY1*Oszto));
                            //int teszt = (int) Math.round(1.1);
                            g.drawImage(atmeretez(img,szelesseg,hosszusag), (int) Math.round(Elemek.get(a).EgyenesX1*Oszto), (int) Math.round(Elemek.get(a).EgyenesY1*Oszto), null);
                            g.drawRect((int) Math.round(Elemek.get(a).EgyenesX1*Oszto), (int) Math.round(Elemek.get(a).EgyenesY1*Oszto), szelesseg, hosszusag);
                        }*/
                    }
                }
            
            g.setColor(Color.BLUE);
            if(folyamatos == 1) {
                g.drawLine(X1, Y1, X2, Y2);
            }
            if(folyamatos == 2) {
                int hossz1 = X1 - X2;
                if (hossz1 < 0) {
                    hossz1 = hossz1 * (-1);
                }

                int hossz2 = Y1 - Y2;
                if (hossz2 < 0) {
                    hossz2 = hossz2 * (-1);
                }
                g.drawRect(X1, Y1, hossz1, hossz2);
            }
            if(folyamatos == 3) {
                //logger.info(icon.getImage()+"\r\n");
                BufferedImage img = null;
                try {
                    img = ImageIO.read(getClass().getResource("/Kepek/Villamos_icon/101.png"));
                } catch (IOException ex) {
                    Logger.getLogger(TervRajz.class.getName()).log(Level.SEVERE, null, ex);
                }

                BufferedImage uj = new BufferedImage(img.getWidth(), img.getHeight(),
                        BufferedImage.TRANSLUCENT);
                //Graphics2D graphics = img.createGraphics();
                //Color newColor =  Elemek.get(a).Szin;
                //graphics.setXORMode(newColor);
                g2d.drawImage(this.atmeretez(img, szelesseg, hosszusag), X1, Y1, null);
            }
            g.dispose();
        }
        
        private BufferedImage arnyaltAtszinez(BufferedImage eredeti, Color ujSzin) {
            BufferedImage ujKep = new BufferedImage(eredeti.getWidth(), eredeti.getHeight(), BufferedImage.TYPE_INT_ARGB);
            for (int x = 0; x < eredeti.getWidth(); x++) {
                for (int y = 0; y < eredeti.getHeight(); y++) {
                    int p = eredeti.getRGB(x, y);
                    int alfa = (p >> 24) & 0xff; // Átlátszóság megőrzése

                    if (alfa > 0) {
                        int piros = (p >> 16) & 0xff;
                        int zold = (p >> 8) & 0xff;
                        int kek = p & 0xff;

                        // Az eredeti szín fényerejének kiszámítása
                        int szurke = (piros + zold + kek) / 3;

                        // Az új szín keverése a fényerővel
                        int ujPiros = (ujSzin.getRed() * szurke) / 255;
                        int ujZold = (ujSzin.getGreen() * szurke) / 255;
                        int ujKek = (ujSzin.getBlue() * szurke) / 255;

                        int ujSz = (alfa << 24) | (ujPiros << 16) | (ujZold << 8) | ujKek;
                        ujKep.setRGB(x, y, ujSz);
                    } else {
                        ujKep.setRGB(x, y, p);
                    }
                }
            }
            return ujKep;
        }

        private BufferedImage atszinezKep(BufferedImage eredeti, Color ujSzin) {
            BufferedImage ujKep = new BufferedImage(eredeti.getWidth(), eredeti.getHeight(), BufferedImage.TRANSLUCENT);
            for (int x = 0; x < eredeti.getWidth(); x++) {
                for (int y = 0; y < eredeti.getHeight(); y++) {
                    int p = eredeti.getRGB(x, y);
                    int alfa = (p >> 24) & 0xff; // Átlátszóság megőrzése
                    if (alfa > 0) { // Csak a nem teljesen átlátszó pixeleket színezzük át
                        ujKep.setRGB(x, y, ujSzin.getRGB());
                    } else {
                        ujKep.setRGB(x, y, p);
                    }
                }
            }
            return ujKep;
        }

        public void EgyenesRajzol(int x1, int x2, int y1, int y2) {
            Graphics g = this.getGraphics();
            super.paintComponent(g);
            g.setColor(Color.BLACK);
            g.drawLine(0, 0, getWidth(), getHeight());
            g.dispose();
        }

}
