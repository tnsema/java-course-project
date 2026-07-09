package com.thosem.abiijava.security;

import org.springframework.stereotype.Service;

import java.time.Duration;
import java.time.Instant;
import java.util.concurrent.ConcurrentHashMap;

@Service
public class RequestThrottleService {

    private final ConcurrentHashMap<String, Window> windows = new ConcurrentHashMap<>();

    public boolean allow(String key, int limit, Duration duration) {
        Instant now = Instant.now();
        Window result = windows.compute(key, (ignored, current) -> {
            if (current == null || current.startedAt.plus(duration).isBefore(now)) {
                return new Window(now, 1);
            }
            return new Window(current.startedAt, current.count + 1);
        });
        if (windows.size() > 10_000) {
            windows.entrySet().removeIf(entry -> entry.getValue().startedAt.plus(Duration.ofHours(1)).isBefore(now));
        }
        return result.count <= limit;
    }

    private record Window(Instant startedAt, int count) {
    }
}
