package EpuletTervezo;

import FoSzal.KezeloFelulet;
import RajzKezeles.FalSzinkronJelolo;
import RajzKezeles.RajzElem;
import RajzKezeles.SzerelvenyOsztaly;
import RajzKezeles.SzerelvenyTaxonomia;
import RajzKezeles.TervRajz;
import RajzKezeles.Tervezo;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

/**
 * A régi nyomvonaltervező jelei, csak olvasva. A rajz elemeit nem írja át,
 * és a falnézet saját centiméter-rendszerét nem keveri az alaprajz pixelébe.
 * A tárolt pont millimétere: képpont × {@code cmPerTaroltPixel} × 10.
 */
public final class EpuletVillamosJelek {

    private EpuletVillamosJelek() {
    }

    public static String ures(double mmPerPixel) {
        double mm = Double.isFinite(mmPerPixel) && mmPerPixel > 0.0 ? mmPerPixel : 0.0;
        return "{\"mmPerPixel\":" + Double.toString(mm) + ",\"jelek\":[]}";
    }

    /** A nyitott alaprajz jelei. Falnézetből üres lista, a régi réteg érintetlen. */
    public static String aNyitottRajzhoz(KezeloFelulet fo, int rajzId) {
        if (fo == null || rajzId <= 0) {
            return ures(0);
        }
        Tervezo tervezo = null;
        try {
            for (Tervezo jelolt : Tervezo.nyitottTervezok(fo)) {
                if (jelolt == null || jelolt.rajzAzonosito() != rajzId) {
                    continue;
                }
                if (tervezo == null || (tervezo.isFalNezetMod() && jelolt.isAlaprajzMod())) {
                    tervezo = jelolt;
                }
            }
        } catch (RuntimeException ex) {
            return ures(0);
        }
        return aTervezobol(tervezo);
    }

    public static String aTervezobol(Tervezo tervezo) {
        if (tervezo == null) {
            return ures(0);
        }
        double mm;
        try {
            mm = EpuletHatter.mmPerPixel(tervezo.cmPerTaroltPixel());
        } catch (RuntimeException ex) {
            mm = 0;
        }
        if (tervezo.isFalNezetMod()) {
            return ures(mm);
        }
        TervRajz rajz;
        try {
            rajz = tervezo.TervRajzLabel instanceof TervRajz terv ? terv : null;
        } catch (RuntimeException ex) {
            return ures(mm);
        }
        if (rajz == null) {
            return ures(mm);
        }
        double oszto = rajz.Oszto > 0.0 ? rajz.Oszto : 1.0;
        List<Jel> jelek = new ArrayList<>();
        Set<String> latott = new LinkedHashSet<>();
        List<FalSzinkronJelolo> jelolok;
        List<RajzElem> elemek;
        try {
            jelolok = new ArrayList<>(rajz.falSzinkronJelolok);
            elemek = new ArrayList<>(rajz.Elemek);
        } catch (RuntimeException ex) {
            return ures(mm);
        }
        for (FalSzinkronJelolo jel : jelolok) {
            if (jel == null || !jel.megjelenit) {
                continue;
            }
            boolean ikon = jel.falNezetTipus == 4 || jel.falNezetTipus == 0
                    || (jel.iconRef != null && !jel.iconRef.isBlank());
            if (!ikon) {
                continue;
            }
            String cim = jel.cimke == null || jel.cimke.isBlank() ? jel.iconRef : jel.cimke;
            if (internet(cim, jel.iconRef)) {
                continue;
            }
            String kind = fajta(SzerelvenyTaxonomia.osztalyoz(jel));
            if (kind == null) {
                continue;
            }
            double x = jel.screenX / oszto;
            double y = jel.screenY / oszto;
            String id = jel.falNezetElemId > 0
                    ? "fal-" + jel.falNezetElemId
                    : "fal-xy-" + Math.round(x) + "-" + Math.round(y);
            if (!latott.add(id)) {
                continue;
            }
            Double mount = jel.magassagPadloCm > 0.0 ? jel.magassagPadloCm * 10.0 : null;
            jelek.add(new Jel(id, kind, cim, x, y, mount));
            if (jel.falNezetElemId > 0) {
                latott.add("elem-" + jel.falNezetElemId);
            }
        }
        for (RajzElem elem : elemek) {
            if (elem == null || elem.Tipus != 4 || Boolean.FALSE.equals(elem.Megjelenit)) {
                continue;
            }
            if (internet(elem.nev, elem.Tipus_nev)) {
                continue;
            }
            String kind = fajta(SzerelvenyTaxonomia.osztalyoz(elem));
            if (kind == null) {
                continue;
            }
            String id = elem.getId() > 0
                    ? "elem-" + elem.getId()
                    : "elem-xy-" + elem.EgyenesX1 + "-" + elem.EgyenesY1;
            if (!latott.add(id)) {
                continue;
            }
            jelek.add(new Jel(id, kind, elem.nev == null ? "" : elem.nev, elem.EgyenesX1, elem.EgyenesY1, null));
        }
        return json(mm, jelek);
    }

    private static boolean internet(String nev, String tipus) {
        String n = ((nev == null ? "" : nev) + " " + (tipus == null ? "" : tipus)).toLowerCase(java.util.Locale.ROOT);
        return n.contains("internet");
    }

    static String fajta(SzerelvenyOsztaly osztaly) {
        if (osztaly == null) {
            return null;
        }
        return switch (osztaly) {
            case DUGALJ -> "DUGALJ";
            case KAPCSOLÓ -> "KAPCSZO";
            case LÁMPA -> "LAMPA";
            case ELÓSZTÓ -> "SZEKRENY";
            default -> null;
        };
    }

    private static String json(double mmPerPixel, List<Jel> jelek) {
        StringBuilder json = new StringBuilder();
        double mm = Double.isFinite(mmPerPixel) && mmPerPixel > 0.0 ? mmPerPixel : 0.0;
        json.append("{\"mmPerPixel\":").append(Double.toString(mm)).append(",\"jelek\":[");
        boolean elso = true;
        for (Jel jel : jelek) {
            if (!elso) {
                json.append(',');
            }
            elso = false;
            json.append("{\"id\":\"").append(szoveg(jel.id)).append('"');
            json.append(",\"kind\":\"").append(jel.kind).append('"');
            json.append(",\"nev\":\"").append(szoveg(jel.nev)).append('"');
            json.append(",\"x\":").append(Double.toString(jel.x));
            json.append(",\"y\":").append(Double.toString(jel.y));
            if (jel.mountMm != null && Double.isFinite(jel.mountMm)) {
                json.append(",\"mountMm\":").append(Double.toString(jel.mountMm));
            }
            json.append('}');
        }
        json.append("]}");
        return json.toString();
    }

    private static String szoveg(String ertek) {
        if (ertek == null) {
            return "";
        }
        return ertek
                .replace("\\", "\\\\")
                .replace("\"", "\\\"")
                .replace("\r", " ")
                .replace("\n", " ");
    }

    private static final class Jel {
        final String id;
        final String kind;
        final String nev;
        final double x;
        final double y;
        final Double mountMm;

        Jel(String id, String kind, String nev, double x, double y, Double mountMm) {
            this.id = id;
            this.kind = kind;
            this.nev = nev == null ? "" : nev;
            this.x = x;
            this.y = y;
            this.mountMm = mountMm;
        }
    }
}
