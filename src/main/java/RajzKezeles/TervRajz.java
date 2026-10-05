package RajzKezeles;

import java.util.logging.FileHandler;
import java.util.logging.SimpleFormatter;

import java.awt.AlphaComposite;
import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.Image;
import java.awt.Polygon;
import java.awt.Rectangle;
import java.awt.RenderingHints;
import java.awt.Stroke;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.io.File;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.Objects;
import java.util.Set;
import java.util.logging.Level;
import java.util.logging.Logger;
import javax.imageio.ImageIO;
import javax.swing.Icon;
import javax.swing.ImageIcon;
import javax.swing.JLabel;

public class TervRajz extends JLabel {
    private static final Logger logger = Logger.getLogger(TervRajz.class.getName());
    private static final int MOZGATO_IKON_MERET_PX = 18;
    private static final int MOZGATO_IKON_ELTOLAS_PX = 6;
    static {
        try {
            FileHandler fh = new FileHandler("log/application.log", 5 * 1024 * 1024, 5, true);
            fh.setFormatter(new SimpleFormatter());
            logger.addHandler(fh);
        } catch (IOException e) {
            logger.log(Level.SEVERE, "Hiba történt a logger FileHandler inicializálása közben", e);
        }
    }


        int width;
        //public int megjelenit = 1;
        public int folyamatos = 0;
        ImageIcon icon;
        public int X1 = 0;
        public int X2 = 0;
        public int Y1 = 0;
        public int Y2 = 0;
        /** Kapcsolat-görbe rajzolása közben a kontroll pont (folyamatos=6). */
        public int curveCpX = 0;
        public int curveCpY = 0;
        /** Méretvonal előnézet (folyamatos=7): mért szakasz + eltolva kirajzolt vonal. */
        public int meretEloSx1;
        public int meretEloSy1;
        public int meretEloSx2;
        public int meretEloSy2;
        public int meretEloDx1;
        public int meretEloDy1;
        public int meretEloDx2;
        public int meretEloDy2;
        public String meretEloFelirat = "";
        public int szelesseg = 25;
        public int hosszusag = 25;
        public boolean referenciaMeresAktiv = false;
        public int referenciaMeresX1 = 0;
        public int referenciaMeresY1 = 0;
        public int referenciaMeresX2 = 0;
        public int referenciaMeresY2 = 0;
        public String referenciaMeresFelirat = "";
        public double Oszto = 1.0;
        /** Skálázott rajz méret (EredetiW×Oszto) – az elemek koordinátái ehhez igazodnak, nem a JLabel teljes méretéhez. */
        public int megjelenitettRajzW = 0;
        public int megjelenitettRajzH = 0;
        public String ikonAlapMappa = "";
        public boolean racsLathato = false;
        public int racsLepes = 25;
        /** Falnézet vászon (nincs alaprajz PNG háttér). */
        public boolean falNezetMod = false;
        public String falNezetCim = "";
        /** Falnézet BAL/JOBB címke (fali szerelés meta első betűje). */
        public String falNezetBalCimke = "B";
        public String falNezetJobbCimke = "J";
        public double falNezetFalHosszCm = 0;
        public double falNezetMagassagCm = 0;
        public double falNezetMarany = 0;
        public int falVaszonLogW = 0;
        public int falVaszonLogH = 0;
        private transient int falLayoutCacheW = -1;
        private transient int falLayoutCacheH = -1;
        private transient double falLayoutCacheHosszCm = -1.0;
        private transient double falLayoutCacheMagassagCm = -1.0;
        private transient double falLayoutCacheMarany = -1.0;
        public int falBelsőBal = 8;
        public int falBelsőFelso = 30;
        public int falBelsőPadloY = 0;

        public void frissitFalNezetLayout() {
            if (!falNezetMod || falNezetMarany <= 0) {
                return;
            }
            int ujFalVaszonLogW = FalNezetKoordinata.vaszonLogSzelessegPx(falNezetFalHosszCm, falNezetMarany);
            int ujFalVaszonLogH = FalNezetKoordinata.vaszonLogMagassagPx(falNezetMagassagCm, falNezetMarany);
            int cw = getWidth() > 0 ? getWidth() : FalNezetKoordinata.teljesKepSzelesseg(ujFalVaszonLogW);
            int ch = getHeight() > 0 ? getHeight() : FalNezetKoordinata.teljesKepMagassag(ujFalVaszonLogH);
            if (falLayoutCacheW == cw
                    && falLayoutCacheH == ch
                    && Double.compare(falLayoutCacheHosszCm, falNezetFalHosszCm) == 0
                    && Double.compare(falLayoutCacheMagassagCm, falNezetMagassagCm) == 0
                    && Double.compare(falLayoutCacheMarany, falNezetMarany) == 0) {
                return;
            }
            falVaszonLogW = ujFalVaszonLogW;
            falVaszonLogH = ujFalVaszonLogH;
            FalNezetKoordinata.FalNezetKitoltoLayout lay = FalNezetKoordinata.szamitKitoltoLayout(
                    cw, ch, falVaszonLogW, falVaszonLogH);
            Oszto = lay.oszto;
            falBelsőBal = lay.belsőBal;
            falBelsőFelso = lay.belsőFelso;
            falBelsőPadloY = lay.belsőPadloY;
            falLayoutCacheW = cw;
            falLayoutCacheH = ch;
            falLayoutCacheHosszCm = falNezetFalHosszCm;
            falLayoutCacheMagassagCm = falNezetMagassagCm;
            falLayoutCacheMarany = falNezetMarany;
        }

        public int[] falElemKepKord(RajzElem elem) {
            if (elem == null) {
                return new int[] {0, 0, 0, 0};
            }
            int iw = Math.max(1, (int) Math.round(elem.EgyenesX2 * Oszto));
            int ih = Math.max(1, (int) Math.round(elem.EgyenesY2 * Oszto));
            int sx = FalNezetKoordinata.logXToScreen(elem.EgyenesX1, falBelsőBal, Oszto);
            int sy = FalNezetKoordinata.logYPadloToScreenTop(elem.EgyenesY1, elem.EgyenesY2, falBelsőPadloY, Oszto);
            return new int[] {sx, sy, iw, ih};
        }

        /** Falnézeti ikon kattintható területe (szekrény: min. 20×20 px, mint a rajzolásnál). */
        private int[] falIkonHitKord(RajzElem elem) {
            int[] fk = falElemKepKord(elem);
            if (falNezetMod && elem != null && elem.Tipus == 4
                    && SzekrenyService.isSzekrenyIkon(elem.nev, elem.Tipus_nev)) {
                fk[2] = Math.max(20, fk[2]);
                fk[3] = Math.max(20, fk[3]);
            }
            return fk;
        }
        /** Falnézet elemek jelölései az alaprajzon (töltve: {@link RajzElemKapcsolatService}). */
        public final List<FalSzinkronJelolo> falSzinkronJelolok = new ArrayList<>();
        /** Automata nyomvonal-tervező előnézet (nem perzisztált). */
        public NyomvonalTerv nyomvonalTerv;
        /** Sorolt szerelvénycsoportok rajz-metaadat (megjelenítés + hover). */
        public final List<SoroltCsoportRajzInfo> soroltCsoportRajzLista = new ArrayList<>();
        /** Egyedi falnézet-ikonok elrejtése, ha csoportos jelölő rajzolódik. */
        public final Set<Integer> soroltRejettFalNezetElemIds = new HashSet<>();
        /** Csoport jelölő képpont-eltolása (csak alaprajz megjelenítés; nem ír DB-be). */
        public final java.util.Map<Integer, int[]> soroltCsoportRajzEltolas = new java.util.HashMap<>();
        /** Falnézeti pozíció-feliratok már kirajzolt téglalapjai – ütközés esetén feljebb tolva (sorolt elemek). */
        private final java.util.List<java.awt.Rectangle> falNezetMeretFeliratHelyek = new java.util.ArrayList<>();
        /** Alaprajz: F-sorszám feliratok már lefoglalt helyei (export, egymásra takarás elkerülése). */
        private final java.util.List<java.awt.Rectangle> falSorszamFeliratHelyek = new java.util.ArrayList<>();

        public int soroltRajzX(SoroltCsoportRajzInfo info) {
            if (info == null) {
                return 0;
            }
            int[] eltol = soroltCsoportRajzEltolas.get(info.csoportId);
            return info.rajzX + (eltol != null ? eltol[0] : 0);
        }

        public int soroltRajzY(SoroltCsoportRajzInfo info) {
            if (info == null) {
                return 0;
            }
            int[] eltol = soroltCsoportRajzEltolas.get(info.csoportId);
            return info.rajzY + (eltol != null ? eltol[1] : 0);
        }
        private transient Map<Integer, String> exportFalNezetSorszamok = Map.of();
        private transient boolean exportFalIranyCimkekMindig = false;
        private transient boolean exportFalIranyCimkekLathatok = true;
        /** PDF export: falnézet szám (F1…) kattintható területei logikai rajzkoordinátában. */
        private transient final List<FalNezetPdfHivatkozas> exportFalNezetPdfHivatkozasok = new ArrayList<>();
        private transient int exportUtolsoLogikaiSzelesseg = 1;
        private transient int exportUtolsoLogikaiMagassag = 1;
        private transient double exportUtolsoKepSkala = 1.0;
        /** PDF export: ikon-raszter a végső felbontáson épüljön (1.0 = képernyő, nincs túl-skálázás). */
        private transient double exportIkonSkala = 1.0;
        /** PDF export: ezeket az elem-id-kat (eszköztípus rejtve) ne rajzoljuk ki. */
        private transient Set<Integer> exportKizartElemIds = java.util.Set.of();
        /**
         * PDF export: csak a rajzon látható elemek (Megjelenítés panel / fa rejtés – {@code Megjelenit}).
         * Ilyenkor az export párbeszéd „Megjelenítés” fája nem írja felül a láthatóságot.
         */
        private transient boolean exportCsakRajzonMegjelenitett = false;
        /**
         * PDF export: a jelölők elrejtése után, festés előtt lefutó sorolt-csoport újraszámolás
         * (mint a „Megjelenítés” panelnél: a rejtett elemek kiesnek a sorolásból, üres csoport eltűnik).
         */
        private transient Runnable exportSoroltRecompute;
        /**
         * PDF export – tisztított falnézet: piros pozíció-feliratok elrejtése, azonos méretek csak
         * egyszer, ikonok a méretvonalak fölött. Csak exportkor true (a szerkesztő nézetet nem érinti).
         */
        private transient boolean exportFalNezetTisztitott = false;
        /** PDF export – már kirajzolt perem-méretek (cm), az ismétlődő dimenzió kihagyásához. */
        private final transient Set<Integer> exportRajzoltPeremCm = new HashSet<>();
        /** PDF export – már kirajzolt magasság-méretek (cm), az ismétlődő dimenzió kihagyásához. */
        private final transient Set<Integer> exportRajzoltMagassagCm = new HashSet<>();
        /** PDF export – méretvonalak és feliratok skálája (ikonokhoz igazítva). */
        private transient float exportFalCadRajzSkala = 1f;

        /** PDF hiperhivatkozás célja: {@link #exportFalNezetPdfHivatkozasok} egy téglalapja. */
        public static final class FalNezetPdfHivatkozas {
            public final int falElemId;
            public final int x;
            public final int y;
            public final int w;
            public final int h;

            public FalNezetPdfHivatkozas(int falElemId, int x, int y, int w, int h) {
                this.falElemId = falElemId;
                this.x = x;
                this.y = y;
                this.w = Math.max(1, w);
                this.h = Math.max(1, h);
            }
        }

        public List<FalNezetPdfHivatkozas> exportFalNezetPdfHivatkozasok() {
            return List.copyOf(exportFalNezetPdfHivatkozasok);
        }

        public int exportUtolsoLogikaiSzelesseg() {
            return exportUtolsoLogikaiSzelesseg;
        }

        public int exportUtolsoLogikaiMagassag() {
            return exportUtolsoLogikaiMagassag;
        }

        public double exportUtolsoKepSkala() {
            return exportUtolsoKepSkala;
        }

        /** PDF export előtt: a megjelenítésből kikapcsolt eszköztípusok elem-id-jai. */
        public void setExportKizartElemIds(Set<Integer> kizart) {
            this.exportKizartElemIds = (kizart == null || kizart.isEmpty())
                    ? java.util.Set.of() : new java.util.HashSet<>(kizart);
        }

        /** PDF export: a rajz aktuális láthatósága ({@code Megjelenit}) legyen az irányadó. */
        public void setExportCsakRajzonMegjelenitett(boolean csakRajzonMegjelenitett) {
            this.exportCsakRajzonMegjelenitett = csakRajzonMegjelenitett;
        }

        /** PDF export előtt (alaprajz): sorolt-csoport újraszámoló a látható jelölőkből. */
        public void setExportSoroltRecompute(Runnable recompute) {
            this.exportSoroltRecompute = recompute;
        }
        /** Opcionális kép a szerkezeti rajz alatt (Háttérkép mappa → ertek útvonal). */
        private transient BufferedImage hatterAlapRaster = null;
        private transient String hatterAlapUtvonalCache = "";
        /** Ecset/radír: a betöltött kép másolata natív felbontásban (ARGB); null = nincs nyitott pixel szerkesztés. */
        private transient BufferedImage hatterSzerkesztettRaster = null;
        /** Gyors megjelenítési cache az aktuális komponensmérethez, hogy ecset közben ne kelljen minden frame-ben újraskálázni. */
        private transient BufferedImage hatterMegjelenitesiCache = null;
        private transient int hatterMegjelenitesiCacheSzelesseg = -1;
        private transient int hatterMegjelenitesiCacheMagassag = -1;
        private transient int hatterMegjelenitesiForrasSzelesseg = -1;
        private transient int hatterMegjelenitesiForrasMagassag = -1;
        /** Photoshop-szerű körvonal előnézet ecsethez/radírhoz. */
        private transient boolean hatterEcsetKurzorLatszik = false;
        private transient boolean hatterEcsetKurzorRadir = false;
        private transient int hatterEcsetKurzorCx = -1;
        private transient int hatterEcsetKurzorCy = -1;
        private transient float hatterEcsetKurzorMeretPx = 18f;

        public boolean kijelolesDobozAktiv = false;
        public int kijelolesX1 = 0;
        public int kijelolesY1 = 0;
        public int kijelolesX2 = 0;
        public int kijelolesY2 = 0;
        //Gyári szín lista
        public ArrayList<Color> Szinek = new ArrayList<Color>();
        public ArrayList<String> SzinekN = new ArrayList<String>();
        
        //Lista az elemekről
        public ArrayList<RajzElem> Elemek = new ArrayList<RajzElem>();

        private static final Map<String, BufferedImage> IKON_FORRAS_GYORS = new ConcurrentHashMap<>();

        public void invalidateIkonKirajzolasGyorsitotarak() {
            for (RajzElem e : Elemek) {
                if (e != null) {
                    e.ikonKirajzolasGyorsitotarTorol();
                }
            }
        }

        public void setMegjelenitettRajzMeret(int w, int h) {
            megjelenitettRajzW = Math.max(0, w);
            megjelenitettRajzH = Math.max(0, h);
            invalidateHatterMegjelenitesiCache();
        }

        public BufferedImage exportTeljesRajzKep(Set<Integer> exportTipusok,
                Map<Integer, String> falNezetSorszamok, boolean falIranyCimkekMindig,
                boolean falIranyCimkekLathatok) {
            return exportTeljesRajzKep(exportTipusok, falNezetSorszamok, falIranyCimkekMindig,
                    falIranyCimkekLathatok, 1.0);
        }

        public BufferedImage exportTeljesRajzKep(Set<Integer> exportTipusok,
                Map<Integer, String> falNezetSorszamok, boolean falIranyCimkekMindig,
                boolean falIranyCimkekLathatok, double exportScale) {
            int w = Math.max(1, falNezetMod ? getWidth() : rajzKoordinataSzelesseg());
            int h = Math.max(1, falNezetMod ? getHeight() : rajzKoordinataMagassag());
            if (falNezetMod) {
                frissitFalNezetLayout();
                w = Math.max(w, FalNezetKoordinata.teljesKepSzelesseg(falVaszonLogW));
                h = Math.max(h, FalNezetKoordinata.teljesKepMagassag(falVaszonLogH));
            }
            double skala = Math.max(1.0, exportScale);
            int kepW = Math.max(1, (int) Math.ceil(w * skala));
            int kepH = Math.max(1, (int) Math.ceil(h * skala));

            Dimension regiMeret = getSize();
            Map<Integer, String> regiSorszamok = exportFalNezetSorszamok;
            boolean regiIrany = exportFalIranyCimkekMindig;
            boolean regiIranyLathatok = exportFalIranyCimkekLathatok;
            List<Boolean> regiLathatosag = new ArrayList<>(Elemek.size());
            for (RajzElem elem : Elemek) {
                regiLathatosag.add(elem != null ? elem.Megjelenit : Boolean.FALSE);
                if (elem != null && elem.Megjelenit) {
                    boolean tipusKizart = exportTipusok != null && !exportTipusok.isEmpty()
                            && !exportTipusok.contains(elem.Tipus);
                    boolean idKizart = !exportCsakRajzonMegjelenitett && !exportKizartElemIds.isEmpty()
                            && elem.getId() > 0 && exportKizartElemIds.contains(elem.getId());
                    if (tipusKizart || idKizart) {
                        elem.Megjelenit = false;
                    }
                }
            }
            // Alaprajzi szinkron-jelölők (falnézeten készült szerelvények) ideiglenes elrejtése
            // a kikapcsolt eszköztípusoknál — hogy az export és a „Megjelenítés” panel egyezzen.
            List<Boolean> regiJeloloLathatosag = new ArrayList<>(falSzinkronJelolok.size());
            boolean ikonTipusKizart = exportTipusok != null && !exportTipusok.isEmpty()
                    && !exportTipusok.contains(4);
            for (FalSzinkronJelolo jel : falSzinkronJelolok) {
                regiJeloloLathatosag.add(jel != null ? jel.megjelenit : Boolean.FALSE);
                if (jel != null && jel.megjelenit) {
                    boolean idKizart = !exportCsakRajzonMegjelenitett && !exportKizartElemIds.isEmpty()
                            && jel.falNezetElemId > 0 && exportKizartElemIds.contains(jel.falNezetElemId);
                    if (ikonTipusKizart || idKizart) {
                        jel.megjelenit = false;
                    }
                }
            }
            // Sorolt-csoport meta pillanatkép + újraszámolás (a rejtett jelölők kiesnek a sorolásból,
            // üres csoport jelzőszáma eltűnik) – pontosan úgy, mint a „Megjelenítés” panelnél.
            List<SoroltCsoportRajzInfo> regiSoroltLista = new ArrayList<>(soroltCsoportRajzLista);
            Set<Integer> regiSoroltRejett = new HashSet<>(soroltRejettFalNezetElemIds);
            java.util.Map<Integer, int[]> regiSoroltEltolas = new java.util.HashMap<>(soroltCsoportRajzEltolas);
            if (exportSoroltRecompute != null) {
                try {
                    exportSoroltRecompute.run();
                } catch (RuntimeException recomputeEx) {
                    logger.log(Level.WARNING, "Sorolt-csoport export újraszámolás hiba", recomputeEx);
                }
            }
            exportFalNezetSorszamok = falNezetSorszamok != null ? falNezetSorszamok : Map.of();
            exportFalIranyCimkekMindig = falIranyCimkekMindig;
            exportFalIranyCimkekLathatok = falIranyCimkekLathatok;
            exportFalNezetPdfHivatkozasok.clear();
            exportUtolsoLogikaiSzelesseg = w;
            exportUtolsoLogikaiMagassag = h;
            exportUtolsoKepSkala = skala;
            exportIkonSkala = skala;
            // Tisztított falnézet export: piros pozíció-feliratok elrejtve, azonos méret 1×,
            // ikonok a méretvonalak után. A szerkesztő nézetet nem érinti (csak export közben aktív).
            exportFalNezetTisztitott = true;
            exportRajzoltPeremCm.clear();
            exportRajzoltMagassagCm.clear();
            try {
                setSize(w, h);
                exportFalCadRajzSkala = falNezetMod ? szamolExportFalCadRajzSkala() : 1f;
                BufferedImage kep = new BufferedImage(kepW, kepH, BufferedImage.TYPE_INT_RGB);
                Graphics2D g2 = kep.createGraphics();
                g2.setColor(Color.WHITE);
                g2.fillRect(0, 0, kepW, kepH);
                if (skala != 1.0) {
                    g2.scale(skala, skala);
                }
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING,
                        RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
                g2.setRenderingHint(RenderingHints.KEY_RENDERING, RenderingHints.VALUE_RENDER_QUALITY);
                g2.setRenderingHint(RenderingHints.KEY_INTERPOLATION,
                        RenderingHints.VALUE_INTERPOLATION_BICUBIC);
                g2.setRenderingHint(RenderingHints.KEY_STROKE_CONTROL, RenderingHints.VALUE_STROKE_PURE);
                paint(g2);
                g2.dispose();
                return kep;
            } finally {
                for (int i = 0; i < Elemek.size() && i < regiLathatosag.size(); i++) {
                    RajzElem elem = Elemek.get(i);
                    if (elem != null) {
                        elem.Megjelenit = regiLathatosag.get(i);
                    }
                }
                for (int i = 0; i < falSzinkronJelolok.size() && i < regiJeloloLathatosag.size(); i++) {
                    FalSzinkronJelolo jel = falSzinkronJelolok.get(i);
                    if (jel != null) {
                        jel.megjelenit = regiJeloloLathatosag.get(i);
                    }
                }
                // Sorolt-csoport meta visszaállítása az eredeti (élő) állapotra.
                soroltCsoportRajzLista.clear();
                soroltCsoportRajzLista.addAll(regiSoroltLista);
                soroltRejettFalNezetElemIds.clear();
                soroltRejettFalNezetElemIds.addAll(regiSoroltRejett);
                soroltCsoportRajzEltolas.clear();
                soroltCsoportRajzEltolas.putAll(regiSoroltEltolas);
                exportFalNezetSorszamok = regiSorszamok;
                exportFalIranyCimkekMindig = regiIrany;
                exportFalIranyCimkekLathatok = regiIranyLathatok;
                exportIkonSkala = 1.0;
                exportKizartElemIds = java.util.Set.of();
                exportCsakRajzonMegjelenitett = false;
                exportSoroltRecompute = null;
                exportFalNezetTisztitott = false;
                exportFalCadRajzSkala = 1f;
                exportRajzoltPeremCm.clear();
                exportRajzoltMagassagCm.clear();
                setSize(regiMeret);
            }
        }

