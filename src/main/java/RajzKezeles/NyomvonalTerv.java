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
    /** Fában / listában kijelölt csoport: csak ezt rajzoljuk az előnézeten (null = mind). */
    public NyomvonalCsoport kivalasztottCsoport;
    public NyomvonalEl kivalasztottEl;
    public NyomvonalCsomopont kivalasztottCsomopont;
    /** Régi varázsló mezők — az új UI nem használja. */
    public int aktivHelyisegId;
    public final java.util.Set<Integer> keszHelyisegek = new java.util.HashSet<>();
    public boolean tapVarazsloLepes;
    /** Mindig false: tápokat a helyiség-rajzolás intézi. */
    public boolean engedelyezTap;
    public boolean szerelvenyValasztasMod;
    public Consumer<NyomvonalCsomopont> szerelvenyKattintas;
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

    public List<NyomvonalCsomopont> kotodobozok() {
        List<NyomvonalCsomopont> ki = new ArrayList<>();
        for (NyomvonalCsomopont c : osszesCsomopont) {
            if (c.osztaly == SzerelvenyOsztaly.KÖTŐDOBOZ) {
                ki.add(c);
            }
        }
        return ki;
    }

    public boolean geometriaLatszik(NyomvonalSzakasz sz) {
        if (sz == null || (sz.csoport != null && sz.csoport.kihagy)) {
            return false;
        }
        if (sz.szerep == NyomvonalElSzerep.TAP) {
            return false;
        }
        if (kivalasztottEl != null) {
            return sz.el == kivalasztottEl;
        }
        if (kivalasztottCsoport != null) {
            return sz.csoport == kivalasztottCsoport;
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
        if (InternetAljzatNyomvonalService.isInternetAljzat(c.cimke, c.cimke)) {
            return false;
        }
        if (kivalasztottCsoport != null) {
            return kivalasztottCsoport.csomopontok.contains(c) || kivalasztottCsoport.hub == c;
        }
        return true;
    }
}
