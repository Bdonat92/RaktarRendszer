package FoSzal;

import java.util.logging.Logger;
import java.util.logging.Level;
import java.util.logging.FileHandler;
import java.util.logging.SimpleFormatter;
import java.io.IOException;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Dimension;
import org.apache.hc.client5.http.classic.methods.HttpPost;
import org.apache.hc.client5.http.impl.classic.CloseableHttpClient;
import org.apache.hc.client5.http.impl.classic.CloseableHttpResponse;
import org.apache.hc.core5.http.io.entity.StringEntity;
import org.apache.hc.client5.http.impl.classic.HttpClients;
import org.apache.hc.core5.http.ContentType;
import org.w3c.dom.*;
import org.xml.sax.InputSource;
import javax.xml.parsers.DocumentBuilder;
import javax.xml.parsers.DocumentBuilderFactory;
import javax.xml.transform.Transformer;
import javax.xml.transform.TransformerFactory;
import javax.xml.transform.dom.DOMSource;
import javax.xml.transform.stream.StreamResult;
import java.io.StringReader;
import java.io.StringWriter;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.time.ZoneOffset;
import java.time.ZonedDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Base64;
import java.util.List;
import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.SwingUtilities;
import javax.swing.border.TitledBorder;
import javax.swing.table.DefaultTableModel;

public class NavInvoiceFetcher {
    private static final Logger logger = Logger.getLogger(NavInvoiceFetcher.class.getName());
    static {
        try {
            FileHandler fh = new FileHandler("log/application.log", 5 * 1024 * 1024, 5, true);
            fh.setFormatter(new SimpleFormatter());
            logger.addHandler(fh);
        } catch (IOException e) {
            logger.log(Level.SEVERE, "Hiba történt a logger FileHandler inicializálása közben", e);
        }
    }



    private static final String BASE_URL = "https://api.onlineszamla.nav.gov.hu/invoiceService/v3";
    private static final String LOGIN = "aqmulf4vgf4slvw";
    private static String PASSWORD_HASH = null;
    private static final String TAX_NUMBER = "25393837";
    private static final String API_URL = "https://api.onlineszamla.nav.gov.hu/invoiceService/v3/tokenExchange";
    private static final String SIGNING_KEY = "b7-8e26-11d3df5e15644UWKI17KN7ZQ";

    public static void main(String[] args) {
        try {
            PASSWORD_HASH = getSHA512Hash("Borota12!");
            logger.info("Jelszó hash (SHA-512): " + PASSWORD_HASH);

            // API token lekérése
            String token = getApiToken();
            logger.info("API Token: " + token);

            // Számlalistázás – például 2025-02-01 és 2025-02-21 között
            List<Invoice> invoices = getInvoices(token, "2025-02-11", "2025-02-21");

            // Minden számlához lekérjük a részletes tételadatokat
            List<List<InvoiceLine>> invoiceDetails = new ArrayList<>();
            for (Invoice inv : invoices) {
                List<InvoiceLine> details = getInvoiceData(token, inv.getInvoiceNumber());
                invoiceDetails.add(details);
            }

            // Master-detail nézet megjelenítése Swing segítségével
            SwingUtilities.invokeLater(() -> {
                InvoiceMasterDetailFrame frame = new InvoiceMasterDetailFrame(invoices, invoiceDetails);
                frame.setVisible(true);
            });
        } catch (Exception e) {
            logger.log(Level.SEVERE, "Hiba történt", e);
        }
    }



    private static String getSHA512Hash(String password) throws Exception {
        MessageDigest digest = MessageDigest.getInstance("SHA-512");
        byte[] encodedHash = digest.digest(password.getBytes(StandardCharsets.UTF_8));
        StringBuilder hexString = new StringBuilder();
        for (byte b : encodedHash) {
            String hex = Integer.toHexString(0xff & b).toUpperCase();
            if (hex.length() == 1) hexString.append('0');
            hexString.append(hex);
        }
        return hexString.toString();
    }

    // API Token lekérése XML alapon
    public static String getApiToken() throws Exception {
        CloseableHttpClient client = HttpClients.createDefault();
        HttpPost httpPost = new HttpPost(API_URL);
        String xmlBody = generateTokenExchangeXml();
        StringEntity entity = new StringEntity(xmlBody, ContentType.APPLICATION_XML);
        httpPost.setEntity(entity);
        httpPost.setHeader("Content-Type", "application/xml");
        httpPost.setHeader("Accept", "application/xml");

        try (CloseableHttpResponse response = client.execute(httpPost)) {
            String responseString = new String(response.getEntity().getContent().readAllBytes(), StandardCharsets.UTF_8);
            logger.info("NAV API válasz: " + responseString);
            return parseTokenFromXml(responseString);
        }
    }