        /**
         * PDF export skála: legkisebb látható ikon képpontmérete a jelenlegi falnézet-layoutban.
         * 0, ha nincs ikon. Az export felbontását arányosan növeli, nem helyben nagyít.
         */
        public int legkisebbFalNezetExportIkonKepPx() {
            if (!falNezetMod) {
                return 0;
            }
            frissitFalNezetLayout();
            int min = Integer.MAX_VALUE;
            for (RajzElem elem : Elemek) {
                if (elem == null || !elem.Megjelenit || elem.getId() <= 0) {
                    continue;
                }
                if (soroltRejettFalNezetElemIds.contains(elem.getId())) {
                    continue;
                }
                if (!exportCsakRajzonMegjelenitett && !exportKizartElemIds.isEmpty()
                        && exportKizartElemIds.contains(elem.getId())) {
                    continue;
                }
                if (elem.Tipus != 4 && elem.Tipus != 5 && elem.Tipus != 6) {
                    continue;
                }
                int[] fk = falElemKepKord(elem);
                int s = Math.max(fk[2], fk[3]);
                if (s > 0) {
                    min = Math.min(min, s);
                }
            }
            return min == Integer.MAX_VALUE ? 0 : min;
        }

        /**
         * PDF export: méretvonalak és feliratok aránya az ikonokhoz (~60% ikonméret betűmagasságban).
         */
        private float szamolExportFalCadRajzSkala() {
            int ik = legkisebbFalNezetExportIkonKepPx();
            if (ik <= 0) {
                return 1f;
            }
            float celBetu = ik * 0.58f;
            return Math.min(1f, Math.max(0.42f, celBetu / 11f));
        }

        /** Falnézet: képernyő → logikai (padlótól) koordináta – szöveg/ háttér elem mentéshez. */
        public int[] kepLogKoordFalNezetbol(int screenX, int screenY) {
            frissitFalNezetLayout();
            int lx = (int) Math.round(FalNezetKoordinata.screenToLogX(screenX, falBelsőBal, Oszto));
            int ly = (int) Math.round(FalNezetKoordinata.screenBottomToLogYPadlo(screenY, falBelsőPadloY, Oszto));
            return new int[] {lx, ly};
        }

        /** Háttér-szöveg betűméret: falnézeten az Oszto és export skála szerint arányos. */
        private float hatterSzovegFontPt(RajzElem elem) {
            float base = (float) Math.max(8.0, elem != null && elem.Belm != null ? elem.Belm : 14.0);
            if (!falNezetMod) {
                return base;
            }
            float skalazott = (float) Math.max(6.0, Math.min(base, 10.0 * Math.max(0.05, Oszto)));
            if (exportFalNezetTisztitott) {
                skalazott *= exportFalCadRajzSkala;
            }
            return Math.max(6f, skalazott);
        }

        /** Háttér-szöveg: padló-originű logikai koordináták (új mentés). */
        private boolean hatterSzovegPadloKoord(RajzElem elem) {
            return elem != null && elem.EgyenesY1 >= 0 && elem.EgyenesY1 <= falVaszonLogH + 8
                    && elem.EgyenesX1 >= 0 && elem.EgyenesX1 <= falVaszonLogW + 8;
        }

        /** Háttér-szöveg kirajzolási pontja (baseline X,Y) képernyőn. */
        private int[] hatterSzovegKirajzPont(RajzElem elem) {
            if (elem == null) {
                return new int[] {0, 0};
            }
            if (falNezetMod) {
                frissitFalNezetLayout();
                if (!hatterSzovegPadloKoord(elem)) {
                    return new int[] {
                            (int) Math.round(elem.EgyenesX1 * Oszto),
                            (int) Math.round(elem.EgyenesY1 * Oszto)
                    };
                }
                int tx = FalNezetKoordinata.logXToScreen(elem.EgyenesX1, falBelsőBal, Oszto);
                int ty = FalNezetKoordinata.logYPadloToScreen(elem.EgyenesY1, falBelsőPadloY, Oszto);
                return new int[] {tx, ty};
            }
            return new int[] {
                (int) Math.round(elem.EgyenesX1 * Oszto),
                (int) Math.round(elem.EgyenesY1 * Oszto)
            };
        }

        private void rajzolHatterSzoveg(Graphics2D g2d, RajzElem he) {
            if (he == null) {
                return;
            }
            float fs = hatterSzovegFontPt(he);
            int[] pt = hatterSzovegKirajzPont(he);
            Color hz = he.Szin != null ? he.Szin : Color.DARK_GRAY;
            g2d.setColor(hz);
            g2d.setFont(g2d.getFont().deriveFont(Font.PLAIN, fs));
            String s = he.nev != null ? he.nev : "";
            g2d.drawString(s, pt[0], pt[1]);
        }

        /** Elemek és vonalak koordináta-tere (nem a görgető viewport szélessége). */
        public int rajzKoordinataSzelesseg() {
            if (falNezetMod) {
                return Math.max(1, getWidth());
            }
            if (megjelenitettRajzW > 0) {
                return megjelenitettRajzW;
            }
            Icon ic = getIcon();
            if (ic != null && ic.getIconWidth() > 0) {
                return ic.getIconWidth();
            }
            return Math.max(1, getWidth());
        }

        public int rajzKoordinataMagassag() {
            if (falNezetMod) {
                return Math.max(1, getHeight());
            }
            if (megjelenitettRajzH > 0) {
                return megjelenitettRajzH;
            }
            Icon ic = getIcon();
            if (ic != null && ic.getIconHeight() > 0) {
                return ic.getIconHeight();
            }
            return Math.max(1, getHeight());
        }

        public void ikonForrasGyorsitotarUrit() {
            IKON_FORRAS_GYORS.clear();
        }

        /** Háttérréteg-jelölő típusok (rajzelem.tipus): a szerkezeti elemek alá, de a szerkesztő háttérképe fölé rajzolva. */
        public static final int TIPUS_HATTER_VONAL = 30;
        public static final int TIPUS_HATTER_TEGLALAP = 31;
        public static final int TIPUS_HATTER_KOR = 32;
        public static final int TIPUS_HATTER_SZOVEG = 33;

        public void setHatterAlapUtvonal(String utvonal) {
            hatterAlapUtvonalCache = utvonal == null ? "" : utvonal.trim();
            hatterAlapRaster = null;
            hatterSzerkesztettRaster = null;
            invalidateHatterMegjelenitesiCache();
            if (hatterAlapUtvonalCache.isEmpty()) {
                return;
            }
            try {
                File f = new File(hatterAlapUtvonalCache);
                if (f.isFile()) {
                    hatterAlapRaster = ImageIO.read(f);
                }
            } catch (IOException ex) {
                logger.log(Level.WARNING, "Háttérkép betöltés sikertelen: " + hatterAlapUtvonalCache, ex);
            }
        }

        public String getHatterAlapUtvonalCache() {
            return hatterAlapUtvonalCache;
        }

        public boolean vanHatterAlapKep() {
            return hatterAlapRaster != null;
        }

        public void discardHatterPixelSzerkesztes() {
            hatterSzerkesztettRaster = null;
            invalidateHatterMegjelenitesiCache();
        }

        /** Előállítja a szerkeszthető másolatot ecsethez/radírhoz (natív képméret, ARGB). */
        public void ensureHatterSzerkesztettRaster() {
            if (hatterAlapRaster == null) {
                return;
            }
            if (hatterSzerkesztettRaster != null
                    && hatterSzerkesztettRaster.getWidth() == hatterAlapRaster.getWidth()
                    && hatterSzerkesztettRaster.getHeight() == hatterAlapRaster.getHeight()) {
                return;
            }
            int w = hatterAlapRaster.getWidth();
            int h = hatterAlapRaster.getHeight();
            BufferedImage uj = new BufferedImage(w, h, BufferedImage.TYPE_INT_ARGB);
            Graphics2D g = uj.createGraphics();
            g.drawImage(hatterAlapRaster, 0, 0, null);
            g.dispose();
            hatterSzerkesztettRaster = uj;
            invalidateHatterMegjelenitesiCache();
        }

        private void invalidateHatterMegjelenitesiCache() {
            hatterMegjelenitesiCache = null;
            hatterMegjelenitesiCacheSzelesseg = -1;
            hatterMegjelenitesiCacheMagassag = -1;
            hatterMegjelenitesiForrasSzelesseg = -1;
            hatterMegjelenitesiForrasMagassag = -1;
        }

        private boolean ervenyesHatterMegjelenitesiCache(BufferedImage src) {
            return src != null
                    && hatterMegjelenitesiCache != null
                    && hatterMegjelenitesiCacheSzelesseg == rajzKoordinataSzelesseg()
                    && hatterMegjelenitesiCacheMagassag == rajzKoordinataMagassag()
                    && hatterMegjelenitesiForrasSzelesseg == src.getWidth()
                    && hatterMegjelenitesiForrasMagassag == src.getHeight();
        }

