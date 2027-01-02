package MunkaKezeles.gipszarajanlat;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;

/**
 * Tiszta gipszkarton árajánlat-számítás, Swing és adatbázis nélkül.
 * A kétparaméteres {@link #szamol(GipszArajanlat, GipszBeallitas)} a
 * {@link GipszTarolo} által utoljára betöltött normakatalógusból keres normaId szerint.
 * A háromparaméteres változat a kapott listát használja, és nem írja felül a katalógust.
 */
public final class GipszSzamitas {

    public static final String LAP_NEV = "Gipszkarton lap";
    public static final String OSZLOP_NEV = "CW/CD oszlop";
    public static final String VEZETO_NEV = "UW/UD vezető";

    private static volatile List<GipszNorma> utolsoNormak = new ArrayList<>();

    private GipszSzamitas() {
    }

    /** 0, hiányzó és nem szám kedvezmény nem számít kedvezménynek. */
    public static boolean vanKedvezmeny(double szazalek) {
        return !Double.isNaN(szazalek) && !Double.isInfinite(szazalek) && Math.abs(szazalek) >= 0.0005d;
    }

    /**
     * Igaz, ha a két bontott százalék közül legalább az egyik mentve van.
     * Különben a régi egyetlen kedvezmény mindkét oldalra szól.
     */
    public static boolean kedvezmenyBontott(GipszArajanlat arajanlat) {
        return arajanlat != null
                && (arajanlat.anyagKedvezmenySzazalek != null || arajanlat.munkadijKedvezmenySzazalek != null);
    }

    /** Hatásos anyag kedvezmény százalék. Üres bontásnál a régi közös százalék. */
    public static double anyagKedvezmenySzazalek(GipszArajanlat arajanlat) {
        if (arajanlat == null) {
            return 0;
        }
        if (!kedvezmenyBontott(arajanlat)) {
            return arajanlat.kedvezmenySzazalek;
        }
        return arajanlat.anyagKedvezmenySzazalek == null ? 0 : arajanlat.anyagKedvezmenySzazalek;
    }

    /** Hatásos munkadíj kedvezmény százalék. Üres bontásnál a régi közös százalék. */
    public static double munkadijKedvezmenySzazalek(GipszArajanlat arajanlat) {
        if (arajanlat == null) {
            return 0;
        }
        if (!kedvezmenyBontott(arajanlat)) {
            return arajanlat.kedvezmenySzazalek;
        }
        return arajanlat.munkadijKedvezmenySzazalek == null ? 0 : arajanlat.munkadijKedvezmenySzazalek;
    }

    /**
     * A már megjelenített egységár a megadott százalékos kedvezménnyel.
     * Kézi kedvezményes árat nem ír felül: azt a hívó adja be helyette.
     */
    public static double kedvezmenyesEgysegar(double megjelenitettEgysegar, double szazalek) {
        if (!vanKedvezmeny(szazalek) || Double.isNaN(megjelenitettEgysegar) || Double.isInfinite(megjelenitettEgysegar)) {
            return megjelenitettEgysegar;
        }
        return megjelenitettEgysegar * (1d - szazalek / 100d);
    }

    /** Az összesítő kedvezménysora csak valódi, nem nulla forintösszegnél jelenik meg. */
    public static boolean kedvezmenySorLatszik(double szazalek, double osszegFt) {
        return vanKedvezmeny(szazalek) && kedvezmenyFtLatszik(osszegFt);
    }

    /** 0 Ft (fél forint alatt) nem kap összesítő sort. A kézi ár felülírás százaléka lehet 0. */
    public static boolean kedvezmenyFtLatszik(double osszegFt) {
        return !Double.isNaN(osszegFt) && !Double.isInfinite(osszegFt) && Math.abs(osszegFt) >= 0.5d;
    }

    /** Vállalt és kedvezményes sor-egységár (anyag + munkadíj) eltér-e, 1 Ft tűréssel. */
    public static boolean sorKedvezmenyElter(GipszSorEredmeny sor) {
        if (sor == null) {
            return false;
        }
        double vallalt = sor.vallaltAnyagEgyseg + sor.vallaltMunkaEgyseg;
        double kedvezmenyes = sor.kedvezmenyesAnyagEgyseg + sor.kedvezmenyesMunkaEgyseg;
        return Math.abs(vallalt - kedvezmenyes) >= 1d;
    }

    /** Az anyag vállalt és kedvezményes egységára eltér-e, 1 Ft tűréssel. */
    public static boolean anyagKedvezmenyElter(GipszSorEredmeny sor) {
        return sor != null && Math.abs(sor.vallaltAnyagEgyseg - sor.kedvezmenyesAnyagEgyseg) >= 1d;
    }

    /** A munkadíj vállalt és kedvezményes egységára eltér-e, 1 Ft tűréssel. */
    public static boolean munkaKedvezmenyElter(GipszSorEredmeny sor) {
        return sor != null && Math.abs(sor.vallaltMunkaEgyseg - sor.kedvezmenyesMunkaEgyseg) >= 1d;
    }

    /** A tároló hívja normák betöltése és mentése után. */
    public static void frissitNormak(List<GipszNorma> normak) {
        List<GipszNorma> masolat = new ArrayList<>();
        if (normak != null) {
            for (GipszNorma norma : normak) {
                if (norma != null) {
                    masolat.add(norma);
                }
            }
        }
        utolsoNormak = masolat;
    }

    public static GipszSzamitasEredmeny szamol(GipszArajanlat arajanlat, GipszBeallitas beallitas) {
        return szamol(arajanlat, beallitas, null);
    }

    public static GipszSzamitasEredmeny szamol(GipszArajanlat arajanlat, GipszBeallitas beallitas,
            List<GipszNorma> normak) {
        if (beallitas == null) {
            beallitas = new GipszBeallitas();
        }
        List<GipszNorma> katalogus = normak != null ? normak : utolsoNormak;
        GipszSzamitasEredmeny eredmeny = new GipszSzamitasEredmeny();
        double oradij = oradij(arajanlat, beallitas);
        eredmeny.oradij = oradij;
        int emelet = arajanlat == null ? 0 : Math.max(0, arajanlat.emelet);
        boolean lift = arajanlat != null && arajanlat.lift;
        eredmeny.emelet = emelet;
        eredmeny.lift = lift;
        eredmeny.emeletSzorzo = emeletSzorzo(emelet, beallitas, lift);

        if (arajanlat != null && arajanlat.helyisegek != null) {
            for (GipszHelyiseg helyiseg : arajanlat.helyisegek) {
                if (helyiseg == null || helyiseg.feluletek == null) {
                    continue;
                }
                for (GipszFelulet felulet : helyiseg.feluletek) {
                    if (felulet == null) {
                        continue;
                    }
                    GipszNorma norma = keresNorma(katalogus, felulet.normaId);
                    GipszSorEredmeny sor = szamolSor(arajanlat, helyiseg, felulet, norma, beallitas, oradij);
                    if (norma == null || !norma.szakagi()) {
                        hulladekTerfogat(eredmeny, felulet, norma, sor);
                    }
                    eredmeny.sorok.add(sor);
                    eredmeny.anyagNetto += sor.anyag;
                    eredmeny.munkadijNetto += sor.munkadij;
                }
            }
        }

        beepitKiszallas(arajanlat, beallitas, eredmeny, oradij);
        hulladekDijak(arajanlat, beallitas, eredmeny, oradij);
        if (eredmeny.hulladekElszallitas) {
            eredmeny.anyagNetto += eredmeny.kontenerDij;
            eredmeny.munkadijNetto += eredmeny.pakolasDij + eredmeny.elszallitasDij;
        }

        alkalmazKedvezmeny(eredmeny, arajanlat);
        double afaSzazalek = arajanlat == null ? 0 : arajanlat.afaSzazalek;
        eredmeny.afa = szazalekFt(eredmeny.netto, afaSzazalek);
        eredmeny.brutto = eredmeny.netto + eredmeny.afa;
        eredmeny.belsoSorok = belsoSorok(arajanlat, katalogus, beallitas, oradij, eredmeny.sorok);
        return eredmeny;
    }