    private static String generateTokenExchangeXml() throws Exception {
        DocumentBuilderFactory factory = DocumentBuilderFactory.newInstance();
        factory.setNamespaceAware(true);
        DocumentBuilder builder = factory.newDocumentBuilder();
        Document doc = builder.newDocument();

        Element root = doc.createElementNS("http://schemas.nav.gov.hu/OSA/3.0/api", "TokenExchangeRequest");
        doc.appendChild(root);

        Element header = doc.createElementNS("http://schemas.nav.gov.hu/NTCA/1.0/common", "header");
        root.appendChild(header);
        Element requestId = doc.createElement("requestId");
        String reqId = "TOKENREQ_" + System.currentTimeMillis();
        requestId.setTextContent(reqId);
        header.appendChild(requestId);
        Element timestamp = doc.createElement("timestamp");
        String ts = getCurrentTimestamp();
        timestamp.setTextContent(ts);
        header.appendChild(timestamp);
        Element requestVersion = doc.createElement("requestVersion");
        requestVersion.setTextContent("3.0");
        header.appendChild(requestVersion);

        Element user = doc.createElementNS("http://schemas.nav.gov.hu/NTCA/1.0/common", "user");
        root.appendChild(user);
        Element login = doc.createElement("login");
        login.setTextContent(LOGIN);
        user.appendChild(login);
        Element passwordHash = doc.createElement("passwordHash");
        passwordHash.setAttribute("cryptoType", "SHA-512");
        passwordHash.setTextContent(PASSWORD_HASH);
        user.appendChild(passwordHash);
        Element taxNumber = doc.createElement("taxNumber");
        taxNumber.setTextContent(TAX_NUMBER);
        user.appendChild(taxNumber);
        Element requestSignature = doc.createElement("requestSignature");
        requestSignature.setAttribute("cryptoType", "SHA3-512");
        String signature = generateRequestSignature(reqId, ts, SIGNING_KEY);
        requestSignature.setTextContent(signature);
        user.appendChild(requestSignature);

        Element software = doc.createElementNS("http://schemas.nav.gov.hu/OSA/3.0/api", "software");
        root.appendChild(software);
        Element softwareId = doc.createElement("softwareId");
        softwareId.setTextContent("HU2539383700012345");
        software.appendChild(softwareId);
        Element softwareName = doc.createElement("softwareName");
        softwareName.setTextContent("RaktarRendszerMaven");
        software.appendChild(softwareName);
        Element softwareOperation = doc.createElement("softwareOperation");
        softwareOperation.setTextContent("ONLINE_SERVICE");
        software.appendChild(softwareOperation);
        Element softwareMainVersion = doc.createElement("softwareMainVersion");
        softwareMainVersion.setTextContent("1.0");
        software.appendChild(softwareMainVersion);
        Element softwareDevName = doc.createElement("softwareDevName");
        softwareDevName.setTextContent("Vallalat menedzsment");
        software.appendChild(softwareDevName);
        Element softwareDevContact = doc.createElement("softwareDevContact");
        softwareDevContact.setTextContent("borotadonat@gmail.com");
        software.appendChild(softwareDevContact);

        TransformerFactory transformerFactory = TransformerFactory.newInstance();
        Transformer transformer = transformerFactory.newTransformer();
        StringWriter writer = new StringWriter();
        transformer.transform(new DOMSource(doc), new StreamResult(writer));
        return writer.toString();
    }

    private static String getCurrentTimestamp() {
        return ZonedDateTime.now(ZoneOffset.UTC)
                .format(DateTimeFormatter.ofPattern("yyyy-MM-dd'T'HH:mm:ss'Z'"));
    }

    private static String parseTokenFromXml(String xmlResponse) throws Exception {
        DocumentBuilderFactory factory = DocumentBuilderFactory.newInstance();
        factory.setNamespaceAware(true);
        DocumentBuilder builder = factory.newDocumentBuilder();
        Document doc = builder.parse(new InputSource(new StringReader(xmlResponse)));
        NodeList tokenNodes = doc.getElementsByTagNameNS("http://schemas.nav.gov.hu/OSA/3.0/api", "encodedExchangeToken");
        if (tokenNodes.getLength() > 0) {
            return tokenNodes.item(0).getTextContent();
        } else {
            throw new RuntimeException("NAV API nem adott vissza tokent! Válasz: " + xmlResponse);
        }
    }
// Szimulált metódus, amely az adott számlaszámhoz tartozó terméktételeket adja vissza
private static List<InvoiceLine> getInvoiceDetails(String token, String invoiceNumber) {
    // Itt valós API hívással kérnéd le a számla teljes tartalmát (XML vagy JSON), majd parszolnád azt.
    // Példaként visszaadunk néhány szimulált adatot.
    List<InvoiceLine> lines = new ArrayList<>();
    if (invoiceNumber.equals("SZ2025/002195")) {
        lines.add(new InvoiceLine(1, "P001", "Termék A", 2, 1500, 3000));
        lines.add(new InvoiceLine(2, "P002", "Termék B", 1, 2406, 2406));
    } else if (invoiceNumber.equals("0225/00014K")) {
        lines.add(new InvoiceLine(1, "P003", "Termék C", 3, 300, 900));
        lines.add(new InvoiceLine(2, "P004", "Termék D", 5, 200, 1000));
    }
    // További számlák esetén a megfelelő adatokat add vissza.
    return lines;
}

