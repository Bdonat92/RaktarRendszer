package RajzKezeles;

import java.util.ArrayList;
import java.util.List;

/** Elnevezett szabálycsomag (Táp, Világítás, saját csoport…). */
public final class NyomvonalSzabalyCsoport {
    public String kulcs;
    public String nev;
    public SzerelvenyOsztaly osztaly;
    public boolean tap;
    public final List<NyomvonalSzabaly> szabalyok = new ArrayList<>();

    public NyomvonalSzabalyCsoport() {
    }

    public NyomvonalSzabalyCsoport(String kulcs, String nev, SzerelvenyOsztaly osztaly, boolean tap) {
        this.kulcs = kulcs;
        this.nev = nev;
        this.osztaly = osztaly;
        this.tap = tap;
        for (NyomvonalSzabalyKod k : NyomvonalSzabalyKod.values()) {
            szabalyok.add(new NyomvonalSzabaly(k));
        }
        if (tap) {
            setSuly(NyomvonalSzabalyKod.FAL_ATTORES, 1200);
            setSuly(NyomvonalSzabalyKod.MAX_ATTORES, 0);
            setSuly(NyomvonalSzabalyKod.FOLYOSO, 90);
            setSuly(NyomvonalSzabalyKod.AJTO, 80);
        } else if (osztaly == SzerelvenyOsztaly.DUGALJ) {
            setSuly(NyomvonalSzabalyKod.FAL_ATTORES, 600);
        }
    }

    public void setSuly(NyomvonalSzabalyKod kod, double suly) {
        for (NyomvonalSzabaly s : szabalyok) {
            if (s.kod == kod) {
                s.suly = suly;
                return;
            }
        }
    }

    public double suly(NyomvonalSzabalyKod kod) {
        for (NyomvonalSzabaly s : szabalyok) {
            if (s.kod == kod && s.aktiv) {
                return s.suly;
            }
        }
        return kod.alapSuly;
    }

    public NyomvonalRoutingProfil profil() {
        NyomvonalRoutingProfil p = new NyomvonalRoutingProfil();
        p.hosszSuly = suly(NyomvonalSzabalyKod.HOSSZ);
        p.falAttoresSuly = suly(NyomvonalSzabalyKod.FAL_ATTORES);
        p.maxFalAttores = (int) Math.round(suly(NyomvonalSzabalyKod.MAX_ATTORES));
        p.ajtoBonusz = suly(NyomvonalSzabalyKod.AJTO);
        p.folyosoBonusz = suly(NyomvonalSzabalyKod.FOLYOSO);
        p.helyisegValtasSuly = suly(NyomvonalSzabalyKod.HELYISEG_VALTAS);
        p.torésSuly = suly(NyomvonalSzabalyKod.TORES);
        p.preferAjto = p.ajtoBonusz > 0;
        p.preferFolyoso = p.folyosoBonusz > 0;
        p.derékszog = suly(NyomvonalSzabalyKod.FALON_VEZETES) > 0;
        return p;
    }

    @Override
    public String toString() {
        return nev == null ? kulcs : nev;
    }
}
