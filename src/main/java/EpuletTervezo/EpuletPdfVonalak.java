package EpuletTervezo;

import java.awt.geom.Point2D;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import org.apache.pdfbox.Loader;
import org.apache.pdfbox.contentstream.PDFGraphicsStreamEngine;
import org.apache.pdfbox.cos.COSName;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.pdmodel.PDPage;
import org.apache.pdfbox.pdmodel.graphics.image.PDImage;

/**
 * A PDF első oldalának kirajzolt egyenes vonalszakaszai. A koordináta PDF
 * felhasználói tér, mértékegysége a pont. A PDFBox a tartalom mátrixát már
 * alkalmazza, a lap forgatását és a képernyő Y-tengelyét nem.
 *
 * <p>A stroke egyenesei ({@code lineTo}, lezárás, {@code re}) mellett a
 * kitöltött és a kitöltött+stroke téglalap négy éle is bekerül. Téglalap a
 * {@code re} operátor, a négy egyenesből álló zárt útvonal, és a három egyenes,
 * amelyet a kitöltés vagy a {@code h} a kezdőpontig bezár. A Bézier-görbe, a
 * vágás, a nem téglalap kitöltés és a lap forgatása nem válik vonallá. Ha a
 * kitöltés és a stroke ugyanazt az élt rajzolja, az egyszer szerepel (1 pont
 * tűrés). Két külön kitöltött útvonal közös éle kétszer marad. Üres oldal vagy
 * vonal nélkül üres lista, nem kivétel.
 */
public final class EpuletPdfVonalak {

    /** Ennél rövidebb szakasz (pont) a lezárás nulla élének számít. */
    private static final double MIN_HOSSZ_NEGYZET = 1.0e-8;
    /** Fill és stroke ugyanannak az élnek számít, ha mindkét végpontja legfeljebb ennyi pont. */
    private static final double EL_TURES_NEGYZET = 1.0;
    private static final int FORRAS_STROKE = 1;
    private static final int FORRAS_FILL = 2;
    private static final String NEM_OLVASHATO = "A PDF nem olvasható.";

    private EpuletPdfVonalak() {
    }

    /**
     * Az első oldal (0) egyenesei. A képernyő +Y lefelé később lapmagasság mínusz y.
     *
     * @throws IOException hibás vagy hiányzó bájtnál; az üzenet {@code A PDF nem olvasható.}
     */
    public static List<Vonal> elsoOldal(byte[] pdf) throws IOException {
        if (pdf == null || pdf.length == 0) {
            throw new IOException(NEM_OLVASHATO);
        }
        try (PDDocument dokumentum = Loader.loadPDF(pdf)) {
            if (dokumentum.getNumberOfPages() < 1) {
                return List.of();
            }
            PDPage oldal = dokumentum.getPage(0);
            Kinyero kinyero = new Kinyero(oldal);
            kinyero.processPage(oldal);
            return List.copyOf(kinyero.vonalak);
        } catch (IOException ex) {
            throw new IOException(NEM_OLVASHATO, ex);
        } catch (RuntimeException ex) {
            throw new IOException(NEM_OLVASHATO, ex);
        }
    }

    /** Egy egyenes szakasz PDF felhasználói térben, pontban. */
    public static final class Vonal {

        public final double x1;
        public final double y1;
        public final double x2;
        public final double y2;

        public Vonal(double x1, double y1, double x2, double y2) {
            this.x1 = x1;
            this.y1 = y1;
            this.x2 = x2;
            this.y2 = y2;
        }
    }

    /**
     * A PDFBox a {@code lineTo} pontjait a lap alap user space-ébe transzformálja
     * (kezdeti mátrix: identitás, +Y felfelé; a {@code cm} és a form XObject mátrixa
     * már benne van). A saját útvonalat a festésig gyűjtjük. A lap {@code Rotate}
     * mezőjét nem alkalmazzuk.
     */
    private static final class Kinyero extends PDFGraphicsStreamEngine {

