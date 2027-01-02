package MunkaKezeles.szakagi;

import MunkaKezeles.gipszarajanlat.GipszArajanlat;
import MunkaKezeles.gipszarajanlat.GipszBeallitas;
import MunkaKezeles.gipszarajanlat.GipszFelulet;
import MunkaKezeles.gipszarajanlat.GipszHelyiseg;
import MunkaKezeles.gipszarajanlat.GipszNorma;
import MunkaKezeles.gipszarajanlat.GipszNyilas;
import MunkaKezeles.gipszarajanlat.GipszSorEredmeny;
import MunkaKezeles.gipszarajanlat.GipszSzamitas;
import MunkaKezeles.gipszarajanlat.KalkulacioNormaFa;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.Connection;
import java.sql.ResultSet;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.stream.Stream;
import javax.swing.tree.DefaultMutableTreeNode;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Kőműves katalógus: SQL, fa, számítás, árazatlan anyag, földmunka érintetlensége. */
class SzakagiKomuvesKatalogusTest {

    private static final String[] KODOK = {
        "KM-FEL-SZERSZ", "KM-FEL-ALLV", "KM-KITUZ", "KM-SZINT",
        "KM-SZERBET", "KM-ZSALU-SAV", "KM-ACEL-SAV", "KM-BETON-SAV", "KM-ZSALU-PONT", "KM-ACEL-PONT",
        "KM-BETON-PONT", "KM-ZSALU-LEMEZ", "KM-ACEL-LEMEZ", "KM-BETON-LEMEZ", "KM-LAB-ZSK", "KM-LAB-BETON",
        "KM-ZSALU-BONT",
        "KM-PINCE-ZSK", "KM-PINCE-BETON", "KM-FAL-PTH30", "KM-FAL-PTH38", "KM-FAL-AAC30", "KM-FAL-TEGLA",
        "KM-FAL-BEL25", "KM-PILLER", "KM-KOSZ-ZSALU", "KM-KOSZ-ACEL", "KM-KOSZ-BETON", "KM-ATH-E", "KM-ATH-MON",
        "KM-VAL-10", "KM-VAL-AAC10", "KM-VAL-TEGLA", "KM-KEM-FAL", "KM-KEM-REND",
        "KM-FOD-E", "KM-FOD-MON", "KM-FELBETON", "KM-ALJZAT", "KM-ESZTRICH", "KM-LEPCSO",
        "KM-VAK-BEL", "KM-VAK-MENNY", "KM-VAK-HOM", "KM-VAK-LAB", "KM-VAK-KAVA",
        "KM-NYIL-BEFAL", "KM-PARKANY", "KM-KUSZOB", "KM-NYIL-UTOLAG",
        "KM-MOZG", "KM-MIXER", "KM-PUMP", "KM-FAGY"
    };

    private static final String[] ANYAGOK = {
        "BET-C12", "BET-C20", "BET-C25", "ACEL-B500", "HALO-6", "ZSALU-DESZKA", "ZSK-20", "ZSK-30",
        "PTH-30", "PTH-38", "PTH-25", "PTH-10", "AAC-30", "AAC-10", "TEGLA-KISM", "HAB-FAL", "RAG-AAC",
        "ATH-E", "GER-E", "BEL-TEST", "VAK-BEL", "VAK-HOM", "VAK-LAB", "ELVEDO", "KEM-REND", "PARKANY",
        "KUSZOB", "BET-ESZTRICH"
    };

