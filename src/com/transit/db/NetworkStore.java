package com.transit.db;

import com.transit.core.TransitNetwork;
import com.transit.core.TransitNetwork.RouteDefinition;

import java.util.List;

/**
 * Persistence contract for saved transit networks, route closures, and query history.
 */
public interface NetworkStore extends AutoCloseable {

    record DbStatus(
            boolean configured,
            boolean connected,
            String mode,
            String databaseName,
            String targetHost,
            String message) {}

    record SavedNetworkSummary(
            String name,
            int routeCount,
            int uniqueStopCount,
            int totalStopAppearances,
            List<String> inactiveRoutes,
            String updatedAt) {}

    record SavedNetworkRecord(
            String name,
            String rawText,
            List<RouteDefinition> routes,
            List<String> inactiveRoutes,
            String updatedAt) {}

    record QueryLogEntry(
            String networkName,
            String source,
            String destination,
            List<String> inactiveRoutes,
            boolean reachable,
            int busCount,
            List<String> routesUsed,
            List<String> transferStops,
            double queryTimeMs,
            String createdAt) {}

    DbStatus getStatus();

    List<SavedNetworkSummary> listNetworks();

    SavedNetworkRecord loadNetwork(String name);

    SavedNetworkRecord saveNetwork(
            String name,
            TransitNetwork network,
            String rawText,
            List<String> inactiveRoutes);

    boolean updateClosures(String name, List<String> inactiveRoutes);

    boolean deleteNetwork(String name);

    void logQuery(QueryLogEntry entry);

    List<QueryLogEntry> listRecentQueries(int limit);

    @Override
    default void close() {}
}