    /**
     * A vevői sorok, közéjük szúrva a felület nyílásait. A nyílás sora a káva / nyílásnormával
     * számol (mennyiség, egység, anyag, munkadíj), de az összeget nem keveri a vevői végösszegbe:
     * a felület m² levonása marad.
     */
    private static List<GipszSorEredmeny> belsoSorok(GipszArajanlat arajanlat, List<GipszNorma> katalogus,
            GipszBeallitas beallitas, double oradij, List<GipszSorEredmeny> sorok) {
        List<GipszSorEredmeny> belso = new ArrayList<>();
        List<GipszSorEredmeny> nyilasSorok = new ArrayList<>();
        int index = 0;
        if (arajanlat != null && arajanlat.helyisegek != null) {
            for (GipszHelyiseg helyiseg : arajanlat.helyisegek) {
                if (helyiseg == null || helyiseg.feluletek == null) {
                    continue;
                }
                for (GipszFelulet felulet : helyiseg.feluletek) {
                    if (felulet == null) {
                        continue;
                    }
                    if (sorok != null && index < sorok.size()) {
                        belso.add(sorok.get(index));
                    }
                    index++;
                    if (felulet.nyilasok == null) {
                        continue;
                    }
                    for (GipszNyilas nyilas : felulet.nyilasok) {
                        if (nyilas == null) {
                            continue;
                        }
                        GipszSorEredmeny nySor = szamolNyilas(arajanlat, helyiseg, felulet, nyilas, katalogus, beallitas, oradij);
                        belso.add(nySor);
                        nyilasSorok.add(nySor);
                    }
                }
            }
        }
        if (sorok != null) {
            while (index < sorok.size()) {
                belso.add(sorok.get(index));
                index++;
            }
        }
        if (!nyilasSorok.isEmpty()) {
            GipszSzamitasEredmeny ideiglenes = new GipszSzamitasEredmeny();
            ideiglenes.sorok = nyilasSorok;
            alkalmazKeziArat(ideiglenes, arajanlat, beallitas);
        }
        return belso;
    }

    /** Egy nyílás saját sora: a névhez illő nyílásnorma, különben kávaképzés, fm kerülettel. */
    private static GipszSorEredmeny szamolNyilas(GipszArajanlat arajanlat, GipszHelyiseg helyiseg, GipszFelulet felulet,
            GipszNyilas nyilas, List<GipszNorma> katalogus, GipszBeallitas beallitas, double oradij) {
        GipszNorma norma = nyilasNorma(katalogus, nyilas);
        GipszFelulet sorFelulet = new GipszFelulet();
        sorFelulet.nev = nyilasMegnevezes(felulet, nyilas, norma);
        sorFelulet.normaId = norma == null ? 0 : norma.id;
        sorFelulet.egyedi = norma == null;
        sorFelulet.egyediEgyseg = norma == null ? "fm" : norma.egyseg;
        sorFelulet.munkamagassagM = felulet.munkamagassagM;
        sorFelulet.munkamagassagKezi = felulet.munkamagassagKezi;
        sorFelulet.hordasiTavolsagM = felulet.hordasiTavolsagM;
        sorFelulet.alakSzorzo = 0;
        if (norma != null && norma.hulladekSajat) {
            sorFelulet.hulladek = Math.max(0, norma.hulladek);
        } else {
            sorFelulet.hulladek = felulet.hulladek < 0 ? 0 : felulet.hulladek;
        }
        sorFelulet.nyilasok = new ArrayList<>();
        nyilasMeret(sorFelulet, nyilas, norma);
        return szamolSor(arajanlat, helyiseg, sorFelulet, norma, beallitas, oradij);
    }

    private static void nyilasMeret(GipszFelulet cel, GipszNyilas nyilas, GipszNorma norma) {
        String egyseg = egysegKulcs(norma == null ? "fm" : norma.egyseg);
        if ("m²".equals(egyseg)) {
            egyseg = "m2";
        }
        if ("db".equals(egyseg)) {
            cel.hosszM = 1;
            cel.magassagM = 0;
            return;
        }
        if ("m2".equals(egyseg)) {
            cel.hosszM = Math.max(0, nyilas.szelessegM);
            cel.magassagM = Math.max(0, nyilas.magassagM);
            return;
        }
        cel.hosszM = nyilasKerulet(nyilas);
        cel.magassagM = 0;
    }

    /** Ajtó és általános nyílás: küszöb nélkül. Ablak: négy oldal. */
    private static double nyilasKerulet(GipszNyilas nyilas) {
        double szelesseg = Math.max(0, nyilas.szelessegM);
        double magassag = Math.max(0, nyilas.magassagM);
        String nev = nyilas.nev == null ? "" : nyilas.nev.toLowerCase(Locale.ROOT);
        if (nev.contains("ablak")) {
            return 2d * (szelesseg + magassag);
        }
        return szelesseg + 2d * magassag;
    }

    /**
     * A számítás által olvasott normák: felület tétele és a nyílások normája.
     * Az árlekérdezésnek ezekre a példányokra kell futnia, nem egy másik katalógusmásolatra.
     */
    static List<GipszNorma> erintettNormak(GipszArajanlat arajanlat, List<GipszNorma> katalogus) {
        List<GipszNorma> lista = new ArrayList<>();
        if (arajanlat == null || arajanlat.helyisegek == null || katalogus == null) {
            return lista;
        }
        Set<Integer> latott = new HashSet<>();
        for (GipszHelyiseg helyiseg : arajanlat.helyisegek) {
            if (helyiseg == null || helyiseg.feluletek == null) {
                continue;
            }
            for (GipszFelulet felulet : helyiseg.feluletek) {
                if (felulet == null) {
                    continue;
                }
                hozzaadNorma(lista, latott, keresNorma(katalogus, felulet.normaId));
                if (felulet.nyilasok == null) {
                    continue;
                }
                for (GipszNyilas nyilas : felulet.nyilasok) {
                    hozzaadNorma(lista, latott, nyilasNorma(katalogus, nyilas));
                }
            }
        }
        return lista;
    }

    private static void hozzaadNorma(List<GipszNorma> lista, Set<Integer> latott, GipszNorma norma) {
        if (norma == null) {
            return;
        }
        if (norma.id > 0) {
            if (!latott.add(norma.id)) {
                return;
            }
        } else if (lista.contains(norma)) {
            return;
        }
        lista.add(norma);
    }

    private static GipszNorma nyilasNorma(List<GipszNorma> katalogus, GipszNyilas nyilas) {
        if (katalogus == null || nyilas == null) {
            return null;
        }
        String nev = nyilas.nev == null ? "" : nyilas.nev.trim();
        String kulcs = nev.toLowerCase(Locale.ROOT);
        if (!nev.isEmpty()) {
            for (GipszNorma norma : katalogus) {
                if (norma == null || !norma.aktiv) {
                    continue;
                }
                if (nev.equalsIgnoreCase(szoveg(norma.nev)) || nev.equalsIgnoreCase(szoveg(norma.kod))
                        || nev.equalsIgnoreCase(szoveg(norma.ajanlatNev))) {
                    return norma;
                }
            }
        }
        String kod = "KAVA";
        if (kulcs.contains("áthidal") || kulcs.contains("athidal")) {
            kod = "ATH";
        } else if (kulcs.contains("élvéd") || kulcs.contains("elved")) {
            kod = "ELV";
        } else if (kulcs.contains("ablak")) {
            kod = "KAVA-AB";
        } else if (kulcs.contains("ajtó") || kulcs.contains("ajto")) {
            kod = "KAVA-AJ";
        }
        GipszNorma kodSzerint = keresKod(katalogus, kod);
        if (kodSzerint == null && !"KAVA".equals(kod)) {
            kodSzerint = keresKod(katalogus, "KAVA");
        }
        if (kodSzerint != null) {
            return kodSzerint;
        }
        for (GipszNorma norma : katalogus) {
            if (norma == null || !norma.aktiv) {
                continue;
            }
            String kat = norma.kategoria == null ? "" : norma.kategoria.toLowerCase(Locale.ROOT);
            if ((kat.contains("nyílás") || kat.contains("nyilas")) && "fm".equals(egysegKulcs(norma.egyseg))) {
                return norma;
            }
        }
        return null;
    }

    private static GipszNorma keresKod(List<GipszNorma> normak, String kod) {
        if (normak == null || kod == null) {
            return null;
        }
        for (GipszNorma norma : normak) {
            if (norma != null && norma.aktiv && kod.equalsIgnoreCase(szoveg(norma.kod))) {
                return norma;
            }
        }
        return null;
    }

    private static String nyilasMegnevezes(GipszFelulet felulet, GipszNyilas nyilas, GipszNorma norma) {
        String nev = nyilas.nev == null || nyilas.nev.isBlank() ? "Nyílás" : nyilas.nev.trim();
        String meret = rugalmas(nyilas.szelessegM) + "×" + rugalmas(nyilas.magassagM) + " m";
        StringBuilder sb = new StringBuilder();
        String szulo = felulet == null || felulet.nev == null ? "" : felulet.nev.trim();
        if (!szulo.isEmpty()) {
            sb.append(szulo).append(" – ");
        }
        sb.append(nev).append(' ').append(meret);
        if (norma != null && norma.nev != null && !norma.nev.isBlank() && !nev.equalsIgnoreCase(norma.nev.trim())) {
            sb.append(" (").append(norma.nev.trim()).append(')');
        }
        return sb.toString();
    }

