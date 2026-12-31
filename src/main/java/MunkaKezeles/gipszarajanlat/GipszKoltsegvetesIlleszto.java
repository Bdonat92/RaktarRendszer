package MunkaKezeles.gipszarajanlat;

import java.text.Normalizer;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Árazatlan tétel illesztése a gipszkarton normákra.
 * Sorrend: megtanult szótár, majd szabálypont, a bizonytalanokat a hívó Gemini felé küldi.
 */
public final class GipszKoltsegvetesIlleszto {

    private static final Locale HU = new Locale("hu", "HU");
    private static final Pattern PROFIL = Pattern.compile("\\b(cw|uw|cd|ud|ua)\\s*[-./]?\\s*(50|75|100|60|28|27)\\b");
    private static final Pattern SZELESSEG = Pattern.compile("\\b(50|75|100|125|150)\\s*-?\\s*(?:os|es|as)\\b");
    private static final Pattern RETEG_X = Pattern.compile("(\\d)\\s*[x×]\\s*(6|9[.,]5|12[.,]5|15|18)\\b");
    private static final Pattern RETEG_SZO = Pattern.compile("(\\d)\\s*(?:reteg|rtg)\\b");
    private static final Pattern VASTAGSAG = Pattern.compile("\\b(6|9[.,]5|12[.,]5|15|18)(?:\\s*mm)?\\b");
    private static final Set<String> TOLTLEK = new HashSet<>(Set.of(
            "gipsz", "gipszkarton", "karton", "lapok", "lapra", "szereles", "szerelese", "szerelesevel",
            "mindket", "mindketoldali", "oldalon", "oldal", "oldali", "valamint", "teljes", "felulet",
            "feluleten", "felulete", "belso", "kulso", "tetel", "munka", "anyag", "munkadij",
            "beepites", "beepitese", "keszites", "keszitese", "szerint", "szerinti", "minden",
            "illetve", "rendszer", "rendszere", "profil", "profilok", "vaza",
            "normal", "norma", "impregn", "impregnalt", "tuzgatlo"));

    private GipszKoltsegvetesIlleszto() {
    }

    public static final class SzotarTalalat {
        public final int eszkozId;
        public final int normaId;

        public SzotarTalalat(int eszkozId, int normaId) {
            this.eszkozId = eszkozId;
            this.normaId = normaId;
        }
    }

    public static String normalizaltFraze(String szoveg) {
        String t = indexNelkul(szoveg == null ? "" : szoveg);
        t = fold(t).replace('²', '2').replace(',', '.');
        t = t.replaceAll("(\\d)\\.(\\d)", "$1\u0001$2");
        t = t.replaceAll("[^a-z0-9\u0001]+", " ");
        t = t.replace('\u0001', '.');
        t = t.replaceAll("\\b(cw|uw|cd|ud|ua)\\s+(\\d{2,3})\\b", "$1$2");
        t = t.replaceAll("(\\d)\\s+x\\s+", "$1x ");
        t = t.replaceAll("\\s+", " ").trim();
        if (t.length() > 180) {
            t = t.substring(0, 180).trim();
        }
        return t;
    }

    /** Fejléc-összehasonlításhoz: ékezet nélkül, írásjelek nélkül. */
    public static String fejlecKulcs(String szoveg) {
        String t = fold(szoveg).replace('²', '2');
        t = t.replace('.', ' ').replace(',', ' ');
        t = t.replaceAll("[^a-z0-9]+", " ");
        return t.replaceAll("\\s+", " ").trim();
    }

    /**
     * m2, fm, db, vagy üres ha a szöveg nem ezek egyike.
     * m², nm → m2; fm és a puszta m → fm.
     */
    public static String egysegKod(String nyers) {
        if (nyers == null || nyers.isBlank()) {
            return "";
        }
        String t = fold(nyers).replace('²', '2').replace("m^2", "m2");
        t = t.replaceAll("[^a-z0-9]", "");
        if (t.equals("m2") || t.equals("nm") || t.equals("negyzetmeter") || t.equals("negyzetm") || t.endsWith("m2")) {
            return "m2";
        }
        if (t.contains("negyzet")) {
            return "m2";
        }
        if (t.equals("fm") || t.equals("m") || t.equals("folyometer") || t.equals("folyameter") || t.contains("folyo")) {
            return "fm";
        }
        if (t.equals("db") || t.equals("darab") || t.contains("darab")) {
            return "db";
        }
        return "";
    }

