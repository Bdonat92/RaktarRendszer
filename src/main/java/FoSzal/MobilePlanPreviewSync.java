package FoSzal;

import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.util.logging.Level;
import java.util.logging.Logger;
import javax.imageio.ImageIO;

/** Rajz háttér előnézet (alap + ecset) feltöltése a mobil API-ra – Android pozícióillesztéshez. */
public final class MobilePlanPreviewSync {

    private static final Logger logger = Logger.getLogger(MobilePlanPreviewSync.class.getName());

    private MobilePlanPreviewSync() {
    }

    public static boolean uploadPlanPreview(BufferedImage image, String rajzId) {
        if (image == null || rajzId == null || rajzId.trim().isEmpty()) {
            return false;
        }
        String safeId = rajzId.trim().replaceAll("[^0-9]", "");
        if (safeId.isEmpty()) {
            return false;
        }
        HttpURLConnection conn = null;
        try {
            byte[] body;
            try (ByteArrayOutputStream baos = new ByteArrayOutputStream()) {
                if (!ImageIO.write(image, "png", baos)) {
                    return false;
                }
                body = baos.toByteArray();
            }
            if (body.length == 0 || body.length > 12_000_000) {
                return false;
            }
            URL url = new URL(MobileIconSync.API_BASE_URL + "/api/mobile/plans/" + safeId + "/preview.png");
            conn = (HttpURLConnection) url.openConnection();
            conn.setRequestMethod("POST");
            conn.setDoOutput(true);
            conn.setConnectTimeout(25_000);
            conn.setReadTimeout(90_000);
            conn.setRequestProperty("Content-Type", "image/png");
            conn.setRequestProperty("X-Raktar-Sync-Key", MobileIconSync.SYNC_KEY);
            try (OutputStream out = conn.getOutputStream()) {
                out.write(body);
            }
            int code = conn.getResponseCode();
            if (code >= 200 && code < 300) {
                logger.log(Level.INFO, "Mobil rajz előnézet feltöltve: rajz {0}", safeId);
                return true;
            }
            logger.log(Level.WARNING, "Mobil rajz előnézet HTTP {0}: rajz {1}", new Object[]{code, safeId});
        } catch (Exception ex) {
            logger.log(Level.WARNING, "Mobil rajz előnézet feltöltés hiba: rajz " + rajzId, ex);
        } finally {
            if (conn != null) {
                conn.disconnect();
            }
        }
        return false;
    }
}
