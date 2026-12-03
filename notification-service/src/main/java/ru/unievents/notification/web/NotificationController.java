package ru.unievents.notification.web;

import jakarta.servlet.http.HttpServletResponse;
import jakarta.validation.Valid;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicLong;

@RestController
@RequestMapping("/api/v1/notifications")
public class NotificationController {
    private static final Logger log = LoggerFactory.getLogger(NotificationController.class);

    private final ConcurrentHashMap<Long, NotificationRecord.Response> notifications = new ConcurrentHashMap<>();
    private final AtomicLong idCounter = new AtomicLong(1);

    @PostMapping
    public ResponseEntity<?> sendNotification(
            @Valid @RequestBody NotificationRecord.SendRequest request,
            @RequestHeader(value = "X-Request-Id", required = false) String requestId,
            @RequestHeader(value = "X-Simulate-Delay-Ms", required = false) Long simulateDelayMs,
            @RequestHeader(value = "X-Simulate-Error", required = false) Boolean simulateError,
            HttpServletResponse servletResponse) {

        if (requestId != null) {
            servletResponse.setHeader("X-Request-Id", requestId);
        }

        if (simulateDelayMs != null && simulateDelayMs > 0) {
            try {
                log.info("Simulating slow service delay: {} ms", simulateDelayMs);
                Thread.sleep(simulateDelayMs);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            }
        }

        if (Boolean.TRUE.equals(simulateError)) {
            log.warn("Simulating service failure (HTTP 500)");
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .body("{\"error\": \"Simulated internal notification service failure\"}");
        }

        Long id = idCounter.getAndIncrement();
        NotificationRecord.Response response = new NotificationRecord.Response(
                id,
                request.recipientEmail(),
                request.subject(),
                request.message(),
                "SENT",
                LocalDateTime.now()
        );
        notifications.put(id, response);

        log.info("[NOTIFICATION DISPATCHED] ID={} to={} (reqId={})", id, request.recipientEmail(), requestId);
        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }

    @GetMapping("/{id}")
    public ResponseEntity<NotificationRecord.Response> getById(@PathVariable Long id) {
        NotificationRecord.Response resp = notifications.get(id);
        if (resp == null) {
            return ResponseEntity.notFound().build();
        }
        return ResponseEntity.ok(resp);
    }

    @GetMapping
    public ResponseEntity<List<NotificationRecord.Response>> getAll() {
        return ResponseEntity.ok(new ArrayList<>(notifications.values()));
    }
}
