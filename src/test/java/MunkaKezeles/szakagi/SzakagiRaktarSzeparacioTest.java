package MunkaKezeles.szakagi;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.stream.Stream;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** A szakági anyag nem kerülhet a raktári termekek / eszkoz_termekek / termek_arak táblákba. */
class SzakagiRaktarSzeparacioTest {

    @Test
    void szakagiKodNemIrRaktariTablat() throws IOException {
        Path gyoker = Path.of("src/main/java/MunkaKezeles/szakagi");
        assertTrue(Files.isDirectory(gyoker), "A szakági csomag hiányzik.");
        try (Stream<Path> fajlok = Files.walk(gyoker)) {
            fajlok.filter(p -> p.toString().endsWith(".java")).forEach(p -> {
                try {
                    String szoveg = Files.readString(p, StandardCharsets.UTF_8).toLowerCase();
                    assertFalse(szoveg.contains("insert into termekek"), p.toString());
                    assertFalse(szoveg.contains("insert into eszkoz_termekek"), p.toString());
                    assertFalse(szoveg.contains("insert into termek_arak"), p.toString());
                    assertFalse(szoveg.contains("from termekek"), p.toString());
                    assertFalse(szoveg.contains("update termekek"), p.toString());
                } catch (IOException ex) {
                    throw new RuntimeException(ex);
                }
            });
        }
        String sql = Files.readString(Path.of("src/main/resources/sql/szakagi_gepi_foldmunka_katalogus.sql"),
                StandardCharsets.UTF_8).toLowerCase();
        assertTrue(sql.contains("insert into szakagi_anyag"));
        assertTrue(sql.contains("insert into szakagi_norma"));
        assertFalse(sql.contains("termekek"));
        assertFalse(sql.contains("eszkozok"));
        String arSql = Files.readString(Path.of("src/main/resources/sql/szakagi_gepi_foldmunka_arak.sql"),
                StandardCharsets.UTF_8).toLowerCase();
        assertTrue(arSql.contains("insert into szakagi_anyag_ar"));
        assertFalse(arSql.contains("termekek"));
        assertFalse(arSql.contains("termek_arak"));
        String komuves = Files.readString(Path.of("src/main/resources/sql/szakagi_komuves_katalogus.sql"),
                StandardCharsets.UTF_8).toLowerCase();
        assertTrue(komuves.contains("insert into szakagi_anyag"));
        assertTrue(komuves.contains("insert into szakagi_norma"));
        assertTrue(komuves.contains("insert into szakagi_norma_anyag"));
        assertFalse(komuves.contains("insert into szakagi_anyag_ar"));
        assertFalse(komuves.contains("termekek"));
        assertFalse(komuves.contains("eszkozok"));
        assertFalse(komuves.contains("termek_arak"));
        String komuvesAr = Files.readString(Path.of("src/main/resources/sql/szakagi_komuves_arak.sql"),
                StandardCharsets.UTF_8).toLowerCase();
        assertTrue(komuvesAr.contains("insert into szakagi_anyag_ar"));
        assertTrue(komuvesAr.contains("where not exists"));
        assertFalse(komuvesAr.contains("termekek"));
        assertFalse(komuvesAr.contains("termek_arak"));
        assertFalse(komuvesAr.contains("anyag_id=101"));
        assertFalse(komuvesAr.contains("anyag_id=124"));
        assertFalse(komuvesAr.contains("anyag_id=1)"));
        String nyilaszaro = Files.readString(Path.of("src/main/resources/sql/szakagi_nyilaszaro_katalogus.sql"),
                StandardCharsets.UTF_8).toLowerCase();
        assertTrue(nyilaszaro.contains("insert into szakagi_anyag"));
        assertTrue(nyilaszaro.contains("insert into szakagi_norma"));
        assertTrue(nyilaszaro.contains("insert into szakagi_norma_anyag"));
        assertFalse(nyilaszaro.contains("insert into szakagi_anyag_ar"));
        assertFalse(nyilaszaro.contains("termekek"));
        assertFalse(nyilaszaro.contains("eszkozok"));
        assertFalse(nyilaszaro.contains("termek_arak"));
        String nyilaszaroAr = Files.readString(Path.of("src/main/resources/sql/szakagi_nyilaszaro_arak.sql"),
                StandardCharsets.UTF_8).toLowerCase();
        assertTrue(nyilaszaroAr.contains("insert into szakagi_anyag_ar"));
        assertTrue(nyilaszaroAr.contains("where not exists"));
        assertTrue(nyilaszaroAr.contains("update szakagi_anyag_ar"));
        assertTrue(nyilaszaroAr.contains("kezi=0"));
        assertFalse(nyilaszaroAr.contains("termekek"));
        assertFalse(nyilaszaroAr.contains("termek_arak"));
        assertFalse(nyilaszaroAr.contains("anyag_id=1)"));
        assertFalse(nyilaszaroAr.contains("anyag_id=101"));
        ellenorizTetosSql("szakagi_acs_katalogus.sql", "szakagi_acs_arak.sql");
        ellenorizTetosSql("szakagi_tetofedes_katalogus.sql", "szakagi_tetofedes_arak.sql");
        ellenorizTetosSql("szakagi_badogozas_katalogus.sql", "szakagi_badogozas_arak.sql");
        ellenorizTetosSql("szakagi_szigeteles_katalogus.sql", "szakagi_szigeteles_arak.sql");
        ellenorizTetosSql("szakagi_epuletgepeszet_katalogus.sql", "szakagi_epuletgepeszet_arak.sql");
        String esztrich = Files.readString(Path.of("src/main/resources/sql/szakagi_komuves_esztrich.sql"),
                StandardCharsets.UTF_8).toLowerCase();
        assertTrue(esztrich.contains("km-esztrich"));
        assertTrue(esztrich.contains("where not exists"));
        assertFalse(esztrich.contains("termekek"));
        assertFalse(esztrich.contains("km-aljzat"));
    }

    private static void ellenorizTetosSql(String katalogusNev, String arNev) throws IOException {
        String katalogus = Files.readString(Path.of("src/main/resources/sql/" + katalogusNev),
                StandardCharsets.UTF_8).toLowerCase();
        assertTrue(katalogus.contains("insert into szakagi_anyag"));
        assertTrue(katalogus.contains("insert into szakagi_norma"));
        assertTrue(katalogus.contains("insert into szakagi_norma_anyag"));
        assertFalse(katalogus.contains("insert into szakagi_anyag_ar"));
        assertFalse(katalogus.contains("termekek"));
        assertFalse(katalogus.contains("eszkozok"));
        assertFalse(katalogus.contains("termek_arak"));
        String ar = Files.readString(Path.of("src/main/resources/sql/" + arNev),
                StandardCharsets.UTF_8).toLowerCase();
        assertTrue(ar.contains("insert into szakagi_anyag_ar"));
        assertTrue(ar.contains("where not exists"));
        assertFalse(ar.contains("termekek"));
        assertFalse(ar.contains("termek_arak"));
        assertFalse(ar.contains("anyag_id=1)"));
        assertFalse(ar.contains("anyag_id=101"));
        assertFalse(ar.contains("anyag_id=201"));
    }
}
