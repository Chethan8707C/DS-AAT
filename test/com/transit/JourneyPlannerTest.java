package com.transit;

import com.transit.config.EnvConfig;
import com.transit.diagnostics.SelfTestSuite;
import com.transit.diagnostics.SelfTestSuite.SuiteReport;
import com.transit.diagnostics.SelfTestSuite.TestOutcome;
import com.transit.io.JsonCodec;
import com.transit.web.JourneyWebServer;
import com.transit.web.JourneyWebServer.HttpResult;

import java.nio.file.Path;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * CLI entry point for running the shared automated test suite plus Web API &amp; static asset tests.
 */
public final class JourneyPlannerTest {

    public static void main(String[] args) {
        SuiteReport report = SelfTestSuite.runAll();
        int passed = report.passedCount();
        int failed = report.failedCount();

        for (TestOutcome outcome : report.outcomes()) {
            if (outcome.passed()) {
                System.out.printf(
                        Locale.ROOT,
                        "[PASS] %-46s (%.2f ms)%n",
                        outcome.name(),
                        outcome.durationMs());
            } else {
                System.out.printf(
                        "[FAIL] %s: %s%n",
                        outcome.name(),
                        outcome.errorMessage());
            }
        }

        long webStart = System.nanoTime();
        try {
            testWebServerHandlersAndAssets();
            double webMs = (System.nanoTime() - webStart) / 1_000_000.0;
            passed++;
            System.out.printf(Locale.ROOT, "[PASS] %-46s (%.2f ms)%n", "webServerApiAndStaticAssets", webMs);
        } catch (Throwable t) {
            failed++;
            System.out.printf("[FAIL] webServerApiAndStaticAssets: %s%n", t.getMessage());
            t.printStackTrace(System.out);
        }

        System.out.printf(
                Locale.ROOT,
                "%nSummary: %d passed, %d failed (total %d)%n",
                passed,
                failed,
                passed + failed);
        if (failed > 0) {
            System.exit(1);
        }
    }