        private final List<Alut> alutak = new ArrayList<>();
        private final List<Kirajzolt> kirajzolt = new ArrayList<>();
        private final List<Vonal> vonalak = new ArrayList<>();
        private Alut alut;
        private float x;
        private float y;
        private boolean vanPont;

        private Kinyero(PDPage oldal) {
            super(oldal);
        }

        @Override
        public void moveTo(float x, float y) {
            ujAlut();
            alut.kezdetX = x;
            alut.kezdetY = y;
            alut.vanKezdet = true;
            pont(x, y);
        }

        @Override
        public void lineTo(float x, float y) {
            biztosAlutNyitva();
            if (vanPont) {
                alut.elek.add(new Vonal(this.x, this.y, x, y));
            }
            if (!alut.vanKezdet) {
                alut.kezdetX = x;
                alut.kezdetY = y;
                alut.vanKezdet = true;
            }
            pont(x, y);
        }

        @Override
        public void curveTo(float x1, float y1, float x2, float y2, float x3, float y3) {
            biztosAlutNyitva();
            alut.gorbe = true;
            if (!alut.vanKezdet) {
                alut.kezdetX = x3;
                alut.kezdetY = y3;
                alut.vanKezdet = true;
            }
            pont(x3, y3);
        }

        @Override
        public void appendRectangle(Point2D p0, Point2D p1, Point2D p2, Point2D p3) {
            if (p0 == null || p1 == null || p2 == null || p3 == null) {
                return;
            }
            ujAlut();
            el(p0, p1);
            el(p1, p2);
            el(p2, p3);
            el(p3, p0);
            alut.zart = true;
            alut.kezdetX = (float) p0.getX();
            alut.kezdetY = (float) p0.getY();
            alut.vanKezdet = true;
            pont(alut.kezdetX, alut.kezdetY);
        }

        @Override
        public void closePath() {
            if (alut == null || alut.zart || !vanPont || !alut.vanKezdet) {
                return;
            }
            alut.elek.add(new Vonal(x, y, alut.kezdetX, alut.kezdetY));
            alut.zart = true;
            pont(alut.kezdetX, alut.kezdetY);
        }

        @Override
        public void strokePath() {
            mindenEgyenes(FORRAS_STROKE);
            utTorol();
        }

        @Override
        public void fillAndStrokePath(int windingRule) {
            mindenEgyenes(FORRAS_STROKE);
            teglalapElek(FORRAS_FILL);
            utTorol();
        }

        @Override
        public void fillPath(int windingRule) {
            teglalapElek(FORRAS_FILL);
            utTorol();
        }

        @Override
        public void endPath() {
            utTorol();
        }

        @Override
        public Point2D getCurrentPoint() {
            return vanPont ? new Point2D.Float(x, y) : null;
        }

        @Override
        public void drawImage(PDImage pdImage) {
        }

        @Override
        public void clip(int windingRule) {
        }

        @Override
        public void shadingFill(COSName shadingName) {
        }

        private void pont(float x, float y) {
            this.x = x;
            this.y = y;
            vanPont = true;
        }

        private void ujAlut() {
            alut = new Alut();
            alutak.add(alut);
        }

        /** Zárt alútvonal után a következő szakasz új alútvonal, a PDF {@code h} szabálya szerint. */
        private void biztosAlutNyitva() {
            if (alut != null && !alut.zart) {
                return;
            }
            float sx = x;
            float sy = y;
            boolean volt = vanPont;
            ujAlut();
            if (volt) {
                alut.kezdetX = sx;
                alut.kezdetY = sy;
                alut.vanKezdet = true;
            }
        }

        private void el(Point2D a, Point2D b) {
            alut.elek.add(new Vonal(a.getX(), a.getY(), b.getX(), b.getY()));
        }

