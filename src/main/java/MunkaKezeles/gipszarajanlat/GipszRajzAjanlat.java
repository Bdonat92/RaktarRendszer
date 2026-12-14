package MunkaKezeles.gipszarajanlat;

import FoSzal.Funkciok;
import FoSzal.Mysql;
import MunkaKezeles.RajzKoltsegvetesService;
import MunkaKezeles.RajzKoltsegvetesService.AnyagCache;
import MunkaKezeles.RajzKoltsegvetesService.ElemMennyiseg;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * A nyitott rajz mappáiból helyiséget, az eszközeiből ajánlati tételt készít.
 * A mennyiség a rajz típusából jön, és kézi nettóként kerül a tételre.
 */
final class GipszRajzAjanlat {

    private GipszRajzAjanlat() {
    }

    static GipszArajanlat keszit(Mysql mysql, List<GipszNorma> normak, String munkaId, String rajzId,
            double marany, double szerkesztoBelmagassagCm) {
        GipszArajanlat ajanlat = new GipszArajanlat();
        ajanlat.id = 0;
        ajanlat.tipus = "Árajánlat";
        ajanlat.datum = java.sql.Date.valueOf(java.time.LocalDate.now());
        ajanlat.letszam = 0;
        int munka = Funkciok.SzovegSzamma(munkaId);
        ajanlat.munkaid = munka > 0 ? munka : null;
        int rajzSzam = Funkciok.SzovegSzamma(rajzId);
        ajanlat.forrasRajzId = rajzSzam > 0 ? rajzSzam : null;
        String rajzNev = fajlNev(mysql, rajzId);
        String munkaNev = munka > 0 && mysql != null ? mysql.Leker("munkak", "munkanev", "WHERE id='" + munka + "'") : "";
        ajanlat.nev = ajanlatNev(rajzNev, munkaNev);

        List<Map<String, Object>> elemek = elemek(mysql, rajzId);
        Map<Integer, Map<String, Object>> szerintId = new LinkedHashMap<>();
        List<Map<String, Object>> mappak = new ArrayList<>();
        for (Map<String, Object> elem : elemek) {
            int id = id(elem);
            if (id > 0) {
                szerintId.put(id, elem);
            }
            if (tipus(elem) == 0 && !hatter(elem)) {
                mappak.add(elem);
            }
        }
        Map<Integer, GipszNorma> normaEszkoz = new LinkedHashMap<>();
        if (normak != null) {
            for (GipszNorma norma : normak) {
                if (norma != null && norma.eszkozId != null && norma.eszkozId > 0) {
                    normaEszkoz.putIfAbsent(norma.eszkozId, norma);
                }
            }
        }
        AnyagCache cache = mysql == null ? null : RajzKoltsegvetesService.betoltAnyagCache(mysql);
        Map<Integer, GipszHelyiseg> helyisegek = new LinkedHashMap<>();
        Map<Integer, Double> magassagCm = new LinkedHashMap<>();
        for (Map<String, Object> mappa : mappak) {
            GipszHelyiseg helyiseg = helyiseg(nev(mappa));
            helyisegek.put(id(mappa), helyiseg);
        }
        GipszHelyiseg kivul = null;
        Map<String, GipszFelulet> tetelek = new LinkedHashMap<>();
        boolean egyedi = false;
        for (Map<String, Object> elem : elemek) {
            if (!RajzKoltsegvetesService.koltsegvetesEszkozElem(elem)) {
                continue;
            }
            int mappaId = legkozelebbiMappa(elem, szerintId);
            if (mappaId < 0) {
                continue;
            }
            double cm = belmagassagCm(elem);
            if (cm > 0) {
                magassagCm.put(mappaId, cm);
            }
            GipszHelyiseg helyiseg = helyisegek.get(mappaId);
            if (helyiseg == null) {
                if (kivul == null) {
                    kivul = helyiseg(GipszArajanlatAblak.ALTALANOS);
                }
                helyiseg = kivul;
            }
            String eszkozNev = eszkozNev(elem, cache);
            if (eszkozNev.isEmpty()) {
                eszkozNev = nev(elem);
            }
            String kulcs = mappaId + "\0" + eszkozNev;
            double menny = mennyiseg(elem, marany);
            String egyseg = egyseg(elem);
            GipszFelulet meglevo = tetelek.get(kulcs);
            if (meglevo != null) {
                meglevo.mennyisegKezi = (meglevo.mennyisegKezi == null ? 0 : meglevo.mennyisegKezi) + menny;
                continue;
            }
            GipszFelulet felulet = new GipszFelulet();
            felulet.nev = eszkozNev.isEmpty() ? "Eszköz" : eszkozNev;
            felulet.mennyisegKezi = menny;
            GipszNorma norma = norma(cache, normaEszkoz, eszkozNev);
            if (norma != null) {
                felulet.normaId = norma.id;
                felulet.egyedi = false;
            } else {
                felulet.normaId = 0;
                felulet.egyedi = true;
                felulet.egyediEgyseg = egyseg;
                felulet.egyediOra = 0;
                felulet.egyediAnyagAr = 0;
                egyedi = true;
            }
            helyiseg.feluletek.add(felulet);
            tetelek.put(kulcs, felulet);
        }
        if (kivul != null) {
            helyisegek.put(0, kivul);
        }
        for (Map.Entry<Integer, GipszHelyiseg> be : helyisegek.entrySet()) {
            double cm = magassagCm.getOrDefault(be.getKey(), 0.0);
            if (cm <= 0) {
                cm = szerkesztoBelmagassagCm;
            }
            be.getValue().belmagassagM = meter(cm);
            ajanlat.helyisegek.add(be.getValue());
        }
        if (egyedi) {
            ajanlat.megjegyzes = "Az egyedi tétel a rajz eszköze norma nélkül: a neve, az egysége és a mennyisége a rajzról jön. "
                    + "Az anyagárat a számítás nem az eszköz szükséges anyaglistájából veszi. "
                    + "A normához kötött tétel anyaga az eszköz anyagjegyzéke.";
        }
        return ajanlat;
    }

