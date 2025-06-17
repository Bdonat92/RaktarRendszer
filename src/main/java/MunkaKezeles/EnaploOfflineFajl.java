package MunkaKezeles;

import java.util.logging.Logger;
import java.util.logging.Level;
import java.util.logging.FileHandler;
import java.util.logging.SimpleFormatter;
import java.io.IOException;


import java.io.BufferedReader;
import java.io.BufferedWriter;
import java.io.File;
import java.io.FileReader;
import java.io.FileWriter;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.List;

public class EnaploOfflineFajl {
    private static final Logger logger = Logger.getLogger(EnaploOfflineFajl.class.getName());
    static {
        try {
            FileHandler fh = new FileHandler("log/application.log", 5 * 1024 * 1024, 5, true);
            fh.setFormatter(new SimpleFormatter());
            logger.addHandler(fh);
        } catch (IOException e) {
            logger.log(Level.SEVERE, "Hiba történt a logger FileHandler inicializálása közben", e);
        }
    }


    List<String> lines = new ArrayList<String>();
    String line = null;
    
    public EnaploOfflineFajl() {
        doIt();
    }

    public void  doIt() {
        try {
            String DocID="";
            File f0 = new File("e:\\Java_projects\\Enaplo\\offline.enyk");
            FileReader fr = new FileReader(f0);
            BufferedReader br = new BufferedReader(fr);
            while ((line = br.readLine()) != null) {
                if (line.contains("DOCINFO id="))
                    DocID = line.split("id=\"")[1].split("\"")[0];
                //lines.add(line);
            }
            fr.close();
            br.close();
            File f1 = new File("e:\\Google Drive\\Documents\\Minta dokumentumok\\Szállítólevelek\\minta.frm.enyk");
            File f2 = new File("e:\\Google Drive\\Documents\\Minta dokumentumok\\Szállítólevelek\\mintakesz.frm.enyk");
            FileReader fr1 = new FileReader(f1);
            BufferedReader br1 = new BufferedReader(fr1);
            String mostmp = new SimpleDateFormat("yyyyMMddHHmmss").format(Calendar.getInstance().getTime());
            while ((line = br1.readLine()) != null) {
                if ((line.contains("name=") && !line.contains("person") && !line.contains("account")) || line.contains("template="))
                     line = line.replace(line.split("\"")[1].split("\"")[0], DocID);
                if (line.contains("saved"))
                    line = line.replace(line.split(">")[1].split("<")[0], mostmp+"145");
                if (line.contains("id="))
                    line = line.replace("id=\"", "id=\""+DocID);
                if (line.contains("<nyomtatvanyazonosito>"))
                    line = line.replace(line.split(">")[1].split("<")[0], DocID);
                if (line.contains("0_0A0001E011A"))
                    line = "<mezo eazon=\"0_0A0001E011A\">Nincs csapadék</mezo>";
                if (line.contains("0_0B0001D007A"))
                    line = "<mezo eazon=\"0_0A0001E011A\">Nincs csapadék</mezo>";
                lines.add(line);
            }
            fr.close();
            br.close();

            FileWriter fw = new FileWriter(f2);
            BufferedWriter out = new BufferedWriter(fw);
            for(String s : lines)
                 out.write(s);
            out.flush();
            out.close();
        } catch (Exception ex) {
            logger.log(Level.SEVERE, "Hiba történt", ex);
        }
    }
}