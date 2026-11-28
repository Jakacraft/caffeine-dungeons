package dev.caffeine.dungeons.util;

import dev.caffeine.dungeons.CaffeineDungeons;

import java.net.http.HttpClient;
import java.time.Duration;

/**
 * DNS resolution utilities.
 * Configures JVM DNS caching for dynamic DNS (DuckDNS) domains.
 */
public final class DnsResolver {

    private static final int DEFAULT_TTL_SECONDS = 60; // 1 minute TTL for dynamic DNS
    private static final Duration CONNECT_TIMEOUT = Duration.ofSeconds(10);

    private DnsResolver() {}

    /**
     * Creates a fully configured HttpClient with DNS-friendly settings.
     * Uses JVM DNS cache TTL (configured via configureJvmDnsProperties).
     */
    public static HttpClient createClient() {
        return HttpClient.newBuilder()
                .connectTimeout(CONNECT_TIMEOUT)
                .build();
    }

    /**
     * Call this early during mod initialization to set JVM-wide DNS caching properties.
     * This affects all InetAddress resolution in the JVM.
     * <p>
     * Default Java behavior: positive cache TTL = -1 (forever), negative = 10s.
     * For dynamic DNS (DuckDNS), we need a short positive TTL.
     */
    public static void configureJvmDnsProperties() {
        // Positive cache TTL: 60 seconds (default is -1 = forever)
        System.setProperty("networkaddress.cache.ttl", String.valueOf(DEFAULT_TTL_SECONDS));
        // Negative cache TTL: 10 seconds (default is 10)
        System.setProperty("networkaddress.cache.negative.ttl", "10");
        CaffeineDungeons.LOGGER.info("[CDM] JVM DNS cache TTL configured: positive={}s, negative=10s", DEFAULT_TTL_SECONDS);
    }
}