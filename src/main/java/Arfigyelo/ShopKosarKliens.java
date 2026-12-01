package Arfigyelo;

import Arfigyelo.ArfigyeloTarolo.Webshop;
import Arfigyelo.VectorKosarKliens.KosarTetel;
import Arfigyelo.VectorKosarKliens.MuveletEredmeny;
import java.io.IOException;
import java.util.List;

/**
 * Egységes kosár API: Vector (BaloBau, Koelner) vagy Visimpex.
 */
public final class ShopKosarKliens {

    private final Webshop shop;
    private final VectorKosarKliens vector;
    private final VisimpexKosarKliens visimpex;

    private ShopKosarKliens(Webshop shop, VectorKosarKliens vector, VisimpexKosarKliens visimpex) {
        this.shop = shop;
        this.vector = vector;
        this.visimpex = visimpex;
    }

    public static boolean tamogatott(Webshop shop) {
        return VectorKosarKliens.tamogatott(shop) || VisimpexKosarKliens.tamogatott(shop);
    }

    public static String boltTipus(Webshop shop) {
        if (VisimpexKosarKliens.tamogatott(shop)) {
            return "Visimpex";
        }
        if (VectorKosarKliens.tamogatott(shop)) {
            String nev = shop == null || shop.nev == null ? "" : shop.nev.toLowerCase();
            if (nev.contains("koelner")
                    || hostVege(shop.alapUrl, "koelner.hu")
                    || hostVege(shop.loginUrl, "koelner.hu")) {
                return "Koelner";
            }
            return "BaloBau";
        }
        return "webshop";
    }

    /**
     * Visimpex kosár: doboz (csomag). BaloBau / Koelner: darab
     * (Koelner pl. 1000 db/doboz → 1000 a mennyiségmezőben).
     * A helyi DB továbbra is darabban tárol.
     */
    public static boolean csomagMennyiseg(Webshop shop) {
        return "Visimpex".equals(boltTipus(shop));
    }

    /** Bolt darab → webshop kosár mennyiség (doboz vagy db). */
    public static double kosarMennyiseg(Webshop shop, double boltDarab, Double csomagFaktor) {
        double q = boltDarab > 0 ? boltDarab : 1;
        if (!csomagMennyiseg(shop)) {
            return q;
        }
        if (csomagFaktor != null && csomagFaktor > 1.0001) {
            return q / csomagFaktor;
        }
        return q;
    }

    public static ShopKosarKliens letrehoz(Webshop shop) throws IOException, InterruptedException {
        if (shop == null) {
            throw new IOException("Nincs webshop.");
        }
        if (VisimpexKosarKliens.tamogatott(shop)) {
            VisimpexKosarKliens v = new VisimpexKosarKliens(shop);
            v.kapcsolodik();
            return new ShopKosarKliens(shop, null, v);
        }
        if (VectorKosarKliens.tamogatott(shop)) {
            VectorKosarKliens v = new VectorKosarKliens(shop);
            v.kapcsolodik();
            return new ShopKosarKliens(shop, v, null);
        }
        throw new IOException("Ehhez a bolthoz nincs kosár támogatás: " + shop.nev);
    }

    public Webshop shop() {
        return shop;
    }

    public List<KosarTetel> kosarOlvas() throws IOException, InterruptedException {
        return vector != null ? vector.kosarOlvas() : visimpex.kosarOlvas();
    }

    public MuveletEredmeny hozzaad(String belsoId, String cikkszam, String megnevezes, double mennyiseg)
            throws IOException, InterruptedException {
        return vector != null
                ? vector.hozzaad(belsoId, cikkszam, megnevezes, mennyiseg)
                : visimpex.hozzaad(belsoId, cikkszam, megnevezes, mennyiseg);
    }

    public MuveletEredmeny mennyisegBeallit(String belsoId, String cikkszam, String megnevezes,
            Double netto, double ujMennyiseg) throws IOException, InterruptedException {
        return vector != null
                ? vector.mennyisegBeallit(belsoId, cikkszam, megnevezes, netto, ujMennyiseg)
                : visimpex.mennyisegBeallit(belsoId, cikkszam, megnevezes, netto, ujMennyiseg);
    }

    public MuveletEredmeny torolMegbizhatoan(String belsoId, String cikkszam, String keszletkod,
            Double netto, double mennyiseg) throws IOException, InterruptedException {
        return vector != null
                ? vector.torolMegbizhatoan(belsoId, cikkszam, keszletkod, netto, mennyiseg)
                : visimpex.torolMegbizhatoan(belsoId, cikkszam, keszletkod, netto, mennyiseg);
    }

    /** Visimpex: törlés + GetKosar ellenőrzés; más boltnál a szokásos torolMegbizhatoan. */
    public MuveletEredmeny torolEsEllenoriz(String belsoId, String cikkszam, String keszletkod,
            Double netto, double mennyiseg) throws IOException, InterruptedException {
        if (visimpex != null) {
            return visimpex.torolEsEllenoriz(belsoId, cikkszam);
        }
        return vector.torolMegbizhatoan(belsoId, cikkszam, keszletkod, netto, mennyiseg);
    }

    /** Visimpex kosárba rakás ellenőrzőpont-naplója (üres más boltnál). */
    public String utolsoVisimpexDiagNaplo() {
        return visimpex == null ? "" : visimpex.utolsoDiagNaplo();
    }

    /** Visimpex GetKosarSumma (nettó/bruttó/tömeg); más boltnál null. */
    public VisimpexKosarKliens.KosarSumma visimpexKosarSumma() {
        return visimpex == null ? null : visimpex.kosarSumma();
    }

    /** Visimpex kosár teljes ürítése. */
    public MuveletEredmeny visimpexTorolMind() throws IOException, InterruptedException {
        if (visimpex == null) {
            throw new IOException("Csak Visimpex boltnál üríthető így a kosár.");
        }
        return visimpex.torolMind();
    }

    /**
     * Visimpex: kézi webshop vs távoli API összehasonlító diag (kosárba rak + napló).
     */
    public String visimpexDiagnosztika(String belsoId, String cikkszam, double mennyiseg)
            throws IOException, InterruptedException {
        if (visimpex == null) {
            throw new IOException("Csak Visimpex boltnál van kosár diagnosztika.");
        }
        return visimpex.diagnosztika(belsoId, cikkszam, mennyiseg);
    }

    /** Visimpex rendelés előkészítés dry-run (nincs végleges Next). */
    public String visimpexRendelesElokeszitesDryRun() throws IOException, InterruptedException {
        if (visimpex == null) {
            throw new IOException("Csak Visimpex boltnál van rendelés előkészítés.");
        }
        return visimpex.rendelesElokeszitesDryRun();
    }

    private static boolean hostVege(String url, String vege) {
        if (url == null || url.isBlank()) {
            return false;
        }
        try {
            String host = java.net.URI.create(url.trim()).getHost();
            return host != null && host.toLowerCase().endsWith(vege);
        } catch (Exception ex) {
            return url.toLowerCase().contains(vege);
        }
    }
}