    public static String egysegFigyelmeztetes(GipszKoltsegvetesSor sor, GipszNorma norma) {
        if (sor == null || norma == null) {
            return "";
        }
        String normaE = egysegKod(norma.egyseg);
        if (normaE.isEmpty()) {
            return "";
        }
        String fajl = egysegKod(sor.fajlEgyseg);
        String nyers = sor.fajlEgyseg == null ? "" : sor.fajlEgyseg.trim();
        if (fajl.isEmpty() && nyers.isEmpty()) {
            return "A fájlban nincs egység, a norma egysége " + norma.egyseg + ". A mennyiség változatlan.";
        }
        if (fajl.equals(normaE)) {
            return "";
        }
        String mutato = nyers.isEmpty() ? fajl : nyers;
        return "A fájl egysége (" + mutato + ") eltér a norma egységétől (" + norma.egyseg + "). A mennyiség változatlan.";
    }

    public static void illesztSzotarEsSzabaly(List<GipszKoltsegvetesSor> sorok, List<GipszNorma> normak,
            Map<String, SzotarTalalat> szotar) {
        List<NormaKep> kepek = kepek(normak);
        for (GipszKoltsegvetesSor sor : sorok) {
            if (sor == null) {
                continue;
            }
            urit(sor);
            if (szotarTalalat(sor, kepek, szotar)) {
                continue;
            }
            szabaly(sor, kepek);
        }
    }

    /** A bizonytalan sor Gemini-jelöltjei, legfeljebb 15, csak pozitív találat. */
    public static List<GipszNorma> jeloltek(GipszKoltsegvetesSor sor, List<GipszNorma> normak) {
        List<Talalat> rang = rangsor(sor == null ? "" : sor.eredeti, sor == null ? "" : sor.fajlEgyseg, kepek(normak));
        List<GipszNorma> lista = new ArrayList<>();
        for (Talalat talalat : rang) {
            if (talalat.pont <= 0) {
                break;
            }
            lista.add(talalat.kep.norma);
            if (lista.size() >= 15) {
                break;
            }
        }
        return lista;
    }

    /** Gemini válasz beírása. A 0 és az érvénytelen azonosító a szabályjavaslatot hagyja. */
    public static void geminiEredmeny(GipszKoltsegvetesSor sor, int normaId, List<GipszNorma> normak) {
        if (sor == null || sor.biztos || normaId <= 0) {
            return;
        }
        GipszNorma norma = keres(normak, normaId);
        if (norma == null || !norma.aktiv) {
            return;
        }
        boolean egyezik = normaId == sor.szabalyNormaId && sor.szabalyPont >= 8;
        sor.javasoltNormaId = normaId;
        sor.forras = "gemini";
        if (egyezik) {
            sor.biztos = true;
            sor.bizonyossag = "biztos";
        } else {
            sor.biztos = false;
            sor.bizonyossag = "kozepes";
        }
        sor.figyelmeztetes = egysegFigyelmeztetes(sor, norma);
    }

    /** Az automatikus javaslat rögzítése a felülvizsgáló előtti állapotként. */
    public static void lezar(List<GipszKoltsegvetesSor> sorok, List<GipszNorma> normak) {
        if (sorok == null) {
            return;
        }
        for (GipszKoltsegvetesSor sor : sorok) {
            if (sor == null) {
                continue;
            }
            if (sor.javasoltNormaId > 0 && keres(normak, sor.javasoltNormaId) == null) {
                urit(sor);
            }
            GipszNorma norma = keres(normak, sor.javasoltNormaId);
            sor.figyelmeztetes = norma == null ? "" : egysegFigyelmeztetes(sor, norma);
            sor.eredetiJavaslatId = sor.javasoltNormaId;
            sor.eredetilegBiztos = sor.biztos && sor.javasoltNormaId > 0;
            sor.biztos = sor.eredetilegBiztos;
            // A tételválasztó már kijelölte a sorokat. A felülvizsgálat a norma párosítását nézi,
            // a beemeléshez nem kell még egyszer bepipálni a nem biztos sorokat.
            sor.elfogadva = sor.tetel();
        }
    }

