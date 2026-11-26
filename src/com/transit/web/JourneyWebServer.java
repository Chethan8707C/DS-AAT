package com.transit.web;

import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;
import com.transit.core.JourneyPlanner;
import com.transit.core.JourneyPlanner.StopPathComparison;
import com.transit.core.TransitNetwork;
import com.transit.core.TransitNetwork.RouteDefinition;
import com.transit.db.InMemoryNetworkStore;
import com.transit.db.NetworkStore;
import com.transit.db.NetworkStore.DbStatus;
import com.transit.db.NetworkStore.QueryLogEntry;
import com.transit.db.NetworkStore.SavedNetworkRecord;
import com.transit.db.NetworkStore.SavedNetworkSummary;
import com.transit.diagnostics.SelfTestSuite;
import com.transit.diagnostics.SelfTestSuite.SuiteReport;
import com.transit.diagnostics.SelfTestSuite.TestOutcome;
import com.transit.io.JsonCodec;
import com.transit.io.NetworkParser;
import com.transit.model.JourneyResult;
import com.transit.model.JourneyResult.Leg;
import com.transit.model.Route;

import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Instant;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.Executors;
import java.util.concurrent.atomic.AtomicReference;

/**
 * Lightweight built-in HTTP server exposing the pre-indexed {@link JourneyPlanner}
 * API, MongoDB persistence endpoints, and static route planner web UI.
 */
public final class JourneyWebServer {

    public record HttpResult(int status, String contentType, byte[] body) {
        public String bodyAsString() {
            return new String(body, StandardCharsets.UTF_8);
        }
    }

    private record NetworkSession(
            String savedName,
            TransitNetwork network,
            JourneyPlanner planner,
            String rawText,
            List<String> inactiveRoutes,
            double buildTimeMs) {}

