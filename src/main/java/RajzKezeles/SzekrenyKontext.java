package RajzKezeles;

/**
 * Villamos szekrény (lakáselosztó) nézet metaadatai (nem perzisztált – a {@code rajzok} sor tartja
 * az igazságot). A szekrény egy önálló {@code szemlelet_tipus = 'SZEKRENY'} rajz, amely egy
 * alaprajzi szekrény-ikonhoz kötődik.
 *
 * @param alaprajzRajzId  a szülő alaprajz {@code rajzok.id}
 * @param szekrenyElemId  az alaprajzon lerakott szekrény-ikon {@code rajzelem.id}
 * @param szekrenyRajzId  a szekrény-nézet {@code rajzok.id}
 * @param cim             megjelenítendő cím
 * @param sor             sorok száma (DIN-sínek)
 * @param modulPerSor     férőhely (modul / TE) soronként
 */
public record SzekrenyKontext(
        int alaprajzRajzId,
        int szekrenyElemId,
        int szekrenyRajzId,
        String cim,
        int sor,
        int modulPerSor
) {
}