    public static void felhasznaloValaszt(GipszKoltsegvetesSor sor, int normaId, List<GipszNorma> normak) {
        if (sor == null) {
            return;
        }
        GipszNorma norma = normaId <= 0 ? null : keres(normak, normaId);
        if (norma == null) {
            sor.javasoltNormaId = 0;
            sor.figyelmeztetes = "";
        } else {
            sor.javasoltNormaId = norma.id;
            sor.figyelmeztetes = egysegFigyelmeztetes(sor, norma);
        }
        sor.biztos = sor.eredetilegBiztos && sor.javasoltNormaId == sor.eredetiJavaslatId && sor.javasoltNormaId > 0;
    }

    public static String bizonyossagFelirat(GipszKoltsegvetesSor sor) {
        if (sor == null) {
            return "";
        }
        String alap;
        switch (sor.bizonyossag == null ? "" : sor.bizonyossag) {
            case "biztos":
                alap = "biztos";
                break;
            case "kozepes":
                alap = "közepes";
                break;
            case "gyenge":
                alap = "gyenge";
                break;
            default:
                alap = "nincs";
                break;
        }
        if (sor.figyelmeztetes != null && !sor.figyelmeztetes.isEmpty()) {
            return alap + ", egység eltér";
        }
        return alap;
    }

    public static String sugo(GipszKoltsegvetesSor sor) {
        if (sor == null) {
            return "";
        }
        String forras;
        switch (sor.forras == null ? "" : sor.forras) {
            case "szotar":
                forras = "Megtanult megfeleltetés.";
                break;
            case "szabaly":
                forras = "Szabály szerinti javaslat.";
                break;
            case "gemini":
                forras = "Gemini javaslat a jelöltek közül.";
                break;
            default:
                forras = "Nincs illesztett norma. Bejelölve egyedi tételként kerül be, ár nélkül.";
                break;
        }
        if (sor.figyelmeztetes == null || sor.figyelmeztetes.isEmpty()) {
            return forras;
        }
        return forras + " " + sor.figyelmeztetes;
    }

    private static boolean szotarTalalat(GipszKoltsegvetesSor sor, List<NormaKep> kepek, Map<String, SzotarTalalat> szotar) {
        if (szotar == null || szotar.isEmpty()) {
            return false;
        }
        SzotarTalalat talalat = szotar.get(normalizaltFraze(sor.eredeti));
        if (talalat == null) {
            return false;
        }
        NormaKep kep = null;
        if (talalat.eszkozId > 0) {
            for (NormaKep vizsgalt : kepek) {
                if (vizsgalt.norma.eszkozId != null && vizsgalt.norma.eszkozId == talalat.eszkozId) {
                    kep = vizsgalt;
                    break;
                }
            }
        }
        if (kep == null && talalat.normaId > 0) {
            for (NormaKep vizsgalt : kepek) {
                if (vizsgalt.norma.id == talalat.normaId) {
                    kep = vizsgalt;
                    break;
                }
            }
        }
        if (kep == null) {
            return false;
        }
        sor.javasoltNormaId = kep.norma.id;
        sor.szabalyNormaId = kep.norma.id;
        sor.szabalyPont = 100;
        sor.biztos = true;
        sor.bizonyossag = "biztos";
        sor.forras = "szotar";
        sor.figyelmeztetes = egysegFigyelmeztetes(sor, kep.norma);
        return true;
    }

