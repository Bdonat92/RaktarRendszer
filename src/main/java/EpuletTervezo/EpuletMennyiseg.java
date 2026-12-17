package EpuletTervezo;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.text.Normalizer;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

/**
 * A tervező modelljének mennyisége, schemaVersion 1.
 *
 * <p>A fal hossza a {@code nodes} és a fal {@code nodeIds} töröttvonalából jön
 * (milliméter). Minden fal saját nettó m² sora: bruttó hossz×magasság,
 * mínusz a falra felférő nyílás. Ami kilóg a falból, nem vonódik le, és nem dob hibát.
 * A nyílás darab, a nyomvonal ({@code routes}, a {@code system} szerint) méter,
 * a {@code electrical} szerelvény darab.
 * Helyiséget a Java nem keres: a festés és a burkolás m² akkor kerül a listára,
 * ha a JSON tartalmaz {@code quantityLines} tömböt. Ha a tömb hiányzik,
 * {@link #szamol} és {@link #importSorok} a fal-, nyílás- és nyomvonal-mennyiséget adja.
 * Ha a tömb megvan (a gyökéren vagy a {@code model} alatt), az ajánlatba
 * {@link #importSorok} ezeket a sorokat viszi, a fal m² nem számolódik újra.
 * A modell ismert szélességű és magasságú nyílása ilyenkor is egy nyílászáró
 * tétel: a méret a mentett, azonosító szerinti sorra kerül, ha azon nincs méret.
 * A {@code KONSZIGNACIO} nem lesz belőle második nyílás.
 *
 * <p>Elfogadott alak a BuildingModel, és a bővített
 * {@code { "model": { ... }, "roomNames": { }, "quantityLines": [ ... ] }}.
 * A {@code roofs} és a {@code roomNames} mező nem számít bele az ajánlatba.
 * A {@code quantityLines} ismeretlen szakága (például {@code TETO}) kimarad, nem dob hibát,
 * és nem növeli a kőműves m²-t. A nyílás soron a {@code widthMm}/{@code heightMm} opcionális.
 * A {@code BERENDEZES}, {@code LEPCSO}, {@code PILLER}, {@code FALALLAPOT}, {@code RETEGRAD}
 * és {@code KONSZIGNACIO} sorok átmennek az összesítőbe. Nem szárazépítés m² és nem nyílás.
 */
public final class EpuletMennyiseg {

    private static final ObjectMapper MAPPER = new ObjectMapper();
    private static final BigDecimal HUSZ = BigDecimal.valueOf(20);

    private EpuletMennyiseg() {
    }

    /** Geometria újraszámolása. A {@code quantityLines} tömböt nem veszi át. */
    public static List<EpuletMennyisegSor> szamol(String json) {
        return szamolFa(modellCsomop(fa(json)));
    }

    /**
     * Ajánlati beolvasás. Ha van {@code quantityLines}, az a forrás, a fal m² nem számolódik újra.
     * A modell méretes nyílása ilyenkor is egy nyílászáró tétel marad; a konszignáció nem második tétel.
     * Ha a tömb hiányzik, ugyanaz, mint {@link #szamol}.
     */
    public static List<EpuletMennyisegSor> importSorok(String json) {
        JsonNode root = fa(json);
        JsonNode kesz = mennyisegTomb(root);
        if (kesz != null) {
            List<EpuletMennyisegSor> sorok = quantitySorok(kesz);
            // A mentett nyílászáró azonosító szerint, méret nélkül jön. A modell mérete
            // erre az egy sorra kerül. A konszignáció nem lesz második nyílás.
            nyilasMeretAModellbol(modellCsomop(root), sorok);
            return sorok;
        }
        return szamolFa(modellCsomop(root));
    }

    /** Érvényes JSON objektum. Mentés előtt hívható. */
    public static void ellenoriz(String json) {
        JsonNode node = fa(json);
        if (node == null || !node.isObject()) {
            throw new IllegalArgumentException("A modell JSON objektum legyen.");
        }
    }

    static JsonNode fa(String json) {
        if (json == null || json.isBlank()) {
            throw new IllegalArgumentException("Üres épületmodell.");
        }
        String szoveg = json.trim();
        if (!szoveg.isEmpty() && szoveg.charAt(0) == '\uFEFF') {
            szoveg = szoveg.substring(1).trim();
        }
        try {
            return MAPPER.readTree(szoveg);
        } catch (Exception ex) {
            throw new IllegalArgumentException("A modell JSON nem olvasható.", ex);
        }
    }

