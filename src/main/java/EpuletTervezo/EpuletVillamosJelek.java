package EpuletTervezo;

import FoSzal.KezeloFelulet;
import RajzKezeles.FalNezetKontext;
import RajzKezeles.FalSzinkronJelolo;
import RajzKezeles.RajzElem;
import RajzKezeles.SzerelvenyOsztaly;
import RajzKezeles.SzerelvenyTaxonomia;
import RajzKezeles.TervRajz;
import RajzKezeles.Tervezo;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * A régi nyomvonaltervező jelei, csak olvasva. A rajz elemeit nem írja át.
 * A tárolt pont millimétere: képpont × {@code cmPerTaroltPixel} × 10.
 * Falnézetből is a rajzon lévő ikon jön, a kötődobozzal együtt.
 * Az osztály a rajzoló {@link SzerelvenyOsztaly} készlete: dugalj, kapcsoló
 * (a kapcsolócsalád is), lámpa, elosztó, kötődoboz. Az egyéb és az internet kimarad.
 */
public final class EpuletVillamosJelek {

    private EpuletVillamosJelek() {
    }

    public static String ures(double mmPerPixel) {
        double mm = Double.isFinite(mmPerPixel) && mmPerPixel > 0.0 ? mmPerPixel : 0.0;
        return "{\"mmPerPixel\":" + Double.toString(mm) + ",\"jelek\":[]}";
    }

