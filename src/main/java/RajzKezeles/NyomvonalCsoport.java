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

    public NyomvonalCsoport(String kulcs, String cimke, SzerelvenyOsztaly osztaly, int helyisegId, int aramkorId) {
        this.kulcs = kulcs;
        this.cimke = cimke;
        this.osztaly = osztaly;
        this.helyisegId = helyisegId;
        this.aramkorId = aramkorId;
    }

    public Color szin() {
        if (osztaly == SzerelvenyOsztaly.DUGALJ) {
            return new Color(230, 126, 34);
        }
        if (osztaly == SzerelvenyOsztaly.KAPCSOLÓ || osztaly == SzerelvenyOsztaly.LÁMPA) {
            return new Color(52, 152, 219);
        }
        return new Color(155, 89, 182);
    }

    @Override
    public String toString() {
        String extra = kihagy ? " [kihagyva]" : "";
        if (neLancolj) {
            extra += " [csillag]";
        }
        if (javasoltKotodoboz != null && hub == null) {
            extra += " [nincs kötődoboz]";
        }
        int n = csomopontok.size();
        return cimke + " (" + n + " db)" + extra;
    }
}