    @Test
    void komuvesSqlCsakSzakagiTablatIrEsNincsAr() throws IOException {
        String sql = Files.readString(Path.of("src/main/resources/sql/szakagi_komuves_katalogus.sql"),
                StandardCharsets.UTF_8);
        String also = sql.toLowerCase();
        assertTrue(also.contains("insert into szakagi_anyag"));
        assertTrue(also.contains("insert into szakagi_norma"));
        assertTrue(also.contains("insert into szakagi_norma_anyag"));
        assertFalse(also.contains("insert into szakagi_anyag_ar"));
        assertFalse(also.contains("termekek"));
        assertFalse(also.contains("eszkozok"));
        assertFalse(also.contains("termek_arak"));
        assertFalse(also.contains("gipsz_"));
        for (String kod : KODOK) {
            assertTrue(sql.contains("'" + kod + "'"), kod);
        }
        for (String cikk : ANYAGOK) {
            assertTrue(sql.contains("'" + cikk + "'"), cikk);
        }
        assertTrue(sql.contains("'Kőműves'"));
        assertTrue(sql.contains("Felvonulás és előkészítés"));
        assertTrue(sql.contains("Alap és lábazat"));
        assertTrue(sql.contains("Függőleges teherhordó"));
        assertTrue(sql.contains("Válaszfal és kémény"));
        assertTrue(sql.contains("Vízszintes szerkezet és aljzat"));
        assertTrue(sql.contains("Vakolás"));
        assertTrue(sql.contains("Nyílászáró és extra"));
        assertTrue(sql.contains("Anyagmozgatás"));
        assertFalse(sql.contains("'GF-FEL-MINI'"));
        assertFalse(sql.contains("'GF-"));
        assertTrue(sql.contains("(101, 'Kőműves'"));
        assertTrue(sql.contains("óra × óradíj"));
        assertTrue(sql.contains("Nem Ft/m3") || sql.contains("nem Ft/m3"));
    }

    @Test
    void nincsJavaListaAmiKomuvesKatalogustSzurna() throws IOException {
        Path gyoker = Path.of("src/main/java");
        try (Stream<Path> fajlok = Files.walk(gyoker)) {
            fajlok.filter(p -> p.toString().endsWith(".java")).forEach(p -> {
                try {
                    String szoveg = Files.readString(p, StandardCharsets.UTF_8);
                    String also = szoveg.toLowerCase();
                    assertFalse(also.contains("insert into szakagi_anyag") && szoveg.contains("PTH-30"),
                            p.toString());
                    assertFalse(szoveg.contains("KM-FAL-PTH30") && also.contains("insert into"), p.toString());
                } catch (IOException ex) {
                    throw new RuntimeException(ex);
                }
            });
        }
        String tarolo = Files.readString(Path.of("src/main/java/MunkaKezeles/szakagi/SzakagiTarolo.java"),
                StandardCharsets.UTF_8);
        assertTrue(tarolo.contains("szakagi_komuves_katalogus.sql"));
        assertTrue(tarolo.contains("szakagi_komuves_arak.sql"));
        assertTrue(tarolo.contains("szakagi_komuves_esztrich.sql"));
        assertTrue(tarolo.contains("komuvesKatalogusHaHianyzik"));
        assertTrue(tarolo.contains("komuvesEsztrichHaHianyzik"));
        assertTrue(tarolo.contains("SZAKAG_KOMUVES"));
        String biztosit = tarolo.substring(tarolo.indexOf("public void biztosit()"),
                tarolo.indexOf("public List<SzakagiAnyag> anyagok"));
        assertTrue(biztosit.contains("komuvesKatalogusHaHianyzik"));
        String panel = Files.readString(Path.of("src/main/java/MunkaKezeles/szakagi/SzakagiAnyagPanel.java"),
                StandardCharsets.UTF_8);
        assertTrue(panel.contains("SZAKAG_KOMUVES"));
        assertFalse(panel.contains("a.szakag = SzakagiAzon.SZAKAG_GEPI_FOLDMUNKA"));
    }