    private static final String DEFAULT_KARNATAKA_RAW = """
            # Karnataka & Bengaluru Real Bus Routes (BMTC, KSRTC, Interstate Services)
            # Bengaluru City BMTC Routes
            BMTC-360B                    = [Majestic, Shantinagar, Dairy Circle, Madiwala, Silk Board, Bommanahalli, Electronic City, Bommasandra, Attibele, Hosur]
            BMTC-500CA                   = [Banashankari, JP Nagar, BTM Layout, Silk Board, HSR Layout, Bellandur, Marathahalli, Tin Factory, KR Puram, Manyata Tech Park, Hebbal, Yeshwanthpur]
            BMTC-210N                    = [KR Market, Basavanagudi, Banashankari, DSCE Campus, Rajarajeshwari Nagar, Kengeri]
            BMTC-335E                    = [Vijayanagar, KR Market, Majestic, Bengaluru, MG Road, Indiranagar, Domlur, HAL, Marathahalli, Whitefield, Hosakote]
            BMTC-KIA-9                   = [Majestic, Bengaluru, Mekhri Circle, Hebbal, Nagawara, Manyata Tech Park, Yelahanka, Jakkur, Devanahalli, Kempegowda Airport]
            BMTC-KIA-7A                  = [Bommanahalli, Silk Board, HSR Layout, Marathahalli, Hebbal, Kempegowda Airport]
            BMTC-256M                    = [Majestic, Malleshwaram, Yeshwanthpur, Peenya, Jalahalli, Nelamangala]
            BMTC-215N                    = [KR Market, Basavanagudi, Jayanagar, JP Nagar, Banashankari, Kanakapura]
            BMTC-401K                    = [Kengeri, Rajarajeshwari Nagar, Vijayanagar, Yeshwanthpur, Hebbal, Yelahanka]
            BMTC-242                     = [Majestic, Vijayanagar, Magadi]
            BMTC-285M                    = [Yelahanka, Doddaballapura]
            # Intercity KSRTC Express & Highway Corridors
            KSRTC-Airavat-Hubballi       = [Bengaluru, Majestic, Yeshwanthpur, Nelamangala, Tumakuru, Sira, Hiriyur, Chitradurga, Davangere, Harihar, Ranebennur, Haveri, Hubballi]
            KSRTC-Rajahamsa-Chitradurga  = [Bengaluru, Chitradurga]
            KSRTC-Pallakki-Hubballi      = [Chitradurga, Hubballi]
            KSRTC-Malnad-Express         = [Bengaluru, Hassan, Chikkamagaluru, Shivamogga, Hubballi]
            # Old Mysuru, Cauvery & Kodagu KSRTC Services
            KSRTC-Mysuru-NonStop         = [Bengaluru, Bidadi, Ramanagara, Channapatna, Maddur, Mandya, Srirangapatna, Mysuru]
            KSRTC-Ooty-Express           = [Mysuru, Nanjangud, Gundlupet, Chamarajanagar, Kollegal, Yelandur, Hanur, Ooty, Coimbatore]
            KSRTC-Hassan-Sarige          = [Mysuru, KR Nagar, Holenarasipura, Hassan, Channarayapatna, Nagamangala, Kunigal, Nelamangala, Bengaluru]
            KSRTC-Malavalli-Sarige       = [Bengaluru, Banashankari, Kanakapura, Malavalli, T Narasipura, Mysuru]
            KSRTC-Kodagu-Flybus          = [Bengaluru, Mysuru, Hunsur, Periyapatna, Kushalnagar, Madikeri, Virajpet, Gonikoppal, Ponnampet, Mangaluru]
            KSRTC-Sakleshpur-Sarige      = [Madikeri, Somwarpet, Sakleshpur, Hassan]
            # Malnad & Coastal KSRTC Services
            KSRTC-Karavali-Volvo         = [Hassan, Sakleshpur, Dharmasthala, BC Road, Bantwal, Mangaluru, Mulki, Udupi, Brahmavar, Kundapura, Byndoor, Bhatkal, Murdeshwar, Honnavar, Kumta, Gokarna, Ankola, Karwar]
            KSRTC-Puttur-Express         = [Mangaluru, Puttur, Sullia, Kukke Subramanya, Sakleshpur]
            KSRTC-Sringeri-Express       = [Mangaluru, Moodabidri, Karkala, Hebri, Sringeri, Koppa, Thirthahalli, Shivamogga]
            KSRTC-Chikkamagaluru-Sarige  = [Hassan, Belur, Halebidu, Chikkamagaluru, Mudigere, Kalasa, Kadur, Birur, Tarikere, Bhadravati, Shivamogga]
            KSRTC-JogFalls-Express       = [Shivamogga, Sagara, Jog Falls, Siddapur, Sirsi, Yellapur, Hubballi]
            KSRTC-Dandeli-Express        = [Karwar, Yellapur, Mundgod, Haliyal, Dandeli, Joida, Belagavi]
            # Central Karnataka KSRTC Taluk Services
            KSRTC-Arsikere-Sarige        = [Tumakuru, Gubbi, Tiptur, Turuvekere, Chikkanayakanahalli, Arsikere, Kadur]
            KSRTC-Madhugiri-Sarige       = [Tumakuru, Koratagere, Madhugiri, Sira, Pavagada]
            KSRTC-Ballari-Sarige         = [Chitradurga, Challakere, Molakalmuru, Ballari]
            KSRTC-Davangere-Sarige       = [Chitradurga, Holalkere, Hosadurga, Channagiri, Davangere, Jagalur, Harapanahalli, Honnali, Nyamathi, Shivamogga]
            KSRTC-Haveri-Sarige          = [Ranebennur, Byadgi, Hirekerur, Haveri, Savanur, Shiggaon, Hangal, Hubballi]
            # Kittur & Kalyana Karnataka KSRTC Services
            KSRTC-Belagavi-Ballari       = [Belagavi, Dharwad, Hubballi, Kalghatgi, Kundgol, Navalgund, Gadag, Koppal, Hosapete, Hampi, Ballari]
            KSRTC-Gokak-Sarige           = [Belagavi, Khanapur, Bailhongal, Saundatti, Ramdurg, Gokak, Mudalagi, Hukkeri, Chikkodi, Nippani, Raibag, Athani, Kagwad]
            KSRTC-Kittur-Rani            = [Belagavi, Jamkhandi, Mudhol, Rabkavi Banhatti, Bagalkot, Badami, Bilagi, Vijayapura, Solapur, Kalaburagi]
            KSRTC-Badami-Sarige          = [Gadag, Ron, Nargund, Shirahatti, Lakshmeshwar, Mundargi, Ilkal, Hunagund, Guledgudda]
            KSRTC-Vijayapura-Sarige      = [Vijayapura, Basavana Bagewadi, Indi, Sindagi, Muddebihal, Talikoti]
            KSRTC-Hampi-Sarige           = [Hosapete, Kudligi, Kotturu, Hoovina Hadagali, Hagari Bommanahalli, Sandur, Ballari]
            KSRTC-Raichur-Sarige         = [Koppal, Yelburga, Kushtagi, Gangavathi, Sindhanur, Maski, Lingasugur, Manvi, Raichur, Siruguppa]
            KSRTC-Kalyana-Express        = [Ballari, Raichur, Devadurga, Yadgir, Shahapur, Shorapur, Gurmitkal, Kalaburagi, Bidar]
            KSRTC-Kalaburagi-Sarige      = [Kalaburagi, Jevargi, Shahabad, Chittapur, Sedam, Chincholi, Afzalpur, Aland]
            KSRTC-Bidar-Hyderabad        = [Kalaburagi, Humnabad, Basavakalyan, Bhalki, Bidar, Aurad, Hyderabad]
            # Kolar, Chikkaballapur & Interstate KSRTC Services
            KSRTC-Tirupati-Express       = [Bengaluru, Hosakote, Malur, Bangarapet, KGF, Kolar, Mulbagal, Srinivaspur, Tirupati, Chennai]
            KSRTC-Hyderabad-Airavat      = [Bengaluru, Devanahalli, Nandi Hills, Chikkaballapur, Sidlaghatta, Chintamani, Gauribidanur, Gudibanda, Bagepalli, Anantapur, Kurnool, Hyderabad]
            KSRTC-Ambaari-Mumbai         = [Belagavi, Kolhapur, Pune, Mumbai]
            KSRTC-Goa-Express            = [Karwar, Madgaon, Panaji, Belagavi]
            KSRTC-Kochi-Airavat          = [Bengaluru, Electronic City, Hosur, Coimbatore, Kochi]
            KSRTC-Malabar-Express        = [Mangaluru, Kasaragod, Kannur, Kozhikode]
            BRHills-Forest-Shuttle       = [BR Hills, MM Hills]
            """;

