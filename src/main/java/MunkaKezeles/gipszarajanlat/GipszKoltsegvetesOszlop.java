package MunkaKezeles.gipszarajanlat;

import com.fasterxml.jackson.annotation.JsonIgnore;
import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;

/**
 * A külső költségvetés oszlopszerepei. Egy oszlop egy szerep.
 * Az árak azonosítása a későbbi visszaíráshoz kell; a kalkuláció árazása
 * továbbra is a meglévő GipszSzamitas / Kalkulációkészítés.
 */
@JsonIgnoreProperties(ignoreUnknown = true)
public class GipszKoltsegvetesOszlop {

    private static final ObjectMapper JSON = new ObjectMapper();

    public enum Szerep {
        NINCS("Nincs szerep"),
        MEGNEVEZES("Megnevezés"),
        MENNYISEG("Mennyiség"),
        EGYSEG("Egység"),
        TETELSZAM("Tételszám"),
        FEJEZET("Fejezet"),
        ANYAG_EGYSEGAR("Anyag egységár"),
        DIJ_EGYSEGAR("Díj / munkadíj egységár"),
        ANYAG_OSSZEG("Anyag összeg"),
        DIJ_OSSZEG("Díj összeg"),
        SOROSSZEG("Sorösszeg"),
        EGYSEGAR("Egységár");

        public final String cimke;

        Szerep(String cimke) {
            this.cimke = cimke;
        }

        public boolean egysegarSzerep() {
            return this == ANYAG_EGYSEGAR || this == DIJ_EGYSEGAR || this == EGYSEGAR;
        }

        public boolean osszegSzerep() {
            return this == ANYAG_OSSZEG || this == DIJ_OSSZEG || this == SOROSSZEG;
        }

        public boolean arSzerep() {
            return egysegarSzerep() || osszegSzerep();
        }

        @Override
        public String toString() {
            return cimke;
        }
    }

    public int lapIndex = -1;
    public String lapNev = "";
    public int fejlecSor = -1;
    public int fejlecSorok = 1;
    public int megnevezes = -1;
    public int mennyiseg = -1;
    public int egyseg = -1;
    public int tetelszam = -1;
    public int fejezet = -1;
    public int anyagEgysegar = -1;
    public int dijEgysegar = -1;
    public int anyagOsszeg = -1;
    public int dijOsszeg = -1;
    public int sorosszeg = -1;
    public int egysegar = -1;
    /** Igaz, ha a fejléc alapján nem egyértelmű, kézi választás kell. */
    public boolean bizonytalan;
    public String bizonytalanOk = "";
    /** Igaz, ha a felhasználó felülírta a tippet. */
    public boolean kezi;
    public List<String> fejlecCimkek = new ArrayList<>();

    public int oszlop(Szerep szerep) {
        if (szerep == null) {
            return -1;
        }
        switch (szerep) {
            case MEGNEVEZES:
                return megnevezes;
            case MENNYISEG:
                return mennyiseg;
            case EGYSEG:
                return egyseg;
            case TETELSZAM:
                return tetelszam;
            case FEJEZET:
                return fejezet;
            case ANYAG_EGYSEGAR:
                return anyagEgysegar;
            case DIJ_EGYSEGAR:
                return dijEgysegar;
            case ANYAG_OSSZEG:
                return anyagOsszeg;
            case DIJ_OSSZEG:
                return dijOsszeg;
            case SOROSSZEG:
                return sorosszeg;
            case EGYSEGAR:
                return egysegar;
            default:
                return -1;
        }
    }

    public void allit(Szerep szerep, int oszlop) {
        if (szerep == null || szerep == Szerep.NINCS) {
            return;
        }
        switch (szerep) {
            case MEGNEVEZES:
                megnevezes = oszlop;
                break;
            case MENNYISEG:
                mennyiseg = oszlop;
                break;
            case EGYSEG:
                egyseg = oszlop;
                break;
            case TETELSZAM:
                tetelszam = oszlop;
                break;
            case FEJEZET:
                fejezet = oszlop;
                break;
            case ANYAG_EGYSEGAR:
                anyagEgysegar = oszlop;
                break;
            case DIJ_EGYSEGAR:
                dijEgysegar = oszlop;
                break;
            case ANYAG_OSSZEG:
                anyagOsszeg = oszlop;
                break;
            case DIJ_OSSZEG:
                dijOsszeg = oszlop;
                break;
            case SOROSSZEG:
                sorosszeg = oszlop;
                break;
            case EGYSEGAR:
                egysegar = oszlop;
                break;
            default:
                break;
        }
    }

