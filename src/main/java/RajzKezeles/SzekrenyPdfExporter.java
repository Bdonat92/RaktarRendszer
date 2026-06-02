package RajzKezeles;

import FoSzal.Funkciok;
import FoSzal.Mysql;
import java.awt.Color;
import java.awt.Font;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.io.File;
import java.util.ArrayList;
import java.util.Arrays;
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

/**
 * Villamos szekrény PDF export: szekrény-elrendezés rajz + áramköri lista (kör sorszám,
 * kismegszakító, tápált szerelvények).
 */
public final class SzekrenyPdfExporter {

    private static final float MARGO_PT = 24f;
    /** A szekrény/lista oldalak vektoros tartalmát nagyobb felbontáson rendereljük (éles nyomtatás). */
    private static final int RENDER_SCALE = 3;

    private SzekrenyPdfExporter() {
    }

    /** Önálló export egy alaprajzhoz tartozó összes szekrényről. */
    public static void export(Mysql mysql, int alaprajzId, File cel) throws Exception {
        if (mysql == null || cel == null || alaprajzId <= 0) {
            throw new IllegalArgumentException("Hiányzó szekrény PDF export beállítás.");
        }
        try (PDDocument doc = new PDDocument()) {
            appendSzekrenyOldalak(doc, mysql, alaprajzId, null, null);
            if (doc.getNumberOfPages() == 0) {
                PDPage ures = new PDPage(PDRectangle.A4);
                doc.addPage(ures);
            }
            File parent = cel.getParentFile();
            if (parent != null && !parent.isDirectory()) {
                parent.mkdirs();
            }
            doc.save(cel);
        }
    }

    /** A meglévő alaprajz-exportba fűzhető szekrény-oldalak (rajz + áramköri lista). */
    public static void appendSzekrenyOldalak(PDDocument doc, Mysql mysql, int alaprajzId) throws Exception {
        appendSzekrenyOldalak(doc, mysql, alaprajzId, null, null);
    }

    /**
     * Szekrény-oldalak az alaprajz-exportba. Csak olyan szekrény kerül be, amelyik az alaprajzon
     * látható (Megjelenítés panel / fa rejtés / export „Megjelenítés” fa).
     */
    public static void appendSzekrenyOldalak(PDDocument doc, Mysql mysql, int alaprajzId,
            TervRajz alapRajz, RajzPdfExporter.ExportOptions options) throws Exception {
        if (doc == null || mysql == null || alaprajzId <= 0) {
            return;
        }
        mysql.ensureRajzSzekrenySchema();
        List<Map<String, Object>> szekrenyek = mysql.lekerAdatok("rajzok",
                Arrays.asList("id", "fajl_nev", "szekreny_sor", "szekreny_modul_per_sor", "szekreny_elem_id"),
                "WHERE alaprajz_id='" + alaprajzId + "' AND UPPER(szemlelet_tipus)='SZEKRENY' ORDER BY id");
        if (szekrenyek == null || szekrenyek.isEmpty()) {
            return;
        }
        Set<Integer> exportaltSzekrenyRajzIds = new LinkedHashSet<>();
        for (Map<String, Object> sz : szekrenyek) {
            int rajzId = Funkciok.SzovegSzamma(String.valueOf(sz.get("id")));
            int szekrenyElemId = Funkciok.SzovegSzamma(String.valueOf(sz.get("szekreny_elem_id")));
            if (!RajzPdfExporter.szekrenyExportbanLathato(alapRajz, mysql, alaprajzId, szekrenyElemId, options)) {
                continue;
            }
            int sor = Math.max(1, Funkciok.SzovegSzamma(String.valueOf(sz.get("szekreny_sor"))));
            int modulPerSor = Math.max(1, Funkciok.SzovegSzamma(String.valueOf(sz.get("szekreny_modul_per_sor"))));
            String cim = String.valueOf(sz.get("fajl_nev"));
            BufferedImage racsKep = renderSzekrenyKep(mysql, rajzId, sor, modulPerSor, cim);
            addImagePage(doc, racsKep);
            exportaltSzekrenyRajzIds.add(rajzId);
        }
        if (exportaltSzekrenyRajzIds.isEmpty()) {
            return;
        }
        BufferedImage listaKep = renderAramkorLista(mysql, alaprajzId, exportaltSzekrenyRajzIds);
        if (listaKep != null) {
            addImagePage(doc, listaKep);
        }
    }