    // Lekéri a számlalista XML válaszból Invoice objektumok listáját
    public static List<Invoice> getInvoices(String token, String dateFrom, String dateTo) throws Exception {
        String url = BASE_URL + "/queryInvoiceDigest";
        CloseableHttpClient client = HttpClients.createDefault();
        HttpPost httpPost = new HttpPost(url);
        String xmlBody = generateQueryInvoiceDigestXml(token, dateFrom, dateTo);
        StringEntity entity = new StringEntity(xmlBody, ContentType.APPLICATION_XML);
        httpPost.setEntity(entity);
        httpPost.setHeader("Content-Type", "application/xml");
        httpPost.setHeader("Accept", "application/xml");

        List<Invoice> invoices = new ArrayList<>();
        try (CloseableHttpResponse response = client.execute(httpPost)) {
            String responseString = new String(response.getEntity().getContent().readAllBytes(), StandardCharsets.UTF_8);
            logger.info("QueryInvoiceDigest API válasz: " + responseString);
            invoices = parseInvoicesFromXml(responseString);
        }
        return invoices;
    }
    
private static String generateQueryInvoiceDataXml(String token, String invoiceNumber) throws Exception {
    DocumentBuilderFactory factory = DocumentBuilderFactory.newInstance();
    factory.setNamespaceAware(true);
    DocumentBuilder builder = factory.newDocumentBuilder();
    Document doc = builder.newDocument();
    
    // Root elem: QueryInvoiceDataRequest (OSA namespace)
    Element root = doc.createElementNS("http://schemas.nav.gov.hu/OSA/3.0/api", "QueryInvoiceDataRequest");
    doc.appendChild(root);
    
    // Header elem (NTCA namespace)
    Element header = doc.createElementNS("http://schemas.nav.gov.hu/NTCA/1.0/common", "header");
    root.appendChild(header);
    Element requestId = doc.createElement("requestId");
    String reqId = "QUERYDATA_" + System.currentTimeMillis();
    requestId.setTextContent(reqId);
    header.appendChild(requestId);
    Element timestamp = doc.createElement("timestamp");
    String ts = getCurrentTimestamp();
    timestamp.setTextContent(ts);
    header.appendChild(timestamp);
    Element requestVersion = doc.createElement("requestVersion");
    requestVersion.setTextContent("3.0");
    header.appendChild(requestVersion);
    
    // User elem (NTCA namespace)
    Element user = doc.createElementNS("http://schemas.nav.gov.hu/NTCA/1.0/common", "user");
    root.appendChild(user);
    Element login = doc.createElement("login");
    login.setTextContent(LOGIN);
    user.appendChild(login);
    Element passwordHash = doc.createElement("passwordHash");
    passwordHash.setAttribute("cryptoType", "SHA-512");
    passwordHash.setTextContent(PASSWORD_HASH);
    user.appendChild(passwordHash);
    Element taxNumber = doc.createElement("taxNumber");
    taxNumber.setTextContent(TAX_NUMBER);
    user.appendChild(taxNumber);
    Element requestSignature = doc.createElement("requestSignature");
    requestSignature.setAttribute("cryptoType", "SHA3-512");
    String signature = generateRequestSignature(reqId, ts, SIGNING_KEY);
    requestSignature.setTextContent(signature);
    user.appendChild(requestSignature);
    
    // Software elem (OSA namespace)
    Element software = doc.createElementNS("http://schemas.nav.gov.hu/OSA/3.0/api", "software");
    root.appendChild(software);
    Element softwareId = doc.createElement("softwareId");
    softwareId.setTextContent("HU2539383700012345");
    software.appendChild(softwareId);
    Element softwareName = doc.createElement("softwareName");
    softwareName.setTextContent("RaktarRendszerMaven");
    software.appendChild(softwareName);
    Element softwareOperation = doc.createElement("softwareOperation");
    softwareOperation.setTextContent("ONLINE_SERVICE");
    software.appendChild(softwareOperation);
    Element softwareMainVersion = doc.createElement("softwareMainVersion");
    softwareMainVersion.setTextContent("1.0");
    software.appendChild(softwareMainVersion);
    Element softwareDevName = doc.createElement("softwareDevName");
    softwareDevName.setTextContent("Sajat Fejleszto");
    software.appendChild(softwareDevName);
    Element softwareDevContact = doc.createElement("softwareDevContact");
    softwareDevContact.setTextContent("dev@example.com");
    software.appendChild(softwareDevContact);
    
    // Az előző verzióban külön invoiceReference, invoiceDirection és token elemeket adtunk hozzá,
    // de a séma szerint itt csak egy invoiceNumberQuery elem szükséges.
    Element invoiceNumberQuery = doc.createElementNS("http://schemas.nav.gov.hu/OSA/3.0/api", "invoiceNumberQuery");
    root.appendChild(invoiceNumberQuery);
    
    // invoiceNumber elem a invoiceNumberQuery belsejében
    Element invoiceNumberElem = doc.createElement("invoiceNumber");
    invoiceNumberElem.setTextContent(invoiceNumber);
    invoiceNumberQuery.appendChild(invoiceNumberElem);
    
    // invoiceDirection elem a invoiceNumberQuery belsejében
    Element invoiceDirectionElem = doc.createElement("invoiceDirection");
    invoiceDirectionElem.setTextContent("INBOUND");
    invoiceNumberQuery.appendChild(invoiceDirectionElem);
    
    TransformerFactory transformerFactory = TransformerFactory.newInstance();
    Transformer transformer = transformerFactory.newTransformer();
    StringWriter writer = new StringWriter();
    transformer.transform(new DOMSource(doc), new StreamResult(writer));
    return writer.toString();
}




