package com.transit.cli;

import com.transit.config.EnvConfig;
import com.transit.core.JourneyPlanner;
import com.transit.core.JourneyPlanner.StopPathComparison;
import com.transit.core.TransitNetwork;
import com.transit.db.InMemoryNetworkStore;
import com.transit.db.MongoNetworkStore;
import com.transit.db.NetworkStore;
import com.transit.io.NetworkParser;
import com.transit.model.JourneyResult;
import com.transit.model.Route;
import com.transit.web.JourneyWebServer;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

/**
 * CLI and interactive REPL for the Journey Recommendation System.
 */
public final class JourneyCli {

    private JourneyPlanner planner;
    private final Set<String> disabledRoutes = new LinkedHashSet<>();

    public static void main(String[] args) {
        JourneyCli cli = new JourneyCli();
        int exitCode = cli.run(args);
        if (exitCode != 0) {
            System.exit(exitCode);
        }
    }

    public int run(String[] args) {
        if (args.length == 0) {
            runRepl();
            return 0;
        }

        String networkFile = null;
        String inlineRoutes = null;
        String from = null;
        String to = null;
        String queriesFile = null;
        List<String> inactive = new ArrayList<>();
        boolean compareStops = false;
        boolean runDemoFlag = false;
        boolean interactiveFlag = false;
        boolean webFlag = false;
        int webPort = 8080;

        try {
            for (int i = 0; i < args.length; i++) {
                String arg = args[i];
                switch (arg) {
                    case "-h", "--help" -> {
                        printUsage();
                        return 0;
                    }
                    case "--demo" -> runDemoFlag = true;
                    case "-w", "--web" -> {
                        webFlag = true;
                        if (i + 1 < args.length && !args[i + 1].startsWith("-")) {
                            webPort = Integer.parseInt(args[++i]);
                        }
                    }
                    case "-i", "--interactive" -> interactiveFlag = true;
                    case "--compare-stops" -> compareStops = true;
                    case "-n", "--network" -> networkFile = requireNext(args, ++i, arg);
                    case "-r", "--routes" -> inlineRoutes = requireNext(args, ++i, arg);
                    case "-f", "--from" -> from = requireNext(args, ++i, arg);
                    case "-t", "--to" -> to = requireNext(args, ++i, arg);
                    case "-q", "--queries" -> queriesFile = requireNext(args, ++i, arg);
                    case "-x", "--inactive" -> addCommaTokens(inactive, requireNext(args, ++i, arg));
                    default -> {
                        System.err.println("Unknown option: " + arg);
                        printUsage();
                        return 1;
                    }
                }
            }

            if (runDemoFlag) {
                runBuiltInDemo();
                return 0;
            }

            if (networkFile != null && inlineRoutes != null) {
                System.err.println("Error: specify either --network or --routes, not both.");
                return 1;
            }

            if (networkFile != null) {
                loadFromFile(Path.of(networkFile));
            } else if (inlineRoutes != null) {
                loadFromInline(inlineRoutes);
            }

            disabledRoutes.addAll(inactive);

            if (webFlag) {
                TransitNetwork initialNet = planner != null ? planner.getNetwork() : null;
                String initialRaw = null;
                if (networkFile != null) {
                    initialRaw = Files.readString(Path.of(networkFile), StandardCharsets.UTF_8);
                } else if (inlineRoutes != null) {
                    initialRaw = inlineRoutes;
                }
                NetworkStore store = initDatabaseStore();
                JourneyWebServer webServer =
                        new JourneyWebServer(Path.of("web"), initialNet, initialRaw, store);
                Runtime.getRuntime().addShutdownHook(new Thread(() -> {
                    webServer.stop();
                    store.close();
                }));
                int boundPort = webServer.start(webPort);
                System.out.println("Web UI running at http://localhost:" + boundPort);
                System.out.println("Database status: " + store.getStatus().message());
                System.out.println("Press Ctrl+C to stop the server.");
                Thread.currentThread().join();
                return 0;
            }

            if (queriesFile != null) {
                if (planner == null) {
                    System.err.println("Error: load a network via --network or --routes before --queries.");
                    return 1;
                }
                runQueriesFile(Path.of(queriesFile), compareStops);
                return 0;
            }

            if (from != null || to != null) {
                if (planner == null) {
                    System.err.println("Error: load a network via --network or --routes first.");
                    return 1;
                }
                if (from == null || to == null) {
                    System.err.println("Error: both --from and --to are required for a query.");
                    return 1;
                }
                executeAndPrintQuery(from, to, compareStops);
                if (!interactiveFlag) {
                    return 0;
                }
            }

            runRepl();
            return 0;
        } catch (Exception ex) {
            System.err.println("Error: " + ex.getMessage());
            return 1;
        }
    }

