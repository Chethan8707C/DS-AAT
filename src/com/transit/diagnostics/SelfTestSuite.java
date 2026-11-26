package com.transit.diagnostics;

import com.transit.cli.JourneyCli;
import com.transit.core.JourneyPlanner;
import com.transit.core.JourneyPlanner.StopPathComparison;
import com.transit.core.TransitNetwork;
import com.transit.core.TransitNetwork.RouteDefinition;
import com.transit.io.NetworkParser;
import com.transit.model.JourneyResult;

import java.io.ByteArrayOutputStream;
import java.io.PrintStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

/**
 * Shared diagnostic test suite covering correctness, route closures,
 * disconnected networks, heavily overlapping networks, scale limits (400 routes /
 * 40,000 stop appearances), parser formats, and CLI modes.
 */
public final class SelfTestSuite {

    public record TestOutcome(
            String name,
            String category,
            boolean passed,
            double durationMs,
            String errorMessage) {}

    public record SuiteReport(
            int passedCount,
            int failedCount,
            double totalDurationMs,
            List<TestOutcome> outcomes) {}

    @FunctionalInterface
    private interface TestCase {
        void run() throws Exception;
    }

    private SelfTestSuite() {}

    public static SuiteReport runAll() {
        List<TestOutcome> outcomes = new ArrayList<>();
        long suiteStart = System.nanoTime();

        execute(outcomes, "illustrativeExample", "Core", SelfTestSuite::testIllustrativeExample);
        execute(outcomes, "sourceEqualsDestinationZeroBus", "Core", SelfTestSuite::testSourceEqualsDestination);
        execute(outcomes, "directSingleBusAndReverseOrder", "Core", SelfTestSuite::testDirectSingleBusAndReverseOrder);
        execute(outcomes, "minimumBusesOverMinimumStops", "Optimality", SelfTestSuite::testMinimumBusesOverMinimumStops);
        execute(outcomes, "repeatedQueriesAndClosureStateIsolation", "Closures", SelfTestSuite::testRepeatedQueriesAndClosures);
        execute(outcomes, "disconnectedAndEdgeCaseNetworks", "Disconnected", SelfTestSuite::testDisconnectedAndEdgeCases);
        execute(outcomes, "duplicateStopsAndUnknownStopsOrInactiveRoutes", "EdgeCases", SelfTestSuite::testDuplicatesAndUnknowns);
        execute(outcomes, "heavilyOverlappingNetworkPerformance", "Overlapping", SelfTestSuite::testHeavilyOverlappingNetwork);
        execute(outcomes, "maxScope400Routes40000StopAppearances", "ScaleLimit", SelfTestSuite::testMaxScopeScaleAndRepeatedQueries);
        execute(outcomes, "networkParserFormatsAndValidation", "Parser", SelfTestSuite::testNetworkParser);
        execute(outcomes, "cliEndToEndModes", "CLI", SelfTestSuite::testCliExecution);

        int passed = 0;
        int failed = 0;
        for (TestOutcome o : outcomes) {
            if (o.passed()) {
                passed++;
            } else {
                failed++;
            }
        }
        double totalMs = (System.nanoTime() - suiteStart) / 1_000_000.0;
        return new SuiteReport(passed, failed, totalMs, List.copyOf(outcomes));
    }

    private static void execute(
            List<TestOutcome> outcomes, String name, String category, TestCase tc) {
        long start = System.nanoTime();
        try {
            tc.run();
            double ms = (System.nanoTime() - start) / 1_000_000.0;
            outcomes.add(new TestOutcome(name, category, true, ms, ""));
        } catch (Throwable t) {
            double ms = (System.nanoTime() - start) / 1_000_000.0;
            outcomes.add(new TestOutcome(
                    name,
                    category,
                    false,
                    ms,
                    t.getClass().getSimpleName() + ": " + t.getMessage()));
        }
    }

