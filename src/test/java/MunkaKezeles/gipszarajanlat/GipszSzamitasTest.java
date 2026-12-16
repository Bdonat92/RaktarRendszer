package MunkaKezeles.gipszarajanlat;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Az emelet pótléka: lift nélkül a mai szorzó, lifttel csak az emelet miatti rész harmada.
 * A földszinti alap, a haszonkulcs, a kedvezmény és az óradíj képlete ugyanaz.
 */
class GipszSzamitasTest {

    @Test
    void liftNelkulAMaiEmeletiKoltseg() {
        GipszSzamitasEredmeny eredmeny = szamol(3, false);
        GipszSorEredmeny sor = eredmeny.sorok.get(0);
        assertFalse(eredmeny.lift);
        assertEquals(1.30d, eredmeny.emeletSzorzo, 1e-9);
        assertEquals(1.30d, sor.emeletSzorzo, 1e-9);
        assertEquals(13d, sor.ora, 1e-9);
        assertEquals(130_000d, sor.munkadij, 0.001);
        assertFalse(sor.keplet.contains("lift"));
        assertTrue(sor.keplet.contains("1,30 (3. emelet)"));
    }

    @Test
    void lifttelAzEmeletiPotlekHarmadaAFoldszintMarad() {
        GipszSzamitasEredmeny foldszint = szamol(0, false);
        GipszSzamitasEredmeny emelet = szamol(3, false);
        GipszSzamitasEredmeny lift = szamol(3, true);
        GipszSzamitasEredmeny foldszintLifttel = szamol(0, true);

        double alapOra = foldszint.sorok.get(0).ora;
        double emeletOra = emelet.sorok.get(0).ora;
        double liftOra = lift.sorok.get(0).ora;
        assertEquals(alapOra + (emeletOra - alapOra) / 3d, liftOra, 1e-9);
        assertEquals(1d + (emelet.emeletSzorzo - 1d) / 3d, lift.emeletSzorzo, 1e-9);
        assertEquals(11d, liftOra, 1e-9);
        assertEquals(110_000d, lift.sorok.get(0).munkadij, 0.001);

        assertEquals(foldszint.sorok.get(0).ora, foldszintLifttel.sorok.get(0).ora, 1e-9);
        assertEquals(foldszint.sorok.get(0).munkadij, foldszintLifttel.sorok.get(0).munkadij, 0.001);
        assertEquals(foldszint.anyagNetto, lift.anyagNetto, 0.001);
        assertEquals(foldszint.sorok.get(0).anyag, lift.sorok.get(0).anyag, 0.001);

        GipszSzamitasEredmeny egyEmelet = szamol(1, false);
        GipszSzamitasEredmeny egyEmeletLift = szamol(1, true);
        double egyAlap = szamol(0, false).sorok.get(0).ora;
        double egyNelkul = egyEmelet.sorok.get(0).ora;
        assertEquals(egyAlap + (egyNelkul - egyAlap) / 3d, egyEmeletLift.sorok.get(0).ora, 1e-9);
    }

    @Test
    void regiAjanlatLiftNelkulSzamol() {
        GipszArajanlat regi = ajanlat(4);
        assertFalse(regi.lift);
        GipszSzamitasEredmeny eredmeny = GipszSzamitas.szamol(regi, beallitas());
        assertFalse(eredmeny.lift);
        assertFalse(eredmeny.sorok.get(0).lift);
        assertEquals(1d + 4d * 0.10d, eredmeny.emeletSzorzo, 1e-9);
        assertEquals(szamol(4, false).emeletSzorzo, eredmeny.emeletSzorzo, 1e-9);
        assertEquals(szamol(4, false).sorok.get(0).munkadij, eredmeny.sorok.get(0).munkadij, 0.001);
    }

    @Test
    void vevoiOsszesitoAKeszitoSzamavalEgyezik() {
        GipszSzamitasEredmeny keszito = szamol(3, true);
        GipszSorEredmeny sor = keszito.sorok.get(0);
        assertTrue(keszito.lift);
        assertTrue(sor.keplet.contains("1,10 (3. emelet, lift)"));
        assertEquals(sor.munkadij, keszito.munkadijNetto, 0.001);
        assertEquals(sor.munkadij, GipszVevoiOsszevon.munkaEgyseg(sor) * sor.mennyiseg, 0.001);
        assertEquals(keszito.anyagNetto + keszito.munkadijNetto - keszito.kedvezmeny, keszito.netto, 0.001);
        assertEquals(keszito.netto + keszito.afa, keszito.brutto, 0.001);

        assertEquals(20d, sor.haszonSzazalek, 0.001);
        assertEquals(12_000d, sor.anyag, 0.001);
        assertEquals(10_000d, keszito.oradij, 0.001);
        assertEquals(1_200d, keszito.anyagKedvezmeny, 0.001);
        assertEquals(11_000d, keszito.munkadijKedvezmeny, 0.001);
        assertEquals(szamol(3, false).sorok.get(0).haszonSzazalek, sor.haszonSzazalek, 0.001);
        assertEquals(szamol(3, false).oradij, keszito.oradij, 0.001);
        assertEquals(szamol(3, false).anyagNetto, keszito.anyagNetto, 0.001);
    }

    private static GipszSzamitasEredmeny szamol(int emelet, boolean lift) {
        GipszArajanlat arajanlat = ajanlat(emelet);
        arajanlat.lift = lift;
        return GipszSzamitas.szamol(arajanlat, beallitas());
    }

    private static GipszArajanlat ajanlat(int emelet) {
        GipszFelulet felulet = new GipszFelulet();
        felulet.egyedi = true;
        felulet.nev = "Fal";
        felulet.egyediEgyseg = "m2";
        felulet.egyediOra = 1;
        felulet.mennyisegKezi = 10d;
        felulet.munkamagassagM = 2.5d;
        felulet.hordasiTavolsagM = 0d;
        felulet.alakSzorzo = 1;
        felulet.hulladek = 0;
        felulet.anyagEgysegKezi = 1000d;

        GipszHelyiseg helyiseg = new GipszHelyiseg();
        helyiseg.nev = "Szoba";
        helyiseg.feluletek.add(felulet);

        GipszArajanlat arajanlat = new GipszArajanlat();
        arajanlat.emelet = emelet;
        arajanlat.oradij = 10_000d;
        arajanlat.utazasKm = 0;
        arajanlat.afaSzazalek = 27;
        arajanlat.haszonKezi = true;
        arajanlat.haszonSzazalek = 20;
        arajanlat.anyagKedvezmenySzazalek = 10d;
        arajanlat.munkadijKedvezmenySzazalek = 10d;
        arajanlat.helyisegek.add(helyiseg);
        return arajanlat;
    }

    private static GipszBeallitas beallitas() {
        GipszBeallitas beallitas = new GipszBeallitas();
        beallitas.emeletPotlek = 0.10d;
        return beallitas;
    }
}
