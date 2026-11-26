package com.transit.core;

import com.transit.model.JourneyResult;
import com.transit.model.JourneyResult.Leg;
import com.transit.model.Route;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collection;
import java.util.Collections;
import java.util.Comparator;
import java.util.Deque;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Computes minimum-bus journeys on a pre-indexed {@link TransitNetwork}.
 *
 * <p>Repeated queries reuse the precomputed network index without rebuilding it.
 * Overlapping routes are handled in O(sum of route lengths) worst-case time per query
 * by pruning both visited routes and visited stops during BFS.
 */
public final class JourneyPlanner {

    public record StopPathComparison(
            boolean reachable,
            List<String> stopSequence,
            List<String> routePerHop,
            int stopHops,
            int busesUsed) {}

    private final TransitNetwork network;

    public JourneyPlanner(TransitNetwork network) {
        if (network == null) {
            throw new IllegalArgumentException("TransitNetwork cannot be null.");
        }
        this.network = network;
    }

    public TransitNetwork getNetwork() {
        return network;
    }

    public JourneyResult findMinBusJourney(String source, String destination) {
        return findMinBusJourney(source, destination, List.of());
    }

    /**
     * Finds a journey from {@code source} to {@code destination} using the minimum number
     * of boarded buses while avoiding any routes in {@code inactiveRouteNames}.
     */
    public JourneyResult findMinBusJourney(
            String source,
            String destination,
            Collection<String> inactiveRouteNames) {
        long startNanos = System.nanoTime();
        String src = normalizeRequiredStop(source, "Source");
        String dst = normalizeRequiredStop(destination, "Destination");

        int numRoutes = network.getRouteCount();
        boolean[] inactive = new boolean[numRoutes];
        List<String> normalizedInactive = new ArrayList<>();
        List<String> unknownInactive = new ArrayList<>();
        resolveInactiveRoutes(inactiveRouteNames, inactive, normalizedInactive, unknownInactive);

        if (src.equals(dst)) {
            return JourneyResult.zeroBus(
                    src,
                    normalizedInactive,
                    unknownInactive,
                    System.nanoTime() - startNanos);
        }

        Integer srcIdObj = network.getStopId(src);
        if (srcIdObj == null) {
            return JourneyResult.unreachable(
                    src,
                    dst,
                    normalizedInactive,
                    unknownInactive,
                    "Source stop '" + src + "' is not served by any route in the network.",
                    System.nanoTime() - startNanos);
        }

        Integer dstIdObj = network.getStopId(dst);
        if (dstIdObj == null) {
            return JourneyResult.unreachable(
                    src,
                    dst,
                    normalizedInactive,
                    unknownInactive,
                    "Destination stop '" + dst + "' is not served by any route in the network.",
                    System.nanoTime() - startNanos);
        }

        int srcId = srcIdObj;
        int dstId = dstIdObj;

        int[] dstRoutes = network.getRoutesAtStopUnsafe(dstId);
        boolean[] isDestRoute = new boolean[numRoutes];
        int activeDstRouteCount = 0;
        for (int routeId : dstRoutes) {
            if (!inactive[routeId]) {
                isDestRoute[routeId] = true;
                activeDstRouteCount++;
            }
        }
        if (activeDstRouteCount == 0) {
            return JourneyResult.unreachable(
                    src,
                    dst,
                    normalizedInactive,
                    unknownInactive,
                    "All routes serving destination stop '" + dst + "' are inactive.",
                    System.nanoTime() - startNanos);
        }

        int numStops = network.getUniqueStopCount();
        boolean[] visitedRoute = new boolean[numRoutes];
        boolean[] visitedStop = new boolean[numStops];
        int[] parentRoute = new int[numRoutes];
        int[] transferStopId = new int[numRoutes];
        Arrays.fill(parentRoute, -1);
        Arrays.fill(transferStopId, -1);

        int[] queue = new int[numRoutes];
        int head = 0;
        int tail = 0;

        // Mark source visited upfront so we don't re-scan source's routes via another route.
        visitedStop[srcId] = true;
        int[] srcRoutes = network.getRoutesAtStopUnsafe(srcId);
        for (int routeId : srcRoutes) {
            if (inactive[routeId] || visitedRoute[routeId]) {
                continue;
            }
            visitedRoute[routeId] = true;
            parentRoute[routeId] = -1;
            transferStopId[routeId] = srcId;
            if (isDestRoute[routeId]) {
                return buildFoundResult(
                        src,
                        dst,
                        routeId,
                        parentRoute,
                        transferStopId,
                        normalizedInactive,
                        unknownInactive,
                        startNanos);
            }
            queue[tail++] = routeId;
        }

        if (tail == 0) {
            return JourneyResult.unreachable(
                    src,
                    dst,
                    normalizedInactive,
                    unknownInactive,
                    "All routes serving source stop '" + src + "' are inactive.",
                    System.nanoTime() - startNanos);
        }

        while (head < tail) {
            int currentRoute = queue[head++];
            int[] stopsOnRoute = network.getUniqueStopsOnRouteUnsafe(currentRoute);

            for (int stopId : stopsOnRoute) {
                if (visitedStop[stopId]) {
                    continue;
                }
                // Marking stopId visited ensures its stopToRoutes list is inspected at most once.
                visitedStop[stopId] = true;

                int[] candidateRoutes = network.getRoutesAtStopUnsafe(stopId);
                for (int nextRoute : candidateRoutes) {
                    if (inactive[nextRoute] || visitedRoute[nextRoute]) {
                        continue;
                    }
                    visitedRoute[nextRoute] = true;
                    parentRoute[nextRoute] = currentRoute;
                    transferStopId[nextRoute] = stopId;
                    if (isDestRoute[nextRoute]) {
                        return buildFoundResult(
                                src,
                                dst,
                                nextRoute,
                                parentRoute,
                                transferStopId,
                                normalizedInactive,
                                unknownInactive,
                                startNanos);
                    }
                    queue[tail++] = nextRoute;
                }
            }
        }

        String reason = normalizedInactive.isEmpty()
                ? "Source and destination belong to disconnected components."
                : "No active route sequence connects '" + src + "' to '" + dst + "'.";
        return JourneyResult.unreachable(
                src,
                dst,
                normalizedInactive,
                unknownInactive,
                reason,
                System.nanoTime() - startNanos);
    }

