package ru.unievents.messaging.broker;

import org.springframework.stereotype.Component;

import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

@Component
public class ProcessedEventStore {
    private final Set<String> processedEventIds = ConcurrentHashMap.newKeySet();

    public boolean markIfNew(String eventId) {
        if (eventId == null || eventId.isBlank()) {
            return false;
        }
        return processedEventIds.add(eventId);
    }

    public boolean isProcessed(String eventId) {
        return eventId != null && processedEventIds.contains(eventId);
    }

    public int size() {
        return processedEventIds.size();
    }

    public void clear() {
        processedEventIds.clear();
    }
}
