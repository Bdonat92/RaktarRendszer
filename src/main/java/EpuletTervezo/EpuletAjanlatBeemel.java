package EpuletTervezo;

import MunkaKezeles.gipszarajanlat.GipszArajanlat;
import MunkaKezeles.gipszarajanlat.GipszFelulet;
import MunkaKezeles.gipszarajanlat.GipszHelyiseg;
import MunkaKezeles.gipszarajanlat.GipszNorma;
import MunkaKezeles.gipszarajanlat.GipszNyilas;
import java.text.DecimalFormat;
import java.text.DecimalFormatSymbols;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * A szárazépítés m² sorok kézi mennyiséggel kerülnek az ajánlatra, falanként külön tétel.
 * A nyílászáró csak akkor lesz {@link GipszNyilas}, ha a szélesség és a magasság ismert:
 * a fal m² már nettó, a nyílás nem vonódik le még egyszer, mert a kézi mennyiség megvan.
 * A többi szakág csak az összesítőbe kerül.
 * A berendezés, a lépcső, a pillér, a falállapot, a falréteg és a konszignáció
 * akkor sem lesz {@link GipszFelulet} vagy {@link GipszNyilas}, ha az egység m²
 * vagy a soron van szélesség és magasság. A haszonkulcsot ez az osztály nem írja.
 * Az összesítő szövegéből az Új fal kimarad, ha nincs másik nem nulla állapot,
 * és a mennyisége a szárazépítés vagy a falazat m² összegével 0,01-en belül egyezik.
 * A gipszkarton tétel és a nyílás ilyenkor is megmarad.
 * A nulla kőműves, festés, burkolat, villamos és gépészet sor nem kerül az összesítőbe.
 */
public final class EpuletAjanlatBeemel {

    private static final String ALTALANOS = "Általános";

    private EpuletAjanlatBeemel() {
    }

    public static final class Osszegzes {
        public int szarazTetel;
        public double szarazM2;
        public int nyilasBeirva;
        public double nyilasDb;
        public double komuvesM2;
        public double festesM2;
        public double burkolatM2;
        public double villamosDb;
        public double gepeszetM;
        public final List<String> egyeb = new ArrayList<>();

        public String szoveg() {
            StringBuilder sb = new StringBuilder();
            sb.append("Szárazépítés: ").append(meret(szarazM2)).append(" m²");
            if (szarazTetel > 0) {
                sb.append(" bekerült az ajánlatba (").append(szarazTetel).append(" tétel).");
            } else {
                sb.append(".");
            }
            sb.append("\nNyílászáró: ").append(darab(nyilasDb)).append(" db");
            if (nyilasBeirva > 0) {
                sb.append(", ").append(nyilasBeirva).append(" nyílás mérettel rögzítve.");
            } else {
                sb.append(".");
            }
            StringBuilder generalt = new StringBuilder();
            if (komuvesM2 != 0) {
                generalt.append("\nKőműves: ").append(meret(komuvesM2)).append(" m²");
            }
            if (festesM2 != 0) {
                generalt.append("\nFestés: ").append(meret(festesM2)).append(" m²");
            }
            if (burkolatM2 != 0) {
                generalt.append("\nBurkolat: ").append(meret(burkolatM2)).append(" m²");
            }
            if (villamosDb != 0) {
                generalt.append("\nVillamos: ").append(darab(villamosDb)).append(" db");
            }
            if (gepeszetM != 0) {
                generalt.append("\nGépészet: ").append(meret(gepeszetM)).append(" m");
            }
            for (String sor : egyeb) {
                generalt.append("\n").append(sor);
            }
            if (generalt.length() > 0) {
                sb.append("\n\nGenerálkivitelezői összesítő (nem kerül a szárazépítő kalkulációba):");
                sb.append(generalt);
            }
            return sb.toString();
        }
    }