    private static List<Map<String, Object>> elemek(Mysql mysql, String rajzId) {
        if (mysql == null || rajzId == null || rajzId.isBlank()) {
            return List.of();
        }
        String id = rajzId.replace("'", "");
        List<Map<String, Object>> lista = mysql.lekerAdatok(
                "rajzelem",
                List.of("id", "nev", "ertek", "tipus", "x1", "y1", "x2", "y2", "mappa", "belmagassag"),
                "WHERE rajzid='" + id + "' ORDER BY id");
        return lista == null ? List.of() : lista;
    }

    private static int legkozelebbiMappa(Map<String, Object> elem, Map<Integer, Map<String, Object>> szerintId) {
        int mappa = idMezo(elem, "mappa");
        int vedo = 0;
        while (mappa > 0 && vedo++ < 30) {
            Map<String, Object> szulo = szerintId.get(mappa);
            if (szulo == null) {
                return 0;
            }
            if (hatter(szulo)) {
                return -1;
            }
            if (tipus(szulo) == 0) {
                return mappa;
            }
            mappa = idMezo(szulo, "mappa");
        }
        return 0;
    }

    private static GipszNorma norma(AnyagCache cache, Map<Integer, GipszNorma> normaEszkoz, String eszkozNev) {
        if (cache == null || eszkozNev == null || eszkozNev.isBlank()) {
            return null;
        }
        int eszkozId = Funkciok.SzovegSzamma(cache.eszkozId(eszkozNev));
        if (eszkozId <= 0) {
            return null;
        }
        return normaEszkoz.get(eszkozId);
    }

