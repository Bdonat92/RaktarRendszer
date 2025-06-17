package RakarKezeles;

import FoSzal.Funkciok;
import FoSzal.KezeloFelulet;
import java.util.logging.FileHandler;
import java.util.logging.SimpleFormatter;
import java.io.IOException;

import com.itextpdf.text.BaseColor;
import com.itextpdf.text.Chunk;
import com.itextpdf.text.Document;
import com.itextpdf.text.DocumentException;
import com.itextpdf.text.Element;
import com.itextpdf.text.Font;
import com.itextpdf.text.PageSize;
import com.itextpdf.text.Paragraph;
import com.itextpdf.text.Phrase;
import com.itextpdf.text.pdf.PdfAction;
import com.itextpdf.text.pdf.PdfDestination;
import com.itextpdf.text.pdf.PdfPCell;
import com.itextpdf.text.pdf.PdfPTable;
import com.itextpdf.text.pdf.PdfWriter;
import java.awt.Desktop;
import java.io.File;
import java.io.FileOutputStream;
import java.sql.DriverManager;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.logging.Level;
import java.util.logging.Logger;

public class AnyagKiPDF {
    private static final Logger logger = Logger.getLogger(AnyagKiPDF.class.getName());
    static {
        try {
            FileHandler fh = new FileHandler("log/application.log", 5 * 1024 * 1024, 5, true);
            fh.setFormatter(new SimpleFormatter());
            logger.addHandler(fh);
        } catch (IOException e) {
            logger.log(Level.SEVERE, "Hiba történt a logger FileHandler inicializálása közben", e);
        }
    }
    
    String FILE = "";
    private static Font nagysorkoz = new Font(Font.FontFamily.TIMES_ROMAN, 40, Font.BOLD);
    private static Font kissorkoz = new Font(Font.FontFamily.TIMES_ROMAN, 10, Font.BOLD);
    private static Font redFont = new Font(Font.FontFamily.TIMES_ROMAN, 12, Font.NORMAL, BaseColor.RED);
    private static Font subFont = new Font(Font.FontFamily.TIMES_ROMAN, 16, Font.BOLD);
    private static Font smallBold = new Font(Font.FontFamily.TIMES_ROMAN, 12, Font.BOLD);
    private static Font beszallito = new Font(Font.FontFamily.TIMES_ROMAN, 10, Font.NORMAL);
    
    KezeloFelulet FoAblak;
    Document document;
    PdfWriter writer;
    String Tid;
    private boolean showPrices = true;
    
    // New overloaded constructor with showPrices flag
    public AnyagKiPDF(KezeloFelulet foAblak, String tid, boolean showPrices) {
        this.FoAblak = foAblak;
        this.Tid = tid;
        this.showPrices = showPrices;
        Random generator = new Random();
        int r = generator.nextInt(453454523);
        FILE = FoAblak.one_drive + "temp/RaktarAdatlapKi" + Tid + "_" + r + ".pdf";
        
        try {
            document = new Document(PageSize.A4);
            writer = PdfWriter.getInstance(document, new FileOutputStream(FILE));
            writer.setViewerPreferences(PdfWriter.PageModeUseOutlines);
            document.open();
            
            PdfDestination d1 = new PdfDestination(PdfDestination.XYZ, 0, 10000, 1);
            writer.setOpenAction(PdfAction.gotoLocalPage(1, d1, writer));
            
            // Add supplier data first
            beszallitoAdatok();
            document.add(new Paragraph(" ", kissorkoz));
            // Then delivery/order data
            megrendelesAdatok();
            document.add(new Paragraph(" ", nagysorkoz));
            // Finally the table (different columns depending on showPrices)
            TablaLetrehoz();
            document.add(new Paragraph("* A régi mennyiséget jelöli.", smallBold));
            document.close();
            
            Desktop.getDesktop().open(new File(FILE)); // megnyitja a fájlt
        } catch (Exception e) {
            logger.log(Level.SEVERE, "Hiba történt", e);
        }
    }
    
