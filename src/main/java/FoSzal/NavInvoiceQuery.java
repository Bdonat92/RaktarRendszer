package FoSzal;

import java.util.logging.Logger;
import java.util.logging.Level;
import java.util.logging.FileHandler;
import java.util.logging.SimpleFormatter;
import java.io.IOException;

import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.cert.X509Certificate;
import java.time.Instant;
import java.util.Base64;
import javax.net.ssl.HttpsURLConnection;
import javax.net.ssl.SSLContext;
import javax.net.ssl.TrustManager;
import javax.net.ssl.X509TrustManager;


public class NavInvoiceQuery {
    private static final Logger logger = Logger.getLogger(NavInvoiceQuery.class.getName());
    static {
        try {
            FileHandler fh = new FileHandler("log/application.log", 5 * 1024 * 1024, 5, true);
            fh.setFormatter(new SimpleFormatter());
            logger.addHandler(fh);
        } catch (IOException e) {
            logger.log(Level.SEVERE, "Hiba történt a logger FileHandler inicializálása közben", e);
        }
    }



    public static void main(String[] args) throws Exception {
                // Kikapcsoljuk az SSL ellenőrzést (Tesztkörnyezetben)
        TrustManager[] trustAllCertificates = new TrustManager[]{
            new X509TrustManager() {
                public X509Certificate[] getAcceptedIssuers() {
                    return null;
                }

                public void checkClientTrusted(X509Certificate[] certs, String authType) {
                }

                public void checkServerTrusted(X509Certificate[] certs, String authType) {
                }
            }
        };

        SSLContext sc = SSLContext.getInstance("TLS");
        sc.init(null, trustAllCertificates, new java.security.SecureRandom());
        HttpsURLConnection.setDefaultSSLSocketFactory(sc.getSocketFactory());

        HttpsURLConnection.setDefaultHostnameVerifier((hostname, session) -> true);
        // Technikai felhasználó adatai
        String login = "aqmulf4vgf4slvw";
        String password = "Borota12!";
        String taxNumber = "25393837";

        // Aláírókulcs
        String signingKey = "b7-8e26-11d3df5e15644UWKI17KN7ZQ";

        // Időszak kezdete és vége
        String dateFrom = "2025-01-01T00:00:00Z";
        String dateTo = "2025-01-24T23:59:59Z";

        // Jelszó hash-elése (SHA-512)
        String passwordHash = hashSHA512(password);

        // RequestSignature és timestamp
        String timestamp = Instant.now().toString()
                .replace("-", "")
                .replace(":", "")
                .replace("T", "") 
                .substring(0, 14); // Csak YYYYMMDDhhmmss formátum
        String requestId = "REQUEST_" + Instant.now().toEpochMilli();
        String signatureBase = requestId + timestamp + signingKey;
        String requestSignature = hashSHA3_512(signatureBase).toUpperCase();

        // XML kérés
        String requestXml = """
            <?xml version="1.0" encoding="UTF-8"?>
            <QueryInvoiceDigestRequest xmlns:common="http://schemas.nav.gov.hu/NTCA/1.0/common" xmlns="http://schemas.nav.gov.hu/OSA/3.0/api">
                <common:header>
                    <common:requestId>%s</common:requestId>
                    <common:timestamp>%s</common:timestamp>
                    <common:requestVersion>3.0</common:requestVersion>
                    <common:headerVersion>1.0</common:headerVersion>
                </common:header>
                <common:user>
                    <common:login>%s</common:login>
                    <common:passwordHash cryptoType="SHA-512">%s</common:passwordHash>
                    <common:taxNumber>%s</common:taxNumber>
                    <common:requestSignature cryptoType="SHA3-512">%s</common:requestSignature>
                </common:user>
                <software>
                    <softwareId>123456789123456789</softwareId>
                    <softwareName>TestSoftware</softwareName>
                    <softwareOperation>LOCAL_SOFTWARE</softwareOperation>
                    <softwareMainVersion>1.0</softwareMainVersion>
                    <softwareDevName>Test Company</softwareDevName>
                    <softwareDevContact>info@testcompany.com</softwareDevContact>
                    <softwareDevCountryCode>HU</softwareDevCountryCode>
                    <softwareDevTaxNumber>12345678</softwareDevTaxNumber>
                </software>
                <page>1</page>
                <invoiceDirection>INBOUND</invoiceDirection>
                <invoiceQueryParams>
                    <mandatoryQueryParams>
                        <originalInvoiceNumber>05921263386905374149059212633869053741490592126355</originalInvoiceNumber>
                    </mandatoryQueryParams>
                </invoiceQueryParams>
            </QueryInvoiceDigestRequest>
        """.formatted(requestId, timestamp, login, passwordHash, taxNumber, requestSignature);

        // Naplózás
        logger.info("RequestId: " + requestId);
        logger.info("Timestamp: " + timestamp);
        logger.info("RequestSignature: " + requestSignature);
        logger.info("Request XML: ");
        logger.info(requestXml);

        // HTTP kérés küldése
        String apiUrl = "https://api-test.onlineszamla.nav.gov.hu/invoiceService/v3/queryInvoiceDigest";
        HttpURLConnection connection = (HttpURLConnection) new URL(apiUrl).openConnection();
        connection.setRequestMethod("POST");
        connection.setRequestProperty("Content-Type", "application/xml; charset=UTF-8");
        connection.setDoOutput(true);

        try (var outputStream = connection.getOutputStream()) {
            outputStream.write(requestXml.getBytes(StandardCharsets.UTF_8));
        }

        int responseCode = connection.getResponseCode();
        if (responseCode == 200) {
            try (var inputStream = connection.getInputStream()) {
                String response = new String(inputStream.readAllBytes(), StandardCharsets.UTF_8);
                logger.info("Válasz:");
                logger.info(response);
            }
        } else {
            System.err.println("Hiba: " + responseCode);
            try (var errorStream = connection.getErrorStream()) {
                String errorResponse = new String(errorStream.readAllBytes(), StandardCharsets.UTF_8);
                System.err.println("Hiba részletei: " + errorResponse);
            }
        }
    }

    private static String hashSHA512(String input) throws Exception {
        MessageDigest digest = MessageDigest.getInstance("SHA-512");
        byte[] hash = digest.digest(input.getBytes(StandardCharsets.UTF_8));
        return Base64.getEncoder().encodeToString(hash);
    }

    private static String hashSHA3_512(String input) throws Exception {
        MessageDigest digest = MessageDigest.getInstance("SHA3-512");
        byte[] hash = digest.digest(input.getBytes(StandardCharsets.UTF_8));
        return Base64.getEncoder().encodeToString(hash);
    }
}