    private static NetworkStore initDatabaseStore() {
        EnvConfig config = EnvConfig.load(Path.of(".env"));
        if (!config.hasMongoUri()) {
            return new InMemoryNetworkStore("MONGODB_URI not configured; using in-memory store.");
        }
        try {
            return MongoNetworkStore.connect(config.getMongoUri(), config.getMongoDatabase());
        } catch (Exception ex) {
            System.err.println("Warning: Could not connect to MongoDB ("
                    + EnvConfig.maskUri(config.getMongoUri()) + "): " + ex.getMessage());
            return new InMemoryNetworkStore("MongoDB unreachable: " + ex.getMessage());
        }
    }

    private void loadFromFile(Path path) throws IOException {
        long t0 = System.nanoTime();
        TransitNetwork network = NetworkParser.parseNetworkFromFile(path);
        long elapsed = System.nanoTime() - t0;
        this.planner = new JourneyPlanner(network);
        this.disabledRoutes.clear();
        printNetworkLoaded("Loaded file " + path, elapsed);
    }

    private void loadFromInline(String rawRoutes) {
        long t0 = System.nanoTime();
        TransitNetwork network = NetworkParser.parseNetwork(rawRoutes);
        long elapsed = System.nanoTime() - t0;
        this.planner = new JourneyPlanner(network);
        this.disabledRoutes.clear();
        printNetworkLoaded("Loaded inline network", elapsed);
    }

    private void printNetworkLoaded(String label, long buildNanos) {
        TransitNetwork net = planner.getNetwork();
        System.out.printf(
                "%s: %d routes, %d unique stops, %d stop appearances (indexed once in %.3f ms)%n",
                label,
                net.getRouteCount(),
                net.getUniqueStopCount(),
                net.getTotalStopAppearances(),
                buildNanos / 1_000_000.0);
    }

    private void executeAndPrintQuery(String src, String dst, boolean compareStops) {
        JourneyResult result = planner.findMinBusJourney(src, dst, disabledRoutes);
        System.out.println(result.formatReadable());
        if (compareStops) {
            printComparison(src, dst, result);
        }
    }

    private void printComparison(String src, String dst, JourneyResult minBusResult) {
        StopPathComparison minStop =
                planner.findMinStopPathForComparison(src, dst, disabledRoutes);
        System.out.println("--- Minimum Buses vs Minimum Stops Comparison ---");
        if (!minBusResult.isReachable() || !minStop.reachable()) {
            System.out.println("Destination is unreachable under active routes.");
            return;
        }
        if (minBusResult.getBusCount() == 0) {
            System.out.println("Both report 0 buses and 0 hops (source equals destination).");
            return;
        }
        System.out.printf(
                "Min-Bus Journey : %d bus(es) via [%s]%n",
                minBusResult.getBusCount(),
                String.join(" -> ", minBusResult.getRoutesUsed()));
        System.out.printf(
                "Min-Stop Path   : %d stop hop(s) (%d stops: %s), requiring %d bus(es) via [%s]%n",
                minStop.stopHops(),
                minStop.stopSequence().size(),
                String.join(" -> ", minStop.stopSequence()),
                minStop.busesUsed(),
                String.join(" -> ", minStop.routePerHop()));
        if (minStop.busesUsed() > minBusResult.getBusCount()) {
            System.out.println(
                    "Why they differ : Stop-level BFS minimizes intermediate stops, which can force extra\n"
                    + "                  transfers. Route-level BFS minimizes bus boardings ("
                    + minBusResult.getBusCount() + " vs " + minStop.busesUsed() + ").");
        } else {
            System.out.println(
                    "Note            : On this query, minimum buses and minimum stops align in bus count,\n"
                    + "                  though route-level BFS always prioritizes fewest boardings.");
        }
    }

