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
    }

    @Test
    void hianyzoGeometriaNull() {
        EpuletEszkozLista.Sor lap = new EpuletEszkozLista.Sor(
                3, "Gipszkarton lap", "Gipszkartonszerelés", "", null, null);
        String json = EpuletEszkozLista.json(List.of(lap));
        assertTrue(json.contains("\"vastagsagMm\":null"));
        assertTrue(json.contains("\"szerep\":null"));
        assertFalse(json.contains("CW75"));
    }

    @Test
    void uresListaObjektum() {
        assertTrue(EpuletEszkozLista.json(List.of()).contains("\"eszkozok\":[]"));
        assertTrue(EpuletEszkozLista.jsonValasz(null).contains("\"eszkozok\":[]"));
    }
}
