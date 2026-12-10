package ru.unievents.cache;

import org.junit.jupiter.api.Test;
import ru.unievents.events.application.dto.EventDto;
import ru.unievents.events.application.service.EventService;

import java.time.LocalDateTime;
import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class HighPerformanceCacheTest {

    @Test
    void boundedLruEvictsLeastRecentlyUsedAndExpiresByTtl() throws InterruptedException {
        BoundedLruCache<Long, String> lru = new BoundedLruCache<>(2, 80);

        lru.put(1L, "A");
        lru.put(2L, "B");
        assertEquals("A", lru.get(1L).orElseThrow());

        lru.put(3L, "C");
        assertEquals(2, lru.size());
        assertEquals(1, lru.getEvictions());
        assertTrue(lru.get(1L).isPresent());
        assertTrue(lru.get(2L).isEmpty());
        assertTrue(lru.get(3L).isPresent());

        Thread.sleep(100);
        assertTrue(lru.get(1L).isEmpty());
        assertTrue(lru.get(3L).isEmpty());
    }

    @Test
    void singleflightProtectsAgainstCacheStampede() throws Exception {
        EventService eventService = mock(EventService.class);
        HotEventCacheService cacheService = new HotEventCacheService(eventService, 100, 10_000);

        AtomicInteger dbLoads = new AtomicInteger(0);
        int concurrentRequests = 20;
        CountDownLatch readyLatch = new CountDownLatch(concurrentRequests);
        CountDownLatch startLatch = new CountDownLatch(1);
        ExecutorService pool = Executors.newFixedThreadPool(concurrentRequests);

        List<Future<EventDto>> futures = java.util.stream.IntStream.range(0, concurrentRequests)
                .mapToObj(i -> pool.submit(() -> {
                    readyLatch.countDown();
                    startLatch.await();
                    return cacheService.getHotEvent(55L, id -> {
                        dbLoads.incrementAndGet();
                        try {
                            Thread.sleep(40);
                        } catch (InterruptedException ex) {
                            Thread.currentThread().interrupt();
                        }
                        return new EventDto(id, "HighLoad Conf", "In-Memory", "Зал 1", LocalDateTime.now(), 200, 10, 190);
                    });
                }))
                .toList();

        readyLatch.await();
        startLatch.countDown();

        for (Future<EventDto> f : futures) {
            assertEquals("HighLoad Conf", f.get().title());
        }
        pool.shutdown();

        assertEquals(1, dbLoads.get());
        CacheStats stats = cacheService.getStats();
        assertTrue(stats.stampedeCoalesced() >= 1);
        assertEquals(1, stats.size());
    }

    @Test
    void warmupPreloadsCatalogAndEvictInvalidatesEntry() {
        EventService eventService = mock(EventService.class);
        EventDto e1 = new EventDto(1L, "Java Day", "JVM", "ИВТиПТ", LocalDateTime.now(), 50, 5, 45);
        when(eventService.getAllEvents()).thenReturn(List.of(e1));
        when(eventService.getEventById(1L)).thenReturn(e1);

        HotEventCacheService cacheService = new HotEventCacheService(eventService, 64, 5_000);
        assertEquals(1, cacheService.warmup());

        EventDto cached = cacheService.getHotEvent(1L);
        assertEquals("Java Day", cached.title());
        verify(eventService, never()).getEventById(1L);

        cacheService.evict(1L);
        cacheService.getHotEvent(1L);
        verify(eventService, times(1)).getEventById(1L);
    }
}
