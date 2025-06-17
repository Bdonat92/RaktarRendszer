package FoSzal;

import java.util.logging.Logger;
import java.util.logging.Level;
import java.util.logging.FileHandler;
import java.util.logging.SimpleFormatter;
import java.io.IOException;


import java.awt.Dimension;
import java.awt.Image;
import java.awt.Toolkit;
import java.util.TimerTask;
import javax.swing.ImageIcon;
import javax.swing.JFrame;


public class Betolto extends javax.swing.JFrame {
    private static final Logger logger = Logger.getLogger(Betolto.class.getName());
    static {
        try {
            FileHandler fh = new FileHandler("log/application.log", 5 * 1024 * 1024, 5, true);
            fh.setFormatter(new SimpleFormatter());
            logger.addHandler(fh);
        } catch (IOException e) {
            logger.log(Level.SEVERE, "Hiba történt a logger FileHandler inicializálása közben", e);
        }
    }


    KezeloFelulet ablak;
    
    private final java.util.Timer idozito1 = new java.util.Timer();
    public Betolto() {
        initComponents();
        Image img = new ImageIcon(getClass().getResource("/Kepek/Database.png")).getImage();
        this.setIconImage(img);
        AblakKozepre(this);
        KesleltetIndit(this);
        
        ablak = new KezeloFelulet();
    }
    
    public void KesleltetIndit(Betolto ablak2) {
            TimerTask Futtatas = new TimerTask() {

                private int TeljesDarab = 1;

                @Override
                public void run() {
                    if (TeljesDarab-- > 0) {
                    } else {
                        cancel();
                    }
                }

                @Override
                public boolean cancel() {
                    ablak2.setVisible(false);
                    ablak.setVisible(true);
                    ablak.setExtendedState(JFrame.MAXIMIZED_BOTH);
                    /*if(ablak.Szerver == 1) {
                        ablak.Drive.VisszaIroLeker();
                    }*/
                    return super.cancel();
                }
            };
            idozito1.schedule(Futtatas, 3000, 1);
    }
    
    public static void AblakKozepre(JFrame ablak) {
        Dimension dim = Toolkit.getDefaultToolkit().getScreenSize();

        int w = ablak.getSize().width;
        int h = ablak.getSize().height;

        int x = (dim.width - w) / 2;
        int y = (dim.height - h) / 2;

        ablak.setLocation(x, (y - (int) (y * 0.6)));
    }
    @SuppressWarnings("unchecked")
    // <editor-fold defaultstate="collapsed" desc="Generated Code">//GEN-BEGIN:initComponents
    private void initComponents() {

        jLabel1 = new javax.swing.JLabel();

        setDefaultCloseOperation(javax.swing.WindowConstants.EXIT_ON_CLOSE);
        setTitle("Borota - Vállalkozói adatbázis");
        setAlwaysOnTop(true);
        setUndecorated(true);
        setResizable(false);

        jLabel1.setIcon(new javax.swing.ImageIcon(getClass().getResource("/Kepek/betolt.gif"))); // NOI18N

        javax.swing.GroupLayout layout = new javax.swing.GroupLayout(getContentPane());
        getContentPane().setLayout(layout);
        layout.setHorizontalGroup(
            layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addComponent(jLabel1, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE)
        );
        layout.setVerticalGroup(
            layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addComponent(jLabel1, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE)
        );

        pack();
    }// </editor-fold>//GEN-END:initComponents
    // Variables declaration - do not modify//GEN-BEGIN:variables
    private javax.swing.JLabel jLabel1;
    // End of variables declaration//GEN-END:variables
}