    private static String generateQueryInvoiceDigestXml(String token, String dateFrom, String dateTo) throws Exception {
        DocumentBuilderFactory factory = DocumentBuilderFactory.newInstance();
        factory.setNamespaceAware(true);
        DocumentBuilder builder = factory.newDocumentBuilder();
        Document doc = builder.newDocument();

        // Root: QueryInvoiceDigestRequest (OSA namespace)
        Element root = doc.createElementNS("http://schemas.nav.gov.hu/OSA/3.0/api", "QueryInvoiceDigestRequest");
        doc.appendChild(root);

        // Header (NTCA namespace)
        Element header = doc.createElementNS("http://schemas.nav.gov.hu/NTCA/1.0/common", "header");
        root.appendChild(header);
        Element requestId = doc.createElement("requestId");
        String reqId = "QUERYDIGEST_" + System.currentTimeMillis();
        requestId.setTextContent(reqId);
        header.appendChild(requestId);
        Element timestamp = doc.createElement("timestamp");
        String ts = getCurrentTimestamp();
        timestamp.setTextContent(ts);
        header.appendChild(timestamp);
        Element requestVersion = doc.createElement("requestVersion");
        requestVersion.setTextContent("3.0");
        header.appendChild(requestVersion);

        // User (NTCA namespace)
        Element user = doc.createElementNS("http://schemas.nav.gov.hu/NTCA/1.0/common", "user");
        root.appendChild(user);
        Element login = doc.createElement("login");
        login.setTextContent(LOGIN);
        user.appendChild(login);
        Element passwordHash = doc.createElement("passwordHash");
        passwordHash.setAttribute("cryptoType", "SHA-512");
        passwordHash.setTextContent(PASSWORD_HASH);
        user.appendChild(passwordHash);
        Element taxNumber = doc.createElement("taxNumber");
        taxNumber.setTextContent(TAX_NUMBER);
        user.appendChild(taxNumber);
        Element requestSignature = doc.createElement("requestSignature");
        requestSignature.setAttribute("cryptoType", "SHA3-512");
        String signature = generateRequestSignature(reqId, ts, SIGNING_KEY);
        requestSignature.setTextContent(signature);
        user.appendChild(requestSignature);

        // Software (OSA namespace)
        Element software = doc.createElementNS("http://schemas.nav.gov.hu/OSA/3.0/api", "software");
        root.appendChild(software);
        Element softwareId = doc.createElement("softwareId");
        softwareId.setTextContent("HU2539383700012345");
        software.appendChild(softwareId);
        Element softwareName = doc.createElement("softwareName");
        softwareName.setTextContent("RaktarRendszerMaven");
        software.appendChild(softwareName);
        Element softwareOperation = doc.createElement("softwareOperation");
        softwareOperation.setTextContent("ONLINE_SERVICE");
        software.appendChild(softwareOperation);
        Element softwareMainVersion = doc.createElement("softwareMainVersion");
        softwareMainVersion.setTextContent("1.0");
        software.appendChild(softwareMainVersion);
        Element softwareDevName = doc.createElement("softwareDevName");
        softwareDevName.setTextContent("Sajat Fejleszto");
        software.appendChild(softwareDevName);
        Element softwareDevContact = doc.createElement("softwareDevContact");
        softwareDevContact.setTextContent("dev@example.com");
        software.appendChild(softwareDevContact);

        // Page (OSA namespace)
        Element page = doc.createElementNS("http://schemas.nav.gov.hu/OSA/3.0/api", "page");
        page.setTextContent("1");
        root.appendChild(page);

        // InvoiceDirection (OSA namespace)
        Element invoiceDirection = doc.createElementNS("http://schemas.nav.gov.hu/OSA/3.0/api", "invoiceDirection");
        invoiceDirection.setTextContent("INBOUND");
        root.appendChild(invoiceDirection);

        // InvoiceQueryParams (OSA namespace)
        Element invoiceQueryParams = doc.createElementNS("http://schemas.nav.gov.hu/OSA/3.0/api", "invoiceQueryParams");
        root.appendChild(invoiceQueryParams);
        
        // MandatoryQueryParams (OSA namespace, de nem használt namespace az elemekhez, mert a séma úgy határozza meg)
        Element mandatoryQueryParams = doc.createElement("mandatoryQueryParams");
        invoiceQueryParams.appendChild(mandatoryQueryParams);
        
        // InvoiceIssueDate paraméterek
        Element invoiceIssueDate = doc.createElement("invoiceIssueDate");
        mandatoryQueryParams.appendChild(invoiceIssueDate);
        Element dateFromElem = doc.createElement("dateFrom");
        dateFromElem.setTextContent(dateFrom);
        invoiceIssueDate.appendChild(dateFromElem);
        Element dateToElem = doc.createElement("dateTo");
        dateToElem.setTextContent(dateTo);
        invoiceIssueDate.appendChild(dateToElem);

        TransformerFactory transformerFactory = TransformerFactory.newInstance();
        Transformer transformer = transformerFactory.newTransformer();
        StringWriter writer = new StringWriter();
        transformer.transform(new DOMSource(doc), new StreamResult(writer));
        return writer.toString();
    }

    // ParseInvoiceDigestResponse XML-ből Invoice objektumok listájának kinyerése
    private static List<Invoice> parseInvoicesFromXml(String xmlResponse) throws Exception {
        List<Invoice> invoices = new ArrayList<>();
        DocumentBuilderFactory factory = DocumentBuilderFactory.newInstance();
        factory.setNamespaceAware(true);
        DocumentBuilder builder = factory.newDocumentBuilder();
        Document doc = builder.parse(new InputSource(new StringReader(xmlResponse)));
        
        // A QueryInvoiceDigestResponse-ben a <invoiceDigest> elemek a OSA namespace alatt vannak
        NodeList digestNodes = doc.getElementsByTagNameNS("http://schemas.nav.gov.hu/OSA/3.0/api", "invoiceDigest");
        for (int i = 0; i < digestNodes.getLength(); i++) {
            Element digestElem = (Element) digestNodes.item(i);
            
            String invoiceNumber = getElementText(digestElem, "invoiceNumber");
            String invoiceOperation = getElementText(digestElem, "invoiceOperation");
            String invoiceCategory = getElementText(digestElem, "invoiceCategory");
            String invoiceIssueDate = getElementText(digestElem, "invoiceIssueDate");
            String supplierTaxNumber = getElementText(digestElem, "supplierTaxNumber");
            String supplierName = getElementText(digestElem, "supplierName");
            String customerTaxNumber = getElementText(digestElem, "customerTaxNumber");
            String customerName = getElementText(digestElem, "customerName");
            String paymentMethod = getElementText(digestElem, "paymentMethod");
            // Az összeg mezőket számként dolgozzuk fel (vagy ha üres, akkor 0)
            double invoiceNetAmount = parseDouble(getElementText(digestElem, "invoiceNetAmount"));
            double invoiceVatAmount = parseDouble(getElementText(digestElem, "invoiceVatAmount"));
            String transactionId = getElementText(digestElem, "transactionId");
            
            Invoice inv = new Invoice(invoiceNumber, invoiceOperation, invoiceCategory, invoiceIssueDate,
                                      supplierTaxNumber, supplierName, customerTaxNumber, customerName,
                                      paymentMethod, invoiceNetAmount, invoiceVatAmount, transactionId);
            invoices.add(inv);
        }
        return invoices;
    }
    