    private static final String BENGALURU_LOCAL_RAW = """
            # Bengaluru Local BMTC Transit Network
            BMTC-360B   = [Majestic, Shantinagar, Dairy Circle, Madiwala, Silk Board, Bommanahalli, Electronic City, Bommasandra, Attibele]
            BMTC-500CA  = [Banashankari, JP Nagar, BTM Layout, Silk Board, HSR Layout, Bellandur, Marathahalli, Tin Factory, KR Puram, Manyata Tech Park, Hebbal, Yeshwanthpur]
            BMTC-210N   = [KR Market, Basavanagudi, Banashankari, DSCE Campus, Rajarajeshwari Nagar, Kengeri]
            BMTC-335E   = [Vijayanagar, KR Market, Majestic, Bengaluru, MG Road, Indiranagar, Domlur, HAL, Marathahalli, Whitefield, Hosakote]
            BMTC-KIA-9  = [Majestic, Bengaluru, Mekhri Circle, Hebbal, Nagawara, Manyata Tech Park, Yelahanka, Jakkur, Devanahalli, Kempegowda Airport]
            BMTC-KIA-7A = [Bommanahalli, Silk Board, HSR Layout, Marathahalli, Hebbal, Kempegowda Airport]
            BMTC-256M   = [Majestic, Malleshwaram, Yeshwanthpur, Peenya, Jalahalli, Nelamangala]
            BMTC-401K   = [Kengeri, Rajarajeshwari Nagar, Vijayanagar, Yeshwanthpur, Hebbal, Yelahanka]
            """;

    private final Path webRoot;
    private final NetworkStore store;
    private final AtomicReference<NetworkSession> sessionRef;
    private HttpServer server;

    public JourneyWebServer(Path webRoot, TransitNetwork initialNetwork, String initialRawText) {
        this(webRoot, initialNetwork, initialRawText, new InMemoryNetworkStore("In-memory test mode."));
    }

    public JourneyWebServer(
            Path webRoot,
            TransitNetwork initialNetwork,
            String initialRawText,
            NetworkStore store) {
        this.webRoot = webRoot.toAbsolutePath().normalize();
        this.store = store != null ? store : new InMemoryNetworkStore("In-memory store active.");
        TransitNetwork net;
        String raw;
        long t0 = System.nanoTime();
        if (initialNetwork != null) {
            net = initialNetwork;
            raw = initialRawText != null ? initialRawText : formatCanonicalRaw(net);
        } else {
            raw = DEFAULT_KARNATAKA_RAW.trim();
            net = NetworkParser.parseNetwork(raw);
        }
        double buildMs = (System.nanoTime() - t0) / 1_000_000.0;
        this.sessionRef = new AtomicReference<>(
                new NetworkSession("", net, new JourneyPlanner(net), raw, List.of(), buildMs));
    }

    public int start(int port) throws IOException {
        HttpServer httpServer = HttpServer.create(new InetSocketAddress("127.0.0.1", port), 0);
        httpServer.createContext("/", ex -> handleGetOnly(ex, () -> resolveStatic(ex.getRequestURI().getPath())));
        httpServer.createContext("/api/state", ex -> handleGetOnly(ex, this::apiGetState));
        httpServer.createContext("/api/network", ex -> handlePostOnly(ex, this::apiSetNetwork));
        httpServer.createContext("/api/network/preset", ex -> handlePostOnly(ex, this::apiApplyPreset));
        httpServer.createContext("/api/query", ex -> handlePostOnly(ex, this::apiQuery));
        httpServer.createContext("/api/tests", ex -> {
            String method = ex.getRequestMethod();
            if (!"POST".equalsIgnoreCase(method) && !"GET".equalsIgnoreCase(method)) {
                sendResult(ex, jsonResponse(405, Map.of("ok", false, "error", "Method not allowed")));
                return;
            }
            sendResult(ex, apiRunTests());
        });
        httpServer.createContext("/api/db/status", ex -> handleGetOnly(ex, this::apiDbStatus));
        httpServer.createContext("/api/db/networks", ex -> handleGetOnly(ex, this::apiDbListNetworks));
        httpServer.createContext("/api/db/networks/save", ex -> handlePostOnly(ex, this::apiDbSaveNetwork));
        httpServer.createContext("/api/db/networks/load", ex -> handlePostOnly(ex, this::apiDbLoadNetwork));
        httpServer.createContext("/api/db/networks/delete", ex -> handlePostOnly(ex, this::apiDbDeleteNetwork));
        httpServer.createContext("/api/db/closures", ex -> handlePostOnly(ex, this::apiDbUpdateClosures));
        httpServer.createContext("/api/db/history", ex -> handleGetOnly(ex, this::apiDbHistory));

        httpServer.setExecutor(Executors.newFixedThreadPool(4));
        httpServer.start();
        this.server = httpServer;
        return httpServer.getAddress().getPort();
    }

    public void stop() {
        if (server != null) {
            server.stop(0);
            server = null;
        }
    }

