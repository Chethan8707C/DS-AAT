package com.transit.core;

import com.transit.model.Route;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Immutable, pre-indexed transit network built once from route definitions.
 * Supports repeated minimum-bus queries without rebuilding input structures.
 */
public final class TransitNetwork {

    public record RouteDefinition(String name, List<String> stops) {}

    private final Route[] routes;
    private final int[][] routeUniqueStops;
    private final Map<String, Integer> routeNameToId;
    private final Map<String, Integer> stopNameToId;
    private final String[] idToStopName;
    private final int[][] stopToRoutes;
    private final int totalStopAppearances;

    private TransitNetwork(
            Route[] routes,
            int[][] routeUniqueStops,
            Map<String, Integer> routeNameToId,
            Map<String, Integer> stopNameToId,
            String[] idToStopName,
            int[][] stopToRoutes,
            int totalStopAppearances) {
        this.routes = routes;
        this.routeUniqueStops = routeUniqueStops;
        this.routeNameToId = routeNameToId;
        this.stopNameToId = stopNameToId;
        this.idToStopName = idToStopName;
        this.stopToRoutes = stopToRoutes;
        this.totalStopAppearances = totalStopAppearances;
    }

    /**
     * Builds an indexed transit network from an ordered list of named routes.
     * Duplicate stops within the same route are deduplicated in the graph index
     * while preserving original stop order for display.
     */
    public static TransitNetwork fromDefinitions(List<RouteDefinition> definitions) {
        if (definitions == null) {
            throw new IllegalArgumentException("Route definitions cannot be null.");
        }

        int routeCount = definitions.size();
        Route[] routes = new Route[routeCount];
        int[][] routeUniqueStops = new int[routeCount][];
        Map<String, Integer> routeNameToId = new LinkedHashMap<>(routeCount * 2);
        Map<String, Integer> stopNameToId = new LinkedHashMap<>();
        List<String> stopNames = new ArrayList<>();
        List<List<Integer>> stopToRouteLists = new ArrayList<>();
        int totalAppearances = 0;

        for (int routeId = 0; routeId < routeCount; routeId++) {
            RouteDefinition def = definitions.get(routeId);
            if (def == null || def.name() == null || def.name().isBlank()) {
                throw new IllegalArgumentException("Route name cannot be null or blank at index " + routeId);
            }
            String routeName = def.name().trim();
            if (routeNameToId.containsKey(routeName)) {
                throw new IllegalArgumentException("Duplicate route name: " + routeName);
            }
            if (def.stops() == null) {
                throw new IllegalArgumentException("Stops list cannot be null for route: " + routeName);
            }

            routeNameToId.put(routeName, routeId);

            List<String> normalizedRaw = new ArrayList<>(def.stops().size());
            Set<Integer> seenStopIdsInRoute = new LinkedHashSet<>();

            for (String rawStop : def.stops()) {
                if (rawStop == null || rawStop.isBlank()) {
                    throw new IllegalArgumentException("Stop name cannot be null or blank in route: " + routeName);
                }
                String stopName = rawStop.trim();
                normalizedRaw.add(stopName);
                totalAppearances++;

                Integer stopId = stopNameToId.get(stopName);
                if (stopId == null) {
                    stopId = stopNames.size();
                    stopNameToId.put(stopName, stopId);
                    stopNames.add(stopName);
                    stopToRouteLists.add(new ArrayList<>());
                }
                if (seenStopIdsInRoute.add(stopId)) {
                    stopToRouteLists.get(stopId).add(routeId);
                }
            }

            int[] uniqueIds = new int[seenStopIdsInRoute.size()];
            int idx = 0;
            for (int stopId : seenStopIdsInRoute) {
                uniqueIds[idx++] = stopId;
            }
            routeUniqueStops[routeId] = uniqueIds;
            routes[routeId] = new Route(routeId, routeName, normalizedRaw, uniqueIds);
        }

        int stopCount = stopNames.size();
        int[][] stopToRoutes = new int[stopCount][];
        for (int s = 0; s < stopCount; s++) {
            List<Integer> list = stopToRouteLists.get(s);
            int[] arr = new int[list.size()];
            for (int i = 0; i < list.size(); i++) {
                arr[i] = list.get(i);
            }
            stopToRoutes[s] = arr;
        }

        return new TransitNetwork(
                routes,
                routeUniqueStops,
                Map.copyOf(routeNameToId),
                Map.copyOf(stopNameToId),
                stopNames.toArray(String[]::new),
                stopToRoutes,
                totalAppearances);
    }

    public int getRouteCount() {
        return routes.length;
    }

    public int getUniqueStopCount() {
        return idToStopName.length;
    }

    public int getTotalStopAppearances() {
        return totalStopAppearances;
    }

    public boolean containsStop(String stopName) {
        return stopName != null && stopNameToId.containsKey(stopName.trim());
    }

    public boolean containsRoute(String routeName) {
        return routeName != null && routeNameToId.containsKey(routeName.trim());
    }

    public List<Route> getRoutes() {
        return List.of(routes);
    }

    public List<String> getAllStopNames() {
        return List.of(idToStopName);
    }

    public Route getRouteByName(String routeName) {
        if (routeName == null) {
            return null;
        }
        Integer id = routeNameToId.get(routeName.trim());
        return id == null ? null : routes[id];
    }

    Integer getStopId(String stopName) {
        return stopNameToId.get(stopName);
    }

    Integer getRouteId(String routeName) {
        return routeNameToId.get(routeName);
    }

    String getStopName(int stopId) {
        return idToStopName[stopId];
    }

    String getRouteName(int routeId) {
        return routes[routeId].getName();
    }

    int[] getRoutesAtStopUnsafe(int stopId) {
        return stopToRoutes[stopId];
    }

    int[] getUniqueStopsOnRouteUnsafe(int routeId) {
        return routeUniqueStops[routeId];
    }
}