    private void runQueriesFile(Path queriesPath, boolean compareStops) throws IOException {
        List<String> lines = Files.readAllLines(queriesPath, StandardCharsets.UTF_8);
        int queryNum = 0;
        for (String line : lines) {
            String trimmed = line.trim();
            if (trimmed.isEmpty() || trimmed.startsWith("#") || trimmed.startsWith("//")) {
                continue;
            }
            queryNum++;
            System.out.println("=== Query #" + queryNum + " ===");
            String queryPart = trimmed;
            List<String> queryInactive = new ArrayList<>(disabledRoutes);
            int pipeIdx = trimmed.indexOf('|');
            if (pipeIdx >= 0) {
                queryPart = trimmed.substring(0, pipeIdx).trim();
                String inactivePart = trimmed.substring(pipeIdx + 1).trim();
                if (inactivePart.toLowerCase().startsWith("inactive:")) {
                    inactivePart = inactivePart.substring("inactive:".length()).trim();
                }
                addCommaTokens(queryInactive, inactivePart);
            }

            String[] endpoints = parseQueryEndpoints(queryPart);
            JourneyResult result =
                    planner.findMinBusJourney(endpoints[0], endpoints[1], queryInactive);
            System.out.println(result.formatReadable());
            if (compareStops) {
                Set<String> prev = new LinkedHashSet<>(disabledRoutes);
                disabledRoutes.clear();
                disabledRoutes.addAll(queryInactive);
                printComparison(endpoints[0], endpoints[1], result);
                disabledRoutes.clear();
                disabledRoutes.addAll(prev);
            }
            System.out.println();
        }
    }

    private String[] parseQueryEndpoints(String expr) {
        if (expr.contains("->")) {
            String[] parts = expr.split("->", 2);
            return new String[]{stripWrappingQuotes(parts[0].trim()), stripWrappingQuotes(parts[1].trim())};
        }
        if (expr.contains(",")) {
            String[] parts = expr.split(",", 2);
            return new String[]{stripWrappingQuotes(parts[0].trim()), stripWrappingQuotes(parts[1].trim())};
        }
        List<String> tokens = tokenizeArgs(expr);
        if (tokens.size() != 2) {
            throw new IllegalArgumentException("Expected '<source> <destination>', got: " + expr);
        }
        return new String[]{tokens.get(0), tokens.get(1)};
    }

    private static String stripWrappingQuotes(String value) {
        if (value.length() >= 2) {
            char first = value.charAt(0);
            char last = value.charAt(value.length() - 1);
            if ((first == '"' && last == '"') || (first == '\'' && last == '\'')) {
                return value.substring(1, value.length() - 1).trim();
            }
        }
        return value;
    }