    public HttpResult resolveStatic(String requestPath) {
        try {
            String path = (requestPath == null || requestPath.isEmpty() || "/".equals(requestPath))
                    ? "/index.html"
                    : requestPath;
            String relative = path.startsWith("/") ? path.substring(1) : path;
            Path target = webRoot.resolve(relative).normalize();
            if (!target.startsWith(webRoot) || !Files.isRegularFile(target)) {
                return textResponse(404, "text/plain; charset=utf-8", "Not found");
            }
            return new HttpResult(200, contentTypeFor(relative), Files.readAllBytes(target));
        } catch (IOException ex) {
            return textResponse(500, "text/plain; charset=utf-8", ex.getMessage());
        }
    }

    public HttpResult apiGetState() {
        return jsonResponse(200, buildStatePayload(sessionRef.get(), null));
    }

    public HttpResult apiSetNetwork(String requestBody) {
        try {
            Map<String, Object> body = JsonCodec.parseObject(requestBody);
            NetworkSession current = sessionRef.get();
            ParsedNetwork parsed = parseBodyNetwork(body);
            String savedName = body.containsKey("savedName")
                    ? String.valueOf(body.get("savedName")).trim()
                    : current.savedName();
            NetworkSession updated = new NetworkSession(
                    savedName,
                    parsed.network(),
                    new JourneyPlanner(parsed.network()),
                    parsed.rawText(),
                    List.of(),
                    parsed.buildTimeMs());
            sessionRef.set(updated);
            return jsonResponse(200, buildStatePayload(updated, null));
        } catch (IllegalArgumentException ex) {
            return jsonResponse(400, Map.of("ok", false, "error", ex.getMessage()));
        } catch (Exception ex) {
            return jsonResponse(500, Map.of("ok", false, "error", ex.getMessage()));
        }
    }

    public HttpResult apiApplyPreset(String requestBody) {
        try {
            Map<String, Object> body = JsonCodec.parseObject(requestBody);
            String preset = String.valueOf(body.getOrDefault("preset", "city"));
            PresetBundle bundle = loadPreset(preset);

            long t0 = System.nanoTime();
            TransitNetwork network = bundle.definitions() != null
                    ? TransitNetwork.fromDefinitions(bundle.definitions())
                    : NetworkParser.parseNetwork(bundle.rawText());
            double buildMs = (System.nanoTime() - t0) / 1_000_000.0;

            NetworkSession updated = new NetworkSession(
                    "",
                    network,
                    new JourneyPlanner(network),
                    bundle.rawText(),
                    List.of(),
                    buildMs);
            sessionRef.set(updated);
            return jsonResponse(200, buildStatePayload(updated, bundle.suggestedQuery()));
        } catch (IllegalArgumentException ex) {
            return jsonResponse(400, Map.of("ok", false, "error", ex.getMessage()));
        } catch (Exception ex) {
            return jsonResponse(500, Map.of("ok", false, "error", ex.getMessage()));
        }
    }

    public HttpResult apiQuery(String requestBody) {
        try {
            Map<String, Object> body = JsonCodec.parseObject(requestBody);
            String source = body.get("source") == null ? "" : String.valueOf(body.get("source"));
            String destination =
                    body.get("destination") == null ? "" : String.valueOf(body.get("destination"));
            List<String> inactiveRoutes = readStringList(body.get("inactiveRoutes"));
            boolean includeStopComparison =
                    !Boolean.FALSE.equals(body.get("includeStopComparison"));
            boolean logToDb = !Boolean.FALSE.equals(body.get("logToDb"));

            NetworkSession session = sessionRef.get();
            JourneyResult result =
                    session.planner().findMinBusJourney(source, destination, inactiveRoutes);

            double queryTimeMs = result.getQueryTimeNanos() / 1_000_000.0;
            Map<String, Object> response = new LinkedHashMap<>();
            response.put("ok", true);
            response.put("reachable", result.isReachable());
            response.put("source", result.getSource());
            response.put("destination", result.getDestination());
            response.put("busCount", result.getBusCount());
            response.put("routesUsed", result.getRoutesUsed());
            response.put("transferStops", result.getTransferStops());
            response.put("inactiveRoutes", result.getInactiveRoutes());
            response.put("unknownInactiveRoutes", result.getUnknownInactiveRoutes());
            response.put("statusNote", result.getStatusNote());
            response.put("queryTimeMs", queryTimeMs);
            response.put("readableSummary", result.formatReadable());

            List<Map<String, Object>> legList = toLegMapList(result.getLegs());
            response.put("legs", legList);

            List<Map<String, Object>> altList = new ArrayList<>();
            if (session.network().getTotalStopAppearances() <= 10_000) {
                List<JourneyResult> alternatives =
                        session.planner().findAlternativeJourneys(source, destination, inactiveRoutes, 4);
                for (int i = 0; i < alternatives.size(); i++) {
                    JourneyResult alt = alternatives.get(i);
                    Map<String, Object> altMap = new LinkedHashMap<>();
                    altMap.put("index", i);
                    altMap.put("isOptimal", i == 0);
                    altMap.put("busCount", alt.getBusCount());
                    altMap.put("routesUsed", alt.getRoutesUsed());
                    altMap.put("transferStops", alt.getTransferStops());
                    altMap.put("legs", toLegMapList(alt.getLegs()));
                    altList.add(altMap);
                }
            }
            response.put("alternatives", altList);

            if (includeStopComparison
                    && session.network().getTotalStopAppearances() <= 10_000) {
                StopPathComparison cmp = session.planner()
                        .findMinStopPathForComparison(source, destination, inactiveRoutes);
                Map<String, Object> cmpMap = new LinkedHashMap<>();
                cmpMap.put("skippedForScale", false);
                cmpMap.put("reachable", cmp.reachable());
                cmpMap.put("stopSequence", cmp.stopSequence());
                cmpMap.put("routePerHop", cmp.routePerHop());
                cmpMap.put("stopHops", cmp.stopHops());
                cmpMap.put("busesUsed", cmp.busesUsed());
                response.put("stopComparison", cmpMap);
            } else {
                Map<String, Object> cmpMap = new LinkedHashMap<>();
                cmpMap.put("skippedForScale", true);
                response.put("stopComparison", cmpMap);
            }

            if (logToDb) {
                try {
                    String netLabel = session.savedName().isBlank() ? "(unsaved)" : session.savedName();
                    store.logQuery(new QueryLogEntry(
                            netLabel,
                            result.getSource(),
                            result.getDestination(),
                            result.getInactiveRoutes(),
                            result.isReachable(),
                            result.getBusCount(),
                            result.getRoutesUsed(),
                            result.getTransferStops(),
                            queryTimeMs,
                            Instant.now().toString()));
                } catch (Exception ignored) {
                    // Persistence log failures must never break journey lookup
                }
            }

            return jsonResponse(200, response);
        } catch (IllegalArgumentException ex) {
            return jsonResponse(400, Map.of("ok", false, "error", ex.getMessage()));
        } catch (Exception ex) {
            return jsonResponse(500, Map.of("ok", false, "error", ex.getMessage()));
        }
    }

