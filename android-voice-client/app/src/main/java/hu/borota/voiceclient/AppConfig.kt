package hu.borota.voiceclient

object AppConfig {
    const val PUBLIC_API_BASE_URL = "https://borotakft.hu/raktar-api"

    /**
     * Ha a felhasználó a Drive SAF fában a „Borota KFT” mappát választotta gyökérnek,
     * a szerver által küldött teljes útvonal elejéről levágjuk ezt a szegmenst.
     * Egyezzen a `deploy/raktar-api/index.php` `API_DRIVE_LOGICAL_PREFIX` értékével.
     */
    const val DRIVE_SAF_STRIP_PREFIX = "Borota KFT"
}