    private static void testIllustrativeExample() {
        TransitNetwork network = NetworkParser.parseNetwork("R1=[1,2,7], R2=[3,6,7]");
        JourneyPlanner planner = new JourneyPlanner(network);

        JourneyResult r1 = planner.findMinBusJourney("1", "6");
        assertTrue(r1.isReachable(), "Expected reachable journey from 1 to 6");
        assertEquals(2, r1.getBusCount(), "Expected 2 buses");
        assertEquals(List.of("R1", "R2"), r1.getRoutesUsed(), "Expected ordered routes R1, R2");
        assertEquals(List.of("7"), r1.getTransferStops(), "Expected transfer at stop 7");
        assertEquals(2, r1.getLegs().size(), "Expected 2 journey legs");
        assertEquals("1", r1.getLegs().get(0).boardStop(), "Leg 1 board stop");
        assertEquals("7", r1.getLegs().get(0).alightStop(), "Leg 1 alight stop");
        assertEquals("7", r1.getLegs().get(1).boardStop(), "Leg 2 board stop");
        assertEquals("6", r1.getLegs().get(1).alightStop(), "Leg 2 alight stop");

        JourneyResult r2Closed = planner.findMinBusJourney("1", "6", List.of("R2"));
        assertFalse(r2Closed.isReachable(), "Expected no journey when R2 is inactive");
        assertEquals(-1, r2Closed.getBusCount(), "Unreachable bus count should be -1");
        assertTrue(r2Closed.formatReadable().contains("No journey exists"), "Readable closure output");
    }

    private static void testSourceEqualsDestination() {
        TransitNetwork network = NetworkParser.parseNetwork("R1=[1,2,7], R2=[3,6,7]");
        JourneyPlanner planner = new JourneyPlanner(network);

        JourneyResult sameExisting = planner.findMinBusJourney("1", "1");
        assertTrue(sameExisting.isReachable(), "Source == destination must be reachable");
        assertEquals(0, sameExisting.getBusCount(), "Zero-bus journey expected");
        assertEquals(List.of(), sameExisting.getRoutesUsed(), "No routes used for 0-bus journey");
        assertEquals(List.of(), sameExisting.getTransferStops(), "No transfers for 0-bus journey");

        JourneyResult sameAllInactive = planner.findMinBusJourney("1", "1", List.of("R1", "R2"));
        assertTrue(sameAllInactive.isReachable(), "Zero-bus journey should still succeed if routes inactive");
        assertEquals(0, sameAllInactive.getBusCount(), "Zero-bus count even when routes disabled");

        JourneyResult sameUnknownStop = planner.findMinBusJourney("999", "999");
        assertTrue(sameUnknownStop.isReachable(), "Treat source == destination as zero-bus journey");
        assertEquals(0, sameUnknownStop.getBusCount(), "Zero-bus count for identical source and destination");
    }

    private static void testDirectSingleBusAndReverseOrder() {
        TransitNetwork network = NetworkParser.parseNetwork("R1=[1,2,7], R2=[3,6,7]");
        JourneyPlanner planner = new JourneyPlanner(network);

        JourneyResult direct = planner.findMinBusJourney("7", "3");
        assertTrue(direct.isReachable(), "Expected 1-bus journey on R2");
        assertEquals(1, direct.getBusCount(), "Expected 1 bus");
        assertEquals(List.of("R2"), direct.getRoutesUsed(), "Expected R2");
        assertEquals(List.of(), direct.getTransferStops(), "Expected zero transfers");
    }

    private static void testMinimumBusesOverMinimumStops() {
        String input = """
                Hop1 = [A, M]
                Hop2 = [M, N]
                Hop3 = [N, Z]
                LongSingleBus = [A, S1, S2, S3, S4, S5, Z]
                """;
        TransitNetwork network = NetworkParser.parseNetwork(input);
        JourneyPlanner planner = new JourneyPlanner(network);

        JourneyResult res = planner.findMinBusJourney("A", "Z");
        assertTrue(res.isReachable(), "Expected journey via LongSingleBus");
        assertEquals(1, res.getBusCount(), "Must choose 1 bus over 3-bus/3-hop path");
        assertEquals(List.of("LongSingleBus"), res.getRoutesUsed(), "Must select LongSingleBus");

        StopPathComparison minStops = planner.findMinStopPathForComparison("A", "Z", List.of());
        assertTrue(minStops.reachable(), "Min-stop comparison should find path");
        assertEquals(3, minStops.stopHops(), "Min-stop path has 3 stop hops");
        assertEquals(3, minStops.busesUsed(), "Min-stop path uses 3 buses vs 1 bus");

        JourneyResult fallback = planner.findMinBusJourney("A", "Z", List.of("LongSingleBus"));
        assertTrue(fallback.isReachable(), "Fallback 3-bus path should exist");
        assertEquals(3, fallback.getBusCount(), "Fallback should take 3 buses");
        assertEquals(List.of("Hop1", "Hop2", "Hop3"), fallback.getRoutesUsed(), "Fallback route order");
        assertEquals(List.of("M", "N"), fallback.getTransferStops(), "Fallback transfer stops");
    }

