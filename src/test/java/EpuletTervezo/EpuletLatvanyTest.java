package EpuletTervezo;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.net.http.HttpTimeoutException;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Base64;
import java.util.List;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class EpuletLatvanyTest {

    private static final String TARTO = "A fal, az ablak, az ajtó, a tető és a helyiség kontúrja "
            + "maradjon a képen ott, ahol a szín- és a mélységkép mutatja.";
    private static final String KULCS = "latvany-teszt-kulcs-NE-KERULJON-VALASZBA";
    private static final byte[] PNG = Base64.getDecoder().decode(
            "iVBORw0KGgoAAAANSUhEUgAAAAEAAAABCAYAAAAfFcSJAAAADUlEQVR42mP8z8BQDwAEhQGAhKmMIQAAAABJRU5ErkJggg==");

    @Test
    void uresKulcsNemHiv() {
        int[] hiv = {0};
        EpuletLatvany.Halozat halo = (url, modszer, xKey, json) -> {
            hiv[0]++;
            return new EpuletLatvany.Valasz(500, new byte[0]);
        };
        EpuletLatvany.Eredmeny ures = EpuletLatvany.keszit("  ", "aa", "bb", "cc", TARTO, halo);
        EpuletLatvany.Eredmeny nulla = EpuletLatvany.keszit(null, "aa", "bb", "cc", TARTO, halo);
        assertEquals("Nincs látványterv-kulcs.", ures.hiba);
        assertEquals("Nincs látványterv-kulcs.", nulla.hiba);
        assertEquals(400, ures.status);
        assertNull(ures.png);
        assertEquals(0, hiv[0]);
        assertFalse(ures.hiba.contains(KULCS));
    }

    @Test
    void hamisHalozatTartoMondatEsPng() throws Exception {
        ObjectMapper mapper = new ObjectMapper();
        List<String> promptok = new ArrayList<>();
        List<String> kulcsok = new ArrayList<>();
        List<String> kepek = new ArrayList<>();
        String[] mintaKulcs = {KULCS};
        EpuletLatvany.Halozat halo = (url, modszer, xKey, json) -> {
            if ("POST".equals(modszer)) {
                assertEquals("https://api.bfl.ai/v1/flux-2-max", url);
                assertEquals(KULCS, xKey);
                assertFalse(json.contains(KULCS));
                JsonNode root = mapper.readTree(json);
                promptok.add(root.path("prompt").asText());
                kulcsok.add(xKey);
                kepek.add(root.path("input_image").asText());
                kepek.add(root.path("input_image_2").asText());
                kepek.add(root.path("input_image_3").asText());
                assertEquals("png", root.path("output_format").asText());
                assertFalse(root.path("prompt_upsampling").asBoolean(true));
                assertFalse(root.path("input_image").asText().contains("data:"));
                String body = "{\"id\":\"1\",\"polling_url\":\"https://api.bfl.ai/v1/get_result?id=1\"}";
                return new EpuletLatvany.Valasz(200, body.getBytes(StandardCharsets.UTF_8));
            }
            if (url.contains("get_result")) {
                assertEquals(KULCS, xKey);
                String body = "{\"status\":\"Ready\",\"result\":{\"sample\":\"https://delivery.bfl.ai/minta.png\"}}";
                return new EpuletLatvany.Valasz(200, body.getBytes(StandardCharsets.UTF_8));
            }
            assertNull(xKey);
            assertFalse(url.contains(KULCS));
            return new EpuletLatvany.Valasz(200, PNG);
        };
        String szoveg = TARTO + " A kert, a napszak, a növény és a dekoráció csak a házon kívül változhat.";
        EpuletLatvany.Eredmeny kesz = EpuletLatvany.keszit(
                KULCS,
                "data:image/png;base64,QUJD",
                "data:image/png;base64,REVG",
                "data:image/png;base64,R0hJ",
                szoveg,
                halo);
        assertArrayEquals(PNG, kesz.png);
        assertNull(kesz.hiba);
        assertEquals(200, kesz.status);
        assertEquals(szoveg, promptok.get(0));
        assertTrue(promptok.get(0).startsWith(TARTO));
        assertEquals(KULCS, kulcsok.get(0));
        assertEquals(List.of("QUJD", "REVG", "R0hJ"), kepek);
        assertFalse(new String(kesz.png, StandardCharsets.ISO_8859_1).contains(KULCS));

        promptok.clear();
        EpuletLatvany.Eredmeny rovid = EpuletLatvany.keszit(KULCS, "QUJD", "REVG", "R0hJ", "Modern udvar.", halo);
        assertTrue(promptok.get(0).startsWith(TARTO));
        assertTrue(promptok.get(0).contains("Modern udvar."));
        assertFalse(promptok.get(0).substring(TARTO.length()).contains(TARTO));
        assertArrayEquals(PNG, rovid.png);
        assertFalse(new String(rovid.png, StandardCharsets.ISO_8859_1).contains(mintaKulcs[0]));
    }

    @Test
    void idotullepesVagyHibasJson() {
        EpuletLatvany.Halozat ido = (url, modszer, xKey, json) -> {
            throw new HttpTimeoutException("lejart");
        };
        EpuletLatvany.Eredmeny lejart = EpuletLatvany.keszit(KULCS, "aa", "bb", "cc", TARTO, ido);
        assertEquals("A látvány nem készült el.", lejart.hiba);
        assertEquals(502, lejart.status);
        assertNull(lejart.png);
        assertFalse(lejart.hiba.contains(KULCS));

        EpuletLatvany.Halozat rossz = (url, modszer, xKey, json) -> {
            if ("POST".equals(modszer)) {
                String body = "{\"id\":\"1\",\"polling_url\":\"https://api.bfl.ai/v1/get_result?id=2\"}";
                return new EpuletLatvany.Valasz(200, body.getBytes(StandardCharsets.UTF_8));
            }
            return new EpuletLatvany.Valasz(200, "{".getBytes(StandardCharsets.UTF_8));
        };
        EpuletLatvany.Eredmeny hibas = EpuletLatvany.keszit(KULCS, "aa", "bb", "cc", TARTO, rossz);
        assertEquals("A látvány nem készült el.", hibas.hiba);
        assertEquals(502, hibas.status);
        assertNull(hibas.png);
        assertFalse(hibas.hiba.contains(KULCS));
    }
}