    /**
     * Discovers the optimal minimum-bus journey plus up to {@code maxAlternatives - 1}
     * distinct alternative journeys (for example, alternate 1-bus lines or 2-bus shortcuts)
     * by exploring controlled route exclusions and the stop-minimizing path.
     */
    public List<JourneyResult> findAlternativeJourneys(
            String source,
            String destination,
            Collection<String> inactiveRouteNames,
            int maxAlternatives) {
        JourneyResult primary = findMinBusJourney(source, destination, inactiveRouteNames);
        if (!primary.isReachable() || primary.getBusCount() == 0 || maxAlternatives <= 1) {
            return List.of(primary);
        }

        List<JourneyResult> results = new ArrayList<>();
        Set<String> seenKeys = new LinkedHashSet<>();
        results.add(primary);
        seenKeys.add(journeyKey(primary));

        Set<String> baseInactive = new LinkedHashSet<>();
        if (inactiveRouteNames != null) {
            for (String r : inactiveRouteNames) {
                if (r != null && !r.isBlank()) {
                    baseInactive.add(r.trim());
                }
            }
        }

        int maxAllowedAltBuses = primary.getBusCount() + 1;

        // Include stop-minimizing path only when it is a sensible nearby alternative (within +1 bus).
        if (network.getTotalStopAppearances() <= 10_000) {
            StopPathComparison minStop =
                    findMinStopPathForComparison(source, destination, baseInactive);
            JourneyResult stopJourney = toJourneyResultFromStopComparison(
                    primary.getSource(), primary.getDestination(), minStop, baseInactive);
            if (stopJourney != null
                    && stopJourney.getBusCount() <= maxAllowedAltBuses
                    && seenKeys.add(journeyKey(stopJourney))) {
                results.add(stopJourney);
            }
        }

        // Controlled exclusion BFS to uncover alternate corridors (e.g. RingNorth, FeederA -> FeederB via Shortcut).
        Deque<Set<String>> exclusionQueue = new ArrayDeque<>();
        Set<Set<String>> triedExclusions = new LinkedHashSet<>();
        for (String usedRoute : primary.getRoutesUsed()) {
            Set<String> nextExcl = new LinkedHashSet<>(baseInactive);
            nextExcl.add(usedRoute);
            if (triedExclusions.add(nextExcl)) {
                exclusionQueue.add(nextExcl);
            }
        }

        int budget = 10;
        while (!exclusionQueue.isEmpty() && results.size() < maxAlternatives && budget-- > 0) {
            Set<String> excl = exclusionQueue.poll();
            JourneyResult candidate = findMinBusJourney(source, destination, excl);
            if (!candidate.isReachable() || candidate.getBusCount() > maxAllowedAltBuses) {
                continue;
            }
            // Report inactive routes as the caller's actual closed routes while keeping the candidate path.
            JourneyResult labeledCandidate = JourneyResult.found(
                    candidate.getSource(),
                    candidate.getDestination(),
                    candidate.getRoutesUsed(),
                    candidate.getTransferStops(),
                    candidate.getLegs(),
                    List.copyOf(baseInactive),
                    candidate.getUnknownInactiveRoutes(),
                    candidate.getQueryTimeNanos());
            if (seenKeys.add(journeyKey(labeledCandidate))) {
                results.add(labeledCandidate);
                if (results.size() >= maxAlternatives) {
                    break;
                }
                for (String usedRoute : candidate.getRoutesUsed()) {
                    Set<String> deeper = new LinkedHashSet<>(excl);
                    deeper.add(usedRoute);
                    if (deeper.size() <= baseInactive.size() + 3 && triedExclusions.add(deeper)) {
                        exclusionQueue.add(deeper);
                    }
                }
            }
        }

        // Keep primary optimal journey first; sort remaining alternatives by bus count then leg count.
        if (results.size() > 2) {
            JourneyResult first = results.get(0);
            List<JourneyResult> tail = new ArrayList<>(results.subList(1, results.size()));
            tail.sort(Comparator.comparingInt(JourneyResult::getBusCount)
                    .thenComparingInt(r -> r.getTransferStops().size()));
            results.clear();
            results.add(first);
            results.addAll(tail);
        }
        return results;
    }