    private static List<EpuletMennyisegSor> szamolFa(JsonNode modell) {
        List<EpuletMennyisegSor> sorok = new ArrayList<>();
        if (modell == null || !modell.isObject()) {
            return sorok;
        }
        List<Fal> falak = new ArrayList<>();
        falakat(modell, falak);
        nyilasKotes(modell, falak);

        List<EpuletMennyisegSor> nyilasok = new ArrayList<>();
        for (Fal fal : falak) {
            double m2 = kerekit(fal.nettoM2());
            if (m2 != 0) {
                String szak = fal.discipline.isBlank() ? "SZARAZEPITES" : fal.discipline;
                EpuletMennyisegSor sor = new EpuletMennyisegSor();
                sor.discipline = szak;
                sor.unit = "m2";
                sor.quantity = m2;
                sor.roomName = ures(fal.roomName);
                sor.falId = ures(fal.id);
                sor.label = falCimke(szak, fal.id);
                sor.eszkozId = fal.eszkozId;
                sorok.add(sor);
            }
            for (Nyilas ny : fal.nyilasok) {
                EpuletMennyisegSor sor = new EpuletMennyisegSor();
                sor.discipline = ny.discipline.isBlank() ? "NYILASZARO" : ny.discipline;
                sor.unit = "db";
                sor.quantity = 1;
                sor.roomName = ures(ny.roomName).isEmpty() ? ures(fal.roomName) : ny.roomName;
                sor.falId = ures(fal.id);
                sor.label = ny.cimke();
                sor.eszkozId = ny.eszkozId;
                if (ny.szelessegM != null && ny.magassagM != null) {
                    sor.szelessegM = ny.szelessegM;
                    sor.magassagM = ny.magassagM;
                }
                nyilasok.add(sor);
            }
        }
        sorok.addAll(nyilasok);

        Map<String, Gyar> utak = new LinkedHashMap<>();
        Map<String, String> utCimke = new LinkedHashMap<>();
        for (JsonNode ut : tombok(modell, "routes", "nyomvonalak", "paths")) {
            BigDecimal meter = utHosszM(ut);
            if (meter.signum() <= 0) {
                continue;
            }
            String szak = utSzakag(ut);
            utak.computeIfAbsent(szak, k -> new Gyar()).add(meter, eszkoz(ut));
            String cimke = szoveg(elso(ut, "label", "name", "nev"));
            if (!cimke.isEmpty() && !utCimke.containsKey(szak)) {
                utCimke.put(szak, cimke);
            }
        }
        for (Map.Entry<String, Gyar> be : utak.entrySet()) {
            double m = kerekit(be.getValue().osszeg);
            if (m == 0) {
                continue;
            }
            EpuletMennyisegSor sor = new EpuletMennyisegSor();
            sor.discipline = be.getKey();
            sor.unit = "m";
            sor.quantity = m;
            String sajat = utCimke.get(be.getKey());
            sor.label = sajat == null || sajat.isBlank() ? szakagCimke(be.getKey()) + " nyomvonal" : sajat;
            sor.eszkozId = be.getValue().egyEszkoz();
            sorok.add(sor);
        }

        Map<String, Gyar> szerelveny = new LinkedHashMap<>();
        for (JsonNode eszkoz : tombok(modell, "devices", "electrical", "villamos", "fixtures")) {
            String szak = szakag(szoveg(elso(eszkoz, "discipline", "szakag", "trade")));
            if (szak.isEmpty()) {
                szak = "VILLAMOS";
            }
            BigDecimal db = darab(eszkoz);
            if (db.signum() <= 0) {
                continue;
            }
            szerelveny.computeIfAbsent(szak, k -> new Gyar()).add(db, eszkoz(eszkoz));
        }
        for (Map.Entry<String, Gyar> be : szerelveny.entrySet()) {
            double db = kerekit(be.getValue().osszeg);
            if (db == 0) {
                continue;
            }
            EpuletMennyisegSor sor = new EpuletMennyisegSor();
            sor.discipline = be.getKey();
            sor.unit = "db";
            sor.quantity = db;
            sor.label = szakagCimke(be.getKey()) + " szerelvény";
            sor.eszkozId = be.getValue().egyEszkoz();
            sorok.add(sor);
        }
        return sorok;
    }

    private static List<EpuletMennyisegSor> quantitySorok(JsonNode tomb) {
        List<EpuletMennyisegSor> sorok = new ArrayList<>();
        if (tomb == null || !tomb.isArray()) {
            return sorok;
        }
        for (JsonNode node : tomb) {
            if (node == null || !node.isObject()) {
                continue;
            }
            String nyersSzak = szoveg(elso(node, "discipline", "szakag", "trade"));
            String szak = szakag(nyersSzak);
            if (!nyersSzak.isEmpty() && !ismertMennyisegSzakag(szak)) {
                continue;
            }
            EpuletMennyisegSor sor = new EpuletMennyisegSor();
            sor.discipline = szak;
            sor.roomName = szoveg(elso(node, "roomName", "room", "helyiseg", "helyisegNev"));
            sor.eszkozId = eszkoz(node);
            sor.unit = egyseg(szoveg(elso(node, "unit", "egyseg")));
            if (sor.unit.isEmpty()) {
                sor.unit = alapEgyseg(sor.discipline);
            }
            BigDecimal menny = elsoSzam(node, "quantity", "mennyiseg", "qty");
            sor.quantity = menny == null ? 0 : kerekit(menny, "m3".equals(sor.unit) ? 3 : 2);
            sor.label = szoveg(elso(node, "label", "name", "nev", "megnevezes"));
            BigDecimal szel = meretM(node, "widthMm", "szelessegMm", "widthM", "szelessegM", "width", "szelesseg");
            BigDecimal mag = meretM(node, "heightMm", "magassagMm", "heightM", "magassagM", "height", "magassag");
            if (szel != null && mag != null && szel.signum() > 0 && mag.signum() > 0) {
                sor.szelessegM = szel.doubleValue();
                sor.magassagM = mag.doubleValue();
            }
            sorok.add(sor);
        }
        return sorok;
    }

