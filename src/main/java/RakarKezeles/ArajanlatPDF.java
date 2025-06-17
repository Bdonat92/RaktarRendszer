package RakarKezeles;

import com.itextpdf.text.Document;
import com.itextpdf.text.DocumentException;
import com.itextpdf.text.PageSize;
import com.itextpdf.text.Paragraph;
import com.itextpdf.text.Phrase;
import com.itextpdf.text.Element;
import com.itextpdf.text.pdf.PdfPCell;
import com.itextpdf.text.pdf.PdfPTable;
import com.itextpdf.text.pdf.PdfWriter;

import javax.swing.JTable;
import javax.swing.table.TableModel;
import java.awt.Desktop;
import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;

public class ArajanlatPDF {

    private String outputFilePath;
    private Document document;
    private PdfWriter writer;

    /**
     * Konstruktor, ami egy JTable adatai alapján generál PDF-et.
     *
     * @param table           A JTable, amelynek adataiból a PDF-et készítjük.
     * @param outputDirectory Az a könyvtár, ahová a PDF mentésre kerül.
     */
    public ArajanlatPDF(JTable table, String outputDirectory) {
        // Véletlenszerű fájlnevet generálunk, hogy ne legyen ütközés
        int randomInt = (int) (Math.random() * 100000);
        outputFilePath = outputDirectory + File.separator + "Arajanlat_" + randomInt + ".pdf";

        try {
            // Dokumentum létrehozása A4-es oldalmérettel
            document = new Document(PageSize.A4);
            writer = PdfWriter.getInstance(document, new FileOutputStream(outputFilePath));
            document.open();

            // Fejléc: Árajánlat
            Paragraph header = new Paragraph("Árajánlat");
            header.setAlignment(Element.ALIGN_CENTER);
            document.add(header);
            document.add(new Paragraph(" ")); // üres sor a tagoláshoz

            // A JTable-ből gyűjtött adatok alapján létrehozzuk a PDF táblázatot,
            // figyelembe véve, hogy az utolsó oszlop (törlés ikon) nem jelenik meg.
            addTableFromJTable(table);

            // A 6. (index: 5) és 7. (index: 6) oszlop összegzésének beillesztése
            addSummaryFromTable(table);

            document.close();

            // A generált PDF megnyitása az alapértelmezett PDF-olvasóban
            Desktop.getDesktop().open(new File(outputFilePath));

        } catch (DocumentException | IOException e) {
            e.printStackTrace();
        }
    }

    /**
     * A JTable adatainak átmásolása egy PdfPTable-be, az utolsó oszlop kihagyásával.
     *
     * @param table A forrás JTable.
     * @throws DocumentException Ha hiba lép fel a dokumentumba írás során.
     */
    private void addTableFromJTable(JTable table) throws DocumentException {
        TableModel model = table.getModel();
        // Az utolsó oszlop (törlés ikon) kihagyása: csak a printableColumns = model.getColumnCount() - 1 oszlopot vesszük
        int printableColumns = model.getColumnCount() - 1;
        PdfPTable pdfTable = new PdfPTable(printableColumns);
        pdfTable.setWidthPercentage(100);

        // Fejléc létrehozása (az utolsó oszlop nélkül)
        for (int i = 0; i < printableColumns; i++) {
            PdfPCell headerCell = new PdfPCell(new Phrase(model.getColumnName(i)));
            headerCell.setHorizontalAlignment(Element.ALIGN_CENTER);
            pdfTable.addCell(headerCell);
        }

        // Sorok hozzáadása (az utolsó oszlop kihagyásával)
        int numRows = model.getRowCount();
        for (int row = 0; row < numRows; row++) {
            for (int col = 0; col < printableColumns; col++) {
                Object cellValue = model.getValueAt(row, col);
                String cellText = cellValue == null ? "" : cellValue.toString();

                // Ha a mértékegység HTML formázott (pl. "<html>m<sup>2</sup></html>"), azt helyettesítjük "m²"-vel.
                if (cellText.toLowerCase().contains("<html>") && cellText.toLowerCase().contains("<sup>")) {
                    // Töröljük az összes felesleges whitespace-t, hogy egységes legyen a minta
                    String cleanText = cellText.replaceAll("\\s+", "");
                    if (cleanText.equalsIgnoreCase("<html>m<sup>2</sup></html>")) {
                        cellText = "m²";
                    } else {
                        // Alternatív megoldás: eltávolítjuk az HTML tageket
                        cellText = cellText.replaceAll("(?i)<html>", "")
                                           .replaceAll("(?i)</html>", "")
                                           .replaceAll("(?i)<sup>", "")
                                           .replaceAll("(?i)</sup>", "");
                    }
                }

                PdfPCell cell = new PdfPCell(new Phrase(cellText));
                cell.setHorizontalAlignment(Element.ALIGN_CENTER);
                pdfTable.addCell(cell);
            }
        }

        document.add(pdfTable);
    }


    /**
     * Összegzi a 6. és 7. oszlop (index: 5 és 6) értékeit, majd a PDF végén megjeleníti az összesített nettó és bruttó árakat.
     *
     * @param table A forrás JTable, amelynek adatait összegzzük.
     * @throws DocumentException Ha hiba lép fel a dokumentum írása során.
     */
    private void addSummaryFromTable(JTable table) throws DocumentException {
        TableModel model = table.getModel();

        // Feltételezzük, hogy a 6. oszlop (index 5) a teljes nettó árat, a 7. oszlop (index 6) a teljes bruttó árat tartalmazza.
        int netPriceCol = 5;   // 6. oszlop
        int grossPriceCol = 6; // 7. oszlop
        double totalNet = 0.0;
        double totalGross = 0.0;
        int numRows = model.getRowCount();

        for (int row = 0; row < numRows; row++) {
            // Nettó ár értékének beolvasása
            Object netObj = model.getValueAt(row, netPriceCol);
            if (netObj != null) {
                String netStr = netObj.toString().replaceAll("[^0-9.]", ""); // eltávolítja a nem számjegyeket
                try {
                    totalNet += Double.parseDouble(netStr);
                } catch (NumberFormatException e) {
                    // Hibás vagy nem numerikus érték esetén kihagyjuk
                }
            }
            // Bruttó ár értékének beolvasása
            Object grossObj = model.getValueAt(row, grossPriceCol);
            if (grossObj != null) {
                String grossStr = grossObj.toString().replaceAll("[^0-9.]", "");
                try {
                    totalGross += Double.parseDouble(grossStr);
                } catch (NumberFormatException e) {
                    // Hibás érték esetén kihagyjuk
                }
            }
        }

        // Összesítő sor hozzáadása a PDF-hez
        Paragraph summary = new Paragraph("Összesen nettó: " + totalNet + " Ft    |    Összesen bruttó: " + totalGross + " Ft");
        summary.setAlignment(Element.ALIGN_RIGHT);
        summary.setSpacingBefore(10);
        document.add(summary);
    }

    /**
     * Visszaadja a generált PDF fájl elérési útját.
     *
     * @return A PDF elérési útja.
     */
    public String getOutputFilePath() {
        return outputFilePath;
    }
}