    public HttpResult apiRunTests() {
        SuiteReport report = SelfTestSuite.runAll();
        List<Map<String, Object>> outcomeList = new ArrayList<>(report.outcomes().size());
        for (TestOutcome outcome : report.outcomes()) {
            Map<String, Object> item = new LinkedHashMap<>();
            item.put("name", outcome.name());
            item.put("category", outcome.category());
            item.put("passed", outcome.passed());
            item.put("durationMs", outcome.durationMs());
            item.put("error", outcome.errorMessage());
            outcomeList.add(item);
        }
        Map<String, Object> payload = new LinkedHashMap<>();
        payload.put("ok", true);
        payload.put("passedCount", report.passedCount());
        payload.put("failedCount", report.failedCount());
        payload.put("totalCount", report.outcomes().size());
        payload.put("totalDurationMs", report.totalDurationMs());
        payload.put("outcomes", outcomeList);
        return jsonResponse(200, payload);
    }

    // ---- MongoDB / NetworkStore Endpoints ----

    public HttpResult apiDbStatus() {
        return jsonResponse(200, Map.of(
                "ok", true,
                "status", dbStatusToMap(store.getStatus())));
    }

    public HttpResult apiDbListNetworks() {
        try {
            return jsonResponse(200, Map.of(
                    "ok", true,
                    "networks", summariesToList(store.listNetworks())));
        } catch (Exception ex) {
            return jsonResponse(500, Map.of("ok", false, "error", ex.getMessage()));
        }
    }

    public HttpResult apiDbSaveNetwork(String requestBody) {
        try {
            Map<String, Object> body = JsonCodec.parseObject(requestBody);
            String name = body.get("name") == null ? "" : String.valueOf(body.get("name")).trim();
            if (name.isEmpty()) {
                throw new IllegalArgumentException("Provide a network name to save.");
            }
            List<String> inactive = readStringList(body.get("inactiveRoutes"));

            NetworkSession current = sessionRef.get();
            TransitNetwork net = current.network();
            JourneyPlanner planner = current.planner();
            String rawText = current.rawText();
            double buildTimeMs = current.buildTimeMs();

            if (body.containsKey("raw") || body.containsKey("routes")) {
                ParsedNetwork parsed = parseBodyNetwork(body);
                net = parsed.network();
                planner = new JourneyPlanner(net);
                rawText = parsed.rawText();
                buildTimeMs = parsed.buildTimeMs();
            }

            SavedNetworkRecord saved = store.saveNetwork(name, net, rawText, inactive);
            NetworkSession updated = new NetworkSession(
                    saved.name(),
                    net,
                    planner,
                    rawText,
                    saved.inactiveRoutes(),
                    buildTimeMs);
            sessionRef.set(updated);

            Map<String, Object> payload = buildStatePayload(updated, null);
            payload.put("savedNetworks", summariesToList(store.listNetworks()));
            return jsonResponse(200, payload);
        } catch (IllegalArgumentException ex) {
            return jsonResponse(400, Map.of("ok", false, "error", ex.getMessage()));
        } catch (Exception ex) {
            return jsonResponse(500, Map.of("ok", false, "error", ex.getMessage()));
        }
    }