        private void mindenEgyenes(int forras) {
            for (Alut egy : alutak) {
                for (Vonal vonal : egy.elek) {
                    hozzaad(vonal, forras);
                }
            }
        }

        private void teglalapElek(int forras) {
            for (Alut egy : alutak) {
                if (!teglalap(egy)) {
                    continue;
                }
                for (Vonal vonal : egy.elek) {
                    hozzaad(vonal, forras);
                }
            }
        }

        private void hozzaad(Vonal vonal, int forras) {
            if (rovid(vonal)) {
                return;
            }
            for (Kirajzolt meglevo : kirajzolt) {
                if (!ugyanazEl(meglevo.vonal, vonal)) {
                    continue;
                }
                if ((meglevo.forras & forras) == 0) {
                    meglevo.forras |= forras;
                    return;
                }
            }
            kirajzolt.add(new Kirajzolt(vonal, forras));
            vonalak.add(vonal);
        }

        private void utTorol() {
            alutak.clear();
            alut = null;
            vanPont = false;
        }

        private static boolean teglalap(Alut alut) {
            if (alut.gorbe) {
                return false;
            }
            kitoltesZaroEl(alut);
            Vonal elso = null;
            Vonal utolso = null;
            int db = 0;
            for (Vonal vonal : alut.elek) {
                if (rovid(vonal)) {
                    continue;
                }
                if (elso == null) {
                    elso = vonal;
                }
                utolso = vonal;
                db++;
            }
            if (db != 4 || elso == null || utolso == null) {
                return false;
            }
            return alut.zart || kozel(utolso.x2, utolso.y2, elso.x1, elso.y1);
        }

        /**
         * A kitöltés a nyitott három egyenes útvonalat a kezdőpontig zárja. A
         * {@code h} ezt már a {@link #closePath()} alatt felvette, azt nem ismételjük.
         */
        private static void kitoltesZaroEl(Alut alut) {
            if (alut.zart || !alut.vanKezdet || alut.elek.isEmpty()) {
                return;
            }
            int db = 0;
            for (Vonal vonal : alut.elek) {
                if (!rovid(vonal)) {
                    db++;
                }
            }
            if (db != 3) {
                return;
            }
            Vonal utolso = alut.elek.get(alut.elek.size() - 1);
            Vonal zaro = new Vonal(utolso.x2, utolso.y2, alut.kezdetX, alut.kezdetY);
            if (rovid(zaro)) {
                return;
            }
            alut.elek.add(zaro);
            alut.zart = true;
        }

        private static boolean rovid(Vonal vonal) {
            double dx = vonal.x1 - vonal.x2;
            double dy = vonal.y1 - vonal.y2;
            return dx * dx + dy * dy <= MIN_HOSSZ_NEGYZET;
        }

        private static boolean ugyanazEl(Vonal a, Vonal b) {
            return (kozel(a.x1, a.y1, b.x1, b.y1) && kozel(a.x2, a.y2, b.x2, b.y2))
                    || (kozel(a.x1, a.y1, b.x2, b.y2) && kozel(a.x2, a.y2, b.x1, b.y1));
        }

        private static boolean kozel(double x1, double y1, double x2, double y2) {
            double dx = x1 - x2;
            double dy = y1 - y2;
            return dx * dx + dy * dy <= EL_TURES_NEGYZET;
        }
    }

    /** Egy alútvonal a festésig. A Bézier csak jel, nem él. */
    private static final class Alut {
        private final List<Vonal> elek = new ArrayList<>();
        private boolean gorbe;
        private boolean zart;
        private float kezdetX;
        private float kezdetY;
        private boolean vanKezdet;
    }

    /** Már kiadott él, és hogy kitöltés, stroke vagy mindkettő rajzolta. */
    private static final class Kirajzolt {
        private final Vonal vonal;
        private int forras;

        private Kirajzolt(Vonal vonal, int forras) {
            this.vonal = vonal;
            this.forras = forras;
        }
    }
}
