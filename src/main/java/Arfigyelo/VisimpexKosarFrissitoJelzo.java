package Arfigyelo;

import com.sun.net.httpserver.Headers;
import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;
import java.io.IOException;
import java.io.OutputStream;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.util.concurrent.Executors;
import java.util.concurrent.atomic.AtomicLong;

/**
 * Opcionális helyi jelző a Visimpex böngészőlapnak (PC Tampermonkey).
 * A forrásigazság a program „Visimpex kosár” ablaka / GetKosarSumma — ez csak akkor
 * kell, ha a nyitott visimpex.hu lapot is szeretnéd élőben frissíteni.
 */
public final class VisimpexKosarFrissitoJelzo {

    public static final int PORT = 18765;
    private static final VisimpexKosarFrissitoJelzo INSTANCE = new VisimpexKosarFrissitoJelzo();

    private final AtomicLong seq = new AtomicLong(0);
    private volatile HttpServer server;
    private volatile long lastBumpMs = 0;

    private VisimpexKosarFrissitoJelzo() {
    }

    public static VisimpexKosarFrissitoJelzo get() {
        return INSTANCE;
    }

    public synchronized void start() {
        if (server != null) {
            return;
        }
        try {
            HttpServer s = HttpServer.create(new InetSocketAddress("127.0.0.1", PORT), 0);
            s.createContext("/visimpex-kosar/ping", this::ping);
            s.createContext("/visimpex-kosar/bump", this::bumpHttp);
            s.createContext("/visimpex-kosar/userscript.user.js", this::userscript);
            s.setExecutor(Executors.newSingleThreadExecutor(r -> {
                Thread t = new Thread(r, "visimpex-kosar-jelzo");
                t.setDaemon(true);
                return t;
            }));
            s.start();
            server = s;
        } catch (IOException ex) {
            // Port foglalt: a bump() akkor is növeli a seq-et fájl nélkül; a userscript
            // a már futó példányt hallgatja.
        }
    }

    /** Árfigyelő kosárművelet után — a nyitott Visimpex lap userscriptje ezt veszi. */
    public void bump() {
        start();
        try {
            java.net.http.HttpClient.newHttpClient().send(
                    java.net.http.HttpRequest.newBuilder(
                                    java.net.URI.create("http://127.0.0.1:" + PORT + "/visimpex-kosar/bump"))
                            .timeout(java.time.Duration.ofMillis(400))
                            .POST(java.net.http.HttpRequest.BodyPublishers.noBody())
                            .build(),
                    java.net.http.HttpResponse.BodyHandlers.discarding());
        } catch (Exception ex) {
            lastBumpMs = System.currentTimeMillis();
            seq.incrementAndGet();
        }
    }

    public long seq() {
        return seq.get();
    }

    public String userscriptUrl() {
        return "http://127.0.0.1:" + PORT + "/visimpex-kosar/userscript.user.js";
    }

    public String telepitesiUtasitas() {
        return "Opcionális PC-böngésző kényelem — a munkához NEM kell.\n"
                + "A nettó/bruttó és a törlés a program „Visimpex kosár” ablakában a forrásigazság.\n\n"
                + "Ha mégis nyitva tartod a visimpex.hu lapot és szeretnéd, hogy az is frissüljön:\n\n"
                + "1. Böngészőbe: Tampermonkey / Violentmonkey\n"
                + "2. Új script → másold be, vagy nyisd meg:\n   " + userscriptUrl() + "\n"
                + "3. Mentés, visimpex.hu lapot frissítsd (F5)";
    }

    private void ping(HttpExchange ex) throws IOException {
        cors(ex);
        if ("OPTIONS".equalsIgnoreCase(ex.getRequestMethod())) {
            ex.sendResponseHeaders(204, -1);
            ex.close();
            return;
        }
        String body = "{\"ok\":true,\"seq\":" + seq.get() + ",\"t\":" + lastBumpMs + "}";
        bytes(ex, 200, "application/json; charset=utf-8", body);
    }

