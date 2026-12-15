package dev.cjomaa.hww.hardware;

/**
 * Defines when a device refreshes a cached reading. {@link Hardware} invalidates registered caches at the
 * start of each loop. The default strategy refreshes them immediately.
 */
public interface Caching {
    void invalidateCache();

    void updateCache();

    void setStrategy(Strategy strategy);

    Strategy getStrategy();

    enum Strategy {
        /**
         * Consumes the cached value on the first read. Each subsequent read refreshes the value unless it
         * was explicitly updated in the meantime.
         */
        INVALID_AFTER_FIRST_READ,
        /**
         * Refreshes the value on the first read after invalidation and reuses it until the next
         * invalidation.
         */
        VALID_UNTIL_INVALIDATED,
        /**
         * Refreshes immediately on invalidation. Reads reuse the cached value.
         */
        UPDATE_WHEN_INVALIDATED,

        /**
         * Refreshes the value on every read, even if the cache is valid.
         */
        ALWAYS_UPDATE
    }
}
