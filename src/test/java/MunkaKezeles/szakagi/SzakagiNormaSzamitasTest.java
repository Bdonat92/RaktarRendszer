package MunkaKezeles.szakagi;

import MunkaKezeles.gipszarajanlat.GipszArajanlat;
import MunkaKezeles.gipszarajanlat.GipszBeallitas;
import MunkaKezeles.gipszarajanlat.GipszFelulet;
import MunkaKezeles.gipszarajanlat.GipszHelyiseg;
import MunkaKezeles.gipszarajanlat.GipszNorma;
import MunkaKezeles.gipszarajanlat.GipszNormaAnyag;
import MunkaKezeles.gipszarajanlat.GipszSorEredmeny;
import MunkaKezeles.gipszarajanlat.GipszSzamitas;
import MunkaKezeles.gipszarajanlat.GipszSzamitasEredmeny;
import java.util.List;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class SzakagiNormaSzamitasTest {

    @Test
    void foldmunkaOraEsAnyagAKepletSzerint() {
        GipszNorma norma = new GipszNorma();
        norma.id = SzakagiAzon.kalkulacioId(13);
        norma.szakagi = true;
        norma.szakag = SzakagiAzon.SZAKAG_GEPI_FOLDMUNKA;
        norma.kod = "GF-SAV-ARO";
        norma.nev = "Munkaárok sávalaphoz";
        norma.egyseg = "m3";
        norma.oraPerEgyseg = 0.14;
        norma.hulladek = 0;
        norma.hulladekSajat = true;

        GipszNormaAnyag anyag = new GipszNormaAnyag();
        anyag.fuggetlen = true;
        anyag.szakagiAnyagId = 1;
        anyag.nev = "Zúzottkő 0/32 mm ágyazathoz";
        anyag.termekNev = anyag.nev;
        anyag.egyseg = "t";
        anyag.mennyisegPerEgyseg = 1.70;
        anyag.hulladek = 0.05;
        anyag.egysegar = 8000;
        anyag.arHianyzik = false;
        norma.anyagok.add(anyag);

        GipszFelulet felulet = new GipszFelulet();
        felulet.normaId = norma.id;
        felulet.nev = norma.nev;
        felulet.hosszM = 10;
        felulet.hulladek = 0.05;
        felulet.munkamagassagM = 4.0;
        felulet.hordasiTavolsagM = 40.0;
        felulet.alakSzorzo = 1.4;

        GipszHelyiseg helyiseg = new GipszHelyiseg();
        helyiseg.nev = "Alap";
        helyiseg.belmagassagM = 4.0;
        helyiseg.feluletek.add(felulet);

        GipszArajanlat ajanlat = new GipszArajanlat();
        ajanlat.oradij = 10_000;
        ajanlat.emelet = 2;
        ajanlat.haszonKezi = true;
        ajanlat.haszonSzazalek = 0;
        ajanlat.helyisegek.add(helyiseg);

        GipszSzamitasEredmeny eredmeny = GipszSzamitas.szamol(ajanlat, new GipszBeallitas(), List.of(norma));
        GipszSorEredmeny sor = eredmeny.sorok.get(0);
        assertTrue(sor.szakagi);
        assertEquals(10d, sor.mennyiseg, 1e-9);
        assertEquals(1.4d, sor.ora, 1e-9);
        assertEquals(14_000d, sor.munkadij, 0.001);
        assertEquals(1d, sor.magassagSzorzo, 1e-9);
        assertEquals(1d, sor.tavolsagSzorzo, 1e-9);
        assertEquals(1d, sor.emeletSzorzo, 1e-9);
        assertEquals(1, sor.anyagSorok.size());
        assertEquals(10d * 1.70d * 1.05d, sor.anyagSorok.get(0).mennyiseg, 1e-9);
        assertEquals(Math.round(10d * 1.70d * 1.05d * 8000d), sor.anyag, 0.001);
        assertTrue(sor.keplet.contains("óra/m3"));
        assertFalse(sor.keplet.contains("emelet"));
    }

    @Test
    void arazatlanAnyagLatszikEsNullaAzAr() {
        GipszNorma norma = new GipszNorma();
        norma.id = SzakagiAzon.kalkulacioId(35);
        norma.szakagi = true;
        norma.nev = "Zúzottkő ágyazat";
        norma.egyseg = "m3";
        norma.oraPerEgyseg = 0.12;
        GipszNormaAnyag anyag = new GipszNormaAnyag();
        anyag.fuggetlen = true;
        anyag.nev = "Zúzottkő 0/32";
        anyag.termekNev = anyag.nev;
        anyag.egyseg = "t";
        anyag.mennyisegPerEgyseg = 1.7;
        anyag.arHianyzik = true;
        anyag.egysegar = 0;
        norma.anyagok.add(anyag);

        GipszFelulet f = new GipszFelulet();
        f.normaId = norma.id;
        f.mennyisegKezi = 2d;
        GipszHelyiseg h = new GipszHelyiseg();
        h.feluletek.add(f);
        GipszArajanlat a = new GipszArajanlat();
        a.oradij = 7000;
        a.haszonKezi = true;
        a.haszonSzazalek = 0;
        a.helyisegek.add(h);

        GipszSorEredmeny sor = GipszSzamitas.szamol(a, new GipszBeallitas(), List.of(norma)).sorok.get(0);
        assertEquals(0d, sor.anyag, 0.001);
        assertTrue(sor.anyagSorok.get(0).nev.contains("árazatlan"));
    }

    @Test
    void gipszEgyediSorKepleteValtozatlan() {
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
        helyiseg.feluletek.add(felulet);
        GipszArajanlat ajanlat = new GipszArajanlat();
        ajanlat.emelet = 3;
        ajanlat.oradij = 10_000d;
        ajanlat.haszonKezi = true;
        ajanlat.haszonSzazalek = 20;
        ajanlat.helyisegek.add(helyiseg);
        GipszBeallitas beallitas = new GipszBeallitas();
        beallitas.emeletPotlek = 0.10d;
        GipszSorEredmeny sor = GipszSzamitas.szamol(ajanlat, beallitas).sorok.get(0);
        assertFalse(sor.szakagi);
        assertEquals(13d, sor.ora, 1e-9);
        assertEquals(130_000d, sor.munkadij, 0.001);
        assertTrue(sor.keplet.contains("1,30 (3. emelet)"));
    }
}
