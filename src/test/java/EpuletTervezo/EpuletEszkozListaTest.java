package EpuletTervezo;

import java.util.List;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class EpuletEszkozListaTest {

    @Test
    void jsonAKatalogusMezoivelEsGeometriaval() {
        EpuletEszkozLista.Sor fal = new EpuletEszkozLista.Sor(
                12, "CW75 profil", "Gipszkartonszerelés / Válaszfalak", "szerelt", 75.0, "FAL");
        String json = EpuletEszkozLista.json(List.of(fal));
        assertTrue(json.contains("\"id\":12"));
        assertTrue(json.contains("\"name\":\"CW75 profil\""));
        assertTrue(json.contains("\"category\":\"Gipszkartonszerelés / Válaszfalak\""));
        assertTrue(json.contains("\"tipus\":\"szerelt\""));
        assertTrue(json.contains("\"vastagsagMm\":75"));
        assertTrue(json.contains("\"szerep\":\"FAL\""));
        assertTrue(json.contains("\"textura\":null"));
    }

    @Test
    void texturaKulcsAGeometriabol() {
        EpuletEszkozLista.Sor lap = new EpuletEszkozLista.Sor(
                8, "Padlócsempe", "Gipszkartonszerelés / Burkolás", "", null, null);
        lap.textura = "csempe";
        String json = EpuletEszkozLista.json(List.of(lap));
        assertTrue(json.contains("\"textura\":\"csempe\""));
        assertFalse(json.contains("INSERT"));
        assertFalse(json.contains("anyagSzelessegMm"));
    }

    @Test
    void feltoltottAnyagMereteAJsonban() {
        EpuletEszkozLista.Sor lap = new EpuletEszkozLista.Sor(
                8, "Padlóburkolat", "Gipszkartonszerelés / Burkolás", "", null, null);
        lap.anyagSzelessegMm = 150;
        lap.anyagMagassagMm = 900;
        String json = EpuletEszkozLista.json(List.of(lap));
        assertTrue(json.contains("\"anyagSzelessegMm\":150"));
        assertTrue(json.contains("\"anyagMagassagMm\":900"));
    }

    @Test
    void hianyzoGeometriaNull() {
        EpuletEszkozLista.Sor lap = new EpuletEszkozLista.Sor(
                3, "Gipszkarton lap", "Gipszkartonszerelés", "", null, null);
        String json = EpuletEszkozLista.json(List.of(lap));
        assertTrue(json.contains("\"vastagsagMm\":null"));
        assertTrue(json.contains("\"szerep\":null"));
        assertTrue(json.contains("\"textura\":null"));
        assertFalse(json.contains("CW75"));
    }

    @Test
    void uresListaObjektum() {
        assertTrue(EpuletEszkozLista.json(List.of()).contains("\"eszkozok\":[]"));
        assertTrue(EpuletEszkozLista.jsonValasz(null).contains("\"eszkozok\":[]"));
    }

    @Test
    void termekKatalogusIdElkulonulAzEszkoztol() {
        assertTrue(EpuletEszkozLista.termekKatalogusId(4626) == -4626);
        assertTrue(EpuletEszkozLista.termekKatalogusId(8) == -8);
        assertTrue(EpuletEszkozLista.termekKatalogusId(8) != 8);
        assertTrue(EpuletEszkozLista.termekKatalogusId(0) == 0);
        assertTrue(EpuletEszkozLista.padloBurkolatKategoria("Hideg burkolati lapok"));
        assertTrue(EpuletEszkozLista.padloBurkolatKategoria("Melegburkolati lapok"));
        assertFalse(EpuletEszkozLista.padloBurkolatKategoria("Fugák"));
        assertFalse(EpuletEszkozLista.padloBurkolatKategoria("Bronz"));
        assertTrue(EpuletEszkozLista.burkolasiAg("Burkolási anyagok / Hideg burkolati lapok"));
    }

    @Test
    void termekBurkolatJsonNemEszkozId() {
        EpuletEszkozLista.Sor lap = new EpuletEszkozLista.Sor(
                EpuletEszkozLista.termekKatalogusId(4626),
                "MARAZZI TREVERKLOOK HONEY burkolat",
                "Burkolási anyagok / Hideg burkolati lapok",
                "",
                null,
                "burkolat");
        lap.termekId = 4626;
        String json = EpuletEszkozLista.json(List.of(lap));
        assertTrue(json.contains("\"id\":-4626"));
        assertTrue(json.contains("\"termekId\":4626"));
        assertTrue(json.contains("\"name\":\"MARAZZI TREVERKLOOK HONEY burkolat\""));
        assertTrue(json.contains("\"szerep\":\"burkolat\""));
        assertFalse(json.contains("\"id\":4626"));
        assertFalse(json.contains("INSERT"));
        assertFalse(json.contains("anyagSzelessegMm"));
    }
}