    private void runRepl() {
        System.out.println("============================================================");
        System.out.println("  The City That Couldn't Find Its Way - Route Planner CLI");
        System.out.println("============================================================");
        if (planner != null) {
            printInfo();
        } else {
            System.out.println("No network loaded yet. Type 'help' for commands or 'demo' to run a sample.");
        }

        BufferedReader reader =
                new BufferedReader(new InputStreamReader(System.in, StandardCharsets.UTF_8));
        while (true) {
            System.out.print("\ntransit> ");
            String line;
            try {
                line = reader.readLine();
            } catch (IOException ex) {
                System.err.println("Input error: " + ex.getMessage());
                break;
            }
            if (line == null) {
                break;
            }
            String trimmed = line.trim();
            if (trimmed.isEmpty()) {
                continue;
            }

            try {
                List<String> tokens = tokenizeArgs(trimmed);
                if (tokens.isEmpty()) {
                    continue;
                }
                String cmd = tokens.get(0).toLowerCase();
                switch (cmd) {
                    case "exit", "quit" -> {
                        System.out.println("Goodbye.");
                        return;
                    }
                    case "help", "?" -> printReplHelp();
                    case "demo" -> runBuiltInDemo();
                    case "load" -> {
                        if (tokens.size() < 2) {
                            System.out.println("Usage: load <file_path>");
                            break;
                        }
                        String pathArg = trimmed.substring(tokens.get(0).length()).trim();
                        if ((pathArg.startsWith("\"") && pathArg.endsWith("\""))
                                || (pathArg.startsWith("'") && pathArg.endsWith("'"))) {
                            pathArg = pathArg.substring(1, pathArg.length() - 1);
                        }
                        loadFromFile(Path.of(pathArg));
                    }
                    case "routes" -> {
                        String rest = trimmed.substring(tokens.get(0).length()).trim();
                        if (rest.isEmpty()) {
                            System.out.println("Usage: routes R1=[1,2,7], R2=[3,6,7]");
                            break;
                        }
                        loadFromInline(rest);
                    }
                    case "query", "q" -> {
                        if (ensureNetworkLoaded()) {
                            if (tokens.size() < 3) {
                                System.out.println("Usage: query <source> <destination>");
                                break;
                            }
                            executeAndPrintQuery(tokens.get(1), tokens.get(2), false);
                        }
                    }
                    case "compare" -> {
                        if (ensureNetworkLoaded()) {
                            if (tokens.size() < 3) {
                                System.out.println("Usage: compare <source> <destination>");
                                break;
                            }
                            executeAndPrintQuery(tokens.get(1), tokens.get(2), true);
                        }
                    }
                    case "disable" -> {
                        if (ensureNetworkLoaded()) {
                            if (tokens.size() < 2) {
                                System.out.println("Usage: disable <route1> [route2 ...]");
                                break;
                            }
                            for (int i = 1; i < tokens.size(); i++) {
                                addCommaTokens(disabledRoutes, tokens.get(i));
                            }
                            System.out.println("Disabled routes: " + disabledRoutes);
                        }
                    }
                    case "enable" -> {
                        if (ensureNetworkLoaded()) {
                            if (tokens.size() < 2) {
                                System.out.println("Usage: enable <route1> [route2 ...]");
                                break;
                            }
                            List<String> toEnable = new ArrayList<>();
                            for (int i = 1; i < tokens.size(); i++) {
                                addCommaTokens(toEnable, tokens.get(i));
                            }
                            disabledRoutes.removeAll(toEnable);
                            System.out.println("Disabled routes: "
                                    + (disabledRoutes.isEmpty() ? "None" : disabledRoutes));
                        }
                    }
                    case "enable-all" -> {
                        disabledRoutes.clear();
                        System.out.println("All routes enabled.");
                    }
                    case "info" -> {
                        if (ensureNetworkLoaded()) {
                            printInfo();
                        }
                    }
                    case "list" -> {
                        if (ensureNetworkLoaded()) {
                            printRoutes();
                        }
                    }
                    default -> System.out.println(
                            "Unknown command '" + cmd + "'. Type 'help' to see available commands.");
                }
            } catch (Exception ex) {
                System.out.println("Error: " + ex.getMessage());
            }
        }
    }

    private boolean ensureNetworkLoaded() {
        if (planner == null) {
            System.out.println("No network loaded. Use 'load <file>' or 'routes R1=[1,2,7], R2=[3,6,7]'.");
            return false;
        }
        return true;
    }

    private void printInfo() {
        TransitNetwork net = planner.getNetwork();
        System.out.printf(
                "Network: %d routes | %d unique stops | %d total stop appearances%n",
                net.getRouteCount(),
                net.getUniqueStopCount(),
                net.getTotalStopAppearances());
        System.out.println("Inactive routes: "
                + (disabledRoutes.isEmpty() ? "None" : String.join(", ", disabledRoutes)));
    }

    private void printRoutes() {
        for (Route r : planner.getNetwork().getRoutes()) {
            String status = disabledRoutes.contains(r.getName()) ? " [INACTIVE]" : "";
            System.out.println("  " + r.getName() + status + " = " + r.getRawStops());
        }
    }