    private static void testRepeatedQueriesAndClosures() {
        String input = """
                R1 = [A, B, C]
                R2 = [C, D, E]
                R3 = [A, X, E]
                R4 = [B, Y, D]
                R5 = [D, Z, E]
                """;
        TransitNetwork network = NetworkParser.parseNetwork(input);
        JourneyPlanner planner = new JourneyPlanner(network);

        JourneyResult q1 = planner.findMinBusJourney("A", "E");
        assertEquals(1, q1.getBusCount(), "Query 1 should take 1 bus via R3");
        assertEquals(List.of("R3"), q1.getRoutesUsed(), "Query 1 route");

        JourneyResult q2 = planner.findMinBusJourney("A", "E", List.of("R3"));
        assertEquals(2, q2.getBusCount(), "Query 2 should take 2 buses via R1 -> R2");
        assertEquals(List.of("R1", "R2"), q2.getRoutesUsed(), "Query 2 routes");
        assertEquals(List.of("C"), q2.getTransferStops(), "Query 2 transfer at C");

        JourneyResult q3 = planner.findMinBusJourney("A", "E", List.of("R3", "R2"));
        assertEquals(3, q3.getBusCount(), "Query 3 should take 3 buses via R1 -> R4 -> R5");
        assertEquals(List.of("R1", "R4", "R5"), q3.getRoutesUsed(), "Query 3 routes");
        assertEquals(List.of("B", "D"), q3.getTransferStops(), "Query 3 transfers at B, D");

        JourneyResult q4 = planner.findMinBusJourney("A", "E");
        assertEquals(1, q4.getBusCount(), "Repeated query must remain unaffected by earlier closures");
        assertEquals(List.of("R3"), q4.getRoutesUsed(), "Query 4 route");
    }

    private static void testDisconnectedAndEdgeCases() {
        String input = """
                Comp1A = [1, 2, 3]
                Comp1B = [3, 4]
                Comp2A = [10, 11]
                Comp2B = [11, 12]
                EmptyRoute = []
                SingleStop = [99]
                """;
        TransitNetwork network = NetworkParser.parseNetwork(input);
        JourneyPlanner planner = new JourneyPlanner(network);

        JourneyResult inside1 = planner.findMinBusJourney("1", "4");
        assertTrue(inside1.isReachable(), "Component 1 should be internally connected");
        assertEquals(2, inside1.getBusCount(), "1 -> 4 needs 2 buses");

        JourneyResult inside2 = planner.findMinBusJourney("10", "12");
        assertTrue(inside2.isReachable(), "Component 2 should be internally connected");
        assertEquals(2, inside2.getBusCount(), "10 -> 12 needs 2 buses");

        JourneyResult cross = planner.findMinBusJourney("1", "12");
        assertFalse(cross.isReachable(), "Cross-component query must be unreachable");

        JourneyResult isolated = planner.findMinBusJourney("99", "1");
        assertFalse(isolated.isReachable(), "Single-stop isolated route must be unreachable to 1");
        JourneyResult isolatedSelf = planner.findMinBusJourney("99", "99");
        assertTrue(isolatedSelf.isReachable(), "99 -> 99 must be 0-bus journey");
        assertEquals(0, isolatedSelf.getBusCount(), "99 -> 99 bus count");
    }

