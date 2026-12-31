package MunkaKezeles.gipszarajanlat;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * Munkakör-kijelölés a teljes projekt költségvetésén.
 * A fa: fájl/lap → fejezet → tétel. A gipszkarton javaslat csak szűrő.
 */
public final class GipszKoltsegvetesValaszto {

    public enum Tipus {
        GYOKER, FEJEZET, TETEL, SZAKASZ, OSSZESITO, URES
    }

    public static final class Csomopont {
        public final Tipus tipus;
        public final String cimke;
        public final GipszKoltsegvetesSor sor;
        public final List<Csomopont> gyerekek = new ArrayList<>();
        public boolean bejelolve;

        Csomopont(Tipus tipus, String cimke, GipszKoltsegvetesSor sor) {
            this.tipus = tipus;
            this.cimke = cimke == null ? "" : cimke;
            this.sor = sor;
        }

        public boolean valaszthato() {
            if (tipus == Tipus.TETEL) {
                return sor != null && sor.valaszthato();
            }
            return tipus == Tipus.GYOKER || tipus == Tipus.FEJEZET;
        }
    }

    private GipszKoltsegvetesValaszto() {
    }

    public static Csomopont fa(GipszKoltsegvetesOlvaso.ValasztasiLap lap) {
        String fajl = lap == null ? "" : lap.fajlNev;
        String lapNev = lap == null ? "" : lap.lapNev;
        String gyokerCim = fajl.isBlank() ? lapNev : (lapNev.isBlank() ? fajl : fajl + " / " + lapNev);
        Csomopont gyoker = new Csomopont(Tipus.GYOKER, gyokerCim, null);
        if (lap == null || lap.sorok == null) {
            return gyoker;
        }
        Map<String, Csomopont> fejezetek = new LinkedHashMap<>();
        Csomopont aktualis = null;
        for (GipszKoltsegvetesSor sor : lap.sorok) {
            if (sor == null) {
                continue;
            }
            if (sor.szakasz) {
                String nev = fejezetNev(sor);
                aktualis = fejezetek.computeIfAbsent(nev, k -> {
                    Csomopont f = new Csomopont(Tipus.FEJEZET, k, sor);
                    gyoker.gyerekek.add(f);
                    return f;
                });
                continue;
            }
            String fejezet = fejezetNev(sor);
            if (!fejezet.isEmpty()) {
                aktualis = fejezetek.computeIfAbsent(fejezet, k -> {
                    Csomopont f = new Csomopont(Tipus.FEJEZET, k, null);
                    gyoker.gyerekek.add(f);
                    return f;
                });
            } else if (aktualis == null) {
                aktualis = fejezetek.computeIfAbsent("Tételek", k -> {
                    Csomopont f = new Csomopont(Tipus.FEJEZET, k, null);
                    gyoker.gyerekek.add(f);
                    return f;
                });
            }
            aktualis.gyerekek.add(level(sor));
        }
        return gyoker;
    }

    public static void fejezetBejelol(Csomopont csomopont, boolean be) {
        if (csomopont == null) {
            return;
        }
        if (csomopont.tipus == Tipus.TETEL && csomopont.sor != null && csomopont.sor.valaszthato()) {
            csomopont.bejelolve = be;
            csomopont.sor.kivalasztva = be;
            return;
        }
        if (csomopont.tipus == Tipus.OSSZESITO || csomopont.tipus == Tipus.URES || csomopont.tipus == Tipus.SZAKASZ) {
            csomopont.bejelolve = false;
            if (csomopont.sor != null) {
                csomopont.sor.kivalasztva = false;
            }
            return;
        }
        csomopont.bejelolve = be;
        for (Csomopont gyerek : csomopont.gyerekek) {
            fejezetBejelol(gyerek, be);
        }
        frissitSzulo(csomopont);
    }

    public static void tetelBejelol(Csomopont gyoker, GipszKoltsegvetesSor sor, boolean be) {
        Csomopont talalat = keres(gyoker, sor);
        if (talalat == null || talalat.sor == null || !talalat.sor.valaszthato()) {
            return;
        }
        talalat.bejelolve = be;
        talalat.sor.kivalasztva = be;
        frissitSzuloket(gyoker);
    }

    public static void mindenTetel(Csomopont gyoker, boolean be) {
        fejezetBejelol(gyoker, be);
    }

    public static List<GipszKoltsegvetesSor> kivalasztottTetelek(Csomopont gyoker) {
        List<GipszKoltsegvetesSor> lista = new ArrayList<>();
        gyujtKivalasztott(gyoker, lista);
        return lista;
    }