    /**
     * A mentett mennyiség mellett a modell ismert méretű nyílása adja az egyetlen nyílászárót.
     * Üres mennyiséglistán a geometria nem jön vissza. A konszignáció sorhoz nem nyúl.
     */
    private static void nyilasMeretAModellbol(JsonNode modell, List<EpuletMennyisegSor> sorok) {
        if (sorok == null || sorok.isEmpty()) {
            return;
        }
        List<ModellNyilas> nyilasok = modellNyilasok(modell);
        if (nyilasok.isEmpty()) {
            return;
        }
        List<EpuletMennyisegSor> nyilaszaro = new ArrayList<>();
        for (EpuletMennyisegSor sor : sorok) {
            if (sor != null && "NYILASZARO".equals(sor.discipline) && "db".equals(sor.unit)) {
                nyilaszaro.add(sor);
            }
        }
        boolean[] sorKesz = new boolean[nyilaszaro.size()];
        boolean[] nyilasKesz = new boolean[nyilasok.size()];
        for (int i = 0; i < nyilasok.size(); i++) {
            String id = nyilasok.get(i).nyilas.id;
            if (id == null || id.isBlank()) {
                continue;
            }
            for (int j = 0; j < nyilaszaro.size(); j++) {
                if (sorKesz[j] || !cimkeAzonosito(nyilaszaro.get(j).label, id)) {
                    continue;
                }
                meretetAtvesz(nyilaszaro.get(j), nyilasok.get(i));
                sorKesz[j] = true;
                nyilasKesz[i] = true;
                break;
            }
        }
        parositMeretNelkul(nyilasok, nyilasKesz, nyilaszaro, sorKesz);
        parositMarMeretes(nyilasok, nyilasKesz, nyilaszaro, sorKesz);
        for (int i = 0; i < nyilasok.size(); i++) {
            if (!nyilasKesz[i]) {
                sorok.add(nyilasSor(nyilasok.get(i)));
            }
        }
    }

    private static void parositMeretNelkul(List<ModellNyilas> nyilasok, boolean[] nyilasKesz,
            List<EpuletMennyisegSor> nyilaszaro, boolean[] sorKesz) {
        int j = 0;
        for (int i = 0; i < nyilasok.size(); i++) {
            if (nyilasKesz[i]) {
                continue;
            }
            while (j < nyilaszaro.size() && (sorKesz[j] || vanMeret(nyilaszaro.get(j)))) {
                j++;
            }
            if (j >= nyilaszaro.size()) {
                return;
            }
            meretetAtvesz(nyilaszaro.get(j), nyilasok.get(i));
            sorKesz[j] = true;
            nyilasKesz[i] = true;
            j++;
        }
    }

    /** A már méretes sor lefoglal egy modellnyílást, a beírt méret marad, második tétel nem keletkezik. */
    private static void parositMarMeretes(List<ModellNyilas> nyilasok, boolean[] nyilasKesz,
            List<EpuletMennyisegSor> nyilaszaro, boolean[] sorKesz) {
        int j = 0;
        for (int i = 0; i < nyilasok.size(); i++) {
            if (nyilasKesz[i]) {
                continue;
            }
            while (j < nyilaszaro.size() && (sorKesz[j] || !vanMeret(nyilaszaro.get(j)))) {
                j++;
            }
            if (j >= nyilaszaro.size()) {
                return;
            }
            sorKesz[j] = true;
            nyilasKesz[i] = true;
            j++;
        }
    }

    private static void meretetAtvesz(EpuletMennyisegSor sor, ModellNyilas hely) {
        if (!vanMeret(sor)) {
            sor.szelessegM = hely.nyilas.szelessegM;
            sor.magassagM = hely.nyilas.magassagM;
        }
        if (sor.falId == null || sor.falId.isBlank()) {
            sor.falId = ures(hely.fal.id);
        }
    }

    private static boolean vanMeret(EpuletMennyisegSor sor) {
        return sor.szelessegM != null && sor.magassagM != null && sor.szelessegM > 0 && sor.magassagM > 0;
    }

    private static boolean cimkeAzonosito(String cimke, String id) {
        if (cimke == null || id == null || id.isBlank()) {
            return false;
        }
        String keres = id.trim().toLowerCase(Locale.ROOT);
        for (String token : cimke.toLowerCase(Locale.ROOT).split("[^\\p{L}\\p{N}]+")) {
            if (keres.equals(token)) {
                return true;
            }
        }
        return false;
    }

    private static EpuletMennyisegSor nyilasSor(ModellNyilas hely) {
        Nyilas ny = hely.nyilas;
        EpuletMennyisegSor sor = new EpuletMennyisegSor();
        sor.discipline = ny.discipline == null || ny.discipline.isBlank() ? "NYILASZARO" : ny.discipline;
        sor.unit = "db";
        sor.quantity = 1;
        String szoba = ures(ny.roomName);
        sor.roomName = szoba.isEmpty() ? ures(hely.fal.roomName) : szoba;
        sor.falId = ures(hely.fal.id);
        sor.label = ny.cimke();
        sor.eszkozId = ny.eszkozId;
        sor.szelessegM = ny.szelessegM;
        sor.magassagM = ny.magassagM;
        return sor;
    }