    // Segédmetódus az adott elem szövegének kinyerésére (először megpróbálja a NTCA, majd az OSA namespace-et)
    private static String getElementText(Element parent, String tagName) {
        // Próbáljuk először NTCA namespace-ben
        NodeList nodes = parent.getElementsByTagNameNS("http://schemas.nav.gov.hu/NTCA/1.0/common", tagName);
        if (nodes.getLength() == 0) {
            // Ha nem találjuk, akkor OSA namespace-ben
            nodes = parent.getElementsByTagNameNS("http://schemas.nav.gov.hu/OSA/3.0/api", tagName);
        }
        if (nodes.getLength() > 0) {
            return nodes.item(0).getTextContent();
        }
        return "";
    }
    
    private static double parseDouble(String text) {
        try {
            return Funkciok.SzovegDoublera(text);
        } catch (Exception e) {
            return 0.0;
        }
    }
    
    // Teljes számlaadatok lekérése (például itt JSON kérés maradt, de ezt is XML-ben kell megoldani a NAV séma szerint)
    // Itt most csak egy példát mutatok, mert a táblázat feltöltése az invoiceDigestből származó adatokkal történik.
    /*private static List<InvoiceLine> getInvoiceData(String token, String invoiceNumber) throws Exception {
    String url = BASE_URL + "/queryInvoiceData";
    CloseableHttpClient client = HttpClients.createDefault();
    HttpPost httpPost = new HttpPost(url);
    
    // Generáljuk a QueryInvoiceData XML kérését
    String xmlBody = generateQueryInvoiceDataXml(token, invoiceNumber);
    StringEntity entity = new StringEntity(xmlBody, ContentType.APPLICATION_XML);
    httpPost.setEntity(entity);
    httpPost.setHeader("Content-Type", "application/xml");
    httpPost.setHeader("Accept", "application/xml");
    
    List<InvoiceLine> lines = new ArrayList<>();
    try (CloseableHttpResponse response = client.execute(httpPost)) {
        String responseString = new String(response.getEntity().getContent().readAllBytes(), StandardCharsets.UTF_8);
        logger.info("QueryInvoiceData API válasz: " + responseString);
        
        // Namespace-aware XML feldolgozás
        DocumentBuilderFactory factory = DocumentBuilderFactory.newInstance();
        factory.setNamespaceAware(true);
        DocumentBuilder builder = factory.newDocumentBuilder();
        Document doc = builder.parse(new InputSource(new StringReader(responseString)));
        
        // Feltételezzük, hogy a NAV válaszban az invoiceLine elemek az OSA namespace-ben vannak
        NodeList lineNodes = doc.getElementsByTagNameNS("http://schemas.nav.gov.hu/OSA/3.0/api", "invoiceLine");
        for (int i = 0; i < lineNodes.getLength(); i++) {
            Element lineElem = (Element) lineNodes.item(i);
            String lineIndexStr = getElementText(lineElem, "lineIndex");
            int lineIndex = lineIndexStr.isEmpty() ? 0 : Funkciok.SzovegSzamma(lineIndexStr);
            String productCode = getElementText(lineElem, "productCode");
            String productDescription = getElementText(lineElem, "productDescription");
            double quantity = parseDouble(getElementText(lineElem, "quantity"));
            double unitPrice = parseDouble(getElementText(lineElem, "unitPrice"));
            double totalAmount = parseDouble(getElementText(lineElem, "totalAmount"));
            InvoiceLine invoiceLine = new InvoiceLine(lineIndex, productCode, productDescription, quantity, unitPrice, totalAmount);
            lines.add(invoiceLine);
        }
    }
    return lines;
}*/

// Teljes számlaadatok lekérése (XML kérés a NAV séma szerint)
public static List<InvoiceLine> getInvoiceData(String token, String invoiceNumber) throws Exception {
    String url = BASE_URL + "/queryInvoiceData";
    CloseableHttpClient client = HttpClients.createDefault();
    HttpPost httpPost = new HttpPost(url);
    
    // Generáljuk a QueryInvoiceData XML kérését
    String xmlBody = generateQueryInvoiceDataXml(token, invoiceNumber);
    StringEntity entity = new StringEntity(xmlBody, ContentType.APPLICATION_XML);
    httpPost.setEntity(entity);
    httpPost.setHeader("Content-Type", "application/xml");
    httpPost.setHeader("Accept", "application/xml");
    
    List<InvoiceLine> lines = new ArrayList<>();
    try (CloseableHttpResponse response = client.execute(httpPost)) {
        String responseString = new String(response.getEntity().getContent().readAllBytes(), StandardCharsets.UTF_8);
        logger.info("QueryInvoiceData API válasz: " + responseString);
        
        // Első lépés: A teljes válasz XML dokumentummá konvertálása
        DocumentBuilderFactory factory = DocumentBuilderFactory.newInstance();
        factory.setNamespaceAware(true);
        DocumentBuilder builder = factory.newDocumentBuilder();
        Document responseDoc = builder.parse(new InputSource(new StringReader(responseString)));
        
        // Keressük meg az <invoiceData> elemet (általában a NTCA namespace-ben)
        NodeList invoiceDataNodes = responseDoc.getElementsByTagNameNS("http://schemas.nav.gov.hu/NTCA/1.0/common", "invoiceData");
        if (invoiceDataNodes.getLength() == 0) {
            // Ha nem találjuk, próbáljuk az OSA namespace-ben
            invoiceDataNodes = responseDoc.getElementsByTagNameNS("http://schemas.nav.gov.hu/OSA/3.0/api", "invoiceData");
        }
        if (invoiceDataNodes.getLength() == 0) {
            throw new RuntimeException("Nem található <invoiceData> elem a válaszban!");
        }
        Element invoiceDataElem = (Element) invoiceDataNodes.item(0);
        String base64Content = invoiceDataElem.getTextContent().trim();
        
        // Dekódoljuk a base64 tartalmat
        byte[] decodedBytes = Base64.getDecoder().decode(base64Content);
        String decodedXml = new String(decodedBytes, StandardCharsets.UTF_8);
        logger.info("Dekódolt invoiceData: " + decodedXml);
        
        // Parse-oljuk a dekódolt XML-t, amely tartalmazza a számla beltartalmát
        Document detailDoc = builder.parse(new InputSource(new StringReader(decodedXml)));
        
        // Feltételezzük, hogy az invoiceLine elemek az OSA namespace-ben vannak
        //NodeList lineNodes = detailDoc.getElementsByTagNameNS("http://schemas.nav.gov.hu/OSA/3.0/api", "invoiceLine");
        // Feltételezzük, hogy van egy parseDouble(String) metódusod,
// ami üres string esetén 0.0-t ad vissza, vagy kivétel nélkül kezeli a hibát.

NodeList lineNodes = detailDoc.getElementsByTagNameNS(
    "http://schemas.nav.gov.hu/OSA/3.0/data",
    "line"
);

for (int i = 0; i < lineNodes.getLength(); i++) {
    Element lineElem = (Element) lineNodes.item(i);

    // lineNumber
    String lineIndexStr = getElementTextNS(
        lineElem,
        "http://schemas.nav.gov.hu/OSA/3.0/data",
        "lineNumber"
    );
    int lineIndex = lineIndexStr.isEmpty() ? 0 : Funkciok.SzovegSzamma(lineIndexStr);

    // productCode: tipikusan productCodes/productCode/productCodeOwnValue alatt
    String productCode = "";
    NodeList productCodeNodes = lineElem.getElementsByTagNameNS(
        "http://schemas.nav.gov.hu/OSA/3.0/data",
        "productCodeOwnValue"
    );
    if (productCodeNodes != null && productCodeNodes.getLength() > 0) {
        productCode = productCodeNodes.item(0).getTextContent();
    }

    // lineDescription
    String lineDescription = getElementTextNS(
        lineElem,
        "http://schemas.nav.gov.hu/OSA/3.0/data",
        "lineDescription"
    );

    // quantity
    double quantity = parseDouble(
        getElementTextNS(
            lineElem,
            "http://schemas.nav.gov.hu/OSA/3.0/data",
            "quantity"
        )
    );

    // unitPrice
    double unitPrice = parseDouble(
        getElementTextNS(
            lineElem,
            "http://schemas.nav.gov.hu/OSA/3.0/data",
            "unitPrice"
        )
    );

    // lineNetAmount (lineNetAmountData/lineNetAmount)
    double lineNetAmount = 0.0;
    NodeList netAmountDataList = lineElem.getElementsByTagNameNS(
        "http://schemas.nav.gov.hu/OSA/3.0/data",
        "lineNetAmountData"
    );
    if (netAmountDataList != null && netAmountDataList.getLength() > 0) {
        Element netAmountDataElem = (Element) netAmountDataList.item(0);
        String netAmountStr = getElementTextNS(
            netAmountDataElem,
            "http://schemas.nav.gov.hu/OSA/3.0/data",
            "lineNetAmount"
        );
        lineNetAmount = parseDouble(netAmountStr);
    }

    // lineVatAmount (lineVatData/lineVatAmount)
    double lineVatAmount = 0.0;
    NodeList vatDataList = lineElem.getElementsByTagNameNS(
        "http://schemas.nav.gov.hu/OSA/3.0/data",
        "lineVatData"
    );
    if (vatDataList != null && vatDataList.getLength() > 0) {
        Element vatDataElem = (Element) vatDataList.item(0);
        String vatAmountStr = getElementTextNS(
            vatDataElem,
            "http://schemas.nav.gov.hu/OSA/3.0/data",
            "lineVatAmount"
        );
        lineVatAmount = parseDouble(vatAmountStr);
    }

    // lineGrossAmount (lineGrossAmountData/lineGrossAmountNormal)
    double lineGrossAmount = 0.0;
    NodeList grossDataList = lineElem.getElementsByTagNameNS(
        "http://schemas.nav.gov.hu/OSA/3.0/data",
        "lineGrossAmountData"
    );
    if (grossDataList != null && grossDataList.getLength() > 0) {
        Element grossDataElem = (Element) grossDataList.item(0);
        String grossAmountStr = getElementTextNS(
            grossDataElem,
            "http://schemas.nav.gov.hu/OSA/3.0/data",
            "lineGrossAmountNormal"
        );
        lineGrossAmount = parseDouble(grossAmountStr);
    }

    // Ezt kiegészítheted lineVatRate-nel is (lineVatRate/vatPercentage), ha szükséges:
    //   NodeList vatRateList = lineElem.getElementsByTagNameNS(..., "lineVatRate");
    //   stb.

    // Hozd létre a saját InvoiceLine (vagy bármilyen) objektumodat a plusz mezőkkel:
    InvoiceLine invoiceLine = new InvoiceLine(
        lineIndex,
        productCode,
        lineDescription,
        quantity,
        unitPrice,
        lineNetAmount
    );
    lines.add(invoiceLine);
}

    }
    return lines;
}

/**
 * Lekérdezi a parent elem alatti, megadott namespace-ű és localName-ű első elem szöveges tartalmát.
 * Ha nincs ilyen elem, akkor üres Stringet ad vissza.
 */
public static String getElementTextNS(Element parent, String namespaceURI, String localName) {
    NodeList nodeList = parent.getElementsByTagNameNS(namespaceURI, localName);
    if (nodeList != null && nodeList.getLength() > 0) {
        Node node = nodeList.item(0);
        if (node != null && node.getTextContent() != null) {
            return node.getTextContent().trim();
        }
    }
    return "";
}

    
    // Javított requestSignature generáló metódus
    private static String generateRequestSignature(String requestId, String timestamp, String secretKey) throws Exception {
        String maskedTimestamp = timestamp.replaceAll("[-T:Z]", "");
        String data = requestId + maskedTimestamp + secretKey;
        MessageDigest digest = MessageDigest.getInstance("SHA3-512");
        byte[] encodedHash = digest.digest(data.getBytes(StandardCharsets.UTF_8));
        StringBuilder hexString = new StringBuilder();
        for (byte b : encodedHash) {
            String hex = Integer.toHexString(0xff & b).toUpperCase();
            if (hex.length() == 1) hexString.append('0');
            hexString.append(hex);
        }
        return hexString.toString();
    }
}