    private static String szoveg(String ertek) {
        return ertek == null ? "" : ertek.trim();
    }

    private static GipszSorEredmeny szamolSor(GipszArajanlat arajanlat, GipszHelyiseg helyiseg, GipszFelulet felulet,
            GipszNorma norma, GipszBeallitas beallitas, double oradij) {
        boolean egyedi = egyediSor(felulet);
        GipszSorEredmeny sor = new GipszSorEredmeny();
        sor.helyiseg = helyiseg.nev == null ? "" : helyiseg.nev;
        sor.megnevezes = megnevezes(felulet, norma, egyedi);
        sor.vevoiMegnevezes = egyedi
                ? vevoiMegnevezesEgyedi(felulet, sor.megnevezes)
                : vevoiMegnevezes(norma, sor.megnevezes);
        sor.egyseg = egyedi ? egyediEgyseg(felulet) : (norma == null || norma.egyseg == null ? "" : norma.egyseg);
        sor.mennyiseg = egyedi ? egyediMennyiseg(felulet) : mennyiseg(felulet, norma);
        sor.keziMennyiseg = felulet.mennyisegKezi != null;
        sor.oraPerEgyseg = egyedi ? felulet.egyediOra : (norma == null ? 0 : norma.oraPerEgyseg);

        double munkamagassag = felulet.munkamagassagM != null
                ? felulet.munkamagassagM
                : helyiseg.belmagassagM;
        double hordas = vizszintesHordas(arajanlat, helyiseg, felulet);
        Szorzo magassag = magassagSzorzo(munkamagassag, beallitas);
        Szorzo tavolsag = tavolsagSzorzo(hordas, beallitas);
        double alak = alakSzorzo(felulet, norma);
        int emelet = arajanlat == null ? 0 : Math.max(0, arajanlat.emelet);
        boolean lift = arajanlat != null && arajanlat.lift;
        double emeletSzorzo = emeletSzorzo(emelet, beallitas, lift);

        sor.magassagM = magassag.tenyleges;
        sor.magassagSzorzo = magassag.szorzo;
        sor.magassagEgyedi = magassag.egyedi;
        sor.tavolsagM = tavolsag.tenyleges;
        sor.tavolsagSzorzo = tavolsag.szorzo;
        sor.tavolsagEgyedi = tavolsag.egyedi;
        sor.tavolsagIngyenesM = tavolsag.ingyenes;
        sor.tavolsagTobbM = tavolsag.tobblet;
        sor.emelet = emelet;
        sor.emeletSzorzo = emeletSzorzo;
        sor.lift = lift;
        sor.alakSzorzo = alak;
        double sorOradij = helyisegOradij(helyiseg, oradij);
        sor.oradij = sorOradij;
        sor.ora = sor.mennyiseg * sor.oraPerEgyseg * magassag.szorzo * tavolsag.szorzo * emeletSzorzo * alak;
        sor.munkadij = kerekFt(sor.ora * sorOradij);
        sor.munkadijEgysegKezi = felulet.munkadijEgysegKezi;
        sor.anyagEgysegKezi = felulet.anyagEgysegKezi;
        sor.anyagEgysegVegleges = felulet.anyagEgysegVegleges && felulet.anyagEgysegKezi != null;
        sor.kedvezmenyesAnyagKezi = felulet.kedvezmenyesAnyagKezi;
        sor.kedvezmenyesMunkadijKezi = felulet.kedvezmenyesMunkadijKezi;
        sor.hulladekArany = felulet.hulladek < 0 ? 0 : felulet.hulladek;
        sor.hulladekAMennyisegben = !egyedi;
        boolean szakagi = !egyedi && norma != null && norma.szakagi();
        sor.szakagi = szakagi;
        if (szakagi) {
            // Gépi földmunka: óra = mennyiség × óra/egység. A gipszkarton magasság-, távolság-,
            // emelet- és alakszorzója itt 1, a képlet többi része (óradíj, haszon, kedvezmény) közös.
            sor.magassagSzorzo = 1;
            sor.tavolsagSzorzo = 1;
            sor.emeletSzorzo = 1;
            sor.alakSzorzo = 1;
            sor.ora = sor.mennyiseg * sor.oraPerEgyseg;
            sor.munkadij = kerekFt(sor.ora * sorOradij);
        }
        sor.anyagSorok = egyedi
                ? egyediAnyag(felulet, sor.mennyiseg, sor.egyseg)
                : anyagSorok(norma, felulet, sor.mennyiseg);
        double anyag = 0;
        for (GipszAnyagSor anyagSor : sor.anyagSorok) {
            anyag += anyagSor.osszesen;
        }
        sor.anyag = anyag;
        sor.osszesen = sor.anyag + sor.munkadij;
        sor.egysegar = sor.mennyiseg > 0 ? sor.osszesen / sor.mennyiseg : 0;
        sor.haszonSzazalekKezi = felulet.haszonSzazalekKezi;
        sor.koltsegEgyseg = koltsegEgyseg(felulet, sor);
        sor.keplet = sorKeplet(sor);
        return sor;
    }

    /**
     * Anyag egységár, haszonkulcs előtt. Ez a görbe X tengelye.
     * A munkadíj és a kiszállás nem mozgatja a pontot.
     */
    private static double koltsegEgyseg(GipszFelulet felulet, GipszSorEredmeny sor) {
        double anyagEgyseg = felulet != null && felulet.anyagEgysegKezi != null
                ? felulet.anyagEgysegKezi
                : (sor != null && sor.mennyiseg > 0 ? sor.anyag / sor.mennyiseg : 0);
        if (Double.isNaN(anyagEgyseg) || Double.isInfinite(anyagEgyseg) || anyagEgyseg < 0d) {
            return 0d;
        }
        return anyagEgyseg;
    }

    private static boolean egyediSor(GipszFelulet felulet) {
        return felulet.egyedi && felulet.normaId <= 0;
    }

    private static String megnevezes(GipszFelulet felulet, GipszNorma norma, boolean egyedi) {
        String nev = felulet.nev == null ? "" : felulet.nev.trim();
        if (!nev.isEmpty()) {
            return nev;
        }
        if (egyedi) {
            return "Egyedi tétel";
        }
        if (norma != null && norma.nev != null) {
            return norma.nev;
        }
        return "";
    }

    /** Vevői tábla: eszköz marketing neve, ha van; különben a rövid megnevezés. */
    private static String vevoiMegnevezes(GipszNorma norma, String rovid) {
        if (norma != null && norma.ajanlatNev != null) {
            String ajanlat = norma.ajanlatNev.trim();
            if (!ajanlat.isEmpty()) {
                return ajanlat;
            }
        }
        return rovid == null ? "" : rovid;
    }

    /** Egyedi tétel vevői neve: megjelenítendő szöveg, ha van; különben a rövid név. */
    private static String vevoiMegnevezesEgyedi(GipszFelulet felulet, String rovid) {
        if (felulet != null && felulet.ajanlatNev != null) {
            String ajanlat = felulet.ajanlatNev.trim();
            if (!ajanlat.isEmpty()) {
                return ajanlat;
            }
        }
        return rovid == null ? "" : rovid;
    }

    /** Kézi mennyiség. Üres kézi: méretekből — m2/m3 mindkettő → szorzat, csak Méret 1 → az; fm/db → Méret 1. */
    private static double egyediMennyiseg(GipszFelulet felulet) {
        if (felulet.mennyisegKezi != null) {
            return felulet.mennyisegKezi;
        }
        return mennyisegMeretekbol(felulet, egysegKulcs(felulet.egyediEgyseg), false);
    }

    private static String egyediEgyseg(GipszFelulet felulet) {
        String kulcs = egysegKulcs(felulet.egyediEgyseg);
        if ("m²".equals(kulcs)) {
            return "m2";
        }
        if ("m2".equals(kulcs) || "fm".equals(kulcs) || "db".equals(kulcs)) {
            return kulcs;
        }
        return felulet.egyediEgyseg == null ? "" : felulet.egyediEgyseg.trim();
    }

    private static List<GipszAnyagSor> egyediAnyag(GipszFelulet felulet, double mennyiseg, String egyseg) {
        List<GipszAnyagSor> sorok = new ArrayList<>();
        if (felulet != null && felulet.egyediAnyagTetelek != null && !felulet.egyediAnyagTetelek.isEmpty()) {
            for (GipszEgyediAnyagTetel tetel : felulet.egyediAnyagTetelek) {
                if (tetel == null) {
                    continue;
                }
                String nev = tetel.megnevezes == null || tetel.megnevezes.isBlank()
                        ? "Anyag" : tetel.megnevezes.trim();
                String tetelEgyseg = tetel.egyseg == null || tetel.egyseg.isBlank() ? "db" : tetel.egyseg.trim();
                double tetelMenny = mennyiseg * tetel.mennyisegPerEgyseg;
                sorok.add(anyagSor(nev, tetelEgyseg, tetelMenny, tetel.egysegar));
            }
            if (!sorok.isEmpty()) {
                return sorok;
            }
        }
        double ar = felulet == null ? 0 : felulet.egyediAnyagAr;
        if (felulet != null && felulet.anyagEgysegKezi != null) {
            ar = felulet.anyagEgysegKezi;
        }
        sorok.add(anyagSor("Anyag", egyseg, mennyiseg, ar));
        return sorok;
    }