    /** A nyitott rajz jelei. A régi réteget nem írja. Falnézetből a rajz ikonjai jönnek. */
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
        TervRajz rajz;
        try {
            rajz = tervezo.TervRajzLabel instanceof TervRajz terv ? terv : null;
        } catch (RuntimeException ex) {
            return ures(mm);
        }
        if (rajz == null) {
            return ures(mm);
        }
        try {
            if (tervezo.isFalNezetMod()) {
                return falNezetJson(tervezo, rajz, mm);
            }
            return alaprajzJson(rajz, mm);
        } catch (RuntimeException ex) {
            return ures(mm);
        }
    }

    /**
     * A rajzoló osztályneveiből készült lista. A teszt és a két nézet ugyanezt hívja.
     * Üres bemenet üres jeleket ad, a modellt nem növeli.
     */
    static String osztalyozottJson(double mmPerPixel, List<NyersIkon> ikonok) {
        List<Jel> jelek = new ArrayList<>();
        Set<String> latott = new LinkedHashSet<>();
        if (ikonok != null) {
            for (NyersIkon ikon : ikonok) {
                if (ikon == null || ikon.id == null || ikon.id.isBlank()) {
                    continue;
                }
                if (!Double.isFinite(ikon.x) || !Double.isFinite(ikon.y)) {
                    continue;
                }
                if (internet(ikon.nev, ikon.tipusNev) || internet(ikon.nev, ikon.ikonRef)) {
                    continue;
                }
                String kind = fajta(SzerelvenyTaxonomia.osztalyoz(ikon.nev, ikon.tipusNev, ikon.ikonRef));
                if (kind == null || !latott.add(ikon.id)) {
                    continue;
                }
                Double mount = doboz(kind) && ikon.mountMm != null && Double.isFinite(ikon.mountMm) && ikon.mountMm > 0.0
                        ? ikon.mountMm
                        : null;
                jelek.add(new Jel(ikon.id, kind, ikon.nev == null ? "" : ikon.nev, ikon.x, ikon.y, mount));
            }
        }
        return json(mmPerPixel, jelek);
    }

    private static String alaprajzJson(TervRajz rajz, double mm) {
        double oszto = rajz.Oszto > 0.0 ? rajz.Oszto : 1.0;
        List<NyersIkon> ikonok = new ArrayList<>();
        Set<String> latott = new LinkedHashSet<>();
        for (FalSzinkronJelolo jel : new ArrayList<>(rajz.falSzinkronJelolok)) {
            if (jel == null || !jel.megjelenit) {
                continue;
            }
            boolean ikon = jel.falNezetTipus == 4 || jel.falNezetTipus == 0
                    || (jel.iconRef != null && !jel.iconRef.isBlank());
            if (!ikon) {
                continue;
            }
            String cim = jel.cimke == null || jel.cimke.isBlank() ? jel.iconRef : jel.cimke;
            double x = jel.screenX / oszto;
            double y = jel.screenY / oszto;
            String id = jel.falNezetElemId > 0
                    ? "fal-" + jel.falNezetElemId
                    : "fal-xy-" + Math.round(x) + "-" + Math.round(y);
            if (!latott.add(id)) {
                continue;
            }
            Double mount = jel.magassagPadloCm > 0.0 ? jel.magassagPadloCm * 10.0 : null;
            ikonok.add(new NyersIkon(id, cim, jel.iconRef, jel.iconRef, x, y, mount));
            if (jel.falNezetElemId > 0) {
                latott.add("elem-" + jel.falNezetElemId);
            }
        }
        for (RajzElem elem : new ArrayList<>(rajz.Elemek)) {
            if (elem == null || elem.Tipus != 4 || Boolean.FALSE.equals(elem.Megjelenit)) {
                continue;
            }
            String id = elem.getId() > 0
                    ? "elem-" + elem.getId()
                    : "elem-xy-" + elem.EgyenesX1 + "-" + elem.EgyenesY1;
            if (!latott.add(id)) {
                continue;
            }
            ikonok.add(new NyersIkon(id, elem.nev, elem.Tipus_nev, elem.Tipus_nev, elem.EgyenesX1, elem.EgyenesY1, null));
        }
        return osztalyozottJson(mm, ikonok);
    }

    /**
     * Falnézet: ami ezen a rajzon ikon, az átjön. Ha a szülő alaprajz nyitva van,
     * a jel a szülő falra vetített pontján áll, a futó rajz cm/pixel skálájára átszámolva.
     */
    private static String falNezetJson(Tervezo tervezo, TervRajz rajz, double mm) {
        List<RajzElem> ikonok = new ArrayList<>();
        for (RajzElem elem : new ArrayList<>(rajz.Elemek)) {
            if (elem == null || elem.Tipus != 4 || Boolean.FALSE.equals(elem.Megjelenit)) {
                continue;
            }
            ikonok.add(elem);
        }
        TervRajz alapRajz = null;
        double alapMm = 0;
        try {
            FalNezetKontext ctx = tervezo.getFalNezetKontext();
            Tervezo alap = ctx == null ? null : tervezo.findNyitottTervezoRajzId(ctx.alaprajzRajzId());
            if (alap != null && alap.TervRajzLabel instanceof TervRajz terv) {
                alapRajz = terv;
                alapMm = EpuletHatter.mmPerPixel(alap.cmPerTaroltPixel());
            }
        } catch (RuntimeException ex) {
            alapRajz = null;
        }
        Map<Integer, FalSzinkronJelolo> vetulet = new LinkedHashMap<>();
        if (alapRajz != null) {
            for (FalSzinkronJelolo jel : new ArrayList<>(alapRajz.falSzinkronJelolok)) {
                if (jel == null || !jel.megjelenit || jel.falNezetElemId <= 0) {
                    continue;
                }
                vetulet.putIfAbsent(jel.falNezetElemId, jel);
            }
        }
        double oszto = alapRajz != null && alapRajz.Oszto > 0.0 ? alapRajz.Oszto : 1.0;
        List<NyersIkon> lista = new ArrayList<>();
        for (RajzElem elem : ikonok) {
            FalSzinkronJelolo jel = elem.getId() > 0 ? vetulet.get(elem.getId()) : null;
            double x = elem.EgyenesX1;
            double y = elem.EgyenesY1;
            Double mount = null;
            if (jel != null) {
                x = jel.screenX / oszto;
                y = jel.screenY / oszto;
                if (mm > 0.0 && alapMm > 0.0) {
                    x = x * alapMm / mm;
                    y = y * alapMm / mm;
                }
                if (jel.magassagPadloCm > 0.0) {
                    mount = jel.magassagPadloCm * 10.0;
                }
            }
            if (mount == null && mm > 0.0 && elem.EgyenesY1 > 0) {
                mount = elem.EgyenesY1 * mm;
            }
            String id = elem.getId() > 0
                    ? "fal-" + elem.getId()
                    : "fal-xy-" + elem.EgyenesX1 + "-" + elem.EgyenesY1;
            lista.add(new NyersIkon(
                    id,
                    elem.nev,
                    elem.Tipus_nev,
                    elem.Tipus_nev,
                    x,
                    y,
                    mount));
        }
        return osztalyozottJson(mm, lista);
    }

    private static boolean internet(String nev, String tipus) {
        String n = ((nev == null ? "" : nev) + " " + (tipus == null ? "" : tipus)).toLowerCase(java.util.Locale.ROOT);
        return n.contains("internet");
    }

    private static boolean doboz(String kind) {
        return "SZEKRENY".equals(kind) || "KOTODOBOZ".equals(kind);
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
            case KÖTŐDOBOZ -> "KOTODOBOZ";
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

    static final class NyersIkon {
        final String id;
        final String nev;
        final String tipusNev;
        final String ikonRef;
        final double x;
        final double y;
        final Double mountMm;

        NyersIkon(String id, String nev, String tipusNev, String ikonRef, double x, double y, Double mountMm) {
            this.id = id;
            this.nev = nev;
            this.tipusNev = tipusNev;
            this.ikonRef = ikonRef;
            this.x = x;
            this.y = y;
            this.mountMm = mountMm;
        }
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
