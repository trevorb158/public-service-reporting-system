package com.psr.security;

import java.time.Clock;
import java.util.LinkedHashMap;
import java.util.Locale;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

/** Local, bounded failure counters. Only the direct connection address is trusted. */
@Component
public class LoginThrottle {
    private static final long WINDOW_MS = 300_000;
    private final LinkedHashMap<String, Bucket> failures = new LinkedHashMap<>();
    private final Clock clock;
    private final boolean enabled;
    @org.springframework.beans.factory.annotation.Autowired
    public LoginThrottle(@Value("${psr.security.login-throttle:true}") boolean enabled) {
        this(enabled, Clock.systemUTC());
    }
    LoginThrottle(boolean enabled, Clock clock) { this.enabled = enabled; this.clock = clock; }
    private record Bucket(long start, int count) { }
    private String accountKey(String address, String username) {
        return "account:" + address + ":" + (username == null ? "" : username.substring(0, Math.min(username.length(), 100)).toLowerCase(Locale.ROOT));
    }
    private int count(String key) {
        Bucket bucket = failures.get(key);
        if (bucket == null || clock.millis() - bucket.start() >= WINDOW_MS) {
            failures.remove(key); return 0;
        }
        return bucket.count();
    }
    public synchronized boolean blocked(String address, String username) {
        return enabled && (count("ip:" + address) >= 30 || count(accountKey(address, username)) >= 8);
    }
    private void increment(String key) {
        int count = count(key);
        Bucket old = failures.get(key);
        failures.put(key, new Bucket(old == null ? clock.millis() : old.start(), count + 1));
        while (failures.size() > 10000) failures.remove(failures.keySet().iterator().next());
    }
    public synchronized void failed(String address, String username) {
        if (!enabled) return;
        increment("ip:" + address); increment(accountKey(address, username));
    }
    public synchronized void succeeded(String address, String username) {
        failures.remove(accountKey(address, username));
    }
}
