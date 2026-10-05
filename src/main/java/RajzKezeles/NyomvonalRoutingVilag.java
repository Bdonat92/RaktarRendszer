package RajzKezeles;

import java.util.ArrayList;
import java.util.List;

/** Geometria + helyiségek + átjárók a routing motorhoz (GUI nélkül tesztelhető). */
public final class NyomvonalRoutingVilag {
    public static final class Fal {
        public final int id;
        public final int x1;
        public final int y1;
        public final int x2;
        public final int y2;

        public Fal(int id, int x1, int y1, int x2, int y2) {
            this.id = id;
            this.x1 = x1;
            this.y1 = y1;
            this.x2 = x2;
            this.y2 = y2;
        }
    }

    public final List<Fal> falak = new ArrayList<>();
    public final List<Helyiseg> helyisegek = new ArrayList<>();
    public final List<NyomvonalAtjaro> atjarok = new ArrayList<>();
    public FalMentiGraf graf;
    public NyomvonalRoutingProfil profil = NyomvonalRoutingProfil.csaladiHaz();

    public static NyomvonalRoutingVilag bolTerv(NyomvonalTerv terv) {
        NyomvonalRoutingVilag v = new NyomvonalRoutingVilag();
        if (terv == null) {
            return v;
        }
        v.graf = terv.graf;
        v.profil = terv.profil != null ? terv.profil : NyomvonalRoutingProfil.csaladiHaz();
        if (terv.graf != null) {
            for (FalMentiGraf.FalEl f : terv.graf.falak) {
                v.falak.add(new Fal(f.falElemId, f.x1, f.y1, f.x2, f.y2));
            }
        }
        v.helyisegek.addAll(terv.helyisegek);
        v.atjarok.addAll(terv.atjarok);
        return v;
    }

    public Fal falById(int id) {
        for (Fal f : falak) {
            if (f.id == id) {
                return f;
            }
        }
        return null;
    }
}