    // A simpler constructor keeping backward compatibility if needed
    public AnyagKiPDF(KezeloFelulet foAblak, String tid) {
        this(foAblak, tid, true);
    }
    
    public void megrendelesAdatok() {
        try {
            // Lekérdezzük az első sort a raktar_tortenet táblából (tipus='2')
            List<String> fields = Arrays.asList("datum", "beszallito", "szall_kolt");
            List<Map<String, Object>> data = FoAblak.mysql.lekerAdatok("raktar_tortenet",
                    fields,
                    "WHERE Tid='" + Tid + "' AND tipus='2' LIMIT 1");
            String datum = "";
            String beszallitoNev = "";
            String szallKolt = "0";
            if (!data.isEmpty()) {
                Map<String, Object> row = data.get(0);
                datum = row.get("datum").toString();
                beszallitoNev = row.get("beszallito").toString();
                szallKolt = row.get("szall_kolt").toString();
            }
            Chunk chunk = new Chunk("Szállítás adatai", smallBold);
            chunk.setUnderline(0.2f, -2f);
            document.add(chunk);
            
            Paragraph szoveg = new Paragraph("Dátum: " + datum, beszallito);
            szoveg.setFirstLineIndent(10);
            document.add(szoveg);
            
            if (showPrices) {
                // Összegezzük a bruttó értékeket a típus '2' sorokból
                List<String> sumFields = Arrays.asList("ossz_brutto");
                List<Map<String, Object>> costRows = FoAblak.mysql.lekerAdatok("raktar_tortenet",
                        sumFields,
                        "WHERE Tid='" + Tid + "' AND tipus='2'");
                double totalBrutto = 0.0;
                for (Map<String, Object> costRow : costRows) {
                    String bruttoStr = costRow.get("ossz_brutto").toString();
                    if (!bruttoStr.equals("Nincs ár")) {
                        double brutto = Funkciok.SzovegDoublera(bruttoStr.replaceAll(" Ft", ""));
                        totalBrutto += brutto;
                    }
                }
                szoveg = new Paragraph("Teljes bruttó költség: " + SzamAtir(FoAblak.tizedesjegyD(totalBrutto)) + " Ft", beszallito);
                szoveg.setFirstLineIndent(10);
                document.add(szoveg);
            }
        } catch (DocumentException ex) {
            logger.log(Level.SEVERE, "Hiba történt a megrendelesAdatok során", ex);
        }
    }
    