/** Digest row from NAV invoice list response (package-private; shared with NavInvoiceImporter). */
class Invoice {
    private final String invoiceNumber;
    private final String invoiceOperation;
    private final String invoiceCategory;
    private final String invoiceIssueDate;
    private final String supplierTaxNumber;
    private final String supplierName;
    private final String customerTaxNumber;
    private final String customerName;
    private final String paymentMethod;
    private final double invoiceNetAmount;
    private final double invoiceVatAmount;
    private final String transactionId;

    Invoice(String invoiceNumber, String invoiceOperation, String invoiceCategory, String invoiceIssueDate,
            String supplierTaxNumber, String supplierName, String customerTaxNumber, String customerName,
            String paymentMethod, double invoiceNetAmount, double invoiceVatAmount, String transactionId) {
        this.invoiceNumber = invoiceNumber;
        this.invoiceOperation = invoiceOperation;
        this.invoiceCategory = invoiceCategory;
        this.invoiceIssueDate = invoiceIssueDate;
        this.supplierTaxNumber = supplierTaxNumber;
        this.supplierName = supplierName;
        this.customerTaxNumber = customerTaxNumber;
        this.customerName = customerName;
        this.paymentMethod = paymentMethod;
        this.invoiceNetAmount = invoiceNetAmount;
        this.invoiceVatAmount = invoiceVatAmount;
        this.transactionId = transactionId;
    }