    public HttpResult apiDbLoadNetwork(String requestBody) {
        try {
            Map<String, Object> body = JsonCodec.parseObject(requestBody);
            String name = body.get("name") == null ? "" : String.valueOf(body.get("name")).trim();
            if (name.isEmpty()) {
                throw new IllegalArgumentException("Network name is required.");
            }
            SavedNetworkRecord record = store.loadNetwork(name);
            if (record == null) {
                return jsonResponse(404, Map.of("ok", false, "error", "Saved network not found: " + name));
            }

            long t0 = System.nanoTime();
            TransitNetwork network = record.routes() != null && !record.routes().isEmpty()
                    ? TransitNetwork.fromDefinitions(record.routes())
                    : NetworkParser.parseNetwork(record.rawText());
            double buildMs = (System.nanoTime() - t0) / 1_000_000.0;
            String rawText = (record.rawText() != null && !record.rawText().isBlank())
                    ? record.rawText()
                    : formatCanonicalRaw(network);

            NetworkSession updated = new NetworkSession(
                    record.name(),
                    network,
                    new JourneyPlanner(network),
                    rawText,
                    record.inactiveRoutes(),
                    buildMs);
            sessionRef.set(updated);

            List<String> stops = network.getAllStopNames();
            Map<String, String> suggested = stops.size() >= 2
                    ? Map.of("source", stops.get(0), "destination", stops.get(stops.size() - 1))
                    : null;
            return jsonResponse(200, buildStatePayload(updated, suggested));
        } catch (IllegalArgumentException ex) {
            return jsonResponse(400, Map.of("ok", false, "error", ex.getMessage()));
        } catch (Exception ex) {
            return jsonResponse(500, Map.of("ok", false, "error", ex.getMessage()));
        }
    }

    public HttpResult apiDbDeleteNetwork(String requestBody) {
        try {
            Map<String, Object> body = JsonCodec.parseObject(requestBody);
            String name = body.get("name") == null ? "" : String.valueOf(body.get("name")).trim();
            if (name.isEmpty()) {
                throw new IllegalArgumentException("Network name is required.");
            }
            boolean deleted = store.deleteNetwork(name);
            NetworkSession current = sessionRef.get();
            if (deleted && name.equals(current.savedName())) {
                sessionRef.set(new NetworkSession(
                        "",
                        current.network(),
                        current.planner(),
                        current.rawText(),
                        current.inactiveRoutes(),
                        current.buildTimeMs()));
            }
            return jsonResponse(200, Map.of(
                    "ok", true,
                    "deleted", deleted,
                    "networks", summariesToList(store.listNetworks())));
        } catch (IllegalArgumentException ex) {
            return jsonResponse(400, Map.of("ok", false, "error", ex.getMessage()));
        } catch (Exception ex) {
            return jsonResponse(500, Map.of("ok", false, "error", ex.getMessage()));
        }
    }

    public HttpResult apiDbUpdateClosures(String requestBody) {
        try {
            Map<String, Object> body = JsonCodec.parseObject(requestBody);
            List<String> inactive = readStringList(body.get("inactiveRoutes"));
            NetworkSession current = sessionRef.get();
            String targetName = body.get("name") != null
                    ? String.valueOf(body.get("name")).trim()
                    : current.savedName();

            sessionRef.set(new NetworkSession(
                    current.savedName(),
                    current.network(),
                    current.planner(),
                    current.rawText(),
                    inactive,
                    current.buildTimeMs()));

            boolean persisted = false;
            if (!targetName.isEmpty()) {
                persisted = store.updateClosures(targetName, inactive);
            }
            return jsonResponse(200, Map.of(
                    "ok", true,
                    "persisted", persisted,
                    "inactiveRoutes", inactive));
        } catch (Exception ex) {
            return jsonResponse(500, Map.of("ok", false, "error", ex.getMessage()));
        }
    }

    public HttpResult apiDbHistory() {
        try {
            List<QueryLogEntry> entries = store.listRecentQueries(20);
            List<Map<String, Object>> out = new ArrayList<>(entries.size());
            for (QueryLogEntry e : entries) {
                Map<String, Object> item = new LinkedHashMap<>();
                item.put("networkName", e.networkName());
                item.put("source", e.source());
                item.put("destination", e.destination());
                item.put("inactiveRoutes", e.inactiveRoutes());
                item.put("reachable", e.reachable());
                item.put("busCount", e.busCount());
                item.put("routesUsed", e.routesUsed());
                item.put("transferStops", e.transferStops());
                item.put("queryTimeMs", e.queryTimeMs());
                item.put("createdAt", e.createdAt());
                out.add(item);
            }
            return jsonResponse(200, Map.of("ok", true, "history", out));
        } catch (Exception ex) {
            return jsonResponse(500, Map.of("ok", false, "error", ex.getMessage()));
        }
    }

    private record ParsedNetwork(TransitNetwork network, String rawText, double buildTimeMs) {}

    private static ParsedNetwork parseBodyNetwork(Map<String, Object> body) {
        long t0 = System.nanoTime();
        TransitNetwork network;
        String rawText;
        if (body.containsKey("raw") && body.get("raw") != null) {
            rawText = String.valueOf(body.get("raw"));
            network = NetworkParser.parseNetwork(rawText);
        } else if (body.get("routes") instanceof List<?> routeList) {
            List<RouteDefinition> defs = new ArrayList<>(routeList.size());
            for (Object item : routeList) {
                if (!(item instanceof Map<?, ?> map)) {
                    throw new IllegalArgumentException("Each route entry must be an object.");
                }
                Object nameObj = map.get("name");
                Object stopsObj = map.get("stops");
                if (nameObj == null || !(stopsObj instanceof List<?> rawStops)) {
                    throw new IllegalArgumentException("Route requires 'name' and 'stops'.");
                }
                List<String> stops = new ArrayList<>(rawStops.size());
                for (Object s : rawStops) {
                    stops.add(String.valueOf(s));
                }
                defs.add(new RouteDefinition(String.valueOf(nameObj), stops));
            }
            network = TransitNetwork.fromDefinitions(defs);
            rawText = formatCanonicalRaw(network);
        } else {
            throw new IllegalArgumentException("Provide 'raw' network text or 'routes' array.");
        }
        double buildMs = (System.nanoTime() - t0) / 1_000_000.0;
        return new ParsedNetwork(network, rawText, buildMs);
    }

