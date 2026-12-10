package ru.unievents.cache;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import ru.unievents.events.application.dto.EventDto;
import ru.unievents.events.application.service.EventService;

import java.util.List;
import java.util.Optional;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicLong;
import java.util.function.Function;

@Service
public class HotEventCacheService {
    private static final int DEFAULT_MAX_CAPACITY = 256;
    private static final long DEFAULT_TTL_MILLIS = 30_000L;

    private final EventService eventService;
    private final BoundedLruCache<Long, EventDto> cache;
    private final ConcurrentHashMap<Long, CompletableFuture<EventDto>> inFlightLoads = new ConcurrentHashMap<>();
    private final AtomicLong stampedeCoalesced = new AtomicLong();

    @Autowired
    public HotEventCacheService(EventService eventService) {
        this(eventService, DEFAULT_MAX_CAPACITY, DEFAULT_TTL_MILLIS);
    }

    public HotEventCacheService(EventService eventService, int maxCapacity, long ttlMillis) {
        this.eventService = eventService;
        this.cache = new BoundedLruCache<>(maxCapacity, ttlMillis);
    }

    public EventDto getHotEvent(Long eventId) {
        return getHotEvent(eventId, eventService::getEventById);
    }

    public EventDto getHotEvent(Long eventId, Function<Long, EventDto> loader) {
        Optional<EventDto> cached = cache.get(eventId);
        if (cached.isPresent()) {
            return cached.get();
        }

        CompletableFuture<EventDto> newFuture = new CompletableFuture<>();
        CompletableFuture<EventDto> existingFuture = inFlightLoads.putIfAbsent(eventId, newFuture);

        if (existingFuture != null) {
            stampedeCoalesced.incrementAndGet();
            return existingFuture.join();
        }

        try {
            Optional<EventDto> doubleChecked = cache.get(eventId);
            EventDto loaded = doubleChecked.orElseGet(() -> {
                EventDto value = loader.apply(eventId);
                cache.put(eventId, value);
                return value;
            });
            newFuture.complete(loaded);
            return loaded;
        } catch (RuntimeException ex) {
            newFuture.completeExceptionally(ex);
            throw ex;
        } finally {
            inFlightLoads.remove(eventId, newFuture);
        }
    }

    public void evict(Long eventId) {
        cache.evict(eventId);
    }

    public void evictAll() {
        cache.clear();
    }

    public int warmup() {
        List<EventDto> events = eventService.getAllEvents();
        for (EventDto event : events) {
            cache.put(event.id(), event);
        }
        return events.size();
    }

    public CacheStats getStats() {
        long h = cache.getHits();
        long m = cache.getMisses();
        long total = h + m;
        double rate = total == 0 ? 0.0 : (h * 100.0) / total;
        return new CacheStats(
                h,
                m,
                cache.getEvictions(),
                stampedeCoalesced.get(),
                cache.size(),
                cache.getMaxCapacity(),
                Math.round(rate * 100.0) / 100.0
        );
    }
}