    @Test
    void faElsoSzintEsKomuvesMunkanemek() {
        GipszNorma gipsz = new GipszNorma();
        gipsz.id = 12;
        gipsz.kod = "CW75";
        gipsz.nev = "Válaszfal CW75";
        gipsz.eszkozKategoria = "Gipszkartonszerelés / Válaszfal / 75-ös válaszfal";
        gipsz.kategoria = "75-ös válaszfal";

        GipszNorma fold = SzakagiTarolo.mintGipsz(foldMinta());
        List<GipszNorma> lista = new ArrayList<>();
        lista.add(gipsz);
        lista.add(fold);
        lista.addAll(komuvesMintak());

        DefaultMutableTreeNode gyoker = KalkulacioNormaFa.gyoker(lista, "");
        assertEquals(List.of("Gipszkartonszerelés", "Gépi földmunka", "Kőműves"),
                KalkulacioNormaFa.gyerekCimek(gyoker));

        DefaultMutableTreeNode komuves = KalkulacioNormaFa.keresUt(gyoker, "Kőműves");
        assertNotNull(komuves);
        List<String> munkanemek = KalkulacioNormaFa.gyerekCimek(komuves);
        assertTrue(munkanemek.contains("Felvonulás és előkészítés"));
        assertTrue(munkanemek.contains("Alap és lábazat"));
        assertTrue(munkanemek.contains("Függőleges teherhordó"));
        assertTrue(munkanemek.contains("Válaszfal és kémény"));
        assertTrue(munkanemek.contains("Vízszintes szerkezet és aljzat"));
        assertTrue(munkanemek.contains("Vakolás"));
        assertTrue(munkanemek.contains("Nyílászáró és extra"));
        assertTrue(munkanemek.contains("Anyagmozgatás"));

        DefaultMutableTreeNode fal = KalkulacioNormaFa.keresUt(gyoker,
                "Kőműves", "Függőleges teherhordó", "KM-FAL-PTH30");
        assertNotNull(fal);
        GipszNorma falNorma = (GipszNorma) fal.getUserObject();
        List<KalkulacioNormaFa.AnyagSzukseglet> anyagok = KalkulacioNormaFa.anyagSzukseglet(falNorma);
        assertEquals(2, anyagok.size());
        assertTrue(anyagok.get(0).fuggetlen);
        assertNull(anyagok.get(0).termekId);
        assertEquals(109, anyagok.get(0).szakagiAnyagId);
        assertTrue(KalkulacioNormaFa.arazatlanNorma(falNorma));
        assertTrue(KalkulacioNormaFa.arazatlanCsomopont(fal));
        assertTrue(KalkulacioNormaFa.arazatlanCsomopont(komuves));
        assertTrue(KalkulacioNormaFa.arazatlanFigyelmeztetes(falNorma).contains("árazatlan"));
    }

    @Test
    void komuvesOraDijEsGipszSzorzokEgyek() {
        GipszNorma norma = falNorma();
        GipszFelulet felulet = new GipszFelulet();
        felulet.normaId = norma.id;
        felulet.nev = norma.nev;
        felulet.hosszM = 10;
        felulet.magassagM = 2.5;
        felulet.munkamagassagM = 4.0;
        felulet.hordasiTavolsagM = 40.0;
        felulet.alakSzorzo = 1.4;
        felulet.hulladek = 0.05;
        GipszNyilas nyilas = new GipszNyilas();
        nyilas.nev = "Ablak";
        nyilas.szelessegM = 1.2;
        nyilas.magassagM = 1.5;
        felulet.nyilasok.add(nyilas);

        GipszHelyiseg helyiseg = new GipszHelyiseg();
        helyiseg.nev = "Kőműves";
        helyiseg.oradij = 0;
        helyiseg.feluletek.add(felulet);

        GipszArajanlat ajanlat = new GipszArajanlat();
        ajanlat.oradij = 10_000;
        ajanlat.emelet = 2;
        ajanlat.haszonKezi = true;
        ajanlat.haszonSzazalek = 0;
        ajanlat.helyisegek.add(helyiseg);

        GipszSorEredmeny sor = GipszSzamitas.szamol(ajanlat, new GipszBeallitas(), List.of(norma)).sorok.get(0);
        assertTrue(sor.szakagi);
        assertEquals(10d * 2.5d - 1.2d * 1.5d, sor.mennyiseg, 1e-9);
        assertEquals(sor.mennyiseg * 0.95d, sor.ora, 1e-9);
        assertEquals(10_000d, sor.oradij, 0.001);
        assertEquals(Math.round(sor.ora * 10_000d), sor.munkadij, 0.001);
        assertEquals(1d, sor.magassagSzorzo, 1e-9);
        assertEquals(1d, sor.tavolsagSzorzo, 1e-9);
        assertEquals(1d, sor.emeletSzorzo, 1e-9);
        assertEquals(1d, sor.alakSzorzo, 1e-9);
        assertEquals(0d, sor.anyag, 0.001);
        assertTrue(sor.anyagSorok.get(0).nev.contains("árazatlan"));
        assertTrue(sor.anyagSorok.get(0).nev.contains("PTH-30")
                || sor.anyagSorok.get(0).nev.contains("Kerámia"));
    }

