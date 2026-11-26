package com.transit.db;

import com.mongodb.ConnectionString;
import com.mongodb.MongoClientSettings;
import com.mongodb.ServerApi;
import com.mongodb.ServerApiVersion;
import com.mongodb.client.MongoClient;
import com.mongodb.client.MongoClients;
import com.mongodb.client.MongoCollection;
import com.mongodb.client.MongoDatabase;
import com.mongodb.client.model.Filters;
import com.mongodb.client.model.ReplaceOptions;
import com.mongodb.client.model.Sorts;
import com.mongodb.client.model.Updates;
import com.mongodb.client.result.DeleteResult;
import com.mongodb.client.result.UpdateResult;
import com.transit.config.EnvConfig;
import com.transit.core.TransitNetwork;
import com.transit.core.TransitNetwork.RouteDefinition;
import com.transit.model.Route;
import org.bson.Document;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.TimeUnit;

/**
 * MongoDB Atlas persistence store backing saved transit networks,
 * route closures, and query history logs.
 */
public final class MongoNetworkStore implements NetworkStore {

    private static final String NETWORKS_COLLECTION = "networks";
    private static final String QUERY_LOGS_COLLECTION = "query_logs";

    private final MongoClient client;
    private final MongoDatabase database;
    private final MongoCollection<Document> networksCol;
    private final MongoCollection<Document> queryLogsCol;
    private final String databaseName;
    private final String targetHost;

    private MongoNetworkStore(
            MongoClient client,
            String databaseName,
            String targetHost) {
        this.client = client;
        this.database = client.getDatabase(databaseName);
        this.networksCol = database.getCollection(NETWORKS_COLLECTION);
        this.queryLogsCol = database.getCollection(QUERY_LOGS_COLLECTION);
        this.databaseName = databaseName;
        this.targetHost = targetHost;
    }

    /**
     * Connects to MongoDB using the provided connection URI and verifies connectivity with {@code ping}.
     */
    public static MongoNetworkStore connect(String uri, String databaseName) {
        if (uri == null || uri.isBlank()) {
            throw new IllegalArgumentException("MongoDB URI cannot be blank.");
        }
        String dbName = (databaseName == null || databaseName.isBlank())
                ? "transit_planner"
                : databaseName.trim();
        String host = EnvConfig.extractHost(uri);

        MongoClientSettings settings = MongoClientSettings.builder()
                .applyConnectionString(new ConnectionString(uri))
                .applyToClusterSettings(b -> b.serverSelectionTimeout(6, TimeUnit.SECONDS))
                .applyToSocketSettings(b -> b
                        .connectTimeout(6, TimeUnit.SECONDS)
                        .readTimeout(10, TimeUnit.SECONDS))
                .serverApi(ServerApi.builder().version(ServerApiVersion.V1).build())
                .build();

        MongoClient client = MongoClients.create(settings);
        try {
            client.getDatabase("admin").runCommand(new Document("ping", 1));
            return new MongoNetworkStore(client, dbName, host);
        } catch (RuntimeException ex) {
            client.close();
            throw ex;
        }
    }

    @Override
    public DbStatus getStatus() {
        try {
            database.runCommand(new Document("ping", 1));
            return new DbStatus(
                    true,
                    true,
                    "mongodb",
                    databaseName,
                    targetHost,
                    "Connected to MongoDB Atlas (" + targetHost + ")");
        } catch (Exception ex) {
            return new DbStatus(
                    true,
                    false,
                    "mongodb",
                    databaseName,
                    targetHost,
                    "Connection error: " + ex.getMessage());
        }
    }

    @Override
    public List<SavedNetworkSummary> listNetworks() {
        List<SavedNetworkSummary> out = new ArrayList<>();
        for (Document doc : networksCol.find().sort(Sorts.descending("updatedAt"))) {
            String name = doc.getString("name");
            int routeCount = getInt(doc, "routeCount");
            int stopCount = getInt(doc, "uniqueStopCount");
            int appearances = getInt(doc, "totalStopAppearances");
            List<String> closures = readStringList(doc.get("inactiveRoutes"));
            String updatedAt = doc.getString("updatedAt");
            out.add(new SavedNetworkSummary(
                    name,
                    routeCount,
                    stopCount,
                    appearances,
                    closures,
                    updatedAt == null ? "" : updatedAt));
        }
        return out;
    }