    private static void testWebServerHandlersAndAssets() {
        JourneyWebServer server = new JourneyWebServer(Path.of("web"), null, null);

        // Static assets & path-traversal check
        HttpResult html = server.resolveStatic("/");
        if (html.status() != 200 || !html.bodyAsString().contains("Transit Route Planner")) {
            throw new AssertionError("Expected 200 HTML response for /");
        }
        HttpResult leafletCss = server.resolveStatic("/vendor/leaflet/leaflet.css");
        HttpResult leafletJs = server.resolveStatic("/vendor/leaflet/leaflet.js");
        if (leafletCss.status() != 200 || leafletJs.status() != 200) {
            throw new AssertionError("Expected 200 for local Leaflet assets");
        }
        HttpResult css = server.resolveStatic("/styles.css");
        HttpResult js = server.resolveStatic("/app.js");
        if (css.status() != 200 || js.status() != 200) {
            throw new AssertionError("Expected 200 for /styles.css and /app.js");
        }
        HttpResult blockedTraversal = server.resolveStatic("/../README.md");
        if (blockedTraversal.status() != 404) {
            throw new AssertionError("Path traversal outside web root must return 404");
        }

        // Update network via raw text
        HttpResult setNet = server.apiSetNetwork("{\"raw\":\"R1=[1,2,7], R2=[3,6,7]\"}");
        Map<String, Object> netJson = JsonCodec.parseObject(setNet.bodyAsString());
        if (setNet.status() != 200 || !"2".equals(String.valueOf(netJson.get("routeCount")))) {
            throw new AssertionError("Expected 2 routes after apiSetNetwork");
        }

        // Query active network
        HttpResult q1Resp = server.apiQuery("{\"source\":\"1\",\"destination\":\"6\",\"inactiveRoutes\":[]}");
        Map<String, Object> q1 = JsonCodec.parseObject(q1Resp.bodyAsString());
        if (!Boolean.TRUE.equals(q1.get("reachable")) || !"2".equals(String.valueOf(q1.get("busCount")))) {
            throw new AssertionError("Expected 2-bus reachable query, got: " + q1Resp.bodyAsString());
        }

        // Query with R2 closed
        HttpResult q2Resp = server.apiQuery("{\"source\":\"1\",\"destination\":\"6\",\"inactiveRoutes\":[\"R2\"]}");
        Map<String, Object> q2 = JsonCodec.parseObject(q2Resp.bodyAsString());
        if (!Boolean.FALSE.equals(q2.get("reachable"))) {
            throw new AssertionError("Expected unreachable when R2 inactive");
        }

        // Modify routes structurally (adding R3=[1,6]) and re-query
        HttpResult modNet = server.apiSetNetwork(
                "{\"routes\":[{\"name\":\"R1\",\"stops\":[\"1\",\"2\",\"7\"]},"
                        + "{\"name\":\"R2\",\"stops\":[\"3\",\"6\",\"7\"]},"
                        + "{\"name\":\"R3\",\"stops\":[\"1\",\"6\"]}]}");
        if (modNet.status() != 200) {
            throw new AssertionError("Expected 200 when modifying routes structurally");
        }
        HttpResult q3Resp = server.apiQuery("{\"source\":\"1\",\"destination\":\"6\",\"inactiveRoutes\":[]}");
        Map<String, Object> q3 = JsonCodec.parseObject(q3Resp.bodyAsString());
        if (!"1".equals(String.valueOf(q3.get("busCount")))) {
            throw new AssertionError("Expected 1 bus via newly added R3, got: " + q3Resp.bodyAsString());
        }

        // Karnataka preset: verify alternatives & reachability across all 31 districts + neighboring states
        HttpResult karnatakaPreset = server.apiApplyPreset("{\"preset\":\"karnataka\"}");
        if (karnatakaPreset.status() != 200) {
            throw new AssertionError("Expected 200 on karnataka preset");
        }
        HttpResult altResp = server.apiQuery("{\"source\":\"Bengaluru\",\"destination\":\"Hubballi\",\"inactiveRoutes\":[]}");
        Map<String, Object> altJson = JsonCodec.parseObject(altResp.bodyAsString());
        List<?> alts = (List<?>) altJson.get("alternatives");
        String altBody = altResp.bodyAsString();
        if (alts == null || alts.size() < 3 || !altBody.contains("KSRTC-Malnad-Express") || !altBody.contains("Chitradurga")) {
            throw new AssertionError("Expected Karnataka alternatives including KSRTC-Malnad-Express and Chitradurga: " + altBody);
        }

        List<String> mustReachFromBengaluru = List.of(
                "Bagalkot", "Ballari", "Belagavi", "Bengaluru", "Devanahalli", "Bidar",
                "Chamarajanagar", "Chikkaballapur", "Chikkamagaluru", "Chitradurga",
                "Mangaluru", "Davangere", "Dharwad", "Gadag", "Hassan", "Haveri",
                "Kalaburagi", "Madikeri", "Kolar", "Koppal", "Mandya", "Mysuru",
                "Raichur", "Ramanagara", "Shivamogga", "Tumakuru", "Udupi", "Karwar",
                "Vijayapura", "Hosapete", "Yadgir",
                "Bommanahalli", "DSCE Campus", "Whitefield", "Puttur", "Kundapura",
                "Gokarna", "Sringeri", "Tiptur", "Gokak", "Hampi", "Basavakalyan",
                "Mumbai", "Pune", "Panaji", "Hyderabad", "Tirupati", "Chennai", "Coimbatore", "Kochi", "Kozhikode");
        for (String target : mustReachFromBengaluru) {
            HttpResult r = server.apiQuery(
                    "{\"source\":\"Bengaluru\",\"destination\":\"" + target + "\",\"inactiveRoutes\":[],\"logToDb\":false}");
            Map<String, Object> rJson = JsonCodec.parseObject(r.bodyAsString());
            if (!Boolean.TRUE.equals(rJson.get("reachable"))) {
                throw new AssertionError("Expected Bengaluru to reach " + target + ", got: " + r.bodyAsString());
            }
        }

        // Bommanahalli -> Hubballi must work seamlessly in 2 buses (BMTC-360B -> KSRTC-Airavat-Hubballi)
        HttpResult bommaHubli = server.apiQuery(
                "{\"source\":\"Bommanahalli\",\"destination\":\"Hubballi\",\"inactiveRoutes\":[],\"logToDb\":false}");
        Map<String, Object> bhJson = JsonCodec.parseObject(bommaHubli.bodyAsString());
        if (!Boolean.TRUE.equals(bhJson.get("reachable")) || !"2".equals(String.valueOf(bhJson.get("busCount")))) {
            throw new AssertionError("Expected Bommanahalli -> Hubballi in 2 buses, got: " + bommaHubli.bodyAsString());
        }

        // Kengeri -> Domlur inside Bengaluru must stay within the city (2 buses, zero Kanakapura detour)
        HttpResult kengeriDomlur = server.apiQuery(
                "{\"source\":\"Kengeri\",\"destination\":\"Domlur\",\"inactiveRoutes\":[],\"logToDb\":false}");
        String kdBody = kengeriDomlur.bodyAsString();
        Map<String, Object> kdJson = JsonCodec.parseObject(kdBody);
        if (!Boolean.TRUE.equals(kdJson.get("reachable"))
                || !"2".equals(String.valueOf(kdJson.get("busCount")))
                || kdBody.contains("Kanakapura")) {
            throw new AssertionError("Expected Kengeri -> Domlur in 2 buses with zero Kanakapura detour, got: " + kdBody);
        }

        // Bengaluru local preset must also work cleanly
        HttpResult bengaluruPreset = server.apiApplyPreset("{\"preset\":\"bengaluru\"}");
        if (bengaluruPreset.status() != 200) {
            throw new AssertionError("Expected 200 on bengaluru preset");
        }
        HttpResult bResp = server.apiQuery("{\"source\":\"Bommanahalli\",\"destination\":\"Kempegowda Airport\",\"inactiveRoutes\":[]}");
        if (!bResp.bodyAsString().contains("BMTC-KIA-7A")) {
            throw new AssertionError("Expected Bengaluru local direct airport bus BMTC-KIA-7A: " + bResp.bodyAsString());
        }

        // Space-separated bracketed routes without comma
        HttpResult spaceNet = server.apiSetNetwork("{\"raw\":\"R1=[1,2,7] R2=[3,6,7]\"}");
        if (spaceNet.status() != 200) {
            throw new AssertionError("Expected 200 for space-separated bracketed routes: " + spaceNet.bodyAsString());
        }

        // Presets including max_scale (400 routes / 40,000 appearances)
        HttpResult maxPreset = server.apiApplyPreset("{\"preset\":\"max_scale\"}");
        Map<String, Object> maxJson = JsonCodec.parseObject(maxPreset.bodyAsString());
        if (!"400".equals(String.valueOf(maxJson.get("routeCount")))
                || !"40000".equals(String.valueOf(maxJson.get("totalStopAppearances")))) {
            throw new AssertionError("Expected 400 routes / 40,000 appearances preset");
        }

        // Diagnostic test endpoint
        HttpResult testsResp = server.apiRunTests();
        Map<String, Object> testsJson = JsonCodec.parseObject(testsResp.bodyAsString());
        if (!"0".equals(String.valueOf(testsJson.get("failedCount")))) {
            throw new AssertionError("Expected 0 failed tests from apiRunTests");
        }

        // Database persistence endpoints (save -> closures -> reload -> query history -> delete)
        HttpResult saveResp = server.apiDbSaveNetwork(
                "{\"name\":\"TestAtlasNet\",\"raw\":\"R1=[1,2,7], R2=[3,6,7]\",\"inactiveRoutes\":[\"R2\"]}");
        if (saveResp.status() != 200) {
            throw new AssertionError("Expected 200 on apiDbSaveNetwork: " + saveResp.bodyAsString());
        }
        HttpResult listResp = server.apiDbListNetworks();
        Map<String, Object> listJson = JsonCodec.parseObject(listResp.bodyAsString());
        List<?> savedList = (List<?>) listJson.get("networks");
        if (savedList == null || savedList.isEmpty()) {
            throw new AssertionError("Expected saved network in apiDbListNetworks");
        }
        HttpResult closuresResp = server.apiDbUpdateClosures("{\"name\":\"TestAtlasNet\",\"inactiveRoutes\":[]}");
        if (closuresResp.status() != 200) {
            throw new AssertionError("Expected 200 on apiDbUpdateClosures");
        }
        HttpResult loadResp = server.apiDbLoadNetwork("{\"name\":\"TestAtlasNet\"}");
        Map<String, Object> loadJson = JsonCodec.parseObject(loadResp.bodyAsString());
        if (!"TestAtlasNet".equals(loadJson.get("savedName"))) {
            throw new AssertionError("Expected loaded network savedName=TestAtlasNet");
        }
        HttpResult historyResp = server.apiDbHistory();
        Map<String, Object> histJson = JsonCodec.parseObject(historyResp.bodyAsString());
        List<?> histList = (List<?>) histJson.get("history");
        if (histList == null || histList.isEmpty()) {
            throw new AssertionError("Expected logged queries in apiDbHistory");
        }
        HttpResult delResp = server.apiDbDeleteNetwork("{\"name\":\"TestAtlasNet\"}");
        if (delResp.status() != 200) {
            throw new AssertionError("Expected 200 on apiDbDeleteNetwork");
        }

        // EnvConfig URI masking & host extraction
        String masked = EnvConfig.maskUri("mongodb+srv://TEST:Secret123@cluster.example.mongodb.net/");
        if (masked.contains("Secret123") || !masked.contains("TEST:***@")) {
            throw new AssertionError("Password masking failed: " + masked);
        }
        if (!"cluster.example.mongodb.net".equals(
                EnvConfig.extractHost("mongodb+srv://TEST:Secret123@cluster.example.mongodb.net/"))) {
            throw new AssertionError("Host extraction failed");
        }
    }
}
