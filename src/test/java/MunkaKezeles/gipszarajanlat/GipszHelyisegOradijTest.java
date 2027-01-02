package MunkaKezeles.gipszarajanlat;

import java.util.List;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * A helyiség saját óradíja. Üres vagy 0: a mai ajánlat / alap óradíj marad.
 */
class GipszHelyisegOradijTest {

    @Test
    void helyisegOradijHaNagyobbMintNulla() {
        GipszArajanlat ajanlat = gipszAjanlat(0);
        ajanlat.helyisegek.get(0).oradij = 15_000d;
        GipszSzamitasEredmeny eredmeny = GipszSzamitas.szamol(ajanlat, beallitas());
        GipszSorEredmeny sor = eredmeny.sorok.get(0);
        assertEquals(15_000d, sor.oradij, 0.001);
        assertEquals(10d, sor.ora, 1e-9);
        assertEquals(150_000d, sor.munkadij, 0.001);
        assertTrue(sor.keplet.contains("15 000 Ft") || sor.keplet.contains("15000 Ft"));
        assertEquals(10_000d, eredmeny.oradij, 0.001);
    }

    @Test
    void nullaHelyisegOradijAzAjanlatDijatHasznalja() {
        GipszArajanlat ajanlat = gipszAjanlat(0);
        ajanlat.helyisegek.get(0).oradij = 0d;
        GipszSzamitasEredmeny regi = GipszSzamitas.szamol(gipszAjanlat(0), beallitas());
        GipszSzamitasEredmeny uj = GipszSzamitas.szamol(ajanlat, beallitas());
        assertEquals(10_000d, uj.sorok.get(0).oradij, 0.001);
        assertEquals(regi.sorok.get(0).munkadij, uj.sorok.get(0).munkadij, 0.001);
        assertEquals(regi.munkadijNetto, uj.munkadijNetto, 0.001);
        assertEquals(regi.netto, uj.netto, 0.001);
        assertEquals(regi.brutto, uj.brutto, 0.001);
    }

    @Test
    void regiAjanlatHelyisegOradijNelkulUgyanaztSzamolja() {
        GipszArajanlat regi = gipszAjanlat(3);
        assertEquals(0d, regi.helyisegek.get(0).oradij, 0.0);
        GipszSzamitasEredmeny eredmeny = GipszSzamitas.szamol(regi, beallitas());
        GipszSorEredmeny sor = eredmeny.sorok.get(0);
        assertEquals(13d, sor.ora, 1e-9);
        assertEquals(130_000d, sor.munkadij, 0.001);
        assertEquals(10_000d, sor.oradij, 0.001);
        assertEquals(1.30d, sor.emeletSzorzo, 1e-9);
    }

    @Test
    void gipszSzorzokValtozatlanokHelyisegOradijjal() {
        GipszArajanlat alap = gipszAjanlat(3);
        GipszArajanlat sajat = gipszAjanlat(3);
        sajat.helyisegek.get(0).oradij = 12_000d;
        GipszSorEredmeny alapSor = GipszSzamitas.szamol(alap, beallitas()).sorok.get(0);
        GipszSorEredmeny sajatSor = GipszSzamitas.szamol(sajat, beallitas()).sorok.get(0);
        assertEquals(alapSor.ora, sajatSor.ora, 1e-9);
        assertEquals(alapSor.magassagSzorzo, sajatSor.magassagSzorzo, 1e-9);
        assertEquals(alapSor.tavolsagSzorzo, sajatSor.tavolsagSzorzo, 1e-9);
        assertEquals(alapSor.emeletSzorzo, sajatSor.emeletSzorzo, 1e-9);
        assertEquals(alapSor.alakSzorzo, sajatSor.alakSzorzo, 1e-9);
        assertEquals(13d, sajatSor.ora, 1e-9);
        assertEquals(156_000d, sajatSor.munkadij, 0.001);
        assertEquals(alapSor.anyag, sajatSor.anyag, 0.001);
        assertEquals(alapSor.haszonSzazalek, sajatSor.haszonSzazalek, 0.001);
    }

    @Test
    void keziMunkadijEgysegarTovabbraIsVegleges() {
        GipszArajanlat ajanlat = gipszAjanlat(0);
        ajanlat.helyisegek.get(0).oradij = 20_000d;
        ajanlat.helyisegek.get(0).feluletek.get(0).munkadijEgysegKezi = 4_500d;
        GipszSorEredmeny sor = GipszSzamitas.szamol(ajanlat, beallitas()).sorok.get(0);
        assertEquals(45_000d, sor.munkadij, 0.001);
        assertTrue(sor.keplet.contains("munkadíj kézi"));
    }

