package MunkaKezeles.gipszarajanlat;

import java.util.List;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

/**
 * m3 sor: a Méret 2 megmarad, és kitöltve a mennyiség Méret 1 × Méret 2.
 * Üres Méret 2 mellett a régi, csak Méret 1 szerinti mennyiség marad.
 * A gipsz m2 szorzata és a nyíláslevonás változatlan.
 */
class GipszM3Meret2Test {

    @Test
    void m3KitoltottMeret2SzorozzaAMennyiseget() {
        GipszFelulet felulet = m3Felulet(4, 2.5);
        GipszSorEredmeny sor = szamolEgyedi(felulet);
        assertEquals(10d, sor.mennyiseg, 1e-9);
        assertEquals(2.5d, felulet.magassagM, 1e-9);
    }

    @Test
    void m3UresMeret2AMeret1Marad() {
        GipszFelulet felulet = m3Felulet(10, 0);
        GipszSorEredmeny sor = szamolEgyedi(felulet);
        assertEquals(10d, sor.mennyiseg, 1e-9);
        assertEquals(0d, felulet.magassagM, 1e-9);
    }

    @Test
    void m3NormaSorIsSzorozHaVanMeret2() {
        GipszNorma norma = new GipszNorma();
        norma.id = 13;
        norma.nev = "Munkaárok";
        norma.egyseg = "m3";
        norma.oraPerEgyseg = 0.14;
        norma.hulladek = 0;
        norma.hulladekSajat = true;

        GipszFelulet felulet = new GipszFelulet();
        felulet.normaId = norma.id;
        felulet.nev = norma.nev;
        felulet.hosszM = 4;
        felulet.magassagM = 2.5;
        felulet.hulladek = 0;

        GipszHelyiseg helyiseg = new GipszHelyiseg();
        helyiseg.feluletek.add(felulet);
        GipszArajanlat ajanlat = new GipszArajanlat();
        ajanlat.oradij = 10_000;
        ajanlat.haszonKezi = true;
        ajanlat.haszonSzazalek = 0;
        ajanlat.helyisegek.add(helyiseg);

        GipszSorEredmeny sor = GipszSzamitas.szamol(ajanlat, new GipszBeallitas(), List.of(norma)).sorok.get(0);
        assertEquals(10d, sor.mennyiseg, 1e-9);
        assertEquals(2.5d, felulet.magassagM, 1e-9);
    }

    @Test
    void keziNettoFelulirjaAMereteketEsAMeret2Megmaradhat() {
        GipszFelulet felulet = m3Felulet(4, 2.5);
        felulet.mennyisegKezi = 7d;
        GipszSorEredmeny sor = szamolEgyedi(felulet);
        assertEquals(7d, sor.mennyiseg, 1e-9);
        assertEquals(2.5d, felulet.magassagM, 1e-9);
    }

    @Test
    void m2SzorzatEsNyilasValtozatlan() {
        GipszNorma norma = new GipszNorma();
        norma.id = 1;
        norma.nev = "Fal";
        norma.egyseg = "m2";
        norma.oraPerEgyseg = 1;
        norma.hulladek = 0;
        norma.hulladekSajat = true;

        GipszFelulet felulet = new GipszFelulet();
        felulet.normaId = norma.id;
        felulet.nev = norma.nev;
        felulet.hosszM = 4;
        felulet.magassagM = 2.5;
        felulet.munkamagassagM = 2.5d;
        felulet.hordasiTavolsagM = 0d;
        felulet.alakSzorzo = 1;
        felulet.hulladek = 0;
        GipszNyilas nyilas = new GipszNyilas();
        nyilas.nev = "Ajtó";
        nyilas.szelessegM = 1;
        nyilas.magassagM = 2;
        felulet.nyilasok.add(nyilas);

        GipszHelyiseg helyiseg = new GipszHelyiseg();
        helyiseg.feluletek.add(felulet);
        GipszArajanlat ajanlat = new GipszArajanlat();
        ajanlat.oradij = 10_000d;
        ajanlat.haszonKezi = true;
        ajanlat.haszonSzazalek = 0;
        ajanlat.helyisegek.add(helyiseg);

        GipszSorEredmeny sor = GipszSzamitas.szamol(ajanlat, new GipszBeallitas(), List.of(norma)).sorok.get(0);
        assertEquals(8d, sor.mennyiseg, 1e-9);
        assertEquals(2.5d, felulet.magassagM, 1e-9);
    }

    @Test
    void fmMeret2NemSzamit() {
        GipszFelulet felulet = new GipszFelulet();
        felulet.egyedi = true;
        felulet.nev = "Szegély";
        felulet.egyediEgyseg = "fm";
        felulet.egyediOra = 1;
        felulet.hosszM = 6;
        felulet.magassagM = 2.5;
        felulet.munkamagassagM = 2.5d;
        felulet.hordasiTavolsagM = 0d;
        felulet.alakSzorzo = 1;
        felulet.hulladek = 0;
        felulet.anyagEgysegKezi = 0d;

        GipszSorEredmeny sor = szamolEgyedi(felulet);
        assertEquals(6d, sor.mennyiseg, 1e-9);
    }

    private static GipszFelulet m3Felulet(double meret1, double meret2) {
        GipszFelulet felulet = new GipszFelulet();
        felulet.egyedi = true;
        felulet.nev = "Árok";
        felulet.egyediEgyseg = "m3";
        felulet.egyediOra = 0.2;
        felulet.hosszM = meret1;
        felulet.magassagM = meret2;
        felulet.munkamagassagM = 2.5d;
        felulet.hordasiTavolsagM = 0d;
        felulet.alakSzorzo = 1;
        felulet.hulladek = 0;
        felulet.anyagEgysegKezi = 0d;
        return felulet;
    }

    private static GipszSorEredmeny szamolEgyedi(GipszFelulet felulet) {
        GipszHelyiseg helyiseg = new GipszHelyiseg();
        helyiseg.feluletek.add(felulet);
        GipszArajanlat ajanlat = new GipszArajanlat();
        ajanlat.oradij = 10_000d;
        ajanlat.haszonKezi = true;
        ajanlat.haszonSzazalek = 0;
        ajanlat.helyisegek.add(helyiseg);
        return GipszSzamitas.szamol(ajanlat, new GipszBeallitas()).sorok.get(0);
    }
}
