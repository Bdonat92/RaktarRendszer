package RajzKezeles;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.io.File;
import java.io.IOException;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;
import java.util.logging.Level;
import java.util.logging.Logger;

/**
 * PDF export sablonok tárolása projektenként (munka / projekt azonosító szerint).
 * A sablon a dialógus beállításait és a kimeneti fájl elérési útját menti.
 */
public final class RajzPdfExportSablonTar {

    private static final Logger logger = Logger.getLogger(RajzPdfExportSablonTar.class.getName());
    private static final ObjectMapper MAPPER = new ObjectMapper();
    private static final String KULCS_ELVALASZTO = "\u0001";

    private RajzPdfExportSablonTar() {
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    public static final class Sablon {
        public String nev = "";
        public String kimenetiFajl = "";
        public boolean vonalak = true;
        public boolean feluletek = true;
        public boolean ikonok = true;
        public boolean jelolok = true;
        public boolean segedHatter = true;
        /** Szöveg elemek (típus 33). A régi sablonokban nincs mező: alapból bekapcsolva marad. */
        public boolean szoveg = true;
        public boolean kapcsolatok = true;
        public boolean falNezetOldalak = true;
        public boolean falSzamozas = true;
        public boolean falIranyCimkek = true;
        public boolean csakRajzonMegjelenitett = false;
        /** Rejtett eszköztípusok: {@code kategoria + elválasztó + eszkozNev}. */
        public List<String> rejtettEszkozok = new ArrayList<>();
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    private static final class SablonLista {
        public String munkaId = "";
        public List<Sablon> sablonok = new ArrayList<>();
    }

    public static String eszkozKulcs(String kategoria, String eszkozNev) {
        String kat = kategoria != null ? kategoria : "";
        String nev = eszkozNev != null ? eszkozNev : "";
        return kat + KULCS_ELVALASZTO + nev;
    }

    public static String[] eszkozKulcsSzét(String kulcs) {
        if (kulcs == null) {
            return new String[] {"", ""};
        }
        int i = kulcs.indexOf(KULCS_ELVALASZTO);
        if (i < 0) {
            return new String[] {"", kulcs};
        }
        return new String[] {kulcs.substring(0, i), kulcs.substring(i + 1)};
    }

    /** Projekt (munka) azonosító a Tervezőből vagy a rajz rekordból. */
    public static String projektAzonosito(Tervezo source) {
        if (source == null) {
            return "";
        }
        if (source.MunkaId != null && !source.MunkaId.isBlank() && !"0".equals(source.MunkaId)) {
            return source.MunkaId.trim();
        }
        if (source.FoAblak != null && source.FoAblak.mysql != null && source.RajzId != null
                && !source.RajzId.isBlank()) {
            String mid = source.FoAblak.mysql.Leker("rajzok", "munkaid", "WHERE id='" + source.RajzId + "'");
            if (mid != null && !mid.isBlank() && !"0".equals(mid) && !"null".equalsIgnoreCase(mid)) {
                return mid.trim();
            }
        }
        return "";
    }

    public static List<Sablon> listaz(String munkaId) {
        if (munkaId == null || munkaId.isBlank()) {
            return List.of();
        }
        SablonLista lista = betoltLista(munkaId);
        List<Sablon> copy = new ArrayList<>(lista.sablonok);
        copy.sort(Comparator.comparing(s -> s.nev != null ? s.nev : "", String.CASE_INSENSITIVE_ORDER));
        return copy;
    }

    public static Optional<Sablon> keres(String munkaId, String nev) {
        if (nev == null || nev.isBlank()) {
            return Optional.empty();
        }
        return listaz(munkaId).stream()
                .filter(s -> nev.equalsIgnoreCase(s.nev))
                .findFirst();
    }

    public static void ment(String munkaId, Sablon sablon) throws IOException {
        if (munkaId == null || munkaId.isBlank()) {
            throw new IOException("Nincs projekt (munka) azonosító – sablon csak projekthez menthető.");
        }
        if (sablon == null || sablon.nev == null || sablon.nev.isBlank()) {
            throw new IOException("A sablon neve kötelező.");
        }
        SablonLista lista = betoltLista(munkaId);
        lista.munkaId = munkaId;
        lista.sablonok.removeIf(s -> sablon.nev.equalsIgnoreCase(s.nev));
        Sablon masolat = masolat(sablon);
        masolat.nev = sablon.nev.trim();
        lista.sablonok.add(masolat);
        lista.sablonok.sort(Comparator.comparing(s -> s.nev != null ? s.nev : "", String.CASE_INSENSITIVE_ORDER));
        irLista(munkaId, lista);
    }

    public static boolean torol(String munkaId, String nev) throws IOException {
        if (munkaId == null || munkaId.isBlank() || nev == null || nev.isBlank()) {
            return false;
        }
        SablonLista lista = betoltLista(munkaId);
        boolean volt = lista.sablonok.removeIf(s -> nev.equalsIgnoreCase(s.nev));
        if (volt) {
            irLista(munkaId, lista);
        }
        return volt;
    }

    private static Sablon masolat(Sablon eredeti) {
        Sablon s = new Sablon();
        s.nev = eredeti.nev;
        s.kimenetiFajl = eredeti.kimenetiFajl != null ? eredeti.kimenetiFajl : "";
        s.vonalak = eredeti.vonalak;
        s.feluletek = eredeti.feluletek;
        s.ikonok = eredeti.ikonok;
        s.jelolok = eredeti.jelolok;
        s.segedHatter = eredeti.segedHatter;
        s.szoveg = eredeti.szoveg;
        s.kapcsolatok = eredeti.kapcsolatok;
        s.falNezetOldalak = eredeti.falNezetOldalak;
        s.falSzamozas = eredeti.falSzamozas;
        s.falIranyCimkek = eredeti.falIranyCimkek;
        s.csakRajzonMegjelenitett = eredeti.csakRajzonMegjelenitett;
        s.rejtettEszkozok = eredeti.rejtettEszkozok != null
                ? new ArrayList<>(eredeti.rejtettEszkozok) : new ArrayList<>();
        return s;
    }

    private static SablonLista betoltLista(String munkaId) {
        File f = sablonFajl(munkaId);
        if (!f.isFile()) {
            SablonLista uj = new SablonLista();
            uj.munkaId = munkaId;
            return uj;
        }
        try {
            SablonLista lista = MAPPER.readValue(f, SablonLista.class);
            if (lista.sablonok == null) {
                lista.sablonok = new ArrayList<>();
            }
            lista.munkaId = munkaId;
            return lista;
        } catch (IOException ex) {
            logger.log(Level.WARNING, "PDF export sablon betöltési hiba: " + f.getAbsolutePath(), ex);
            SablonLista uj = new SablonLista();
            uj.munkaId = munkaId;
            return uj;
        }
    }

    private static void irLista(String munkaId, SablonLista lista) throws IOException {
        File f = sablonFajl(munkaId);
        File parent = f.getParentFile();
        if (parent != null && !parent.isDirectory()) {
            parent.mkdirs();
        }
        MAPPER.writerWithDefaultPrettyPrinter().writeValue(f, lista);
    }

    private static File sablonFajl(String munkaId) {
        String biztonsagos = munkaId.replaceAll("[^a-zA-Z0-9._-]+", "_");
        if (biztonsagos.isEmpty()) {
            biztonsagos = "ismeretlen";
        }
        return new File(sablonKonyvtar(), "pdf_export_" + biztonsagos + ".json");
    }

    private static File sablonKonyvtar() {
        String base = System.getProperty("user.home") + "\\Local Settings\\Application Data\\Vallalat\\pdf_export_sablonok";
        return new File(base);
    }
}