    String getInvoiceNumber() {
        return invoiceNumber;
    }

    String getInvoiceOperation() {
        return invoiceOperation;
    }

    String getInvoiceCategory() {
        return invoiceCategory;
    }

    String getInvoiceIssueDate() {
        return invoiceIssueDate;
    }

    String getSupplierTaxNumber() {
        return supplierTaxNumber;
    }

    String getSupplierName() {
        return supplierName;
    }

    String getCustomerTaxNumber() {
        return customerTaxNumber;
    }

    String getCustomerName() {
        return customerName;
    }

    String getPaymentMethod() {
        return paymentMethod;
    }

    double getInvoiceNetAmount() {
        return invoiceNetAmount;
    }

    double getInvoiceVatAmount() {
        return invoiceVatAmount;
    }

    String getTransactionId() {
        return transactionId;
    }
}

/** One line from NAV queryInvoiceData (package-private; shared with NavInvoiceImporter). */
class InvoiceLine {
    private final int lineIndex;
    private final String productCode;
    private final String productDescription;
    private final double quantity;
    private final double unitPrice;
    private final double totalAmount;

    InvoiceLine(int lineIndex, String productCode, String productDescription,
            double quantity, double unitPrice, double totalAmount) {
        this.lineIndex = lineIndex;
        this.productCode = productCode;
        this.productDescription = productDescription;
        this.quantity = quantity;
        this.unitPrice = unitPrice;
        this.totalAmount = totalAmount;
    }

    int getLineIndex() {
        return lineIndex;
    }

    String getProductCode() {
        return productCode;
    }

    String getProductDescription() {
        return productDescription;
    }

    double getQuantity() {
        return quantity;
    }

    double getUnitPrice() {
        return unitPrice;
    }

    double getTotalAmount() {
        return totalAmount;
    }
}

class InvoiceTableFrame extends JFrame {
    
    public InvoiceTableFrame(List<Invoice> invoices) {
        setTitle("Számlák listája");
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setLayout(new BorderLayout());
        
        String[] columnNames = {
            "Számlaszám", "Művelet", "Kategória", "Kiállítás dátuma",
            "Szállító adószám", "Szállító neve", "Vevő adószám", "Vevő neve",
            "Fizetés módja", "Netto összeg", "ÁFA összeg", "Tranzakció ID"
        };
        
        DefaultTableModel model = new DefaultTableModel(columnNames, 0);
        for (Invoice inv : invoices) {
            Object[] row = {
                inv.getInvoiceNumber(),
                inv.getInvoiceOperation(),
                inv.getInvoiceCategory(),
                inv.getInvoiceIssueDate(),
                inv.getSupplierTaxNumber(),
                inv.getSupplierName(),
                inv.getCustomerTaxNumber(),
                inv.getCustomerName(),
                inv.getPaymentMethod(),
                inv.getInvoiceNetAmount(),
                inv.getInvoiceVatAmount(),
                inv.getTransactionId()
            };
            model.addRow(row);
        }
        
        JTable table = new JTable(model);
        table.setAutoResizeMode(JTable.AUTO_RESIZE_ALL_COLUMNS);
        table.setFillsViewportHeight(true);
        JScrollPane scrollPane = new JScrollPane(table);
        add(scrollPane, BorderLayout.CENTER);
        
        setSize(1000, 500);
        setLocationRelativeTo(null);
    }
    