    @Override
    public SavedNetworkRecord loadNetwork(String name) {
        if (name == null || name.isBlank()) {
            return null;
        }
        Document doc = networksCol.find(Filters.eq("_id", name.trim())).first();
        if (doc == null) {
            return null;
        }
        List<RouteDefinition> defs = new ArrayList<>();
        Object rawRoutesObj = doc.get("routes");
        if (rawRoutesObj instanceof List<?> list) {
            for (Object item : list) {
                if (item instanceof Document rDoc) {
                    defs.add(new RouteDefinition(
                            rDoc.getString("name"),
                            readStringList(rDoc.get("stops"))));
                }
            }
        }
        return new SavedNetworkRecord(
                doc.getString("name"),
                doc.getString("rawText"),
                defs,
                readStringList(doc.get("inactiveRoutes")),
                doc.getString("updatedAt"));
    }

    @Override
    public SavedNetworkRecord saveNetwork(
            String name,
            TransitNetwork network,
            String rawText,
            List<String> inactiveRoutes) {
        if (name == null || name.isBlank()) {
            throw new IllegalArgumentException("Network name cannot be blank.");
        }
        String key = name.trim();
        String now = Instant.now().toString();
        List<String> closures = inactiveRoutes == null ? List.of() : List.copyOf(inactiveRoutes);

        List<Document> routeDocs = new ArrayList<>(network.getRouteCount());
        List<RouteDefinition> defs = new ArrayList<>(network.getRouteCount());
        for (Route r : network.getRoutes()) {
            routeDocs.add(new Document("name", r.getName()).append("stops", r.getRawStops()));
            defs.add(new RouteDefinition(r.getName(), r.getRawStops()));
        }

        Document doc = new Document("_id", key)
                .append("name", key)
                .append("rawText", rawText)
                .append("routes", routeDocs)
                .append("inactiveRoutes", closures)
                .append("routeCount", network.getRouteCount())
                .append("uniqueStopCount", network.getUniqueStopCount())
                .append("totalStopAppearances", network.getTotalStopAppearances())
                .append("updatedAt", now);

        networksCol.replaceOne(
                Filters.eq("_id", key),
                doc,
                new ReplaceOptions().upsert(true));

        return new SavedNetworkRecord(key, rawText, defs, closures, now);
    }

    @Override
    public boolean updateClosures(String name, List<String> inactiveRoutes) {
        if (name == null || name.isBlank()) {
            return false;
        }
        List<String> closures = inactiveRoutes == null ? List.of() : List.copyOf(inactiveRoutes);
        UpdateResult res = networksCol.updateOne(
                Filters.eq("_id", name.trim()),
                Updates.combine(
                        Updates.set("inactiveRoutes", closures),
                        Updates.set("updatedAt", Instant.now().toString())));
        return res.getMatchedCount() > 0;
    }

    @Override
    public boolean deleteNetwork(String name) {
        if (name == null || name.isBlank()) {
            return false;
        }
        DeleteResult res = networksCol.deleteOne(Filters.eq("_id", name.trim()));
        return res.getDeletedCount() > 0;
    }

    @Override
    public void logQuery(QueryLogEntry entry) {
        if (entry == null) {
            return;
        }
        Document doc = new Document()
                .append("networkName", entry.networkName())
                .append("source", entry.source())
                .append("destination", entry.destination())
                .append("inactiveRoutes", entry.inactiveRoutes())
                .append("reachable", entry.reachable())
                .append("busCount", entry.busCount())
                .append("routesUsed", entry.routesUsed())
                .append("transferStops", entry.transferStops())
                .append("queryTimeMs", entry.queryTimeMs())
                .append("createdAt", entry.createdAt());
        queryLogsCol.insertOne(doc);
    }

    @Override
    public List<QueryLogEntry> listRecentQueries(int limit) {
        int safeLimit = Math.max(1, Math.min(limit, 100));
        List<QueryLogEntry> out = new ArrayList<>();
        for (Document doc : queryLogsCol.find().sort(Sorts.descending("createdAt")).limit(safeLimit)) {
            Number timeNum = doc.get("queryTimeMs", Number.class);
            out.add(new QueryLogEntry(
                    doc.getString("networkName"),
                    doc.getString("source"),
                    doc.getString("destination"),
                    readStringList(doc.get("inactiveRoutes")),
                    Boolean.TRUE.equals(doc.getBoolean("reachable")),
                    getInt(doc, "busCount"),
                    readStringList(doc.get("routesUsed")),
                    readStringList(doc.get("transferStops")),
                    timeNum == null ? 0.0 : timeNum.doubleValue(),
                    doc.getString("createdAt")));
        }
        return out;
    }

    @Override
    public void close() {
        client.close();
    }

    private static int getInt(Document doc, String key) {
        Number n = doc.get(key, Number.class);
        return n == null ? 0 : n.intValue();
    }

    private static List<String> readStringList(Object value) {
        if (!(value instanceof List<?> list)) {
            return List.of();
        }
        List<String> out = new ArrayList<>(list.size());
        for (Object item : list) {
            if (item != null) {
                out.add(String.valueOf(item));
            }
        }
        return out;
    }
}
