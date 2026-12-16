package MunkaKezeles.gipszarajanlat;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * Vevői PDF/Excel tábla: azonos helyiségben az azonos megjelenő szövegű tételek
 * összevonása. A szerkesztő tábla és a belső kalkuláció sorait nem érinti.
 * <p>
 * Kulcs: helyiség + megjelenítendő név + egység + vállalt és kedvezményes egységárak.
 * Eltérő egységárnál nem von össze (nincs csendes átlag).
 */
public final class GipszVevoiOsszevon {

    private static final double AR_EPSZILON = 0.005;

    private GipszVevoiOsszevon() {
    }

    /** Vevői tábla megnevezés: marketing név, ha van; különben a rövid név. */
    public static String vevoiNev(GipszSorEredmeny sor) {
        if (sor == null) {
            return "";
        }
        if (sor.vevoiMegnevezes != null && !sor.vevoiMegnevezes.isBlank()) {
            return sor.vevoiMegnevezes.trim();
        }
        return sor.megnevezes == null ? "" : sor.megnevezes;
    }

    /**
     * Egy helyiség sorait összevonja: ugyanaz a megjelenő szöveg, egység és egységárak.
     * A sorrend az első előfordulás szerint marad.
     */
    public static List<GipszSorEredmeny> osszevonHelyisegenBelul(List<GipszSorEredmeny> sorok) {
        Map<String, GipszSorEredmeny> map = new LinkedHashMap<String, GipszSorEredmeny>();
        if (sorok == null) {
            return new ArrayList<GipszSorEredmeny>();
        }
        for (GipszSorEredmeny sor : sorok) {
            if (sor == null) {
                continue;
            }
            String kulcs = kulcs(sor);
            GipszSorEredmeny meglevo = map.get(kulcs);
            if (meglevo == null) {
                map.put(kulcs, masolat(sor));
            } else {
                meglevo.mennyiseg += sor.mennyiseg;
                meglevo.anyag += sor.anyag;
                meglevo.munkadij += sor.munkadij;
                meglevo.osszesen += sor.osszesen;
                meglevo.kedvezmenyesOsszesen += sor.kedvezmenyesOsszesen;
                meglevo.ora += sor.ora;
                meglevo.egysegar = meglevo.mennyiseg > 0 ? meglevo.osszesen / meglevo.mennyiseg : 0;
            }
        }
        return new ArrayList<GipszSorEredmeny>(map.values());
    }

    private static String kulcs(GipszSorEredmeny sor) {
        String hely = sor.helyiseg == null ? "" : sor.helyiseg.trim();
        String nev = vevoiNev(sor);
        String egyseg = sor.egyseg == null ? "" : sor.egyseg.trim();
        return hely + '\u0001'
                + nev + '\u0001'
                + egyseg.toLowerCase(Locale.ROOT) + '\u0001'
                + arKulcs(anyagEgyseg(sor)) + '\u0001'
                + arKulcs(munkaEgyseg(sor)) + '\u0001'
                + arKulcs(sor.kedvezmenyesAnyagEgyseg) + '\u0001'
                + arKulcs(sor.kedvezmenyesMunkaEgyseg);
    }

    private static String arKulcs(double ar) {
        return Long.toString(Math.round(ar / AR_EPSZILON));
    }

    static double anyagEgyseg(GipszSorEredmeny sor) {
        return sor == null || sor.mennyiseg == 0 ? 0 : sor.anyag / sor.mennyiseg;
    }

    static double munkaEgyseg(GipszSorEredmeny sor) {
        return sor == null || sor.mennyiseg == 0 ? 0 : sor.munkadij / sor.mennyiseg;
    }

    private static GipszSorEredmeny masolat(GipszSorEredmeny forras) {
        GipszSorEredmeny sor = new GipszSorEredmeny();
        sor.helyiseg = forras.helyiseg;
        sor.megnevezes = forras.megnevezes;
        sor.vevoiMegnevezes = forras.vevoiMegnevezes;
        sor.egyseg = forras.egyseg;
        sor.mennyiseg = forras.mennyiseg;
        sor.keziMennyiseg = forras.keziMennyiseg;
        sor.oraPerEgyseg = forras.oraPerEgyseg;
        sor.magassagM = forras.magassagM;
        sor.magassagSzorzo = forras.magassagSzorzo;
        sor.magassagEgyedi = forras.magassagEgyedi;
        sor.tavolsagM = forras.tavolsagM;
        sor.tavolsagSzorzo = forras.tavolsagSzorzo;
        sor.tavolsagEgyedi = forras.tavolsagEgyedi;
        sor.tavolsagIngyenesM = forras.tavolsagIngyenesM;
        sor.tavolsagTobbM = forras.tavolsagTobbM;
        sor.emelet = forras.emelet;
        sor.emeletSzorzo = forras.emeletSzorzo;
        sor.lift = forras.lift;
        sor.alakSzorzo = forras.alakSzorzo;
        sor.ora = forras.ora;
        sor.oradij = forras.oradij;
        sor.munkadijEgysegKezi = forras.munkadijEgysegKezi;
        sor.anyagEgysegKezi = forras.anyagEgysegKezi;
        sor.anyagEgysegVegleges = forras.anyagEgysegVegleges;
        sor.kedvezmenyesAnyagKezi = forras.kedvezmenyesAnyagKezi;
        sor.kedvezmenyesMunkadijKezi = forras.kedvezmenyesMunkadijKezi;
        sor.vallaltAnyagEgyseg = forras.vallaltAnyagEgyseg;
        sor.vallaltMunkaEgyseg = forras.vallaltMunkaEgyseg;
        sor.kedvezmenyesAnyagEgyseg = forras.kedvezmenyesAnyagEgyseg;
        sor.kedvezmenyesMunkaEgyseg = forras.kedvezmenyesMunkaEgyseg;
        sor.kedvezmenyesOsszesen = forras.kedvezmenyesOsszesen;
        sor.hulladekArany = forras.hulladekArany;
        sor.hulladekAMennyisegben = forras.hulladekAMennyisegben;
        sor.munkadij = forras.munkadij;
        sor.anyag = forras.anyag;
        sor.egysegar = forras.egysegar;
        sor.osszesen = forras.osszesen;
        sor.keplet = forras.keplet;
        return sor;
    }
}