    /** Egyedi anyagkalkuláció sorainak összege 1 tétel-egységre (Ft). */
    public static double egyediAnyagEgysegOsszeg(GipszFelulet felulet) {
        if (felulet == null || felulet.egyediAnyagTetelek == null) {
            return 0;
        }
        double osszeg = 0;
        for (GipszEgyediAnyagTetel tetel : felulet.egyediAnyagTetelek) {
            if (tetel != null) {
                osszeg += tetel.sorOsszeg();
            }
        }
        return osszeg;
    }

    private static double mennyiseg(GipszFelulet felulet, GipszNorma norma) {
        if (felulet.mennyisegKezi != null) {
            return felulet.mennyisegKezi;
        }
        return mennyisegMeretekbol(felulet, egysegKulcs(norma == null ? "" : norma.egyseg), true);
    }

    /**
     * Nettó a méretekből (kézi override nélkül).
     * m2: mindkét méret → Méret1×Méret2 (− nyílás); csak Méret 1 → az (üres Méret 2 ne szorozzon 0-val).
     * m3: mindkét méret → Méret1×Méret2; csak Méret 1 → az. Nyílás nem vonódik.
     * fm / óra / tétel: Méret 1. db: Méret 1, ha üres akkor 1.
     */
    private static double mennyisegMeretekbol(GipszFelulet felulet, String egyseg, boolean nyilasLevon) {
        if ("m²".equals(egyseg)) {
            egyseg = "m2";
        }
        if ("m³".equals(egyseg)) {
            egyseg = "m3";
        }
        if ("m2".equals(egyseg) || "m3".equals(egyseg)) {
            double netto;
            if (felulet.hosszM != 0 && felulet.magassagM != 0) {
                netto = felulet.hosszM * felulet.magassagM;
                if (nyilasLevon && "m2".equals(egyseg)) {
                    netto -= nyilasTerulet(felulet);
                }
            } else if (felulet.hosszM != 0) {
                netto = felulet.hosszM;
            } else {
                netto = 0;
            }
            return netto < 0 ? 0 : netto;
        }
        if ("fm".equals(egyseg)) {
            return felulet.hosszM;
        }
        if ("db".equals(egyseg)) {
            return felulet.hosszM != 0 ? felulet.hosszM : 1;
        }
        if ("ora".equals(egyseg) || "óra".equals(egyseg)
                || "tetel".equals(egyseg) || "tétel".equals(egyseg)) {
            return felulet.hosszM;
        }
        return 0;
    }

    private static double nyilasTerulet(GipszFelulet felulet) {
        if (felulet.nyilasok == null) {
            return 0;
        }
        double osszeg = 0;
        for (GipszNyilas nyilas : felulet.nyilasok) {
            if (nyilas != null) {
                osszeg += nyilas.terulet();
            }
        }
        return osszeg;
    }

    private static Szorzo magassagSzorzo(double magassag, GipszBeallitas beallitas) {
        boolean egyedi = magassag > beallitas.magassagPlafonM;
        double szamitott = egyedi ? beallitas.magassagPlafonM : magassag;
        double szorzo = 1;
        if (szamitott > beallitas.magassagViszonyitasM) {
            szorzo = 1 + beallitas.magassagPotlek * (szamitott - beallitas.magassagViszonyitasM);
        }
        return new Szorzo(magassag, szorzo, egyedi, 0, 0);
    }

    private static Szorzo tavolsagSzorzo(double tavolsag, GipszBeallitas beallitas) {
        boolean egyedi = tavolsag > beallitas.tavolsagPlafonM;
        double szamitott = egyedi ? beallitas.tavolsagPlafonM : tavolsag;
        double ingyenes = beallitas.tavolsagViszonyitasM < 0 ? 0 : beallitas.tavolsagViszonyitasM;
        double tobblet = Math.max(0, szamitott - ingyenes);
        double szorzo = 1;
        if (tobblet > 0) {
            szorzo = 1 + beallitas.tavolsagPotlek * (tobblet / 10.0);
        }
        return new Szorzo(tavolsag, szorzo, egyedi, ingyenes, tobblet);
    }

    /** Felület, aztán a helyiség pozitív értéke, különben az ajánlat vízszintes hordása. */
    private static double vizszintesHordas(GipszArajanlat arajanlat, GipszHelyiseg helyiseg, GipszFelulet felulet) {
        if (felulet != null && felulet.hordasiTavolsagM != null) {
            return felulet.hordasiTavolsagM;
        }
        if (helyiseg != null && helyiseg.hordasiTavolsagM > 0) {
            return helyiseg.hordasiTavolsagM;
        }
        return arajanlat == null ? 0 : Math.max(0, arajanlat.vizszintesHordasM);
    }

    /**
     * Földszinten 1. Minden emelet a pótlékkal növeli az időt.
     * Lifttel csak ez a pótlék harmad, a földszinti 1-es alap nem.
     */
    private static double emeletSzorzo(int emelet, GipszBeallitas beallitas, boolean lift) {
        double potlek = beallitas == null ? 0.10d : beallitas.emeletPotlek;
        if (potlek < 0) {
            potlek = 0;
        }
        double emeleti = Math.max(0, emelet) * potlek;
        if (lift) {
            emeleti = emeleti / 3d;
        }
        return 1d + emeleti;
    }

    private static double alakSzorzo(GipszFelulet felulet, GipszNorma norma) {
        if (felulet.alakSzorzo > 0) {
            return felulet.alakSzorzo;
        }
        if (norma != null && norma.alakSzorzo > 0) {
            return norma.alakSzorzo;
        }
        return 1;
    }

    private static List<GipszAnyagSor> anyagSorok(GipszNorma norma, GipszFelulet felulet, double mennyiseg) {
        List<GipszAnyagSor> sorok = new ArrayList<>();
        if (norma == null) {
            return sorok;
        }
        if (norma.szakagi()) {
            return szakagiAnyagSorok(norma, felulet, mennyiseg);
        }
        boolean m2 = "m2".equals(egysegKulcs(norma.egyseg));
        List<String> kiadott = new ArrayList<>();

        // Ha az eszközön van karton sor, annak a mennyisége a mérvadó (eszkoz_termekek).
        // A lap oldal × réteg csak akkor becslés, ha nincs párosított lap az eszközön.
        // A hulladék itt külön szorzó, nem része a tárolt mennyiségnek.
        if (!vanEszkozLap(norma) && norma.lapOldal > 0 && norma.lapReteg > 0) {
            GipszNormaAnyag sajat = keresSzerep(norma, "LAP");
            double hulladek = feluletHulladek(felulet);
            double lap = mennyiseg * norma.lapOldal * norma.lapReteg * (1 + hulladek);
            sorok.add(termekSor(sajat, "m2", lap));
            kiadott.add("LAP");
        }

        // Ha az eszköz anyagjegyzékén van konkrét profil mennyiség (fm/m²),
        // azt használjuk 1 egységre — ne számoljunk újra kiosztásból.
        GipszNormaAnyag oszlopAnyag = keresSzerep(norma, "OSZLOP");
        GipszNormaAnyag vezetoAnyag = keresSzerep(norma, "VEZETO");
        boolean profilAzEszkozbol = (oszlopAnyag != null && oszlopAnyag.mennyisegPerEgyseg > 0)
                || (vezetoAnyag != null && vezetoAnyag.mennyisegPerEgyseg > 0);

        if (m2 && norma.oszlopKiosztasM > 0 && felulet.hosszM > 0 && !profilAzEszkozbol) {
            double vazSzorzo = duplaVaz(norma) ? 2d : 1d;
            double oszlop = oszlopFm(felulet.hosszM, felulet.magassagM, norma.oszlopKiosztasM) * vazSzorzo;
            double vezeto = 2 * felulet.hosszM * vazSzorzo;
            sorok.add(termekSor(oszlopAnyag, "fm", oszlop));
            sorok.add(termekSor(vezetoAnyag, "fm", vezeto));
            boolean sajatRogzites = keresSzerep(norma, "ACELEK") != null || keresSzerep(norma, "FACSAVAR") != null;
            if (!sajatRogzites) {
                GipszNormaAnyag tipli = keresSzerep(norma, "TIPLI");
                if (tipli != null) {
                    double tipliEgyseg = tipli.mennyisegPerEgyseg <= 0 ? 1.5d : tipli.mennyisegPerEgyseg;
                    sorok.add(termekSor(tipli, "db", vezeto * tipliEgyseg));
                    kiadott.add("TIPLI");
                }
            }
            kiadott.add("OSZLOP");
            kiadott.add("VEZETO");
        }

        if (norma.anyagok != null) {
            for (GipszNormaAnyag anyag : norma.anyagok) {
                if (anyag == null) {
                    continue;
                }
                String szerep = anyag.szerep == null ? "" : anyag.szerep.trim().toUpperCase(Locale.ROOT);
                if (kiadott.contains(szerep)) {
                    continue;
                }
                double hulladek = koteselem(szerep) ? 0 : feluletHulladek(felulet);
                double menny = mennyiseg * anyag.mennyisegPerEgyseg * (1 + hulladek);
                String egyseg = anyag.egyseg == null || anyag.egyseg.isBlank() ? "db" : anyag.egyseg;
                sorok.add(termekSor(anyag, egyseg, menny));
            }
        }
        return sorok;
    }

