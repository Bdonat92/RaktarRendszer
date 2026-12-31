package MunkaKezeles.gipszarajanlat;

import java.util.ArrayList;

/**
 * Beemelés után a sor normájának cseréje.
 * A mennyiség, a forrássor és a kiírás szerinti megnevezés megmarad.
 * A régi norma szerinti kézi árak törlődnek, hogy az új norma számoljon.
 */
public final class GipszNormaCsere {

    private GipszNormaCsere() {
    }

    /**
     * A felületet a kiválasztott normára állítja.
     * Hamis, ha nincs változás, vagy a norma hiányzik.
     */
    public static boolean normara(GipszFelulet felulet, GipszNorma regi, GipszNorma uj, double alapHulladek) {
        if (felulet == null || uj == null || uj.id <= 0) {
            return false;
        }
        if (!felulet.egyedi && felulet.normaId == uj.id) {
            return false;
        }
        String regiNev = regi == null || regi.nev == null ? "" : regi.nev.trim();
        String jelenlegi = felulet.nev == null ? "" : felulet.nev.trim();
        String kiiras = felulet.eredetiSzoveg == null ? "" : felulet.eredetiSzoveg.trim();
        boolean nevCsere = jelenlegi.isEmpty()
                || jelenlegi.equals(regiNev)
                || (!kiiras.isEmpty() && jelenlegi.equals(kiiras));

        felulet.normaId = uj.id;
        felulet.egyedi = false;
        if (nevCsere) {
            felulet.nev = uj.nev == null ? "" : uj.nev;
        }
        hulladekHaAlap(felulet, regi, uj, alapHulladek);
        arTorles(felulet);
        felulet.egyediOra = 0;
        felulet.egyediAnyagAr = 0;
        felulet.egyediAnyagTetelek = new ArrayList<>();
        return true;
    }

    /**
     * A sort egyedi tételre állítja, a kiírás szerinti megnevezéssel, ha az megvan.
     * A mennyiség és a forrásazonosság megmarad.
     */
    public static boolean egyedire(GipszFelulet felulet, GipszNorma regi) {
        if (felulet == null) {
            return false;
        }
        if (felulet.egyedi && felulet.normaId <= 0) {
            return false;
        }
        String kiiras = felulet.eredetiSzoveg == null ? "" : felulet.eredetiSzoveg.trim();
        String regiNev = regi == null || regi.nev == null ? "" : regi.nev.trim();
        String jelenlegi = felulet.nev == null ? "" : felulet.nev.trim();
        felulet.egyedi = true;
        felulet.normaId = 0;
        if (!kiiras.isEmpty() && (jelenlegi.isEmpty() || jelenlegi.equals(regiNev))) {
            felulet.nev = kiiras;
        }
        String egyseg = GipszKoltsegvetesIlleszto.egysegKod(felulet.eredetiEgyseg);
        if (egyseg.isEmpty() && regi != null) {
            egyseg = GipszKoltsegvetesIlleszto.egysegKod(regi.egyseg);
        }
        if (!egyseg.isEmpty()) {
            felulet.egyediEgyseg = egyseg;
        }
        arTorles(felulet);
        return true;
    }

    private static void hulladekHaAlap(GipszFelulet felulet, GipszNorma regi, GipszNorma uj, double alapHulladek) {
        double regiHulladek = regi != null && regi.hulladekSajat
                ? Math.max(0, regi.hulladek)
                : Math.max(0, alapHulladek);
        if (Math.abs(felulet.hulladek - regiHulladek) > 1e-9) {
            return;
        }
        felulet.hulladek = uj.hulladekSajat ? Math.max(0, uj.hulladek) : Math.max(0, alapHulladek);
    }

    private static void arTorles(GipszFelulet felulet) {
        felulet.munkadijEgysegKezi = null;
        felulet.anyagEgysegKezi = null;
        felulet.anyagEgysegVegleges = false;
        felulet.kedvezmenyesAnyagKezi = null;
        felulet.kedvezmenyesMunkadijKezi = null;
    }
}