    private static BufferedImage renderSzekrenyKep(Mysql mysql, int szekrenyRajzId, int sor, int modulPerSor,
            String cim) {
        int logW = Math.max(200, SzekrenyKoordinata.teljesSzelessegPx(modulPerSor) + 20);
        int logH = Math.max(160, SzekrenyKoordinata.teljesMagassagPx(sor) + 40);
        BufferedImage img = new BufferedImage(logW * RENDER_SCALE, logH * RENDER_SCALE, BufferedImage.TYPE_INT_RGB);
        Graphics2D g = img.createGraphics();
        g.scale(RENDER_SCALE, RENDER_SCALE);
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
        g.setColor(Color.WHITE);
        g.fillRect(0, 0, logW, logH);

        g.setColor(new Color(30, 36, 48));
        g.setFont(new Font("SansSerif", Font.BOLD, 13));
        g.drawString((cim == null ? "Elosztószekrény" : cim) + "  –  " + sor + " sor × " + modulPerSor + " modul",
                SzekrenyKoordinata.MARGO_PX, 22);

        int yEltol = 30;
        int bal = SzekrenyKoordinata.belsoBal();
        int felso = SzekrenyKoordinata.belsoFelso() + yEltol;
        int racsW = SzekrenyKoordinata.racsSzelessegPx(modulPerSor);

        for (int s = 0; s < sor; s++) {
            int y = felso + s * SzekrenyKoordinata.SOR_MAGASSAG_PX;
            g.setColor(new Color(236, 238, 243));
            g.fillRect(bal, y, racsW, SzekrenyKoordinata.SOR_MAGASSAG_PX);
            g.setColor(new Color(205, 208, 216));
            g.fillRect(bal, y + SzekrenyKoordinata.SOR_MAGASSAG_PX / 2 - 6, racsW, 12);
            g.setColor(new Color(150, 156, 168));
            g.drawRect(bal, y, racsW, SzekrenyKoordinata.SOR_MAGASSAG_PX);
            g.setColor(new Color(214, 217, 224));
            for (int m = 1; m < modulPerSor; m++) {
                int x = bal + m * SzekrenyKoordinata.MODUL_SZELESSEG_PX;
                g.drawLine(x, y, x, y + SzekrenyKoordinata.SOR_MAGASSAG_PX);
            }
            g.setColor(new Color(90, 96, 108));
            g.setFont(new Font("SansSerif", Font.BOLD, 11));
            g.drawString((s + 1) + ".", SzekrenyKoordinata.MARGO_PX, y + SzekrenyKoordinata.SOR_MAGASSAG_PX / 2);
        }

        List<Map<String, Object>> elemek = mysql.lekerAdatok("rajzelem",
                Arrays.asList("nev", "x1", "y1", "x2"),
                "WHERE rajzid='" + szekrenyRajzId + "' AND tipus='4'");
        for (Map<String, Object> e : elemek) {
            int modulKezdo = Funkciok.SzovegSzamma(String.valueOf(e.get("x1")));
            int sorIndex = Funkciok.SzovegSzamma(String.valueOf(e.get("y1")));
            int modulSzel = Math.max(1, Funkciok.SzovegSzamma(String.valueOf(e.get("x2"))));
            String nev = e.get("nev") == null ? "" : String.valueOf(e.get("nev"));
            int x = bal + modulKezdo * SzekrenyKoordinata.MODUL_SZELESSEG_PX;
            int y = felso + sorIndex * SzekrenyKoordinata.SOR_MAGASSAG_PX;
            int ew = modulSzel * SzekrenyKoordinata.MODUL_SZELESSEG_PX;
            int eh = SzekrenyKoordinata.SOR_MAGASSAG_PX;
            g.setColor(new Color(250, 250, 252));
            g.fillRoundRect(x + 2, y + 3, ew - 4, eh - 6, 6, 6);
            g.setColor(new Color(70, 80, 95));
            g.drawRoundRect(x + 2, y + 3, ew - 4, eh - 6, 6, 6);
            g.setColor(new Color(40, 46, 58));
            g.setFont(new Font("SansSerif", Font.PLAIN, 9));
            String cimke = rovidit(nev, Math.max(4, ew / 6));
            int sw = g.getFontMetrics().stringWidth(cimke);
            g.drawString(cimke, x + Math.max(3, (ew - sw) / 2), y + eh - 6);
        }
        g.dispose();
        return img;
    }