    private void bumpHttp(HttpExchange ex) throws IOException {
        cors(ex);
        if ("OPTIONS".equalsIgnoreCase(ex.getRequestMethod())) {
            ex.sendResponseHeaders(204, -1);
            ex.close();
            return;
        }
        if ("POST".equalsIgnoreCase(ex.getRequestMethod()) || "GET".equalsIgnoreCase(ex.getRequestMethod())) {
            lastBumpMs = System.currentTimeMillis();
            long s = seq.incrementAndGet();
            bytes(ex, 200, "application/json; charset=utf-8",
                    "{\"ok\":true,\"seq\":" + s + ",\"t\":" + lastBumpMs + "}");
            return;
        }
        ex.sendResponseHeaders(405, -1);
        ex.close();
    }

    private void userscript(HttpExchange ex) throws IOException {
        cors(ex);
        bytes(ex, 200, "text/javascript; charset=utf-8", USERSCRIPT);
    }

    private static void cors(HttpExchange ex) {
        Headers h = ex.getResponseHeaders();
        h.set("Access-Control-Allow-Origin", "*");
        h.set("Access-Control-Allow-Methods", "GET, POST, OPTIONS");
        h.set("Access-Control-Allow-Headers", "Content-Type");
        h.set("Cache-Control", "no-store");
    }

    private static void bytes(HttpExchange ex, int code, String type, String body) throws IOException {
        byte[] b = body.getBytes(StandardCharsets.UTF_8);
        ex.getResponseHeaders().set("Content-Type", type);
        ex.sendResponseHeaders(code, b.length);
        try (OutputStream os = ex.getResponseBody()) {
            os.write(b);
        }
    }

    private static final String USERSCRIPT = ""
            + "// ==UserScript==\n"
            + "// @name         Visimpex kosár frissítő (Árfigyelő)\n"
            + "// @namespace    raktar-arfigyelo\n"
            + "// @version      1.0.0\n"
            + "// @description  Árfigyelő kosárba rakás/törlés után VueKosarUpdate — nettó/bruttó újraszámolás\n"
            + "// @match        https://visimpex.hu/*\n"
            + "// @match        https://www.visimpex.hu/*\n"
            + "// @grant        none\n"
            + "// @connect      127.0.0.1\n"
            + "// ==/UserScript==\n"
            + "\n"
            + "(function () {\n"
            + "  'use strict';\n"
            + "  var PORT = " + PORT + ";\n"
            + "  var URL = 'http://127.0.0.1:' + PORT + '/visimpex-kosar/ping';\n"
            + "  var lastSeq = -1;\n"
            + "  var busy = false;\n"
            + "\n"
            + "  function frissitKosarat() {\n"
            + "    try {\n"
            + "      if (typeof VueKosarUpdate === 'function') {\n"
            + "        VueKosarUpdate(null, true);\n"
            + "        return true;\n"
            + "      }\n"
            + "    } catch (e) {}\n"
            + "    try {\n"
            + "      if (typeof vm !== 'undefined' && vm.$root) {\n"
            + "        vm.$root.$emit('Kosar_X', null, 'Update', 'CIKKID', null, true);\n"
            + "        return true;\n"
            + "      }\n"
            + "    } catch (e2) {}\n"
            + "    return false;\n"
            + "  }\n"
            + "\n"
            + "  function poll() {\n"
            + "    if (busy) return;\n"
            + "    busy = true;\n"
            + "    fetch(URL, { cache: 'no-store' })\n"
            + "      .then(function (r) { return r.json(); })\n"
            + "      .then(function (j) {\n"
            + "        if (!j || typeof j.seq !== 'number') return;\n"
            + "        if (lastSeq < 0) { lastSeq = j.seq; return; }\n"
            + "        if (j.seq !== lastSeq) {\n"
            + "          lastSeq = j.seq;\n"
            + "          frissitKosarat();\n"
            + "          setTimeout(frissitKosarat, 400);\n"
            + "        }\n"
            + "      })\n"
            + "      .catch(function () {})\n"
            + "      .finally(function () { busy = false; });\n"
            + "  }\n"
            + "\n"
            + "  setInterval(poll, 1200);\n"
            + "  poll();\n"
            + "})();\n";
}
