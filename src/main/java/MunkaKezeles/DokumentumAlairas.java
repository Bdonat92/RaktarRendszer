package MunkaKezeles;

import FoSzal.Funkciok;
import FoSzal.KezeloFelulet;
import FoSzal.MunkaValasztoDialog;
import java.awt.AlphaComposite;
import java.awt.BasicStroke;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.event.ActionEvent;
import java.awt.event.KeyAdapter;
import java.awt.event.KeyEvent;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.event.MouseWheelEvent;
import java.awt.geom.Point2D;
import java.awt.image.BufferedImage;
import java.io.File;
import java.io.FilenameFilter;
import java.nio.file.Files;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.Date;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;
import java.util.logging.FileHandler;
import java.util.logging.Level;
import java.util.logging.Logger;
import java.util.logging.SimpleFormatter;
import javax.imageio.ImageIO;
import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JFileChooser;
import javax.swing.JInternalFrame;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JSpinner;
import javax.swing.SpinnerNumberModel;
import javax.swing.SwingUtilities;
import javax.swing.SwingWorker;
import javax.swing.border.TitledBorder;
import javax.swing.filechooser.FileNameExtensionFilter;
import javax.swing.plaf.basic.BasicInternalFrameUI;
import org.apache.pdfbox.Loader;
import org.apache.pdfbox.io.RandomAccessReadBufferedFile;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.pdmodel.PDPage;
import org.apache.pdfbox.pdmodel.PDPageContentStream;
import org.apache.pdfbox.pdmodel.common.PDRectangle;
import org.apache.pdfbox.pdmodel.graphics.image.LosslessFactory;
import org.apache.pdfbox.pdmodel.graphics.image.PDImageXObject;
import org.apache.pdfbox.rendering.ImageType;
import org.apache.pdfbox.rendering.PDFRenderer;
import ui.theme.AppTheme;

/**
 * Dokumentum megnyitása (PDF vagy kép), aláírás ráhelyezése, PDF-be mentés.
 */
public class DokumentumAlairas extends JInternalFrame {

    private static final Logger logger = Logger.getLogger(DokumentumAlairas.class.getName());

    static {
        try {
            FileHandler fh = new FileHandler("log/application.log", 5 * 1024 * 1024, 5, true);
            fh.setFormatter(new SimpleFormatter());
            logger.addHandler(fh);
        } catch (Exception e) {
            logger.log(Level.SEVERE, "Logger FileHandler hiba", e);
        }
    }

    /** Render és export DPI — egységesen kezeljük a lapméretet PDF-ben. */
    private static final float RENDER_DPI = 144f;

    private final KezeloFelulet foAblak;

    private final List<BufferedImage> lapKepek = new ArrayList<>();
    private final List<List<Overlay>> raszokOldalankent = new ArrayList<>();

    private int aktivOldal = 0;
    private Overlay kivalasztott = null;

    private BufferedImage alairasSablon;
    private final RajzPanel rajzPanel = new RajzPanel();
    private final JLabel statuszLabel = new JLabel("Nyisson meg dokumentumot.");
    private final JLabel oldalLabel = new JLabel("—");
    private final JSpinner meretSzazalek = new JSpinner(new SpinnerNumberModel(100, 15, 400, 5));
    private final JLabel munkaFelirat = new JLabel("— Nincs kiválasztva —");
    private final JButton btnMunkaValaszt = new JButton("Munka választása…");
    private String valasztottMunkaId;
    private final JComboBox<String> alairasListaCombo = new JComboBox<>();
    private final List<File> alairasFajlok = new ArrayList<>();
    private boolean alairasComboProgram;

    private boolean meretSpinnerProgram = false;

    private BasicInternalFrameUI eredetiUi = null;

    private String utolsoBaseNev = "dokumentum";

    private static final int ATMERETEZO_FOGANTYU_MERET = 12;
    private static final int ATMERETEZO_MIN_SZAZALEK = 15;
    private static final int ATMERETEZO_MAX_SZAZALEK = 400;

    /** Ha true, a lapok PDF renderelésből származnak — exportnál DPI-hez igazítjuk a pontméretet. */
    private boolean lapokPdfBol;

    private static final class Overlay {
        final BufferedImage kep;
        double x;
        double y;
        double w;
        double h;

        Overlay(BufferedImage kep, double x, double y, double w, double h) {
            this.kep = kep;
            this.x = x;
            this.y = y;
            this.w = w;
            this.h = h;
        }

