package RajzKezeles;

import FoSzal.KezeloFelulet;
import java.awt.Component;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import javax.swing.JOptionPane;
import javax.swing.SwingUtilities;

/**
 * Internet aljzat lerakás után: opcionális nyomvonal a Modem kötődobozhoz
 * (falnézeti függőleges drop mindkét oldalon + alaprajzi rajzolás, mint a KD táp).
 */
public final class InternetAljzatNyomvonalService {

    private InternetAljzatNyomvonalService() {
    }

    /**
     * Alaprajzi gyors pozíció után hívandó.
     * @return true, ha a felhasználó a nyomvonalrajzolásnál marad az alaprajzon
     */
    public static boolean alaprajzPozicioUtan(Tervezo alap, Tervezo falAblak, int falNezetElemId) {
        if (alap == null || falNezetElemId <= 0 || !alap.isAlaprajzMod()) {
            return false;
        }
        ElemCimke aljzat = keresElemCimke(alap, falAblak, falNezetElemId);
        if (aljzat == null || !isInternetAljzat(aljzat.nev, aljzat.tipusNev)) {
            return false;
        }

        String[] op = {"Igen", "Nem"};
        int v = JOptionPane.showOptionDialog(alap,
                "Internet aljzat lerakva.\nMegrajzolod a nyomvonalat a Modem kötődobozhoz?",
                "Internet aljzat",
                JOptionPane.DEFAULT_OPTION, JOptionPane.QUESTION_MESSAGE, null, op, op[0]);
        if (v != 0) {
            return false;
        }

        String kabel = HelyisegVarazslo.valasztKabelt(alap,
                "Válaszd ki a kábelt az internet aljzathoz („"
                        + KabelSzabalyMotor.KABEL_KATEGORIA + "”):",
                "Internet nyomvonal kábel");
        if (kabel == null || kabel.isBlank()) {
            return false;
        }

        int modemId = valasztModemKotodoboz(alap);
        if (modemId <= 0) {
            return false;
        }

        int dropDb = HelyisegDropService.dropKetElemhez(alap, falAblak, falNezetElemId, modemId, kabel);
        Tervezo.TobbEszkozNyomvonalNode fa = KabelSzabalyMotor.egyEszkozbol(alap.FoAblak.mysql, kabel);
        HelyisegVarazslo.ugorjAlaprajzra(alap);
        final String k = kabel;
        final int drops = dropDb;
        SwingUtilities.invokeLater(() -> {
            alap.inditTapNyomvonalRajzolast(k, fa);
            alap.frissitAllapotUzenet("Internet aljzat ↔ Modem KD (" + k + ")"
                    + (drops > 0 ? ", falnézeti drop: " + drops : "")
                    + ". Rajzold a nyomvonalat az alaprajzon. Jobb klikk = kész.");
        });
        return true;
    }

    static boolean isInternetAljzat(String nev, String tipusNev) {
        String n = norm(nev) + " " + norm(tipusNev);
        if (!n.contains("internet")) {
            return false;
        }
        return n.contains("aljzat") || n.contains("dugalj") || n.contains("dugasz")
                || n.contains("rj45") || n.contains("utp") || n.contains("adat")
                || n.contains("halozat") || n.contains("socket");
    }

    static boolean isModemKotodoboz(String nev, String tipusNev) {
        String n = norm(nev) + " " + norm(tipusNev);
        if (!n.contains("modem")) {
            return false;
        }
        return SzerelvenyTaxonomia.osztalyoz(nev, tipusNev, tipusNev) == SzerelvenyOsztaly.KÖTŐDOBOZ
                || n.contains("doboz") || n.contains("kd");
    }

    static int valasztModemKotodoboz(Tervezo alap) {
        List<ElemCimke> lista = listazModemKotodobozok(alap);
        if (lista.isEmpty()) {
            JOptionPane.showMessageDialog(alap,
                    "Nincs „Modem” kötődoboz a rajzon.\n"
                            + "Tedd le előbb a „Modem – kötődoboz” eszközt, majd próbáld újra.",
                    "Internet nyomvonal", JOptionPane.INFORMATION_MESSAGE);
            return 0;
        }
        if (lista.size() == 1) {
            return lista.get(0).id;
        }
        String[] cimkek = new String[lista.size()];
        for (int i = 0; i < lista.size(); i++) {
            cimkek[i] = lista.get(i).cimke;
        }
        Object v = JOptionPane.showInputDialog(alap,
                "Melyik Modem kötődobozhoz menjen a nyomvonal?",
                "Modem kötődoboz", JOptionPane.QUESTION_MESSAGE, null, cimkek, cimkek[0]);
        if (v == null) {
            return 0;
        }
        for (ElemCimke e : lista) {
            if (e.cimke.equals(v)) {
                return e.id;
            }
        }
        return 0;
    }