    public static void main(String[] args) {
        // Példa Invoice lista teszteléshez
        // Ez a main metódus csak a táblázat megjelenítését teszteli
        List<Invoice> invoices = List.of(
            new Invoice("SZ2025/002195", "CREATE", "NORMAL", "2025-02-03", "11405935", "CSÉ - LAVINA KFT", "25393837", "BOROTA KFT", "CASH", 31406, 8479, "4VAFPO1YFEDCVT6Y"),
            new Invoice("0225/00014K", "CREATE", "NORMAL", "2025-02-03", "13782663", "Komfort KFT", "25393837", "BOROTA KFT", "CASH", 10167, 2745, "4VAKNU5W4R31L35J")
            // További példák…
        );
        
        SwingUtilities.invokeLater(() -> {
            InvoiceTableFrame frame = new InvoiceTableFrame(invoices);
            frame.setVisible(true);
        });
    }
}

class InvoiceMasterDetailFrame extends JFrame {

    public InvoiceMasterDetailFrame(List<Invoice> invoices, List<List<InvoiceLine>> invoiceDetails) {
        // invoiceDetails lista sorrendje megegyezik az invoices lista sorrendjével
        setTitle("Számlák és tételadataik");
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setLayout(new BorderLayout());
        
        // Fő panel függőleges BoxLayout-tal
        JPanel mainPanel = new JPanel();
        mainPanel.setLayout(new BoxLayout(mainPanel, BoxLayout.Y_AXIS));
        
        for (int i = 0; i < invoices.size(); i++) {
            Invoice inv = invoices.get(i);
            List<InvoiceLine> lines = invoiceDetails.get(i);
            
            // Master panel számla adatokkal
            JPanel invoicePanel = new JPanel();
            invoicePanel.setLayout(new BorderLayout());
            invoicePanel.setBorder(BorderFactory.createTitledBorder(BorderFactory.createLineBorder(Color.GRAY),
                    "Számla: " + inv.getInvoiceNumber(), TitledBorder.LEFT, TitledBorder.TOP));
            
            // Számla adatok (pl. egy egyszerű JLabel-ben)
            String headerText = String.format("Művelet: %s | Kategória: %s | Kiállítás dátuma: %s | Nettó: %.2f | ÁFA: %.2f",
                    inv.getInvoiceOperation(), inv.getInvoiceCategory(), inv.getInvoiceIssueDate(),
                    inv.getInvoiceNetAmount(), inv.getInvoiceVatAmount());
            JLabel headerLabel = new JLabel(headerText);
            invoicePanel.add(headerLabel, BorderLayout.NORTH);
            
            // Részletek: JTable a számla tételeivel
            String[] columnNames = {"Sorszám", "Termék kód", "Termék leírás", "Mennyiség", "Egységár", "Összeg"};
            DefaultTableModel model = new DefaultTableModel(columnNames, 0);
            for (InvoiceLine line : lines) {
                Object[] row = {
                    line.getLineIndex(),
                    line.getProductCode(),
                    line.getProductDescription(),
                    line.getQuantity(),
                    line.getUnitPrice(),
                    line.getTotalAmount()
                };
                model.addRow(row);
            }
            JTable table = new JTable(model);
            table.setFillsViewportHeight(true);
            JScrollPane scrollPane = new JScrollPane(table);
            invoicePanel.add(scrollPane, BorderLayout.CENTER);
            
            mainPanel.add(invoicePanel);
            mainPanel.add(Box.createRigidArea(new Dimension(0, 10)));
        }
        
        JScrollPane mainScroll = new JScrollPane(mainPanel);
        add(mainScroll, BorderLayout.CENTER);
        setSize(1000, 600);
        setLocationRelativeTo(null);
    }
    
    // Teszt main metódus
    public static void main(String[] args) {
        // Példa adatok
        Invoice inv1 = new Invoice("SZ2025/002195", "CREATE", "NORMAL", "2025-02-03", "11405935", "CSÉ - LAVINA KFT", "25393837", "BOROTA KFT", "CASH", 31406, 8479, "4VAFPO1YFEDCVT6Y");
        Invoice inv2 = new Invoice("0225/00014K", "CREATE", "NORMAL", "2025-02-03", "13782663", "Komfort KFT", "25393837", "BOROTA KFT", "CASH", 10167, 2745, "4VAKNU5W4R31L35J");
        List<Invoice> invoices = List.of(inv1, inv2);
        
        // Példa tételek – minden számlához egy lista
        List<InvoiceLine> details1 = List.of(
            new InvoiceLine(1, "P001", "Termék A", 2, 1500, 3000),
            new InvoiceLine(2, "P002", "Termék B", 1, 2406, 2406)
        );
        List<InvoiceLine> details2 = List.of(
            new InvoiceLine(1, "P003", "Termék C", 3, 300, 900),
            new InvoiceLine(2, "P004", "Termék D", 5, 200, 1000)
        );
        List<List<InvoiceLine>> invoiceDetails = List.of(details1, details2);
        
        SwingUtilities.invokeLater(() -> {
            InvoiceMasterDetailFrame frame = new InvoiceMasterDetailFrame(invoices, invoiceDetails);
            frame.setVisible(true);
        });
    }
}