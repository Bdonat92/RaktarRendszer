package EpuletTervezo;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.util.List;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.pdmodel.PDPage;
import org.apache.pdfbox.pdmodel.PDPageContentStream;
import org.apache.pdfbox.pdmodel.common.PDRectangle;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class EpuletPdfVonalakTest {

    @Test
    void teglalapNegyEgyeneseAzElsoOldalon() throws Exception {
        byte[] pdf;
        try (PDDocument doc = new PDDocument()) {
            PDPage elso = new PDPage(PDRectangle.A4);
            PDPage masodik = new PDPage(PDRectangle.A4);
            doc.addPage(elso);
            doc.addPage(masodik);
            try (PDPageContentStream cs = new PDPageContentStream(doc, elso)) {
                cs.moveTo(50, 100);
                cs.lineTo(250, 100);
                cs.lineTo(250, 400);
                cs.lineTo(50, 400);
                cs.closePath();
                cs.stroke();
            }
            try (PDPageContentStream cs = new PDPageContentStream(doc, masodik)) {
                cs.moveTo(1, 2);
                cs.lineTo(9, 8);
                cs.stroke();
            }
            pdf = ment(doc);
        }

        List<EpuletPdfVonalak.Vonal> vonalak = EpuletPdfVonalak.elsoOldal(pdf);
        assertEquals(4, vonalak.size());
        vonal(vonalak.get(0), 50, 100, 250, 100);
        vonal(vonalak.get(1), 250, 100, 250, 400);
        vonal(vonalak.get(2), 250, 400, 50, 400);
        vonal(vonalak.get(3), 50, 400, 50, 100);
    }

    @Test
    void teglalapOperatorNegyEl() throws Exception {
        byte[] pdf;
        try (PDDocument doc = new PDDocument()) {
            PDPage oldal = new PDPage(PDRectangle.A4);
            doc.addPage(oldal);
            try (PDPageContentStream cs = new PDPageContentStream(doc, oldal)) {
                cs.addRect(30, 40, 100, 60);
                cs.stroke();
            }
            pdf = ment(doc);
        }

        List<EpuletPdfVonalak.Vonal> vonalak = EpuletPdfVonalak.elsoOldal(pdf);
        assertEquals(4, vonalak.size());
        vonal(vonalak.get(0), 30, 40, 130, 40);
        vonal(vonalak.get(1), 130, 40, 130, 100);
        vonal(vonalak.get(2), 130, 100, 30, 100);
        vonal(vonalak.get(3), 30, 100, 30, 40);
    }

    @Test
    void uresOldalUresLista() throws Exception {
        byte[] pdf;
        try (PDDocument doc = new PDDocument()) {
            doc.addPage(new PDPage(PDRectangle.A4));
            pdf = ment(doc);
        }
        assertTrue(EpuletPdfVonalak.elsoOldal(pdf).isEmpty());

        byte[] oldalNelkul;
        try (PDDocument doc = new PDDocument()) {
            oldalNelkul = ment(doc);
        }
        assertTrue(EpuletPdfVonalak.elsoOldal(oldalNelkul).isEmpty());
    }

    @Test
    void kitoltottTeglalapStrokeNelkulNegyEl() throws Exception {
        byte[] pdf;
        try (PDDocument doc = new PDDocument()) {
            PDPage oldal = new PDPage(PDRectangle.A4);
            doc.addPage(oldal);
            try (PDPageContentStream cs = new PDPageContentStream(doc, oldal)) {
                cs.addRect(10, 20, 80, 40);
                cs.fill();
            }
            pdf = ment(doc);
        }

        List<EpuletPdfVonalak.Vonal> vonalak = EpuletPdfVonalak.elsoOldal(pdf);
        assertEquals(4, vonalak.size());
        vonal(vonalak.get(0), 10, 20, 90, 20, 0.5);
        vonal(vonalak.get(1), 90, 20, 90, 60, 0.5);
        vonal(vonalak.get(2), 90, 60, 10, 60, 0.5);
        vonal(vonalak.get(3), 10, 60, 10, 20, 0.5);
    }

    @Test
    void zartNegyEgyenesKitolteseNegyEl() throws Exception {
        byte[] pdf;
        try (PDDocument doc = new PDDocument()) {
            PDPage oldal = new PDPage(PDRectangle.A4);
            doc.addPage(oldal);
            try (PDPageContentStream cs = new PDPageContentStream(doc, oldal)) {
                cs.moveTo(15, 25);
                cs.lineTo(115, 25);
                cs.lineTo(115, 85);
                cs.lineTo(15, 85);
                cs.closePath();
                cs.fill();
            }
            pdf = ment(doc);
        }

        List<EpuletPdfVonalak.Vonal> vonalak = EpuletPdfVonalak.elsoOldal(pdf);
        assertEquals(4, vonalak.size());
        vonal(vonalak.get(0), 15, 25, 115, 25);
        vonal(vonalak.get(1), 115, 25, 115, 85);
        vonal(vonalak.get(2), 115, 85, 15, 85);
        vonal(vonalak.get(3), 15, 85, 15, 25);
    }

    @Test
    void fillEsStrokeUgyanazAzElEgyszer() throws Exception {
        byte[] kozel;
        try (PDDocument doc = new PDDocument()) {
            PDPage oldal = new PDPage(PDRectangle.A4);
            doc.addPage(oldal);
            try (PDPageContentStream cs = new PDPageContentStream(doc, oldal)) {
                cs.addRect(10, 20, 100, 50);
                cs.fill();
                cs.addRect(10.5f, 20, 100, 50);
                cs.stroke();
            }
            kozel = ment(doc);
        }
        List<EpuletPdfVonalak.Vonal> egyszer = EpuletPdfVonalak.elsoOldal(kozel);
        assertEquals(4, egyszer.size());
        vonal(egyszer.get(0), 10, 20, 110, 20, 0.5);
        vonal(egyszer.get(1), 110, 20, 110, 70, 0.5);
        vonal(egyszer.get(2), 110, 70, 10, 70, 0.5);
        vonal(egyszer.get(3), 10, 70, 10, 20, 0.5);

        byte[] tavol;
        try (PDDocument doc = new PDDocument()) {
            PDPage oldal = new PDPage(PDRectangle.A4);
            doc.addPage(oldal);
            try (PDPageContentStream cs = new PDPageContentStream(doc, oldal)) {
                cs.addRect(10, 20, 100, 50);
                cs.fill();
                cs.addRect(11.5f, 20, 100, 50);
                cs.stroke();
            }
            tavol = ment(doc);
        }
        assertEquals(8, EpuletPdfVonalak.elsoOldal(tavol).size());

        byte[] egyUt;
        try (PDDocument doc = new PDDocument()) {
            PDPage oldal = new PDPage(PDRectangle.A4);
            doc.addPage(oldal);
            try (PDPageContentStream cs = new PDPageContentStream(doc, oldal)) {
                cs.addRect(30, 40, 100, 60);
                cs.fillAndStroke();
            }
            egyUt = ment(doc);
        }
        assertEquals(4, EpuletPdfVonalak.elsoOldal(egyUt).size());
    }

    @Test
    void haromEgyenesKitolteseZaroEllel() throws Exception {
        byte[] pdf;
        try (PDDocument doc = new PDDocument()) {
            PDPage oldal = new PDPage(PDRectangle.A4);
            doc.addPage(oldal);
            try (PDPageContentStream cs = new PDPageContentStream(doc, oldal)) {
                cs.moveTo(50, 100);
                cs.lineTo(250, 100);
                cs.lineTo(250, 400);
                cs.lineTo(50, 400);
                cs.fill();
            }
            pdf = ment(doc);
        }

        List<EpuletPdfVonalak.Vonal> vonalak = EpuletPdfVonalak.elsoOldal(pdf);
        assertEquals(4, vonalak.size());
        vonal(vonalak.get(0), 50, 100, 250, 100, 0.5);
        vonal(vonalak.get(1), 250, 100, 250, 400, 0.5);
        vonal(vonalak.get(2), 250, 400, 50, 400, 0.5);
        vonal(vonalak.get(3), 50, 400, 50, 100, 0.5);
    }

    @Test
    void ketSzomszedosKitoltesKozosEleKetszer() throws Exception {
        byte[] pdf;
        try (PDDocument doc = new PDDocument()) {
            PDPage oldal = new PDPage(PDRectangle.A4);
            doc.addPage(oldal);
            try (PDPageContentStream cs = new PDPageContentStream(doc, oldal)) {
                cs.addRect(10, 20, 100, 50);
                cs.fill();
                cs.addRect(110, 20, 100, 50);
                cs.fill();
            }
            pdf = ment(doc);
        }

        List<EpuletPdfVonalak.Vonal> vonalak = EpuletPdfVonalak.elsoOldal(pdf);
        assertEquals(8, vonalak.size());
        assertEquals(2, azonosElDb(vonalak, 110, 20, 110, 70, 0.5));
        assertEquals(1, azonosElDb(vonalak, 10, 20, 110, 20, 0.5));
    }

    @Test
    void nyitottStrokeMegmarad() throws Exception {
        byte[] pdf;
        try (PDDocument doc = new PDDocument()) {
            PDPage oldal = new PDPage(PDRectangle.A4);
            doc.addPage(oldal);
            try (PDPageContentStream cs = new PDPageContentStream(doc, oldal)) {
                cs.moveTo(5, 6);
                cs.lineTo(50, 6);
                cs.lineTo(50, 40);
                cs.stroke();
            }
            pdf = ment(doc);
        }
        List<EpuletPdfVonalak.Vonal> vonalak = EpuletPdfVonalak.elsoOldal(pdf);
        assertEquals(2, vonalak.size());
        vonal(vonalak.get(0), 5, 6, 50, 6);
        vonal(vonalak.get(1), 50, 6, 50, 40);
    }

    @Test
    void kitoltesEsGorbeNemVonal() throws Exception {
        // A kitöltött téglalap négy él. A háromszög kitöltés és a Bézier stroke nem él.
        byte[] pdf;
        try (PDDocument doc = new PDDocument()) {
            PDPage oldal = new PDPage(PDRectangle.A4);
            doc.addPage(oldal);
            try (PDPageContentStream cs = new PDPageContentStream(doc, oldal)) {
                cs.addRect(10, 20, 80, 40);
                cs.fill();
                cs.moveTo(0, 0);
                cs.lineTo(40, 0);
                cs.lineTo(0, 30);
                cs.closePath();
                cs.fill();
                cs.moveTo(0, 0);
                cs.curveTo(10, 50, 40, 50, 50, 0);
                cs.stroke();
            }
            pdf = ment(doc);
        }
        List<EpuletPdfVonalak.Vonal> vonalak = EpuletPdfVonalak.elsoOldal(pdf);
        assertEquals(4, vonalak.size());
        vonal(vonalak.get(0), 10, 20, 90, 20);
        vonal(vonalak.get(1), 90, 20, 90, 60);
        vonal(vonalak.get(2), 90, 60, 10, 60);
        vonal(vonalak.get(3), 10, 60, 10, 20);
    }

    @Test
    void hibasBajtokMagyarUzenet() {
        assertEquals("A PDF nem olvasható.",
                assertThrows(IOException.class, () -> EpuletPdfVonalak.elsoOldal(null)).getMessage());
        assertEquals("A PDF nem olvasható.",
                assertThrows(IOException.class, () -> EpuletPdfVonalak.elsoOldal(new byte[0])).getMessage());
        assertEquals("A PDF nem olvasható.",
                assertThrows(IOException.class, () -> EpuletPdfVonalak.elsoOldal(new byte[] {1, 2, 3, 4})).getMessage());
    }

    private static int azonosElDb(List<EpuletPdfVonalak.Vonal> vonalak, double x1, double y1, double x2,
            double y2, double tures) {
        int db = 0;
        for (EpuletPdfVonalak.Vonal vonal : vonalak) {
            boolean egyenes = kozel(vonal.x1, x1, tures) && kozel(vonal.y1, y1, tures)
                    && kozel(vonal.x2, x2, tures) && kozel(vonal.y2, y2, tures);
            boolean forditott = kozel(vonal.x1, x2, tures) && kozel(vonal.y1, y2, tures)
                    && kozel(vonal.x2, x1, tures) && kozel(vonal.y2, y1, tures);
            if (egyenes || forditott) {
                db++;
            }
        }
        return db;
    }

    private static boolean kozel(double a, double b, double tures) {
        return Math.abs(a - b) <= tures;
    }

    private static void vonal(EpuletPdfVonalak.Vonal vonal, double x1, double y1, double x2, double y2) {
        vonal(vonal, x1, y1, x2, y2, 0.01);
    }

    private static void vonal(EpuletPdfVonalak.Vonal vonal, double x1, double y1, double x2, double y2,
            double tures) {
        assertEquals(x1, vonal.x1, tures);
        assertEquals(y1, vonal.y1, tures);
        assertEquals(x2, vonal.x2, tures);
        assertEquals(y2, vonal.y2, tures);
    }

    private static byte[] ment(PDDocument doc) throws IOException {
        ByteArrayOutputStream ki = new ByteArrayOutputStream();
        doc.save(ki);
        return ki.toByteArray();
    }
}