    private static void szabaly(GipszKoltsegvetesSor sor, List<NormaKep> kepek) {
        List<Talalat> rang = rangsor(sor.eredeti, sor.fajlEgyseg, kepek);
        if (rang.isEmpty() || rang.get(0).pont < 6) {
            return;
        }
        Talalat elso = rang.get(0);
        int masodik = rang.size() > 1 ? rang.get(1).pont : 0;
        sor.javasoltNormaId = elso.kep.norma.id;
        sor.szabalyNormaId = elso.kep.norma.id;
        sor.szabalyPont = elso.pont;
        sor.forras = "szabaly";
        sor.figyelmeztetes = egysegFigyelmeztetes(sor, elso.kep.norma);
        boolean magas = elso.pont >= 11 && elso.pont - masodik >= 4;
        if (magas) {
            sor.biztos = true;
            sor.bizonyossag = "biztos";
        } else if (elso.pont >= 9) {
            sor.bizonyossag = "kozepes";
        } else {
            sor.bizonyossag = "gyenge";
        }
    }

    private static List<Talalat> rangsor(String eredeti, String egyseg, List<NormaKep> kepek) {
        Jegyek forras = jegyek(indexNelkul(eredeti == null ? "" : eredeti));
        String kodForras = fold(eredeti).replaceAll("[^a-z0-9]", "");
        String fajlEgyseg = egysegKod(egyseg);
        Set<String> szavak = szavak(forras.szoveg);
        List<Talalat> lista = new ArrayList<>();
        for (NormaKep kep : kepek) {
            int pont = pont(forras, szavak, kodForras, fajlEgyseg, kep);
            if (pont != 0) {
                lista.add(new Talalat(kep, pont));
            }
        }
        lista.sort(Comparator.comparingInt((Talalat t) -> t.pont).reversed());
        return lista;
    }

    private static int pont(Jegyek forras, Set<String> szavak, String kodForras, String fajlEgyseg, NormaKep kep) {
        Jegyek cel = kep.jegy;
        int pont = 0;
        if (!forras.szerkezet.isEmpty() && !cel.szerkezet.isEmpty()) {
            pont += forras.szerkezet.equals(cel.szerkezet) ? 8 : -6;
        }
        pont += profilPont(forras.profil, cel.profil);
        if (!forras.lap.isEmpty() && !cel.lap.isEmpty()) {
            pont += forras.lap.equals(cel.lap) ? 5 : -4;
        }
        if (!forras.vastagsag.isEmpty() && !cel.vastagsag.isEmpty()) {
            pont += forras.vastagsag.equals(cel.vastagsag) ? 3 : -2;
        }
        if (forras.reteg > 0 && cel.reteg > 0) {
            pont += forras.reteg == cel.reteg ? 4 : -3;
        }
        if (forras.vaz != 0 && cel.vaz != 0 && "almennyezet".equals(forras.szerkezet)) {
            pont += forras.vaz == cel.vaz ? 3 : -2;
        }
        if (!fajlEgyseg.isEmpty() && fajlEgyseg.equals(egysegKod(kep.norma.egyseg))) {
            pont += 2;
        }
        int token = 0;
        for (String szo : szavak) {
            if (kep.szavak.contains(szo)) {
                token++;
                if (token >= 6) {
                    break;
                }
            }
        }
        pont += token;
        if (!kep.kod.isEmpty() && kep.kod.length() >= 3 && kodForras.contains(kep.kod)) {
            pont += 12;
        }
        return pont;
    }

    private static int profilPont(String a, String b) {
        if (a.isEmpty() || b.isEmpty()) {
            return 0;
        }
        if (a.equals(b)) {
            return 7;
        }
        String sa = a.replaceAll("\\D", "");
        String sb = b.replaceAll("\\D", "");
        if (!sa.isEmpty() && sa.equals(sb)) {
            return 5;
        }
        if (!sa.isEmpty() && !sb.isEmpty()) {
            return -5;
        }
        return 0;
    }