    public static Osszegzes beemel(GipszArajanlat ajanlat, List<EpuletMennyisegSor> sorok,
            List<GipszNorma> normak, double alapHulladek) {
        Osszegzes osszeg = new Osszegzes();
        if (ajanlat == null) {
            return osszeg;
        }
        if (ajanlat.helyisegek == null) {
            ajanlat.helyisegek = new ArrayList<>();
        }
        if (sorok == null) {
            return osszeg;
        }
        boolean ujFalKimarad = azonosUjFalKimarad(sorok);
        Map<String, GipszFelulet> szarazCel = new LinkedHashMap<>();
        Map<String, GipszFelulet> falSzerint = new LinkedHashMap<>();
        List<EpuletMennyisegSor> nyilasSorok = new ArrayList<>();
        for (EpuletMennyisegSor sor : sorok) {
            if (sor == null || !Double.isFinite(sor.quantity)) {
                continue;
            }
            String szak = EpuletMennyiseg.szakag(sor.discipline);
            String egyseg = EpuletMennyiseg.egyseg(sor.unit);
            if ("SZARAZEPITES".equals(szak) && "m2".equals(egyseg)) {
                GipszHelyiseg hely = helyiseg(ajanlat, sor.roomName);
                GipszFelulet felulet = felulet(hely, sor, normak, alapHulladek);
                hely.feluletek.add(felulet);
                osszeg.szarazTetel++;
                osszeg.szarazM2 += sor.quantity;
                szarazCel.putIfAbsent(kulcs(hely.nev), felulet);
                String fal = sor.falId == null ? "" : sor.falId.trim();
                if (!fal.isEmpty()) {
                    falSzerint.putIfAbsent(fal, felulet);
                }
            } else if ("NYILASZARO".equals(szak) && "db".equals(egyseg)) {
                osszeg.nyilasDb += sor.quantity;
                nyilasSorok.add(sor);
            } else if ("FALAZAT".equals(szak) && "m2".equals(egyseg)) {
                osszeg.komuvesM2 += sor.quantity;
            } else if ("FESTES".equals(szak) && "m2".equals(egyseg)) {
                osszeg.festesM2 += sor.quantity;
            } else if ("BURKOLAS".equals(szak) && "m2".equals(egyseg)) {
                osszeg.burkolatM2 += sor.quantity;
            } else if ("VILLAMOS".equals(szak) && "db".equals(egyseg)) {
                osszeg.villamosDb += sor.quantity;
            } else if ("GEPESZET".equals(szak) && "m".equals(egyseg)) {
                osszeg.gepeszetM += sor.quantity;
            } else if (!szak.isEmpty() && sor.quantity != 0) {
                if (ujFalKimarad && "FALALLAPOT".equals(szak) && "m2".equals(egyseg) && ujFalFelirat(sor)) {
                    continue;
                }
                osszeg.egyeb.add(osszesitoSor(szak, sor, egyseg));
            }
        }
        for (EpuletMennyisegSor sor : nyilasSorok) {
            if (sor.szelessegM == null || sor.magassagM == null || sor.szelessegM <= 0 || sor.magassagM <= 0) {
                continue;
            }
            GipszHelyiseg hely = helyiseg(ajanlat, sor.roomName);
            String fal = sor.falId == null ? "" : sor.falId.trim();
            GipszFelulet cel = fal.isEmpty() ? null : falSzerint.get(fal);
            if (cel == null) {
                cel = szarazCel.get(kulcs(hely.nev));
            }
            if (cel == null) {
                cel = hordozo(hely, alapHulladek);
                szarazCel.put(kulcs(hely.nev), cel);
            }
            if (cel.nyilasok == null) {
                cel.nyilasok = new ArrayList<>();
            }
            GipszNyilas nyilas = new GipszNyilas();
            String nev = sor.label == null ? "" : sor.label.trim();
            nyilas.nev = nev.isEmpty() ? "Nyílás" : rovid(nev);
            nyilas.szelessegM = sor.szelessegM;
            nyilas.magassagM = sor.magassagM;
            cel.nyilasok.add(nyilas);
            osszeg.nyilasBeirva++;
        }
        return osszeg;
    }

