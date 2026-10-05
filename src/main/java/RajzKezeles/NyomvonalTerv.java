package RajzKezeles;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Consumer;

public final class NyomvonalTerv {
    public final List<Helyiseg> helyisegek = new ArrayList<>();
    public final List<NyomvonalCsomopont> osszesCsomopont = new ArrayList<>();
    public final List<NyomvonalCsoport> csoportok = new ArrayList<>();
    public final List<NyomvonalSzakasz> geometria = new ArrayList<>();
    public FalMentiGraf graf;
    public NyomvonalRoutingProfil profil = NyomvonalRoutingProfil.csaladiHaz();
    public NyomvonalSzabalyRendszer szabalyRendszer = NyomvonalSzabalyRendszer.alapertelmezett();
    public final List<NyomvonalAtjaro> atjarok = new ArrayList<>();
    public NyomvonalRoutingVilag routingVilag;
    /** Fában kijelölt csoport: csak ezt rajzoljuk az előnézeten (null = mind). */
    public NyomvonalCsoport kivalasztottCsoport;
    public NyomvonalEl kivalasztottEl;
    /** Varázsló listájában kijelölt szerelvény — a rajzon kiemeljük. */
    public NyomvonalCsomopont kivalasztottCsomopont;
    /** Varázsló: melyik helyiséget nézzük (0 = mind / haladó nézet). */
    public int aktivHelyisegId;
    /** Helyiségek, amelyekre már jóváhagytuk a nyomvonalat. */
    public final java.util.Set<Integer> keszHelyisegek = new java.util.HashSet<>();
    /** true = lakásszintű tápkötés lépés (összes szoba után). */
    public boolean tapVarazsloLepes;

    /** false: csak a helyiség belső kötései; true: kötődoboz→lakáselosztó. */
    public boolean engedelyezTap;
    /** Az alaprajzon kattintva szerelvényt adunk a helyiséghez / veszünk ki. */
    public boolean szerelvenyValasztasMod;
    public Consumer<NyomvonalCsomopont> szerelvenyKattintas;
    /** kismegszakító id → „Nappali 1. kismegszakító”. */
    public final Map<Integer, String> aramkorCimkek = new LinkedHashMap<>();

    public Helyiseg aktivHelyiseg() {
        return HelyisegFelismero.byId(helyisegek, aktivHelyisegId);
    }

    public NyomvonalCsomopont kotodobozAHelyisegben(int helyisegId) {
        for (NyomvonalCsoport g : csoportok) {
            if (g.helyisegId == helyisegId && g.hub != null) {
                return g.hub;
            }
        }
        for (NyomvonalCsomopont c : osszesCsomopont) {
            if (c.helyisegId == helyisegId && c.osztaly == SzerelvenyOsztaly.KÖTŐDOBOZ) {
                return c;
            }
        }
        return null;
    }

    public boolean geometriaLatszik(NyomvonalSzakasz sz) {
        if (sz == null || (sz.csoport != null && sz.csoport.kihagy)) {
            return false;
        }
        if (kivalasztottEl != null) {
            return sz.el == kivalasztottEl;
        }
        if (kivalasztottCsoport != null) {
            return sz.csoport == kivalasztottCsoport;
        }
        if (tapVarazsloLepes) {
            return sz.szerep == NyomvonalElSzerep.TAP;
        }
        if (aktivHelyisegId > 0) {
            if (sz.csoport == null || sz.szerep == NyomvonalElSzerep.TAP) {
                return false;
            }
            return sz.csoport.helyisegId == aktivHelyisegId;
        }
        return true;
    }

    public boolean csomopontLatszikVarazsloban(NyomvonalCsomopont c) {
        if (c == null) {
            return false;
        }
        if (c == kivalasztottCsomopont) {
            return true;
        }
        if (tapVarazsloLepes) {
            if (c.osztaly == SzerelvenyOsztaly.ELÓSZTÓ || c.osztaly == SzerelvenyOsztaly.KÖTŐDOBOZ) {
                return true;
            }
            for (NyomvonalCsoport g : csoportok) {
                if (g.hub == c) {
                    return true;
                }
            }
            return false;
        }
        if (aktivHelyisegId <= 0) {
            return true;
        }
        if (szerelvenyValasztasMod) {
            return true;
        }
        if (c.helyisegId == aktivHelyisegId) {
            return true;
        }
        NyomvonalCsomopont hub = kotodobozAHelyisegben(aktivHelyisegId);
        return hub == c;
    }
}