    private static List<NormaKep> kepek(List<GipszNorma> normak) {
        List<NormaKep> lista = new ArrayList<>();
        if (normak == null) {
            return lista;
        }
        for (GipszNorma norma : normak) {
            if (norma == null || !norma.aktiv || norma.id <= 0) {
                continue;
            }
            String szoveg = osszerak(norma.nev, norma.ajanlatNev, norma.kod, kategoria(norma));
            Jegyek jegy = jegyek(szoveg);
            if (jegy.reteg <= 0 && norma.lapReteg > 0 && norma.lapReteg <= 4) {
                jegy.reteg = norma.lapReteg;
            }
            String kod = fold(norma.kod).replaceAll("[^a-z0-9]", "");
            if (!kod.matches(".*[a-z].*")) {
                kod = "";
            }
            lista.add(new NormaKep(norma, jegy, szavak(jegy.szoveg), kod));
        }
        return lista;
    }

    private static String kategoria(GipszNorma norma) {
        if (norma.eszkozKategoria != null && !norma.eszkozKategoria.isBlank()) {
            return norma.eszkozKategoria;
        }
        return norma.kategoria == null ? "" : norma.kategoria;
    }

    private static String osszerak(String... reszek) {
        StringBuilder sb = new StringBuilder();
        for (String resz : reszek) {
            if (resz == null || resz.isBlank()) {
                continue;
            }
            if (sb.length() > 0) {
                sb.append(' ');
            }
            sb.append(resz.trim());
        }
        return sb.toString();
    }

    private static Jegyek jegyek(String szoveg) {
        Jegyek jegy = new Jegyek();
        String t = fold(szoveg).replace('²', '2');
        jegy.szoveg = t;
        jegy.szerkezet = szerkezet(t);
        Matcher profil = PROFIL.matcher(t);
        if (profil.find()) {
            jegy.profil = profil.group(1) + profil.group(2);
        } else {
            Matcher szeles = SZELESSEG.matcher(t);
            if (szeles.find()) {
                jegy.profil = "w" + szeles.group(1);
            }
        }
        jegy.lap = lap(t);
        Matcher vastag = VASTAGSAG.matcher(t);
        if (vastag.find()) {
            jegy.vastagsag = vastag.group(1).replace(',', '.');
        }
        Matcher ix = RETEG_X.matcher(t);
        if (ix.find()) {
            jegy.reteg = szamjegy(ix.group(1));
        } else {
            Matcher szo = RETEG_SZO.matcher(t);
            if (szo.find()) {
                jegy.reteg = szamjegy(szo.group(1));
            } else if (t.contains("ket reteg") || t.contains("ketreteg") || t.contains("ket rtg")) {
                jegy.reteg = 2;
            } else if (t.contains("harom reteg") || t.contains("harom rtg")) {
                jegy.reteg = 3;
            } else if (t.contains("egy reteg") || t.contains("egy rtg")) {
                jegy.reteg = 1;
            }
        }
        if (t.contains("dupla vaz") || t.contains("duplavaz") || t.contains("kettes vaz")) {
            jegy.vaz = 2;
        } else if (t.contains("szimpla vaz") || t.contains("szimplavaz") || t.contains("egyes vaz")) {
            jegy.vaz = 1;
        }
        return jegy;
    }

    private static String szerkezet(String t) {
        if (tartalmaz(t, "revizio", "revizios", "szerelonyilas", "szereloajto", "szerelo ajto")) {
            return "revizio";
        }
        if (tartalmaz(t, "ragasztott", "ragasztasos")) {
            return "ragasztott";
        }
        if (tartalmaz(t, "ajto", "ajtotok", "tokboritas")) {
            return "ajto";
        }
        if (tartalmaz(t, "ablak", "ablakkava", "kava")) {
            return "ablak";
        }
        if (tartalmaz(t, "dobozolas", "dobozol", "strang", "gepeszeti burkolat", "vezetekburkolat")) {
            return "doboz";
        }
        if (tartalmaz(t, "tetoter", "tetosik", "ferde sik", "terdfal")) {
            return "tetoter";
        }
        if (tartalmaz(t, "almennyezet", "mennyezet", "fuggesztett", "kazettas")) {
            return "almennyezet";
        }
        if (t.contains("elotet")) {
            return "elotet";
        }
        if (tartalmaz(t, "valaszfal", "osztofal")) {
            return "valaszfal";
        }
        return "";
    }

