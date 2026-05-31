package RajzKezeles;

import FoSzal.Funkciok;
import FoSzal.Mysql;
import java.awt.Color;
import java.awt.image.BufferedImage;
import java.io.File;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.pdmodel.PDPage;
import org.apache.pdfbox.pdmodel.PDPageContentStream;
import org.apache.pdfbox.pdmodel.common.PDRectangle;
import org.apache.pdfbox.pdmodel.graphics.image.LosslessFactory;
import org.apache.pdfbox.pdmodel.graphics.image.PDImageXObject;
import org.apache.pdfbox.pdmodel.interactive.action.PDActionGoTo;
import org.apache.pdfbox.pdmodel.interactive.annotation.PDAnnotationLink;
import org.apache.pdfbox.pdmodel.interactive.documentnavigation.destination.PDPageFitDestination;

public final class RajzPdfExporter {

    private static final float MARGO_PT = 24f;
    private static final double DEFAULT_FAL_MAGASSAG_CM = 270.0;
    private static final double FAL_NEZET_EXPORT_SCALE = 3.0;
    private static final double MAX_EXPORT_IMAGE_DIMENSION = 6000.0;

    private RajzPdfExporter() {
    }

    public static final class ExportOptions {
        public final File celFajl;
        public final Set<Integer> exportTipusok;
        public final boolean falNezetOldalak;
        public final boolean falSzamozas;
        public final boolean falIranyCimkek;

        public ExportOptions(File celFajl, Set<Integer> exportTipusok, boolean falNezetOldalak, boolean falSzamozas,
                boolean falIranyCimkek) {
            this.celFajl = celFajl;
            this.exportTipusok = exportTipusok;
            this.falNezetOldalak = falNezetOldalak;
            this.falSzamozas = falSzamozas;
            this.falIranyCimkek = falIranyCimkek;
        }
    }

    /** Egy PDF-oldalra illesztett kép pozíciója (pontban). */
    private static final class ImagePageLayout {
        final PDPage page;
        final float imgX;
        final float imgY;
        final float drawW;
        final float drawH;
        final int imageW;
        final int imageH;

        ImagePageLayout(PDPage page, float imgX, float imgY, float drawW, float drawH, int imageW, int imageH) {
            this.page = page;
            this.imgX = imgX;
            this.imgY = imgY;
            this.drawW = drawW;
            this.drawH = drawH;
            this.imageW = imageW;
            this.imageH = imageH;
        }
    }

    private static final class FalExportSor {
        final int rajzId;
        final int falElemId;
        final double falHosszCm;
        final double falMagassagCm;
        final String sorszam;

        FalExportSor(int rajzId, int falElemId, double falHosszCm, double falMagassagCm, String sorszam) {
            this.rajzId = rajzId;
            this.falElemId = falElemId;
            this.falHosszCm = falHosszCm;
            this.falMagassagCm = falMagassagCm;
            this.sorszam = sorszam;
        }
    }

