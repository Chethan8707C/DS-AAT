# The City That Couldn't Find Its Way — Journey Recommendation System

A fast, zero-dependency **Java 25** CLI tool and graph-traversal engine that recommends public bus journeys using the **minimum number of boarded buses**, supports temporary route closures, reuses the indexed transit graph across repeated queries, and scales cleanly up to **400 routes and 40,000 stop appearances**.

## Project Structure

- [TransitNetwork.java](src/com/transit/core/TransitNetwork.java) — Builds the pre-indexed stop-to-routes and deduplicated route-to-stops adjacency structures once.
- [JourneyPlanner.java](src/com/transit/core/JourneyPlanner.java) — Executes route-level BFS with dual visited pruning (`visitedRoute` + `visitedStop`) and path reconstruction without rebuilding the network.
- [Route.java](src/com/transit/model/Route.java) & [JourneyResult.java](src/com/transit/model/JourneyResult.java) — Immutable models and readable itinerary formatting.
- [NetworkParser.java](src/com/transit/io/NetworkParser.java) & [JsonCodec.java](src/com/transit/io/JsonCodec.java) — Parses inline (`R1=[1,2,7], R2=[3,6,7]`), multi-line (`R1: 1, 2, 7`), arrow (`R1 -> A -> B`), and JSON route definitions.
- [JourneyWebServer.java](src/com/transit/web/JourneyWebServer.java) & [web/](web/) — Built-in Java HTTP server + interactive SVG route visualizer, live route editor/closure toggles, minimum-bus vs. minimum-stop explainer, MongoDB Atlas persistence, and live Java test runner.
- [MongoNetworkStore.java](src/com/transit/db/MongoNetworkStore.java) & [EnvConfig.java](src/com/transit/config/EnvConfig.java) — Persists saved networks, route closures, and query history logs to MongoDB Atlas (loaded from `MONGODB_URI` or `.env`).
- [JourneyCli.java](src/com/transit/cli/JourneyCli.java) — Web launcher (`--web`), one-shot CLI, batch query runner, `--demo` runner, and interactive REPL.
- [SelfTestSuite.java](src/com/transit/diagnostics/SelfTestSuite.java) & [JourneyPlannerTest.java](test/com/transit/JourneyPlannerTest.java) — Shared automated test suite (illustrative case, zero-bus, closures, disconnected graphs, dense overlap, 400-route / 40,000-stop-appearance scale benchmark, and HTTP Web API integration).
- [samples/](samples/) — Sample networks and batch queries for demonstration.

## Compile and Run

From the project root (`DS-AAT`):

```powershell
# 1. Compile source and tests (with MongoDB Java Driver JARs in lib/)
javac -encoding UTF-8 -cp "lib/*" -d out (Get-ChildItem -Recurse -Filter *.java src, test | ForEach-Object FullName)

# 2. Launch the Interactive Website (http://localhost:8080)
java -cp "out;lib/*" com.transit.cli.JourneyCli --web 8080

# 3. Run automated test suite (CLI + Web API + Store)
java -cp "out;lib/*" com.transit.JourneyPlannerTest

# 4. Run built-in hackathon demo (illustrative example, closure rerouting, min-buses vs min-stops)
java -cp "out;lib/*" com.transit.cli.JourneyCli --demo
```

### Query Any Network via CLI

```powershell
# Single query (inline routes)
java -cp out com.transit.cli.JourneyCli --routes "R1=[1,2,7], R2=[3,6,7]" --from 1 --to 6

# Single query with inactive route
java -cp out com.transit.cli.JourneyCli --routes "R1=[1,2,7], R2=[3,6,7]" --from 1 --to 6 --inactive R2

# Repeated queries on a network file without rebuilding the graph
java -cp out com.transit.cli.JourneyCli --network samples/city_network.txt --queries samples/sample_queries.txt --compare-stops

# Interactive REPL (load once, then query / disable / enable repeatedly)
java -cp out com.transit.cli.JourneyCli --network samples/city_network.txt
```

Interactive REPL commands: `load <file>`, `routes <text>`, `query <src> <dst>`, `compare <src> <dst>`, `disable <r1> ...`, `enable <r1> ...`, `enable-all`, `info`, `list`, `demo`, `help`, `exit`.

## Algorithm & Complexity

1. **One-Time Network Indexing (`TransitNetwork`)**:
   - Maps route names and stop names to dense integer IDs (`0..R-1`, `0..S-1`).
   - Builds `stopToRoutes[stopId]` and deduplicated `routeUniqueStops[routeId]` in $O(R + A)$ time, where $R \le 400$ is the number of routes and $A \le 40{,}000$ is total stop appearances.
   - This structure is immutable and shared across all subsequent queries.

2. **Minimum-Bus BFS (`JourneyPlanner`)**:
   - Treats `source == destination` immediately as a **0-bus journey**.
   - Performs Breadth-First Search over **active routes** (skipping any route in `inactiveRoutes`).
   - Each BFS layer represents boarding **one additional bus**:
     - Layer 1: all active routes serving `source`.
     - Layer $k+1$: all unvisited active routes reachable through any unvisited stop on a Layer-$k$ route.
   - **Why overlapping routes stay fast**: tracking both `visitedRoute[routeId]` and `visitedStop[stopId]` guarantees each route is enqueued at most once and each stop's `stopToRoutes` adjacency list is scanned at most once per query.
   - **Per-query time**: $O(R + A)$ worst case (sub-millisecond on typical networks, avoiding $O(R^2)$ route-pair explosion).

## Why Minimum Buses, Not Minimum Stops?

A shortest path measured by **stop count** (stop-to-stop BFS) can require **more bus transfers** than necessary. For example, in `samples/city_network.txt`:

- `KSRTC-Airavat-Hubballi = [Bengaluru, Majestic, Yeshwanthpur, Nelamangala, Tumakuru, Sira, Hiriyur, Chitradurga, Davangere, Harihar, Ranebennur, Haveri, Hubballi]` reaches `Hubballi` in **1 bus** (`12` hops).
- `KSRTC-Rajahamsa-Chitradurga = [Bengaluru, Chitradurga]` and `KSRTC-Pallakki-Hubballi = [Chitradurga, Hubballi]` reach `Hubballi` in only **3 stops / 2 hops**, yet force **2 buses** (and a transfer at `Chitradurga`).

Because our BFS expands **one bus route per level** rather than one stop edge per level, the first time the destination stop is reached is strictly guaranteed to minimize the **number of boarded buses** (`1 bus`), even when a multi-transfer route passes through fewer intermediate stops.
