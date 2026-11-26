package com.transit.model;

import java.util.List;

/**
 * Immutable representation of a named bus route and the stops it serves.
 */
public final class Route {
    private final int id;
    private final String name;
    private final List<String> rawStops;
    private final int[] uniqueStopIds;

    public Route(int id, String name, List<String> rawStops, int[] uniqueStopIds) {
        this.id = id;
        this.name = name;
        this.rawStops = List.copyOf(rawStops);
        this.uniqueStopIds = uniqueStopIds.clone();
    }

    public int getId() {
        return id;
    }

    public String getName() {
        return name;
    }

    public List<String> getRawStops() {
        return rawStops;
    }

    /**
     * Returns internal stop IDs served by this route without duplicates.
     * Callers inside core traversal should avoid unnecessary copying when possible.
     */
    public int[] getUniqueStopIdsCopy() {
        return uniqueStopIds.clone();
    }

    public int getUniqueStopCount() {
        return uniqueStopIds.length;
    }

    @Override
    public String toString() {
        return name + "=" + rawStops;
    }
}
