package RakarKezeles;

import FoSzal.KezeloFelulet;
import FoSzal.Mysql;
import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.logging.Level;
import java.util.logging.Logger;

public class RaktarModositas {
    private static final Logger logger = Logger.getLogger(RaktarModositas.class.getName());
    private KezeloFelulet foAblak;
    private Mysql mysql;
    
    public RaktarModositas(KezeloFelulet foAblak) {
        this.foAblak = foAblak;
        this.mysql = foAblak.mysql;
    }
    
    public void modositTortenet(int raktarId, BigDecimal ujErtek) {
        Connection conn = null;
        PreparedStatement psSelectOld = null;
        PreparedStatement psUpdateTortenet = null;
        PreparedStatement psUpdateLeltar = null;
        try {
            conn = mysql.getConnection();
            conn.setAutoCommit(false);
            
            // 1. Lekérjük a raktári történet jelenlegi értékét és a Tipus oszlopot
            String sqlSelect = "SELECT ertek, Tipus FROM raktar_tortenet WHERE id = ?";
            psSelectOld = conn.prepareStatement(sqlSelect);
            psSelectOld.setInt(1, raktarId);
            ResultSet rs = psSelectOld.executeQuery();
            BigDecimal oldErtek = BigDecimal.ZERO;
            int tipus = 1; // alapértelmezett érték (például 1)
            if (rs.next()) {
                oldErtek = rs.getBigDecimal("ertek");
                tipus = rs.getInt("Tipus");
            }
            rs.close();
            
            // 2. Kiszámoljuk a különbséget az új és a régi érték között
            BigDecimal kulonbseg = ujErtek.subtract(oldErtek);
            
            // 3. Frissítjük a raktári történet rekordját az új értékre
            String sqlTortenet = "UPDATE raktar_tortenet SET ertek = ? WHERE id = ?";
            psUpdateTortenet = conn.prepareStatement(sqlTortenet);
            psUpdateTortenet.setBigDecimal(1, ujErtek);
            psUpdateTortenet.setInt(2, raktarId);
            int rowsTortenet = psUpdateTortenet.executeUpdate();
            
            // 4. A leltár értékénél érvényesítjük a számított különbséget,
            //    figyelembe véve a Tipus oszlop értékét:
            //    - Ha Tipus 1 vagy 3, akkor hozzá kell adni a különbséget.
            //    - Ha Tipus 2, akkor ki kell vonni a különbséget.
            String sqlLeltar;
            if (tipus == 2) {
                sqlLeltar = "UPDATE leltar SET ertek = ertek - ? WHERE raktar_id = ?";
            } else {
                sqlLeltar = "UPDATE leltar SET ertek = ertek + ? WHERE raktar_id = ?";
            }
            
            psUpdateLeltar = conn.prepareStatement(sqlLeltar);
            psUpdateLeltar.setBigDecimal(1, kulonbseg);
            psUpdateLeltar.setInt(2, raktarId);
            int rowsLeltar = psUpdateLeltar.executeUpdate();
            
            conn.commit();
            logger.info("Frissítés sikeres. raktar_tortenet módosítva: " + rowsTortenet 
                        + ", leltar módosítva: " + rowsLeltar);
        } catch (SQLException ex) {
            try {
                if (conn != null) {
                    conn.rollback();
                }
            } catch (SQLException rollbackEx) {
                logger.log(Level.SEVERE, "Rollback hiba", rollbackEx);
            }
            logger.log(Level.SEVERE, "Hiba a raktári történet módosítása során", ex);
        } finally {
            try {
                if (psSelectOld != null) {
                    psSelectOld.close();
                }
                if (psUpdateTortenet != null) {
                    psUpdateTortenet.close();
                }
                if (psUpdateLeltar != null) {
                    psUpdateLeltar.close();
                }
                if (conn != null) {
                    conn.close();
                }
            } catch (SQLException ex) {
                logger.log(Level.SEVERE, "Zárási hiba", ex);
            }
        }
    }
}