    private static List<ModellNyilas> modellNyilasok(JsonNode modell) {
        List<ModellNyilas> lista = new ArrayList<>();
        if (modell == null || !modell.isObject()) {
            return lista;
        }
        List<Fal> falak = new ArrayList<>();
        falakat(modell, falak);
        nyilasKotes(modell, falak);
        Set<String> latott = new HashSet<>();
        for (Fal fal : falak) {
            for (Nyilas ny : fal.nyilasok) {
                if (ny.szelessegM == null || ny.magassagM == null || ny.szelessegM <= 0 || ny.magassagM <= 0) {
                    continue;
                }
                if (ny.id != null && !ny.id.isBlank() && !latott.add(ny.id)) {
                    continue;
                }
                lista.add(new ModellNyilas(fal, ny));
            }
        }
        return lista;
    }

    private static String alapEgyseg(String szak) {
        if ("NYILASZARO".equals(szak) || "VILLAMOS".equals(szak)
                || "BERENDEZES".equals(szak) || "KONSZIGNACIO".equals(szak)) {
            return "db";
        }
        if ("GEPESZET".equals(szak)) {
            return "m";
        }
        if ("RETEGRAD".equals(szak)) {
            return "m3";
        }
        if ("PILLER".equals(szak)) {
            return "db";
        }
        if (!szak.isEmpty()) {
            return "m2";
        }
        return "";
    }

    private static void falakat(JsonNode modell, List<Fal> ki) {
        Map<String, BigDecimal[]> csomopontok = csomopontok(modell);
        hozzaadFalTomb(elso(modell, "walls", "falak"), ki, csomopontok);
        for (String szintNev : new String[] {"levels", "storeys", "floors", "szintek"}) {
            JsonNode szintek = modell.get(szintNev);
            if (szintek == null || !szintek.isArray()) {
                continue;
            }
            for (JsonNode szint : szintek) {
                if (szint != null && szint.isObject()) {
                    hozzaadFalTomb(elso(szint, "walls", "falak"), ki, csomopontok);
                }
            }
        }
    }

    private static Map<String, BigDecimal[]> csomopontok(JsonNode modell) {
        Map<String, BigDecimal[]> map = new HashMap<>();
        JsonNode tomb = modell.get("nodes");
        if (tomb == null || !tomb.isArray()) {
            return map;
        }
        for (JsonNode node : tomb) {
            if (node == null || !node.isObject()) {
                continue;
            }
            String id = szoveg(elso(node, "id"));
            if (id.isEmpty()) {
                continue;
            }
            map.put(id, new BigDecimal[] {szamVagyNulla(node.get("x")), szamVagyNulla(node.get("y"))});
        }
        return map;
    }

    private static void hozzaadFalTomb(JsonNode tomb, List<Fal> ki, Map<String, BigDecimal[]> csomopontok) {
        if (tomb == null || !tomb.isArray()) {
            return;
        }
        for (JsonNode node : tomb) {
            Fal fal = fal(node, csomopontok);
            if (fal != null) {
                ki.add(fal);
            }
        }
    }

    private static Fal fal(JsonNode node, Map<String, BigDecimal[]> csomopontok) {
        if (node == null || !node.isObject()) {
            return null;
        }
        Fal fal = new Fal();
        fal.id = szoveg(elso(node, "id", "wallId"));
        fal.discipline = szakag(szoveg(elso(node, "discipline", "szakag", "trade")));
        fal.roomName = szoveg(elso(node, "roomName", "room", "helyiseg"));
        fal.eszkozId = eszkoz(node);
        BigDecimal nodeHossz = hosszNodeok(node, csomopontok);
        BigDecimal hossz = nodeHossz;
        if (hossz == null) {
            hossz = meretMm(node, "lengthMm", "hosszMm", "lengthM", "hosszM", "length", "hossz");
        }
        if (hossz == null) {
            hossz = vegpontMm(node);
        }
        BigDecimal mag = meretMm(node, "heightMm", "magassagMm", "heightM", "magassagM", "height", "magassag");
        fal.hosszMm = hossz == null ? BigDecimal.ZERO : hossz.max(BigDecimal.ZERO);
        fal.magMm = mag == null ? BigDecimal.ZERO : mag.max(BigDecimal.ZERO);
        boolean vanNyilasTomb = node.has("openings") || node.has("nyilasok") || node.has("nyilaszarok");
        for (JsonNode ny : tombok(node, "openings", "nyilasok", "nyilaszarok")) {
            Nyilas nyilas = nyilas(ny, null);
            if (nyilas != null) {
                fal.nyilasok.add(nyilas);
            }
        }
        if (!vanNyilasTomb) {
            for (JsonNode ny : tombok(node, "doors")) {
                Nyilas nyilas = nyilas(ny, "door");
                if (nyilas != null) {
                    fal.nyilasok.add(nyilas);
                }
            }
            for (JsonNode ny : tombok(node, "windows")) {
                Nyilas nyilas = nyilas(ny, "window");
                if (nyilas != null) {
                    fal.nyilasok.add(nyilas);
                }
            }
        }
        return fal;
    }