    public void TablaLetrehoz() {
        try {
            PdfPTable table;
            if (showPrices) {
                // Ha az árakat is megjelenítjük: 6 oszlop
                table = new PdfPTable(6);
                table.setWidths(new int[]{65, 30, 24, 20, 40, 30});
            } else {
                // Ha nincs ár, akkor kihagyjuk a "Bruttó érték" oszlopot: marad 5 oszlop
                table = new PdfPTable(5);
                table.setWidths(new int[]{65, 30, 24, 20, 30});
            }
            table.setWidthPercentage(110);
            
            // Header row
            PdfPCell cell = new PdfPCell(new Phrase("Megnevezés"));
            cell.setHorizontalAlignment(Element.ALIGN_CENTER);
            table.addCell(cell);
            
            cell = new PdfPCell(new Phrase("Beszállító"));
            cell.setHorizontalAlignment(Element.ALIGN_CENTER);
            table.addCell(cell);
            
            cell = new PdfPCell(new Phrase("Menny."));
            cell.setHorizontalAlignment(Element.ALIGN_CENTER);
            table.addCell(cell);
            
            cell = new PdfPCell(new Phrase("Egység"));
            cell.setHorizontalAlignment(Element.ALIGN_CENTER);
            table.addCell(cell);
            
            if (showPrices) {
                cell = new PdfPCell(new Phrase("Bruttó érték"));
                cell.setHorizontalAlignment(Element.ALIGN_CENTER);
                table.addCell(cell);
            }
            
            cell = new PdfPCell(new Phrase("Leltár*"));
            cell.setHorizontalAlignment(Element.ALIGN_CENTER);
            table.addCell(cell);
            table.setHeaderRows(1);
            
            // Lekérdezzük a sorokat a típus '2' adatainak megfelelően.
            List<String> cols = showPrices ?
                Arrays.asList("termekNev", "beszallito", "mennyiseg", "egyseg", "ossz_brutto", "elotteLeltar") :
                Arrays.asList("termekNev", "beszallito", "mennyiseg", "egyseg", "elotteLeltar");
            List<Map<String, Object>> rows = FoAblak.mysql.lekerAdatok("raktar_tortenet",
                    cols,
                    "WHERE Tid='" + Tid + "' AND tipus='2'");
            
            for (Map<String, Object> row : rows) {
                // Megnevezés
                String termekNev = ((String) row.get("termekNev"))
                        .replaceAll("ű", "ü")
                        .replaceAll("Ő", "Ö");
                PdfPCell cellNev = new PdfPCell(new Phrase(termekNev));
                cellNev.setHorizontalAlignment(Element.ALIGN_CENTER);
                table.addCell(cellNev);
                
                // Beszállító
                PdfPCell cellBesz = new PdfPCell(new Phrase(row.get("beszallito").toString()));
                cellBesz.setHorizontalAlignment(Element.ALIGN_CENTER);
                table.addCell(cellBesz);
                
                // Mennyiség
                PdfPCell cellMenny = new PdfPCell(new Phrase(row.get("mennyiseg").toString()));
                cellMenny.setHorizontalAlignment(Element.ALIGN_CENTER);
                table.addCell(cellMenny);
                
                // Egység – ha a string HTML formázást tartalmaz (pl. m²), akkor speciális kezelés
                String egyseg = row.get("egyseg").toString();
                PdfPCell cellEgyseg = new PdfPCell();
                if (egyseg.equals("<html>m<sup>2</sup></html>")) {
                    Phrase phrase = new Phrase("m");
                    Chunk superScript = new Chunk("2", beszallito);
                    superScript.setTextRise(5f);
                    phrase.add(superScript);
                    cellEgyseg.addElement(phrase);
                } else {
                    cellEgyseg.addElement(new Phrase(egyseg));
                }
                cellEgyseg.setHorizontalAlignment(Element.ALIGN_CENTER);
                table.addCell(cellEgyseg);
                
                if (showPrices) {
                    // Bruttó érték
                    PdfPCell cellBrutto;
                    String ossz_brutto = row.get("ossz_brutto").toString();
                    if (!ossz_brutto.equals("Nincs ár")) {
                        double brutto = Funkciok.SzovegDoublera(ossz_brutto.replaceAll(" Ft", ""));
                        cellBrutto = new PdfPCell(new Phrase(SzamAtir((int) Math.round(brutto)) + " Ft"));
                    } else {
                        cellBrutto = new PdfPCell(new Phrase("Nincs ár"));
                    }
                    cellBrutto.setHorizontalAlignment(Element.ALIGN_CENTER);
                    table.addCell(cellBrutto);
                }
                
                // Leltár – lekérdezzük a termékhez tartozó egységet a termekek táblából
                String leltarStr = row.get("elotteLeltar").toString();
                double leltarDarab = Funkciok.SzovegDoublera(leltarStr);
                String unit = FoAblak.mysql.Leker("termekek", "egyseg", "WHERE nev='" + row.get("termekNev").toString() + "'");
                PdfPCell cellLeltar = new PdfPCell(new Phrase(leltarDarab + " " + unit));
                cellLeltar.setHorizontalAlignment(Element.ALIGN_CENTER);
                table.addCell(cellLeltar);
            }
            document.add(table);
        } catch (DocumentException ex) {
            Logger.getLogger(AnyagKiPDF.class.getName()).log(Level.SEVERE, "TablaLetrehoz hiba", ex);
        }
    }
    
