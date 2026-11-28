package Arfigyelo;

import java.io.File;
import java.io.IOException;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import org.apache.pdfbox.Loader;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.text.PDFTextStripper;

/**
 * Bau System / Bau92 szárazépítési PDF árlista sorainak kiolvasása.
 * A párosítás a cikkszámon alapul; a // utáni második kód alt_cikkszam lesz.
 */
public final class BauPdfParser {

    public static final String BAU_SHOP_NEV = "Bau System";
    public static final String BAU_PDF_URL = "pdf://bau-system";

    private static final Pattern CIKK = Pattern.compile(
            "^([A-Za-z]{1,12}\\d[A-Za-z0-9]*)\\b");
    private static final Pattern ALT_CIKK = Pattern.compile(
            "//\\s*([A-Za-z]{1,12}\\d[A-Za-z0-9]*)\\b");
    private static final Pattern AR = Pattern.compile(
            "(?i)(?<![\\p{L}\\d])((?:\\d{1,3}(?:[ \\u00a0]\\d{3})+|\\d+)(?:,\\d{1,2})?)\\s*Ft\\s*$");
    private static final Pattern RENDELÉSRE = Pattern.compile("(?i)Rendel(?:é|e)sre\\s*$");
    /** Önálló mértékegység; a db/doboz kiszerelés nem számít egységnek. */
    private static final Pattern EGYSEG = Pattern.compile(
            "(?i)(?<![\\p{L}\\d])(m2|m²|n2|db|fm)(?![\\p{L}\\d/])");
    private static final Pattern KISZERELES = Pattern.compile(
            "(?i)(\\d+\\s*db\\s*/\\s*(?:doboz|diboz|raklap|karton|karrton|cs))");
    private static final Pattern FEJLEC = Pattern.compile(
            "(?i)^(Szárazépítési|Cikkszám|Érvényes|Borota|1 EURO|GIPSZKARTONOK|www\\.bau)");

    private BauPdfParser() {
    }

    public static final class Tetel {
        public String cikkszam = "";
        public String altCikkszam;
        public String nev = "";
        public String egyseg;
        public Double netto;
        public String kiszereles;
        public boolean rendelésre;
    }

    public static List<Tetel> fajlbol(File pdf) throws IOException {
        try (PDDocument doc = Loader.loadPDF(pdf)) {
            PDFTextStripper strip = new PDFTextStripper();
            strip.setSortByPosition(true);
            return szovegbol(strip.getText(doc));
        }
    }

    public static List<Tetel> szovegbol(String szoveg) {
        Map<String, Tetel> byCikk = new LinkedHashMap<>();
        if (szoveg == null || szoveg.isBlank()) {
            return List.of();
        }
        for (String nyers : szoveg.split("\\R")) {
            Tetel tetel = sorbol(nyers);
            if (tetel == null || tetel.cikkszam.isBlank()) {
                continue;
            }
            byCikk.putIfAbsent(tetel.cikkszam.toUpperCase(Locale.ROOT), tetel);
        }
        return new ArrayList<>(byCikk.values());
    }

    static Tetel sorbol(String nyers) {
        if (nyers == null) {
            return null;
        }
        String sor = nyers.replace('\u00a0', ' ').trim();
        if (sor.isEmpty() || FEJLEC.matcher(sor).find()) {
            return null;
        }
        Matcher cikkM = CIKK.matcher(sor);
        if (!cikkM.find()) {
            return null;
        }
        Tetel tetel = new Tetel();
        tetel.cikkszam = cikkM.group(1).trim();
        String maradek = sor.substring(cikkM.end()).trim();

        Matcher altM = ALT_CIKK.matcher(maradek);
        if (altM.find()) {
            tetel.altCikkszam = altM.group(1).trim();
            // A // ... második kód utáni rész a név kezdete; az első // előtti zajt elhagyjuk.
            int nevKezdet = altM.end();
            maradek = maradek.substring(nevKezdet).trim();
            if (maradek.startsWith("//")) {
                maradek = maradek.substring(2).trim();
            }
        }

        if (RENDELÉSRE.matcher(maradek).find()) {
            tetel.rendelésre = true;
            tetel.netto = null;
            maradek = RENDELÉSRE.matcher(maradek).replaceFirst("").trim();
        } else {
            Matcher arM = AR.matcher(maradek);
            if (!arM.find()) {
                return null;
            }
            tetel.netto = arSzam(arM.group(1));
            maradek = maradek.substring(0, arM.start()).trim();
        }

        Matcher kiszM = KISZERELES.matcher(maradek);
        if (kiszM.find()) {
            tetel.kiszereles = kiszM.group(1).replaceAll("\\s+", " ").trim();
        }

        String egTalalat = null;
        int egStart = -1;
        int egEnd = -1;
        Matcher egScan = EGYSEG.matcher(maradek);
        while (egScan.find()) {
            egTalalat = egScan.group(1);
            egStart = egScan.start();
            egEnd = egScan.end();
        }
        if (egTalalat != null) {
            String eg = egTalalat.toLowerCase(Locale.ROOT);
            tetel.egyseg = "n2".equals(eg) || "m²".equals(eg) ? "m2" : eg;
            maradek = (maradek.substring(0, egStart) + " " + maradek.substring(egEnd)).trim();
        }

        if (tetel.kiszereles != null) {
            maradek = maradek.replace(tetel.kiszereles, " ").replaceAll("\\s+", " ").trim();
        }
        maradek = maradek.replaceAll("(?i)\\b\\d+\\s*db\\s*/\\s*(?:doboz|diboz|raklap|karton|karrton|cs)\\b", " ")
                .replaceAll("\\s+", " ")
                .trim();
        // Gyakori zaj a név elején: "//" és ismétlődő kódok
        maradek = maradek.replaceAll("^/+\\s*", "").trim();
        tetel.nev = maradek;
        if (tetel.nev.isBlank()) {
            tetel.nev = tetel.cikkszam;
        }
        return tetel;
    }

    private static Double arSzam(String nyers) {
        if (nyers == null || nyers.isBlank()) {
            return null;
        }
        String t = nyers.replace('\u00a0', ' ').replace(" ", "").replace(",", ".");
        try {
            return Double.parseDouble(t);
        } catch (NumberFormatException ex) {
            return null;
        }
    }
}