    private static void nyilasKotes(JsonNode modell, List<Fal> falak) {
        for (JsonNode node : tombok(modell, "openings", "nyilasok", "nyilaszarok")) {
            String falId = szoveg(elso(node, "wallId", "falId"));
            Fal cel = null;
            if (!falId.isEmpty()) {
                for (Fal fal : falak) {
                    if (falId.equals(fal.id)) {
                        cel = fal;
                        break;
                    }
                }
            }
            Nyilas nyilas = nyilas(node, null);
            if (nyilas == null) {
                continue;
            }
            if (cel == null) {
                Fal laza = new Fal();
                laza.nyilasok.add(nyilas);
                falak.add(laza);
            } else {
                cel.nyilasok.add(nyilas);
            }
        }
    }

    private static Nyilas nyilas(JsonNode node, String fajtaKenyszer) {
        if (node == null || node.isNull()) {
            return null;
        }
        if (node.isNumber()) {
            return null;
        }
        Nyilas ny = new Nyilas();
        if (node.isObject()) {
        ny.id = szoveg(elso(node, "id"));
        ny.kind = fajtaKenyszer == null ? szoveg(elso(node, "kind", "type", "tipus")) : fajtaKenyszer;
        ny.discipline = szakag(szoveg(elso(node, "discipline", "szakag")));
        BigDecimal offset = elsoSzam(node, "offsetMm");
        ny.offsetMm = offset == null ? BigDecimal.ZERO : offset;
            ny.roomName = szoveg(elso(node, "roomName", "room", "helyiseg"));
            ny.label = szoveg(elso(node, "label", "name", "nev"));
            ny.eszkozId = eszkoz(node);
            BigDecimal szel = meretM(node, "widthMm", "szelessegMm", "widthM", "szelessegM", "width", "szelesseg");
            BigDecimal mag = meretM(node, "heightMm", "magassagMm", "heightM", "magassagM", "height", "magassag");
            if (szel != null && szel.signum() > 0) {
                ny.szelessegMm = szel.movePointRight(3);
                ny.szelessegM = szel.doubleValue();
            }
            if (mag != null && mag.signum() > 0) {
                ny.magassagMm = mag.movePointRight(3);
                ny.magassagM = mag.doubleValue();
            }
        }
        return ny;
    }

    private static String utSzakag(JsonNode ut) {
        if (elso(ut, "system", "rendszer") != null) {
            String rendszer = szakag(szoveg(elso(ut, "system", "rendszer")));
            return "VILLAMOS".equals(rendszer) ? "VILLAMOS" : "GEPESZET";
        }
        String szak = szakag(szoveg(elso(ut, "discipline", "szakag", "trade")));
        return szak.isEmpty() ? "GEPESZET" : szak;
    }

    private static BigDecimal hosszNodeok(JsonNode wall, Map<String, BigDecimal[]> csomopontok) {
        JsonNode ids = wall.get("nodeIds");
        if (ids == null || !ids.isArray() || ids.size() < 2) {
            return null;
        }
        BigDecimal hossz = BigDecimal.ZERO;
        for (int i = 1; i < ids.size(); i++) {
            BigDecimal[] a = csomopontok.get(szoveg(ids.get(i - 1)));
            BigDecimal[] b = csomopontok.get(szoveg(ids.get(i)));
            if (a == null || b == null) {
                continue;
            }
            hossz = hossz.add(szakaszMm(a[0], a[1], b[0], b[1]));
        }
        return hossz;
    }

    /** Tengelypárhuzamos szakasz egész milliméter, ferde szakasz átfogó. */
    private static BigDecimal szakaszMm(BigDecimal x1, BigDecimal y1, BigDecimal x2, BigDecimal y2) {
        BigDecimal dx = x2.subtract(x1);
        BigDecimal dy = y2.subtract(y1);
        if (dx.signum() == 0) {
            return dy.abs();
        }
        if (dy.signum() == 0) {
            return dx.abs();
        }
        return ketKoordMm(x1, y1, BigDecimal.ZERO, x2, y2, BigDecimal.ZERO);
    }

    private static BigDecimal utHosszM(JsonNode ut) {
        if (ut == null || !ut.isObject()) {
            return BigDecimal.ZERO;
        }
        BigDecimal explicit = meretM(ut, "lengthMm", "hosszMm", "lengthM", "hosszM", "length", "hossz");
        if (explicit != null && explicit.signum() > 0) {
            return explicit;
        }
        JsonNode pontok = elso(ut, "points", "pontok", "vertices", "polyline");
        if (pontok == null || !pontok.isArray() || pontok.size() < 2) {
            return BigDecimal.ZERO;
        }
        BigDecimal mm = BigDecimal.ZERO;
        JsonNode elozo = null;
        for (JsonNode pont : pontok) {
            if (elozo != null) {
                mm = mm.add(ketPontMm(elozo, pont));
            }
            elozo = pont;
        }
        return mm.movePointLeft(3);
    }

