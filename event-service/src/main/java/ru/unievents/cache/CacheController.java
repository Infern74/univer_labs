package ru.unievents.cache;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import ru.unievents.events.application.dto.EventDto;

import java.util.Map;

@RestController
@RequestMapping("/api/v2/cache")
public class CacheController {
    private final HotEventCacheService cacheService;

    public CacheController(HotEventCacheService cacheService) {
        this.cacheService = cacheService;
    }

    @GetMapping("/events/{id}")
    public ResponseEntity<EventDto> getHotEvent(@PathVariable Long id) {
        return ResponseEntity.ok(cacheService.getHotEvent(id));
    }

    @GetMapping("/stats")
    public ResponseEntity<CacheStats> getStats() {
        return ResponseEntity.ok(cacheService.getStats());
    }

    @PostMapping("/warmup")
    public ResponseEntity<Map<String, Object>> warmup() {
        int warmed = cacheService.warmup();
        return ResponseEntity.ok(Map.of(
                "warmedEvents", warmed,
                "stats", cacheService.getStats()
        ));
    }

    @DeleteMapping("/events/{id}")
    public ResponseEntity<Void> evict(@PathVariable Long id) {
        cacheService.evict(id);
        return ResponseEntity.noContent().build();
    }
}