    public static void export(Tervezo source, ExportOptions options) throws Exception {
        if (source == null || options == null || options.celFajl == null) {
            throw new IllegalArgumentException("Hiányzó PDF export beállítás.");
        }
        int alaprajzId = source.isAlaprajzMod()
                ? Funkciok.SzovegSzamma(source.RajzId)
                : (source.getFalNezetKontext() != null ? source.getFalNezetKontext().alaprajzRajzId() : 0);
        if (alaprajzId <= 0) {
            throw new IllegalStateException("PDF export: nincs alaprajz azonosító.");
        }
        Tervezo alapAblak = source.isAlaprajzMod() ? source : source.findNyitottTervezoRajzId(alaprajzId);
        if (alapAblak == null || !(alapAblak.TervRajzLabel instanceof TervRajz alapRajz)) {
            throw new IllegalStateException("PDF export: az alaprajz ablak nincs megnyitva.");
        }
        Mysql mysql = source.FoAblak.mysql;
        RajzElemKapcsolatService.refreshAlaprajzJelolok(mysql, alapAblak);

        List<FalExportSor> falOldalak = options.falNezetOldalak
                ? betoltFalNezetOldalak(mysql, alaprajzId) : List.of();
        Map<Integer, String> falSorszamok = options.falSzamozas ? falSorszamMap(falOldalak) : Map.of();

        File parent = options.celFajl.getParentFile();
        if (parent != null && !parent.isDirectory()) {
            parent.mkdirs();
        }
        try (PDDocument doc = new PDDocument()) {
            BufferedImage alapKep = alapRajz.exportTeljesRajzKep(options.exportTipusok, falSorszamok, true,
                    options.falIranyCimkek);
            ImagePageLayout alapOldal = addImagePage(doc, alapKep);

            Map<Integer, Integer> falElemCelOldal = new LinkedHashMap<>();
            for (FalExportSor falOldal : falOldalak) {
                BufferedImage falKep = renderFalNezet(mysql, alapAblak, falOldal, options.exportTipusok,
                        options.falIranyCimkek);
                if (falKep != null) {
                    int oldalIndex = doc.getNumberOfPages();
                    addImagePage(doc, falKep);
                    falElemCelOldal.putIfAbsent(falOldal.falElemId, oldalIndex);
                }
            }
            // Villamos szekrény (lakáselosztó) oldalak + áramköri lista.
            try {
                SzekrenyPdfExporter.appendSzekrenyOldalak(doc, mysql, alaprajzId);
            } catch (Exception szekrenyEx) {
                // a szekrény-oldalak hiánya ne akadályozza az alaprajz exportját
            }
            if (options.falNezetOldalak && options.falSzamozas && alapOldal != null) {
                hozzaadFalNezetHivatkozasok(doc, alapOldal, alapRajz, falElemCelOldal);
            }
            doc.save(options.celFajl);
        }
    }

    private static List<FalExportSor> betoltFalNezetOldalak(Mysql mysql, int alaprajzId) {
        mysql.ensureRajzFalNezetSchema();
        List<Map<String, Object>> rows = mysql.lekerAdatok(
                "rajzok",
                List.of("id", "fal_elem_id", "fal_hossz_cm", "fal_magassag_cm"),
                "WHERE alaprajz_id='" + alaprajzId + "' AND UPPER(szemlelet_tipus)='FALNEZET' "
                        + "ORDER BY fal_elem_id ASC, id ASC");
        List<FalExportSor> lista = new ArrayList<>();
        if (rows == null) {
            return lista;
        }
        int s = 1;
        for (Map<String, Object> row : rows) {
            int id = toInt(row.get("id"));
            int falElemId = toInt(row.get("fal_elem_id"));
            if (id <= 0 || falElemId <= 0) {
                continue;
            }
            double hossz = toDouble(row.get("fal_hossz_cm"));
            double mag = toDouble(row.get("fal_magassag_cm"));
            if (mag <= 0) {
                mag = DEFAULT_FAL_MAGASSAG_CM;
            }
            lista.add(new FalExportSor(id, falElemId, hossz, mag, "F" + s++));
        }
        return lista;
    }

    private static Map<Integer, String> falSorszamMap(List<FalExportSor> falOldalak) {
        Map<Integer, String> map = new LinkedHashMap<>();
        for (FalExportSor sor : falOldalak) {
            map.put(sor.falElemId, sor.sorszam);
        }
        return map;
    }