    private static void testDuplicatesAndUnknowns() {
        TransitNetwork network = NetworkParser.parseNetwork("R1=[1,2,7,1,2], R2=[7,8]");
        JourneyPlanner planner = new JourneyPlanner(network);

        JourneyResult ok = planner.findMinBusJourney("1", "8", List.of("NON_EXISTENT_ROUTE"));
        assertTrue(ok.isReachable(), "Unknown inactive route should be ignored gracefully");
        assertEquals(2, ok.getBusCount(), "Expected 2 buses despite duplicate stops in R1");
        assertEquals(List.of("NON_EXISTENT_ROUTE"), ok.getUnknownInactiveRoutes(), "Tracks unknown route");

        JourneyResult unknownStop = planner.findMinBusJourney("1", "MISSING_STOP");
        assertFalse(unknownStop.isReachable(), "Missing destination stop should be unreachable");
    }

    private static void testHeavilyOverlappingNetwork() {
        List<RouteDefinition> defs = new ArrayList<>();
        List<String> sharedHubs = new ArrayList<>(100);
        for (int h = 0; h < 100; h++) {
            sharedHubs.add("H" + h);
        }

        defs.add(new RouteDefinition("StartBridge", List.of("START", "H0")));
        for (int i = 0; i < 200; i++) {
            List<String> stops = new ArrayList<>(101);
            stops.addAll(sharedHubs);
            if (i == 199) {
                stops.add("GOAL");
            }
            defs.add(new RouteDefinition("Overlap" + i, stops));
        }
        defs.add(new RouteDefinition("DetourFinal", List.of("H99", "GOAL")));

        TransitNetwork network = TransitNetwork.fromDefinitions(defs);
        JourneyPlanner planner = new JourneyPlanner(network);

        JourneyResult directOverlap = planner.findMinBusJourney("START", "GOAL");
        assertTrue(directOverlap.isReachable(), "Should cross heavily overlapping hub network");
        assertEquals(2, directOverlap.getBusCount(), "START -> H0 -> GOAL takes 2 buses");
        assertEquals(List.of("StartBridge", "Overlap199"), directOverlap.getRoutesUsed(), "Optimal 2-bus path");

        JourneyResult rerouted = planner.findMinBusJourney("START", "GOAL", List.of("Overlap199"));
        assertTrue(rerouted.isReachable(), "Should reroute via DetourFinal");
        assertEquals(3, rerouted.getBusCount(), "Rerouted path takes 3 buses");
        assertTrue(rerouted.getQueryTimeNanos() < 100_000_000L, "Heavily overlapping query should be < 100 ms");
    }

    private static void testMaxScopeScaleAndRepeatedQueries() {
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

        long buildStart = System.nanoTime();
        TransitNetwork network = TransitNetwork.fromDefinitions(defs);
        long buildTimeMs = (System.nanoTime() - buildStart) / 1_000_000L;

        assertEquals(400, network.getRouteCount(), "Max scope 400 routes");
        assertEquals(40_000, network.getTotalStopAppearances(), "Max scope 40,000 stop appearances");

        JourneyPlanner planner = new JourneyPlanner(network);
        String firstStop = "S0";
        String lastStop = "S" + ((routeCount - 1) * 50 + stopsPerRoute - 1);

        long queryBatchStart = System.nanoTime();
        JourneyResult fullTraverse = planner.findMinBusJourney(firstStop, lastStop);
        assertTrue(fullTraverse.isReachable(), "Full 400-route chain must be reachable");
        assertEquals(400, fullTraverse.getBusCount(), "400-route overlapping chain requires 400 buses");

        for (int i = 0; i < 49; i++) {
            if (i % 2 == 0) {
                JourneyResult sub = planner.findMinBusJourney("S0", "S" + (1000 + i));
                assertTrue(sub.isReachable(), "Repeated sub-query reachable");
            } else {
                JourneyResult broken = planner.findMinBusJourney(firstStop, lastStop, List.of("R200"));
                assertFalse(broken.isReachable(), "Breaking R200 disconnects chain");
            }
        }
        long queryBatchMs = (System.nanoTime() - queryBatchStart) / 1_000_000L;
        assertTrue(buildTimeMs < 2000, "Build time should be well under 2s, was " + buildTimeMs + "ms");
        assertTrue(queryBatchMs < 2000, "50 worst-case queries should finish well under 2s, was " + queryBatchMs + "ms");
    }

