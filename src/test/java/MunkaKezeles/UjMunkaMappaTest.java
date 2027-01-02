package MunkaKezeles;

import java.io.File;
import java.nio.file.Files;
import java.nio.file.Path;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Meglévő munkamappa választásakor nem készül új könyvtár;
 * választás nélkül a szokásos új mappa jön létre.
 */
class UjMunkaMappaTest {

    @TempDir
    Path temp;

    @Test
    void meglevoMappaValasztasakorNemHozLetreUjat() throws Exception {
        Path oneDrive = temp.resolve("drive");
        Path general = oneDrive.resolve("Munkák").resolve("Sajat");
        Path meglevo = general.resolve("Regi_munka");
        Files.createDirectories(meglevo);
        Files.writeString(meglevo.resolve("adat.txt"), "megvan");

        UjMunkaMappa.Dontes dontes = UjMunkaMappa.dontes(
                oneDrive.toString(), "Sajat", "Uj_nev", meglevo.toFile());

        assertFalse(dontes.letrehoz);
        assertEquals("Regi_munka", dontes.mappaNev);
        assertEquals(meglevo.toFile().getAbsoluteFile(), dontes.celMappa.getAbsoluteFile());

        UjMunkaMappa.alkalmaz(dontes);

        assertTrue(Files.isDirectory(meglevo));
        assertTrue(Files.exists(meglevo.resolve("adat.txt")));
        assertFalse(Files.exists(general.resolve("Uj_nev")));
        try (var lista = Files.list(general)) {
            assertEquals(1, lista.count());
        }
    }

    @Test
    void valasztasNelkulAzUjMappaLetrejon() throws Exception {
        Path oneDrive = temp.resolve("drive");
        Path general = oneDrive.resolve("Munkák").resolve("Sajat");
        Files.createDirectories(general);

        UjMunkaMappa.Dontes dontes = UjMunkaMappa.dontes(
                oneDrive.toString(), "Sajat", "Uj_munka", null);

        assertTrue(dontes.letrehoz);
        assertEquals("Uj_munka", dontes.mappaNev);
        UjMunkaMappa.alkalmaz(dontes);

        File vart = UjMunkaMappa.ujMappaUtvonal(oneDrive.toString(), "Sajat", "Uj_munka");
        assertTrue(vart.isDirectory());
    }

    @Test
    void nemLetezoKivalasztasUjMappatKer() {
        UjMunkaMappa.Dontes dontes = UjMunkaMappa.dontes(
                temp.toString(), "Sajat", "Uj_munka", temp.resolve("nincs").toFile());
        assertTrue(dontes.letrehoz);
        assertEquals("Uj_munka", dontes.mappaNev);
    }
}
