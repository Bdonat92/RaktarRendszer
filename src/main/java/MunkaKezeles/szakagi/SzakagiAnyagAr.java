package MunkaKezeles.szakagi;

import java.time.LocalDateTime;

/** Egy anyag nettó ára forrással. A kézi ár felülírja az interneteset. */
public class SzakagiAnyagAr {

    public int id;
    public int anyagId;
    public Double nettoEgysegar;
    public String penznem = "HUF";
    public String egyseg = "";
    public String forrasUrl = "";
    public LocalDateTime lekeresIdeje;
    public String beszallito = "";
    public String afaJelleg = "nettó";
    public boolean kezi;
    public boolean internetes;
    public String megjegyzes = "";
    public boolean aktiv = true;

    public boolean vanAr() {
        return nettoEgysegar != null && !Double.isNaN(nettoEgysegar) && !Double.isInfinite(nettoEgysegar)
                && nettoEgysegar > 0;
    }
}
