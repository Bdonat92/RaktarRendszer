package FoSzal;

import java.util.logging.FileHandler;
import java.util.logging.SimpleFormatter;

import java.io.File;
import java.io.FileInputStream;
import java.io.FileNotFoundException;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.util.Iterator;
import java.util.logging.Level;
import java.util.logging.Logger;
import org.apache.poi.ss.usermodel.CellStyle;
import org.apache.poi.ss.usermodel.IndexedColors;
import org.apache.poi.ss.usermodel.Row;
import org.apache.poi.xssf.usermodel.XSSFCell;
import org.apache.poi.xssf.usermodel.XSSFFont;
import org.apache.poi.xssf.usermodel.XSSFFormulaEvaluator;
import org.apache.poi.xssf.usermodel.XSSFRow;
import org.apache.poi.xssf.usermodel.XSSFSheet;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
public class WriteXLSX {
    private static final Logger logger = Logger.getLogger(WriteXLSX.class.getName());
    static {
        try {
            FileHandler fh = new FileHandler("log/application.log", 5 * 1024 * 1024, 5, true);
            fh.setFormatter(new SimpleFormatter());
            logger.addHandler(fh);
        } catch (IOException e) {
            logger.log(Level.SEVERE, "Hiba történt a logger FileHandler inicializálása közben", e);
        }
    }


    
    FileInputStream KimenoFajl = null;
    XSSFSheet adatlap = null;
    XSSFWorkbook Fajl = null;
    String ujHely = "";

    public WriteXLSX(String minta, String UjHely) {
        ujHely = UjHely;
        try {
            try {
                KimenoFajl = new FileInputStream(new File(minta));
            } catch (FileNotFoundException ex) {
                logger.log(Level.SEVERE, "Hiba történt", ex);
            }
            Fajl = new XSSFWorkbook (KimenoFajl);
            adatlap = Fajl.getSheetAt(0);
            
            
        } catch (IOException ex) {
            Logger.getLogger(WriteXLSX.class.getName()).log(Level.SEVERE, null, ex);
        }
    }
    
    public void AdatAtir(int oszlop, int sor, String adat) {
        XSSFRow row2 = adatlap.getRow(sor);
        XSSFCell cell = row2.getCell(oszlop);
        CellStyle style=null;
        
        String beirando = adat;
        int b = 0;
        if(adat.indexOf("<b>") > -1) {
            style=Fajl.createCellStyle();
            style.cloneStyleFrom(cell.getCellStyle());
            XSSFFont font2= Fajl.createFont();
            //font.setFontHeightInPoints((short)10);
            //font.setFontName("Arial");
            //font.setColor(IndexedColors.WHITE.getIndex());
            font2.setBold(true);
            b = 1;
            //font.setItalic(false);
            style.setFont(font2);
            cell.setCellStyle(style);
            beirando = beirando.replaceAll("<b>", "");
            beirando = beirando.replaceAll("<\b>", "");
            beirando = beirando.replaceAll("</b>", "");
        }
        if(adat.indexOf("<i>") > -1) {
            style=Fajl.createCellStyle();
            style.cloneStyleFrom(cell.getCellStyle());
            XSSFFont font2= Fajl.createFont();
            //font.setFontHeightInPoints((short)10);
            //font.setFontName("Arial");
            //font.setColor(IndexedColors.WHITE.getIndex());
            font2.setItalic(true);
            if(b == 1) {
                font2.setBold(true);
            }
            //font.setItalic(false);
            style.setFont(font2);
            cell.setCellStyle(style);
            beirando = beirando.replaceAll("<i>", "");
            //beirando = beirando.replaceAll("<\i>", "");
            beirando = beirando.replaceAll("</i>", "");
        }
        
        cell.setCellValue(beirando);
    }
    
    public void UjAdatBeir(int oszlop, int sor, String adat) {
        XSSFRow row2 = adatlap.createRow(sor);
        
        XSSFCell cell = row2.createCell(oszlop);
        
        cell.setCellValue(adat);
    }
    
    
    
    public void AdatAtir(int oszlop, int sor, int adat) {
        XSSFRow row2 = adatlap.getRow(sor);
        XSSFCell cell = row2.getCell(oszlop);
        
        cell.setCellValue(adat);
    }
    
    public void AdatAtir(int oszlop, int sor, double adat) {
        XSSFRow row2 = adatlap.getRow(sor);
        XSSFCell cell = row2.getCell(oszlop);
        
        cell.setCellValue(adat);
    }
    
    public String AdatLeker(int oszlop, int sor) {
        XSSFRow row2 = adatlap.getRow(sor);
        XSSFCell cell = row2.getCell(oszlop);
        
        return cell.toString();
    }
    
    public void UjraSzamol() {
        XSSFFormulaEvaluator.evaluateAllFormulaCells(Fajl);
    }
    
    public void SorTorles(int sor) {
        //adatlap.createRow(adatlap.getLastRowNum()+1);
        Row removingRow = adatlap.getRow(sor);
        adatlap.removeRow(removingRow);   // this only deletes all the cell values
        int lastRowNum = adatlap.getLastRowNum();
        if (sor >= 0 && sor < lastRowNum)
        {
            adatlap.shiftRows(sor, lastRowNum, -1);
        }
           //logger.info("Az utolsó sor: " + lastRowNum+"\r\n");
    }
    
    public void SorokTorles(int sor, int sor2, int soroksz) {
        //adatlap.createRow(adatlap.getLastRowNum()+1);
        Row removingRow = adatlap.getRow(sor);
        adatlap.removeRow(removingRow);   // this only deletes all the cell values
        int lastRowNum = adatlap.getLastRowNum();
        if (sor >= 0 && sor < lastRowNum)
        {
            adatlap.shiftRows(sor+1, lastRowNum, -1);
        }
           
    }
    
    
    public void lezaras() {
        try {
            KimenoFajl.close();
            FileOutputStream fos =new FileOutputStream(new File(ujHely));
            Fajl.write(fos);
            fos.close();
        } catch (IOException ex) {
            Logger.getLogger(WriteXLSX.class.getName()).log(Level.SEVERE, null, ex);
        }
    }
} 