    @Test
    void ketHelyisegKulonOradijjalSzamol() {
        GipszArajanlat ajanlat = gipszAjanlat(0);
        ajanlat.helyisegek.get(0).nev = "Gipszkarton";
        ajanlat.helyisegek.get(0).oradij = 8_000d;

        GipszFelulet fold = new GipszFelulet();
        fold.egyedi = true;
        fold.nev = "Árok";
        fold.egyediEgyseg = "m3";
        fold.egyediOra = 0.2;
        fold.mennyisegKezi = 10d;
        fold.munkamagassagM = 2.5d;
        fold.hordasiTavolsagM = 0d;
        fold.alakSzorzo = 1;
        fold.hulladek = 0;
        fold.anyagEgysegKezi = 0d;
        GipszHelyiseg gep = new GipszHelyiseg();
        gep.nev = "Gépi földmunka";
        gep.oradij = 18_000d;
        gep.feluletek.add(fold);
        ajanlat.helyisegek.add(gep);

        GipszSzamitasEredmeny eredmeny = GipszSzamitas.szamol(ajanlat, beallitas());
        assertEquals(8_000d, eredmeny.sorok.get(0).oradij, 0.001);
        assertEquals(80_000d, eredmeny.sorok.get(0).munkadij, 0.001);
        assertEquals(18_000d, eredmeny.sorok.get(1).oradij, 0.001);
        assertEquals(36_000d, eredmeny.sorok.get(1).munkadij, 0.001);
    }

    @Test
    void foldmunkaAHelyisegOradijatHasznaljaEsASzorzokEgyek() {
        GipszNorma norma = new GipszNorma();
        norma.id = 13;
        norma.szakagi = true;
        norma.nev = "Munkaárok";
        norma.egyseg = "m3";
        norma.oraPerEgyseg = 0.14;
        norma.hulladek = 0;
        norma.hulladekSajat = true;

        GipszFelulet felulet = new GipszFelulet();
        felulet.normaId = norma.id;
        felulet.nev = norma.nev;
        felulet.mennyisegKezi = 10d;
        felulet.munkamagassagM = 4.0;
        felulet.hordasiTavolsagM = 40.0;
        felulet.alakSzorzo = 1.4;
        felulet.hulladek = 0;

        GipszHelyiseg helyiseg = new GipszHelyiseg();
        helyiseg.nev = "Alap";
        helyiseg.oradij = 16_000d;
        helyiseg.feluletek.add(felulet);

        GipszArajanlat ajanlat = new GipszArajanlat();
        ajanlat.oradij = 10_000d;
        ajanlat.emelet = 2;
        ajanlat.haszonKezi = true;
        ajanlat.haszonSzazalek = 0;
        ajanlat.helyisegek.add(helyiseg);

        GipszSorEredmeny sor = GipszSzamitas.szamol(ajanlat, new GipszBeallitas(), List.of(norma)).sorok.get(0);
        assertTrue(sor.szakagi);
        assertEquals(1.4d, sor.ora, 1e-9);
        assertEquals(16_000d, sor.oradij, 0.001);
        assertEquals(22_400d, sor.munkadij, 0.001);
        assertEquals(1d, sor.magassagSzorzo, 1e-9);
        assertEquals(1d, sor.tavolsagSzorzo, 1e-9);
        assertEquals(1d, sor.emeletSzorzo, 1e-9);
        assertEquals(1d, sor.alakSzorzo, 1e-9);
        assertFalse(sor.keplet.contains("emelet"));
    }

    @Test
    void aMentesEsOlvasasTartalmazzaAHelyisegOradijat() {
        assertTrue(GipszTarolo.helyisegMentesSql().contains("oradij"));
        assertTrue(GipszTarolo.helyisegOlvasasSql().contains("oradij"));
        GipszHelyiseg regi = new GipszHelyiseg();
        assertEquals(0d, regi.oradij, 0.0);
        assertEquals(7_000d, GipszSzamitas.helyisegOradij(regi, 7_000d), 0.001);
        regi.oradij = 9_500d;
        assertEquals(9_500d, GipszSzamitas.helyisegOradij(regi, 7_000d), 0.001);
    }

    private static GipszArajanlat gipszAjanlat(int emelet) {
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
        arajanlat.helyisegek.add(helyiseg);
        return arajanlat;
    }

    private static GipszBeallitas beallitas() {
        GipszBeallitas beallitas = new GipszBeallitas();
        beallitas.emeletPotlek = 0.10d;
        beallitas.oradij = 7_000d;
        return beallitas;
    }
}
