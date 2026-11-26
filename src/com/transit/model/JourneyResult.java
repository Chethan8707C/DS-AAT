package com.transit.model;

import java.util.List;
import java.util.Locale;

/**
 * Immutable result of a minimum-bus journey query, including ordered routes,
 * transfer stops, closure notes, and human-readable formatting.
 */
public final class JourneyResult {

    public record Leg(String routeName, String boardStop, String alightStop) {}

    private final boolean reachable;
    private final String source;
    private final String destination;
    private final int busCount;
    private final List<String> routesUsed;
    private final List<String> transferStops;
    private final List<Leg> legs;
    private final List<String> inactiveRoutes;
    private final List<String> unknownInactiveRoutes;
    private final String statusNote;
    private final long queryTimeNanos;

    private JourneyResult(
            boolean reachable,
            String source,
            String destination,
            int busCount,
            List<String> routesUsed,
            List<String> transferStops,
            List<Leg> legs,
            List<String> inactiveRoutes,
            List<String> unknownInactiveRoutes,
            String statusNote,
            long queryTimeNanos) {
        this.reachable = reachable;
        this.source = source;
        this.destination = destination;
        this.busCount = busCount;
        this.routesUsed = List.copyOf(routesUsed);
        this.transferStops = List.copyOf(transferStops);
        this.legs = List.copyOf(legs);
        this.inactiveRoutes = List.copyOf(inactiveRoutes);
        this.unknownInactiveRoutes = List.copyOf(unknownInactiveRoutes);
        this.statusNote = statusNote;
        this.queryTimeNanos = queryTimeNanos;
    }

    public static JourneyResult zeroBus(
            String source,
            List<String> inactiveRoutes,
            List<String> unknownInactiveRoutes,
            long queryTimeNanos) {
        return new JourneyResult(
                true,
                source,
                source,
                0,
                List.of(),
                List.of(),
                List.of(),
                inactiveRoutes,
                unknownInactiveRoutes,
                "Source equals destination (zero-bus journey).",
                queryTimeNanos);
    }

    public static JourneyResult found(
            String source,
            String destination,
            List<String> routesUsed,
            List<String> transferStops,
            List<Leg> legs,
            List<String> inactiveRoutes,
            List<String> unknownInactiveRoutes,
            long queryTimeNanos) {
        return new JourneyResult(
                true,
                source,
                destination,
                routesUsed.size(),
                routesUsed,
                transferStops,
                legs,
                inactiveRoutes,
                unknownInactiveRoutes,
                "",
                queryTimeNanos);
    }

    public static JourneyResult unreachable(
            String source,
            String destination,
            List<String> inactiveRoutes,
            List<String> unknownInactiveRoutes,
            String reason,
            long queryTimeNanos) {
        return new JourneyResult(
                false,
                source,
                destination,
                -1,
                List.of(),
                List.of(),
                List.of(),
                inactiveRoutes,
                unknownInactiveRoutes,
                reason,
                queryTimeNanos);
    }

    public boolean isReachable() {
        return reachable;
    }

    public String getSource() {
        return source;
    }

    public String getDestination() {
        return destination;
    }

    public int getBusCount() {
        return busCount;
    }

    public List<String> getRoutesUsed() {
        return routesUsed;
    }

    public List<String> getTransferStops() {
        return transferStops;
    }

    public List<Leg> getLegs() {
        return legs;
    }

    public List<String> getInactiveRoutes() {
        return inactiveRoutes;
    }

    public List<String> getUnknownInactiveRoutes() {
        return unknownInactiveRoutes;
    }

    public String getStatusNote() {
        return statusNote;
    }

    public long getQueryTimeNanos() {
        return queryTimeNanos;
    }

    public String formatReadable() {
        StringBuilder sb = new StringBuilder();
        sb.append("Query: ").append(source).append(" -> ").append(destination).append('\n');
        sb.append("Inactive routes: ")
                .append(inactiveRoutes.isEmpty() ? "None" : String.join(", ", inactiveRoutes))
                .append('\n');
        if (!unknownInactiveRoutes.isEmpty()) {
            sb.append("Note (unknown inactive routes ignored): ")
                    .append(String.join(", ", unknownInactiveRoutes))
                    .append('\n');
        }

        if (!reachable) {
            sb.append("Result: No journey exists.\n");
            if (!statusNote.isBlank()) {
                sb.append("Reason: ").append(statusNote).append('\n');
            }
        } else if (busCount == 0) {
            sb.append("Result: 0 buses (zero-bus journey)\n");
            sb.append("Routes used: None\n");
            sb.append("Transfer stops: None\n");
            sb.append("Details: Already at destination stop '").append(destination).append("'.\n");
        } else {
            sb.append("Result: ").append(busCount)
                    .append(busCount == 1 ? " bus\n" : " buses\n");
            sb.append("Ordered routes: ").append(String.join(" -> ", routesUsed)).append('\n');
            sb.append("Transfer stops: ")
                    .append(transferStops.isEmpty()
                            ? "None (direct journey)"
                            : String.join(" -> ", transferStops))
                    .append('\n');
            sb.append("Itinerary:\n");
            for (int i = 0; i < legs.size(); i++) {
                Leg leg = legs.get(i);
                sb.append("  ").append(i + 1).append(". Board ")
                        .append(leg.routeName())
                        .append(" at stop ").append(leg.boardStop())
                        .append(" -> alight at stop ").append(leg.alightStop());
                if (i < legs.size() - 1) {
                    sb.append(" (change to ").append(legs.get(i + 1).routeName()).append(')');
                } else {
                    sb.append(" (destination)");
                }
                sb.append('\n');
            }
        }

        sb.append(String.format(Locale.ROOT, "Query time: %.3f ms", queryTimeNanos / 1_000_000.0));
        return sb.toString();
    }
}