    public static List<GipszKoltsegvetesSor> kivalasztottTetelek(List<GipszKoltsegvetesSor> sorok) {
        List<GipszKoltsegvetesSor> lista = new ArrayList<>();
        if (sorok == null) {
            return lista;
        }
        for (GipszKoltsegvetesSor sor : sorok) {
            if (sor != null && sor.kivalasztva && sor.tetel()) {
                lista.add(sor);
            }
        }
        return lista;
    }

    public static int tetelDb(Csomopont gyoker) {
        return szamol(gyoker, false);
    }

    public static int kivalasztottDb(Csomopont gyoker) {
        return szamol(gyoker, true);
    }

    /**
     * 0 = üres, 1 = részben kijelölt fejezet, 2 = teljesen kijelölt.
     * −1, ha a sor nem jelölhető.
     */
    public static int jelAllapot(Csomopont csomopont) {
        if (csomopont == null || !csomopont.valaszthato()) {
            return -1;
        }
        if (csomopont.tipus == Tipus.TETEL) {
            return csomopont.sor != null && csomopont.sor.kivalasztva ? 2 : 0;
        }
        int db = tetelDb(csomopont);
        int ki = kivalasztottDb(csomopont);
        if (db <= 0) {
            return csomopont.bejelolve ? 2 : 0;
        }
        if (ki <= 0) {
            return 0;
        }
        return ki == db ? 2 : 1;
    }

    public static boolean gipszJellegu(GipszKoltsegvetesSor sor) {
        if (sor == null || !sor.tetel()) {
            return false;
        }
        String kulcs = GipszKoltsegvetesIlleszto.fejlecKulcs(
                (sor.eredeti == null ? "" : sor.eredeti) + " " + (sor.fejezet == null ? "" : sor.fejezet));
        if (kulcs.isEmpty()) {
            return false;
        }
        return kulcs.contains("gipsz") || kulcs.contains("karton") || kulcs.contains("szarazepit")
                || kulcs.contains("valaszfal") || kulcs.contains("almennyezet") || kulcs.contains("elotet")
                || kulcs.contains("dobozolas") || kulcs.contains("tetoter")
                || kulcs.matches(".*\\b(cw|uw|cd|ud|ua)\\s*\\d{2,3}\\b.*")
                || kulcs.contains("cw ") || kulcs.contains("uw ") || kulcs.contains("cd ")
                || kulcs.contains("ud ") || kulcs.contains("ua ");
    }

    public static boolean latszik(Csomopont csomopont, String keres, boolean csakKivalasztott, boolean csakGipsz) {
        if (csomopont == null) {
            return false;
        }
        if (csomopont.tipus == Tipus.GYOKER || csomopont.tipus == Tipus.FEJEZET) {
            for (Csomopont gyerek : csomopont.gyerekek) {
                if (latszik(gyerek, keres, csakKivalasztott, csakGipsz)) {
                    return true;
                }
            }
            return keres == null || keres.isBlank();
        }
        GipszKoltsegvetesSor sor = csomopont.sor;
        if (csakKivalasztott && (sor == null || !sor.kivalasztva)) {
            return false;
        }
        if (csakGipsz && csomopont.tipus == Tipus.TETEL && !gipszJellegu(sor)) {
            return false;
        }
        if (keres == null || keres.isBlank()) {
            return true;
        }
        String q = keres.toLowerCase(new Locale("hu", "HU"));
        String szoveg = ((csomopont.cimke == null ? "" : csomopont.cimke) + " "
                + (sor == null || sor.eredeti == null ? "" : sor.eredeti) + " "
                + (sor == null || sor.tetelszam == null ? "" : sor.tetelszam) + " "
                + (sor == null || sor.fejezet == null ? "" : sor.fejezet))
                .toLowerCase(new Locale("hu", "HU"));
        return szoveg.contains(q);
    }

    public static String tetelCimke(GipszKoltsegvetesSor sor) {
        if (sor == null) {
            return "";
        }
        StringBuilder sb = new StringBuilder();
        if (sor.tetelszam != null && !sor.tetelszam.isBlank()) {
            sb.append(sor.tetelszam.trim()).append(' ');
        }
        sb.append(sor.eredeti == null ? "" : sor.eredeti.trim());
        if (sor.tetel()) {
            sb.append("    ").append(GipszArajanlatAblak.szam(sor.mennyiseg));
            if (sor.egyseg != null && !sor.egyseg.isBlank()) {
                sb.append(' ').append(sor.egyseg.trim());
            }
            if (sor.mennyiseg == 0d) {
                sb.append("  [0 mennyiség]");
            }
            String ar = arFelirat(sor);
            if (!ar.isEmpty()) {
                sb.append("  ").append(ar);
            }
        } else if (sor.osszesito) {
            sb.append("  [összesítő]");
        } else if (sor.ures) {
            sb.append(sb.length() == 0 ? "(üres sor)" : "  [üres]");
        } else if (sor.szakasz) {
            sb.append("  [fejezet]");
        }
        return sb.toString().trim();
    }