    private void runBuiltInDemo() {
        System.out.println("=== Demo 1: Illustrative Example ===");
        TransitNetwork net1 = NetworkParser.parseNetwork("R1=[1,2,7], R2=[3,6,7]");
        JourneyPlanner p1 = new JourneyPlanner(net1);
        System.out.println(p1.findMinBusJourney("1", "6").formatReadable());
        System.out.println("\n-- Disabling R2 on the SAME network (no rebuild) --");
        System.out.println(p1.findMinBusJourney("1", "6", List.of("R2")).formatReadable());

        System.out.println("\n=== Demo 2: Min-Buses vs Min-Stops & Route Closure Rerouting ===");
        String unseen = """
                ExpressLine = [Central, Park, Lake, Mall, TechHub, Airport]
                FeederA     = [Central, Shortcut]
                FeederB     = [Shortcut, Airport]
                RingNorth   = [Central, Stadium, Univ, Airport]
                """;
        TransitNetwork net2 = NetworkParser.parseNetwork(unseen);
        JourneyPlanner p2 = new JourneyPlanner(net2);

        System.out.println("-- Query 1: All routes active (Central -> Airport) --");
        JourneyResult r1 = p2.findMinBusJourney("Central", "Airport");
        System.out.println(r1.formatReadable());
        StopPathComparison cmp = p2.findMinStopPathForComparison("Central", "Airport", List.of());
        System.out.printf(
                "%nComparison: Min-Stop BFS picks %d stop hops (%s) using %d buses [%s],%n"
                + "while Min-Bus BFS picks 1 bus [ExpressLine] even though it passes through 6 stops.%n",
                cmp.stopHops(),
                String.join(" -> ", cmp.stopSequence()),
                cmp.busesUsed(),
                String.join(" -> ", cmp.routePerHop()));

        System.out.println("\n-- Query 2: Disable ExpressLine on the SAME network --");
        System.out.println(
                p2.findMinBusJourney("Central", "Airport", List.of("ExpressLine")).formatReadable());

        System.out.println("\n-- Query 3: Source equals destination (Central -> Central) --");
        System.out.println(p2.findMinBusJourney("Central", "Central").formatReadable());
    }

    private static void printUsage() {
        System.out.println("""
                Usage:
                  java -cp out com.transit.cli.JourneyCli [options]

                Options:
                  -n, --network <file>       Load route definitions from a file
                  -r, --routes <inline>      Load route definitions inline (e.g. "R1=[1,2,7], R2=[3,6,7]")
                  -f, --from <stop>          Source stop for single query
                  -t, --to <stop>            Destination stop for single query
                  -x, --inactive <r1,r2>     Comma-separated inactive route names
                  -q, --queries <file>       Run repeated queries from file without rebuilding network
                      --compare-stops        Also compare minimum-bus path against minimum-stop path
                      --demo                 Run built-in demonstration scenarios
                  -w, --web [port]           Launch interactive Web UI server (default port 8080)
                  -i, --interactive          Stay in interactive REPL mode
                  -h, --help                 Show this help message

                Run with no arguments to enter interactive REPL mode.
                """);
    }

    private static void printReplHelp() {
        System.out.println("""
                Commands:
                  load <file>             Load network file once into memory
                  routes <definitions>    Load inline routes (e.g. routes R1=[1,2,7], R2=[3,6,7])
                  query <src> <dst>       Find minimum-bus journey (alias: q)
                  compare <src> <dst>     Query + compare minimum buses vs minimum stops
                  disable <r1> [r2 ...]   Mark route(s) inactive
                  enable <r1> [r2 ...]    Re-enable inactive route(s)
                  enable-all              Clear all inactive routes
                  info                    Show network statistics and inactive routes
                  list                    Display all routes and stops
                  demo                    Run built-in demonstration scenarios
                  help                    Show this help
                  exit                    Quit REPL
                """);
    }

    private static String requireNext(String[] args, int index, String flag) {
        if (index >= args.length) {
            throw new IllegalArgumentException("Missing value after " + flag);
        }
        return args[index];
    }

    private static void addCommaTokens(java.util.Collection<String> target, String raw) {
        Arrays.stream(raw.split(","))
                .map(String::trim)
                .filter(s -> !s.isEmpty())
                .forEach(target::add);
    }

    static List<String> tokenizeArgs(String input) {
        List<String> tokens = new ArrayList<>();
        StringBuilder current = new StringBuilder();
        char activeQuote = 0;

        for (int i = 0; i < input.length(); i++) {
            char c = input.charAt(i);
            if (activeQuote != 0) {
                if (c == activeQuote) {
                    activeQuote = 0;
                } else {
                    current.append(c);
                }
                continue;
            }
            if (c == '"' || c == '\'') {
                activeQuote = c;
            } else if (Character.isWhitespace(c)) {
                if (!current.isEmpty()) {
                    tokens.add(current.toString());
                    current.setLength(0);
                }
            } else {
                current.append(c);
            }
        }
        if (activeQuote != 0) {
            throw new IllegalArgumentException("Unclosed quote in command: " + input);
        }
        if (!current.isEmpty()) {
            tokens.add(current.toString());
        }
        return tokens;
    }
}
