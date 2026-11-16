package RajzKezeles;

import FoSzal.Funkciok;
import FoSzal.Mysql;
import java.awt.Color;
import java.awt.image.BufferedImage;
import java.io.File;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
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
    /** Falnézet PDF: cél ikonméret (px) – arányos export-skálával, nem helyben nagyítással. */
    private static final int FAL_NEZET_IKON_CEL_KEP_PX = 22;
    private static final double ALAPRAJZ_EXPORT_SCALE = 3.0;
    private static final double MAX_EXPORT_IMAGE_DIMENSION = 6000.0;

    private RajzPdfExporter() {
    }

    public static final class ExportOptions {
        public final File celFajl;
        public final Set<Integer> exportTipusok;
        public final boolean falNezetOldalak;
        public final boolean falSzamozas;
        public final boolean falIranyCimkek;
        /** Alaprajz elem-id-k (megjelenítés fa); falnézetnél {@link #rejtettEszkozKulcsok} az irányadó. */
        public final Set<Integer> kizartElemIds;
        /** Kikapcsolt eszköztípusok (kategória + eszköznév) – falnézet export szűréshez. */
        public final Set<String> rejtettEszkozKulcsok;
        /**
         * Csak a rajzon látható elemek: {@code Megjelenit} és a szinkron-jelölők aktuális állapota
         * (Megjelenítés panel, rajzfa rejtés). Az export párbeszéd „Megjelenítés” fája ilyenkor nem szűr.
         */
        public final boolean csakRajzonMegjelenitett;

        public ExportOptions(File celFajl, Set<Integer> exportTipusok, boolean falNezetOldalak, boolean falSzamozas,
                boolean falIranyCimkek) {
            this(celFajl, exportTipusok, falNezetOldalak, falSzamozas, falIranyCimkek,
                    java.util.Set.of(), java.util.Set.of(), false);
        }

        public ExportOptions(File celFajl, Set<Integer> exportTipusok, boolean falNezetOldalak, boolean falSzamozas,
                boolean falIranyCimkek, Set<Integer> kizartElemIds) {
            this(celFajl, exportTipusok, falNezetOldalak, falSzamozas, falIranyCimkek,
                    kizartElemIds, java.util.Set.of(), false);
        }

        public ExportOptions(File celFajl, Set<Integer> exportTipusok, boolean falNezetOldalak, boolean falSzamozas,
                boolean falIranyCimkek, Set<Integer> kizartElemIds, Set<String> rejtettEszkozKulcsok) {
            this(celFajl, exportTipusok, falNezetOldalak, falSzamozas, falIranyCimkek,
                    kizartElemIds, rejtettEszkozKulcsok, false);
        }

        public ExportOptions(File celFajl, Set<Integer> exportTipusok, boolean falNezetOldalak, boolean falSzamozas,
                boolean falIranyCimkek, Set<Integer> kizartElemIds, Set<String> rejtettEszkozKulcsok,
                boolean csakRajzonMegjelenitett) {
            this.celFajl = celFajl;
            this.exportTipusok = exportTipusok;
            this.falNezetOldalak = falNezetOldalak;
            this.falSzamozas = falSzamozas;
            this.falIranyCimkek = falIranyCimkek;
            this.kizartElemIds = kizartElemIds == null ? java.util.Set.of() : kizartElemIds;
            this.rejtettEszkozKulcsok = rejtettEszkozKulcsok == null ? java.util.Set.of() : rejtettEszkozKulcsok;
            this.csakRajzonMegjelenitett = csakRajzonMegjelenitett;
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
                ? betoltFalNezetOldalak(mysql, alaprajzId, alapRajz) : List.of();
        Map<Integer, String> falSorszamok = options.falSzamozas ? falSorszamMap(falOldalak) : Map.of();

        File parent = options.celFajl.getParentFile();
        if (parent != null && !parent.isDirectory()) {
            parent.mkdirs();
        }
        try (PDDocument doc = new PDDocument()) {
            int alapLogW = Math.max(1, alapRajz.rajzKoordinataSzelesseg());
            int alapLogH = Math.max(1, alapRajz.rajzKoordinataMagassag());
            beallitExportLathatosag(alapRajz, options);
            // A megjelenítéssel azonos sorolt-kezelés: a jelölők elrejtése után újraszámoljuk a
            // csoportokat, így a rejtett szerelvények kiesnek, és üres csoport jelzőszáma eltűnik.
            final Tervezo alapAblakRef = alapAblak;
            alapRajz.setExportSoroltRecompute(
                    () -> SoroltCsoportRajzService.frissitAlaprajzLathatosagGyors(alapRajz, alapAblakRef));
            BufferedImage alapKep = alapRajz.exportTeljesRajzKep(options.exportTipusok, falSorszamok, true,
                    options.falIranyCimkek, alaprajzExportScale(alapLogW, alapLogH));
            ImagePageLayout alapOldal = addImagePage(doc, alapKep);

            Map<Integer, Integer> falElemCelOldal = new LinkedHashMap<>();
            for (FalExportSor falOldal : falOldalak) {
                BufferedImage falKep = renderFalNezet(mysql, source, alapAblak, falOldal, options);
                if (falKep != null) {
                    int oldalIndex = doc.getNumberOfPages();
                    addImagePage(doc, falKep);
                    falElemCelOldal.putIfAbsent(falOldal.falElemId, oldalIndex);
                }
            }
            // Villamos szekrény (lakáselosztó) oldalak + áramköri lista – csak látható szekrények.
            try {
                SzekrenyPdfExporter.appendSzekrenyOldalak(doc, mysql, alaprajzId, alapRajz, options);
            } catch (Exception szekrenyEx) {
                // a szekrény-oldalak hiánya ne akadályozza az alaprajz exportját
            }
            if (options.falNezetOldalak && options.falSzamozas && alapOldal != null) {
                hozzaadFalNezetHivatkozasok(doc, alapOldal, alapRajz, falElemCelOldal);
            }
            doc.save(options.celFajl);
        }
    }

    /**
     * Csak olyan falnézet kerül a PDF-be, amelynek {@code fal_elem_id}-je még élő, látható
     * falvonal az aktuális alaprajzon. A törölt helyiségek után DB-ben maradt FALNEZET sorok kimaradnak.
     */
    private static List<FalExportSor> betoltFalNezetOldalak(Mysql mysql, int alaprajzId, TervRajz alapRajz) {
        mysql.ensureRajzFalNezetSchema();
        List<Map<String, Object>> rows = mysql.lekerAdatok(
                "rajzok",
                List.of("id", "fal_elem_id", "fal_hossz_cm", "fal_magassag_cm"),
                "WHERE alaprajz_id='" + alaprajzId + "' AND UPPER(szemlelet_tipus)='FALNEZET' "
                        + "ORDER BY fal_elem_id ASC, id ASC");
        if (rows == null) {
            return List.of();
        }
        // Falonként csak a legutóbbi falnézet-rajz (ORDER BY id → utolsó nyer), ne régi üres másolat.
        Map<Integer, FalExportSor> falonkent = new LinkedHashMap<>();
        for (Map<String, Object> row : rows) {
            int id = toInt(row.get("id"));
            int falElemId = toInt(row.get("fal_elem_id"));
            if (id <= 0 || falElemId <= 0) {
                continue;
            }
            if (!falLetezikAzAlaprajzon(alapRajz, falElemId)) {
                continue;
            }
            double hossz = toDouble(row.get("fal_hossz_cm"));
            double mag = toDouble(row.get("fal_magassag_cm"));
            if (mag <= 0) {
                mag = DEFAULT_FAL_MAGASSAG_CM;
            }
            falonkent.put(falElemId, new FalExportSor(id, falElemId, hossz, mag, null));
        }
        List<FalExportSor> lista = new ArrayList<>();
        int s = 1;
        for (FalExportSor sor : falonkent.values()) {
            lista.add(new FalExportSor(sor.rajzId, sor.falElemId, sor.falHosszCm, sor.falMagassagCm, "F" + s++));
        }
        return lista;
    }

    /** Élő, látható falvonal az alaprajz {@code Elemek} listáján (nem DB árva). */
    private static boolean falLetezikAzAlaprajzon(TervRajz alapRajz, int falElemId) {
        if (alapRajz == null || falElemId <= 0) {
            return false;
        }
        for (RajzElem e : alapRajz.Elemek) {
            if (e == null || e.getId() != falElemId || !e.Megjelenit) {
                continue;
            }
            if ((e.Tipus == 1 || e.Tipus == 2) && PlanWallRules.isFalVonal(e)) {
                return true;
            }
        }
        return false;
    }

    private static Map<Integer, String> falSorszamMap(List<FalExportSor> falOldalak) {
        Map<Integer, String> map = new LinkedHashMap<>();
        for (FalExportSor sor : falOldalak) {
            map.put(sor.falElemId, sor.sorszam);
        }
        return map;
    }

    private static void beallitExportLathatosag(TervRajz rajz, ExportOptions options) {
        rajz.setExportCsakRajzonMegjelenitett(options.csakRajzonMegjelenitett);
        if (options.csakRajzonMegjelenitett) {
            rajz.setExportKizartElemIds(java.util.Set.of());
        } else {
            rajz.setExportKizartElemIds(options.kizartElemIds);
        }
    }

    private static BufferedImage renderFalNezet(Mysql mysql, Tervezo source, Tervezo alapAblak, FalExportSor falOldal,
            ExportOptions options) {
        if (!(alapAblak.TervRajzLabel instanceof TervRajz alapRajz)) {
            return null;
        }
        int alaprajzId = Funkciok.SzovegSzamma(alapAblak.RajzId);
        // Nyitott falnézet: a képernyőn látott magasság és ikonpozíció, nem a régi DB-másolat.
        Tervezo nyitottFal = keresNyitottFalNezet(source, alapAblak, alaprajzId, falOldal.falElemId);
        if (nyitottFal != null && nyitottFal.TervRajzLabel instanceof TervRajz liveRajz && liveRajz.falNezetMod) {
            String eredetiCim = liveRajz.falNezetCim;
            String sorszam = falOldal.sorszam;
            if (sorszam != null && !sorszam.isBlank()
                    && (eredetiCim == null || !eredetiCim.startsWith(sorszam + " "))) {
                liveRajz.falNezetCim = sorszam + " – " + (eredetiCim == null ? "" : eredetiCim);
            }
            try {
                return exportFalNezetKep(liveRajz, falOldal, options);
            } finally {
                liveRajz.falNezetCim = eredetiCim;
            }
        }

        double marany = alapAblak.marany > 0 ? alapAblak.marany : 1.0;
        RajzElem falElem = alapAblak.falElemAzAlaprajzon(alaprajzId, falOldal.falElemId);
        // Törölt / rejtett fal: ne rajzoljunk DB-árva falnézetet.
        if (falElem == null || !falElem.Megjelenit || !PlanWallRules.isFalVonal(falElem)) {
            return null;
        }
        double falHosszCm = RajzFalNezetService.wallLengthCm(falElem, marany, alapRajz.Oszto);
        if (falHosszCm <= 0) {
            falHosszCm = falOldal.falHosszCm;
        }
        if (falHosszCm <= 0) {
            return null;
        }
        // Ugyanaz a magasság, mint a falnézet megnyitásakor: a fal belmagassága, nem a 270 cm-es alapértelmezés.
        double falMagassagCm = RajzFalNezetService.falMagassagCmFromWallElem(mysql, falElem);
        if (falMagassagCm <= 0) {
            falMagassagCm = falOldal.falMagassagCm;
        }
        if (falMagassagCm <= 0) {
            falMagassagCm = DEFAULT_FAL_MAGASSAG_CM;
        }
        int vaszonW = FalNezetKoordinata.vaszonLogSzelessegPx(falHosszCm, marany);
        int vaszonH = FalNezetKoordinata.vaszonLogMagassagPx(falMagassagCm, marany);
        int displayW = FalNezetKoordinata.teljesKepSzelesseg(vaszonW);
        int displayH = FalNezetKoordinata.teljesKepMagassag(vaszonH);

        int falRajzId = findFalNezetRajzId(mysql, alaprajzId, falOldal.falElemId);
        if (falRajzId <= 0) {
            falRajzId = falOldal.rajzId;
        }

        TervRajz falRajz = new TervRajz();
        falRajz.falNezetMod = true;
        falRajz.falNezetFalHosszCm = falHosszCm;
        falRajz.falNezetMagassagCm = falMagassagCm;
        falRajz.falNezetMarany = marany;
        falRajz.falNezetCim = falOldal.sorszam + " – " + RajzFalNezetService.buildFalCim(falElem, falHosszCm, falMagassagCm);
        falRajz.ikonAlapMappa = alapRajz.ikonAlapMappa;
        falRajz.setSize(displayW, displayH);
        falRajz.setMegjelenitettRajzMeret(displayW, displayH);
        if (falElem != null) {
            PlanWallRules.alkalmazFalNezetOldalCimkek(falRajz, PlanWallRules.parseFalMeta(
                    PlanWallRules.ensureFalMetaErtek(PlanWallRules.elemErtek(falElem))));
        }
        betoltRajzElemek(mysql, falRajzId, falRajz);
        double vh = FalNezetKoordinata.vaszonLogMagassagPx(falMagassagCm, marany);
        for (RajzElem e : falRajz.Elemek) {
            if (e != null && e.getId() > 0) {
                FalNezetKoordinata.konvertalElemLogPadlora(e, vh);
            }
        }
        RajzElemKapcsolatService.applyKapcsolatPoziciokToRajz(
                mysql, falRajzId, falRajz, falHosszCm, falMagassagCm, marany, false);
        return exportFalNezetKep(falRajz, falOldal, options);
    }

    /** A megnyitott falnézet ablak (fül, lebegő keret, vagy maga az export forrása). */
    private static Tervezo keresNyitottFalNezet(Tervezo source, Tervezo alapAblak, int alaprajzId, int falElemId) {
        if (source != null && source.isFalNezetMod() && source.getFalNezetKontext() != null
                && source.getFalNezetKontext().alaprajzRajzId() == alaprajzId
                && source.getFalNezetKontext().falElemId() == falElemId) {
            return source;
        }
        if (alapAblak == null) {
            return null;
        }
        return alapAblak.findNyitottFalNezetAblak(alaprajzId, falElemId);
    }

    private static BufferedImage exportFalNezetKep(TervRajz falRajz, FalExportSor falOldal, ExportOptions options) {
        beallitExportLathatosag(falRajz, options);
        Set<Integer> falKizart = options.csakRajzonMegjelenitett
                ? java.util.Set.of() : falNezetKizartElemIds(falRajz, options.rejtettEszkozKulcsok);
        if (!options.csakRajzonMegjelenitett) {
            falRajz.setExportKizartElemIds(falKizart);
        }
        if (!vanMegjelenitendoElem(falRajz, options.exportTipusok, falKizart)) {
            return null;
        }
        int displayW = Math.max(1, falRajz.getWidth());
        int displayH = Math.max(1, falRajz.getHeight());
        return falRajz.exportTeljesRajzKep(options.exportTipusok, Map.of(), false, options.falIranyCimkek,
                falNezetExportScale(displayW, displayH, falRajz));
    }

    /** Legutóbbi falnézet-rajz id adott falhoz (mint a megnyitáskor). */
    private static int findFalNezetRajzId(Mysql mysql, int alaprajzId, int falElemId) {
        if (mysql == null || alaprajzId <= 0 || falElemId <= 0) {
            return 0;
        }
        String id = mysql.Leker("rajzok", "id",
                "WHERE alaprajz_id='" + alaprajzId + "' AND fal_elem_id='" + falElemId
                        + "' AND UPPER(szemlelet_tipus)='FALNEZET' ORDER BY id DESC LIMIT 1");
        return Funkciok.SzovegSzamma(id);
    }

    /**
     * Falnézeti kizárás: eszköztípus-kulcs alapján (nem alaprajzi elem-id véletlen egyezéssel).
     */
    private static Set<Integer> falNezetKizartElemIds(TervRajz falRajz, Set<String> rejtettEszkozKulcsok) {
        if (falRajz == null || rejtettEszkozKulcsok == null || rejtettEszkozKulcsok.isEmpty()) {
            return Set.of();
        }
        Set<Integer> kizart = new LinkedHashSet<>();
        for (RajzElem e : falRajz.Elemek) {
            if (e == null || e.getId() <= 0) {
                continue;
            }
            if (e.Tipus != 3 && e.Tipus != 4 && e.Tipus != 5 && e.Tipus != 6) {
                continue;
            }
            String kulcs = eszkozKulcsRajzElem(e);
            if (kulcs.isEmpty()) {
                continue;
            }
            for (String rejtett : rejtettEszkozKulcsok) {
                if (kulcs.equals(rejtett) || kulcs.endsWith("\u0001" + rejtett)
                        || rejtett.endsWith("\u0001" + kulcs)) {
                    kizart.add(e.getId());
                    break;
                }
            }
        }
        return kizart;
    }

    private static String eszkozKulcsRajzElem(RajzElem e) {
        if (e == null) {
            return "";
        }
        String kulcs = e.Tipus_nev != null && !e.Tipus_nev.isBlank() ? e.Tipus_nev.trim() : "";
        if (kulcs.isEmpty() && e.nev != null) {
            kulcs = e.nev.trim();
        }
        return kulcs;
    }

    /**
     * Szekrény export: az alaprajzi szekrény-ikon látható-e (Megjelenítés panel, fa rejtés,
     * export párbeszéd „Megjelenítés” fája).
     */
    static boolean szekrenyExportbanLathato(TervRajz alapRajz, Mysql mysql, int alaprajzId,
            int szekrenyElemId, ExportOptions options) {
        if (szekrenyElemId <= 0) {
            return false;
        }
        RajzElem ikon = rajzElemAzId(alapRajz, szekrenyElemId);
        if (ikon != null && !ikon.Megjelenit) {
            return false;
        }
        if (ikon == null && mysql != null && alaprajzId > 0) {
            int megj = Funkciok.SzovegSzamma(mysql.Leker("rajzelem", "megjelenit",
                    "WHERE id='" + szekrenyElemId + "' AND rajzid='" + alaprajzId + "'"));
            if (megj == 0) {
                return false;
            }
        }
        if (options == null || options.csakRajzonMegjelenitett) {
            return true;
        }
        if (options.kizartElemIds.contains(szekrenyElemId)) {
            return false;
        }
        String eszkozNev = ikon != null ? eszkozKulcsRajzElem(ikon) : "";
        if (eszkozNev.isEmpty() && mysql != null) {
            eszkozNev = mysql.Leker("rajzelem", "ertek", "WHERE id='" + szekrenyElemId + "'");
            if (eszkozNev == null || eszkozNev.isBlank()) {
                eszkozNev = mysql.Leker("rajzelem", "nev", "WHERE id='" + szekrenyElemId + "'");
            }
            if (eszkozNev != null) {
                eszkozNev = eszkozNev.trim();
            }
        }
        return !eszkozRejtettExportban(eszkozNev, options.rejtettEszkozKulcsok);
    }

    private static RajzElem rajzElemAzId(TervRajz rajz, int elemId) {
        if (rajz == null || elemId <= 0) {
            return null;
        }
        for (RajzElem e : rajz.Elemek) {
            if (e != null && e.getId() == elemId) {
                return e;
            }
        }
        return null;
    }

    /** Egyezés a megjelenítés-fa rejtett kulcsaival ({@code kategoria + elválasztó + eszkozNev}). */
    private static boolean eszkozRejtettExportban(String eszkozNev, Set<String> rejtettKulcsok) {
        if (eszkozNev == null || eszkozNev.isBlank() || rejtettKulcsok == null || rejtettKulcsok.isEmpty()) {
            return false;
        }
        String nev = eszkozNev.trim();
        for (String rejtett : rejtettKulcsok) {
            if (rejtett == null || rejtett.isBlank()) {
                continue;
            }
            if (nev.equals(rejtett.trim())) {
                return true;
            }
            String[] reszek = RajzPdfExportSablonTar.eszkozKulcsSzét(rejtett);
            if (nev.equals(reszek[1])) {
                return true;
            }
        }
        return false;
    }

    /** Van-e a falnézeten legalább egy megjelenítendő elem a típus- és elem-szűrők után. */
    private static boolean vanMegjelenitendoElem(TervRajz falRajz, Set<Integer> exportTipusok,
            Set<Integer> falKizartElemIds) {
        for (RajzElem e : falRajz.Elemek) {
            if (e == null || !e.Megjelenit || e.getId() <= 0) {
                continue;
            }
            if (exportTipusok != null && !exportTipusok.isEmpty() && !exportTipusok.contains(e.Tipus)) {
                continue;
            }
            if (falKizartElemIds != null && falKizartElemIds.contains(e.getId())) {
                continue;
            }
            return true;
        }
        return false;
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

    private static double falNezetExportScale(int width, int height, TervRajz falRajz) {
        int max = Math.max(width, height);
        if (max <= 0) {
            return 1.0;
        }
        double scale = Math.min(FAL_NEZET_EXPORT_SCALE, MAX_EXPORT_IMAGE_DIMENSION / (double) max);
        if (falRajz != null) {
            int minIkonPx = falRajz.legkisebbFalNezetExportIkonKepPx();
            if (minIkonPx > 0 && minIkonPx < FAL_NEZET_IKON_CEL_KEP_PX) {
                double boost = FAL_NEZET_IKON_CEL_KEP_PX / (double) minIkonPx;
                scale = Math.min(scale * boost, MAX_EXPORT_IMAGE_DIMENSION / (double) max);
            }
        }
        return Math.max(1.0, scale);
    }

    /**
     * Alaprajz nagyfelbontású render PDF-hez: a logikai vászonméretet a max. képkorláton belül
     * felskálázzuk (különben a kis raszter A4-re nyújtva pixeles és életlen lenne).
     */
    private static double alaprajzExportScale(int width, int height) {
        int max = Math.max(width, height);
        if (max <= 0) {
            return 1.0;
        }
        return Math.max(1.0, Math.min(ALAPRAJZ_EXPORT_SCALE, MAX_EXPORT_IMAGE_DIMENSION / max));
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