    private static GipszFelulet felulet(GipszHelyiseg hely, EpuletMennyisegSor sor,
            List<GipszNorma> normak, double alapHulladek) {
        GipszNorma norma = normaEszkoz(normak, sor.eszkozId);
        GipszFelulet felulet = new GipszFelulet();
        String nev = sor.label == null ? "" : sor.label.trim();
        if (nev.isEmpty() && norma != null && norma.nev != null && !norma.nev.isBlank()) {
            nev = norma.nev.trim();
        }
        if (nev.isEmpty()) {
            nev = "Szárazépítés";
        }
        felulet.nev = rovid(nev);
        felulet.mennyisegKezi = sor.quantity;
        felulet.hosszM = 0;
        felulet.magassagM = 0;
        felulet.alakSzorzo = 0;
        felulet.nyilasok = new ArrayList<>();
        if (norma != null) {
            felulet.normaId = norma.id;
            felulet.egyedi = false;
            felulet.hulladek = norma.hulladekSajat ? Math.max(0, norma.hulladek) : alapHulladek;
        } else {
            felulet.normaId = 0;
            felulet.egyedi = true;
            felulet.egyediEgyseg = "m2";
            felulet.egyediOra = 0;
            felulet.egyediAnyagAr = 0;
            felulet.hulladek = alapHulladek;
        }
        felulet.munkamagassagKezi = false;
        if (hely != null && !ALTALANOS.equalsIgnoreCase(hely.nev == null ? "" : hely.nev.trim()) && hely.belmagassagM > 0) {
            felulet.munkamagassagM = hely.belmagassagM;
        } else {
            felulet.munkamagassagM = null;
        }
        return felulet;
    }

    /** Nulla kézi m², hogy a nyílás ne vonódjon le egy méretből számolt felületből. */
    private static GipszFelulet hordozo(GipszHelyiseg hely, double alapHulladek) {
        GipszFelulet felulet = new GipszFelulet();
        felulet.nev = "Nyílások";
        felulet.egyedi = true;
        felulet.normaId = 0;
        felulet.egyediEgyseg = "m2";
        felulet.mennyisegKezi = 0d;
        felulet.hosszM = 0;
        felulet.magassagM = 0;
        felulet.alakSzorzo = 0;
        felulet.hulladek = alapHulladek;
        felulet.nyilasok = new ArrayList<>();
        if (hely.feluletek == null) {
            hely.feluletek = new ArrayList<>();
        }
        hely.feluletek.add(felulet);
        return felulet;
    }

    private static GipszNorma normaEszkoz(List<GipszNorma> normak, Integer eszkozId) {
        if (normak == null || eszkozId == null || eszkozId <= 0) {
            return null;
        }
        for (GipszNorma norma : normak) {
            if (norma != null && norma.eszkozId != null && norma.eszkozId.equals(eszkozId)) {
                return norma;
            }
        }
        return null;
    }

    private static GipszHelyiseg helyiseg(GipszArajanlat ajanlat, String nev) {
        String keres = nev == null || nev.isBlank() ? ALTALANOS : nev.trim();
        if (keres.length() > 255) {
            keres = keres.substring(0, 255).trim();
        }
        for (GipszHelyiseg hely : ajanlat.helyisegek) {
            if (hely != null && hely.nev != null && hely.nev.trim().equalsIgnoreCase(keres)) {
                if (hely.feluletek == null) {
                    hely.feluletek = new ArrayList<>();
                }
                return hely;
            }
        }
        GipszHelyiseg hely = new GipszHelyiseg();
        hely.nev = keres;
        boolean altalanos = ALTALANOS.equalsIgnoreCase(keres);
        hely.belmagassagM = altalanos ? 0 : 2.75;
        hely.hordasiTavolsagM = altalanos ? 0 : 15;
        hely.sorrend = ajanlat.helyisegek.size();
        hely.feluletek = new ArrayList<>();
        ajanlat.helyisegek.add(hely);
        return hely;
    }

    private static String kulcs(String nev) {
        return nev == null ? "" : nev.trim().toLowerCase(Locale.ROOT);
    }

