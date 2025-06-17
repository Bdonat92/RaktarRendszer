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
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.logging.Level;
import java.util.logging.Logger;

public class AnyagVisszaPDF {
    private static final Logger logger = Logger.getLogger(AnyagVisszaPDF.class.getName());
    static {
        try {
            FileHandler fh = new FileHandler("log/application.log", 5 * 1024 * 1024, 5, true);
            fh.setFormatter(new SimpleFormatter());
            logger.addHandler(fh);
        } catch (IOException e) {
            logger.log(Level.SEVERE, "Hiba történt a logger FileHandler inicializálása közben", e);
        }
    }
    
    private static String FILE = "";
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
    // This flag controls whether price details are shown
    private boolean showPrices = true;
    
    // Overloaded constructor with showPrices flag
    public AnyagVisszaPDF(KezeloFelulet foAblak, String tid, boolean showPrices) {
        this.FoAblak = foAblak;
        this.Tid = tid;
        this.showPrices = showPrices;
        Random generator = new Random();
        int r = generator.nextInt(453454523);
        FILE = FoAblak.one_drive + "temp/RaktarVissza"+Tid+"_"+r+".pdf";
        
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
            
            // Add delivery data using type '3'
            megrendelesAdatok();
            document.add(new Paragraph(" ", nagysorkoz));
            TablaLetrehoz();
            document.add(new Paragraph("* A régi mennyiséget jelöli.", smallBold));
            document.close();
            
            Desktop.getDesktop().open(new File(FILE)); // open the file
        } catch (Exception e) {
            logger.log(Level.SEVERE, "Hiba történt", e);
        }
    }
    
    // Fallback constructor (defaults to showPrices = true)
    public AnyagVisszaPDF(KezeloFelulet foAblak, String tid) {
        this(foAblak, tid, true);
    }
    
    public void TablaLetrehoz() {
        try {
            PdfPTable table;
            if(showPrices) {
                // 9 columns with price details
                table = new PdfPTable(9);
                table.setWidthPercentage(110);
                table.setWidths(new int[]{65,20,28,30,30,45,35,45,23});
                
                PdfPCell cell;
                cell = new PdfPCell(new Phrase("Megnevezés"));
                cell.setHorizontalAlignment(Element.ALIGN_CENTER);
                table.addCell(cell);
                
                cell = new PdfPCell(new Phrase("Áfa kulcs"));
                cell.setHorizontalAlignment(Element.ALIGN_CENTER);
                table.addCell(cell);
                
                cell = new PdfPCell(new Phrase("Mennyiség"));
                cell.setHorizontalAlignment(Element.ALIGN_CENTER);
                table.addCell(cell);
                
                cell = new PdfPCell(new Phrase("Menny. egység"));
                cell.setHorizontalAlignment(Element.ALIGN_CENTER);
                table.addCell(cell);
                
                cell = new PdfPCell(new Phrase("Nettó egység ár"));
                cell.setHorizontalAlignment(Element.ALIGN_CENTER);
                table.addCell(cell);
                
                cell = new PdfPCell(new Phrase("Nettó érték"));
                cell.setHorizontalAlignment(Element.ALIGN_CENTER);
                table.addCell(cell);
                
                cell = new PdfPCell(new Phrase("Áfa érték"));
                cell.setHorizontalAlignment(Element.ALIGN_CENTER);
                table.addCell(cell);
                
                cell = new PdfPCell(new Phrase("Bruttó érték"));
                cell.setHorizontalAlignment(Element.ALIGN_CENTER);
                table.addCell(cell);
                
                cell = new PdfPCell(new Phrase("Leltár*"));
                cell.setHorizontalAlignment(Element.ALIGN_CENTER);
                table.addCell(cell);
                table.setHeaderRows(1);
                
                // Query only the required columns from the MySQL table using type '3'
                List<String> columns = Arrays.asList("termekNev", "afa", "mennyiseg", "egyseg",
                                                        "netto_ar", "ossz_netto", "ossz_brutto", "elotteLeltar");
                List<Map<String, Object>> rows = FoAblak.mysql.lekerAdatok("raktar_tortenet",
                        columns,
                        "WHERE Tid='" + Tid + "' AND tipus='3'");
                
                for (Map<String, Object> row : rows) {
                    // Megnevezés
                    String termekNev = ((String) row.get("termekNev"))
                            .replaceAll("ű", "ü")
                            .replaceAll("Ő", "Ö");
                    PdfPCell cellNev = new PdfPCell(new Phrase(termekNev));
                    cellNev.setHorizontalAlignment(Element.ALIGN_CENTER);
                    table.addCell(cellNev);
                    
                    // Áfa kulcs cell (append a "%" sign)
                    PdfPCell cellAfa = new PdfPCell(new Phrase(row.get("afa").toString() + "%"));
                    cellAfa.setHorizontalAlignment(Element.ALIGN_CENTER);
                    table.addCell(cellAfa);
                    
                    // Mennyiség
                    PdfPCell cellMenny = new PdfPCell(new Phrase(row.get("mennyiseg").toString()));
                    cellMenny.setHorizontalAlignment(Element.ALIGN_CENTER);
                    table.addCell(cellMenny);
                    
                    // Menny. egység with optional superscript formatting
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
                    
                    // Nettó egység ár
                    PdfPCell cellNettoEgy;
                    String netto_ar = row.get("netto_ar").toString();
                    if (!netto_ar.equals("Nincs ár")) {
                        double value = Funkciok.SzovegDoublera(netto_ar.replaceAll(" Ft", ""));
                        cellNettoEgy = new PdfPCell(new Phrase(SzamAtir(value) + " Ft"));
                    } else {
                        cellNettoEgy = new PdfPCell(new Phrase("Nincs ár"));
                    }
                    cellNettoEgy.setHorizontalAlignment(Element.ALIGN_CENTER);
                    table.addCell(cellNettoEgy);
                    
                    // Nettó érték
                    PdfPCell cellOsszNetto;
                    String ossz_netto = row.get("ossz_netto").toString();
                    if (!ossz_netto.equals("Nincs ár")) {
                        double netto = Math.round(Funkciok.SzovegDoublera(ossz_netto.replaceAll(" Ft", "")));
                        cellOsszNetto = new PdfPCell(new Phrase(SzamAtir((int) netto) + " Ft"));
                    } else {
                        cellOsszNetto = new PdfPCell(new Phrase("Nincs ár"));
                    }
                    cellOsszNetto.setHorizontalAlignment(Element.ALIGN_CENTER);
                    table.addCell(cellOsszNetto);
                    
                    // Áfa érték: difference between brutto and netto
                    PdfPCell cellAfaErtek;
                    String ossz_brutto = row.get("ossz_brutto").toString();
                    if (!ossz_brutto.equals("Nincs ár") && !ossz_netto.equals("Nincs ár")) {
                        double netto = Funkciok.SzovegDoublera(ossz_netto.replaceAll(" Ft", ""));
                        double brutto = Funkciok.SzovegDoublera(ossz_brutto.replaceAll(" Ft", ""));
                        cellAfaErtek = new PdfPCell(new Phrase(SzamAtir((int) Math.round(brutto - netto)) + " Ft"));
                    } else {
                        cellAfaErtek = new PdfPCell(new Phrase("Nincs ár"));
                    }
                    cellAfaErtek.setHorizontalAlignment(Element.ALIGN_CENTER);
                    table.addCell(cellAfaErtek);
                    
                    // Bruttó érték
                    PdfPCell cellOsszBrutto;
                    if (!ossz_brutto.equals("Nincs ár")) {
                        double brutto = Funkciok.SzovegDoublera(ossz_brutto.replaceAll(" Ft", ""));
                        cellOsszBrutto = new PdfPCell(new Phrase(SzamAtir((int) Math.round(brutto)) + " Ft"));
                    } else {
                        cellOsszBrutto = new PdfPCell(new Phrase("Nincs ár"));
                    }
                    cellOsszBrutto.setHorizontalAlignment(Element.ALIGN_CENTER);
                    table.addCell(cellOsszBrutto);
                    
                    // Leltár cell using the previous stock and a unit from the termekek table
                    String elotteLeltar = row.get("elotteLeltar").toString();
                    double leltarDarab = Funkciok.SzovegDoublera(elotteLeltar);
                    String unit = FoAblak.mysql.Leker("termekek", "egyseg", "WHERE nev='" + termekNev + "'");
                    PdfPCell cellLeltar = new PdfPCell(new Phrase(leltarDarab + " " + unit));
                    cellLeltar.setHorizontalAlignment(Element.ALIGN_CENTER);
                    table.addCell(cellLeltar);
                }
            } else {
                // Without price details – 6 columns as before
                table = new PdfPTable(5);
                table.setWidthPercentage(110);
                table.setWidths(new int[]{65,30,24,20,40});
                
                PdfPCell c1 = new PdfPCell(new Phrase("Megnevezés"));
                c1.setHorizontalAlignment(Element.ALIGN_CENTER);
                table.addCell(c1);
                
                c1 = new PdfPCell(new Phrase("Beszállító"));
                c1.setHorizontalAlignment(Element.ALIGN_CENTER);
                table.addCell(c1);
                
                c1 = new PdfPCell(new Phrase("Menny."));
                c1.setHorizontalAlignment(Element.ALIGN_CENTER);
                table.addCell(c1);
                
                c1 = new PdfPCell(new Phrase("Egység"));
                c1.setHorizontalAlignment(Element.ALIGN_CENTER);
                table.addCell(c1);
                
                c1 = new PdfPCell(new Phrase("Leltár*"));
                c1.setHorizontalAlignment(Element.ALIGN_CENTER);
                table.addCell(c1);
                table.setHeaderRows(1);
                
                // Use a simplified query – note the column names differ
                List<String> columns = Arrays.asList("termekNev", "beszallito", "mennyiseg", "egyseg", "elotteLeltar");
                List<Map<String, Object>> rows = FoAblak.mysql.lekerAdatok("raktar_tortenet",
                        columns,
                        "WHERE Tid='" + Tid + "' AND tipus='3'");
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
                    
                    // Egység with optional superscript formatting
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
                    
                    // Leltár
                    String leltarStr = row.get("elotteLeltar").toString();
                    double leltarDarab = Funkciok.SzovegDoublera(leltarStr);
                    String unit = FoAblak.mysql.Leker("termekek", "egyseg", "WHERE nev='" + termekNev + "'");
                    PdfPCell cellLeltar = new PdfPCell(new Phrase(leltarDarab + " " + unit));
                    cellLeltar.setHorizontalAlignment(Element.ALIGN_CENTER);
                    table.addCell(cellLeltar);
                }
            }
            document.add(table);
        } catch (DocumentException ex) {
            logger.log(Level.SEVERE, null, ex);
        }
    }
    
    public void megrendelesAdatok() {
        try {
            // Query a single row for delivery info (using type '3')
            List<String> fields = Arrays.asList("datum", "beszallito", "szall_kolt");
            List<Map<String, Object>> data = FoAblak.mysql.lekerAdatok("raktar_tortenet",
                    fields,
                    "WHERE Tid='" + Tid + "' AND tipus='3' LIMIT 1");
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
                // Get pricing sum details from all rows of type '3'
                List<String> sumFields = Arrays.asList("ossz_netto", "ossz_brutto");
                List<Map<String, Object>> costRows = FoAblak.mysql.lekerAdatok("raktar_tortenet",
                        sumFields,
                        "WHERE Tid='" + Tid + "' AND tipus='3'");
                double totalNetto = 0.0;
                double totalBrutto = 0.0;
                for (Map<String, Object> costRow : costRows) {
                    String nettoStr = costRow.get("ossz_netto").toString();
                    String bruttoStr = costRow.get("ossz_brutto").toString();
                    if (!nettoStr.equals("Nincs ár")) {
                        double netto = Funkciok.SzovegDoublera(nettoStr.replaceAll(" Ft", ""));
                        totalNetto += netto;
                    }
                    if (!bruttoStr.equals("Nincs ár")) {
                        double brutto = Funkciok.SzovegDoublera(bruttoStr.replaceAll(" Ft", ""));
                        totalBrutto += brutto;
                    }
                }
                szoveg = new Paragraph("Teljes nettó költség: " + SzamAtir(FoAblak.tizedesjegyD(totalNetto)) + " Ft", beszallito);
                szoveg.setFirstLineIndent(10);
                document.add(szoveg);
                szoveg = new Paragraph("Teljes bruttó költség: " + SzamAtir(FoAblak.tizedesjegyD(totalBrutto)) + " Ft", beszallito);
                szoveg.setFirstLineIndent(10);
                document.add(szoveg);
                
                // Display transport cost and final brutto sum
                Chunk pluszKolt = new Chunk("+ szállítási költség:  " + SzamAtir(Funkciok.SzovegSzamma(szallKolt)) + " Ft", beszallito);
                pluszKolt.setUnderline(0.2f, -2f);
                document.add(pluszKolt);
    
                String beszallitoSzallKolt = FoAblak.mysql.Leker("beszallitok", "SzallKolt", "WHERE Nev='" + beszallitoNev + "'");
                double extraCost = Funkciok.SzovegSzamma(beszallitoSzallKolt);
                double finalBrutto = totalBrutto + extraCost;
                szoveg = new Paragraph("Bruttó végösszeg: " + SzamAtir(FoAblak.tizedesjegyD(finalBrutto)) + " Ft", beszallito);
                szoveg.setFirstLineIndent(10);
                document.add(szoveg);
            }
                //double extraCost = Funkciok.Sz
            //pluszKolt.setUnderline(0.2f, -2f);
            //szoveg.setFirstLineIndent(10/1);
            //document.add(pluszKolt);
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
            
            List<Map<String, Object>> adatok = FoAblak.mysql.lekerAdatok("munkak", oszlopok, "WHERE id='"+FoAblak.mysql.Leker("raktar_tortenet", "munka", "WHERE Tid='" + Tid + "' AND tipus='3'")+"'");
            
            Paragraph szoveg = new Paragraph("Munka neve: " + adatok.get(0).get("munkanev"), beszallito);
            szoveg.setFirstLineIndent(10);
            document.add(szoveg);
            szoveg = new Paragraph("Munka címe: " + adatok.get(0).get("munkacime"), beszallito);
            szoveg.setFirstLineIndent(10);
            document.add(szoveg);
        } catch (DocumentException ex) {
            logger.log(Level.SEVERE, "Hiba történt a beszallitoAdatok során", ex);
        }
    }
    
    public String SzamAtir(int szam) {
        String beir;

        if ((szam / 1000000000) >= 1) {
            beir = Integer.toString(szam).substring(0, 7) + "," + Integer.toString(szam).substring(7, Integer.toString(szam).length());
        } else if ((szam / 100000000) >= 1) {
            beir = Integer.toString(szam).substring(0, 6) + "," + Integer.toString(szam).substring(6, Integer.toString(szam).length());
        } else if ((szam / 10000000) >= 1) {
            beir = Integer.toString(szam).substring(0, 5) + "," + Integer.toString(szam).substring(5, Integer.toString(szam).length());
        } else if ((szam / 1000000) >= 1) {
            beir = Integer.toString(szam).substring(0, 4) + "," + Integer.toString(szam).substring(4, Integer.toString(szam).length());
    } else if ((szam / 100000) >= 1) {
            beir = Integer.toString(szam).substring(0, 3) + "," + Integer.toString(szam).substring(3, Integer.toString(szam).length());
        } else if ((szam / 10000) >= 1) {
            beir = Integer.toString(szam).substring(0, 2) + "," + Integer.toString(szam).substring(2, Integer.toString(szam).length());
        } else if ((szam / 1000) >= 1) {
            beir = Integer.toString(szam).substring(0, 1) + "," + Integer.toString(szam).substring(1, Integer.toString(szam).length());
        } else {
            beir = Integer.toString(szam);
        }
        return beir;
    }
    public String SzamAtir(Double szam) {
        String beir;

        if ((szam / 1000000000) >= 1) {
            beir = Double.toString(szam).substring(0, 7) + "," + Double.toString(szam).substring(7, Double.toString(szam).length());
        } else if ((szam / 100000000) >= 1) {
            beir = Double.toString(szam).substring(0, 6) + "," + Double.toString(szam).substring(6, Double.toString(szam).length());
        } else if ((szam / 10000000) >= 1) {
            beir = Double.toString(szam).substring(0, 2) + "," + Double.toString(szam).substring(2,4) + "," + Double.toString(szam).substring(5, Double.toString(szam).length());
        } else if ((szam / 1000000) >= 1) {
            beir = Double.toString(szam).substring(0, 1) + "," + Double.toString(szam).substring(1,4) + "," + Double.toString(szam).substring(4, Double.toString(szam).length());
    } else if ((szam / 100000) >= 1) {
            beir = Double.toString(szam).substring(0, 3) + "," + Double.toString(szam).substring(3, Double.toString(szam).length());
        } else if ((szam / 10000) >= 1) {
            beir = Double.toString(szam).substring(0, 2) + "," + Double.toString(szam).substring(2, Double.toString(szam).length());
        } else if ((szam / 1000) >= 1) {
            beir = Double.toString(szam).substring(0, 1) + "," + Double.toString(szam).substring(1, Double.toString(szam).length());
        } else {
            beir = Double.toString(szam);
        }
        return beir;
    }
}