    private static String journeyKey(JourneyResult r) {
        return String.join("->", r.getRoutesUsed()) + "|" + String.join(",", r.getTransferStops());
    }

    private JourneyResult toJourneyResultFromStopComparison(
            String src,
            String dst,
            StopPathComparison cmp,
            Set<String> baseInactive) {
        if (!cmp.reachable() || cmp.stopSequence().size() < 2 || cmp.routePerHop().isEmpty()) {
            return null;
        }
        List<String> routesUsed = new ArrayList<>();
        List<String> transferStops = new ArrayList<>();
        List<Leg> legs = new ArrayList<>();

        String currentRoute = cmp.routePerHop().get(0);
        String legStartStop = cmp.stopSequence().get(0);

        for (int i = 1; i < cmp.routePerHop().size(); i++) {
            String hopRoute = cmp.routePerHop().get(i);
            if (!hopRoute.equals(currentRoute)) {
                String transfer = cmp.stopSequence().get(i);
                routesUsed.add(currentRoute);
                transferStops.add(transfer);
                legs.add(new Leg(currentRoute, legStartStop, transfer));
                currentRoute = hopRoute;
                legStartStop = transfer;
            }
        }
        routesUsed.add(currentRoute);
        legs.add(new Leg(currentRoute, legStartStop, dst));

        return JourneyResult.found(
                src,
                dst,
                routesUsed,
                transferStops,
                legs,
                List.copyOf(baseInactive),
                List.of(),
                0L);
    }