    public Szerep szerep(int oszlopIndex) {
        if (oszlopIndex < 0) {
            return Szerep.NINCS;
        }
        for (Szerep szerep : Szerep.values()) {
            if (szerep != Szerep.NINCS && oszlop(szerep) == oszlopIndex) {
                return szerep;
            }
        }
        return Szerep.NINCS;
    }

    /**
     * Egy oszlop egy szerep. A korábbi szerep és a szerep korábbi oszlopa felszabadul.
     * Kézi felülírásnak számít.
     */
    public void oszlopSzerep(int oszlopIndex, Szerep uj) {
        if (oszlopIndex < 0) {
            return;
        }
        Szerep regi = szerep(oszlopIndex);
        if (regi != Szerep.NINCS) {
            allit(regi, -1);
        }
        if (uj != null && uj != Szerep.NINCS) {
            int masik = oszlop(uj);
            if (masik >= 0 && masik != oszlopIndex) {
                allit(uj, -1);
            }
            allit(uj, oszlopIndex);
        }
        kezi = true;
        bizonytalan = utkozes();
        if (!bizonytalan) {
            bizonytalanOk = "";
        }
    }

    public boolean vanEgysegarOszlop() {
        return anyagEgysegar >= 0 || dijEgysegar >= 0 || egysegar >= 0;
    }

    /**
     * A beemeléshez a Megnevezés és a Mennyiség kell. Az egységár hiánya nem állítja meg
     * az importot; a későbbi visszaírás kérheti.
     * Két Egységár oszlopnál a kézi választás megmarad.
     */
    public boolean folytathato() {
        return megnevezes >= 0 && mennyiseg >= 0 && !utkozes() && !feloldatlanEgysegarUtkozes();
    }

    public String hianyUzenet() {
        List<String> hiany = new ArrayList<>();
        if (megnevezes < 0) {
            hiany.add("Megnevezés");
        }
        if (mennyiseg < 0) {
            hiany.add("Mennyiség");
        }
        if (feloldatlanEgysegarUtkozes()) {
            hiany.add("az egységár oszlop kézi kiválasztása");
        }
        if (utkozes()) {
            hiany.add("egy oszlop csak egy szerepet kaphat");
        }
        if (hiany.isEmpty()) {
            return "";
        }
        return "A folytatáshoz jelölje ki: " + String.join(", ", hiany) + ".";
    }

    /** Nincs egységár szerep: import mehet, a visszaírás később kérheti az oszlopot. */
    public String visszaIrasiFigyelmeztetes() {
        if (vanEgysegarOszlop() || feloldatlanEgysegarUtkozes()) {
            return "";
        }
        return "Nincs kijelölt egységár oszlop. A beemelés folytatható, "
                + "a későbbi ár-visszaíráshoz azonban kell egy egységár oszlop.";
    }

    /**
     * A fejléc több azonos egységár szerepet tippelt, és még nincs kézzel kijelölt egységár.
     */
    public boolean feloldatlanEgysegarUtkozes() {
        if (vanEgysegarOszlop() || fejlecCimkek == null || fejlecCimkek.isEmpty()) {
            return false;
        }
        Map<Szerep, Integer> darab = new EnumMap<>(Szerep.class);
        for (String cimke : fejlecCimkek) {
            Szerep szerep = szerepACimkebol(cimke);
            if (szerep.egysegarSzerep()) {
                darab.put(szerep, darab.getOrDefault(szerep, 0) + 1);
            }
        }
        for (Integer db : darab.values()) {
            if (db != null && db > 1) {
                return true;
            }
        }
        return false;
    }

    public boolean utkozes() {
        Map<Szerep, Integer> latott = new EnumMap<>(Szerep.class);
        int max = oszlopDb();
        for (int i = 0; i < max; i++) {
            Szerep szerep = szerep(i);
            if (szerep == Szerep.NINCS) {
                continue;
            }
            if (latott.containsKey(szerep)) {
                return true;
            }
            latott.put(szerep, i);
        }
        return false;
    }

    private int oszlopDb() {
        int max = 0;
        for (Szerep szerep : Szerep.values()) {
            max = Math.max(max, oszlop(szerep) + 1);
        }
        if (fejlecCimkek != null) {
            max = Math.max(max, fejlecCimkek.size());
        }
        return max;
    }