    private static BigDecimal vegpontMm(JsonNode o) {
        if (o.has("x1") || o.has("x2")) {
            return ketKoordMm(
                    szamVagyNulla(o.get("x1")), szamVagyNulla(o.get("y1")), szamVagyNulla(o.get("z1")),
                    szamVagyNulla(o.get("x2")), szamVagyNulla(o.get("y2")), szamVagyNulla(o.get("z2")));
        }
        JsonNode a = elso(o, "a", "start", "from", "p1");
        JsonNode b = elso(o, "b", "end", "to", "p2");
        if (a != null && b != null) {
            return ketPontMm(a, b);
        }
        return null;
    }

    private static BigDecimal ketPontMm(JsonNode a, JsonNode b) {
        return ketKoordMm(koord(a, "x"), koord(a, "y"), koord(a, "z"), koord(b, "x"), koord(b, "y"), koord(b, "z"));
    }

    private static BigDecimal ketKoordMm(BigDecimal x1, BigDecimal y1, BigDecimal z1,
            BigDecimal x2, BigDecimal y2, BigDecimal z2) {
        double dx = x2.subtract(x1).doubleValue();
        double dy = y2.subtract(y1).doubleValue();
        double dz = z2.subtract(z1).doubleValue();
        double mm = Math.hypot(Math.hypot(dx, dy), dz);
        if (Double.isFinite(mm) && Math.abs(mm - Math.rint(mm)) < 1e-6) {
            mm = Math.rint(mm);
        }
        if (!Double.isFinite(mm) || mm < 0) {
            return BigDecimal.ZERO;
        }
        return BigDecimal.valueOf(mm);
    }

    private static BigDecimal koord(JsonNode pont, String nev) {
        if (pont == null || pont.isNull()) {
            return BigDecimal.ZERO;
        }
        if (pont.isArray()) {
            int index = "x".equals(nev) ? 0 : "y".equals(nev) ? 1 : 2;
            if (index >= pont.size()) {
                return BigDecimal.ZERO;
            }
            BigDecimal szam = szam(pont.get(index));
            return szam == null ? BigDecimal.ZERO : szam;
        }
        if (pont.isObject()) {
            BigDecimal szam = szam(pont.get(nev));
            return szam == null ? BigDecimal.ZERO : szam;
        }
        return BigDecimal.ZERO;
    }

    /**
     * Milliméter. A *Mm mező mm, a *M mező méter.
     * A csupasz szám 20 fölött és tört nélkül milliméter, különben méter (4 és 2,7 méter, 4000 és 2700 mm).
     */
    private static BigDecimal meretMm(JsonNode node, String mmA, String mmB, String mA, String mB, String csupaszA, String csupaszB) {
        BigDecimal mm = elsoSzam(node, mmA, mmB);
        if (mm != null) {
            return mm;
        }
        BigDecimal meter = elsoSzam(node, mA, mB);
        if (meter != null) {
            return meter.movePointRight(3);
        }
        BigDecimal csupasz = elsoSzam(node, csupaszA, csupaszB);
        if (csupasz == null) {
            return null;
        }
        if (csupasz.scale() > 0 || csupasz.abs().compareTo(HUSZ) <= 0) {
            return csupasz.movePointRight(3);
        }
        return csupasz;
    }

    /** Méter. */
    private static BigDecimal meretM(JsonNode node, String mmA, String mmB, String mA, String mB, String csupaszA, String csupaszB) {
        BigDecimal mm = meretMm(node, mmA, mmB, mA, mB, csupaszA, csupaszB);
        return mm == null ? null : mm.movePointLeft(3);
    }

    private static BigDecimal darab(JsonNode node) {
        if (node == null || node.isNull()) {
            return BigDecimal.ZERO;
        }
        if (node.isNumber()) {
            return node.decimalValue().max(BigDecimal.ZERO);
        }
        BigDecimal db = elsoSzam(node, "quantity", "count", "db", "mennyiseg");
        if (db == null) {
            return BigDecimal.ONE;
        }
        return db.max(BigDecimal.ZERO);
    }

    private static Integer eszkoz(JsonNode node) {
        if (node == null || !node.isObject()) {
            return null;
        }
        JsonNode id = elso(node, "eszkozId", "eszkoz_id", "deviceId");
        if (id == null || id.isNull()) {
            return null;
        }
        int szam;
        if (id.isNumber()) {
            szam = id.intValue();
        } else {
            try {
                szam = Integer.parseInt(id.asText().trim());
            } catch (NumberFormatException ex) {
                return null;
            }
        }
        return szam != 0 ? szam : null;
    }

    private static JsonNode modellCsomop(JsonNode root) {
        if (root == null || !root.isObject()) {
            return root;
        }
        JsonNode model = root.get("model");
        if (model != null && model.isObject() && (model.has("schemaVersion") || vanGeometria(model))) {
            return model;
        }
        return root;
    }

    private static boolean vanGeometria(JsonNode n) {
        return n.has("walls") || n.has("falak") || n.has("levels") || n.has("storeys")
                || n.has("floors") || n.has("szintek") || n.has("routes") || n.has("devices")
                || n.has("openings");
    }