    private static String lap(String t) {
        if (t.contains("tuzgat") || t.contains("tuzved") || t.contains("piros lap")
                || szo(t, "gkf") || szo(t, "rf") || szo(t, "df")) {
            return "tuz";
        }
        if (t.contains("impregn") || t.contains("gkbi") || szo(t, "h2")
                || t.contains("zold lap") || t.contains("zoldkarton")) {
            return "impreg";
        }
        if (t.contains("normal") || szo(t, "gkb") || t.contains("feher lap") || t.contains("standard lap")) {
            return "normal";
        }
        return "";
    }

    private static boolean tartalmaz(String t, String... mintak) {
        for (String minta : mintak) {
            if (t.contains(minta)) {
                return true;
            }
        }
        return false;
    }

    private static boolean szo(String t, String szo) {
        int i = t.indexOf(szo);
        while (i >= 0) {
            boolean bal = i == 0 || !Character.isLetterOrDigit(t.charAt(i - 1));
            int j = i + szo.length();
            boolean jobb = j >= t.length() || !Character.isLetterOrDigit(t.charAt(j));
            if (bal && jobb) {
                return true;
            }
            i = t.indexOf(szo, i + 1);
        }
        return false;
    }

    private static Set<String> szavak(String szoveg) {
        Set<String> szavak = new HashSet<>();
        if (szoveg == null || szoveg.isEmpty()) {
            return szavak;
        }
        String[] darabok = szoveg.split("[^a-z0-9]+");
        for (String darab : darabok) {
            if (darab.length() < 5 || TOLTLEK.contains(darab)) {
                continue;
            }
            szavak.add(darab);
        }
        return szavak;
    }

    private static int szamjegy(String szoveg) {
        try {
            int ertek = Integer.parseInt(szoveg);
            return ertek >= 1 && ertek <= 4 ? ertek : 0;
        } catch (NumberFormatException ex) {
            return 0;
        }
    }

    private static void urit(GipszKoltsegvetesSor sor) {
        sor.javasoltNormaId = 0;
        sor.szabalyNormaId = 0;
        sor.szabalyPont = 0;
        sor.biztos = false;
        sor.bizonyossag = "nincs";
        sor.forras = "";
        sor.figyelmeztetes = "";
    }

    private static GipszNorma keres(List<GipszNorma> normak, int id) {
        if (normak == null || id <= 0) {
            return null;
        }
        for (GipszNorma norma : normak) {
            if (norma != null && norma.id == id) {
                return norma;
            }
        }
        return null;
    }

    private static String indexNelkul(String szoveg) {
        String t = szoveg == null ? "" : szoveg.trim();
        String v = t.replaceFirst("^\\d+(?:\\.\\d+){2,}\\s+", "");
        if (v.equals(t)) {
            v = t.replaceFirst("^\\d+[)]\\s+", "");
        }
        if (v.equals(t)) {
            v = t.replaceFirst("^\\d+\\.\\s+(?=\\p{L})", "");
        }
        return v.isEmpty() ? t : v;
    }

    private static String fold(String szoveg) {
        if (szoveg == null || szoveg.isEmpty()) {
            return "";
        }
        String n = Normalizer.normalize(szoveg, Normalizer.Form.NFD).replaceAll("\\p{M}+", "");
        return n.toLowerCase(HU).replace('×', 'x').replace('–', '-').replace('—', '-');
    }

    private static final class Jegyek {
        String szoveg = "";
        String szerkezet = "";
        String profil = "";
        String lap = "";
        String vastagsag = "";
        int reteg;
        /** 1 szimpla, 2 dupla, 0 ismeretlen. */
        int vaz;
    }

    private static final class NormaKep {
        final GipszNorma norma;
        final Jegyek jegy;
        final Set<String> szavak;
        final String kod;

        NormaKep(GipszNorma norma, Jegyek jegy, Set<String> szavak, String kod) {
            this.norma = norma;
            this.jegy = jegy;
            this.szavak = szavak;
            this.kod = kod == null ? "" : kod;
        }
    }

    private static final class Talalat {
        final NormaKep kep;
        final int pont;

        Talalat(NormaKep kep, int pont) {
            this.kep = kep;
            this.pont = pont;
        }
    }
}