    /** Fejléc címkékből tippel. Ütköző egységár oszlopoknál bizonytalan, kézi választás kell. */
    public static GipszKoltsegvetesOszlop talal(List<String> fejlecCimkek) {
        GipszKoltsegvetesOszlop mapping = new GipszKoltsegvetesOszlop();
        if (fejlecCimkek != null) {
            mapping.fejlecCimkek = new ArrayList<>(fejlecCimkek);
        }
        int db = mapping.fejlecCimkek.size();
        Szerep[] jelolt = new Szerep[db];
        Map<Szerep, Integer> darab = new EnumMap<>(Szerep.class);
        for (int i = 0; i < db; i++) {
            jelolt[i] = szerepACimkebol(mapping.fejlecCimkek.get(i));
            if (jelolt[i] != Szerep.NINCS) {
                darab.put(jelolt[i], darab.getOrDefault(jelolt[i], 0) + 1);
            }
        }
        List<String> okok = new ArrayList<>();
        for (Map.Entry<Szerep, Integer> bejegyzes : darab.entrySet()) {
            if (bejegyzes.getValue() != null && bejegyzes.getValue() > 1) {
                mapping.bizonytalan = true;
                okok.add("Több oszlop is „" + bejegyzes.getKey().cimke + "” szerepre hasonlít.");
            }
        }
        boolean ketEgyszeruEgysegar = darab.getOrDefault(Szerep.EGYSEGAR, 0) > 1;
        if (ketEgyszeruEgysegar) {
            mapping.bizonytalan = true;
            if (okok.stream().noneMatch(s -> s.contains("Egységár"))) {
                okok.add("Két Egységár oszlop van, válassza ki kézzel.");
            }
        }
        for (int i = 0; i < db; i++) {
            Szerep szerep = jelolt[i];
            if (szerep == Szerep.NINCS) {
                continue;
            }
            if (darab.getOrDefault(szerep, 0) > 1) {
                continue;
            }
            mapping.allit(szerep, i);
        }
        if (mapping.bizonytalan) {
            mapping.bizonytalanOk = String.join(" ", okok);
            if (mapping.bizonytalanOk.isBlank()) {
                mapping.bizonytalanOk = "A fejléc alapján az oszlopok nem egyértelműek, válasszon kézzel.";
            }
        }
        return mapping;
    }

    static Szerep szerepACimkebol(String cimke) {
        String kulcs = GipszKoltsegvetesIlleszto.fejlecKulcs(cimke);
        if (kulcs.isEmpty()) {
            return Szerep.NINCS;
        }
        if (kulcs.contains("tetelszam") || kulcs.contains("sorszam")) {
            return Szerep.TETELSZAM;
        }
        if (kulcs.contains("fejezet") || kulcs.contains("munkanem") || kulcs.contains("helyiseg")) {
            return Szerep.FEJEZET;
        }
        if (kulcs.contains("megnevez") || kulcs.contains("leiras") || kulcs.contains("munkatetel")
                || kulcs.equals("tetel")) {
            return Szerep.MEGNEVEZES;
        }
        if (kulcs.contains("menny")) {
            return Szerep.MENNYISEG;
        }
        if (egysegCimke(kulcs)) {
            return Szerep.EGYSEG;
        }
        boolean osszeg = osszegKulcs(kulcs);
        boolean anyag = anyagKulcs(kulcs);
        boolean dij = dijKulcs(kulcs);
        if (osszeg) {
            if (anyag && !dij) {
                return Szerep.ANYAG_OSSZEG;
            }
            if (dij && !anyag) {
                return Szerep.DIJ_OSSZEG;
            }
            return Szerep.SOROSSZEG;
        }
        if (anyag && dij) {
            return Szerep.EGYSEGAR;
        }
        if (anyag && (arJelleg(kulcs) || kulcs.equals("anyag"))) {
            return Szerep.ANYAG_EGYSEGAR;
        }
        if (dij && (arJelleg(kulcs) || kulcs.equals("dij") || kulcs.equals("munkadij")
                || kulcs.contains("munkadij") || kulcs.equals("dij egyseg"))) {
            return Szerep.DIJ_EGYSEGAR;
        }
        if (kulcs.contains("egysegar") || kulcs.contains(" ear") || kulcs.equals("ear")
                || kulcs.equals("ft egyseg") || kulcs.equals("ar") || kulcs.endsWith(" egysegar")) {
            return Szerep.EGYSEGAR;
        }
        if (GipszKoltsegvetesOlvaso.arSzeruKulcs(kulcs) && (kulcs.contains("egysegar") || kulcs.contains("ar"))) {
            return Szerep.EGYSEGAR;
        }
        return Szerep.NINCS;
    }