    private static JsonNode mennyisegTomb(JsonNode root) {
        if (root == null || !root.isObject()) {
            return null;
        }
        JsonNode sajat = root.get("quantityLines");
        if (sajat != null && sajat.isArray()) {
            return sajat;
        }
        JsonNode model = root.get("model");
        if (model != null && model.isObject()) {
            JsonNode belso = model.get("quantityLines");
            if (belso != null && belso.isArray()) {
                return belso;
            }
        }
        return null;
    }

    private static List<JsonNode> tombok(JsonNode szulo, String... nevek) {
        List<JsonNode> lista = new ArrayList<>();
        if (szulo == null || !szulo.isObject()) {
            return lista;
        }
        for (String nev : nevek) {
            JsonNode tomb = szulo.get(nev);
            if (tomb != null && tomb.isArray()) {
                tomb.forEach(lista::add);
            }
        }
        return lista;
    }

    private static JsonNode elso(JsonNode node, String... nevek) {
        if (node == null || !node.isObject()) {
            return null;
        }
        for (String nev : nevek) {
            JsonNode talalat = node.get(nev);
            if (talalat != null && !talalat.isNull()) {
                return talalat;
            }
        }
        return null;
    }

    private static BigDecimal elsoSzam(JsonNode node, String... nevek) {
        JsonNode talalat = elso(node, nevek);
        return talalat == null ? null : szam(talalat);
    }

    private static BigDecimal szam(JsonNode node) {
        if (node == null || node.isNull()) {
            return null;
        }
        if (node.isNumber()) {
            return node.decimalValue();
        }
        if (node.isTextual()) {
            String szoveg = node.asText().trim().replace(',', '.');
            if (szoveg.isEmpty()) {
                return null;
            }
            try {
                return new BigDecimal(szoveg);
            } catch (NumberFormatException ex) {
                return null;
            }
        }
        return null;
    }

    private static BigDecimal szamVagyNulla(JsonNode node) {
        BigDecimal szam = szam(node);
        return szam == null ? BigDecimal.ZERO : szam;
    }

    private static String szoveg(JsonNode node) {
        if (node == null || node.isNull()) {
            return "";
        }
        String szoveg = node.asText("").trim();
        return "null".equalsIgnoreCase(szoveg) ? "" : szoveg;
    }

    private static String ures(String szoveg) {
        return szoveg == null ? "" : szoveg.trim();
    }

    /**
     * Ajánlatba átvett szakág. A tető {@code TETO} és minden más ismeretlen kód kimarad.
     * A generálkivitelezői kódok nem a gipszkarton árazóba mennek.
     */
    private static boolean ismertMennyisegSzakag(String szak) {
        return switch (szak) {
            case "SZARAZEPITES", "FALAZAT", "FESTES", "BURKOLAS", "VILLAMOS", "GEPESZET", "NYILASZARO",
                    "BERENDEZES", "LEPCSO", "PILLER", "FALALLAPOT", "RETEGRAD", "KONSZIGNACIO" -> true;
            default -> false;
        };
    }

    static String szakag(String raw) {
        if (raw == null || raw.isBlank()) {
            return "";
        }
        String csupasz = Normalizer.normalize(raw, Normalizer.Form.NFD).replaceAll("\\p{M}", "");
        String kod = csupasz.toUpperCase(Locale.ROOT).replaceAll("[^A-Z0-9]", "");
        return switch (kod) {
            case "DRYWALL", "GIPSZ", "GIPSZKARTON", "SZARAZ", "SZARAZEPITES" -> "SZARAZEPITES";
            case "MASONRY", "KOMUVES", "FALAZAS", "FALAZAT" -> "FALAZAT";
            case "PAINT", "PAINTING", "FESTES", "FESTEK" -> "FESTES";
            case "TILE", "TILING", "BURKOLAT", "BURKOLAS" -> "BURKOLAS";
            case "ELECTRICAL", "ELECTRIC", "VILLAMOS", "VILLANY" -> "VILLAMOS";
            case "HVAC", "PLUMBING", "GEPESZET", "GEPESZ" -> "GEPESZET";
            case "OPENING", "OPENINGS", "DOOR", "WINDOW", "NYILASZARO", "NYILAS" -> "NYILASZARO";
            case "BERENDEZES", "BUTOR", "FURNITURE" -> "BERENDEZES";
            case "LEPCSO", "STAIR", "STAIRS" -> "LEPCSO";
            case "PILLER", "PILLAR", "COLUMN" -> "PILLER";
            case "FALALLAPOT" -> "FALALLAPOT";
            case "RETEGRAD", "LAYER" -> "RETEGRAD";
            case "KONSZIGNACIO" -> "KONSZIGNACIO";
            default -> kod;
        };
    }

    static String egyseg(String raw) {
        if (raw == null || raw.isBlank()) {
            return "";
        }
        String kod = raw.trim().toLowerCase(Locale.ROOT).replace("²", "2").replace("³", "3").replace(" ", "");
        if ("m2".equals(kod) || "nm".equals(kod) || "m^2".equals(kod) || "sqm".equals(kod)) {
            return "m2";
        }
        if ("m3".equals(kod) || "m^3".equals(kod) || "cbm".equals(kod)) {
            return "m3";
        }
        if ("db".equals(kod) || "darab".equals(kod) || "pcs".equals(kod) || "piece".equals(kod)) {
            return "db";
        }
        if ("m".equals(kod) || "fm".equals(kod) || "lm".equals(kod) || "meter".equals(kod)) {
            return "m";
        }
        return kod;
    }