    private static String rovid(String nev) {
        String tiszta = nev == null ? "" : nev.trim();
        return tiszta.length() > 255 ? tiszta.substring(0, 255).trim() : tiszta;
    }

    /**
     * Az összesítő ne írja ki kétszer ugyanazt a falterületet.
     * Egy nem nulla Új fal, másik állapot nélkül, akkor marad ki, ha a mennyisége
     * a szárazépítés vagy a falazat m² összegével 0,01-en belül egyezik.
     * Meglévő vagy bontandó fal mellett, és ha mindkét fal-m² megvan, a sor megmarad.
     */
    private static boolean azonosUjFalKimarad(List<EpuletMennyisegSor> sorok) {
        int ujDb = 0;
        double ujMenny = 0;
        boolean masAllapot = false;
        double szaraz = 0;
        double falazat = 0;
        for (EpuletMennyisegSor sor : sorok) {
            if (sor == null || !Double.isFinite(sor.quantity)) {
                continue;
            }
            String szak = EpuletMennyiseg.szakag(sor.discipline);
            String egyseg = EpuletMennyiseg.egyseg(sor.unit);
            if ("FALALLAPOT".equals(szak) && "m2".equals(egyseg)) {
                if (sor.quantity == 0) {
                    continue;
                }
                String nev = sor.label == null ? "" : sor.label.trim();
                if ("Új fal".equals(nev)) {
                    ujDb++;
                    ujMenny = sor.quantity;
                } else if ("Meglévő fal".equals(nev) || "Bontandó fal".equals(nev)) {
                    masAllapot = true;
                }
                continue;
            }
            if (!"m2".equals(egyseg) || sor.quantity == 0) {
                continue;
            }
            if ("SZARAZEPITES".equals(szak)) {
                szaraz += sor.quantity;
            } else if ("FALAZAT".equals(szak)) {
                falazat += sor.quantity;
            }
        }
        if (masAllapot || ujDb != 1) {
            return false;
        }
        boolean vanSzaraz = szaraz != 0;
        boolean vanFalazat = falazat != 0;
        if (vanSzaraz == vanFalazat) {
            return false;
        }
        double referencia = vanSzaraz ? szaraz : falazat;
        return Math.abs(ujMenny - referencia) <= 0.01 + 1e-9;
    }

    private static boolean ujFalFelirat(EpuletMennyisegSor sor) {
        return "Új fal".equals(sor.label == null ? "" : sor.label.trim());
    }

    /**
     * Generálkivitelezői sor. A címke és a megnevezés együtt látszik,
     * a mennyiség nem kerül a szárazépítő tételekhez.
     */
    private static String osszesitoSor(String szak, EpuletMennyisegSor sor, String egyseg) {
        String cimke = EpuletMennyiseg.szakagCimke(szak);
        String nev = sor.label == null ? "" : sor.label.trim();
        String menny = "db".equals(egyseg) ? darab(sor.quantity) : "m3".equals(egyseg) ? meret3(sor.quantity) : meret(sor.quantity);
        String mertek = switch (egyseg) {
            case "m2" -> "m²";
            case "m3" -> "m³";
            default -> egyseg;
        };
        if (nev.isEmpty()) {
            return cimke + ": " + menny + " " + mertek;
        }
        return cimke + ": " + nev + " " + menny + " " + mertek;
    }

    private static String meret(double ertek) {
        DecimalFormat df = new DecimalFormat("0.00", DecimalFormatSymbols.getInstance(new Locale("hu", "HU")));
        return df.format(ertek);
    }

    private static String meret3(double ertek) {
        DecimalFormat df = new DecimalFormat("0.000", DecimalFormatSymbols.getInstance(new Locale("hu", "HU")));
        return df.format(ertek);
    }

    private static String darab(double ertek) {
        if (Math.abs(ertek - Math.rint(ertek)) < 0.001) {
            return Long.toString(Math.round(ertek));
        }
        return meret(ertek);
    }
}
