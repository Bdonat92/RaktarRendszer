package MunkaKezeles.gipszarajanlat;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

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
                    GipszSorEredmeny sor = szamolSor(helyiseg, felulet, norma, beallitas, oradij);
                    eredmeny.sorok.add(sor);
                    eredmeny.anyagNetto += sor.anyag;
                    eredmeny.munkadijNetto += sor.munkadij;
                }
            }
        }

        beepitKiszallas(arajanlat, beallitas, eredmeny, oradij);

        double kedvezmenySzazalek = arajanlat == null ? 0 : arajanlat.kedvezmenySzazalek;
        double afaSzazalek = arajanlat == null ? 0 : arajanlat.afaSzazalek;
        double alap = eredmeny.anyagNetto + eredmeny.munkadijNetto;
        eredmeny.kedvezmeny = szazalekFt(alap, kedvezmenySzazalek);
        eredmeny.netto = alap - eredmeny.kedvezmeny;
        eredmeny.afa = szazalekFt(eredmeny.netto, afaSzazalek);
        eredmeny.brutto = eredmeny.netto + eredmeny.afa;
        return eredmeny;
    }

    private static GipszSorEredmeny szamolSor(GipszHelyiseg helyiseg, GipszFelulet felulet, GipszNorma norma,
            GipszBeallitas beallitas, double oradij) {
        boolean egyedi = egyediSor(felulet);
        GipszSorEredmeny sor = new GipszSorEredmeny();
        sor.helyiseg = helyiseg.nev == null ? "" : helyiseg.nev;
        sor.megnevezes = megnevezes(felulet, norma, egyedi);
        sor.egyseg = egyedi ? egyediEgyseg(felulet) : (norma == null || norma.egyseg == null ? "" : norma.egyseg);
        sor.mennyiseg = egyedi ? egyediMennyiseg(felulet) : mennyiseg(felulet, norma);
        sor.oraPerEgyseg = egyedi ? felulet.egyediOra : (norma == null ? 0 : norma.oraPerEgyseg);

        double munkamagassag = felulet.munkamagassagM != null
                ? felulet.munkamagassagM
                : helyiseg.belmagassagM;
        double hordas = felulet.hordasiTavolsagM != null
                ? felulet.hordasiTavolsagM
                : helyiseg.hordasiTavolsagM;
        Szorzo magassag = magassagSzorzo(munkamagassag, beallitas);
        Szorzo tavolsag = tavolsagSzorzo(hordas, beallitas);
        double alak = alakSzorzo(felulet, norma);

        sor.magassagM = magassag.tenyleges;
        sor.magassagSzorzo = magassag.szorzo;
        sor.magassagEgyedi = magassag.egyedi;
        sor.tavolsagM = tavolsag.tenyleges;
        sor.tavolsagSzorzo = tavolsag.szorzo;
        sor.tavolsagEgyedi = tavolsag.egyedi;
        sor.alakSzorzo = alak;
        sor.oradij = oradij;
        sor.ora = sor.mennyiseg * sor.oraPerEgyseg * magassag.szorzo * tavolsag.szorzo * alak;
        sor.munkadij = kerekFt(sor.ora * oradij);
        sor.munkadijEgysegKezi = felulet.munkadijEgysegKezi;
        sor.anyagEgysegKezi = felulet.anyagEgysegKezi;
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
        sor.keplet = sorKeplet(sor);
        return sor;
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

    /** Kézi mennyiség. m2-nél, ha az üres: méret1 × méret2. fm: Méret 1. db: 1. */
    private static double egyediMennyiseg(GipszFelulet felulet) {
        if (felulet.mennyisegKezi != null) {
            return felulet.mennyisegKezi;
        }
        String egyseg = egysegKulcs(felulet.egyediEgyseg);
        if ("m²".equals(egyseg)) {
            egyseg = "m2";
        }
        if ("m2".equals(egyseg)) {
            double netto = felulet.hosszM * felulet.magassagM;
            return netto < 0 ? 0 : netto;
        }
        if ("fm".equals(egyseg)) {
            return felulet.hosszM;
        }
        if ("db".equals(egyseg)) {
            return 1;
        }
        return 0;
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
        sorok.add(anyagSor("Anyag", egyseg, mennyiseg, felulet.egyediAnyagAr));
        return sorok;
    }

    private static double mennyiseg(GipszFelulet felulet, GipszNorma norma) {
        if (felulet.mennyisegKezi != null) {
            return felulet.mennyisegKezi;
        }
        String egyseg = egysegKulcs(norma == null ? "" : norma.egyseg);
        if ("m2".equals(egyseg)) {
            double netto = felulet.hosszM * felulet.magassagM - nyilasTerulet(felulet);
            return netto < 0 ? 0 : netto;
        }
        if ("fm".equals(egyseg)) {
            return felulet.hosszM;
        }
        if ("db".equals(egyseg)) {
            return 1;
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
        return new Szorzo(magassag, szorzo, egyedi);
    }

    private static Szorzo tavolsagSzorzo(double tavolsag, GipszBeallitas beallitas) {
        boolean egyedi = tavolsag > beallitas.tavolsagPlafonM;
        double szamitott = egyedi ? beallitas.tavolsagPlafonM : tavolsag;
        double szorzo = 1;
        if (szamitott > beallitas.tavolsagViszonyitasM) {
            szorzo = 1 + beallitas.tavolsagPotlek * ((szamitott - beallitas.tavolsagViszonyitasM) / 10.0);
        }
        return new Szorzo(tavolsag, szorzo, egyedi);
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
        boolean m2 = "m2".equals(egysegKulcs(norma.egyseg));
        List<String> kiadott = new ArrayList<>();

        if (m2 && norma.lapOldal > 0 && norma.lapReteg > 0) {
            GipszNormaAnyag sajat = keresSzerep(norma, "LAP");
            double hulladek = hulladek(norma, sajat);
            double lap = mennyiseg * norma.lapOldal * norma.lapReteg * (1 + hulladek);
            sorok.add(termekSor(sajat, "m2", lap));
            kiadott.add("LAP");
        }

        if (m2 && norma.oszlopKiosztasM > 0 && felulet.hosszM > 0) {
            double oszlop = oszlopFm(felulet.hosszM, felulet.magassagM, norma.oszlopKiosztasM);
            double vezeto = 2 * felulet.hosszM;
            sorok.add(termekSor(keresSzerep(norma, "OSZLOP"), "fm", oszlop));
            sorok.add(termekSor(keresSzerep(norma, "VEZETO"), "fm", vezeto));
            GipszNormaAnyag tipli = keresSzerep(norma, "TIPLI");
            double tipliEgyseg = tipli == null || tipli.mennyisegPerEgyseg <= 0 ? 1.5d : tipli.mennyisegPerEgyseg;
            sorok.add(termekSor(tipli, "db", vezeto * tipliEgyseg));
            kiadott.add("OSZLOP");
            kiadott.add("VEZETO");
            kiadott.add("TIPLI");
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
                double hulladek = koteselem(szerep) ? 0 : hulladek(norma, anyag);
                double menny = mennyiseg * anyag.mennyisegPerEgyseg * (1 + hulladek);
                String egyseg = anyag.egyseg == null || anyag.egyseg.isBlank() ? "db" : anyag.egyseg;
                sorok.add(termekSor(anyag, egyseg, menny));
            }
        }
        return sorok;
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

    private static boolean koteselem(String szerep) {
        return szerep.startsWith("CSAVAR") || "LEMEZCSAVAR".equals(szerep) || "TIPLI".equals(szerep)
                || "FUGESZTO".equals(szerep);
    }

    private static double hulladek(GipszNorma norma, GipszNormaAnyag anyag) {
        if (anyag != null && anyag.hulladek != 0) {
            return anyag.hulladek;
        }
        return norma.hulladek;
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

    private static String sorKeplet(GipszSorEredmeny sor) {
        String egyseg = sor.egyseg == null || sor.egyseg.isEmpty() ? "egység" : sor.egyseg;
        StringBuilder szoveg = new StringBuilder();
        szoveg.append(tizedes(sor.mennyiseg, 2)).append(' ').append(egyseg);
        szoveg.append(" × ").append(tizedes(sor.oraPerEgyseg, 2)).append(" óra/").append(egyseg);
        szoveg.append(" × ").append(szorzoSzoveg(sor.magassagSzorzo, sor.magassagM, "m", sor.magassagEgyedi));
        szoveg.append(" × ").append(szorzoSzoveg(sor.tavolsagSzorzo, sor.tavolsagM, "m", sor.tavolsagEgyedi));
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
        double egyIrany = arajanlat == null ? 0 : arajanlat.utazasKm;
        double sebesseg = beallitas.utazasKmPerOra;
        double egyFordulo = sebesseg > 0 ? (egyIrany * 2.0) / sebesseg : 0;
        double utazasOra = kiszallasok * egyFordulo * letszam;
        double utazasDij = osszOra > 0 ? kerekFt(utazasOra * oradij) : 0;
        boolean szetosztva = szetosztKiszallas(eredmeny, utazasDij);
        alkalmazKeziArat(eredmeny);

        double munka = 0;
        if (eredmeny.sorok != null) {
            for (GipszSorEredmeny sor : eredmeny.sorok) {
                if (sor != null) {
                    munka += sor.munkadij;
                }
            }
        }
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
        String keplet = utazasKeplet(osszOra, letszam, napi, nap, kiszallasok, egyIrany, sebesseg,
                egyFordulo, utazasOra, oradij, utazasDij);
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

    private static void alkalmazKeziArat(GipszSzamitasEredmeny eredmeny) {
        if (eredmeny.sorok == null) {
            return;
        }
        for (GipszSorEredmeny sor : eredmeny.sorok) {
            if (sor == null) {
                continue;
            }
            String egyseg = sor.egyseg == null || sor.egyseg.isBlank() ? "egység" : sor.egyseg;
            if (sor.munkadijEgysegKezi != null) {
                sor.munkadij = kerekFt(sor.mennyiseg * sor.munkadijEgysegKezi);
            }
            if (sor.anyagEgysegKezi != null) {
                sor.anyag = kerekFt(sor.mennyiseg * sor.anyagEgysegKezi);
                sor.anyagSorok = new ArrayList<>();
                sor.anyagSorok.add(anyagSor("Anyag", egyseg, sor.mennyiseg, sor.anyagEgysegKezi));
            }
            frissitSorOsszeg(sor);
            StringBuilder keplet = new StringBuilder(sor.keplet == null ? "" : sor.keplet);
            if (sor.munkadijEgysegKezi != null) {
                keplet.append(" munkadíj kézi: ").append(ft(sor.munkadijEgysegKezi)).append(" Ft/").append(egyseg);
            }
            if (sor.anyagEgysegKezi != null) {
                keplet.append(" anyag kézi: ").append(ft(sor.anyagEgysegKezi)).append(" Ft/").append(egyseg);
            } else if (sor.anyagSorok != null) {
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

    private static void frissitSorOsszeg(GipszSorEredmeny sor) {
        sor.osszesen = sor.anyag + sor.munkadij;
        sor.egysegar = sor.mennyiseg > 0 ? sor.osszesen / sor.mennyiseg : 0;
    }

    private static String utazasKeplet(double osszOra, int letszam, double napiOra, int munkanap, int kiszallasok,
            double egyIranyKm, double kmPerOra, double egyFordulo, double utazasOra, double oradij, double dij) {
        return "Össz óra " + tizedes(osszOra, 2) + " / (" + letszam + " fő × " + rugalmas(napiOra)
                + " óra/nap) = " + munkanap + " munkanap, " + kiszallasok + " kiszállás. Egy forduló: "
                + rugalmas(egyIranyKm) + " km × 2 / " + rugalmas(kmPerOra) + " km/h = " + tizedes(egyFordulo, 2)
                + " óra. Utazás: " + kiszallasok + " × " + tizedes(egyFordulo, 2) + " óra × " + letszam
                + " fő × " + ft(oradij) + " Ft = " + tizedes(utazasOra, 2) + " óra = " + ft(dij)
                + " Ft, beépítve a munkadíjba.";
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

        Szorzo(double tenyleges, double szorzo, boolean egyedi) {
            this.tenyleges = tenyleges;
            this.szorzo = szorzo;
            this.egyedi = egyedi;
        }
    }
}
