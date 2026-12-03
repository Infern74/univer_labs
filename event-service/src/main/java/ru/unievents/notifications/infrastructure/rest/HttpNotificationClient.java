package ru.unievents.notifications.infrastructure.rest;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.slf4j.MDC;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.boot.web.client.RestTemplateBuilder;
import org.springframework.http.*;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClientException;
import org.springframework.web.client.RestTemplate;
import ru.unievents.notifications.domain.model.Notification;
import ru.unievents.notifications.domain.model.NotificationStatus;
import ru.unievents.notifications.domain.port.NotificationSender;

import java.time.Duration;

@Component
@ConditionalOnProperty(name = "unievent.notifications.mode", havingValue = "rest", matchIfMissing = true)
public class HttpNotificationClient implements NotificationSender {
    private static final Logger log = LoggerFactory.getLogger(HttpNotificationClient.class);

    private final RestTemplate restTemplate;
    private final String notificationServiceUrl;

    public HttpNotificationClient(
            RestTemplateBuilder builder,
            @Value("${unievent.notifications.url:http://localhost:8082/api/v1/notifications}") String url,
            @Value("${unievent.notifications.connect-timeout-ms:1000}") int connectTimeout,
            @Value("${unievent.notifications.read-timeout-ms:2000}") int readTimeout) {
        this.notificationServiceUrl = url;
        this.restTemplate = builder
                .setConnectTimeout(Duration.ofMillis(connectTimeout))
                .setReadTimeout(Duration.ofMillis(readTimeout))
                .build();
    }

    public record SendNotificationHttpRequest(
            String recipientEmail,
            String subject,
            String message
    ) {}

    public record SendNotificationHttpResponse(
            Long id,
            String recipientEmail,
            String subject,
            String message,
            String status
    ) {}

    @Override
    public Notification send(Notification notification) {
        long startTime = System.nanoTime();
        try {
            HttpHeaders headers = new HttpHeaders();
            headers.setContentType(MediaType.APPLICATION_JSON);

            String requestId = MDC.get("requestId");
            if (requestId != null) {
                headers.set("X-Request-Id", requestId);
            }

            SendNotificationHttpRequest requestPayload = new SendNotificationHttpRequest(
                    notification.getRecipientEmail(),
                    notification.getSubject(),
                    notification.getMessage()
            );

            HttpEntity<SendNotificationHttpRequest> requestEntity = new HttpEntity<>(requestPayload, headers);

            ResponseEntity<SendNotificationHttpResponse> response = restTemplate.postForEntity(
                    notificationServiceUrl,
                    requestEntity,
                    SendNotificationHttpResponse.class
            );

            long elapsedNs = System.nanoTime() - startTime;
            log.info("[REST NOTIFICATION] Success to {} in {} ms", notification.getRecipientEmail(), elapsedNs / 1_000_000.0);

            if (response.getStatusCode().is2xxSuccessful() && response.getBody() != null) {
                notification.setId(response.getBody().id());
                notification.setStatus(NotificationStatus.SENT);
            }
            return notification;
        } catch (RestClientException ex) {
            long elapsedNs = System.nanoTime() - startTime;
            log.warn("[REST NOTIFICATION FALLBACK] Notification service unavailable or timed out after {} ms: {}. Graceful degradation applied.",
                    elapsedNs / 1_000_000.0, ex.getMessage());
            notification.setStatus(NotificationStatus.DEGRADED);
            return notification;
        }
    }
}
