package FoSzal;

import java.io.File;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.logging.Level;
import java.util.logging.Logger;

public final class RuntimeSupport {
    private RuntimeSupport() {
    }

    public static String javaExecutablePath() {
        String executable = System.getProperty("os.name", "").toLowerCase(Locale.ROOT).contains("win")
                ? "java.exe"
                : "java";
        return new File(new File(System.getProperty("java.home"), "bin"), executable).getAbsolutePath();
    }

    public static boolean isUpgradeRequired(String currentVersion, String minimumVersion) {
        return compareVersions(minimumVersion, currentVersion) > 0;
    }

    public static int compareVersions(String left, String right) {
        List<String> leftTokens = versionTokens(left);
        List<String> rightTokens = versionTokens(right);
        int max = Math.max(leftTokens.size(), rightTokens.size());
        for (int i = 0; i < max; i++) {
            String leftToken = i < leftTokens.size() ? leftTokens.get(i) : "0";
            String rightToken = i < rightTokens.size() ? rightTokens.get(i) : "0";
            boolean leftNumeric = leftToken.chars().allMatch(Character::isDigit);
            boolean rightNumeric = rightToken.chars().allMatch(Character::isDigit);
            int comparison;
            if (leftNumeric && rightNumeric) {
                comparison = compareNumeric(leftToken, rightToken);
            } else {
                comparison = leftToken.compareToIgnoreCase(rightToken);
            }
            if (comparison != 0) {
                return comparison;
            }
        }
        return 0;
    }

    public static boolean startUpdaterAndWaitForHealthyStart(String jarName, Logger logger) {
        File updaterJar = new File(jarName).getAbsoluteFile();
        if (!updaterJar.isFile()) {
            logger.log(Level.WARNING, "A frissito jar nem talalhato: {0}", updaterJar.getAbsolutePath());
            return false;
        }

        try {
            ProcessBuilder pb = new ProcessBuilder(javaExecutablePath(), "-jar", updaterJar.getName());
            File parent = updaterJar.getParentFile();
            if (parent != null) {
                pb.directory(parent);
            }
            pb.inheritIO();
            Process process = pb.start();
            Thread.sleep(1000L);
            return process.isAlive();
        } catch (InterruptedException ex) {
            Thread.currentThread().interrupt();
            logger.log(Level.WARNING, "A frissito inditasa megszakadt.", ex);
            return false;
        } catch (IOException ex) {
            logger.log(Level.WARNING, "Nem sikerult elinditani a frissitot: " + updaterJar.getAbsolutePath(), ex);
            return false;
        }
    }

    private static int compareNumeric(String left, String right) {
        String normalizedLeft = trimLeadingZeros(left);
        String normalizedRight = trimLeadingZeros(right);
        if (normalizedLeft.length() != normalizedRight.length()) {
            return Integer.compare(normalizedLeft.length(), normalizedRight.length());
        }
        return normalizedLeft.compareTo(normalizedRight);
    }

    private static String trimLeadingZeros(String value) {
        String normalized = value == null ? "" : value.replaceFirst("^0+(?!$)", "");
        return normalized.isEmpty() ? "0" : normalized;
    }

    private static List<String> versionTokens(String version) {
        List<String> tokens = new ArrayList<>();
        if (version == null || version.trim().isEmpty()) {
            tokens.add("0");
            return tokens;
        }
        StringBuilder current = new StringBuilder();
        CharacterType currentType = null;
        for (char ch : version.trim().toCharArray()) {
            if (!Character.isLetterOrDigit(ch)) {
                flushToken(tokens, current);
                currentType = null;
                continue;
            }
            CharacterType nextType = Character.isDigit(ch) ? CharacterType.DIGIT : CharacterType.LETTER;
            if (currentType != null && currentType != nextType) {
                flushToken(tokens, current);
            }
            current.append(ch);
            currentType = nextType;
        }
        flushToken(tokens, current);
        if (tokens.isEmpty()) {
            tokens.add("0");
        }
        return tokens;
    }

    private static void flushToken(List<String> tokens, StringBuilder current) {
        if (current.length() == 0) {
            return;
        }
        tokens.add(current.toString());
        current.setLength(0);
    }

    private enum CharacterType {
        DIGIT,
        LETTER
    }
}