    private static boolean duplaVaz(GipszNorma norma) {
        String kod = norma == null || norma.kod == null ? "" : norma.kod.toUpperCase(java.util.Locale.ROOT);
        return kod.startsWith("DV");
    }

    private static double oszlopFm(double hossz, double magassag, double kiosztas) {
        double arany = hossz / kiosztas;
        double egesz = Math.rint(arany);
        if (Math.abs(arany - egesz) < 1e-6) {
            arany = egesz;
        }
        return (Math.ceil(arany) + 1) * magassag;
    }

    private static GipszNormaAnyag keresSzerep(GipszNorma norma, String szerep) {
        if (norma.anyagok == null) {
            return null;
        }
        for (GipszNormaAnyag anyag : norma.anyagok) {
            if (anyag != null && anyag.szerep != null && szerep.equalsIgnoreCase(anyag.szerep.trim())) {
                return anyag;
            }
        }
        return null;
    }

    /** Szakági anyag: független törzs, hulladék egyszer. Hiányzó árnál a név megmarad, az ár 0. */
    private static List<GipszAnyagSor> szakagiAnyagSorok(GipszNorma norma, GipszFelulet felulet, double mennyiseg) {
        List<GipszAnyagSor> sorok = new ArrayList<>();
        if (norma.anyagok == null) {
            return sorok;
        }
        for (GipszNormaAnyag anyag : norma.anyagok) {
            if (anyag == null) {
                continue;
            }
            double veszteseg = anyag.hulladek > 0 ? anyag.hulladek : feluletHulladek(felulet);
            double menny = mennyiseg * anyag.mennyisegPerEgyseg * (1 + veszteseg);
            String egyseg = anyag.egyseg == null || anyag.egyseg.isBlank() ? "db" : anyag.egyseg;
            String nev = anyag.termekNev != null && !anyag.termekNev.isBlank() ? anyag.termekNev : anyag.nev;
            if (nev == null || nev.isBlank()) {
                nev = "árazatlan szakági anyag";
            }
            if (anyag.arHianyzik || anyag.egysegar <= 0) {
                nev = nev + " (árazatlan)";
            }
            double ar = anyag.arHianyzik ? 0 : anyag.egysegar;
            GipszAnyagSor sor = anyagSor(nev, egyseg, menny, ar);
            sor.beszallito = anyag.beszallitoNev == null ? "" : anyag.beszallitoNev;
            sorok.add(sor);
        }
        return sorok;
    }

    private static GipszAnyagSor termekSor(GipszNormaAnyag anyag, String egyseg, double mennyiseg) {
        boolean paros = anyag != null && anyag.termekId != null && anyag.termekId > 0
                && anyag.termekNev != null && !anyag.termekNev.isBlank();
        String nev = paros ? anyag.termekNev : "nincs párosított termék";
        double ar = paros ? anyag.egysegar : 0;
        GipszAnyagSor sor = anyagSor(nev, egyseg, mennyiseg, ar);
        sor.beszallito = anyag == null || anyag.beszallitoNev == null ? "" : anyag.beszallitoNev;
        return sor;
    }

    private static GipszAnyagSor anyagSor(String nev, String egyseg, double mennyiseg, double egysegar) {
        GipszAnyagSor sor = new GipszAnyagSor();
        sor.nev = nev;
        sor.egyseg = egyseg;
        sor.mennyiseg = mennyiseg;
        sor.egysegar = egysegar;
        sor.osszesen = kerekFt(mennyiseg * egysegar);
        return sor;
    }

    /** Van-e az eszköz anyaglistáján karton (LAP) sor. Akkor a tárolt mennyiség a mérvadó. */
    private static boolean vanEszkozLap(GipszNorma norma) {
        if (norma == null || norma.anyagok == null) {
            return false;
        }
        for (GipszNormaAnyag anyag : norma.anyagok) {
            if (lapSor(anyag)) {
                return true;
            }
        }
        return false;
    }

    /** Az eszköz kartonsorainak mennyisége 1 normára, hulladék nélkül. */
    private static double eszkozLapTiszta(GipszNorma norma) {
        if (norma == null || norma.anyagok == null) {
            return 0;
        }
        double osszeg = 0;
        for (GipszNormaAnyag anyag : norma.anyagok) {
            if (lapSor(anyag)) {
                osszeg += anyag.mennyisegPerEgyseg;
            }
        }
        return osszeg;
    }

    private static boolean lapSor(GipszNormaAnyag anyag) {
        if (anyag == null || anyag.szerep == null) {
            return false;
        }
        return "LAP".equalsIgnoreCase(anyag.szerep.trim());
    }

    private static boolean koteselem(String szerep) {
        return szerep.startsWith("CSAVAR") || "LEMEZCSAVAR".equals(szerep) || "TIPLI".equals(szerep)
                || "FUGESZTO".equals(szerep) || "FACSAVAR".equals(szerep) || "ACELEK".equals(szerep)
                || "GYORSFUGGESZTO".equals(szerep) || "DIREKTFUGGESZTO".equals(szerep) || "PALCA".equals(szerep);
    }

    private static double feluletHulladek(GipszFelulet felulet) {
        if (felulet == null || felulet.hulladek < 0) {
            return 0;
        }
        return felulet.hulladek;
    }

    private static void hulladekTerfogat(GipszSzamitasEredmeny eredmeny, GipszFelulet felulet, GipszNorma norma,
            GipszSorEredmeny sor) {
        if (sor == null) {
            return;
        }
        if (bontasTetel(norma, sor) && "m2".equals(egysegKulcs(sor.egyseg))) {
            double faktor = ketReteg(sor.megnevezes) ? 0.040d : 0.025d;
            eredmeny.bontasM3 += sor.mennyiseg * faktor;
            return;
        }
        double arany = feluletHulladek(felulet);
        if (vanEszkozLap(norma)) {
            eredmeny.epitesM3 += sor.mennyiseg * eszkozLapTiszta(norma) * arany * 0.0125d;
        } else if (norma != null && norma.lapOldal > 0 && norma.lapReteg > 0) {
            double tiszta = sor.mennyiseg * norma.lapOldal * norma.lapReteg;
            eredmeny.epitesM3 += tiszta * arany * 0.0125d;
        }
        if (norma == null || norma.anyagok == null) {
            return;
        }
        for (GipszNormaAnyag anyag : norma.anyagok) {
            if (anyag == null || anyag.szerep == null || !"GYAPOT".equalsIgnoreCase(anyag.szerep.trim())) {
                continue;
            }
            String nev = anyag.termekNev == null || anyag.termekNev.isBlank() ? norma.nev : anyag.termekNev;
            double tiszta = sor.mennyiseg * anyag.mennyisegPerEgyseg;
            eredmeny.epitesM3 += tiszta * arany * gyapotVastagsag(nev);
        }
    }

    private static boolean bontasTetel(GipszNorma norma, GipszSorEredmeny sor) {
        String kod = norma == null || norma.kod == null ? "" : norma.kod.toUpperCase(Locale.ROOT);
        String kat = norma == null || norma.kategoria == null ? "" : norma.kategoria.toLowerCase(Locale.ROOT);
        String nev = sor.megnevezes == null ? "" : sor.megnevezes.toLowerCase(Locale.ROOT);
        return kod.startsWith("BONT") || kat.contains("bont") || nev.contains("bont");
    }

    private static boolean ketReteg(String nev) {
        String szoveg = nev == null ? "" : nev.toLowerCase(Locale.ROOT);
        return szoveg.contains("2 réteg") || szoveg.contains("2 reteg")
                || szoveg.contains("két réteg") || szoveg.contains("ket reteg");
    }

