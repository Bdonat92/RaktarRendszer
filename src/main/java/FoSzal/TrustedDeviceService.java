package FoSzal;

import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.Properties;

public final class TrustedDeviceService {
    private static final String FILE_NAME = "trusted_device.vallalat";

    private TrustedDeviceService() {}

    public static boolean isTrustedDevice(KezeloFelulet foAblak) {
        File f = getStoreFile();
        if (!f.exists()) {
            return false;
        }
        Properties p = new Properties();
        try (FileInputStream in = new FileInputStream(f)) {
            p.load(in);
            String trusted = p.getProperty("trusted", "false");
            String deviceId = p.getProperty("deviceId", "");
            String userName = p.getProperty("userName", "");
            if (!"true".equalsIgnoreCase(trusted)) {
                return false;
            }
            if (!getCurrentDeviceId().equals(deviceId) || userName.isEmpty()) {
                return false;
            }
            return foAblak.mysql.LekerSzam("alkalmazottak", "WHERE nev='" + userName + "'") > 0;
        } catch (IOException ex) {
            return false;
        }
    }

    public static String getTrustedUserName() {
        File f = getStoreFile();
        if (!f.exists()) {
            return "";
        }
        Properties p = new Properties();
        try (FileInputStream in = new FileInputStream(f)) {
            p.load(in);
            return p.getProperty("userName", "");
        } catch (IOException ex) {
            return "";
        }
    }

    public static void saveTrustedDevice(String userName) {
        if (userName == null || userName.isEmpty()) {
            return;
        }
        File f = getStoreFile();
        File parent = f.getParentFile();
        if (parent != null && !parent.exists()) {
            parent.mkdirs();
        }
        Properties p = new Properties();
        p.setProperty("trusted", "true");
        p.setProperty("userName", userName);
        p.setProperty("deviceId", getCurrentDeviceId());
        try (FileOutputStream out = new FileOutputStream(f)) {
            p.store(out, "Borota trusted device");
        } catch (IOException ignored) {
        }
    }

    private static File getStoreFile() {
        String base = System.getProperty("user.home") + "\\Local Settings\\Application Data\\Vallalat";
        return new File(base, FILE_NAME);
    }

    private static String getCurrentDeviceId() {
        String machine = System.getenv("COMPUTERNAME");
        if (machine == null) {
            machine = "";
        }
        String raw = machine + "|" + System.getProperty("user.name", "");
        return sha256(raw);
    }

    private static String sha256(String text) {
        try {
            MessageDigest md = MessageDigest.getInstance("SHA-256");
            byte[] digest = md.digest(text.getBytes(StandardCharsets.UTF_8));
            StringBuilder sb = new StringBuilder();
            for (byte b : digest) {
                sb.append(String.format("%02x", b));
            }
            return sb.toString();
        } catch (NoSuchAlgorithmException e) {
            return text;
        }
    }
}