    static List<ElemCimke> listazModemKotodobozok(Tervezo alap) {
        Map<Integer, ElemCimke> map = new LinkedHashMap<>();
        if (alap != null && alap.TervRajzLabel instanceof TervRajz rajz) {
            for (FalSzinkronJelolo jel : rajz.falSzinkronJelolok) {
                if (jel == null || jel.falNezetElemId <= 0 || !jel.megjelenit) {
                    continue;
                }
                if (isModemKotodoboz(jel.cimke, jel.iconRef)) {
                    String cim = jel.cimke == null || jel.cimke.isBlank()
                            ? ("Modem KD #" + jel.falNezetElemId) : jel.cimke.trim();
                    map.putIfAbsent(jel.falNezetElemId, new ElemCimke(jel.falNezetElemId, cim, jel.cimke, jel.iconRef));
                }
            }
            for (RajzElem e : rajz.Elemek) {
                if (e == null || e.Tipus != 4 || !e.Megjelenit || e.getId() <= 0) {
                    continue;
                }
                if (isModemKotodoboz(e.nev, e.Tipus_nev)) {
                    String cim = e.nev == null || e.nev.isBlank()
                            ? ("Modem KD #" + e.getId()) : e.nev.trim();
                    map.putIfAbsent(e.getId(), new ElemCimke(e.getId(), cim + " (alaprajz)", e.nev, e.Tipus_nev));
                }
            }
        }
        if (alap != null && alap.FoAblak != null && KezeloFelulet.ValtoAblak != null) {
            for (int i = 0; i < KezeloFelulet.ValtoAblak.getTabCount(); i++) {
                Component c = KezeloFelulet.ValtoAblak.getComponentAt(i);
                if (!(c instanceof Tervezo t) || !t.isFalNezetMod() || !(t.TervRajzLabel instanceof TervRajz fr)) {
                    continue;
                }
                for (RajzElem e : fr.Elemek) {
                    if (e == null || e.Tipus != 4 || !e.Megjelenit || e.getId() <= 0) {
                        continue;
                    }
                    if (isModemKotodoboz(e.nev, e.Tipus_nev)) {
                        String cim = e.nev == null || e.nev.isBlank()
                                ? ("Modem KD #" + e.getId()) : e.nev.trim();
                        map.putIfAbsent(e.getId(), new ElemCimke(e.getId(), cim, e.nev, e.Tipus_nev));
                    }
                }
            }
        }
        return new ArrayList<>(map.values());
    }

    static ElemCimke keresElemCimke(Tervezo alap, Tervezo falAblak, int falNezetElemId) {
        if (falAblak != null && falAblak.TervRajzLabel instanceof TervRajz fr) {
            RajzElem e = HelyisegMappa.keres(fr, falNezetElemId);
            if (e != null) {
                return new ElemCimke(e.getId(), e.nev, e.nev, e.Tipus_nev);
            }
        }
        if (alap != null && alap.TervRajzLabel instanceof TervRajz rajz) {
            for (FalSzinkronJelolo jel : rajz.falSzinkronJelolok) {
                if (jel != null && jel.falNezetElemId == falNezetElemId) {
                    return new ElemCimke(falNezetElemId, jel.cimke, jel.cimke, jel.iconRef);
                }
            }
        }
        if (alap != null && alap.FoAblak != null && KezeloFelulet.ValtoAblak != null) {
            for (int i = 0; i < KezeloFelulet.ValtoAblak.getTabCount(); i++) {
                Component c = KezeloFelulet.ValtoAblak.getComponentAt(i);
                if (!(c instanceof Tervezo t) || !(t.TervRajzLabel instanceof TervRajz fr)) {
                    continue;
                }
                RajzElem e = HelyisegMappa.keres(fr, falNezetElemId);
                if (e != null) {
                    return new ElemCimke(e.getId(), e.nev, e.nev, e.Tipus_nev);
                }
            }
        }
        return null;
    }

    private static String norm(String s) {
        if (s == null) {
            return "";
        }
        String t = s.toLowerCase(Locale.ROOT)
                .replace('á', 'a').replace('é', 'e').replace('í', 'i')
                .replace('ó', 'o').replace('ö', 'o').replace('ő', 'o')
                .replace('ú', 'u').replace('ü', 'u').replace('ű', 'u');
        return t.replace('_', ' ').replace('-', ' ');
    }

    static final class ElemCimke {
        final int id;
        final String cimke;
        final String nev;
        final String tipusNev;

        ElemCimke(int id, String cimke, String nev, String tipusNev) {
            this.id = id;
            this.cimke = cimke == null ? "" : cimke;
            this.nev = nev;
            this.tipusNev = tipusNev;
        }
    }
}
