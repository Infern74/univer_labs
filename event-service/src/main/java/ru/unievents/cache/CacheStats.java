package ru.unievents.cache;

public record CacheStats(
        long hits,
        long misses,
        long evictions,
        long stampedeCoalesced,
        int size,
        int maxCapacity,
        double hitRatePct
) {
}