    private static BufferedImage renderFalNezet(Mysql mysql, Tervezo alapAblak, FalExportSor falOldal,
            Set<Integer> exportTipusok, boolean falIranyCimkek) {
        if (!(alapAblak.TervRajzLabel instanceof TervRajz alapRajz)) {
            return null;
        }
        double marany = alapAblak.marany > 0 ? alapAblak.marany : 1.0;
        RajzElem falElem = alapAblak.falElemAzAlaprajzon(Funkciok.SzovegSzamma(alapAblak.RajzId), falOldal.falElemId);
        double falHosszCm = falOldal.falHosszCm;
        if (falHosszCm <= 0 && falElem != null) {
            falHosszCm = RajzFalNezetService.wallLengthCm(falElem, marany, alapRajz.Oszto);
        }
        if (falHosszCm <= 0) {
            return null;
        }
        int vaszonW = FalNezetKoordinata.vaszonLogSzelessegPx(falHosszCm, marany);
        int vaszonH = FalNezetKoordinata.vaszonLogMagassagPx(falOldal.falMagassagCm, marany);
        int displayW = FalNezetKoordinata.teljesKepSzelesseg(vaszonW);
        int displayH = FalNezetKoordinata.teljesKepMagassag(vaszonH);

        TervRajz falRajz = new TervRajz();
        falRajz.falNezetMod = true;
        falRajz.falNezetFalHosszCm = falHosszCm;
        falRajz.falNezetMagassagCm = falOldal.falMagassagCm;
        falRajz.falNezetMarany = marany;
        falRajz.falNezetCim = falOldal.sorszam + " – " + falCim(falElem, falHosszCm, falOldal.falMagassagCm);
        falRajz.ikonAlapMappa = alapRajz.ikonAlapMappa;
        falRajz.setSize(displayW, displayH);
        falRajz.setMegjelenitettRajzMeret(displayW, displayH);
        if (falElem != null) {
            PlanWallRules.alkalmazFalNezetOldalCimkek(falRajz, PlanWallRules.parseFalMeta(
                    PlanWallRules.ensureFalMetaErtek(PlanWallRules.elemErtek(falElem))));
        }
        betoltRajzElemek(mysql, falOldal.rajzId, falRajz);
        double vh = FalNezetKoordinata.vaszonLogMagassagPx(falOldal.falMagassagCm, marany);
        for (RajzElem e : falRajz.Elemek) {
            if (e != null && e.getId() > 0) {
                FalNezetKoordinata.konvertalElemLogPadlora(e, vh);
            }
        }
        return falRajz.exportTeljesRajzKep(exportTipusok, Map.of(), false, falIranyCimkek,
                falNezetExportScale(displayW, displayH));
    }

    private static void betoltRajzElemek(Mysql mysql, int rajzId, TervRajz rajz) {
        List<Map<String, Object>> rows = mysql.lekerAdatok(
                "rajzelem",
                List.of("tipus", "id", "nev", "ertek", "x1", "y1", "x2", "y2", "mappa", "belmagassag", "szin", "megjelenit"),
                "WHERE rajzid='" + rajzId + "' ORDER BY id ASC");
        if (rows == null) {
            return;
        }
        for (Map<String, Object> row : rows) {
            int tipus = toInt(row.get("tipus"));
            int id = toInt(row.get("id"));
            String nev = toStr(row.get("nev"));
            String ertek = toStr(row.get("ertek"));
            int x1 = toInt(row.get("x1"));
            int y1 = toInt(row.get("y1"));
            int x2 = toInt(row.get("x2"));
            int y2 = toInt(row.get("y2"));
            int mappa = toInt(row.get("mappa"));
            double belm = toDouble(row.get("belmagassag"));
            boolean lathato = toInt(row.get("megjelenit")) != 0;
            int[] rgb = parseSzin(toStr(row.get("szin")));
            if (kellGeometriaiKonstruktor(tipus)) {
                new RajzElem(id, nev, tipus, x1, x2, y1, y2, new Color(rgb[0], rgb[1], rgb[2]), "Szín",
                        belm, rajz, mappa, ertek, lathato);
            } else {
                new RajzElem(id, nev, rajz, mappa);
            }
        }
    }

    private static ImagePageLayout addImagePage(PDDocument doc, BufferedImage image) throws Exception {
        boolean fekvo = image.getWidth() >= image.getHeight();
        PDRectangle pageSize = fekvo
                ? new PDRectangle(PDRectangle.A4.getHeight(), PDRectangle.A4.getWidth())
                : PDRectangle.A4;
        PDPage page = new PDPage(pageSize);
        doc.addPage(page);
        float usableW = pageSize.getWidth() - MARGO_PT * 2f;
        float usableH = pageSize.getHeight() - MARGO_PT * 2f;
        float scale = Math.min(usableW / image.getWidth(), usableH / image.getHeight());
        float drawW = image.getWidth() * scale;
        float drawH = image.getHeight() * scale;
        float x = (pageSize.getWidth() - drawW) / 2f;
        float y = (pageSize.getHeight() - drawH) / 2f;
        PDImageXObject xobj = LosslessFactory.createFromImage(doc, image);
        try (PDPageContentStream cs = new PDPageContentStream(doc, page)) {
            cs.drawImage(xobj, x, y, drawW, drawH);
        }
        return new ImagePageLayout(page, x, y, drawW, drawH, image.getWidth(), image.getHeight());
    }