    private static BufferedImage renderAramkorLista(Mysql mysql, int alaprajzId,
            Set<Integer> csakSzekrenyRajzIds) {
        List<Map<String, Object>> korok = mysql.aramkorokAlaprajzhoz(alaprajzId);
        List<String[]> sorok = new ArrayList<>();
        sorok.add(new String[]{"Sorsz.", "Áramkör / kismegszakító", "Tápált szerelvények"});
        int idx = 1;
        for (Map<String, Object> k : korok) {
            int szekrenyRajzId = Funkciok.SzovegSzamma(String.valueOf(k.get("szekreny_rajz_id")));
            if (csakSzekrenyRajzIds != null && !csakSzekrenyRajzIds.isEmpty()
                    && !csakSzekrenyRajzIds.contains(szekrenyRajzId)) {
                continue;
            }
            int korId = Funkciok.SzovegSzamma(String.valueOf(k.get("id")));
            String nyersNev = k.get("nev") == null ? "" : String.valueOf(k.get("nev"));
            int sorszam = Funkciok.SzovegSzamma(String.valueOf(k.get("sorszam")));
            String nev = (nyersNev.isBlank() ? "Névtelen" : nyersNev)
                    + " " + (sorszam > 0 ? sorszam : 1) + ". kismegszakító";
            List<Integer> tagok = mysql.aramkorElemek(korId);
            StringBuilder sb = new StringBuilder();
            for (int elemId : tagok) {
                String tnev = mysql.Leker("rajzelem", "nev", "WHERE id='" + elemId + "'");
                if (tnev == null || tnev.isBlank()) {
                    tnev = "#" + elemId;
                }
                if (sb.length() > 0) {
                    sb.append(", ");
                }
                sb.append(tnev);
            }
            sorok.add(new String[]{String.valueOf(idx++), nev, sb.toString()});
        }
        if (sorok.size() <= 1) {
            return null;
        }
        int rowH = 24;
        int[] colW = {70, 280, 560};
        int w = colW[0] + colW[1] + colW[2] + 40;
        int h = rowH * sorok.size() + 60;
        BufferedImage img = new BufferedImage(w * RENDER_SCALE, h * RENDER_SCALE, BufferedImage.TYPE_INT_RGB);
        Graphics2D g = img.createGraphics();
        g.scale(RENDER_SCALE, RENDER_SCALE);
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
        g.setColor(Color.WHITE);
        g.fillRect(0, 0, w, h);
        g.setColor(new Color(30, 36, 48));
        g.setFont(new Font("SansSerif", Font.BOLD, 14));
        g.drawString("Áramköri lista", 20, 28);

        int x0 = 20;
        int y0 = 44;
        g.setFont(new Font("SansSerif", Font.PLAIN, 11));
        for (int r = 0; r < sorok.size(); r++) {
            int y = y0 + r * rowH;
            if (r == 0) {
                g.setColor(new Color(225, 228, 235));
                g.fillRect(x0, y, colW[0] + colW[1] + colW[2], rowH);
                g.setFont(new Font("SansSerif", Font.BOLD, 11));
            } else {
                g.setFont(new Font("SansSerif", Font.PLAIN, 11));
            }
            g.setColor(new Color(150, 156, 168));
            int cx = x0;
            for (int c = 0; c < 3; c++) {
                g.drawRect(cx, y, colW[c], rowH);
                cx += colW[c];
            }
            g.setColor(new Color(30, 36, 48));
            cx = x0;
            for (int c = 0; c < 3; c++) {
                String txt = rovidit(sorok.get(r)[c], colW[c] / 6);
                g.drawString(txt, cx + 5, y + rowH - 7);
                cx += colW[c];
            }
        }
        g.dispose();
        return img;
    }

    private static String rovidit(String s, int max) {
        if (s == null) {
            return "";
        }
        if (max < 2 || s.length() <= max) {
            return s;
        }
        return s.substring(0, Math.max(1, max - 1)) + "…";
    }

    private static void addImagePage(PDDocument doc, BufferedImage image) throws Exception {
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
    }
}