        private void ensureHatterMegjelenitesiCache() {
            BufferedImage src = hatterMegjelenitendoRaster();
            int cw = rajzKoordinataSzelesseg();
            int ch = rajzKoordinataMagassag();
            if (src == null || cw <= 0 || ch <= 0) {
                invalidateHatterMegjelenitesiCache();
                return;
            }
            if (ervenyesHatterMegjelenitesiCache(src)) {
                return;
            }
            BufferedImage uj = new BufferedImage(cw, ch, BufferedImage.TYPE_INT_ARGB);
            Graphics2D g = uj.createGraphics();
            g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);
            g.setRenderingHint(RenderingHints.KEY_RENDERING, RenderingHints.VALUE_RENDER_SPEED);
            g.drawImage(src, 0, 0, cw, ch, null);
            g.dispose();
            hatterMegjelenitesiCache = uj;
            hatterMegjelenitesiCacheSzelesseg = cw;
            hatterMegjelenitesiCacheMagassag = ch;
            hatterMegjelenitesiForrasSzelesseg = src.getWidth();
            hatterMegjelenitesiForrasMagassag = src.getHeight();
        }

        private Rectangle szamolHatterEcsetDirtyTerulet(int ix1, int iy1, int ix2, int iy2, float vastagsagPx) {
            BufferedImage src = hatterMegjelenitendoRaster();
            if (src == null || rajzKoordinataSzelesseg() <= 0 || rajzKoordinataMagassag() <= 0) {
                return null;
            }
            float sx = rajzKoordinataSzelesseg() / (float) src.getWidth();
            float sy = rajzKoordinataMagassag() / (float) src.getHeight();
            int cx1 = Math.round(ix1 * sx);
            int cy1 = Math.round(iy1 * sy);
            int cx2 = Math.round(ix2 * sx);
            int cy2 = Math.round(iy2 * sy);
            int padX = Math.max(4, (int) Math.ceil((vastagsagPx * sx) / 2f) + 4);
            int padY = Math.max(4, (int) Math.ceil((vastagsagPx * sy) / 2f) + 4);
            Rectangle dirty = new Rectangle(
                    Math.min(cx1, cx2) - padX,
                    Math.min(cy1, cy2) - padY,
                    Math.abs(cx1 - cx2) + padX * 2 + 1,
                    Math.abs(cy1 - cy2) + padY * 2 + 1
            );
            return dirty.intersection(new Rectangle(0, 0, rajzKoordinataSzelesseg(), rajzKoordinataMagassag()));
        }

        private Rectangle hatterEcsetKurzorBounds() {
            if (!hatterEcsetKurzorLatszik) {
                return null;
            }
            BufferedImage src = hatterMegjelenitendoRaster();
            if (src == null || rajzKoordinataSzelesseg() <= 0 || rajzKoordinataMagassag() <= 0) {
                return null;
            }
            float sx = rajzKoordinataSzelesseg() / (float) src.getWidth();
            float sy = rajzKoordinataMagassag() / (float) src.getHeight();
            int w = Math.max(8, Math.round(hatterEcsetKurzorMeretPx * sx));
            int h = Math.max(8, Math.round(hatterEcsetKurzorMeretPx * sy));
            return new Rectangle(
                    hatterEcsetKurzorCx - (w / 2) - 3,
                    hatterEcsetKurzorCy - (h / 2) - 3,
                    w + 6,
                    h + 6
            );
        }

        private void repaintKurzorTerulet(Rectangle regi, Rectangle uj) {
            if (regi == null && uj == null) {
                return;
            }
            Rectangle repaintRect = regi;
            if (repaintRect == null) {
                repaintRect = uj;
            } else if (uj != null) {
                repaintRect = repaintRect.union(uj);
            }
            if (repaintRect != null) {
                repaint(repaintRect.x, repaintRect.y, repaintRect.width, repaintRect.height);
            }
        }

        public void setHatterEcsetKurzor(int cx, int cy, float meretPx, boolean radir) {
            Rectangle regi = hatterEcsetKurzorBounds();
            hatterEcsetKurzorLatszik = true;
            hatterEcsetKurzorCx = cx;
            hatterEcsetKurzorCy = cy;
            hatterEcsetKurzorMeretPx = Math.max(1f, meretPx);
            hatterEcsetKurzorRadir = radir;
            Rectangle uj = hatterEcsetKurzorBounds();
            repaintKurzorTerulet(regi, uj);
        }

        public void clearHatterEcsetKurzor() {
            Rectangle regi = hatterEcsetKurzorBounds();
            hatterEcsetKurzorLatszik = false;
            hatterEcsetKurzorCx = -1;
            hatterEcsetKurzorCy = -1;
            repaintKurzorTerulet(regi, null);
        }

        /** Rajzcímke (cx,cy) → háttérkép pixel (ix,iy). */
        public void komponensbolKepKoordinata(int cx, int cy, int[] outIxIy) {
            BufferedImage src = hatterSzerkesztettRaster != null ? hatterSzerkesztettRaster : hatterAlapRaster;
            if (src == null) {
                outIxIy[0] = 0;
                outIxIy[1] = 0;
                return;
            }
            int iw = src.getWidth();
            int ih = src.getHeight();
            int cw = Math.max(1, rajzKoordinataSzelesseg());
            int ch = Math.max(1, rajzKoordinataMagassag());
            int ix = (int) ((long) cx * iw / cw);
            int iy = (int) ((long) cy * ih / ch);
            outIxIy[0] = Math.max(0, Math.min(iw - 1, ix));
            outIxIy[1] = Math.max(0, Math.min(ih - 1, iy));
        }

        /**
         * Ecset vagy radír vonal a háttérképen (képkordinátákban).
         * @param radir {@code AlphaComposite.DST_OUT} maszkolt „lyukasztás” (PNG átlátszóság); egyébként színes ecset.
         */
        public Rectangle hatterEcsetSzakasz(int ix1, int iy1, int ix2, int iy2, Color szin, boolean radir, float vastagsagPx) {
            ensureHatterSzerkesztettRaster();
            if (hatterSzerkesztettRaster == null) {
                return null;
            }
            boolean voltErvenyesCache = ervenyesHatterMegjelenitesiCache(hatterSzerkesztettRaster);
            Graphics2D g = hatterSzerkesztettRaster.createGraphics();
            g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            if (radir) {
                g.setComposite(AlphaComposite.getInstance(AlphaComposite.DST_OUT, 1f));
                g.setColor(new Color(0, 0, 0, 255));
            } else {
                g.setComposite(AlphaComposite.SrcOver);
                g.setColor(szin != null ? szin : Color.BLACK);
            }
            g.setStroke(new BasicStroke(vastagsagPx, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
            g.drawLine(ix1, iy1, ix2, iy2);
            g.dispose();
            Rectangle dirty = szamolHatterEcsetDirtyTerulet(ix1, iy1, ix2, iy2, vastagsagPx);
            if (voltErvenyesCache) {
                float sx = rajzKoordinataSzelesseg() / (float) hatterSzerkesztettRaster.getWidth();
                float sy = rajzKoordinataMagassag() / (float) hatterSzerkesztettRaster.getHeight();
                Graphics2D gc = hatterMegjelenitesiCache.createGraphics();
                gc.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                if (radir) {
                    gc.setComposite(AlphaComposite.getInstance(AlphaComposite.DST_OUT, 1f));
                    gc.setColor(new Color(0, 0, 0, 255));
                } else {
                    gc.setComposite(AlphaComposite.SrcOver);
                    gc.setColor(szin != null ? szin : Color.BLACK);
                }
                gc.setStroke(new BasicStroke(
                        Math.max(1f, vastagsagPx * Math.max(sx, sy)),
                        BasicStroke.CAP_ROUND,
                        BasicStroke.JOIN_ROUND));
                gc.drawLine(
                        Math.round(ix1 * sx),
                        Math.round(iy1 * sy),
                        Math.round(ix2 * sx),
                        Math.round(iy2 * sy));
                gc.dispose();
            } else {
                invalidateHatterMegjelenitesiCache();
            }
            return dirty;
        }

        /** Kirajzolandó háttér: szerkesztett másolat vagy az eredeti fájl. */
        private BufferedImage hatterMegjelenitendoRaster() {
            return hatterSzerkesztettRaster != null ? hatterSzerkesztettRaster : hatterAlapRaster;
        }

        /** Mobil előnézet: ecsettel szerkesztett / alap háttér (eredeti képpontban). */
        public BufferedImage exportHatterMegjelenitendoRaster() {
            return hatterMegjelenitendoRaster();
        }

        /** Alaprajz megjelenítési skálában (log×Oszto), ugyanaz mint a paintComponent háttér. */
        public BufferedImage exportMegjelenitettHatterRaster() {
            ensureHatterMegjelenitesiCache();
            if (hatterMegjelenitesiCache != null) {
                return hatterMegjelenitesiCache;
            }
            BufferedImage src = hatterMegjelenitendoRaster();
            int cw = rajzKoordinataSzelesseg();
            int ch = rajzKoordinataMagassag();
            if (src == null || cw <= 0 || ch <= 0) {
                return null;
            }
            BufferedImage uj = new BufferedImage(cw, ch, BufferedImage.TYPE_INT_RGB);
            Graphics2D g = uj.createGraphics();
            g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);
            g.drawImage(src, 0, 0, cw, ch, null);
            g.dispose();
            return uj;
        }

        /**
         * A megjelenített háttérkép másolata (ecset/radír visszavonáshoz).
         * @return ARGB másolat; ha nincs háttérkép, {@code null}
         */
        public BufferedImage masolHatterMegjelenitendoRaster() {
            BufferedImage src = hatterMegjelenitendoRaster();
            if (src == null) {
                return null;
            }
            BufferedImage dst = new BufferedImage(src.getWidth(), src.getHeight(), BufferedImage.TYPE_INT_ARGB);
            Graphics2D g = dst.createGraphics();
            g.drawImage(src, 0, 0, null);
            g.dispose();
            return dst;
        }

        public boolean vanHatterNyitottPixelSzerkesztes() {
            return hatterSzerkesztettRaster != null;
        }

        public BufferedImage getHatterSzerkesztettRasterRef() {
            return hatterSzerkesztettRaster;
        }

        private static boolean hatterTipus(int t) {
            return t >= TIPUS_HATTER_VONAL && t <= TIPUS_HATTER_SZOVEG;
        }

        private static boolean hatterRajzElem(RajzElem e) {
            if (e == null) {
                return false;
            }
            return hatterTipus(e.Tipus) && !RajzSegedvonal.isSegedvonal(e)
                    && !RajzMeretvonal.isMeretvonal(e);
        }

        /** Háttérréteg: vonal, alakzat, szöveg (mozgató eszköz / LekerHatterElem). */
        public static boolean isHatterRetegElem(RajzElem e) {
            return hatterRajzElem(e);
        }

        private BufferedImage gyorsIkonForrasBetoltes(String ikonRef) {
            String alap = ikonAlapMappa == null ? "" : ikonAlapMappa;
            String ref = ikonRef == null ? "" : ikonRef;
            String key = alap + "\0" + ref;
            BufferedImage img = IKON_FORRAS_GYORS.get(key);
            if (img != null) {
                return img;
            }
            BufferedImage uj = betoltIkonKepFajlbol(ikonRef);
            if (uj != null) {
                IKON_FORRAS_GYORS.put(key, uj);
            }
            return uj;
        }
        
        public TervRajz(int width) {
            this.width = width;
        }
        public TervRajz() {
            Color Szin = new Color(128, 0, 0);
            Szinek.add(Szin);
            SzinekN.add("Gesztenyebarna");
            
            Szin = new Color(0, 128, 0);
            Szinek.add(Szin);
            SzinekN.add("Zöld");
            
            Szin = new Color(128, 128, 0);
            Szinek.add(Szin);
            SzinekN.add("Olajzöld");
            
            Szin = new Color(0, 0, 128);
            Szinek.add(Szin);
            SzinekN.add("Sötétkék");
            
            Szin = new Color(128, 0, 128);
            Szinek.add(Szin);
            SzinekN.add("Püspöklila");
            
            Szin = new Color(0, 128, 128);
            Szinek.add(Szin);
            SzinekN.add("Pávakék");
            
            Szin = new Color(128, 128, 128);
            Szinek.add(Szin);
            SzinekN.add("Szürke");
            
            Szin = new Color(192, 192, 192);
            Szinek.add(Szin);
            SzinekN.add("Ezüst");
            
            Szin = new Color(255, 0, 0);
            Szinek.add(Szin);
            SzinekN.add("Piros");
            
            Szin = new Color(0, 255, 0);
            Szinek.add(Szin);
            SzinekN.add("Világoszöld");
            
            Szin = new Color(255, 255, 0);
            Szinek.add(Szin);
            SzinekN.add("Sárga");
            
            Szin = new Color(0, 0, 255);
            Szinek.add(Szin);
            SzinekN.add("Kék");
            
            Szin = new Color(255, 0, 255);
            Szinek.add(Szin);
            SzinekN.add("Világoslila");
            
            Szin = new Color(0, 255, 255);
            Szinek.add(Szin);
            SzinekN.add("Akvamarinkék");
            
            Szin = new Color(255, 165, 0);
            Szinek.add(Szin);
            SzinekN.add("Narancssárga");
        }

        private BufferedImage atmeretez(BufferedImage eredeti, int ujSzelesseg, int ujMagassag) {
            BufferedImage ujKep = new BufferedImage(ujSzelesseg, ujMagassag, BufferedImage.TYPE_INT_ARGB);
            Graphics2D g2d = ujKep.createGraphics();

            g2d.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BICUBIC);
            g2d.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2d.setRenderingHint(RenderingHints.KEY_RENDERING, RenderingHints.VALUE_RENDER_QUALITY);

            g2d.drawImage(eredeti, 0, 0, ujSzelesseg, ujMagassag, null);
            g2d.dispose();
            return ujKep;
        }

        /** Villamos szekrény (lakáselosztó) egyedi rajzjele: panel fejléccel és DIN-sín modulokkal. */
        private void rajzolSzekrenyJel(Graphics2D g2d, int sx, int sy, int sw, int sh, Color ker) {
            Stroke ps = g2d.getStroke();
            Color pc = g2d.getColor();
            g2d.setColor(new Color(238, 240, 245));
            g2d.fillRoundRect(sx, sy, sw, sh, 7, 7);
            g2d.setColor(ker);
            g2d.setStroke(new BasicStroke(Math.max(1.6f, sw / 40f)));
            g2d.drawRoundRect(sx, sy, sw, sh, 7, 7);
            int fej = Math.max(6, sh / 5);
            g2d.fillRect(sx, sy, sw, fej);
            int margo = Math.max(2, sw / 12);
            int innerTop = sy + fej + Math.max(2, sh / 12);
            int innerBot = sy + sh - Math.max(2, sh / 12);
            int rows = 2;
            int rowGap = Math.max(4, (innerBot - innerTop) / rows);
            g2d.setStroke(new BasicStroke(1f));
            for (int rI = 0; rI < rows; rI++) {
                int ry = innerTop + rI * rowGap + rowGap / 2;
                g2d.drawLine(sx + margo, ry, sx + sw - margo, ry);
                int teeth = Math.max(3, sw / 12);
                int span = Math.max(1, sw - 2 * margo);
                for (int t = 0; t < teeth; t++) {
                    int tx = sx + margo + (teeth <= 1 ? 0 : t * span / (teeth - 1));
                    int th = Math.max(3, rowGap / 2);
                    g2d.fillRect(Math.max(sx, tx - 1), ry - th / 2, 2, th);
                }
            }
            g2d.setStroke(ps);
            g2d.setColor(pc);
        }

        
      /**
       * Felhasználói kattintás: előbb szerelvény-ikon (tipus 4–6), utána csak valódi fali szerelés
       * falvonal ({@link PlanWallRules#isFalVonal}). Sima kábel/cső nyomvonal (tipus 2) nem nyer.
       */
      public RajzElem lekerElemFelhasznaloiKattintas(int x, int y) {
            RajzElem ikonTalalat = null;
            RajzElem falTalalat = null;
            for (RajzElem elem : this.Elemek) {
                if (elem == null || !elem.Megjelenit || elem.getId() <= 0 || hatterRajzElem(elem)) {
                    continue;
                }
                if (!elemTartalmazzaKeppontot(elem, x, y)) {
                    continue;
                }
                if (elem.Tipus == 4 || elem.Tipus == 5 || elem.Tipus == 6) {
                    ikonTalalat = elem;
                } else if (PlanWallRules.isFalVonal(elem)) {
                    falTalalat = elem;
                }
            }
            return ikonTalalat != null ? ikonTalalat : falTalalat;
      }

      private boolean elemTartalmazzaKeppontot(RajzElem elem, int x, int y) {
            double tolerancia = 5.0;
            if (elem.Tipus == 1 || elem.Tipus == 2) {
                double X1;
                double Y1;
                double X2;
                double Y2;
                if (falNezetMod) {
                    frissitFalNezetLayout();
                    X1 = FalNezetKoordinata.logXToScreen(elem.EgyenesX1, falBelsőBal, Oszto);
                    Y1 = FalNezetKoordinata.logYPadloToScreen(elem.EgyenesY1, falBelsőPadloY, Oszto);
                    X2 = FalNezetKoordinata.logXToScreen(elem.EgyenesX2, falBelsőBal, Oszto);
                    Y2 = FalNezetKoordinata.logYPadloToScreen(elem.EgyenesY2, falBelsőPadloY, Oszto);
                } else {
                    X1 = elem.EgyenesX1 * Oszto;
                    Y1 = elem.EgyenesY1 * Oszto;
                    X2 = elem.EgyenesX2 * Oszto;
                    Y2 = elem.EgyenesY2 * Oszto;
                }
                return pontKozelebbVanEgyeneshez(x, y, X1, Y1, X2, Y2, tolerancia);
            }
            if (elem.Tipus == 3) {
                int rx1 = (int) Math.round(elem.EgyenesX1 * Oszto);
                int ry1 = (int) Math.round(elem.EgyenesY1 * Oszto);
                int rx2 = (int) Math.round(elem.EgyenesX2 * Oszto);
                int ry2 = (int) Math.round(elem.EgyenesY2 * Oszto);
                Rectangle teglalap = new Rectangle(Math.min(rx1, rx2), Math.min(ry1, ry2),
                        Math.abs(rx1 - rx2), Math.abs(ry1 - ry2));
                return teglalap.contains(x, y);
            }
            if (elem.Tipus == 4 || elem.Tipus == 5 || elem.Tipus == 6) {
                int ix;
                int iy;
                int iw;
                int ih;
                if (falNezetMod) {
                    int[] fk = falIkonHitKord(elem);
                    ix = fk[0];
                    iy = fk[1];
                    iw = fk[2];
                    ih = fk[3];
                } else {
                    ix = (int) Math.round(elem.EgyenesX1 * Oszto);
                    iy = (int) Math.round(elem.EgyenesY1 * Oszto);
                    iw = (int) Math.round(elem.EgyenesX2 * Oszto);
                    ih = (int) Math.round(elem.EgyenesY2 * Oszto);
                }
                Rectangle ikon = new Rectangle(ix, iy, Math.max(1, iw), Math.max(1, ih));
                return ikon.contains(x, y);
            }
            return false;
      }

      public RajzElem LekerElem(int x, int y) {
            RajzElem vissza = null;
            double tolerancia = 5.0; // Ekkora távolságon belül elfogadjuk a kattintást

            for (RajzElem elem : this.Elemek) {
                if (elem == null || !elem.Megjelenit || elem.getId() <= 0) {
                    continue;
                }
                if (hatterRajzElem(elem)) {
                    continue;
                }
                if (elem.Tipus == 1 || elem.Tipus == 2) {
                    double X1;
                    double Y1;
                    double X2;
                    double Y2;
                    if (falNezetMod) {
                        frissitFalNezetLayout();
                        X1 = FalNezetKoordinata.logXToScreen(elem.EgyenesX1, falBelsőBal, Oszto);
                        Y1 = FalNezetKoordinata.logYPadloToScreen(elem.EgyenesY1, falBelsőPadloY, Oszto);
                        X2 = FalNezetKoordinata.logXToScreen(elem.EgyenesX2, falBelsőBal, Oszto);
                        Y2 = FalNezetKoordinata.logYPadloToScreen(elem.EgyenesY2, falBelsőPadloY, Oszto);
                    } else {
                        X1 = elem.EgyenesX1 * Oszto;
                        Y1 = elem.EgyenesY1 * Oszto;
                        X2 = elem.EgyenesX2 * Oszto;
                        Y2 = elem.EgyenesY2 * Oszto;
                    }
                    if (pontKozelebbVanEgyeneshez(x, y, X1, Y1, X2, Y2, tolerancia)) {
                        vissza = elem;
                    }
                } else if (elem.Tipus == 3) {
                    int rx1 = (int) Math.round(elem.EgyenesX1 * Oszto);
                    int ry1 = (int) Math.round(elem.EgyenesY1 * Oszto);
                    int rx2 = (int) Math.round(elem.EgyenesX2 * Oszto);
                    int ry2 = (int) Math.round(elem.EgyenesY2 * Oszto);
                    Rectangle teglalap = new Rectangle(Math.min(rx1, rx2), Math.min(ry1, ry2), Math.abs(rx1 - rx2), Math.abs(ry1 - ry2));
                    if (teglalap.contains(x, y)) {
                        vissza = elem;
                    }
                } else if (elem.Tipus == 4) {
                    int ix;
                    int iy;
                    int iw;
                    int ih;
                    if (falNezetMod) {
                        int[] fk = falIkonHitKord(elem);
                        ix = fk[0];
                        iy = fk[1];
                        iw = fk[2];
                        ih = fk[3];
                    } else {
                        ix = (int) Math.round(elem.EgyenesX1 * Oszto);
                        iy = (int) Math.round(elem.EgyenesY1 * Oszto);
                        iw = (int) Math.round(elem.EgyenesX2 * Oszto);
                        ih = (int) Math.round(elem.EgyenesY2 * Oszto);
                    }
                    Rectangle ikon = new Rectangle(ix, iy, Math.max(1, iw), Math.max(1, ih));
                    if (ikon.contains(x, y)) {
                        vissza = elem;
                    }
                } else if (elem.Tipus == 5 || elem.Tipus == 6) {
                    int ix;
                    int iy;
                    int iw;
                    int ih;
                    if (falNezetMod) {
                        int[] fk = falIkonHitKord(elem);
                        ix = fk[0];
                        iy = fk[1];
                        iw = fk[2];
                        ih = fk[3];
                    } else {
                        ix = (int) Math.round(elem.EgyenesX1 * Oszto);
                        iy = (int) Math.round(elem.EgyenesY1 * Oszto);
                        iw = (int) Math.round(elem.EgyenesX2 * Oszto);
                        ih = (int) Math.round(elem.EgyenesY2 * Oszto);
                    }
                    Rectangle jelolo = new Rectangle(ix, iy, Math.max(1, iw), Math.max(1, ih));
                    if (jelolo.contains(x, y)) {
                        vissza = elem;
                    }
                } else if (RajzMeretvonal.isMeretvonal(elem) || RajzSegedvonal.isSegedvonal(elem)) {
                    int[] vonal = logSzakaszKepernyore(elem.EgyenesX1, elem.EgyenesY1, elem.EgyenesX2, elem.EgyenesY2);
                    if (pontKozelebbVanEgyeneshez(x, y, vonal[0], vonal[1], vonal[2], vonal[3], tolerancia + 3)) {
                        vissza = elem;
                    }
                }
            }
            return vissza;
        }

        private int[] logSzakaszKepernyore(int x1, int y1, int x2, int y2) {
            if (falNezetMod) {
                frissitFalNezetLayout();
                return new int[] {
                        FalNezetKoordinata.logXToScreen(x1, falBelsőBal, Oszto),
                        FalNezetKoordinata.logYPadloToScreen(y1, falBelsőPadloY, Oszto),
                        FalNezetKoordinata.logXToScreen(x2, falBelsőBal, Oszto),
                        FalNezetKoordinata.logYPadloToScreen(y2, falBelsőPadloY, Oszto)
                };
            }
            return new int[] {
                    (int) Math.round(x1 * Oszto),
                    (int) Math.round(y1 * Oszto),
                    (int) Math.round(x2 * Oszto),
                    (int) Math.round(y2 * Oszto)
            };
        }

        private boolean mozgathatoRajzElemTipus(RajzElem elem) {
            return elem != null
                    && elem.getId() > 0
                    && elem.Megjelenit
                    && !hatterRajzElem(elem)
                    && RajzElemKapcsolatService.isSzinkronizalhatoTipus(elem.Tipus);
        }

        public Rectangle elemKeretKepben(RajzElem elem) {
            if (!mozgathatoRajzElemTipus(elem)) {
                return null;
            }
            if (elem.Tipus == 1 || elem.Tipus == 2) {
                int x1;
                int y1;
                int x2;
                int y2;
                if (falNezetMod) {
                    frissitFalNezetLayout();
                    x1 = FalNezetKoordinata.logXToScreen(elem.EgyenesX1, falBelsőBal, Oszto);
                    y1 = FalNezetKoordinata.logYPadloToScreen(elem.EgyenesY1, falBelsőPadloY, Oszto);
                    x2 = FalNezetKoordinata.logXToScreen(elem.EgyenesX2, falBelsőBal, Oszto);
                    y2 = FalNezetKoordinata.logYPadloToScreen(elem.EgyenesY2, falBelsőPadloY, Oszto);
                } else {
                    x1 = (int) Math.round(elem.EgyenesX1 * Oszto);
                    y1 = (int) Math.round(elem.EgyenesY1 * Oszto);
                    x2 = (int) Math.round(elem.EgyenesX2 * Oszto);
                    y2 = (int) Math.round(elem.EgyenesY2 * Oszto);
                }
                int pad = 8;
                int rx = Math.min(x1, x2) - pad;
                int ry = Math.min(y1, y2) - pad;
                int rw = Math.max(1, Math.abs(x1 - x2) + pad * 2);
                int rh = Math.max(1, Math.abs(y1 - y2) + pad * 2);
                return new Rectangle(rx, ry, rw, rh);
            }
            if (elem.Tipus == 3) {
                int rx1 = (int) Math.round(elem.EgyenesX1 * Oszto);
                int ry1 = (int) Math.round(elem.EgyenesY1 * Oszto);
                int rx2 = (int) Math.round(elem.EgyenesX2 * Oszto);
                int ry2 = (int) Math.round(elem.EgyenesY2 * Oszto);
                return new Rectangle(Math.min(rx1, rx2), Math.min(ry1, ry2),
                        Math.max(1, Math.abs(rx1 - rx2)), Math.max(1, Math.abs(ry1 - ry2)));
            }
            if (elem.Tipus == 4 || elem.Tipus == 5 || elem.Tipus == 6) {
                int ix;
                int iy;
                int iw;
                int ih;
                if (falNezetMod) {
                    int[] fk = falElemKepKord(elem);
                    ix = fk[0];
                    iy = fk[1];
                    iw = fk[2];
                    ih = fk[3];
                } else {
                    ix = (int) Math.round(elem.EgyenesX1 * Oszto);
                    iy = (int) Math.round(elem.EgyenesY1 * Oszto);
                    iw = (int) Math.round(elem.EgyenesX2 * Oszto);
                    ih = (int) Math.round(elem.EgyenesY2 * Oszto);
                }
                return new Rectangle(ix, iy, Math.max(1, iw), Math.max(1, ih));
            }
            return null;
        }

        private RajzElem egyKijeloltMozgathatoElem() {
            RajzElem talalat = null;
            for (RajzElem elem : Elemek) {
                if (!mozgathatoRajzElemTipus(elem) || elem.Kivalasztott != 1) {
                    continue;
                }
                if (talalat != null) {
                    return null;
                }
                talalat = elem;
            }
            return talalat;
        }

        public Rectangle kijeloltElemMozgatoIkonRect() {
            RajzElem elem = egyKijeloltMozgathatoElem();
            if (elem == null) {
                return null;
            }
            Rectangle keret = elemKeretKepben(elem);
            if (keret == null) {
                return null;
            }
            int x = keret.x + keret.width - MOZGATO_IKON_MERET_PX / 2;
            int y = keret.y - MOZGATO_IKON_MERET_PX - MOZGATO_IKON_ELTOLAS_PX;
            return new Rectangle(x, y, MOZGATO_IKON_MERET_PX, MOZGATO_IKON_MERET_PX);
        }

        public RajzElem LekerMozgatoIkonElem(int x, int y) {
            Rectangle ikon = kijeloltElemMozgatoIkonRect();
            if (ikon == null || !ikon.contains(x, y)) {
                return null;
            }
            return egyKijeloltMozgathatoElem();
        }

        private void rajzolMozgatoIkon(Graphics2D g2d) {
            Rectangle ikon = kijeloltElemMozgatoIkonRect();
            if (ikon == null) {
                return;
            }
            int cx = ikon.x + ikon.width / 2;
            int cy = ikon.y + ikon.height / 2;
            int radius = Math.max(6, ikon.width / 2 - 1);

            g2d.setColor(new Color(33, 33, 33, 210));
            g2d.fillOval(cx - radius, cy - radius, radius * 2, radius * 2);
            g2d.setColor(new Color(255, 255, 255, 230));
            g2d.setStroke(new BasicStroke(1.6f));
            g2d.drawOval(cx - radius, cy - radius, radius * 2, radius * 2);

            int s = Math.max(4, radius - 3);
            g2d.drawLine(cx - s, cy, cx + s, cy);
            g2d.drawLine(cx, cy - s, cx, cy + s);
            g2d.fillPolygon(new int[] {cx - s - 3, cx - s, cx - s}, new int[] {cy, cy - 2, cy + 2}, 3);
            g2d.fillPolygon(new int[] {cx + s + 3, cx + s, cx + s}, new int[] {cy, cy - 2, cy + 2}, 3);
            g2d.fillPolygon(new int[] {cx, cx - 2, cx + 2}, new int[] {cy - s - 3, cy - s, cy - s}, 3);
            g2d.fillPolygon(new int[] {cx, cx - 2, cx + 2}, new int[] {cy + s + 3, cy + s, cy + s}, 3);
        }

        /** Csak háttérréteg-elemek (tipus 30–33), felülről lefelé (utolsó = legfelül). */
        public RajzElem LekerHatterElem(int x, int y) {
            RajzElem vissza = null;
            double tolerancia = 5.0;
            for (int i = Elemek.size() - 1; i >= 0; i--) {
                RajzElem elem = Elemek.get(i);
                if (elem == null || !elem.Megjelenit || elem.getId() <= 0 || !hatterRajzElem(elem)) {
                    continue;
                }
                if (elem.Tipus == TIPUS_HATTER_VONAL) {
                    double X1 = elem.EgyenesX1 * Oszto;
                    double Y1 = elem.EgyenesY1 * Oszto;
                    double X2 = elem.EgyenesX2 * Oszto;
                    double Y2 = elem.EgyenesY2 * Oszto;
                    if (pontKozelebbVanEgyeneshez(x, y, X1, Y1, X2, Y2, tolerancia)) {
                        vissza = elem;
                        break;
                    }
                } else if (elem.Tipus == TIPUS_HATTER_TEGLALAP || elem.Tipus == TIPUS_HATTER_KOR) {
                    int rx1 = (int) Math.round(elem.EgyenesX1 * Oszto);
                    int ry1 = (int) Math.round(elem.EgyenesY1 * Oszto);
                    int rx2 = (int) Math.round(elem.EgyenesX2 * Oszto);
                    int ry2 = (int) Math.round(elem.EgyenesY2 * Oszto);
                    int rx = Math.min(rx1, rx2);
                    int ry = Math.min(ry1, ry2);
                    int rw = Math.abs(rx1 - rx2);
                    int rh = Math.abs(ry1 - ry2);
                    if (elem.Tipus == TIPUS_HATTER_TEGLALAP) {
                        if (new Rectangle(rx, ry, Math.max(1, rw), Math.max(1, rh)).contains(x, y)) {
                            vissza = elem;
                            break;
                        }
                    } else {
                        Rectangle b = new Rectangle(rx, ry, Math.max(1, rw), Math.max(1, rh));
                        if (b.contains(x, y)) {
                            vissza = elem;
                            break;
                        }
                    }
                } else if (elem.Tipus == TIPUS_HATTER_SZOVEG) {
                    float fs = hatterSzovegFontPt(elem);
                    int[] pt = hatterSzovegKirajzPont(elem);
                    String s = elem.nev != null ? elem.nev : "";
                    Font f = getFont().deriveFont(fs);
                    FontMetrics fm = getFontMetrics(f);
                    int tw = Math.max(20, fm.stringWidth(s));
                    int th = Math.max(10, fm.getHeight());
                    if (new Rectangle(pt[0], pt[1] - fm.getAscent(), tw, th).contains(x, y)) {
                        vissza = elem;
                        break;
                    }
                }
            }
            return vissza;
        }

        /**
         * Ellenőrzi, hogy a (x, y) pont az (X1, Y1) - (X2, Y2) egyeneshez elég közel van-e
         */
        private boolean pontKozelebbVanEgyeneshez(int x, int y, double X1, double Y1, double X2, double Y2, double tolerancia) {
            double ABx = X2 - X1;
            double ABy = Y2 - Y1;
            double APx = x - X1;
            double APy = y - Y1;

            // Kiszámítjuk a vetületet az egyenesre
            double AB_AP_dot = (ABx * APx + ABy * APy) / (ABx * ABx + ABy * ABy);

            // Ha a vetület az egyenes szakaszon kívül esik, nem jó
            if (AB_AP_dot < 0 || AB_AP_dot > 1) {
                return false;
            }

            // Vetített pont koordinátái
            double vetitettX = X1 + AB_AP_dot * ABx;
            double vetitettY = Y1 + AB_AP_dot * ABy;

            // Távolság a kattintási pont és a vetített pont között
            double tavolsag = Math.sqrt((x - vetitettX) * (x - vetitettX) + (y - vetitettY) * (y - vetitettY));

            // Ha a távolság kisebb, mint a tolerancia, akkor az egyenesre kattintottunk
            return tavolsag <= tolerancia;
        }

        
        @Override
        protected void paintComponent(Graphics g) {
            /* Háttér bal felső sarokban, skálázott rajzméretben – ne super.paintComponent (központosított ikon elcsúszna). */
            Graphics2D g2d = (Graphics2D) g;
            if (falNezetMod) {
                frissitFalNezetLayout();
                g2d.setColor(new Color(248, 248, 252));
                g2d.fillRect(0, 0, getWidth(), getHeight());
                int vw = Math.max(1, (int) Math.round(falVaszonLogW * Oszto));
                int vh = Math.max(1, (int) Math.round(falVaszonLogH * Oszto));
                if (falBelsőPadloY > falBelsőFelso) {
                    vh = falBelsőPadloY - falBelsőFelso;
                }
                g2d.setColor(new Color(160, 160, 175));
                g2d.setStroke(new BasicStroke(2f));
                g2d.drawRect(falBelsőBal, falBelsőFelso, vw, vh);
                g2d.setStroke(new BasicStroke(3f));
                g2d.setColor(new Color(120, 120, 135));
                g2d.drawLine(falBelsőBal, falBelsőPadloY, falBelsőBal + vw, falBelsőPadloY);
                g2d.drawLine(falBelsőBal + vw, falBelsőFelso, falBelsőBal + vw, falBelsőPadloY);
                int jobbX = falBelsőBal + vw;
                if (!exportFalNezetTisztitott) {
                    g2d.setFont(g2d.getFont().deriveFont(Font.PLAIN, 10f));
                    g2d.setColor(new Color(192, 57, 43));
                    g2d.drawString("J0", jobbX - 14, falBelsőPadloY + 14);
                    g2d.drawString("0", jobbX - 8, falBelsőPadloY - 4);
                }
                int midY = (falBelsőFelso + falBelsőPadloY) / 2;
                if (exportFalIranyCimkekLathatok) {
                    g2d.setFont(g2d.getFont().deriveFont(Font.BOLD, 12f));
                    g2d.drawString(falNezetBalCimke != null ? falNezetBalCimke : "B", falBelsőBal + 4, midY);
                    g2d.drawString(falNezetJobbCimke != null ? falNezetJobbCimke : "J", jobbX - 12, midY);
                }
                if (falNezetCim != null && !falNezetCim.isEmpty()) {
                    g2d.setFont(g2d.getFont().deriveFont(Font.BOLD, 13f));
                    g2d.setColor(new Color(70, 70, 90));
                    int cimY = Math.max(FalNezetKoordinata.VASZON_SZELESSEG_MARGO + 14, falBelsőFelso - 6);
                    g2d.drawString("Falnézet – " + falNezetCim, falBelsőBal, cimY);
                }
            } else {
                int rw = rajzKoordinataSzelesseg();
                int rh = rajzKoordinataMagassag();
                ensureHatterMegjelenitesiCache();
                if (hatterMegjelenitesiCache != null) {
                    g2d.drawImage(hatterMegjelenitesiCache, 0, 0, rw, rh, null);
                } else {
                    Icon ic = getIcon();
                    if (ic != null) {
                        ic.paintIcon(this, g, 0, 0);
                    }
                }
            }
            g.setColor(Color.RED);
            // Anti-aliasing bekapcsolása a simább megjelenésért
            g2d.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            if (racsLathato) {
                int leptek = Math.max(10, (int) Math.round(racsLepes * Oszto));
                g2d.setColor(new Color(140, 140, 140, 90));
                g2d.setStroke(new BasicStroke(1));
                for (int x = 0; x < getWidth(); x += leptek) {
                    g2d.drawLine(x, 0, x, getHeight());
                }
                for (int y = 0; y < getHeight(); y += leptek) {
                    g2d.drawLine(0, y, getWidth(), y);
                }
            }
            if (kijelolesDobozAktiv) {
                int x = Math.min(kijelolesX1, kijelolesX2);
                int y = Math.min(kijelolesY1, kijelolesY2);
                int w = Math.abs(kijelolesX1 - kijelolesX2);
                int h = Math.abs(kijelolesY1 - kijelolesY2);
                g2d.setColor(new Color(52, 152, 219, 60));
                g2d.fillRect(x, y, w, h);
                g2d.setColor(new Color(41, 128, 185, 180));
                g2d.setStroke(new BasicStroke(1.5f));
                g2d.drawRect(x, y, w, h);
            }

                /* Háttérréteg vektorok (a szerkezeti rajz fölött, ház elemek alatt) */
                for (int a = 0; a < Elemek.size(); a++) {
                    RajzElem he = Elemek.get(a);
                    if (he == null || !he.Megjelenit || !hatterRajzElem(he)) {
                        continue;
                    }
                    Color hz = he.Szin != null ? he.Szin : Color.DARK_GRAY;
                    if (he.Tipus == TIPUS_HATTER_VONAL) {
                        int ujX1 = (int) Math.round(he.EgyenesX1 * Oszto);
                        int ujY1 = (int) Math.round(he.EgyenesY1 * Oszto);
                        int ujX2 = (int) Math.round(he.EgyenesX2 * Oszto);
                        int ujY2 = (int) Math.round(he.EgyenesY2 * Oszto);
                        g2d.setStroke(new BasicStroke(2f));
                        g2d.setColor(hz);
                        g2d.drawLine(ujX1, ujY1, ujX2, ujY2);
                    } else if (he.Tipus == TIPUS_HATTER_TEGLALAP) {
                        int ujX1 = (int) Math.round(he.EgyenesX1 * Oszto);
                        int ujY1 = (int) Math.round(he.EgyenesY1 * Oszto);
                        int ujX2 = (int) Math.round(he.EgyenesX2 * Oszto);
                        int ujY2 = (int) Math.round(he.EgyenesY2 * Oszto);
                        int rx = Math.min(ujX1, ujX2);
                        int ry = Math.min(ujY1, ujY2);
                        int rw = Math.abs(ujX1 - ujX2);
                        int rh = Math.abs(ujY1 - ujY2);
                        g2d.setStroke(new BasicStroke(2f));
                        g2d.setColor(hz);
                        g2d.drawRect(rx, ry, rw, rh);
                        if (he.Kivalasztott == 1) {
                            g2d.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, 0.25f));
                            g2d.fillRect(rx, ry, rw, rh);
                            g2d.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, 1f));
                        }
                    } else if (he.Tipus == TIPUS_HATTER_KOR) {
                        int ujX1 = (int) Math.round(he.EgyenesX1 * Oszto);
                        int ujY1 = (int) Math.round(he.EgyenesY1 * Oszto);
                        int ujX2 = (int) Math.round(he.EgyenesX2 * Oszto);
                        int ujY2 = (int) Math.round(he.EgyenesY2 * Oszto);
                        int rx = Math.min(ujX1, ujX2);
                        int ry = Math.min(ujY1, ujY2);
                        int rw = Math.abs(ujX1 - ujX2);
                        int rh = Math.abs(ujY1 - ujY2);
                        g2d.setStroke(new BasicStroke(2f));
                        g2d.setColor(hz);
                        g2d.drawOval(rx, ry, rw, rh);
                        if (he.Kivalasztott == 1) {
                            g2d.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, 0.2f));
                            g2d.fillOval(rx, ry, rw, rh);
                            g2d.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, 1f));
                        }
                    } else if (he.Tipus == TIPUS_HATTER_SZOVEG) {
                        rajzolHatterSzoveg(g2d, he);
                    }
                }

                for(int a = 0; a < Elemek.size(); a++) {
                    if(Elemek.get(a).Megjelenit) {
                        if (hatterRajzElem(Elemek.get(a))) {
                            continue;
                        }
                        if (RajzMeretvonal.isMeretvonal(Elemek.get(a))) {
                            RajzElem me = Elemek.get(a);
                            int[] dim = logSzakaszKepernyore(me.EgyenesX1, me.EgyenesY1, me.EgyenesX2, me.EgyenesY2);
                            int[] forras = RajzMeretvonal.parseForrasPontok(me.Tipus_nev);
                            int[] src = forras != null
                                    ? logSzakaszKepernyore(forras[0], forras[1], forras[2], forras[3])
                                    : dim;
                            String felirat = me.nev != null && !me.nev.isBlank() ? me.nev.trim() : "";
                            RajzMeretvonal.rajzol(g2d, src[0], src[1], src[2], src[3],
                                    dim[0], dim[1], dim[2], dim[3], felirat);
                        } else if (RajzSegedvonal.isSegedvonal(Elemek.get(a)) && Elemek.get(a).Megjelenit) {
                            int eredetiX1 = Elemek.get(a).EgyenesX1;
                            int eredetiY1 = Elemek.get(a).EgyenesY1;
                            int eredetiX2 = Elemek.get(a).EgyenesX2;
                            int eredetiY2 = Elemek.get(a).EgyenesY2;
                            int ujX1;
                            int ujY1;
                            int ujX2;
                            int ujY2;
                            if (falNezetMod) {
                                frissitFalNezetLayout();
                                ujX1 = FalNezetKoordinata.logXToScreen(eredetiX1, falBelsőBal, Oszto);
                                ujY1 = FalNezetKoordinata.logYPadloToScreen(eredetiY1, falBelsőPadloY, Oszto);
                                ujX2 = FalNezetKoordinata.logXToScreen(eredetiX2, falBelsőBal, Oszto);
                                ujY2 = FalNezetKoordinata.logYPadloToScreen(eredetiY2, falBelsőPadloY, Oszto);
                            } else {
                                ujX1 = (int) Math.round(eredetiX1 * Oszto);
                                ujY1 = (int) Math.round(eredetiY1 * Oszto);
                                ujX2 = (int) Math.round(eredetiX2 * Oszto);
                                ujY2 = (int) Math.round(eredetiY2 * Oszto);
                            }
                            float[] dash = {8f, 6f};
                            Stroke eredetiStroke = g2d.getStroke();
                            g2d.setStroke(new BasicStroke(2f, BasicStroke.CAP_BUTT, BasicStroke.JOIN_MITER, 10f, dash, 0f));
                            g2d.setColor(new Color(127, 140, 141));
                            g2d.drawLine(ujX1, ujY1, ujX2, ujY2);
                            g2d.setStroke(eredetiStroke);
                        } else if (RajzKapcsolatVonal.isKapcsolatVonal(Elemek.get(a)) && Elemek.get(a).Megjelenit) {
                            RajzElem ke = Elemek.get(a);
                            int sX = (int) Math.round(ke.EgyenesX1 * Oszto);
                            int sY = (int) Math.round(ke.EgyenesY1 * Oszto);
                            int eX = (int) Math.round(ke.EgyenesX2 * Oszto);
                            int eY = (int) Math.round(ke.EgyenesY2 * Oszto);
                            int[] cp = RajzKapcsolatVonal.parseControlPoint(ke.Tipus_nev);
                            int cpX = cp != null ? (int) Math.round(cp[0] * Oszto) : (sX + eX) / 2;
                            int cpY = cp != null ? (int) Math.round(cp[1] * Oszto) : (sY + eY) / 2;
                            float[] dash = {7f, 5f};
                            Stroke eredetiStroke = g2d.getStroke();
                            g2d.setStroke(new BasicStroke(2f, BasicStroke.CAP_BUTT, BasicStroke.JOIN_ROUND, 10f, dash, 0f));
                            g2d.setColor(ke.Szin != null ? ke.Szin : new Color(155, 89, 182));
                            java.awt.geom.QuadCurve2D.Float qc = new java.awt.geom.QuadCurve2D.Float(sX, sY, cpX, cpY, eX, eY);
                            g2d.draw(qc);
                            g2d.setStroke(eredetiStroke);
                            if (ke.Kivalasztott == 1) {
                                g2d.setColor(new Color(243, 156, 18));
                                g2d.fillOval(sX - 4, sY - 4, 8, 8);
                                g2d.fillOval(eX - 4, eY - 4, 8, 8);
                                g2d.drawLine(sX, sY, cpX, cpY);
                                g2d.drawLine(eX, eY, cpX, cpY);
                                g2d.drawOval(cpX - 4, cpY - 4, 8, 8);
                            }
                        } else if((Elemek.get(a).Tipus == 1 || Elemek.get(a).Tipus == 2) && Elemek.get(a).Megjelenit) {
                            int eredetiX1 = Elemek.get(a).EgyenesX1;
                            int eredetiY1 = Elemek.get(a).EgyenesY1;
                            int eredetiX2 = Elemek.get(a).EgyenesX2;
                            int eredetiY2 = Elemek.get(a).EgyenesY2;

                            int ujX1;
                            int ujY1;
                            int ujX2;
                            int ujY2;
                            if (falNezetMod) {
                                frissitFalNezetLayout();
                                ujX1 = FalNezetKoordinata.logXToScreen(eredetiX1, falBelsőBal, Oszto);
                                ujY1 = FalNezetKoordinata.logYPadloToScreen(eredetiY1, falBelsőPadloY, Oszto);
                                ujX2 = FalNezetKoordinata.logXToScreen(eredetiX2, falBelsőBal, Oszto);
                                ujY2 = FalNezetKoordinata.logYPadloToScreen(eredetiY2, falBelsőPadloY, Oszto);
                            } else {
                                ujX1 = (int) Math.round(eredetiX1 * Oszto);
                                ujY1 = (int) Math.round(eredetiY1 * Oszto);
                                ujX2 = (int) Math.round(eredetiX2 * Oszto);
                                ujY2 = (int) Math.round(eredetiY2 * Oszto);
                            }

                            // Vonalkirajzolás az új koordinátákkal
                            
                            
                            RajzElem vonalElem = Elemek.get(a);
                            boolean falVonal = PlanWallRules.isFalVonal(vonalElem);
                            boolean vonalLathato = !falVonal
                                    || !PlanWallRules.hasFalMeta(PlanWallRules.elemErtek(vonalElem))
                                    || PlanWallRules.isVonalLathato(vonalElem);
                            if (vonalLathato) {
                                g2d.setStroke(new BasicStroke(3));
                                g2d.setColor(Elemek.get(a).Szin);
                                g2d.drawLine(ujX1, ujY1, ujX2, ujY2);
                            }
                            
                            if(Elemek.get(a).Kivalasztott == 1) {
                                // Feltételezzük, hogy ujX1, ujY1, ujX2, ujY2 a vonal végpontjai.
                                int dx = ujX2 - ujX1;
                                int dy = ujY2 - ujY1;
                                double length = Math.sqrt(dx * dx + dy * dy);
                                double offset = 10; // 10 pixel távolság

                                // Normálvektor (a vonalra merőleges) kiszámítása, majd normalizálás és megszorozás 10-zel:
                                double nx = -dy / length * offset;
                                double ny = dx / length * offset;

                                // A téglalap csúcsainak kiszámítása:
                                double x1p = ujX1 + nx;
                                double y1p = ujY1 + ny;
                                double x2p = ujX2 + nx;
                                double y2p = ujY2 + ny;
                                double x3p = ujX2 - nx;
                                double y3p = ujY2 - ny;
                                double x4p = ujX1 - nx;
                                double y4p = ujY1 - ny;

                                // Kerekítjük az értékeket (vagy int típusúvá alakítjuk)
                                int[] xPoints = {
                                    (int)Math.round(x1p),
                                    (int)Math.round(x2p),
                                    (int)Math.round(x3p),
                                    (int)Math.round(x4p)
                                };
                                int[] yPoints = {
                                    (int)Math.round(y1p),
                                    (int)Math.round(y2p),
                                    (int)Math.round(y3p),
                                    (int)Math.round(y4p)
                                };

                                // Beállítjuk a szaggatott vonalstílust:
                                float[] dashPattern = {5.0f, 5.0f}; // 5 pixel szaggatott, 5 pixel hézag
                                BasicStroke dashed = new BasicStroke(
                                        1.0f,                         // vonalvastagság (1 pixel)
                                        BasicStroke.CAP_BUTT,
                                        BasicStroke.JOIN_MITER,
                                        10.0f,
                                        dashPattern,
                                        0.0f
                                );

                                Stroke originalStroke = g2d.getStroke(); // Eredeti stroke elmentése
                                g2d.setStroke(dashed);
                                g2d.setColor(Color.BLACK); // a téglalap színe
                                g2d.drawPolygon(xPoints, yPoints, 4);
                                g2d.setStroke(originalStroke); // visszaállítjuk az eredeti stroke-ot
                            }

                        }
                        else if(Elemek.get(a).Tipus == 3) {
                            int eredetiX1 = Elemek.get(a).EgyenesX1;
                            int eredetiY1 = Elemek.get(a).EgyenesY1;
                            int eredetiX2 = Elemek.get(a).EgyenesX2;
                            int eredetiY2 = Elemek.get(a).EgyenesY2;

                            // Új koordináták kiszámítása az aktuális nagyítás szerint
                            int ujX1 = (int) Math.round(eredetiX1 * Oszto);
                            int ujY1 = (int) Math.round(eredetiY1 * Oszto);
                            int ujX2 = (int) Math.round(eredetiX2 * Oszto);
                            int ujY2 = (int) Math.round(eredetiY2 * Oszto);

                            // Vonalkirajzolás az új koordinátákkal
                            
                            
                            g2d.setStroke(new BasicStroke(3));
                            g.setColor(Elemek.get(a).Szin);
                            int rx = Math.min(ujX1, ujX2);
                            int ry = Math.min(ujY1, ujY2);
                            int rw = Math.abs(ujX1 - ujX2);
                            int rh = Math.abs(ujY1 - ujY2);
                            g2d.drawRect(rx, ry, rw, rh);
                            if(Elemek.get(a).Kivalasztott == 1) {
                                g2d.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, 0.5f));
                                g2d.fillRect(rx, ry, rw, rh);
                                g2d.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, 1f));
                            }
                            
                        }
                        else if(Elemek.get(a).Tipus == 4) {//Ikon elem
                            RajzElem ikonElem = Elemek.get(a);
                            if (!falNezetMod && soroltRejettFalNezetElemIds.contains(ikonElem.getId())) {
                                continue;
                            }
                            if (falNezetMod && exportFalNezetTisztitott) {
                                continue;
                            }
                            int ujX1;
                            int ujY1;
                            int szelessegI = (int) Math.round(ikonElem.EgyenesX2 * Oszto);
                            int hosszusagI = (int) Math.round(ikonElem.EgyenesY2 * Oszto);
                            if (falNezetMod) {
                                int[] fk = falElemKepKord(ikonElem);
                                ujX1 = fk[0];
                                ujY1 = fk[1];
                                szelessegI = fk[2];
                                hosszusagI = fk[3];
                            } else {
                                ujX1 = (int) Math.round(ikonElem.EgyenesX1 * Oszto);
                                ujY1 = (int) Math.round(ikonElem.EgyenesY1 * Oszto);
                            }
                            
                            if (ikonElem.Kivalasztott == 1) {
                                // Az ikon határai
                                int borderPadding = 5; // Extra térköz a kijelöléshez
                                int rectX = ujX1 - borderPadding;
                                int rectY = ujY1 - borderPadding;
                                int rectWidth = szelessegI + 2 * borderPadding;
                                int rectHeight = hosszusagI + 2 * borderPadding;

                                // Szaggatott vonal beállítása
                                float[] dashPattern = {5.0f, 5.0f}; // 5 pixel vonal, 5 pixel hézag
                                BasicStroke dashed = new BasicStroke(
                                        2.0f,                         // vonalvastagság
                                        BasicStroke.CAP_BUTT,
                                        BasicStroke.JOIN_MITER,
                                        10.0f,
                                        dashPattern,
                                        0.0f
                                );

                                Stroke originalStroke = g2d.getStroke(); // Elmentjük az eredeti stroke-ot
                                g2d.setStroke(dashed);
                                g2d.setColor(Color.BLACK); // Kijelölő keret színe

                                // Téglalap kirajzolása az ikon köré
                                g2d.drawRect(rectX, rectY, rectWidth, rectHeight);

                                g2d.setStroke(originalStroke); // Visszaállítjuk az eredeti stroke-ot
                            }
                            if (SzekrenyService.isSzekrenyIkon(ikonElem.nev, ikonElem.Tipus_nev)) {
                                rajzolSzekrenyJel(g2d, ujX1, ujY1, Math.max(20, szelessegI), Math.max(20, hosszusagI),
                                        ikonElem.Szin != null ? ikonElem.Szin : new Color(40, 46, 58));
                            } else if (exportIkonSkala > 1.0 && szelessegI > 0 && hosszusagI > 0) {
                                // PDF export: az ikon-raszter a végső (skálázott) felbontáson épül a
                                // forrás PNG-ből, így nem pixeles. Nem a képernyős gyorsítótárat használjuk.
                                BufferedImage img = gyorsIkonForrasBetoltes(ikonElem.Tipus_nev);
                                if (img != null && ikonElem.Szin != null) {
                                    int hiW = Math.max(1, (int) Math.round(szelessegI * exportIkonSkala));
                                    int hiH = Math.max(1, (int) Math.round(hosszusagI * exportIkonSkala));
                                    BufferedImage hi = arnyaltAtszinez(atmeretez(img, hiW, hiH), ikonElem.Szin);
                                    g2d.drawImage(hi, ujX1, ujY1, szelessegI, hosszusagI, null);
                                }
                            } else {
                            int szinRgb = ikonElem.Szin != null ? ikonElem.Szin.getRGB() : 0;
                            boolean ujIkonKep = ikonElem.ikonKirajzolasGyorsitotar == null
                                    || ikonElem.ikonGyorsOszto != Oszto
                                    || ikonElem.ikonGyorsW != szelessegI || ikonElem.ikonGyorsH != hosszusagI
                                    || ikonElem.ikonGyorsSzinRgb != szinRgb
                                    || !Objects.equals(ikonElem.ikonGyorsTipusNev, ikonElem.Tipus_nev);
                            if (ujIkonKep) {
                                BufferedImage img = gyorsIkonForrasBetoltes(ikonElem.Tipus_nev);
                                if (img != null && ikonElem.Szin != null && szelessegI > 0 && hosszusagI > 0) {
                                    BufferedImage nagyobbKep = atmeretez(img, szelessegI, hosszusagI);
                                    ikonElem.ikonKirajzolasGyorsitotar = this.arnyaltAtszinez(nagyobbKep, ikonElem.Szin);
                                    ikonElem.ikonGyorsOszto = Oszto;
                                    ikonElem.ikonGyorsW = szelessegI;
                                    ikonElem.ikonGyorsH = hosszusagI;
                                    ikonElem.ikonGyorsSzinRgb = szinRgb;
                                    ikonElem.ikonGyorsTipusNev = ikonElem.Tipus_nev;
                                } else {
                                    ikonElem.ikonKirajzolasGyorsitotar = null;
                                }
                            }
                            if (ikonElem.ikonKirajzolasGyorsitotar != null) {
                                g2d.drawImage(ikonElem.ikonKirajzolasGyorsitotar, ujX1, ujY1, null);
                            }
                            }
                            // Áramkör kiemelés: ha aktív a hozzárendelés és ez a szerelvény tag.
                            if (AramkorService.isHozzarendelesAktiv() && ikonElem.getId() > 0
                                    && AramkorService.aktivElemIdk().contains(ikonElem.getId())) {
                                Stroke korPrev = g2d.getStroke();
                                Color korPrevC = g2d.getColor();
                                g2d.setColor(AramkorService.aktivSzin());
                                g2d.setStroke(new BasicStroke(3.0f));
                                int korPad = 4;
                                g2d.drawOval(ujX1 - korPad, ujY1 - korPad,
                                        Math.max(8, szelessegI + 2 * korPad), Math.max(8, hosszusagI + 2 * korPad));
                                g2d.setStroke(korPrev);
                                g2d.setColor(korPrevC);
                            }
                        }
                        else if(Elemek.get(a).Tipus == 5 || Elemek.get(a).Tipus == 6) {
                            if (falNezetMod && exportFalNezetTisztitott) {
                                continue;
                            }
                            int ujX1;
                            int ujY1;
                            int szelessegI = Math.max(18, (int) Math.round(Elemek.get(a).EgyenesX2 * Oszto));
                            int hosszusagI = Math.max(18, (int) Math.round(Elemek.get(a).EgyenesY2 * Oszto));
                            if (falNezetMod) {
                                int[] fk = falElemKepKord(Elemek.get(a));
                                ujX1 = fk[0];
                                ujY1 = fk[1];
                                szelessegI = fk[2];
                                hosszusagI = fk[3];
                            } else {
                                ujX1 = (int) Math.round(Elemek.get(a).EgyenesX1 * Oszto);
                                ujY1 = (int) Math.round(Elemek.get(a).EgyenesY1 * Oszto);
                            }
                            Color jeloloSzin = (Elemek.get(a).Tipus == 5) ? new Color(52, 152, 219) : new Color(243, 156, 18);
                            g2d.setColor(jeloloSzin);
                            g2d.fillOval(ujX1, ujY1, szelessegI, hosszusagI);
                            g2d.setColor(Color.WHITE);
                            g2d.setStroke(new BasicStroke(2f));
                            g2d.drawOval(ujX1, ujY1, szelessegI, hosszusagI);
                            g2d.setColor(Color.WHITE);
                            g2d.setFont(g2d.getFont().deriveFont(java.awt.Font.BOLD, Math.max(12f, szelessegI * 0.6f)));
                            String jel = Elemek.get(a).Tipus == 5 ? "i" : "!";
                            g2d.drawString(jel, ujX1 + (szelessegI / 3), ujY1 + (hosszusagI * 2 / 3));
                            if (Elemek.get(a).Kivalasztott == 1) {
                                g2d.setColor(Color.BLACK);
                                g2d.setStroke(new BasicStroke(1.5f));
                                g2d.drawRect(ujX1 - 3, ujY1 - 3, szelessegI + 6, hosszusagI + 6);
                            }
                        }
                        
                        /*
                        else if(Elemek.get(a).Tipus == 3) {
                            g.setColor(Elemek.get(a).Szin);
                            BufferedImage img = null;
                            try {
                                img = ImageIO.read(getClass().getResource("/Kepek/Villamos_icon/101.png"));
                            } catch (IOException ex) {
                                Logger.getLogger(TervRajz.class.getName()).log(Level.SEVERE, null, ex);
                            }

                            /*BufferedImage uj = new BufferedImage(img.getWidth(), img.getHeight(),
                            BufferedImage.TRANSLUCENT);
                            Graphics2D graphics = img.createGraphics(); 
                            Color newColor =  Elemek.get(a).Szin;
                            graphics.setXORMode(newColor);
                            graphics.drawImage(img, null, 0, 0);
                            graphics.dispose();*//*
                            String data = "1";

                            g.drawString(data, (int) Math.round(Elemek.get(a).EgyenesX1*Oszto), (int) Math.round(Elemek.get(a).EgyenesY1*Oszto));
                            //int teszt = (int) Math.round(1.1);
                            g.drawImage(atmeretez(img,szelesseg,hosszusag), (int) Math.round(Elemek.get(a).EgyenesX1*Oszto), (int) Math.round(Elemek.get(a).EgyenesY1*Oszto), null);
                            g.drawRect((int) Math.round(Elemek.get(a).EgyenesX1*Oszto), (int) Math.round(Elemek.get(a).EgyenesY1*Oszto), szelesseg, hosszusag);
                        }*/
                    }
                }
            rajzolMozgatoIkon(g2d);
            
            g.setColor(Color.BLUE);
            if(folyamatos == 1) {
                g.drawLine(X1, Y1, X2, Y2);
                if (falNezetMod && falNezetMarany > 0) {
                    rajzolFalNezetVonalMeretKep(g2d, X1, Y1, X2, Y2, true);
                }
            }
            if (folyamatos == 5) {
                // Kapcsolat-vonal előnézet: szaggatott egyenes
                Stroke eredeti = g2d.getStroke();
                float[] dash = {7f, 5f};
                g2d.setStroke(new BasicStroke(2f, BasicStroke.CAP_BUTT, BasicStroke.JOIN_ROUND, 10f, dash, 0f));
                g2d.setColor(new Color(155, 89, 182));
                g2d.drawLine(X1, Y1, X2, Y2);
                g2d.setStroke(eredeti);
            }
            if (folyamatos == 7) {
                RajzMeretvonal.rajzol(g2d, meretEloSx1, meretEloSy1, meretEloSx2, meretEloSy2,
                        meretEloDx1, meretEloDy1, meretEloDx2, meretEloDy2,
                        meretEloFelirat == null ? "" : meretEloFelirat);
            }
            if (folyamatos == 6) {
                // Kapcsolat-vonal előnézet: szaggatott kvadratikus Bezier kontroll-ponttal
                Stroke eredeti = g2d.getStroke();
                float[] dash = {7f, 5f};
                g2d.setStroke(new BasicStroke(2f, BasicStroke.CAP_BUTT, BasicStroke.JOIN_ROUND, 10f, dash, 0f));
                g2d.setColor(new Color(155, 89, 182));
                java.awt.geom.QuadCurve2D.Float qc = new java.awt.geom.QuadCurve2D.Float(
                        X1, Y1, curveCpX, curveCpY, X2, Y2);
                g2d.draw(qc);
                g2d.setStroke(eredeti);
                // Halvány segéd-vonal a kontroll-pontig (Photoshop-szerű támasz).
                g2d.setColor(new Color(155, 89, 182, 120));
                g2d.drawLine(X1, Y1, curveCpX, curveCpY);
                g2d.drawLine(X2, Y2, curveCpX, curveCpY);
                g2d.setColor(new Color(155, 89, 182));
                g2d.fillOval(curveCpX - 4, curveCpY - 4, 8, 8);
            }
            if(folyamatos == 2) {
                int rx = Math.min(X1, X2);
                int ry = Math.min(Y1, Y2);
                int rw = Math.abs(X1 - X2);
                int rh = Math.abs(Y1 - Y2);
                g.drawRect(rx, ry, rw, rh);
            }
            if(folyamatos == 4) {
                int rx = Math.min(X1, X2);
                int ry = Math.min(Y1, Y2);
                int rw = Math.abs(X1 - X2);
                int rh = Math.abs(Y1 - Y2);
                g2d.setColor(Color.BLUE);
                g2d.drawOval(rx, ry, rw, rh);
            }
            if(folyamatos == 3 && icon != null && icon.getIconWidth() > 0) {
                Image img = icon.getImage();
                int sw = Math.max(1, (int) Math.round(szelesseg * Oszto));
                int sh = Math.max(1, (int) Math.round(hosszusag * Oszto));
                g2d.drawImage(img, X1, Y1, sw, sh, null);
                if (falNezetMod && falNezetMarany > 0) {
                    frissitFalNezetLayout();
                    int lh = Math.max(1, (int) Math.round(hosszusag));
                    int lw = Math.max(1, (int) Math.round(szelesseg));
                    int screenBottom = Y1 + sh;
                    double lx = FalNezetKoordinata.screenToLogX(X1 + sw / 2, falBelsőBal, Oszto);
                    double yPadlo = FalNezetKoordinata.screenBottomToLogYPadlo(
                            Y1 + sh / 2, falBelsőPadloY, Oszto);
                    int[] tl = FalMeretSzamitas.logTopLeftFromCenter(lx, yPadlo, lw, lh);
                    rajzolFalNezetCadMeretLogikai(g2d, tl[0], tl[1], lw, lh, true);
                }
            }
            if (falNezetMod) {
                rajzolFalNezetCadMeretek(g2d);
                if (exportFalNezetTisztitott) {
                    rajzolFalNezetExportIkonok(g2d);
                }
            } else {
                if (!falSzinkronJelolok.isEmpty()) {
                    rajzolFalSzinkronJelolok(g2d);
                }
                if (!soroltCsoportRajzLista.isEmpty()) {
                    rajzolSoroltCsoportok(g2d);
                }
                rajzolFaliSzerelésWallLabels(g2d);
            }
            rajzolReferenciaMeres(g2d);
            rajzolNyomvonalTerv(g2d);
            Rectangle kurzor = hatterEcsetKurzorBounds();
            if (kurzor != null) {
                int ix = kurzor.x + 3;
                int iy = kurzor.y + 3;
                int iw = Math.max(2, kurzor.width - 6);
                int ih = Math.max(2, kurzor.height - 6);
                Stroke eredetiStroke = g2d.getStroke();
                g2d.setColor(new Color(255, 255, 255, 220));
                g2d.setStroke(new BasicStroke(1.5f));
                g2d.drawOval(ix, iy, iw, ih);
                g2d.setColor(hatterEcsetKurzorRadir ? new Color(231, 76, 60, 180) : new Color(52, 152, 219, 180));
                g2d.drawOval(ix - 1, iy - 1, iw + 2, ih + 2);
                g2d.setStroke(eredetiStroke);
            }
        }

        private void rajzolReferenciaMeres(Graphics2D g2d) {
            if (!referenciaMeresAktiv || referenciaMeresFelirat == null || referenciaMeresFelirat.isBlank()) {
                return;
            }
            Stroke eredetiStroke = g2d.getStroke();
            Color eredetiSzin = g2d.getColor();
            Font eredetiFont = g2d.getFont();
            float[] dash = {6f, 5f};
            g2d.setStroke(new BasicStroke(1.6f, BasicStroke.CAP_BUTT, BasicStroke.JOIN_ROUND, 10f, dash, 0f));
            g2d.setColor(new Color(46, 134, 193, 220));
            g2d.drawLine(referenciaMeresX1, referenciaMeresY1, referenciaMeresX2, referenciaMeresY2);
            g2d.setStroke(new BasicStroke(2f));
            g2d.fillOval(referenciaMeresX1 - 4, referenciaMeresY1 - 4, 8, 8);
            g2d.drawOval(referenciaMeresX2 - 4, referenciaMeresY2 - 4, 8, 8);

            Font labelFont = eredetiFont.deriveFont(Font.BOLD, 12f);
            g2d.setFont(labelFont);
            FontMetrics fm = g2d.getFontMetrics();
            int tx = (referenciaMeresX1 + referenciaMeresX2) / 2 + 8;
            int ty = (referenciaMeresY1 + referenciaMeresY2) / 2 - 8;
            int tw = fm.stringWidth(referenciaMeresFelirat) + 10;
            int th = fm.getHeight() + 4;
            g2d.setColor(new Color(255, 255, 255, 230));
            g2d.fillRoundRect(tx - 5, ty - fm.getAscent() - 2, tw, th, 8, 8);
            g2d.setColor(new Color(46, 134, 193));
            g2d.drawString(referenciaMeresFelirat, tx, ty);
            g2d.setStroke(eredetiStroke);
            g2d.setColor(eredetiSzin);
            g2d.setFont(eredetiFont);
        }

        private void rajzolNyomvonalTerv(Graphics2D g2d) {
            if (nyomvonalTerv == null || falNezetMod) {
                return;
            }
            Stroke eredeti = g2d.getStroke();
            Color eredetiSzin = g2d.getColor();
            java.awt.Composite eredetiComp = g2d.getComposite();
            int i = 0;
            Color[] kitolt = {
                new Color(52, 152, 219), new Color(46, 204, 113), new Color(241, 196, 15),
                new Color(155, 89, 182), new Color(230, 126, 34)
            };
            boolean csakAktiv = nyomvonalTerv.kivalasztottEl == null && nyomvonalTerv.kivalasztottCsoport == null
                    && nyomvonalTerv.aktivHelyisegId > 0 && !nyomvonalTerv.tapVarazsloLepes;
            for (Helyiseg h : nyomvonalTerv.helyisegek) {
                if (nyomvonalTerv.kivalasztottEl == null && nyomvonalTerv.kivalasztottCsoport != null
                        && h.id != nyomvonalTerv.kivalasztottCsoport.helyisegId) {
                    i++;
                    continue;
                }
                if (csakAktiv && h.id != nyomvonalTerv.aktivHelyisegId) {
                    i++;
                    continue;
                }
                if (h.poligon == null || h.poligon.npoints < 3) {
                    i++;
                    continue;
                }
                Polygon p = new Polygon();
                for (int k = 0; k < h.poligon.npoints; k++) {
                    p.addPoint((int) Math.round(h.poligon.xpoints[k] * Oszto),
                            (int) Math.round(h.poligon.ypoints[k] * Oszto));
                }
                float alpha = csakAktiv && h.id == nyomvonalTerv.aktivHelyisegId ? 0.32f : 0.18f;
                g2d.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, alpha));
                g2d.setColor(kitolt[i % kitolt.length]);
                g2d.fillPolygon(p);
                i++;
            }
            g2d.setComposite(eredetiComp);
            float[] dashLanc = {10f, 6f};
            float[] dashHub = {4f, 4f};
            for (NyomvonalSzakasz sz : nyomvonalTerv.geometria) {
                if (sz.falNezet || !nyomvonalTerv.geometriaLatszik(sz)) {
                    continue;
                }
                int x1 = (int) Math.round(sz.x1 * Oszto);
                int y1 = (int) Math.round(sz.y1 * Oszto);
                int x2 = (int) Math.round(sz.x2 * Oszto);
                int y2 = (int) Math.round(sz.y2 * Oszto);
                g2d.setColor(sz.szin != null ? sz.szin : new Color(230, 126, 34));
                if (sz.szerep == NyomvonalElSzerep.TAP) {
                    g2d.setStroke(new BasicStroke(3.2f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
                } else if (sz.szerep == NyomvonalElSzerep.HUB_AG) {
                    g2d.setStroke(new BasicStroke(2.6f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND, 10f, dashHub, 0f));
                } else {
                    g2d.setStroke(new BasicStroke(2.4f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND, 10f, dashLanc, 0f));
                }
                g2d.drawLine(x1, y1, x2, y2);
                if (sz.felirat != null && !sz.felirat.isBlank()) {
                    int mx = (x1 + x2) / 2;
                    int my = (y1 + y2) / 2;
                    g2d.setFont(g2d.getFont().deriveFont(Font.BOLD, 11f));
                    FontMetrics fm = g2d.getFontMetrics();
                    int tw = fm.stringWidth(sz.felirat) + 8;
                    g2d.setColor(new Color(255, 255, 255, 220));
                    g2d.fillRoundRect(mx - tw / 2, my - fm.getAscent() - 2, tw, fm.getHeight() + 2, 6, 6);
                    g2d.setColor(sz.szin != null ? sz.szin.darker() : Color.DARK_GRAY);
                    g2d.drawString(sz.felirat, mx - tw / 2 + 4, my);
                }
            }
            for (NyomvonalCsomopont c : nyomvonalTerv.osszesCsomopont) {
                if (!csomopontLatszikElnézetben(nyomvonalTerv, c)) {
                    continue;
                }
                int hx = (int) Math.round(c.logX * Oszto);
                int hy = (int) Math.round(c.logY * Oszto);
                boolean idegen = nyomvonalTerv.aktivHelyisegId > 0 && !nyomvonalTerv.tapVarazsloLepes
                        && c.helyisegId != nyomvonalTerv.aktivHelyisegId;
                Color kit = switch (c.osztaly) {
                    case DUGALJ -> new Color(230, 126, 34);
                    case KAPCSOLÓ -> new Color(52, 152, 219);
                    case LÁMPA -> new Color(155, 89, 182);
                    case KÖTŐDOBOZ -> new Color(39, 174, 96);
                    case ELÓSZTÓ -> new Color(40, 46, 58);
                    default -> new Color(127, 140, 141);
                };
                if (idegen) {
                    g2d.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, 0.28f));
                } else {
                    g2d.setComposite(eredetiComp);
                }
                g2d.setColor(kit);
                g2d.setStroke(new BasicStroke(2f));
                int r = c.osztaly == SzerelvenyOsztaly.KÖTŐDOBOZ || c.osztaly == SzerelvenyOsztaly.ELÓSZTÓ
                        ? 11 : 7;
                g2d.fillOval(hx - r, hy - r, r * 2, r * 2);
                g2d.setColor(Color.WHITE);
                g2d.drawOval(hx - r, hy - r, r * 2, r * 2);
                String betu = switch (c.osztaly) {
                    case DUGALJ -> "D";
                    case KAPCSOLÓ -> "K";
                    case LÁMPA -> "L";
                    case KÖTŐDOBOZ -> "KD";
                    case ELÓSZTÓ -> "E";
                    default -> "?";
                };
                g2d.setFont(g2d.getFont().deriveFont(Font.BOLD, 10f));
                g2d.setColor(new Color(20, 20, 20));
                g2d.drawString(betu, hx + r + 2, hy + 4);
                if (c == nyomvonalTerv.kivalasztottCsomopont) {
                    g2d.setComposite(eredetiComp);
                    g2d.setStroke(new BasicStroke(3.5f));
                    g2d.setColor(new Color(255, 214, 0));
                    g2d.drawOval(hx - r - 8, hy - r - 8, (r + 8) * 2, (r + 8) * 2);
                    g2d.setColor(new Color(231, 76, 60));
                    g2d.drawOval(hx - r - 12, hy - r - 12, (r + 12) * 2, (r + 12) * 2);
                    String nev = c.rovidNev();
                    g2d.setFont(g2d.getFont().deriveFont(Font.BOLD, 12f));
                    FontMetrics fm = g2d.getFontMetrics();
                    int tw = fm.stringWidth(nev) + 10;
                    int lx = hx - tw / 2;
                    int ly = hy - r - 18;
                    g2d.setColor(new Color(255, 214, 0, 240));
                    g2d.fillRoundRect(lx, ly - fm.getAscent() - 2, tw, fm.getHeight() + 4, 6, 6);
                    g2d.setColor(new Color(40, 40, 40));
                    g2d.drawString(nev, lx + 5, ly);
                }
                g2d.setComposite(eredetiComp);
            }
            g2d.setStroke(eredeti);
            g2d.setColor(eredetiSzin);
        }

        private static boolean csomopontLatszikElnézetben(NyomvonalTerv terv, NyomvonalCsomopont c) {
            if (c == terv.kivalasztottCsomopont) {
                return true;
            }
            if (terv.kivalasztottEl != null) {
                NyomvonalCsoport g = terv.kivalasztottCsoport;
                if (g == null) {
                    for (NyomvonalCsoport x : terv.csoportok) {
                        if (x.elek.contains(terv.kivalasztottEl)) {
                            g = x;
                            break;
                        }
                    }
                }
                if (g == null) {
                    return false;
                }
                int ia = terv.kivalasztottEl.aIndex;
                int ib = terv.kivalasztottEl.bIndex;
                if (ia < 0 || ib < 0 || ia >= g.csomopontok.size() || ib >= g.csomopontok.size()) {
                    return false;
                }
                return c == g.csomopontok.get(ia) || c == g.csomopontok.get(ib);
            }
            if (terv.kivalasztottCsoport == null) {
                return terv.csomopontLatszikVarazsloban(c);
            }
            NyomvonalCsoport g = terv.kivalasztottCsoport;
            if (c == g.hub) {
                return true;
            }
            return g.csomopontok.contains(c);
        }

        private void rajzolFalSzinkronJelolok(Graphics2D g2d) {
            Stroke eredeti = g2d.getStroke();
            Font eredetiFont = g2d.getFont();
            for (FalSzinkronJelolo jel : falSzinkronJelolok) {
                if (!jel.megjelenit || jel.falNezetTipus != 4) {
                    continue;
                }
                if (soroltRejettFalNezetElemIds.contains(jel.falNezetElemId)) {
                    continue;
                }
                int iw = falSzinkronIkonMeret(jel);
                int ih = iw;
                if (SzekrenyService.isSzekrenyIkon(jel.cimke, jel.iconRef)) {
                    g2d.setColor(new Color(255, 255, 255, 230));
                    g2d.fillOval(jel.screenX - iw / 2 - 2, jel.screenY - ih / 2 - 2, iw + 4, ih + 4);
                    SzekrenyService.rajzolSzinkronJelolo(g2d, jel.screenX, jel.screenY, iw,
                            new Color(40, 46, 58));
                    g2d.setColor(new Color(44, 62, 80));
                    g2d.drawOval(jel.screenX - iw / 2 - 2, jel.screenY - ih / 2 - 2, iw + 4, ih + 4);
                } else {
                BufferedImage img = jel.iconRef != null && !jel.iconRef.isBlank()
                        ? gyorsIkonForrasBetoltes(jel.iconRef) : null;
                g2d.setColor(new Color(255, 255, 255, 230));
                g2d.fillOval(jel.screenX - iw / 2 - 2, jel.screenY - ih / 2 - 2, iw + 4, ih + 4);
                if (img != null) {
                    g2d.drawImage(img, jel.screenX - iw / 2, jel.screenY - ih / 2, iw, ih, null);
                } else {
                    g2d.setColor(new Color(41, 128, 185));
                    g2d.fillOval(jel.screenX - iw / 2, jel.screenY - ih / 2, iw, ih);
                }
                g2d.setColor(new Color(44, 62, 80));
                g2d.drawOval(jel.screenX - iw / 2 - 2, jel.screenY - ih / 2 - 2, iw + 4, ih + 4);
                }
                if (nyomvonalTerv != null && nyomvonalTerv.kivalasztottCsomopont != null
                        && jel.falNezetElemId > 0
                        && jel.falNezetElemId == nyomvonalTerv.kivalasztottCsomopont.falNezetElemId) {
                    Stroke korPrev = g2d.getStroke();
                    g2d.setStroke(new BasicStroke(3.5f));
                    g2d.setColor(new Color(255, 214, 0));
                    int pad = 8;
                    g2d.drawOval(jel.screenX - iw / 2 - pad, jel.screenY - ih / 2 - pad,
                            iw + 2 * pad, ih + 2 * pad);
                    g2d.setColor(new Color(231, 76, 60));
                    g2d.drawOval(jel.screenX - iw / 2 - pad - 4, jel.screenY - ih / 2 - pad - 4,
                            iw + 2 * pad + 8, ih + 2 * pad + 8);
                    g2d.setStroke(korPrev);
                }
                // Áramkör kiemelés: ha aktív a hozzárendelés és ez a (falnézeti) szerelvény tag.
                if (AramkorService.isHozzarendelesAktiv() && jel.falNezetElemId > 0
                        && AramkorService.aktivElemIdk().contains(jel.falNezetElemId)) {
                    Stroke korPrev = g2d.getStroke();
                    g2d.setColor(AramkorService.aktivSzin());
                    g2d.setStroke(new BasicStroke(3.0f));
                    int korPad = 4;
                    g2d.drawOval(jel.screenX - iw / 2 - korPad, jel.screenY - ih / 2 - korPad,
                            iw + 2 * korPad, ih + 2 * korPad);
                    g2d.setStroke(korPrev);
                    g2d.setColor(new Color(44, 62, 80));
                }
                String felirat = jel.meretFelirat != null && !jel.meretFelirat.isEmpty()
                        ? jel.meretFelirat : "";
                if (!felirat.isEmpty() && iw >= 10) {
                    g2d.setFont(g2d.getFont().deriveFont(Font.PLAIN, Math.max(7f, Math.min(9f, iw - 3f))));
                    FontMetrics fm = g2d.getFontMetrics();
                    int sorszam = falSzinkronFeliratSorszam(jel);
                    boolean felul = sorszam % 2 == 0;
                    int tw = fm.stringWidth(felirat);
                    int tx = jel.screenX - tw / 2;
                    int ty = felul
                            ? jel.screenY - ih / 2 - 4
                            : jel.screenY + ih / 2 + fm.getAscent() + 4;
                    int hatterX = tx - 3;
                    int hatterY = ty - fm.getAscent() - 2;
                    int hatterW = tw + 6;
                    int hatterH = fm.getHeight() + 3;
                    g2d.setColor(new Color(255, 255, 255, 220));
                    g2d.fillRoundRect(hatterX, hatterY, hatterW, hatterH, 6, 6);
                    g2d.setColor(new Color(44, 62, 80));
                    g2d.drawString(felirat, tx, ty);
                }
            }
            g2d.setStroke(eredeti);
            g2d.setFont(eredetiFont);
        }

        /** Sorolt szerelvénycsoport: kör + {@code N+} jelzés, fölötte tól–ig és fix méret. */
        private void rajzolSoroltCsoportok(Graphics2D g2d) {
            Font eredetiFont = g2d.getFont();
            for (SoroltCsoportRajzInfo info : soroltCsoportRajzLista) {
                if (info == null) {
                    continue;
                }
                int r = 16;
                int cx = soroltRajzX(info);
                int cy = soroltRajzY(info);
                g2d.setColor(new Color(255, 255, 255, 240));
                g2d.fillOval(cx - r, cy - r, 2 * r, 2 * r);
                g2d.setColor(new Color(142, 68, 173));
                g2d.setStroke(new BasicStroke(2.2f));
                g2d.drawOval(cx - r, cy - r, 2 * r, 2 * r);
                g2d.setFont(g2d.getFont().deriveFont(Font.BOLD, 12f));
                String badge = info.jelzoSzoveg();
                FontMetrics fmBadge = g2d.getFontMetrics();
                g2d.setColor(new Color(44, 62, 80));
                g2d.drawString(badge, cx - fmBadge.stringWidth(badge) / 2,
                        cy + fmBadge.getAscent() / 2 - 2);

                g2d.setFont(g2d.getFont().deriveFont(Font.PLAIN, Math.max(8f, 9f)));
                FontMetrics fm = g2d.getFontMetrics();
                String soroltSor = info.meretFelirat();
                String fixSor = info.fixFelirat();
                int tw = Math.max(fm.stringWidth(soroltSor), fm.stringWidth(fixSor));
                int th = fm.getHeight() * 2 + 4;
                int tx = cx - tw / 2;
                int ty = cy - r - 8;
                int hx = tx - 4;
                int hy = ty - fm.getHeight() - 2;
                g2d.setColor(new Color(255, 255, 255, 230));
                g2d.fillRoundRect(hx, hy, tw + 8, th, 8, 8);
                g2d.setColor(new Color(142, 68, 173));
                g2d.setStroke(new BasicStroke(1.2f));
                g2d.drawRoundRect(hx, hy, tw + 8, th, 8, 8);
                g2d.setColor(new Color(44, 62, 80));
                g2d.drawString(soroltSor, tx, ty - fm.getDescent());
                g2d.drawString(fixSor, tx, ty + fm.getAscent());
            }
            g2d.setFont(eredetiFont);
        }

        /** Falnézeti szinkron-jelölő keresése képponton (alaprajzon). Null, ha nincs találat. */
        public FalSzinkronJelolo talalFalSzinkronJeloloKepponton(int x, int y) {
            FalSzinkronJelolo best = null;
            double bestD = Double.MAX_VALUE;
            for (FalSzinkronJelolo jel : falSzinkronJelolok) {
                if (!jel.megjelenit || jel.falNezetTipus != 4) {
                    continue;
                }
                int iw = falSzinkronIkonMeret(jel);
                double r = iw / 2.0 + 4;
                double d = Math.hypot(jel.screenX - x, jel.screenY - y);
                if (d <= r && d < bestD) {
                    bestD = d;
                    best = jel;
                }
            }
            return best;
        }

        public SoroltCsoportRajzInfo talalSoroltCsoportKepponton(int x, int y) {
            return SoroltCsoportRajzService.talalKepponton(this, x, y);
        }

        private int falSzinkronFeliratSorszam(FalSzinkronJelolo jel) {
            int sorszam = 0;
            for (FalSzinkronJelolo masik : falSzinkronJelolok) {
                if (masik == jel) {
                    return sorszam;
                }
                if (masik.falNezetTipus == 4
                        && masik.falElemId == jel.falElemId
                        && Objects.equals(masik.pozicioOldal, jel.pozicioOldal)) {
                    sorszam++;
                }
            }
            return sorszam;
        }

        /**
         * Alaprajzi falnézet ikonok automatikus mérete: sorolt szerelvényeknél a
         * képernyőn látható ikon nem lehet nagyobb, mint a legközelebbi szomszéd távolsága.
         */
        private int falSzinkronIkonMeret(FalSzinkronJelolo jel) {
            if (jel == null) {
                return 22;
            }
            if (jel.alaprajzJeloloMeretPx > 0) {
                return Math.max(8, jel.alaprajzJeloloMeretPx);
            }
            final int alapMeret = 22;
            final int minLathatoMeret = 14;
            double legkozelebbiNegyzetTav = Double.MAX_VALUE;
            for (FalSzinkronJelolo masik : falSzinkronJelolok) {
                if (masik == jel || masik.falNezetTipus != 4 || masik.falElemId != jel.falElemId) {
                    continue;
                }
                int dx = Math.abs(masik.screenX - jel.screenX);
                int dy = Math.abs(masik.screenY - jel.screenY);
                double tav = Math.max(dx, dy);
                if (tav > 0.0 && tav < legkozelebbiNegyzetTav) {
                    legkozelebbiNegyzetTav = tav;
                }
            }
            if (legkozelebbiNegyzetTav == Double.MAX_VALUE) {
                return alapMeret;
            }
            int meret = (int) Math.floor(legkozelebbiNegyzetTav) - 2;
            return Math.max(minLathatoMeret, Math.min(alapMeret, meret));
        }

        /**
         * Falvonal: egy B a kezdővégén (bal oldal), egy J a másik végén (jobb oldal).
         * Csak kijelölt falnál (alaprajz). Irány (x1,y1)→(x2,y2); tükrözéskor a végpontok cserélődnek.
         */
        private void rajzolFaliSzerelésWallLabels(Graphics2D g2d) {
            falSorszamFeliratHelyek.clear();
            double offset = Math.max(20, 28 / Math.max(0.08, Oszto));
            Font eredeti = g2d.getFont();
            float betumeret = (float) Math.min(15, Math.max(11, 12 * Oszto));
            Font cimkeFont = g2d.getFont().deriveFont(Font.BOLD, betumeret);
            g2d.setFont(cimkeFont);
            for (RajzElem elem : Elemek) {
                if (!PlanWallRules.isFalVonal(elem)) {
                    continue;
                }
                String sorszam = exportFalNezetSorszamok.get(elem.getId());
                boolean vanSorszam = sorszam != null && !sorszam.isBlank();
                boolean iranyCimkeLathato = exportFalIranyCimkekLathatok
                        && (elem.Kivalasztott == 1 || exportFalIranyCimkekMindig);
                if (!iranyCimkeLathato && !vanSorszam) {
                    continue;
                }
                PlanWallRules.FalOldalMeta meta = PlanWallRules.parseFalMeta(PlanWallRules.elemErtek(elem));
                int sx1 = (int) Math.round(elem.EgyenesX1 * Oszto);
                int sy1 = (int) Math.round(elem.EgyenesY1 * Oszto);
                int sx2 = (int) Math.round(elem.EgyenesX2 * Oszto);
                int sy2 = (int) Math.round(elem.EgyenesY2 * Oszto);
                double[] pos = PlanWallRules.wallFacingEndpointLabels(sx1, sy1, sx2, sy2, offset);
                if (iranyCimkeLathato) {
                    rajzolFalOldalCimke(g2d, PlanWallRules.facingStartBetu(meta), (float) pos[0], (float) pos[1]);
                    rajzolFalOldalCimke(g2d, PlanWallRules.facingEndBetu(meta), (float) pos[2], (float) pos[3]);
                }
                if (vanSorszam) {
                    rajzolFalNezetSorszam(g2d, sorszam, elem.getId(), (sx1 + sx2) / 2f, (sy1 + sy2) / 2f,
                            sx1, sy1, sx2, sy2);
                }
            }
            g2d.setFont(eredeti);
        }

        private void rajzolFalNezetSorszam(Graphics2D g2d, String sorszam, int falElemId, float cx, float cy,
                int sx1, int sy1, int sx2, int sy2) {
            Font regi = g2d.getFont();
            g2d.setFont(regi.deriveFont(Font.BOLD, Math.max(12f, (float) (13f * Math.max(0.8, Oszto)))));
            FontMetrics fm = g2d.getFontMetrics();
            int tw = fm.stringWidth(sorszam);
            int th = fm.getHeight();
            int pad = 5;
            double wdx = sx2 - sx1;
            double wdy = sy2 - sy1;
            double wlen = Math.hypot(wdx, wdy);
            double nx = wlen > 1e-3 ? -wdy / wlen : 0;
            double ny = wlen > 1e-3 ? wdx / wlen : -1;
            double alongX = wlen > 1e-3 ? wdx / wlen : 1;
            double alongY = wlen > 1e-3 ? wdy / wlen : 0;
            int lep = Math.max(14, Math.round(18 * (float) Math.max(0.5, Oszto)));
            float[][] prob = {
                {cx, cy},
                {(float) (cx + nx * lep), (float) (cy + ny * lep)},
                {(float) (cx - nx * lep), (float) (cy - ny * lep)},
                {(float) (cx + nx * lep * 2), (float) (cy + ny * lep * 2)},
                {(float) (cx - nx * lep * 2), (float) (cy - ny * lep * 2)},
                {(float) (cx + alongX * lep), (float) (cy + alongY * lep)},
                {(float) (cx - alongX * lep), (float) (cy - alongY * lep)},
            };
            float valasztCx = cx;
            float valasztCy = cy;
            java.awt.Rectangle valasztott = null;
            for (float[] p : prob) {
                int x = Math.round(p[0] - tw / 2f);
                int y = Math.round(p[1] - th / 2f);
                java.awt.Rectangle r = new java.awt.Rectangle(x - pad, y - pad, tw + pad * 2, th + pad * 2);
                if (!utkozikFalSorszamFelirat(r)) {
                    valasztCx = p[0];
                    valasztCy = p[1];
                    valasztott = r;
                    break;
                }
            }
            if (valasztott == null) {
                int x = Math.round(cx - tw / 2f);
                int y = Math.round(cy - th / 2f);
                valasztott = new java.awt.Rectangle(x - pad, y - pad, tw + pad * 2, th + pad * 2);
            }
            falSorszamFeliratHelyek.add(valasztott);
            int rx = valasztott.x;
            int ry = valasztott.y;
            int rw = valasztott.width;
            int rh = valasztott.height;
            int tx = rx + pad;
            int ty = ry + pad;
            g2d.setColor(new Color(255, 255, 255, 235));
            g2d.fillRoundRect(rx, ry, rw, rh, 10, 10);
            g2d.setColor(new Color(41, 128, 185));
            g2d.drawRoundRect(rx, ry, rw, rh, 10, 10);
            g2d.setColor(new Color(192, 57, 43));
            g2d.drawString(sorszam, tx, ty + fm.getAscent());
            g2d.setFont(regi);
            if (falElemId > 0 && !exportFalNezetSorszamok.isEmpty()) {
                exportFalNezetPdfHivatkozasok.add(new FalNezetPdfHivatkozas(falElemId, rx, ry, rw, rh));
            }
        }

        private boolean utkozikFalSorszamFelirat(java.awt.Rectangle r) {
            for (java.awt.Rectangle elozo : falSorszamFeliratHelyek) {
                if (elozo.intersects(r)) {
                    return true;
                }
            }
            return false;
        }

        private void rajzolFalOldalCimke(Graphics2D g2d, String cimke, float cx, float cy) {
            FontMetrics fm = g2d.getFontMetrics();
            int tw = fm.stringWidth(cimke);
            int th = fm.getHeight();
            int pad = 4;
            int rx = (int) (cx - tw / 2f - pad);
            int ry = (int) (cy - th / 2f - pad);
            int rw = tw + pad * 2;
            int rh = th + pad;
            g2d.setColor(new Color(255, 255, 255, 235));
            g2d.fillRoundRect(rx, ry, rw, rh, 8, 8);
            g2d.setColor(new Color(41, 128, 185));
            g2d.drawRoundRect(rx, ry, rw, rh, 8, 8);
            g2d.setColor(new Color(192, 57, 43));
            g2d.drawString(cimke, cx - tw / 2f, cy + fm.getAscent() / 2f - 2f);
        }

        /** CAD-szerű méretek a falnézet vászonon (bal/jobb perem + padlótól). */
        private void rajzolFalNezetCadMeretek(Graphics2D g2d) {
            if (falNezetMarany <= 0 || falNezetFalHosszCm <= 0 || falNezetMagassagCm <= 0) {
                return;
            }
            // Új rajzolási kör: a pozíció-feliratok ütközés-térképét nulláról építjük.
            falNezetMeretFeliratHelyek.clear();
            int cadMeretSav = 0;
            for (RajzElem elem : Elemek) {
                if (elem == null || !elem.Megjelenit || elem.getId() <= 0) {
                    continue;
                }
                if (!RajzElemKapcsolatService.isSzinkronizalhatoTipus(elem.Tipus)) {
                    continue;
                }
                if (elem.Tipus == 1 || elem.Tipus == 2) {
                    rajzolFalNezetVonalMeret(g2d, elem, false);
                } else if (elem.Tipus == 4) {
                    int lw = Math.max(1, elem.EgyenesX2);
                    int lh = Math.max(1, elem.EgyenesY2);
                    rajzolFalNezetCadMeretLogikai(g2d, elem.EgyenesX1, elem.EgyenesY1, lw, lh, false, cadMeretSav++);
                } else if (elem.Tipus == 5 || elem.Tipus == 6) {
                    int lw = Math.max(1, elem.EgyenesX2);
                    int lh = Math.max(1, elem.EgyenesY2);
                    rajzolFalNezetCadMeretLogikai(g2d, elem.EgyenesX1, elem.EgyenesY1, lw, lh, false, cadMeretSav++);
                }
            }
        }

        /** Vonal (tipus 1–2): hossz cm a logikai végpontokból, nem ikon-szerű CAD. */
        private void rajzolFalNezetVonalMeret(Graphics2D g2d, RajzElem elem, boolean elohnezeti) {
            if (elem == null || falNezetMarany <= 0) {
                return;
            }
            double hosszCm = RajzCmSzamitas.logicalHosszCm(
                    elem.EgyenesX1, elem.EgyenesY1, elem.EgyenesX2, elem.EgyenesY2, 1.0, falNezetMarany);
            frissitFalNezetLayout();
            int sx1 = FalNezetKoordinata.logXToScreen(elem.EgyenesX1, falBelsőBal, Oszto);
            int sy1 = FalNezetKoordinata.logYPadloToScreen(elem.EgyenesY1, falBelsőPadloY, Oszto);
            int sx2 = FalNezetKoordinata.logXToScreen(elem.EgyenesX2, falBelsőBal, Oszto);
            int sy2 = FalNezetKoordinata.logYPadloToScreen(elem.EgyenesY2, falBelsőPadloY, Oszto);
            Font eredetiFont = g2d.getFont();
            float cad = exportFalNezetTisztitott ? exportFalCadRajzSkala : 1f;
            g2d.setFont(g2d.getFont().deriveFont(Font.BOLD, 11f * cad));
            Color meretSzin = elohnezeti ? new Color(41, 128, 185) : new Color(192, 57, 43);
            rajzolFalNezetMeretSzovegVonalban(g2d, Math.round(hosszCm) + " cm", sx1, sy1, sx2, sy2, meretSzin, -6 * cad);
            g2d.setFont(eredetiFont);
        }

        private void rajzolFalNezetVonalMeretKep(Graphics2D g2d, int sx1, int sy1, int sx2, int sy2, boolean elohnezeti) {
            if (falNezetMarany <= 0) {
                return;
            }
            frissitFalNezetLayout();
            double lx1 = FalNezetKoordinata.screenToLogX(sx1, falBelsőBal, Oszto);
            double ly1 = FalNezetKoordinata.screenBottomToLogYPadlo(sy1, falBelsőPadloY, Oszto);
            double lx2 = FalNezetKoordinata.screenToLogX(sx2, falBelsőBal, Oszto);
            double ly2 = FalNezetKoordinata.screenBottomToLogYPadlo(sy2, falBelsőPadloY, Oszto);
            double hosszCm = RajzCmSzamitas.logicalHosszCm(lx1, ly1, lx2, ly2, 1.0, falNezetMarany);
            Font eredetiFont = g2d.getFont();
            float cad = exportFalNezetTisztitott ? exportFalCadRajzSkala : 1f;
            g2d.setFont(g2d.getFont().deriveFont(Font.BOLD, 11f * cad));
            Color meretSzin = elohnezeti ? new Color(41, 128, 185) : new Color(192, 57, 43);
            rajzolFalNezetMeretSzovegVonalban(g2d, Math.round(hosszCm) + " cm", sx1, sy1, sx2, sy2, meretSzin, -6 * cad);
            g2d.setFont(eredetiFont);
        }

        private void rajzolFalNezetCadMeretLogikai(Graphics2D g2d, int xLog, int yPadlo, int w, int h, boolean elohnezeti) {
            rajzolFalNezetCadMeretLogikai(g2d, xLog, yPadlo, w, h, elohnezeti, -1);
        }

        private void rajzolFalNezetCadMeretLogikai(Graphics2D g2d, int xLog, int yPadlo, int w, int h,
                boolean elohnezeti, int meretSav) {
            if (falNezetMarany <= 0 || falNezetFalHosszCm <= 0 || falNezetMagassagCm <= 0) {
                return;
            }
            frissitFalNezetLayout();
            double cxLog = xLog + w / 2.0;
            double cyPadloLog = yPadlo + h / 2.0;
            FalElemMeret meret = FalMeretSzamitas.szamolKozep(
                    cxLog, cyPadloLog, falNezetFalHosszCm, falNezetMagassagCm, falNezetMarany, Oszto);
            int cx = FalNezetKoordinata.logXToScreen((int) Math.round(cxLog), falBelsőBal, Oszto);
            int cy = FalNezetKoordinata.logYPadloToScreen((int) Math.round(cyPadloLog), falBelsőPadloY, Oszto);
            int cyTop = FalNezetKoordinata.logYPadloToScreenTop(yPadlo, h, falBelsőPadloY, Oszto);

            int balX = falBelsőBal;
            int jobbX = falBelsőBal + (int) Math.round(falVaszonLogW * Oszto);
            int padloY = falBelsőPadloY;
            float cad = exportFalNezetTisztitott ? exportFalCadRajzSkala : 1f;
            float[] dash = {5f * cad, 4f * cad};
            Stroke eredeti = g2d.getStroke();
            Font eredetiFont = g2d.getFont();
            g2d.setFont(g2d.getFont().deriveFont(Font.PLAIN, 11f * cad));
            Color meretSzin = elohnezeti ? new Color(41, 128, 185) : new Color(52, 73, 94);
            g2d.setColor(meretSzin);
            int tick = Math.max(2, Math.round(4f * cad));
            float vonalVastag = Math.max(0.55f, 1f * cad);
            float tickVastag = Math.max(0.65f, 1.2f * cad);

            int peremX = FalMeretSzamitas.OLDAL_JOBB.equals(meret.pozicioOldal) ? jobbX : balX;
            int sav = elohnezeti || meretSav < 0 ? 0 : meretSav;
            int savIrany = sav % 2 == 0 ? -1 : 1;
            int savTav = Math.round((20 + sav * 11) * cad);
            int dimY = cy + savIrany * savTav;
            int padloHatar = Math.round(20 * cad);
            int felsoHatar = Math.round(16 * cad);
            if (dimY > padloY - padloHatar) {
                dimY = cy - savTav - Math.round(16 * cad) - (sav % 3) * Math.round(7 * cad);
            }
            if (dimY < falBelsőFelso + felsoHatar) {
                dimY = cy + savTav + Math.round(16 * cad) + (sav % 3) * Math.round(7 * cad);
            }

            // Export: az azonos perem-méretet csak egyszer rajzoljuk (nem írjuk ki 10×).
            boolean rajzoljPerem = !exportFalNezetTisztitott
                    || exportRajzoltPeremCm.add((int) Math.round(meret.pozicioPeremCm));
            if (rajzoljPerem) {
                g2d.setStroke(new BasicStroke(vonalVastag, BasicStroke.CAP_BUTT, BasicStroke.JOIN_MITER, 10f, dash, 0f));
                g2d.setColor(meretSzin);
                g2d.drawLine(peremX, dimY, cx, dimY);
                g2d.drawLine(cx, dimY, cx, cy);
                g2d.setStroke(new BasicStroke(tickVastag));
                g2d.drawLine(peremX, dimY - tick, peremX, dimY + tick);
                g2d.drawLine(cx, dimY - tick, cx, dimY + tick);
                String hSzoveg = Math.round(meret.pozicioPeremCm) + " cm";
                rajzolFalNezetMeretSzovegVonalban(g2d, hSzoveg, peremX, dimY, cx, dimY, meretSzin, -6 * cad);
            }

            int xIrany = sav % 2 == 0 ? -1 : 1;
            int dimX = cx + xIrany * Math.round((28 + (sav / 2) * 18) * cad);
            if (dimX < balX + Math.round(20 * cad)) {
                dimX = cx + Math.round((28 + (sav / 2) * 18) * cad);
            }
            if (dimX > jobbX - Math.round(20 * cad)) {
                dimX = cx - Math.round((28 + (sav / 2) * 18) * cad);
            }
            // Export: az azonos magasság-méretet csak egyszer rajzoljuk (pl. „120 cm magas” ne 10×).
            boolean rajzoljMagassag = !exportFalNezetTisztitott
                    || exportRajzoltMagassagCm.add((int) Math.round(meret.magassagPadloCm));
            if (rajzoljMagassag) {
                g2d.setStroke(new BasicStroke(vonalVastag, BasicStroke.CAP_BUTT, BasicStroke.JOIN_MITER, 10f, dash, 0f));
                g2d.setColor(meretSzin);
                g2d.drawLine(dimX, padloY, dimX, cy);
                g2d.setStroke(new BasicStroke(tickVastag));
                g2d.drawLine(dimX - tick, padloY, dimX + tick, padloY);
                g2d.drawLine(dimX - tick, cy, dimX + tick, cy);
                String vSzoveg = Math.round(meret.magassagPadloCm) + " cm";
                rajzolFalNezetMeretSzovegVonalban(g2d, vSzoveg, dimX, padloY, dimX, cy, meretSzin, 6 * cad);
            }

            // Export (tisztított kimenet): a piros betűs ikon-pozíció feliratot nem rajzoljuk,
            // csak a rajzelemek és a méretek látszanak.
            if (!exportFalNezetTisztitott) {
                g2d.setFont(g2d.getFont().deriveFont(Font.BOLD, 10f));
                Color feliratSzin = elohnezeti ? new Color(41, 128, 185) : new Color(192, 57, 43);
                // A pozíció-feliratot a szimbólum FÖLÉ tesszük, és sorolt (közeli) elemeknél
                // egymás fölé rétegezzük, hogy ne takarják a szerelvényt.
                int feliratBaseline = elohnezeti
                        ? cy - 6
                        : decluttMeretFeliratBaseline(g2d, meret.meretFelirat, cx + 8, cyTop - 8);
                rajzolFalNezetMeretSzoveg(g2d, meret.meretFelirat, cx + 8, feliratBaseline, feliratSzin);
            }
            g2d.setStroke(eredeti);
            g2d.setFont(eredetiFont);
        }

        /**
         * Kiszámolja a falnézeti pozíció-felirat alapvonalát úgy, hogy ne ütközzön a már
         * kirajzolt feliratokkal: ha átfedne, soronként feljebb tolja. A talált helyet
         * eltárolja a következő feliratokkal való ütközés-vizsgálathoz.
         */
        private int decluttMeretFeliratBaseline(Graphics2D g2d, String szoveg, int x, int kezdoBaseline) {
            FontMetrics fm = g2d.getFontMetrics();
            int w = (szoveg == null) ? 0 : fm.stringWidth(szoveg);
            int h = fm.getHeight();
            int baseline = kezdoBaseline;
            java.awt.Rectangle r = new java.awt.Rectangle(x - 3, baseline - fm.getAscent() - 2, w + 6, h + 3);
            int guard = 0;
            boolean utkozik = true;
            while (utkozik && guard++ < 40) {
                utkozik = false;
                for (java.awt.Rectangle elozo : falNezetMeretFeliratHelyek) {
                    if (elozo.intersects(r)) {
                        baseline -= (h + 2);
                        r = new java.awt.Rectangle(x - 3, baseline - fm.getAscent() - 2, w + 6, h + 3);
                        utkozik = true;
                        break;
                    }
                }
            }
            falNezetMeretFeliratHelyek.add(r);
            return baseline;
        }

        private void rajzolFalNezetMeretSzoveg(Graphics2D g2d, String szoveg, int x, int baseline, Color szin) {
            if (szoveg == null || szoveg.isEmpty()) {
                return;
            }
            FontMetrics fm = g2d.getFontMetrics();
            int w = fm.stringWidth(szoveg);
            int h = fm.getHeight();
            if (!exportFalNezetTisztitott) {
                g2d.setColor(new Color(255, 255, 255, 230));
                g2d.fillRoundRect(x - 3, baseline - fm.getAscent() - 2, w + 6, h + 3, 6, 6);
            }
            g2d.setColor(szin);
            g2d.drawString(szoveg, x, baseline);
        }

        /**
         * Méretfelirat a méretvonal irányában (párhuzamosan a vonallal), olvasható tájolással.
         * {@code meretOffset} a vonalra merőleges eltolás (px): vízszintes vonalnál negatív = feljebb.
         */
        private void rajzolFalNezetMeretSzovegVonalban(Graphics2D g2d, String szoveg,
                int vonalX1, int vonalY1, int vonalX2, int vonalY2, Color szin, double meretOffset) {
            if (szoveg == null || szoveg.isEmpty()) {
                return;
            }
            double dx = vonalX2 - vonalX1;
            double dy = vonalY2 - vonalY1;
            double len = Math.hypot(dx, dy);
            if (len < 1.0) {
                rajzolFalNezetMeretSzoveg(g2d, szoveg, vonalX1, vonalY1, szin);
                return;
            }
            double szog = Math.atan2(dy, dx);
            // Mindig olvasható irány (ne legyen fejjel lefelé).
            if (szog > Math.PI / 2) {
                szog -= Math.PI;
            } else if (szog < -Math.PI / 2) {
                szog += Math.PI;
            }
            double mx = (vonalX1 + vonalX2) / 2.0;
            double my = (vonalY1 + vonalY2) / 2.0;
            float cad = exportFalNezetTisztitott ? exportFalCadRajzSkala : 1f;
            double lep = Math.max(5, 7 * cad);
            double[] probOffsets = exportFalNezetTisztitott
                    ? new double[] {meretOffset, meretOffset - lep, meretOffset - 2 * lep, meretOffset + lep,
                        meretOffset + 2 * lep, meretOffset - 3 * lep, meretOffset + 3 * lep}
                    : new double[] {meretOffset};
            double valasztottOffset = meretOffset;
            java.awt.Rectangle valasztottBounds = null;
            for (double prob : probOffsets) {
                java.awt.Rectangle bounds = szamolMeretSzovegVonalbanBounds(g2d, szoveg, mx, my, szog, prob);
                if (!utkozikMeretFelirat(bounds)) {
                    valasztottOffset = prob;
                    valasztottBounds = bounds;
                    break;
                }
            }
            if (valasztottBounds == null) {
                valasztottBounds = szamolMeretSzovegVonalbanBounds(g2d, szoveg, mx, my, szog, valasztottOffset);
            }
            falNezetMeretFeliratHelyek.add(valasztottBounds);

            double offX = -Math.sin(szog) * valasztottOffset;
            double offY = Math.cos(szog) * valasztottOffset;
            FontMetrics fm = g2d.getFontMetrics();
            int tw = fm.stringWidth(szoveg);
            int th = fm.getHeight();
            java.awt.geom.AffineTransform regi = g2d.getTransform();
            g2d.translate(mx + offX, my + offY);
            g2d.rotate(szog);
            int tx = -tw / 2;
            int baseline = fm.getAscent() / 2;
            if (!exportFalNezetTisztitott) {
                g2d.setColor(new Color(255, 255, 255, 230));
                g2d.fillRoundRect(tx - 3, baseline - fm.getAscent() - 2, tw + 6, th + 3, 6, 6);
            }
            g2d.setColor(szin);
            g2d.drawString(szoveg, tx, baseline);
            g2d.setTransform(regi);
        }

        private boolean utkozikMeretFelirat(java.awt.Rectangle r) {
            for (java.awt.Rectangle elozo : falNezetMeretFeliratHelyek) {
                if (elozo.intersects(r)) {
                    return true;
                }
            }
            return false;
        }

        private java.awt.Rectangle szamolMeretSzovegVonalbanBounds(Graphics2D g2d, String szoveg,
                double mx, double my, double szog, double meretOffset) {
            double offX = -Math.sin(szog) * meretOffset;
            double offY = Math.cos(szog) * meretOffset;
            FontMetrics fm = g2d.getFontMetrics();
            int tw = fm.stringWidth(szoveg);
            int tx = -tw / 2;
            int baseline = fm.getAscent() / 2;
            java.awt.geom.AffineTransform loc = new java.awt.geom.AffineTransform();
            loc.translate(mx + offX, my + offY);
            loc.rotate(szog);
            double[] corners = {
                tx, baseline - fm.getAscent(),
                tx + tw, baseline - fm.getAscent(),
                tx, baseline + fm.getDescent(),
                tx + tw, baseline + fm.getDescent()
            };
            double minX = Double.POSITIVE_INFINITY;
            double minY = Double.POSITIVE_INFINITY;
            double maxX = Double.NEGATIVE_INFINITY;
            double maxY = Double.NEGATIVE_INFINITY;
            for (int i = 0; i < corners.length; i += 2) {
                double[] p = {corners[i], corners[i + 1]};
                loc.transform(p, 0, p, 0, 1);
                minX = Math.min(minX, p[0]);
                minY = Math.min(minY, p[1]);
                maxX = Math.max(maxX, p[0]);
                maxY = Math.max(maxY, p[1]);
            }
            int pad = 2;
            return new java.awt.Rectangle(
                    (int) Math.floor(minX) - pad,
                    (int) Math.floor(minY) - pad,
                    (int) Math.ceil(maxX - minX) + 2 * pad,
                    (int) Math.ceil(maxY - minY) + 2 * pad);
        }

        /** PDF export: ikonok a méretvonalak és feliratok fölött, eredeti helyen és méretben. */
        private void rajzolFalNezetExportIkonok(Graphics2D g2d) {
            for (RajzElem ikonElem : Elemek) {
                if (ikonElem == null || !ikonElem.Megjelenit || ikonElem.getId() <= 0) {
                    continue;
                }
                if (soroltRejettFalNezetElemIds.contains(ikonElem.getId())) {
                    continue;
                }
                if (ikonElem.Tipus == 4) {
                    int[] fk = falElemKepKord(ikonElem);
                    int ujX1 = fk[0];
                    int ujY1 = fk[1];
                    int szelessegI = fk[2];
                    int hosszusagI = fk[3];
                    if (SzekrenyService.isSzekrenyIkon(ikonElem.nev, ikonElem.Tipus_nev)) {
                        rajzolSzekrenyJel(g2d, ujX1, ujY1, Math.max(20, szelessegI), Math.max(20, hosszusagI),
                                ikonElem.Szin != null ? ikonElem.Szin : new Color(40, 46, 58));
                    } else if (exportIkonSkala > 1.0 && szelessegI > 0 && hosszusagI > 0) {
                        BufferedImage img = gyorsIkonForrasBetoltes(ikonElem.Tipus_nev);
                        if (img != null && ikonElem.Szin != null) {
                            int hiW = Math.max(1, (int) Math.round(szelessegI * exportIkonSkala));
                            int hiH = Math.max(1, (int) Math.round(hosszusagI * exportIkonSkala));
                            BufferedImage hi = arnyaltAtszinez(atmeretez(img, hiW, hiH), ikonElem.Szin);
                            g2d.drawImage(hi, ujX1, ujY1, szelessegI, hosszusagI, null);
                        }
                    } else {
                        int szinRgb = ikonElem.Szin != null ? ikonElem.Szin.getRGB() : 0;
                        boolean ujIkonKep = ikonElem.ikonKirajzolasGyorsitotar == null
                                || ikonElem.ikonGyorsOszto != Oszto
                                || ikonElem.ikonGyorsW != szelessegI || ikonElem.ikonGyorsH != hosszusagI
                                || ikonElem.ikonGyorsSzinRgb != szinRgb
                                || !Objects.equals(ikonElem.ikonGyorsTipusNev, ikonElem.Tipus_nev);
                        if (ujIkonKep) {
                            BufferedImage img = gyorsIkonForrasBetoltes(ikonElem.Tipus_nev);
                            if (img != null && ikonElem.Szin != null && szelessegI > 0 && hosszusagI > 0) {
                                BufferedImage nagyobbKep = atmeretez(img, szelessegI, hosszusagI);
                                ikonElem.ikonKirajzolasGyorsitotar = this.arnyaltAtszinez(nagyobbKep, ikonElem.Szin);
                                ikonElem.ikonGyorsOszto = Oszto;
                                ikonElem.ikonGyorsW = szelessegI;
                                ikonElem.ikonGyorsH = hosszusagI;
                                ikonElem.ikonGyorsSzinRgb = szinRgb;
                                ikonElem.ikonGyorsTipusNev = ikonElem.Tipus_nev;
                            } else {
                                ikonElem.ikonKirajzolasGyorsitotar = null;
                            }
                        }
                        if (ikonElem.ikonKirajzolasGyorsitotar != null) {
                            g2d.drawImage(ikonElem.ikonKirajzolasGyorsitotar, ujX1, ujY1, null);
                        }
                    }
                } else if (ikonElem.Tipus == 5 || ikonElem.Tipus == 6) {
                    int[] fk = falElemKepKord(ikonElem);
                    int ujX1 = fk[0];
                    int ujY1 = fk[1];
                    int szelessegI = fk[2];
                    int hosszusagI = fk[3];
                    Color jeloloSzin = (ikonElem.Tipus == 5) ? new Color(52, 152, 219) : new Color(243, 156, 18);
                    g2d.setColor(jeloloSzin);
                    g2d.fillOval(ujX1, ujY1, szelessegI, hosszusagI);
                    g2d.setColor(Color.WHITE);
                    g2d.setStroke(new BasicStroke(2f));
                    g2d.drawOval(ujX1, ujY1, szelessegI, hosszusagI);
                    g2d.setColor(Color.WHITE);
                    g2d.setFont(g2d.getFont().deriveFont(java.awt.Font.BOLD, Math.max(12f, szelessegI * 0.6f)));
                    String jel = ikonElem.Tipus == 5 ? "i" : "!";
                    g2d.drawString(jel, ujX1 + (szelessegI / 3), ujY1 + (hosszusagI * 2 / 3));
                }
            }
        }

        private BufferedImage betoltIkonKepFajlbol(String ikonRef) {
            try {
                if (ikonRef != null && !ikonRef.isEmpty()) {
                    if (ikonRef.startsWith("file:")) {
                        File f = new File(ikonRef.substring(5));
                        if (f.exists()) {
                            return ImageIO.read(f);
                        }
                    } else if (ikonRef.contains("\\") || ikonRef.contains("/")) {
                        File f = new File(ikonRef);
                        if (f.exists()) {
                            return ImageIO.read(f);
                        }
                    } else {
                        if (ikonAlapMappa != null && !ikonAlapMappa.trim().isEmpty()) {
                            String base = ikonAlapMappa.trim();
                            if (!base.endsWith("\\") && !base.endsWith("/")) {
                                base = base + "\\";
                            }
                            File f = new File(base + ikonRef + ".png");
                            if (f.exists()) {
                                return ImageIO.read(f);
                            }
                        }
                        java.net.URL res = getClass().getResource("/Kepek/Villamos_icon/" + ikonRef + ".png");
                        if (res != null) {
                            return ImageIO.read(res);
                        }
                    }
                }
                return ImageIO.read(getClass().getResource("/Kepek/Villamos_icon/101.png"));
            } catch (IOException ex) {
                Logger.getLogger(TervRajz.class.getName()).log(Level.SEVERE, null, ex);
                return null;
            }
        }
        
        private BufferedImage arnyaltAtszinez(BufferedImage eredeti, Color ujSzin) {
            BufferedImage ujKep = new BufferedImage(eredeti.getWidth(), eredeti.getHeight(), BufferedImage.TYPE_INT_ARGB);
            for (int x = 0; x < eredeti.getWidth(); x++) {
                for (int y = 0; y < eredeti.getHeight(); y++) {
                    int p = eredeti.getRGB(x, y);
                    int alfa = (p >> 24) & 0xff; // Átlátszóság megőrzése

                    if (alfa > 0) {
                        int piros = (p >> 16) & 0xff;
                        int zold = (p >> 8) & 0xff;
                        int kek = p & 0xff;

                        // Az eredeti szín fényerejének kiszámítása
                        int szurke = (piros + zold + kek) / 3;

                        // Az új szín keverése a fényerővel
                        int ujPiros = (ujSzin.getRed() * szurke) / 255;
                        int ujZold = (ujSzin.getGreen() * szurke) / 255;
                        int ujKek = (ujSzin.getBlue() * szurke) / 255;

                        int ujSz = (alfa << 24) | (ujPiros << 16) | (ujZold << 8) | ujKek;
                        ujKep.setRGB(x, y, ujSz);
                    } else {
                        ujKep.setRGB(x, y, p);
                    }
                }
            }
            return ujKep;
        }

        private BufferedImage atszinezKep(BufferedImage eredeti, Color ujSzin) {
            BufferedImage ujKep = new BufferedImage(eredeti.getWidth(), eredeti.getHeight(), BufferedImage.TRANSLUCENT);
            for (int x = 0; x < eredeti.getWidth(); x++) {
                for (int y = 0; y < eredeti.getHeight(); y++) {
                    int p = eredeti.getRGB(x, y);
                    int alfa = (p >> 24) & 0xff; // Átlátszóság megőrzése
                    if (alfa > 0) { // Csak a nem teljesen átlátszó pixeleket színezzük át
                        ujKep.setRGB(x, y, ujSzin.getRGB());
                    } else {
                        ujKep.setRGB(x, y, p);
                    }
                }
            }
            return ujKep;
        }

        public void EgyenesRajzol(int x1, int x2, int y1, int y2) {
            Graphics g = this.getGraphics();
            super.paintComponent(g);
            g.setColor(Color.BLACK);
            g.drawLine(0, 0, getWidth(), getHeight());
            g.dispose();
        }

        public Set<Integer> elemekADobozban(Rectangle doboz) {
            Set<Integer> talalatok = new HashSet<>();
            for (RajzElem elem : Elemek) {
                if (elem == null || !elem.Megjelenit || elem.getId() == 0) {
                    continue;
                }
                if (elem.Tipus == 1 || elem.Tipus == 2) {
                    int x1;
                    int y1;
                    int x2;
                    int y2;
                    if (falNezetMod) {
                        frissitFalNezetLayout();
                        x1 = FalNezetKoordinata.logXToScreen(elem.EgyenesX1, falBelsőBal, Oszto);
                        y1 = FalNezetKoordinata.logYPadloToScreen(elem.EgyenesY1, falBelsőPadloY, Oszto);
                        x2 = FalNezetKoordinata.logXToScreen(elem.EgyenesX2, falBelsőBal, Oszto);
                        y2 = FalNezetKoordinata.logYPadloToScreen(elem.EgyenesY2, falBelsőPadloY, Oszto);
                    } else {
                        x1 = (int) Math.round(elem.EgyenesX1 * Oszto);
                        y1 = (int) Math.round(elem.EgyenesY1 * Oszto);
                        x2 = (int) Math.round(elem.EgyenesX2 * Oszto);
                        y2 = (int) Math.round(elem.EgyenesY2 * Oszto);
                    }
                    if (doboz.intersectsLine(x1, y1, x2, y2) || doboz.contains(x1, y1) || doboz.contains(x2, y2)) {
                        talalatok.add(elem.getId());
                    }
                } else if (elem.Tipus == 3) {
                    int rx1 = (int) Math.round(elem.EgyenesX1 * Oszto);
                    int ry1 = (int) Math.round(elem.EgyenesY1 * Oszto);
                    int rx2 = (int) Math.round(elem.EgyenesX2 * Oszto);
                    int ry2 = (int) Math.round(elem.EgyenesY2 * Oszto);
                    Rectangle teglalap = new Rectangle(Math.min(rx1, rx2), Math.min(ry1, ry2), Math.abs(rx1 - rx2), Math.abs(ry1 - ry2));
                    if (doboz.intersects(teglalap) || doboz.contains(teglalap)) {
                        talalatok.add(elem.getId());
                    }
                } else if (elem.Tipus == 4) {
                    int ix;
                    int iy;
                    int iw;
                    int ih;
                    if (falNezetMod) {
                        int[] fk = falElemKepKord(elem);
                        ix = fk[0];
                        iy = fk[1];
                        iw = fk[2];
                        ih = fk[3];
                    } else {
                        ix = (int) Math.round(elem.EgyenesX1 * Oszto);
                        iy = (int) Math.round(elem.EgyenesY1 * Oszto);
                        iw = (int) Math.round(elem.EgyenesX2 * Oszto);
                        ih = (int) Math.round(elem.EgyenesY2 * Oszto);
                    }
                    Rectangle ikon = new Rectangle(ix, iy, Math.max(1, iw), Math.max(1, ih));
                    if (doboz.intersects(ikon) || doboz.contains(ikon)) {
                        talalatok.add(elem.getId());
                    }
                } else if (elem.Tipus == 5 || elem.Tipus == 6) {
                    int ix;
                    int iy;
                    int iw;
                    int ih;
                    if (falNezetMod) {
                        int[] fk = falElemKepKord(elem);
                        ix = fk[0];
                        iy = fk[1];
                        iw = fk[2];
                        ih = fk[3];
                    } else {
                        ix = (int) Math.round(elem.EgyenesX1 * Oszto);
                        iy = (int) Math.round(elem.EgyenesY1 * Oszto);
                        iw = (int) Math.round(elem.EgyenesX2 * Oszto);
                        ih = (int) Math.round(elem.EgyenesY2 * Oszto);
                    }
                    Rectangle jelolo = new Rectangle(ix, iy, Math.max(1, iw), Math.max(1, ih));
                    if (doboz.intersects(jelolo) || doboz.contains(jelolo)) {
                        talalatok.add(elem.getId());
                    }
                }
            }
            return talalatok;
        }

}