    private static List<Map<String, Object>> toLegMapList(List<Leg> legs) {
        List<Map<String, Object>> legList = new ArrayList<>(legs.size());
        for (Leg leg : legs) {
            Map<String, Object> m = new LinkedHashMap<>();
            m.put("routeName", leg.routeName());
            m.put("boardStop", leg.boardStop());
            m.put("alightStop", leg.alightStop());
            legList.add(m);
        }
        return legList;
    }

    private static List<String> readStringList(Object obj) {
        List<String> out = new ArrayList<>();
        if (obj instanceof List<?> list) {
            for (Object item : list) {
                if (item != null) {
                    String s = String.valueOf(item).trim();
                    if (!s.isEmpty()) {
                        out.add(s);
                    }
                }
            }
        }
        return out;
    }

    private static Map<String, Object> dbStatusToMap(DbStatus st) {
        Map<String, Object> map = new LinkedHashMap<>();
        map.put("configured", st.configured());
        map.put("connected", st.connected());
        map.put("mode", st.mode());
        map.put("databaseName", st.databaseName());
        map.put("targetHost", st.targetHost());
        map.put("message", st.message());
        return map;
    }

    private static List<Map<String, Object>> summariesToList(List<SavedNetworkSummary> summaries) {
        List<Map<String, Object>> list = new ArrayList<>(summaries.size());
        for (SavedNetworkSummary s : summaries) {
            Map<String, Object> item = new LinkedHashMap<>();
            item.put("name", s.name());
            item.put("routeCount", s.routeCount());
            item.put("uniqueStopCount", s.uniqueStopCount());
            item.put("totalStopAppearances", s.totalStopAppearances());
            item.put("inactiveRoutes", s.inactiveRoutes());
            item.put("updatedAt", s.updatedAt());
            list.add(item);
        }
        return list;
    }

    @FunctionalInterface
    private interface GetHandler {
        HttpResult handle();
    }

    @FunctionalInterface
    private interface PostHandler {
        HttpResult handle(String requestBody);
    }

    private static void handleGetOnly(HttpExchange exchange, GetHandler handler) throws IOException {
        if (!"GET".equalsIgnoreCase(exchange.getRequestMethod())) {
            sendResult(exchange, jsonResponse(405, Map.of("ok", false, "error", "Method not allowed")));
            return;
        }
        sendResult(exchange, handler.handle());
    }

    private static void handlePostOnly(HttpExchange exchange, PostHandler handler) throws IOException {
        if (!"POST".equalsIgnoreCase(exchange.getRequestMethod())) {
            sendResult(exchange, jsonResponse(405, Map.of("ok", false, "error", "Method not allowed")));
            return;
        }
        sendResult(exchange, handler.handle(readRequestBody(exchange)));
    }

    private Map<String, Object> buildStatePayload(
            NetworkSession session, Map<String, String> suggestedQuery) {
        TransitNetwork net = session.network();
        Map<String, Object> payload = new LinkedHashMap<>();
        payload.put("ok", true);
        payload.put("savedName", session.savedName());
        payload.put("inactiveRoutes", session.inactiveRoutes());
        payload.put("routeCount", net.getRouteCount());
        payload.put("uniqueStopCount", net.getUniqueStopCount());
        payload.put("totalStopAppearances", net.getTotalStopAppearances());
        payload.put("buildTimeMs", session.buildTimeMs());
        payload.put("rawText", session.rawText());
        payload.put("dbStatus", dbStatusToMap(store.getStatus()));

        List<Map<String, Object>> routeList = new ArrayList<>(net.getRouteCount());
        for (Route r : net.getRoutes()) {
            Map<String, Object> rMap = new LinkedHashMap<>();
            rMap.put("name", r.getName());
            rMap.put("stops", r.getRawStops());
            routeList.add(rMap);
        }
        payload.put("routes", routeList);
        payload.put("stops", net.getAllStopNames());
        if (suggestedQuery != null) {
            payload.put("suggestedQuery", suggestedQuery);
        }
        return payload;
    }

    private static String formatCanonicalRaw(TransitNetwork net) {
        StringBuilder sb = new StringBuilder();
        List<Route> routes = net.getRoutes();
        for (int i = 0; i < routes.size(); i++) {
            Route r = routes.get(i);
            sb.append(r.getName()).append(" = [")
                    .append(String.join(", ", r.getRawStops()))
                    .append(']');
            if (i < routes.size() - 1) {
                sb.append('\n');
            }
        }
        return sb.toString();
    }

    private record PresetBundle(
            String rawText,
            List<RouteDefinition> definitions,
            Map<String, String> suggestedQuery) {}

