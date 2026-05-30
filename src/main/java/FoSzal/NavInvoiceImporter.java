package FoSzal;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.util.List;
import java.util.logging.Level;
import java.util.logging.Logger;

public class NavInvoiceImporter {
    private static final Logger logger = Logger.getLogger(NavInvoiceImporter.class.getName());

    /**
     * Lekéri a NAV-tól az aktuális bejövő számlákat és eltárolja őket a
     * nav_invoice_queue táblába ellenőrzésre.
     */
    public static void importInvoices(Mysql mysql) {
        try {
            String token = NavInvoiceFetcher.getApiToken();
            // Példaként az aktuális napra kérünk le adatokat
            List<Invoice> invoices = NavInvoiceFetcher.getInvoices(token, "2025-06-11", "2025-06-21");
            for (Invoice inv : invoices) {
                List<InvoiceLine> lines = NavInvoiceFetcher.getInvoiceData(token, inv.getInvoiceNumber());
                for (InvoiceLine line : lines) {
                    insertLine(mysql, inv.getInvoiceNumber(), line);
                }
            }
        } catch (Exception ex) {
            logger.log(Level.SEVERE, "Hiba a NAV számlák importálása közben", ex);
        }
    }

    private static void insertLine(Mysql mysql, String invoiceNumber, InvoiceLine line) {
        String sql = "INSERT INTO nav_invoice_queue " +
                "(invoice_number, line_index, product_code, product_description, quantity, unit_price, total_amount, processed) " +
                "VALUES (?, ?, ?, ?, ?, ?, ?, 0)";
        try (Connection conn = mysql.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, invoiceNumber);
            ps.setInt(2, line.getLineIndex());
            ps.setString(3, line.getProductCode());
            ps.setString(4, line.getProductDescription());
            ps.setDouble(5, line.getQuantity());
            ps.setDouble(6, line.getUnitPrice());
            ps.setDouble(7, line.getTotalAmount());
            ps.executeUpdate();
        } catch (Exception e) {
            logger.log(Level.SEVERE, "Nem sikerült rögzíteni az invoice sort", e);
        }
    }
}