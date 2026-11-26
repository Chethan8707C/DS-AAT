package com.transit.db;

import com.transit.core.TransitNetwork;
import com.transit.core.TransitNetwork.RouteDefinition;
import com.transit.model.Route;

import java.time.Instant;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArrayList;

/**
 * In-memory fallback {@link NetworkStore} used when MongoDB is offline or in unit tests.
 */
public final class InMemoryNetworkStore implements NetworkStore {

    private final Map<String, SavedNetworkRecord> networks = new ConcurrentHashMap<>();
    private final Map<String, SavedNetworkSummary> summaries = new ConcurrentHashMap<>();
    private final List<QueryLogEntry> history = new CopyOnWriteArrayList<>();
    private final String reason;

    public InMemoryNetworkStore(String reason) {
        this.reason = reason == null ? "In-memory store active." : reason;
    }

    @Override
    public DbStatus getStatus() {
        return new DbStatus(false, false, "memory", "in-memory", "local", reason);
    }

    @Override
    public List<SavedNetworkSummary> listNetworks() {
        List<SavedNetworkSummary> list = new ArrayList<>(summaries.values());
        list.sort(Comparator.comparing(SavedNetworkSummary::updatedAt).reversed());
        return list;
    }

    @Override
    public SavedNetworkRecord loadNetwork(String name) {
        if (name == null) {
            return null;
        }
        return networks.get(name.trim());
    }

    @Override
    public SavedNetworkRecord saveNetwork(
            String name,
            TransitNetwork network,
            String rawText,
            List<String> inactiveRoutes) {
        String key = requireName(name);
        String now = Instant.now().toString();
        List<RouteDefinition> defs = new ArrayList<>(network.getRouteCount());
        for (Route r : network.getRoutes()) {
            defs.add(new RouteDefinition(r.getName(), r.getRawStops()));
        }
        List<String> closures = inactiveRoutes == null ? List.of() : List.copyOf(inactiveRoutes);
        SavedNetworkRecord record = new SavedNetworkRecord(key, rawText, defs, closures, now);
        SavedNetworkSummary summary = new SavedNetworkSummary(
                key,
                network.getRouteCount(),
                network.getUniqueStopCount(),
                network.getTotalStopAppearances(),
                closures,
                now);
        networks.put(key, record);
        summaries.put(key, summary);
        return record;
    }

    @Override
    public boolean updateClosures(String name, List<String> inactiveRoutes) {
        if (name == null) {
            return false;
        }
        String key = name.trim();
        SavedNetworkRecord existing = networks.get(key);
        SavedNetworkSummary oldSummary = summaries.get(key);
        if (existing == null || oldSummary == null) {
            return false;
        }
        String now = Instant.now().toString();
        List<String> closures = inactiveRoutes == null ? List.of() : List.copyOf(inactiveRoutes);
        networks.put(key, new SavedNetworkRecord(
                existing.name(),
                existing.rawText(),
                existing.routes(),
                closures,
                now));
        summaries.put(key, new SavedNetworkSummary(
                oldSummary.name(),
                oldSummary.routeCount(),
                oldSummary.uniqueStopCount(),
                oldSummary.totalStopAppearances(),
                closures,
                now));
        return true;
    }

    @Override
    public boolean deleteNetwork(String name) {
        if (name == null) {
            return false;
        }
        String key = name.trim();
        summaries.remove(key);
        return networks.remove(key) != null;
    }

    @Override
    public void logQuery(QueryLogEntry entry) {
        if (entry != null) {
            history.add(0, entry);
            while (history.size() > 50) {
                history.remove(history.size() - 1);
            }
        }
    }

    @Override
    public List<QueryLogEntry> listRecentQueries(int limit) {
        int count = Math.min(Math.max(limit, 0), history.size());
        return List.copyOf(history.subList(0, count));
    }

    private static String requireName(String name) {
        if (name == null || name.isBlank()) {
            throw new IllegalArgumentException("Network name cannot be blank.");
        }
        return name.trim();
    }
}