    private static String eszkozNev(Map<String, Object> elem, AnyagCache cache) {
        if (cache == null) {
            return nev(elem);
        }
        String feloldott = cache.eszkozNevFelold(elem);
        if (feloldott != null && !feloldott.isBlank() && !cache.eszkozId(feloldott).isEmpty()) {
            return feloldott.trim();
        }
        String nev = nev(elem);
        if (!nev.isEmpty() && !cache.eszkozId(nev).isEmpty()) {
            return nev;
        }
        String ertek = elem.get("ertek") == null ? "" : String.valueOf(elem.get("ertek")).trim();
        if (!ertek.isEmpty() && !cache.eszkozId(ertek).isEmpty()) {
            return ertek;
        }
        return feloldott == null || feloldott.isBlank() ? nev : feloldott.trim();
    }

    /**
     * {@code marany} = cm / tárolt pixel. A vonalhossz ezért cm, az ajánlat fm-je méter.
     * A felület (típus 1 és 3) a közös számításban már m².
     */
    private static double mennyiseg(Map<String, Object> elem, double marany) {
        ElemMennyiseg em = RajzKoltsegvetesService.szamolMennyiseg(elem, marany);
        int tipus = tipus(elem);
        if (tipus == 2) {
            return em.mennyiseg / 100.0;
        }
        if (tipus == 4) {
            return em.mennyiseg > 0 ? em.mennyiseg : 1;
        }
        return em.mennyiseg;
    }

    private static String egyseg(Map<String, Object> elem) {
        int tipus = tipus(elem);
        if (tipus == 2) {
            return "fm";
        }
        if (tipus == 4) {
            return "db";
        }
        return "m2";
    }

    private static GipszHelyiseg helyiseg(String nev) {
        GipszHelyiseg helyiseg = new GipszHelyiseg();
        helyiseg.nev = nev == null || nev.isBlank() ? "Helyiség" : nev.trim();
        return helyiseg;
    }

    private static String ajanlatNev(String rajzNev, String munkaNev) {
        if (rajzNev != null && !rajzNev.isBlank()) {
            return rajzNev.trim();
        }
        if (munkaNev != null && !munkaNev.isBlank()) {
            return munkaNev.trim();
        }
        return "Rajz ajánlat";
    }

    private static String fajlNev(Mysql mysql, String rajzId) {
        if (mysql == null || rajzId == null || rajzId.isBlank()) {
            return "";
        }
        String nev = mysql.Leker("rajzok", "fajl_nev", "WHERE id='" + rajzId.replace("'", "") + "'");
        if (nev == null) {
            return "";
        }
        nev = nev.trim();
        int pont = nev.lastIndexOf('.');
        if (pont > 0) {
            nev = nev.substring(0, pont);
        }
        return nev;
    }

    private static boolean hatter(Map<String, Object> elem) {
        return "Háttérkép".equalsIgnoreCase(nev(elem));
    }

    private static double belmagassagCm(Map<String, Object> elem) {
        if (elem.get("belmagassag") == null) {
            return 0;
        }
        return Funkciok.SzovegDoublera(String.valueOf(elem.get("belmagassag")));
    }

    private static double meter(double cm) {
        if (cm <= 0) {
            return 0;
        }
        if (cm > 20) {
            return cm / 100.0;
        }
        return cm;
    }

    private static int tipus(Map<String, Object> elem) {
        return elem.get("tipus") == null ? 0 : Funkciok.SzovegSzamma(String.valueOf(elem.get("tipus")));
    }

    private static int id(Map<String, Object> elem) {
        return idMezo(elem, "id");
    }

    private static int idMezo(Map<String, Object> elem, String mezo) {
        return elem.get(mezo) == null ? 0 : Funkciok.SzovegSzamma(String.valueOf(elem.get(mezo)));
    }

    private static String nev(Map<String, Object> elem) {
        if (elem.get("nev") == null) {
            return "";
        }
        String nev = String.valueOf(elem.get("nev")).trim();
        return "null".equalsIgnoreCase(nev) ? "" : nev;
    }
}
