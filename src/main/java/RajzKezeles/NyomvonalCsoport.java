package RajzKezeles;

import java.awt.Color;
import java.util.ArrayList;
import java.util.List;

public final class NyomvonalCsoport {
    public final String kulcs;
    public String cimke;
    public final SzerelvenyOsztaly osztaly;
    public final int helyisegId;
    public final int aramkorId;
    public final List<NyomvonalCsomopont> csomopontok = new ArrayList<>();
    public NyomvonalCsomopont hub;
    public Tervezo.TobbEszkozNyomvonalNode kabelFa;
    public final List<NyomvonalEl> elek = new ArrayList<>();
    public boolean kihagy;
    public boolean neLancolj;
    public boolean keziTopologia;
    public String javasoltKotodoboz;
    /** Régi tápútvonal — az új rendszerben alapból NINCS (nem tervezünk tápokat). */
    public NyomvonalTapMod tapMod = NyomvonalTapMod.NINCS;
    public NyomvonalCsomopont tapEszkoz;
    public String tapCsoportKulcs;
    public Tervezo.TobbEszkozNyomvonalNode tapKabelFa;
    /** Routing szabálycsoport kulcs (dugalj / vilagitas / saját). */
    public String szabalyCsoportKulcs;

    public NyomvonalCsoport(String kulcs, String cimke, SzerelvenyOsztaly osztaly, int helyisegId, int aramkorId) {
        this.kulcs = kulcs;
        this.cimke = cimke;
        this.osztaly = osztaly;
        this.helyisegId = helyisegId;
        this.aramkorId = aramkorId;
    }

    public Color szin() {
        return NyomvonalSzinService.szinKulcsbol(kulcs, aramkorId, osztaly);
    }

    @Override
    public String toString() {
        String extra = kihagy ? " [kihagyva]" : "";
        if (neLancolj) {
            extra += " [csillag]";
        }
        if (hub == null) {
            extra += " [nincs hub]";
        }
        String kab = kabelOsszegzes();
        if (!kab.isBlank()) {
            extra += " · " + kab;
        }
        return cimke + " (" + csomopontok.size() + " db)" + extra;
    }

    public String kabelOsszegzes() {
        if (kabelFa == null || kabelFa.nev == null || kabelFa.nev.isBlank()) {
            return "";
        }
        int n = 1 + (kabelFa.gyerekek == null ? 0 : kabelFa.gyerekek.size());
        if (n <= 1) {
            return kabelFa.nev;
        }
        return n + " kábel: " + kabelFa.nev
                + (kabelFa.gyerekek.isEmpty() ? "" : " +" + kabelFa.gyerekek.size());
    }

    public String tapLeiras() {
        return "Táp: nem része a tervezőnek (helyiségrajznál készül)";
    }
}