    private static double gyapotVastagsag(String nev) {
        String szoveg = nev == null ? "" : nev.toLowerCase(Locale.ROOT);
        int[] mm = {150, 120, 100, 75, 50};
        for (int vastag : mm) {
            if (szoveg.contains(vastag + " mm") || szoveg.contains(vastag + "mm")) {
                return vastag / 1000d;
            }
        }
        if (szoveg.contains("15 cm") || szoveg.contains("15cm")) {
            return 0.15d;
        }
        if (szoveg.contains("10 cm") || szoveg.contains("10cm")) {
            return 0.10d;
        }
        if (szoveg.contains("5 cm") || szoveg.contains("5cm")) {
            return 0.05d;
        }
        return 0.05d;
    }

    private static void hulladekDijak(GipszArajanlat arajanlat, GipszBeallitas beallitas,
            GipszSzamitasEredmeny eredmeny, double oradij) {
        if (beallitas == null) {
            return;
        }
        double m3 = eredmeny.bontasM3 + eredmeny.epitesM3;
        eredmeny.hulladekM3 = m3;
        eredmeny.hulladekElszallitas = arajanlat != null && arajanlat.hulladekElszallitas;
        double meret = beallitas.kontenerM3 > 0 ? beallitas.kontenerM3 : 4d;
        eredmeny.kontenerDb = m3 <= 0 ? 0 : (int) Math.ceil(m3 / meret - 1e-12);
        eredmeny.kontenerDij = kerekFt(eredmeny.kontenerDb * beallitas.kontenerFt);
        eredmeny.pakolasDij = kerekFt(m3 * beallitas.pakolasOraPerM3 * oradij);
        eredmeny.elszallitasDij = kerekFt(m3 * beallitas.elszallitasFtPerM3);
    }