    /**
     * Az alaprajzon lévő F1, F2… feliratokra kattintható hivatkozás a megfelelő falnézet-oldalra.
     */
    private static void hozzaadFalNezetHivatkozasok(PDDocument doc, ImagePageLayout alapOldal, TervRajz alapRajz,
            Map<Integer, Integer> falElemCelOldal) throws Exception {
        if (doc == null || alapOldal == null || alapRajz == null || falElemCelOldal.isEmpty()) {
            return;
        }
        int logW = Math.max(1, alapRajz.exportUtolsoLogikaiSzelesseg());
        int logH = Math.max(1, alapRajz.exportUtolsoLogikaiMagassag());
        double sx = alapOldal.imageW / (double) logW;
        double sy = alapOldal.imageH / (double) logH;
        for (TervRajz.FalNezetPdfHivatkozas hiv : alapRajz.exportFalNezetPdfHivatkozasok()) {
            Integer celOldal = falElemCelOldal.get(hiv.falElemId);
            if (celOldal == null || celOldal < 0 || celOldal >= doc.getNumberOfPages()) {
                continue;
            }
            int imgX = (int) Math.round(hiv.x * sx);
            int imgY = (int) Math.round(hiv.y * sy);
            int imgW = Math.max(1, (int) Math.round(hiv.w * sx));
            int imgH = Math.max(1, (int) Math.round(hiv.h * sy));
            PDRectangle linkRect = kepTeglalapPdfben(alapOldal, imgX, imgY, imgW, imgH);
            PDPageFitDestination dest = new PDPageFitDestination();
            dest.setPage(doc.getPage(celOldal));
            PDActionGoTo action = new PDActionGoTo();
            action.setDestination(dest);
            PDAnnotationLink link = new PDAnnotationLink();
            link.setRectangle(linkRect);
            link.setAction(action);
            alapOldal.page.getAnnotations().add(link);
        }
    }

    /** Képpont (bal-felső origó) → PDF user space (bal-alsó origó). */
    private static PDRectangle kepTeglalapPdfben(ImagePageLayout layout, int imgX, int imgY, int imgW, int imgH) {
        float llx = layout.imgX + (imgX / (float) layout.imageW) * layout.drawW;
        float urx = layout.imgX + ((imgX + imgW) / (float) layout.imageW) * layout.drawW;
        float ury = layout.imgY + layout.drawH - (imgY / (float) layout.imageH) * layout.drawH;
        float lly = layout.imgY + layout.drawH - ((imgY + imgH) / (float) layout.imageH) * layout.drawH;
        return new PDRectangle(llx, lly, urx - llx, ury - lly);
    }

    private static double falNezetExportScale(int width, int height) {
        int max = Math.max(width, height);
        if (max <= 0) {
            return 1.0;
        }
        return Math.max(1.0, Math.min(FAL_NEZET_EXPORT_SCALE, MAX_EXPORT_IMAGE_DIMENSION / max));
    }

    private static String falCim(RajzElem fal, double hosszCm, double magassagCm) {
        String nev = fal != null && fal.nev != null && !fal.nev.trim().isEmpty()
                ? fal.nev.trim() : "Falnézet";
        return nev + " (" + Math.round(hosszCm) + "x" + Math.round(magassagCm) + " cm)";
    }

    private static boolean kellGeometriaiKonstruktor(int tipus) {
        return tipus == 1 || tipus == 2 || tipus == 3 || tipus == 4 || tipus == 5 || tipus == 6
                || (tipus >= TervRajz.TIPUS_HATTER_VONAL && tipus <= TervRajz.TIPUS_HATTER_SZOVEG)
                || tipus == RajzKapcsolatVonal.TIPUS;
    }

    private static int[] parseSzin(String szin) {
        String s = szin == null || szin.isBlank() ? "0,0,0" : szin.trim();
        String[] parts = s.split(",");
        int[] rgb = new int[] {0, 0, 0};
        for (int i = 0; i < Math.min(3, parts.length); i++) {
            rgb[i] = Math.max(0, Math.min(255, Funkciok.SzovegSzamma(parts[i].trim())));
        }
        return rgb;
    }

    private static int toInt(Object v) {
        if (v instanceof Number n) {
            return n.intValue();
        }
        return Funkciok.SzovegSzamma(String.valueOf(v));
    }

    private static double toDouble(Object v) {
        if (v instanceof Number n) {
            return n.doubleValue();
        }
        return Funkciok.SzovegDoublera(String.valueOf(v));
    }

    private static String toStr(Object v) {
        return v == null ? "" : String.valueOf(v);
    }
}