    private static PresetBundle loadPreset(String preset) {
        return switch (preset) {
            case "illustrative" -> new PresetBundle(
                    "R1 = [1, 2, 7]\nR2 = [3, 6, 7]",
                    null,
                    Map.of("source", "1", "destination", "6"));
            case "city", "karnataka" -> new PresetBundle(
                    DEFAULT_KARNATAKA_RAW.trim(),
                    null,
                    Map.of("source", "Bengaluru", "destination", "Hubballi"));
            case "bengaluru" -> new PresetBundle(
                    BENGALURU_LOCAL_RAW.trim(),
                    null,
                    Map.of("source", "Bommanahalli", "destination", "Kempegowda Airport"));
            case "min_bus_vs_stops" -> new PresetBundle(
                    """
                    # Demonstrates why minimum buses != minimum stops
                    Hop1 = [A, M]
                    Hop2 = [M, N]
                    Hop3 = [N, Z]
                    LongSingleBus = [A, S1, S2, S3, S4, S5, Z]
                    """.trim(),
                    null,
                    Map.of("source", "A", "destination", "Z"));
            case "disconnected" -> new PresetBundle(
                    """
                    # Disconnected components + single-stop route
                    North1 = [N1, N2, N3]
                    North2 = [N3, N4]
                    South1 = [S1, S2]
                    South2 = [S2, S3]
                    Solo   = [IsolatedStop]
                    """.trim(),
                    null,
                    Map.of("source", "N1", "destination", "S3"));
            case "overlapping" -> {
                List<RouteDefinition> defs = new ArrayList<>();
                List<String> hubs = new ArrayList<>(20);
                for (int h = 0; h < 20; h++) {
                    hubs.add("H" + h);
                }
                defs.add(new RouteDefinition("StartBridge", List.of("START", "H0")));
                for (int i = 0; i < 40; i++) {
                    List<String> stops = new ArrayList<>(21);
                    stops.addAll(hubs);
                    if (i == 39) {
                        stops.add("GOAL");
                    }
                    defs.add(new RouteDefinition("Overlap" + i, stops));
                }
                defs.add(new RouteDefinition("DetourFinal", List.of("H19", "GOAL")));
                yield new PresetBundle(
                        formatDefsPreview(defs),
                        defs,
                        Map.of("source", "START", "destination", "GOAL"));
            }
            case "max_scale" -> {
                int routeCount = 400;
                int stopsPerRoute = 100;
                List<RouteDefinition> defs = new ArrayList<>(routeCount);
                for (int r = 0; r < routeCount; r++) {
                    List<String> stops = new ArrayList<>(stopsPerRoute);
                    int base = r * 50;
                    for (int k = 0; k < stopsPerRoute; k++) {
                        stops.add("S" + (base + k));
                    }
                    defs.add(new RouteDefinition("R" + r, stops));
                }
                StringBuilder preview = new StringBuilder();
                preview.append("# Generated Max-Scope Stress Network: 400 routes, 40,000 stop appearances\n");
                for (int i = 0; i < 5; i++) {
                    preview.append(defs.get(i).name()).append(" = [")
                            .append(String.join(", ", defs.get(i).stops().subList(0, 6)))
                            .append(", ... (100 stops)]\n");
                }
                preview.append("# ... 395 more overlapping routes up to R399 (stop S20049)");
                yield new PresetBundle(
                        preview.toString(),
                        defs,
                        Map.of("source", "S0", "destination", "S20049"));
            }
            default -> throw new IllegalArgumentException("Unknown preset: " + preset);
        };
    }

    private static String formatDefsPreview(List<RouteDefinition> defs) {
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < defs.size(); i++) {
            RouteDefinition d = defs.get(i);
            sb.append(d.name()).append(" = [").append(String.join(", ", d.stops())).append(']');
            if (i < defs.size() - 1) {
                sb.append('\n');
            }
        }
        return sb.toString();
    }

    private static String readRequestBody(HttpExchange exchange) throws IOException {
        try (InputStream is = exchange.getRequestBody()) {
            return new String(is.readAllBytes(), StandardCharsets.UTF_8);
        }
    }

    private static HttpResult jsonResponse(int status, Map<String, Object> payload) {
        return textResponse(status, "application/json; charset=utf-8", JsonCodec.stringify(payload));
    }

    private static HttpResult textResponse(int status, String contentType, String body) {
        return new HttpResult(status, contentType, body.getBytes(StandardCharsets.UTF_8));
    }

    private static void sendResult(HttpExchange exchange, HttpResult result) throws IOException {
        exchange.getResponseHeaders().set("Content-Type", result.contentType());
        exchange.getResponseHeaders().set("Cache-Control", "no-store");
        exchange.sendResponseHeaders(result.status(), result.body().length);
        try (OutputStream os = exchange.getResponseBody()) {
            os.write(result.body());
        }
    }

    private static String contentTypeFor(String path) {
        if (path.endsWith(".html")) {
            return "text/html; charset=utf-8";
        }
        if (path.endsWith(".css")) {
            return "text/css; charset=utf-8";
        }
        if (path.endsWith(".js")) {
            return "application/javascript; charset=utf-8";
        }
        if (path.endsWith(".json")) {
            return "application/json; charset=utf-8";
        }
        return "application/octet-stream";
    }
}