    @Test
    void helyisegOradijHaNagyobbMintNulla() {
        GipszNorma norma = falNorma();
        GipszFelulet felulet = new GipszFelulet();
        felulet.normaId = norma.id;
        felulet.mennyisegKezi = 10d;
        GipszHelyiseg helyiseg = new GipszHelyiseg();
        helyiseg.oradij = 16_000d;
        helyiseg.feluletek.add(felulet);
        GipszArajanlat ajanlat = new GipszArajanlat();
        ajanlat.oradij = 10_000d;
        ajanlat.haszonKezi = true;
        ajanlat.haszonSzazalek = 0;
        ajanlat.helyisegek.add(helyiseg);
        GipszSorEredmeny sor = GipszSzamitas.szamol(ajanlat, new GipszBeallitas(), List.of(norma)).sorok.get(0);
        assertEquals(9.5d, sor.ora, 1e-9);
        assertEquals(16_000d, sor.oradij, 0.001);
        assertEquals(152_000d, sor.munkadij, 0.001);
    }

    @Test
    void m3BetonMeret2Szabaly() {
        GipszNorma norma = new GipszNorma();
        norma.id = SzakagiAzon.kalkulacioId(108);
        norma.szakagi = true;
        norma.szakag = SzakagiAzon.SZAKAG_KOMUVES;
        norma.kod = "KM-BETON-SAV";
        norma.nev = "Sávalap betonozása";
        norma.egyseg = "m3";
        norma.oraPerEgyseg = 1.10;
        norma.hulladekSajat = true;

        GipszFelulet ketto = new GipszFelulet();
        ketto.normaId = norma.id;
        ketto.hosszM = 4;
        ketto.magassagM = 2.5;
        GipszHelyiseg h1 = new GipszHelyiseg();
        h1.feluletek.add(ketto);
        GipszArajanlat a1 = new GipszArajanlat();
        a1.oradij = 10_000;
        a1.haszonKezi = true;
        a1.helyisegek.add(h1);
        assertEquals(10d, GipszSzamitas.szamol(a1, new GipszBeallitas(), List.of(norma)).sorok.get(0).mennyiseg, 1e-9);

        GipszFelulet egy = new GipszFelulet();
        egy.normaId = norma.id;
        egy.hosszM = 10;
        egy.magassagM = 0;
        GipszHelyiseg h2 = new GipszHelyiseg();
        h2.feluletek.add(egy);
        GipszArajanlat a2 = new GipszArajanlat();
        a2.oradij = 10_000;
        a2.haszonKezi = true;
        a2.helyisegek.add(h2);
        assertEquals(10d, GipszSzamitas.szamol(a2, new GipszBeallitas(), List.of(norma)).sorok.get(0).mennyiseg, 1e-9);
    }