    private static GipszNorma keresNorma(List<GipszNorma> normak, int id) {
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

    private static GipszNormaAnyag keresAnyag(GipszNorma norma, String nev) {
        if (norma.anyagok == null) {
            return null;
        }
        for (GipszNormaAnyag anyag : norma.anyagok) {
            if (anyag != null && azonosNev(anyag.nev, nev)) {
                return anyag;
            }
        }
        return null;
    }

    private static boolean tartalmaz(List<String> nevek, String nev) {
        for (String meglevo : nevek) {
            if (azonosNev(meglevo, nev)) {
                return true;
            }
        }
        return false;
    }

    private static boolean azonosNev(String a, String b) {
        if (a == null || b == null) {
            return false;
        }
        return a.trim().equals(b.trim());
    }

    private static String egysegKulcs(String egyseg) {
        if (egyseg == null) {
            return "";
        }
        return egyseg.trim().toLowerCase(Locale.ROOT);
    }

    private static double oradij(GipszArajanlat arajanlat, GipszBeallitas beallitas) {
        if (arajanlat != null && arajanlat.oradij > 0) {
            return arajanlat.oradij;
        }
        return beallitas.oradij;
    }

    /**
     * A helyiség saját óradíja, ha nagyobb mint 0. Üres vagy 0: az ajánlat / alap óradíj.
     * A kiszállás és a hulladékdíj továbbra is az ajánlat óradíját használja.
     */
    static double helyisegOradij(GipszHelyiseg helyiseg, double alapOradij) {
        if (helyiseg != null && helyiseg.oradij > 0d
                && !Double.isNaN(helyiseg.oradij) && !Double.isInfinite(helyiseg.oradij)) {
            return helyiseg.oradij;
        }
        return alapOradij;
    }

    private static String sorKeplet(GipszSorEredmeny sor) {
        String egyseg = sor.egyseg == null || sor.egyseg.isEmpty() ? "egység" : sor.egyseg;
        if (sor.szakagi) {
            StringBuilder szakagi = new StringBuilder();
            szakagi.append(tizedes(sor.mennyiseg, 2)).append(' ').append(egyseg);
            szakagi.append(" × ").append(tizedes(sor.oraPerEgyseg, 2)).append(" óra/").append(egyseg);
            szakagi.append(" × ").append(ft(sor.oradij)).append(" Ft = ");
            szakagi.append(tizedes(sor.ora, 2)).append(" óra = ");
            szakagi.append(ft(sor.munkadij)).append(" Ft");
            return szakagi.toString();
        }
        StringBuilder szoveg = new StringBuilder();
        szoveg.append(tizedes(sor.mennyiseg, 2)).append(' ').append(egyseg);
        if (sor.keziMennyiseg) {
            szoveg.append(" (nettó kézi: ").append(tizedes(sor.mennyiseg, 2)).append(' ').append(egyseg).append(')');
        }
        szoveg.append(" × ").append(tizedes(sor.oraPerEgyseg, 2)).append(" óra/").append(egyseg);
        szoveg.append(" × ").append(szorzoSzoveg(sor.magassagSzorzo, sor.magassagM, "m", sor.magassagEgyedi));
        szoveg.append(" × ").append(hordasSzoveg(sor));
        szoveg.append(" × ").append(emeletSzoveg(sor.emeletSzorzo, sor.emelet, sor.lift));
        szoveg.append(" × ").append(tizedes(sor.alakSzorzo, 2));
        szoveg.append(" × ").append(ft(sor.oradij)).append(" Ft = ");
        szoveg.append(tizedes(sor.ora, 2)).append(" óra = ");
        szoveg.append(ft(sor.munkadij)).append(" Ft");
        return szoveg.toString();
    }

    private static String szorzoSzoveg(double szorzo, double ertek, String mertek, boolean egyedi) {
        StringBuilder szoveg = new StringBuilder();
        szoveg.append(tizedes(szorzo, 2)).append(" (").append(rugalmas(ertek)).append(' ').append(mertek);
        if (egyedi) {
            szoveg.append(", plafon felett, egyedi");
        }
        szoveg.append(')');
        return szoveg.toString();
    }

    private static String hordasSzoveg(GipszSorEredmeny sor) {
        StringBuilder szoveg = new StringBuilder();
        szoveg.append(tizedes(sor.tavolsagSzorzo, 2)).append(" (").append(rugalmas(sor.tavolsagM)).append(" m");
        if (sor.tavolsagTobbM > 0) {
            szoveg.append(", ").append(rugalmas(sor.tavolsagTobbM)).append(" m a ")
                    .append(rugalmas(sor.tavolsagIngyenesM)).append(" m felett");
        }
        if (sor.tavolsagEgyedi) {
            szoveg.append(", plafon felett, egyedi");
        }
        szoveg.append(')');
        return szoveg.toString();
    }

    private static String emeletSzoveg(double szorzo, int emelet, boolean lift) {
        if (emelet <= 0) {
            return tizedes(szorzo, 2) + " (földszint)";
        }
        return tizedes(szorzo, 2) + " (" + emelet + ". emelet" + (lift ? ", lift" : "") + ")";
    }

    private static void beepitKiszallas(GipszArajanlat arajanlat, GipszBeallitas beallitas,
            GipszSzamitasEredmeny eredmeny, double oradij) {
        double osszOra = 0;
        if (eredmeny.sorok != null) {
            for (GipszSorEredmeny sor : eredmeny.sorok) {
                if (sor != null) {
                    osszOra += sor.ora;
                }
            }
        }
        int letszam = letszam(arajanlat);
        double napi = napiOra(arajanlat, beallitas);
        int nap = munkanap(osszOra, letszam, napi);
        int kiszallasok = osszOra > 0 ? nap : 0;
        double egyIrany = arajanlat == null ? 0 : Math.max(0, arajanlat.utazasKm);
        double ingyenesKm = beallitas.ingyenesUtazasKm < 0 ? 0 : beallitas.ingyenesUtazasKm;
        double szamoltEgyIrany = Math.max(0, egyIrany - ingyenesKm);
        double sebesseg = beallitas.utazasKmPerOra;
        double egyFordulo = sebesseg > 0 ? (szamoltEgyIrany * 2.0) / sebesseg : 0;
        double utazasOra = kiszallasok * egyFordulo * letszam;
        double utazasDij = osszOra > 0 ? kerekFt(utazasOra * oradij) : 0;
        boolean szetosztva = szetosztKiszallas(eredmeny, utazasDij);
        alkalmazKeziArat(eredmeny, arajanlat, beallitas);

        double munka = 0;
        double anyag = 0;
        if (eredmeny.sorok != null) {
            for (GipszSorEredmeny sor : eredmeny.sorok) {
                if (sor != null) {
                    munka += sor.munkadij;
                    anyag += sor.anyag;
                }
            }
        }
        eredmeny.anyagNetto = anyag;
        if (!szetosztva && utazasDij != 0) {
            munka += utazasDij;
        }
        eredmeny.munkadijNetto = munka;
        eredmeny.osszOra = osszOra;
        eredmeny.letszam = letszam;
        eredmeny.napiOra = napi;
        eredmeny.munkanap = nap;
        eredmeny.kiszallasokSzama = kiszallasok;
        eredmeny.egyForduloOra = egyFordulo;
        eredmeny.utazasKm = egyIrany * 2.0;
        eredmeny.utazasOra = utazasOra;
        eredmeny.utazasDij = utazasDij;
        String keplet = utazasKeplet(osszOra, letszam, napi, nap, kiszallasok, egyIrany, ingyenesKm,
                szamoltEgyIrany, sebesseg, egyFordulo, utazasOra, oradij, utazasDij);
        if (!szetosztva && utazasDij != 0) {
            keplet = keplet + " A kézi munkadíj miatt nem oszlott szét, a munkadíj nettóhoz egyszer hozzáadva.";
        }
        eredmeny.utazasKeplet = keplet;
    }

    private static int letszam(GipszArajanlat arajanlat) {
        int ertek = arajanlat == null ? 2 : arajanlat.letszam;
        if (ertek < 1) {
            return 1;
        }
        return ertek;
    }

    private static double napiOra(GipszArajanlat arajanlat, GipszBeallitas beallitas) {
        if (arajanlat != null && arajanlat.napiOra > 0) {
            return arajanlat.napiOra;
        }
        if (beallitas != null && beallitas.napiOra > 0) {
            return beallitas.napiOra;
        }
        return 8;
    }

    private static int munkanap(double osszOra, int letszam, double napiOra) {
        if (osszOra <= 0) {
            return 0;
        }
        double nevezo = letszam * napiOra;
        if (nevezo <= 0) {
            return 0;
        }
        double hanyados = osszOra / nevezo;
        double egesz = Math.rint(hanyados);
        int nap;
        if (Math.abs(hanyados - egesz) < 1e-6) {
            nap = (int) egesz;
        } else {
            nap = (int) Math.ceil(hanyados);
        }
        if (nap < 1) {
            return 1;
        }
        return nap;
    }

    /** Csak a kézi munkadíj nélküli sorokra. Hamis, ha nincs mire szétosztani. */
    private static boolean szetosztKiszallas(GipszSzamitasEredmeny eredmeny, double utazasDij) {
        if (eredmeny.sorok == null || utazasDij == 0) {
            return false;
        }
        double oraAlap = 0;
        for (GipszSorEredmeny sor : eredmeny.sorok) {
            if (sor != null && sor.munkadijEgysegKezi == null && sor.ora > 0) {
                oraAlap += sor.ora;
            }
        }
        if (oraAlap <= 0) {
            return false;
        }
        double kiosztott = 0;
        GipszSorEredmeny utolso = null;
        for (GipszSorEredmeny sor : eredmeny.sorok) {
            if (sor == null || sor.munkadijEgysegKezi != null || sor.ora <= 0) {
                continue;
            }
            double resz = kerekFt(utazasDij * (sor.ora / oraAlap));
            sor.munkadij += resz;
            kiosztott += resz;
            utolso = sor;
            if (resz != 0) {
                String eddig = sor.keplet == null ? "" : sor.keplet;
                sor.keplet = eddig + " + beépített kiszállás " + ft(resz) + " Ft";
            }
            frissitSorOsszeg(sor);
        }
        if (utolso != null) {
            double maradek = kerekFt(utazasDij - kiosztott);
            if (maradek != 0) {
                utolso.munkadij += maradek;
                frissitSorOsszeg(utolso);
            }
        }
        return true;
    }

    /**
     * Sor kézi százaléka, különben az ajánlat kézi százaléka, különben a mentett görbe
     * az anyag egységáron. A kézi értéket nem számolja újra.
     */
    private static double hatarozHaszon(GipszSorEredmeny sor, GipszArajanlat arajanlat, GipszBeallitas beallitas) {
        if (sor != null && sor.haszonSzazalekKezi != null) {
            return sor.haszonSzazalekKezi;
        }
        if (arajanlat != null && arajanlat.haszonKezi) {
            return arajanlat.haszonSzazalek;
        }
        GipszBeallitas forras = beallitas == null ? new GipszBeallitas() : beallitas;
        double koltseg = sor == null ? 0d : sor.koltsegEgyseg;
        return forras.egysegHaszonSzazalek(koltseg);
    }

    private static void alkalmazKeziArat(GipszSzamitasEredmeny eredmeny, GipszArajanlat arajanlat,
            GipszBeallitas beallitas) {
        if (eredmeny.sorok == null) {
            return;
        }
        for (GipszSorEredmeny sor : eredmeny.sorok) {
            if (sor == null) {
                continue;
            }
            boolean veglegesAnyag = sor.anyagEgysegVegleges && sor.anyagEgysegKezi != null;
            double haszon = hatarozHaszon(sor, arajanlat, beallitas);
            sor.haszonSzazalek = haszon;
            double szorzo = veglegesAnyag ? 1d : 1d + haszon / 100d;
            String egyseg = sor.egyseg == null || sor.egyseg.isBlank() ? "egység" : sor.egyseg;
            if (sor.munkadijEgysegKezi != null) {
                sor.munkadij = kerekFt(sor.mennyiseg * sor.munkadijEgysegKezi);
            }
            double hulladek = Math.max(0, sor.hulladekArany);
            if (veglegesAnyag) {
                double ar = sor.anyagEgysegKezi;
                double cel = kerekFt(sor.mennyiseg * ar);
                double regi = sor.anyag;
                if (reszletesAnyagbontas(sor) && regi > 0d) {
                    szorozAnyag(sor, cel / regi);
                } else {
                    sor.anyagSorok = new ArrayList<>();
                    sor.anyagSorok.add(anyagSor("Anyag", egyseg, sor.mennyiseg, ar));
                }
                sor.anyag = cel;
            } else if (sor.anyagEgysegKezi != null) {
                double ar = sor.anyagEgysegKezi * (1d + hulladek) * szorzo;
                sor.anyag = kerekFt(sor.mennyiseg * ar);
                if (reszletesAnyagbontas(sor)) {
                    // Belső kalkuláció: megőrzi a bontást, hulladék+haszon szorzóval.
                    szorozAnyag(sor, (1d + hulladek) * szorzo);
                    sor.anyag = kerekFt(sor.mennyiseg * ar);
                } else {
                    sor.anyagSorok = new ArrayList<>();
                    sor.anyagSorok.add(anyagSor("Anyag", egyseg, sor.mennyiseg, ar));
                }
            } else if (!sor.hulladekAMennyisegben) {
                szorozAnyag(sor, (1d + hulladek) * szorzo);
            } else if (szorzo != 1d) {
                szorozAnyag(sor, szorzo);
            }
            frissitSorOsszeg(sor);
            StringBuilder keplet = new StringBuilder(sor.keplet == null ? "" : sor.keplet);
            if (sor.munkadijEgysegKezi != null) {
                keplet.append(" munkadíj kézi: ").append(ft(sor.munkadijEgysegKezi)).append(" Ft/").append(egyseg);
            }
            if (veglegesAnyag) {
                keplet.append(" anyag kézi végleges: ").append(ft(sor.anyagEgysegKezi)).append(" Ft/").append(egyseg);
                keplet.append(" (haszonkulcs nincs rátéve)");
            } else if (haszon != 0 || sor.haszonSzazalekKezi != null) {
                keplet.append(" haszonkulcs: ").append(tizedes(haszon, 2)).append('%');
                if (sor.haszonSzazalekKezi != null) {
                    keplet.append(" kézi");
                } else if (arajanlat != null && arajanlat.haszonKezi) {
                    keplet.append(" ajánlat");
                } else {
                    keplet.append(" (anyag egységár ").append(ft(sor.koltsegEgyseg)).append(" Ft)");
                }
            }
            if (!veglegesAnyag && sor.anyagEgysegKezi != null) {
                keplet.append(" anyag kézi: ").append(ft(sor.anyagEgysegKezi)).append(" Ft/").append(egyseg);
            } else if (!veglegesAnyag && sor.anyagSorok != null) {
                for (GipszAnyagSor anyag : sor.anyagSorok) {
                    if (anyag == null) {
                        continue;
                    }
                    keplet.append(" Anyag: ").append(anyag.nev == null ? "" : anyag.nev);
                    if (anyag.beszallito != null && !anyag.beszallito.isBlank()) {
                        keplet.append(" (").append(anyag.beszallito).append(')');
                    }
                }
            }
            sor.keplet = keplet.toString();
        }
    }

    /** Igaz, ha a sor több anyagtételt vagy elnevezett bontást tartalmaz (ne íródjon felül egy „Anyag” sorral). */
    private static boolean reszletesAnyagbontas(GipszSorEredmeny sor) {
        if (sor == null || sor.anyagSorok == null || sor.anyagSorok.isEmpty()) {
            return false;
        }
        int darab = 0;
        for (GipszAnyagSor anyag : sor.anyagSorok) {
            if (anyag == null) {
                continue;
            }
            darab++;
            String nev = anyag.nev == null ? "" : anyag.nev.trim();
            if (!nev.isEmpty() && !"Anyag".equalsIgnoreCase(nev)) {
                return true;
            }
        }
        return darab > 1;
    }

    private static void szorozAnyag(GipszSorEredmeny sor, double szorzo) {
        if (szorzo == 1d) {
            return;
        }
        sor.anyag = kerekFt(sor.anyag * szorzo);
        if (sor.anyagSorok == null) {
            return;
        }
        for (GipszAnyagSor anyag : sor.anyagSorok) {
            if (anyag == null) {
                continue;
            }
            anyag.egysegar *= szorzo;
            anyag.osszesen = kerekFt(anyag.mennyiseg * anyag.egysegar);
        }
    }

    private static void frissitSorOsszeg(GipszSorEredmeny sor) {
        sor.osszesen = sor.anyag + sor.munkadij;
        sor.egysegar = sor.mennyiseg > 0 ? sor.osszesen / sor.mennyiseg : 0;
    }

    private static String utazasKeplet(double osszOra, int letszam, double napiOra, int munkanap, int kiszallasok,
            double egyIranyKm, double ingyenesKm, double szamoltEgyIrany, double kmPerOra, double egyFordulo,
            double utazasOra, double oradij, double dij) {
        return "Össz óra " + tizedes(osszOra, 2) + " / (" + letszam + " fő × " + rugalmas(napiOra)
                + " óra/nap) = " + munkanap + " munkanap, " + kiszallasok + " kiszállás. Egy forduló: "
                + rugalmas(egyIranyKm) + " km, ebből " + rugalmas(szamoltEgyIrany) + " km a "
                + rugalmas(ingyenesKm) + " km felett, × 2 / " + rugalmas(kmPerOra) + " km/h = "
                + tizedes(egyFordulo, 2) + " óra. Utazás: " + kiszallasok + " × " + tizedes(egyFordulo, 2)
                + " óra × " + letszam + " fő × " + ft(oradij) + " Ft = " + tizedes(utazasOra, 2)
                + " óra = " + ft(dij) + " Ft, beépítve a munkadíjba.";
    }

    /**
     * Soronkénti kedvezmény: a vállalt egységárak már a haszon és a kiszállás utániak.
     * A nettó a kedvezményes sorösszegekből áll. A kézi kedvezményes ár a százalék helyett érvényes.
     */
    private static void alkalmazKedvezmeny(GipszSzamitasEredmeny eredmeny, GipszArajanlat arajanlat) {
        double anyagSzazalek = anyagKedvezmenySzazalek(arajanlat);
        double munkaSzazalek = munkadijKedvezmenySzazalek(arajanlat);
        double sorAnyag = 0;
        double sorMunka = 0;
        double kedvAnyag = 0;
        double kedvMunka = 0;
        if (eredmeny.sorok != null) {
            for (GipszSorEredmeny sor : eredmeny.sorok) {
                if (sor == null) {
                    continue;
                }
                double vallaltAnyag = sor.mennyiseg > 0 ? sor.anyag / sor.mennyiseg : 0;
                double vallaltMunka = sor.mennyiseg > 0 ? sor.munkadij / sor.mennyiseg : 0;
                sor.vallaltAnyagEgyseg = vallaltAnyag;
                sor.vallaltMunkaEgyseg = vallaltMunka;
                sor.kedvezmenyesAnyagEgyseg = sor.kedvezmenyesAnyagKezi != null
                        ? sor.kedvezmenyesAnyagKezi
                        : kedvezmenyesEgysegar(vallaltAnyag, anyagSzazalek);
                sor.kedvezmenyesMunkaEgyseg = sor.kedvezmenyesMunkadijKezi != null
                        ? sor.kedvezmenyesMunkadijKezi
                        : kedvezmenyesEgysegar(vallaltMunka, munkaSzazalek);
                double kedvAnyagFt = sor.kedvezmenyesAnyagKezi != null
                        ? kerekFt(sor.kedvezmenyesAnyagKezi * sor.mennyiseg)
                        : kedvezmenyesFt(sor.anyag, anyagSzazalek);
                double kedvMunkaFt = sor.kedvezmenyesMunkadijKezi != null
                        ? kerekFt(sor.kedvezmenyesMunkadijKezi * sor.mennyiseg)
                        : kedvezmenyesFt(sor.munkadij, munkaSzazalek);
                sor.kedvezmenyesOsszesen = kedvAnyagFt + kedvMunkaFt;
                sorAnyag += sor.anyag;
                sorMunka += sor.munkadij;
                kedvAnyag += kedvAnyagFt;
                kedvMunka += kedvMunkaFt;
            }
        }
        double kontener = eredmeny.hulladekElszallitas ? eredmeny.kontenerDij : 0;
        double hulladekMunka = eredmeny.hulladekElszallitas ? eredmeny.pakolasDij + eredmeny.elszallitasDij : 0;
        double utazasKivul = eredmeny.munkadijNetto - sorMunka - hulladekMunka;
        if (Math.abs(utazasKivul) < 0.5d) {
            utazasKivul = 0;
        }
        double kedvKontener = kedvezmenyesFt(kontener, anyagSzazalek);
        double kedvHulladekMunka = kedvezmenyesFt(hulladekMunka, munkaSzazalek);
        double kedvUtazas = kedvezmenyesFt(Math.max(0, utazasKivul), munkaSzazalek);
        eredmeny.anyagKedvezmeny = (sorAnyag - kedvAnyag) + (kontener - kedvKontener);
        eredmeny.munkadijKedvezmeny = (sorMunka - kedvMunka) + (hulladekMunka - kedvHulladekMunka)
                + (Math.max(0, utazasKivul) - kedvUtazas);
        eredmeny.kedvezmeny = eredmeny.anyagKedvezmeny + eredmeny.munkadijKedvezmeny;
        double alap = eredmeny.anyagNetto + eredmeny.munkadijNetto;
        eredmeny.netto = alap - eredmeny.kedvezmeny;
    }

    /** Százalék nélküli összeg változatlan marad, így a 0% nem kerekít szét egy forintot. */
    private static double kedvezmenyesFt(double vallaltFt, double szazalek) {
        if (!vanKedvezmeny(szazalek) || vallaltFt == 0d) {
            return vallaltFt;
        }
        return vallaltFt - szazalekFt(vallaltFt, szazalek);
    }

    private static double kerekFt(double ertek) {
        return BigDecimal.valueOf(ertek).setScale(0, RoundingMode.HALF_UP).doubleValue();
    }

    private static double szazalekFt(double alap, double szazalek) {
        return BigDecimal.valueOf(alap)
                .multiply(BigDecimal.valueOf(szazalek))
                .divide(BigDecimal.valueOf(100), 0, RoundingMode.HALF_UP)
                .doubleValue();
    }

    private static String ft(double ertek) {
        return tizedes(ertek, 0);
    }

    private static String tizedes(double ertek, int tizedes) {
        BigDecimal bd = BigDecimal.valueOf(ertek).setScale(tizedes, RoundingMode.HALF_UP);
        boolean negativ = bd.signum() < 0;
        bd = bd.abs();
        String plain = bd.toPlainString();
        int pont = plain.indexOf('.');
        String egesz = pont < 0 ? plain : plain.substring(0, pont);
        String tort = pont < 0 ? "" : plain.substring(pont + 1);
        String szoveg = (negativ ? "-" : "") + csoportosit(egesz);
        if (tizedes > 0) {
            szoveg = szoveg + "," + tort;
        }
        return szoveg;
    }

    private static String rugalmas(double ertek) {
        String szoveg = tizedes(ertek, 2);
        int vesszo = szoveg.indexOf(',');
        if (vesszo < 0) {
            return szoveg;
        }
        int vege = szoveg.length();
        while (vege > vesszo + 1 && szoveg.charAt(vege - 1) == '0') {
            vege--;
        }
        if (vege == vesszo + 1) {
            vege = vesszo;
        }
        return szoveg.substring(0, vege);
    }

    private static String csoportosit(String egesz) {
        StringBuilder ki = new StringBuilder();
        for (int i = 0; i < egesz.length(); i++) {
            if (i > 0 && (egesz.length() - i) % 3 == 0) {
                ki.append(' ');
            }
            ki.append(egesz.charAt(i));
        }
        return ki.toString();
    }

    private static final class Szorzo {
        final double tenyleges;
        final double szorzo;
        final boolean egyedi;
        final double ingyenes;
        final double tobblet;

        Szorzo(double tenyleges, double szorzo, boolean egyedi, double ingyenes, double tobblet) {
            this.tenyleges = tenyleges;
            this.szorzo = szorzo;
            this.egyedi = egyedi;
            this.ingyenes = ingyenes;
            this.tobblet = tobblet;
        }
    }
}