    private static String falCimke(String szak, String id) {
        String alap = szakagCimke(szak) + " nettó fal";
        String fal = ures(id);
        return fal.isEmpty() ? alap : alap + " " + fal;
    }

    static String szakagCimke(String kod) {
        return switch (kod == null ? "" : kod) {
            case "SZARAZEPITES" -> "Szárazépítés";
            case "FALAZAT", "KOMUVES" -> "Kőműves";
            case "FESTES" -> "Festés";
            case "BURKOLAT", "BURKOLAS" -> "Burkolat";
            case "VILLAMOS" -> "Villamos";
            case "GEPESZET" -> "Gépészet";
            case "NYILASZARO" -> "Nyílászáró";
            case "BERENDEZES" -> "Berendezés";
            case "LEPCSO" -> "Lépcső";
            case "PILLER" -> "Pillér";
            case "FALALLAPOT" -> "Falállapot";
            case "RETEGRAD" -> "Falréteg";
            case "KONSZIGNACIO" -> "Konszignáció";
            default -> kod == null ? "" : kod;
        };
    }

    private static double kerekit(BigDecimal ertek) {
        return kerekit(ertek, 2);
    }

    private static double kerekit(BigDecimal ertek, int tizedes) {
        if (ertek == null) {
            return 0;
        }
        return ertek.setScale(tizedes, RoundingMode.HALF_UP).doubleValue();
    }

    private static final class Gyar {
        private BigDecimal osszeg = BigDecimal.ZERO;
        private Integer eszkoz;
        private boolean eszkozTiszta = true;
        private int db;

        void add(BigDecimal ertek, Integer eszkozId) {
            if (ertek != null) {
                osszeg = osszeg.add(ertek);
            }
            db++;
            if (db == 1) {
                eszkoz = eszkozId;
                eszkozTiszta = eszkozId != null;
            } else if (eszkozId == null || eszkoz == null || !eszkoz.equals(eszkozId)) {
                eszkozTiszta = false;
            }
        }

        Integer egyEszkoz() {
            return eszkozTiszta ? eszkoz : null;
        }
    }

    private static final class Fal {
        private String id = "";
        private String discipline = "";
        private String roomName = "";
        private Integer eszkozId;
        private BigDecimal hosszMm = BigDecimal.ZERO;
        private BigDecimal magMm = BigDecimal.ZERO;
        private final List<Nyilas> nyilasok = new ArrayList<>();

        private BigDecimal nettoM2() {
            BigDecimal brutto = hosszMm.movePointLeft(3).multiply(magMm.movePointLeft(3));
            BigDecimal levon = BigDecimal.ZERO;
            for (Nyilas ny : nyilasok) {
                if (!nyilasBelefer(ny, hosszMm)) {
                    continue;
                }
                levon = levon.add(ny.szelessegMm.movePointLeft(3).multiply(ny.magassagMm.movePointLeft(3)));
            }
            BigDecimal netto = brutto.subtract(levon);
            return netto.signum() < 0 ? BigDecimal.ZERO : netto;
        }
    }

    private static final BigDecimal EZREDES = new BigDecimal("0.001");

    /** A nyílás csak akkor vonódik le, ha az offsettől a szélesség végéig a falon marad. */
    private static boolean nyilasBelefer(Nyilas ny, BigDecimal hosszMm) {
        if (ny.szelessegMm == null || ny.magassagMm == null) {
            return false;
        }
        if (ny.szelessegMm.signum() <= 0 || ny.magassagMm.signum() <= 0) {
            return false;
        }
        BigDecimal offset = ny.offsetMm == null ? BigDecimal.ZERO : ny.offsetMm;
        if (offset.compareTo(EZREDES.negate()) < 0) {
            return false;
        }
        BigDecimal fal = hosszMm == null ? BigDecimal.ZERO : hosszMm;
        return offset.add(ny.szelessegMm).compareTo(fal.add(EZREDES)) <= 0;
    }

    private static final class Nyilas {
        private String id = "";
        private String kind = "";
        private String discipline = "";
        private String roomName = "";
        private String label = "";
        private Integer eszkozId;
        private BigDecimal offsetMm = BigDecimal.ZERO;
        private BigDecimal szelessegMm;
        private BigDecimal magassagMm;
        private Double szelessegM;
        private Double magassagM;

        private String cimke() {
            if (label != null && !label.isBlank()) {
                return label.trim();
            }
            String fajta = kind == null ? "" : kind.toLowerCase(Locale.ROOT);
            String azonosito = id == null || id.isBlank() ? "" : " " + id.trim();
            if (fajta.contains("door") || fajta.contains("ajto") || fajta.contains("ajtó")) {
                return "Ajtó" + azonosito;
            }
            if (fajta.contains("window") || fajta.contains("ablak")) {
                return "Ablak" + azonosito;
            }
            return "Nyílás" + azonosito;
        }
    }

    private record ModellNyilas(Fal fal, Nyilas nyilas) {
    }
}