    @Test
    void komuvesBetoltodikAFoldmunkaMellettEsMasodikFutasNemDuplaz() throws Exception {
        FoSzal.Mysql mysql;
        try {
            mysql = new FoSzal.Mysql(null);
        } catch (RuntimeException ex) {
            return;
        }
        if (mysql == null || !mysql.kapcsolatElerheto()) {
            return;
        }
        SzakagiTarolo tarolo = new SzakagiTarolo(mysql);
        tarolo.biztosit();

        int foldElotte;
        int komuvesElotte;
        int anyagKomuves;
        String miniNev;
        try (Connection conn = mysql.getConnection(); Statement st = conn.createStatement()) {
            foldElotte = szam(st, "SELECT COUNT(*) FROM szakagi_norma WHERE szakag='Gépi földmunka'");
            komuvesElotte = szam(st, "SELECT COUNT(*) FROM szakagi_norma WHERE szakag='Kőműves'");
            anyagKomuves = szam(st, "SELECT COUNT(*) FROM szakagi_anyag WHERE szakag='Kőműves'");
            miniNev = szoveg(st, "SELECT nev FROM szakagi_norma WHERE szakag='Gépi földmunka' AND kod='GF-FEL-MINI'");
        }
        assertTrue(foldElotte >= 43, "A gépi földmunka katalógus hiányzik.");
        assertEquals("Minikotró felvonulás", miniNev);
        assertEquals(54, komuvesElotte);
        assertEquals(28, anyagKomuves);

        tarolo.ujraBiztositTesztnek();
        try (Connection conn = mysql.getConnection(); Statement st = conn.createStatement()) {
            assertEquals(foldElotte, szam(st, "SELECT COUNT(*) FROM szakagi_norma WHERE szakag='Gépi földmunka'"));
            assertEquals(54, szam(st, "SELECT COUNT(*) FROM szakagi_norma WHERE szakag='Kőműves'"));
            assertEquals(28, szam(st, "SELECT COUNT(*) FROM szakagi_anyag WHERE szakag='Kőműves'"));
            assertEquals(miniNev, szoveg(st,
                    "SELECT nev FROM szakagi_norma WHERE szakag='Gépi földmunka' AND kod='GF-FEL-MINI'"));
            assertEquals(20, szam(st, "SELECT COUNT(*) FROM szakagi_anyag_ar ar "
                    + "INNER JOIN szakagi_anyag a ON a.id=ar.anyag_id "
                    + "WHERE a.szakag='Kőműves' AND ar.internetes=1 AND ar.aktiv=1"));
            assertEquals(1, szam(st, "SELECT COUNT(*) FROM szakagi_norma WHERE szakag='Kőműves' AND kod='KM-ESZTRICH'"));
            assertEquals(1, szam(st, "SELECT COUNT(*) FROM szakagi_norma WHERE szakag='Kőműves' AND kod='KM-ALJZAT'"));
            assertEquals(0, szam(st, "SELECT COUNT(*) FROM szakagi_anyag_ar ar "
                    + "INNER JOIN szakagi_anyag a ON a.id=ar.anyag_id "
                    + "WHERE a.cikkszam IN ('BET-C12','BET-C20','BET-C25','ZSALU-DESZKA','ELVEDO','KEM-REND','PARKANY','KUSZOB') "
                    + "AND ar.aktiv=1"));
            assertEquals(6, szam(st, "SELECT COUNT(*) FROM szakagi_anyag_ar WHERE anyag_id BETWEEN 1 AND 6 AND aktiv=1"));
            try (ResultSet rs = st.executeQuery(
                    "SELECT a.cikkszam FROM szakagi_anyag a WHERE a.szakag='Kőműves' AND a.id < 101")) {
                assertFalse(rs.next(), "Kőműves anyag nem kerülhet a földmunka azonosítósávjába.");
            }
        }

        List<SzakagiNorma> normak = tarolo.normak(true);
        Set<String> szakagak = new LinkedHashSet<>();
        boolean pth = false;
        boolean szerbeton = false;
        for (SzakagiNorma n : normak) {
            szakagak.add(n.szakag);
            if ("KM-FAL-PTH30".equals(n.kod)) {
                pth = true;
                assertEquals(SzakagiAzon.SZAKAG_KOMUVES, n.szakag);
                assertFalse(n.anyagok.isEmpty());
                assertFalse(n.anyagok.get(0).arHianyzik);
                GipszNorma g = SzakagiTarolo.mintGipsz(n);
                assertTrue(g.anyagok.get(0).fuggetlen);
                assertNull(g.anyagok.get(0).termekId);
            }
            if ("KM-SZERBET".equals(n.kod)) {
                szerbeton = true;
                assertFalse(n.anyagok.isEmpty());
                assertTrue(n.anyagok.get(0).arHianyzik);
            }
        }
        assertTrue(szakagak.contains(SzakagiAzon.SZAKAG_GEPI_FOLDMUNKA));
        assertTrue(szakagak.contains(SzakagiAzon.SZAKAG_KOMUVES));
        assertTrue(pth);
        assertTrue(szerbeton);

        List<GipszNorma> faForras = new ArrayList<>();
        GipszNorma gipsz = new GipszNorma();
        gipsz.id = 1;
        gipsz.kod = "GIPSZ";
        gipsz.nev = "Gipsz";
        gipsz.eszkozKategoria = "Gipszkartonszerelés / Egyéb";
        faForras.add(gipsz);
        faForras.addAll(tarolo.normakMintGipsz());
        DefaultMutableTreeNode gyoker = KalkulacioNormaFa.gyoker(faForras, "");
        List<String> elso = KalkulacioNormaFa.gyerekCimek(gyoker);
        assertTrue(elso.contains("Gipszkartonszerelés"));
        assertTrue(elso.contains("Gépi földmunka"));
        assertTrue(elso.contains("Kőműves"));
        assertNotNull(KalkulacioNormaFa.keresUt(gyoker, "Kőműves", "Függőleges teherhordó", "KM-FAL-PTH30"));
        assertNotNull(KalkulacioNormaFa.keresUt(gyoker, "Kőműves", "Vízszintes szerkezet és aljzat", "KM-ESZTRICH"));
        assertNotNull(KalkulacioNormaFa.keresUt(gyoker, "Kőműves", "Vízszintes szerkezet és aljzat", "KM-ALJZAT"));
        assertNotNull(KalkulacioNormaFa.keresUt(gyoker, "Gépi földmunka", "Felvonulás és gép", "GF-FEL-MINI"));
    }