    /**
     * Auxiliary BFS over adjacent stop hops along active route stop lists.
     * Used only for demonstrations contrasting minimum-stop paths against minimum-bus paths.
     */
    public StopPathComparison findMinStopPathForComparison(
            String source,
            String destination,
            Collection<String> inactiveRouteNames) {
        String src = normalizeRequiredStop(source, "Source");
        String dst = normalizeRequiredStop(destination, "Destination");
        if (src.equals(dst)) {
            return new StopPathComparison(true, List.of(src), List.of(), 0, 0);
        }

        int numRoutes = network.getRouteCount();
        boolean[] inactive = new boolean[numRoutes];
        resolveInactiveRoutes(inactiveRouteNames, inactive, new ArrayList<>(), new ArrayList<>());

        Integer srcIdObj = network.getStopId(src);
        Integer dstIdObj = network.getStopId(dst);
        if (srcIdObj == null || dstIdObj == null) {
            return new StopPathComparison(false, List.of(), List.of(), -1, -1);
        }

        int srcId = srcIdObj;
        int dstId = dstIdObj;
        int numStops = network.getUniqueStopCount();

        // Build lightweight adjacency from consecutive stops on active routes.
        @SuppressWarnings("unchecked")
        List<int[]>[] adj = new List[numStops];
        for (int i = 0; i < numStops; i++) {
            adj[i] = new ArrayList<>();
        }
        for (Route route : network.getRoutes()) {
            if (inactive[route.getId()]) {
                continue;
            }
            List<String> rawStops = route.getRawStops();
            for (int i = 0; i + 1 < rawStops.size(); i++) {
                int u = network.getStopId(rawStops.get(i));
                int v = network.getStopId(rawStops.get(i + 1));
                if (u != v) {
                    adj[u].add(new int[]{v, route.getId()});
                    adj[v].add(new int[]{u, route.getId()});
                }
            }
        }

        boolean[] visited = new boolean[numStops];
        int[] parentStop = new int[numStops];
        int[] parentEdgeRoute = new int[numStops];
        Arrays.fill(parentStop, -1);
        Arrays.fill(parentEdgeRoute, -1);

        int[] queue = new int[numStops];
        int head = 0;
        int tail = 0;
        visited[srcId] = true;
        queue[tail++] = srcId;

        boolean found = false;
        while (head < tail && !found) {
            int u = queue[head++];
            for (int[] edge : adj[u]) {
                int v = edge[0];
                int rId = edge[1];
                if (visited[v]) {
                    continue;
                }
                visited[v] = true;
                parentStop[v] = u;
                parentEdgeRoute[v] = rId;
                if (v == dstId) {
                    found = true;
                    break;
                }
                queue[tail++] = v;
            }
        }

        if (!found) {
            return new StopPathComparison(false, List.of(), List.of(), -1, -1);
        }

        List<String> stops = new ArrayList<>();
        List<String> hopRoutes = new ArrayList<>();
        for (int curr = dstId; curr != -1; curr = parentStop[curr]) {
            stops.add(network.getStopName(curr));
            if (parentEdgeRoute[curr] != -1) {
                hopRoutes.add(network.getRouteName(parentEdgeRoute[curr]));
            }
        }
        Collections.reverse(stops);
        Collections.reverse(hopRoutes);

        int buses = 0;
        String lastRoute = null;
        for (String r : hopRoutes) {
            if (!r.equals(lastRoute)) {
                buses++;
                lastRoute = r;
            }
        }
        return new StopPathComparison(true, stops, hopRoutes, hopRoutes.size(), buses);
    }

    private JourneyResult buildFoundResult(
            String src,
            String dst,
            int endRoute,
            int[] parentRoute,
            int[] transferStopId,
            List<String> normalizedInactive,
            List<String> unknownInactive,
            long startNanos) {
        List<Integer> routeChain = new ArrayList<>();
        for (int r = endRoute; r != -1; r = parentRoute[r]) {
            routeChain.add(r);
        }
        Collections.reverse(routeChain);

        int busCount = routeChain.size();
        List<String> routesUsed = new ArrayList<>(busCount);
        List<String> transferStops = new ArrayList<>(Math.max(0, busCount - 1));
        List<Leg> legs = new ArrayList<>(busCount);

        for (int i = 0; i < busCount; i++) {
            int rId = routeChain.get(i);
            String routeName = network.getRouteName(rId);
            routesUsed.add(routeName);

            String boardStop = (i == 0) ? src : network.getStopName(transferStopId[rId]);
            String alightStop;
            if (i < busCount - 1) {
                String nextTransfer = network.getStopName(transferStopId[routeChain.get(i + 1)]);
                transferStops.add(nextTransfer);
                alightStop = nextTransfer;
            } else {
                alightStop = dst;
            }
            legs.add(new Leg(routeName, boardStop, alightStop));
        }

        return JourneyResult.found(
                src,
                dst,
                routesUsed,
                transferStops,
                legs,
                normalizedInactive,
                unknownInactive,
                System.nanoTime() - startNanos);
    }

    private void resolveInactiveRoutes(
            Collection<String> inactiveRouteNames,
            boolean[] inactiveFlags,
            List<String> normalizedInactive,
            List<String> unknownInactive) {
        if (inactiveRouteNames == null || inactiveRouteNames.isEmpty()) {
            return;
        }
        Set<String> seen = new LinkedHashSet<>();
        for (String rawName : inactiveRouteNames) {
            if (rawName == null || rawName.isBlank()) {
                continue;
            }
            String name = rawName.trim();
            if (!seen.add(name)) {
                continue;
            }
            normalizedInactive.add(name);
            Integer routeId = network.getRouteId(name);
            if (routeId != null) {
                inactiveFlags[routeId] = true;
            } else {
                unknownInactive.add(name);
            }
        }
    }

    private static String normalizeRequiredStop(String stop, String label) {
        if (stop == null || stop.isBlank()) {
            throw new IllegalArgumentException(label + " stop cannot be null or blank.");
        }
        return stop.trim();
    }
}
