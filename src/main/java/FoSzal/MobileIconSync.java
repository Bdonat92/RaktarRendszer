package FoSzal;

import java.io.File;
import java.io.FileInputStream;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.logging.Level;
import java.util.logging.Logger;

/**
 * Rajz ikonok feltöltése a publikus mobil API plan_icons tárolójába (Android rajznéző).
 * A szerver {@code X-Raktar-Sync-Key} fejlécet vár – alapértelmezés: API_TOKEN_SECRET.
 */
public final class MobileIconSync {

    private static final Logger logger = Logger.getLogger(MobileIconSync.class.getName());

    public static final String API_BASE_URL = "https://borotakft.hu/raktar-api";
    /** Egyezzen a deploy/raktar-api index.php API_TOKEN_SECRET (vagy API_ICON_SYNC_KEY) értékével. */
    public static final String SYNC_KEY = "borota-raktar-public-api-2026-05-12";

    private MobileIconSync() {
    }

    public static boolean uploadPng(File pngFile, String iconKey) {
        if (pngFile == null || !pngFile.isFile() || iconKey == null || iconKey.trim().isEmpty()) {
            return false;
        }
        String safe = sanitizeKey(iconKey);
        if (safe.isEmpty()) {
            return false;
        }
        HttpURLConnection conn = null;
        try {
            String encoded = URLEncoder.encode(safe + ".png", StandardCharsets.UTF_8.name());
            URL url = new URL(API_BASE_URL + "/api/mobile/icons/" + encoded);
            conn = (HttpURLConnection) url.openConnection();
            conn.setRequestMethod("POST");
            conn.setDoOutput(true);
            conn.setConnectTimeout(20_000);
            conn.setReadTimeout(60_000);
            conn.setRequestProperty("Content-Type", "image/png");
            conn.setRequestProperty("X-Raktar-Sync-Key", SYNC_KEY);
            try (OutputStream out = conn.getOutputStream();
                 FileInputStream in = new FileInputStream(pngFile)) {
                byte[] buf = new byte[8192];
                int n;
                while ((n = in.read(buf)) >= 0) {
                    out.write(buf, 0, n);
                }
            }
            int code = conn.getResponseCode();
            if (code >= 200 && code < 300) {
                logger.log(Level.INFO, "Mobil ikon feltöltve: {0}", safe);
                return true;
            }
            logger.log(Level.WARNING, "Mobil ikon feltöltés HTTP {0}: {1}", new Object[]{code, safe});
        } catch (Exception ex) {
            logger.log(Level.WARNING, "Mobil ikon feltöltés hiba: " + safe, ex);
        } finally {
            if (conn != null) {
                conn.disconnect();
            }
        }
        return false;
    }

    public static String sanitizeKey(String raw) {
        if (raw == null) {
            return "";
        }
        String s = raw.trim();
        if (s.regionMatches(true, 0, "file:", 0, 5)) {
            s = s.substring(5);
        }
        int slash = Math.max(s.lastIndexOf('/'), s.lastIndexOf('\\'));
        if (slash >= 0 && slash < s.length() - 1) {
            s = s.substring(slash + 1);
        }
        if (s.toLowerCase().endsWith(".png")) {
            s = s.substring(0, s.length() - 4);
        }
        return s.replaceAll("[^a-zA-Z0-9_\\-]", "");
    }

    /** Összes PNG a Villamos_icon mappából – induláskor vagy kézi szinkronhoz. */
    public static int syncFolder(File villamosIconDir) {
        if (villamosIconDir == null || !villamosIconDir.isDirectory()) {
            return 0;
        }
        int ok = 0;
        File[] files = villamosIconDir.listFiles((dir, name) -> name.toLowerCase().endsWith(".png"));
        if (files == null) {
            return 0;
        }
        for (File f : files) {
            String key = sanitizeKey(f.getName());
            if (!key.isEmpty() && uploadPng(f, key)) {
                ok++;
            }
        }
        return ok;
    }
}
