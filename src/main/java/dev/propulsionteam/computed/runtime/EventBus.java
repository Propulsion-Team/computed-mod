package dev.propulsionteam.computed.runtime;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

public final class EventBus {
    private static final Map<String, Long> LAST = new ConcurrentHashMap<>();

    private EventBus() {}

    public static void fire(String name, long tick) {
        LAST.put(name, tick);
    }

    public static long last(String name) {
        return LAST.getOrDefault(name, -1L);
    }

    public static void clear() {
        LAST.clear();
    }
}