    public void beszallitoAdatok() {
        try {
            Chunk chunk = new Chunk("Munka adatai", smallBold);
            chunk.setUnderline(0.2f, -2f);
            document.add(chunk);
            List<String> oszlopok = Arrays.asList("munkanev", "munkacime");
            
            List<Map<String, Object>> adatok = FoAblak.mysql.lekerAdatok("munkak", oszlopok, "WHERE id='"+FoAblak.mysql.Leker("raktar_tortenet", "munka", "WHERE Tid='" + Tid + "' AND tipus='2'")+"'");
            
            Paragraph szoveg = new Paragraph("Munka neve: " + adatok.get(0).get("munkanev"), beszallito);
            szoveg.setFirstLineIndent(10);
            document.add(szoveg);
            szoveg = new Paragraph("Munka címe: " + adatok.get(0).get("munkacime") + " Ft", beszallito);
            szoveg.setFirstLineIndent(10);
            document.add(szoveg);
        } catch (DocumentException ex) {
            logger.log(Level.SEVERE, "Hiba történt a beszallitoAdatok során", ex);
        }
    }
    
    public String SzamAtir(int szam) {
        String beir;
        if ((szam / 1000000000) >= 1) {
            beir = Integer.toString(szam).substring(0, 7) + "," + Integer.toString(szam).substring(7);
        } else if ((szam / 100000000) >= 1) {
            beir = Integer.toString(szam).substring(0, 6) + "," + Integer.toString(szam).substring(6);
        } else if ((szam / 10000000) >= 1) {
            beir = Integer.toString(szam).substring(0, 5) + "," + Integer.toString(szam).substring(5);
        } else if ((szam / 1000000) >= 1) {
            beir = Integer.toString(szam).substring(0, 4) + "," + Integer.toString(szam).substring(4);
        } else if ((szam / 100000) >= 1) {
            beir = Integer.toString(szam).substring(0, 3) + "," + Integer.toString(szam).substring(3);
        } else if ((szam / 10000) >= 1) {
            beir = Integer.toString(szam).substring(0, 2) + "," + Integer.toString(szam).substring(2);
        } else if ((szam / 1000) >= 1) {
            beir = Integer.toString(szam).substring(0, 1) + "," + Integer.toString(szam).substring(1);
        } else {
            beir = Integer.toString(szam);
        }
        return beir;
    }
    
    public String SzamAtir(Double szam) {
        String beir;
        if ((szam / 1000000000) >= 1) {
            logger.info("1-es \r\n");
            beir = Double.toString(szam).substring(0, 7) + "," + Double.toString(szam).substring(7);
        } else if ((szam / 100000000) >= 1) {
            logger.info("2-es \r\n");
            beir = Double.toString(szam).substring(0, 6) + "," + Double.toString(szam).substring(6);
        } else if ((szam / 10000000) >= 1) {
            logger.info("3-es \r\n");
            beir = Double.toString(szam).substring(0, 2) + "," + Double.toString(szam).substring(2,4) + "," + Double.toString(szam).substring(5);
        } else if ((szam / 1000000) >= 1) {
            logger.info("4-es \r\n");
            beir = Double.toString(szam).substring(0, 1) + "," + Double.toString(szam).substring(1,4) + "," + Double.toString(szam).substring(4);
        } else if ((szam / 100000) >= 1) {
            beir = Double.toString(szam).substring(0, 3) + "," + Double.toString(szam).substring(3);
        } else if ((szam / 10000) >= 1) {
            beir = Double.toString(szam).substring(0, 2) + "," + Double.toString(szam).substring(2);
        } else if ((szam / 1000) >= 1) {
            beir = Double.toString(szam).substring(0, 1) + "," + Double.toString(szam).substring(1);
        } else {
            beir = Double.toString(szam);
        }
        return beir;
    }
}