    private static void testNetworkParser() {
        TransitNetwork inline = NetworkParser.parseNetwork("R1=[1,2,7], R2=[3,6,7]");
        assertEquals(2, inline.getRouteCount(), "Inline route count");

        String multi = """
                # City routes
                500D: Silk Board, BTM Layout, Jayadeva
                G-4 -> "Majestic" -> "Jayadeva" -> "Bannerghatta"
                """;
        TransitNetwork named = NetworkParser.parseNetwork(multi);
        assertEquals(2, named.getRouteCount(), "Named route count");
        JourneyPlanner planner = new JourneyPlanner(named);
        JourneyResult res = planner.findMinBusJourney("Silk Board", "Majestic");
        assertTrue(res.isReachable(), "Should connect named stops with spaces");
        assertEquals(2, res.getBusCount(), "Should take 2 buses");
        assertEquals(List.of("Jayadeva"), res.getTransferStops(), "Transfer at Jayadeva");

        String json = """
                {
                  "routes": {
                    "A1": [1, 2, 3],
                    "B2": ["3", "4", "5"]
                  }
                }
                """;
        TransitNetwork jsonNet = NetworkParser.parseNetwork(json);
        assertEquals(2, jsonNet.getRouteCount(), "JSON route count");
        assertTrue(new JourneyPlanner(jsonNet).findMinBusJourney("1", "5").isReachable(), "JSON connectivity");

        boolean threwDuplicate = false;
        try {
            NetworkParser.parseNetwork("R1=[1,2], R1=[3,4]");
        } catch (IllegalArgumentException expected) {
            threwDuplicate = true;
        }
        assertTrue(threwDuplicate, "Duplicate route names must throw IllegalArgumentException");
    }

    private static void testCliExecution() throws Exception {
        Path tempDir = Files.createTempDirectory("transit-cli-test");
        Path netFile = tempDir.resolve("net.txt");
        Path queryFile = tempDir.resolve("queries.txt");
        Files.writeString(netFile, "R1=[1,2,7]\nR2=[3,6,7]\n", StandardCharsets.UTF_8);
        Files.writeString(queryFile, "1 -> 6\n1 -> 6 | inactive: R2\n1 -> 1\n", StandardCharsets.UTF_8);

        PrintStream origOut = System.out;
        ByteArrayOutputStream baos = new ByteArrayOutputStream();
        try {
            System.setOut(new PrintStream(baos, true, StandardCharsets.UTF_8));
            int code1 = new JourneyCli().run(new String[]{
                    "--network", netFile.toString(),
                    "--from", "1",
                    "--to", "6",
                    "--compare-stops"
            });
            assertEquals(0, code1, "CLI single query exit code");

            int code2 = new JourneyCli().run(new String[]{
                    "--network", netFile.toString(),
                    "--queries", queryFile.toString()
            });
            assertEquals(0, code2, "CLI batch queries exit code");

            int code3 = new JourneyCli().run(new String[]{"--demo"});
            assertEquals(0, code3, "CLI demo exit code");
        } finally {
            System.setOut(origOut);
            Files.deleteIfExists(netFile);
            Files.deleteIfExists(queryFile);
            Files.deleteIfExists(tempDir);
        }

        String out = baos.toString(StandardCharsets.UTF_8);
        assertTrue(out.contains("Ordered routes: R1 -> R2"), "CLI output contains R1 -> R2");
        assertTrue(out.contains("No journey exists."), "CLI output handles inactive R2");
        assertTrue(out.contains("0 buses (zero-bus journey)"), "CLI output handles zero-bus journey");
        assertTrue(out.contains("ExpressLine"), "CLI demo ran Min-Buses vs Min-Stops");
    }

    private static void assertTrue(boolean condition, String message) {
        if (!condition) {
            throw new AssertionError(message);
        }
    }

    private static void assertFalse(boolean condition, String message) {
        if (condition) {
            throw new AssertionError(message);
        }
    }

    private static void assertEquals(Object expected, Object actual, String message) {
        if (expected == null ? actual != null : !expected.equals(actual)) {
            throw new AssertionError(message + " (expected=" + expected + ", actual=" + actual + ")");
        }
    }
}