        boolean talalt(double ix, double iy) {
            return ix >= x && iy >= y && ix <= x + w && iy <= y + h;
        }
    }

    public DokumentumAlairas(KezeloFelulet foAblak) {
        super("Dokumentum aláírása", true, true, true, true);
        this.foAblak = foAblak;

        setSize(1100, 720);
        setLocation(80, 60);
        setFrameIcon(new javax.swing.ImageIcon(getClass().getResource("/Kepek/16.png")));

        JPanel felso = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 6));

        JButton btnMegnyit = new JButton("Dokumentum megnyitása…");
        JButton btnAlairasBetolt = new JButton("Aláírás kép betöltése…");
        JButton btnAlairasBeszur = new JButton("Aláírás beszúrása");
        JButton btnTorles = new JButton("Kijelölt törlése");
        JButton btnPdf = new JButton("Mentés PDF-be…");
        JButton btnMunkahoz = new JButton("Mentés a munka mappájába");

        JPanel alairasSor = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        alairasSor.add(new JLabel("Aláírás fájl:"));
        alairasListaCombo.setPreferredSize(new Dimension(280, 26));
        alairasSor.add(alairasListaCombo);

        JButton btnElozo = new JButton("◄ Oldal");
        JButton btnKov = new JButton("Oldal ►");

        felso.add(btnMegnyit);
        felso.add(btnAlairasBetolt);
        felso.add(btnAlairasBeszur);
        felso.add(btnTorles);
        felso.add(btnPdf);
        felso.add(new JLabel(" | "));
        felso.add(btnElozo);
        felso.add(oldalLabel);
        felso.add(btnKov);
        felso.add(new JLabel(" | Méret %:"));
        felso.add(meretSzazalek);
        felso.add(new JLabel(" | "));
        felso.add(alairasSor);

        JPanel also = new JPanel(new BorderLayout(6, 4));
        also.setBorder(new TitledBorder(BorderFactory.createEtchedBorder(), "Munkához mentés (opcionális)"));
        JPanel munkaSor = new JPanel(new FlowLayout(FlowLayout.LEFT));
        munkaSor.add(new JLabel("Munka:"));
        munkaFelirat.setPreferredSize(new Dimension(380, 22));
        munkaSor.add(munkaFelirat);
        munkaSor.add(btnMunkaValaszt);
        munkaSor.add(btnMunkahoz);
        also.add(munkaSor, BorderLayout.CENTER);
        also.add(statuszLabel, BorderLayout.SOUTH);

        btnMegnyit.addActionListener(this::megnyitas);
        btnAlairasBetolt.addActionListener(e -> alairasSablonBetolt());
        btnAlairasBeszur.addActionListener(e -> alairasSablonBeszur());
        btnTorles.addActionListener(e -> kivalasztottTorlese());
        btnPdf.addActionListener(e -> mentesPdf(false));
        btnMunkahoz.addActionListener(e -> mentesPdf(true));
        btnMunkaValaszt.addActionListener(e -> valasszMunkat());
        btnElozo.addActionListener(e -> oldalValtas(-1));
        btnKov.addActionListener(e -> oldalValtas(1));

        meretSzazalek.getModel().addChangeListener(this::meretValtozott);

        frissitAlairasListaCombo();
        alairasListaCombo.addActionListener(e -> alairasListaValasztva());

        rajzPanel.setBackground(new Color(245, 245, 245));
        rajzPanel.setFocusable(true);

        setLayout(new BorderLayout());
        add(felso, BorderLayout.NORTH);
        add(new JScrollPane(rajzPanel), BorderLayout.CENTER);
        add(also, BorderLayout.SOUTH);

        AppTheme.styleFrameTree(this);
        beill();
    }

    private void beill() {
        AppTheme.makeInternalFrameFrameless(this);
        setBorder(BorderFactory.createEmptyBorder());
        if (foAblak.ValtoAblak.getTabCount() == 0) {
            foAblak.ValtoAblak.show();
        }
        foAblak.ValtoAblak.addTab(getTitle(), this);
        foAblak.ValtoAblak.setSelectedIndex(foAblak.ValtoAblak.getTabCount() - 1);
        foAblak.repaint();
    }

    private void valasszMunkat() {
        String id = MunkaValasztoDialog.showDialog(SwingUtilities.getWindowAncestor(this), foAblak,
                "allapot='2'", "Munka kiválasztása");
        if (id == null || id.isEmpty()) {
            return;
        }
        valasztottMunkaId = id;
        String nev = foAblak.mysql.Leker("munkak", "munkanev", "WHERE id='" + id.replace("'", "''") + "'");
        String cim = foAblak.mysql.Leker("munkak", "munkacime", "WHERE id='" + id.replace("'", "''") + "'");
        munkaFelirat.setText(nev + " — " + cim);
    }

    private void frissitAlairasListaCombo() {
        alairasComboProgram = true;
        try {
            alairasListaCombo.removeAllItems();
            alairasFajlok.clear();
            alairasListaCombo.addItem("— Nincs —");
            List<File> mappak = Funkciok.alairasokMappaKeres(foAblak);
            if (mappak.isEmpty()) {
                alairasListaCombo.addItem("(one_drive nincs beállítva)");
                return;
            }
            File elsoLetehozando = mappak.get(0);
            if (!elsoLetehozando.isDirectory()) {
                try {
                    Files.createDirectories(elsoLetehozando.toPath());
                } catch (Exception ignored) {
                }
            }
            List<File> osszes = new ArrayList<>();
            FilenameFilter kepSzuro = (d, name) -> {
                String lower = name.toLowerCase();
                return lower.endsWith(".png") || lower.endsWith(".jpg") || lower.endsWith(".jpeg")
                        || lower.endsWith(".gif") || lower.endsWith(".bmp") || lower.endsWith(".tif")
                        || lower.endsWith(".tiff");
            };
            for (File dir : mappak) {
                if (!dir.isDirectory()) {
                    continue;
                }
                File[] files = dir.listFiles(kepSzuro);
                if (files != null) {
                    for (File f : files) {
                        if (f.isFile()) {
                            osszes.add(f);
                        }
                    }
                }
            }
            if (osszes.isEmpty()) {
                alairasListaCombo.addItem("(nincs kép az Aláírások mappákban)");
                return;
            }
            osszes.sort(Comparator.comparing(File::getName, String.CASE_INSENSITIVE_ORDER));
            Map<String, Long> nevSzam = osszes.stream()
                    .collect(Collectors.groupingBy(f -> f.getName().toLowerCase(), Collectors.counting()));
            for (File f : osszes) {
                alairasFajlok.add(f);
                String nev = f.getName();
                if (nevSzam.getOrDefault(nev.toLowerCase(), 0L) > 1) {
                    File p = f.getParentFile();
                    String szulo = p != null ? p.getName() : "";
                    alairasListaCombo.addItem(szulo.isEmpty() ? nev : szulo + "/" + nev);
                } else {
                    alairasListaCombo.addItem(nev);
                }
            }
        } finally {
            alairasComboProgram = false;
        }
    }

    private void alairasListaValasztva() {
        if (alairasComboProgram) {
            return;
        }
        int ix = alairasListaCombo.getSelectedIndex();
        if (ix <= 0) {
            return;
        }
        int fi = ix - 1;
        if (fi >= alairasFajlok.size()) {
            return;
        }
        File f = alairasFajlok.get(fi);
        try {
            BufferedImage bi = ImageIO.read(f);
            if (bi == null) {
                foAblak.InfoPanel("Nem sikerült beolvasni: " + f.getName());
                return;
            }
            alairasSablon = masolatArgb(bi);
            statuszLabel.setText("Aláírás betöltve: " + f.getName());
        } catch (Exception ex) {
            logger.log(Level.WARNING, "Aláírás lista", ex);
            foAblak.InfoPanel("Hiba: " + ex.getMessage());
        }
    }

    /** Behúzáshoz / külső híváshoz: megnyit egy fájlt ugyanúgy, mint a fájl választó. */
    public void megnyitKulsoFajl(File f) {
        if (f == null || !f.isFile()) {
            return;
        }
        setCursor(Cursor.getPredefinedCursor(Cursor.WAIT_CURSOR));
        SwingWorker<Void, Void> munka = new SwingWorker<Void, Void>() {
            @Override
            protected Void doInBackground() throws Exception {
                betoltFajl(f);
                return null;
            }

            @Override
            protected void done() {
                setCursor(Cursor.getDefaultCursor());
                try {
                    get();
                } catch (Exception ex) {
                    logger.log(Level.SEVERE, "Külső fájl betöltés", ex);
                    Throwable r = ex.getCause() != null ? ex.getCause() : ex;
                    foAblak.InfoPanel("Betöltési hiba: " + r.getMessage());
                    statuszLabel.setText("Hiba a betöltéskor.");
                    return;
                }
                kivalasztott = null;
                aktivOldal = 0;
                SwingUtilities.invokeLater(() -> {
                    rajzPanel.invalidateMeret();
                    rajzPanel.fitNagyitas();
                    rajzPanel.repaint();
                    frissitOldalFelirat();
                    statuszLabel.setText("Betöltve: " + f.getName());
                });
            }
        };
        munka.execute();
    }
    private void megnyitas(ActionEvent e) {
        JFileChooser fc = new JFileChooser();
        fc.setAcceptAllFileFilterUsed(false);
        fc.addChoosableFileFilter(new FileNameExtensionFilter("PDF és képek", "pdf", "png", "jpg", "jpeg", "gif", "bmp", "tif", "tiff"));
        fc.addChoosableFileFilter(new FileNameExtensionFilter("PDF", "pdf"));
        fc.addChoosableFileFilter(new FileNameExtensionFilter("Képek", "png", "jpg", "jpeg", "gif", "bmp", "tif", "tiff"));
        if (fc.showOpenDialog(this) != JFileChooser.APPROVE_OPTION) {
            return;
        }
        File f = fc.getSelectedFile();
        setCursor(Cursor.getPredefinedCursor(Cursor.WAIT_CURSOR));
        SwingWorker<Void, Void> munka = new SwingWorker<Void, Void>() {
            @Override
            protected Void doInBackground() throws Exception {
                betoltFajl(f);
                return null;
            }

            @Override
            protected void done() {
                setCursor(Cursor.getDefaultCursor());
                try {
                    get();
                } catch (Exception ex) {
                    logger.log(Level.SEVERE, "Dokumentum betöltés", ex);
                    Throwable r = ex.getCause() != null ? ex.getCause() : ex;
                    foAblak.InfoPanel("Betöltési hiba: " + r.getMessage());
                    statuszLabel.setText("Hiba a betöltéskor.");
                    return;
                }
                kivalasztott = null;
                aktivOldal = 0;
                SwingUtilities.invokeLater(() -> {
                    rajzPanel.invalidateMeret();
                    rajzPanel.fitNagyitas();
                    rajzPanel.repaint();
                    frissitOldalFelirat();
                    statuszLabel.setText("Betöltve: " + f.getName());
                });
            }
        };
        munka.execute();
    }

    private void betoltFajl(File f) throws Exception {
        String nev = f.getName();
        String ext = "";
        int p = nev.lastIndexOf('.');
        if (p > 0) {
            ext = nev.substring(p + 1).toLowerCase();
        }
        utolsoBaseNev = p > 0 ? nev.substring(0, p) : nev;

        List<BufferedImage> ujLapok = new ArrayList<>();
        lapokPdfBol = "pdf".equals(ext);
        if ("pdf".equals(ext)) {
            try (PDDocument doc = Loader.loadPDF(new RandomAccessReadBufferedFile(f))) {
                PDFRenderer renderer = new PDFRenderer(doc);
                int n = doc.getNumberOfPages();
                for (int i = 0; i < n; i++) {
                    BufferedImage bim = renderer.renderImageWithDPI(i, RENDER_DPI, ImageType.ARGB);
                    ujLapok.add(bim);
                }
            }
        } else {
            BufferedImage bi = ImageIO.read(f);
            if (bi == null) {
                throw new IllegalArgumentException("A kép formátuma nem támogatott (ImageIO).");
            }
            ujLapok.add(bi);
        }

        synchronized (lapKepek) {
            lapKepek.clear();
            raszokOldalankent.clear();
            lapKepek.addAll(ujLapok);
            for (int i = 0; i < lapKepek.size(); i++) {
                raszokOldalankent.add(new ArrayList<>());
            }
        }
    }

    private Overlay felulrolTalalat(double ix, double iy) {
        if (aktivOldal < 0 || aktivOldal >= raszokOldalankent.size()) {
            return null;
        }
        List<Overlay> lista = raszokOldalankent.get(aktivOldal);
        for (int i = lista.size() - 1; i >= 0; i--) {
            Overlay o = lista.get(i);
            if (o.talalt(ix, iy)) {
                return o;
            }
        }
        return null;
    }

    private void alairasSablonBetolt() {
        JFileChooser fc = new JFileChooser();
        fc.addChoosableFileFilter(new FileNameExtensionFilter("Képek", "png", "jpg", "jpeg", "gif", "bmp", "tif", "tiff"));
        if (fc.showOpenDialog(this) != JFileChooser.APPROVE_OPTION) {
            return;
        }
        try {
            BufferedImage bi = ImageIO.read(fc.getSelectedFile());
            if (bi == null) {
                foAblak.InfoPanel("Nem sikerült beolvasni a képet.");
                return;
            }
            alairasSablon = masolatArgb(bi);
            statuszLabel.setText("Aláírás sablon betöltve.");
        } catch (Exception ex) {
            logger.log(Level.SEVERE, "Sablon betöltés", ex);
            foAblak.InfoPanel("Hiba: " + ex.getMessage());
        }
    }

    private void alairasSablonBeszur() {
        if (alairasSablon == null) {
            foAblak.InfoPanel("Előbb töltse be az aláírás képét.");
            return;
        }
        BufferedImage lap = getAktivLap();
        if (lap == null) {
            foAblak.InfoPanel("Előbb nyisson meg dokumentumot.");
            return;
        }
        BufferedImage uj = masolatArgb(alairasSablon);
        double maxSzel = lap.getWidth() * 0.35;
        double maxMag = lap.getHeight() * 0.35;
        double arany = Math.min(maxSzel / uj.getWidth(), maxMag / uj.getHeight());
        if (arany > 1) {
            arany = 1;
        }
        double w = uj.getWidth() * arany;
        double h = uj.getHeight() * arany;
        double x = (lap.getWidth() - w) / 2;
        double y = (lap.getHeight() - h) / 2;
        Overlay o = new Overlay(uj, x, y, w, h);
        raszokOldalankent.get(aktivOldal).add(o);
        kivalasztott = o;
        meretSpinnerFrissit(o);
        rajzPanel.repaint();
    }

    private BufferedImage getAktivLap() {
        if (aktivOldal < 0 || aktivOldal >= lapKepek.size()) {
            return null;
        }
        return lapKepek.get(aktivOldal);
    }

    private void kivalasztottTorlese() {
        if (kivalasztott == null) {
            return;
        }
        raszokOldalankent.get(aktivOldal).remove(kivalasztott);
        kivalasztott = null;
        rajzPanel.repaint();
    }

    private void oldalValtas(int delta) {
        if (lapKepek.isEmpty()) {
            return;
        }
        int uj = aktivOldal + delta;
        if (uj < 0 || uj >= lapKepek.size()) {
            return;
        }
        aktivOldal = uj;
        kivalasztott = null;
        rajzPanel.fitNagyitas();
        rajzPanel.repaint();
        frissitOldalFelirat();
    }

    private void frissitOldalFelirat() {
        if (lapKepek.isEmpty()) {
            oldalLabel.setText("—");
        } else {
            oldalLabel.setText((aktivOldal + 1) + " / " + lapKepek.size());
        }
    }

    private void meretValtozott(javax.swing.event.ChangeEvent e) {
        if (meretSpinnerProgram || kivalasztott == null) {
            return;
        }
        int sz = ((Number) meretSzazalek.getValue()).intValue();
        alkalmazSzazalek(kivalasztott, sz);
        rajzPanel.repaint();
    }

    private void meretSpinnerFrissit(Overlay o) {
        meretSpinnerProgram = true;
        try {
            double natW = o.kep.getWidth();
            int sz = (int) Math.round(100.0 * (o.w / natW));
            if (sz < 15) {
                sz = 15;
            }
            if (sz > 400) {
                sz = 400;
            }
            meretSzazalek.setValue(sz);
        } finally {
            meretSpinnerProgram = false;
        }
    }

    private static void alkalmazSzazalek(Overlay o, int szazalek) {
        double natW = o.kep.getWidth();
        double natH = o.kep.getHeight();
        double kozepX = o.x + o.w / 2;
        double kozepY = o.y + o.h / 2;
        double f = szazalek / 100.0;
        o.w = natW * f;
        o.h = natH * f;
        o.x = kozepX - o.w / 2;
        o.y = kozepY - o.h / 2;
    }

    private static void alkalmazSzazalekJobbAlsoSarokkal(Overlay o, int szazalek) {
        double natW = o.kep.getWidth();
        double natH = o.kep.getHeight();
        double f = szazalek / 100.0;
        o.w = natW * f;
        o.h = natH * f;
    }

    private void mentesPdf(boolean munkaMappaba) {
        if (lapKepek.isEmpty()) {
            foAblak.InfoPanel("Nincs megnyitott dokumentum.");
            return;
        }
        if ("Nincs".equals(foAblak.one_drive) && munkaMappaba) {
            foAblak.InfoPanel("Nincs beállítva Google Drive / dokumentum hely — előbb a beállításokban.");
            return;
        }

        File cel;
        if (munkaMappaba) {
            if (valasztottMunkaId == null || valasztottMunkaId.isEmpty()) {
                foAblak.InfoPanel("Válasszon munkát (Munka választása…).");
                return;
            }
            String mappa = Funkciok.munkaGyokerMappa(foAblak, valasztottMunkaId);
            if (mappa == null) {
                foAblak.InfoPanel("Nem sikerült meghatározni a munka mappáját.");
                return;
            }
            File dir = new File(mappa);
            if (!dir.exists()) {
                int ok = JOptionPane.showConfirmDialog(this,
                        "A mappa nem létezik: létrehozzuk?\n" + dir.getAbsolutePath(),
                        "Mappa",
                        JOptionPane.YES_NO_OPTION);
                if (ok != JOptionPane.YES_OPTION) {
                    return;
                }
                if (!dir.mkdirs()) {
                    foAblak.InfoPanel("Nem sikerült létrehozni a mappát.");
                    return;
                }
            }
            String ts = new SimpleDateFormat("yyyyMMdd_HHmmss").format(new Date());
            cel = new File(dir, biztonsagosFajlnev("Alairt_" + utolsoBaseNev + "_" + ts + ".pdf"));
        } else {
            JFileChooser fc = new JFileChooser();
            fc.setSelectedFile(new File(biztonsagosFajlnev("Alairt_" + utolsoBaseNev + ".pdf")));
            fc.addChoosableFileFilter(new FileNameExtensionFilter("PDF", "pdf"));
            if (fc.showSaveDialog(this) != JFileChooser.APPROVE_OPTION) {
                return;
            }
            cel = fc.getSelectedFile();
            String path = cel.getAbsolutePath();
            if (!path.toLowerCase().endsWith(".pdf")) {
                cel = new File(path + ".pdf");
            }
        }

        try {
            exportPdf(cel);
            statuszLabel.setText("Elmentve: " + cel.getAbsolutePath());
            foAblak.InfoPanel("PDF elmentve:\n" + cel.getAbsolutePath());
        } catch (Exception ex) {
            logger.log(Level.SEVERE, "PDF mentés", ex);
            foAblak.InfoPanel("Mentési hiba: " + ex.getMessage());
        }
    }

    private static String biztonsagosFajlnev(String nev) {
        return nev.replaceAll("[\\\\/:*?\"<>|]", "_");
    }

    private BufferedImage osszerakOldal(int pageIndex) {
        BufferedImage alap = lapKepek.get(pageIndex);
        BufferedImage out = new BufferedImage(alap.getWidth(), alap.getHeight(), BufferedImage.TYPE_INT_RGB);
        Graphics2D g = out.createGraphics();
        g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BICUBIC);
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g.setColor(Color.WHITE);
        g.fillRect(0, 0, out.getWidth(), out.getHeight());
        g.drawImage(alap, 0, 0, null);
        g.setComposite(AlphaComposite.SrcOver);
        for (Overlay o : raszokOldalankent.get(pageIndex)) {
            g.drawImage(o.kep, (int) Math.round(o.x), (int) Math.round(o.y),
                    (int) Math.round(o.w), (int) Math.round(o.h), null);
        }
        g.dispose();
        return out;
    }

    private void exportPdf(File cel) throws Exception {
        try (PDDocument doc = new PDDocument()) {
            for (int i = 0; i < lapKepek.size(); i++) {
                BufferedImage lapImg = osszerakOldal(i);
                float wPt;
                float hPt;
                if (lapokPdfBol) {
                    wPt = lapImg.getWidth() * 72f / RENDER_DPI;
                    hPt = lapImg.getHeight() * 72f / RENDER_DPI;
                } else {
                    wPt = lapImg.getWidth();
                    hPt = lapImg.getHeight();
                }
                PDPage page = new PDPage(new PDRectangle(wPt, hPt));
                doc.addPage(page);
                PDImageXObject xobj = LosslessFactory.createFromImage(doc, lapImg);
                try (PDPageContentStream cs = new PDPageContentStream(doc, page)) {
                    cs.drawImage(xobj, 0, 0, wPt, hPt);
                }
            }
            doc.save(cel);
        }
    }

    private static BufferedImage masolatArgb(BufferedImage src) {
        BufferedImage dst = new BufferedImage(src.getWidth(), src.getHeight(), BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = dst.createGraphics();
        g.drawImage(src, 0, 0, null);
        g.dispose();
        return dst;
    }

    private final class RajzPanel extends JPanel {

        private double nagyitas = 1;
        private double offsetX;
        private double offsetY;
        private boolean huzas;
        private boolean atmeretezes;
        private double huzasDeltaX;
        private double huzasDeltaY;

        RajzPanel() {
            MouseAdapter ma = new MouseAdapter() {
                @Override
                public void mousePressed(MouseEvent e) {
                    requestFocusInWindow();
                    if (kivalasztott != null && atmeretezoFogantyunVan(kivalasztott, e.getX(), e.getY())) {
                        huzas = false;
                        atmeretezes = true;
                        setCursor(Cursor.getPredefinedCursor(Cursor.SE_RESIZE_CURSOR));
                        return;
                    }
                    Point2D img = kepernyoTolap(e.getX(), e.getY());
                    if (img == null) {
                        return;
                    }
                    double ix = img.getX();
                    double iy = img.getY();
                    Overlay talalat = felulrolTalalat(ix, iy);
                    kivalasztott = talalat;
                    if (talalat != null) {
                        huzas = true;
                        atmeretezes = false;
                        huzasDeltaX = ix - talalat.x;
                        huzasDeltaY = iy - talalat.y;
                        meretSpinnerFrissit(talalat);
                        repaint();
                        return;
                    }
                    huzas = false;
                    atmeretezes = false;
                    repaint();
                }

                @Override
                public void mouseReleased(MouseEvent e) {
                    huzas = false;
                    atmeretezes = false;
                    frissitKurzor(e);
                }

                @Override
                public void mouseDragged(MouseEvent e) {
                    if (kivalasztott == null) {
                        return;
                    }
                    Point2D img = kepernyoTolap(e.getX(), e.getY());
                    if (img == null) {
                        return;
                    }
                    if (atmeretezes) {
                        double skalaX = (img.getX() - kivalasztott.x) / kivalasztott.kep.getWidth();
                        double skalaY = (img.getY() - kivalasztott.y) / kivalasztott.kep.getHeight();
                        int szazalek = (int) Math.round(100.0 * Math.max(skalaX, skalaY));
                        szazalek = Math.max(ATMERETEZO_MIN_SZAZALEK, Math.min(ATMERETEZO_MAX_SZAZALEK, szazalek));
                        alkalmazSzazalekJobbAlsoSarokkal(kivalasztott, szazalek);
                        meretSpinnerFrissit(kivalasztott);
                    } else if (huzas) {
                        kivalasztott.x = img.getX() - huzasDeltaX;
                        kivalasztott.y = img.getY() - huzasDeltaY;
                    }
                    frissitKurzor(e);
                    repaint();
                }

                @Override
                public void mouseMoved(MouseEvent e) {
                    frissitKurzor(e);
                }

                @Override
                public void mouseExited(MouseEvent e) {
                    setCursor(Cursor.getDefaultCursor());
                }
            };
            addMouseListener(ma);
            addMouseMotionListener(ma);

            addMouseWheelListener((MouseWheelEvent e) -> {
                if (kivalasztott == null) {
                    return;
                }
                int notches = e.getWheelRotation();
                int sz = ((Number) meretSzazalek.getValue()).intValue();
                sz -= notches * 5;
                sz = Math.max(15, Math.min(400, sz));
                meretSzazalek.setValue(sz);
            });

            addKeyListener(new KeyAdapter() {
                @Override
                public void keyPressed(KeyEvent e) {
                    if (e.getKeyCode() == KeyEvent.VK_DELETE) {
                        kivalasztottTorlese();
                    }
                }
            });
        }

        private boolean atmeretezoFogantyunVan(Overlay o, int sx, int sy) {
            int ox = (int) Math.round(offsetX + o.x * nagyitas);
            int oy = (int) Math.round(offsetY + o.y * nagyitas);
            int ow = (int) Math.round(o.w * nagyitas);
            int oh = (int) Math.round(o.h * nagyitas);
            int hx = ox + ow - ATMERETEZO_FOGANTYU_MERET;
            int hy = oy + oh - ATMERETEZO_FOGANTYU_MERET;
            return sx >= hx - 3 && sy >= hy - 3
                    && sx <= hx + ATMERETEZO_FOGANTYU_MERET + 3
                    && sy <= hy + ATMERETEZO_FOGANTYU_MERET + 3;
        }

        private void frissitKurzor(MouseEvent e) {
            if (kivalasztott != null && atmeretezoFogantyunVan(kivalasztott, e.getX(), e.getY())) {
                setCursor(Cursor.getPredefinedCursor(Cursor.SE_RESIZE_CURSOR));
                return;
            }
            Point2D img = kepernyoTolap(e.getX(), e.getY());
            if (img != null && felulrolTalalat(img.getX(), img.getY()) != null) {
                setCursor(Cursor.getPredefinedCursor(Cursor.MOVE_CURSOR));
                return;
            }
            setCursor(Cursor.getDefaultCursor());
        }

        private Point2D.Double kepernyoTolap(int sx, int sy) {
            BufferedImage lap = getAktivLap();
            if (lap == null) {
                return null;
            }
            double ix = (sx - offsetX) / nagyitas;
            double iy = (sy - offsetY) / nagyitas;
            return new Point2D.Double(ix, iy);
        }

        void invalidateMeret() {
            nagyitas = 1;
            offsetX = 0;
            offsetY = 0;
        }

        void fitNagyitas() {
            BufferedImage lap = getAktivLap();
            if (lap == null) {
                return;
            }
            int pw = Math.max(100, getWidth());
            int ph = Math.max(100, getHeight());
            nagyitas = Math.min((pw - 32.0) / lap.getWidth(), (ph - 32.0) / lap.getHeight());
            if (nagyitas <= 0 || Double.isInfinite(nagyitas)) {
                nagyitas = 1;
            }
            offsetX = (pw - lap.getWidth() * nagyitas) / 2;
            offsetY = (ph - lap.getHeight() * nagyitas) / 2;
        }

        @Override
        public Dimension getPreferredSize() {
            BufferedImage lap = getAktivLap();
            if (lap == null) {
                return new Dimension(640, 480);
            }
            fitNagyitas();
            int w = (int) Math.ceil(lap.getWidth() * nagyitas + 40);
            int h = (int) Math.ceil(lap.getHeight() * nagyitas + 40);
            return new Dimension(w, h);
        }

        @Override
        protected void paintComponent(Graphics g) {
            super.paintComponent(g);
            BufferedImage lap = getAktivLap();
            if (lap == null) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setColor(Color.GRAY);
                g2.drawString("Nyisson meg PDF-et vagy képet.", 24, 48);
                g2.dispose();
                return;
            }

            fitNagyitas();

            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BICUBIC);
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);

            int dx = (int) Math.round(offsetX);
            int dy = (int) Math.round(offsetY);
            int dw = (int) Math.round(lap.getWidth() * nagyitas);
            int dh = (int) Math.round(lap.getHeight() * nagyitas);
            g2.drawImage(lap, dx, dy, dw, dh, null);

            g2.setComposite(AlphaComposite.SrcOver);
            for (Overlay o : raszokOldalankent.get(aktivOldal)) {
                int ox = (int) Math.round(dx + o.x * nagyitas);
                int oy = (int) Math.round(dy + o.y * nagyitas);
                int ow = (int) Math.round(o.w * nagyitas);
                int oh = (int) Math.round(o.h * nagyitas);
                g2.drawImage(o.kep, ox, oy, ow, oh, null);
                if (o == kivalasztott) {
                    g2.setColor(new Color(0, 120, 215));
                    g2.setStroke(new BasicStroke(2f));
                    g2.drawRect(ox, oy, ow, oh);
                    int hx = ox + ow - ATMERETEZO_FOGANTYU_MERET;
                    int hy = oy + oh - ATMERETEZO_FOGANTYU_MERET;
                    g2.setColor(Color.WHITE);
                    g2.fillRect(hx, hy, ATMERETEZO_FOGANTYU_MERET, ATMERETEZO_FOGANTYU_MERET);
                    g2.setColor(new Color(0, 120, 215));
                    g2.drawRect(hx, hy, ATMERETEZO_FOGANTYU_MERET, ATMERETEZO_FOGANTYU_MERET);
                }
            }
            g2.dispose();
        }
    }
}

