package RajzKezeles;

import java.util.ArrayList;
import java.util.List;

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
}