    private static boolean egysegCimke(String kulcs) {
        if (GipszKoltsegvetesOlvaso.arSzeruKulcs(kulcs)) {
            return false;
        }
        return kulcs.equals("egyseg") || kulcs.equals("egys") || kulcs.equals("mertekegyseg") || kulcs.equals("me")
                || kulcs.equals("m e") || kulcs.equals("egyseg me") || kulcs.startsWith("egyseg ")
                || kulcs.contains("mertekegyseg");
    }

    private static boolean osszegKulcs(String kulcs) {
        return kulcs.contains("osszeg") || kulcs.contains("osszesen") || kulcs.equals("netto")
                || kulcs.equals("brutto") || kulcs.contains("sorosszeg");
    }

    private static boolean anyagKulcs(String kulcs) {
        return kulcs.contains("anyag");
    }

    private static boolean dijKulcs(String kulcs) {
        if (kulcs.contains("munkadij") || kulcs.contains("dij")) {
            return true;
        }
        for (String token : kulcs.split(" ")) {
            if (token.equals("dij") || token.endsWith("dij")) {
                return true;
            }
        }
        return false;
    }

    private static boolean arJelleg(String kulcs) {
        return kulcs.contains("egysegar") || kulcs.contains("ear") || kulcs.contains(" ar")
                || kulcs.endsWith("ar") || kulcs.equals("ar") || kulcs.contains("ft")
                || GipszKoltsegvetesOlvaso.arSzeruKulcs(kulcs);
    }

    public String json() {
        try {
            return JSON.writeValueAsString(this);
        } catch (Exception ex) {
            return null;
        }
    }

    /** null vagy üres JSON: régi ajánlat, mapping nélkül. Hibás JSON szintén null. */
    public static GipszKoltsegvetesOszlop jsonbol(String json) {
        if (json == null || json.isBlank()) {
            return null;
        }
        try {
            GipszKoltsegvetesOszlop mapping = JSON.readValue(json, GipszKoltsegvetesOszlop.class);
            if (mapping == null) {
                return null;
            }
            if (mapping.lapNev == null) {
                mapping.lapNev = "";
            }
            if (mapping.bizonytalanOk == null) {
                mapping.bizonytalanOk = "";
            }
            if (mapping.fejlecCimkek == null) {
                mapping.fejlecCimkek = new ArrayList<>();
            }
            return mapping;
        } catch (Exception ex) {
            return null;
        }
    }

    public static GipszKoltsegvetesOszlop masolat(GipszKoltsegvetesOszlop forras) {
        if (forras == null) {
            return null;
        }
        return jsonbol(forras.json());
    }

    /**
     * Árazatlan, ha a kijelölt ároszlopok üresek. Ha van már ár, megmondja, hány tételben.
     */
    public String arAllapot(GipszKoltsegvetesOlvaso.OszlopKep kep) {
        int tetel = kep == null ? 0 : kep.tetelDb;
        int arazott = arazottSorDb(kep);
        if (tetel <= 0) {
            return "Nincs tételsor az előnézethez.";
        }
        if (arazott <= 0) {
            return "Árazatlan költségvetés.";
        }
        return arazott + " tételben már van ár.";
    }

    public int arazottSorDb(GipszKoltsegvetesOlvaso.OszlopKep kep) {
        if (kep == null || kep.tetelCellak == null) {
            return 0;
        }
        int db = 0;
        for (List<String> sor : kep.tetelCellak) {
            if (sorArazott(sor)) {
                db++;
            }
        }
        return db;
    }

    private boolean sorArazott(List<String> sor) {
        for (Szerep szerep : Szerep.values()) {
            if (!szerep.arSzerep()) {
                continue;
            }
            int oszlop = oszlop(szerep);
            if (oszlop < 0) {
                continue;
            }
            String szoveg = cella(sor, oszlop);
            if (szoveg.isEmpty()) {
                continue;
            }
            Double szam = GipszKoltsegvetesOlvaso.szam(szoveg);
            if (szam != null) {
                return true;
            }
        }
        return false;
    }

    private static String cella(List<String> sor, int index) {
        if (sor == null || index < 0 || index >= sor.size() || sor.get(index) == null) {
            return "";
        }
        return sor.get(index).trim();
    }

    @JsonIgnore
    public String osszegHianyCimke(Szerep szerep) {
        if (szerep == null || !szerep.osszegSzerep()) {
            return "";
        }
        return oszlop(szerep) < 0 ? "nincs ilyen oszlop" : "";
    }

    public static String oszlopBetu(int index) {
        if (index < 0) {
            return "";
        }
        StringBuilder sb = new StringBuilder();
        int n = index;
        while (n >= 0) {
            sb.insert(0, (char) ('A' + (n % 26)));
            n = n / 26 - 1;
        }
        return sb.toString();
    }
}