    private static int szam(Statement st, String sql) throws Exception {
        try (ResultSet rs = st.executeQuery(sql)) {
            return rs.next() ? rs.getInt(1) : 0;
        }
    }

    private static String szoveg(Statement st, String sql) throws Exception {
        try (ResultSet rs = st.executeQuery(sql)) {
            return rs.next() ? rs.getString(1) : "";
        }
    }

    private static SzakagiNorma foldMinta() {
        SzakagiNorma n = new SzakagiNorma();
        n.id = 1;
        n.szakag = SzakagiAzon.SZAKAG_GEPI_FOLDMUNKA;
        n.kategoria = "Felvonulás és gép";
        n.kod = "GF-FEL-MINI";
        n.nev = "Minikotró felvonulás";
        n.egyseg = "tétel";
        n.oraPerEgyseg = 3.50;
        return n;
    }

    private static List<GipszNorma> komuvesMintak() {
        List<GipszNorma> lista = new ArrayList<>();
        lista.add(SzakagiTarolo.mintGipsz(minta(101, "Felvonulás és előkészítés", "KM-FEL-SZERSZ", "tétel", 4.00)));
        lista.add(SzakagiTarolo.mintGipsz(minta(105, "Alap és lábazat", "KM-SZERBET", "m3", 0.90)));
        lista.add(falNorma());
        lista.add(SzakagiTarolo.mintGipsz(minta(131, "Válaszfal és kémény", "KM-VAL-10", "m2", 0.70)));
        lista.add(SzakagiTarolo.mintGipsz(minta(136, "Vízszintes szerkezet és aljzat", "KM-FOD-E", "m2", 0.85)));
        lista.add(SzakagiTarolo.mintGipsz(minta(141, "Vakolás", "KM-VAK-BEL", "m2", 0.45)));
        lista.add(SzakagiTarolo.mintGipsz(minta(146, "Nyílászáró és extra", "KM-NYIL-BEFAL", "fm", 0.40)));
        lista.add(SzakagiTarolo.mintGipsz(minta(150, "Anyagmozgatás", "KM-MOZG", "t", 0.80)));
        return lista;
    }

    private static GipszNorma falNorma() {
        SzakagiNorma n = minta(120, "Függőleges teherhordó", "KM-FAL-PTH30", "m2", 0.95);
        n.nev = "Külső teherhordó fal 30 cm kerámia";
        SzakagiNormaAnyag pth = new SzakagiNormaAnyag();
        pth.anyagId = 109;
        pth.anyagNev = "Kerámia falazóelem 30 cm";
        pth.egyseg = "db";
        pth.mennyisegPerEgyseg = 16;
        pth.veszteseg = 0.05;
        pth.arHianyzik = true;
        n.anyagok.add(pth);
        SzakagiNormaAnyag hab = new SzakagiNormaAnyag();
        hab.anyagId = 116;
        hab.anyagNev = "Falazóhabarcs";
        hab.egyseg = "kg";
        hab.mennyisegPerEgyseg = 22;
        hab.veszteseg = 0.05;
        hab.arHianyzik = true;
        n.anyagok.add(hab);
        return SzakagiTarolo.mintGipsz(n);
    }

    private static SzakagiNorma minta(int id, String kat, String kod, String egyseg, double ora) {
        SzakagiNorma n = new SzakagiNorma();
        n.id = id;
        n.szakag = SzakagiAzon.SZAKAG_KOMUVES;
        n.kategoria = kat;
        n.kod = kod;
        n.nev = kod;
        n.egyseg = egyseg;
        n.oraPerEgyseg = ora;
        n.aktiv = true;
        return n;
    }
}