    public static String arFelirat(GipszKoltsegvetesSor sor) {
        if (sor == null) {
            return "";
        }
        if (sor.meglevoAnyagEgysegar != null || sor.meglevoDijEgysegar != null) {
            StringBuilder sb = new StringBuilder();
            if (sor.meglevoAnyagEgysegar != null) {
                sb.append("anyag ").append(GipszArajanlatAblak.szam(sor.meglevoAnyagEgysegar));
            }
            if (sor.meglevoDijEgysegar != null) {
                if (sb.length() > 0) {
                    sb.append(", ");
                }
                sb.append("díj ").append(GipszArajanlatAblak.szam(sor.meglevoDijEgysegar));
            }
            return sb.toString();
        }
        if (sor.meglevoEgysegar != null) {
            return "egységár " + GipszArajanlatAblak.szam(sor.meglevoEgysegar);
        }
        return "";
    }

    public static void frissitSzuloket(Csomopont gyoker) {
        if (gyoker == null) {
            return;
        }
        for (Csomopont gyerek : gyoker.gyerekek) {
            frissitSzuloket(gyerek);
        }
        frissitSzulo(gyoker);
    }

    private static void frissitSzulo(Csomopont csomopont) {
        if (csomopont == null || csomopont.tipus == Tipus.TETEL) {
            return;
        }
        boolean vanValaszthato = false;
        boolean mind = true;
        for (Csomopont gyerek : csomopont.gyerekek) {
            if (gyerek.tipus == Tipus.TETEL && gyerek.sor != null && gyerek.sor.valaszthato()) {
                vanValaszthato = true;
                if (!gyerek.sor.kivalasztva) {
                    mind = false;
                }
            } else if (gyerek.tipus == Tipus.FEJEZET || gyerek.tipus == Tipus.GYOKER) {
                vanValaszthato = true;
                if (!gyerek.bejelolve) {
                    mind = false;
                }
            }
        }
        csomopont.bejelolve = vanValaszthato && mind;
    }

    private static Csomopont level(GipszKoltsegvetesSor sor) {
        Tipus tipus = Tipus.TETEL;
        if (sor.ures) {
            tipus = Tipus.URES;
        } else if (sor.osszesito) {
            tipus = Tipus.OSSZESITO;
        } else if (sor.szakasz) {
            tipus = Tipus.SZAKASZ;
        }
        Csomopont cs = new Csomopont(tipus, tetelCimke(sor), sor);
        cs.bejelolve = sor.kivalasztva && sor.valaszthato();
        return cs;
    }

    private static String fejezetNev(GipszKoltsegvetesSor sor) {
        if (sor == null) {
            return "";
        }
        if (sor.fejezet != null && !sor.fejezet.isBlank()) {
            return sor.fejezet.trim();
        }
        if (sor.szakasz && sor.eredeti != null && !sor.eredeti.isBlank()) {
            return sor.eredeti.trim();
        }
        return "";
    }

    private static Csomopont keres(Csomopont csomopont, GipszKoltsegvetesSor sor) {
        if (csomopont == null || sor == null) {
            return null;
        }
        if (csomopont.sor == sor) {
            return csomopont;
        }
        for (Csomopont gyerek : csomopont.gyerekek) {
            Csomopont talalat = keres(gyerek, sor);
            if (talalat != null) {
                return talalat;
            }
        }
        return null;
    }

    private static void gyujtKivalasztott(Csomopont csomopont, List<GipszKoltsegvetesSor> lista) {
        if (csomopont == null) {
            return;
        }
        if (csomopont.tipus == Tipus.TETEL && csomopont.sor != null
                && csomopont.sor.kivalasztva && csomopont.sor.tetel()) {
            lista.add(csomopont.sor);
        }
        for (Csomopont gyerek : csomopont.gyerekek) {
            gyujtKivalasztott(gyerek, lista);
        }
    }

    private static int szamol(Csomopont csomopont, boolean csakKivalasztott) {
        if (csomopont == null) {
            return 0;
        }
        int db = 0;
        if (csomopont.tipus == Tipus.TETEL && csomopont.sor != null && csomopont.sor.tetel()) {
            if (!csakKivalasztott || csomopont.sor.kivalasztva) {
                db++;
            }
        }
        for (Csomopont gyerek : csomopont.gyerekek) {
            db += szamol(gyerek, csakKivalasztott);
        }
        return db;
    }
}
