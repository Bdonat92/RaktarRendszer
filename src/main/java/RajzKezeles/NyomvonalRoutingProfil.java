package RajzKezeles;

/**
 * Projektenként cserélhető routing-súlyok. Új szabály: új mező, a motor olvassa – nem kell A*-ot újraírni.
 */
public final class NyomvonalRoutingProfil {

    public double hosszSuly = 1.0;
    public double falAttoresSuly = 100.0;
    public double helyisegValtasSuly = 30.0;
    public double torésSuly = 2.0;
    public double feleslegesKanyarSuly = 5.0;
    public double folyosoBonusz = 18.0;
    public double ajtoBonusz = 40.0;
    public int maxFalAttores = 2;
    public boolean preferFolyoso = true;
    public boolean preferAjto = true;
    public boolean derékszog = true;

    public static NyomvonalRoutingProfil csaladiHaz() {
        return new NyomvonalRoutingProfil();
    }

    public static NyomvonalRoutingProfil legrövidebb() {
        NyomvonalRoutingProfil p = new NyomvonalRoutingProfil();
        p.falAttoresSuly = 8;
        p.helyisegValtasSuly = 4;
        p.ajtoBonusz = 5;
        p.folyosoBonusz = 2;
        p.preferFolyoso = false;
        p.maxFalAttores = 8;
        return p;
    }

    public static NyomvonalRoutingProfil minAttores() {
        NyomvonalRoutingProfil p = new NyomvonalRoutingProfil();
        p.falAttoresSuly = 400;
        p.maxFalAttores = 1;
        p.ajtoBonusz = 80;
        p.folyosoBonusz = 25;
        return p;
    }
}
